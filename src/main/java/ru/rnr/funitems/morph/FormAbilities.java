package ru.rnr.funitems.morph;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import ru.rnr.funitems.RNRFunItems;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID)
public final class FormAbilities {
    private static final Map<UUID, Long> NEXT_USE = new HashMap<>();

    static int use(ServerPlayer player) {
        var type = MorphState.of(player);
        if (type == null || !Morphs.allowed(player) || !player.isAlive() || player.isSpectator()) return 0;
        var level = player.serverLevel();
        long now = level.getGameTime();
        if (now < NEXT_USE.getOrDefault(player.getUUID(), 0L)) {
            player.displayClientMessage(Component.literal("Способность восстанавливается"), true);
            return 0;
        }
        int delay = 20;
        if (type == EntityType.SKELETON || type == EntityType.STRAY || type == EntityType.BOGGED || type == EntityType.PILLAGER) {
            var arrow = new Arrow(level, player, Items.ARROW.getDefaultInstance(), null);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.6F, 1);
            if (type == EntityType.STRAY) arrow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600));
            if (type == EntityType.BOGGED) arrow.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
            if (!level.addFreshEntity(arrow)) return 0;
            level.playSound(null, player.blockPosition(), SoundEvents.SKELETON_SHOOT, player.getSoundSource(), 1, 1);
        } else if (type == EntityType.SNOW_GOLEM) {
            var ball = new Snowball(level, player);
            ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.6F, 1);
            if (!level.addFreshEntity(ball)) return 0;
            delay = 10;
        } else if (type == EntityType.BLAZE) {
            var fire = new SmallFireball(level, player, player.getLookAngle());
            fire.setPos(player.getEyePosition().add(player.getLookAngle().scale(0.5)));
            if (!level.addFreshEntity(fire)) return 0;
            delay = 35;
        } else if (type == EntityType.CREEPER) {
            level.explode(player, player.getX(), player.getY(), player.getZ(), 3, Level.ExplosionInteraction.NONE);
            delay = 160;
        } else if (type == EntityType.ENDERMAN) {
            var hit = player.pick(24, 1, false);
            var pos = hit.getLocation().subtract(player.getLookAngle().scale(0.5));
            if (hit.getType() == HitResult.Type.MISS || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(pos))
                || !level.getWorldBorder().isWithinBounds(net.minecraft.core.BlockPos.containing(pos))
                || !player.randomTeleport(pos.x, pos.y + 1, pos.z, true)) {
                player.displayClientMessage(Component.literal("Выбери свободное место в пределах 24 блоков"), true);
                return 0;
            }
            player.resetFallDistance();
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, player.getSoundSource(), 1, 1);
            delay = 40;
        } else {
            player.displayClientMessage(Component.literal("У этой формы нет активной способности"), true);
            return 0;
        }
        NEXT_USE.put(player.getUUID(), now + delay);
        return 1;
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Player target) || target.isSpectator() || !target.isAlive()) return;
        var form = MorphState.of(target);
        if (form != EntityType.COW && form != EntityType.MOOSHROOM) return;
        var held = event.getItemStack();
        var player = event.getEntity();
        if (player.isSpectator()) return;
        boolean soup = form == EntityType.MOOSHROOM && held.is(Items.BOWL);
        if (!soup && !held.is(Items.BUCKET)) return;
        if (!player.level().isClientSide) {
            var result = (soup ? Items.MUSHROOM_STEW : Items.MILK_BUCKET).getDefaultInstance();
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(held, player, result));
            player.level().playSound(null, target.blockPosition(), SoundEvents.COW_MILK, player.getSoundSource(), 1, 1);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void breathe(LivingBreatheEvent event) {
        if (event.canBreathe() || !(event.getEntity() instanceof Player player)) return;
        var form = MorphState.of(player);
        if (form != null && form.is(EntityTypeTags.CAN_BREATHE_UNDER_WATER)) {
            event.setCanBreathe(true);
            event.setRefillAirAmount(4);
        }
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var form = MorphState.of(player);
        if (form == null) return;
        if (form.fireImmune() && event.getSource().is(DamageTypeTags.IS_FIRE)
            || form.is(EntityTypeTags.FALL_DAMAGE_IMMUNE) && event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void melee(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getSource().getDirectEntity() instanceof ServerPlayer player)
            || !player.getMainHandItem().isEmpty()) return;
        var type = MorphState.of(player);
        if (type == EntityType.CAVE_SPIDER) event.getEntity().addEffect(new MobEffectInstance(MobEffects.POISON, 140), player);
        if (type == EntityType.WITHER_SKELETON) event.getEntity().addEffect(new MobEffectInstance(MobEffects.WITHER, 200), player);
        if (type == EntityType.HUSK) event.getEntity().addEffect(new MobEffectInstance(MobEffects.HUNGER, 140), player);
        if (type == EntityType.IRON_GOLEM) {
            event.getEntity().push(0, 0.4, 0);
            event.getEntity().hurtMarked = true;
        }
    }

    static void clear(ServerPlayer player) { NEXT_USE.remove(player.getUUID()); }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) { NEXT_USE.clear(); }
    private FormAbilities() {}
}
