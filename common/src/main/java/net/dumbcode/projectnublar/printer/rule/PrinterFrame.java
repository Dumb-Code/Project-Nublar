package net.dumbcode.projectnublar.printer.rule;

import net.dumbcode.projectnublar.machine.rule.RunClock;

/** The mutable pose of one printer. Each view reuses its own instance on one thread. */
public final class PrinterFrame {
    /** Start value for a five-tick clock correction plus sync delay and player latency. */
    private static final int MAX_CORRECTION_TICKS = 20;

    /** The distance the platform has moved down from its rest position. */
    public float dropPx;

    /** The needle offset along the rail. */
    public float needleXPx;

    /** The rail offset along the printer. */
    public float railZPx;

    /** The angle of the lid from shut. */
    public float lidDegrees;

    /** The visible height of the printed egg before scaling. */
    public float eggCutPx;

    /** The scale of the egg on the platform. */
    public float eggScale;

    /** The kind of egg to draw. */
    public EggShow egg = EggShow.NONE;

    private long runStart;
    private float drawnProgress;
    private double sweepTicks;
    private float returnFromXPx;
    private float returnFromZPx;

    /** Samples a shell of the original size. */
    public void set(
            Blend platform,
            Blend needle,
            Blend lid,
            RunClock clock,
            EggShow egg,
            float eggHeightPx,
            long gameTime,
            float partialTick) {
        set(platform, needle, lid, clock, egg, eggHeightPx, 1F, gameTime, partialTick);
    }

    /** Samples the run before the renderer measures the cut face with {@link #setReach}. */
    public void set(
            Blend platform,
            Blend needle,
            Blend lid,
            RunClock clock,
            EggShow egg,
            float eggHeightPx,
            float speciesScale,
            long gameTime,
            float partialTick) {
        float lidTarget = lid.active() ? PrinterPose.LID_OPEN_DEGREES : 0;
        lidDegrees = lid.value(lidTarget, gameTime, partialTick);

        if (egg == EggShow.PRINTING) {
            float progress = clock.fractionAt(gameTime, partialTick);
            // Settled prints share a start tick. A load or speed change can put the new
            // pose much farther back than a clock correction.
            if (this.egg == EggShow.PRINTING
                    && runStart == platform.flipGameTime()
                    && progress < drawnProgress
                    && (drawnProgress - progress) * clock.runTimeTicks() <= MAX_CORRECTION_TICKS) {
                return;
            }
            runStart = platform.flipGameTime();
            drawnProgress = progress;
        } else if (this.egg == EggShow.PRINTING) {
            // The clock and cut are gone. Return from the last offsets the player saw.
            returnFromXPx = needleXPx;
            returnFromZPx = railZPx;
        }

        this.egg = egg;
        eggScale = PrinterPose.eggScale(eggHeightPx, speciesScale);
        eggCutPx =
                switch (egg) {
                    case PRINTING ->
                            PrinterPose.printCutPx(clock, eggHeightPx, gameTime, partialTick);
                    case READY -> eggHeightPx;
                    case NONE, GHOST -> 0;
                };
        dropPx =
                PrinterPose.dropPx(
                        platform, egg, clock, eggCutPx * eggScale, gameTime, partialTick);
        if (egg == EggShow.PRINTING) {
            needleXPx = 0;
            railZPx = 0;
            sweepTicks =
                    needle.active() && !PrinterPose.rising(clock, gameTime)
                            ? drawnProgress * clock.runTimeTicks()
                            : 0;
        } else {
            float remaining = needle.value(0, gameTime, partialTick);
            needleXPx = remaining > 0 ? returnFromXPx * remaining : 0;
            railZPx = remaining > 0 ? returnFromZPx * remaining : 0;
        }
    }

    /** Fits both sweeps to this frame's cut face in unscaled model pixels. */
    public void setReach(float widthPx, float depthPx) {
        if (egg != EggShow.PRINTING) {
            return;
        }
        needleXPx = PrinterPose.needleXPx(widthPx * eggScale, sweepTicks);
        railZPx = PrinterPose.railZPx(depthPx * eggScale, sweepTicks);
    }
}
