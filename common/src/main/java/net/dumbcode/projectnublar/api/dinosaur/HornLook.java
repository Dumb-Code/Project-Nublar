package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The horns of one Triceratops: the horn set, the horn colour and the yellow tips that its genome
 * picked in the Edit tab (D571), each on its own. A part with no pick is the one that the hatch
 * saved ({@link CloneVariation#horns()}). An animal with no saved horns (from a spawn egg, or from
 * an older save) takes the part from its UUID, which is random at spawn, saved with the animal and
 * known on the client (D921). The hatch saves what the UUID gives, so every animal keeps its horns,
 * and its young can inherit them.
 *
 * <p>The ids are saved in the genome, and the UUID picks by the place in the list: a renamed or
 * moved id would give living animals other horns. The client names the textures itself.
 */
public final class HornLook {
    /**
     * The horn sets in the order of the Horn set list: the set that the art numbers 1 has the id
     * {@code horn1}.
     */
    public static final List<String> SETS = List.of("horn1", "horn2", "horn3", "horn4");

    /**
     * The sets whose horns curve outward and forward; the others are straight or turn up. The
     * texture of {@code horn1} paints the model's horns 2, and that of {@code horn3} its horns 1.
     */
    static final List<String> CURVED = List.of("horn1", "horn3");

    /** The horn colours in the order of the Horn colour list. */
    public static final List<String> COLOURS = List.of("brown", "grey", "black");

    /** The entry of the Yellow tips list for horns with yellow tips. */
    private static final String TIPS_ON = "on";

    /** The entry for horns with none, whatever the hatch rolls. */
    private static final String TIPS_OFF = "off";

    /** The entries of the Yellow tips list. With none of them picked the hatch rolls the tips. */
    public static final List<String> TIPS = List.of(TIPS_ON, TIPS_OFF);

    private static final BaseSpecies.LookLists LOOK_LISTS =
            new BaseSpecies.LookLists(SETS, COLOURS, TIPS, List.of());

    /** The place of an id that a list does not hold, as {@link List#indexOf} gives it. */
    private static final int NOT_LISTED = -1;

    private HornLook() {
        throw new AssertionError("No HornLook instances");
    }

    /**
     * Returns what the look lists of a species with horns offer: every horn set and colour, and
     * yellow tips on or off.
     */
    public static BaseSpecies.LookLists lookLists() {
        return LOOK_LISTS;
    }

    /**
     * Returns the entry of {@link #TIPS} that stands for a pick.
     *
     * @param yellow whether the pick is yellow tips
     */
    public static String tipsEntry(boolean yellow) {
        return yellow ? TIPS_ON : TIPS_OFF;
    }

    /**
     * Returns whether an entry of {@link #TIPS} gives the horns yellow tips.
     *
     * @param entry the entry
     */
    public static boolean isYellow(String entry) {
        return TIPS_ON.equals(entry);
    }

    /**
     * Whether the animals of a species have horn sets and horn colours: the Triceratops (D571).
     *
     * @param species the entity type id of the species ({@link SpeciesData#entityType()})
     */
    static boolean isHorned(Identifier species) {
        return EntityInit.TRICERATOPS.getId().equals(species);
    }

    /**
     * Returns the horns that a hatch gives an animal with no pick. They follow from its UUID, and
     * each of the twelve looks is equally likely.
     *
     * @param animal the animal's UUID
     */
    public static RolledHorns roll(UUID animal) {
        return new RolledHorns(SETS.get(setPlaceOf(animal)), COLOURS.get(colourPlaceOf(animal)));
    }

    /**
     * Returns the horn set that the animal shows: the pick, else the one that its hatch saved, else
     * the one of its UUID.
     *
     * @param genome the animal's genome; an id that is no horn set counts as none
     * @param animal the animal's UUID
     * @return the number of the set as the art counts them, 1 to 4
     */
    public static int set(DinoData genome, UUID animal) {
        String picked = genome.lookChoices().hornSet().orElse(null);
        RolledHorns rolled = genome.variation().horns().orElse(null);
        return 1 + placeOf(SETS, picked, rolled == null ? null : rolled.set(), setPlaceOf(animal));
    }

    /**
     * Returns whether the animal shows the curved horns of a Triceratops prorsus (D1241).
     *
     * @param genome the animal's genome
     * @param animal the animal's UUID; null for an animal that has not hatched, whose horns are
     *     known only when its genome names them
     */
    static boolean hasCurvedHorns(DinoData genome, @Nullable UUID animal) {
        if (animal != null) {
            return CURVED.contains(SETS.get(set(genome, animal) - 1));
        }
        return genome.lookChoices().hornSet().filter(CURVED::contains).isPresent();
    }

    /**
     * Returns the horn colour that the animal shows: the pick, else the one that its hatch saved,
     * else the one of its UUID.
     *
     * @param genome the animal's genome; an id that is no horn colour counts as none
     * @param animal the animal's UUID
     * @return the place of the colour in {@link #COLOURS}, 0 to 2
     */
    public static int colour(DinoData genome, UUID animal) {
        String picked = genome.lookChoices().hornColour().orElse(null);
        RolledHorns rolled = genome.variation().horns().orElse(null);
        return placeOf(
                COLOURS, picked, rolled == null ? null : rolled.colour(), colourPlaceOf(animal));
    }

    /**
     * Returns whether the horns of the animal have yellow tips: the pick, else what its hatch
     * rolled. It allocates nothing.
     *
     * @param genome the animal's genome
     */
    public static boolean yellowTips(DinoData genome) {
        Boolean picked = genome.lookChoices().yellowTips().orElse(null);
        return picked != null ? picked : genome.variation().yellowTips();
    }

    /**
     * Returns the horns that the animal shows ({@link #set} and {@link #colour}) as one value, for
     * a young that inherits them.
     *
     * @param genome the animal's genome
     * @param animal the animal's UUID
     */
    public static RolledHorns shown(DinoData genome, UUID animal) {
        return new RolledHorns(
                SETS.get(set(genome, animal) - 1), COLOURS.get(colour(genome, animal)));
    }

    /** The place of the picked id, else of the rolled one, else the one of the animal's UUID. */
    private static int placeOf(
            List<String> ids, @Nullable String picked, @Nullable String rolled, int ofUuid) {
        int place = placeOf(ids, picked);
        if (place == NOT_LISTED) {
            place = placeOf(ids, rolled);
        }
        return place == NOT_LISTED ? ofUuid : place;
    }

    private static int placeOf(List<String> ids, @Nullable String id) {
        return id == null ? NOT_LISTED : ids.indexOf(id);
    }

    /** The set takes the two low bits of the hash; the colour takes the bits above them. */
    private static int setPlaceOf(UUID animal) {
        return Math.floorMod(animal.hashCode(), SETS.size());
    }

    private static int colourPlaceOf(UUID animal) {
        return Math.floorMod(animal.hashCode() >>> 2, COLOURS.size());
    }
}
