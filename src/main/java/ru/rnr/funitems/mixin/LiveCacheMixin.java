package ru.rnr.funitems.mixin;

import net.minecraft.client.multiplayer.ClientChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rnr.funitems.client.live.RemoteChunks;

@Mixin(ClientChunkCache.class)
abstract class LiveCacheMixin implements RemoteChunks {
    @Unique private volatile Area rnr$active;
    @Unique private int rnr$bodyX, rnr$bodyZ;

    @Inject(method = "updateViewCenter", at = @At("HEAD"))
    private void rnr$center(int x, int z, CallbackInfo ci) { rnr$bodyX = x; rnr$bodyZ = z; }

    public Area rnr$area() { return rnr$active; }
    public void rnr$remote(int x, int z, int packed) {
        int radius = packed & 255;
        rnr$active = radius == 0 ? null : new Area(rnr$bodyX, rnr$bodyZ, packed >>> 8, x, z, Math.min(8, radius));
    }
}
