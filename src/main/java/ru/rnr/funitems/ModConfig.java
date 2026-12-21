package ru.rnr.funitems;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ModConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue REMEMBER_GAME_MODE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> MORPH_ADMINS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LIVE_ADMINS;
    public static final ModConfigSpec.IntValue LIVE_VIEWERS, LIVE_DISTANCE;
    static {
        var builder = new ModConfigSpec.Builder();
        REMEMBER_GAME_MODE = builder.comment("Use the saved game mode and flying state BEFORE the first login packet.",
            "When enabled, overrides force-gamemode for returning players.",
            "Does not grant creative to new players or fight explicit commands from other mods after login.")
            .define("rememberGameMode", false);
        MORPH_ADMINS = builder.comment("Operators (level 2+) allowed to morph and see the names of transformed players.")
            .defineListAllowEmpty("morphAdmins", List.of("Turbina_", "AleKsAnDerXs"), () -> "Player",
                value -> value instanceof String name && name.matches("[A-Za-z0-9_]{1,16}"));
        LIVE_ADMINS = builder.comment("Operators (level 2+) allowed to appoint cameramen and stop broadcasts.")
            .defineListAllowEmpty("liveAdmins", List.of("Turbina_", "AleKsAnDerXs"), () -> "Player",
                value -> value instanceof String name && name.matches("[A-Za-z0-9_]{1,16}"));
        LIVE_VIEWERS = builder.comment("Total concurrent viewers. Zero disables live broadcasts.")
            .defineInRange("liveViewers", 8, 0, 200);
        LIVE_DISTANCE = builder.comment("Extra chunk radius, capped by both players' actual view distances.")
            .defineInRange("liveDistance", 5, 2, 8);
        SPEC = builder.build();
    }
    private ModConfig() {}
}
