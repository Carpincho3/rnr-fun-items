package ru.rnr.funitems.client;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import ru.rnr.funitems.RNRFunItems;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class AcousticSoundHandler {
    private static final int SILENCE_RADIUS = 8;
    private static final double MAX_TRACE_DISTANCE_SQR = 112.0 * 112.0;
    private static final int MAX_CACHE_ENTRIES = 512;
    private static final Map<DecisionKey, Boolean> DECISIONS = new LinkedHashMap<>(MAX_CACHE_ENTRIES, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<DecisionKey, Boolean> eldest) {
            return size() > MAX_CACHE_ENTRIES;
        }
    };
    private static final Map<SoundInstance, ChannelAccess.ChannelHandle> MUTED_STATIC = new IdentityHashMap<>();
    private static int soundTick;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlaySound(PlaySoundEvent event) {
        Minecraft client = Minecraft.getInstance();
        SoundInstance sound = event.getSound();
        if (client.isSameThread() && sound != null && !isPersistent(sound) && shouldMute(sound, client)) {
            event.setSound(null);
        }
    }

    public static float acousticVolume(SoundInstance sound, float volume) {
        Minecraft client = Minecraft.getInstance();
        if (volume > 0 && isPersistent(sound) && client.isSameThread() && shouldMute(sound, client)) {
            // SoundEngine treats a zero volume as a reason to stop/skip a channel in some paths.
            return Float.MIN_NORMAL;
        }
        return volume;
    }

    private static boolean isPersistent(SoundInstance sound) {
        return sound instanceof TickableSoundInstance || sound.isLooping() || sound.getSource() == SoundSource.RECORDS;
    }

    public static void onStaticStarted(SoundInstance sound, ChannelAccess.ChannelHandle handle) {
        Minecraft client = Minecraft.getInstance();
        if (handle != null && !(sound instanceof TickableSoundInstance) && isPersistent(sound)
            && client.isSameThread() && shouldMute(sound, client)) {
            MUTED_STATIC.put(sound, handle);
        }
    }

    public static void updateStaticSounds(Map<SoundInstance, ChannelAccess.ChannelHandle> active) {
        Minecraft client = Minecraft.getInstance();
        if ((++soundTick & 3) != 0 || client.level == null || client.player == null) return;
        if (MUTED_STATIC.isEmpty() && ClientAcousticIndex.isEmpty(client.level)) return;
        MUTED_STATIC.entrySet().removeIf(entry -> active.get(entry.getKey()) != entry.getValue());
        active.forEach((sound, channel) -> {
            if (sound.isRelative() || sound instanceof TickableSoundInstance || !isPersistent(sound)) return;
            boolean muted = shouldMute(sound, client);
            var old = MUTED_STATIC.get(sound);
            if (muted && old != channel) {
                MUTED_STATIC.put(sound, channel);
                channel.execute(source -> source.setVolume(0));
            } else if (!muted && old == channel) {
                MUTED_STATIC.remove(sound);
                float categoryVolume = sound.getSource() == SoundSource.MASTER ? 1 : client.options.getSoundSourceVolume(sound.getSource());
                float volume = Math.clamp(sound.getVolume() * categoryVolume, 0F, 1F);
                channel.execute(source -> source.setVolume(volume));
            }
        });
    }

    private static boolean shouldMute(SoundInstance sound, Minecraft client) {
        if (sound.isRelative() || client.level == null || client.player == null || ClientAcousticIndex.isEmpty(client.level)) return false;
        Vec3 listener = client.gameRenderer.getMainCamera().getPosition();
        Vec3 source = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        if (source.distanceToSqr(listener) > MAX_TRACE_DISTANCE_SQR) return false;
        // Exact coordinates retain the 8-block boundary and distinguish rays within the same pair of blocks.
        var key = new DecisionKey(source, listener, ClientAcousticIndex.generation());
        Boolean muted = DECISIONS.get(key);
        if (muted == null) {
            muted = ClientAcousticIndex.hasSignNear(source, SILENCE_RADIUS) || ClientAcousticIndex.crossesBarrier(source, listener);
            DECISIONS.put(key, muted);
        }
        return muted;
    }

    public static void clearTrackedSounds() {
        MUTED_STATIC.clear();
        DECISIONS.clear();
    }

    private record DecisionKey(Vec3 source, Vec3 listener, int generation) {}

    private AcousticSoundHandler() {}
}
