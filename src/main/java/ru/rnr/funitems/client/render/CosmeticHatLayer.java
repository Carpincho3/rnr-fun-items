package ru.rnr.funitems.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import ru.rnr.funitems.registry.ModItems;

public final class CosmeticHatLayer<T extends LivingEntity, M extends EntityModel<T> & HeadedModel> extends RenderLayer<T, M> {
    private static final RenderType GOLD = RenderType.entityCutoutNoCull(ResourceLocation.withDefaultNamespace("textures/block/gold_block.png"));
    private static final RenderType WOOL = RenderType.entityCutoutNoCull(ResourceLocation.withDefaultNamespace("textures/block/white_wool.png"));
    private final ModelPart halo;
    private final ModelPart[] cap = new ModelPart[4];
    private final ModelPart stem;
    private final ModelPart rotor;
    private final BambooModel bamboo = new BambooModel();
    private static final int[] CAP_COLORS = {0xFFE64E45, 0xFF4A97E0, 0xFFFFD34E, 0xFF67C05C};

    public CosmeticHatLayer(RenderLayerParent<T, M> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        // A head is eight pixels tall, its top is y=-8. Halo bottom is y=-12: a four-pixel gap.
        for (int i = 0; i < 8; i++) {
            mesh.getRoot().addOrReplaceChild("segment" + i,
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.25F, -0.4F, -5.5F, 4.5F, 0.8F, 1),
                PartPose.offsetAndRotation(0, -12.4F, 0, 0, (float) (i * Math.PI / 4), 0));
        }
        halo = LayerDefinition.create(mesh, 16, 16).bakeRoot();
        for (int i = 0; i < cap.length; i++) {
            cap[i] = box(i % 2 == 0 ? -4.4F : 0, -8.6F, i / 2 == 0 ? -4.4F : 0, 4.4F, 2.2F, 4.4F);
        }
        stem = box(-0.45F, -11.3F, -0.45F, 0.9F, 2.7F, 0.9F);
        MeshDefinition blades = new MeshDefinition();
        blades.getRoot().addOrReplaceChild("blades", CubeListBuilder.create().texOffs(0, 0)
            .addBox(-6, -0.3F, -0.7F, 12, 0.6F, 1.4F)
            .addBox(-0.7F, -0.31F, -6, 1.4F, 0.62F, 12), PartPose.ZERO);
        rotor = LayerDefinition.create(blades, 16, 16).bakeRoot();
    }

    private static ModelPart box(float x, float y, float z, float w, float h, float d) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float yaw, float pitch) {
        if (entity.isInvisible()) return;
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.HEAD);
        boolean isHalo = stack.is(ModItems.HALO.get());
        boolean isBamboo = stack.is(ModItems.SMOKING_BAMBOO.get());
        if (!isHalo && !isBamboo && !stack.is(ModItems.PROPELLER_HAT.get())) return;
        pose.pushPose();
        getParentModel().getHead().translateAndRotate(pose);
        if (isBamboo) {
            bamboo.render(pose, buffers, light);
        } else if (isHalo) {
            pose.translate(0, CosmeticAnimations.haloOffset(ageInTicks), 0);
            pose.mulPose(Axis.YP.rotationDegrees(CosmeticAnimations.haloRotation(ageInTicks)));
            halo.render(pose, buffers.getBuffer(GOLD), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFF1B0);
        } else {
            for (int i = 0; i < cap.length; i++) {
                cap[i].render(pose, buffers.getBuffer(WOOL), light, OverlayTexture.NO_OVERLAY, CAP_COLORS[i]);
            }
            stem.render(pose, buffers.getBuffer(GOLD), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            pose.translate(0, -11.6F / 16F, 0);
            pose.mulPose(Axis.YP.rotationDegrees((ageInTicks * 9F) % 360F));
            rotor.render(pose, buffers.getBuffer(WOOL), light, OverlayTexture.NO_OVERLAY, 0xFFFFD34E);
        }
        pose.popPose();
    }
}
