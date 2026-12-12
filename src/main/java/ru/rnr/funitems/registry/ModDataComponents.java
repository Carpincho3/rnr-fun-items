package ru.rnr.funitems.registry;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.item.HeadTextData;
import ru.rnr.funitems.effect.EquipmentEffect;
import java.util.List;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RNRFunItems.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FILTER_MODE =
        COMPONENTS.registerComponentType("filter_mode", builder -> builder
            .persistent(Codec.intRange(0, 6))
            .networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModDataComponents() {
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HeadTextData>> HEAD_TEXT =
        COMPONENTS.registerComponentType("head_text", builder -> builder
            .persistent(HeadTextData.CODEC)
            .networkSynchronized(HeadTextData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<EquipmentEffect>>> EQUIPMENT_EFFECTS =
        COMPONENTS.registerComponentType("equipment_effects", builder -> builder
            .persistent(EquipmentEffect.LIST_CODEC).networkSynchronized(EquipmentEffect.STREAM_CODEC));
}
