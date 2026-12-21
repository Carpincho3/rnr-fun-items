package ru.rnr.funitems.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.blockentity.PedestalBlockEntity;
import ru.rnr.funitems.item.FilterGlassesItem;
import ru.rnr.funitems.network.CycleFilterPayload;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    public static final KeyMapping CYCLE_FILTER = new KeyMapping(
        "key.rnr_fun_items.cycle_filter",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_V,
        "key.categories.rnr_fun_items");

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.getConnection() == null) {
            FilterManager.tick();
            return;
        }

        while (CYCLE_FILTER.consumeClick()) {
            // Update the local armor stack immediately so switching to OFF closes
            // the post chain in this same client tick instead of waiting for the
            // server equipment packet to make a round trip.
            ItemStack glasses = FilterManager.equippedGlasses();
            if (!glasses.isEmpty()) {
                FilterGlassesItem.cycleMode(glasses);
            }
            PacketDistributor.sendToServer(new CycleFilterPayload());
        }

        FilterManager.tick();
    }

    @SubscribeEvent
    public static void renderMarkers(RenderLevelStageEvent event) {
        BarrierMarkerRenderer.render(event);
    }

    @SubscribeEvent
    public static void renderPedestalTooltip(RenderGuiEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (ru.rnr.funitems.client.live.LiveClient.watching() || client.level == null
            || client.player == null || client.screen != null || client.options.hideGui
            || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
            || !(client.level.getBlockEntity(hit.getBlockPos()) instanceof PedestalBlockEntity pedestal)) return;
        ItemStack stack = pedestal.getDisplayedItem();
        if (stack.isEmpty()) return;
        var graphics = event.getGuiGraphics();
        graphics.renderTooltip(client.font, stack, graphics.guiWidth() / 2, graphics.guiHeight() / 2);
    }

    private ClientEvents() {
    }
}
