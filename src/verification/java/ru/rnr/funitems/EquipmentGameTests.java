package ru.rnr.funitems;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import ru.rnr.funitems.effect.EquipmentEffect;
import ru.rnr.funitems.effect.EquipmentEffectManager;
import ru.rnr.funitems.registry.ModDataComponents;
import ru.rnr.funitems.morph.Morphs;

@GameTestHolder(RNRFunItems.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentGameTests {
    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void cosmetic_persistence_and_permissions(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ru.rnr.funitems.event.GoggleVisibility.set(player, true);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        ServerPlayer restored = player(helper);
        restored.load(saved);
        helper.assertTrue(ru.rnr.funitems.event.GoggleVisibility.hidden(restored), "Visibility survives player NBT save/load");
        var persisted = new CompoundTag();
        persisted.putString("another_mod", "keep");
        restored.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, persisted);
        ru.rnr.funitems.event.GoggleVisibility.clone(new net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone(restored, player, true));
        helper.assertTrue(ru.rnr.funitems.event.GoggleVisibility.hidden(restored), "Visibility survives death clone");
        helper.assertTrue(restored.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
            .getString("another_mod").equals("keep"), "Clone does not overwrite other mods' persisted data");
        var root = helper.getLevel().getServer().getCommands().getDispatcher().getRoot().getChild("rnr");
        var ordinary = player.createCommandSourceStack().withPermission(0);
        helper.assertTrue(root.canUse(ordinary) && root.getChild("goggles").canUse(ordinary), "Ordinary player may hide their goggles");
        helper.assertTrue(!root.getChild("keepinventory").canUse(ordinary), "Ordinary player cannot grant keepInventory");
        helper.succeed();
    }
    private static ServerPlayer player(GameTestHelper helper) {
        return player(helper, "rnr-test", false);
    }
    private static ServerPlayer player(GameTestHelper helper, String name, boolean operator) {
        var profile = new GameProfile(UUID.randomUUID(), name);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile, ClientInformation.createDefault()) {
            @Override public boolean hasPermissions(int level) { return operator || level == 0; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(helper.getLevel().getServer(), connection,
            player, net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false)) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {
                // A GameTest connection never negotiates custom payload channels.
                if (!(packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket)) super.send(packet);
            }
        };
        return player;
    }
    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void morph_permission_and_stats(GameTestHelper helper) {
        var command = helper.getLevel().getServer().getCommands().getDispatcher().getRoot().getChild("rnr").getChild("morph");
        var player = player(helper, "turbina_", true);
        helper.assertTrue(command.canUse(player.createCommandSourceStack().withPermission(2)), "Listed operator");
        helper.assertTrue(!command.canUse(player(helper, "Turbina_", false).createCommandSourceStack().withPermission(2)), "Name alone denied");
        helper.assertTrue(!command.canUse(player(helper, "other", true).createCommandSourceStack().withPermission(4)), "Unlisted operator denied");
        player.setPos(helper.absolutePos(net.minecraft.core.BlockPos.ZERO).getCenter().add(0, 10, 0));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.setHealth(10);
        var speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        var attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        helper.assertTrue(Morphs.change(player, Morphs.find("iron_golem")) == 1, "Golem accepted");
        helper.assertTrue(player.getHealth() == 50 && player.getAttributeValue(Attributes.ATTACK_DAMAGE) == 15, "Golem stats");
        helper.assertTrue(player.saveWithoutId(new CompoundTag()).getFloat("Health") == 10, "Base health saved");
        Morphs.change(player, Morphs.find("cow"));
        var guest = player(helper);
        guest.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        guest.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BUCKET));
        guest.interactOn(player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(guest.getMainHandItem().is(Items.MILK_BUCKET), "Cow can be milked");
        Morphs.change(player, Morphs.find("bat"));
        helper.assertTrue(player.getAbilities().mayfly, "Bat flight");
        helper.assertTrue(!player.saveWithoutId(new CompoundTag()).getCompound("abilities").getBoolean("mayfly"), "Flight not saved");
        Morphs.change(player, null);
        helper.assertTrue(!player.getAbilities().mayfly && player.getHealth() == 10, "Reset flight and health");
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed
            && player.getAttributeValue(Attributes.ATTACK_DAMAGE) == attack, "Reset speed and attack");
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void morph_all_forms_and_reset(GameTestHelper helper) {
        var p = player(helper, "Turbina_", true);
        p.setPos(helper.absolutePos(net.minecraft.core.BlockPos.ZERO).getCenter().add(0, 20, 0));
        p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        p.setHealth(10);
        var speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        var maxHealth = p.getMaxHealth();
        int count = 0;
        for (var key : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (!key.getNamespace().equals("minecraft")) continue;
            var type = Morphs.find(key.getPath());
            if (type == null) continue;
            count++;
            helper.assertTrue(Morphs.change(p, type) == 1, "Cannot enter form " + key);
            helper.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "Walk speed changed in " + key);
            helper.assertTrue(Math.abs(p.getHealth() / p.getMaxHealth() - 0.5f) < 0.001f, "Health drift in " + key);
            helper.assertTrue(p.getBbWidth() > 0 && p.getBbHeight() > 0, "Invalid dimensions in " + key);
            helper.assertTrue(!p.saveWithoutId(new CompoundTag()).getCompound("abilities").getBoolean("mayfly"),
                "Form flight persisted for " + key);
            helper.assertTrue(Morphs.change(p, null) == 1 && !p.getAbilities().mayfly, "Flight leak from " + key);
            helper.assertTrue(p.getMaxHealth() == maxHealth && Math.abs(p.getHealth() - 10) < 0.001f
                && p.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "Modifiers leaked from " + key);
        }
        helper.assertTrue(count >= 78, "Supported forms missing, checked " + count);
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void morph_preserves_sprint_and_potions(GameTestHelper helper) {
        var p = player(helper, "Turbina_", true);
        p.setPos(helper.absolutePos(net.minecraft.core.BlockPos.ZERO).getCenter().add(0, 20, 0));
        p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        var walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        var flight = p.getAbilities().getFlyingSpeed();
        p.setSprinting(true);
        var sprint = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(sprint > walk, "Sprint modifier missing");
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
        var boosted = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(boosted > sprint, "Speed effect missing");
        helper.assertTrue(Morphs.change(p, Morphs.find("blaze")) == 1, "Blaze accepted");
        helper.assertTrue(p.getAbilities().mayfly && p.getAbilities().getFlyingSpeed() == flight, "Blaze flight");
        helper.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == boosted, "Boost stays on blaze");
        helper.assertTrue(Morphs.change(p, Morphs.find("armadillo")) == 1, "Armadillo accepted");
        helper.assertTrue(!p.getAbilities().mayfly && p.getAttributeValue(Attributes.MOVEMENT_SPEED) == boosted,
            "Switch to armadillo keeps speed and removes form flight");
        p.removeEffect(MobEffects.MOVEMENT_SPEED);
        helper.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == sprint, "Sprint while morphed");
        p.setSprinting(false);
        helper.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == walk, "Walking while morphed");
        helper.assertTrue(Morphs.change(p, null) == 1 && p.getAttributeValue(Attributes.MOVEMENT_SPEED) == walk,
            "Walking after reset");
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void live_access_and_text(GameTestHelper helper) {
        var root = helper.getLevel().getServer().getCommands().getDispatcher().getRoot();
        var command = root.getChild("rnr").getChild("cameraman");
        var admin = player(helper, "Turbina_", true);
        var guest = player(helper, "other", false);
        helper.assertTrue(command.canUse(admin.createCommandSourceStack().withPermission(2)), "Admin can invite");
        helper.assertTrue(!command.canUse(player(helper, "AleKsAnDerXs", false).createCommandSourceStack().withPermission(4)), "Name alone denied");
        helper.assertTrue(!command.canUse(player(helper, "other", true).createCommandSourceStack().withPermission(4)), "Unlisted operator denied");
        helper.assertTrue(root.getChild("view").canUse(guest.createCommandSourceStack().withPermission(0)), "Public menu");
        var text = ru.rnr.funitems.live.LiveServer.clean("  Турнир\n\u00a7\u202e " + "A".repeat(70));
        helper.assertTrue(text.length() <= 48 && text.startsWith("Турнир ") && !text.contains("\u202e"), "Sanitized title");
        helper.succeed();
    }

    private static EquipmentEffect potion(String slot) {
        return new EquipmentEffect(slot, "potion", BuiltInRegistries.MOB_EFFECT.getKey(MobEffects.NIGHT_VISION.value()),
            2, 0, "add_value", 1);
    }
    private static ItemStack helmet(EquipmentEffect effect) {
        ItemStack stack = new ItemStack(Items.LEATHER_HELMET);
        stack.set(ModDataComponents.EQUIPMENT_EFFECTS.get(), List.of(effect));
        return stack;
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void live_component_updates_fire_equipment_event(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack worn = new ItemStack(Items.LEATHER_HELMET);
        player.setItemSlot(EquipmentSlot.HEAD, worn);
        player.doTick();
        worn.set(ModDataComponents.EQUIPMENT_EFFECTS.get(), List.of(potion("head")));
        player.doTick();
        var first = player.getEffect(MobEffects.NIGHT_VISION);
        helper.assertTrue(first != null && first.getAmplifier() == 1, "Component added in place triggers equipment event");

        worn.set(ModDataComponents.EQUIPMENT_EFFECTS.get(), List.of(potion("head")));
        worn.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Same effects"));
        player.doTick();
        helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION) == first, "Same effect values retain the original potion instance");

        worn.remove(ModDataComponents.EQUIPMENT_EFFECTS.get());
        player.doTick();
        helper.assertTrue(!player.hasEffect(MobEffects.NIGHT_VISION), "In-place removal clears the equipment potion");
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void end_respawn_preserves_buff_ownership(GameTestHelper helper) {
        ServerPlayer oldPlayer = player(helper);
        oldPlayer.setItemSlot(EquipmentSlot.HEAD, helmet(potion("head")));
        oldPlayer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
        EquipmentEffectManager.reconcile(oldPlayer);
        ServerPlayer replacement = player(helper);
        replacement.restoreFrom(oldPlayer, true);
        EquipmentEffectManager.respawn(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(replacement, true));
        helper.assertTrue(replacement.hasEffect(MobEffects.NIGHT_VISION), "Returning player retains helmet buff");
        replacement.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        EquipmentEffectManager.reconcile(replacement);
        helper.assertTrue(!replacement.hasEffect(MobEffects.NIGHT_VISION), "Unequipping removes the cloned equipment effect");
        helper.assertTrue(replacement.hasEffect(MobEffects.FIRE_RESISTANCE), "External effect survives clone and unequip");
        helper.succeed();
    }
    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void flight_follows_abilities_without_equipment_polling(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack stick = new ItemStack(Items.STICK);
        stick.set(ModDataComponents.EQUIPMENT_EFFECTS.get(), List.of(
            new EquipmentEffect("mainhand", "flight_speed", ResourceLocation.withDefaultNamespace("night_vision"), 1, 0, "add_value", 2)));
        player.setItemSlot(EquipmentSlot.MAINHAND, stick);
        EquipmentEffectManager.login(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
        float base = player.getAbilities().getFlyingSpeed();
        player.getAbilities().mayfly = true;
        player.onUpdateAbilities();
        helper.assertTrue(Math.abs(player.getAbilities().getFlyingSpeed() - base * 2) < .0001F, "Existing equipped effect applies when flight becomes available");
        player.onUpdateAbilities();
        helper.assertTrue(Math.abs(player.getAbilities().getFlyingSpeed() - base * 2) < .0001F, "Repeated ability updates do not stack");
        player.getAbilities().mayfly = false;
        player.onUpdateAbilities();
        helper.assertTrue(player.getAbilities().getFlyingSpeed() == base, "Revoking flight restores base speed");
        EquipmentEffectManager.clear(player);
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void potion_ownership(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemSlot(EquipmentSlot.HEAD, helmet(potion("head")));
        EquipmentEffectManager.reconcile(player);
        var own = player.getEffect(MobEffects.NIGHT_VISION);
        helper.assertTrue(own != null && own.isInfiniteDuration() && own.getAmplifier() == 1, "Worn helmet grants stable night vision");
        for (int i = 0; i < 20; i++) EquipmentEffectManager.reconcile(player);
        helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION) == own, "Unchanged gear does not reapply effects");
        var external = new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0);
        player.addEffect(external);
        helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION) == external, "External potion takes priority before vanilla merges");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        EquipmentEffectManager.reconcile(player);
        helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION) == external && external.getDuration() == 1200,
            "Removing helmet must not erase or shorten external potions");
        player.removeEffect(MobEffects.NIGHT_VISION);
        player.setItemSlot(EquipmentSlot.HEAD, helmet(potion("head")));
        EquipmentEffectManager.reconcile(player);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        EquipmentEffectManager.reconcile(player);
        helper.assertTrue(!player.hasEffect(MobEffects.NIGHT_VISION), "Our effect ends on removal");
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void persistence_and_slot_bounds(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack stack = helmet(potion("head"));
        ItemStack restored = ItemStack.parseOptional(player.registryAccess(), (CompoundTag) stack.save(player.registryAccess()));
        helper.assertTrue(restored.get(ModDataComponents.EQUIPMENT_EFFECTS.get()).equals(stack.get(ModDataComponents.EQUIPMENT_EFFECTS.get())),
            "Item component survives NBT save/load");
        player.setItemSlot(EquipmentSlot.MAINHAND, restored);
        EquipmentEffectManager.reconcile(player);
        helper.assertTrue(!player.hasEffect(MobEffects.NIGHT_VISION), "Head effect must not run in hand");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, restored);
        EquipmentEffectManager.reconcile(player);
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        var effects = saved.getList("active_effects", Tag.TAG_COMPOUND);
        helper.assertTrue(effects.stream().noneMatch(tag -> ((CompoundTag) tag).getString("id").equals("minecraft:night_vision")),
            "Temporary item effects are not persisted as permanent potion buffs");
        helper.assertTrue(effects.stream().anyMatch(tag -> ((CompoundTag) tag).getString("id").equals("minecraft:fire_resistance")),
            "External potions are persisted");
        EquipmentEffectManager.clear(player);
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void flight_and_attributes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getAbilities().mayfly = true;
        player.getAbilities().setFlyingSpeed(0.05F);
        float walk = player.getAbilities().getWalkingSpeed();
        double reach = player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
        ItemStack stick = new ItemStack(Items.STICK);
        stick.set(ModDataComponents.EQUIPMENT_EFFECTS.get(), List.of(
            new EquipmentEffect("mainhand", "flight_speed", ResourceLocation.withDefaultNamespace("night_vision"), 1, 0, "add_value", 3),
            new EquipmentEffect("mainhand", "attribute", BuiltInRegistries.ATTRIBUTE.getKey(Attributes.BLOCK_INTERACTION_RANGE.value()), 1, 8, "add_value", 1)));
        player.setItemSlot(EquipmentSlot.MAINHAND, stick);
        EquipmentEffectManager.reconcile(player);
        helper.assertTrue(Math.abs(player.getAbilities().getFlyingSpeed() - 0.15F) < 0.0001F, "Flight multiplier applied");
        helper.assertTrue(player.getAbilities().getWalkingSpeed() == walk, "Walking is unchanged");
        for (int i = 0; i < 30; i++) EquipmentEffectManager.reconcile(player);
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) - reach - 8) < 0.001,
            "Attribute reconciliations do not stack duplicates");
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        helper.assertTrue(Math.abs(saved.getCompound("abilities").getFloat("flySpeed") - 0.05F) < 0.0001F,
            "Save stores base flight speed, not multiplied speed");
        player.getAbilities().setFlyingSpeed(0.08F);
        EquipmentEffectManager.reconcile(player);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        EquipmentEffectManager.reconcile(player);
        helper.assertTrue(Math.abs(player.getAbilities().getFlyingSpeed() - 0.08F) < 0.0001F, "External flight changes survive unequipping");
        helper.assertTrue(player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) == reach, "Transient reach modifier removed");
        player.getAbilities().mayfly = false;
        player.setItemSlot(EquipmentSlot.MAINHAND, stick);
        EquipmentEffectManager.reconcile(player);
        helper.assertTrue(!player.getAbilities().mayfly, "Stick does not grant permission to fly");
        EquipmentEffectManager.clear(player);
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void mode_before_spawn_packet(GameTestHelper helper) {
        var setting = ModConfig.REMEMBER_GAME_MODE;
        boolean previous = setting.get();
        try {
            setting.set(false);
            ServerPlayer disabled = player(helper);
            CompoundTag saved = new CompoundTag();
            saved.putInt("playerGameType", GameType.CREATIVE.getId());
            var abilities = new CompoundTag();
            abilities.putBoolean("flying", true);
            saved.put("abilities", abilities);
            disabled.fallDistance = 5;
            disabled.loadGameTypes(saved);
            var forced = helper.getLevel().getServer().getForcedGameType();
            helper.assertTrue(disabled.gameMode.getGameModeForPlayer() == (forced == null ? GameType.CREATIVE : forced),
                "Disabled setting leaves vanilla mode selection in place");
            helper.assertTrue(disabled.fallDistance == 5 && !disabled.getAbilities().flying,
                "Disabled setting does not apply the mod's saved-flight restoration");

            setting.set(true);
            checkEnabledModeBeforeSpawn(helper);
        } finally {
            setting.set(previous);
        }
        helper.succeed();
    }

    private static void checkEnabledModeBeforeSpawn(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        CompoundTag data = new CompoundTag();
        CompoundTag abilities = new CompoundTag();
        abilities.putBoolean("flying", true);
        data.put("abilities", abilities);
        data.putInt("playerGameType", GameType.CREATIVE.getId());
        player.loadGameTypes(data);
        helper.assertTrue(player.createCommonSpawnInfo(helper.getLevel()).gameType() == GameType.CREATIVE,
            "First spawn info already contains creative, no late gamemode command");
        helper.assertTrue(player.getAbilities().flying && player.getAbilities().mayfly, "Creative flight restored before spawn");
        data.putInt("playerGameType", GameType.SPECTATOR.getId());
        player.loadGameTypes(data);
        helper.assertTrue(player.createCommonSpawnInfo(helper.getLevel()).gameType() == GameType.SPECTATOR && player.getAbilities().flying,
            "Spectator and flight restored before spawn");
        ServerPlayer newPlayer = player(helper);
        newPlayer.loadGameTypes(null);
        helper.assertTrue(newPlayer.gameMode.getGameModeForPlayer() == helper.getLevel().getServer().getDefaultGameType(),
            "First-time players retain server default mode");
    }
}
