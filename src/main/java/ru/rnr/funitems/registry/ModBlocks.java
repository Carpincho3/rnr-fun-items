package ru.rnr.funitems.registry;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.block.DiscoBallBlock;
import ru.rnr.funitems.block.FieldSoundBarrierBlock;
import ru.rnr.funitems.block.PedestalBlock;
import ru.rnr.funitems.block.SilenceSignBlock;
import ru.rnr.funitems.block.SolidSoundBarrierBlock;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RNRFunItems.MOD_ID);

    public static final DeferredBlock<PedestalBlock> PEDESTAL = BLOCKS.registerBlock("pedestal", PedestalBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(2.5F, 6.0F)
            .sound(SoundType.DEEPSLATE).noOcclusion());

    public static final DeferredBlock<SolidSoundBarrierBlock> SOUND_BARRIER = BLOCKS.registerBlock("sound_barrier", SolidSoundBarrierBlock::new,
        barrierProperties());

    public static final DeferredBlock<FieldSoundBarrierBlock> SOUND_FIELD = BLOCKS.registerBlock("sound_field", FieldSoundBarrierBlock::new,
        barrierProperties());

    public static final DeferredBlock<DiscoBallBlock> DISCO_BALL = BLOCKS.registerBlock("disco_ball", DiscoBallBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(1.5F, 4.0F)
            .sound(SoundType.GLASS).noOcclusion().isRedstoneConductor((state, level, pos) -> false)
            .lightLevel(state -> state.getValue(DiscoBallBlock.POWERED) ? 4 : 0));

    public static final DeferredBlock<SilenceSignBlock> SILENCE_SIGN = BLOCKS.registerBlock("silence_sign", SilenceSignBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F, 2.0F)
            .sound(SoundType.WOOD).noOcclusion().isRedstoneConductor((state, level, pos) -> false));

    private static BlockBehaviour.Properties barrierProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(3.0F, 3_600_000.0F)
            .noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK)
            .isRedstoneConductor((state, level, pos) -> false);
    }

    private ModBlocks() {
    }
}
