package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The tracking range that {@link SpeciesTracking} gives an entity type. The records are static, so
 * each test puts the ones before it back.
 */
class SpeciesTrackingTest {
    private Map<EntityType<?>, SpeciesData> recordsBefore;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void keepRecords() {
        recordsBefore = SpeciesRegistry.records();
    }

    @AfterEach
    void putRecordsBack() {
        SpeciesRegistry.replace(recordsBefore);
    }

    @Test
    void aLoadedRecordGivesItsRange() {
        SpeciesRegistry.replace(Map.of(EntityTypes.COW, seenFrom(12)));

        assertEquals(12, SpeciesTracking.rangeChunks(EntityTypes.COW, 10));
    }

    /** The second value differs from the 10 of the fallback record, which must not be used. */
    @Test
    void aTypeWithNoRecordKeepsTheBuiltInRange() {
        SpeciesRegistry.replace(Map.of(EntityTypes.COW, seenFrom(12)));

        assertEquals(10, SpeciesTracking.rangeChunks(EntityTypes.PIG, 10));
        assertEquals(5, SpeciesTracking.rangeChunks(EntityTypes.PIG, 5));
    }

    /**
     * Before the first load the registry holds no record. An earlier test of this run may have
     * loaded some, so the test empties the registry, which gives the look-up the same state.
     */
    @Test
    void beforeTheFirstLoadTheBuiltInRangeHolds() {
        SpeciesRegistry.replace(Map.of());

        assertEquals(5, SpeciesTracking.rangeChunks(EntityTypes.COW, 5));
    }

    /** The fallback record with another tracking range, in chunks. */
    private static SpeciesData seenFrom(int trackingRangeChunks) {
        SpeciesData base = SpeciesData.FALLBACK;
        SpeciesData.Behaviour old = base.behaviour();
        SpeciesData.Behaviour behaviour =
                new SpeciesData.Behaviour(
                        old.activityWindow(),
                        old.sleepWindows(),
                        old.shiftedSleepWindows(),
                        old.callIntervalTicks(),
                        old.stressThreshold(),
                        old.fleeOrStand(),
                        old.personalSpaceRadius(),
                        old.intelligenceRatingMin(),
                        old.intelligenceRatingMax(),
                        old.defaultSpecialGene(),
                        trackingRangeChunks,
                        old.followRange(),
                        old.viewConeDegrees(),
                        old.attackReach(),
                        old.senses(),
                        old.idle());
        return new SpeciesData(
                base.entityType(),
                base.clade(),
                base.stats(),
                base.group(),
                base.breeding(),
                base.growth(),
                behaviour,
                base.diet(),
                base.fossil(),
                base.movement(),
                base.look(),
                base.carriedOver(),
                base.body(),
                base.mouth(),
                base.bodyProfile());
    }
}
