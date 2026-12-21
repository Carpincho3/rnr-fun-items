package ru.rnr.funitems.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.client.live.LiveClient;

@Pseudo
@Mixin(targets = "snownee.jade.overlay.OverlayRenderer", remap = false)
abstract class LiveJadeMixin {
    @Inject(method = "shouldShow()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rnr$hideDuringBroadcast(CallbackInfoReturnable<Boolean> result) {
        if (LiveClient.watching()) result.setReturnValue(false);
    }
}
