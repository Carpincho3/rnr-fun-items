package ru.rnr.funitems.network;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.item.HeadTextData;

public final class HeadSignPayloads {
    public record Open(UUID token, HeadTextData text) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(id("open_head_sign"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> STREAM_CODEC = new StreamCodec<>() {
            public Open decode(RegistryFriendlyByteBuf buffer) {
                return new Open(buffer.readUUID(), HeadTextData.STREAM_CODEC.decode(buffer));
            }

            public void encode(RegistryFriendlyByteBuf buffer, Open payload) {
                buffer.writeUUID(payload.token);
                HeadTextData.STREAM_CODEC.encode(buffer, payload.text);
            }
        };

        public Type<Open> type() { return TYPE; }
    }

    public record Save(UUID token, HeadTextData text) implements CustomPacketPayload {
        public static final Type<Save> TYPE = new Type<>(id("save_head_sign"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Save> STREAM_CODEC = new StreamCodec<>() {
            public Save decode(RegistryFriendlyByteBuf buffer) {
                return new Save(buffer.readUUID(), HeadTextData.STREAM_CODEC.decode(buffer));
            }

            public void encode(RegistryFriendlyByteBuf buffer, Save payload) {
                buffer.writeUUID(payload.token);
                HeadTextData.STREAM_CODEC.encode(buffer, payload.text);
            }
        };

        public Type<Save> type() { return TYPE; }
    }

    public record Cancel(UUID token) implements CustomPacketPayload {
        public static final Type<Cancel> TYPE = new Type<>(id("cancel_head_sign"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cancel> STREAM_CODEC = new StreamCodec<>() {
            public Cancel decode(RegistryFriendlyByteBuf buffer) { return new Cancel(buffer.readUUID()); }
            public void encode(RegistryFriendlyByteBuf buffer, Cancel payload) { buffer.writeUUID(payload.token); }
        };

        public Type<Cancel> type() { return TYPE; }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, path);
    }

    private HeadSignPayloads() {}
}
