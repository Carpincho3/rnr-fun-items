package ru.rnr.funitems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import ru.rnr.funitems.block.SilenceSignBlock;
import ru.rnr.funitems.registry.ModItems;

@GameTestHolder(RNRFunItems.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SilenceSignGameTests {
    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void attach_sign_to_jukebox(GameTestHelper helper) {
        var world = helper.getLevel();
        BlockPos jukebox = helper.absolutePos(new BlockPos(2, 3, 2));
        world.setBlockAndUpdate(jukebox, Blocks.JUKEBOX.defaultBlockState());
        var sign = (BlockItem) ModItems.SILENCE_SIGN.get();
        for (Direction face : Direction.values()) {
            BlockPos pos = jukebox.relative(face);
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            for (int step = 0; step < (face == Direction.UP ? 16 : 1); step++) {
                float yaw = step * 22.5F;
                var hit = new BlockHitResult(Vec3.atCenterOf(jukebox), face, jukebox, false);
                var context = new BlockPlaceContext(world, null, InteractionHand.MAIN_HAND, new ItemStack(sign), hit) {
                    @Override public float getRotation() { return yaw; }
                };
                boolean placed = sign.place(context).consumesAction();
                helper.assertTrue(placed == (face != Direction.DOWN), "Placement on " + face);
                if (!placed) continue;
                var state = world.getBlockState(pos);
                helper.assertTrue(state.is(sign.getBlock()), "Sign placed next to support");
                if (face == Direction.UP) {
                    helper.assertTrue(state.getValue(SilenceSignBlock.STANDING) &&
                        state.getValue(SilenceSignBlock.ROTATION) == step, "Standing yaw " + yaw);
                } else {
                    helper.assertTrue(!state.getValue(SilenceSignBlock.STANDING) &&
                        state.getValue(SilenceSignBlock.FACING) == face.getOpposite(), "Attachment against selected face");
                    var shape = state.getShape(world, pos);
                    double contact = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ?
                        shape.min(face.getAxis()) : 1 - shape.max(face.getAxis());
                    helper.assertTrue(contact == 0, "Back of sign touches jukebox");
                }
                world.setBlockAndUpdate(jukebox, Blocks.AIR.defaultBlockState());
                helper.assertTrue(world.getBlockState(pos).isAir(), "Sign detaches when support disappears");
                world.setBlockAndUpdate(jukebox, Blocks.JUKEBOX.defaultBlockState());
            }
        }
        helper.succeed();
    }
}
