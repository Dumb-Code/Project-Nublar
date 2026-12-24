package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link HornLook}: the horn set and the horn colour that a Triceratops shows (D571, D921). A pick
 * of the player wins, and a part with no pick and no saved roll comes from the animal's UUID by the
 * rule that every animal of an older save has its horns from.
 */
class HornLookTest {
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000d001");

    /** The animals of {@code TriceratopsHornsTest}; the last UUID has a negative hash. */
    private static final UUID ZERO = UUID.fromString("00000000-0000-0000-0000-000000000000");

    private static final UUID SEVEN = UUID.fromString("00000000-0000-0000-0000-000000000007");
    private static final UUID TEN = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID NEGATIVE = UUID.fromString("00000000-0000-0000-0000-0000ffffffff");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aPickWinsOverTheUuid() {
        LookChoices look = horns("horn3", "grey");
        UUID real = UUID.fromString("6f1c9a52-3b0e-4d77-9c1e-5a2f80b4d613");

        for (UUID animal : List.of(ZERO, SEVEN, TEN, NEGATIVE, real)) {
            assertHorns(3, 1, look, animal);
        }
    }

    /** Pinned: a changed rule or a moved id would give every saved animal new horns. */
    @Test
    void aPartWithNoPickComesFromTheUuid() {
        assertHorns(1, 0, LookChoices.NONE, ZERO);
        assertHorns(4, 1, LookChoices.NONE, SEVEN);
        assertHorns(3, 2, LookChoices.NONE, TEN);
        assertHorns(4, 0, LookChoices.NONE, NEGATIVE);
    }

    @Test
    void aSetPickKeepsTheRolledColour() {
        assertHorns(1, 2, horns("horn1", null), TEN);
        assertHorns(2, 1, horns("horn2", null), SEVEN);
    }

    @Test
    void aColourPickKeepsTheRolledSet() {
        assertHorns(3, 0, horns(null, "brown"), TEN);
        assertHorns(4, 2, horns(null, "black"), SEVEN);
    }

    /** An id that no list holds, as one of another version, leaves the animal its own horns. */
    @Test
    void anUnknownIdCountsAsNoPick() {
        assertHorns(3, 2, horns("horn9", "pink"), TEN);
    }

    /**
     * D576: one slot for each picked part; another entry of the same list takes no second one. Each
     * slot buys what it counts: the picked part wins over the animal's own, set 1 in brown.
     */
    @Test
    void onlyAPickedPartUsesAnEditSlot() {
        DinoData genome = DefaultBase.cleanGenome(EntityTypes.HORSE);
        DinoData set = genome.withLookChoices(horns("horn3", null));
        DinoData both = genome.withLookChoices(horns("horn3", "grey"));

        assertEquals(0, genome.editCount());
        assertHorns(1, 0, genome.lookChoices(), ZERO);
        assertEquals(1, set.editCount());
        assertHorns(3, 0, set.lookChoices(), ZERO);
        assertEquals(2, both.editCount());
        assertHorns(3, 1, both.lookChoices(), ZERO);

        assertEquals(1, set.withLookChoices(horns("horn1", null)).editCount());
        assertEquals(0, set.withLookChoices(LookChoices.NONE).editCount());
    }

    @Test
    void aListedPickPassesTheCheckAndAnUnlistedOneIsRefused() {
        assertEquals(EditVerdict.OK, check(horns("horn3", null)));
        assertEquals(EditVerdict.OK, check(horns("horn4", "grey")));
        assertEquals(EditVerdict.LOOK_CLOSED, check(horns("horn9", null)));
        assertEquals(EditVerdict.LOOK_CLOSED, check(horns(null, "pink")));
    }

    /** Checks the horns of an animal with these picks and with no horns saved at its hatch. */
    private static void assertHorns(int set, int colour, LookChoices look, UUID animal) {
        DinoData genome = new DinoData().withLookChoices(look);
        assertEquals(set, HornLook.set(genome, animal), () -> "the horn set of " + animal);
        assertEquals(colour, HornLook.colour(genome, animal), () -> "the horn colour of " + animal);
    }

    /** The look with these picks; null for a part with none. */
    private static LookChoices horns(String set, String colour) {
        return new LookChoices(
                Phenotype.NONE, Optional.ofNullable(set), Optional.ofNullable(colour), List.of());
    }

    /**
     * The check of a wish with the look at 75 % DNA. A unit test has no dinosaur of the mod, so the
     * horse stands in, with the facts of a species that has the horn lists.
     */
    private static EditVerdict check(LookChoices look) {
        EntityType<?> base = EntityTypes.HORSE;
        DNAData sample = new DNAData();
        sample.setEntityType(base);
        sample.setDnaPercentage(0.75);
        BaseSpecies horned =
                new BaseSpecies(
                        true,
                        false,
                        true,
                        List.of(VariantLayer.OWN_SET),
                        List.of(),
                        HornLook.lookLists());
        DriveData drive = DriveData.EMPTY.withSample(sample).withId(DRIVE_ID);
        EditContext context =
                new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, horned);
        return EditRules.check(DefaultBase.cleanGenome(base).withLookChoices(look), context);
    }
}
