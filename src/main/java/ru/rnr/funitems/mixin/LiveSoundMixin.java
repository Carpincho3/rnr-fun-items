package ru.rnr.funitems.mixin;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rnr.funitems.live.LiveServer;

@Mixin(PlayerList.class)
abstract class LiveSoundMixin {
    @Inject(method = "broadcast", at = @At("RETURN"))
    private void rnr$relay(Player except, double x, double y, double z, double radius, ResourceKey<Level> level,
                            Packet<?> packet, CallbackInfo ci) {
        if (packet instanceof ClientboundSoundPacket || packet instanceof ClientboundSoundEntityPacket)
            LiveServer.audio(except, x, y, z, radius * radius, level, packet);
    }
}
