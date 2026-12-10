package net.dumbcode.projectnublar.sequencer;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/**
 * The Sequencer's sound event ids and subtitle keys. The working loop plays on the client. The
 * server plays the start, job completion and power-down sounds and triggers the two silent door
 * events when the screen-open flag flips.
 *
 * <p>This class names no registry, so the sound registry can read it with no package cycle.
 */
public final class SequencerSounds {
    /** The Sequencer starts to work. */
    public static final Identifier START_ID = id("block.sequencer.start");

    /** The loop that plays on the client while the Sequencer works. */
    public static final Identifier WORKING_ID = id("block.sequencer.working");

    /** A sequencing run ends with a result. */
    public static final Identifier FINISHED_ID = id("block.sequencer.finished");

    /** A synthesis job finishes. */
    public static final Identifier SYNTHESIS_FINISHED_ID = id("block.sequencer.synthesis_finished");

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
