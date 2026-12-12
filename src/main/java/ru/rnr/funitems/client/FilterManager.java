package ru.rnr.funitems.client;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.item.FilterGlassesItem;
import ru.rnr.funitems.item.FilterMode;
import ru.rnr.funitems.registry.ModItems;

@OnlyIn(Dist.CLIENT)
public final class FilterManager {
    private static FilterMode activeMode = FilterMode.OFF;
    private static PostChain ownedEffect;
    private static boolean warnedAboutShaderPack;
    private static boolean warnedAboutFailure;
    private static Method irisGetInstance;
    private static Method irisIsShaderPackInUse;
    private static boolean irisReflectionReady;

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || !minecraft.options.getCameraType().isFirstPerson()) {
            restoreVanillaEffect(minecraft);
            return;
        }

        FilterMode requested = equippedMode(minecraft);
        if (requested == FilterMode.OFF) {
            restoreVanillaEffect(minecraft);
            warnedAboutShaderPack = false;
            return;
        }

        if (isIrisShaderPackActive()) {
            restoreVanillaEffect(minecraft);
            if (!warnedAboutShaderPack) {
                minecraft.player.displayClientMessage(Component.translatable("message.rnr_fun_items.filter_shaderpack_disabled"), true);
                warnedAboutShaderPack = true;
            }
            return;
        }

        warnedAboutShaderPack = false;
        if (requested != activeMode || minecraft.gameRenderer.currentEffect() != ownedEffect) {
            apply(minecraft, requested);
        }
    }

    private static FilterMode equippedMode(Minecraft minecraft) {
        ItemStack glasses = minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
        return glasses.is(ModItems.FILTER_GLASSES.get()) ? FilterGlassesItem.getMode(glasses) : FilterMode.OFF;
    }

    private static void apply(Minecraft minecraft, FilterMode mode) {
        try {
            ResourceLocation shader = ResourceLocation.fromNamespaceAndPath(
                RNRFunItems.MOD_ID, "shaders/post/" + mode.shader() + ".json");
            minecraft.gameRenderer.loadEffect(shader);
            ownedEffect = minecraft.gameRenderer.currentEffect();
            activeMode = ownedEffect == null ? FilterMode.OFF : mode;
            if (ownedEffect == null && !warnedAboutFailure) {
                warnedAboutFailure = true;
                minecraft.player.displayClientMessage(Component.translatable("message.rnr_fun_items.filter_failed"), true);
            }
        } catch (Throwable error) {
            RNRFunItems.LOGGER.error("Vision filter {} was disabled after a safe rendering failure", mode, error);
            ownedEffect = null;
            activeMode = FilterMode.OFF;
            if (!warnedAboutFailure) {
                warnedAboutFailure = true;
                minecraft.player.displayClientMessage(Component.translatable("message.rnr_fun_items.filter_failed"), true);
            }
        }
    }

    private static void restoreVanillaEffect(Minecraft minecraft) {
        boolean hadOurFilter = activeMode != FilterMode.OFF || ownedEffect != null;
        if (hadOurFilter) {
            // Explicitly close the chain. checkEntityPostEffect alone can miss a chain
            // that Minecraft recreated after a resize or resource reload, leaving the
            // last glasses filter active after unequipping or cycling to OFF.
            minecraft.gameRenderer.shutdownEffect();
            minecraft.gameRenderer.checkEntityPostEffect(minecraft.getCameraEntity());
        }
        ownedEffect = null;
        activeMode = FilterMode.OFF;
    }

    private static boolean isIrisShaderPackActive() {
        try {
            if (!irisReflectionReady) {
                irisReflectionReady = true;
                Class<?> irisApi = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisGetInstance = irisApi.getMethod("getInstance");
                irisIsShaderPackInUse = irisApi.getMethod("isShaderPackInUse");
            }
            if (irisGetInstance == null || irisIsShaderPackInUse == null) {
                return false;
            }
            Object instance = irisGetInstance.invoke(null);
            return Boolean.TRUE.equals(irisIsShaderPackInUse.invoke(instance));
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (Throwable error) {
            RNRFunItems.LOGGER.warn("Unable to query Iris safely; disabling post filters for this check", error);
            return true;
        }
    }

    public static ItemStack equippedGlasses() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack glasses = minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
        return glasses.is(ModItems.FILTER_GLASSES.get()) ? glasses : ItemStack.EMPTY;
    }

    private FilterManager() {
    }
}
