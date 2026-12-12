package ru.rnr.funitems.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import ru.rnr.funitems.block.PedestalBlock;
import ru.rnr.funitems.blockentity.PedestalBlockEntity;

public final class PedestalRenderer implements BlockEntityRenderer<PedestalBlockEntity> {
    private static final float SURFACE_Y = 12F / 16F;
    private static final float GAP = 1F / 16F;
    private static final float DISPLAY_SCALE = 1.3F;
    private final ItemRenderer itemRenderer;

    public PedestalRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(PedestalBlockEntity pedestal, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (pedestal.getDisplayedItem().isEmpty()) {
            return;
        }
        boolean rotating = !pedestal.getBlockState().getValue(PedestalBlock.POWERED);
        var stack = pedestal.getDisplayedItem();
        var model = itemRenderer.getModel(stack, pedestal.getLevel(), null, 0);
        var ground = model.getTransforms().getTransform(ItemDisplayContext.GROUND);
        // Anchor the model above the slab and cancel the built-in dropped-item hover offset.
        float centerY = SURFACE_Y + GAP + DISPLAY_SCALE * (ground.scale.y() * 0.5F - ground.translation.y());
        poseStack.pushPose();
        poseStack.translate(0.5, centerY, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(pedestal.clientAngle(rotating, partialTick)));
        poseStack.scale(DISPLAY_SCALE, DISPLAY_SCALE, DISPLAY_SCALE);
        int light = pedestal.isGlowing() ? LightTexture.FULL_BRIGHT : packedLight;
        itemRenderer.render(stack, ItemDisplayContext.GROUND, false, poseStack, buffers, light,
            OverlayTexture.NO_OVERLAY, model);
        poseStack.popPose();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
