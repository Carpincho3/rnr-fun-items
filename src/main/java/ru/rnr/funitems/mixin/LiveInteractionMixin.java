package ru.rnr.funitems.mixin;

import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rnr.funitems.live.LiveServer;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class LiveInteractionMixin {
    @Shadow public ServerPlayer player;
    @Shadow public abstract void ackBlockChangesUpTo(int sequence);
    // Inspect only on the game thread, after vanilla has scheduled the packet.
    private static final String THREAD = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";
    @Inject(method = "handleInteract", at = @At(value = "INVOKE", target = THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void rnr$noInteract(ServerboundInteractPacket packet, CallbackInfo ci) {
        if (LiveServer.camera(player) != null) ci.cancel();
    }
    @Inject(method = "handleUseItem", at = @At(value = "INVOKE", target = THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void rnr$noUse(ServerboundUseItemPacket packet, CallbackInfo ci) {
        if (LiveServer.camera(player) != null) { ackBlockChangesUpTo(packet.getSequence()); ci.cancel(); }
    }
    @Inject(method = "handleUseItemOn", at = @At(value = "INVOKE", target = THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void rnr$noPlace(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (LiveServer.camera(player) != null) { ackBlockChangesUpTo(packet.getSequence()); ci.cancel(); }
    }
    @Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void rnr$noAction(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (LiveServer.camera(player) != null) { ackBlockChangesUpTo(packet.getSequence()); ci.cancel(); }
    }
}
