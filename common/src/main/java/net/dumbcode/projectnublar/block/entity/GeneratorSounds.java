package net.dumbcode.projectnublar.block.entity;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The generator's sound events. The server plays the start and stop sounds when the burning flag
 * changes. The client plays the run loop while the generator's synced burning flag is on ({@link
 * #isLoopOn}); the client set-up sets the loop starter ({@link #setClientLoopStarter}), so this
 * common class names no client class. The Creative Generator never burns, so it plays nothing.
 *
 * <p>One instance per generator keeps the last edge event that it played. Game-thread-only.
 */
public final class GeneratorSounds {
    /** The event of the edge to burning: the generator lights its fuel. */
    public static final Identifier IGNITE_ID = id("block.basic_generator.ignite");

    /** The loop that plays on the client while the generator burns. */
    public static final Identifier RUN_ID = id("block.basic_generator.run");

    /** The event of the edge from burning: the fuel ends, a trip or the switch off. */
    public static final Identifier FUEL_OUT_ID = id("block.basic_generator.fuel_out");

    /** A running Advanced Generator warns while the line uses its reserve. */
    public static final Identifier OVERLOAD_ID = id("block.advanced_generator.overload");

    /** The Advanced Generator's breaker trips. */
    public static final Identifier TRIP_ID = id("block.advanced_generator.trip");

    /** The original three Basic Generator events. */
    public static final Events BASIC = new Events(IGNITE_ID, RUN_ID, FUEL_OUT_ID);

    /** The Advanced Generator's own start, loop and stop sounds. */
    public static final Events ADVANCED =
            new Events(
                    id("block.advanced_generator.ignite"),
                    id("block.advanced_generator.run"),
                    id("block.advanced_generator.fuel_out"));

    /** The volume of an edge sound: vanilla's neutral 1. */
    private static final float EDGE_VOLUME = 1.0F;

    /** Start value for the breaker volume. The variable sound range is 32 blocks. */
    private static final float TRIP_VOLUME = 2.0F;

    /** The pitch of an edge sound: vanilla's neutral 1. */
    private static final float EDGE_PITCH = 1.0F;

    /**
     * What the client does after a sync of a burning generator ({@link #setClientLoopStarter});
     * nothing until the client set-up sets it. Set and read on the client thread only.
     */
    private static Consumer<GeneratorBlockEntity> clientLoopStarter = generator -> {};

    private final Events events;

    /** The event of the last edge that this generator played; null before the first. */
    @Nullable private Identifier lastEdgeEvent;

    @Nullable private Vec3 lastEdgePos;
    private int warningEvents;
    private int tripEvents;

    /** Makes the sound state of one generator, with no edge played. */
    GeneratorSounds(Events events) {
        this.events = events;
    }

    /**
     * The sound ids for one kind of generator.
     *
     * @param ignite when burning starts
     * @param run loop while burning
     * @param fuelOut when burning stops
     */
    public record Events(Identifier ignite, Identifier run, Identifier fuelOut) {
        /**
         * Requires all three event ids.
         *
         * @throws NullPointerException if an id is missing
         */
        public Events {
            Objects.requireNonNull(ignite);
            Objects.requireNonNull(run);
            Objects.requireNonNull(fuelOut);
        }

        private @Nullable Identifier forEdge(boolean burnedBefore, boolean burnsNow) {
            if (burnedBefore == burnsNow) {
                return null;
            }
            return burnsNow ? ignite : fuelOut;
        }
    }

    /**
     * Returns the event of a burning edge: {@link #IGNITE_ID} from not burning to burning, {@link
     * #FUEL_OUT_ID} from burning to not burning, null when the flag did not change.
     *
     * @param burnedBefore whether fuel burned at the generator's last tick
     * @param burnsNow whether fuel burns at this tick
     * @return the event, or null for no edge
     */
    @Nullable
    public static Identifier forEdge(boolean burnedBefore, boolean burnsNow) {
        return BASIC.forEdge(burnedBefore, burnsNow);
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

    /**
     * Returns the event of the last burning edge that the generator played on the server, or null
     * before its first edge since it was made or loaded. The GameTests read it.
     *
     * @param generator the generator
     * @return the event id, or null
     */
    @Nullable
    public static Identifier lastEdgeEvent(GeneratorBlockEntity generator) {
        return generator.sounds.lastEdgeEvent;
    }

    /** Returns the number of overload warnings played by this generator for the GameTests. */
    public static int warningEvents(AdvancedGeneratorBlockEntity generator) {
        return generator.sounds.warningEvents;
    }

    /** Returns the number of breaker trips played by this generator for the GameTests. */
    public static int tripEvents(AdvancedGeneratorBlockEntity generator) {
        return generator.sounds.tripEvents;
    }

    /** Returns the last server edge's sound point, or null before the first edge. */
    @Nullable
    public static Vec3 lastEdgePos(GeneratorBlockEntity generator) {
        return generator.sounds.lastEdgePos;
    }

    /** Returns the point where the client starts this generator's loop. */
    public static Vec3 loopPos(GeneratorBlockEntity generator) {
        return generator.soundPos();
    }

    /** Returns the run event id for this generator's kind. */
    public static Identifier runEvent(GeneratorBlockEntity generator) {
        return generator.sounds.events.run();
    }

    /**
     * Returns true while the generator's run loop plays: its synced burning flag. On the server,
     * the flag that the last sync sent; on the client, the synced one.
     *
     * @param generator the generator
     * @return whether the loop plays
     */
    public static boolean isLoopOn(GeneratorBlockEntity generator) {
        return generator.isSyncedBurning();
    }

    /**
     * Sets what the client does after a sync of a burning generator: start its run loop unless one
     * plays. The client set-up sets it, so this common class names no client class. Call it on the
     * client thread.
     *
     * @param starter starts the loop of the generator that it gets
     */
    public static void setClientLoopStarter(Consumer<GeneratorBlockEntity> starter) {
        clientLoopStarter = Objects.requireNonNull(starter, "starter");
    }

    /**
     * Plays the event of a burning edge at the generator, to the players near it, in {@code
     * SoundSource.BLOCKS}, and keeps it as the last edge event. The generator's tick calls it on
     * the server on the edge only; no edge, or a client level, plays nothing.
     *
     * @param level the generator's level
     * @param pos the generator's position
     * @param burnedBefore whether fuel burned at the generator's last tick
     * @param burnsNow whether fuel burns at this tick
     */
    void playEdge(Level level, Vec3 pos, boolean burnedBefore, boolean burnsNow) {
        Identifier event = this.events.forEdge(burnedBefore, burnsNow);
        if (event == null || level.isClientSide()) {
            return;
        }
        this.lastEdgeEvent = event;
        this.lastEdgePos = pos;
        play(level, pos, event, EDGE_VOLUME);
    }

    void playWarning(Level level, Vec3 pos) {
        if (play(level, pos, OVERLOAD_ID, EDGE_VOLUME)) {
            warningEvents++;
        }
    }

    void playTrip(Level level, Vec3 pos) {
        if (play(level, pos, TRIP_ID, TRIP_VOLUME)) {
            tripEvents++;
        }
    }

    private static boolean play(Level level, Vec3 pos, Identifier event, float volume) {
        if (level.isClientSide()) {
            return false;
        }
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(event);
        if (sound == null) {
            return false;
        }
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.BLOCKS, volume, EDGE_PITCH);
        return true;
    }

    /**
     * Calls the client loop starter after the generator read an update tag on the client, when its
     * synced burning flag is on. The generator's load calls it; on the server it does nothing.
     */
    static void afterRead(GeneratorBlockEntity generator) {
        Level level = generator.getLevel();
        if (level != null && level.isClientSide() && isLoopOn(generator)) {
            clientLoopStarter.accept(generator);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MODID, path);
    }
}
