package ru.rnr.funitems;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import ru.rnr.funitems.registry.ModBlockEntities;
import ru.rnr.funitems.registry.ModBlocks;
import ru.rnr.funitems.registry.ModCreativeTabs;
import ru.rnr.funitems.registry.ModDataComponents;
import ru.rnr.funitems.registry.ModItems;

@Mod(RNRFunItems.MOD_ID)
public final class RNRFunItems {
    public static final String MOD_ID = "rnr_fun_items";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RNRFunItems(IEventBus modBus, ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, ModConfig.SPEC);
        modBus.addListener(ru.rnr.funitems.morph.Morphs::onConfigReload);
        ModDataComponents.COMPONENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModCreativeTabs.CREATIVE_TABS.register(modBus);
    }
}
