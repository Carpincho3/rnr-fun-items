package ru.rnr.funitems.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.client.live.LiveClient;

@Mixin(LocalPlayer.class)
abstract class LivePlayerMixin {
    // Keep vanilla movement packets for gravity and damage knockback with a remote camera.
    @Inject(method = "isControlledCamera", at = @At("HEAD"), cancellable = true)
    private void rnr$physics(CallbackInfoReturnable<Boolean> ci) {
        if (LiveClient.watching()) ci.setReturnValue(true);
    }
}
