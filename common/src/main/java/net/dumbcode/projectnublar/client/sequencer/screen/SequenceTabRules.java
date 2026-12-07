package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import org.jetbrains.annotations.Nullable;

/**
 * The rules of the Sequence tab that let a player use the Sequencer with no guide, as pure
 * functions: which input the tab asks for next (D305), what the status chip says, and what an event
 * message says after a slot update (decision 14). The page reads the slots and the issues; these
 * rules decide. Immutable.
 */
final class SequenceTabRules {
    /** No input is needed next: the run goes on. */
    static final int NONE = -1;

    private static final int HUNDREDTHS_PER_PERCENT = 100;
    private static final int TENTHS_STEP = 10;

    private SequenceTabRules() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the machine slot that the player must fill or empty next: the drive slot with no
     * drive; else the input slot with no sample; else the leftover slot while the run waits for
     * room; else {@link #NONE}. Only that slot glows.
     *
     * @param hasDrive true when the drive slot holds a drive
     * @param hasSample true when the input slot holds a DNA sample
     * @param waitsForRoom true while the run waits for room in the leftover slot ({@code
     *     OUTPUT_FULL})
     * @return a {@code SLOT_} index of {@link SequencerMachine}, or {@link #NONE}
     */
    static int nextInput(boolean hasDrive, boolean hasSample, boolean waitsForRoom) {
        if (!hasDrive) {
            return SequencerMachine.SLOT_STORAGE;
        }
        if (!hasSample) {
            return SequencerMachine.SLOT_DNA_INPUT;
        }
        return waitsForRoom ? SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT : NONE;
    }

    /**
     * Returns what the status chip shows. The next input comes first. With no sample, a leftover
     * item from a finished run shows "Done" (the input slot still glows). With both inputs in, an
     * issue shows its fault text, else the run shows its progress.
     *
     * @param nextInput the result of {@link #nextInput}
     * @param leftoverHasItem true when the leftover slot holds an item
     * @param hasIssue true when the machine has an issue set
     * @return the chip's state
     */
    static Chip chip(int nextInput, boolean leftoverHasItem, boolean hasIssue) {
        if (nextInput == SequencerMachine.SLOT_STORAGE) {
            return Chip.INSERT_DRIVE;
        }
        if (nextInput == SequencerMachine.SLOT_DNA_INPUT) {
            return leftoverHasItem ? Chip.DONE : Chip.INSERT_SAMPLE;
        }
        if (nextInput == SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT) {
            return Chip.COLLECT_LEFTOVER;
        }
        return hasIssue ? Chip.FAULT : Chip.SEQUENCING;
    }

    /**
     * Returns what the status chip of the Isolated view shows: the count of the isolated genes in
     * the place of "Done" and of "Insert a sample". The glow and the label of the input slot still
     * ask for the sample.
     *
     * @param chip the result of {@link #chip}
     */
    static Chip isolatedViewChip(Chip chip) {
        return chip == Chip.DONE || chip == Chip.INSERT_SAMPLE ? Chip.ISOLATED : chip;
    }

    /**
     * Returns the one entry that grew between two values of the same drive, or null. A run adds one
     * sample, so exactly one entry grows and none shrinks or goes. Any other difference (no change,
     * a second entry that grew, an entry that went: another drive) gives null.
     *
     * @param before the drive's data before the slot update
     * @param after the drive's data after it
     * @return the gain, or null when the update makes no message
     */
    static @Nullable DriveGain gain(DriveData before, DriveData after) {
        for (String id : before.ids()) {
            if (after.percentHundredths(id) < before.percentHundredths(id)
                    || after.entry(id) == null) {
                return null;
            }
        }
        DriveGain found = null;
        for (String id : after.ids()) {
            int grown = after.percentHundredths(id) - before.percentHundredths(id);
            if (grown <= 0) {
                continue;
            }
            if (found != null) {
                return null;
            }
            found = new DriveGain(Objects.requireNonNull(after.entry(id)), grown);
        }
        return found;
    }

    /**
     * Returns a percent in hundredths as text with no trailing zeros: 400 gives "4", 1250 gives
     * "12.5" and 5 gives "0.05".
     *
     * @param hundredths the percent in hundredths of a percent, 0 or more
     */
    static String percentText(int hundredths) {
        int whole = hundredths / HUNDREDTHS_PER_PERCENT;
        int fraction = hundredths % HUNDREDTHS_PER_PERCENT;
        if (fraction == 0) {
            return Integer.toString(whole);
        }
        if (fraction % TENTHS_STEP == 0) {
            return whole + "." + fraction / TENTHS_STEP;
        }
        return whole + (fraction < TENTHS_STEP ? ".0" : ".") + fraction;
    }

    /** What the status chip of the Sequence tab shows. */
    enum Chip {
        /** "Insert a drive". */
        INSERT_DRIVE,
        /** "Insert a sample". */
        INSERT_SAMPLE,
        /** "Collect leftover". */
        COLLECT_LEFTOVER,
        /** "Sequencing 42%". */
        SEQUENCING,
        /** "Done". */
        DONE,
        /** "4 of 19 isolated", only in the Isolated view. */
        ISOLATED,
        /** The fault text of the warning tab. */
        FAULT
    }

    /**
     * The DNA that one entry gained on the drive.
     *
     * @param entry the entry that grew, after the gain
     * @param gainedHundredths the gain in hundredths of a percent, 1 or more
     */
    record DriveGain(DriveData.Entry entry, int gainedHundredths) {}
}
