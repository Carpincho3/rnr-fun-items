package ru.rnr.funitems.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.network.GoggleVisibilityPayload;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID)
public final class GoggleVisibility {
    private static final String KEY = "rnr_hide_creative_goggles";
    public static boolean hidden(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);
    }
    public static void set(ServerPlayer player, boolean hidden) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putBoolean(KEY, hidden);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, packet(player));
    }
    private static GoggleVisibilityPayload packet(ServerPlayer player) {
        return new GoggleVisibilityPayload(player.getUUID(), hidden(player));
    }
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        // Only this cosmetic branch is self-service; keepInventory retains its level-2 permission.
        event.getDispatcher().register(Commands.literal("rnr").then(Commands.literal("goggles")
            .then(Commands.literal("hide").executes(ctx -> change(ctx.getSource(), true)))
            .then(Commands.literal("show").executes(ctx -> change(ctx.getSource(), false)))
            .then(Commands.literal("status").executes(ctx -> {
                boolean hidden = hidden(ctx.getSource().getPlayerOrException());
                ctx.getSource().sendSuccess(() -> Component.translatable(hidden
                    ? "message.rnr_fun_items.goggles_hidden" : "message.rnr_fun_items.goggles_shown"), false);
                return 1;
            }))));
    }
    private static int change(CommandSourceStack source, boolean hide) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (hidden(player) != hide) set(player, hide);
        source.sendSuccess(() -> Component.translatable(hide
            ? "message.rnr_fun_items.goggles_hidden" : "message.rnr_fun_items.goggles_shown"), false);
        return 1;
    }
    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer target)
            PacketDistributor.sendToPlayer(observer, packet(target));
    }
    @SubscribeEvent
    public static void stopTracking(PlayerEvent.StopTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer target)
            PacketDistributor.sendToPlayer(observer, new GoggleVisibilityPayload(target.getUUID(), false));
    }
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) PacketDistributor.sendToPlayer(player, packet(player));
    }
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, packet(player));
    }
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        CompoundTag persisted = event.getEntity().getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putBoolean(KEY, hidden(event.getOriginal()));
        event.getEntity().getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }
    private GoggleVisibility() {}
}
