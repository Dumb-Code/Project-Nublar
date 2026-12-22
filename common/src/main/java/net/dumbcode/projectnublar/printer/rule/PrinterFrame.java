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

    /** Replaces every field from the synced values and the time of this frame. */
    public void set(
            Blend platform,
            Blend needle,
            Blend lid,
            RunClock clock,
            EggShow egg,
            float eggHeightPx,
            long gameTime,
            float partialTick) {
        float progress =
                switch (egg) {
                    case PRINTING -> clock.fractionAt(gameTime, partialTick);
                    case READY -> 1;
                    case NONE, GHOST -> 0;
                };
        float target = PrinterPose.platformTargetPx(platform.active(), egg, progress);
        dropPx = platform.value(target, gameTime, partialTick);
        float size = needle.value(needle.active() ? 1 : 0, gameTime, partialTick);
        needleXPx = PrinterPose.needleXPx(size, gameTime, partialTick);
        railZPx = PrinterPose.railZPx(size, gameTime, partialTick);
        float lidTarget = lid.active() ? PrinterPose.LID_OPEN_DEGREES : 0;
        lidDegrees = lid.value(lidTarget, gameTime, partialTick);
        this.egg = egg;
        eggCutPx = PrinterPose.eggCutPx(progress, eggHeightPx);
        eggScale = PrinterPose.eggScale(eggHeightPx);
    }
}
