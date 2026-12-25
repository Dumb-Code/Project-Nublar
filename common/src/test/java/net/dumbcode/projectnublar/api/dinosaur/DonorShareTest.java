package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DonorShare.Donor;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@link DonorShare}: which donor DNA raises which pigment condition, and how far. */
class DonorShareTest {
    private static final double TOLERANCE = 1e-12;

    /** The most share of one donor of {@link EditGates#DEFAULTS}, in percent. */
    private static final double MOST = 50;

    /** No condition comes but from a donor, and a full donor share always gives its condition. */
    private static final PigmentRates DONORS_ONLY =
            PigmentRollTest.rates(new double[] {0, 0, 0, 0, 0, 0, 0, 0}, 0, 1);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aFullRabbitShareHasTheFactorOne() {
        assertEquals(1, factor(mix(EntityTypes.RABBIT, "brown", MOST), Donor.RABBIT), TOLERANCE);
        assertEquals(1, factor(mix(EntityTypes.RABBIT, null, 80), Donor.RABBIT), TOLERANCE);

        // The coats of one animal add up, whatever they are.
        DinoData twoCoats = mix(EntityTypes.RABBIT, "white", 20);
        twoCoats.addEntity(new DinoData.EntityInfo(EntityTypes.RABBIT, "evil"), 30);
        assertEquals(1, factor(twoCoats, Donor.RABBIT), TOLERANCE);
    }

    @Test
    void halfTheMostShareAddsHalf() {
        assertEquals(0.5, factor(mix(EntityTypes.RABBIT, "brown", 25), Donor.RABBIT), TOLERANCE);
        assertEquals(0.2, factor(mix(EntityTypes.PARROT, "blue", 10), Donor.BLUE_PARROT), 1e-12);
    }

    /** Also not a genome of the legacy Edit page, which has its own base in the donor map. */
    @Test
    void noDonorShareAddsNothing() {
        DinoData ownBase = mix(EntityTypes.PIG, null, 0);
        ownBase.setBaseDino(EntityTypes.RABBIT);
        ownBase.addEntity(new DinoData.EntityInfo(EntityTypes.RABBIT, null), 100);
        DinoData broken = mix(EntityTypes.RABBIT, null, Double.NaN);
        DinoData below = mix(EntityTypes.RABBIT, null, -20);
        for (Donor donor : Donor.values()) {
            assertEquals(0, factor(mix(EntityTypes.COW, null, MOST), donor), donor.name());
            assertEquals(0, factor(ownBase, donor), "the base as " + donor);
            assertEquals(0, factor(broken, donor), "a broken share of " + donor);
            assertEquals(0, factor(below, donor), "a share below 0 of " + donor);
        }
    }

    @Test
    void aTabbyCatAddsNothingAndAnAllBlackCatAddsToMelanistic() {
        for (String other : List.of("minecraft:tabby", "minecraft:black", "x:all_black")) {
            DinoData cat = mix(EntityTypes.CAT, other, MOST);
            assertEquals(0, factor(cat, Donor.BLACK_CAT), other);
            assertEquals(PigmentGenes.NORMAL, clone(cat), other);
        }
        assertEquals(0, factor(mix(EntityTypes.CAT, null, MOST), Donor.BLACK_CAT), "no coat");

        DinoData black = mix(EntityTypes.CAT, "minecraft:all_black", MOST);
        assertEquals(1, factor(black, Donor.BLACK_CAT), TOLERANCE);
        assertEquals(List.of(PigmentCondition.MELANISTIC), clone(black).shown());
    }

    @Test
    void aCalicoShareIsCountedApartFromOtherCats() {
        DinoData cats = mix(EntityTypes.CAT, "minecraft:calico", 10);
        cats.addEntity(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:all_black"), 25);
        cats.addEntity(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby"), 15);

        assertEquals(0.2, factor(cats, Donor.CALICO_CAT), TOLERANCE);
        assertEquals(0.5, factor(cats, Donor.BLACK_CAT), TOLERANCE);
    }

    @Test
    void eachDonorRaisesOnlyItsOwnCondition() {
        Map<Donor, DinoData> genomes =
                Map.of(
                        Donor.RABBIT, mix(EntityTypes.RABBIT, "gold", MOST),
                        Donor.AXOLOTL, mix(EntityTypes.AXOLOTL, "lucy", MOST),
                        Donor.BLACK_CAT, mix(EntityTypes.CAT, "minecraft:all_black", MOST),
                        Donor.BLUE_PARROT, mix(EntityTypes.PARROT, "blue", MOST),
                        Donor.HORSE, mix(EntityTypes.HORSE, "chestnut.white_dots", MOST),
                        Donor.CALICO_CAT, mix(EntityTypes.CAT, "minecraft:calico", MOST));
        genomes.forEach((animal, genome) -> {
            for (Donor donor : Donor.values()) {
                assertEquals(donor == animal ? 1 : 0, factor(genome, donor), animal + " " + donor);
            }
        });

        assertEquals(List.of(PigmentCondition.ALBINO), clone(genomes.get(Donor.RABBIT)).shown());
        assertEquals(
                List.of(PigmentCondition.LEUCISTIC), clone(genomes.get(Donor.AXOLOTL)).shown());
        assertEquals(
                List.of(PigmentCondition.MELANISTIC), clone(genomes.get(Donor.BLACK_CAT)).shown());
        assertEquals(
                List.of(PigmentCondition.AXANTHIC), clone(genomes.get(Donor.BLUE_PARROT)).shown());
        // Their conditions are not genes.
        assertEquals(PigmentGenes.NORMAL, clone(genomes.get(Donor.HORSE)));
        assertEquals(PigmentGenes.NORMAL, clone(genomes.get(Donor.CALICO_CAT)));
        // An axolotl or a parrot of another colour gives nothing.
        assertEquals(PigmentGenes.NORMAL, clone(mix(EntityTypes.AXOLOTL, "wild", MOST)));
        assertEquals(PigmentGenes.NORMAL, clone(mix(EntityTypes.PARROT, "red_blue", MOST)));
    }

    private static double factor(DinoData genome, Donor donor) {
        return DonorShare.factor(genome, donor, EditGates.DEFAULTS);
    }

    /** The genes of a clone when only a donor gives a condition, and then always. */
    private static PigmentGenes clone(DinoData genome) {
        return PigmentRoll.genes(
                genome, PigmentRollTest.gates(1), DONORS_ONLY, RandomSource.create(4));
    }

    /** A genome with one donor entry; a pig stands in for the mod's dinosaurs. */
    static DinoData mix(EntityType<?> donor, String variant, double percent) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.PIG);
        genome.setBasePercentage(100 - percent);
        genome.addEntity(new DinoData.EntityInfo(donor, variant), percent);
        return genome;
    }
}
