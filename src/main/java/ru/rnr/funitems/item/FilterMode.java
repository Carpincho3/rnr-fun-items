package ru.rnr.funitems.item;

import net.minecraft.network.chat.Component;

public enum FilterMode {
    OFF(0, "off", null),
    GRAYSCALE(1, "grayscale", "grayscale"),
    NEGATIVE(2, "negative", "negative"),
    RETRO(3, "retro", "retro"),
    ENDERMAN(4, "enderman", "enderman"),
    SPIDER(5, "spider", "spider"),
    UPSIDE_DOWN(6, "upside_down", "upside_down");

    private final int id;
    private final String key;
    private final String shader;

    FilterMode(int id, String key, String shader) {
        this.id = id;
        this.key = key;
        this.shader = shader;
    }

    public int id() {
        return id;
    }

    public String shader() {
        return shader;
    }

    public Component displayName() {
        return Component.translatable("filter.rnr_fun_items." + key);
    }

    public static FilterMode byId(int id) {
        for (FilterMode mode : values()) {
            if (mode.id == id) {
                return mode;
            }
        }
        return OFF;
    }

    public FilterMode next() {
        return byId((id + 1) % values().length);
    }
}
