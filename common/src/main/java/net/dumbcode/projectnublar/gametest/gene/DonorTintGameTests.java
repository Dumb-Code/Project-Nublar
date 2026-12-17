package net.dumbcode.projectnublar.gametest.gene;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Morph;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * GameTest of the tint that a donor gives the hatched animal by itself (F1.5b, D878), with the
 * shipped Tyrannosaurus palettes and the shipped wolf coat. It sets two values of the server file
 * for its hatches and puts them back at the end. Run it with {@code /test run
 * projectnublar:ahalfdonorshiftsmorethanatenthandaplayercolourstays}.
 */
public final class DonorTintGameTests {
    private static final int FULL_PERCENT = 100;
    private static final int TENTH = 10;
    private static final int HALF = 50;

    private static final String BASE = "base";
    private static final String BELLY = "belly";

    /** The player's colour on the belly. */
    private static final LayerColour PICKED = new LayerColour(0x336699, 80, 100, 90);

    /** The server file keys of the tint's strength and of the donors' part of the risk chance. */
    private static final String TINT_STRENGTH = "colors.donor_tint_strength";

    private static final String ABNORMAL_PER_SHARE_SQUARED =
            "editing.risk.abnormal.per_share_squared";

    /** The eggs to try for one whose three genomes hatch with the same random draws. */
    private static final int MAX_EGGS = 1000;

    private DonorTintGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * One egg hatches a Tyrannosaurus with no donor, with 10 % wolf and with 50 % wolf. The three
     * roll the same base colour, so only the donor makes them differ: the base of the 10 % animal
     * is nearer to the wolf's colour than the plain one, and the base of the 50 % animal nearer
     * still. The belly that the player coloured is the same on all three, bit for bit.
     *
     * <p>The test sets the default tint strength, and no risk from the donors, so that the three
     * genomes can hatch with the same random draws whatever the server file says.
     */
    public static void aHalfDonorShiftsMoreThanATenthAndAPlayerColourStays(GameTestHelper helper) {
        ModConfigSpec.DoubleValue strength =
                NublarConfig.SERVER_SPEC.getValues().get(TINT_STRENGTH);
        ModConfigSpec.DoubleValue risk =
                NublarConfig.SERVER_SPEC.getValues().get(ABNORMAL_PER_SHARE_SQUARED);
        double strengthBefore = strength.getAsDouble();
        double riskBefore = risk.getAsDouble();
        try {
            strength.set(ColourGates.DEFAULTS.donorTintStrength());
            risk.set(0D);
            checkTheThreeAnimals(helper, hatchesOfOneEgg(helper));
        } finally {
            strength.set(strengthBefore);
            risk.set(riskBefore);
        }
        helper.succeed();
    }

    private static void checkTheThreeAnimals(GameTestHelper helper, List<EggHatch.Result> babies) {
        int wolf =
                EditRules.donorSwatchColours(GeneTable.current().of(EntityTypes.WOLF), null)
                        .getFirst();

        int plain = distance(baseOf(helper, babies.get(0)), wolf);
        int tenth = distance(baseOf(helper, babies.get(1)), wolf);
        int half = distance(baseOf(helper, babies.get(2)), wolf);

        helper.assertTrue(
                half < tenth && tenth < plain,
                "the distance to the wolf's colour is "
                        + plain
                        + " with no donor, "
                        + tenth
                        + " at 10 % and "
                        + half
                        + " at 50 %");
    }

    /**
     * Makes the animal of a hatch, checks that its belly has the player's colour, and returns the
     * colour of its base layer as the renderer reads it.
     */
    private static int baseOf(GameTestHelper helper, EggHatch.Result baby) {
        Entity made =
                EntityInit.TYRANNOSAURUS_REX
                        .get()
                        .create(helper.getLevel(), EntitySpawnReason.BREEDING);
        if (!(made instanceof Dinosaur animal)) {
            throw helper.assertionException(Component.literal("the hatch made " + made));
        }
        animal.prepareHatchling(baby.rolled());
        DinoData genome = animal.getDinoData();
        helper.assertValueEqual(genome.colourOf(BELLY), PICKED, "the belly that the player set");
        helper.assertTrue(!genome.colourOf(BASE).isUnset(), "the base got no natural colour");
        return genome.colourOf(BASE).rgb();
    }

    /**
     * Hatches one egg with no donor, with 10 % and with 50 % wolf, in that order. It takes the
     * first egg that hatches all three with no morph, which has no rolled colour, and with no risk
     * behaviour, which takes one random draw more.
     */
    private static List<EggHatch.Result> hatchesOfOneEgg(GameTestHelper helper) {
        SpeciesData species = SpeciesRegistry.get(EntityInit.TYRANNOSAURUS_REX.get());
        for (int i = 0; i < MAX_EGGS; i++) {
            UUID egg = UUID.nameUUIDFromBytes(("tint-egg-" + i).getBytes(StandardCharsets.UTF_8));
            List<EggHatch.Result> babies =
                    List.of(
                            EggHatch.roll(genome(0), species, egg, EggOrigin.LAB),
                            EggHatch.roll(genome(TENTH), species, egg, EggOrigin.LAB),
                            EggHatch.roll(genome(HALF), species, egg, EggOrigin.LAB));
            if (babies.stream().allMatch(DonorTintGameTests::isPlainHatch)) {
                return babies;
            }
        }
        throw helper.assertionException(
                Component.literal("no egg of " + MAX_EGGS + " hatches with no morph and no risk"));
    }

    private static boolean isPlainHatch(EggHatch.Result baby) {
        CloneVariation variation = baby.rolled().variation();
        return baby.hatched()
                && variation.morph() == Morph.NONE
                && variation.riskBehaviour() == RiskBehaviour.NONE;
    }

    /** A Tyrannosaurus genome with a wolf share, and the player's colour on its belly. */
    private static DinoData genome(int wolfShare) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        DinoData genome = DefaultBase.cleanGenome(rex);
        if (wolfShare > 0) {
            genome.setBasePercentage(FULL_PERCENT - wolfShare);
            genome.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), wolfShare);
        }
        return genome.withLayerColours(Map.of(VariantLayer.ownSet(BELLY), PICKED));
    }

    /** The sum of the differences of the three channels. */
    private static int distance(int rgb, int other) {
        return Math.abs(ARGB.red(rgb) - ARGB.red(other))
                + Math.abs(ARGB.green(rgb) - ARGB.green(other))
                + Math.abs(ARGB.blue(rgb) - ARGB.blue(other));
    }
}
