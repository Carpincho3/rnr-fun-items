package ru.rnr.funitems.client;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.function.LongConsumer;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.registry.ModBlocks;

/** Only the client thread reads or writes the index. Full chunk packets replace the previous entry. */
@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class ClientAcousticIndex {
    private static final Predicate<BlockState> ACOUSTIC = state -> kind(state) != 0;
    private static final Long2ObjectOpenHashMap<ChunkEntry> CHUNKS = new Long2ObjectOpenHashMap<>();
    private static ClientLevel level;
    private static int generation;

    private record ChunkEntry(LevelChunk chunk, LongOpenHashSet barriers, LongOpenHashSet signs) {
        ChunkEntry(LevelChunk chunk) {
            this(chunk, new LongOpenHashSet(), new LongOpenHashSet());
        }

        LongOpenHashSet positions(int kind) {
            return kind == 1 ? barriers : signs;
        }

        boolean isEmpty() {
            return barriers.isEmpty() && signs.isEmpty();
        }
    }

    private static int kind(BlockState state) {
        if (state.is(ModBlocks.SOUND_BARRIER.get()) || state.is(ModBlocks.SOUND_FIELD.get())) return 1;
        return state.is(ModBlocks.SILENCE_SIGN.get()) ? 2 : 0;
    }

    @SubscribeEvent
    public static void onChunkData(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ClientLevel world) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        if (level != world) {
            clear();
            level = world;
        }
        ChunkEntry entry = null;
        ChunkPos pos = chunk.getPos();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            var section = chunk.getSection(i);
            if (section.hasOnlyAir() || !section.maybeHas(ACOUSTIC)) continue;
            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int type = kind(section.getBlockState(x, y, z));
                        if (type == 0) continue;
                        if (entry == null) entry = new ChunkEntry(chunk);
                        entry.positions(type).add(BlockPos.asLong(pos.getMinBlockX() + x, baseY + y, pos.getMinBlockZ() + z));
                    }
                }
            }
        }
        if (entry == null) {
            if (CHUNKS.remove(pos.toLong()) != null) generation++;
        } else {
            CHUNKS.put(pos.toLong(), entry);
            generation++;
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel world && event.getChunk() instanceof LevelChunk chunk) {
            forgetChunk(world, chunk);
        }
    }

    public static void onBlockChanged(ClientLevel world, LevelChunk chunk, BlockPos pos, BlockState before, BlockState requested) {
        if (level != world) return;
        int oldKind = kind(before);
        if (oldKind == 0 && kind(requested) == 0) return;
        int newKind = kind(chunk.getBlockState(pos));
        if (oldKind == newKind || world.getChunkSource().getChunk(chunk.getPos().x, chunk.getPos().z, false) != chunk) return;
        long key = chunk.getPos().toLong();
        ChunkEntry entry = CHUNKS.get(key);
        if (entry == null || entry.chunk() != chunk) {
            if (newKind == 0) return;
            entry = new ChunkEntry(chunk);
            CHUNKS.put(key, entry);
        }
        if (oldKind != 0) entry.positions(oldKind).remove(pos.asLong());
        if (newKind != 0) entry.positions(newKind).add(pos.asLong());
        if (entry.isEmpty()) CHUNKS.remove(key);
        generation++;
    }

    public static void forgetChunk(ClientLevel world, LevelChunk chunk) {
        if (level != world) return;
        long key = chunk.getPos().toLong();
        ChunkEntry entry = CHUNKS.get(key);
        if (entry != null && entry.chunk() == chunk) {
            CHUNKS.remove(key);
            generation++;
        }
    }

    /** The vanilla cache can discard chunks when its view center or radius changes without posting Unload. */
    public static void prune(ClientLevel world) {
        if (level != world || CHUNKS.isEmpty()) return;
        var iterator = CHUNKS.values().iterator();
        while (iterator.hasNext()) {
            LevelChunk chunk = iterator.next().chunk();
            ChunkPos pos = chunk.getPos();
            if (world.getChunkSource().getChunk(pos.x, pos.z, false) != chunk) {
                iterator.remove();
                generation++;
            }
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel world && level == world) clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        CHUNKS.clear();
        level = null;
        generation++;
        AcousticSoundHandler.clearTrackedSounds();
    }

    public static boolean isEmpty(ClientLevel world) {
        return level != world || CHUNKS.isEmpty();
    }

    public static int generation() {
        return generation;
    }

    public static void forNearbyBarriers(ClientLevel world, Vec3 point, int radius, LongConsumer visitor) {
        if (isEmpty(world)) return;
        for (int z = section(point.z - radius); z <= section(point.z + radius); z++) {
            for (int x = section(point.x - radius); x <= section(point.x + radius); x++) {
                ChunkEntry chunk = CHUNKS.get(ChunkPos.asLong(x, z));
                if (chunk != null) chunk.barriers().forEach(visitor);
            }
        }
    }

    public static boolean hasSignNear(Vec3 point, int radius) {
        int maxZ = section(point.z + radius);
        int maxX = section(point.x + radius);
        for (int z = section(point.z - radius); z <= maxZ; z++) {
            for (int x = section(point.x - radius); x <= maxX; x++) {
                ChunkEntry chunk = CHUNKS.get(ChunkPos.asLong(x, z));
                if (chunk == null) continue;
                var signs = chunk.signs().iterator();
                while (signs.hasNext()) {
                    long pos = signs.nextLong();
                    double dx = point.x - (BlockPos.getX(pos) + .5);
                    double dy = point.y - (BlockPos.getY(pos) + .5);
                    double dz = point.z - (BlockPos.getZ(pos) + .5);
                    if (dx * dx + dy * dy + dz * dz <= radius * radius) return true;
                }
            }
        }
        return false;
    }

    public static boolean crossesBarrier(Vec3 from, Vec3 to) {
        // Walk only the columns intersected by the ray before doing any block-level work.
        Vec3 start = new Vec3(from.x / 16, 0, from.z / 16);
        Vec3 end = new Vec3(to.x / 16, 0, to.z / 16);
        if (!BlockGetter.traverseBlocks(start, end, CHUNKS, (chunks, column) -> {
            ChunkEntry entry = chunks.get(ChunkPos.asLong(column.getX(), column.getZ()));
            return entry != null && !entry.barriers().isEmpty() ? Boolean.TRUE : null;
        }, chunks -> {
            ChunkEntry entry = chunks.get(ChunkPos.asLong(section(from.x), section(from.z)));
            return entry != null && !entry.barriers().isEmpty();
        })) return false;
        return BlockGetter.traverseBlocks(from, to, CHUNKS, (chunks, pos) ->
            hasBarrier(chunks, pos) ? Boolean.TRUE : null, chunks -> from.equals(to) && hasBarrier(chunks, BlockPos.containing(from)));
    }

    private static boolean hasBarrier(Long2ObjectOpenHashMap<ChunkEntry> chunks, BlockPos pos) {
        ChunkEntry entry = chunks.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        return entry != null && entry.barriers().contains(pos.asLong());
    }

    private static int section(double coordinate) {
        return Mth.floor(coordinate) >> 4;
    }

    private ClientAcousticIndex() {}
}
