package ru.rnr.funitems.client.live;

import static ru.rnr.funitems.live.LivePackets.*;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import ru.rnr.funitems.RNRFunItems;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class LiveClient {
    private static UUID session, publishing, capture;
    private static CameraType saved;
    private static Row current;
    private static long consentUntil, received, lastCapture, cooldown, pendingUntil, alertUntil;
    private static int missing;
    private static boolean leaving, pendingAlert;

    static void consent() { consentUntil = Util.getMillis() + 15000; }

    public static boolean watching() { return current != null; }
    public static void send(Request request) {
        if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(request);
    }
    public static void leave() {
        if (watching() && !leaving) {
            leaving = true;
            send(new Request(Action.LEAVE, session));
        }
    }

    public static void receive(Notice n) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long now = Util.getMillis();
        switch (n.event()) {
            case SETUP -> {
                if (mc.screen == null || mc.screen instanceof LiveScreens.Panel)
                    mc.setScreen(new LiveScreens.Setup(n));
                else mc.player.displayClientMessage(Component.literal("Закройте меню и запросите приглашение ещё раз"), false);
            }
            case STARTED -> {
                if (now > consentUntil || consentUntil == 0) return;
                consentUntil = 0;
                publishing = n.key();
                mc.player.displayClientMessage(Component.literal("Эфир начался. Завершить — /view stop"), false);
            }
            case MENU -> {
                if (mc.screen instanceof LiveScreens.Menu menu) menu.refresh(n.rows());
                else if (!watching()) mc.setScreen(new LiveScreens.Menu(n.rows()));
            }
            case PREVIEW -> {
                if (mc.screen instanceof LiveScreens.Menu menu && n.pixels().length == PIXELS)
                    menu.preview(n.key(), n.pixels());
            }
            case UPDATE -> {
                if (n.key().equals(NONE) && mc.screen instanceof LiveScreens.Menu menu) menu.refresh(n.rows());
                if (n.key().equals(session) && !n.rows().isEmpty()) {
                    current = n.rows().getFirst();
                    received = now;
                }
            }
            case WATCHING -> {
                if (n.rows().isEmpty()) return;
                if (mc.screen instanceof LiveScreens.Menu) mc.setScreen(null);
                if (!watching()) saved = mc.options.getCameraType();
                current = n.rows().getFirst();
                session = n.key();
                received = now;
                missing = 0;
                leaving = false;
                cooldown = 0;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case AREA -> ((RemoteChunks)mc.level.getChunkSource()).rnr$remote(n.x(), n.z(), n.radius());
            case HIT -> {
                if (!n.key().equals(session)) return;
                alertUntil = now + 4500;
                if (now >= cooldown) {
                    cooldown = now + 10000;
                    pendingAlert = true;
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_HURT, 1));
                }
            }
            case END -> {
                if (n.key().equals(session)) finish(mc);
                if (n.key().equals(publishing)) {
                    publishing = capture = null;
                    mc.player.displayClientMessage(Component.literal("Эфир завершён"), false);
                }
            }
            case CAPTURE -> {
                if (publishing != null && !watching() && now >= lastCapture + 18000) {
                    capture = n.key();
                    pendingUntil = now + 4000;
                }
            }
        }
    }

    private static void finish(Minecraft mc) {
        if (watching()) {
            if (mc.player != null) mc.setCameraEntity(mc.player);
            if (saved != null) mc.options.setCameraType(saved);
            if (mc.screen instanceof LiveScreens.Alert) mc.setScreen(null);
        }
        session = null;
        current = null;
        saved = null;
        alertUntil = 0;
        pendingAlert = leaving = false;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        finish(Minecraft.getInstance());
        publishing = capture = null;
        consentUntil = lastCapture = 0;
    }
    @SubscribeEvent public static void change(ClientPlayerNetworkEvent.Clone event) {
        finish(Minecraft.getInstance());
        publishing = capture = null;
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!watching()) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) { finish(mc); return; }
        var host = mc.level.getPlayerByUUID(current.id());
        if (host != null && !host.isRemoved() && mc.level.getChunkSource().getChunk(host.chunkPosition().x, host.chunkPosition().z, false) != null) {
            if (mc.getCameraEntity() != host) mc.setCameraEntity(host);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            missing = 0;
        } else {
            if (mc.getCameraEntity() != mc.player) mc.setCameraEntity(mc.player);
            if (++missing > 300) leave();
        }
        if (pendingAlert && mc.screen == null) {
            pendingAlert = false;
            if (Util.getMillis() < alertUntil) mc.setScreen(new LiveScreens.Alert());
        }
    }

    @SubscribeEvent public static void frame(RenderLevelStageEvent event) {
        if (capture == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        var mc = Minecraft.getInstance();
        if (Util.getMillis() > pendingUntil) { capture = null; return; }
        if (mc.screen != null || mc.getOverlay() != null || mc.player == null || publishing == null || watching()) return;
        var id = capture;
        capture = null;
        lastCapture = Util.getMillis();
        try { LivePreview.capture(mc, id); }
        catch (RuntimeException e) { RNRFunItems.LOGGER.warn("Could not capture broadcast preview", e); }
    }

    @SubscribeEvent public static void key(InputEvent.Key event) {
        if (watching() && event.getAction() == GLFW.GLFW_PRESS
            && (event.getKey() == GLFW.GLFW_KEY_LEFT_SHIFT || event.getKey() == GLFW.GLFW_KEY_RIGHT_SHIFT)
            && Minecraft.getInstance().screen == null) leave();
    }
    @SubscribeEvent public static void input(MovementInputUpdateEvent event) {
        if (!watching()) return;
        var i = event.getInput();
        i.forwardImpulse = i.leftImpulse = 0;
        i.up = i.down = i.left = i.right = i.shiftKeyDown = i.jumping = false;
    }
    @SubscribeEvent public static void interact(InputEvent.InteractionKeyMappingTriggered event) {
        if (watching()) { event.setSwingHand(false); event.setCanceled(true); }
    }
    @SubscribeEvent public static void hand(RenderHandEvent event) {
        if (watching()) event.setCanceled(true);
    }
    @SubscribeEvent public static void hideHud(RenderGuiLayerEvent.Pre event) {
        if (!watching()) return;
        var id = event.getName();
        if (id.getNamespace().equals("minecraft")) switch (id.getPath()) {
            case "crosshair", "hotbar", "jump_meter", "experience_bar", "experience_level", "player_health",
                 "food_level", "vehicle_health", "armor_level", "air_level", "selected_item_name",
                 "spectator_tooltip", "camera_overlays" -> event.setCanceled(true);
        }
    }
    @SubscribeEvent public static void overlay(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || (publishing == null && !watching())) return;
        var g = event.getGuiGraphics();
        var font = mc.font;
        if (publishing != null) {
            // Keep the map, status effects and vanilla toasts clear.
            int right = g.guiWidth() - 6;
            int top = g.guiHeight() - 22;
            int left = right - font.width("REC") - 20;
            g.fill(left, top, right, top + 16, 0xd0121216);
            g.fill(left + 5, top + 5, left + 9, top + 11, 0xffff4242);
            g.fill(left + 4, top + 6, left + 10, top + 10, 0xffff4242);
            g.drawString(font, "REC", left + 15, top + 4, 0xffffffff);
        }
        if (!watching()) return;
        int bottom = g.guiHeight() - 15;
        if (!mc.player.isCreative() && !mc.player.isSpectator()) {
            String hp = "Здоровье: " + (int)Math.ceil(mc.player.getHealth()) + " / " + (int)mc.player.getMaxHealth();
            int left = g.guiWidth() - 10 - font.width(hp);
            g.fill(left - 4, bottom - 3, g.guiWidth() - 5, bottom + 11, 0xb0101015);
            g.drawString(font, hp, left, bottom, mc.player.getHealth() <= 6 ? 0xffff6868 : 0xffeeeeee);
        }
        String stats = current.name() + "   " + current.viewers() + " зр.   " + LiveScreens.timer(current, received);
        int width = 50 + font.width(stats);
        int x = (g.guiWidth() - width) / 2;
        int y = bottom - (x < 120 ? 22 : 4);
        g.fill(x, y, x + width, y + 16, 0xbf101015);
        g.fill(x + 4, y + 5, x + 9, y + 10, 0xffff4646);
        g.drawString(font, "LIVE", x + 13, y + 4, 0xffff6e61);
        g.drawString(font, stats, x + 44, y + 4, 0xffffffff);
        g.fill(5, bottom - 3, 5 + font.width("[Shift] Выйти") + 9, bottom + 11, 0xb0101015);
        g.drawString(font, "[Shift] Выйти", 9, bottom, 0xffeeeeee);
        if (missing > 0) g.drawCenteredString(font, "Подключение к камере…", g.guiWidth() / 2, 32, 0xffffffff);
        else if (Util.getMillis() < alertUntil && !(mc.screen instanceof LiveScreens.Alert))
            g.drawCenteredString(font, "Ваше тело получает урон!", g.guiWidth() / 2, 32, 0xffff6154);
    }
    private LiveClient() {}
}
