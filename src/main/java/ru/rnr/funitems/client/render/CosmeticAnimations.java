package ru.rnr.funitems.client.render;

/** Render-time motion only: fractional ticks keep it smooth without network updates. */
public final class CosmeticAnimations {
    public static final float HALO_TURN_TICKS = 1200F;
    public static final float HALO_BOB_TICKS = 100F;
    public static final float HALO_BOB_AMPLITUDE = 0.02F;

    public static float haloRotation(float ticks) {
        return (ticks % HALO_TURN_TICKS) * (360F / HALO_TURN_TICKS);
    }

    public static float haloOffset(float ticks) {
        return (float) Math.sin((ticks % HALO_BOB_TICKS) * (Math.PI * 2 / HALO_BOB_TICKS)) * HALO_BOB_AMPLITUDE;
    }

    private CosmeticAnimations() {}
}
