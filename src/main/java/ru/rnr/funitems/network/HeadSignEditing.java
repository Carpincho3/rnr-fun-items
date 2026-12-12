package ru.rnr.funitems.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.item.HeadSignItem;
import ru.rnr.funitems.registry.ModDataComponents;
import ru.rnr.funitems.registry.ModItems;

/** Main-server-thread sessions: at most one per player, no ticking task. */
@EventBusSubscriber(modid = RNRFunItems.MOD_ID)
public final class HeadSignEditing {
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final long SESSION_LIFETIME_NANOS = 10L * 60 * 1_000_000_000;

    private record Session(UUID token, InteractionHand hand, int slot, ItemStack stack, long openedAt) {}

    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.HEAD_SIGN.get())) return;
        UUID token = UUID.randomUUID();
        SESSIONS.put(player.getUUID(), new Session(token, hand, player.getInventory().selected, stack, System.nanoTime()));
        PacketDistributor.sendToPlayer(player, new HeadSignPayloads.Open(token, HeadSignItem.text(stack)));
    }

    public static void save(HeadSignPayloads.Save payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !session.token.equals(payload.token())) return;
        SESSIONS.remove(player.getUUID());
        ItemStack held = player.getItemInHand(session.hand);
        if (!player.isAlive() || player.isSpectator() || held != session.stack || !held.is(ModItems.HEAD_SIGN.get())
            || (session.hand == InteractionHand.MAIN_HAND && player.getInventory().selected != session.slot)
            || System.nanoTime() - session.openedAt > SESSION_LIFETIME_NANOS) {
            player.displayClientMessage(Component.translatable("message.rnr_fun_items.head_sign_expired"), true);
            return;
        }
        held.set(ModDataComponents.HEAD_TEXT.get(), payload.text());
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("message.rnr_fun_items.head_sign_saved"), true);
    }

    public static void cancel(HeadSignPayloads.Cancel payload, IPayloadContext context) {
        Session session = SESSIONS.get(context.player().getUUID());
        if (session != null && session.token.equals(payload.token())) {
            SESSIONS.remove(context.player().getUUID());
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        SESSIONS.clear();
    }

    private HeadSignEditing() {}
}
