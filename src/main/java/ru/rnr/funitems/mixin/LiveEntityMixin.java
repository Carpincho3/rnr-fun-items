package ru.rnr.funitems.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.rnr.funitems.live.LiveServer;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
abstract class LiveEntityMixin {
    // Preserve Sable's correction of entity position and vanilla tracking range checks.
    @ModifyExpressionValue(method = "updatePlayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;subtract(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 rnr$nearerOrigin(Vec3 delta, ServerPlayer player) {
        var camera = LiveServer.camera(player);
        if (camera == null) return delta;
        var remote = delta.add(camera.position().subtract(player.position()));
        return remote.horizontalDistanceSqr() < delta.horizontalDistanceSqr() ? remote : delta;
    }
}
