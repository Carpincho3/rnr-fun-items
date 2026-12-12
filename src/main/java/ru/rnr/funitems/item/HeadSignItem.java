package ru.rnr.funitems.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import ru.rnr.funitems.network.HeadSignEditing;
import ru.rnr.funitems.registry.ModDataComponents;

public final class HeadSignItem extends CosmeticHatItem {
    public HeadSignItem(Properties properties) {
        super(properties);
    }

    public static HeadTextData text(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.HEAD_TEXT.get(), HeadTextData.EMPTY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }
        if (player instanceof ServerPlayer serverPlayer && !player.isSpectator()) {
            HeadSignEditing.open(serverPlayer, hand);
            player.getCooldowns().addCooldown(this, 5);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rnr_fun_items.head_sign_edit").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.rnr_fun_items.head_sign_equip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.rnr_fun_items.head_sign_limit").withStyle(ChatFormatting.DARK_GRAY));
        for (String line : text(stack).lines()) {
            if (!line.isBlank()) {
                tooltip.add(Component.literal(line).withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
