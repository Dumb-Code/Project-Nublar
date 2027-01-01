package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SensorSpread;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SoloHuntRoamBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SoloHuntingBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.EatFromMeatFeeder;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.SetHunting;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.At;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.SteppedRaptor;
import net.dumbcode.projectnublar.gametest.TestRungs.Recorder;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.FirstApplicableBehaviour;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.util.BehaviourUtil;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the activity ladder of the dinosaur brain (F2.3): which of its rungs runs, and what
 * the clients hear of it. Run a test with {@code /test run projectnublar:<name>}, where the name is
 * the method name in lower case.
 *
 * <p>Most of the animals are {@link TestRungs} with a {@link Recorder} in their rungs and nothing
 * else, so nothing in them is drawn by chance. A rung that gets due between two ticks is picked at
 * the end of the next brain tick, and its behaviours start in the one after that. Each test sets
 * the clock to the morning, so it needs an environment of its own.
 *
 * <p>The animals of the feed rung are real ones. They begin with no memory of any source, and their
 * needs change only by what they eat and drink ({@link DrinkGameTests#savedNeeds}).
 */
public final class LadderGameTests {
    private static final int FLOOR_Y = 1;

    /** The rungs, the highest first, as the plan names them. */
    private static final List<DinoActivity> ORDER =
            List.of(
                    DinoActivity.AVOID,
                    DinoActivity.FIGHT,
                    DinoActivity.HUNT,
                    DinoActivity.FEED,
                    DinoActivity.REST,
                    DinoActivity.HERD_TRAVEL,
                    DinoActivity.BREED,
                    DinoActivity.SOCIAL,
                    DinoActivity.IDLE);

    /** One place for each rung, 8 blocks apart. */
    private static final List<BlockPos> PLACES =
            List.of(
                    new BlockPos(4, FLOOR_Y, 4),
                    new BlockPos(12, FLOOR_Y, 4),
                    new BlockPos(20, FLOOR_Y, 4),
                    new BlockPos(4, FLOOR_Y, 12),
                    new BlockPos(12, FLOOR_Y, 12),
                    new BlockPos(20, FLOOR_Y, 12),
                    new BlockPos(4, FLOOR_Y, 20),
                    new BlockPos(12, FLOOR_Y, 20),
                    new BlockPos(20, FLOOR_Y, 20));

    /** The prey of the animals that fight, out of the reach of each place. */
    private static final BlockPos COW_POS = new BlockPos(8, FLOOR_Y, 8);

    /** From the tick in which a rung gets due to the first tick of its behaviours. */
    private static final int START_TICKS = 2;

    private static final int RUN_TICKS = 10;

    /** How long an animal stays in one rung while its byte is watched. */
    private static final int BYTE_TICKS = 100;

    private static final int BESIDE_A_SHEEP_TICKS = 200;

    // The fight that is cut. A bite lasts 21 ticks.
    private static final BlockPos FIGHTER_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos REFUGE = new BlockPos(18, FLOOR_Y, 20);
    private static final double BITE_BLOCKS = 1.5;
    private static final double CHASE_BLOCKS = 8;
    private static final int CHASE_TICKS = 5;

    /** The effect level at which no bite hurts the prey. */
    private static final int PREY_RESISTANCE = 4;

    /** An animal that is so much nearer to its goal walks there. */
    private static final double WALKED_BLOCKS = 3;

    // The feed rung. All of it is in the middle row of the arena. A look for plants from its middle
    // reaches no other arena.
    static final BlockPos MIDDLE = new BlockPos(11, FLOOR_Y, 12);
    private static final BlockPos FAR_EAST = MIDDLE.east(9);
    private static final BlockPos FAR_WEST = MIDDLE.west(8);
    private static final BlockPos NEAR_FEEDER = MIDDLE.east(4);

    /** A block of water in the floor. */
    private static final BlockPos EAST_WATER = FAR_EAST.below();

    static final float FULL = DrinkGameTests.FULL_PERCENT;

    /** Hungry and thirsty, and not urgent. */
    static final float HALF = 50;

    static final float URGENT = 20;

    static final int FULL_STACK = 64;

    /** The sensors for water, feeders and items scan once in this time. */
    private static final int SCAN_TICKS = 20;

    /** A test erases a memory only when no scan can write it again in this time. */
    private static final int NO_SCAN_TICKS = 6;

    /** With no mark the gates are worked out once in this time. */
    static final int REFRESH_TICKS = 5;

    private static final int ONE_MEAL_TICKS = 60;

    // The five and five animals that search, on the field. A look reads up to 12 blocks away, and a
    // search for a carcass goes 20 blocks.
    private static final int FIRST_SEARCHER_X = 16;
    private static final int SEARCHER_BLOCKS = 20;
    private static final int PLANT_SEARCHER_Z = 80;
    private static final BlockPos SEARCH_FIELD_FROM = new BlockPos(2, FLOOR_Y - 1, 66);
    private static final BlockPos SEARCH_FIELD_TO = new BlockPos(110, FLOOR_Y - 1, 94);

    /** More than one look for a plant takes to come, and one refresh. */
    private static final int SEARCH_SETTLE_TICKS = FoodFinds.PLANT_TICKS + REFRESH_TICKS;

    /** An animal that is pushed by a block still reaches no plant farther than this. */
    private static final int BARE_BLOCKS = 5;

    // A fight that cuts a walk to food or water.
    private static final BlockPos CUT_COW = MIDDLE.west(7);
    private static final int CHASE_BEGINS_TICKS = 20;

    // An animal that is down.

    /** The day of the save data, when the midday sleep of a Velociraptor begins. */
    static final long SLEEP_TIME = DrinkGameTests.MORNING + 5_000;

    private static final int SLEEP_ON_TICKS = 200;

    /** From the tick in which a rung is opened or shut to the first tick of the get-up. */
    private static final int CUT_TICKS = 3;

    private static final double LYING_BLOCKS = 0.05;
    private static final String STAMINA_BAR_KEY = "stamina_bar";

    /** Less than 30 percent of its bar. The save data holds the points. */
    private static final float TIRED_STAMINA = 40;

    private LadderGameTests() {
        throw new AssertionError("No LadderGameTests instances");
    }

    // The order.

    /** Each rung against the one right below it, eight animals at a time. */
    public static void ofTwoRungsThatAreDueTheHigherOneRuns(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Mob cow = spawnStill(helper, EntityTypes.COW, COW_POS);
        List<Pair> pairs = new ArrayList<>();
        for (int i = 1; i < ORDER.size(); i++) {
            pairs.add(new Pair(helper, cow, PLACES.get(i), ORDER.get(i - 1), ORDER.get(i)));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS, () -> pairs.forEach(Pair::makeLowerDue))
                .thenExecuteAfter(
                        RUN_TICKS,
                        () -> {
                            pairs.forEach(Pair::assertLowerRuns);
                            pairs.forEach(Pair::makeHigherDue);
                        })
                .thenExecuteAfter(1, () -> pairs.forEach(Pair::assertHigherIsPicked))
                .thenExecuteAfter(1, () -> pairs.forEach(pair -> pair.assertHigherRanFor(1)))
                .thenExecuteAfter(
                        RUN_TICKS,
                        () -> pairs.forEach(pair -> pair.assertHigherRanFor(1 + RUN_TICKS)))
                .thenSucceed();
    }

    /** Two rungs of one animal, the one right above the other. */
    private static final class Pair {
        private final GameTestHelper helper;
        private final RecordedAnimal scene;
        private final DinoActivity higher;
        private final DinoActivity lower;
        private int lowerTicks;

        Pair(
                GameTestHelper helper,
                Mob cow,
                BlockPos pos,
                DinoActivity higher,
                DinoActivity lower) {
            this.helper = helper;
            this.scene = new RecordedAnimal(helper, cow, pos, List.of(higher, lower));
            this.higher = higher;
            this.lower = lower;
        }

        void makeLowerDue() {
            this.scene.makeDue(this.lower);
        }

        void makeHigherDue() {
            this.scene.makeDue(this.higher);
        }

        void assertLowerRuns() {
            this.scene.assertInRung(this.lower);
            this.assertCount(this.lower, this.scene.in(this.lower).starts(), 1, "starts");
            this.helper.assertTrue(
                    this.scene.in(this.lower).ticks() > RUN_TICKS / 2,
                    this.lower + " runs, and its behaviour does not");
            this.assertCount(this.higher, this.scene.in(this.higher).starts(), 0, "starts");
        }

        /** The end of the tick in which both are due for the first time. */
        void assertHigherIsPicked() {
            this.scene.assertInRung(this.higher);
            this.helper.assertFalse(
                    this.scene.animal.getBrain().isActive(this.lower.activity()),
                    this.lower + " still runs beside " + this.higher);
            this.assertCount(this.higher, this.scene.in(this.higher).starts(), 0, "starts");
            this.lowerTicks = this.scene.in(this.lower).ticks();
        }

        void assertHigherRanFor(int ticks) {
            this.scene.assertInRung(this.higher);
            this.assertCount(this.higher, this.scene.in(this.higher).starts(), 1, "starts");
            this.assertCount(this.higher, this.scene.in(this.higher).ticks(), ticks, "ticks");
            this.assertCount(this.lower, this.scene.in(this.lower).stops(), 1, "stops");
            this.assertCount(
                    this.lower, this.scene.in(this.lower).ticks(), this.lowerTicks, "ticks");
        }

        private void assertCount(DinoActivity rung, int count, int expected, String what) {
            this.helper.assertValueEqual(
                    count,
                    expected,
                    this.higher + " over " + this.lower + ": the " + what + " of " + rung);
        }
    }

    /** Nine animals with a behaviour in the core, each in another rung. */
    public static void coreRunsBesideEachOfTheNineRungs(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Mob cow = spawnStill(helper, EntityTypes.COW, COW_POS);
        Map<DinoActivity, RecordedAnimal> animals = new EnumMap<>(DinoActivity.class);
        for (int i = 0; i < ORDER.size(); i++) {
            List<DinoActivity> rungs = List.of(DinoActivity.CORE, ORDER.get(i));
            animals.put(ORDER.get(i), new RecordedAnimal(helper, cow, PLACES.get(i), rungs));
        }
        Map<DinoActivity, Integer> coreTicks = new EnumMap<>(DinoActivity.class);
        Map<DinoActivity, Integer> ownTicks = new EnumMap<>(DinoActivity.class);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> animals.forEach((rung, animal) -> animal.makeDue(rung)))
                .thenExecuteAfter(
                        START_TICKS,
                        () ->
                                animals.forEach((rung, animal) -> {
                                    animal.assertInRung(rung);
                                    coreTicks.put(rung, animal.in(DinoActivity.CORE).ticks());
                                    ownTicks.put(rung, animal.in(rung).ticks());
                                }))
                .thenExecuteAfter(
                        RUN_TICKS,
                        () ->
                                animals.forEach((rung, animal) -> {
                                    animal.assertInRung(rung);
                                    Recorder core = animal.in(DinoActivity.CORE);
                                    helper.assertValueEqual(
                                            core.ticks() - coreTicks.get(rung),
                                            RUN_TICKS,
                                            "the ticks of the core beside " + rung);
                                    helper.assertValueEqual(
                                            animal.in(rung).ticks() - ownTicks.get(rung),
                                            RUN_TICKS,
                                            "the ticks of " + rung);
                                    helper.assertValueEqual(
                                            core.starts(),
                                            1,
                                            "the starts of the core beside " + rung);
                                    helper.assertValueEqual(
                                            core.stops(),
                                            0,
                                            "the stops of the core beside " + rung);
                                }))
                .thenSucceed();
    }

    /** No production rung has a behaviour for a travel of the herd yet. */
    public static void aRungWithNoBehaviourIsNeverActiveAndTheNextOneRuns(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur plain = BabyGameTests.awake(helper, type, 1, BabyGameTests.at(6.5, 12.5));
        RecordedAnimal control =
                new RecordedAnimal(
                        helper, null, PLACES.getLast(), List.of(DinoActivity.HERD_TRAVEL));
        MemoryModuleType<Boolean> gate = MemoryModuleTypeInit.HERD_TRAVEL_DUE.get();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            BrainUtil.setMemory(plain, gate, true);
                            control.makeDue(DinoActivity.HERD_TRAVEL);
                        })
                .thenIdle(1)
                .thenExecuteFor(
                        RUN_TICKS,
                        () -> {
                            control.assertInRung(DinoActivity.HERD_TRAVEL);
                            helper.assertTrue(
                                    BrainUtil.hasMemory(plain, gate), "it lost its gate memory");
                            assertInRung(helper, plain, DinoActivity.IDLE);
                        })
                .thenSucceed();
    }

    // What a switch leaves behind.

    /**
     * The raptor bites the sheep, and the test takes the sheep away, so the raptor runs after it in
     * the pose of its bite. Then its test avoid gets due, and that sends it elsewhere.
     */
    public static void aTestAvoidThatCutsARealFightLeavesNoAttackPoseAndKeepsItsOwnWalk(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        CutFight fight = new CutFight(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, fight::start)
                .thenWaitUntil(() -> helper.assertTrue(fight.raptor.isAttacking(), "no bite yet"))
                .thenExecute(() -> fight.placeSheep(CHASE_BLOCKS))
                .thenExecuteAfter(CHASE_TICKS, fight::isCutInTheNextTick)
                // Tick N: the brain has left the fight.
                .thenExecuteAfter(
                        1,
                        () -> {
                            fight.raptor.assertSteps(helper);
                            fight.assertAvoidStarts(0);
                        })
                // N + 1: its avoid starts, and after that the behaviours of the fight stop.
                .thenExecuteAfter(
                        1,
                        () -> {
                            fight.assertAvoidStarts(1);
                            fight.assertHasTheWalkOfItsAvoid();
                        })
                // N + 2: the walker takes the new walk.
                .thenExecuteAfter(1, fight::assertBeginsThatWalk)
                .thenWaitUntil(fight::assertHasWalkedOn)
                .thenExecute(fight::assertHasTheWalkOfItsAvoid)
                .thenSucceed();
    }

    /** A real Velociraptor with a sheep before its mouth, and a test avoid that sends it away. */
    private static final class CutFight {
        private final GameTestHelper helper;
        private final Owner avoider = new Owner(Activity.AVOID, Kind.OTHER);
        private final Recorder avoid;
        private final TestRungs raptor;
        private final Mob sheep;
        private final Vec3 refuge;
        private double blocksToGo;

        CutFight(GameTestHelper helper) {
            this.helper = helper;
            this.refuge = Vec3.atBottomCenterOf(helper.absolutePos(REFUGE));
            TestRungs.Rungs rungs = TestRungs.besideTheRealOnes();
            this.avoid = rungs.putRecorder(DinoActivity.AVOID);
            this.avoid.whenStarting(this::setWalkOfAvoid);
            this.raptor = rungs.spawn(helper, FIGHTER_POS);
            this.sheep = spawnStill(helper, EntityTypes.SHEEP, FIGHTER_POS.east(2));
            withstandBites(this.sheep);
        }

        private void setWalkOfAvoid(Dinosaur animal) {
            this.avoider.begin();
            float pace = animal.paceModifier(Dinosaur.STROLL);
            animal.setWalk(this.avoider, new WalkTarget(this.refuge, pace, 0));
        }

        void start() {
            this.placeSheep(BITE_BLOCKS);
            BrainUtil.setTargetOfEntity(this.raptor, this.sheep);
        }

        void placeSheep(double blocksBeforeIt) {
            this.sheep.setPos(this.raptor.position().add(blocksBeforeIt, 0, 0));
        }

        void isCutInTheNextTick() {
            this.raptor.inNextTick(At.BRAIN, () -> this.raptor.open(DinoActivity.AVOID));
            this.raptor.inNextTick(At.PICK, this::assertBitesAndChases);
            this.raptor.inNextTick(At.MOVE, this::assertHasLetGo);
        }

        private void assertBitesAndChases() {
            assertInRung(this.helper, this.raptor, DinoActivity.FIGHT);
            this.helper.assertTrue(this.raptor.isAttacking(), "its bite is over");
            this.helper.assertTrue(
                    ChaseWalk.follows(this.raptor, this.sheep), "it does not run after the sheep");
        }

        private void assertHasLetGo() {
            assertInRung(this.helper, this.raptor, DinoActivity.AVOID);
            this.helper.assertFalse(this.raptor.isAttacking(), "it keeps its attack pose");
            this.helper.assertTrue(walkOf(this.raptor) == null, "it keeps its chase walk");
        }

        void assertAvoidStarts(int starts) {
            this.helper.assertValueEqual(this.avoid.starts(), starts, "the starts of its avoid");
        }

        void assertHasTheWalkOfItsAvoid() {
            WalkTarget walk = walkOf(this.raptor);
            this.helper.assertTrue(
                    walk != null && this.raptor.ledger().ownerOf(Slot.WALK, walk) == this.avoider,
                    "its walk " + walk + " is not that of its avoid");
        }

        void assertBeginsThatWalk() {
            this.assertHasTheWalkOfItsAvoid();
            this.helper.assertTrue(
                    this.raptor.orderProgress().isRunning()
                            && this.raptor.orderProgress().owner() == walkOf(this.raptor),
                    "the walk of its avoid has not begun");
            this.helper.assertFalse(this.raptor.isAttacking(), "it attacks again");
            this.blocksToGo = this.raptor.position().distanceTo(this.refuge);
        }

        void assertHasWalkedOn() {
            double blocks = this.blocksToGo - this.raptor.position().distanceTo(this.refuge);
            this.helper.assertTrue(
                    blocks >= WALKED_BLOCKS, "it came only " + blocks + " blocks nearer");
        }
    }

    /** No bite hurts the prey, so a fight goes on. */
    static void withstandBites(Mob prey) {
        prey.addEffect(
                new MobEffectInstance(
                        MobEffects.RESISTANCE,
                        MobEffectInstance.INFINITE_DURATION,
                        PREY_RESISTANCE));
    }

    static @Nullable WalkTarget walkOf(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
    }

    /**
     * The check for a noise is a habit of the idle group later. Its stand-in is a child of such a
     * group here. It runs again each time that the higher rung is over.
     */
    public static void aStandInForTheNoiseCheckInTheIdleGroupRunsOnlyWhenNoHigherRungIsDue(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Mob cow = spawnStill(helper, EntityTypes.COW, COW_POS);
        Recorder standIn = new Recorder();
        List<DinoActivity> higherRungs =
                List.of(DinoActivity.AVOID, DinoActivity.FIGHT, DinoActivity.HUNT);
        RecordedAnimal scene =
                new RecordedAnimal(
                        helper,
                        cow,
                        PLACES.getLast(),
                        higherRungs,
                        rungs ->
                                rungs.put(
                                        DinoActivity.IDLE,
                                        new FirstApplicableBehaviour<Dinosaur>(standIn)));
        int[] ticks = new int[1];
        GameTestSequence sequence = helper.startSequence().thenIdle(GrowthGameTests.SETTLE_TICKS);
        for (int i = 0; i < higherRungs.size(); i++) {
            DinoActivity rung = higherRungs.get(i);
            int runs = i + 1;
            sequence.thenExecuteAfter(
                            RUN_TICKS,
                            () -> {
                                assertRunsAgain(helper, standIn, runs, ticks[0]);
                                scene.makeDue(rung);
                            })
                    .thenExecuteAfter(
                            START_TICKS,
                            () -> {
                                scene.assertInRung(rung);
                                helper.assertValueEqual(
                                        standIn.stops(), runs, "its stops with " + rung + " due");
                                ticks[0] = standIn.ticks();
                            })
                    .thenExecuteAfter(
                            RUN_TICKS,
                            () -> {
                                scene.assertInRung(rung);
                                helper.assertValueEqual(
                                        standIn.ticks(), ticks[0], "its ticks beside " + rung);
                                helper.assertValueEqual(
                                        standIn.starts(), runs, "its starts beside " + rung);
                                scene.endDue(rung);
                            });
        }
        sequence.thenExecuteAfter(
                        RUN_TICKS,
                        () -> assertRunsAgain(helper, standIn, higherRungs.size() + 1, ticks[0]))
                .thenSucceed();
    }

    private static void assertRunsAgain(
            GameTestHelper helper, Recorder standIn, int runs, int ticksBefore) {
        helper.assertValueEqual(standIn.starts(), runs, "the starts of the stand-in");
        helper.assertValueEqual(standIn.stops(), runs - 1, "the stops of the stand-in");
        helper.assertTrue(standIn.ticks() > ticksBefore, "the stand-in does not run");
    }

    // The ladder of a species.

    /** The Gallimimus is hungry, and the Velociraptor is not, so it leaves all others alone. */
    public static void aGallimimusBrainHoldsNoHuntBehaviourAndAVelociraptorBrainDoes(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> runner = EntityInit.GALLIMIMUS.get();
        EntityType<? extends Dinosaur> hunter = EntityInit.VELOCIRAPTOR.get();
        Dinosaur gallimimus = BabyGameTests.awake(helper, runner, 1, BabyGameTests.at(6.5, 6.5));
        Dinosaur raptor = BabyGameTests.awake(helper, hunter, 1, BabyGameTests.at(18.5, 18.5));
        spawnStill(helper, EntityTypes.SHEEP, new BlockPos(9, FLOOR_Y, 6));
        spawnStill(helper, EntityTypes.SHEEP, new BlockPos(15, FLOOR_Y, 18));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS, () -> BabyGameTests.makeHungry(gallimimus))
                .thenExecuteFor(
                        BESIDE_A_SHEEP_TICKS,
                        () ->
                                helper.assertTrue(
                                        BrainUtil.getTargetOfEntity(gallimimus) == null,
                                        "the Gallimimus hunts"))
                .thenExecute(() -> {
                    for (Class<?> behaviour :
                            List.of(
                                    SetHunting.class,
                                    SoloHuntingBehaviour.class,
                                    SoloHuntRoamBehaviour.class)) {
                        String name = behaviour.getSimpleName();
                        helper.assertFalse(
                                holds(gallimimus, behaviour), "the Gallimimus has " + name);
                        helper.assertTrue(
                                holds(raptor, behaviour), "no " + name + " in the raptor");
                    }
                })
                .thenSucceed();
    }

    /** Whether the brain of an animal holds a behaviour of a class, also inside a group. */
    private static boolean holds(Dinosaur animal, Class<?> behaviour) {
        return BehaviourUtil.findBehaviour(
                        animal,
                        (candidate, activity, priority, parents) -> behaviour.isInstance(candidate))
                .isPresent();
    }

    // What the clients hear.

    /** Eight animals go from the idle rung into another one each, and back. */
    public static void theActivityByteIsTheRungOfTheBrain(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Mob cow = spawnStill(helper, EntityTypes.COW, COW_POS);
        Map<DinoActivity, RecordedAnimal> animals = new EnumMap<>(DinoActivity.class);
        for (int i = 0; i < ORDER.size() - 1; i++) {
            DinoActivity rung = ORDER.get(i);
            animals.put(rung, new RecordedAnimal(helper, cow, PLACES.get(i), List.of(rung)));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () ->
                                animals.forEach((rung, animal) -> {
                                    animal.assertShows(DinoActivity.IDLE, 0);
                                    animal.makeDue(rung);
                                }))
                .thenIdle(1)
                .thenExecuteFor(
                        BYTE_TICKS,
                        () -> animals.forEach((rung, animal) -> animal.assertShows(rung, 1)))
                .thenExecute(() -> animals.forEach((rung, animal) -> animal.endDue(rung)))
                .thenIdle(1)
                .thenExecuteFor(
                        BYTE_TICKS,
                        () ->
                                animals.values()
                                        .forEach(
                                                animal -> animal.assertShows(DinoActivity.IDLE, 2)))
                .thenSucceed();
    }

    // The feed rung: a need with its opportunity.

    /** It is thirsty, and there is no water. Then there is some. */
    public static void aThirstyAnimalThatKnowsWaterIsInFeedAndOneThatKnowsNoneIsInIdle(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper);
        Dinosaur animal = needy(helper, EntityInit.GALLIMIMUS.get(), FULL, HALF, MIDDLE);
        feedsOnlyWithTheRightSource(
                helper,
                blocks,
                animal,
                null,
                MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                () -> placeWater(blocks));
    }

    /** It wants food. The control: with a feeder it is in the feed rung. */
    public static void aHungryAnimalThatOnlyKnowsWaterIsNotInFeed(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = placeWater(new PlacedBlocks(helper).stoneFloor());
        Dinosaur animal = needy(helper, EntityInit.GALLIMIMUS.get(), HALF, FULL, MIDDLE);
        feedsOnlyWithTheRightSource(
                helper,
                blocks,
                animal,
                MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(),
                () -> blocks.openFeeder(FAR_WEST, Items.WHEAT));
    }

    /** It wants water. The control: with water it is in the feed rung. */
    public static void aThirstyOneThatOnlyKnowsAFeederIsNotInFeed(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(FAR_WEST, Items.WHEAT);
        Dinosaur animal = needy(helper, EntityInit.GALLIMIMUS.get(), FULL, HALF, MIDDLE);
        feedsOnlyWithTheRightSource(
                helper,
                blocks,
                animal,
                MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(),
                MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                () -> placeWater(blocks));
    }

    /**
     * For two scans of its sensors the animal knows the wrong source, or none, and its rung is the
     * idle one. Then the right source is there, and the next scan brings it into the feed rung.
     */
    private static void feedsOnlyWithTheRightSource(
            GameTestHelper helper,
            PlacedBlocks blocks,
            Dinosaur animal,
            @Nullable MemoryModuleType<BlockPos> wrong,
            MemoryModuleType<BlockPos> right,
            Runnable placeRight) {
        long[] placedAt = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animal.tickCount > 1 && (wrong == null || knows(animal, wrong)),
                                "it does not know the other source yet"))
                .thenExecuteFor(
                        2 * SCAN_TICKS,
                        () -> {
                            helper.assertFalse(knows(animal, right), "it knows the right source");
                            assertInRung(helper, animal, DinoActivity.IDLE);
                        })
                .thenExecute(() -> {
                    placeRight.run();
                    placedAt[0] = helper.getTick();
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animal.activity() == DinoActivity.FEED, "it is not in feed"))
                .thenExecute(() -> {
                    helper.assertTrue(knows(animal, right), "it does not know the right source");
                    long ticks = helper.getTick() - placedAt[0];
                    helper.assertTrue(ticks <= SCAN_TICKS, "in feed after " + ticks + " ticks");
                })
                .thenSucceed();
    }

    /**
     * It stands in the water that it drinks. Its sensor leaves that water out, as after a walk that
     * found no way to it.
     */
    public static void aDrinkFromWaterInReachStartsWithNoSourceMemory(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        BlockPos pool = MIDDLE.below();
        PlacedBlocks blocks = new PlacedBlocks(helper).water(pool.getX(), pool.getZ());
        Dinosaur raptor = needy(helper, EntityInit.VELOCIRAPTOR.get(), FULL, HALF, pool);
        ServerLevel level = helper.getLevel();
        raptor.failedGoals().addWater(level, helper.absolutePos(pool), level.getGameTime());
        helper.onEachTick(() ->
                helper.assertFalse(
                        knows(raptor, MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                        "it remembers a water"));
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(raptor.isDrinking(), "it does not drink"))
                .thenExecute(() -> assertInRung(helper, raptor, DinoActivity.FEED))
                .thenSucceed();
    }

    /** The water is there one tick before its sensor scans. */
    public static void aSourceFoundByAScanDecidesThePickOfThatTick(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper);
        SteppedRaptor raptor = thirstyRaptor(helper);
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(raptor.tickCount > 1, "it had no tick yet");
                    helper.assertValueEqual(ticksToNextScan(raptor), 1, "the ticks to its scan");
                })
                .thenExecute(() -> {
                    placeWater(blocks);
                    raptor.inNextTick(
                            At.PICK,
                            () -> {
                                assertKnowsWater(helper, raptor);
                                assertInRung(helper, raptor, DinoActivity.IDLE);
                            });
                    raptor.inNextTick(At.MOVE, () -> assertIsInFeedWithNoWalk(helper, raptor));
                })
                // Tick N: the scan, and the pick of the feed rung.
                .thenExecuteAfter(1, () -> raptor.assertSteps(helper))
                // N + 1: the walk.
                .thenExecuteAfter(1, () -> assertGoesTo(helper, raptor, EAST_WATER))
                .thenSucceed();
    }

    /** Its water sensor scans after the brain has picked the rung of that tick. */
    public static void oneFoundInTheTickAfterThePickWaitsOneTick(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper);
        SteppedRaptor raptor = thirstyRaptor(helper);
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(raptor.tickCount > 1, "it had no tick yet");
                    helper.assertValueEqual(
                            ticksToNextScan(raptor), SCAN_TICKS / 2, "the ticks to its scan");
                })
                .thenExecute(() -> {
                    placeWater(blocks);
                    raptor.inNextTick(
                            At.MOVE,
                            () -> {
                                scanForWater(helper, raptor);
                                assertKnowsWater(helper, raptor);
                            });
                })
                // Tick N: the find, too late for the pick.
                .thenExecuteAfter(
                        1,
                        () -> {
                            raptor.assertSteps(helper);
                            assertInRung(helper, raptor, DinoActivity.IDLE);
                        })
                // N + 1: the pick.
                .thenExecuteAfter(1, () -> assertIsInFeedWithNoWalk(helper, raptor))
                // N + 2: the walk.
                .thenExecuteAfter(1, () -> assertGoesTo(helper, raptor, EAST_WATER))
                .thenSucceed();
    }

    /** Runs the first scan of a new water sensor of the animal. */
    // Each sensor of a dinosaur takes the dinosaur that asked for it.
    @SuppressWarnings("unchecked")
    private static void scanForWater(GameTestHelper helper, Dinosaur animal) {
        for (ExtendedSensor<? extends Dinosaur> sensor : animal.getSensors(animal)) {
            if (sensor.type() == SensorTypesInit.NEAREST_WATER_SOURCE.get()) {
                ((ExtendedSensor<Dinosaur>) sensor).tick(helper.getLevel(), animal);
            }
        }
    }

    private static void assertIsInFeedWithNoWalk(GameTestHelper helper, Dinosaur animal) {
        assertInRung(helper, animal, DinoActivity.FEED);
        helper.assertTrue(walkOf(animal) == null, "it has the walk " + walkOf(animal));
    }

    /** Nothing but its search tells it of the carcass. */
    public static void aCarcassFoundByItsSearchStartsFeedAndIsEaten(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        CarcassEntity carcass = CarcassChoiceGameTests.carcassAt(helper, MIDDLE.east(6));
        float pool = carcass.pool();
        Dinosaur raptor = needy(helper, EntityInit.VELOCIRAPTOR.get(), HALF, FULL, MIDDLE);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.activity() == DinoActivity.FEED, "it is not in feed"))
                .thenExecute(() -> {
                    helper.assertValueEqual(carcass.pool(), pool, "the meat before its walk");
                    helper.assertTrue(
                            raptor.foodFinds().nextCarcassTime() > helper.getLevel().getGameTime(),
                            "it has not searched for a carcass");
                })
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() < pool, "no bite"))
                .thenExecute(() -> {
                    assertInRung(helper, raptor, DinoActivity.FEED);
                    assertRose(helper, hungerShare(raptor), HALF);
                    CarcassGameTests.clear(helper);
                })
                .thenSucceed();
    }

    // Its searches.

    /**
     * Five young raptors and five Gallimimus on a field. The ids of the five give each phase
     * against the refresh of the gates, which is one in 5 ticks. They are hungry, with nothing to
     * eat; then on their way to food; and then that food is gone, and other food is there. In each
     * of these states each of them searches once per period.
     */
    public static void eachSearchRunsOncePerPeriodWhoeverAsks(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks blocks =
                new PlacedBlocks(helper)
                        .fill(SEARCH_FIELD_FROM, SEARCH_FIELD_TO, Blocks.COARSE_DIRT);
        List<Searcher> searchers = new ArrayList<>();
        for (int phase = 0; phase < REFRESH_TICKS; phase++) {
            searchers.add(new CarcassSearcher(helper, phase));
            searchers.add(new PlantSearcher(helper, blocks, phase));
        }
        helper.onEachTick(() -> searchers.forEach(Searcher::watch));
        PlacedBlocks.Steps steps = blocks.startSequence();
        // The first ask of an animal only sets the time of its first search.
        steps.thenIdle(SEARCH_SETTLE_TICKS);
        for (Searcher.State state : Searcher.State.values()) {
            steps.thenExecute(
                            () -> {
                                if (state == Searcher.State.ON_ITS_WAY) {
                                    placePlants(blocks);
                                }
                                searchers.forEach(searcher -> searcher.begin(state));
                            })
                    .thenWaitUntil(() -> searchers.forEach(Searcher::assertIsDone))
                    .thenExecute(() -> searchers.forEach(Searcher::assertCount));
        }
        steps.thenExecute(() -> CarcassGameTests.clear(helper)).thenSucceed();
    }

    /** Short grass round each Gallimimus, none of it in its reach. Each look finds some. */
    private static void placePlants(PlacedBlocks blocks) {
        for (BlockPos pos :
                BlockPos.betweenClosed(SEARCH_FIELD_FROM.above(), SEARCH_FIELD_TO.above())) {
            int nearest = Integer.MAX_VALUE;
            for (int phase = 0; phase < REFRESH_TICKS; phase++) {
                nearest = Math.min(nearest, pos.distChessboard(PlantSearcher.place(phase)));
            }
            if (nearest > BARE_BLOCKS) {
                blocks.fill(pos, pos, Blocks.SHORT_GRASS);
            }
        }
    }

    /**
     * Makes the next entity one whose id is in a phase of the refresh of the gates: each entity
     * that is made takes the next id.
     */
    static void skipIdsTo(GameTestHelper helper, int phase) {
        skipIdsUntil(helper, id -> Math.floorMod(id, REFRESH_TICKS) == phase);
    }

    /** Makes the next entity one whose id the test wants. */
    static void skipIdsUntil(GameTestHelper helper, IntPredicate isWanted) {
        Entity spare;
        do {
            spare = EntityTypes.MARKER.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        } while (!isWanted.test(spare.getId() + 1));
    }

    /**
     * A hungry animal that others push back as soon as it has come a block far, so it never gets to
     * its food. It counts its searches by the time of the next one, which each search moves on.
     */
    private abstract static class Searcher {
        /** What the animal does while its searches count. */
        enum State {
            NOTHING_TO_EAT,
            ON_ITS_WAY,
            ITS_FOOD_IS_GONE
        }

        /**
         * From one search on. A refresh comes up to 4 ticks after a search is due, so these ticks
         * hold the searches of 200, and never one more.
         */
        private static final int COUNT_TICKS = 204;

        private static final int COUNTED_TICKS = 200;

        /** A refresh of the gates, the pick of the rung, and the start of the walk. */
        private static final int START_LAG_TICKS = REFRESH_TICKS + 1;

        final GameTestHelper helper;
        final Dinosaur animal;
        private final int period;
        private final Vec3 place;
        private State state = State.NOTHING_TO_EAT;

        /** The time of the next search at the last look. */
        private long next;

        /** When its state of now began; -1 before the first one. */
        private long beganAt = -1;

        /** The search from which the others count; -1 before it. */
        private long countsFrom = -1;

        private int searches;

        /** When it went to its food first; -1 before that. */
        private long wentAt = -1;

        Searcher(GameTestHelper helper, Dinosaur animal, int phase, int period) {
            this.helper = helper;
            this.animal = animal;
            this.period = period;
            this.place = animal.position();
            helper.assertValueEqual(
                    Math.floorMod(animal.getId(), REFRESH_TICKS), phase, "the phase of its id");
            BabyGameTests.stopStrolls(animal);
            BabyGameTests.makeHungry(animal);
            animal.setNoAi(false);
        }

        abstract long nextTime();

        abstract void placeFood();

        abstract void takeFoodAway();

        /** Whether it is on its way to food that is there. */
        abstract boolean goesToFood();

        void begin(State begun) {
            switch (begun) {
                case NOTHING_TO_EAT -> {}
                case ON_ITS_WAY -> this.placeFood();
                case ITS_FOOD_IS_GONE -> this.takeFoodAway();
            }
            this.state = begun;
            this.beganAt = this.helper.getTick();
            this.countsFrom = -1;
            this.searches = 0;
            this.wentAt = -1;
        }

        /** One tick, after the tick of the animal. */
        void watch() {
            if (this.animal.position().subtract(this.place).horizontalDistance() > 1) {
                this.animal.setPos(this.place);
            }
            long now = this.helper.getTick();
            if (this.wentAt < 0 && this.goesToFood()) {
                this.wentAt = now;
            }
            long last = this.next;
            this.next = this.nextTime();
            if (this.beganAt < 0) {
                return;
            }
            boolean hasSearched = this.next != last;
            if (this.countsFrom < 0) {
                boolean begins =
                        hasSearched && (this.state != State.ON_ITS_WAY || this.wentAt >= 0);
                this.countsFrom = begins ? now : -1;
                return;
            }
            if (now - this.countsFrom > COUNT_TICKS) {
                return;
            }
            if (hasSearched) {
                this.searches++;
                this.helper.assertValueEqual(
                        this.next - last, (long) this.period, this + ": from a search to the next");
            }
            switch (this.state) {
                case NOTHING_TO_EAT ->
                        LadderGameTests.assertInRung(this.helper, this.animal, DinoActivity.IDLE);
                case ON_ITS_WAY ->
                        LadderGameTests.assertInRung(this.helper, this.animal, DinoActivity.FEED);
                case ITS_FOOD_IS_GONE -> {}
            }
        }

        void assertIsDone() {
            this.helper.assertTrue(
                    this.countsFrom >= 0 && this.helper.getTick() - this.countsFrom > COUNT_TICKS,
                    this + " still counts");
        }

        void assertCount() {
            this.helper.assertValueEqual(
                    this.searches, COUNTED_TICKS / this.period, "the searches of " + this);
            if (this.state == State.ITS_FOOD_IS_GONE) {
                long ticks = this.wentAt - this.beganAt;
                this.helper.assertTrue(
                        this.wentAt >= 0 && ticks <= this.period + START_LAG_TICKS,
                        this + " goes to other food after " + ticks + " ticks");
            }
        }

        @Override
        public String toString() {
            return this.animal.getType().toShortString() + " with " + this.state;
        }
    }

    /** It is not grown, because a hungry adult roams to find prey. */
    private static final class CarcassSearcher extends Searcher {
        private static final double NOT_GROWN = 0.6;

        /** Out of its reach, and nearer than the carcass of any other. */
        private static final int CARCASS_BLOCKS = 8;

        private final BlockPos pos;
        private @Nullable CarcassEntity carcass;

        CarcassSearcher(GameTestHelper helper, int phase) {
            super(helper, spawn(helper, phase), phase, FoodFinds.CARCASS_TICKS);
            this.pos = place(phase);
        }

        private static BlockPos place(int phase) {
            return new BlockPos(FIRST_SEARCHER_X + phase * SEARCHER_BLOCKS, FLOOR_Y, 24);
        }

        private static Dinosaur spawn(GameTestHelper helper, int phase) {
            skipIdsTo(helper, phase);
            return GrowthGameTests.spawn(
                    helper, EntityInit.VELOCIRAPTOR.get(), place(phase), NOT_GROWN);
        }

        @Override
        long nextTime() {
            return this.animal.foodFinds().nextCarcassTime();
        }

        @Override
        void placeFood() {
            this.carcass =
                    CarcassChoiceGameTests.carcassAt(this.helper, this.pos.north(CARCASS_BLOCKS));
        }

        @Override
        void takeFoodAway() {
            this.carcass.discard();
            this.carcass =
                    CarcassChoiceGameTests.carcassAt(this.helper, this.pos.south(CARCASS_BLOCKS));
        }

        @Override
        boolean goesToFood() {
            return this.carcass != null && ChaseWalk.follows(this.animal, this.carcass);
        }
    }

    private static final class PlantSearcher extends Searcher {
        private final PlacedBlocks blocks;

        PlantSearcher(GameTestHelper helper, PlacedBlocks blocks, int phase) {
            super(helper, spawn(helper, phase), phase, FoodFinds.PLANT_TICKS);
            this.blocks = blocks;
        }

        static BlockPos place(int phase) {
            return new BlockPos(
                    FIRST_SEARCHER_X + phase * SEARCHER_BLOCKS, FLOOR_Y, PLANT_SEARCHER_Z);
        }

        private static Dinosaur spawn(GameTestHelper helper, int phase) {
            skipIdsTo(helper, phase);
            return GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), place(phase), 1);
        }

        @Override
        long nextTime() {
            return this.animal.foodFinds().nextPlantTime();
        }

        /** The plants of all of them are placed together. */
        @Override
        void placeFood() {}

        /** Both the plant of its walk and the one that it found last. */
        @Override
        void takeFoodAway() {
            ServerLevel level = this.helper.getLevel();
            PositionTracker look = lookOf(this.animal);
            if (look != null) {
                this.remove(look.currentBlockPosition());
            }
            FoodFinds.PlantFind find = this.animal.foodFinds().plant(level, level.getGameTime());
            if (find != null) {
                this.remove(find.pos());
            }
        }

        private void remove(BlockPos plant) {
            this.helper.getLevel().setBlockAndUpdate(plant, Blocks.AIR.defaultBlockState());
        }

        /** On its way it looks at its plant. */
        @Override
        boolean goesToFood() {
            PositionTracker look = lookOf(this.animal);
            return isNeedWalk(this.animal)
                    && look != null
                    && this.helper
                            .getLevel()
                            .getBlockState(look.currentBlockPosition())
                            .is(Blocks.SHORT_GRASS);
        }
    }

    /**
     * A fight is the higher rung, so the animal makes no search in it, for longer than two periods.
     * In the brain tick after the one that leaves the fight it searches, and it goes to the carcass
     * before it can hunt or rest.
     */
    public static void aHungryAnimalSearchesForNoCarcassInAFight(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        Mob cow = spawnStill(helper, EntityTypes.COW, CUT_COW);
        withstandBites(cow);
        Dinosaur raptor = needy(helper, EntityInit.VELOCIRAPTOR.get(), HALF, FULL, MIDDLE);
        long[] next = new long[1];
        helper.startSequence()
                // Its first ask has set the time of its first search.
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> BrainUtil.setTargetOfEntity(raptor, cow))
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            next[0] = raptor.foodFinds().nextCarcassTime();
                            CarcassChoiceGameTests.carcassAt(helper, MIDDLE.north(6));
                        })
                .thenExecuteFor(
                        3 * FoodFinds.CARCASS_TICKS,
                        () -> {
                            assertInRung(helper, raptor, DinoActivity.FIGHT);
                            helper.assertValueEqual(
                                    raptor.foodFinds().nextCarcassTime(),
                                    next[0],
                                    "the time of its next search");
                        })
                .thenExecute(() -> BrainUtil.setTargetOfEntity(raptor, null))
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            helper.assertTrue(
                                    raptor.foodFinds().nextCarcassTime() > next[0],
                                    "it has not searched");
                            assertInRung(helper, raptor, DinoActivity.FEED);
                            CarcassGameTests.clear(helper);
                        })
                .thenSucceed();
    }

    /**
     * It sits in a minecart and is tired. The water that it knows is out of its reach, so it lies
     * down. The control: it eats from a feeder beside its seat.
     */
    public static void anAnimalThatRidesFeedsOnlyFromWhatItReaches(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = placeWater(new PlacedBlocks(helper));
        Entity cart = helper.spawn(EntityTypes.MINECART, MIDDLE);
        Dinosaur[] raptor = {tiredRaptor(helper, bars(FULL, HALF))};
        raptor[0].startRiding(cart, true, false);
        BlockPos besideIt = MIDDLE.east(2);
        blocks.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(Rest.isDown(raptor[0]), "it does not lie down"))
                .thenExecute(() -> {
                    helper.assertTrue(raptor[0].getVehicle() == cart, "it left its seat");
                    helper.assertTrue(
                            knows(raptor[0], MemoryModuleTypeInit.IS_THIRSTY.get()),
                            "it is not thirsty");
                    assertKnowsWater(helper, raptor[0]);
                    assertInRung(helper, raptor[0], DinoActivity.REST);
                    raptor[0].discard();
                    blocks.openFeeder(besideIt, Items.BEEF);
                    raptor[0] = tiredRaptor(helper, bars(HALF, FULL));
                    raptor[0].startRiding(cart, true, false);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                foodIn(helper, besideIt) < FULL_STACK, "it eats at no feeder"))
                .thenExecute(() -> {
                    helper.assertTrue(raptor[0].getVehicle() == cart, "it left its seat");
                    cart.discard();
                })
                .thenSucceed();
    }

    // A source that is not usable, or no longer there.

    /** Its control: the lid opens, and the animal goes there within one scan. */
    public static void aShutFeederStartsNoWalk(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor().feeder(FAR_WEST, Items.WHEAT);
        Dinosaur animal = needy(helper, EntityInit.GALLIMIMUS.get(), HALF, FULL, MIDDLE);
        long[] openedAt = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsFeeder(helper, animal))
                .thenExecuteFor(
                        2 * SCAN_TICKS,
                        () -> {
                            assertInRung(helper, animal, DinoActivity.IDLE);
                            helper.assertTrue(
                                    walkOf(animal) == null, "it has the walk " + walkOf(animal));
                        })
                .thenExecute(() -> {
                    feederAt(helper, FAR_WEST).dispenseFood();
                    openedAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertGoesTo(helper, animal, FAR_WEST))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - openedAt[0];
                    helper.assertTrue(ticks <= SCAN_TICKS, "it goes only after " + ticks);
                })
                .thenSucceed();
    }

    /** The test takes the wheat, as another animal does that is faster. */
    public static void anItemThatAnotherAnimalEatsEndsItsWalkAndItsLookWhileFeedGoesOnForTheFeeder(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor();
        ItemWalk scene = new ItemWalk(helper, blocks);
        scene.untilItKnowsTheFeederToo(blocks.startSequence())
                .thenExecute(() -> scene.wheat.discard())
                .thenExecuteAfter(1, scene::assertHasLeftItsItem)
                .thenExecuteAfter(1, () -> assertGoesTo(helper, scene.animal, FAR_WEST))
                .thenSucceed();
    }

    /**
     * The library does not ask a behaviour for its start when a memory is missing that it needs, or
     * while it waits after a walk with no way. The walk that it left ends all the same. As long as
     * the memory is there, the animal keeps its walk.
     */
    public static void aSourceMemoryThatIsErasedEndsTheWalkAndTheLookAlthoughTheSetterCannotStart(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor();
        ItemWalk scene = new ItemWalk(helper, blocks);
        PlacedBlocks.Steps steps =
                scene.untilItKnowsTheFeederToo(blocks.startSequence())
                        .thenExecuteAfter(
                                1,
                                () -> {
                                    scene.assertGoesToItsItem();
                                    BrainUtil.clearMemory(
                                            scene.animal,
                                            MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
                                })
                        .thenExecuteAfter(1, scene::assertHasLeftItsItem)
                        .thenExecute(() -> {
                            scene.wheat.discard();
                            scene.animal.discard();
                        });
        forgetsItsWater(helper, blocks, steps, false);
        forgetsItsWater(helper, blocks, steps, true);
        steps.thenSucceed();
    }

    /**
     * An animal on its way to water, which knows the open feeder too, forgets the water.
     *
     * @param waits whether its walk to water waits for 40 ticks, as after one with no way
     */
    private static void forgetsItsWater(
            GameTestHelper helper, PlacedBlocks blocks, PlacedBlocks.Steps steps, boolean waits) {
        Dinosaur[] animals = new Dinosaur[1];
        WalkTarget[] walk = new WalkTarget[1];
        double startX = helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)).x;
        steps.thenExecute(
                        () -> {
                            placeWater(blocks);
                            animals[0] =
                                    needy(helper, EntityInit.GALLIMIMUS.get(), HALF, HALF, MIDDLE);
                        })
                .thenWaitUntil(() -> {
                    assertGoesTo(helper, animals[0], EAST_WATER);
                    assertKnowsFeeder(helper, animals[0]);
                    // A walk that has just begun can still plan its path, which ends a wait.
                    helper.assertTrue(animals[0].getX() > startX + 1, "it is not on its way yet");
                    helper.assertTrue(
                            ticksToNextScan(animals[0]) > NO_SCAN_TICKS, "its next scan is near");
                })
                .thenExecute(() -> {
                    if (waits) {
                        // The walk that is set in the next tick begins the wait.
                        BrainUtil.setMemory(
                                animals[0],
                                MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                                helper.getLevel().getGameTime());
                    }
                })
                .thenExecuteAfter(1, () -> walk[0] = walkOf(animals[0]))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertGoesTo(helper, animals[0], EAST_WATER);
                            helper.assertTrue(
                                    looksAt(helper, animals[0], EAST_WATER),
                                    "it does not look at its water");
                            // Each start sets a new target.
                            helper.assertValueEqual(
                                    walkOf(animals[0]) == walk[0], waits, "whether its walk waits");
                            BrainUtil.clearMemory(
                                    animals[0], MemoryModuleTypeInit.HAS_FOUND_WATER.get());
                        })
                .thenExecuteAfter(1, () -> assertHasLeftItsWater(helper, animals[0]))
                .thenExecute(() -> animals[0].discard());
    }

    /**
     * The water dries one tick before the sensor scans. The scan forgets it and ends the walk. In
     * the second part something else has given the animal its look, which stays. That animal is not
     * hungry, because the walk to the feeder begins in that tick, with a look of its own.
     */
    public static void waterThatDriesInARealScanLeavesNoLookAtItWhileFeedGoesOnForTheFeeder(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks =
                placeWater(new PlacedBlocks(helper).stoneFloor()).openFeeder(FAR_WEST, Items.WHEAT);
        Dinosaur first = needy(helper, EntityInit.GALLIMIMUS.get(), HALF, HALF, MIDDLE);
        Dinosaur[] second = new Dinosaur[1];
        PositionTracker ofAnother = new BlockPosTracker(helper.absolutePos(MIDDLE.north(5)));
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    assertGoesTo(helper, first, EAST_WATER);
                    helper.assertTrue(
                            looksAt(helper, first, EAST_WATER), "it does not look at its water");
                    assertKnowsFeeder(helper, first);
                    helper.assertValueEqual(ticksToNextScan(first), 1, "the ticks to its scan");
                })
                .thenExecute(() -> dry(blocks))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(
                                    knows(first, MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                                    "the scan keeps the water that dried");
                            assertHasLeftItsWater(helper, first);
                        })
                .thenExecuteAfter(1, () -> assertGoesTo(helper, first, FAR_WEST))
                .thenExecute(() -> {
                    first.discard();
                    placeWater(blocks);
                    second[0] = needy(helper, EntityInit.GALLIMIMUS.get(), FULL, HALF, MIDDLE);
                })
                .thenWaitUntil(() -> {
                    assertGoesTo(helper, second[0], EAST_WATER);
                    helper.assertValueEqual(ticksToNextScan(second[0]), 1, "the ticks to its scan");
                })
                .thenExecute(() -> {
                    dry(blocks);
                    second[0].setLook(new Owner(Activity.CORE, Kind.OTHER), ofAnother);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(walkOf(second[0]) == null, "it still walks there");
                            helper.assertTrue(
                                    lookOf(second[0]) == ofAnother, "the look of another is gone");
                        })
                .thenSucceed();
    }

    /** It is in the feed rung for the meat, and its sensor remembers the feeder too. */
    public static void anAnimalInFeedForAnItemDoesNotEatFromAShutFeederInItsReach(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        BlockPos place = FAR_EAST.west(2);
        PlacedBlocks blocks = new PlacedBlocks(helper).feeder(FAR_EAST, Items.BEEF);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        ItemEntity[] meat = {lay(helper, Items.BEEF, place.west(8))};
        Dinosaur[] raptor = {needy(helper, type, HALF, FULL, place)};
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(
                            foodIn(helper, FAR_EAST), FULL_STACK, "the food in the shut feeder");
                    helper.assertTrue(meat[0].isRemoved(), "the meat is still there");
                })
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            foodIn(helper, FAR_EAST), FULL_STACK, "the food in the shut feeder");
                    assertRose(helper, hungerShare(raptor[0]), HALF);
                    // The control, with the lid open.
                    raptor[0].discard();
                    feederAt(helper, FAR_EAST).dispenseFood();
                    meat[0] = lay(helper, Items.BEEF, place.west(8));
                    raptor[0] = needy(helper, type, HALF, FULL, place);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                foodIn(helper, FAR_EAST) < FULL_STACK,
                                "it does not eat from the open feeder"))
                .thenExecute(() -> {
                    helper.assertTrue(meat[0].isAlive(), "it ate the meat first");
                    meat[0].discard();
                })
                .thenSucceed();
    }

    /**
     * Nothing else to eat is there, so the hungry raptor then looks for prey, as soon as it has
     * searched for a carcass.
     */
    public static void aLidThatShutsDuringAMealEndsTheMeal(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(FAR_EAST, Items.BEEF);
        Dinosaur raptor =
                needy(helper, EntityInit.VELOCIRAPTOR.get(), URGENT, FULL, FAR_EAST.west(2));
        int[] left = new int[1];
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(raptor.isEating(), "it does not eat"))
                .thenExecute(() -> {
                    assertInRung(helper, raptor, DinoActivity.FEED);
                    left[0] = foodIn(helper, FAR_EAST);
                    feederAt(helper, FAR_EAST).dispenseFood();
                })
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertFalse(
                                        raptor.isEating() || eats(raptor), "its meal goes on"))
                .thenExecuteAfter(
                        REFRESH_TICKS,
                        () ->
                                helper.assertTrue(
                                        raptor.activity() != DinoActivity.FEED,
                                        "it is still in the feed rung"))
                .thenExecuteFor(
                        ONE_MEAL_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        foodIn(helper, FAR_EAST), left[0], "the food in it"))
                .thenExecute(() -> assertInRung(helper, raptor, DinoActivity.HUNT))
                .thenSucceed();
    }

    /** A hungry Gallimimus on its way to wheat, which then comes to know an open feeder too. */
    private static final class ItemWalk {
        private final GameTestHelper helper;
        private final PlacedBlocks blocks;
        private final ItemEntity wheat;
        private final Dinosaur animal;

        ItemWalk(GameTestHelper helper, PlacedBlocks blocks) {
            this.helper = helper;
            this.blocks = blocks;
            this.wheat = lay(helper, Items.WHEAT, FAR_EAST);
            this.animal = needy(helper, EntityInit.GALLIMIMUS.get(), HALF, FULL, MIDDLE);
        }

        PlacedBlocks.Steps untilItKnowsTheFeederToo(PlacedBlocks.Steps steps) {
            return steps.thenWaitUntil(this::assertGoesToItsItem)
                    .thenExecute(() -> this.blocks.openFeeder(FAR_WEST, Items.WHEAT))
                    .thenWaitUntil(() -> {
                        assertKnowsFeeder(this.helper, this.animal);
                        this.helper.assertTrue(
                                ticksToNextScan(this.animal) > NO_SCAN_TICKS,
                                "its next scan is near");
                    })
                    .thenExecute(this::assertGoesToItsItem);
        }

        private void assertGoesToItsItem() {
            assertGoesTo(this.helper, this.animal, FAR_EAST);
            this.helper.assertTrue(
                    looksAt(this.helper, this.animal, FAR_EAST), "it does not look at its item");
        }

        private void assertHasLeftItsItem() {
            assertInRung(this.helper, this.animal, DinoActivity.FEED);
            this.helper.assertFalse(
                    goesTo(this.helper, this.animal, FAR_EAST), "it still goes to the item");
            this.helper.assertFalse(
                    looksAt(this.helper, this.animal, FAR_EAST), "it still looks at the item");
        }
    }

    /** The feed rung goes on for the feeder that it knows too. */
    private static void assertHasLeftItsWater(GameTestHelper helper, Dinosaur animal) {
        assertInRung(helper, animal, DinoActivity.FEED);
        helper.assertFalse(goesTo(helper, animal, EAST_WATER), "it still goes to the water");
        helper.assertFalse(looksAt(helper, animal, EAST_WATER), "it still looks at the water");
    }

    // A fight that cuts the way to food or water.

    /**
     * The water dries, and the sensor scans in the next tick, N. In N the raptor gets an enemy too.
     * The navigation has asked for a step to the water in N before both.
     */
    public static void waterThatDriesInTheTickInWhichAFightStartsLeavesNoStepTowardIt(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = placeWater(new PlacedBlocks(helper));
        CutWalk scene = new CutWalk(helper, FULL, EAST_WATER);
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    scene.assertHasWalked();
                    helper.assertValueEqual(
                            ticksToNextScan(scene.raptor), 1, "the ticks to its scan");
                })
                .thenExecute(() -> {
                    dry(blocks);
                    scene.fightStartsInTheNextTick(() -> {
                        helper.assertFalse(
                                knows(scene.raptor, MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                                "the scan keeps the water that dried");
                        helper.assertTrue(
                                walkOf(scene.raptor) == null, "the scan keeps the walk to it");
                    });
                })
                .thenExecuteAfter(1, scene::assertMadeNoStep)
                .thenSucceed();
    }

    /** The walk to water sets a new target in each tick of its way, also in the one of the cut. */
    public static void aFightThatStartsOnTheWalkToWaterEndsThatWalkWithItsOrderAndItsStep(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = placeWater(new PlacedBlocks(helper));
        CutWalk scene = new CutWalk(helper, FULL, EAST_WATER);
        blocks.startSequence()
                .thenWaitUntil(scene::assertHasWalked)
                .thenExecute(() -> {
                    WalkTarget last = walkOf(scene.raptor);
                    scene.fightStartsInTheNextTick(() -> {
                        assertGoesTo(helper, scene.raptor, EAST_WATER);
                        helper.assertFalse(
                                walkOf(scene.raptor) == last, "the walk did not set its target");
                    });
                })
                .thenExecuteAfter(1, scene::assertMadeNoStep)
                .thenSucceed();
    }

    /** It goes to its feeder, and the cow stands behind it. */
    public static void aRealFightThatCutsARealFeedWalkLeavesNoWalkToTheFeederAndTheChaseGoesOn(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(FAR_EAST, Items.BEEF);
        CutWalk scene = new CutWalk(helper, HALF, FAR_EAST);
        double[] away = new double[1];
        blocks.startSequence()
                .thenWaitUntil(scene::assertHasWalked)
                .thenExecute(() ->
                        scene.fightStartsInTheNextTick(
                                () -> assertGoesTo(helper, scene.raptor, FAR_EAST)))
                .thenExecuteAfter(
                        1,
                        () -> {
                            scene.assertMadeNoStep();
                            away[0] = scene.raptor.distanceTo(scene.cow);
                        })
                .thenExecuteFor(
                        CHASE_BEGINS_TICKS,
                        () ->
                                helper.assertFalse(
                                        goesTo(helper, scene.raptor, FAR_EAST),
                                        "it goes to its feeder"))
                .thenWaitUntil(() -> {
                    double blocksNearer = away[0] - scene.raptor.distanceTo(scene.cow);
                    helper.assertTrue(
                            blocksNearer >= WALKED_BLOCKS,
                            "it came only " + blocksNearer + " blocks nearer to its prey");
                })
                .thenExecute(() -> {
                    assertInRung(helper, scene.raptor, DinoActivity.FIGHT);
                    helper.assertTrue(
                            ChaseWalk.follows(scene.raptor, scene.cow), "its chase is over");
                })
                .thenSucceed();
    }

    /** A raptor on its way to food or water in the east, and a cow in the west. */
    private static final class CutWalk {
        /** A tick of the brake takes 0.039 blocks off a step. */
        private static final double BRAKE_BLOCKS = 0.02;

        private final GameTestHelper helper;
        private final SteppedRaptor raptor;
        private final Mob cow;
        private final BlockPos goal;
        private Vec3 last;
        private int walkedTicks;

        /** How far it came in the last tick, and in the one before. */
        private double blocks;

        private double blocksBefore;

        /** One that is thirsty, and hungry too with a low hunger bar. */
        CutWalk(GameTestHelper helper, float hunger, BlockPos goal) {
            this.helper = helper;
            this.goal = goal;
            this.raptor =
                    SteppedRaptor.spawn(
                            helper, bars(hunger, goal.equals(EAST_WATER) ? HALF : FULL), MIDDLE);
            BabyGameTests.stopStrolls(this.raptor);
            this.cow = spawnStill(helper, EntityTypes.COW, CUT_COW);
            this.last = this.raptor.position();
            helper.onEachTick(this::watch);
        }

        /** One tick, after the tick of the animal. */
        private void watch() {
            Vec3 now = this.raptor.position();
            this.blocksBefore = this.blocks;
            this.blocks = now.subtract(this.last).horizontalDistance();
            this.last = now;
            boolean walks =
                    goesTo(this.helper, this.raptor, this.goal)
                            && this.raptor.ownMoveControl().isWalking();
            this.walkedTicks = walks ? this.walkedTicks + 1 : 0;
        }

        private void assertHasWalked() {
            this.helper.assertTrue(
                    this.walkedTicks >= DrinkGameTests.WALKED_TICKS,
                    "it has walked for only " + this.walkedTicks + " ticks");
        }

        /**
         * Gives it the cow as its enemy in the next tick: the step to its goal was asked for, its
         * behaviours have run, and the brain is about to pick its rung.
         *
         * @param beforeThePick checks what its behaviours left in that tick
         */
        private void fightStartsInTheNextTick(Runnable beforeThePick) {
            this.raptor.inNextTick(
                    At.PICK,
                    () -> {
                        assertInRung(this.helper, this.raptor, DinoActivity.FEED);
                        beforeThePick.run();
                        BrainUtil.setTargetOfEntity(this.raptor, this.cow);
                    });
            this.raptor.inNextTick(
                    At.MOVE,
                    () -> {
                        assertInRung(this.helper, this.raptor, DinoActivity.FIGHT);
                        this.helper.assertTrue(
                                walkOf(this.raptor) == null, "it keeps its walk to its goal");
                        this.helper.assertFalse(
                                this.raptor.orderProgress().isRunning(), "its order goes on");
                        this.helper.assertTrue(
                                this.raptor.getNavigation().getPath() == null,
                                "it still has its path");
                    });
        }

        private void assertMadeNoStep() {
            this.raptor.assertSteps(this.helper);
            this.helper.assertFalse(
                    this.raptor.ownMoveControl().isWalking(), "it makes the step to its goal");
            this.helper.assertTrue(
                    this.blocks <= this.blocksBefore - BRAKE_BLOCKS,
                    "it does not brake: %.3f blocks after %.3f"
                            .formatted(this.blocks, this.blocksBefore));
        }
    }

    // Its meal, and the way from one to the next.

    /** From the start of its walk to the end of its meal. */
    public static void anAnimalThatWalksToItsFeederAndEatsShowsTheByteFeed(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(FAR_EAST, Items.BEEF);
        Dinosaur raptor = needy(helper, EntityInit.VELOCIRAPTOR.get(), HALF, FULL, MIDDLE);
        boolean[] began = new boolean[1];
        helper.onEachTick(() -> {
            began[0] |= goesTo(helper, raptor, FAR_EAST);
            if (began[0] && (DinoNeedsUtils.isHungry(raptor) || eats(raptor))) {
                helper.assertValueEqual(
                        raptor.getEntityData().get(Dinosaur.ACTIVITY),
                        DinoActivity.FEED.id(),
                        "the byte of an animal that feeds");
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                began[0] && !DinoNeedsUtils.isHungry(raptor) && !eats(raptor),
                                "it is not done with its meal"))
                .thenExecute(() ->
                        helper.assertTrue(
                                foodIn(helper, FAR_EAST) < FULL_STACK, "it ate from no feeder"))
                .thenExecuteAfter(
                        REFRESH_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        raptor.getEntityData().get(Dinosaur.ACTIVITY),
                                        DinoActivity.IDLE.id(),
                                        "the byte after its meal"))
                .thenSucceed();
    }

    /**
     * After a mouthful of wheat the animal keeps its place for 40 ticks. Its walk to the feeder
     * begins in that time, and nothing of the wait takes it away: it is 9 blocks long.
     */
    public static void aHungryAnimalGoesFromItsMouthfulToAStockedFeederWithoutABreak(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor();
        ItemEntity wheat = lay(helper, Items.WHEAT, MIDDLE.east(2));
        Dinosaur animal = needy(helper, EntityInit.GALLIMIMUS.get(), URGENT, FULL, MIDDLE);
        long[] endedAt = new long[1];
        WalkTarget[] walk = new WalkTarget[1];
        helper.onEachTick(() -> {
            BlockPos feeder = helper.absolutePos(FAR_EAST);
            if (walk[0] != null && !EatFromMeatFeeder.inReach(animal, feeder)) {
                helper.assertTrue(
                        walkOf(animal) == walk[0], "its walk to the feeder is " + walkOf(animal));
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(animal.isEating(), "it eats no wheat"))
                .thenExecute(() -> blocks.openFeeder(FAR_EAST, Items.WHEAT))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                wheat.isRemoved() && !eats(animal), "its mouthful is not over"))
                .thenExecute(() -> {
                    helper.assertTrue(DinoNeedsUtils.isHungry(animal), "one wheat is enough");
                    endedAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertGoesTo(helper, animal, FAR_EAST))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - endedAt[0];
                    helper.assertTrue(ticks <= REFRESH_TICKS, "it goes only after " + ticks);
                    walk[0] = walkOf(animal);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                foodIn(helper, FAR_EAST) < FULL_STACK, "it eats at no feeder"))
                .thenExecute(() -> {
                    // 65 ticks for the way at a stroll, and one round of 60 ticks with its bite.
                    long ticks = helper.getTick() - endedAt[0];
                    helper.assertTrue(ticks <= 200, "its next bite came after " + ticks);
                })
                .thenSucceed();
    }

    // An animal that is down.

    /** The control is {@link #wakesGetsUpAndEatsBelow25Percent}. */
    public static void aSleeperAt60PercentHungerBesideItsFeederSleepsOn(GameTestHelper helper) {
        PlacedBlocks blocks = prepareForSleep(helper);
        Dinosaur raptor = needy(helper, EntityInit.VELOCIRAPTOR.get(), FULL, FULL, MIDDLE);
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not sleep"))
                .thenExecute(() -> setHunger(raptor, 60))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(DinoNeedsUtils.isHungry(raptor), "it is not hungry");
                            assertKnowsFeeder(helper, raptor);
                        })
                .thenExecuteFor(
                        SLEEP_ON_TICKS,
                        () -> {
                            helper.assertTrue(raptor.isResting(), "it woke up");
                            assertInRung(helper, raptor, DinoActivity.REST);
                        })
                .thenSucceed();
    }

    /**
     * Its environment sets {@code needs.band.hunger.urgent} to 0.5. With the default of 0.25 it
     * sleeps on, as at 60 percent ({@link #aSleeperAt60PercentHungerBesideItsFeederSleepsOn}). It
     * is not tired, and its bar is not full either, so its rest would go on for some seconds.
     */
    public static void aSleeperAt40PercentHungerGetsUpWhenTheConfigCallsThatUrgent(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(NEAR_FEEDER, Items.BEEF);
        Dinosaur raptor =
                BabyGameTests.awake(
                        helper, EntityInit.VELOCIRAPTOR.get(), 1, Vec3.atBottomCenterOf(MIDDLE));
        BabyGameTests.stopStrolls(raptor);
        long[] hungryAt = new long[1];
        blocks.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            setStamina(raptor, 60);
                            BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_TIRED.get(), true);
                        })
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not rest"))
                .thenExecute(() -> {
                    assertInRung(helper, raptor, DinoActivity.REST);
                    assertKnowsFeeder(helper, raptor);
                    setHunger(raptor, 40);
                    hungryAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(raptor.isRising(), "it does not get up"))
                .thenExecute(() -> {
                    assertInRung(helper, raptor, DinoActivity.FEED);
                    long ticks = helper.getTick() - hungryAt[0];
                    helper.assertTrue(
                            ticks <= REFRESH_TICKS + CUT_TICKS, "it woke only after " + ticks);
                })
                .thenSucceed();
    }

    /** It stays where it lies, with no path, until its get-up has ended. */
    public static void wakesGetsUpAndEatsBelow25Percent(GameTestHelper helper) {
        PlacedBlocks blocks = prepareForSleep(helper);
        Dinosaur raptor = needy(helper, EntityInit.VELOCIRAPTOR.get(), FULL, FULL, MIDDLE);
        Lying lying = new Lying(helper, raptor);
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not sleep"))
                .thenExecute(() -> setHunger(raptor, URGENT))
                .thenWaitUntil(() -> helper.assertTrue(raptor.isRising(), "it does not wake up"))
                .thenExecute(() -> assertInRung(helper, raptor, DinoActivity.FEED))
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(raptor), "it is still down"))
                .thenExecute(() -> lying.assertRoseOnceForItsWholeTime())
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                foodIn(helper, NEAR_FEEDER) < FULL_STACK, "it eats at no feeder"))
                .thenExecute(() -> assertRose(helper, hungerShare(raptor), URGENT))
                .thenSucceed();
    }

    /**
     * Its stamina comes back by 10 points of 149 in each second of its rest: from 30 percent to 37,
     * which the test makes 39, and then over the line of 40. The second raptor has 45 percent, and
     * only the memory says that it is tired.
     */
    public static void aSleeperThatIsUrgentAndWornOutRestsOnUntilItsStaminaIsAtTheLine(
            GameTestHelper helper) {
        PlacedBlocks blocks = prepareForSleep(helper);
        Dinosaur worn = needy(helper, EntityInit.VELOCIRAPTOR.get(), FULL, FULL, MIDDLE);
        Dinosaur[] rested = new Dinosaur[1];
        long[] hungryAt = new long[1];
        boolean[] isWorn = new boolean[1];
        helper.onEachTick(() -> {
            if (isWorn[0] && DinoNeedsUtils.isTired(worn)) {
                helper.assertTrue(
                        worn.isResting(), "it gets up with the stamina " + staminaShare(worn));
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(worn.isResting(), "it does not sleep"))
                .thenExecute(() -> {
                    setStamina(worn, 30);
                    setHunger(worn, URGENT);
                    isWorn[0] = true;
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(staminaShare(worn) > 0.35, "it gets no stamina back"))
                .thenExecute(() -> {
                    setStamina(worn, 39);
                    helper.assertTrue(DinoNeedsUtils.isTired(worn), "39 percent is enough");
                })
                .thenWaitUntil(() -> helper.assertTrue(worn.isRising(), "it does not wake up"))
                .thenExecute(() -> {
                    helper.assertFalse(DinoNeedsUtils.isTired(worn), "it gets up tired");
                    helper.assertTrue(staminaShare(worn) < 0.6, "it rested too long");
                    // Its way to the feeder can make it tired again.
                    isWorn[0] = false;
                })
                .thenWaitUntil(() -> assertRose(helper, hungerShare(worn), URGENT))
                .thenExecute(() -> {
                    worn.discard();
                    rested[0] = needy(helper, EntityInit.VELOCIRAPTOR.get(), FULL, FULL, MIDDLE);
                })
                .thenWaitUntil(() -> helper.assertTrue(rested[0].isResting(), "it does not sleep"))
                .thenExecute(() -> {
                    setStamina(rested[0], 45);
                    BrainUtil.setMemory(rested[0], MemoryModuleTypeInit.IS_TIRED.get(), true);
                    setHunger(rested[0], URGENT);
                    hungryAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(rested[0].isRising(), "it does not wake up"))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - hungryAt[0];
                    helper.assertTrue(
                            ticks <= REFRESH_TICKS + CUT_TICKS, "it woke only after " + ticks);
                })
                .thenSucceed();
    }

    /**
     * Each case has a raptor of its own, tired from its first tick on, 6 blocks from the source.
     */
    public static void aStandingTiredUrgentAnimalThatKnowsWaterGoesAndDrinks(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper);
        BlockPos source = MIDDLE.east(6);
        Dinosaur[] raptor = new Dinosaur[1];
        helper.onEachTick(() -> {
            if (raptor[0] != null) {
                helper.assertFalse(Rest.isDown(raptor[0]), "it lies down beside what it needs");
            }
        });
        PlacedBlocks.Steps steps = blocks.startSequence();
        goesTired(
                helper,
                steps,
                raptor,
                bars(FULL, URGENT),
                () -> blocks.water(source.getX(), source.getZ()),
                LadderGameTests::thirstShare);
        goesTired(
                helper,
                steps,
                raptor,
                bars(URGENT, FULL),
                () -> {
                    blocks.fill(source.below(), source.below(), Blocks.STONE);
                    CarcassChoiceGameTests.carcassAt(helper, source);
                },
                LadderGameTests::hungerShare);
        goesTired(
                helper,
                steps,
                raptor,
                bars(URGENT, FULL),
                () -> {
                    CarcassGameTests.clear(helper);
                    blocks.openFeeder(source, Items.BEEF);
                },
                LadderGameTests::hungerShare);
        steps.thenSucceed();
    }

    private static void goesTired(
            GameTestHelper helper,
            PlacedBlocks.Steps steps,
            Dinosaur[] raptor,
            CompoundTag saved,
            Runnable placeSource,
            ToDoubleFunction<Dinosaur> need) {
        steps.thenExecute(
                        () -> {
                            placeSource.run();
                            raptor[0] = tiredRaptor(helper, saved);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                knows(raptor[0], MemoryModuleTypeInit.IS_TIRED.get())
                                        && raptor[0].activity() == DinoActivity.FEED,
                                "it is not both tired and in feed"))
                .thenWaitUntil(() -> assertRose(helper, need.applyAsDouble(raptor[0]), URGENT))
                .thenExecute(() -> {
                    raptor[0].discard();
                    raptor[0] = null;
                });
    }

    /** Its lie-down lasts longer than the 10 ticks after which the avoid cuts it. */
    public static void anAnimalCutWhileItLiesDownGetsUpOnceAndHasNoSittingMemoryLeft(
            GameTestHelper helper) {
        isCutAndGetsUpOnce(
                helper,
                raptor ->
                        knows(raptor, MemoryModuleTypeInit.IS_SITTING.get()) && raptor.isSitting());
    }

    /** The same for one that lies and rests. */
    public static void cutInTheMiddleOfItsRest(GameTestHelper helper) {
        isCutAndGetsUpOnce(helper, Dinosaur::isResting);
    }

    /**
     * A tired raptor, and a test avoid that gets due 10 ticks after it is as the test wants it. The
     * avoid lasts, so no other rest can come.
     */
    private static void isCutAndGetsUpOnce(GameTestHelper helper, Predicate<Dinosaur> isReady) {
        SteppedRaptor.prepare(helper);
        TestRungs.Rungs rungs = TestRungs.besideTheRealOnes();
        rungs.putRecorder(DinoActivity.AVOID);
        TestRungs raptor = rungs.spawn(helper, MIDDLE);
        BabyGameTests.stopStrolls(raptor);
        Lying lying = new Lying(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            setStamina(raptor, 30);
                            BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_TIRED.get(), true);
                        })
                .thenWaitUntil(() -> helper.assertTrue(isReady.test(raptor), "it is not down yet"))
                .thenExecuteAfter(
                        RUN_TICKS,
                        () -> {
                            helper.assertTrue(isReady.test(raptor), "it is no longer so");
                            raptor.open(DinoActivity.AVOID);
                        })
                .thenExecuteAfter(
                        CUT_TICKS,
                        () -> {
                            assertInRung(helper, raptor, DinoActivity.AVOID);
                            helper.assertTrue(raptor.isRising(), "it does not get up");
                            helper.assertFalse(
                                    raptor.isSitting() || raptor.isResting(),
                                    "it keeps a pose of its rest");
                            helper.assertFalse(
                                    knows(raptor, MemoryModuleTypeInit.IS_SITTING.get()),
                                    "its brain still sits");
                            helper.assertFalse(
                                    knows(raptor, MemoryModuleTypeInit.IS_RESTING.get()),
                                    "its brain still rests");
                        })
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(raptor), "it is still down"))
                .thenExecuteFor(
                        2 * RUN_TICKS,
                        () -> helper.assertFalse(Rest.isDown(raptor), "it is down again"))
                .thenExecute(lying::assertRoseOnceForItsWholeTime)
                .thenSucceed();
    }

    /** Watches an animal from its lie-down to the end of its get-up. */
    static final class Lying {
        /** A model with no clip for it gets up in 69 ticks; the first of them has no pose yet. */
        private static final int LEAST_RISE_TICKS = 65;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private @Nullable Vec3 place;
        private int rises;
        private int riseTicks;
        private boolean wasRising;

        Lying(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            this.animal = animal;
            helper.onEachTick(this::watch);
        }

        private void watch() {
            boolean isRising = this.animal.isRising();
            this.rises += isRising && !this.wasRising ? 1 : 0;
            this.riseTicks += isRising ? 1 : 0;
            this.wasRising = isRising;
            if (!Rest.isDown(this.animal)) {
                this.place = null;
                return;
            }
            Vec3 now = this.animal.position();
            if (this.place == null) {
                this.place = now;
            }
            this.helper.assertTrue(
                    now.closerThan(this.place, LYING_BLOCKS), "it leaves its place while it lies");
            this.helper.assertTrue(
                    this.animal.getNavigation().getPath() == null, "it has a path while it lies");
        }

        void assertRoseOnceForItsWholeTime() {
            this.helper.assertValueEqual(this.rises, 1, "how often it got up");
            this.helper.assertTrue(
                    this.riseTicks >= LEAST_RISE_TICKS, "it got up in " + this.riseTicks);
        }
    }

    /** The midday sleep of a Velociraptor, and an open feeder beside the one that sleeps. */
    private static PlacedBlocks prepareForSleep(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        helper.setTime(SLEEP_TIME);
        return new PlacedBlocks(helper).openFeeder(NEAR_FEEDER, Items.BEEF);
    }

    // What an animal has, knows and does.

    /**
     * Save data with these bars, in percent. No hunger and no thirst time is left in its day, so
     * the bars change only by a meal or a drink.
     */
    static CompoundTag bars(float hunger, float thirst) {
        CompoundTag needs = DrinkGameTests.savedNeeds(thirst);
        needs.putFloat(MealGameTests.HUNGER_BAR_KEY, hunger);
        return needs;
    }

    /** Loads an adult with these bars, in percent. It looks east and takes no strolls. */
    static Dinosaur needy(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            float hunger,
            float thirst,
            BlockPos pos) {
        Dinosaur animal = WalkScenes.loadDinosaur(helper, type, bars(hunger, thirst), pos);
        WalkScenes.face(animal, Direction.EAST.toYRot());
        BabyGameTests.stopStrolls(animal);
        return animal;
    }

    /** Loads an adult in the middle of the arena that is tired from its first tick on. */
    static Dinosaur tiredRaptor(GameTestHelper helper, CompoundTag bars) {
        bars.putFloat(STAMINA_BAR_KEY, TIRED_STAMINA);
        Dinosaur raptor =
                WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(), bars, MIDDLE);
        WalkScenes.face(raptor, Direction.EAST.toYRot());
        return raptor;
    }

    private static SteppedRaptor thirstyRaptor(GameTestHelper helper) {
        SteppedRaptor raptor = SteppedRaptor.spawn(helper, bars(FULL, HALF), MIDDLE);
        BabyGameTests.stopStrolls(raptor);
        return raptor;
    }

    static void setHunger(Dinosaur animal, float percent) {
        DinoNeedsUtils.setCurrentHunger(
                animal, percent / 100 * DinoNeedsUtils.getMaxHunger(animal));
    }

    static void setStamina(Dinosaur animal, float percent) {
        DinoNeedsUtils.setCurrentStamina(
                animal, percent / 100 * DinoNeedsUtils.getMaxStamina(animal));
    }

    static double hungerShare(Dinosaur animal) {
        return DinoNeedsUtils.getCurrentHunger(animal) / DinoNeedsUtils.getMaxHunger(animal);
    }

    private static double thirstShare(Dinosaur animal) {
        return DinoNeedsUtils.getCurrentThirst(animal) / DinoNeedsUtils.getMaxThirst(animal);
    }

    static double staminaShare(Dinosaur animal) {
        return DinoNeedsUtils.getCurrentStamina(animal) / DinoNeedsUtils.getMaxStamina(animal);
    }

    /** A bar that began at so many percent is higher now, by more than an error of rounding. */
    static void assertRose(GameTestHelper helper, double share, float fromPercent) {
        helper.assertTrue(share > fromPercent / 100 + 0.01, "its bar is at " + share);
    }

    private static ItemEntity lay(GameTestHelper helper, Item item, BlockPos pos) {
        ItemEntity laid = helper.spawnItem(item, Vec3.atBottomCenterOf(pos));
        laid.setDeltaMovement(Vec3.ZERO);
        return laid;
    }

    private static PlacedBlocks placeWater(PlacedBlocks blocks) {
        return blocks.water(EAST_WATER.getX(), EAST_WATER.getZ());
    }

    private static void dry(PlacedBlocks blocks) {
        blocks.fill(EAST_WATER, EAST_WATER, Blocks.AIR);
    }

    static DinosaurFeederBlockEntity feederAt(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, DinosaurFeederBlockEntity.class);
    }

    static int foodIn(GameTestHelper helper, BlockPos pos) {
        return feederAt(helper, pos).getItem(0).getCount();
    }

    /** The ticks to the next scan of its sensors for water, feeders and items. */
    private static int ticksToNextScan(Dinosaur animal) {
        return SensorSpread.ticksToNextScan(
                animal.level().getGameTime(), animal.getId(), SCAN_TICKS);
    }

    static boolean knows(Dinosaur animal, MemoryModuleType<?> memory) {
        return BrainUtil.hasMemory(animal, memory);
    }

    /** From the moment at which it stops for its food. */
    static boolean eats(Dinosaur animal) {
        return knows(animal, MemoryModuleTypeInit.IS_EATING.get());
    }

    private static void assertKnowsWater(GameTestHelper helper, Dinosaur animal) {
        BlockPos water = BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        helper.assertTrue(
                helper.absolutePos(EAST_WATER).equals(water), "it knows the water " + water);
    }

    static void assertKnowsFeeder(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(
                knows(animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get()), "it knows no feeder");
    }

    /** Whether its walk is one of the feed rung to food or water. */
    static boolean isNeedWalk(Dinosaur animal) {
        WalkTarget walk = walkOf(animal);
        Owner walker = walk == null ? null : animal.ledger().ownerOf(Slot.WALK, walk);
        return walker != null
                && walker.kind() == Kind.NEED_WALK
                && walker.home().equals(DinoActivity.FEED.activity());
    }

    /**
     * Whether it walks to the food or the water at a place. The walk to a feeder ends beside it.
     */
    private static boolean goesTo(GameTestHelper helper, Dinosaur animal, BlockPos source) {
        return isNeedWalk(animal)
                && walkOf(animal)
                                .getTarget()
                                .currentBlockPosition()
                                .distManhattan(helper.absolutePos(source))
                        <= 1;
    }

    static void assertGoesTo(GameTestHelper helper, Dinosaur animal, BlockPos source) {
        helper.assertTrue(
                goesTo(helper, animal, source),
                "it does not go to " + source + ", its walk is " + walkOf(animal));
    }

    private static @Nullable PositionTracker lookOf(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET);
    }

    private static boolean looksAt(GameTestHelper helper, Dinosaur animal, BlockPos place) {
        PositionTracker look = lookOf(animal);
        return look != null
                && look.currentBlockPosition().distManhattan(helper.absolutePos(place)) <= 1;
    }

    // Animals.

    /** An animal with a recorder in some of its rungs, and the one that it fights. */
    private static final class RecordedAnimal {
        private final GameTestHelper helper;
        private final @Nullable Mob prey;
        private final Map<DinoActivity, Recorder> recorders = new EnumMap<>(DinoActivity.class);
        private final TestRungs animal;

        RecordedAnimal(
                GameTestHelper helper, @Nullable Mob prey, BlockPos pos, List<DinoActivity> rungs) {
            this(helper, prey, pos, rungs, _ -> {});
        }

        /**
         * Spawns one.
         *
         * @param more puts more behaviours into its rungs
         */
        RecordedAnimal(
                GameTestHelper helper,
                @Nullable Mob prey,
                BlockPos pos,
                List<DinoActivity> rungs,
                Consumer<TestRungs.Rungs> more) {
            this.helper = helper;
            this.prey = prey;
            TestRungs.Rungs filled = TestRungs.withNothingElse();
            for (DinoActivity rung : rungs) {
                this.recorders.put(rung, filled.putRecorder(rung));
            }
            more.accept(filled);
            this.animal = filled.spawn(helper, pos);
        }

        Recorder in(DinoActivity rung) {
            return this.recorders.get(rung);
        }

        /** Makes a rung due from the next brain tick on. The idle rung is due already. */
        void makeDue(DinoActivity rung) {
            if (rung == DinoActivity.FIGHT) {
                BrainUtil.setTargetOfEntity(this.animal, this.prey);
            } else if (rung != DinoActivity.IDLE) {
                this.animal.open(rung);
            }
        }

        void endDue(DinoActivity rung) {
            if (rung == DinoActivity.FIGHT) {
                BrainUtil.setTargetOfEntity(this.animal, null);
            } else {
                this.animal.shut(rung);
            }
        }

        void assertInRung(DinoActivity rung) {
            LadderGameTests.assertInRung(this.helper, this.animal, rung);
        }

        /** The brain is in this rung, and the clients have heard so after so many changes. */
        void assertShows(DinoActivity rung, int writes) {
            this.assertInRung(rung);
            this.helper.assertValueEqual(
                    this.animal.getEntityData().get(Dinosaur.ACTIVITY),
                    rung.id(),
                    "the byte of an animal in " + rung);
            this.helper.assertValueEqual(
                    this.animal.activityWrites(), writes, "its writes up to " + rung);
        }
    }

    static void assertInRung(GameTestHelper helper, Dinosaur animal, DinoActivity rung) {
        helper.assertValueEqual(animal.activity(), rung, "the rung of the animal");
        helper.assertTrue(
                animal.getBrain().isActive(rung.activity()), "its brain does not run " + rung);
    }

    static Mob spawnStill(GameTestHelper helper, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = helper.spawnWithNoFreeWill(type, pos);
        mob.setNoAi(true);
        return mob;
    }
}
