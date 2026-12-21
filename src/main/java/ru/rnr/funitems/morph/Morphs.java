package ru.rnr.funitems.morph;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.entity.player.PermissionsChangedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.rnr.funitems.ModConfig;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.network.MorphPayload;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID)
public final class Morphs {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, "mob_form");
    private static final Map<String, EntityType<? extends Mob>> TYPES = new TreeMap<>();
    private static final Set<EntityType<?>> FLYERS = Set.of(EntityType.ALLAY, EntityType.BAT, EntityType.BEE,
        EntityType.BLAZE, EntityType.GHAST, EntityType.PARROT, EntityType.PHANTOM, EntityType.VEX);
    // Mob navigation speeds distort player movement and the camera's speed-dependent FOV.
    // Leave MOVEMENT_SPEED entirely under player, equipment and potion control.
    private static final List<Holder<Attribute>> STATS = List.of(
        Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ATTACK_KNOCKBACK,
        Attributes.KNOCKBACK_RESISTANCE, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.JUMP_STRENGTH,
        Attributes.STEP_HEIGHT, Attributes.SAFE_FALL_DISTANCE, Attributes.FALL_DAMAGE_MULTIPLIER);
    static {
        List<EntityType<? extends Mob>> types = List.of(
            EntityType.ALLAY, EntityType.ARMADILLO, EntityType.AXOLOTL, EntityType.BAT, EntityType.BEE,
            EntityType.BLAZE, EntityType.BOGGED, EntityType.BREEZE, EntityType.CAMEL, EntityType.CAT,
            EntityType.CAVE_SPIDER, EntityType.CHICKEN, EntityType.COD, EntityType.COW, EntityType.CREEPER,
            EntityType.DOLPHIN, EntityType.DONKEY, EntityType.DROWNED, EntityType.ELDER_GUARDIAN,
            EntityType.ENDERMAN, EntityType.ENDERMITE, EntityType.EVOKER, EntityType.FOX, EntityType.FROG,
            EntityType.GHAST, EntityType.GLOW_SQUID, EntityType.GOAT, EntityType.GUARDIAN, EntityType.HOGLIN,
            EntityType.HORSE, EntityType.HUSK, EntityType.ILLUSIONER, EntityType.IRON_GOLEM, EntityType.LLAMA,
            EntityType.MAGMA_CUBE, EntityType.MOOSHROOM, EntityType.MULE, EntityType.OCELOT, EntityType.PANDA,
            EntityType.PARROT, EntityType.PHANTOM, EntityType.PIG, EntityType.PIGLIN, EntityType.PIGLIN_BRUTE,
            EntityType.PILLAGER, EntityType.POLAR_BEAR, EntityType.PUFFERFISH, EntityType.RABBIT, EntityType.RAVAGER,
            EntityType.SALMON, EntityType.SHEEP, EntityType.SILVERFISH, EntityType.SKELETON, EntityType.SKELETON_HORSE,
            EntityType.SLIME, EntityType.SNIFFER, EntityType.SNOW_GOLEM, EntityType.SPIDER, EntityType.SQUID,
            EntityType.STRAY, EntityType.STRIDER, EntityType.TADPOLE, EntityType.TRADER_LLAMA,
            EntityType.TROPICAL_FISH, EntityType.TURTLE, EntityType.VEX, EntityType.VILLAGER, EntityType.VINDICATOR,
            EntityType.WANDERING_TRADER, EntityType.WARDEN, EntityType.WITCH, EntityType.WITHER_SKELETON,
            EntityType.WOLF, EntityType.ZOGLIN, EntityType.ZOMBIE, EntityType.ZOMBIE_HORSE,
            EntityType.ZOMBIE_VILLAGER, EntityType.ZOMBIFIED_PIGLIN);
        for (var type : types) TYPES.put(key(type), type);
    }

    private static String key(EntityType<?> type) {
        return type == null ? "" : BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    public static EntityType<? extends Mob> find(String id) { return TYPES.get(id); }

    public static boolean allowed(ServerPlayer player) {
        return player.hasPermissions(2) && ModConfig.MORPH_ADMINS.get().stream()
            .anyMatch(player.getGameProfile().getName()::equalsIgnoreCase);
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rnr").then(Commands.literal("morph")
            .requires(source -> source.hasPermission(2) && source.getEntity() instanceof ServerPlayer player && allowed(player))
            .then(Commands.literal("off").executes(ctx -> change(ctx.getSource().getPlayerOrException(), null)))
            .then(Commands.literal("ability").executes(ctx -> FormAbilities.use(ctx.getSource().getPlayerOrException())))
            .then(Commands.literal("list").executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal(String.join(", ", TYPES.keySet())), false);
                return TYPES.size();
            }))
            .then(Commands.argument("mob", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(TYPES.keySet(), builder))
                .executes(ctx -> {
                    var type = find(StringArgumentType.getString(ctx, "mob"));
                    if (type == null) {
                        ctx.getSource().sendFailure(Component.literal("Неизвестная форма. Список — /rnr morph list"));
                        return 0;
                    }
                    return change(ctx.getSource().getPlayerOrException(), type);
                }))));
    }

    public static int change(ServerPlayer player, EntityType<? extends Mob> type) {
        if (!player.isAlive() || (type != null && !allowed(player))) return 0;
        if (type == MorphState.of(player)) return 1;
        var size = type == null ? Player.STANDING_DIMENSIONS : type.getDimensions();
        if (!player.isSpectator() && !player.level().noCollision(player,
            size.scale(player.getScale()).makeBoundingBox(player.position()).deflate(1.0E-6))) {
            player.displayClientMessage(Component.literal("Мало места для этой формы. Выйди на открытое место."), true);
            return 0;
        }
        apply(player, type);
        broadcast(player, true);
        player.displayClientMessage(type == null ? Component.literal("Облик игрока") : type.getDescription(), true);
        return 1;
    }

    private static void apply(ServerPlayer player, EntityType<? extends Mob> type) {
        float fraction = player.getHealth() / player.getMaxHealth();
        var defaults = type == null ? null : DefaultAttributes.getSupplier(type);
        for (var stat : STATS) {
            var instance = player.getAttribute(stat);
            if (instance == null) continue;
            instance.removeModifier(ID);
            if (defaults == null || !defaults.hasAttribute(stat)) continue;
            double offset = defaults.getBaseValue(stat) - instance.getBaseValue();
            if (offset != 0) instance.addTransientModifier(new AttributeModifier(ID, offset, AttributeModifier.Operation.ADD_VALUE));
        }
        player.setHealth(fraction * player.getMaxHealth());
        MorphState.set(player, type);
        if (updateFlight(player) && player.connection != null) player.onUpdateAbilities();
    }

    /** Called on a form change and before vanilla synchronizes game mode abilities. */
    public static boolean updateFlight(ServerPlayer player) {
        var state = (MorphState) player;
        var abilities = player.getAbilities();
        if (player.isCreative() || player.isSpectator()) {
            state.rnr$ownsFlight(false);
        } else if (state.rnr$form() != null && FLYERS.contains(state.rnr$form())) {
            if (!abilities.mayfly) {
                state.rnr$ownsFlight(true);
                abilities.mayfly = true;
                return true;
            }
        } else if (state.rnr$ownsFlight()) {
            state.rnr$ownsFlight(false);
            abilities.flying = false;
            abilities.mayfly = false;
            return true;
        }
        return false;
    }

    public static void cleanSavedData(ServerPlayer player, CompoundTag tag) {
        var state = (MorphState) player;
        if (state.rnr$form() == null) return;
        if (state.rnr$ownsFlight()) {
            var abilities = tag.getCompound("abilities");
            abilities.putBoolean("mayfly", false);
            abilities.putBoolean("flying", false);
        }
        // Save the same fraction of health even if a crash interrupts the session.
        var health = new AttributeInstance(Attributes.MAX_HEALTH, ignored -> {});
        health.replaceFrom(player.getAttribute(Attributes.MAX_HEALTH));
        health.removeModifier(ID);
        tag.putFloat("Health", (float) (player.getHealth() / player.getMaxHealth() * health.getValue()));
    }

    public static void onConfigReload(ModConfigEvent.Reloading event) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && event.getConfig().getSpec() == ModConfig.SPEC) server.execute(() -> refresh(server));
    }

    @SubscribeEvent
    public static void permissions(PermissionsChangedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var server = player.serverLevel().getServer();
            // The cancellable event precedes the change to the operator list.
            server.tell(new TickTask(server.getTickCount(), () -> refresh(server)));
        }
    }

    private static void refresh(MinecraftServer server) {
        for (var player : server.getPlayerList().getPlayers()) {
            if (MorphState.of(player) != null) {
                if (!allowed(player)) apply(player, null);
                broadcast(player, false);
            }
            server.getCommands().sendCommands(player);
        }
    }

    private static void send(ServerPlayer observer, ServerPlayer target, boolean animate) {
        PacketDistributor.sendToPlayer(observer, new MorphPayload(target.getUUID(), key(MorphState.of(target)),
            observer != target && allowed(observer), animate));
    }

    private static void broadcast(ServerPlayer target, boolean animate) {
        send(target, target, animate);
        for (ServerPlayer observer : target.serverLevel().getChunkSource().chunkMap.getPlayersWatching(target)) {
            send(observer, target, animate);
        }
    }
    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer target
            && MorphState.of(target) != null) send(observer, target, false);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FormAbilities.clear(player);
            if (MorphState.of(player) != null) apply(player, null);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) send(player, player, false);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && MorphState.of(player) != null) send(player, player, false);
    }

    private Morphs() {}
}
