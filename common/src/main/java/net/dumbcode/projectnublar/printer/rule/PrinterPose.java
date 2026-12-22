package net.dumbcode.projectnublar.printer.rule;

/** The travel of the Egg Printer parts in model pixels and degrees. */
public final class PrinterPose {
    /** The full drop of the platform. */
    public static final float PLATFORM_TRAVEL_PX = 0.5F;

    /** The distance from the centre to each end of a sweep. */
    public static final float RASTER_PX = 2.0F;

    /** The ticks in one needle cycle. */
    public static final int RASTER_X_PERIOD_TICKS = 20;

    /** The ticks in one rail cycle. */
    public static final int RASTER_Z_PERIOD_TICKS = 4;

    /** The angle of the open lid. */
    public static final float LID_OPEN_DEGREES = 60.0F;

    /** The distance from the lowered platform to the needle tip. */
    public static final float EGG_ROOM_PX = 10.5F;

    /** The smallest step of the cut through an egg. */
    public static final float EGG_STEP_PX = 0.015625F;

    private PrinterPose() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns a linear wave that passes through 0, 1, 0 and -1 at successive quarter periods.
     *
     * @throws IllegalArgumentException if the period is not positive
     */
    public static float triangle(double ticks, int periodTicks) {
        if (periodTicks <= 0) {
            throw new IllegalArgumentException("Invalid period in ticks: " + periodTicks);
        }
        long whole = (long) Math.floor(ticks);
        return triangle(whole, ticks - whole, periodTicks);
    }

    private static float triangle(long whole, double partial, int periodTicks) {
        double phase = (Math.floorMod(whole, periodTicks) + partial) * 4 / periodTicks;
        if (phase < 1) {
            return (float) phase;
        }
        return (float) (phase < 3 ? 2 - phase : phase - 4);
    }

    /** Returns the target drop. Any item in the egg output holds the platform down. */
    public static float platformTargetPx(boolean active, EggShow egg, float progress) {
        if (!active) {
            return 0;
        }
        return egg == EggShow.PRINTING
                ? PLATFORM_TRAVEL_PX * Math.clamp(progress, 0.0F, 1.0F)
                : PLATFORM_TRAVEL_PX;
    }

    /** Returns the offset of the needle from the centre of the rail. */
    public static float needleXPx(float size, long gameTime, float partialTick) {
        return size * RASTER_PX * triangle(gameTime, partialTick, RASTER_X_PERIOD_TICKS);
    }

    /** Returns the offset of the rail from its centre. */
    public static float railZPx(float size, long gameTime, float partialTick) {
        return size * RASTER_PX * triangle(gameTime, partialTick, RASTER_Z_PERIOD_TICKS);
    }

    /** Returns the height of the printed shell, rounded down until the egg is complete. */
    public static float eggCutPx(float progress, float eggHeightPx) {
        if (progress >= 1) {
            return eggHeightPx;
        }
        return (float) Math.floor(progress * eggHeightPx / EGG_STEP_PX) * EGG_STEP_PX;
    }

    /** Returns the scale that fits the egg under the needle without enlarging it. */
    public static float eggScale(float eggHeightPx) {
        return eggHeightPx > EGG_ROOM_PX ? EGG_ROOM_PX / eggHeightPx : 1;
    }
}
