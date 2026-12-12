package ru.rnr.funitems.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class SolidSoundBarrierBlock extends SoundBarrierBlock {
    public static final MapCodec<SolidSoundBarrierBlock> CODEC = simpleCodec(SolidSoundBarrierBlock::new);

    public SolidSoundBarrierBlock(BlockBehaviour.Properties properties) {
        super(properties, true);
    }

    @Override
    protected MapCodec<? extends SolidSoundBarrierBlock> codec() {
        return CODEC;
    }
}
