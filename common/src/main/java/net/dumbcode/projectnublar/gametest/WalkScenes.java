package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The scenes of the GameTests of one body: the arenas, a corner, and the ways to put an animal into
 * them.
 *
 * <p>An animal of {@link #hatch} is the same in each run: an adult female with no edited gene and
 * no rolled value, so it has the size of its species file.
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

    // Animals.

    /**
     * Makes each walk of an animal a sprint: it now walks after prey. The order alone says so, not
     * its speed ({@link Dinosaur#sprints}). The prey is a cow that is not in the level, so it is in
     * nobody's way. The test still sends the animal itself: use it for one with no behaviours.
     *
     * @param prey the block in which the prey stands, relative to the test
     */
    static void letSprintAfterPrey(GameTestHelper helper, Dinosaur animal, BlockPos prey) {
        Cow cow = EntityTypes.COW.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(cow != null, "there is no cow");
        cow.setPos(Vec3.atBottomCenterOf(helper.absolutePos(prey)));
        letSprintAfter(animal, cow);
    }

    /** As {@link #letSprintAfterPrey}, after an animal of the test. */
    static void letSprintAfter(Dinosaur animal, LivingEntity prey) {
        BrainUtil.setTargetOfEntity(animal, prey);
        BrainUtil.setMemory(
                animal,
                MemoryModuleType.WALK_TARGET,
                new WalkTarget(new EntityTracker(prey, false), (float) animal.runModifier(), 0));
    }

    /** {@link #hatch(GameTestHelper, EntityType, Vec3)} at the bottom centre of a block. */
    static Dinosaur hatch(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos) {
        return hatch(helper, type, Vec3.atBottomCenterOf(pos));
    }

    /**
     * Spawns an adult female of its own species with all its behaviours, as an incubated egg gives
     * it: the genome, then full hunger and thirst, and stamina at the {@code energy} of its
     * species. Its first server tick applies the stats of its species and keeps those bars.
     *
     * @param feet the place, relative to the test
     */
    static Dinosaur hatch(GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 feet) {
        Dinosaur dinosaur = helper.spawn(type, feet);
        DinoData data = new DinoData();
        data.setBaseDino(type);
        data.setBasePercentage(FULL_SHARE);
        data.setGeneValue(GeneInit.GENDER.get(), FEMALE);
        dinosaur.setDinoData(data);
        float energy = (float) dinosaur.getSpeciesData().stats().energy();
        dinosaur.setStartingNeeds(
                DinoNeedsUtils.getMaxHunger(dinosaur),
                DinoNeedsUtils.getMaxThirst(dinosaur),
                energy);
        return dinosaur;
    }

    /**
     * Turns the whole of an animal, because it eats, drinks and bites only what its body faces.
     * Before its first tick only: after it {@link #turnTo} does.
     *
     * @param yaw the way that it faces, such as that of {@link Direction#toYRot}
     */
    static void face(Dinosaur animal, float yaw) {
        animal.snapTo(animal.position(), yaw, 0F);
        animal.setYBodyRot(yaw);
        animal.setYHeadRot(yaw);
    }

    /**
     * Turns the whole of an animal that has ticked. Its body goes with its yaw, and a set yaw does
     * nothing to a living animal, so the test turns it as a vehicle under it would.
     */
    static void turnTo(Dinosaur animal, float yaw) {
        animal.turnWithDeck(Mth.wrapDegrees(yaw - animal.getYRot()));
        animal.setYBodyRot(animal.getYRot());
        animal.setYHeadRot(animal.getYRot());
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
