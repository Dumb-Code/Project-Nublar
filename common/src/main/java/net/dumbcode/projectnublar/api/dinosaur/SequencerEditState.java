package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What a Sequencer keeps for the Edit tab beside its genome and the hidden colours of {@link
 * HiddenColours.SavedCompound} (D927): how often other drive data came into its slot, which raises
 * its view version, and Begin's choice of the genome and the hidden colours that a synthesis run
 * prints ({@link #runStart}). The count is in no save and no update tag. Not thread-safe: the
 * server thread only.
 */
public final class SequencerEditState {
    /** The drive data in the slot as the Sequencer last saw them, null for none. */
    private @Nullable DriveData seenDrive;

    /** How often other drive data came into the slot since the load. */
    private int driveChanges;

    /**
     * Counts drive data in the slot that differ from the ones that the Sequencer last saw.
     *
     * @param now the drive data in the slot, or null for none
     */
    public void seeDrive(@Nullable DriveData now) {
        this.driveChanges += Objects.equals(now, this.seenDrive) ? 0 : 1;
        this.seenDrive = now;
    }

    /**
     * Notes drive data that the Sequencer wrote or loaded itself: they count as no change.
     *
     * @param now the drive data in the slot, or null for none
     */
    public void ownDrive(@Nullable DriveData now) {
        this.seenDrive = now;
    }

    /** Returns how often other drive data came into the slot since the load. */
    public int driveChanges() {
        return this.driveChanges;
    }

    /**
     * Returns what Begin gives a synthesis run: a copy of the Edit data, or the genome that Begin
     * makes of them for the drive in the slot ({@link EditRules#genomeToPrint}) as the server
     * stores it, with the drive's id. The hidden colours of the Edit data go with it, but a clean
     * genome hides nothing, such as the one for edits of another drive. With no context, as for a
     * base that is no dinosaur, the Edit data go as they are.
     *
     * <p>With a context the run's genome also gets the pull of the fossil biomes of the drive in
     * the slot ({@link DinoData#pigmentPull}), whatever drive the edits are of, because the hatch
     * cannot read a drive. The Edit data never hold a pull.
     *
     * @param stored the Sequencer's Edit data; not changed
     * @param base the dinosaur base that the run prints ({@link DefaultBase#forEdits}): the one of
     *     the Edit data, or another one for edits of another drive
     * @param hidden the hidden colours of the Edit data
     * @param context the drive in the slot, with its id, and the server's facts of the dinosaur
     *     base that the run prints; null for no dinosaur base
     * @return the run's genome, a new object, and its hidden colours
     */
    public static RunStart runStart(
            DinoData stored,
            @Nullable EntityType<?> base,
            HiddenColours hidden,
            @Nullable EditContext context) {
        if (context == null) {
            return new RunStart(stored.copy(), hidden);
        }
        DinoData edits = EditRules.ownEdits(stored, context.drive(), base);
        DinoData chosen = EditRules.genomeToPrint(edits, context);
        PigmentPull pull = pullOf(context.drive(), chosen.getBaseDino());
        if (chosen == stored) {
            return new RunStart(stored.withPigmentPull(pull), hidden);
        }
        // With no pick a clean genome has the skin set of the drive's biome too.
        DinoData clean = DefaultBase.cleanGenome(edits.getBaseDino());
        boolean isClean = chosen.equals(EditRules.genomeToPrint(clean, context));
        return new RunStart(
                EditRules.storedGenome(chosen, context, chosen).withPigmentPull(pull),
                isClean ? HiddenColours.NONE : hidden);
    }

    /**
     * How much of a dinosaur's DNA on a drive comes from the fossils of each class of biomes that
     * favours a pigment condition. A clone with much DNA of the taiga is more often white.
     */
    private static PigmentPull pullOf(DriveData drive, EntityType<?> base) {
        Map<BiomeGroup, Double> share = drive.biomeShare(base);
        double swamp = share.getOrDefault(BiomeGroup.SWAMP, 0.0);
        double river = share.getOrDefault(BiomeGroup.RIVER, 0.0);
        return new PigmentPull(
                share.getOrDefault(BiomeGroup.TAIGA, 0.0),
                share.getOrDefault(BiomeGroup.FOREST, 0.0),
                share.getOrDefault(BiomeGroup.BADLANDS, 0.0),
                share.getOrDefault(BiomeGroup.DESERT, 0.0),
                swamp + river);
    }

    /**
     * The genome that a synthesis run prints, with the hidden colours that go with it.
     *
     * @param genome the run's genome
     * @param hidden its hidden colours
     */
    public record RunStart(DinoData genome, HiddenColours hidden) {
        /**
         * Checks that no component is null.
         *
         * @throws NullPointerException if a component is null
         */
        public RunStart {
            Objects.requireNonNull(genome, "genome");
            Objects.requireNonNull(hidden, "hidden");
        }
    }
}
