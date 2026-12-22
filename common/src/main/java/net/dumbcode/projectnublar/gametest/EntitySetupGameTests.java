package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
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
 * GameTests of the six dinosaur entity types (F2.1): their category, that vanilla never removes an
 * animal by itself, and how far the server sends each species to a player. Run a test with {@code
 * /test run projectnublar:<name>}, where the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code everydinosaurtypeisacreatureandisallowedonpeaceful}
 *   <li>{@code everydinosaurneedsnoplayerneartostay}
 *   <li>{@code abrachiosaurusistrackedfromitsspeciesrange}
 * </ul>
 */
public final class EntitySetupGameTests {
    /** The number of dinosaur species. */
    private static final int SPECIES_COUNT = 6;

    /** Vanilla counts a tracking range in chunks and measures it in blocks. */
    private static final int BLOCKS_PER_CHUNK = 16;

    /** The middle of the herd arena, on its floor. */
    private static final BlockPos ANIMAL_POS = new BlockPos(12, 1, 12);

    private EntitySetupGameTests() {
        throw new AssertionError("No EntitySetupGameTests instances");
    }

    /** All six types are creatures, also the carnivores, and a Peaceful world keeps them. */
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
     * A new Brachiosaurus is tracked from 192 blocks (12 chunks) and a new Velociraptor from 128 (8
     * chunks), as their species files say, and not from the 160 that both types were built with.
     *
     * <p>Vanilla keeps the range of a tracked entity private, so the test reads what {@code
     * ChunkMap.addEntity} reads when it starts to track the animal. A player at that distance would
     * show nothing here: the GameTest server has a view distance of 2 chunks.
     */
    public static void aBrachiosaurusIsTrackedFromItsSpeciesRange(GameTestHelper helper) {
        checkTrackedRange(helper, EntityInit.BRACHIOSAURUS.get(), 192);
        checkTrackedRange(helper, EntityInit.VELOCIRAPTOR.get(), 128);
        helper.succeed();
    }

    private static void checkTrackedRange(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, int expectedBlocks) {
        ServerLevel level = helper.getLevel();
        Dinosaur animal = helper.spawn(type, ANIMAL_POS);
        boolean tracked = level.getChunkSource().chunkMap.hasEntityWithId(animal.getId());
        int rangeBlocks = animal.getType().clientTrackingRange() * BLOCKS_PER_CHUNK;
        // Before the checks, so a failure leaves no animal in the world.
        animal.discard();

        String name = EntityType.getKey(type).toString();
        helper.assertTrue(tracked, name + " is not tracked at all");
        helper.assertValueEqual(rangeBlocks, expectedBlocks, "tracked range of " + name);
    }
}
