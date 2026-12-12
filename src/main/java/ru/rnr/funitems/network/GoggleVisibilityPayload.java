package ru.rnr.funitems.network;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import ru.rnr.funitems.RNRFunItems;

public record GoggleVisibilityPayload(UUID player, boolean hidden) implements CustomPacketPayload {
    public static final Type<GoggleVisibilityPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, "goggle_visibility"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GoggleVisibilityPayload> STREAM_CODEC = new StreamCodec<>() {
        public GoggleVisibilityPayload decode(RegistryFriendlyByteBuf buffer) {
            return new GoggleVisibilityPayload(buffer.readUUID(), buffer.readBoolean());
        }
        public void encode(RegistryFriendlyByteBuf buffer, GoggleVisibilityPayload payload) {
            buffer.writeUUID(payload.player); buffer.writeBoolean(payload.hidden);
        }
    };
    public Type<GoggleVisibilityPayload> type() { return TYPE; }
}
