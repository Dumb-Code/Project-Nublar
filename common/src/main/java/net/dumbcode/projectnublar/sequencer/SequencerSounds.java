package net.dumbcode.projectnublar.sequencer;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/**
 * The ids of the Sequencer's six sound events (lead decision L7) and their subtitle keys. The
 * framework plays the first four from the Sequencer's {@code MachineSounds}: {@link #START_ID} when
 * it starts to work, the {@link #WORKING_ID} loop on the client while it works, {@link
 * #FINISHED_ID} when a run ends with a result, and {@link #POWER_DOWN_ID} when it loses power. The
 * server plays {@link #DOOR_OPEN_ID} and {@link #DOOR_CLOSE_ID} at the master when the screen-open
 * flag flips.
 *
 * <p>Only the working loop and the power-down have a file. The other four have an empty {@code
 * sounds} list in {@code sounds.json}, so they play nothing until the lead picks their files.
 *
 * <p>This class names no registry, so the sound registry can read it with no package cycle.
 */
public final class SequencerSounds {
    /** The Sequencer starts to work. */
    public static final Identifier START_ID = id("block.sequencer.start");

    /** The loop that plays on the client while the Sequencer works. */
    public static final Identifier WORKING_ID = id("block.sequencer.working");

    /** A run ends with a result. */
    public static final Identifier FINISHED_ID = id("block.sequencer.finished");

    /** The Sequencer loses its power. */
    public static final Identifier POWER_DOWN_ID = id("block.sequencer.power_down");

    /** The door swings open: the first player opens the screen. */
    public static final Identifier DOOR_OPEN_ID = id("block.sequencer.door_open");

    /** The door swings shut: the last player closes the screen. */
    public static final Identifier DOOR_CLOSE_ID = id("block.sequencer.door_close");

    private SequencerSounds() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the language key of an event's subtitle, {@code subtitles.<namespace>.<path>}.
     *
     * @param event the sound event id
     * @return the key that {@code sounds.json} names and the language file fills
     */
    public static String subtitleKey(Identifier event) {
        return "subtitles." + event.getNamespace() + "." + event.getPath();
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MODID, path);
    }
}
