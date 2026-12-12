package ru.rnr.funitems.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Plain text only: no JSON components, commands, URLs or client-supplied font resources. */
public record HeadTextData(String first, String second, String third, int font, int size, int color) {
    public static final int MAX_LINE_LENGTH = 24;
    public static final int FONT_COUNT = 4;
    // Preserve saved indices 0/1/2 (75/100/125%) and extend in 25% steps to 500%.
    public static final int MIN_SIZE_PERCENT = 75;
    public static final int MAX_SIZE_PERCENT = 500;
    public static final int SIZE_STEP_PERCENT = 25;
    public static final int SIZE_COUNT = (MAX_SIZE_PERCENT - MIN_SIZE_PERCENT) / SIZE_STEP_PERCENT + 1;
    public static final int COLOR_COUNT = 16;
    public static final HeadTextData EMPTY = new HeadTextData("", "", "", 0, 1, 15);
    private static final Codec<String> LINE_CODEC = Codec.string(0, MAX_LINE_LENGTH);
    public static final Codec<HeadTextData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        LINE_CODEC.fieldOf("first").forGetter(HeadTextData::first),
        LINE_CODEC.fieldOf("second").forGetter(HeadTextData::second),
        LINE_CODEC.fieldOf("third").forGetter(HeadTextData::third),
        Codec.intRange(0, FONT_COUNT - 1).fieldOf("font").forGetter(HeadTextData::font),
        Codec.intRange(0, SIZE_COUNT - 1).fieldOf("size").forGetter(HeadTextData::size),
        Codec.intRange(0, COLOR_COUNT - 1).fieldOf("color").forGetter(HeadTextData::color)
    ).apply(instance, HeadTextData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, HeadTextData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public HeadTextData decode(RegistryFriendlyByteBuf buffer) {
            return new HeadTextData(buffer.readUtf(MAX_LINE_LENGTH), buffer.readUtf(MAX_LINE_LENGTH),
                buffer.readUtf(MAX_LINE_LENGTH), buffer.readUnsignedByte(), buffer.readUnsignedByte(), buffer.readUnsignedByte());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, HeadTextData value) {
            buffer.writeUtf(value.first, MAX_LINE_LENGTH);
            buffer.writeUtf(value.second, MAX_LINE_LENGTH);
            buffer.writeUtf(value.third, MAX_LINE_LENGTH);
            buffer.writeByte(value.font);
            buffer.writeByte(value.size);
            buffer.writeByte(value.color);
        }
    };

    public HeadTextData {
        first = sanitizeLine(first);
        second = sanitizeLine(second);
        third = sanitizeLine(third);
        font = Math.clamp(font, 0, FONT_COUNT - 1);
        size = Math.clamp(size, 0, SIZE_COUNT - 1);
        color = Math.clamp(color, 0, COLOR_COUNT - 1);
    }

    public List<String> lines() {
        return List.of(first, second, third);
    }

    public static int sizePercent(int size) {
        return MIN_SIZE_PERCENT + Math.clamp(size, 0, SIZE_COUNT - 1) * SIZE_STEP_PERCENT;
    }

    public static String sanitizeLine(String input) {
        StringBuilder result = new StringBuilder(MAX_LINE_LENGTH);
        // Bound both output and work even when this constructor is used by another mod.
        for (int i = 0; i < Math.min(input.length(), MAX_LINE_LENGTH * 4);) {
            int cp = input.codePointAt(i);
            i += Character.charCount(cp);
            int type = Character.getType(cp);
            if (cp == 0xA7 || Character.isISOControl(cp) || type == Character.FORMAT
                || type == Character.SURROGATE || type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR) {
                continue;
            }
            if (result.length() + Character.charCount(cp) > MAX_LINE_LENGTH) {
                break;
            }
            result.appendCodePoint(cp);
        }
        return result.toString();
    }
}
