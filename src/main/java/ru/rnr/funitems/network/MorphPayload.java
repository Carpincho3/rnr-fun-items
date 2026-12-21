package ru.rnr.funitems.network;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import ru.rnr.funitems.RNRFunItems;

public record MorphPayload(UUID player, String form, boolean showName, boolean animate) implements CustomPacketPayload {
    public static final Type<MorphPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, "morph"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MorphPayload> CODEC = new StreamCodec<>() {
        public MorphPayload decode(RegistryFriendlyByteBuf buf) {
            return new MorphPayload(buf.readUUID(), buf.readUtf(48), buf.readBoolean(), buf.readBoolean());
        }
        public void encode(RegistryFriendlyByteBuf buf, MorphPayload message) {
            buf.writeUUID(message.player);
            buf.writeUtf(message.form, 48);
            buf.writeBoolean(message.showName);
            buf.writeBoolean(message.animate);
        }
    };
    public Type<MorphPayload> type() { return TYPE; }
}
