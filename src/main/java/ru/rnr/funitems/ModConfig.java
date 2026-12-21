package ru.rnr.funitems;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ModConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue REMEMBER_GAME_MODE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> MORPH_ADMINS;
    static {
        var builder = new ModConfigSpec.Builder();
        REMEMBER_GAME_MODE = builder.comment("Use the saved game mode and flying state BEFORE the first login packet.",
            "When enabled, overrides force-gamemode for returning players.",
            "Does not grant creative to new players or fight explicit commands from other mods after login.")
            .define("rememberGameMode", false);
        MORPH_ADMINS = builder.comment("Operators (level 2+) allowed to morph and see the names of transformed players.")
            .defineListAllowEmpty("morphAdmins", List.of("Turbina_", "AleKsAnDerXs"), () -> "Player",
                value -> value instanceof String name && name.matches("[A-Za-z0-9_]{1,16}"));
        SPEC = builder.build();
    }
    private ModConfig() {}
}
