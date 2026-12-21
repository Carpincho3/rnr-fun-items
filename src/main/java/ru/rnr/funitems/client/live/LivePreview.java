package ru.rnr.funitems.client.live;

import static ru.rnr.funitems.live.LivePackets.*;
import com.mojang.blaze3d.pipeline.TextureTarget;
import org.lwjgl.system.MemoryUtil;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import ru.rnr.funitems.RNRFunItems;

final class LivePreview implements AutoCloseable {
    private final DynamicTexture texture = new DynamicTexture(WIDTH, HEIGHT, false);
    final ResourceLocation id;

    LivePreview(UUID key) {
        id = ResourceLocation.fromNamespaceAndPath(RNRFunItems.MOD_ID, "live/" + key);
        Minecraft.getInstance().getTextureManager().register(id, texture);
    }
    void update(byte[] data) {
        var image = texture.getPixels();
        if (image == null || data.length != PIXELS) return;
        for (int i = 0; i < PIXELS; i++) {
            int v = data[i] & 255;
            image.setPixelRGBA(i % WIDTH, i / WIDTH,
                0xff000000 | ((v & 3) * 85 << 16) | (((v >> 2) & 7) * 255 / 7 << 8) | ((v >> 5) * 255 / 7));
        }
        texture.upload();
    }

    /** Downsample on the GPU. Only 57.6 KB crosses the bus, then one RGB332 byte per pixel on the wire. */
    static void capture(Minecraft mc, UUID token) {
        var source = mc.getMainRenderTarget();
        if (source.width < WIDTH || source.height < HEIGHT
            || GL11.glGetInteger(GL30.GL_PIXEL_PACK_BUFFER_BINDING) != 0) return;
        int rowLength = GL11.glGetInteger(GL11.GL_PACK_ROW_LENGTH);
        int skipRows = GL11.glGetInteger(GL11.GL_PACK_SKIP_ROWS);
        int skipPixels = GL11.glGetInteger(GL11.GL_PACK_SKIP_PIXELS);
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        TextureTarget preview = null;
        try {
            preview = new TextureTarget(WIDTH, HEIGHT, false, Minecraft.ON_OSX);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, preview.frameBufferId);
            int w = Math.min(source.width, source.height * WIDTH / HEIGHT);
            int h = w * HEIGHT / WIDTH;
            int x = (source.width - w) / 2, y = (source.height - h) / 2;
            GL30.glBlitFramebuffer(x, y, x + w, y + h, 0, HEIGHT, WIDTH, 0, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, preview.frameBufferId);
            var image = MemoryUtil.memAlloc(PIXELS * 4);
            try {
                GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, 0);
                GL11.glPixelStorei(GL11.GL_PACK_SKIP_ROWS, 0);
                GL11.glPixelStorei(GL11.GL_PACK_SKIP_PIXELS, 0);
                GL11.glReadPixels(0, 0, WIDTH, HEIGHT, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, image);
                byte[] pixels = new byte[PIXELS];
                for (int i = 0; i < PIXELS; i++) {
                    int color = image.getInt(i * 4);
                    pixels[i] = (byte)((color & 224) | ((color >> 11) & 28) | ((color >> 22) & 3));
                }
                PacketDistributor.sendToServer(new Request(Action.PICTURE, token, "", pixels));
            } finally {
                GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, rowLength);
                GL11.glPixelStorei(GL11.GL_PACK_SKIP_ROWS, skipRows);
                GL11.glPixelStorei(GL11.GL_PACK_SKIP_PIXELS, skipPixels);
                MemoryUtil.memFree(image);
            }
        } finally {
            if (preview != null) preview.destroyBuffers();
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        }
    }

    @Override public void close() {
        Minecraft.getInstance().getTextureManager().release(id);
    }
}
