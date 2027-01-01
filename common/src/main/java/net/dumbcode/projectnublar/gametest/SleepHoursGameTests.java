package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.ActivityWindow;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SleepWindow;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;

/**
 * GameTests of the sleep hours of one animal (F2.3): its own offset, the nap of a baby, the
 * nocturnal gene, a flipped day and night, and a reload. {@code SleepHoursTest} holds the numbers.
 * Run a test with {@code /test run projectnublar:<name>}, where the name is the method name in
 * lower case.
 *
 * <p>The animals are Triceratops, whose species sleeps from 16,000 to 24,000. They take no strolls.
 * The GameTest server gives each new animal the offset 0 ({@link GameTestInit#onServerStarted}).
 * The tests of the offset have the 500 of a normal world in their environment.
 */
public final class SleepHoursGameTests {
    private static final String SLEEP_OFFSET_KEY = "sleep_offset";
    private static final String THIRST_TIMES_KEY = "thirst_times";
    private static final String OFFSET_MAX_KEY = "sleep.offset_max_ticks";
    private static final int OFFSET_MAX_TICKS = 500;

    /** The first tick of a day on which the animals of {@link LadderGameTests#bars} get no need. */
    private static final long DAWN = DrinkGameTests.MORNING - 1000;

    private static final int BEDTIME = 16_000;

    /** An animal that stands is down so many ticks after its bedtime at the latest. */
    private static final int LATE_TICKS = 10;

    /** How long before a bedtime a test begins: the animals have to stay up in that time. */
    private static final int BEFORE_BED_TICKS = 40;

    /** A test watches the other animal so long. */
    private static final int WATCH_TICKS = 100;

    private static final int NAP_START = 4500;
    private static final int NAP_END = 7500;

    /** From a reload to the next refresh of the gates, and one tick more for the order of both. */
    private static final int REFRESH_TICKS = 2;

    private static final int NEW_ANIMALS = 20;

    private static final BlockPos NORTH = new BlockPos(8, WalkScenes.FLOOR_Y, 6);
    private static final BlockPos SOUTH = new BlockPos(8, WalkScenes.FLOOR_Y, 18);

    private SleepHoursGameTests() {
        throw new AssertionError("No SleepHoursGameTests instances");
    }

    // The offset.

    /** Each one lies down at its own bedtime, which the clock reaches tick by tick. */
    public static void twoAdultsWithOffsetsMinus400AndPlus400LieDown800TicksApart(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DAWN + BEDTIME - 400 - BEFORE_BED_TICKS);
        LieDown early = new LieDown(helper, withOffset(helper, -400, NORTH));
        LieDown late = new LieDown(helper, withOffset(helper, 400, SOUTH));
        helper.startSequence()
                .thenWaitUntil(late::assertDown)
                .thenExecute(() -> {
                    early.assertLayDownAt(BEDTIME - 400);
                    late.assertLayDownAt(BEDTIME + 400);
                    long apart = late.time() - early.time();
                    helper.assertTrue(
                            Math.abs(apart - 800) <= LATE_TICKS,
                            "they lie down " + apart + " ticks apart");
                })
                .thenSucceed();
    }

    /**
     * The first save of a new animal draws the offset. The animal that is loaded from it has the
     * same one, also some ticks later. Under a smaller maximum it reads that maximum, and its save
     * keeps what was drawn.
     */
    public static void theOffsetIsInASaveThatIsMadeBeforeTheFirstTickAndComesBackEqual(
            GameTestHelper helper) {
        helper.assertValueEqual(
                NublarConfig.species().sleepOffsetMaxTicks(), OFFSET_MAX_TICKS, "the maximum");
        Dinosaur fresh = GrowthGameTests.create(helper, EntityInit.TRICERATOPS.get());
        fresh.getRandom().setSeed(1);

        CompoundTag saved = GrowthGameTests.save(helper, fresh);
        int offset = savedOffset(helper, saved);
        helper.assertTrue(offset != 0, "the seed gives the offset 0: take another one");
        helper.assertValueEqual(fresh.sleepOffset(), offset, "the offset after the save");

        Dinosaur loaded =
                WalkScenes.loadDinosaur(
                        helper, EntityInit.TRICERATOPS.get(), saved, LadderGameTests.MIDDLE);
        helper.assertValueEqual(loaded.sleepOffset(), offset, "the offset after the load");
        Dinosaur far = withOffset(helper, 400, NORTH);
        withMaximum(
                helper,
                100,
                () -> {
                    helper.assertValueEqual(far.sleepOffset(), 100, "400 under a maximum of 100");
                    helper.assertValueEqual(
                            savedOffset(helper, GrowthGameTests.save(helper, far)),
                            400,
                            "its save");
                });
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    savedOffset(helper, GrowthGameTests.save(helper, loaded)),
                                    offset,
                                    "the offset in the save after its first ticks");
                            helper.assertValueEqual(
                                    far.sleepOffset(), 400, "under the maximum of before");
                        })
                .thenSucceed();
    }

    /**
     * Twenty animals that only {@code helper.spawn} makes, as in many other tests, have the offset
     * 0. With the maximum of a normal world the same spawn gives offsets inside it, and each is in
     * the save of its animal.
     */
    public static void onTheGameTestServerEveryNewAnimalHasTheOffset0(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        for (Dinosaur animal : spawnNew(helper)) {
            helper.assertValueEqual(animal.sleepOffset(), 0, "the offset of a new animal");
            animal.discard();
        }
        withMaximum(
                helper,
                OFFSET_MAX_TICKS,
                () -> {
                    Set<Integer> offsets = new HashSet<>();
                    for (Dinosaur animal : spawnNew(helper)) {
                        int offset = savedOffset(helper, GrowthGameTests.save(helper, animal));
                        helper.assertValueEqual(animal.sleepOffset(), offset, "the saved offset");
                        helper.assertTrue(
                                Math.abs(offset) <= OFFSET_MAX_TICKS,
                                "the offset " + offset + " is wide");
                        offsets.add(offset);
                        animal.discard();
                    }
                    helper.assertTrue(
                            offsets.size() > NEW_ANIMALS / 2, "the offsets are " + offsets);
                });
        helper.succeed();
    }

    /** Each has a random source of its own seed, so the offsets are the same in every run. */
    private static List<Dinosaur> spawnNew(GameTestHelper helper) {
        List<Dinosaur> animals = new ArrayList<>(NEW_ANIMALS);
        for (int i = 0; i < NEW_ANIMALS; i++) {
            Dinosaur animal = helper.spawn(EntityInit.VELOCIRAPTOR.get(), LadderGameTests.MIDDLE);
            animal.getRandom().setSeed(i);
            animals.add(animal);
        }
        return animals;
    }

    /** Runs a step with another {@code sleep.offset_max_ticks}. */
    private static void withMaximum(GameTestHelper helper, int ticks, Runnable step) {
        var maximum = new ServerConfigTestEnvironment(OFFSET_MAX_KEY, Integer.toString(ticks));
        Object before = maximum.setup(helper.getLevel());
        try {
            step.run();
        } finally {
            maximum.teardown(helper.getLevel(), before);
        }
    }

    private static int savedOffset(GameTestHelper helper, CompoundTag saved) {
        helper.assertTrue(saved.contains(SLEEP_OFFSET_KEY), "no offset in the save");
        return saved.getIntOr(SLEEP_OFFSET_KEY, 0);
    }

    // The age.

    /**
     * The calf stands beside its parent until 4,500, naps while the parent stays up, and gets up at
     * 7,500. When it is no baby any more its parent's sleep hours are its own.
     */
    public static void aBabyNapsAtMiddayAndAnAdultBesideItDoesNot(GameTestHelper helper) {
        // Time enough for the calf to go to its place beside the adult.
        HuntRungGameTests.prepare(helper, DAWN + NAP_START - 2 * WATCH_TICKS);
        Dinosaur adult = genomeAnimal(helper, genome(), 1, NORTH);
        Dinosaur calf = genomeAnimal(helper, genome(), 0.1, NORTH.south(5));
        LieDown nap = new LieDown(helper, calf);
        helper.onEachTick(() -> helper.assertFalse(Rest.isDown(adult), "the adult lies down"));
        helper.startSequence()
                .thenWaitUntil(nap::assertDown)
                .thenExecute(() -> {
                    helper.assertTrue(calf.isDinoBaby(), "it is no baby");
                    nap.assertLayDownAt(NAP_START);
                })
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, calf))
                .thenExecute(() -> helper.setTime(DAWN + NAP_END - WATCH_TICKS))
                .thenExecuteFor(
                        WATCH_TICKS - LATE_TICKS,
                        () -> HuntRungGameTests.assertSleeps(helper, calf))
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(calf), "it naps on"))
                .thenExecute(() -> {
                    helper.assertTrue(clock(helper) >= DAWN + NAP_END, "it got up early");
                    calf.setGrowthFraction(1);
                    helper.assertValueEqual(
                            calf.sleepWindows(),
                            adult.sleepWindows(),
                            "the windows of a grown one");
                })
                .thenSucceed();
    }

    // The genome.

    /**
     * Two animals differ only in an edit of +25 % on the nocturnal gene. The edited one goes to bed
     * an hour later and sleeps an hour longer into the morning. Without the edit it gets up at
     * once.
     */
    public static void aNocturnalEditOfPlus25PercentGoesToBedAndGetsUpAnHourLater(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DAWN + BEDTIME - BEFORE_BED_TICKS);
        DinoData edited = genome();
        edited.setGeneValue(GeneInit.NOCTURNAL.get(), 25);
        Dinosaur plain = genomeAnimal(helper, genome(), 1, NORTH);
        Dinosaur late = genomeAnimal(helper, edited, 1, SOUTH);
        LieDown plainBed = new LieDown(helper, plain);
        LieDown lateBed = new LieDown(helper, late);
        helper.startSequence()
                .thenWaitUntil(plainBed::assertDown)
                .thenExecute(() -> plainBed.assertLayDownAt(BEDTIME))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> helper.assertFalse(Rest.isDown(late), "the edited one lies down too"))
                .thenExecute(() -> helper.setTime(DAWN + BEDTIME + 1000 - BEFORE_BED_TICKS))
                .thenWaitUntil(lateBed::assertDown)
                .thenExecute(() -> lateBed.assertLayDownAt(BEDTIME + 1000))
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, late))
                .thenExecute(() -> helper.setTime(nextDay(0)))
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(plain), "it sleeps on"))
                .thenExecute(() -> {
                    HuntRungGameTests.assertSleeps(helper, late);
                    helper.assertTrue(clock(helper) < nextDay(1000), "the hour is over");
                    late.setDinoData(genome());
                })
                .thenWaitUntil(
                        () -> helper.assertFalse(Rest.isDown(late), "it sleeps on with no edit"))
                .thenExecute(() ->
                        helper.assertTrue(
                                clock(helper) < nextDay(1000),
                                "it only slept to the end of its hour"))
                .thenSucceed();
    }

    /**
     * At 18,000 it is up while another one sleeps, and at 4,000 it is the other way round. At the
     * dawn between the two each draws its times to drink: it in its new day, from 12,000 to 24,000,
     * and the other one from 0 to 12,000.
     */
    public static void aFlippedTriceratopsIsAwakeAt18000AndItsNextDrinkTimeLiesInItsNewDay(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DAWN + 18_000);
        Dinosaur plain = genomeAnimal(helper, genome(), 1, NORTH);
        Dinosaur flipped =
                genomeAnimal(helper, genome().withVariation(flippedDayAndNight()), 1, SOUTH);
        helper.startSequence()
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, plain))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> helper.assertFalse(Rest.isDown(flipped), "it lies down at 18,000"))
                .thenExecute(() -> helper.setTime(nextDay(0)))
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            assertDrinkTimes(helper, plain, 0, 12_000);
                            assertDrinkTimes(helper, flipped, 12_000, SleepWindow.DAY_TICKS);
                        })
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(plain), "it sleeps by day"))
                .thenExecute(() -> helper.setTime(nextDay(4000)))
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, flipped))
                .thenExecute(
                        () -> helper.assertFalse(Rest.isDown(plain), "the other one sleeps too"))
                .thenSucceed();
    }

    /**
     * All times of the day that has just begun lie from one tick to another, and there are some.
     */
    private static void assertDrinkTimes(GameTestHelper helper, Dinosaur animal, int from, int to) {
        List<Long> times =
                DinosaurSaveGameTests.timesOf(
                        GrowthGameTests.save(helper, animal), THIRST_TIMES_KEY);
        helper.assertTrue(
                times != null && !times.isEmpty(), "it drinks at no time of the day: " + times);
        for (long time : times) {
            helper.assertTrue(
                    from <= time && time < to,
                    "it drinks at " + times + ", not from " + from + " to " + to);
        }
    }

    // The species.

    /** At 10,000 no Triceratops sleeps, until its species file says so. */
    public static void aReloadThatChangesTheSleepWindowsOfASpeciesIsReadAtTheNextGateRefresh(
            GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        HuntRungGameTests.prepare(helper, DAWN + 10_000);
        Dinosaur animal = withOffset(helper, 0, LadderGameTests.MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> helper.assertFalse(isRestDue(animal), "a rest is due by day"))
                .thenExecuteAfter(
                        LATE_TICKS,
                        () -> {
                            helper.assertFalse(isRestDue(animal), "a rest is due by day");
                            SpeciesRegistry.replace(withNoonSleep(loaded));
                        })
                .thenExecuteAfter(
                        REFRESH_TICKS,
                        SpeciesRecordSwap.restoringSpecies(
                                loaded,
                                () ->
                                        helper.assertTrue(
                                                isRestDue(animal),
                                                "no rest is due after the reload")))
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, animal))
                .thenExecute(() -> SpeciesRegistry.replace(loaded))
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(animal), "it sleeps on"))
                .thenSucceed();
    }

    /** The records with a Triceratops that sleeps from 9,000 to 15,000. */
    private static Map<EntityType<?>, SpeciesData> withNoonSleep(
            Map<EntityType<?>, SpeciesData> loaded) {
        EntityType<?> type = EntityInit.TRICERATOPS.get();
        SpeciesData species = loaded.get(type);
        SpeciesData.Behaviour old = species.behaviour();
        SpeciesData.Behaviour changed =
                new SpeciesData.Behaviour(
                        ActivityWindow.CATHEMERAL,
                        List.of(new SleepWindow(9000, 15_000)),
                        old.shiftedSleepWindows(),
                        old.callIntervalTicks(),
                        old.stressThreshold(),
                        old.fleeOrStand(),
                        old.personalSpaceRadius(),
                        old.intelligenceRatingMin(),
                        old.intelligenceRatingMax(),
                        old.defaultSpecialGene(),
                        old.trackingRangeChunks(),
                        old.followRange(),
                        old.viewConeDegrees(),
                        old.attackReach(),
                        old.senses(),
                        old.idle());
        return SpeciesRecordSwap.withRecord(loaded, type, withBehaviour(species, changed));
    }

    private static SpeciesData withBehaviour(SpeciesData old, SpeciesData.Behaviour behaviour) {
        return new SpeciesData(
                old.entityType(),
                old.clade(),
                old.stats(),
                old.group(),
                old.breeding(),
                old.growth(),
                behaviour,
                old.diet(),
                old.fossil(),
                old.movement(),
                old.look(),
                old.carriedOver(),
                old.body(),
                old.mouth(),
                old.bodyProfile(),
                old.eyeshine());
    }

    // The animals.

    /** An adult Triceratops that is full for its day, with this offset in its saved data. */
    private static Dinosaur withOffset(GameTestHelper helper, int ticks, BlockPos pos) {
        CompoundTag saved = LadderGameTests.bars(LadderGameTests.FULL, LadderGameTests.FULL);
        saved.putInt(SLEEP_OFFSET_KEY, ticks);
        Dinosaur animal = WalkScenes.loadDinosaur(helper, EntityInit.TRICERATOPS.get(), saved, pos);
        BabyGameTests.stopStrolls(animal);
        return animal;
    }

    /** A Triceratops of a growth fraction, with this genome and all behaviours but the strolls. */
    private static Dinosaur genomeAnimal(
            GameTestHelper helper, DinoData genome, double fraction, BlockPos pos) {
        Dinosaur animal =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, EntityInit.TRICERATOPS.get()),
                        pos,
                        genome,
                        fraction);
        animal.setNoAi(false);
        BabyGameTests.stopStrolls(animal);
        return animal;
    }

    private static DinoData genome() {
        return DefaultBase.cleanGenome(EntityInit.TRICERATOPS.get());
    }

    private static CloneVariation flippedDayAndNight() {
        return new CloneVariation(
                Map.of(),
                1,
                Optional.of(Gender.FEMALE),
                RiskBehaviour.FLIPPED_DAY_NIGHT,
                Map.of(),
                Map.of());
    }

    private static boolean isRestDue(Dinosaur animal) {
        return LadderGameTests.knows(animal, MemoryModuleTypeInit.REST_DUE.get());
    }

    private static long nextDay(int dayTick) {
        return DAWN + SleepWindow.DAY_TICKS + dayTick;
    }

    private static long clock(GameTestHelper helper) {
        return helper.getLevel().getOverworldClockTime();
    }

    /** When an animal lies down for the first time, by the clock of the world. */
    private static final class LieDown {
        private static final long NOT_YET = -1;

        private final GameTestHelper helper;
        private long clock = NOT_YET;

        LieDown(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            helper.onEachTick(() -> {
                if (this.clock == NOT_YET && Rest.isDown(animal)) {
                    this.clock = clock(helper);
                }
            });
        }

        long time() {
            return this.clock;
        }

        void assertDown() {
            this.helper.assertTrue(this.clock != NOT_YET, "it stays up");
        }

        /** Not before this tick of the day, and not much later. */
        void assertLayDownAt(int dayTick) {
            long late = this.clock - (DAWN + dayTick);
            this.helper.assertTrue(
                    late >= 0 && late <= LATE_TICKS,
                    "it lay down " + late + " ticks after its bedtime at " + dayTick);
        }
    }
}
