package ru.rnr.funitems.live;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import ru.rnr.funitems.RNRFunItems;

public final class LivePackets {
    public static final int WIDTH = 160, HEIGHT = 90, PIXELS = WIDTH * HEIGHT, MAX_STREAMS = 8;
    public static final UUID NONE = new UUID(0, 0);
    public static final byte[] EMPTY = new byte[0];

    public enum Action { START, STOP, CANCEL, WATCH, LEAVE, CLOSE, LIST, PICTURE }
    public enum Event { SETUP, MENU, UPDATE, WATCHING, END, HIT, CAPTURE, PREVIEW, AREA, STARTED }
    public record Row(UUID id, String name, String title, int viewers, long seconds) {}

    public record Request(Action action, UUID key, String title, byte[] pixels) implements CustomPacketPayload {
        public Request(Action action, UUID key) { this(action, key, "", EMPTY); }
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, "live_request"));
        public Type<Request> type() { return TYPE; }
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = new StreamCodec<>() {
            public Request decode(RegistryFriendlyByteBuf b) {
                var action = b.readEnum(Action.class);
                var key = b.readUUID();
                return new Request(action, key, action == Action.START ? b.readUtf(48) : "",
                    action == Action.PICTURE ? b.readByteArray(PIXELS) : EMPTY);
            }
            public void encode(RegistryFriendlyByteBuf b, Request r) {
                b.writeEnum(r.action);
                b.writeUUID(r.key);
                if (r.action == Action.START) b.writeUtf(r.title, 48);
                if (r.action == Action.PICTURE) b.writeByteArray(r.pixels);
            }
        };
    }

    public record Notice(Event event, UUID key, List<Row> rows, int x, int z, int radius, byte[] pixels) implements CustomPacketPayload {
        public Notice(Event event, UUID key, List<Row> rows) { this(event, key, rows, 0, 0, 0, EMPTY); }
        public Notice(Event event, UUID key) { this(event, key, List.of()); }
        public static final Type<Notice> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, "live_notice"));
        public Type<Notice> type() { return TYPE; }
        public static final StreamCodec<RegistryFriendlyByteBuf, Notice> CODEC = new StreamCodec<>() {
            public Notice decode(RegistryFriendlyByteBuf b) {
                var event = b.readEnum(Event.class);
                UUID key = b.readUUID();
                int count = b.readUnsignedByte();
                if (count > MAX_STREAMS) throw new IllegalArgumentException("Invalid broadcast count");
                var rows = new ArrayList<Row>(count);
                for (int i = 0; i < count; i++)
                    rows.add(new Row(b.readUUID(), b.readUtf(32), b.readUtf(80), b.readVarInt(), b.readVarLong()));
                return new Notice(event, key, rows, b.readInt(), b.readInt(), b.readVarInt(), b.readByteArray(PIXELS));
            }
            public void encode(RegistryFriendlyByteBuf b, Notice n) {
                b.writeEnum(n.event);
                b.writeUUID(n.key);
                b.writeByte(n.rows.size());
                for (var r : n.rows) {
                    b.writeUUID(r.id);
                    b.writeUtf(r.name, 32);
                    b.writeUtf(r.title, 80);
                    b.writeVarInt(r.viewers);
                    b.writeVarLong(r.seconds);
                }
                b.writeInt(n.x);
                b.writeInt(n.z);
                b.writeVarInt(n.radius);
                b.writeByteArray(n.pixels);
            }
        };
    }
    private LivePackets() {}
}
