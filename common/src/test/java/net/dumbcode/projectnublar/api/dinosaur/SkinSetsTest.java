package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SkinSets}: which skin sets a species has, and which one an animal wears. The species of
 * the test is {@link SpeciesDataCodecTest#full()}: 4 blocks high, walks at 2, runs at 6, turns 8
 * degrees per tick and 16 at hatch.
 */
class SkinSetsTest {
    private static final double DELTA = 1e-9;
    private static final Identifier REX = Constants.modLoc("tyrannosaurus_rex");
    private static final Identifier RAPTOR = Constants.modLoc("velociraptor");
    private static final Identifier SORNA_MODEL = Constants.modLoc("velociraptor_sorna");

    /** A set with a model, a size and speeds of its own; the forest comes before the desert. */
    private static final SpeciesData.Variant SORNA =
            new SpeciesData.Variant(
                    "sorna",
                    "raptor_sorna",
                    List.of("forest", "desert"),
                    Optional.of(new SkinModel(SORNA_MODEL, 2.5, 3, 4)),
                    0.65,
                    new SkinProfile.Overrides(
                            new SkinProfile.GrowthValues(
                                    Optional.of(5.5), Optional.empty(), Optional.empty()),
                            new SkinProfile.MovementValues(
                                    Optional.of(2.5),
                                    Optional.empty(),
                                    Optional.empty(),
                                    Optional.of(12.0),
                                    Optional.empty()),
                            new SkinProfile.BodyValues(
                                    Optional.of(30), Optional.empty(), Optional.empty())));

    /** A set that names nothing of its own, and two groups that {@link #SORNA} has already. */
    private static final SpeciesData.Variant PLAIN =
            new SpeciesData.Variant(
                    "plain",
                    "raptor_plain",
                    List.of("desert", "caves", "forest"),
                    Optional.empty(),
                    1,
                    SkinProfile.Overrides.NONE);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theBaseSetIsAlwaysFirst() {
        for (List<SpeciesData.Variant> variants :
                List.of(List.<SpeciesData.Variant>of(), List.of(SORNA), List.of(PLAIN, SORNA))) {
            SkinSet base = SkinSets.of(speciesWith(variants)).getFirst();

            assertEquals("", base.id());
            assertEquals("", base.textureSet());
            assertEquals(Optional.empty(), base.model());
            assertEquals(SpeciesDataCodecTest.numbersOfFull(4, 2, 6, 8, 16), base.numbers());
            assertEquals(1, base.maleColourStrength(), DELTA);
        }
        assertEquals(List.of("", "plain", "sorna"), idsOf(speciesWith(List.of(PLAIN, SORNA))));
    }

    /** The river is in no set; the desert is in both, and the first set in the file has it. */
    @Test
    void aGroupThatNoSetNamesBelongsToTheBaseSet() {
        assertEquals(
                List.of(BiomeGroup.values()),
                SkinSets.of(speciesWith(List.of())).getFirst().biomeGroups());

        List<SkinSet> sets = SkinSets.of(speciesWith(List.of(SORNA, PLAIN)));

        assertEquals(
                List.of(
                        BiomeGroup.BADLANDS,
                        BiomeGroup.PLAINS,
                        BiomeGroup.TAIGA,
                        BiomeGroup.HILLS,
                        BiomeGroup.SWAMP,
                        BiomeGroup.RIVER),
                sets.getFirst().biomeGroups());
        assertEquals(List.of(BiomeGroup.FOREST, BiomeGroup.DESERT), sets.get(1).biomeGroups());
        assertEquals(List.of(BiomeGroup.CAVES), sets.get(2).biomeGroups());
    }

    @Test
    void anUnknownIdResolvesToTheBaseSetWithTheSpeciesProfile() {
        SpeciesData species = speciesWith(List.of(SORNA));
        List<SkinSet> sets = SkinSets.of(species);

        assertSame(sets.getFirst(), SkinSets.resolve(sets, "dropped"));
        assertSame(sets.getFirst(), SkinSets.resolve(sets, ""));
        assertSame(sets.get(1), SkinSets.resolve(sets, "sorna"));

        for (String id : List.of("dropped", "")) {
            assertEquals(
                    new SkinProfile(species.growth(), species.movement(), species.bodyProfile()),
                    SkinSets.profile(species, id),
                    id);
        }
        assertEquals(5.5, SkinSets.profile(species, "sorna").growth().baseHeightBlocks(), DELTA);
    }

    /**
     * Each value of the file reaches the set, and each value that it leaves out is the species'.
     */
    @Test
    void aSetHasItsOwnModelAndValuesAndElseThoseOfTheSpecies() {
        SpeciesData species = speciesWith(List.of(SORNA));

        SkinSet sorna = SkinSets.resolve(SkinSets.of(species), "sorna");
        SkinProfile profile = SkinSets.profile(species, "sorna");

        assertEquals("raptor_sorna", sorna.textureSet());
        assertEquals(Optional.of(new SkinModel(SORNA_MODEL, 2.5, 3, 4)), sorna.model());
        assertEquals(0.65, sorna.maleColourStrength(), DELTA);
        // The pace and the gaits are those of the species: no set has its own.
        assertEquals(SpeciesDataCodecTest.numbersOfFull(5.5, 2.5, 6, 12, 16), sorna.numbers());
        assertEquals(species.movement().pace(), profile.movement().pace());
        assertEquals(species.movement().heights(), profile.movement().heights());
        assertEquals(species.movement().gait(), profile.movement().gait());
        assertEquals(species.movement().options(), profile.movement().options());
        assertEquals(Optional.of(3.78), profile.growth().heightRangeMin());
        assertEquals(45, profile.growth().growthDays());
        assertEquals(Optional.of(4.0), profile.movement().walkToRunSwitchSpeed());
        assertEquals(new BodyProfile(400, 30, 0.55, 0.5), profile.body());
    }

    /** The adult rate is the hatchling's in a species that names no hatchling rate. */
    @Test
    void aTurnRateOfASetIsAlsoTheOneOfItsHatchlings() {
        var movement =
                new SpeciesData.Movement(
                        Optional.empty(), Optional.empty(), Optional.empty(), 10, 10, false);
        var values =
                new SkinProfile.MovementValues(
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(14.0),
                        Optional.empty());

        SpeciesData.Movement own = values.over(movement);

        assertEquals(14, own.turnRateDegPerTick(), DELTA);
        assertEquals(14, own.hatchlingTurnRateDegPerTick(), DELTA);
        assertEquals(new SkinNumbers(4, 0, 0, 14, 14), SkinNumbers.of(full().growth(), own));
    }

    /** The body of a species is known only after its file is read, and its sets follow it. */
    @Test
    void theSetsFollowTheBodyOfTheSpecies() {
        BodyProfile heavy = new BodyProfile(3820, 20, 0.6, 0.45);

        SpeciesData species = speciesWith(List.of(SORNA, PLAIN)).withBodyProfile(heavy);

        assertEquals(heavy, SkinSets.profile(species, "").body());
        assertEquals(heavy, SkinSets.profile(species, "plain").body());
        assertEquals(
                new BodyProfile(3820, 30, 0.6, 0.45), SkinSets.profile(species, "sorna").body());
        assertEquals(full().eyeshine(), species.eyeshine());
    }

    /** A set of a data pack has its own files, with the layer names of the base set. */
    @Test
    void aSetWithNoRowsHasTheRowsOfTheBaseSet() {
        for (Gender sex : Gender.values()) {
            List<SpeciesLayers.Layer> base = SpeciesLayers.of(REX, "", sex);

            assertTrue(base.size() > 5, sex + ": " + base);
            assertEquals(base, SpeciesLayers.of(REX, "sorna", sex));
            assertTrue(SpeciesLayers.isDetail(REX, "sorna", sex, "eyes"));
        }
        assertEquals("feet", SpeciesLayers.of(REX, "sorna", Gender.MALE).get(9).name());
        assertEquals(10, SpeciesLayers.of(REX, "sorna", Gender.FEMALE).size());
    }

    /**
     * No layer of a Tyrannosaurus was painted again for another model, so each of its sets draws on
     * its own model only. {@link SpeciesLayersTest} has the species with such layers.
     */
    @Test
    void aSetHasItsRowsOnItsOwnModelOnly() {
        List<SkinSet> sets = SkinSets.of(speciesWith(List.of(SORNA, PLAIN)));
        List<SpeciesLayers.Layer> rows = SpeciesLayers.of(REX, "", Gender.MALE);

        assertEquals(rows, SpeciesLayers.fitted(REX, sets.getFirst(), null, Gender.MALE));
        assertEquals(rows, SpeciesLayers.fitted(REX, sets.get(1), SORNA_MODEL, Gender.MALE));
        assertEquals(rows, SpeciesLayers.fitted(REX, sets.get(2), null, Gender.MALE));
        assertEquals(
                List.of(), SpeciesLayers.fitted(REX, sets.getFirst(), SORNA_MODEL, Gender.MALE));
        assertEquals(List.of(), SpeciesLayers.fitted(REX, sets.get(1), null, Gender.MALE));
        for (SpeciesLayers.Layer row : rows) {
            assertEquals(List.of(), row.hides(), row.name());
        }
    }

    private static List<String> idsOf(SpeciesData species) {
        return SkinSets.of(species).stream().map(SkinSet::id).toList();
    }

    private static SpeciesData full() {
        return SpeciesDataCodecTest.full();
    }

    private static SpeciesData speciesWith(List<SpeciesData.Variant> variants) {
        SpeciesData full = full();
        return full.withLook(full.look().withVariants(variants));
    }
}
