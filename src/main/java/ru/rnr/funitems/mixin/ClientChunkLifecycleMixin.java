package ru.rnr.funitems.mixin;

import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rnr.funitems.client.ClientAcousticIndex;

@Mixin(ClientChunkCache.class)
abstract class ClientChunkLifecycleMixin {
    @Shadow @Final private ClientLevel level;

    @Inject(method = "updateViewCenter", at = @At("RETURN"))
    private void rnr$pruneOutsideView(int x, int z, CallbackInfo callback) {
        ClientAcousticIndex.prune(level);
    }

    @Inject(method = "updateViewRadius", at = @At("RETURN"))
    private void rnr$pruneOutsideRadius(int distance, CallbackInfo callback) {
        ClientAcousticIndex.prune(level);
    }
}
