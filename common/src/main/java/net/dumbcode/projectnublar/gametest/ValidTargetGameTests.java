package net.dumbcode.projectnublar.gametest;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the one test for an attack target ({@link Dinosaur#isValidTarget}): at the start of
 * a hunt, while it runs and in a fight. Run a test with {@code /test run projectnublar:<name>},
 * where the name is the method name in lower case.
 *
 * <p>In a test with a living brain the hunter cannot move, and the target is set to its distance in
 * each tick, along the lane of the track arena. Only the test on Peaceful lets the hunter run.
 */
public final class ValidTargetGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The west end of the lane, which goes to the east. */
    private static final BlockPos LANE_START =
            new BlockPos(4, FLOOR_Y, LandPathGameTests.MIDDLE_ROW);

    /** The follow range of an animal with no spawn bonus, in blocks. */
    private static final double RANGE = 35;

    private static final double INSIDE = 34;
    private static final double OUTSIDE = 36;

    /** The distance of a target that is lost for another reason than the range. */
    private static final double NEAR = 10;

    /** The distance of a player that a hungry hunter sees at once. */
    private static final double BESIDE = 6;

    private static final int KEEP_TICKS = 40;
    private static final int SHORT_KEEP_TICKS = 20;

    /** The time in which a lost target is gone from the brain. */
    private static final int DROP_TICKS = 2;

    /** Three scans of the 20-tick entity sensor. */
    private static final int WATCH_TICKS = 60;

    /** One scan of the entity sensor and the tick after it. */
    private static final int SCAN_TICKS = 21;

    private static final float HUNGRY_SHARE = 0.5F;

    /** The first tick in which the runner is outside the range: 30 + 18 x 0.28 = 35.04. */
    private static final int FIRST_TICK_OUTSIDE = 18;

    private static final int EDGE_HEIGHT = 6;
    private static final BlockPos EDGE_LOW = new BlockPos(5, FLOOR_Y, 8);
    private static final BlockPos EDGE_HIGH = new BlockPos(10, FLOOR_Y + EDGE_HEIGHT - 1, 15);
    private static final BlockPos ON_EDGE =
            new BlockPos(7, FLOOR_Y + EDGE_HEIGHT, LandPathGameTests.MIDDLE_ROW);

    /** 4 blocks from the foot of the edge. */
    private static final BlockPos BELOW_EDGE =
            new BlockPos(15, FLOOR_Y, LandPathGameTests.MIDDLE_ROW);

    private static final int EDGE_TICKS = 200;

    /** The health of 35 without the 3 points of a fall of 6 blocks. */
    private static final double HEALTH_AFTER_DROP = 32;

    /** How far beyond the bite the player starts to run. */
    private static final double LEAD_BLOCKS = 6;

    private static final int RUN_TICKS = 120;
    private static final float PLAYER_HEALTH = 20F;
    private static final double TOLERANCE = 1.0E-3;

    private ValidTargetGameTests() {
        throw new AssertionError("No ValidTargetGameTests instances");
    }

    // Direct calls of the test.

    /** The range is a distance on all three axes, and it is the attribute of the animal. */
    public static void aTargetCountsBelow35BlocksFromFeetToFeet(GameTestHelper helper) {
        Dinosaur hunter = spawnStill(helper);
        Cow cow = createCow(helper.getLevel());
        assertCounts(helper, hunter, cow, new Vec3(INSIDE, 0, 0), true);
        assertCounts(helper, hunter, cow, new Vec3(34.99, 0, 0), true);
        assertCounts(helper, hunter, cow, new Vec3(RANGE, 0, 0), false);
        assertCounts(helper, hunter, cow, new Vec3(OUTSIDE, 0, 0), false);
        assertCounts(helper, hunter, cow, new Vec3(24, 0, 24), true);
        assertCounts(helper, hunter, cow, new Vec3(25, 0, 25), false);
        assertCounts(helper, hunter, cow, new Vec3(0, OUTSIDE, 0), false);
        hunter.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(20);
        assertCounts(helper, hunter, cow, new Vec3(19, 0, 0), true);
        assertCounts(helper, hunter, cow, new Vec3(21, 0, 0), false);
        helper.succeed();
    }

    /** The cow is alive and near in its own world: only the test for the world refuses it. */
    public static void aTargetInAnotherWorldDoesNotCount(GameTestHelper helper) {
        Dinosaur hunter = spawnStill(helper);
        Vec3 way = new Vec3(BESIDE, 0, 0);
        assertCounts(helper, hunter, createCow(helper.getLevel()), way, true);
        Cow cow = createCow(nether(helper));
        assertCounts(helper, hunter, cow, way, false);
        helper.assertTrue(cow.isAlive(), "the cow is not alive");
        helper.succeed();
    }

    public static void aDeadARemovedAndACreativeTargetDoNotCount(GameTestHelper helper) {
        Dinosaur hunter = spawnStill(helper);
        Vec3 way = new Vec3(BESIDE, 0, 0);
        Cow dead = createCow(helper.getLevel());
        assertCounts(helper, hunter, dead, way, true);
        dead.setHealth(0);
        assertCounts(helper, hunter, dead, way, false);
        Cow removed = createCow(helper.getLevel());
        assertCounts(helper, hunter, removed, way, true);
        removed.discard();
        assertCounts(helper, hunter, removed, way, false);

        TestPlayer player = new TestPlayer(helper.getLevel());
        for (GameType mode : GameType.values()) {
            player.mode = mode;
            boolean counts = mode == GameType.SURVIVAL || mode == GameType.ADVENTURE;
            assertCounts(helper, hunter, player, way, counts);
        }
        helper.succeed();
    }

    // While a hunt or a fight runs.

    public static void aVelociraptorKeepsATarget1BlockInsideItsRangeAndDropsIt1BlockOutside(
            GameTestHelper helper) {
        Scene scene = Scene.withRaptor(helper);
        Cow cow = spawnCow(helper);
        scene.start()
                .thenExecute(() -> scene.hunt(cow, INSIDE))
                .thenExecuteFor(KEEP_TICKS, () -> scene.assertTarget(cow))
                .thenExecute(() -> {
                    helper.assertTrue(scene.follows(cow), "it does not follow");
                    scene.place(cow, OUTSIDE);
                })
                .thenExecuteAfter(DROP_TICKS, () -> scene.assertTarget(null))
                .thenExecuteAfter(1, () -> scene.assertHuntEnded(cow))
                .thenSucceed();
    }

    public static void aVelociraptorDropsATargetThatDies(GameTestHelper helper) {
        Scene scene = Scene.withRaptor(helper);
        Cow cow = spawnCow(helper);
        GameTestSequence sequence = scene.start();
        scene.dropsWhen(sequence, cow, () -> cow.setHealth(0));
        sequence.thenSucceed();
    }

    /** The player is the same object in the other world. A cow would be a new one there. */
    public static void aVelociraptorDropsATargetThatLeavesTheWorld(GameTestHelper helper) {
        Scene scene = Scene.withRaptor(helper);
        Cow cow = spawnCow(helper);
        TestPlayer player = new TestPlayer(helper.getLevel());
        GameTestSequence sequence = scene.start();
        scene.dropsWhen(sequence, cow, cow::discard);
        scene.dropsWhen(sequence, player, () -> player.goTo(nether(helper)));
        sequence.thenSucceed();
    }

    public static void aVelociraptorDropsAPlayerWhoGoesToCreative(GameTestHelper helper) {
        Scene scene = Scene.withRaptor(helper);
        TestPlayer player = new TestPlayer(helper.getLevel());
        GameTestSequence sequence = scene.start();
        for (GameType mode : List.of(GameType.CREATIVE, GameType.SPECTATOR)) {
            sequence.thenExecute(() -> player.mode = GameType.SURVIVAL);
            scene.dropsWhen(sequence, player, () -> player.mode = mode);
        }
        sequence.thenSucceed();
    }

    public static void preyThatRunsOutOfTheRangeIsLetGo(GameTestHelper helper) {
        Scene scene = Scene.withRaptor(helper);
        Cow cow = spawnCow(helper);
        int[] tick = new int[1];
        scene.start()
                .thenExecute(() -> scene.hunt(cow, 30))
                .thenExecuteFor(
                        FIRST_TICK_OUTSIDE + DROP_TICKS,
                        () -> {
                            // The brain has judged the distance of the tick before.
                            if (tick[0] < FIRST_TICK_OUTSIDE) {
                                scene.assertTarget(cow);
                            }
                            tick[0]++;
                            scene.place(cow, 30 + tick[0] * LandPathGameTests.PREY_STEP);
                        })
                .thenExecute(() -> scene.assertTarget(null))
                .thenSucceed();
    }

    public static void theRangeHoldsForAFightToo(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Dinosaur fighter =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), LANE_START, 1);
        Dinosaur rival =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), LANE_START, 1);
        Scene scene = new Scene(helper, fighter);
        scene.place(rival, INSIDE);
        scene.start()
                .thenExecute(() -> BrainUtil.setTargetOfEntity(fighter, rival))
                .thenExecuteFor(
                        KEEP_TICKS,
                        () -> {
                            scene.assertTarget(rival);
                            helper.assertTrue(fighter.huntTarget() == null, "it is a hunt");
                        })
                .thenExecute(() -> scene.place(rival, OUTSIDE))
                .thenExecuteAfter(DROP_TICKS, () -> scene.assertTarget(null))
                .thenSucceed();
    }

    // At the start of a hunt.

    public static void aHungryVelociraptorLeavesACreativePlayerAlone(GameTestHelper helper) {
        Scene scene = Scene.withRaptor(helper);
        TestPlayer player = TestPlayer.join(helper, GameType.CREATIVE);
        scene.place(player, BESIDE);
        scene.start()
                .thenExecute(scene::makeHungry)
                .thenExecuteFor(WATCH_TICKS, player.guard(() -> scene.assertTarget(null)))
                .thenExecute(() -> player.mode = GameType.SURVIVAL)
                .thenExecuteAfter(SCAN_TICKS, player.guard(() -> scene.assertTarget(player)))
                .thenExecute(player::discard)
                .thenSucceed();
    }

    public static void aHuntStartsAt34BlocksAndNotAt36(GameTestHelper helper) {
        Scene scene = Scene.withRaptor(helper);
        Cow cow = spawnCow(helper);
        scene.place(cow, OUTSIDE);
        scene.start()
                .thenExecute(scene::makeHungry)
                .thenExecuteFor(WATCH_TICKS, () -> scene.assertTarget(null))
                .thenExecute(() -> scene.place(cow, INSIDE))
                .thenExecuteAfter(SCAN_TICKS, () -> scene.assertTarget(cow))
                .thenExecuteFor(KEEP_TICKS, () -> scene.assertTarget(cow))
                .thenExecute(() -> scene.place(cow, OUTSIDE))
                .thenExecuteAfter(DROP_TICKS, () -> scene.assertTarget(null))
                .thenExecute(() -> scene.place(cow, INSIDE))
                .thenExecuteAfter(SCAN_TICKS, () -> scene.assertTarget(cow))
                .thenSucceed();
    }

    public static void aSpeciesRuleThatAllowsEverythingKeepsNoLostTarget(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Dinosaur hunter = new WillingRaptor(helper.getLevel());
        GrowthGameTests.place(
                helper, hunter, LANE_START, DefaultBase.cleanGenome(hunter.getType()), 1);
        Scene scene = new Scene(helper, hunter);
        TestPlayer player = TestPlayer.join(helper, GameType.CREATIVE);
        scene.place(player, BESIDE);
        scene.start()
                .thenExecute(scene::makeHungry)
                .thenExecuteFor(WATCH_TICKS, player.guard(() -> scene.assertTarget(null)))
                .thenExecute(() -> {
                    player.discard();
                    scene.hunt(spawnCow(helper), INSIDE);
                })
                .thenExecuteFor(SHORT_KEEP_TICKS, () -> scene.assertTarget(scene.target))
                .thenExecute(() -> scene.place(scene.target, OUTSIDE))
                .thenExecuteAfter(DROP_TICKS, () -> scene.assertTarget(null))
                .thenSucceed();
    }

    // Peaceful.

    /**
     * On Peaceful the hunter goes down a 6-block edge to a player and catches one who runs, with
     * the limits of the tests on Normal. Its bites do no damage there: that is vanilla's rule.
     */
    public static void onPeacefulAHunterGoesAfterAPlayerAsOnNormal(GameTestHelper helper) {
        helper.assertTrue(
                helper.getLevel().getDifficulty() == Difficulty.PEACEFUL, "it is not Peaceful");
        LandPathGameTests.setMorning(helper);
        fillEdge(helper, Blocks.STONE);
        TestPlayer player = TestPlayer.join(helper, GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(BELOW_EDGE)));
        PlayerHunt drop = new PlayerHunt(helper, player);
        PlayerHunt run = new PlayerHunt(helper, player);
        helper.startSequence()
                .thenExecute(player.guard(() -> drop.start(ON_EDGE)))
                .thenWaitUntil(drop::assertDown)
                .thenExecute(() -> {
                    drop.hunter.discard();
                    fillEdge(helper, Blocks.AIR);
                    player.bites = 0;
                    run.startRun();
                })
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(run::assertBitten)
                .thenExecute(
                        player.guard(() ->
                                helper.assertTrue(
                                        player.getHealth() == PLAYER_HEALTH,
                                        "the bite did damage on Peaceful")))
                .thenExecute(player::discard)
                .thenSucceed();
    }

    private static void fillEdge(GameTestHelper helper, Block block) {
        BlockPos.betweenClosed(EDGE_LOW, EDGE_HIGH).forEach(pos -> helper.setBlock(pos, block));
    }

    /** A hunt of an adult Velociraptor after a player, at its own speed. */
    private static final class PlayerHunt {
        private final GameTestHelper helper;
        private final TestPlayer player;
        private @Nullable Dinosaur hunter;
        private long startTick;
        private double lead;
        private int fled;
        private boolean isLate;

        PlayerHunt(GameTestHelper helper, TestPlayer player) {
            this.helper = helper;
            this.player = player;
        }

        void start(BlockPos pos) {
            this.hunter = GrowthGameTests.spawn(this.helper, EntityInit.VELOCIRAPTOR.get(), pos, 1);
            WalkScenes.face(this.hunter, Direction.EAST.toYRot());
            this.hunter.setNoAi(false);
            assertRange(this.helper, this.hunter);
            this.helper.assertTrue(
                    this.hunter.getHealth() == GrowthGameTests.VELOCIRAPTOR_HEALTH,
                    "the hunter has a health of " + this.hunter.getHealth());
            BrainUtil.setTargetOfEntity(this.hunter, this.player);
            this.startTick = this.helper.getTick();
        }

        /** Starts the hunt with the player beyond the bite. */
        void startRun() {
            this.start(LANE_START);
            do {
                this.lead += 0.1;
                this.placePlayer();
            } while (this.hunter.isWithinMeleeAttackRange(this.player));
            this.lead += LEAD_BLOCKS;
            this.placePlayer();
        }

        private void placePlayer() {
            Vec3 start = this.helper.absoluteVec(Vec3.atBottomCenterOf(LANE_START));
            double distance = this.lead + this.fled * LandPathGameTests.PREY_STEP;
            this.player.setPos(start.add(distance, 0, 0));
        }

        void assertDown() {
            if (this.helper.getTick() - this.startTick > EDGE_TICKS) {
                this.helper.fail(
                        "the hunter is not down after "
                                + EDGE_TICKS
                                + " ticks, at "
                                + this.place());
            }
            this.helper.assertTrue(
                    this.hunter.onGround() && Math.abs(this.place().y - FLOOR_Y) < TOLERANCE,
                    "the hunter is not down, at " + this.place());
            GrowthGameTests.assertNear(
                    this.helper,
                    this.hunter.getHealth(),
                    HEALTH_AFTER_DROP,
                    TOLERANCE,
                    "the health at the landing");
        }

        /**
         * The player runs one step in each tick until a bite lands. After the last step he stands,
         * and a bite then comes too late: the test fails with this message at its time limit.
         */
        void assertBitten() {
            boolean isBitten = this.player.bites > 0;
            if (!isBitten && this.fled == RUN_TICKS) {
                this.isLate = true;
            } else if (!isBitten) {
                this.fled++;
                this.placePlayer();
            }
            double gap = this.hunter.distanceTo(this.player);
            this.helper.assertTrue(
                    isBitten && !this.isLate,
                    "the hunter is " + gap + " behind the player after " + this.fled + " ticks");
        }

        private Vec3 place() {
            return this.helper.relativeVec(this.hunter.position());
        }
    }

    // Set-up and checks.

    /** A hunter that cannot move, and a target that is at its distance in each tick. */
    private static final class Scene {
        private final GameTestHelper helper;
        private final Dinosaur hunter;
        private @Nullable LivingEntity target;
        private double distance;

        /**
         * Makes the scene.
         *
         * @param hunter an animal in the world with no AI; the scene turns its AI on
         */
        Scene(GameTestHelper helper, Dinosaur hunter) {
            this.helper = helper;
            this.hunter = hunter;
            hunter.setNoAi(false);
            helper.onEachTick(this::placeTarget);
        }

        static Scene withRaptor(GameTestHelper helper) {
            LandPathGameTests.setMorning(helper);
            return new Scene(
                    helper,
                    GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), LANE_START, 1));
        }

        /** The sequence of the test, from the tick in which the hunter has all its values. */
        GameTestSequence start() {
            return this.helper
                    .startSequence()
                    .thenExecuteAfter(
                            GrowthGameTests.SETTLE_TICKS,
                            () -> {
                                this.hunter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                                assertRange(this.helper, this.hunter);
                            });
        }

        void makeHungry() {
            DinoNeedsUtils.setCurrentHunger(
                    this.hunter, HUNGRY_SHARE * DinoNeedsUtils.getMaxHunger(this.hunter));
        }

        void place(LivingEntity target, double distance) {
            this.target = target;
            this.distance = distance;
            this.placeTarget();
        }

        private void placeTarget() {
            if (this.target != null) {
                this.target.setPos(this.hunter.position().add(this.distance, 0, 0));
            }
        }

        /** Starts a hunt, as the hunt behaviour does. */
        void hunt(LivingEntity prey, double distance) {
            this.place(prey, distance);
            BrainUtil.setTargetOfEntity(this.hunter, prey);
            this.hunter.setHuntTarget(prey);
        }

        /** Adds a hunt of near prey that ends soon after an event, and not before it. */
        void dropsWhen(GameTestSequence sequence, LivingEntity prey, Runnable event) {
            sequence.thenExecute(
                            () -> {
                                this.hunt(prey, NEAR);
                                BrainUtil.setMemory(
                                        this.hunter,
                                        MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get(),
                                        true);
                            })
                    .thenExecuteFor(SHORT_KEEP_TICKS, () -> this.assertTarget(prey))
                    .thenExecute(event)
                    .thenExecuteAfter(DROP_TICKS, () -> this.assertTarget(null))
                    .thenExecuteAfter(1, () -> this.assertHuntEnded(prey));
        }

        /** Reads the memory of the brain: vanilla's own target has more rules. */
        void assertTarget(@Nullable LivingEntity expected) {
            LivingEntity actual = BrainUtil.getMemory(this.hunter, MemoryModuleType.ATTACK_TARGET);
            this.helper.assertTrue(
                    actual == expected,
                    "the target at " + this.distance + " is " + actual + ", not " + expected);
        }

        /** Whether the walk of the hunter goes after an entity. */
        boolean follows(LivingEntity entity) {
            WalkTarget walk = BrainUtil.getMemory(this.hunter, MemoryModuleType.WALK_TARGET);
            return walk != null
                    && walk.getTarget() instanceof EntityTracker tracker
                    && tracker.getEntity() == entity;
        }

        void assertHuntEnded(LivingEntity prey) {
            this.helper.assertTrue(this.hunter.huntTarget() == null, "the hunt goes on");
            this.helper.assertFalse(this.follows(prey), "it still walks to its lost prey");
            this.helper.assertFalse(
                    BrainUtil.hasMemory(
                            this.hunter, MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get()),
                    "it still wants to break a fence");
        }
    }

    /** An adult Velociraptor with no AI. */
    private static Dinosaur spawnStill(GameTestHelper helper) {
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), LANE_START, 1);
        assertRange(helper, hunter);
        return hunter;
    }

    /** A cow that is not in the world. */
    private static Cow createCow(ServerLevel level) {
        return EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
    }

    /** A cow in the world, with no AI. */
    private static Cow spawnCow(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityTypes.COW, LANE_START.east(12));
        cow.setNoAi(true);
        return cow;
    }

    private static ServerLevel nether(GameTestHelper helper) {
        return helper.getLevel().getServer().getLevel(Level.NETHER);
    }

    private static void assertRange(GameTestHelper helper, Dinosaur hunter) {
        GrowthGameTests.assertNear(
                helper,
                hunter.getAttributeValue(Attributes.FOLLOW_RANGE),
                RANGE,
                TOLERANCE,
                "the follow range");
    }

    private static void assertCounts(
            GameTestHelper helper,
            Dinosaur hunter,
            LivingEntity target,
            Vec3 way,
            boolean expected) {
        target.setPos(hunter.position().add(way));
        helper.assertValueEqual(
                hunter.isValidTarget(target),
                expected,
                "isValidTarget of " + target + " at " + way);
    }

    /** Its species rule and its strength rule allow each target. */
    private static final class WillingRaptor extends CarnivoreDinosaur {
        WillingRaptor(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 0);
        }

        @Override
        public float adultScaleOffset() {
            return 0.6F;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return EntityDimensions.scalable(0.67F, 2.1F);
        }

        @Override
        public EntityDimensions modelBounds() {
            return EntityDimensions.scalable(10.35F, 3.49F);
        }

        @Override
        public boolean canTarget(LivingEntity target) {
            return true;
        }

        @Override
        public boolean isStrongEnoughFor(LivingEntity target) {
            return true;
        }
    }

    /**
     * A player whose game mode and world the test can change. It counts the bites that reach it.
     */
    private static final class TestPlayer extends Player {
        private GameType mode = GameType.SURVIVAL;
        private int bites;

        TestPlayer(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "test-target"));
        }

        /**
         * A player in the world, so the sensors find him. Vanilla's clean-up of a test leaves
         * players in the world: the time limit takes this one out, and the test does it in every
         * other case ({@link #guard}).
         */
        static TestPlayer join(GameTestHelper helper, GameType mode) {
            TestPlayer player = new TestPlayer(helper.getLevel());
            player.mode = mode;
            player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(BELOW_EDGE)));
            helper.getLevel().addFreshEntity(player);
            helper.runBeforeTestEnd(player::discard);
            return player;
        }

        /** The step, which takes this player out of the world when it fails the test. */
        Runnable guard(Runnable step) {
            return () -> {
                try {
                    step.run();
                } catch (RuntimeException e) {
                    this.discard();
                    throw e;
                }
            };
        }

        void goTo(ServerLevel level) {
            this.setLevel(level);
        }

        @Override
        public GameType gameMode() {
            return this.mode;
        }

        @Override
        public boolean isClientAuthoritative() {
            return false;
        }

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
            this.bites++;
            return super.hurtServer(level, source, damage);
        }
    }
}
