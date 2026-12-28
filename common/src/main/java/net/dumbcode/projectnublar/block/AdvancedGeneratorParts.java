package net.dumbcode.projectnublar.block;

import java.util.stream.IntStream;

/** Part indices and prerequisites of the Advanced Generator. Each index selects one state bit. */
public final class AdvancedGeneratorParts {
    public static final int CHASSIS = 0;
    public static final int HOUSING = 1;
    public static final int POWER_RACK = 2;
    public static final int BREAKER_UNIT = 3;
    public static final int CONTROL_CONSOLE = 4;
    public static final int COUNT = 5;
    public static final int FULL_MASK = (1 << COUNT) - 1;

    private AdvancedGeneratorParts() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the bits that must be present before this part can go on.
     *
     * @throws IndexOutOfBoundsException if the part index is outside the five parts
     */
    public static int requiresMask(int part) {
        return switch (part) {
            case CHASSIS -> 0;
            case HOUSING -> 1 << CHASSIS;
            case POWER_RACK, BREAKER_UNIT, CONTROL_CONSOLE -> (1 << CHASSIS) | (1 << HOUSING);
            default -> throw new IndexOutOfBoundsException("Generator part " + part);
        };
    }

    /** Returns what each part needs, by part index, in a new array. */
    public static int[] requiresMasks() {
        return IntStream.range(0, COUNT).map(AdvancedGeneratorParts::requiresMask).toArray();
    }
}
