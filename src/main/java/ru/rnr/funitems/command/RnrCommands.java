package ru.rnr.funitems.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import ru.rnr.funitems.saved.KeepInventorySavedData;

public final class RnrCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rnr")
            .then(Commands.literal("keepinventory")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enable")
                    .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(context -> set(context.getSource(), GameProfileArgument.getGameProfiles(context, "player"), true))))
                .then(Commands.literal("disable")
                    .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(context -> set(context.getSource(), GameProfileArgument.getGameProfiles(context, "player"), false))))
                .then(Commands.literal("check")
                    .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(context -> check(context.getSource(), GameProfileArgument.getGameProfiles(context, "player")))))
                .then(Commands.literal("list").executes(context -> list(context.getSource())))));
    }

    private static int set(CommandSourceStack source, Collection<GameProfile> profiles, boolean enabled) {
        KeepInventorySavedData data = KeepInventorySavedData.get(source.getServer());
        int changed = 0;
        for (GameProfile profile : profiles) {
            if (data.setEnabled(profile, enabled)) {
                changed++;
            }
        }
        int finalChanged = changed;
        source.sendSuccess(() -> Component.translatable(
            enabled ? "command.rnr_fun_items.keepinventory.enabled" : "command.rnr_fun_items.keepinventory.disabled",
            finalChanged), true);
        return changed;
    }

    private static int check(CommandSourceStack source, Collection<GameProfile> profiles) {
        KeepInventorySavedData data = KeepInventorySavedData.get(source.getServer());
        int enabled = 0;
        for (GameProfile profile : profiles) {
            boolean value = profile.getId() != null && data.isEnabled(profile.getId());
            if (value) {
                enabled++;
            }
            source.sendSuccess(() -> Component.translatable("command.rnr_fun_items.keepinventory.check", profile.getName(), value), false);
        }
        return enabled;
    }

    private static int list(CommandSourceStack source) {
        Collection<Map.Entry<UUID, String>> entries = KeepInventorySavedData.get(source.getServer()).enabledEntries();
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.rnr_fun_items.keepinventory.list_empty"), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.rnr_fun_items.keepinventory.list_header", entries.size()), false);
        for (Map.Entry<UUID, String> entry : entries) {
            source.sendSuccess(() -> Component.literal("- " + entry.getValue() + " (" + entry.getKey() + ")"), false);
        }
        return entries.size();
    }

    private RnrCommands() {
    }
}
