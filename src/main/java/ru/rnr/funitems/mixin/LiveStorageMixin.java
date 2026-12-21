package ru.rnr.funitems.mixin;

import net.minecraft.client.multiplayer.ClientChunkCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.client.live.RemoteChunks;

/** A second ring of references, not a second world. Vanilla still handles the entire
 * load/unload pipeline including light, Sodium, Sable and NeoForge chunk events. */
@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkCache$Storage")
abstract class LiveStorageMixin {
    @Unique private static final int RNR_SIDE = 21; // radius 8 plus vanilla border
    @Shadow @Final private int viewRange;
    @Unique private RemoteChunks rnr$owner;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
        target = "Ljava/util/concurrent/atomic/AtomicReferenceArray;<init>(I)V"), index = 0)
    private int rnr$reserve(int size) { return size + RNR_SIDE * RNR_SIDE; }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void rnr$bind(ClientChunkCache cache, int radius, CallbackInfo ci) {
        rnr$owner = (RemoteChunks)cache;
    }

    @Inject(method = "inRange", at = @At("HEAD"), cancellable = true)
    private void rnr$range(int x, int z, CallbackInfoReturnable<Boolean> ci) {
        var area = rnr$owner.rnr$area();
        if (area != null && area.remote(x, z)) ci.setReturnValue(true);
    }

    @Inject(method = "getIndex", at = @At("HEAD"), cancellable = true)
    private void rnr$index(int x, int z, CallbackInfoReturnable<Integer> ci) {
        var area = rnr$owner.rnr$area();
        if (area != null && area.remote(x, z))
            ci.setReturnValue(viewRange * viewRange + Math.floorMod(z, RNR_SIDE) * RNR_SIDE + Math.floorMod(x, RNR_SIDE));
    }
}
