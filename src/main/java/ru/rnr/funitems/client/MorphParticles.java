package ru.rnr.funitems.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.ParticleStatus;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.RandomSource;

final class MorphParticles {
    private static final RandomSource RANDOM = RandomSource.create();

    private static ParticleOptions effect(EntityType<?> type, int i) {
        if (type == null) return ParticleTypes.POOF;
        if (type == EntityType.BLAZE || type == EntityType.MAGMA_CUBE || type == EntityType.STRIDER)
            return i % 4 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME;
        if (type == EntityType.ENDERMAN || type == EntityType.ENDERMITE) return ParticleTypes.REVERSE_PORTAL;
        if (type == EntityType.WARDEN) return ParticleTypes.SCULK_SOUL;
        if (type == EntityType.WITHER_SKELETON || type == EntityType.VEX || type == EntityType.ALLAY)
            return ParticleTypes.SOUL_FIRE_FLAME;
        if (type == EntityType.SNOW_GOLEM || type == EntityType.POLAR_BEAR || type == EntityType.STRAY)
            return ParticleTypes.SNOWFLAKE;
        if (type == EntityType.CREEPER) return i % 3 == 0 ? ParticleTypes.SMOKE : ParticleTypes.HAPPY_VILLAGER;
        if (type == EntityType.SLIME) return ParticleTypes.ITEM_SLIME;
        if (type == EntityType.WITCH || type == EntityType.ILLUSIONER || type == EntityType.EVOKER)
            return ParticleTypes.WITCH;
        if (type == EntityType.IRON_GOLEM || type == EntityType.RAVAGER || type == EntityType.PILLAGER)
            return ParticleTypes.CRIT;
        if (type == EntityType.BEE || type == EntityType.MOOSHROOM || type == EntityType.VILLAGER)
            return ParticleTypes.HAPPY_VILLAGER;
        if (type == EntityType.GLOW_SQUID) return ParticleTypes.GLOW;
        if (type.getCategory() == net.minecraft.world.entity.MobCategory.WATER_CREATURE
            || type.getCategory() == net.minecraft.world.entity.MobCategory.WATER_AMBIENT
            || type.getCategory() == net.minecraft.world.entity.MobCategory.UNDERGROUND_WATER_CREATURE || type == EntityType.DROWNED || type == EntityType.TURTLE
            || type == EntityType.AXOLOTL || type == EntityType.GUARDIAN || type == EntityType.ELDER_GUARDIAN)
            return ParticleTypes.SPLASH;
        return type.getCategory().isFriendly() ? ParticleTypes.CLOUD : ParticleTypes.SMOKE;
    }

    static void play(Player player, EntityType<?> type) {
        var client = Minecraft.getInstance();
        var camera = client.gameRenderer.getMainCamera();
        var setting = client.options.particles().get();
        if (setting == ParticleStatus.MINIMAL || player.isInvisible() || player.isSpectator()
            || player.distanceToSqr(camera.getPosition()) > 32 * 32) return;
        boolean firstPerson = client.player == player && client.options.getCameraType().isFirstPerson();
        int count = setting == ParticleStatus.DECREASED || firstPerson ? 7 : 16;
        double radius = Math.clamp(player.getBbWidth() * .76, .38, 1.65);
        double height = player.getBbHeight();
        double phase = RANDOM.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double angle = phase + i * 2.4;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            double distance = radius * (.85 + RANDOM.nextDouble() * .44);
            double y = (.06 + .9 * (i + RANDOM.nextDouble()) / count) * height;
            if (firstPerson && Math.abs(y - player.getEyeHeight()) < .28) continue;
            var kind = effect(type, i);
            var particle = client.particleEngine.createParticle(kind, player.getX() + dx * distance,
                player.getY() + y, player.getZ() + dz * distance, 0, 0, 0);
            if (particle == null) continue;
            double speed = .006 + RANDOM.nextDouble() * .012;
            particle.setParticleSpeed(dx * speed, .012 + RANDOM.nextDouble() * .022, dz * speed);
            particle.setLifetime(7 + RANDOM.nextInt(6));
            particle.scale(.65F + RANDOM.nextFloat() * .35F);
        }
    }

    private MorphParticles() {}
}
