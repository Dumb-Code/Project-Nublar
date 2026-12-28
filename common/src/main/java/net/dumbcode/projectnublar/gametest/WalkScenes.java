package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The scenes of the GameTests of one body: the arenas, a corner, and the ways to put an animal into
 * them. No scene here needs a herd or makes one.
 *
 * <p>An animal of {@link #hatch} is the same in each run: an adult female with no edited gene and
 * no rolled value, so it has the size of its species file. It joins no group, also when others of
 * its species stand beside it.
 *
 * <p>A test with an adult Brachiosaurus needs an open sky ({@code openSky} of its entry in {@code
 * ModGameTestProvider}): under the barrier roof that vanilla puts on each other test, its head is
 * in a block and it takes hits.
 *
 * <p>An animal of {@link #loadDinosaur} that is hungry, thirsty or tired needs that in its data:
 * its first tick fills each need bar that the data does not name.
 */
public final class WalkScenes {
    /** The first walkable layer of each arena here, relative to the test. */
    static final int FLOOR_Y = 1;

    /**
     * Template {@code herd_arena.nbt}: flat ground of 24 by 24 blocks. Public for {@code
     * ModGameTestProvider}, as the other templates here.
     */
    public static final String ARENA = "herd_arena";

    /** Template {@code herd_track.nbt}: flat ground of 64 by 24 blocks. */
    public static final String TRACK = "herd_track";

    /** Template {@code herd_corridor.nbt}: a track with a lane 3 blocks wide in it. */
    public static final String LANE = "herd_corridor";

    /** Template {@code herd_forest.nbt}: a track with trees in it. */
    public static final String FOREST = "herd_forest";

    /**
     * Template {@code herd_field.nbt}: flat open ground of {@link #FIELD_BLOCKS} by {@link
     * #FIELD_BLOCKS}.
     */
    public static final String FIELD = "herd_field";

    /** The side of {@link #FIELD}, in blocks. */
    static final int FIELD_BLOCKS = 112;

    /**
     * Blocks round an arena in which another animal can reach a test: more than the follow range of
     * a dinosaur inside the arena (35).
     */
    private static final double LEFTOVER_REACH = 40;

    private static final String CLOCK_REFUSAL =
            "This test sets the clock of the whole world, which can give every dinosaur there a"
                    + " new day. It runs only on the GameTest server.";

    /** The whole genome of an animal comes from its own species, in percent. */
    private static final double FULL_SHARE = 100;

    /** The value of the gender gene of a female. */
    private static final double FEMALE = 1;

    private WalkScenes() {
        throw new AssertionError("No WalkScenes instances");
    }

    // The world round a test.

    /**
     * On the GameTest server, removes every dinosaur and every carcass within {@link
     * #LEFTOVER_REACH} of the arena of a test. The server places the tests of a run 5 blocks apart
     * and leaves the animals of each test in the world. On any other server it removes nothing
     * ({@link LeftoverDinosaurCleanup}): there the animals near the arena are the players' own.
     */
    static void removeLeftoverDinosaurs(GameTestHelper helper) {
        if (LeftoverDinosaurCleanup.allowedOn(helper.getLevel().getServer().getClass())) {
            removeDinosaursIn(helper.getLevel(), helper.getBounds().inflate(LEFTOVER_REACH));
        }
    }

    /** Discards every dinosaur and every carcass in an area: no death, no drops. */
    static void removeDinosaursIn(ServerLevel level, AABB area) {
        for (Dinosaur dinosaur : level.getEntitiesOfClass(Dinosaur.class, area)) {
            dinosaur.discard();
        }
        for (CarcassEntity carcass : level.getEntitiesOfClass(CarcassEntity.class, area)) {
            carcass.discard();
        }
    }

    /**
     * Fails a test at once, before it changes anything, when its server is not the GameTest server.
     * {@link GameTestHelper#setTime} sets the clock of the whole world: with {@code /test run} in a
     * normal world, a jump to a later day gives every dinosaur there a new day and can kill it.
     * Call it as the first statement of a test that sets the clock.
     */
    static void requireClockChangeAllowed(GameTestHelper helper) {
        if (!SpeciesRecordSwap.allowedOn(helper.getLevel().getServer().getClass())) {
            helper.fail(CLOCK_REFUSAL);
        }
    }

    // Blocks.

    /**
     * Builds a lane of stone 1 block wide with one corner: it goes along x to the corner, and from
     * there along z. Both ends are open.
     *
     * @param first the first block of the lane, on the floor
     * @param cornerX the column of the corner, east of the first block
     * @param lastZ the last row of the lane, south of the first block
     * @param height the height of the walls, in blocks
     */
    static void placeCorner(
            GameTestHelper helper, BlockPos first, int cornerX, int lastZ, int height) {
        int row = first.getZ();
        for (int y = first.getY(); y < first.getY() + height; y++) {
            for (int x = first.getX(); x <= cornerX + 1; x++) {
                helper.setBlock(new BlockPos(x, y, row - 1), Blocks.STONE);
                if (x < cornerX) {
                    helper.setBlock(new BlockPos(x, y, row + 1), Blocks.STONE);
                }
            }
            for (int z = row; z <= lastZ; z++) {
                helper.setBlock(new BlockPos(cornerX + 1, y, z), Blocks.STONE);
                if (z > row) {
                    helper.setBlock(new BlockPos(cornerX - 1, y, z), Blocks.STONE);
                }
            }
        }
    }

    // Animals.

    /** {@link #hatch(GameTestHelper, EntityType, Vec3)} at the bottom centre of a block. */
    static Dinosaur hatch(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos) {
        return hatch(helper, type, Vec3.atBottomCenterOf(pos));
    }

    /**
     * Spawns an adult with full need bars and with all its behaviours that joins no group.
     *
     * @param feet the place, relative to the test
     */
    static Dinosaur hatch(GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 feet) {
        Dinosaur dinosaur = spawnAdult(helper, type, feet, 0);
        staysAlone(dinosaur);
        return dinosaur;
    }

    /** Keeps an adult out of every group. With no hatch place it changes nothing else. */
    static void staysAlone(Dinosaur dinosaur) {
        dinosaur.setAlone(true);
    }

    /**
     * Spawns an adult female of its own species, as an incubated egg gives it: the genome, then
     * full hunger and thirst, and stamina at the {@code energy} of its species. Its first server
     * tick applies the stats of its species and keeps those bars. It can join a group.
     *
     * @param aggressionGene the value of its aggression gene; 0 for no edit
     */
    static Dinosaur spawnAdult(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            Vec3 feet,
            double aggressionGene) {
        Dinosaur dinosaur = helper.spawn(type, feet);
        DinoData data = new DinoData();
        data.setBaseDino(type);
        data.setBasePercentage(FULL_SHARE);
        data.setGeneValue(GeneInit.GENDER.get(), FEMALE);
        data.setGeneValue(GeneInit.AGGRESSION.get(), aggressionGene);
        dinosaur.setDinoData(data);
        float energy = (float) dinosaur.getSpeciesData().stats().energy();
        dinosaur.setStartingNeeds(
                DinoNeedsUtils.getMaxHunger(dinosaur),
                DinoNeedsUtils.getMaxThirst(dinosaur),
                energy);
        return dinosaur;
    }

    /** Loads a dinosaur from saved data as vanilla loads one, at a place of the test. */
    static Dinosaur loadDinosaur(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            CompoundTag tag,
            BlockPos pos) {
        Entity entity = load(helper, type, tag, pos, EntitySpawnReason.LOAD);
        helper.assertTrue(entity instanceof Dinosaur, "no " + type + " loaded from " + tag);
        helper.getLevel().addFreshEntity(entity);
        return (Dinosaur) entity;
    }

    /**
     * Makes a dinosaur at a place of the test as {@code /summon} without data does ({@code
     * SummonCommand.createEntity}): a load from a tag with no data, then vanilla's spawn set-up,
     * then the add to the level.
     */
    static Dinosaur summon(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos) {
        Entity entity = load(helper, type, new CompoundTag(), pos, EntitySpawnReason.COMMAND);
        helper.assertTrue(entity instanceof Dinosaur, "no dinosaur summoned");
        Dinosaur dinosaur = (Dinosaur) entity;
        ServerLevel level = helper.getLevel();
        dinosaur.finalizeSpawn(
                level,
                level.getCurrentDifficultyAt(dinosaur.blockPosition()),
                EntitySpawnReason.COMMAND,
                null);
        level.addFreshEntity(dinosaur);
        return dinosaur;
    }

    private static Entity load(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            CompoundTag tag,
            BlockPos pos,
            EntitySpawnReason reason) {
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        return EntityType.loadEntityRecursive(
                type,
                tag,
                helper.getLevel(),
                reason,
                created -> {
                    created.snapTo(at.x, at.y, at.z, 0F, 0F);
                    return created;
                });
    }
}
