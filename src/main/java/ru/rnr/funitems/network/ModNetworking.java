package ru.rnr.funitems.network;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.live.LivePackets;
import ru.rnr.funitems.live.LiveServer;
import ru.rnr.funitems.client.ClientPayloadHandler;
import ru.rnr.funitems.item.FilterGlassesItem;
import ru.rnr.funitems.item.FilterMode;
import ru.rnr.funitems.registry.ModItems;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetworking {
    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("6");
        registrar.playToClient(LivePackets.Notice.TYPE, LivePackets.Notice.CODEC,
            (payload, context) -> ru.rnr.funitems.client.live.LiveClient.receive(payload));
        registrar.playToServer(LivePackets.Request.TYPE, LivePackets.Request.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) LiveServer.handle(player, payload);
        });
        registrar.playToClient(MorphPayload.TYPE, MorphPayload.CODEC,
            (payload, context) -> ru.rnr.funitems.client.ClientMorphs.receive(payload));
        registrar.playToClient(GoggleVisibilityPayload.TYPE, GoggleVisibilityPayload.STREAM_CODEC,
            (payload, context) -> ru.rnr.funitems.client.ClientGoggleVisibility.receive(payload));
        registrar.playToServer(CycleFilterPayload.TYPE, CycleFilterPayload.STREAM_CODEC, ModNetworking::handleCycleFilter);
        registrar.playToClient(HeadSignPayloads.Open.TYPE, HeadSignPayloads.Open.STREAM_CODEC,
            (payload, context) -> ClientPayloadHandler.openHeadSign(payload));
        registrar.playToServer(HeadSignPayloads.Save.TYPE, HeadSignPayloads.Save.STREAM_CODEC, HeadSignEditing::save);
        registrar.playToServer(HeadSignPayloads.Cancel.TYPE, HeadSignPayloads.Cancel.STREAM_CODEC, HeadSignEditing::cancel);
    }

    private static void handleCycleFilter(CycleFilterPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack glasses = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!glasses.is(ModItems.FILTER_GLASSES.get())) {
            player.displayClientMessage(Component.translatable("message.rnr_fun_items.no_glasses"), true);
            return;
        }
        FilterMode mode = FilterGlassesItem.cycleMode(glasses);
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("message.rnr_fun_items.filter_changed", mode.displayName()), true);
    }

    private ModNetworking() {
    }
}
