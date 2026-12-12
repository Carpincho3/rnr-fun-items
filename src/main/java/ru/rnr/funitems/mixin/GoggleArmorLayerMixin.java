package ru.rnr.funitems.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rnr.funitems.client.ClientGoggleVisibility;

/** Optional third-party target; common/server classes never reference CreateGoggles. */
@Pseudo
@Mixin(targets = "com.robocraft999.creategoggles.item.goggle.GoggleArmorLayer", remap = false)
abstract class GoggleArmorLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"), cancellable = true, require = 0)
    private void rnr$hideAutomatic(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity,
        float a, float b, float c, float d, float e, float f, CallbackInfo callback) {
        if (ClientGoggleVisibility.hideAutomatic(entity)) callback.cancel();
    }
}
