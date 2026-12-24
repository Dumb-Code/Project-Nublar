package net.dumbcode.projectnublar.printer.rule;

import net.dumbcode.projectnublar.machine.rule.RunClock;

/** The travel of the Egg Printer parts in model pixels and degrees. */
public final class PrinterPose {
    /** The drop of the platform with an item in the output. */
    public static final float PLATFORM_TRAVEL_PX = 0.5F;

    /** The needle tip is at 13.5 px and the platform rests at 3.5 px. */
    public static final float NEEDLE_GAP_PX = 10.0F;

    /** Start value for the smallest sweep on either axis. */
    private static final float MIN_REACH_PX = 0.5F;

    // The needle is 1 px wide at X = 8. The rail is 1 px deep at Z = 0.
    private static final float NEEDLE_LIMIT_PX = 7.5F;
    private static final float RAIL_LIMIT_PX = 5.5F;

    /** The ticks in one needle cycle. */
    public static final int RASTER_X_PERIOD_TICKS = 20;

    /** The ticks in one rail cycle. */
    public static final int RASTER_Z_PERIOD_TICKS = 4;

    /** The angle of the open lid. */
    public static final float LID_OPEN_DEGREES = 60.0F;

    /** The distance from the lowered platform to the needle tip. */
    public static final float EGG_ROOM_PX = NEEDLE_GAP_PX + PLATFORM_TRAVEL_PX;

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

    /** Returns the drop from rest. During a print the top of the shell stays at the tip. */
    public static float platformTargetPx(boolean active, EggShow egg, float scaledCutPx) {
        if (!active) {
            return 0;
        }
        return egg == EggShow.PRINTING ? scaledCutPx - NEEDLE_GAP_PX : PLATFORM_TRAVEL_PX;
    }

    /** Returns the cut before scaling. No layer prints during the rise. */
    public static float printCutPx(
            RunClock clock, float heightPx, long gameTime, float partialTick) {
        if (rising(clock, gameTime)) {
            return 0;
        }
        return eggCutPx(clock.fractionAt(gameTime, partialTick), heightPx);
    }

    static boolean rising(RunClock clock, long gameTime) {
        int ticks = clock.ticksAt(gameTime);
        return ticks < Blend.TICKS && ticks < clock.runTimeTicks();
    }

    /** Returns the drop for a frame or a server change. Only paid ticks lift the platform. */
    public static float dropPx(
            Blend platform,
            EggShow egg,
            RunClock clock,
            float scaledCutPx,
            long gameTime,
            float partialTick) {
        float target = platformTargetPx(platform.active(), egg, scaledCutPx);
        if (egg != EggShow.PRINTING) {
            return platform.value(target, gameTime, partialTick);
        }
        if (!rising(clock, gameTime)) {
            return target;
        }
        float part = clock.running() && gameTime >= clock.edgeGameTime() ? partialTick : 0;
        // Give the blend the elapsed run time, even if the clock paused after the flip.
        return platform.value(target, platform.flipGameTime() + clock.ticksAt(gameTime), part);
    }

    /** Returns the sweep along X for the drawn width, within the two side walls. */
    public static float needleXPx(float widthPx, double runTicks) {
        float reach = Math.clamp(widthPx / 2, MIN_REACH_PX, NEEDLE_LIMIT_PX);
        return reach * triangle(runTicks, RASTER_X_PERIOD_TICKS);
    }

    /** Returns the sweep along Z for the drawn depth, clear of the back wall at Z = 6. */
    public static float railZPx(float depthPx, double runTicks) {
        float reach = Math.clamp(depthPx / 2, MIN_REACH_PX, RAIL_LIMIT_PX);
        return reach * triangle(runTicks, RASTER_Z_PERIOD_TICKS);
    }

    /** Returns the height of the printed shell, rounded down until the egg is complete. */
    public static float eggCutPx(float progress, float eggHeightPx) {
        if (progress >= 1) {
            return eggHeightPx;
        }
        return (float) Math.floor(progress * eggHeightPx / EGG_STEP_PX) * EGG_STEP_PX;
    }

    /** Fits the species' shell under the needle. A ghost has no measured height. */
    public static float eggScale(float eggHeightPx, float speciesScale) {
        return eggHeightPx > 0 ? Math.min(speciesScale, EGG_ROOM_PX / eggHeightPx) : speciesScale;
    }
}
