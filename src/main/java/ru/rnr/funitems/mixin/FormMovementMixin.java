package ru.rnr.funitems.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.morph.MorphState;

@Mixin(LivingEntity.class)
abstract class FormMovementMixin {
    @Inject(method = "onClimbable", at = @At("HEAD"), cancellable = true)
    private void rnr$climbWall(CallbackInfoReturnable<Boolean> result) {
        if ((Object) this instanceof Player player && player.horizontalCollision && !player.isSpectator()) {
            var form = MorphState.of(player);
            if (form == EntityType.SPIDER || form == EntityType.CAVE_SPIDER) result.setReturnValue(true);
        }
    }

    @Inject(method = "isSensitiveToWater", at = @At("HEAD"), cancellable = true)
    private void rnr$waterSensitivity(CallbackInfoReturnable<Boolean> result) {
        if ((Object) this instanceof Player player && !player.isSpectator()) {
            var form = MorphState.of(player);
            if (form == EntityType.ENDERMAN || form == EntityType.BLAZE) result.setReturnValue(true);
        }
    }
}
