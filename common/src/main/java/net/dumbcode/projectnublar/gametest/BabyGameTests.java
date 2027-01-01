package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Drink;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.SetHunting;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the young animals (F2.1): a baby follows its parent, and no young animal hunts, but
 * it eats and starves as an adult does ({@link LabHatchlingGameTests} has the home of a lab
 * hatchling). Run a test with {@code /test run projectnublar:<name>}, where the name is the method
 * name in lower case.
 *
 * <p>A test with walking animals has an environment of its own, because an adult in the arena
 * beside it would end that a lab hatchling is alone. It also sets the day time to the morning, so
 * that no animal sleeps; its environment puts the day time back. The parents have no AI: the test
 * moves them along a straight line.
 */
public final class BabyGameTests {
    /** First walkable layer of the arena. */
    static final int FLOOR_Y = 1;

    /** The least straight distance, in blocks, at which a Brachiosaurus calf stops. */
    private static final double LEAST_STOP_BLOCKS = 3.5;

    private static final int MORNING = 1_000;

    /** From 1,500 to 4,500 a hatchling of a species that sleeps at night is up. */
    private static final int HATCHLINGS_ARE_UP = 2_000;

    private static final int DAY_TICKS = 24_000;

    /** Ticks for a new animal's first server tick to have run. */
    static final int SETTLE_TICKS = 2;

    /** The speed of a moved animal: a Velociraptor hatchling walks 0.066 blocks per tick. */
    private static final double STEP_BLOCKS = 0.05;

    /**
     * The speed of a moved Triceratops or Brachiosaurus: their hatchlings walk 0.042 and 0.039
     * blocks per tick.
     */
    private static final double SLOW_STEP_BLOCKS = 0.035;

    /** An adult Velociraptor in a hurry. Its hatchling runs 0.225 blocks per tick at the most. */
    private static final double ADULT_STEP_BLOCKS = 0.3;

    private static final int TWELVE_BLOCKS_TICKS = 240;

    /** The ticks for 12 blocks at {@link #SLOW_STEP_BLOCKS}. */
    private static final int SLOW_TWELVE_BLOCKS_TICKS = 343;

    /** The ticks in which a calf goes the last blocks to a parent that stands. */
    private static final int ARRIVE_TICKS = 100;

    private static final int STAND_TICKS = 200;
    static final int LONG_STAY_TICKS = 600;

    /** The share of its hunger bar of a hungry animal: below 75 % it wants food. */
    private static final float HUNGRY_SHARE = 0.5F;

    private static final float FED_SHARE = 0.75F;
    private static final float THIRSTY_SHARE = 0.5F;
    private static final float WATERED_SHARE = 0.9F;

    private BabyGameTests() {
        throw new AssertionError("No BabyGameTests instances");
    }

    // A baby follows its parent.

    /** A Velociraptor hatchling, 5 blocks behind, follows for 12 blocks and stops beside. */
    public static void aBabyFollowsItsParentAndStopsThreeBlocksAway(GameTestHelper helper) {
        prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur parent = parentAt(helper, type, at(8.5, 12.5));
        Dinosaur baby = calfOf(helper, parent, 0, at(3.5, 12.5));
        double startX = baby.getX();
        helper.startSequence()
                .thenExecuteFor(TWELVE_BLOCKS_TICKS, () -> stepEast(parent))
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            double distance = baby.distanceTo(parent);
                            helper.assertTrue(
                                    distance >= 2 && distance <= 4,
                                    "the baby ended " + distance + " blocks from its parent");
                            assertWalked(helper, baby, startX, 10);
                        })
                .thenSucceed();
    }

    /**
     * The parent goes 13 blocks, faster than its hatchling can run. The hatchling falls back to
     * more than 9 blocks, outside the box in which it finds a parent, and still arrives.
     */
    public static void aHatchlingDoesNotLoseAParentThatWalksFaster(GameTestHelper helper) {
        prepare(helper);
        Dinosaur parent = parentAt(helper, EntityInit.VELOCIRAPTOR.get(), at(8.5, 12.5));
        Dinosaur baby = calfOf(helper, parent, 0, at(3.5, 12.5));
        helper.startSequence()
                .thenExecuteFor(44, () -> stepEast(parent, ADULT_STEP_BLOCKS))
                .thenExecute(() -> {
                    double distance = baby.distanceTo(parent);
                    helper.assertTrue(
                            distance > 9 && distance < 16,
                            "the baby is " + distance + " blocks behind its parent");
                })
                .thenWaitUntil(() -> assertDistance(helper, baby, parent, 2, 4))
                .thenSucceed();
    }

    /** It is hungry beside its parent, and the feeder is 10 blocks away: it goes there and eats. */
    public static void aHungryCalfLeavesItsStandingParentForAFeeder(GameTestHelper helper) {
        prepare(helper);
        leavesItsParentToEat(
                helper,
                new PlacedBlocks(helper).openFeeder(new BlockPos(16, FLOOR_Y, 12), Items.BEEF));
    }

    /** The same with the carcass of a Triceratops. */
    public static void aHungryCalfLeavesItsStandingParentForACarcass(GameTestHelper helper) {
        prepare(helper);
        placeCarcass(helper, at(16.5, 12.5));
        leavesItsParentToEat(helper, new PlacedBlocks(helper));
    }

    private static void leavesItsParentToEat(GameTestHelper helper, PlacedBlocks food) {
        Dinosaur parent = parentAt(helper, EntityInit.VELOCIRAPTOR.get(), at(4.5, 12.5));
        Dinosaur calf = calfOf(helper, parent, 0, at(6.5, 12.5));
        food.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> makeHungry(calf))
                .thenWaitUntil(() -> assertFed(helper, calf))
                .thenSucceed();
    }

    /**
     * A closed wall goes up round a calf that walks to its parent. It tries again, but not in each
     * tick: every try plans a path.
     */
    public static void aCalfWithNoWayToItsParentTriesOnlyNowAndThen(GameTestHelper helper) {
        prepare(helper);
        Dinosaur parent = parentAt(helper, EntityInit.VELOCIRAPTOR.get(), at(12.5, 12.5));
        Dinosaur calf = calfOf(helper, parent, 0, at(5.5, 12.5));
        WalkTarget[] last = new WalkTarget[1];
        int[] tries = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertFollows(helper, calf, parent))
                .thenExecute(() -> placeRing(helper, new BlockPos(5, FLOOR_Y, 12), Blocks.STONE))
                .thenExecuteFor(
                        STAND_TICKS,
                        () -> {
                            WalkTarget walk =
                                    BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET);
                            if (follows(calf, parent) && walk != last[0]) {
                                last[0] = walk;
                                tries[0]++;
                            }
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                tries[0] >= 2 && tries[0] <= 7,
                                "the calf tried " + tries[0] + " times"))
                .thenSucceed();
    }

    /** A square wall 3 blocks high round 3 x 3 free blocks; air takes it away. */
    static void placeRing(GameTestHelper helper, BlockPos middle, Block block) {
        for (BlockPos pos :
                BlockPos.betweenClosed(middle.offset(-2, 0, -2), middle.offset(2, 2, 2))) {
            int out =
                    Math.max(
                            Math.abs(pos.getX() - middle.getX()),
                            Math.abs(pos.getZ() - middle.getZ()));
            if (out == 2) {
                helper.setBlock(pos, block);
            }
        }
    }

    /** The parent goes 20 blocks away at once, while the baby walks to it. */
    public static void aBabyStopsFollowingBeyondSixteenBlocks(GameTestHelper helper) {
        prepare(helper);
        Dinosaur parent = parentAt(helper, EntityInit.VELOCIRAPTOR.get(), at(9.5, 12.5));
        Dinosaur baby = calfOf(helper, parent, 0, at(3.5, 12.5));
        helper.startSequence()
                .thenWaitUntil(() -> assertFollows(helper, baby, parent))
                .thenExecute(() -> parent.setPos(baby.position().add(20, 0, 0)))
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(100, () -> assertDoesNotFollow(helper, baby, parent))
                .thenSucceed();
    }

    /** The same parent is followed as soon as it stands on the floor. */
    public static void aBabyDoesNotFollowAParentTenBlocksAbove(GameTestHelper helper) {
        prepare(helper);
        Dinosaur parent =
                parentAt(helper, EntityInit.VELOCIRAPTOR.get(), new Vec3(9.5, FLOOR_Y + 10, 12.5));
        Dinosaur baby = calfOf(helper, parent, 0, at(3.5, 12.5));
        helper.startSequence()
                .thenExecuteFor(100, () -> assertDoesNotFollow(helper, baby, parent))
                .thenExecute(() -> parent.setPos(parent.position().add(0, -10, 0)))
                .thenWaitUntil(() -> assertFollows(helper, baby, parent))
                .thenSucceed();
    }

    /**
     * A hatchling and a half-grown calf, each behind a parent of its own ({@link #followTwice}).
     * The hatchling stops at 4 blocks and the calf at 5 ({@link #assertStopsAt}).
     */
    public static void aBrachiosaurusCalfStopsBesideItsParent(GameTestHelper helper) {
        prepare(helper);
        helper.setTime(HATCHLINGS_ARE_UP);
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Dinosaur first = parentAt(helper, type, at(9.5, 6.5));
        Dinosaur hatchling = calfOf(helper, first, 0, at(3.5, 6.5));
        Dinosaur second = parentAt(helper, type, at(9.5, 17.5));
        Dinosaur calf = calfOf(helper, second, 0.5, at(3, 17.5));
        followTwice(
                helper, List.of(new Follower(hatchling, first, 4), new Follower(calf, second, 5)));
    }

    /** A half-grown Brachiosaurus calf and its parent, both with the size mode off. */
    public static void theSameWithScaleModeOff(GameTestHelper helper) {
        prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Dinosaur parent = GrowthGameTests.spawnWithScaleMode(helper, type, 1, false);
        parent.setPos(helper.absoluteVec(at(9.5, 12.5)));
        parent.setDinoFamilyUuid(UUID.randomUUID());
        Dinosaur calf = GrowthGameTests.spawnWithScaleMode(helper, type, 0.5, false);
        calf.setPos(helper.absoluteVec(at(3, 12.5)));
        makeCalf(calf, parent);
        followTwice(helper, List.of(new Follower(calf, parent, 5)));
    }

    /** A calf, the parent that it follows and the distance in blocks at which it stops. */
    private record Follower(Dinosaur calf, Dinosaur parent, int stopBlocks) {}

    /**
     * Each parent walks 12 blocks and stands. Its calf follows and stops beside it, and their boxes
     * do not touch. Then the parent walks on, and the calf does the same again.
     */
    private static void followTwice(GameTestHelper helper, List<Follower> followers) {
        double[] startX = new double[followers.size()];
        GameTestSequence sequence = helper.startSequence();
        for (int walk = 0; walk < 2; walk++) {
            sequence.thenExecute(
                            () -> {
                                for (int i = 0; i < startX.length; i++) {
                                    startX[i] = followers.get(i).calf().getX();
                                }
                            })
                    .thenExecuteFor(
                            SLOW_TWELVE_BLOCKS_TICKS,
                            () -> followers.forEach(f -> stepEast(f.parent(), SLOW_STEP_BLOCKS)))
                    .thenExecuteFor(
                            STAND_TICKS,
                            () -> followers.forEach(f -> assertApart(helper, f.calf(), f.parent())))
                    .thenExecute(() -> {
                        for (int i = 0; i < startX.length; i++) {
                            Follower follower = followers.get(i);
                            assertStopsAt(
                                    helper,
                                    follower.calf(),
                                    follower.parent(),
                                    follower.stopBlocks());
                            assertWalked(helper, follower.calf(), startX[i], 8);
                        }
                    });
        }
        sequence.thenSucceed();
    }

    /**
     * A Tyrannosaurus goes up two steps of one block and stands there. The body of its half-grown
     * calf is 2.19 blocks high, so from the floor its head is above the parent's feet.
     */
    public static void aCalfBelowItsParentOnAStairStopsBesideIt(GameTestHelper helper) {
        prepare(helper);
        for (int z = 8; z <= 16; z++) {
            helper.setBlock(new BlockPos(16, FLOOR_Y, z), Blocks.STONE);
            for (int x = 17; x <= 22; x++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, FLOOR_Y + 1, z), Blocks.STONE);
            }
        }
        Dinosaur parent = parentAt(helper, EntityInit.TYRANNOSAURUS_REX.get(), at(7.5, 12.5));
        Dinosaur calf = calfOf(helper, parent, 0.5, at(1.5, 12.5));
        double startX = calf.getX();
        helper.startSequence()
                .thenExecuteFor(
                        TWELVE_BLOCKS_TICKS,
                        () -> {
                            stepEast(parent);
                            // The front of the body is the first part that needs the step.
                            double front =
                                    helper.relativeVec(parent.position()).x
                                            + parent.getBbWidth() / 2;
                            int steps = front < 16 ? 0 : front < 17 ? 1 : 2;
                            parent.setPos(
                                    parent.getX(),
                                    helper.absoluteVec(at(0, 0)).y + steps,
                                    parent.getZ());
                        })
                .thenExecute(() ->
                        GrowthGameTests.assertNear(
                                helper,
                                helper.relativeVec(parent.position()).y,
                                FLOOR_Y + 2,
                                GrowthGameTests.TOLERANCE,
                                "the height at which the parent stands"))
                .thenExecuteFor(STAND_TICKS, () -> assertApart(helper, calf, parent))
                .thenExecute(() -> assertWalked(helper, calf, startX, 8))
                .thenSucceed();
    }

    /**
     * While a Brachiosaurus calf walks to its parent, the parent goes up 6 blocks. The stop
     * distance alone never ends that walk, because 6 blocks up is already the whole distance: the
     * calf, 9 blocks high, would go on until it stands in its parent.
     */
    public static void aCalfDoesNotWalkIntoAParentThatWentUpSixBlocks(GameTestHelper helper) {
        prepare(helper);
        Dinosaur parent = parentAt(helper, EntityInit.BRACHIOSAURUS.get(), at(15.5, 12.5));
        Dinosaur calf = calfOf(helper, parent, 0.7, at(8.2, 12.5));
        // It faces its parent, so that it loses no time with a turn.
        calf.snapTo(calf.getX(), calf.getY(), calf.getZ(), -90F, 0F);
        calf.setYBodyRot(-90F);
        calf.setYHeadRot(-90F);
        double startX = calf.getX();
        helper.startSequence()
                .thenWaitUntil(() -> assertFollows(helper, calf, parent))
                .thenExecute(() -> parent.setPos(parent.position().add(0, 6, 0)))
                .thenExecuteFor(STAND_TICKS, () -> assertApart(helper, calf, parent))
                .thenExecute(() -> assertWalked(helper, calf, startX, 3))
                .thenSucceed();
    }

    /** Two half-grown Triceratops beside their parent are put into each other, and part. */
    public static void twoCalvesOfOneParentPart(GameTestHelper helper) {
        prepare(helper);
        Dinosaur parent = parentAt(helper, EntityInit.TRICERATOPS.get(), at(9.5, 12.5));
        Dinosaur first = calfOf(helper, parent, 0.5, at(3, 11.5));
        Dinosaur second = calfOf(helper, parent, 0.5, at(3, 13.5));
        double startX = first.getX();
        double secondX = second.getX();
        int[] together = new int[3];
        helper.startSequence()
                .thenExecuteFor(SLOW_TWELVE_BLOCKS_TICKS, () -> stepEast(parent, SLOW_STEP_BLOCKS))
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            assertWalked(helper, first, startX, 8);
                            assertWalked(helper, second, secondX, 8);
                            // Not the same point: then no side would be the way out.
                            second.setPos(first.position().add(0, 0, 0.1));
                            helper.assertTrue(
                                    first.getBoundingBox().intersects(second.getBoundingBox()),
                                    "the calves do not touch");
                        })
                .thenExecuteFor(
                        STAND_TICKS,
                        () -> {
                            countTogether(helper, together, 0, first, second);
                            countTogether(helper, together, 1, first, parent);
                            countTogether(helper, together, 2, second, parent);
                        })
                .thenSucceed();
    }

    // The egg and the young of a summoned parent.

    /** By its box alone vanilla stops drawing an egg at 38 blocks. */
    public static void aPlacedEggIsDrawnFrom48Blocks(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()).saveTo(stack);
        PlacedEggEntity egg =
                PlacedEggEntity.place(helper.getLevel(), helper.absoluteVec(at(12.5, 12.5)), stack)
                        .orElseThrow();
        helper.assertTrue(egg.shouldRenderAtSqrDistance(45 * 45), "not drawn from 45 blocks away");
        helper.assertFalse(egg.shouldRenderAtSqrDistance(49 * 49), "drawn from 49 blocks away");
        egg.discard();
        helper.succeed();
    }

    /** A summoned animal has no genome, so its genome names no species for its young. */
    public static void aSummonedParentGetsAYoungOfItsOwnType(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur parent = helper.spawn(type, new BlockPos(12, FLOOR_Y, 12));
        AgeableMob young = parent.getBreedOffspring(helper.getLevel(), parent);
        parent.discard();
        helper.assertTrue(
                young != null && young.getType() == type,
                "the young of a summoned Triceratops is " + young);
        helper.succeed();
    }

    // No hunt.

    /** Hungry carnivores at four ages; only the adult starts to hunt. */
    public static void aYoungCarnivoreGetsNoHuntingMemory(GameTestHelper helper) {
        for (double fraction : new double[] {0, 0.4, 0.7}) {
            helper.assertFalse(
                    huntsWhenHungry(helper, fraction),
                    "a Velociraptor of growth " + fraction + " hunts");
        }
        helper.assertTrue(huntsWhenHungry(helper, 1), "an adult Velociraptor does not hunt");
        helper.succeed();
    }

    private static boolean huntsWhenHungry(GameTestHelper helper, double fraction) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), fraction);
        makeHungry(animal);
        ServerLevel level = helper.getLevel();
        new SetHunting<>().tryStart(level, animal, level.getGameTime());
        boolean hunts = BrainUtil.hasMemory(animal, MemoryModuleTypeInit.HUNTING.get());
        animal.discard();
        return hunts;
    }

    /**
     * Hungry, with the hunting memory set by hand and no stroll: the only walk left is the one that
     * looks for prey. Only an adult carnivore makes it.
     *
     * <p>An animal whose diet holds no meat loses the hunting memory at the end of each of its
     * ticks, after its brain ran. Without it the Triceratops would walk to the grass of the arena
     * to eat. So the test sets the memory again after each tick, and each brain tick finds it.
     */
    public static void aHungryHerbivoreDoesNotRoamOnAHunt(GameTestHelper helper) {
        prepare(helper);
        Dinosaur herbivore = hunting(helper, EntityInit.TRICERATOPS.get(), 1, at(6.5, 12.5));
        Dinosaur young = hunting(helper, EntityInit.VELOCIRAPTOR.get(), 0.7, at(16.5, 12.5));
        Dinosaur[] adult = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteFor(
                        STAND_TICKS,
                        () -> {
                            assertDoesNotWalk(helper, herbivore);
                            assertDoesNotWalk(helper, young);
                            setHunting(herbivore);
                            setHunting(young);
                        })
                .thenExecute(() -> {
                    herbivore.discard();
                    young.discard();
                    adult[0] = hunting(helper, EntityInit.VELOCIRAPTOR.get(), 1, at(12.5, 12.5));
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(adult[0], MemoryModuleType.WALK_TARGET),
                                "an adult Velociraptor does not roam"))
                .thenSucceed();
    }

    private static Dinosaur hunting(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction, Vec3 at) {
        Dinosaur animal = awake(helper, type, fraction, at);
        stopStrolls(animal);
        makeHungry(animal);
        setHunting(animal);
        return animal;
    }

    private static void setHunting(Dinosaur animal) {
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.HUNTING.get(), true);
    }

    private static void assertDoesNotWalk(GameTestHelper helper, Dinosaur animal) {
        helper.assertFalse(
                BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET), animal + " roams");
    }

    // Hunger and food.

    /**
     * A Triceratops hatchling and an adult, saved with the same four hunger times of this morning:
     * in 600 ticks each takes four hunger steps, 4 × 67 ÷ 2 days ÷ 5 per day = 26.8 of 67. They
     * stand on stone, where no plant feeds them.
     */
    public static void aHatchlingGetsHungryAsFastAsAnAdult(GameTestHelper helper) {
        prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor();
        Dinosaur hatchling = loadWithHungerTimes(helper, 0, new BlockPos(6, FLOOR_Y, 12));
        Dinosaur adult = loadWithHungerTimes(helper, 1, new BlockPos(16, FLOOR_Y, 12));
        blocks.startSequence()
                .thenExecuteAfter(
                        LONG_STAY_TICKS,
                        () -> {
                            double lostByAdult = 67 - DinoNeedsUtils.getCurrentHunger(adult);
                            double lostByHatchling =
                                    67 - DinoNeedsUtils.getCurrentHunger(hatchling);
                            GrowthGameTests.assertNear(
                                    helper, lostByAdult, 26.8, 1.34, "the hunger of the adult");
                            GrowthGameTests.assertNear(
                                    helper,
                                    lostByHatchling,
                                    lostByAdult,
                                    0.05 * lostByAdult,
                                    "the hunger of the hatchling");
                        })
                .thenSucceed();
    }

    private static Dinosaur loadWithHungerTimes(
            GameTestHelper helper, double fraction, BlockPos pos) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur source = GrowthGameTests.spawn(helper, type, fraction);
        CompoundTag saved = GrowthGameTests.save(helper, source);
        source.discard();
        // Saved today, so its first tick starts no new day, which takes hunger too.
        saved.putInt("day_count", (int) (helper.getLevel().getOverworldClockTime() / DAY_TICKS));
        DinosaurSaveGameTests.putTimes(
                saved, "hunger_times", List.of(1_100L, 1_200L, 1_300L, 1_400L));
        DinosaurSaveGameTests.putTimes(saved, "thirst_times", List.of());
        return WalkScenes.loadDinosaur(helper, type, saved, pos);
    }

    /**
     * A hatchling and a half-grown animal of a small and of a large species, each 9 blocks from
     * water of its own and in line with it. On a straight walk the middle of the body stays
     * farthest from the water: an animal that stops too early never drinks.
     */
    public static void youngAnimalsDrinkAfterAStraightWalk(GameTestHelper helper) {
        prepare(helper);
        helper.setTime(HATCHLINGS_ARE_UP);
        PlacedBlocks pools =
                new PlacedBlocks(helper).water(5, 3).water(5, 9).water(5, 15).water(5, 21);
        List<Dinosaur> animals =
                List.of(
                        walker(helper, EntityInit.VELOCIRAPTOR.get(), 0, at(14.5, 3.5)),
                        walker(helper, EntityInit.VELOCIRAPTOR.get(), 0.5, at(14.5, 9.5)),
                        walker(helper, EntityInit.BRACHIOSAURUS.get(), 0, at(14.5, 15.5)),
                        walker(helper, EntityInit.BRACHIOSAURUS.get(), 0.5, at(14.5, 21.5)));
        drinkAll(helper, pools, animals);
    }

    /** The adult starts 9 blocks from the water and 6 blocks to the side. */
    public static void anAdultTyrannosaurusOffTheLineWalksToTheWaterAndDrinks(
            GameTestHelper helper) {
        prepare(helper);
        PlacedBlocks pool = new PlacedBlocks(helper).water(5, 9);
        Dinosaur adult = walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1, at(14.5, 15.5));
        drinkAll(helper, pool, List.of(adult));
    }

    private static void drinkAll(
            GameTestHelper helper, PlacedBlocks pools, List<Dinosaur> animals) {
        pools.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> animals.forEach(BabyGameTests::makeThirsty))
                .thenWaitUntil(() -> animals.forEach(animal -> assertDrank(helper, animal)))
                .thenSucceed();
    }

    /** It goes nowhere but to its food and its water. */
    static Dinosaur walker(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction, Vec3 at) {
        Dinosaur animal = awake(helper, type, fraction, at);
        stopStrolls(animal);
        return animal;
    }

    /**
     * The water lies two blocks below the edge of a pit. An adult cannot drink it from the edge,
     * and it does not jump into the deep water for it.
     */
    public static void aGallimimusStaysOnTheEdgeAboveDeepWater(GameTestHelper helper) {
        prepare(helper);
        PlacedBlocks pool = new PlacedBlocks(helper).deepPool(6, 12);
        Dinosaur adult = walker(helper, EntityInit.GALLIMIMUS.get(), 1, at(15.5, 12.5));
        double startX = adult.getX();
        double[] nearestX = {startX};
        float health = adult.getHealth();
        pool.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> makeThirsty(adult))
                .thenExecuteFor(
                        LONG_STAY_TICKS,
                        () -> {
                            nearestX[0] = Math.min(nearestX[0], adult.getX());
                            double y = helper.relativeVec(adult.position()).y;
                            helper.assertTrue(y >= FLOOR_Y, "it left the edge, y " + y);
                            helper.assertTrue(adult.getHealth() >= health, "it is hurt");
                        })
                .thenExecute(() ->
                        helper.assertTrue(startX - nearestX[0] > 4, "it never walked to the edge"))
                .thenSucceed();
    }

    /**
     * A closed wall stands round the water. It tries again, but not in each tick: when its first
     * order ends in "no way", it leaves that water for {@code FailedGoals.KEEP_TICKS}.
     */
    public static void aThirstyAnimalWithNoWayToItsWaterTriesOnlyNowAndThen(GameTestHelper helper) {
        prepare(helper);
        PlacedBlocks pool = new PlacedBlocks(helper).water(5, 12);
        placeRing(helper, new BlockPos(5, FLOOR_Y, 12), Blocks.STONE);
        Dinosaur animal = walker(helper, EntityInit.VELOCIRAPTOR.get(), 0, at(12.5, 12.5));
        int[] last = {animal.orderProgress().order()};
        int[] tries = new int[1];
        helper.onEachTick(() -> {
            // It sets its walk target again and again, and that is one order.
            int order = animal.orderProgress().order();
            if (order != last[0]) {
                last[0] = order;
                tries[0]++;
            }
        });
        pool.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> makeThirsty(animal))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(
                                        animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE),
                                "it found a way"))
                .thenExecuteAfter(
                        STAND_TICKS,
                        () ->
                                helper.assertTrue(
                                        tries[0] >= 1 && tries[0] <= 7,
                                        "it tried " + tries[0] + " times"))
                .thenSucceed();
    }

    /**
     * A Brachiosaurus takes a step of 2 blocks, and its young stays behind. The test makes the
     * step, so the ground is flat. The adult sets out to its young. Then it drinks: the test runs
     * the drink, and it gives the adult its way back again in the clip. The stop of the drink
     * leaves that way, and the adult goes on.
     */
    public static void theWayBackToItsYoungIsOwnedAndTheStopOfADrinkLeavesIt(
            GameTestHelper helper) {
        prepare(helper);
        BlockPos pool = new BlockPos(13, FLOOR_Y - 1, 16);
        PlacedBlocks blocks = new PlacedBlocks(helper);
        Dinosaur adult = parentAt(helper, EntityInit.BRACHIOSAURUS.get(), at(9.5, 12.5));
        Dinosaur young = calfOf(helper, adult, 0.3, at(3.5, 12.5));
        Drink<Dinosaur> drink = new Drink<>(Activity.IDLE);
        ServerLevel level = helper.getLevel();
        int[] walkTicks = new int[1];
        WalkTarget[] wayBack = new WalkTarget[1];
        Owner[] guard = new Owner[1];
        double[] away = new double[1];
        blocks.startSequence()
                .thenWaitUntil(() -> LoneAnimalGameTests.assertAdult(helper, young, adult))
                .thenExecute(() -> {
                    young.setNoAi(true);
                    young.setPos(helper.absoluteVec(at(3.5, 12.5)));
                    adult.youngGuard().tickAlone(level, adult);
                    adult.setPos(adult.position().add(1, 2, 0));
                    adult.youngGuard().tickAlone(level, adult);
                    adult.setPos(helper.absoluteVec(at(18.5, 12.5)));
                    WalkScenes.turnTo(adult, Direction.WEST.toYRot());
                    adult.setNoAi(false);
                })
                .thenWaitUntil(() -> {
                    boolean walks = follows(adult, young) && !adult.stoodInLastTick();
                    walkTicks[0] += walks ? 1 : 0;
                    helper.assertTrue(
                            walkTicks[0] >= DrinkGameTests.WALKED_TICKS,
                            "it does not go back to its young");
                })
                .thenExecute(() -> {
                    wayBack[0] = BrainUtil.getMemory(adult, MemoryModuleType.WALK_TARGET);
                    guard[0] = adult.ledger().ownerOf(Slot.WALK, wayBack[0]);
                    helper.assertTrue(
                            guard[0] != null
                                    && guard[0].kind() == Kind.OTHER
                                    && guard[0].home().equals(Activity.CORE),
                            "its way back has no owner");

                    adult.getBrain().stopAll(level, adult);
                    adult.getNavigation().stop();
                    adult.setNoAi(true);
                    blocks.water(pool.getX(), pool.getZ());
                    adult.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(pool.offset(1, 1, 0))));
                    WalkScenes.turnTo(adult, Direction.WEST.toYRot());
                    makeThirsty(adult);
                    BrainUtil.setMemory(
                            adult,
                            MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                            helper.absolutePos(pool));
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                helper.assertTrue(
                                        drink.tryStart(level, adult, level.getGameTime()),
                                        "the drink does not start"))
                .thenWaitUntil(() -> {
                    drink.tickOrStop(level, adult, level.getGameTime());
                    helper.assertTrue(adult.isDrinking(), "its clip does not play yet");
                })
                .thenExecute(() -> {
                    WalkTarget held = BrainUtil.getMemory(adult, MemoryModuleType.WALK_TARGET);
                    helper.assertTrue(
                            held != null && held != wayBack[0], "the drink holds no place");
                    adult.setWalk(guard[0], wayBack[0]);
                    drink.doStop(level, adult, level.getGameTime());
                    helper.assertFalse(adult.isDrinking(), "the drink goes on");
                    helper.assertTrue(
                            BrainUtil.getMemory(adult, MemoryModuleType.WALK_TARGET) == wayBack[0],
                            "the stop of the drink took the way back away");

                    DinoNeedsUtils.setCurrentThirst(adult, DinoNeedsUtils.getMaxThirst(adult));
                    BrainUtil.clearMemory(adult, MemoryModuleTypeInit.IS_THIRSTY.get());
                    blocks.remove();
                    away[0] = adult.distanceTo(young);
                    adult.setNoAi(false);
                })
                .thenWaitUntil(() -> {
                    double nearer = away[0] - adult.distanceTo(young);
                    helper.assertTrue(nearer >= 2, "it went only " + nearer + " blocks back");
                })
                .thenSucceed();
    }

    /** The pig stands beside it and the feeder is 4 blocks away. */
    public static void aHungryYoungCarnivoreBesideAPigDoesNotAttackItAndEatsFromAMeatFeeder(
            GameTestHelper helper) {
        prepare(helper);
        PlacedBlocks food =
                new PlacedBlocks(helper).openFeeder(new BlockPos(12, FLOOR_Y, 12), Items.BEEF);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(8, FLOOR_Y, 14));
        float health = pig.getHealth();
        Dinosaur young = awake(helper, EntityInit.VELOCIRAPTOR.get(), 0.4, at(8.5, 12.5));
        food.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> makeHungry(young))
                .thenExecuteFor(
                        LONG_STAY_TICKS,
                        () -> {
                            helper.assertFalse(
                                    BrainUtil.hasMemory(young, MemoryModuleType.ATTACK_TARGET),
                                    "the young animal has an attack target");
                            helper.assertTrue(pig.getHealth() >= health, "the pig is hurt");
                        })
                .thenExecute(() -> assertFed(helper, young))
                .thenSucceed();
    }

    /** The carcass of a Triceratops lies 5 blocks away; no other food is near. */
    public static void aHungryYoungCarnivoreEatsFromACarcass(GameTestHelper helper) {
        prepare(helper);
        placeCarcass(helper, at(13.5, 12.5));
        Dinosaur young = awake(helper, EntityInit.VELOCIRAPTOR.get(), 0.4, at(8.5, 12.5));
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> makeHungry(young))
                .thenWaitUntil(() -> assertFed(helper, young))
                .thenSucceed();
    }

    /** At any age the ten hunger steps of 2 days empty a full bar. */
    public static void aYoungAnimalStarvesAtTheSameDayAsAnAdult(GameTestHelper helper) {
        for (double fraction : new double[] {0, 1}) {
            String who = "an animal of the growth fraction " + fraction;
            Dinosaur animal =
                    GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), fraction);
            for (int step = 1; step <= 10; step++) {
                helper.assertFalse(
                        DinoNeedsUtils.starving(animal), who + " starves before step " + step);
                DinoNeedsUtils.tickHunger(animal);
            }
            helper.assertTrue(
                    DinoNeedsUtils.starving(animal),
                    who + " has the hunger " + DinoNeedsUtils.getCurrentHunger(animal));
            helper.assertTrue(animal.isAlive(), who + " died of a hunger step");
            animal.discard();
        }
        helper.succeed();
    }

    // The set-up.

    /** An empty arena in the morning; only on the GameTest server. */
    static void prepare(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING);
    }

    /** A place on the floor of the arena, relative to it. */
    static Vec3 at(double x, double z) {
        return new Vec3(x, FLOOR_Y, z);
    }

    /** An animal with no AI: it stands where the test puts it. */
    static Dinosaur still(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction, Vec3 at) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, BlockPos.containing(at), fraction);
        animal.setPos(helper.absoluteVec(at));
        return animal;
    }

    static Dinosaur awake(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction, Vec3 at) {
        Dinosaur animal = still(helper, type, fraction, at);
        animal.setNoAi(false);
        return animal;
    }

    static Dinosaur parentAt(GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 at) {
        Dinosaur parent = still(helper, type, 1, at);
        parent.setDinoFamilyUuid(UUID.randomUUID());
        return parent;
    }

    /** A young animal of the parent's family and species that only follows. */
    static Dinosaur calfOf(GameTestHelper helper, Dinosaur parent, double fraction, Vec3 at) {
        Dinosaur calf =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, typeOf(parent)),
                        BlockPos.containing(at),
                        DefaultBase.cleanGenome(parent.getType()),
                        fraction);
        calf.setPos(helper.absoluteVec(at));
        makeCalf(calf, parent);
        return calf;
    }

    @SuppressWarnings("unchecked") // The type of a Dinosaur makes Dinosaurs.
    private static EntityType<? extends Dinosaur> typeOf(Dinosaur animal) {
        return (EntityType<? extends Dinosaur>) animal.getType();
    }

    private static void makeCalf(Dinosaur calf, Dinosaur parent) {
        calf.setDinoFamilyUuid(parent.getFamilyId());
        calf.setNoAi(false);
        stopStrolls(calf);
    }

    static void stopStrolls(Dinosaur animal) {
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.BRAIN_OVERRIDE.get(), true);
    }

    static void makeHungry(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, HUNGRY_SHARE * DinoNeedsUtils.getMaxHunger(animal));
        DinoNeedsUtils.updateHungryFlag(animal);
    }

    static void makeThirsty(Dinosaur animal) {
        DinoNeedsUtils.setCurrentThirst(
                animal, THIRSTY_SHARE * DinoNeedsUtils.getMaxThirst(animal));
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    static void assertDrank(GameTestHelper helper, Dinosaur animal) {
        float thirst = DinoNeedsUtils.getCurrentThirst(animal);
        helper.assertTrue(
                thirst > WATERED_SHARE * DinoNeedsUtils.getMaxThirst(animal),
                animal + " has thirst " + thirst);
    }

    private static void placeCarcass(GameTestHelper helper, Vec3 at) {
        Dinosaur dead = still(helper, EntityInit.TRICERATOPS.get(), 1, at);
        CarcassEntity.spawnFrom(dead);
        dead.discard();
    }

    static void stepEast(Dinosaur animal) {
        stepEast(animal, STEP_BLOCKS);
    }

    private static void stepEast(Dinosaur animal, double blocks) {
        animal.setPos(animal.position().add(blocks, 0, 0));
    }

    // Checks.

    static boolean follows(Dinosaur baby, Dinosaur parent) {
        WalkTarget target = BrainUtil.getMemory(baby, MemoryModuleType.WALK_TARGET);
        return target != null
                && target.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == parent;
    }

    static void assertFollows(GameTestHelper helper, Dinosaur baby, Dinosaur parent) {
        helper.assertTrue(follows(baby, parent), "the baby does not walk to its parent");
    }

    static void assertDoesNotFollow(GameTestHelper helper, Dinosaur baby, Dinosaur parent) {
        helper.assertFalse(follows(baby, parent), "the baby walks to its parent");
    }

    static void assertWalked(GameTestHelper helper, Dinosaur animal, double startX, double least) {
        double walked = animal.getX() - startX;
        helper.assertTrue(walked >= least, animal + " walked only " + walked + " blocks");
    }

    /**
     * The walk ends by a count of block steps along the axes, not by the straight distance. A calf
     * 4 blocks behind and 1 to the side has made its 5 steps, but it is only 4.57 blocks away. So
     * the lower limit is {@link #LEAST_STOP_BLOCKS}; {@link #assertApart} proves that the bodies do
     * not touch. A calf less than one block outside the stop distance does not start again.
     */
    private static void assertStopsAt(
            GameTestHelper helper, Dinosaur calf, Dinosaur parent, int stopBlocks) {
        assertDistance(helper, calf, parent, LEAST_STOP_BLOCKS, stopBlocks + 1);
    }

    static void assertDistance(
            GameTestHelper helper, Dinosaur calf, Dinosaur parent, double least, double most) {
        double distance = calf.distanceTo(parent);
        helper.assertTrue(
                distance >= least && distance <= most,
                calf
                        + " is "
                        + distance
                        + " blocks from its parent, walks to it: "
                        + follows(calf, parent)
                        + ", its order says "
                        + calf.orderProgress().answer()
                        + " with tries left: "
                        + calf.orderProgress().triesLeft());
    }

    private static void assertApart(GameTestHelper helper, Dinosaur calf, Dinosaur parent) {
        helper.assertFalse(
                calf.bodyBoxInWorld().intersects(parent.bodyBoxInWorld()),
                calf + " stands in its parent " + parent);
    }

    /** Counts the ticks in a row in which two boxes overlap; more than 20 fail the test. */
    private static void countTogether(
            GameTestHelper helper, int[] ticks, int pair, Dinosaur one, Dinosaur other) {
        boolean overlaps = one.getBoundingBox().intersects(other.getBoundingBox());
        ticks[pair] = overlaps ? ticks[pair] + 1 : 0;
        helper.assertTrue(
                ticks[pair] <= 20, one + " and " + other + " overlap for more than 20 ticks");
    }

    static void assertFed(GameTestHelper helper, Dinosaur animal) {
        float hunger = DinoNeedsUtils.getCurrentHunger(animal);
        helper.assertTrue(
                hunger > FED_SHARE * DinoNeedsUtils.getMaxHunger(animal), "hunger " + hunger);
    }
}
