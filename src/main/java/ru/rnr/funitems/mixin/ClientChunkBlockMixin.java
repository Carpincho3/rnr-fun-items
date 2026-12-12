package ru.rnr.funitems.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.client.ClientAcousticIndex;

@Mixin(LevelChunk.class)
abstract class ClientChunkBlockMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void rnr$trackBlockChange(BlockPos pos, BlockState state, boolean moving, CallbackInfoReturnable<BlockState> callback) {
        BlockState old = callback.getReturnValue();
        if (old == null || old.getBlock() == state.getBlock()) return;
        LevelChunk chunk = (LevelChunk) (Object) this;
        if (chunk.getLevel() instanceof ClientLevel world) {
            ClientAcousticIndex.onBlockChanged(world, chunk, pos, old, state);
        }
    }
}
