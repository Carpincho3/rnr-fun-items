package ru.rnr.funitems.mixin;

import java.util.List;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rnr.funitems.ModConfig;
import ru.rnr.funitems.live.LivePackets;
import ru.rnr.funitems.live.LiveServer;
import ru.rnr.funitems.live.LiveView;

@Mixin(ChunkMap.class)
abstract class LiveChunkMapMixin {
    @Shadow abstract int getPlayerViewDistance(ServerPlayer player);
    @Shadow private void markChunkPendingToSend(ServerPlayer player, ChunkPos pos) { throw new AssertionError(); }
    @Shadow private static void dropChunk(ServerPlayer player, ChunkPos pos) { throw new AssertionError(); }

    @Inject(method = "updateChunkTracking", at = @At("HEAD"), cancellable = true)
    private void rnr$subscribe(ServerPlayer player, CallbackInfo ci) {
        var host = LiveServer.camera(player);
        var old = player.getChunkTrackingView();
        if (host == null && !(old instanceof LiveView)) return;
        ci.cancel();
        int bodyRadius = getPlayerViewDistance(player);
        int radius = host == null ? 0 : Math.min(ModConfig.LIVE_DISTANCE.get(),
            Math.min(bodyRadius, getPlayerViewDistance(host)));
        var pos = player.chunkPosition();
        var remote = host == null ? pos : host.chunkPosition();
        if (old instanceof LiveView l && l.body().center().equals(pos) && l.body().viewDistance() == bodyRadius
            && l.camera().center().equals(remote) && l.camera().viewDistance() == radius) return;
        var body = new ChunkTrackingView.Positioned(pos, bodyRadius);
        ChunkTrackingView next = host == null ? body : new LiveView(body, new ChunkTrackingView.Positioned(remote, radius));
        LiveView.update(old, next, p -> dropChunk(player, p), () -> {
            player.connection.send(new ClientboundSetChunkCacheCenterPacket(pos.x, pos.z));
            PacketDistributor.sendToPlayer(player, new LivePackets.Notice(LivePackets.Event.AREA,
                LivePackets.NONE, List.of(), remote.x, remote.z, radius | (bodyRadius << 8), LivePackets.EMPTY));
        }, p -> markChunkPendingToSend(player, p));
        player.setChunkTrackingView(next);
        LiveServer.trackingChanged(player);
    }
}
