package ru.rnr.funitems.effect;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.IdentityHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.TickTask;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.registry.ModDataComponents;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID)
public final class EquipmentEffectManager {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<ServerPlayer, State> STATES = new IdentityHashMap<>();
    private record AttributeKey(Holder<Attribute> attribute, AttributeModifier.Operation operation) {}
    private static final class State {
        final Map<Holder<MobEffect>, MobEffectInstance> potions = new HashMap<>();
        final Map<AttributeKey, AttributeModifier> attributes = new HashMap<>();
        float baseFlight;
        float appliedFlight;
        float flightMultiplier = 1;
        boolean ownsFlight;
        boolean potionRefreshPending;
        Set<Holder<MobEffect>> desiredPotions = Set.of();
    }

    @SubscribeEvent
    public static void equipment(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
            && !effects(event.getFrom()).equals(effects(event.getTo()))) reconcile(player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reconcile(player);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reconcile(player);
    }

    private static List<EquipmentEffect> effects(net.minecraft.world.item.ItemStack stack) {
        return stack.isEmpty() ? List.of() : stack.getOrDefault(ModDataComponents.EQUIPMENT_EFFECTS.get(), List.of());
    }

    public static void reconcile(ServerPlayer player) {
        if (!player.isAlive()) { clear(player); return; }
        boolean any = false;
        for (EquipmentSlot slot : SLOTS) {
            if (!effects(player.getItemBySlot(slot)).isEmpty()) {
                any = true; break;
            }
        }
        if (!any) { clear(player); return; }
        State state = STATES.computeIfAbsent(player, ignored -> new State());
        Map<Holder<MobEffect>, Integer> potions = new HashMap<>();
        Map<AttributeKey, Double> attributes = new HashMap<>();
        float flight = 1F;
        for (EquipmentSlot slot : SLOTS) {
            List<EquipmentEffect> entries = effects(player.getItemBySlot(slot));
            for (int i = 0; i < Math.min(entries.size(), EquipmentEffect.MAX_ENTRIES); i++) {
                EquipmentEffect entry = entries.get(i);
                if (!entry.slot().equals(slot.getName()) || entry.validate().error().isPresent()) continue;
                switch (entry.type()) {
                    case "potion" -> BuiltInRegistries.MOB_EFFECT.getHolder(entry.id()).ifPresent(effect -> {
                        // Instant healing/damage require an explicit triggered action, never a passive loop.
                        if (!effect.value().isInstantenous()) potions.merge(effect, entry.level() - 1, Math::max);
                    });
                    case "attribute" -> BuiltInRegistries.ATTRIBUTE.getHolder(entry.id()).ifPresent(attribute -> {
                        AttributeModifier.Operation operation = switch (entry.operation()) {
                            case "add_multiplied_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
                            case "add_multiplied_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
                            default -> AttributeModifier.Operation.ADD_VALUE;
                        };
                        attributes.merge(new AttributeKey(attribute, operation), entry.amount(),
                            (a, b) -> Math.abs(a) >= Math.abs(b) ? a : b);
                    });
                    case "flight_speed" -> flight = Math.max(flight, entry.multiplier());
                    default -> { }
                }
            }
        }
        state.desiredPotions = Set.copyOf(potions.keySet());
        reconcilePotions(player, state, potions);
        reconcileAttributes(player, state, attributes);
        state.flightMultiplier = flight;
        if (updateFlight(player, state) && player.connection != null) player.onUpdateAbilities();
    }

    private static void reconcilePotions(ServerPlayer player, State state, Map<Holder<MobEffect>, Integer> desired) {
        var iterator = state.potions.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            MobEffectInstance active = player.getEffect(entry.getKey());
            Integer amplifier = desired.get(entry.getKey());
            if (active != entry.getValue()) { iterator.remove(); continue; }
            if (amplifier == null || active.getAmplifier() != amplifier) {
                iterator.remove();
                player.removeEffect(entry.getKey());
            }
        }
        desired.forEach((effect, amplifier) -> {
            // External effects always have priority, even when weaker. We never erase their remaining duration.
            if (player.getEffect(effect) == null) {
                MobEffectInstance own = new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, amplifier, true, false, true);
                if (player.addEffect(own) && player.getEffect(effect) == own) state.potions.put(effect, own);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void externalPotion(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State state = STATES.get(player);
        if (state == null) return;
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        MobEffectInstance own = state.potions.get(effect);
        // Applicable runs BEFORE vanilla looks up the old instance; removing ours here lets vanilla add the external one normally.
        if (own != null && own != event.getEffectInstance() && player.getEffect(effect) == own && event.getApplicationResult()) {
            state.potions.remove(effect);
            player.removeEffect(effect);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void potionExpired(MobEffectEvent.Expired event) {
        if (event.getEntity() instanceof ServerPlayer player) schedulePotionRefresh(player, event.getEffectInstance());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void potionRemoved(MobEffectEvent.Remove event) {
        if (event.getEntity() instanceof ServerPlayer player) schedulePotionRefresh(player, event.getEffectInstance());
    }

    private static void schedulePotionRefresh(ServerPlayer player, MobEffectInstance effect) {
        State state = STATES.get(player);
        if (state == null || state.potionRefreshPending || effect == null || !state.desiredPotions.contains(effect.getEffect())) return;
        // The event fires before vanilla changes its effect map. Queue one pass after the change,
        // including for milk and when a higher-priority external potion expires.
        var server = player.serverLevel().getServer();
        state.potionRefreshPending = true;
        server.tell(new TickTask(server.getTickCount(), () -> {
            state.potionRefreshPending = false;
            if (STATES.get(player) == state) reconcile(player);
        }));
    }

    private static ResourceLocation modifierId(AttributeKey key) {
        ResourceLocation attribute = BuiltInRegistries.ATTRIBUTE.getKey(key.attribute.value());
        return ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID,
            "equipment/" + attribute.getNamespace() + "/" + attribute.getPath() + "/" + key.operation.getSerializedName());
    }
    private static void reconcileAttributes(ServerPlayer player, State state, Map<AttributeKey, Double> desired) {
        var iterator = state.attributes.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Double amount = desired.get(entry.getKey());
            if (amount == null || Double.compare(amount, entry.getValue().amount()) != 0) {
                var instance = player.getAttribute(entry.getKey().attribute);
                if (instance != null) instance.removeModifier(entry.getValue().id());
                iterator.remove();
            }
        }
        desired.forEach((key, amount) -> {
            var instance = player.getAttribute(key.attribute);
            if (instance == null) return;
            ResourceLocation id = modifierId(key);
            if (!state.attributes.containsKey(key) || instance.getModifier(id) == null) {
                AttributeModifier modifier = new AttributeModifier(id, amount, key.operation);
                instance.removeModifier(id);
                instance.addTransientModifier(modifier);
                state.attributes.put(key, modifier);
            }
        });
    }

    /** Called before the abilities packet, including on changes of game mode or flight permission. */
    public static void updateFlightBeforeSync(ServerPlayer player) {
        State state = STATES.get(player);
        if (state != null) updateFlight(player, state);
    }

    private static boolean updateFlight(ServerPlayer player, State state) {
        float current = player.getAbilities().getFlyingSpeed();
        float multiplier = state.flightMultiplier;
        if (multiplier <= 1 || !player.getAbilities().mayfly) {
            boolean restore = state.ownsFlight && Float.compare(current, state.appliedFlight) == 0
                && Float.compare(current, state.baseFlight) != 0;
            state.ownsFlight = false;
            if (restore) {
                player.getAbilities().setFlyingSpeed(state.baseFlight);
            }
            return restore;
        }
        if (!state.ownsFlight || Float.compare(current, state.appliedFlight) != 0) state.baseFlight = current;
        float desired = Math.min(0.2F, state.baseFlight * multiplier);
        // Never slow a player whose baseline was already raised beyond our cap by an administrator.
        desired = Math.max(state.baseFlight, desired);
        state.ownsFlight = true;
        state.appliedFlight = desired;
        if (Float.compare(current, desired) != 0) {
            player.getAbilities().setFlyingSpeed(desired);
            return true;
        }
        return false;
    }

    public static void clear(ServerPlayer player) {
        State state = STATES.remove(player);
        if (state == null) return;
        state.potions.forEach((effect, own) -> { if (player.getEffect(effect) == own) player.removeEffect(effect); });
        state.attributes.forEach((key, modifier) -> {
            var instance = player.getAttribute(key.attribute);
            if (instance != null) instance.removeModifier(modifier.id());
        });
        state.flightMultiplier = 1;
        if (updateFlight(player, state) && player.connection != null) player.onUpdateAbilities();
    }

    /** Do not persist temporary buffs: after reload the equipment is the sole source of truth. */
    public static void cleanSavedData(ServerPlayer player, CompoundTag tag) {
        State state = STATES.get(player);
        if (state == null) return;
        Set<String> ownedIds = new HashSet<>();
        state.potions.forEach((effect, own) -> {
            if (player.getEffect(effect) == own) ownedIds.add(BuiltInRegistries.MOB_EFFECT.getKey(effect.value()).toString());
        });
        var effects = tag.getList("active_effects", Tag.TAG_COMPOUND);
        effects.removeIf(value -> value instanceof CompoundTag effect && ownedIds.contains(effect.getString("id")));
        if (state.ownsFlight && Float.compare(player.getAbilities().getFlyingSpeed(), state.appliedFlight) == 0)
            tag.getCompound("abilities").putFloat("flySpeed", state.baseFlight);
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        if (!(event.getOriginal() instanceof ServerPlayer original) || !(event.getEntity() instanceof ServerPlayer replacement)) return;
        State previous = STATES.remove(original);
        if (previous == null) return;
        if (previous.ownsFlight && Float.compare(replacement.getAbilities().getFlyingSpeed(), previous.appliedFlight) == 0)
            replacement.getAbilities().setFlyingSpeed(previous.baseFlight);
        // Returning from the End copies effects into new instances before Clone fires.
        // Transfer ownership of those copies so unequipping can still remove them.
        if (!event.isWasDeath()) previous.potions.forEach((effect, owned) -> {
            MobEffectInstance copy = replacement.getEffect(effect);
            if (original.getEffect(effect) == owned && copy != null && copy.equals(owned))
                STATES.computeIfAbsent(replacement, ignored -> new State()).potions.put(effect, copy);
        });
    }
    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { STATES.clear(); }
    private EquipmentEffectManager() {}
}
