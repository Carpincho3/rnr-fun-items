package ru.rnr.funitems.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import ru.rnr.funitems.item.HeadTextData;

public final class HeadTextAppearance {
    private static final String[] FONTS = {"default", "uniform", "bold", "italic"};

    public static Component fontName(int font) {
        return Component.translatable("screen.rnr_fun_items.font." + FONTS[font]);
    }

    public static int sizePercent(int size) { return HeadTextData.sizePercent(size); }

    public static float worldScale(int size, int widestLine) {
        // Bound oversized resource-pack glyphs at the base size, then apply the requested multiplier.
        return Math.min(0.022F, 3F / Math.max(1, widestLine)) * sizePercent(size) / 100F;
    }

    public static float previewScale(int size, int widestLine, int textHeight, int width, int height) {
        return Math.min(sizePercent(size) / 100F,
            Math.min(Math.max(1, width) / (float) Math.max(1, widestLine),
                Math.max(1, height) / (float) Math.max(1, textHeight)));
    }

    public static ChatFormatting color(int index) { return ChatFormatting.getById(index); }

    public static Component colorName(int index) {
        return Component.translatable("screen.rnr_fun_items.color." + color(index).getName());
    }

    public static int rgb(int index) { return color(index).getColor(); }

    public static Component line(String text, HeadTextData data) {
        Style style = Style.EMPTY.withColor(rgb(data.color()));
        if (data.font() == 1) style = style.withFont(ResourceLocation.withDefaultNamespace("uniform"));
        if (data.font() == 2) style = style.withBold(true);
        if (data.font() == 3) style = style.withItalic(true);
        return Component.literal(text).setStyle(style);
    }

    private HeadTextAppearance() {}
}
