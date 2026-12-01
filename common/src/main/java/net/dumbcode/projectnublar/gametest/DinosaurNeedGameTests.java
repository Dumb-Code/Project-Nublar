package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

import java.util.List;

/**
 * GameTests for a dinosaur's hunger and thirst ticks: the new day ({@code Dinosaur.processNewDay})
 * and the day's hunger and thirst times. Each runs in an empty environment of its own
 * ({@code ModGameTestProvider}, a species test). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 * <ul>
 * <li>{@code dinosaurdiesonceofthirstandhunger}</li>
 * <li>{@code latedinosaurgetsnoearlierneedticks}</li>
 * <li>{@code dinosauraliveatdawngetseveryneedtick}</li>
 * </ul>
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
     * The bar that a species' most days without food or water use up
     * ({@code DinoNeedsUtils.tickHunger} and {@code tickThirst}): one need tick takes this, split
     * over the most days and the ticks of a day.
     */
    private static final double STOMACH_CAPACITY = 100D;
    /** Room for the float rounding of a need bar. */
    private static final float BAR_TOLERANCE = 0.01F;

    private DinosaurNeedGameTests() {
        throw new AssertionError("no instances");
    }

    /**
     * A dinosaur that dies of thirst and of hunger in the same tick dies once (the lead's
     * decision D466): after a death from a need, no further need tick, new-day step or schedule
     * entry runs on it, so {@code die} runs once and sends one death message. Two Velociraptors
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
     * tick of full. Before the fix each took 11 thirst ticks in its first 4 ticks: 73 of a
     * 100-point bar.
     */
    public static void lateDinosaurGetsNoEarlierNeedTicks(GameTestHelper helper) {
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
        float thirstTick = needTick(needs.maxDaysWithoutWater(), needs.drinkRatePerDay());
        helper.assertTrue(thirst >= maxThirst - thirstTick - BAR_TOLERANCE,
                who + "'s thirst is " + thirst + " of " + maxThirst
                        + ": more than one thirst tick of " + thirstTick + " lost");
        float hunger = DinoNeedsUtils.getCurrentHunger(animal);
        float maxHunger = DinoNeedsUtils.getMaxHunger(animal);
        float hungerTick = needTick(needs.maxDaysWithoutFood(), needs.eatRatePerDay());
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
                            needTick(needs.maxDaysWithoutFood(), needs.eatRatePerDay()))
                            + timesIn(saved, HUNGER_TIMES_KEY);
                    int thirstTicks = ticksTaken(beforeDawn[0].thirst(), afterDawn.thirst(),
                            needTick(needs.maxDaysWithoutWater(), needs.drinkRatePerDay()))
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

    /** The overworld clock: world days times {@link #DAY_LENGTH_TICKS} plus the time of day. */
    private static long clock(GameTestHelper helper) {
        return helper.getLevel().getOverworldClockTime();
    }

    /**
     * The bar that one hunger or thirst tick takes, as {@code DinoNeedsUtils} computes it.
     *
     * @param mostDays    the species' most days without food or water
     * @param ticksPerDay the species' {@code eat_rate_per_day} or {@code drink_rate_per_day}
     */
    private static float needTick(int mostDays, double ticksPerDay) {
        return (float) (STOMACH_CAPACITY / mostDays / ticksPerDay);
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

    /** dinosaurAliveAtDawnGetsEveryNeedTick: an animal's hunger and thirst at one reading. */
    private record Bars(float hunger, float thirst) {

        /** The current hunger and thirst of {@code animal}. */
        static Bars of(Dinosaur animal) {
            return new Bars(DinoNeedsUtils.getCurrentHunger(animal),
                    DinoNeedsUtils.getCurrentThirst(animal));
        }
    }
}
