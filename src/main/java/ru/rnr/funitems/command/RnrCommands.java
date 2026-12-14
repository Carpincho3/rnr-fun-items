package ru.rnr.funitems.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import ru.rnr.funitems.saved.KeepInventorySavedData;

public final class RnrCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rnr")
            .then(Commands.literal("keepinventory")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enable")
                    .then(Commands.argument("player", StringArgumentType.greedyString())
                        .suggests(RnrCommands::suggestPlayers)
                        .executes(context -> set(context.getSource(), resolve(context), true))))
                .then(Commands.literal("disable")
                    .then(Commands.argument("player", StringArgumentType.greedyString())
                        .suggests(RnrCommands::suggestPlayers)
                        .executes(context -> set(context.getSource(), resolve(context), false))))
                .then(Commands.literal("check")
                    .then(Commands.argument("player", StringArgumentType.greedyString())
                        .suggests(RnrCommands::suggestPlayers)
                        .executes(context -> check(context.getSource(), resolve(context)))))
                .then(Commands.literal("list").executes(context -> list(context.getSource())))));
    }

    private static CompletableFuture<Suggestions> suggestPlayers(
        CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        if (builder.getRemaining().startsWith("@")) {
            return GameProfileArgument.gameProfile().listSuggestions(context, builder);
        }
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
            String name = player.getGameProfile().getName();
            if (name.toLowerCase(Locale.ROOT).startsWith(prefix)) builder.suggest(name);
        }
        for (Map.Entry<UUID, String> entry : KeepInventorySavedData.get(context.getSource().getServer()).enabledEntries()) {
            if (entry.getValue().toLowerCase(Locale.ROOT).startsWith(prefix)) builder.suggest(entry.getValue());
            if (entry.getKey().toString().startsWith(prefix)) builder.suggest(entry.getKey().toString());
        }
        if (prefix.isEmpty()) {
            builder.suggest("@a");
            builder.suggest("@p");
            builder.suggest("@s");
            builder.suggest("@r");
        }
        return builder.buildFuture();
    }

    private static Collection<GameProfile> resolve(CommandContext<CommandSourceStack> context)
        throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        var server = source.getServer();
        String target = StringArgumentType.getString(context, "player").trim();
        if (target.startsWith("@")) {
            StringReader reader = new StringReader(target);
            var selector = GameProfileArgument.gameProfile().parse(reader);
            if (reader.canRead()) throw error("Unexpected text after player selector.");
            return selector.getNames(source);
        }
        var entries = KeepInventorySavedData.get(server).enabledEntries();
        if (target.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            UUID uuid = UUID.fromString(target);
            ServerPlayer online = server.getPlayerList().getPlayer(uuid);
            if (online != null) return List.of(online.getGameProfile());
            for (var entry : entries) {
                if (entry.getKey().equals(uuid)) return List.of(new GameProfile(uuid, entry.getValue()));
            }
            if (!hasPlayerData(source, uuid)) {
                throw error("No saved player with that UUID. Check the UUID.");
            }
            var cache = server.getProfileCache();
            var cached = cache == null ? java.util.Optional.<GameProfile>empty() : cache.get(uuid);
            return List.of(cached.orElseGet(() -> new GameProfile(uuid, uuid.toString())));
        }

        if (!target.matches("[A-Za-z0-9_]{1,16}")) {
            throw error("Expected a player name, UUID or player selector.");
        }
        ServerPlayer online = server.getPlayerList().getPlayerByName(target);
        List<GameProfile> saved = entries.stream()
            .filter(entry -> entry.getValue().equalsIgnoreCase(target))
            .map(entry -> new GameProfile(entry.getKey(), entry.getValue()))
            .toList();
        if (saved.size() > 1 || (online != null && !saved.isEmpty()
            && !saved.getFirst().getId().equals(online.getUUID()))) {
            throw error("Ambiguous player name. Use the exact UUID from /rnr keepinventory list.");
        }
        if (online != null) return List.of(online.getGameProfile());
        if (!saved.isEmpty()) return saved;

        // A cache lookup can return a profile that has never played on this server.
        // Require an existing player save to avoid granting the wrong UUID.
        var cache = server.getProfileCache();
        if (cache != null) {
            var cached = cache.get(target);
            if (cached.isPresent() && cached.get().getId() != null && hasPlayerData(source, cached.get().getId())) {
                return List.of(cached.get());
            }
        }
        throw error("Player not found in this world's saved data. Use the exact UUID from playerdata or keepinventory list.");
    }

    private static boolean hasPlayerData(CommandSourceStack source, UUID uuid) {
        return Files.isRegularFile(source.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(uuid + ".dat"));
    }

    private static CommandSyntaxException error(String message) {
        return new SimpleCommandExceptionType(Component.literal(message)).create();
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
