package ru.rnr.funitems.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import ru.rnr.funitems.live.LiveServer;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem", remap = false)
abstract class LiveSableMixin {
    @ModifyExpressionValue(method = "shouldLoad(Lnet/minecraft/world/entity/player/Player;Lorg/joml/Vector3dc;)Z",
        at = @At(value = "INVOKE", target = "Lorg/joml/Vector3dc;distanceSquared(DDD)D"), require = 0)
    private double rnr$alsoTrackCamera(double distance, Player player, Vector3dc pos) {
        if (player instanceof ServerPlayer viewer) {
            var host = LiveServer.camera(viewer);
            if (host != null) return Math.min(distance, pos.distanceSquared(host.getX(), host.getY(), host.getZ()));
        }
        return distance;
    }
}
