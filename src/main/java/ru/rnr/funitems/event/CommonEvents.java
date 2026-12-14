package ru.rnr.funitems.event;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.block.SoundBarrierBlock;
import ru.rnr.funitems.command.RnrCommands;
import ru.rnr.funitems.saved.KeepInventorySavedData;
import top.theillusivec4.curios.api.event.CurioDropsEvent;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID)
public final class CommonEvents {
    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        RnrCommands.register(event.getDispatcher());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void captureInventory(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KeepInventorySavedData data = KeepInventorySavedData.get(player.getServer());
            if (data.isEnabled(player.getUUID())) {
                data.capture(player);
            } else {
                data.discardPending(player.getUUID());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void cancelInventoryDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
            && KeepInventorySavedData.get(player.getServer()).isEnabled(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void cancelCurioDrops(CurioDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
            && KeepInventorySavedData.get(player.getServer()).isEnabled(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void cancelExperienceDrops(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
            && KeepInventorySavedData.get(player.getServer()).isEnabled(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void restoreInventory(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) {
            KeepInventorySavedData data = KeepInventorySavedData.get(player.getServer());
            // A previously protected death must be restored even if the setting changed.
            data.restore(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protectBarriers(BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() instanceof SoundBarrierBlock
            && !event.getPlayer().createCommandSourceStack().hasPermission(2)) {
            event.setCanceled(true);
            if (!event.getLevel().isClientSide()) {
                event.getPlayer().displayClientMessage(Component.translatable("message.rnr_fun_items.barrier_protected"), true);
            }
        }
    }

    private CommonEvents() {
    }
}
