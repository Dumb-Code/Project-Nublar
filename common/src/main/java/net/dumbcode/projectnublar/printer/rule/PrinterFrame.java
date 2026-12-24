package net.dumbcode.projectnublar.printer.rule;

import net.dumbcode.projectnublar.machine.rule.RunClock;

/** The mutable pose of one printer. Each view reuses its own instance on one thread. */
public final class PrinterFrame {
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

    private double sweepTicks;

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
        float lidTarget = lid.active() ? PrinterPose.LID_OPEN_DEGREES : 0;
        lidDegrees = lid.value(lidTarget, gameTime, partialTick);

        needleXPx = 0;
        railZPx = 0;
        sweepTicks = 0;
        if (egg == EggShow.PRINTING && needle.active() && !PrinterPose.rising(clock, gameTime)) {
            sweepTicks = clock.fractionAt(gameTime, partialTick) * clock.runTimeTicks();
        }
    }

    /** Fits both sweeps to this frame's cut face in unscaled model pixels. */
    public void setReach(float widthPx, float depthPx) {
        needleXPx = PrinterPose.needleXPx(widthPx * eggScale, sweepTicks);
        railZPx = PrinterPose.railZPx(depthPx * eggScale, sweepTicks);
    }
}
