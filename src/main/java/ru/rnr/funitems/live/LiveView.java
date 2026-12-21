package ru.rnr.funitems.live;

import java.util.function.Consumer;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;

/** Combined packet subscriptions only. The distance manager still sees the real body. */
public record LiveView(ChunkTrackingView.Positioned body, ChunkTrackingView.Positioned camera)
    implements ChunkTrackingView {
    @Override public boolean contains(int x, int z, boolean edge) {
        return body.contains(x, z, edge) || camera.contains(x, z, edge);
    }
    @Override public void forEach(Consumer<ChunkPos> action) {
        body.forEach(action);
        camera.forEach(p -> { if (!body.contains(p)) action.accept(p); });
    }

    public static void update(ChunkTrackingView old, ChunkTrackingView next,
                              Consumer<ChunkPos> remove, Runnable centers, Consumer<ChunkPos> add) {
        var before = old instanceof LiveView l ? l.body : old;
        var after = next instanceof LiveView l ? l.body : next;
        // Transfer between caches explicitly when the body crosses the remote area.
        ChunkTrackingView.difference(before, after, p -> {
            if (old.contains(p)) remove.accept(p);
        }, remove);
        if (old instanceof LiveView l) l.camera.forEach(p -> {
            if (!before.contains(p) && !next.contains(p)) remove.accept(p);
        });
        centers.run();
        ChunkTrackingView.difference(before, after, add, p -> {
            if (next.contains(p)) add.accept(p);
        });
        if (next instanceof LiveView l) l.camera.forEach(p -> {
            if (!after.contains(p) && !old.contains(p)) add.accept(p);
        });
    }
}
