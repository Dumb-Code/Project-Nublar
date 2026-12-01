package net.dumbcode.projectnublar.api.fossil;

import it.unimi.dsi.fastutil.HashCommon;

/** Position-dependent host tint for fossil overlays. */
public final class FossilOverlayTint {
    private static final int MAX_PERCENT = 90;

    private FossilOverlayTint() {
        throw new AssertionError();
    }

    /** Returns the fraction of host colour at this position, in whole percent steps up to 90%. */
    public static double strength(long positionSeed) {
        return Math.floorMod(HashCommon.murmurHash3(positionSeed), MAX_PERCENT + 1) / 100.0;
    }

    /** Returns an opaque tint interpolated from white towards the host colour. */
    public static int tint(int hostArgb, long positionSeed) {
        double strength = strength(positionSeed);
        int red = channel(hostArgb >>> 16, strength);
        int green = channel(hostArgb >>> 8, strength);
        int blue = channel(hostArgb, strength);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int channel(int host, double strength) {
        return 255 - (int) Math.round(strength * (255 - (host & 255)));
    }
}
