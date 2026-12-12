package ru.rnr.funitems.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.registry.ModItems;

@OnlyIn(Dist.CLIENT)
public final class BarrierMarkerRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
        RNRFunItems.MOD_ID, "textures/misc/sound_barrier_marker.png");
    private static final int RANGE = 50;
    private static final double RANGE_SQR = RANGE * RANGE;

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || !isHoldingBarrier(minecraft)
            || ClientAcousticIndex.isEmpty(minecraft.level)) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();
        RenderType renderType = RenderType.entityCutoutNoCull(TEXTURE);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(renderType);
        PoseStack poseStack = event.getPoseStack();

        ClientAcousticIndex.forNearbyBarriers(minecraft.level, minecraft.player.position(), RANGE, packed -> {
            BlockPos pos = BlockPos.of(packed);
            Vec3 center = Vec3.atCenterOf(pos);
            if (center.distanceToSqr(minecraft.player.position()) > RANGE_SQR
                || !event.getFrustum().isVisible(AABB.ofSize(center, 0.75, 0.75, 0.75))) {
                return;
            }
            poseStack.pushPose();
            poseStack.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
            poseStack.mulPose(event.getCamera().rotation());
            poseStack.scale(0.45F, -0.45F, 0.45F);
            addQuad(consumer, poseStack.last());
            poseStack.popPose();
        });
        buffers.endBatch(renderType);
    }

    private static boolean isHoldingBarrier(Minecraft minecraft) {
        return minecraft.player.getMainHandItem().is(ModItems.SOUND_BARRIER.get())
            || minecraft.player.getMainHandItem().is(ModItems.SOUND_FIELD.get())
            || minecraft.player.getOffhandItem().is(ModItems.SOUND_BARRIER.get())
            || minecraft.player.getOffhandItem().is(ModItems.SOUND_FIELD.get());
    }

    private static void addQuad(VertexConsumer consumer, PoseStack.Pose pose) {
        vertex(consumer, pose, -0.5F, -0.5F, 0.0F, 0.0F, 1.0F);
        vertex(consumer, pose, 0.5F, -0.5F, 0.0F, 1.0F, 1.0F);
        vertex(consumer, pose, 0.5F, 0.5F, 0.0F, 1.0F, 0.0F);
        vertex(consumer, pose, -0.5F, 0.5F, 0.0F, 0.0F, 0.0F);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z)
            .setColor(255, 255, 255, 220)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    private BarrierMarkerRenderer() {
    }
}
