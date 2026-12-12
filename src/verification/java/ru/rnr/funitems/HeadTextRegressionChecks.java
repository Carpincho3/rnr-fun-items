package ru.rnr.funitems;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import ru.rnr.funitems.item.HeadTextData;
import ru.rnr.funitems.network.HeadSignPayloads;
import ru.rnr.funitems.client.HeadTextAppearance;
import ru.rnr.funitems.client.render.CosmeticAnimations;

/** Dependency-free regression suite; launched by Gradle verifyHeadText, not packaged in the mod. */
public final class HeadTextRegressionChecks {
    private static int assertions;

    public static void main(String[] args) {
        checkEquipmentData();
        check(HeadTextData.sanitizeLine("а".repeat(200)).length() == 24, "Long Cyrillic input is bounded");
        check(HeadTextData.sanitizeLine("a\n\r\t\u00A7b\u202E\u200B").equals("ab"), "Controls and formatting are removed");
        check(HeadTextData.sanitizeLine("\uD800x\uDC00").equals("x"), "Unpaired surrogates are removed");
        String unicode = "🙂".repeat(13);
        check(HeadTextData.sanitizeLine(unicode).equals("🙂".repeat(12)), "Unicode truncation preserves complete codepoints");
        check(HeadTextData.sanitizeLine("Привет, мир!").equals("Привет, мир!"), "Cyrillic round-trip");
        HeadTextData clamped = new HeadTextData("", "", "", -5, 255, 255);
        check(clamped.font() == 0 && clamped.size() == HeadTextData.SIZE_COUNT - 1 && clamped.color() == 15,
            "Invalid styles cannot escape bounds");
        check(HeadTextData.sizePercent(0) == 75 && HeadTextData.sizePercent(1) == 100
            && HeadTextData.sizePercent(2) == 125, "Existing saved size indices retain their meanings");
        check(HeadTextData.sizePercent(HeadTextData.SIZE_COUNT - 1) == 500, "Largest size is 500 percent");
        check(HeadTextData.sizePercent(-100) == 75 && HeadTextData.sizePercent(999) == 500, "Size lookup is bounded");
        HeadTextData text = new HeadTextData("Нимб и табличка", "Вторая строка", "24".repeat(12), 3, 2, 6);
        var encoded = HeadTextData.CODEC.encodeStart(JsonOps.INSTANCE, text).getOrThrow();
        check(HeadTextData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow().equals(text), "Persistent codec round-trip");
        var invalid = encoded.deepCopy().getAsJsonObject();
        invalid.addProperty("first", "x".repeat(25));
        check(HeadTextData.CODEC.parse(JsonOps.INSTANCE, invalid).error().isPresent(), "Oversized persistent lines rejected");
        invalid = encoded.deepCopy().getAsJsonObject();
        invalid.addProperty("size", 999);
        check(HeadTextData.CODEC.parse(JsonOps.INSTANCE, invalid).error().isPresent(), "Oversized persistent sizes rejected");
        check(HeadTextData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).error().isPresent(), "Missing fields rejected");

        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            HeadTextData.STREAM_CODEC.encode(buffer, text);
            check(buffer.readableBytes() < 300, "Normal text packet is bounded");
            check(HeadTextData.STREAM_CODEC.decode(buffer).equals(text), "Text network round-trip");
            UUID token = UUID.randomUUID();
            var save = new HeadSignPayloads.Save(token, text);
            buffer.clear();
            HeadSignPayloads.Save.STREAM_CODEC.encode(buffer, save);
            check(HeadSignPayloads.Save.STREAM_CODEC.decode(buffer).equals(save), "Save packet round-trip");
            var open = new HeadSignPayloads.Open(token, text);
            buffer.clear();
            HeadSignPayloads.Open.STREAM_CODEC.encode(buffer, open);
            check(HeadSignPayloads.Open.STREAM_CODEC.decode(buffer).equals(open), "Open packet round-trip");
            var cancel = new HeadSignPayloads.Cancel(token);
            buffer.clear();
            HeadSignPayloads.Cancel.STREAM_CODEC.encode(buffer, cancel);
            check(HeadSignPayloads.Cancel.STREAM_CODEC.decode(buffer).equals(cancel), "Cancel packet round-trip");
            buffer.clear();
            buffer.writeUtf("x".repeat(25));
            boolean rejected = false;
            try { HeadTextData.STREAM_CODEC.decode(buffer); }
            catch (io.netty.handler.codec.DecoderException expected) { rejected = true; }
            check(rejected, "Oversized incoming strings rejected before allocation of an item");
            buffer.clear();
            buffer.writeUtf(""); buffer.writeUtf(""); buffer.writeUtf("");
            buffer.writeByte(255); buffer.writeByte(255); buffer.writeByte(255);
            var hostile = HeadTextData.STREAM_CODEC.decode(buffer);
            check(hostile.font() == 3 && hostile.size() == HeadTextData.SIZE_COUNT - 1 && hostile.color() == 15,
                "Hostile packet style values clamped");
            for (int i = 0; i < HeadTextData.SIZE_COUNT; i++) {
                HeadTextData sized = new HeadTextData("Размер", "500%", "🙂", 1, i, 15);
                var json = HeadTextData.CODEC.encodeStart(JsonOps.INSTANCE, sized).getOrThrow();
                check(HeadTextData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().equals(sized),
                    "Persistent round-trip for size " + HeadTextData.sizePercent(i));
                buffer.clear();
                HeadTextData.STREAM_CODEC.encode(buffer, sized);
                check(HeadTextData.STREAM_CODEC.decode(buffer).equals(sized),
                    "Network round-trip for size " + HeadTextData.sizePercent(i));
            }
        } finally {
            buffer.release();
        }
        int largestSize = HeadTextData.SIZE_COUNT - 1;
        for (int width : new int[]{0, 24, 168, 1024}) {
            float normal = HeadTextAppearance.worldScale(1, width);
            float large = HeadTextAppearance.worldScale(largestSize, width);
            check(Math.abs(large / normal - 5F) < 0.0001F, "500% is really five times 100% even for wide lines");
            check(large * width <= 15.001F, "World label width has a finite cap");
            float preview = HeadTextAppearance.previewScale(largestSize, width, 29, 296, 40);
            check(preview * width <= 296.001F && preview * 29 <= 40.001F, "Large preview fits width and height");
        }
        check(Math.abs(CosmeticAnimations.haloRotation(600) - 180F) < 0.0001F, "Halo takes sixty seconds to turn");
        check(Math.abs(CosmeticAnimations.haloRotation(1200)) < 0.0001F, "Rotation loops without an angular jump");
        check(CosmeticAnimations.haloRotation(20.5F) > CosmeticAnimations.haloRotation(20), "Rotation uses fractional ticks");
        check(Math.abs(CosmeticAnimations.haloOffset(25) - 0.02F) < 0.0001F, "Bob upper bound is tiny");
        check(Math.abs(CosmeticAnimations.haloOffset(75) + 0.02F) < 0.0001F, "Bob lower bound is tiny");
        check(Math.abs(CosmeticAnimations.haloOffset(0) - CosmeticAnimations.haloOffset(100)) < 0.0001F,
            "Bob loops smoothly every five seconds");
        System.out.println("Cosmetic/equipment data checks passed: " + assertions);
    }

    private static void checkEquipmentData() {
        var codec = ru.rnr.funitems.effect.EquipmentEffect.CODEC;
        var data = JsonParser.parseString("{\"slot\":\"head\",\"type\":\"potion\",\"id\":\"minecraft:night_vision\"}");
        var effect = codec.parse(JsonOps.INSTANCE, data).getOrThrow();
        check(effect.level() == 1, "Potion level defaults to one");
        for (String invalid : new String[]{
            "{\"slot\":\"inventory\",\"type\":\"potion\"}",
            "{\"slot\":\"head\",\"type\":\"command\"}",
            "{\"slot\":\"head\",\"type\":\"potion\",\"level\":255}",
            "{\"slot\":\"mainhand\",\"type\":\"flight_speed\",\"multiplier\":1000}",
            "{\"slot\":\"head\",\"type\":\"attribute\",\"amount\":100000}",
            "{\"slot\":\"head\",\"type\":\"attribute\",\"amount\":-1,\"operation\":\"add_multiplied_total\"}"}) {
            check(codec.parse(JsonOps.INSTANCE, JsonParser.parseString(invalid)).error().isPresent(), "Unsafe equipment data rejected: " + invalid);
        }
        var oversized = new com.google.gson.JsonArray();
        for (int i = 0; i < 9; i++) oversized.add(data.deepCopy());
        check(ru.rnr.funitems.effect.EquipmentEffect.LIST_CODEC.parse(JsonOps.INSTANCE, oversized).error().isPresent(),
            "More than eight passive effects rejected");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            var visibility = new ru.rnr.funitems.network.GoggleVisibilityPayload(UUID.randomUUID(), true);
            ru.rnr.funitems.network.GoggleVisibilityPayload.STREAM_CODEC.encode(buffer, visibility);
            check(buffer.readableBytes() == 17, "Cosmetic sync has fixed bounded payload");
            check(ru.rnr.funitems.network.GoggleVisibilityPayload.STREAM_CODEC.decode(buffer).equals(visibility),
                "Visibility payload preserves player identity and flag");
            buffer.clear();
            ru.rnr.funitems.effect.EquipmentEffect.STREAM_CODEC.encode(buffer, java.util.List.of(effect));
            check(ru.rnr.funitems.effect.EquipmentEffect.STREAM_CODEC.decode(buffer).equals(java.util.List.of(effect)),
                "Equipment properties survive client sync");
        } finally { buffer.release(); }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        assertions++;
    }
}
