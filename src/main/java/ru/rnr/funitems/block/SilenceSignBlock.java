package ru.rnr.funitems.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class SilenceSignBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SilenceSignBlock> CODEC = simpleCodec(SilenceSignBlock::new);
    public static final BooleanProperty STANDING = BooleanProperty.create("standing");
    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
    private static final VoxelShape[] STANDING_SHAPES = new VoxelShape[16];
    private static final VoxelShape NORTH = box(1, 2, 0, 15, 14, 2);
    private static final VoxelShape EAST = box(14, 2, 1, 16, 14, 15);
    private static final VoxelShape SOUTH = box(1, 2, 14, 15, 14, 16);
    private static final VoxelShape WEST = box(0, 2, 1, 2, 14, 15);

    static {
        VoxelShape post = box(7, 0, 7, 9, 4, 9);
        for (int i = 0; i < STANDING_SHAPES.length; i++) {
            double angle = i * Math.PI / 8;
            double cos = Math.abs(Math.cos(angle));
            double sin = Math.abs(Math.sin(angle));
            double dx = 7 * cos + sin, dz = 7 * sin + cos;
            STANDING_SHAPES[i] = Shapes.or(post, box(8 - dx, 4, 8 - dz, 8 + dx, 16, 8 + dz));
        }
    }

    public SilenceSignBlock(BlockBehaviour.Properties properties) {
        super(properties);
        // Existing worlds store facing towards the supporting block.
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
            .setValue(STANDING, false).setValue(ROTATION, 0));
    }

    @Override
    protected MapCodec<? extends SilenceSignBlock> codec() { return CODEC; }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face == Direction.DOWN) return null;
        BlockState state = face == Direction.UP
            ? defaultBlockState().setValue(STANDING, true).setValue(ROTATION, RotationSegment.convertToSegment(context.getRotation()))
            : defaultBlockState().setValue(FACING, face.getOpposite());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    private static Direction support(BlockState state) {
        return state.getValue(STANDING) ? Direction.DOWN : state.getValue(FACING);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(support(state))).isSolid();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (direction == support(state) && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(STANDING)) return STANDING_SHAPES[state.getValue(ROTATION)];
        return switch (state.getValue(FACING)) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            default -> WEST;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.getValue(STANDING) ? state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16))
            : state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.getValue(STANDING) ? state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16))
            : state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STANDING, ROTATION);
    }
}
