package ru.rnr.funitems.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import ru.rnr.funitems.RNRFunItems;

public record CycleFilterPayload() implements CustomPacketPayload {
    public static final Type<CycleFilterPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, "cycle_filter"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CycleFilterPayload> STREAM_CODEC =
        StreamCodec.unit(new CycleFilterPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
