package ru.rnr.funitems;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ModConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue REMEMBER_GAME_MODE;
    static {
        var builder = new ModConfigSpec.Builder();
        REMEMBER_GAME_MODE = builder.comment("Use the saved game mode and flying state BEFORE the first login packet.",
            "When enabled, overrides force-gamemode for returning players.",
            "Does not grant creative to new players or fight explicit commands from other mods after login.")
            .define("rememberGameMode", false);
        SPEC = builder.build();
    }
    private ModConfig() {}
}
