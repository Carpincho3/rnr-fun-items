package ru.rnr.funitems.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class FieldSoundBarrierBlock extends SoundBarrierBlock {
    public static final MapCodec<FieldSoundBarrierBlock> CODEC = simpleCodec(FieldSoundBarrierBlock::new);

    public FieldSoundBarrierBlock(BlockBehaviour.Properties properties) {
        super(properties, false);
    }

    @Override
    protected MapCodec<? extends FieldSoundBarrierBlock> codec() {
        return CODEC;
    }
}
