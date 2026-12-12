package ru.rnr.funitems.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.block.DiscoBallBlock;
import ru.rnr.funitems.blockentity.DiscoBallBlockEntity;

public final class DiscoBallRenderer implements BlockEntityRenderer<DiscoBallBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
        RNRFunItems.MOD_ID, "textures/block/disco_ball.png");
    private static final float GOLDEN_RATIO = (1.0F + (float)Math.sqrt(5.0)) * 0.5F;
    private static final float[][] ICOSAHEDRON_VERTICES = {
        {-1, GOLDEN_RATIO, 0}, {1, GOLDEN_RATIO, 0}, {-1, -GOLDEN_RATIO, 0}, {1, -GOLDEN_RATIO, 0},
        {0, -1, GOLDEN_RATIO}, {0, 1, GOLDEN_RATIO}, {0, -1, -GOLDEN_RATIO}, {0, 1, -GOLDEN_RATIO},
        {GOLDEN_RATIO, 0, -1}, {GOLDEN_RATIO, 0, 1}, {-GOLDEN_RATIO, 0, -1}, {-GOLDEN_RATIO, 0, 1}
    };
    private static final int[][] ICOSAHEDRON_FACES = {
        {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
        {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
        {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
        {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
    };

    public DiscoBallRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DiscoBallBlockEntity ball, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        boolean powered = ball.getBlockState().getValue(DiscoBallBlock.POWERED);
        int light = powered ? LightTexture.FULL_BRIGHT : packedLight;
        float time = ball.getLevel() == null ? 0.0F : ball.getLevel().getGameTime() + partialTick;

        poseStack.pushPose();
        VertexConsumer body = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        addCuboid(body, poseStack.last(), 0.46F, 0.78F, 0.46F, 0.54F, 1.0F, 0.54F,
            powered ? 0xFFF4F4FF : 0xFFB8BBC4, light);
        poseStack.translate(0.5, 0.47, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(ball.clientAngle(powered, partialTick)));
        renderFacetedBall(body, poseStack.last(), time, powered, light);
        if (powered) {
            renderLightSectors(buffers.getBuffer(RenderType.lightning()), poseStack.last(), time);
        }
        poseStack.popPose();
    }

    private static void renderFacetedBall(VertexConsumer consumer, PoseStack.Pose pose, float time,
                                           boolean powered, int light) {
        float radius = 0.35F;
        for (int faceIndex = 0; faceIndex < ICOSAHEDRON_FACES.length; faceIndex++) {
            int[] face = ICOSAHEDRON_FACES[faceIndex];
            float[] a = normalizedVertex(face[0], radius);
            float[] b = normalizedVertex(face[1], radius);
            float[] c = normalizedVertex(face[2], radius);
            float[] normal = faceNormal(a, b, c);
            int color = powered
                ? hsvToArgb((time * 0.007F + faceIndex * 0.087F) % 1.0F, 0.62F, 1.0F)
                : (faceIndex % 3 == 0 ? 0xFFF2F4FA : faceIndex % 3 == 1 ? 0xFFB9BFCC : 0xFF858D9E);
            facetVertex(consumer, pose, a, normal, color, 0.08F, 0.92F, light);
            facetVertex(consumer, pose, b, normal, color, 0.92F, 0.92F, light);
            facetVertex(consumer, pose, c, normal, color, 0.50F, 0.08F, light);
            facetVertex(consumer, pose, c, normal, color, 0.50F, 0.08F, light);
        }
    }

    private static void renderLightSectors(VertexConsumer consumer, PoseStack.Pose pose, float time) {
        final int beamCount = 6;
        final int angularSteps = 5;
        final int radialSteps = 3;
        final float sectorHalfAngle = (float)Math.toRadians(8.0);
        final float[] elevationDegrees = {-34.0F, -17.0F, 8.0F, 27.0F, 42.0F, -5.0F};
        final float[] originHeights = {-0.18F, -0.10F, -0.03F, 0.05F, 0.13F, 0.20F};
        for (int beam = 0; beam < beamCount; beam++) {
            float azimuth = (float)(Math.PI * 2.0 * beam / beamCount);
            float centerElevation = (float)Math.toRadians(elevationDegrees[beam]);
            float originY = originHeights[beam];
            int rgb = hsvToArgb((time * 0.009F + beam / (float)beamCount) % 1.0F, 0.78F, 1.0F);
            for (int radial = 0; radial < radialSteps; radial++) {
                float r0 = 0.28F + radial * 1.42F;
                float r1 = radial == radialSteps - 1 ? 4.75F : r0 + 1.42F;
                int alpha0 = 34 - radial * 9;
                int alpha1 = radial == radialSteps - 1 ? 0 : alpha0 - 9;
                for (int step = 0; step < angularSteps; step++) {
                    float e0 = centerElevation - sectorHalfAngle + sectorHalfAngle * 2.0F * step / angularSteps;
                    float e1 = centerElevation - sectorHalfAngle + sectorHalfAngle * 2.0F * (step + 1) / angularSteps;
                    beamQuad(consumer, pose, azimuth, e0, e1, r0, r1, originY, rgb, alpha0, alpha1);
                }
            }

            float edgeWidth = (float)Math.toRadians(0.9);
            renderBrightEdge(consumer, pose, azimuth, centerElevation - sectorHalfAngle, edgeWidth, originY, rgb);
            renderBrightEdge(consumer, pose, azimuth, centerElevation + sectorHalfAngle - edgeWidth, edgeWidth, originY, rgb);
        }
    }

    private static void renderBrightEdge(VertexConsumer consumer, PoseStack.Pose pose, float azimuth,
                                         float elevation, float width, float originY, int rgb) {
        beamQuad(consumer, pose, azimuth, elevation, elevation + width, 0.25F, 2.5F, originY, rgb, 142, 78);
        beamQuad(consumer, pose, azimuth, elevation, elevation + width, 2.5F, 4.75F, originY, rgb, 78, 0);
    }

    private static void beamQuad(VertexConsumer consumer, PoseStack.Pose pose, float azimuth,
                                 float elevation0, float elevation1, float radius0, float radius1,
                                 float originY, int rgb, int alpha0, int alpha1) {
        beamVertex(consumer, pose, azimuth, elevation0, radius0, originY, rgb, alpha0);
        beamVertex(consumer, pose, azimuth, elevation1, radius0, originY, rgb, alpha0);
        beamVertex(consumer, pose, azimuth, elevation1, radius1, originY, rgb, alpha1);
        beamVertex(consumer, pose, azimuth, elevation0, radius1, originY, rgb, alpha1);
    }

    private static void beamVertex(VertexConsumer consumer, PoseStack.Pose pose, float azimuth, float elevation,
                                   float radius, float originY, int rgb, int alpha) {
        float horizontalRadius = (float)Math.cos(elevation) * radius;
        float x = (float)Math.cos(azimuth) * horizontalRadius;
        float z = (float)Math.sin(azimuth) * horizontalRadius;
        float y = originY + (float)Math.sin(elevation) * radius;
        int color = (alpha << 24) | (rgb & 0x00FFFFFF);
        consumer.addVertex(pose, x, y, z).setColor(color);
    }

    private static float[] normalizedVertex(int index, float radius) {
        float[] source = ICOSAHEDRON_VERTICES[index];
        float length = (float)Math.sqrt(source[0] * source[0] + source[1] * source[1] + source[2] * source[2]);
        return new float[]{source[0] * radius / length, source[1] * radius / length, source[2] * radius / length};
    }

    private static float[] faceNormal(float[] a, float[] b, float[] c) {
        float abx = b[0] - a[0];
        float aby = b[1] - a[1];
        float abz = b[2] - a[2];
        float acx = c[0] - a[0];
        float acy = c[1] - a[1];
        float acz = c[2] - a[2];
        float nx = aby * acz - abz * acy;
        float ny = abz * acx - abx * acz;
        float nz = abx * acy - aby * acx;
        float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
        return new float[]{nx / length, ny / length, nz / length};
    }

    private static void facetVertex(VertexConsumer consumer, PoseStack.Pose pose, float[] point, float[] normal,
                                    int color, float u, float v, int light) {
        consumer.addVertex(pose, point[0], point[1], point[2])
            .setColor(color)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, normal[0], normal[1], normal[2]);
    }

    private static void addCuboid(VertexConsumer consumer, PoseStack.Pose pose,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  int color, int light) {
        face(consumer, pose, color, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(consumer, pose, color, light, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(consumer, pose, color, light, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        face(consumer, pose, color, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(consumer, pose, color, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(consumer, pose, color, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void face(VertexConsumer consumer, PoseStack.Pose pose, int color, int light,
                             float nx, float ny, float nz, float... xyz) {
        for (int i = 0; i < 4; i++) {
            consumer.addVertex(pose, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2])
                .setColor(color).setUv((i == 1 || i == 2) ? 1 : 0, i >= 2 ? 0 : 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    private static int hsvToArgb(float hue, float saturation, float value) {
        float h = (hue - (float)Math.floor(hue)) * 6.0F;
        int sector = (int)h;
        float f = h - sector;
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - saturation * f);
        float t = value * (1.0F - saturation * (1.0F - f));
        float r;
        float g;
        float b;
        switch (sector) {
            case 0 -> { r = value; g = t; b = p; }
            case 1 -> { r = q; g = value; b = p; }
            case 2 -> { r = p; g = value; b = t; }
            case 3 -> { r = p; g = q; b = value; }
            case 4 -> { r = t; g = p; b = value; }
            default -> { r = value; g = p; b = q; }
        }
        return 0xFF000000 | ((int)(r * 255.0F) << 16) | ((int)(g * 255.0F) << 8) | (int)(b * 255.0F);
    }

    @Override
    public AABB getRenderBoundingBox(DiscoBallBlockEntity ball) {
        return new AABB(ball.getBlockPos()).inflate(5.0);
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
