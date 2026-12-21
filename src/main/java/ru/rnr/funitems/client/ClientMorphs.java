package ru.rnr.funitems.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.morph.MorphState;
import ru.rnr.funitems.morph.Morphs;
import ru.rnr.funitems.network.MorphPayload;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class ClientMorphs {
    private static final Map<UUID, MorphPayload> FORMS = new HashMap<>();
    private static final Map<UUID, Mob> MODELS = new HashMap<>();

    public static boolean showName(Player player) {
        var info = FORMS.get(player.getUUID());
        return info != null && info.showName() && player != Minecraft.getInstance().player;
    }

    public static void receive(MorphPayload payload) {
        UUID id = payload.player();
        MODELS.remove(id);
        var type = Morphs.find(payload.form());
        if (type == null) FORMS.remove(id);
        else FORMS.put(id, payload);
        var level = Minecraft.getInstance().level;
        Player player = level == null ? null : level.getPlayerByUUID(id);
        if (player != null && MorphState.of(player) != type) {
            MorphState.set(player, type);
            if (payload.animate()) MorphParticles.play(player, type);
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof Player player) {
            var pending = FORMS.get(player.getUUID());
            if (pending != null) MorphState.set(player, Morphs.find(pending.form()));
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof Player player) {
            MODELS.remove(player.getUUID());
            FORMS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) clear();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); }

    private static void clear() {
        FORMS.clear();
        MODELS.clear();
    }

    @SubscribeEvent
    public static void render(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        var type = MorphState.of(player);
        if (type == null) return;
        event.setCanceled(true);
        var client = Minecraft.getInstance();
        if (player.isSpectator() || player.isInvisible() || player.level() != client.level) return;

        // A detached render model, never added to the level or ticked by its entity manager.
        Mob mob = MODELS.get(player.getUUID());
        if (mob == null || mob.getType() != type || mob.level() != player.level()) {
            mob = type.create(player.level());
            if (mob == null) return;
            if (showName(player)) {
                mob.setCustomName(player.getName());
                mob.setCustomNameVisible(true);
            }
            MODELS.put(player.getUUID(), mob);
        }
        if (mob.tickCount != player.tickCount) {
            mob.walkAnimation.update(player.walkAnimation.speed(), 1);
            mob.tickCount = player.tickCount;
        }
        mob.setPos(player.position());
        mob.xo = player.xo;
        mob.yo = player.yo;
        mob.zo = player.zo;
        mob.setYRot(player.getYRot());
        mob.yRotO = player.yRotO;
        mob.setXRot(player.getXRot());
        mob.xRotO = player.xRotO;
        mob.yHeadRot = player.yHeadRot;
        mob.yHeadRotO = player.yHeadRotO;
        mob.yBodyRot = player.yBodyRot;
        mob.yBodyRotO = player.yBodyRotO;
        mob.hurtTime = player.hurtTime;
        mob.deathTime = player.deathTime;
        mob.attackAnim = player.attackAnim;
        mob.oAttackAnim = player.oAttackAnim;
        mob.setDeltaMovement(player.getDeltaMovement());
        mob.setOnGround(player.onGround());
        var renderer = client.getEntityRenderDispatcher().getRenderer(mob);
        renderer.render(mob, player.getYRot(), event.getPartialTick(), event.getPoseStack(),
            event.getMultiBufferSource(), event.getPackedLight());
    }

    private ClientMorphs() {}
}
