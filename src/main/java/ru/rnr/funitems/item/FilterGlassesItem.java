package ru.rnr.funitems.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import ru.rnr.funitems.registry.ModDataComponents;

public final class FilterGlassesItem extends Item implements Equipable {
    public FilterGlassesItem(Properties properties) {
        super(properties);
    }

    public static FilterMode getMode(ItemStack stack) {
        return FilterMode.byId(stack.getOrDefault(ModDataComponents.FILTER_MODE.get(), 0));
    }

    public static FilterMode cycleMode(ItemStack stack) {
        FilterMode next = getMode(stack).next();
        stack.set(ModDataComponents.FILTER_MODE.get(), next.id());
        return next;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rnr_fun_items.filter", getMode(stack).displayName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.rnr_fun_items.filter_key").withStyle(ChatFormatting.DARK_GRAY));
    }
}
