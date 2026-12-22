package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/** The Egg Printer's sound event ids. Only the print loop plays on the client. */
public final class EggPrinterSounds {
    /** The printer starts work. */
    public static final Identifier START_ID = id("start");

    /** The printer works while its active flag is set. */
    public static final Identifier PRINT_ID = id("print");

    /** A good egg reaches the output. */
    public static final Identifier FINISHED_ID = id("finished");

    /** The egg breaks on the platform. */
    public static final Identifier EGG_BREAK_ID = id("egg_break");

    /** The lid opens for a viewer or a waiting egg. */
    public static final Identifier LID_OPEN_ID = id("lid_open");

    /** The lid closes when no viewer or good egg remains. */
    public static final Identifier LID_CLOSE_ID = id("lid_close");

    /** The printer loses power. */
    public static final Identifier POWER_DOWN_ID = id("power_down");

    private EggPrinterSounds() {
        throw new AssertionError("No instances");
    }

    // The mod id is inlined: a call of a Constants method would close a package cycle.
    private static Identifier id(String event) {
        return Identifier.fromNamespaceAndPath(Constants.MODID, "block.egg_printer." + event);
    }
}
