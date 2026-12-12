package ru.rnr.funitems.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Actual vanilla bamboo stalk model, uniformly reduced and attached to the mouth. */
public final class BambooModel {
    private static final BlockState STALK = Blocks.BAMBOO.defaultBlockState();
    private static final float SCALE = 0.42F;

    public void render(PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        // Head-local pixels: player's right is -X; face is z=-4, mouth near y=-2.
        pose.translate(-1.5F / 16F, -1.8F / 16F, -4.05F / 16F);
        pose.mulPose(Axis.YP.rotationDegrees(8));
        pose.mulPose(Axis.XP.rotationDegrees(5 - 90));
        pose.scale(SCALE, SCALE, SCALE);
        // The vanilla stalk's base is centred at (0.5, 0, 0.5).
        pose.translate(-0.5, 0, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(STALK, pose, buffers,
            light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
    }
}
