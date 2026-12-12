package ru.rnr.funitems.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;

public final class LevitationWandItem extends Item {
    private static final int DURATION_TICKS = 60;
    private static final int COOLDOWN_TICKS = 100;

    public LevitationWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.FAIL;
        }
        if (!player.level().isClientSide) {
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, DURATION_TICKS, 1, false, true), player);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            player.level().playSound(null, target.blockPosition(), SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 0.7F, 1.25F);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rnr_fun_items.levitation_wand").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.rnr_fun_items.cooldown", COOLDOWN_TICKS / 20).withStyle(ChatFormatting.DARK_GRAY));
    }
}
