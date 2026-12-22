package net.dumbcode.projectnublar.printer.rule;

import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput;

/** The requirements, result and screen state of an Egg Printer run. */
public final class PrintRules {
    /** The most bone meal the gauge can hold. */
    public static final int GAUGE_UNITS = 30;

    private static final int TICKS_PER_MINUTE = 1200;
    private static final int NO_INPUT = MachineIssue.maskOf(MachineIssue.NO_INPUT);
    private static final int OUTPUT_FULL = MachineIssue.maskOf(MachineIssue.OUTPUT_FULL);

    private PrintRules() {
        throw new AssertionError("No instances");
    }

    /** Returns how many items can move from the slot into the gauge. */
    public static int intake(int itemsInSlot, int gauge) {
        return Math.max(0, Math.min(itemsInSlot, GAUGE_UNITS - gauge));
    }

    /** Returns whether the egg breaks on this roll. A Leveling Sensor prevents all breaks. */
    public static boolean fails(float roll, double breakChance, boolean hasSensor) {
        return !hasSensor && roll < breakChance;
    }

    /** Returns the duration of a print in ticks for the configured number of minutes. */
    public static int runTicks(int minutes) {
        return minutes * TICKS_PER_MINUTE;
    }

    /** Returns whether the printer has its inputs and room for both results. */
    public static boolean canRun(PrintFacts facts) {
        return facts.hasSyringe() && issueBits(facts) == 0;
    }

    /**
     * Returns the first applicable screen state. An item in the egg output ends a print even before
     * the task clears its running flag.
     */
    public static PrintState state(boolean noPower, boolean running, PrintFacts facts) {
        if (noPower) {
            return PrintState.NO_POWER;
        }
        if (running && facts.eggOutput() == EggOutput.EMPTY) {
            return PrintState.PRINTING;
        }
        if (facts.eggOutput() == EggOutput.OTHER) {
            return PrintState.FAILED;
        }
        if (facts.eggOutput() == EggOutput.EGG) {
            return PrintState.DONE;
        }
        int issues = issueBits(facts);
        if (issues == OUTPUT_FULL) {
            return PrintState.OUTPUT_FULL;
        }
        if (issues == NO_INPUT) {
            return PrintState.NEEDS_BONE_MEAL;
        }
        if (!facts.hasSyringe() && (facts.gauge() > 0 || facts.boneMealInSlot() > 0)) {
            return PrintState.NEEDS_SYRINGE;
        }
        return PrintState.IDLE;
    }

    /**
     * Returns the input or output fault of the next print. An egg can block that print while the
     * screen still shows the previous result. The machine framework checks power separately.
     */
    public static int issueBits(PrintFacts facts) {
        if (!facts.hasSyringe()) {
            return 0;
        }
        if (facts.gauge() < facts.perEgg()) {
            return NO_INPUT;
        }
        if (facts.eggOutput() != EggOutput.EMPTY || !facts.syringeOutputHasRoom()) {
            return OUTPUT_FULL;
        }
        return 0;
    }
}
