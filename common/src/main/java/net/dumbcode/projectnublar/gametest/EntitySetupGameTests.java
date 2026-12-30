package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gametest.GrowthGameTests.RecordChange;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;

/**
 * GameTests of the seven dinosaur entity types (F2.1): their category, that vanilla never removes
 * an animal by itself, and how far the server sends each species to a player. Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code everydinosaurtypeisacreatureandisallowedonpeaceful}
 *   <li>{@code everydinosaurneedsnoplayerneartostay}
 *   <li>{@code everyspeciesistrackedfromtenchunks}
 *   <li>{@code apackcanchangethetrackedrange}
 * </ul>
 */
public final class EntitySetupGameTests {
    /** The number of dinosaur species. */
    private static final int SPECIES_COUNT = 7;

    /** Vanilla counts a tracking range in chunks and measures it in blocks. */
    private static final int BLOCKS_PER_CHUNK = 16;

    /** The 10 chunks of each shipped species file. */
    private static final int SHIPPED_RANGE_BLOCKS = 160;

    /** The range that {@link #aPackCanChangeTheTrackedRange} gives the Brachiosaurus. */
    private static final int PACK_RANGE_CHUNKS = 12;

    /** The middle of the herd arena, on its floor. */
    private static final BlockPos ANIMAL_POS = new BlockPos(12, 1, 12);

    private EntitySetupGameTests() {
        throw new AssertionError("No EntitySetupGameTests instances");
    }

    /** All seven types are creatures, also the carnivores, and a Peaceful world keeps them. */
    public static void everyDinosaurTypeIsACreatureAndIsAllowedOnPeaceful(GameTestHelper helper) {
        List<EntityType<?>> types = EntityInit.dinosaurTypes();
        helper.assertValueEqual(types.size(), SPECIES_COUNT, "dinosaur types");
        for (EntityType<?> type : types) {
            String name = EntityType.getKey(type).toString();
            helper.assertValueEqual(
                    type.getCategory(), MobCategory.CREATURE, "category of " + name);
            helper.assertTrue(type.isAllowedInPeaceful(), name + " goes away on Peaceful");
        }
        helper.succeed();
    }

    /** No species despawns when no player is near: vanilla asks {@code isPersistenceRequired}. */
    public static void everyDinosaurNeedsNoPlayerNearToStay(GameTestHelper helper) {
        for (EntityType<?> type : EntityInit.dinosaurTypes()) {
            Entity animal = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
            helper.assertTrue(
                    animal instanceof Mob mob && mob.isPersistenceRequired(),
                    EntityType.getKey(type) + " can despawn");
        }
        helper.succeed();
    }

    /**
     * Each species is tracked from 160 blocks (10 chunks), as its species file says (D964).
     *
     * <p>Vanilla keeps the range of a tracked entity private, so the test reads what {@code
     * ChunkMap.addEntity} reads when it starts to track the animal. A player at that distance would
     * show nothing here: the GameTest server has a view distance of 2 chunks.
     */
    public static void everySpeciesIsTrackedFromTenChunks(GameTestHelper helper) {
        List<EntityType<?>> types = EntityInit.dinosaurTypes();
        helper.assertValueEqual(types.size(), SPECIES_COUNT, "dinosaur types");
        for (EntityType<?> type : types) {
            checkTrackedRange(helper, type, SHIPPED_RANGE_BLOCKS);
        }
        helper.succeed();
    }

    /**
     * With 12 chunks in its species record, as a data pack can set it, a new Brachiosaurus is
     * tracked from 192 blocks. A Velociraptor keeps its 160.
     */
    public static void aPackCanChangeTheTrackedRange(GameTestHelper helper) {
        EntityType<?> brachiosaurus = EntityInit.BRACHIOSAURUS.get();
        RecordChange record = new RecordChange(helper, brachiosaurus);
        record.lastStep(
                        () -> {
                            Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
                            SpeciesData changed =
                                    withTrackingRange(loaded.get(brachiosaurus), PACK_RANGE_CHUNKS);
                            SpeciesRegistry.replace(
                                    SpeciesRecordSwap.withRecord(loaded, brachiosaurus, changed));

                            checkTrackedRange(helper, brachiosaurus, 192);
                            checkTrackedRange(
                                    helper, EntityInit.VELOCIRAPTOR.get(), SHIPPED_RANGE_BLOCKS);
                        })
                .run();
        helper.succeed();
    }

    /** The record with another {@code behaviour.tracking_range_chunks}. */
    private static SpeciesData withTrackingRange(SpeciesData data, int chunks) {
        SpeciesData.Behaviour old = data.behaviour();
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
                        chunks,
                        old.followRange(),
                        old.viewConeDegrees(),
                        old.attackReach(),
                        old.senses(),
                        old.idle());
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
                data.group(),
                data.breeding(),
                data.growth(),
                behaviour,
                data.diet(),
                data.fossil(),
                data.movement(),
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }

    private static void checkTrackedRange(
            GameTestHelper helper, EntityType<?> type, int expectedBlocks) {
        ServerLevel level = helper.getLevel();
        Entity animal = helper.spawn(type, ANIMAL_POS);
        boolean tracked = level.getChunkSource().chunkMap.hasEntityWithId(animal.getId());
        int rangeBlocks = animal.getType().clientTrackingRange() * BLOCKS_PER_CHUNK;
        // Before the checks, so a failure leaves no animal in the world.
        animal.discard();

        String name = EntityType.getKey(type).toString();
        helper.assertTrue(tracked, name + " is not tracked at all");
        helper.assertValueEqual(rangeBlocks, expectedBlocks, "tracked range of " + name);
    }
}
