package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.List;
import java.util.function.Supplier;

/**
 * GameTests for a dinosaur's hunger and thirst bars and their ticks: the new day
 * ({@code Dinosaur.processNewDay}) and the day's hunger and thirst times, and for the loaded food
 * animal tags. Each runs in an empty environment of its own
 * ({@code ModGameTestProvider}, a species test). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 * <ul>
 * <li>{@code dinosaurdiesonceofthirstandhunger}</li>
 * <li>{@code latedinosaurgetsnoearlierneedticks}</li>
 * <li>{@code dinosauraliveatdawngetseveryneedtick}</li>
 * <li>{@code severaldueneedtimesgiveonetickeach}</li>
 * <li>{@code deaddinosaurgetsnodueneedtick}</li>
 * <li>{@code everywayofspawningstartsfull}</li>
 * <li>{@code fedfromatenthitfillstoitsmaximumandnotabove}</li>
 * <li>{@code sipandgrazecountnomealandnodrink}</li>
 * <li>{@code anemptybardoesnotkillatthenextstep}</li>
 * <li>{@code alivinganimalkeepsitsshareofanewmaximum}</li>
 * <li>{@code foodsourcetagsholdtheiranimals}</li>
 * </ul>
 * A test that sets the world's clock runs only on the GameTest server: with
 * {@code /test run} in a normal world it fails at once and changes nothing
 * ({@code HerdGameTests.requireClockChangeAllowed}).
 */
public final class DinosaurNeedGameTests {

    /** First walkable layer of the herd arena ({@code HerdGameTests.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;
    /** Ticks in a Minecraft day ({@code Dinosaur.DAY_LENGTH}). */
    private static final long DAY_LENGTH_TICKS = 24_000L;
    /** A morning day time, as the herd tests set it. */
    private static final long MORNING_DAY_TIME = 1000L;
    /** The morning of world day 3: a day after day 0, so a day before it is day 2. */
    private static final long DAY_THREE_MORNING = 3 * DAY_LENGTH_TICKS + MORNING_DAY_TIME;
    /** Ticks for an animal's first server tick, and the new day of that tick, to have run. */
    private static final int SETTLE_TICKS = 2;
    /** One day: the data of the dying animals was saved one day before the test's day. */
    private static final int ONE_DAY = 1;
    /** The days without food of the animal that ate on the day of its save. */
    private static final int FED = 0;
    /**
     * The hunger and thirst time left from the day before in the dying animals' data: late in
     * that day, so not due on the test's morning.
     */
    private static final List<Long> YESTERDAYS_TIMES = List.of(23_000L);
    /** The save keys of a dinosaur's day count and need data ({@code Dinosaur}). */
    private static final String DAY_COUNT_KEY = "day_count";
    private static final String DAYS_WITHOUT_FOOD_KEY = "days_without_food";
    private static final String DAYS_WITHOUT_WATER_KEY = "days_without_water";
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";
    /**
     * dinosaurDiesOnceOfThirstAndHunger: the name of the animal that dies of both, so that the
     * server log shows its death message apart from the others.
     */
    private static final String DIES_OF_BOTH_NAME = "Velociraptor dying of thirst and hunger";
    private static final BlockPos DIES_OF_BOTH_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos DIES_OF_THIRST_POS = new BlockPos(16, FLOOR_Y, 12);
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
     * severalDueNeedTimesGiveOneTickEach and deadDinosaurGetsNoDueNeedTick: the late afternoon of
     * world day 3, later than every past time of the tests and earlier than every later time.
     */
    private static final long DAY_THREE_AFTERNOON = 3 * DAY_LENGTH_TICKS + 11_000L;
    /**
     * severalDueNeedTimesGiveOneTickEach: ticks from the animals' load to the check, more than
     * the 4 ticks in which the old schedule loop gave 4 due thirst times 10 thirst ticks.
     */
    private static final int DUE_CHECK_TICKS = 10;
    /** severalDueNeedTimesGiveOneTickEach: 4 thirst times of the day, all past at its time. */
    private static final List<Long> PAST_THIRST_TIMES = List.of(2_000L, 4_000L, 6_000L, 8_000L);
    /** severalDueNeedTimesGiveOneTickEach: 3 hunger times of the day, all past at its time. */
    private static final List<Long> PAST_HUNGER_TIMES = List.of(3_000L, 5_000L, 7_000L);
    /**
     * severalDueNeedTimesGiveOneTickEach: one thirst time past at the test's time (the first) and
     * three later ones ({@link #LATER_THIRST_TIMES}).
     */
    private static final List<Long> ONE_DUE_THIRST_TIMES =
            List.of(6_000L, 11_500L, 11_700L, 11_900L);
    /** severalDueNeedTimesGiveOneTickEach: the thirst times still ahead at the check. */
    private static final List<Long> LATER_THIRST_TIMES = List.of(11_500L, 11_700L, 11_900L);
    private static final BlockPos ALL_DUE_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos ONE_DUE_POS = new BlockPos(16, FLOOR_Y, 12);
    /** deadDinosaurGetsNoDueNeedTick: two thirst times past at the test's time. */
    private static final List<Long> TWO_PAST_THIRST_TIMES = List.of(2_000L, 4_000L);
    /** deadDinosaurGetsNoDueNeedTick: one hunger time past at the test's time. */
    private static final List<Long> ONE_PAST_HUNGER_TIME = List.of(3_000L);
    /** No hunger or thirst time. */
    private static final List<Long> NO_TIMES = List.of();
    /** An animal with no hunger time and no thirst time. */
    private static final NeedTimes NO_NEED_TIMES = new NeedTimes(NO_TIMES, NO_TIMES);
    /** The days without water of an animal that drank on the day of its save. */
    private static final int DRANK = 0;
    /** deadDinosaurGetsNoDueNeedTick: the one thirst tick of a new day. */
    private static final int NEW_DAY_TICK = 1;
    /**
     * deadDinosaurGetsNoDueNeedTick: the name of the animal that dies at a due thirst time, so
     * that the server log shows its death message apart from the others.
     */
    private static final String DIES_AT_DUE_TIME_NAME =
            "Velociraptor dying of thirst at a due time";
    private static final BlockPos DIES_AT_DUE_TIME_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos DIES_OF_HUNGER_AT_DAWN_POS = new BlockPos(16, FLOOR_Y, 12);
    /** Room for the float rounding of a need bar. */
    private static final float BAR_TOLERANCE = 0.01F;

    /** everyWayOfSpawningStartsFull: a bar below the old 100 and one above it. */
    private static final List<FullBars> FULL_BARS = List.of(
            new FullBars(EntityInit.VELOCIRAPTOR, 27F, 23F),
            new FullBars(EntityInit.BRACHIOSAURUS, 160F, 140F));

    private DinosaurNeedGameTests() {
        throw new AssertionError("no instances");
    }

    /**
     * A dinosaur that dies of thirst and of hunger in the same tick dies once (the lead's
     * decision D466): after a death from a need, no further need tick, new-day step or schedule
     * entry runs on it, so {@code die} runs once and an owner gets one message. Two Velociraptors
     * load on the morning of day 3 from data saved the day before, with the day before's hunger
     * and thirst times ({@link #YESTERDAYS_TIMES}), as a chunk loads them:
     * <ul>
     * <li>{@code diesOfBoth}: one day less than the species' most days without food and without
     * water. Its first tick runs the new day, which makes both counts that most: it dies of
     * thirst, and the hunger tick that would kill it a second time does not run;</li>
     * <li>{@code diesOfThirst}: the same for water, but it ate on the day before: it dies of
     * thirst, and its hunger bar stays full, as no hunger tick runs after the death.</li>
     * </ul>
     * Both have health 0 and are not alive, and both save the day before's times: the new day
     * rolls no new times after the death. {@code diesOfBoth} has a name of its own
     * ({@link #DIES_OF_BOTH_NAME}), so the server log shows its one death message.
     */
    public static void dinosaurDiesOnceOfThirstAndHunger(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_MORNING);
        int yesterday = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS)
                - ONE_DAY;
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SpeciesData.CarriedOver needs = SpeciesRegistry.get(type).carriedOver();
        int lastFoodDay = needs.maxDaysWithoutFood() - ONE_DAY;
        int lastWaterDay = needs.maxDaysWithoutWater() - ONE_DAY;
        Dinosaur diesOfBoth = HerdGameTests.loadDinosaur(helper, type,
                savedOn(yesterday, lastFoodDay, lastWaterDay), DIES_OF_BOTH_POS);
        diesOfBoth.setCustomName(Component.literal(DIES_OF_BOTH_NAME));
        Dinosaur diesOfThirst = HerdGameTests.loadDinosaur(helper, type,
                savedOn(yesterday, FED, lastWaterDay), DIES_OF_THIRST_POS);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    DinosaurSaveGameTests.checkDead(helper, diesOfBoth,
                            "the Velociraptor at its last day without food and water");
                    DinosaurSaveGameTests.checkDead(helper, diesOfThirst,
                            "the Velociraptor at its last day without water");
                    float hunger = DinoNeedsUtils.getCurrentHunger(diesOfThirst);
                    float maxHunger = DinoNeedsUtils.getMaxHunger(diesOfThirst);
                    helper.assertTrue(hunger >= maxHunger,
                            "the Velociraptor that died of thirst got a hunger tick after its "
                                    + "death: hunger " + hunger + " of " + maxHunger);
                    checkNoNewTimes(helper, diesOfBoth, "the Velociraptor that died of both");
                    checkNoNewTimes(helper, diesOfThirst, "the Velociraptor that died of thirst");
                })
                .thenSucceed();
    }

    /**
     * dinosaurDiesOnceOfThirstAndHunger: data saved on {@code day} with these days without food
     * and without water, and the day before's hunger and thirst times.
     */
    private static CompoundTag savedOn(int day, int daysWithoutFood, int daysWithoutWater) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(DAY_COUNT_KEY, day);
        tag.putInt(DAYS_WITHOUT_FOOD_KEY, daysWithoutFood);
        tag.putInt(DAYS_WITHOUT_WATER_KEY, daysWithoutWater);
        DinosaurSaveGameTests.putTimes(tag, HUNGER_TIMES_KEY, YESTERDAYS_TIMES);
        DinosaurSaveGameTests.putTimes(tag, THIRST_TIMES_KEY, YESTERDAYS_TIMES);
        return tag;
    }

    /**
     * dinosaurDiesOnceOfThirstAndHunger: the dead {@code animal} saves the times it loaded, so
     * its new day rolled no new times after its death.
     */
    private static void checkNoNewTimes(GameTestHelper helper, Dinosaur animal, String who) {
        CompoundTag saved = DinosaurSaveGameTests.save(helper, animal);
        List<Long> hungerTimes = DinosaurSaveGameTests.timesOf(saved, HUNGER_TIMES_KEY);
        List<Long> thirstTimes = DinosaurSaveGameTests.timesOf(saved, THIRST_TIMES_KEY);
        helper.assertTrue(YESTERDAYS_TIMES.equals(hungerTimes),
                who + " saved hunger_times " + hungerTimes + " after its death");
        helper.assertTrue(YESTERDAYS_TIMES.equals(thirstTimes),
                who + " saved thirst_times " + thirstTimes + " after its death");
    }

    /**
     * A dinosaur that appears late in the day gets only the hunger and thirst ticks still ahead
     * of that time of day, not the day's earlier ticks at once (Task 9, finding 2). The clock is
     * set to the evening of day 3 ({@link #DAY_THREE_EVENING}). Two Velociraptors appear:
     * <ul>
     * <li>{@code summoned}, as {@code /summon} makes one: its day count starts at 0;</li>
     * <li>{@code loadedLate}, loaded from data saved the day before, as a chunk loads an animal
     * that was unloaded over the dawn.</li>
     * </ul>
     * Each runs a new day on its first tick, which takes one hunger and one thirst tick. After
     * {@link #LATE_CHECK_TICKS} ticks each lives, and its hunger and thirst are within one need
     * tick of full. Before the fix each took 11 thirst ticks in its first 4 ticks: 73 % of
     * its bar.
     */
    public static void lateDinosaurGetsNoEarlierNeedTicks(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_EVENING);
        int yesterday = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS)
                - ONE_DAY;
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SpeciesData.CarriedOver needs = SpeciesRegistry.get(type).carriedOver();
        Dinosaur summoned = HerdGameTests.summon(helper, type, SUMMONED_LATE_POS);
        CompoundTag savedYesterday = new CompoundTag();
        savedYesterday.putInt(DAY_COUNT_KEY, yesterday);
        Dinosaur loadedLate = HerdGameTests.loadDinosaur(helper, type, savedYesterday,
                LOADED_LATE_POS);

        helper.startSequence()
                .thenExecuteAfter(LATE_CHECK_TICKS, () -> {
                    checkWithinOneTickOfFull(helper, loadedLate, needs,
                            "the Velociraptor loaded in the evening");
                    checkWithinOneTickOfFull(helper, summoned, needs,
                            "the Velociraptor summoned in the evening");
                })
                .thenSucceed();
    }

    /**
     * lateDinosaurGetsNoEarlierNeedTicks: {@code animal} lives, and its hunger and thirst are
     * each at most one need tick below the bar's maximum.
     */
    private static void checkWithinOneTickOfFull(GameTestHelper helper, Dinosaur animal,
                                                 SpeciesData.CarriedOver needs, String who) {
        helper.assertTrue(animal.isAlive(), who + " died");
        float thirst = DinoNeedsUtils.getCurrentThirst(animal);
        float maxThirst = DinoNeedsUtils.getMaxThirst(animal);
        float thirstTick =
                needTick(maxThirst, needs.maxDaysWithoutWater(), needs.drinkRatePerDay());
        helper.assertTrue(thirst >= maxThirst - thirstTick - BAR_TOLERANCE,
                who + "'s thirst is " + thirst + " of " + maxThirst
                        + ": more than one thirst tick of " + thirstTick + " lost");
        float hunger = DinoNeedsUtils.getCurrentHunger(animal);
        float maxHunger = DinoNeedsUtils.getMaxHunger(animal);
        float hungerTick = needTick(maxHunger, needs.maxDaysWithoutFood(), needs.eatRatePerDay());
        helper.assertTrue(hunger >= maxHunger - hungerTick - BAR_TOLERANCE,
                who + "'s hunger is " + hunger + " of " + maxHunger
                        + ": more than one hunger tick of " + hungerTick + " lost");
    }

    /**
     * A dinosaur that lives through a dawn gets every hunger and thirst tick of the new day: the
     * new day drops only the times already past, and at dawn the time of day is 0. A Velociraptor
     * is summoned {@link #SUMMON_BEFORE_DAWN_TICKS} ticks before the dawn of day 3; its first
     * tick runs day 2's new day so late that no time of that day is left. The test reads its
     * hunger and thirst {@link #READ_BEFORE_DAWN_TICKS} ticks before dawn, and again
     * {@link #READ_AFTER_DAWN_TICKS} ticks after dawn, when it also saves the animal. For hunger
     * and for thirst, the ticks the animal took between the readings (the dawn's own tick, and
     * any new time already due) plus the times its save holds must be the species'
     * {@code eat_rate_per_day} or {@code drink_rate_per_day}: the full number of a day.
     */
    public static void dinosaurAliveAtDawnGetsEveryNeedTick(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_DAWN - SUMMON_BEFORE_DAWN_TICKS);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SpeciesData.CarriedOver needs = SpeciesRegistry.get(type).carriedOver();
        Dinosaur animal = HerdGameTests.summon(helper, type, AT_DAWN_POS);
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
                                    needs.maxDaysWithoutFood(), needs.eatRatePerDay()))
                            + timesIn(saved, HUNGER_TIMES_KEY);
                    int thirstTicks = ticksTaken(beforeDawn[0].thirst(), afterDawn.thirst(),
                            needTick(DinoNeedsUtils.getMaxThirst(animal),
                                    needs.maxDaysWithoutWater(), needs.drinkRatePerDay()))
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
     * Each hunger or thirst time of a dinosaur that is due gives one need tick and is removed: n
     * due times give n ticks, also when several are due in the same tick. That happens when an
     * animal loads on the day of its save after its chunk was unloaded past some of its times, or
     * after a {@code /time add} within a day. Two Velociraptors load on the late afternoon of
     * day 3 ({@link #DAY_THREE_AFTERNOON}) from data saved that day, so no new day runs:
     * <ul>
     * <li>{@code allDue}, with 4 thirst times and 3 hunger times, all past: after
     * {@link #DUE_CHECK_TICKS} ticks its thirst fell by exactly 4 thirst ticks and its hunger by
     * exactly 3 hunger ticks, and it saves no time. Before the fix every due time ticked on each
     * tick until its turn to be removed: 10 thirst ticks and 6 hunger ticks;</li>
     * <li>{@code oneDue}, with one past thirst time and three later ones: exactly one thirst
     * tick, and it saves the three later times.</li>
     * </ul>
     */
    public static void severalDueNeedTimesGiveOneTickEach(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_AFTERNOON);
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur allDue = HerdGameTests.loadDinosaur(helper, type,
                savedWithTimes(today, new NeedTimes(PAST_HUNGER_TIMES, PAST_THIRST_TIMES)),
                ALL_DUE_POS);
        Dinosaur oneDue = HerdGameTests.loadDinosaur(helper, type,
                savedWithTimes(today, new NeedTimes(NO_TIMES, ONE_DUE_THIRST_TIMES)),
                ONE_DUE_POS);

        helper.startSequence()
                .thenExecuteAfter(DUE_CHECK_TICKS, () -> {
                    String allDueName = "the Velociraptor with 4 due thirst and 3 due hunger times";
                    checkTicksTaken(helper, allDue,
                            new NeedTicks(PAST_HUNGER_TIMES.size(), PAST_THIRST_TIMES.size()),
                            allDueName);
                    checkSavedTimes(helper, allDue, NO_NEED_TIMES, allDueName);
                    String oneDueName = "the Velociraptor with 1 due and 3 later thirst times";
                    checkTicksTaken(helper, oneDue, new NeedTicks(0, 1), oneDueName);
                    checkSavedTimes(helper, oneDue, new NeedTimes(NO_TIMES, LATER_THIRST_TIMES),
                            oneDueName);
                })
                .thenSucceed();
    }

    /**
     * A dinosaur that dies of a need gets no further need tick from a hunger or thirst time due
     * in the same tick (the lead's decision D466), and those due times are removed all the same.
     * Two Velociraptors load on the late afternoon of day 3 ({@link #DAY_THREE_AFTERNOON}):
     * <ul>
     * <li>{@code diesAtDueTime}, saved that day at the species' most days without water, with two
     * past thirst times and one past hunger time: the first due thirst time kills it. The second
     * gives no second
     * death: its name ({@link #DIES_AT_DUE_TIME_NAME}) shows its one death message in the server
     * log. The due hunger time gives no hunger tick: its hunger bar stays full;</li>
     * <li>{@code diesOfHungerAtDawn}, saved the day before at one day less than the species' most
     * days without food, with water that day and two of that day's thirst times not yet used: its
     * new day takes one thirst tick and then kills it of hunger, before it rolls new times. The
     * two old thirst times, past at this time of day, give the dead animal no thirst tick.</li>
     * </ul>
     * Both are dead with health 0 and save no hunger or thirst time.
     */
    public static void deadDinosaurGetsNoDueNeedTick(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_AFTERNOON);
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SpeciesData.CarriedOver needs = SpeciesRegistry.get(type).carriedOver();
        CompoundTag lastWaterDay = savedWithTimes(today,
                new NeedTimes(ONE_PAST_HUNGER_TIME, TWO_PAST_THIRST_TIMES));
        lastWaterDay.putInt(DAYS_WITHOUT_WATER_KEY, needs.maxDaysWithoutWater());
        Dinosaur diesAtDueTime = HerdGameTests.loadDinosaur(helper, type, lastWaterDay,
                DIES_AT_DUE_TIME_POS);
        diesAtDueTime.setCustomName(Component.literal(DIES_AT_DUE_TIME_NAME));
        CompoundTag lastFoodDay = savedWithTimes(today - ONE_DAY,
                new NeedTimes(NO_TIMES, TWO_PAST_THIRST_TIMES));
        lastFoodDay.putInt(DAYS_WITHOUT_FOOD_KEY, needs.maxDaysWithoutFood() - ONE_DAY);
        lastFoodDay.putInt(DAYS_WITHOUT_WATER_KEY, DRANK);
        Dinosaur diesOfHungerAtDawn = HerdGameTests.loadDinosaur(helper, type, lastFoodDay,
                DIES_OF_HUNGER_AT_DAWN_POS);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    String atDueTime = "the Velociraptor that died of thirst at a due time";
                    DinosaurSaveGameTests.checkDead(helper, diesAtDueTime, atDueTime);
                    int hungerTicks = hungerTicksTaken(diesAtDueTime);
                    helper.assertTrue(hungerTicks == 0, atDueTime + " took " + hungerTicks
                            + " hunger ticks after its death");
                    checkSavedTimes(helper, diesAtDueTime, NO_NEED_TIMES, atDueTime);
                    String atDawn = "the Velociraptor that died of hunger at dawn";
                    DinosaurSaveGameTests.checkDead(helper, diesOfHungerAtDawn, atDawn);
                    int thirstTicks = thirstTicksTaken(diesOfHungerAtDawn);
                    helper.assertTrue(thirstTicks == NEW_DAY_TICK, atDawn + " took " + thirstTicks
                            + " thirst ticks, not only the one of its new day");
                    checkSavedTimes(helper, diesOfHungerAtDawn, NO_NEED_TIMES, atDawn);
                })
                .thenSucceed();
    }

    /**
     * A new animal starts with full bars, however it came: from {@code debug spawn}, from
     * {@code Dinosaur.prepareSpawn}, from a placed egg and from {@code /summon} without data. Its
     * bars are the {@code stats.hunger} and {@code stats.thirst} of its species, before its first
     * tick and after it. A Velociraptor has a smaller bar than the old 100, and a Brachiosaurus a
     * larger one. It is the morning of world day 0, so the first tick runs no new day.
     */
    public static void everyWayOfSpawningStartsFull(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING_DAY_TIME);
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
     * {@code sip} and {@code graze} add to a bar, up to its maximum, and count nothing: no meal,
     * and no day without food or water starts again. A full thirst bar ends the thirst.
     */
    public static void sipAndGrazeCountNoMealAndNoDrink(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        DinoNeedsUtils.setCurrentHunger(animal, 0F);
        DinoNeedsUtils.setCurrentThirst(animal, 0F);
        DinoNeedsUtils.updateHungryFlag(animal);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get(), ONE_DAY);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get(), ONE_DAY);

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
        for (var days : List.of(MemoryModuleTypeInit.DAYS_SINCE_LAST_FED,
                MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK)) {
            helper.assertValueEqual(BrainUtil.getMemory(animal, days.get()), ONE_DAY,
                    "the days without food or water");
        }
        animal.discard();
        helper.succeed();
    }

    /** The meals of the day that the animal counted. */
    private static int mealsOf(Dinosaur animal) {
        Integer meals = BrainUtil.getMemory(animal, MemoryModuleTypeInit.MEAL_COUNTER.get());
        return meals == null ? 0 : meals;
    }

    /**
     * An animal whose bar is empty lives through the next thirst or hunger step, and the bar stays
     * at 0: before, that step killed it.
     */
    public static void anEmptyBarDoesNotKillAtTheNextStep(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        SpeciesData.CarriedOver needs = animal.getSpeciesData().carriedOver();
        DinoNeedsUtils.setCurrentThirst(animal, 0F);
        DinoNeedsUtils.setCurrentHunger(animal, 0F);

        DinoNeedsUtils.tickThirst(animal, DRANK, needs.maxDaysWithoutWater());
        helper.assertTrue(animal.isAlive(), "the thirst step at an empty bar killed it");
        DinoNeedsUtils.tickHunger(animal, FED, needs.maxDaysWithoutFood());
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
     * severalDueNeedTimesGiveOneTickEach and deadDinosaurGetsNoDueNeedTick: data saved on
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
                needTick(maxHunger, needs.maxDaysWithoutFood(), needs.eatRatePerDay()));
    }

    /** The thirst ticks that {@code animal}, its thirst bar full at its load, took since. */
    private static int thirstTicksTaken(Dinosaur animal) {
        SpeciesData.CarriedOver needs = animal.getSpeciesData().carriedOver();
        float maxThirst = DinoNeedsUtils.getMaxThirst(animal);
        return ticksTaken(maxThirst, DinoNeedsUtils.getCurrentThirst(animal),
                needTick(maxThirst, needs.maxDaysWithoutWater(), needs.drinkRatePerDay()));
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
     * @param mostDays    the species' most days without food or water
     * @param ticksPerDay the species' {@code eat_rate_per_day} or {@code drink_rate_per_day}
     */
    private static float needTick(float maximum, int mostDays, double ticksPerDay) {
        return (float) (maximum / mostDays / ticksPerDay);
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
                return HerdGameTests.summon(helper, type, GrowthGameTests.MIDDLE);
            }
        };

        abstract Dinosaur spawn(GameTestHelper helper, EntityType<? extends Dinosaur> type);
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
