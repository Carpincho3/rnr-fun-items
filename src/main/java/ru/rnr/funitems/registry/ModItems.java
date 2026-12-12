package ru.rnr.funitems.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.item.FilterGlassesItem;
import ru.rnr.funitems.item.LevitationWandItem;
import ru.rnr.funitems.item.CosmeticHatItem;
import ru.rnr.funitems.item.HeadSignItem;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RNRFunItems.MOD_ID);

    public static final DeferredItem<Item> TAB_ICON = ITEMS.registerSimpleItem("tab_icon", new Item.Properties());

    public static final DeferredItem<BlockItem> PEDESTAL = ITEMS.registerSimpleBlockItem(ModBlocks.PEDESTAL);
    public static final DeferredItem<BlockItem> SOUND_BARRIER = ITEMS.registerSimpleBlockItem(ModBlocks.SOUND_BARRIER,
        new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> SOUND_FIELD = ITEMS.registerSimpleBlockItem(ModBlocks.SOUND_FIELD,
        new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> DISCO_BALL = ITEMS.registerSimpleBlockItem(ModBlocks.DISCO_BALL);
    public static final DeferredItem<BlockItem> SILENCE_SIGN = ITEMS.registerSimpleBlockItem(ModBlocks.SILENCE_SIGN);

    public static final DeferredItem<FilterGlassesItem> FILTER_GLASSES = ITEMS.registerItem("filter_glasses", FilterGlassesItem::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    public static final DeferredItem<LevitationWandItem> LEVITATION_WAND = ITEMS.registerItem("levitation_wand", LevitationWandItem::new,
        new Item.Properties().stacksTo(1).durability(256).rarity(Rarity.UNCOMMON));

    private ModItems() {
    }

    public static final DeferredItem<CosmeticHatItem> HALO = ITEMS.registerItem("halo", CosmeticHatItem::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final DeferredItem<CosmeticHatItem> SMOKING_BAMBOO = ITEMS.registerItem("smoking_bamboo", CosmeticHatItem::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<CosmeticHatItem> PROPELLER_HAT = ITEMS.registerItem("propeller_hat", CosmeticHatItem::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<HeadSignItem> HEAD_SIGN = ITEMS.registerItem("head_sign", HeadSignItem::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
}
