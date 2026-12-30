package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Eat;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * GameTests for a dinosaur's hunger and thirst bars: their steps, at the new day
 * ({@code Dinosaur.processNewDay}) and at the day's hunger and thirst times, and what an empty bar
 * costs, and for the loaded food animal tags. Each runs in an empty environment of its own
 * ({@code ModGameTestProvider}, a species test). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 * <ul>
 * <li>{@code latedinosaurgetsnoearlierneedticks}</li>
 * <li>{@code dinosauraliveatdawngetseveryneedtick}</li>
 * <li>{@code severaldueneedtimesgiveonestep}</li>
 * <li>{@code ahatchlingthatmisseditsthirsttimeslives}</li>
 * <li>{@code deaddinosaurgetsnodueneedtick}</li>
 * <li>{@code everywayofspawningstartsfull}</li>
 * <li>{@code fedfromatenthitfillstoitsmaximumandnotabove}</li>
 * <li>{@code sipandgrazecountnomealandnodrink}</li>
 * <li>{@code anemptybardoesnotkillatthenextstep}</li>
 * <li>{@code alivinganimalkeepsitsshareofanewmaximum}</li>
 * <li>{@code noanimaldieswithfoodinitsbar}</li>
 * <li>{@code olddaycountsareignored}</li>
 * <li>{@code thirstyfollowsthebar}</li>
 * <li>{@code hungercostsonehealtheacheightyticks}</li>
 * <li>{@code thirstcostsoneeachfortyticks}</li>
 * <li>{@code bothemptybarscostboth}</li>
 * <li>{@code howlongastarvinganimallives}</li>
 * <li>{@code foodbeforetheendsavesit}</li>
 * <li>{@code astarvinganimaldiesoncewithonemessage}</li>
 * <li>{@code astarvinganimaldrinksandeatsuntilitisfull}</li>
 * <li>{@code foodsourcetagsholdtheiranimals}</li>
 * <li>{@code summoneddinosaurlivespastdawn}</li>
 * <li>{@code summoneddinosaurlivespastdawnafteralateclock}</li>
 * <li>{@code eatstopswithoutadiet}</li>
 * <li>{@code eatleavesfoodoutsideitsdiet}</li>
 * </ul>
 * A test that sets the world's clock runs only on the GameTest server: with
 * {@code /test run} in a normal world it fails at once and changes nothing
 * ({@code WalkScenes.requireClockChangeAllowed}). {@code eatstopswithoutadiet} replaces the species
 * records and has the same rule ({@link SpeciesRecordSwap}).
 */
public final class DinosaurNeedGameTests {

    /** First walkable layer of the herd arena ({@code WalkScenes.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;
    /** Ticks in a Minecraft day ({@code Dinosaur.DAY_LENGTH}). */
    private static final long DAY_LENGTH_TICKS = 24_000L;
    /** A morning day time, as the herd tests set it. */
    private static final long MORNING_DAY_TIME = 1000L;
    /** Ticks for an animal's first server tick, and the new day of that tick, to have run. */
    private static final int SETTLE_TICKS = 2;
    /** One day: data saved one day before the test's day. */
    private static final int ONE_DAY = 1;
    /** The save keys of a dinosaur's day count and need data ({@code Dinosaur}). */
    private static final String DAY_COUNT_KEY = "day_count";
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";
    /**
     * lateDinosaurGetsNoEarlierNeedTicks: the evening of world day 3 (Task 9's failing clock),
     * later than every hunger and thirst time of a day animal (0 to 12 000).
     */
    private static final long DAY_THREE_EVENING = 3 * DAY_LENGTH_TICKS + 13_000L;
    /** lateDinosaurGetsNoEarlierNeedTicks: ticks from the animals' appearance to the check. */
    private static final int LATE_CHECK_TICKS = 10;
    private static final BlockPos SUMMONED_LATE_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos LOADED_LATE_POS = new BlockPos(16, FLOOR_Y, 12);
    /** dinosaurAliveAtDawnGetsEveryNeedTick: the dawn of world day 3. */
    private static final long DAY_THREE_DAWN = 3 * DAY_LENGTH_TICKS;
    /** dinosaurAliveAtDawnGetsEveryNeedTick: the animal appears this many ticks before dawn. */
    private static final long SUMMON_BEFORE_DAWN_TICKS = 20L;
    /** dinosaurAliveAtDawnGetsEveryNeedTick: the first reading, this many ticks before dawn. */
    private static final long READ_BEFORE_DAWN_TICKS = 10L;
    /** dinosaurAliveAtDawnGetsEveryNeedTick: the second reading, this many ticks after dawn. */
    private static final long READ_AFTER_DAWN_TICKS = 5L;
    private static final BlockPos AT_DAWN_POS = new BlockPos(12, FLOOR_Y, 12);
    /**
     * severalDueNeedTimesGiveOneStep and deadDinosaurGetsNoDueNeedTick: the late afternoon of
     * world day 3, later than every past time of the tests and earlier than every later time.
     */
    private static final long DAY_THREE_AFTERNOON = 3 * DAY_LENGTH_TICKS + 11_000L;
    /** severalDueNeedTimesGiveOneStep: ticks in which a due time that stays would show. */
    private static final int DUE_CHECK_TICKS = 10;
    /** severalDueNeedTimesGiveOneStep: 4 thirst times of the day, all past at its time. */
    private static final List<Long> PAST_THIRST_TIMES = List.of(2_000L, 4_000L, 6_000L, 8_000L);
    /** severalDueNeedTimesGiveOneStep: 3 hunger times of the day, all past at its time. */
    private static final List<Long> PAST_HUNGER_TIMES = List.of(3_000L, 5_000L, 7_000L);
    /**
     * severalDueNeedTimesGiveOneStep: one thirst time past at the test's time (the first) and
     * three later ones ({@link #LATER_THIRST_TIMES}).
     */
    private static final List<Long> ONE_DUE_THIRST_TIMES =
            List.of(6_000L, 11_500L, 11_700L, 11_900L);
    /** severalDueNeedTimesGiveOneStep: the thirst times still ahead at the check. */
    private static final List<Long> LATER_THIRST_TIMES = List.of(11_500L, 11_700L, 11_900L);
    private static final BlockPos ALL_DUE_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos ONE_DUE_POS = new BlockPos(16, FLOOR_Y, 12);
    /** No hunger or thirst time. */
    private static final List<Long> NO_TIMES = List.of();
    /** An animal with no hunger time and no thirst time. */
    private static final NeedTimes NO_NEED_TIMES = new NeedTimes(NO_TIMES, NO_TIMES);
    /** Room for the float rounding of a need bar. */
    private static final float BAR_TOLERANCE = 0.01F;

    /** aHatchlingThatMissedItsThirstTimesLives: longer than its health lasts with an empty bar. */
    private static final int HATCHLING_WATCH_TICKS = 200;
    /** hungerCostsOneHealthEachEightyTicks and the two after it: ten hits of hunger. */
    private static final int DAMAGE_WATCH_TICKS = 800;
    /** aStarvingAnimalDiesOnceWithOneMessage: longer than the death clip of a Velociraptor. */
    private static final int AFTER_DEATH_TICKS = 100;
    /** foodBeforeTheEndSavesIt: longer than the time between two hits. */
    private static final int SAVED_WATCH_TICKS = 200;
    /** Water, and in aStarvingAnimalDrinksAndEatsUntilItIsFull later food, one block from it. */
    private static final BlockPos BESIDE_IT = new BlockPos(13, FLOOR_Y, 12);
    private static final BlockPos AT_ITS_NEEDS_POS = new BlockPos(12, FLOOR_Y, 12);

    /** everyWayOfSpawningStartsFull: a bar below the old 100 and one above it. */
    private static final List<FullBars> FULL_BARS = List.of(
            new FullBars(EntityInit.VELOCIRAPTOR, 27F, 23F),
            new FullBars(EntityInit.BRACHIOSAURUS, 160F, 140F));

    /** summonedDinosaurLivesPastDawn: ticks for the animal's next tick to run the new-day path. */
    private static final int NEW_DAY_TICKS = 2;
    /**
     * summonedDinosaurLivesPastDawnAfterALateClock: a clock that an earlier test can leave, the
     * night of world day 3 (3 x 24 000 + 13 000), later than every hunger and thirst time of a
     * day animal (0 to 12 000).
     */
    private static final long LATE_CLOCK = 85_000L;
    /** The hunger that {@code /summon} with data gives, in percent: the data names no maximum. */
    private static final float SUMMONED_HUNGER_PERCENT = 50F;
    private static final BlockPos SUMMONED_WITH_DATA_POS = new BlockPos(6, FLOOR_Y, 12);
    /**
     * eatStopsWithoutADiet: a share of the hunger bar below the 75 % line
     * ({@code DinoNeedsUtils.WANTS_FOOD_BELOW}), so the animal wants food, but far from 0.
     */
    private static final float HUNGRY_SHARE = 0.5F;
    /**
     * eatStopsWithoutADiet and eatLeavesFoodOutsideItsDiet: longer than the time to the first
     * bite of a Gallimimus, which has no eat clip.
     */
    private static final int EAT_WATCH_TICKS = 80;

    private DinosaurNeedGameTests() {
        throw new AssertionError("no instances");
    }

    /**
     * A dinosaur that appears late in the day gets only the hunger and thirst ticks still ahead
     * of that time of day, not the day's earlier ticks at once (Task 9, finding 2). The clock is
     * set to the evening of day 3 ({@link #DAY_THREE_EVENING}). Two Velociraptors appear:
     * <ul>
     * <li>{@code summoned}, as {@code /summon} makes one: its first day takes no tick, so after
     * {@link #LATE_CHECK_TICKS} ticks its bars are full;</li>
     * <li>{@code loadedLate}, loaded from data saved the day before, as a chunk loads an animal
     * that was unloaded over the dawn: its first tick runs a new day, which takes one hunger and
     * one thirst tick.</li>
     * </ul>
     * Before the fix each took 11 thirst ticks in its first 4 ticks.
     */
    public static void lateDinosaurGetsNoEarlierNeedTicks(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_EVENING);
        int yesterday = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS)
                - ONE_DAY;
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur summoned = WalkScenes.summon(helper, type, SUMMONED_LATE_POS);
        CompoundTag savedYesterday = new CompoundTag();
        savedYesterday.putInt(DAY_COUNT_KEY, yesterday);
        Dinosaur loadedLate = WalkScenes.loadDinosaur(helper, type, savedYesterday,
                LOADED_LATE_POS);

        helper.startSequence()
                .thenExecuteAfter(LATE_CHECK_TICKS, () -> {
                    helper.assertTrue(loadedLate.isAlive(), "the loaded Velociraptor died");
                    checkTicksTaken(helper, loadedLate, new NeedTicks(1, 1),
                            "the Velociraptor loaded in the evening");
                    helper.assertTrue(summoned.isAlive(), "the summoned Velociraptor died");
                    checkTicksTaken(helper, summoned, new NeedTicks(0, 0),
                            "the Velociraptor summoned in the evening");
                })
                .thenSucceed();
    }

    /**
     * A new animal takes no step in its first tick, also when a hunger or thirst time falls on it.
     * The species record of the test has so many times that each tick of the day has some: the bars
     * are full after the first tick, and the next one takes a step of both.
     */
    public static void aNewAnimalTakesNoStepInItsFirstTick(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        SpeciesRecordSwap.require(helper);
        helper.setTime(DAY_THREE_AFTERNOON);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        TestCleanup.atEnd(helper, () -> SpeciesRegistry.replace(loaded));
        SpeciesRegistry.replace(
                SpeciesRecordSwap.withRecord(
                        loaded, type, withTimesInEachTick(SpeciesRegistry.get(type))));
        Dinosaur animal = WalkScenes.summon(helper, type, AT_ITS_NEEDS_POS);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(animal.tickCount > 0, "it had no tick yet"))
                .thenExecute(() -> {
                    helper.assertValueEqual(animal.tickCount, 1, "the ticks that it lived");
                    checkTicksTaken(helper, animal, new NeedTicks(0, 0), "a new animal");
                })
                .thenExecuteAfter(
                        1,
                        () ->
                                checkTicksTaken(
                                        helper, animal, new NeedTicks(1, 1), "one a tick older"))
                .thenSucceed();
    }

    /** {@code record} with 200,000 times a day for each need. Each step takes a tenth of a bar. */
    private static SpeciesData withTimesInEachTick(SpeciesData record) {
        double times = 200_000;
        double days = 10 / times;
        SpeciesData.CarriedOver old = record.carriedOver();
        SpeciesData.CarriedOver dense =
                new SpeciesData.CarriedOver(
                        times,
                        times,
                        days,
                        days,
                        old.staminaDrainPerSecond(),
                        old.uncomfortableThreshold(),
                        old.rageThreshold(),
                        old.canFormGroup(),
                        old.maxSocialNeed(),
                        old.tamingTrustThreshold(),
                        old.visionQuality(),
                        old.aggressionLevel(),
                        old.intelligence(),
                        old.fertilityChance(),
                        old.immunity());
        return new SpeciesData(
                record.entityType(),
                record.clade(),
                record.stats(),
                record.group(),
                record.breeding(),
                record.growth(),
                record.behaviour(),
                record.diet(),
                record.fossil(),
                record.movement(),
                record.look(),
                dense,
                record.body(),
                record.mouth(),
                record.bodyProfile());
    }

    /**
     * A dinosaur that lives through a dawn gets every hunger and thirst tick of the new day: the
     * new day drops only the times already past, and at dawn the time of day is 0. A Velociraptor
     * is summoned {@link #SUMMON_BEFORE_DAWN_TICKS} ticks before the dawn of day 3; its first
     * day, day 2, starts so late that no time of that day is left. The test reads its
     * hunger and thirst {@link #READ_BEFORE_DAWN_TICKS} ticks before dawn, and again
     * {@link #READ_AFTER_DAWN_TICKS} ticks after dawn, when it also saves the animal. For hunger
     * and for thirst, the ticks the animal took between the readings (the dawn's own tick, and
     * any new time already due) plus the times its save holds must be the species'
     * {@code eat_rate_per_day} or {@code drink_rate_per_day}: the full number of a day.
     */
    public static void dinosaurAliveAtDawnGetsEveryNeedTick(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_DAWN - SUMMON_BEFORE_DAWN_TICKS);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SpeciesData.CarriedOver needs = SpeciesRegistry.get(type).carriedOver();
        Dinosaur animal = WalkScenes.summon(helper, type, AT_DAWN_POS);
        Bars[] beforeDawn = new Bars[1];

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        clock(helper) >= DAY_THREE_DAWN - READ_BEFORE_DAWN_TICKS,
                        "the clock is not yet " + READ_BEFORE_DAWN_TICKS + " ticks before dawn"))
                .thenExecute(() -> {
                    helper.assertTrue(clock(helper) < DAY_THREE_DAWN,
                            "the dawn passed before the first reading");
                    beforeDawn[0] = Bars.of(animal);
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        clock(helper) >= DAY_THREE_DAWN + READ_AFTER_DAWN_TICKS,
                        "the clock is not yet " + READ_AFTER_DAWN_TICKS + " ticks after dawn"))
                .thenExecute(() -> {
                    CompoundTag saved = DinosaurSaveGameTests.save(helper, animal);
                    Bars afterDawn = Bars.of(animal);
                    int hungerTicks = ticksTaken(beforeDawn[0].hunger(), afterDawn.hunger(),
                            needTick(DinoNeedsUtils.getMaxHunger(animal),
                                    needs.hungerDrainDays(), needs.eatRatePerDay()))
                            + timesIn(saved, HUNGER_TIMES_KEY);
                    int thirstTicks = ticksTaken(beforeDawn[0].thirst(), afterDawn.thirst(),
                            needTick(DinoNeedsUtils.getMaxThirst(animal),
                                    needs.thirstDrainDays(), needs.drinkRatePerDay()))
                            + timesIn(saved, THIRST_TIMES_KEY);
                    helper.assertTrue(hungerTicks == needs.eatRatePerDay(),
                            "the Velociraptor alive at dawn has " + hungerTicks
                                    + " hunger ticks for the day, not eat_rate_per_day "
                                    + needs.eatRatePerDay());
                    helper.assertTrue(thirstTicks == needs.drinkRatePerDay(),
                            "the Velociraptor alive at dawn has " + thirstTicks
                                    + " thirst ticks for the day, not drink_rate_per_day "
                                    + needs.drinkRatePerDay());
                })
                .thenSucceed();
    }

    /**
     * The hunger or thirst times of a dinosaur that are due in one tick give one step together, and
     * all of them are removed. Several are due when an animal loads on the day of its save after
     * its chunk was unloaded past some of its times, or after a {@code /time add} within a day. Two
     * Velociraptors load on the late afternoon of day 3 ({@link #DAY_THREE_AFTERNOON}) from data
     * saved that day, so no new day runs:
     * <ul>
     * <li>{@code allDue}, with 4 thirst times and 3 hunger times, all past: after
     * {@link #DUE_CHECK_TICKS} ticks its thirst fell by exactly one step and its hunger by exactly
     * one step, and it saves no time;</li>
     * <li>{@code oneDue}, with one past thirst time and three later ones: exactly one thirst
     * tick, and it saves the three later times.</li>
     * </ul>
     */
    public static void severalDueNeedTimesGiveOneStep(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_AFTERNOON);
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur allDue = WalkScenes.loadDinosaur(helper, type,
                savedWithTimes(today, new NeedTimes(PAST_HUNGER_TIMES, PAST_THIRST_TIMES)),
                ALL_DUE_POS);
        Dinosaur oneDue = WalkScenes.loadDinosaur(helper, type,
                savedWithTimes(today, new NeedTimes(NO_TIMES, ONE_DUE_THIRST_TIMES)),
                ONE_DUE_POS);

        helper.startSequence()
                .thenExecuteAfter(DUE_CHECK_TICKS, () -> {
                    String allDueName = "the Velociraptor with 4 due thirst and 3 due hunger times";
                    checkTicksTaken(helper, allDue, new NeedTicks(1, 1), allDueName);
                    checkSavedTimes(helper, allDue, NO_NEED_TIMES, allDueName);
                    String oneDueName = "the Velociraptor with 1 due and 3 later thirst times";
                    checkTicksTaken(helper, oneDue, new NeedTicks(0, 1), oneDueName);
                    checkSavedTimes(helper, oneDue, new NeedTimes(NO_TIMES, LATER_THIRST_TIMES),
                            oneDueName);
                })
                .thenSucceed();
    }

    /**
     * A Velociraptor hatches, and its chunk unloads past the four thirst times that are left of its
     * day. Beside water it lives on. With a step for each time it came back with an empty bar, and
     * its 2.8 health points were gone in 6 seconds.
     */
    public static void aHatchlingThatMissedItsThirstTimesLives(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(DAY_THREE_AFTERNOON);
        PlacedBlocks pool = new PlacedBlocks(helper).water(BESIDE_IT.getX(), BESIDE_IT.getZ());
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur hatched = GrowthGameTests.spawn(helper, type, AT_ITS_NEEDS_POS, 0);
        hatched.setNoAi(false);
        Dinosaur[] back = new Dinosaur[1];
        pool.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    CompoundTag saved = GrowthGameTests.save(helper, hatched);
                    hatched.discard();
                    DinosaurSaveGameTests.putTimes(saved, THIRST_TIMES_KEY, PAST_THIRST_TIMES);
                    back[0] = WalkScenes.loadDinosaur(helper, type, saved, AT_ITS_NEEDS_POS);
                })
                .thenExecuteFor(HATCHLING_WATCH_TICKS, () -> {
                    helper.assertTrue(back[0].isAlive(), "the hatchling died");
                    helper.assertFalse(DinoNeedsUtils.dehyrdrated(back[0]), "its bar is empty");
                })
                .thenSucceed();
    }

    /**
     * A dead dinosaur gets no need tick (the lead's decision D466). A Velociraptor loads on the
     * late afternoon of day 3 ({@link #DAY_THREE_AFTERNOON}) from data saved that day, with
     * hunger and thirst times that are past, and it is killed before its first tick. Its bars stay
     * full.
     */
    public static void deadDinosaurGetsNoDueNeedTick(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_AFTERNOON);
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS);
        Dinosaur dead = WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(),
                savedWithTimes(today, new NeedTimes(PAST_HUNGER_TIMES, PAST_THIRST_TIMES)),
                ALL_DUE_POS);
        dead.kill(helper.getLevel());

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    DinosaurSaveGameTests.checkDead(helper, dead, "the killed Velociraptor");
                    checkTicksTaken(helper, dead, new NeedTicks(0, 0), "the killed Velociraptor");
                })
                .thenSucceed();
    }

    /**
     * A new animal starts with full bars, however it came: from {@code debug spawn}, from
     * {@code Dinosaur.prepareSpawn}, from a placed egg and from {@code /summon} without data. Its
     * bars are the {@code stats.hunger} and {@code stats.thirst} of its species, before its first
     * tick and after it. A Velociraptor has a smaller bar than the old 100, and a Brachiosaurus a
     * larger one. It is the evening of world day 3, later than each hunger and thirst time: the
     * first day of a new animal takes no step.
     */
    public static void everyWayOfSpawningStartsFull(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(DAY_THREE_EVENING);
        GameTestSequence sequence = helper.startSequence();
        for (FullBars full : FULL_BARS) {
            for (WayToSpawn way : WayToSpawn.values()) {
                String who = "a " + EntityType.getKey(full.type().get()).getPath() + " by " + way;
                Dinosaur[] animal = new Dinosaur[1];
                sequence.thenExecute(() -> {
                            animal[0] = way.spawn(helper, full.type().get());
                            full.check(helper, animal[0], who + " before its first tick");
                        })
                        .thenExecuteAfter(SETTLE_TICKS, () -> {
                            full.check(helper, animal[0], who + " after its first tick");
                            animal[0].discard();
                        });
            }
        }
        sequence.thenSucceed();
    }

    /**
     * An animal with a tenth of its hunger bar eats food of its diet, one piece after the other:
     * the bar rises by the value of each piece, ends at the maximum of the species and never goes
     * above it. A meal is counted for each piece that fills the bar (audit 225).
     */
    public static void fedFromATenthItFillsToItsMaximumAndNotAbove(GameTestHelper helper) {
        checkFillsUp(helper, EntityInit.VELOCIRAPTOR.get(), Items.BEEF, 27);
        checkFillsUp(helper, EntityInit.BRACHIOSAURUS.get(), Items.WHEAT, 160);
        helper.succeed();
    }

    private static void checkFillsUp(GameTestHelper helper, EntityType<? extends Dinosaur> type,
                                     Item food, float maximum) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, 1);
        String id = food.getDescriptionId();
        double value = animal.getDinoDiet().foodMap().get(id);
        DinoNeedsUtils.setCurrentHunger(animal, maximum / 10);
        double expected = maximum / 10;
        while (expected < maximum) {
            helper.assertTrue(mealsOf(animal) == 0, animal + " had a meal before it was full");
            expected = Math.min(expected + value, maximum);
            DinoNeedsUtils.feed(animal, id);
            GrowthGameTests.assertNear(helper, DinoNeedsUtils.getCurrentHunger(animal), expected,
                    BAR_TOLERANCE, "the hunger of " + animal);
        }
        DinoNeedsUtils.feed(animal, id);
        helper.assertValueEqual(DinoNeedsUtils.getCurrentHunger(animal), maximum,
                "the hunger of a full " + animal);
        helper.assertTrue(mealsOf(animal) == 2, animal + " had " + mealsOf(animal) + " meals");
        animal.discard();
    }

    /**
     * {@code sip} and {@code graze} add to a bar, up to its maximum, and count no meal. A full
     * thirst bar ends the thirst.
     */
    public static void sipAndGrazeCountNoMealAndNoDrink(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        DinoNeedsUtils.setCurrentHunger(animal, 0F);
        DinoNeedsUtils.setCurrentThirst(animal, 0F);
        DinoNeedsUtils.updateHungryFlag(animal);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);

        DinoNeedsUtils.graze(animal, 40F);
        DinoNeedsUtils.sip(animal, 35F);
        helper.assertValueEqual(DinoNeedsUtils.getCurrentHunger(animal), 40F, "a quarter fed");
        helper.assertValueEqual(DinoNeedsUtils.getCurrentThirst(animal), 35F, "a quarter drunk");
        helper.assertTrue(DinoNeedsUtils.isHungry(animal), "not hungry at a quarter");
        helper.assertTrue(BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get()),
                "not thirsty at a quarter");

        DinoNeedsUtils.graze(animal, 1000F);
        DinoNeedsUtils.sip(animal, 1000F);
        helper.assertValueEqual(DinoNeedsUtils.getCurrentHunger(animal), 160F, "the full hunger");
        helper.assertValueEqual(DinoNeedsUtils.getCurrentThirst(animal), 140F, "the full thirst");
        helper.assertFalse(DinoNeedsUtils.isHungry(animal), "a full animal is hungry");
        helper.assertFalse(BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get()),
                "a full animal is thirsty");

        helper.assertTrue(mealsOf(animal) == 0, mealsOf(animal) + " meals from grazing");
        animal.discard();
        helper.succeed();
    }

    /** The meals of the day that the animal counted. */
    private static int mealsOf(Dinosaur animal) {
        Integer meals = BrainUtil.getMemory(animal, MemoryModuleTypeInit.MEAL_COUNTER.get());
        return meals == null ? 0 : meals;
    }

    /**
     * An animal whose bar is empty lives through the next thirst or hunger step with all its
     * health, and the bar stays at 0: only the hits of an empty bar cost health.
     */
    public static void anEmptyBarDoesNotKillAtTheNextStep(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        DinoNeedsUtils.setCurrentThirst(animal, 0F);
        DinoNeedsUtils.setCurrentHunger(animal, 0F);

        DinoNeedsUtils.tickThirst(animal);
        helper.assertTrue(animal.isAlive(), "the thirst step at an empty bar killed it");
        DinoNeedsUtils.tickHunger(animal);
        helper.assertTrue(animal.isAlive(), "the hunger step at an empty bar killed it");

        helper.assertValueEqual(DinoNeedsUtils.getCurrentThirst(animal), 0F, "the thirst");
        helper.assertValueEqual(DinoNeedsUtils.getCurrentHunger(animal), 0F, "the hunger");
        helper.assertValueEqual(animal.getHealth(), animal.getMaxHealth(), "the health");
        animal.discard();
        helper.succeed();
    }

    /**
     * When the record of a species gets other maxima, as after a data pack reload, a living animal
     * keeps its share of each bar: a Velociraptor with half of its bars gets those of a
     * Brachiosaurus, and then its own again.
     */
    public static void aLivingAnimalKeepsItsShareOfANewMaximum(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        DinoNeedsUtils.setCurrentHunger(animal, 13.5F);
        DinoNeedsUtils.setCurrentThirst(animal, 11.5F);

        DinoNeedsUtils.applyNeedMaxima(animal,
                SpeciesRegistry.get(EntityInit.BRACHIOSAURUS.get()));
        helper.assertValueEqual(Bars.of(animal), new Bars(80F, 70F), "half of the larger bars");
        DinoNeedsUtils.applyNeedMaxima(animal, animal.getSpeciesData());
        helper.assertValueEqual(Bars.of(animal), new Bars(13.5F, 11.5F), "half of its own bars");
        animal.discard();
        helper.succeed();
    }

    /**
     * A Velociraptor that drinks and never eats lives past the dawn of its seventh day with food in
     * its bar and all its health: before, a count of its days killed it there. The clock goes from
     * evening to evening, so each day gives only the one step of its dawn.
     */
    public static void noAnimalDiesWithFoodInItsBar(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_EVENING);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE_TICKS);
        for (int dawn = 1; dawn <= 7; dawn++) {
            long evening = DAY_THREE_EVENING + dawn * DAY_LENGTH_TICKS;
            float[] before = new float[1];
            sequence.thenExecute(() -> {
                        DinoNeedsUtils.sip(animal, DinoNeedsUtils.getMaxThirst(animal));
                        before[0] = DinoNeedsUtils.getCurrentHunger(animal);
                        helper.setTime(evening);
                    })
                    .thenExecuteAfter(SETTLE_TICKS, () -> {
                        float hunger = DinoNeedsUtils.getCurrentHunger(animal);
                        helper.assertTrue(hunger > 0F && hunger < before[0],
                                "the hunger went from " + before[0] + " to " + hunger);
                        helper.assertTrue(animal.isAlive(), "it died with the hunger " + hunger);
                        helper.assertValueEqual(animal.getHealth(), animal.getMaxHealth(),
                                "the health");
                    });
        }
        sequence.thenSucceed();
    }

    /**
     * A save of the time when an animal died on its seventh day without food and on its third
     * without water holds both counts. An animal at its last of these days loads, lives through a
     * new day like any other, and saves no count.
     */
    public static void oldDayCountsAreIgnored(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_EVENING);
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS);
        CompoundTag old = savedWithTimes(today - ONE_DAY, NO_NEED_TIMES);
        old.putInt("days_without_food", 6);
        old.putInt("days_without_water", 2);
        Dinosaur animal = WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(), old,
                AT_DAWN_POS);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    helper.assertTrue(animal.isAlive(), "the old counts killed it");
                    checkTicksTaken(helper, animal, new NeedTicks(1, 1), "the old animal");
                    CompoundTag saved = DinosaurSaveGameTests.save(helper, animal);
                    helper.assertFalse(saved.contains("days_without_food")
                            || saved.contains("days_without_water"), "it saves a count again");
                })
                .thenSucceed();
    }

    /** One step leaves 80 % of the thirst bar, and a second one 60 %: the line is at 75 %. */
    public static void thirstyFollowsTheBar(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        float maximum = DinoNeedsUtils.getMaxThirst(animal);
        DinoNeedsUtils.tickThirst(animal);
        checkThirsty(helper, animal, false, "after one step");
        DinoNeedsUtils.tickThirst(animal);
        checkThirsty(helper, animal, true, "after two steps");
        DinoNeedsUtils.sip(animal, 0.3F * maximum);
        checkThirsty(helper, animal, true, "in the middle of a drink");
        DinoNeedsUtils.sip(animal, maximum);
        checkThirsty(helper, animal, false, "after a full drink");
        animal.discard();
        helper.succeed();
    }

    private static void checkThirsty(GameTestHelper helper, Dinosaur animal, boolean expected,
                                     String when) {
        helper.assertValueEqual(
                BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get()), expected,
                "thirsty at " + DinoNeedsUtils.getCurrentThirst(animal) + ", " + when);
    }

    // The hits of an empty bar.

    /** The hunger bar is empty, and the thirst bar full. */
    public static void hungerCostsOneHealthEachEightyTicks(GameTestHelper helper) {
        checkCost(helper, 0F, 1F, 10);
    }

    /** The thirst bar is empty, and the hunger bar full. */
    public static void thirstCostsOneEachFortyTicks(GameTestHelper helper) {
        checkCost(helper, 1F, 0F, 20);
    }

    /** Two hits of 1 in one tick would count once: vanilla drops the second one. */
    public static void bothEmptyBarsCostBoth(GameTestHelper helper) {
        checkCost(helper, 0F, 0F, 30);
    }

    /**
     * Holds the two bars of a Tyrannosaurus at these shares for {@link #DAMAGE_WATCH_TICKS} and
     * checks the health that it loses. Its test record has no natural heal. The records are static,
     * so the loaded ones go back at every end ({@link SpeciesRecordSwap}).
     */
    private static void checkCost(GameTestHelper helper, float hungerShare, float thirstShare,
                                  int expected) {
        SpeciesRecordSwap.require(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        SpeciesRegistry.replace(SpeciesRecordSwap.withRecord(loaded, type,
                HealingGameTests.withRate(SpeciesRegistry.get(type), Optional.empty())));
        Dinosaur animal = GrowthGameTests.spawn(helper, type, 1);
        helper.onEachTick(() -> holdBars(animal, hungerShare, thirstShare));
        float[] before = new float[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> before[0] = animal.getHealth())
                .thenExecuteAfter(DAMAGE_WATCH_TICKS, SpeciesRecordSwap.restoringSpecies(loaded, () ->
                        GrowthGameTests.assertNear(helper, before[0] - animal.getHealth(), expected,
                                1, "the health that it lost")))
                .thenExecute(() -> SpeciesRegistry.replace(loaded))
                .thenSucceed();
    }

    /** No step of the day changes the bars then. */
    private static void holdBars(Dinosaur animal, float hungerShare, float thirstShare) {
        DinoNeedsUtils.setCurrentHunger(animal, hungerShare * DinoNeedsUtils.getMaxHunger(animal));
        DinoNeedsUtils.setCurrentThirst(animal, thirstShare * DinoNeedsUtils.getMaxThirst(animal));
    }

    /**
     * The time from an empty hunger bar to the death, with water and with the natural heal of the
     * species: worked out, 3,650 ticks for a Velociraptor and 16,700 for a Tyrannosaurus.
     */
    public static void howLongAStarvingAnimalLives(GameTestHelper helper) {
        Starving raptor = new Starving(helper, EntityInit.VELOCIRAPTOR.get(), ALL_DUE_POS);
        Starving tyrannosaurus =
                new Starving(helper, EntityInit.TYRANNOSAURUS_REX.get(), ONE_DUE_POS);
        helper.startSequence()
                .thenWaitUntil(raptor::assertIsDead)
                .thenExecute(() -> raptor.assertDiedWithin(3_000, 4_300))
                .thenWaitUntil(tyrannosaurus::assertIsDead)
                .thenExecute(() -> tyrannosaurus.assertDiedWithin(14_000, 19_500))
                .thenSucceed();
    }

    /** One piece of meat at 3 health points: after it the health does not fall any more. */
    public static void foodBeforeTheEndSavesIt(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_EVENING);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        float[] health = new float[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    animal.setHealth(4F);
                    DinoNeedsUtils.setCurrentHunger(animal, 0F);
                })
                .thenWaitUntil(() -> helper.assertTrue(animal.getHealth() <= 3F,
                        "the empty bar costs nothing: " + animal.getHealth()))
                .thenExecute(() -> {
                    DinoNeedsUtils.feed(animal, Items.BEEF.getDescriptionId());
                    health[0] = animal.getHealth();
                })
                .thenExecuteFor(SAVED_WATCH_TICKS, () ->
                        helper.assertTrue(animal.getHealth() >= health[0],
                                "it still loses health: " + animal.getHealth()))
                .thenSucceed();
    }

    /**
     * An animal with both bars empty dies of a hit as of any other (D466): once, with one carcass
     * and with one message to its owner, which names the hunger.
     */
    public static void aStarvingAnimalDiesOnceWithOneMessage(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        ServerPlayer owner = DebugToolGameTests.player(
                helper, GameType.SURVIVAL, PermissionSet.NO_PERMISSIONS);
        animal.setOwner(owner);
        Component message = Component.translatable("death.attack.starve", animal.getDisplayName());
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    animal.setHealth(2F);
                    holdBars(animal, 0F, 0F);
                })
                .thenWaitUntil(() -> DinosaurSaveGameTests.checkDead(helper, animal, "it"))
                .thenExecuteAfter(AFTER_DEATH_TICKS, () -> {
                    int carcasses = CarcassGameTests.carcasses(helper).size();
                    helper.assertValueEqual(carcasses, 1, "the carcasses");
                    helper.assertValueEqual(DebugToolGameTests.messages(owner, false),
                            List.of(message), "the messages to the owner");
                    CarcassGameTests.clear(helper);
                })
                .thenSucceed();
    }

    /**
     * The hits of an empty bar do not stop the drink or the meal that saves the animal. A
     * Brachiosaurus shows a hit for about 63 ticks, and with both bars empty one comes each 40. It
     * drinks until it is full, in one drink. Then it has no water any more, an empty thirst bar and
     * food, and it eats until it is full, in one meal. No grass grows there.
     */
    public static void aStarvingAnimalDrinksAndEatsUntilItIsFull(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(DrinkGameTests.MORNING);
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor()
                .water(BESIDE_IT.getX(), BESIDE_IT.getZ());
        Dinosaur animal = DrinkGameTests.load(helper, EntityInit.BRACHIOSAURUS.get(), 0F,
                AT_ITS_NEEDS_POS);
        WalkScenes.face(animal, Direction.EAST.toYRot());
        Vec3 place = animal.position();
        // The starts of the drink clip and of the eat clip.
        int[] starts = new int[2];
        boolean[] plays = new boolean[2];
        helper.onEachTick(() -> {
            animal.setPos(place);
            starts[0] += animal.isDrinking() && !plays[0] ? 1 : 0;
            starts[1] += animal.isEating() && !plays[1] ? 1 : 0;
            plays[0] = animal.isDrinking();
            plays[1] = animal.isEating();
        });
        float[] health = new float[1];
        blocks.startSequence()
                // The first tick fills a bar that the loaded data does not name.
                .thenExecuteAfter(SETTLE_TICKS, () -> DinoNeedsUtils.setCurrentHunger(animal, 0F))
                .thenWaitUntil(() -> helper.assertTrue(DinoNeedsUtils.isThirstFull(animal)
                        && !animal.isDrinking(), "it does not drink until it is full"))
                .thenExecute(() -> {
                    helper.assertValueEqual(starts[0], 1, "the drinks");
                    helper.assertTrue(DinoNeedsUtils.starving(animal), "it ate already");
                    health[0] = checkWasHurt(helper, animal, animal.getMaxHealth());
                    helper.setBlock(BESIDE_IT.atY(BabyGameTests.FLOOR_Y - 1), Blocks.STONE);
                    DinoNeedsUtils.setCurrentThirst(animal, 0F);
                    helper.spawnItem(Items.WHEAT, Vec3.atBottomCenterOf(BESIDE_IT))
                            .setItem(new ItemStack(Items.WHEAT, 64));
                })
                .thenWaitUntil(() -> helper.assertTrue(!DinoNeedsUtils.isHungry(animal)
                        && !animal.isEating(), "it does not eat until it is full"))
                .thenExecute(() -> {
                    helper.assertValueEqual(starts[1], 1, "the meals");
                    checkWasHurt(helper, animal, health[0]);
                    CarcassGameTests.clear(helper);
                })
                .thenSucceed();
    }

    /** The empty bars cost health since then, or the test proves nothing. Returns the health. */
    private static float checkWasHurt(GameTestHelper helper, Dinosaur animal, float before) {
        float health = animal.getHealth();
        helper.assertTrue(health < before - 5F, "the health went from " + before + " to " + health);
        return health;
    }

    /**
     * Checks that the server loaded the mod's food animal tags from
     * {@code data/projectnublar/tags/entity_type/}: a cow is a land food source and a cod an
     * aquatic one. A tag in any other folder loads empty.
     */
    public static void foodSourceTagsHoldTheirAnimals(GameTestHelper helper) {
        helper.assertTrue(EntityTypes.COW.builtInRegistryHolder().is(TagInit.LAND_FOOD_SOURCE),
                "The cow is not in " + TagInit.LAND_FOOD_SOURCE.location());
        helper.assertTrue(EntityTypes.COD.builtInRegistryHolder().is(TagInit.AQUATIC_FOOD_SOURCE),
                "The cod is not in " + TagInit.AQUATIC_FOOD_SOURCE.location());
        helper.succeed();
    }

    /**
     * severalDueNeedTimesGiveOneStep and deadDinosaurGetsNoDueNeedTick: data saved on
     * {@code day} with these hunger and thirst times and no other need data.
     */
    private static CompoundTag savedWithTimes(int day, NeedTimes times) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(DAY_COUNT_KEY, day);
        DinosaurSaveGameTests.putTimes(tag, HUNGER_TIMES_KEY, times.hunger());
        DinosaurSaveGameTests.putTimes(tag, THIRST_TIMES_KEY, times.thirst());
        return tag;
    }

    /**
     * {@code animal}, whose hunger and thirst bars were full at its load, took exactly the
     * hunger and thirst ticks of {@code expected}.
     */
    private static void checkTicksTaken(GameTestHelper helper, Dinosaur animal,
                                        NeedTicks expected, String who) {
        NeedTicks taken = new NeedTicks(hungerTicksTaken(animal), thirstTicksTaken(animal));
        helper.assertTrue(taken.equals(expected), who + " took " + taken + ", not " + expected);
    }

    /** The hunger ticks that {@code animal}, its hunger bar full at its load, took since. */
    private static int hungerTicksTaken(Dinosaur animal) {
        SpeciesData.CarriedOver needs = animal.getSpeciesData().carriedOver();
        float maxHunger = DinoNeedsUtils.getMaxHunger(animal);
        return ticksTaken(maxHunger, DinoNeedsUtils.getCurrentHunger(animal),
                needTick(maxHunger, needs.hungerDrainDays(), needs.eatRatePerDay()));
    }

    /** The thirst ticks that {@code animal}, its thirst bar full at its load, took since. */
    private static int thirstTicksTaken(Dinosaur animal) {
        SpeciesData.CarriedOver needs = animal.getSpeciesData().carriedOver();
        float maxThirst = DinoNeedsUtils.getMaxThirst(animal);
        return ticksTaken(maxThirst, DinoNeedsUtils.getCurrentThirst(animal),
                needTick(maxThirst, needs.thirstDrainDays(), needs.drinkRatePerDay()));
    }

    /** {@code animal} saves exactly the hunger and thirst times of {@code expected}, in order. */
    private static void checkSavedTimes(GameTestHelper helper, Dinosaur animal,
                                        NeedTimes expected, String who) {
        CompoundTag saved = DinosaurSaveGameTests.save(helper, animal);
        List<Long> thirstTimes = DinosaurSaveGameTests.timesOf(saved, THIRST_TIMES_KEY);
        helper.assertTrue(expected.thirst().equals(thirstTimes),
                who + " saved thirst_times " + thirstTimes + ", not " + expected.thirst());
        List<Long> hungerTimes = DinosaurSaveGameTests.timesOf(saved, HUNGER_TIMES_KEY);
        helper.assertTrue(expected.hunger().equals(hungerTimes),
                who + " saved hunger_times " + hungerTimes + ", not " + expected.hunger());
    }

    /** The overworld clock: world days times {@link #DAY_LENGTH_TICKS} plus the time of day. */
    private static long clock(GameTestHelper helper) {
        return helper.getLevel().getOverworldClockTime();
    }

    /**
     * The bar that one hunger or thirst tick takes, as {@code DinoNeedsUtils} computes it.
     *
     * @param maximum     the animal's hunger or thirst maximum
     * @param drainDays   the species' {@code hunger_drain_days} or {@code thirst_drain_days}
     * @param ticksPerDay the species' {@code eat_rate_per_day} or {@code drink_rate_per_day}
     */
    private static float needTick(float maximum, double drainDays, double ticksPerDay) {
        return (float) (maximum / drainDays / ticksPerDay);
    }

    /** The need ticks that took a bar from {@code before} down to {@code after}. */
    private static int ticksTaken(float before, float after, float needTick) {
        return Math.round((before - after) / needTick);
    }

    /** The number of times under {@code key} of {@code saved}; none when the key is missing. */
    private static int timesIn(CompoundTag saved, String key) {
        List<Long> times = DinosaurSaveGameTests.timesOf(saved, key);
        return times == null ? 0 : times.size();
    }

    /** everyWayOfSpawningStartsFull: how an animal comes into the world. */
    private enum WayToSpawn {
        DEBUG_SPAWN {
            @Override
            Dinosaur spawn(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
                return DebugToolGameTests.debugSpawn(
                        helper, EntityType.getKey(type).getPath() + " female");
            }
        },
        PREPARE_SPAWN {
            @Override
            Dinosaur spawn(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
                return GrowthGameTests.spawn(helper, type, 1);
            }
        },
        PLACED_EGG {
            @Override
            Dinosaur spawn(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
                ItemStack egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
                DefaultBase.cleanGenome(type).saveTo(egg);
                return EggTestSupport.hatchEgg(helper, egg);
            }
        },
        SUMMON {
            @Override
            Dinosaur spawn(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
                return WalkScenes.summon(helper, type, GrowthGameTests.MIDDLE);
            }
        };

        abstract Dinosaur spawn(GameTestHelper helper, EntityType<? extends Dinosaur> type);
    }

    /**
     * A dinosaur made as {@code /summon} makes one lives through its next new day (the tester
     * report of rounds 6 and 7: a summoned animal starved at the next dawn). {@code /summon}
     * loads the animal through its entity type alone, from a tag that holds only its id, so no
     * need bar and no species profile is saved, and then runs vanilla's spawn set-up
     * ({@link WalkScenes#summon}). After its first server tick the test runs the new-day path
     * once, which takes one hunger and one thirst step: the animal must still live, with a diet
     * from its species file and with hunger and thirst above 0.
     *
     * <p>A second Velociraptor comes from {@code /summon} with data, {@code {hunger_bar: 50f}}
     * ({@link WalkScenes#loadDinosaur}): it keeps the hunger it was given and starts with a full
     * thirst bar, which the data does not name. The hunger is half of its bar, as the data names no
     * maximum. The checks allow the need ticks that can fall due on the animal's first ticks
     * ({@link HealingGameTests#FILLED_FRACTION}).
     *
     * <p>The test sets the clock to {@link #MORNING_DAY_TIME} of world day 0, because an earlier
     * test can leave any time of any day.
     */
    public static void summonedDinosaurLivesPastDawn(GameTestHelper helper) {
        summonedDinosaurLivesPastDawnAt(helper, MORNING_DAY_TIME);
    }

    /**
     * {@link #summonedDinosaurLivesPastDawn} on the evening of world day 3 ({@link #LATE_CLOCK}),
     * a clock that an earlier test can leave: the GameTest server does not reset the clock
     * between tests, and the clock also runs while a test waits for its chunks. A new day takes
     * one thirst tick and drops the day's thirst times that are already past (Task 11). Before
     * that, every time of the day was due at once, and the need schedule ticked each due time on
     * every tick until it removed it, one a tick: in 4 ticks thirst fell by 16 ticks of 100 / 3 /
     * 5, more than the full bar (Task 9).
     */
    public static void summonedDinosaurLivesPastDawnAfterALateClock(GameTestHelper helper) {
        summonedDinosaurLivesPastDawnAt(helper, LATE_CLOCK);
    }

    /** The steps of {@link #summonedDinosaurLivesPastDawn}, with the clock set to {@code clock}. */
    private static void summonedDinosaurLivesPastDawnAt(GameTestHelper helper, long clock) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(clock);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur raptor = WalkScenes.summon(helper, type, HealingGameTests.SPECIES_POS);
        CompoundTag hungry = new CompoundTag();
        hungry.putFloat(HealingGameTests.HUNGER_BAR_KEY, SUMMONED_HUNGER_PERCENT);
        Dinosaur given = WalkScenes.loadDinosaur(helper, type, hungry, SUMMONED_WITH_DATA_POS);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    checkGivenBars(helper, given);
                    raptor.isNewDay = true;
                })
                .thenExecuteAfter(NEW_DAY_TICKS, () -> {
                    helper.assertFalse(raptor.isNewDay, "the new-day path did not run");
                    // A starved animal gets health 0, then die(): not alive, in the dying pose.
                    helper.assertTrue(raptor.isAlive() && raptor.getPose() != Pose.DYING,
                            "the summoned Velociraptor died on its new day");
                    helper.assertTrue(raptor.getDinoDiet() != null,
                            "the summoned Velociraptor has no diet");
                    helper.assertTrue(DinoNeedsUtils.getCurrentHunger(raptor) > 0F,
                            "the summoned Velociraptor's hunger is 0");
                    helper.assertTrue(DinoNeedsUtils.getCurrentThirst(raptor) > 0F,
                            "the summoned Velociraptor's thirst is 0");
                })
                .thenSucceed();
    }

    /**
     * summonedDinosaurLivesPastDawn: the animal summoned with {@code hunger_bar} kept that
     * hunger (no higher, and above 0 after any need ticks), and its thirst bar was filled.
     */
    private static void checkGivenBars(GameTestHelper helper, Dinosaur given) {
        float hunger = DinoNeedsUtils.getCurrentHunger(given);
        float share = SUMMONED_HUNGER_PERCENT / HealingGameTests.WHOLE_PERCENT;
        float most = share * DinoNeedsUtils.getMaxHunger(given);
        helper.assertTrue(hunger > 0F && hunger <= most,
                "the hunger given to /summon was not kept: " + hunger);
        float thirst = DinoNeedsUtils.getCurrentThirst(given);
        float maxThirst = DinoNeedsUtils.getMaxThirst(given);
        helper.assertTrue(thirst >= maxThirst * HealingGameTests.FILLED_FRACTION,
                "the thirst that /summon did not name is not full: " + thirst + " of "
                        + maxThirst);
    }

    /**
     * {@code Eat} on an animal with no diet: a data pack reload can take a live animal's diet
     * away while it still holds a wanted food item. With the Gallimimus record left out, a new
     * Gallimimus has the fallback record, whose diet {@code projectnublar:none} names no diet
     * file. It is hungry and holds the wheat at its feet as its wanted item. {@code Eat}'s own
     * start check ({@code tryStart}, the path the brain runs) returns false and does not throw;
     * without its guard it threw, which in a brain tick is a server crash. The brain then ticks
     * {@link #EAT_WATCH_TICKS} with the memory held, past the first bite of a meal, and the wheat
     * is not eaten. The test replaces the species records and puts them back as
     * {@link HealingGameTests#aSpeciesWithNoRecordUsesTheFallback} does.
     */
    public static void eatStopsWithoutADiet(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        try {
            Map<EntityType<?>, SpeciesData> withoutType = new HashMap<>(loaded);
            withoutType.remove(type);
            SpeciesRegistry.replace(withoutType);
            Dinosaur animal = helper.spawn(type, HealingGameTests.SPECIES_POS);
            animal.setStartingNeeds(HUNGRY_SHARE * DinoNeedsUtils.getMaxHunger(animal),
                    DinoNeedsUtils.getMaxThirst(animal), DinoNeedsUtils.getMaxStamina(animal));
            ItemEntity food = helper.spawnItem(
                    Items.WHEAT, Vec3.atBottomCenterOf(HealingGameTests.SPECIES_POS));
            boolean[] holdFood = {false};
            // The food-item sensor drops the memory for an animal with no diet; hold it each tick.
            helper.onEachTick(() -> {
                if (holdFood[0] && food.isAlive()) {
                    BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
                }
            });
            helper.startSequence()
                    .thenExecuteAfter(SETTLE_TICKS,
                            SpeciesRecordSwap.restoringSpecies(loaded, () -> {
                                checkEatDoesNotStart(helper, animal, food);
                                holdFood[0] = true;
                            }))
                    .thenExecuteAfter(EAT_WATCH_TICKS, SpeciesRecordSwap.restoringSpecies(loaded,
                            () -> checkFoodLeftThenRestore(helper, animal, food, loaded)))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /**
     * eatStopsWithoutADiet: with the wanted food and hunger memories set, {@code Eat}'s start
     * check returns false. A throw fails the test; the wanted food memory goes first, so the
     * brain does not throw the same way in its next tick.
     */
    private static void checkEatDoesNotStart(GameTestHelper helper, Dinosaur animal,
                                             ItemEntity food) {
        helper.assertTrue(animal.getDinoDiet() == null, "the animal without a record has a diet");
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
        ServerLevel level = helper.getLevel();
        boolean started;
        try {
            started = new Eat<Dinosaur>().tryStart(level, animal, level.getGameTime());
        } catch (RuntimeException e) {
            BrainUtil.clearMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
            helper.fail("Eat's start check threw for an animal with no diet: " + e);
            return;
        }
        helper.assertFalse(started, "Eat started for an animal with no diet");
    }

    /** eatStopsWithoutADiet: the animal lives and the wheat lies there whole; restore. */
    private static void checkFoodLeftThenRestore(GameTestHelper helper, Dinosaur animal,
                                                 ItemEntity food,
                                                 Map<EntityType<?>, SpeciesData> loaded) {
        // A starved animal gets health 0, then die(): not alive, in the dying pose.
        helper.assertTrue(animal.isAlive() && animal.getPose() != Pose.DYING,
                "the Gallimimus without a diet died");
        helper.assertTrue(food.isAlive() && food.getItem().getCount() == 1,
                "the animal without a diet ate the wheat");
        SpeciesRegistry.replace(loaded);
    }

    /**
     * {@code Eat} uses the ground item up only when it feeds the animal. A Gallimimus, whose diet
     * holds wheat but no meat, starts {@code Eat} on the wheat at its feet ({@code tryStart}, the
     * path the brain runs). The item then becomes beef, as a data pack reload can take the food
     * out of the diet during a meal. The meal ends in the next tick, and the beef lies there whole
     * after the time of the first bite. The test drives an {@code Eat} of its own, each tick,
     * because the brain's {@code Eat} does not start on food outside the diet.
     */
    public static void eatLeavesFoodOutsideItsDiet(GameTestHelper helper) {
        Dinosaur animal = helper.spawn(EntityInit.GALLIMIMUS.get(), HealingGameTests.SPECIES_POS);
        ItemEntity food = helper.spawnItem(
                    Items.WHEAT, Vec3.atBottomCenterOf(HealingGameTests.SPECIES_POS));
        Eat<Dinosaur> eat = new Eat<>();
        ServerLevel level = helper.getLevel();
        helper.onEachTick(() -> {
            if (eat.getStatus() == Behavior.Status.RUNNING) {
                eat.tickOrStop(level, animal, level.getGameTime());
            }
        });
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS,
                        () -> startEatThenMakeTheFoodBeef(helper, animal, food, eat))
                .thenExecuteAfter(1, () -> helper.assertTrue(
                        eat.getStatus() == Behavior.Status.STOPPED, "Eat goes on with beef"))
                .thenExecuteAfter(EAT_WATCH_TICKS, () -> {
                    helper.assertTrue(food.isAlive() && food.getItem().is(Items.BEEF)
                                    && food.getItem().getCount() == 1,
                            "Eat used up beef, which the Gallimimus does not eat");
                })
                .thenSucceed();
    }

    /**
     * eatLeavesFoodOutsideItsDiet: with the wanted food and hunger memories set, {@code Eat}
     * starts on the wheat, which the diet holds; then the item becomes beef, which it does not.
     */
    private static void startEatThenMakeTheFoodBeef(GameTestHelper helper, Dinosaur animal,
                                                    ItemEntity food, Eat<Dinosaur> eat) {
        helper.assertFalse(DinoNeedsUtils.inDiet(animal.getDinoDiet(),
                Items.BEEF.getDescriptionId()), "the Gallimimus diet holds beef");
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(eat.tryStart(level, animal, level.getGameTime()),
                "Eat did not start on the wheat at the Gallimimus' feet");
        food.setItem(new ItemStack(Items.BEEF));
    }

    /** everyWayOfSpawningStartsFull: a species with the full bars of its file. */
    private record FullBars(Supplier<? extends EntityType<? extends Dinosaur>> type, float hunger,
                            float thirst) {

        void check(GameTestHelper helper, Dinosaur animal, String who) {
            helper.assertValueEqual(DinoNeedsUtils.getMaxHunger(animal), this.hunger,
                    "the hunger maximum of " + who);
            helper.assertValueEqual(DinoNeedsUtils.getMaxThirst(animal), this.thirst,
                    "the thirst maximum of " + who);
            helper.assertValueEqual(DinoNeedsUtils.getCurrentHunger(animal), this.hunger,
                    "the hunger of " + who);
            helper.assertValueEqual(DinoNeedsUtils.getCurrentThirst(animal), this.thirst,
                    "the thirst of " + who);
        }
    }

    /** dinosaurAliveAtDawnGetsEveryNeedTick: an animal's hunger and thirst at one reading. */
    private record Bars(float hunger, float thirst) {

        /** The current hunger and thirst of {@code animal}. */
        static Bars of(Dinosaur animal) {
            return new Bars(DinoNeedsUtils.getCurrentHunger(animal),
                    DinoNeedsUtils.getCurrentThirst(animal));
        }
    }

    /** howLongAStarvingAnimalLives: an animal with water and no food, and the time of its death. */
    private static final class Starving {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        /** The ticks from the empty bar to the death; 0 while it lives. */
        private long diedAfter;

        Starving(GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos) {
            this.helper = helper;
            this.animal = GrowthGameTests.spawn(helper, type, pos, 1);
            helper.onEachTick(this::tick);
        }

        private void tick() {
            if (this.diedAfter == 0 && this.animal.isDeadOrDying()) {
                this.diedAfter = this.helper.getTick();
            }
            holdBars(this.animal, 0F, 1F);
        }

        void assertIsDead() {
            this.helper.assertTrue(this.diedAfter > 0, this.animal + " is alive");
        }

        void assertDiedWithin(long least, long most) {
            this.helper.assertTrue(this.diedAfter >= least && this.diedAfter <= most,
                    this.animal + " died after " + this.diedAfter + " ticks, not within " + least
                            + " to " + most);
        }
    }

    /** A number of hunger ticks and a number of thirst ticks. */
    private record NeedTicks(int hunger, int thirst) {
    }

    /** An animal's hunger times and thirst times of a day, each a time of day in ticks. */
    private record NeedTimes(List<Long> hunger, List<Long> thirst) {

        /** Keeps unmodifiable copies of both lists. */
        NeedTimes {
            hunger = List.copyOf(hunger);
            thirst = List.copyOf(thirst);
        }
    }
}
