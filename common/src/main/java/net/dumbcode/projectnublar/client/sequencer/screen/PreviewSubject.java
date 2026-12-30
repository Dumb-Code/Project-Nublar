package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DonorTint;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariants;
import net.dumbcode.projectnublar.api.dinosaur.PatchRanges;
import net.dumbcode.projectnublar.api.dinosaur.PiebaldPattern;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The animal of the Edit tab's preview ({@link EditPreview}, F1.5 Task 17), and when it changes:
 * the model, drive, layer sex and censor value of the last show, the base dinosaur and its animal,
 * and the animal's scale and size at the last fit. The preview shows again for a new model, drive,
 * sex or censor value and gets a new animal for a new base. It fits again for a new scale, also one
 * that a new gene table gives the same genome, and for a look or a sex with another model, so a
 * skin set that is taller stands taller beside the player. Hiding frees the animal, so the next
 * show makes it again. Allocates nothing while nothing changes. Client thread only.
 *
 * @param <A> the animal: a dinosaur in the game, a stand-in in tests
 */
final class PreviewSubject<A> {
    /** No censor value shown yet: every real value, 0 to 100, differs from it. */
    private static final int NO_CENSOR_VALUE = -1;

    /** How strong the preview shows a picked condition: the middle of what a clone can roll. */
    private static final double CONDITION_STRENGTH = 0.8;

    /** Any number: it only keeps the patches at one place while the player edits. */
    private static final long PATCH_SEED = 1;

    /**
     * What the preview shows of a picked condition in place of the roll of a hatch: the same for
     * each pick. A condition reads only its own part, so the patches are there for piebald alone.
     */
    private static final PigmentLook CONDITION_LOOK =
            new PigmentLook(
                    new HalfLook(CONDITION_STRENGTH, PATCH_SEED, Optional.of(previewPatches()), 1),
                    Optional.empty(),
                    Optional.empty());

    private final Animals<A> animals;
    private @Nullable Object model;
    private @Nullable Object drive;
    private int censorBelow = NO_CENSOR_VALUE;
    private @Nullable Gender layerGender;
    private @Nullable EntityType<?> base;
    private @Nullable A animal;
    private float scale = Float.NaN;

    /** The bounds of the animal's model at the last fit, at scale 1. */
    private @Nullable EntityDimensions bounds;

    /** The model that the animal drew at the last fit; null for an animal that is no dinosaur. */
    private @Nullable Identifier drawnModel;

    private EntityDimensions size = EntityDimensions.fixed(1, 1);

    /**
     * Makes a subject that shows nothing yet.
     *
     * @param animals makes the animals, gives them their genome and reads their gene table and size
     */
    PreviewSubject(Animals<A> animals) {
        this.animals = Objects.requireNonNull(animals, "animals");
    }

    /** The first pattern, at the middle of the ranges that a clone rolls in. */
    private static Piebald previewPatches() {
        PiebaldPattern pattern = PiebaldPattern.values()[0];
        PatchRanges ranges = pattern.ranges();
        return new Piebald(
                pattern,
                (ranges.minSeeds() + ranges.maxSeeds()) / 2,
                (ranges.minCoverage() + ranges.maxCoverage()) / 2);
    }

    /** Checks a preview without a layer of one sex. */
    boolean showsAgain(Object model, Object drive, int censorBelow) {
        return showsAgain(model, drive, censorBelow, null);
    }

    /**
     * Returns true when the model, drive, selected sex or censor value changes. The page makes a
     * new model and the menu a new drive at each change, so they compare by identity.
     *
     * @param model the page's model of the candidate
     * @param drive the drive in the slot
     * @param censorBelow the value of {@code editing.preview_censor_below}
     * @param layerGender the sex to show for the selected layer, or null for the usual preview
     */
    boolean showsAgain(Object model, Object drive, int censorBelow, @Nullable Gender layerGender) {
        if (model == this.model
                && drive == this.drive
                && censorBelow == this.censorBelow
                && layerGender == this.layerGender) {
            return false;
        }
        this.layerGender = layerGender;
        this.model = model;
        this.drive = drive;
        this.censorBelow = censorBelow;
        return true;
    }

    /**
     * Returns true when the preview gets a new animal, and makes it: a base other than the one of
     * the animal that it shows. The new animal needs a fit at any scale.
     *
     * @param base the candidate's base dinosaur, or null with none
     */
    boolean makesNewAnimal(@Nullable EntityType<?> base) {
        if (base == this.base) {
            return false;
        }
        this.base = base;
        this.animal = base == null ? null : this.animals.make(base);
        this.scale = Float.NaN;
        return true;
    }

    /**
     * Gives the animal the preview genome for the selected layer. Call only when {@link
     * #showsAgain(Object, Object, int, Gender)} reports a change, because this computes the donor
     * tints again.
     *
     * @param candidate the candidate genome
     * @param sources what the page knows besides the candidate
     */
    void showGenome(DinoData candidate, EditModel.Sources sources) {
        A shown = this.animal;
        if (shown != null) {
            this.animals.setGenome(shown, shownGenome(candidate, sources, this.layerGender));
        }
    }

    /**
     * Returns the genome that the preview's animal shows for a candidate: the one of {@link
     * #shownGenome(DinoData)}, in a copy that holds the tints of its donors ({@link
     * DonorTint#preview}, D878) as rolled layer colours. So each layer with no colour of the
     * player's shows its donors at once, and the player's colours lie over the tints. The copy has
     * the variant that the clone gets, which the biome can decide, and the layer picks of the
     * candidate. For a pigment pick it has both copies of the condition, so the animal shows it.
     * The candidate does not change, so the genome that the page sends holds no rolled value, no
     * such variant and no copy.
     *
     * @param candidate the candidate genome
     * @param sources what the page knows besides the candidate
     * @return the genome to show
     */
    static DinoData shownGenome(DinoData candidate, EditModel.Sources sources) {
        return shownGenome(candidate, sources, null);
    }

    static DinoData shownGenome(
            DinoData candidate, EditModel.Sources sources, @Nullable Gender layerGender) {
        DinoData looked = withShownVariant(candidate, sources);
        DinoData shown =
                withPickedCondition(
                        layerGender == null
                                ? shownGenome(looked)
                                : withShownGender(looked, layerGender));
        Map<VariantLayer, LayerColour> tints =
                DonorTint.preview(
                        looked,
                        sources.base(),
                        sources.table(),
                        sources.gates(),
                        NublarConfig.colours().gates());
        if (tints.isEmpty()) {
            return shown;
        }
        return withRolled(shown, shown.variation().gender().orElse(null), tints);
    }

    /**
     * The genome, or a copy that shows its pigment pick: both copies of the condition, as the clone
     * gets them ({@code PigmentRoll}), and the fixed look of the preview.
     */
    private static DinoData withPickedCondition(DinoData genome) {
        PigmentCondition picked = genome.lookChoices().phenotype().pigment().orElse(null);
        if (picked == null) {
            return genome;
        }
        CloneVariation rolled = genome.variation();
        return withRolled(
                genome.withPigment(genome.pigment().with(picked.gene(), picked, picked)),
                rolled.sizeFactor(),
                rolled.gender().orElse(null),
                rolled.layerColours(),
                CONDITION_LOOK);
    }

    /**
     * The candidate, or a copy with the variant and the crest that the biome of the drive's DNA
     * gives: the rules by which the server prints the egg ({@link NamedVariants#withBiomeVariant},
     * {@link CrestLook#withBiomeCrest}). It changes nothing else, so the preview keeps the layers
     * that the player picked.
     */
    private static DinoData withShownVariant(DinoData candidate, EditModel.Sources sources) {
        EditContext context =
                new EditContext(sources.drive(), sources.table(), sources.gates(), sources.base());
        return CrestLook.withBiomeCrest(
                NamedVariants.withBiomeVariant(candidate, context), sources.drive());
    }

    /**
     * Returns the genome with the sex that the preview shows for a candidate. With a Male or Female
     * choice it is a copy whose rolled gender is that choice: the model, its layers and its crest
     * follow {@link DinoData#gender()}, which reads only a rolled gender, so the candidate itself
     * would draw a Male choice with the female look. With Random it is the candidate. The candidate
     * does not change.
     *
     * @param candidate the candidate genome
     * @return the genome, with no donor tint
     */
    static DinoData shownGenome(DinoData candidate) {
        GenderChoice choice = candidate.genderChoice();
        if (choice == GenderChoice.RANDOM) {
            return candidate;
        }
        return withShownGender(
                candidate, choice == GenderChoice.MALE ? Gender.MALE : Gender.FEMALE);
    }

    /**
     * Returns a copy of a genome whose rolled gender is the given one, so a preview animal that
     * holds it draws with the look of that sex. The genome itself does not change.
     *
     * @param genome the genome to copy
     * @param gender the gender to show
     * @return the genome to show
     */
    static DinoData withShownGender(DinoData genome, Gender gender) {
        return withRolled(genome, gender, genome.variation().layerColours());
    }

    /**
     * Returns a genome from before the hatch with the size that an average clone of its sex and
     * crest gets: the size roll of the hatch at its middle. A species whose two sexes have one size
     * keeps the genome as it is. It is not held to the height range of the species, which a client
     * does not know.
     *
     * @param genome the genome, whose {@link DinoData#gender()} is the sex to show
     * @param species what the server sent of the species, or null for none
     * @return the genome, or a copy with the size factor of the sex and the crest
     */
    static DinoData withAverageSize(DinoData genome, @Nullable SpeciesProjection species) {
        double ofSex = species == null ? 1 : species.sizeWeightOf(genome.gender());
        double sizeFactor = ofSex * CrestLook.sizeWeight(genome);
        if (sizeFactor == 1) {
            return genome;
        }
        CloneVariation rolled = genome.variation();
        return withRolled(
                genome,
                sizeFactor,
                rolled.gender().orElse(null),
                rolled.layerColours(),
                rolled.pigmentLook());
    }

    /** A copy of a genome with another rolled gender, null for none, and other rolled colours. */
    private static DinoData withRolled(
            DinoData genome, @Nullable Gender gender, Map<VariantLayer, LayerColour> colours) {
        CloneVariation rolled = genome.variation();
        return withRolled(genome, rolled.sizeFactor(), gender, colours, rolled.pigmentLook());
    }

    private static DinoData withRolled(
            DinoData genome,
            double sizeFactor,
            @Nullable Gender gender,
            Map<VariantLayer, LayerColour> colours,
            PigmentLook pigmentLook) {
        CloneVariation rolled = genome.variation();
        return genome.withVariation(
                new CloneVariation(
                        rolled.statFactors(),
                        sizeFactor,
                        Optional.ofNullable(gender),
                        rolled.riskBehaviour(),
                        rolled.randomGenePercents(),
                        colours,
                        rolled.horns(),
                        rolled.yellowTips(),
                        rolled.coloursEdited(),
                        pigmentLook));
    }

    /**
     * Follows the gene table for the animal, and returns true when its scale or its model differs
     * from that of the last fit, with the new size in {@link #size}: a new genome, or a new gene
     * table (a {@code /reload}) with the same genome, which no tick of the preview's animal
     * follows.
     */
    boolean followsGeneTable() {
        A shown = this.animal;
        if (shown == null) {
            return false;
        }
        float now = this.animals.followGeneTable(shown);
        EntityDimensions bounds = this.animals.bounds(shown);
        // Two models with equal bounds can reach another way in their idle (PreviewFit).
        Identifier drawn = shown instanceof Dinosaur dinosaur ? dinosaur.drawnModel() : null;
        if (Float.compare(now, this.scale) == 0
                && bounds.equals(this.bounds)
                && Objects.equals(drawn, this.drawnModel)) {
            return false;
        }
        this.scale = now;
        this.bounds = bounds;
        this.drawnModel = drawn;
        this.size = this.animals.size(shown, now);
        return true;
    }

    /** Frees the animal and forgets the last show: the page hides, and its next show makes both. */
    void hide() {
        this.model = null;
        this.drive = null;
        this.censorBelow = NO_CENSOR_VALUE;
        this.layerGender = null;
        this.base = null;
        this.animal = null;
        this.scale = Float.NaN;
    }

    /** Returns the base dinosaur of the animal, or null with none. */
    @Nullable
    EntityType<?> base() {
        return this.base;
    }

    /** Returns the animal, or null with none. */
    @Nullable
    A animal() {
        return this.animal;
    }

    /** Returns the animal's turning circle and height in blocks at the last fit. */
    EntityDimensions size() {
        return this.size;
    }

    /**
     * How the subject makes its animals, gives them their genome and reads their gene table and
     * size.
     *
     * @param <A> the animal
     */
    interface Animals<A> {
        /** Makes the animal of a base dinosaur on the client, or returns null with none. */
        @Nullable
        A make(EntityType<?> base);

        /** Rebuilds the animal's gene factors when the gene table changed; returns its scale. */
        float followGeneTable(A animal);

        /**
         * Returns the turning circle and the height of the animal's model in blocks, at scale 1.
         * Called in each frame, so it makes no object.
         */
        EntityDimensions bounds(A animal);

        /**
         * Returns the turning circle and the height that the animal needs in blocks. Called when
         * its scale or its model changed.
         *
         * @param animal the animal
         * @param scale its scale, from {@link #followGeneTable}
         */
        EntityDimensions size(A animal, float scale);

        /** Gives the animal a genome to show. */
        void setGenome(A animal, DinoData genome);
    }
}
