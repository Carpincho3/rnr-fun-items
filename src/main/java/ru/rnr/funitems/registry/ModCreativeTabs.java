package ru.rnr.funitems.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.rnr.funitems.RNRFunItems;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RNRFunItems.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = CREATIVE_TABS.register("main", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rnr_fun_items"))
            .icon(() -> new ItemStack(ModItems.TAB_ICON.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.PEDESTAL.get());
                output.accept(ModItems.SOUND_BARRIER.get());
                output.accept(ModItems.SOUND_FIELD.get());
                output.accept(ModItems.DISCO_BALL.get());
                output.accept(ModItems.SILENCE_SIGN.get());
                output.accept(ModItems.FILTER_GLASSES.get());
                output.accept(ModItems.LEVITATION_WAND.get());
                output.accept(ModItems.HALO.get());
                output.accept(ModItems.PROPELLER_HAT.get());
                output.accept(ModItems.HEAD_SIGN.get());
                output.accept(ModItems.SMOKING_BAMBOO.get());
            })
            .build());

    private ModCreativeTabs() {
    }
}
