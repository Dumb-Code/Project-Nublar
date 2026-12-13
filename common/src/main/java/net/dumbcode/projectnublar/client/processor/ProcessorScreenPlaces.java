package net.dumbcode.projectnublar.client.processor;

import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import org.jetbrains.annotations.Nullable;

/** GUI pixel positions relative to the Processor panel. */
final class ProcessorScreenPlaces {
    static final int CHIP_RIGHT = 171;
    static final int CHIP_TOP = 3;
    static final int MESSAGE_CENTRE = 88;
    static final int MESSAGE_TOP = 126;
    static final int GAUGE_X = 21;
    static final int GAUGE_Y = 60;
    static final int ARROW_X = 82;
    static final int ARROW_Y = 40;
    static final int ARROW_WIDTH = 11;
    static final int ARROW_HEIGHT = 19;
    static final int SLOT_BORDER = 1;
    static final int SLOT_BOX = 18;
    static final InputPlace FILTER = new InputPlace(22, 19, 43, 23, false);
    static final InputPlace WATER = new InputPlace(22, 40, 43, 44, false);
    static final InputPlace TUBE = new InputPlace(136, 40, 145, 62, true);
    static final InputPlace FOSSIL = new InputPlace(80, 18, 101, 23, false);

    private ProcessorScreenPlaces() {
        throw new AssertionError();
    }

    static @Nullable InputPlace nextInput(Kind kind) {
        return switch (kind) {
            case INSERT_FILTER -> FILTER;
            case ADD_WATER -> WATER;
            case INSERT_TEST_TUBE -> TUBE;
            case INSERT_FOSSIL -> FOSSIL;
            case PROCESSING, DONE, NO_POWER, OUTPUT_FULL -> null;
        };
    }

    record InputPlace(int slotX, int slotY, int labelX, int labelY, boolean centred) {}
}
