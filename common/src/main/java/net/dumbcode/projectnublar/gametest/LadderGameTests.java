package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SoloHuntRoamBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SoloHuntingBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.SetHunting;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.At;
import net.dumbcode.projectnublar.gametest.TestRungs.Recorder;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.FirstApplicableBehaviour;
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
            this.sheep.addEffect(
                    new MobEffectInstance(
                            MobEffects.RESISTANCE,
                            MobEffectInstance.INFINITE_DURATION,
                            PREY_RESISTANCE));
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

    private static @Nullable WalkTarget walkOf(Dinosaur animal) {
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

    private static void assertInRung(GameTestHelper helper, Dinosaur animal, DinoActivity rung) {
        helper.assertValueEqual(animal.activity(), rung, "the rung of the animal");
        helper.assertTrue(
                animal.getBrain().isActive(rung.activity()), "its brain does not run " + rung);
    }

    private static Mob spawnStill(
            GameTestHelper helper, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = helper.spawnWithNoFreeWill(type, pos);
        mob.setNoAi(true);
        return mob;
    }
}
