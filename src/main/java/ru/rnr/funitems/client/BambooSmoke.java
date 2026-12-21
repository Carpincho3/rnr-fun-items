package ru.rnr.funitems.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.registry.ModItems;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class BambooSmoke {
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.getGameTime() % 10 != 0) return;
        int budget = 12; // At most 24 cosmetic particles/second across ALL visible wearers; no packets.
        Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
        for (Player player : mc.level.players()) {
            if (budget == 0) break;
            if (player.isInvisible() || player.isSleeping() || ru.rnr.funitems.morph.MorphState.of(player) != null || player.distanceToSqr(camera) > 24 * 24
                || !player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SMOKING_BAMBOO.get())) continue;
            Vec3 forward = Vec3.directionFromRotation(player.getXRot(), player.getYHeadRot());
            Vec3 right = Vec3.directionFromRotation(0, player.getYHeadRot() + 90);
            Vec3 up = right.cross(forward);
            Vec3 tip = player.getEyePosition().add(forward.scale(0.66)).add(right.scale(0.15)).subtract(up.scale(0.16));
            mc.level.addParticle(ParticleTypes.SMOKE, tip.x, tip.y, tip.z, 0, 0.012, 0);
            budget--;
        }
    }
    private BambooSmoke() {}
}
