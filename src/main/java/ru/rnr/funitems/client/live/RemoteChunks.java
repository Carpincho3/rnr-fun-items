package ru.rnr.funitems.client.live;

import net.minecraft.server.level.ChunkTrackingView;

public interface RemoteChunks {
    record Area(int bodyX, int bodyZ, int bodyRadius, int x, int z, int radius) {
        public boolean remote(int cx, int cz) {
            return ChunkTrackingView.isWithinDistance(x, z, radius, cx, cz, true)
                && !ChunkTrackingView.isWithinDistance(bodyX, bodyZ, bodyRadius, cx, cz, true);
        }
    }
    Area rnr$area();
    void rnr$remote(int x, int z, int packed);
}
