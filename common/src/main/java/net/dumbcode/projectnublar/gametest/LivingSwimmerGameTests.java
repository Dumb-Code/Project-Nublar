package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.HerbivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdNeeds;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of a swim and the rest after it, with animals that do what they want (F2.1, D755). The
 * rules one by one are in {@link SwimEffortGameTests}, whose animals mostly do what the test says.
 * Run a test with {@code /test run projectnublar:<name>}, where the name is the method name in
 * lower case.
 */
public final class LivingSwimmerGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int MIDDLE = LandPathGameTests.MIDDLE_ROW;
    private static final int DEEP = 4;

    /** The last column of the pond that a hungry animal must cross. It begins at 9. */
    private static final int POND_LAST = 15;

    private static final double SPRINT = 1.5;
    private static final double RESTED_SHARE = 0.67;

    /** Less than a third of the bar, and more than the fifth at which any follower rests. */
    private static final double TIRED_SHARE = 0.3;

    /**
     * The next check for a watch comes 200 ticks and a quarter of 201 after one with a low roll.
     */
    private static final int WATCH_CHECK_TICKS = 251;

    /** A current takes a swimmer this far in one tick, in blocks. */
    private static final double DRIFT_BLOCKS = 0.05;

    /** An animal that needs not stand still eats or drinks well before this. */
    private static final int DRIFT_TICKS = 12;

    /** After the first bite of a meal with no clip, and before the second one. */
    private static final int AFTER_A_BITE_TICKS = 60;

    /** Under the chance of a watch, 0.3, and not 0, with which vanilla would roll for ever. */
    private static final RandomSource LOW_ROLLS =
            new LegacyRandomSource(0) {
                @Override
                public double nextDouble() {
                    return 0.25;
                }
            };

    private LivingSwimmerGameTests() {
        throw new AssertionError("No LivingSwimmerGameTests instances");
    }

    // The chase.

    public static void aVelociraptorInAChaseSwimsOneAndAHalfTimesAsFastAsACalmOne(
            GameTestHelper helper) {
        chasesAtSprintPace(helper, EntityInit.VELOCIRAPTOR.get());
    }

    public static void aTyrannosaurusInAChaseSwimsOneAndAHalfTimesAsFastAsACalmOne(
            GameTestHelper helper) {
        chasesAtSprintPace(helper, EntityInit.TYRANNOSAURUS_REX.get());
    }

    public static void aDilophosaurusInAChaseSwimsOneAndAHalfTimesAsFastAsACalmOne(
            GameTestHelper helper) {
        chasesAtSprintPace(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /**
     * The hunter finds its prey by itself, on an island. Its run speed on land must not count in
     * the water, neither in the sprint nor when it is too tired for one.
     *
     * <p>A hunter with no full path to its prey drops it after 200 ticks, stops for a moment and
     * takes it again. Both measurements are over before that.
     */
    private static void chasesAtSprintPace(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 5, 60, 1, 22, DEEP);
        Dinosaur hunter = lake.dinosaur(type, 1, 8, 6);
        Dinosaur calm = lake.swimmer(type, 1, 8, 18);
        TestSwimmer.makeHungry(hunter);
        lake.removeOtherFood(hunter);
        BlockPos island = new BlockPos(40, FLOOR_Y, 6);
        lake.placeIsland(island);
        Pig prey = lake.prey(island.getX(), island.getZ());
        double[] start = new double[2];
        Runnable note =
                () -> {
                    start[0] = hunter.getX();
                    start[1] = calm.getX();
                };
        helper.startSequence()
                .thenWaitUntil(() -> {
                    lake.assertFactor(hunter, SPRINT);
                    lake.assertMode(calm, Mode.SWIM);
                })
                .thenExecuteFor(40, () -> lake.keepSwimmingEast(calm))
                .thenExecute(note)
                .thenExecuteFor(
                        60,
                        () -> {
                            lake.keepSwimmingEast(calm);
                            lake.assertFactor(hunter, SPRINT);
                        })
                .thenExecute(() -> {
                    assertPace(helper, hunter.getX() - start[0], calm.getX() - start[1], SPRINT);
                    lake.setStamina(hunter, TIRED_SHARE);
                })
                .thenExecuteFor(25, () -> lake.keepSwimmingEast(calm))
                .thenExecute(note)
                .thenExecuteFor(
                        50,
                        () -> {
                            lake.keepSwimmingEast(calm);
                            lake.assertFactor(hunter, 1);
                        })
                .thenExecute(() -> {
                    assertPace(helper, hunter.getX() - start[0], calm.getX() - start[1], 1);
                    lake.end(hunter, calm, prey);
                })
                .thenSucceed();
    }

    private static void assertPace(
            GameTestHelper helper, double way, double calmWay, double expected) {
        GrowthGameTests.assertNear(
                helper, way / calmWay, expected, 0.05 * expected, "the pace of the hunter");
    }

    /**
     * It is in the water with half its food and no prey. While it has some stamina the hunt goes
     * on, and with none it can hunt no more.
     */
    public static void aHungryHunterWithNoPreyGoesToTheBankWhenItsStaminaIsEmpty(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 8, 14, 8, 14, DEEP);
        TestSwimmer hunter = lake.add(TestSwimmer.withNeeds(helper), 1, MIDDLE, MIDDLE);
        TestSwimmer.makeHungry(hunter);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    lake.assertMode(hunter, Mode.SWIM);
                    assertHunts(helper, hunter);
                })
                .thenExecute(() -> lake.setStamina(hunter, TIRED_SHARE))
                .thenExecuteFor(
                        100,
                        () -> {
                            assertHunts(helper, hunter);
                            helper.assertValueEqual(
                                    hunter.searches.size(), 0, "the searches of a hunter");
                        })
                .thenExecute(() -> lake.setStamina(hunter, 0))
                .thenWaitUntil(() -> helper.assertTrue(hunter.seeksBank(), "it does not look"))
                .thenExecute(() -> assertHunts(helper, hunter))
                .thenWaitUntil(() -> lake.assertOnBank(hunter))
                .thenExecute(() -> {
                    helper.assertTrue(hunter.isWaterTired(), "it is not tired");
                    lake.end(hunter);
                })
                .thenSucceed();
    }

    private static void assertHunts(GameTestHelper helper, Dinosaur hunter) {
        helper.assertTrue(
                BrainUtil.hasMemory(hunter, MemoryModuleTypeInit.HUNTING.get()), "it hunts not");
    }

    // Food and water on a swim.

    /** The wheat floats beside it, and one piece takes 60 ticks. */
    public static void aSwimmerThatGetsTiredInItsMealKeepsItAndGoesToTheBank(
            GameTestHelper helper) {
        leavesForTheBank(
                helper,
                swimmer -> {
                    ItemEntity food =
                            placeFood(helper, new Vec3(MIDDLE + 2, FLOOR_Y - 0.3, MIDDLE + 0.5));
                    float full = DinoNeedsUtils.getMaxHunger(swimmer);
                    DinoNeedsUtils.setCurrentHunger(swimmer, 0.3F * full);
                    DinoNeedsUtils.updateHungryFlag(swimmer);
                    BrainUtil.setMemory(
                            swimmer, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
                },
                Dinosaur::isEating,
                DinoNeedsUtils::getCurrentHunger);
    }

    /** It drinks where it swims. Two rounds of its drink would fill the bar. */
    public static void aSwimmerThatGetsTiredInItsDrinkKeepsItAndGoesToTheBank(
            GameTestHelper helper) {
        leavesForTheBank(
                helper,
                swimmer -> {
                    TestSwimmer.makeThirsty(swimmer, swimmer.blockPosition());
                    float full = DinoNeedsUtils.getMaxThirst(swimmer);
                    DinoNeedsUtils.setCurrentThirst(swimmer, 0.05F * full);
                },
                Dinosaur::isDrinking,
                DinoNeedsUtils::getCurrentThirst);
    }

    /**
     * A current takes the animal along until its meal or its drink begins.
     *
     * @param makeNeedy makes it want what is beside it
     * @param isAtIt whether it eats, or drinks
     * @param bar what it has in that need
     */
    private static void leavesForTheBank(
            GameTestHelper helper,
            Consumer<Dinosaur> makeNeedy,
            Predicate<Dinosaur> isAtIt,
            ToDoubleFunction<Dinosaur> bar) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 9, POND_LAST, 1, 22, DEEP);
        Dinosaur swimmer = lake.dinosaur(EntityInit.GALLIMIMUS.get(), 1, MIDDLE, MIDDLE);
        lake.removeOtherFood(swimmer);
        double[] before = new double[1];
        Runnable assertKeepsIt =
                () -> helper.assertTrue(bar.applyAsDouble(swimmer) > before[0], "it got nothing");
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(swimmer, Mode.SWIM))
                .thenExecute(() -> {
                    makeNeedy.accept(swimmer);
                    before[0] = bar.applyAsDouble(swimmer);
                    helper.onEachTick(() ->
                            helper.assertFalse(
                                    swimmer.seeksBank() && isAtIt.test(swimmer),
                                    "it eats or drinks on its way to the bank"));
                })
                .thenExecuteFor(
                        DRIFT_TICKS,
                        () -> swimmer.setPos(swimmer.position().add(DRIFT_BLOCKS, 0, 0)))
                .thenExecute(
                        () -> helper.assertTrue(isAtIt.test(swimmer), "the current holds it off"))
                .thenExecuteAfter(
                        AFTER_A_BITE_TICKS,
                        () -> {
                            helper.assertTrue(isAtIt.test(swimmer), "it ended too early");
                            lake.setStamina(swimmer, TIRED_SHARE);
                        })
                .thenWaitUntil(() -> helper.assertTrue(swimmer.seeksBank(), "it does not look"))
                .thenExecute(assertKeepsIt)
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    assertKeepsIt.run();
                    lake.removeOtherFood(swimmer);
                    lake.end(swimmer);
                })
                .thenSucceed();
    }

    // The rest after a swim.

    /** An animal with no food at all gets up as soon as it can, but not before it may swim. */
    public static void aStarvingAnimalThatIsTiredFromASwimRestsAndThenGoesToItsFood(
            GameTestHelper helper) {
        restsAndCrosses(helper, 0, TIRED_SHARE);
    }

    /** Its rest had an early end, so it has more stamina than an animal that lies down at once. */
    public static void aHungryAnimalWithHalfItsStaminaRestsOnUntilItMaySwim(GameTestHelper helper) {
        restsAndCrosses(helper, 0.3F, 0.5);
    }

    /** The food lies behind a pond that goes from wall to wall. No grass grows before it. */
    private static void restsAndCrosses(GameTestHelper helper, float hunger, double stamina) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 9, POND_LAST, 1, 22, DEEP);
        lake.fill(
                new BlockPos(0, FLOOR_Y - 1, 0), new BlockPos(7, FLOOR_Y - 1, 23), Blocks.STONE);
        Dinosaur animal = onLand(helper, new BlockPos(4, FLOOR_Y, MIDDLE));
        ItemEntity food = placeFood(helper, new Vec3(19.5, FLOOR_Y + 0.1, MIDDLE + 0.5));
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            float full = DinoNeedsUtils.getMaxHunger(animal);
                            DinoNeedsUtils.setCurrentHunger(animal, hunger * full);
                            lake.setStamina(animal, stamina);
                            animal.setWaterTired(true);
                            helper.onEachTick(() ->
                                    helper.assertFalse(
                                            animal.isWaterTired()
                                                    && animal.waterMode() == Mode.SWIM,
                                            "a tired animal swims"));
                        })
                .thenWaitUntil(() -> helper.assertFalse(animal.isWaterTired(), "it is still tired"))
                .thenExecute(() -> {
                    double share =
                            DinoNeedsUtils.getCurrentStamina(animal)
                                    / DinoNeedsUtils.getMaxStamina(animal);
                    helper.assertTrue(share >= RESTED_SHARE, "it is rested at " + share);
                })
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, animal).x;
                    helper.assertTrue(x > POND_LAST + 1, "it is only at x " + x);
                })
                .thenExecute(() -> lake.end(animal, food))
                .thenSucceed();
    }

    /**
     * Its herd is on a journey. The follower with the same stamina that did not swim goes on, as
     * before: it rests only when it has less than a fifth.
     */
    public static void aFollowerThatIsTiredFromASwimRestsWhileItsHerdTravels(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> herd = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            herd.add(onLand(helper, new BlockPos(10 - 3 * i, FLOOR_Y, 8 + 4 * i)));
        }
        List<Dinosaur> followers = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            ServerLevel level = helper.getLevel();
                            for (Dinosaur animal : herd) {
                                new JoinGroup<Dinosaur>()
                                        .tryStart(level, animal, level.getGameTime());
                            }
                            for (Dinosaur animal : herd) {
                                if (GroupManager.isLeader(animal)) {
                                    Vec3 goal = new Vec3(56.5, FLOOR_Y, MIDDLE + 0.5);
                                    JourneyScenes.openGround(animal);
                                    helper.assertTrue(
                                            LeaderJourney.beginRoam(
                                                    animal, helper.absoluteVec(goal)),
                                            "the herd does not travel");
                                } else {
                                    followers.add(animal);
                                    makeTired(animal);
                                }
                            }
                            helper.assertValueEqual(followers.size(), 2, "the followers");
                            followers.getFirst().setWaterTired(true);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(followers.getFirst().isResting(), "it does not rest"))
                .thenExecute(() -> {
                    // When the journey is over, a tired follower rests in any case.
                    helper.assertValueEqual(
                            GroupManager.groupOf(followers.getFirst()).state(),
                            HerdState.TRAVEL,
                            "what the herd does");
                    helper.assertFalse(
                            HerdNeeds.isDown(followers.getLast()),
                            "the one that did not swim rests");
                    herd.forEach(Entity::discard);
                })
                .thenSucceed();
    }

    private static void makeTired(Dinosaur animal) {
        float full = DinoNeedsUtils.getMaxStamina(animal);
        DinoNeedsUtils.setCurrentStamina(animal, (float) (TIRED_SHARE * full));
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
    }

    // What a leader does not do in the water.

    /**
     * The watch of a herd leader is a stand on land: it starts at a check there, and in no water.
     */
    public static void aHerdLeaderKeepsWatchOnLandAndNotWhileItFloats(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake = SwimLake.pit(helper, 9, POND_LAST, 1, 22, DEEP);
        List<Dinosaur> herd = List.of(watcher(helper, 8), watcher(helper, 14));
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            ServerLevel level = helper.getLevel();
                            for (Dinosaur animal : herd) {
                                new JoinGroup<Dinosaur>()
                                        .tryStart(level, animal, level.getGameTime());
                            }
                        })
                .thenExecuteFor(
                        2 * WATCH_CHECK_TICKS,
                        () -> {
                            Dinosaur leader = leaderOf(helper, herd);
                            lake.assertMode(leader, Mode.SWIM);
                            helper.assertFalse(playsOneShot(leader), "a floating leader watches");
                        })
                .thenExecute(() ->
                        leaderOf(helper, herd)
                                .setPos(helper.absoluteVec(new Vec3(4.5, FLOOR_Y, MIDDLE + 0.5))))
                .thenWaitUntil(() ->
                        helper.assertTrue(playsOneShot(leaderOf(helper, herd)), "no watch on land"))
                .thenExecute(() -> lake.end(herd.toArray(Entity[]::new)))
                .thenSucceed();
    }

    /** An adult in the water, with no behaviours, that takes each chance to watch. */
    private static Dinosaur watcher(GameTestHelper helper, int z) {
        Dinosaur animal = new Watcher(helper.getLevel());
        GrowthGameTests.place(
                helper,
                animal,
                new BlockPos(MIDDLE, FLOOR_Y - 2, z),
                DefaultBase.cleanGenome(EntityInit.GALLIMIMUS.get()),
                1);
        animal.removeFreeWill();
        animal.setNoAi(false);
        return animal;
    }

    private static Dinosaur leaderOf(GameTestHelper helper, List<Dinosaur> herd) {
        for (Dinosaur animal : herd) {
            if (GroupManager.isLeader(animal)) {
                return animal;
            }
        }
        throw helper.assertionException("the herd has no leader");
    }

    /** The synced byte: with no journey and no threat near, only the watch sets it. */
    private static boolean playsOneShot(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.ONE_SHOT) != 0;
    }

    // What the animals need.

    private static Dinosaur onLand(GameTestHelper helper, BlockPos place) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), place, 1);
        animal.setNoAi(false);
        return animal;
    }

    private static ItemEntity placeFood(GameTestHelper helper, Vec3 place) {
        Vec3 at = helper.absoluteVec(place);
        ItemEntity food =
                new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.WHEAT, 16));
        food.setDeltaMovement(Vec3.ZERO);
        food.setUnlimitedLifetime();
        helper.getLevel().addFreshEntity(food);
        return food;
    }

    /** A Gallimimus, the one species with a watch clip, whose rolls are all low. */
    private static final class Watcher extends HerbivoreDinosaur {
        private static final EntityDimensions BOX = EntityDimensions.scalable(1.2F, 2.6F);

        Watcher(Level level) {
            super(EntityInit.GALLIMIMUS.get(), level, 0);
        }

        @Override
        public RandomSource getRandom() {
            return LOW_ROLLS;
        }

        @Override
        public float adultScaleOffset() {
            return 1;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return BOX;
        }

        @Override
        public EntityDimensions modelBounds() {
            return BOX;
        }
    }
}
