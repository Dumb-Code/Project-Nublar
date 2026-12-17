package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * The horns of one Triceratops: the horn set and the horn colour that its genome picked in the Edit
 * tab (D571), each on its own. A part with no pick comes from the animal's UUID, which is random at
 * spawn, saved with the animal and known on the client. So such a part is random per animal, stays
 * the same after a save and reload, and needs no saved value (D921).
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

    /** The horn colours in the order of the Horn colour list. */
    public static final List<String> COLOURS = List.of("brown", "grey", "black");

    private static final BaseSpecies.LookLists LOOK_LISTS =
            new BaseSpecies.LookLists(SETS, COLOURS, List.of());

    /** The place of a part that has no pick, as {@link List#indexOf} gives it. */
    private static final int NO_PICK = -1;

    private HornLook() {
        throw new AssertionError("No HornLook instances");
    }

    /** Returns what the look lists of a species with horns offer: every horn set and colour. */
    public static BaseSpecies.LookLists lookLists() {
        return LOOK_LISTS;
    }

    /**
     * Returns the horn set that the animal shows: the pick, else the one of its UUID. The renderer
     * calls it each frame for each horn layer: it allocates nothing.
     *
     * @param look the look picks of the animal's genome; an unknown horn set counts as no pick
     * @param animal the animal's UUID
     * @return the number of the set as the art counts them, 1 to 4
     */
    public static int set(LookChoices look, UUID animal) {
        int picked = placeOf(look.hornSet().orElse(null), SETS);
        // The set takes the two low bits of the hash; the colour takes the bits above them.
        return 1 + (picked == NO_PICK ? Math.floorMod(animal.hashCode(), SETS.size()) : picked);
    }

    /**
     * Returns the horn colour that the animal shows: the pick, else the one of its UUID. The
     * renderer calls it each frame for each horn layer: it allocates nothing.
     *
     * @param look the look picks of the animal's genome; an unknown horn colour counts as no pick
     * @param animal the animal's UUID
     * @return the place of the colour in {@link #COLOURS}, 0 to 2
     */
    public static int colour(LookChoices look, UUID animal) {
        int picked = placeOf(look.hornColour().orElse(null), COLOURS);
        return picked == NO_PICK ? Math.floorMod(animal.hashCode() >>> 2, COLOURS.size()) : picked;
    }

    private static int placeOf(@Nullable String pick, List<String> ids) {
        return pick == null ? NO_PICK : ids.indexOf(pick);
    }
}
