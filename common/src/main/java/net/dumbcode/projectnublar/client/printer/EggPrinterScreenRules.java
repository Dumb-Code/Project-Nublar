package net.dumbcode.projectnublar.client.printer;

import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_BONE_MEAL;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_EGG_OUTPUT;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE_OUTPUT;

import it.unimi.dsi.fastutil.ints.IntList;
import java.math.BigDecimal;
import java.math.RoundingMode;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import org.jetbrains.annotations.Nullable;

/** The printer's display rules in GUI pixels, ticks and translation keys. */
final class EggPrinterScreenRules {
    static final String KEY = "gui.projectnublar.egg_printer.";
    static final int GAUGE_HEIGHT = 54;
    static final int EGG_HEIGHT = 66;
    private static final int LINE_GAP = 3;
    private static final int SLOT_BORDER = 3;
    private static final int TICKS_PER_SECOND = 20;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int FULL_PERCENT = 100;
    private static final IntList[] rowsByFill = makeRows();

    private static final Chip IDLE = new Chip(KEY + "chip.idle", Look.OK, null);
    private static final Chip SYRINGE =
            new Chip(KEY + "chip.add_syringe", Look.WARN, new Glow(SLOT_SYRINGE, Look.WARN));
    private static final Chip BONE_MEAL =
            new Chip(KEY + "chip.add_bone_meal", Look.WARN, new Glow(SLOT_BONE_MEAL, Look.WARN));
    private static final Chip PRINTING = new Chip(KEY + "chip.printing", Look.RUN, null);
    private static final Chip DONE =
            new Chip(KEY + "chip.done", Look.OK, new Glow(SLOT_EGG_OUTPUT, Look.OK));
    private static final Chip FAILED =
            new Chip(KEY + "chip.failed", Look.FAULT, new Glow(SLOT_EGG_OUTPUT, Look.WARN));
    private static final Chip NO_POWER =
            new Chip(MachineIssue.NO_POWER.translationKey(), Look.FAULT, null);
    private static final Chip OUTPUT_FULL =
            new Chip(
                    MachineIssue.OUTPUT_FULL.translationKey(),
                    Look.FAULT,
                    new Glow(SLOT_SYRINGE_OUTPUT, Look.WARN));

    private EggPrinterScreenRules() {
        throw new AssertionError("No instances");
    }

    static int gaugeFillPx(int gauge) {
        return Math.round(GAUGE_HEIGHT * gauge / (float) PrintRules.GAUGE_UNITS);
    }

    static int eggFillPx(float progress) {
        return Math.round(EGG_HEIGHT * progress);
    }

    /** Returns the rows of the line sprite to draw for this fill, measured from the top. */
    static IntList lineRows(int fillPx) {
        return rowsByFill[fillPx];
    }

    private static IntList[] makeRows() {
        IntList[] rows = new IntList[EGG_HEIGHT + 1];
        rows[0] = IntList.of();
        rows[EGG_HEIGHT] = IntList.of();
        for (int fill = 1; fill < EGG_HEIGHT; fill++) {
            int top = EGG_HEIGHT - fill;
            int next = top + LINE_GAP;
            rows[fill] = next < EGG_HEIGHT ? IntList.of(top, next) : IntList.of(top);
        }
        return rows;
    }

    static float eggProgress(EggOutput output, float progress) {
        return switch (output) {
            case EGG -> 1.0F;
            case OTHER -> 0.0F;
            case EMPTY -> progress;
        };
    }

    static boolean showTime(EggOutput output, float progress) {
        return output == EggOutput.EMPTY && progress > 0.0F;
    }

    /** The first synced reading establishes what was already in the open printer. */
    static boolean eggArrived(@Nullable EggOutput previous, EggOutput output) {
        return previous != null && previous != EggOutput.EGG && output == EggOutput.EGG;
    }

    /** What the output held at the last look. Client thread only. */
    static final class OutputHistory {
        /** Null before the first look. */
        private @Nullable EggOutput last;

        private int settlements;

        /**
         * Forgets the last look when the count of {@code EggPrinterMenu.settlements} changed: an
         * egg that the printer made while it was away is no news.
         */
        void settled(int count) {
            if (count != settlements) {
                settlements = count;
                last = null;
            }
        }

        boolean eggArrived(EggOutput output) {
            return EggPrinterScreenRules.eggArrived(last, output);
        }

        void keep(EggOutput output) {
            last = output;
        }
    }

    static Chip chip(PrintState state) {
        return switch (state) {
            case IDLE -> IDLE;
            case NEEDS_SYRINGE -> SYRINGE;
            case NEEDS_BONE_MEAL -> BONE_MEAL;
            case PRINTING -> PRINTING;
            case DONE -> DONE;
            case FAILED -> FAILED;
            case NO_POWER -> NO_POWER;
            case OUTPUT_FULL -> OUTPUT_FULL;
        };
    }

    static @Nullable Glow glowSlot(PrintState state) {
        return chip(state).glow();
    }

    static int frameStart(int itemStart) {
        return itemStart - SLOT_BORDER;
    }

    static TimeText timeText(int ticksDone, int runTicks) {
        int left = secondsLeft(ticksDone, runTicks);
        return new TimeText(
                left / SECONDS_PER_MINUTE, left % SECONDS_PER_MINUTE, percent(ticksDone, runTicks));
    }

    private static int secondsLeft(int ticksDone, int runTicks) {
        return Math.ceilDiv(runTicks - ticksDone, TICKS_PER_SECOND);
    }

    private static int percent(int ticksDone, int runTicks) {
        return runTicks == 0 ? 0 : (int) ((long) ticksDone * FULL_PERCENT / runTicks);
    }

    static UpgradeText emptyChipText() {
        return new UpgradeText(KEY + "tooltip.chip.empty", null);
    }

    /** Returns no print time until the server clock has supplied the duration. */
    static @Nullable UpgradeText installedChipText(int runTicks) {
        if (runTicks == 0) {
            return null;
        }
        String minutes =
                BigDecimal.valueOf(runTicks)
                        .divide(BigDecimal.valueOf(PrintRules.runTicks(1)), 3, RoundingMode.HALF_UP)
                        .stripTrailingZeros()
                        .toPlainString();
        return new UpgradeText(KEY + "tooltip.chip.installed", minutes);
    }

    static UpgradeText sensorText(boolean installed) {
        String key = installed ? "tooltip.sensor.installed" : "tooltip.sensor.empty";
        return new UpgradeText(KEY + key, null);
    }

    enum Look {
        OK,
        WARN,
        RUN,
        FAULT
    }

    /**
     * @param key the full translation key
     * @param look the plate and icon of the state
     * @param glow the next action, or null when no slot needs attention
     */
    record Chip(String key, Look look, @Nullable Glow glow) {}

    /**
     * @param slot the menu index
     * @param look the colour of the slot glow
     */
    record Glow(int slot, Look look) {}

    /**
     * @param minutes whole minutes left
     * @param seconds seconds left after the minutes, rounded up
     * @param percent whole percent printed
     */
    record TimeText(int minutes, int seconds, int percent) {
        boolean matches(int ticksDone, int runTicks) {
            return minutes * SECONDS_PER_MINUTE + seconds == secondsLeft(ticksDone, runTicks)
                    && percent == EggPrinterScreenRules.percent(ticksDone, runTicks);
        }
    }

    /**
     * @param key the translation key for the empty slot or installed upgrade
     * @param minutes the synced print time for a chip, otherwise null
     */
    record UpgradeText(String key, @Nullable String minutes) {}
}
