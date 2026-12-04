package net.dumbcode.projectnublar.block.entity;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The Basic Generator's sound events and when each plays (F1.11, plan decision 25). The server
 * plays {@link #IGNITE_ID} on the edge to burning and {@link #FUEL_OUT_ID} on the edge from burning
 * ({@link #forEdge}): the fuel ends, an overload trips the generator, or the player switches it
 * off. Switching it on with fuel is an edge to burning, so it plays ignite; the switch has no event
 * of its own. The client plays the {@link #RUN_ID} loop while the generator's synced burning flag
 * is on ({@link #isLoopOn}); the client set-up sets the loop starter ({@link
 * #setClientLoopStarter}), so this common class names no client class. The Creative Generator never
 * burns, so it plays nothing.
 *
 * <p>No event has a sound file yet: each has an empty {@code sounds} list in {@code sounds.json},
 * so the artist's files only need a line each.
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

    /** The volume of an edge sound: vanilla's neutral 1. */
    private static final float EDGE_VOLUME = 1.0F;

    /** The pitch of an edge sound: vanilla's neutral 1. */
    private static final float EDGE_PITCH = 1.0F;

    /**
     * What the client does after a sync of a burning generator ({@link #setClientLoopStarter});
     * nothing until the client set-up sets it. Set and read on the client thread only.
     */
    private static Consumer<GeneratorBlockEntity> clientLoopStarter = generator -> {};

    /** The event of the last edge that this generator played; null before the first. */
    @Nullable private Identifier lastEdgeEvent;

    /** Makes the sound state of one generator, with no edge played. */
    GeneratorSounds() {}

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
        if (burnedBefore == burnsNow) {
            return null;
        }
        return burnsNow ? IGNITE_ID : FUEL_OUT_ID;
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

    /**
     * Returns true while the generator's run loop plays: its synced burning flag. On the server,
     * the flag that the last sync sent; on the client, the synced one.
     *
     * @param generator the generator
     * @return whether the loop plays
     */
    public static boolean isLoopOn(GeneratorBlockEntity generator) {
        return generator.syncedBurning;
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
    void playEdge(Level level, BlockPos pos, boolean burnedBefore, boolean burnsNow) {
        Identifier event = forEdge(burnedBefore, burnsNow);
        if (event == null || level.isClientSide()) {
            return;
        }
        this.lastEdgeEvent = event;
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(event);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, EDGE_VOLUME, EDGE_PITCH);
        }
    }

    /**
     * Calls the client loop starter after the generator read an update tag on the client, when its
     * synced burning flag is on. The generator's load calls it; on the server it does nothing.
     */
    static void afterRead(GeneratorBlockEntity generator) {
        Level level = generator.getLevel();
        if (level != null && level.isClientSide() && generator.syncedBurning) {
            clientLoopStarter.accept(generator);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MODID, path);
    }
}
