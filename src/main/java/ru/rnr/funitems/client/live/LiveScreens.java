package ru.rnr.funitems.client.live;

import static ru.rnr.funitems.live.LivePackets.*;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class LiveScreens {
    static String timer(Row r, long received) {
        long t = r.seconds() + (Util.getMillis() - received) / 1000;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", t / 3600, t / 60 % 60, t % 60);
    }

    abstract static class Panel extends Screen {
        int x, y, w, h;
        Panel(String name) { super(Component.literal(name)); }
        void center(int width, int height) {
            w = Math.min(this.width - 12, width);
            h = height;
            x = (this.width - w) / 2;
            y = (this.height - h) / 2;
        }
        Button button(String text, int left, int top, int size, Runnable action) {
            return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(x + left, y + top, size, 20).build());
        }
        @Override public boolean isPauseScreen() { return false; }
        @Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
            renderTransparentBackground(g);
            g.fill(x, y, x + w, y + h, 0xff161616);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xff555555);
            g.fill(x + 1, y + 1, x + w - 3, y + h - 3, 0xffffffff);
            g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xffc6c6c6);
            g.drawString(font, title, x + 10, y + 9, 0xff343434, false);
        }
    }

    public static final class Setup extends Panel {
        private final UUID token;
        private final boolean editing;
        private String titleText;
        private EditBox field;
        private boolean submitted;

        Setup(Notice n) {
            super(n.rows().isEmpty() ? "Создание трансляции" : "Управление эфиром");
            token = n.key();
            editing = !n.rows().isEmpty();
            titleText = editing ? n.rows().getFirst().title() : "";
        }

        @Override protected void init() {
            center(298, 129);
            field = new EditBox(font, x + 10, y + 36, w - 20, 20, Component.literal("Описание"));
            field.setMaxLength(48);
            field.setValue(titleText);
            field.setHint(Component.literal("Трансляция " + minecraft.player.getGameProfile().getName()));
            field.setResponder(value -> titleText = value);
            addRenderableWidget(field);
            setInitialFocus(field);
            if (editing) {
                button("Сохранить", 10, 99, 91, () -> submit(Action.START));
                button("Завершить", 103, 99, 92, () -> submit(Action.STOP));
                button("Отмена", 197, 99, w - 207, this::onClose);
            } else {
                button("Начать трансляцию", 10, 99, w - 115, () -> submit(Action.START));
                button("Отмена", w - 103, 99, 93, this::onClose);
            }
        }
        private void submit(Action action) {
            submitted = true;
            if (action == Action.START && !editing) LiveClient.consent();
            LiveClient.send(new Request(action, token, titleText, EMPTY));
            onClose();
        }
        @Override public void removed() {
            if (!submitted) LiveClient.send(new Request(Action.CANCEL, token));
        }
        @Override public void render(GuiGraphics g, int mx, int my, float dt) {
            super.render(g, mx, my, dt);
            g.drawString(font, "Описание", x + 10, y + 24, 0xff404040, false);
            var count = titleText.length() + " / 48";
            g.drawString(font, count, x + w - 10 - font.width(count), y + 24, 0xff555555, false);
            g.drawWordWrap(font, Component.literal("Игроки увидят ваш ракурс и область вокруг вас. Для превью отправляется кадр мира без меню и чата раз в 20 секунд."), x + 10, y + 63, w - 20, 0xff474747);
        }
    }

    public static final class Menu extends Panel {
        private List<Row> rows;
        private final Map<UUID, LivePreview> images = new HashMap<>();
        private long received = Util.getMillis();
        private int page, perPage;
        Menu(List<Row> rows) { super("Прямые трансляции"); this.rows = rows; }

        void refresh(List<Row> next) {
            boolean changed = !rows.stream().map(Row::id).toList().equals(next.stream().map(Row::id).toList());
            rows = next;
            received = Util.getMillis();
            images.entrySet().removeIf(e -> {
                if (rows.stream().anyMatch(r -> r.id().equals(e.getKey()))) return false;
                e.getValue().close();
                return true;
            });
            if (changed) rebuildWidgets();
        }
        void preview(UUID key, byte[] pixels) {
            if (rows.stream().anyMatch(r -> r.id().equals(key)))
                images.computeIfAbsent(key, LivePreview::new).update(pixels);
        }
        private int pages() { return Math.max(1, (rows.size() + perPage - 1) / perPage); }
        @Override protected void init() {
            perPage = Math.clamp((height - 66) / 78, 1, Math.max(1, Math.min(3, rows.size())));
            page = Math.min(page, pages() - 1);
            center(352, 58 + 78 * perPage);
            for (int i = 0; i < perPage && i + page * perPage < rows.size(); i++) {
                var id = rows.get(page * perPage + i).id();
                var watch = button("Смотреть", 134, 73 + i * 78, w - 149, () -> {
                    LiveClient.send(new Request(Action.WATCH, id));
                    onClose();
                });
                watch.active = !id.equals(minecraft.player.getUUID());
                if (!watch.active) watch.setMessage(Component.literal("Ваш эфир"));
            }
            int top = h - 29;
            button("<", 9, top, 20, () -> { page--; rebuildWidgets(); }).active = page > 0;
            button(">", 59, top, 20, () -> { page++; rebuildWidgets(); }).active = page + 1 < pages();
            button("Обновить", 83, top, (w - 96) / 2, () -> LiveClient.send(new Request(Action.LIST, NONE)));
            button("Закрыть", 87 + (w - 96) / 2, top, (w - 96) / 2, this::onClose);
        }
        @Override public void removed() {
            images.values().forEach(LivePreview::close);
            images.clear();
            LiveClient.send(new Request(Action.CLOSE, NONE));
        }
        @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) {
            super.renderBackground(g, mx, my, dt);
            g.drawCenteredString(font, (page + 1) + "/" + pages(), x + 44, y + h - 23, 0xffffffff);
            var online = "В эфире: " + rows.size();
            g.drawString(font, online, x + w - 11 - font.width(online), y + 9, 0xff6a302f, false);
            if (rows.isEmpty()) {
                g.fill(x + 9, y + 24, x + w - 9, y + 98, 0xff414141);
                g.drawCenteredString(font, "Сейчас нет трансляций", width / 2, y + 57, 0xffdddddd);
            }
            for (int i = 0; i < perPage && i + page * perPage < rows.size(); i++) {
                var r = rows.get(page * perPage + i);
                int top = y + 23 + 78 * i;
                int left = x + 134;
                g.fill(x + 9, top, x + w - 9, top + 74, 0xff303030);
                g.fill(x + 10, top + 1, x + w - 9, top + 74, 0xff454545);
                g.fill(x + 14, top + 5, x + 128, top + 70, 0xff121212);
                var preview = images.get(r.id());
                if (preview != null)
                    g.blit(preview.id, x + 15, top + 6, 112, 63, 0f, 0f, WIDTH, HEIGHT, WIDTH, HEIGHT);
                else {
                    var skin = minecraft.getConnection().getPlayerInfo(r.id());
                    if (skin != null) PlayerFaceRenderer.draw(g, skin.getSkin(), x + 59, top + 21, 24);
                    g.drawCenteredString(font, "Ждём кадр…", x + 71, top + 51, 0xffb7b7b7);
                }
                g.fill(x + 18, top + 9, x + 47, top + 22, 0xffb42121);
                g.drawString(font, "LIVE", x + 21, top + 12, 0xffffffff);
                var desc = font.plainSubstrByWidth(r.title(), w - 153);
                if (desc.length() < r.title().length()) desc = font.plainSubstrByWidth(desc, w - 162) + "…";
                g.drawString(font, desc, left, top + 7, 0xffffe39a);
                var skin = minecraft.getConnection().getPlayerInfo(r.id());
                if (skin != null) PlayerFaceRenderer.draw(g, skin.getSkin(), left, top + 20, 12);
                else PlayerFaceRenderer.draw(g, DefaultPlayerSkin.getDefaultTexture(), left, top + 20, 12);
                g.drawString(font, r.name(), left + 16, top + 22, 0xffffffff);
                g.drawString(font, "Зрители: " + r.viewers(), left, top + 37, 0xffc7d4da);
                String duration = timer(r, received);
                g.drawString(font, duration, x + w - 16 - font.width(duration), top + 37, 0xffc7d4da);
                if (mx >= left && mx < x + w - 9 && my >= top && my < top + 17 && !desc.equals(r.title()))
                    g.renderTooltip(font, font.split(Component.literal(r.title()), 180), mx, my);
            }
        }
    }

    public static final class Alert extends Panel {
        Alert() { super("Ваше тело получает урон!"); }
        @Override protected void init() {
            center(254, 79);
            button("Продолжить", 10, 49, 114, this::onClose);
            button("Выйти из эфира", 128, 49, 116, () -> { LiveClient.leave(); onClose(); });
        }
        @Override public boolean keyPressed(int key, int scan, int mods) {
            if (key == GLFW.GLFW_KEY_LEFT_SHIFT || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
                LiveClient.leave(); onClose(); return true;
            }
            return super.keyPressed(key, scan, mods);
        }
        @Override public void render(GuiGraphics g, int mx, int my, float dt) {
            super.render(g, mx, my, dt);
            var p = minecraft.player;
            if (p == null) return;
            g.drawString(font, "Здоровье: " + (int)Math.ceil(p.getHealth()) + " / " + (int)p.getMaxHealth(),
                x + 10, y + 23, 0xff7c1d16, false);
            g.fill(x + 10, y + 35, x + w - 10, y + 41, 0xff363232);
            g.fill(x + 11, y + 36, x + 11 + (int)((w - 22) * p.getHealth() / p.getMaxHealth()), y + 40, 0xffc32629);
        }
    }
    private LiveScreens() {}
}
