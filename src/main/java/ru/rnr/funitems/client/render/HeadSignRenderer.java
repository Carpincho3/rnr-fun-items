package ru.rnr.funitems.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.client.HeadTextAppearance;
import ru.rnr.funitems.item.HeadSignItem;
import ru.rnr.funitems.item.HeadTextData;
import ru.rnr.funitems.registry.ModItems;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class HeadSignRenderer {
    private static final Map<HeadTextData, List<Component>> CACHE = new LinkedHashMap<>(128, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<HeadTextData, List<Component>> entry) { return size() > 128; }
    };

    @SubscribeEvent
    public static void render(RenderLivingEvent.Post<?, ?> event) {
        var entity = event.getEntity();
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (!stack.is(ModItems.HEAD_SIGN.get())) return;
        Minecraft minecraft = Minecraft.getInstance();
        // This is worn world text, not a nameplate: sneaking, invisibility and F1 do not hide it.
        if (minecraft.level == null || minecraft.getEntityRenderDispatcher().distanceToSqr(entity) > 32 * 32) return;
        HeadTextData text = HeadSignItem.text(stack);
        List<Component> lines = CACHE.computeIfAbsent(text, value -> value.lines().stream()
            .filter(line -> !line.isBlank()).map(line -> HeadTextAppearance.line(line, value)).toList());
        if (lines.isEmpty()) return;
        Font font = minecraft.font;
        int widest = 1;
        for (Component line : lines) widest = Math.max(widest, font.width(line));
        float scale = HeadTextAppearance.worldScale(text.size(), widest);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() + 0.8F, 0);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(scale, -scale, scale);
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            // NORMAL is depth-tested; background=0 keeps the label completely transparent.
            font.drawInBatch(line, -font.width(line) / 2F, (i - lines.size() + 1) * 10F, 0xFFFFFFFF,
                true, pose.last().pose(), event.getMultiBufferSource(), Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private HeadSignRenderer() {}
}
