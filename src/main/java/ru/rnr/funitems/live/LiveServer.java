package ru.rnr.funitems.live;

import static ru.rnr.funitems.live.LivePackets.*;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.rnr.funitems.ModConfig;
import ru.rnr.funitems.RNRFunItems;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID)
public final class LiveServer {
    private static final Map<ServerPlayer, Stream> SHOWS = new LinkedHashMap<>();
    private static final Map<ServerPlayer, Stream> VIEWERS = new IdentityHashMap<>();
    private static final Map<ServerPlayer, Long> MENUS = new IdentityHashMap<>();
    private static final Map<ServerPlayer, Invite> INVITES = new IdentityHashMap<>();
    private static final Map<ServerPlayer, Limits> LIMITS = new IdentityHashMap<>();
    private static final Set<ServerPlayer> RETRACK = new LinkedHashSet<>();
    private static final Map<ServerPlayer, Stream> WAITING = new LinkedHashMap<>();
    private static boolean dirty;
    private static int clock;
    private static class Limits {
        long menu, watch, invite, start, alert, request;
    }
    private record Invite(ServerPlayer caller, UUID token, long expires) {}
    private static final class Stream {
        final ServerPlayer host;
        final UUID id = UUID.randomUUID();
        final long started = Util.getMillis();
        final Set<ServerPlayer> audience = Collections.newSetFromMap(new IdentityHashMap<>());
        String title;
        long nextCapture, deadline;
        UUID capture;
        byte[] pixels = EMPTY;
        Stream(ServerPlayer host, String title) { this.host = host; this.title = title; }
        Row row() {
            return new Row(host.getUUID(), host.getGameProfile().getName(), title,
                audience.size(), (Util.getMillis() - started) / 1000);
        }
    }

    private static Limits limits(ServerPlayer player) { return LIMITS.computeIfAbsent(player, p -> new Limits()); }
    public static boolean allowed(ServerPlayer player) {
        return player.hasPermissions(2) && ModConfig.LIVE_ADMINS.get().stream()
            .anyMatch(player.getGameProfile().getName()::equalsIgnoreCase);
    }
    public static ServerPlayer camera(ServerPlayer player) {
        if (VIEWERS.isEmpty()) return null;
        var stream = VIEWERS.get(player);
        return stream == null || stream.host.level() != player.level() ? null : stream.host;
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("rnr").then(Commands.literal("cameraman")
            .requires(s -> s.hasPermission(2) && s.getEntity() instanceof ServerPlayer p && allowed(p))
            .then(Commands.literal("stop").then(Commands.argument("player", EntityArgument.player())
                .executes(c -> stop(EntityArgument.getPlayer(c, "player")))))
            .then(Commands.literal("stopall").executes(c -> {
                for (var host : List.copyOf(SHOWS.keySet())) stop(host);
                INVITES.clear();
                return 1;
            }))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(c -> invite(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"))))));
        dispatcher.register(Commands.literal("view")
            .executes(c -> menu(c.getSource().getPlayerOrException()))
            .then(Commands.literal("join").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                var id = StringArgumentType.getString(c, "id");
                var player = c.getSource().getPlayerOrException();
                for (var stream : SHOWS.values()) {
                    if (stream.id.toString().equals(id)) return watch(player, stream);
                }
                return fail(player, "Эфир уже завершён");
            })))
            .then(Commands.literal("leave").executes(c -> leave(c.getSource().getPlayerOrException())))
            .then(Commands.literal("stop").executes(c -> stop(c.getSource().getPlayerOrException())))
            .then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
                var name = StringArgumentType.getString(c, "name");
                var player = c.getSource().getPlayerOrException();
                for (var stream : SHOWS.values()) {
                    if (stream.host.getGameProfile().getName().equalsIgnoreCase(name)) return watch(player, stream);
                }
                return fail(player, "Эфир уже завершён");
            })));
    }

    private static void send(ServerPlayer p, Notice message) {
        if (!p.hasDisconnected()) PacketDistributor.sendToPlayer(p, message);
    }
    private static int fail(ServerPlayer p, String reason) {
        p.displayClientMessage(Component.literal(reason).withStyle(ChatFormatting.RED), false);
        return 0;
    }
    private static int invite(ServerPlayer admin, ServerPlayer host) {
        long now = Util.getMillis();
        if (ModConfig.LIVE_VIEWERS.get() == 0) return fail(admin, "Трансляции отключены");
        if (!host.isAlive() || VIEWERS.containsKey(host)) return fail(admin, "Игрок сейчас недоступен");
        if (limits(host).invite > now) return fail(admin, "Окно уже отправлено");
        limits(host).invite = now + 2500;
        var token = UUID.randomUUID();
        INVITES.put(host, new Invite(admin, token, now + 60000));
        var active = SHOWS.get(host);
        send(host, new Notice(Event.SETUP, token, active == null ? List.of() : List.of(active.row())));
        if (host != admin) admin.displayClientMessage(Component.literal("Приглашение отправлено"), true);
        return 1;
    }

    public static String clean(String raw) {
        StringBuilder text = new StringBuilder();
        raw.codePoints().filter(c -> c != 167 && c != 127 && c >= 32 && !Character.isISOControl(c)
            && Character.getType(c) != Character.FORMAT && Character.getType(c) != Character.SURROGATE
            && Character.getType(c) != Character.LINE_SEPARATOR && Character.getType(c) != Character.PARAGRAPH_SEPARATOR)
            .limit(48).forEach(text::appendCodePoint);
        return text.toString().strip();
    }

    private static void start(ServerPlayer p, Request request) {
        var invite = INVITES.get(p);
        if (invite == null || !invite.token.equals(request.key())) return;
        INVITES.remove(p);
        long now = Util.getMillis();
        if (invite.expires < now || invite.caller.hasDisconnected() || !allowed(invite.caller)
            || !p.isAlive() || VIEWERS.containsKey(p) || ModConfig.LIVE_VIEWERS.get() == 0) {
            fail(p, "Приглашение недействительно");
            return;
        }
        var name = p.getGameProfile().getName();
        var title = clean(request.title());
        if (title.isBlank()) title = "Трансляция " + name;
        var old = SHOWS.get(p);
        if (old != null) {
            old.title = title;
            dirty = true;
            return;
        }
        if (SHOWS.size() >= MAX_STREAMS || limits(p).start > now) {
            fail(p, "Достигнут лимит эфиров или слишком частый запуск");
            return;
        }
        limits(p).start = now + 30000;
        var stream = new Stream(p, title);
        SHOWS.put(p, stream);
        send(p, new Notice(Event.STARTED, stream.id));
        var message = Component.literal("● В ЭФИРЕ  ").withStyle(ChatFormatting.RED)
            .append(Component.literal(title).withStyle(ChatFormatting.WHITE))
            .append(Component.literal("  ·  " + name + "  ").withStyle(ChatFormatting.GRAY))
            .append(Component.literal("[Смотреть]").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/view join " + stream.id))));
        p.serverLevel().getServer().getPlayerList().broadcastSystemMessage(message, false);
        dirty = true;
    }

    private static int stop(ServerPlayer host) {
        INVITES.remove(host);
        var stream = SHOWS.remove(host);
        if (stream == null) return 0;
        WAITING.values().removeIf(s -> s == stream);
        for (var p : List.copyOf(stream.audience)) leave(p);
        send(host, new Notice(Event.END, stream.id));
        dirty = true;
        return 1;
    }

    private static int watch(ServerPlayer p, Stream stream) {
        if (WAITING.containsKey(p)) return 0;
        if (VIEWERS.size() + WAITING.size() >= ModConfig.LIVE_VIEWERS.get()) return fail(p, "Нет свободных мест");
        if (VIEWERS.containsKey(p) || SHOWS.containsKey(p)) return fail(p, "Вы уже в эфире");
        WAITING.put(p, stream);
        return 1;
    }

    private static int connect(ServerPlayer p, Stream stream) {
        long now = Util.getMillis();
        if (VIEWERS.containsKey(p)) return fail(p, "Сначала выйдите из текущего эфира");
        if (SHOWS.containsKey(p) || stream.host == p) return fail(p, "Оператор не может смотреть эфир");
        if (!p.isAlive() || !stream.host.isAlive() || p.isSleeping() || p.isPassenger() || p.getCamera() != p
            || p.containerMenu != p.inventoryMenu || p.isFallFlying() || (!p.onGround() && !p.getAbilities().flying))
            return fail(p, "Встаньте на землю и закройте контейнер");
        if (stream.host.level() != p.level()) return fail(p, "Оператор в другом измерении");
        if (VIEWERS.size() >= ModConfig.LIVE_VIEWERS.get()) return fail(p, "Нет свободных мест");
        if (limits(p).watch > now) return fail(p, "Подождите несколько секунд перед повторным входом");
        limits(p).watch = now + 5000;
        INVITES.remove(p);
        MENUS.remove(p);
        p.stopUsingItem();
        VIEWERS.put(p, stream);
        stream.audience.add(p);
        send(p, new Notice(Event.WATCHING, stream.id, List.of(stream.row())));
        dirty = true;
        return 1;
    }

    private static int leave(ServerPlayer p) {
        WAITING.remove(p);
        var old = VIEWERS.remove(p);
        if (old == null) return 0;
        old.audience.remove(p);
        send(p, new Notice(Event.END, old.id));
        dirty = true;
        return 1;
    }

    private static Notice preview(Stream stream) {
        return new Notice(Event.PREVIEW, stream.host.getUUID(), List.of(), 0, 0, 0, stream.pixels);
    }
    private static List<Row> rows() { return SHOWS.values().stream().map(Stream::row).toList(); }
    private static int menu(ServerPlayer player) {
        long now = Util.getMillis();
        if (limits(player).menu > now) return 0;
        limits(player).menu = now + 1500;
        if (VIEWERS.containsKey(player)) return fail(player, "Для выхода нажмите Shift");
        MENUS.put(player, now + 180000);
        send(player, new Notice(Event.MENU, NONE, rows()));
        for (var s : SHOWS.values()) if (s.pixels.length == PIXELS) send(player, preview(s));
        return 1;
    }

    public static void handle(ServerPlayer p, Request request) {
        switch (request.action()) {
            case START -> start(p, request);
            case CANCEL -> {
                var invite = INVITES.get(p);
                if (invite != null && invite.token.equals(request.key())) INVITES.remove(p);
            }
            case WATCH -> {
                long now = Util.getMillis();
                if (limits(p).request > now || MENUS.getOrDefault(p, 0L) < now) return;
                limits(p).request = now + 1000;
                for (var s : SHOWS.values()) if (s.host.getUUID().equals(request.key())) {
                    watch(p, s);
                    return;
                }
                fail(p, "Эфир завершён");
            }
            case STOP -> {
                var invite = INVITES.get(p);
                if (invite != null && invite.token.equals(request.key())) stop(p);
            }
            case LEAVE -> leave(p);
            case CLOSE -> MENUS.remove(p);
            case LIST -> menu(p);
            case PICTURE -> {
                var s = SHOWS.get(p);
                if (s == null || !request.key().equals(s.capture) || request.pixels().length != PIXELS
                    || s.deadline < Util.getMillis()) return;
                s.capture = null;
                s.pixels = request.pixels();
                var msg = preview(s);
                MENUS.keySet().forEach(v -> send(v, msg));
            }
        }
    }

    public static void trackingChanged(ServerPlayer p) { RETRACK.add(p); }
    @SubscribeEvent
    public static void sent(ChunkWatchEvent.Sent event) {
        if (VIEWERS.containsKey(event.getPlayer())) RETRACK.add(event.getPlayer());
    }
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        clock++;
        for (int i = 0; i < 2 && !WAITING.isEmpty(); i++) {
            var it = WAITING.entrySet().iterator();
            var entry = it.next();
            var player = entry.getKey();
            var stream = entry.getValue();
            it.remove();
            if (!player.hasDisconnected() && SHOWS.get(stream.host) == stream) connect(player, stream);
        }
        if (SHOWS.isEmpty() && MENUS.isEmpty() && INVITES.isEmpty() && RETRACK.isEmpty() && !dirty) return;
        long now = Util.getMillis();
        if (clock % 20 == 0) {
            INVITES.values().removeIf(i -> i.expires < now);
            MENUS.values().removeIf(t -> t < now);
            for (var p : List.copyOf(VIEWERS.keySet())) {
                if (camera(p) == null || p.isSleeping() || p.isPassenger() || p.getCamera() != p
                    || !p.isAlive() || p.hasDisconnected() || ModConfig.LIVE_VIEWERS.get() == 0) leave(p);
            }
            for (var s : List.copyOf(SHOWS.values())) {
                if (!s.host.isAlive() || s.host.hasDisconnected() || ModConfig.LIVE_VIEWERS.get() == 0) {
                    stop(s.host);
                } else if (!MENUS.isEmpty() && now >= s.nextCapture) {
                    s.capture = UUID.randomUUID();
                    s.nextCapture = now + 20000;
                    s.deadline = now + 5000;
                    send(s.host, new Notice(Event.CAPTURE, s.capture));
                }
            }
        }
        // Coalesce a batch of chunk deliveries. Refresh at most two connections per tick.
        for (int i = 0; i < 2 && !RETRACK.isEmpty(); i++) {
            var it = RETRACK.iterator();
            var p = it.next();
            it.remove();
            if (!p.hasDisconnected() && !p.isRemoved()) p.serverLevel().getChunkSource().move(p);
        }
        if (dirty && clock % 5 == 0) {
            dirty = false;
            if (!MENUS.isEmpty()) {
                var menu = new Notice(Event.UPDATE, NONE, rows());
                MENUS.keySet().forEach(v -> send(v, menu));
            }
            for (var s : SHOWS.values()) {
                var msg = new Notice(Event.UPDATE, s.id, List.of(s.row()));
                s.audience.forEach(v -> send(v, msg));
            }
        }
    }

    public static void audio(Player except, double x, double y, double z, double rangeSq,
                             ResourceKey<Level> level, Packet<?> packet) {
        if (VIEWERS.isEmpty()) return;
        for (var s : SHOWS.values()) {
            if (s.host.level().dimension() != level || s.host.distanceToSqr(x, y, z) >= rangeSq) continue;
            for (var p : s.audience) if (p.level() == s.host.level() && p != except && p.distanceToSqr(x, y, z) >= rangeSq)
                p.connection.send(packet);
        }
    }

    @SubscribeEvent
    public static void damage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !VIEWERS.containsKey(p) || event.getNewDamage() <= 0) return;
        long now = Util.getMillis();
        if (limits(p).alert <= now) {
            limits(p).alert = now + 2000;
            send(p, new Notice(Event.HIT, VIEWERS.get(p).id));
        }
    }

    private static void clear(ServerPlayer p) {
        leave(p);
        stop(p);
        MENUS.remove(p);
        INVITES.values().removeIf(i -> i.caller == p);
        RETRACK.remove(p);
    }
    @SubscribeEvent public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clear(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) { clear(p); LIMITS.remove(p); }
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer p) { clear(p); LIMITS.remove(p); }
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clear(p);
    }
    @SubscribeEvent public static void shutdown(ServerStoppedEvent event) {
        WAITING.clear();
        VIEWERS.clear();
        SHOWS.clear();
        MENUS.clear();
        INVITES.clear();
        RETRACK.clear();
        LIMITS.clear();
        dirty = false;
    }
    private LiveServer() {}
}
