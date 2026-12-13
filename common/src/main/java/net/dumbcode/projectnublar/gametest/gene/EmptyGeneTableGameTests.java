package net.dumbcode.projectnublar.gametest.gene;

import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The stat rebuild with no gene data (F1.5 Task 6, fix round 1): an animal still gets its species
 * stats and size, with every gene factor 1, and only the gene part waits. The test empties the
 * static gene table, so it runs in an environment of its own, only on the GameTest server, and puts
 * the loaded table back on every exit.
 */
public final class EmptyGeneTableGameTests {
    /** First walkable layer of the herd arena ({@code HerdGameTests.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;

    private static final BlockPos ANIMAL_POS = new BlockPos(12, FLOOR_Y, 12);

    /** Ticks for the first server tick and the stat rebuild to run. */
    private static final int SETTLE_TICKS = 2;

    private static final double TOLERANCE = 1.0E-4D;
    private static final double SPEED_EDIT = 30D;
    private static final String REFUSAL =
            "This test empties the gene table of every loaded animal. It runs only on the GameTest"
                    + " server.";

    private EmptyGeneTableGameTests() {
        throw new AssertionError("No EmptyGeneTableGameTests instances");
    }

    /**
     * With an empty gene table, a Velociraptor with a +30 % speed edit gets its species maximum
     * health, the base speed 0.25 (the edit waits for gene data) and its species' adult scale.
     */
    public static void anEmptyGeneTableStillGivesTheSpeciesStatsAndSize(GameTestHelper helper) {
        if (!GameTestServer.class.isAssignableFrom(helper.getLevel().getServer().getClass())) {
            helper.fail(REFUSAL);
        }
        Map<EntityType<?>, GeneData> loaded = GeneTable.loaded().animals();
        helper.runBeforeTestEnd(() -> GeneTable.publishLoaded(loaded));
        try {
            GeneTable.publishLoaded(Map.of());
            EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
            Dinosaur raptor = helper.spawn(type, ANIMAL_POS);
            DinoData genome = new DinoData();
            genome.setBaseDino(type);
            genome.setBasePercentage(100D);
            genome.setGeneValue(GeneInit.SPEED.get(), SPEED_EDIT);
            raptor.setDinoData(genome);
            helper.startSequence()
                    .thenExecuteAfter(
                            SETTLE_TICKS,
                            () -> {
                                try {
                                    checkSpeciesStats(helper, raptor);
                                } finally {
                                    GeneTable.publishLoaded(loaded);
                                }
                            })
                    .thenSucceed();
        } catch (RuntimeException e) {
            GeneTable.publishLoaded(loaded);
            throw e;
        }
    }

    /** The species record's stats, the base speed and the size at a size factor of 1. */
    private static void checkSpeciesStats(GameTestHelper helper, Dinosaur animal) {
        SpeciesData.Stats stats = animal.getSpeciesData().stats();
        assertNear(helper, animal.getMaxHealth(), stats.maxHealth(), "the maximum health");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.ATTACK_DAMAGE),
                stats.attackDamage(),
                "the attack damage");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED),
                Dinosaur.BASE_MOVEMENT_SPEED,
                "the movement speed");
        assertNear(helper, animal.scaleFactor(), animal.adultScaleOffset(), "the size");
        double scale =
                animal.getEntityData().get(Dinosaur.SCALE_MODE) ? animal.adultScaleOffset() : 1D;
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.SCALE),
                scale,
                "the scale attribute");
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(
                Math.abs(actual - expected) <= TOLERANCE,
                what + " is " + actual + ", expected " + expected);
    }
}
