package ru.rnr.funitems.client.screen;

import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.rnr.funitems.client.HeadTextAppearance;
import ru.rnr.funitems.item.HeadTextData;
import ru.rnr.funitems.network.HeadSignPayloads;

/** Uses vanilla widgets and fonts; typing never sends packets until Save is pressed. */
public final class HeadSignScreen extends Screen {
    private final UUID token;
    private final String[] lines;
    private final EditBox[] fields = new EditBox[3];
    private int textFont;
    private int textSize;
    private int textColor;
    private boolean submitted;
    private int left;
    private int top;
    private int panelWidth;

    public HeadSignScreen(UUID token, HeadTextData text) {
        super(Component.translatable("screen.rnr_fun_items.head_sign"));
        this.token = token;
        lines = text.lines().toArray(String[]::new);
        textFont = text.font();
        textSize = text.size();
        textColor = text.color();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(320, width - 16);
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - 222) / 2);
        for (int i = 0; i < fields.length; i++) {
            int lineIndex = i;
            EditBox field = new EditBox(font, left + 8, top + 32 + i * 23, panelWidth - 16, 20,
                Component.translatable("screen.rnr_fun_items.line", i + 1));
            field.setMaxLength(HeadTextData.MAX_LINE_LENGTH);
            field.setValue(lines[i]);
            field.setFilter(value -> value.equals(HeadTextData.sanitizeLine(value)));
            field.setResponder(value -> lines[lineIndex] = value);
            fields[i] = addRenderableWidget(field);
        }
        int buttonWidth = (panelWidth - 20) / 3;
        addRenderableWidget(Button.builder(fontLabel(), button -> {
            textFont = (textFont + 1) % HeadTextData.FONT_COUNT;
            button.setMessage(fontLabel());
        }).bounds(left + 8, top + 104, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(sizeLabel(), button -> {
            textSize = (textSize + 1) % HeadTextData.SIZE_COUNT;
            button.setMessage(sizeLabel());
        }).bounds(left + 10 + buttonWidth, top + 104, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(colorLabel(), button -> {
            textColor = (textColor + 1) % HeadTextData.COLOR_COUNT;
            button.setMessage(colorLabel());
        }).bounds(left + 12 + buttonWidth * 2, top + 104, buttonWidth, 20).build());
        int halfWidth = (panelWidth - 20) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> save())
            .bounds(left + 8, top + 193, halfWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
            .bounds(left + 12 + halfWidth, top + 193, halfWidth, 20).build());
        setInitialFocus(fields[0]);
    }

    private Component fontLabel() {
        return HeadTextAppearance.fontName(textFont);
    }

    private Component sizeLabel() {
        return Component.translatable("screen.rnr_fun_items.size", HeadTextAppearance.sizePercent(textSize));
    }

    private Component colorLabel() {
        return HeadTextAppearance.colorName(textColor);
    }

    private HeadTextData data() {
        return new HeadTextData(lines[0], lines[1], lines[2], textFont, textSize, textColor);
    }

    private void save() {
        if (!submitted && minecraft.getConnection() != null) {
            submitted = true;
            PacketDistributor.sendToServer(new HeadSignPayloads.Save(token, data()));
        }
        onClose();
    }

    @Override
    public void removed() {
        if (!submitted && minecraft.getConnection() != null) {
            PacketDistributor.sendToServer(new HeadSignPayloads.Cancel(token));
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == 257 || key == 335) {
            if (hasControlDown()) save();
            else for (int i = 0; i < fields.length; i++) {
                if (fields[i].isFocused()) {
                    setFocused(fields[(i + 1) % fields.length]);
                    break;
                }
            }
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.fill(left, top, left + panelWidth, top + 222, 0xE8202020);
        graphics.renderOutline(left, top, panelWidth, 222, 0xFF808080);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top + 7, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("screen.rnr_fun_items.limit"), width / 2, top + 21, 0xAAAAAA);
        graphics.drawCenteredString(font, Component.translatable("screen.rnr_fun_items.preview"), width / 2, top + 132, 0xAAAAAA);
        HeadTextData text = data();
        int widest = 1;
        for (String line : lines) {
            widest = Math.max(widest, font.width(HeadTextAppearance.line(line, text)));
        }
        // Fit both dimensions: 500% previews must not overlap the Save/Cancel buttons.
        float scale = HeadTextAppearance.previewScale(textSize, widest, 20 + font.lineHeight, panelWidth - 24, 40);
        graphics.enableScissor(left + 8, top + 145, left + panelWidth - 8, top + 188);
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2.0F, top + 146, 0);
        graphics.pose().scale(scale, scale, 1);
        for (int i = 0; i < lines.length; i++) {
            graphics.drawCenteredString(font, HeadTextAppearance.line(lines[i], text), 0, i * 10, 0xFFFFFF);
        }
        graphics.pose().popPose();
        graphics.disableScissor();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
