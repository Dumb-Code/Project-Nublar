package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/** The Incubator's sound event ids. Only the hum plays on the client. */
public final class IncubatorSounds {
    /** The heater starts. */
    public static final Identifier START_ID = id("start");

    /** The heater hums while the Incubator's active flag is set. */
    public static final Identifier HUM_ID = id("hum");

    /** A player puts an egg on the bed. */
    public static final Identifier EGG_PLACED_ID = id("egg_placed");

    /** An incubation ends with an egg that is ready. */
    public static final Identifier EGG_DONE_ID = id("egg_done");

    /** An egg dies, at the end of its incubation or because it stalled too long. */
    public static final Identifier EGG_DIES_ID = id("egg_dies");

    /** The arm goes to an egg, to the next egg or back. */
    public static final Identifier ARM_MOVE_ID = id("arm_move");

    /** The lid goes up for a viewer or for the arm. */
    public static final Identifier LID_OPEN_ID = id("lid_open");

    /** The lid goes down when no viewer is left and the arm is back. */
    public static final Identifier LID_CLOSE_ID = id("lid_close");

    /** The Incubator loses power. */
    public static final Identifier POWER_DOWN_ID = id("power_down");

    private IncubatorSounds() {
        throw new AssertionError("No instances");
    }

    // The mod id is inlined: a call of a Constants method would close a package cycle.
    private static Identifier id(String event) {
        return Identifier.fromNamespaceAndPath(Constants.MODID, "block.incubator." + event);
    }
}
