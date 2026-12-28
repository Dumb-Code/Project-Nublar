package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.Codec;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueOutput;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * GameTests for what a dinosaur keeps through a save and a load, as after a relog or a chunk
 * reload (the lead's decision 7 of 2026-11-30: the day counter and the dead state are saved with
 * the animal; the lead's answers 2 and 3 of 2026-11-30: the day's hunger and thirst times and the
 * days without food and water are saved too). Each test saves a living animal as vanilla saves it
 * ({@link #save}) and loads copies of that data as a chunk load does
 * ({@code HerdGameTests.loadDinosaur}). Each runs in an empty environment of its own
 * ({@code ModGameTestProvider}, a species test). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 * <ul>
 * <li>{@code daycountsurvivessaveandload}</li>
 * <li>{@code starveddinosaurstaysdeadaftersaveandload}</li>
 * <li>{@code needtimesandcountssurvivesaveandload}</li>
 * <li>{@code thirstydinosaurstaysthirstyaftersaveandload}</li>
 * <li>{@code asavebeforethefirsttickkeepsfullbars}</li>
 * <li>{@code anoldsavekeepsitsshare}</li>
 * <li>{@code asaveoftodayroundtrips}</li>
 * </ul>
 * The tests that set the world's clock run only on the GameTest server: with {@code /test run}
 * in a normal world they fail at once and change nothing
 * ({@code HerdGameTests.requireClockChangeAllowed}). They are all but
 * {@code starveddinosaurstaysdeadaftersaveandload}.
 */
public final class DinosaurSaveGameTests {

    /** First walkable layer of the herd arena ({@code HerdGameTests.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;
    /**
     * A morning day time, as the herd tests set it: the test sets the clock itself, so no dawn
     * falls inside its few ticks.
     */
    private static final long MORNING_DAY_TIME = 1000L;
    /** Ticks in a Minecraft day ({@code Dinosaur.DAY_LENGTH}). */
    private static final long DAY_LENGTH_TICKS = 24_000L;
    /**
     * The clock of the tests that check saved days: the morning of world day 3. The saved day, 3,
     * is not the day count's default 0, and the earlier days that the copies hold are 0 or more,
     * as in a real save.
     */
    private static final long DAY_THREE_MORNING = 3 * DAY_LENGTH_TICKS + MORNING_DAY_TIME;
    /** Ticks for an animal's first server tick, and the new-day check of that tick, to have run. */
    private static final int SETTLE_TICKS = 2;
    /** The save key of a dinosaur's day count ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String DAY_COUNT_KEY = "day_count";
    /** The save key of a dinosaur's hunger bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String HUNGER_BAR_KEY = "hunger_bar";
    /** The save key of a dinosaur's thirst bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String THIRST_BAR_KEY = "thirst_bar";
    private static final String STAMINA_BAR_KEY = "stamina_bar";
    /** The save keys of the maximum that a saved bar belongs to. */
    private static final String HUNGER_MAX_KEY = "hunger_max";
    private static final String THIRST_MAX_KEY = "thirst_max";
    /** The hunger and thirst maxima of two species files, one below and one above 100. */
    private static final Bars RAPTOR_BARS = new Bars(27F, 23F);
    private static final Bars BRACHIOSAURUS_BARS = new Bars(160F, 140F);
    /** Below 0.4 of the 149 of a Velociraptor: tired. */
    private static final float TIRED_STAMINA = 30F;
    /**
     * The save keys of a dinosaur's hunger and thirst times and days without food and water
     * ({@code Dinosaur.addAdditionalSaveData}).
     */
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";
    private static final String DAYS_WITHOUT_FOOD_KEY = "days_without_food";
    private static final String DAYS_WITHOUT_WATER_KEY = "days_without_water";
    /** Vanilla's save key of an entity's UUID ({@code Entity.saveWithoutId}). */
    private static final String UUID_KEY = "UUID";
    /** The day count a save without the {@link #DAY_COUNT_KEY} reads as in these checks. */
    private static final int NO_DAY_COUNT = -1;
    /** The days without food or water a save without their key reads as in these checks. */
    private static final int NO_COUNT = -1;
    /**
     * dayCountSurvivesSaveAndLoad: the dayBefore copy was saved one day ago, and one new day
     * makes an unfed animal's days without food 1.
     */
    private static final int ONE_DAY = 1;
    /** dayCountSurvivesSaveAndLoad: the daysBefore copy was saved this many days ago. */
    private static final int THREE_DAYS = 3;
    /**
     * starvedDinosaurStaysDeadAfterSaveAndLoad: the days without food or water that the need tick
     * gets, and the species' most days that it gets with them, so the tick kills the animal.
     */
    private static final int LAST_DAY = 1;
    /**
     * needTimesAndCountsSurviveSaveAndLoad: the fewest days without food and without water the
     * Velociraptor's record may give, so that its animals one day from death live until the new
     * day.
     */
    private static final int FEWEST_MOST_DAYS = 2;
    /** needTimesAndCountsSurviveSaveAndLoad: the kept animal's days without food and water. */
    private static final int KEPT_DAYS_WITHOUT_FOOD = 2;
    private static final int KEPT_DAYS_WITHOUT_WATER = 1;
    /**
     * needTimesAndCountsSurviveSaveAndLoad: the kept animal's hunger and thirst times, all later
     * than the test's morning, so none is due.
     */
    private static final List<Long> KEPT_HUNGER_TIMES = List.of(6000L, 9000L);
    private static final List<Long> KEPT_THIRST_TIMES = List.of(7000L);
    /**
     * needTimesAndCountsSurviveSaveAndLoad: the days without food and water of the animal that
     * ate and drank on the day of its save.
     */
    private static final int FED_AND_WATERED = 0;
    /**
     * needTimesAndCountsSurviveSaveAndLoad: the hunger and thirst time left from the day before,
     * late in that day, so not due on the test's morning.
     */
    private static final long YESTERDAYS_TIME = 23_000L;
    /** needTimesAndCountsSurviveSaveAndLoad: a bad days-without-food count. */
    private static final int NEGATIVE_COUNT = -5;
    /** needTimesAndCountsSurviveSaveAndLoad: more hunger times than a save may hold (100). */
    private static final int TOO_MANY_TIMES = 500;
    /** needTimesAndCountsSurviveSaveAndLoad: each of the too many hunger times. */
    private static final long BAD_VALUES_TIME = 6000L;
    /**
     * A list of longs, the form of the saved hunger and thirst times: it writes them into a test
     * copy and reads them from a save.
     */
    private static final Codec<List<Long>> TIMES_CODEC = Codec.LONG.listOf();
    /** The animal that the test saves: the middle of the arena. */
    private static final BlockPos SAVED_POS = new BlockPos(12, FLOOR_Y, 12);
    /** starvedDinosaurStaysDeadAfterSaveAndLoad: the animal that dies of thirst. */
    private static final BlockPos PARCHED_POS = new BlockPos(18, FLOOR_Y, 12);
    private static final BlockPos SAME_DAY_POS = new BlockPos(6, FLOOR_Y, 6);
    private static final BlockPos STARVING_POS = new BlockPos(18, FLOOR_Y, 6);
    private static final BlockPos DAY_BEFORE_POS = new BlockPos(6, FLOOR_Y, 18);
    private static final BlockPos DAYS_BEFORE_POS = new BlockPos(18, FLOOR_Y, 18);
    /** needTimesAndCountsSurviveSaveAndLoad: where each of its seven animals loads. */
    private static final BlockPos KEPT_POS = new BlockPos(6, FLOOR_Y, 6);
    private static final BlockPos STARVES_AT_DAWN_POS = new BlockPos(12, FLOOR_Y, 6);
    private static final BlockPos DIES_OF_THIRST_AT_DAWN_POS = new BlockPos(18, FLOOR_Y, 6);
    private static final BlockPos FED_YESTERDAY_POS = new BlockPos(6, FLOOR_Y, 18);
    private static final BlockPos SAVED_BEFORE_THIS_FIX_POS = new BlockPos(12, FLOOR_Y, 18);
    private static final BlockPos BAD_VALUES_POS = new BlockPos(18, FLOOR_Y, 18);
    private static final BlockPos RELOADED_BEFORE_FIRST_TICK_POS = new BlockPos(6, FLOOR_Y, 12);
    /** thirstyDinosaurStaysThirstyAfterSaveAndLoad: where each of its two animals loads. */
    private static final BlockPos THIRSTY_POS = new BlockPos(6, FLOOR_Y, 12);
    private static final BlockPos WATERED_POS = new BlockPos(18, FLOOR_Y, 12);

    private DinosaurSaveGameTests() {
        throw new AssertionError("no instances");
    }

    /**
     * A dinosaur saves the world day of its last new day as {@code day_count}, and a load keeps
     * it. A Velociraptor is summoned on the morning of day 3 and saved after its first tick: the
     * save holds today's day. Four copies of that save are loaded, the original is discarded
     * first:
     * <ul>
     * <li>{@code sameDay}, the save as it is: no new day runs, so it counts no day without food;</li>
     * <li>{@code starving}, with a hunger of 0 and today's day: no new day runs, so it lives;</li>
     * <li>{@code dayBefore}, saved one day before: exactly one new day runs, the count is 1;</li>
     * <li>{@code daysBefore}, saved three days before, as an animal unloaded for three dawns:
     * also exactly one new day, the count is 1, not 3.</li>
     * </ul>
     * Without the saved key, {@code sameDay} and {@code dayBefore} load the same, so one of them
     * fails on any world day. The summoned animal starts at day 0, so its first tick runs a new
     * day; each copy is loaded without the hunger and thirst times and the days without food and
     * water that this day gave the original ({@link #withoutNeedKeys}), so the day count alone
     * decides whether a new day runs.
     */
    public static void dayCountSurvivesSaveAndLoad(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_MORNING);
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur original = HerdGameTests.summon(helper, type, SAVED_POS);
        Copies[] copies = new Copies[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    CompoundTag saved = save(helper, original);
                    int savedDay = saved.getIntOr(DAY_COUNT_KEY, NO_DAY_COUNT);
                    helper.assertTrue(savedDay == today,
                            "the save's day_count is " + savedDay + ", not today's " + today);
                    original.discard();
                    copies[0] = loadCopies(helper, type, withoutNeedKeys(saved), today);
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    Copies loaded = copies[0];
                    helper.assertFalse(BrainUtil.hasMemory(loaded.sameDay(),
                                    MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get()),
                            "the copy loaded on its own day ran a new day");
                    helper.assertTrue(loaded.starving().isAlive()
                                    && !loaded.starving().isDeadOrDying(),
                            "the starving copy loaded on its own day died");
                    checkOneNewDay(helper, loaded.dayBefore(), "the copy saved one day before");
                    checkOneNewDay(helper, loaded.daysBefore(),
                            "the copy saved three days before");
                })
                .thenSucceed();
    }

    /** dayCountSurvivesSaveAndLoad: loads the four copies of {@code saved}. */
    private static Copies loadCopies(GameTestHelper helper, EntityType<? extends Dinosaur> type,
                                     CompoundTag saved, int today) {
        CompoundTag starving = copyOf(saved);
        starving.putFloat(HUNGER_BAR_KEY, 0F);
        CompoundTag dayBefore = copyOf(saved);
        dayBefore.putInt(DAY_COUNT_KEY, today - ONE_DAY);
        CompoundTag daysBefore = copyOf(saved);
        daysBefore.putInt(DAY_COUNT_KEY, today - THREE_DAYS);
        return new Copies(
                HerdGameTests.loadDinosaur(helper, type, copyOf(saved), SAME_DAY_POS),
                HerdGameTests.loadDinosaur(helper, type, starving, STARVING_POS),
                HerdGameTests.loadDinosaur(helper, type, dayBefore, DAY_BEFORE_POS),
                HerdGameTests.loadDinosaur(helper, type, daysBefore, DAYS_BEFORE_POS));
    }

    /**
     * dayCountSurvivesSaveAndLoad: exactly one new day ran for {@code animal}, which ate nothing,
     * so its days without food are 1; and it lives.
     */
    private static void checkOneNewDay(GameTestHelper helper, Dinosaur animal, String who) {
        Integer days = BrainUtil.getMemory(animal, MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get());
        helper.assertTrue(days != null && days.intValue() == ONE_DAY,
                who + " counted " + days + " days without food, not " + ONE_DAY);
        helper.assertTrue(animal.isAlive(), who + " died");
    }

    /**
     * A dinosaur that dies of hunger or of thirst has health 0, as one killed by damage, and stays
     * dead through a save and a load (the lead, 2026-11-30). Two Velociraptors are summoned; after
     * their first tick one gets a hunger tick and the other a thirst tick at their last day
     * without food or water ({@code DinoNeedsUtils.tickHunger} and {@code tickThirst}). Both must
     * then have health 0 and not be alive. The one that starved is saved, discarded and loaded
     * again: after its first tick it is dead or dying, not alive, and has health 0.
     */
    public static void starvedDinosaurStaysDeadAfterSaveAndLoad(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur starved = HerdGameTests.summon(helper, type, SAVED_POS);
        Dinosaur parched = HerdGameTests.summon(helper, type, PARCHED_POS);
        Dinosaur[] loaded = new Dinosaur[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    DinoNeedsUtils.tickHunger(starved, LAST_DAY, LAST_DAY);
                    DinoNeedsUtils.tickThirst(parched, LAST_DAY, LAST_DAY);
                    checkDead(helper, starved, "the Velociraptor that starved");
                    checkDead(helper, parched, "the Velociraptor that died of thirst");
                    CompoundTag saved = save(helper, starved);
                    starved.discard();
                    loaded[0] = HerdGameTests.loadDinosaur(helper, type, copyOf(saved),
                            SAVED_POS);
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    helper.assertTrue(loaded[0].isDeadOrDying(),
                            "the starved Velociraptor is not dead or dying after its load");
                    checkDead(helper, loaded[0], "the starved Velociraptor after its load");
                })
                .thenSucceed();
    }

    /** {@code animal} has health 0 and is not alive. */
    static void checkDead(GameTestHelper helper, Dinosaur animal, String who) {
        helper.assertFalse(animal.isAlive(), who + " is alive");
        helper.assertTrue(animal.getHealth() == 0F, who + " has health " + animal.getHealth());
    }

    /**
     * A dinosaur saves the times of day of the hunger and thirst ticks left today and its days
     * without food and water, and a load keeps them (the lead's answers 2 and 3 of 2026-11-30):
     * after a relog it gets hungry and thirsty at the same times of day, and an unfed animal
     * starves on its day. A Velociraptor is summoned on the morning of day 3, saved after its
     * first tick and discarded. Seven animals load from copies of that save without the UUID, the
     * day count and the four need keys, each with only the keys named here:
     * <ul>
     * <li>{@code kept}: today's day, 2 days without food and 1 without water, hunger times 6000
     * and 9000 and thirst time 7000 (none due this morning): its memories are 2 and 1, and it
     * saves the same four values again;</li>
     * <li>{@code starvesAtDawn}: yesterday's day and one day less than the species' most days
     * without food: the one new day makes the count that most, and it starves;</li>
     * <li>{@code diesOfThirstAtDawn}: the same for water: it dies of thirst;</li>
     * <li>{@code fedYesterday}: yesterday's day, counts of 0 and times of 23,000: it lives, both
     * memories are 1, and the new day's times replace the old ones;</li>
     * <li>{@code savedBeforeThisFix}: none of the five keys, as a save from before them or
     * {@code /summon}: it lives as before, and saves today's day;</li>
     * <li>{@code badValues}: today's day, a count of -5 and 500 hunger times: it lives, and saves
     * no count and no hunger times;</li>
     * <li>{@code reloadedBeforeFirstTick}: the keys of {@code kept}, saved again before its first
     * tick, as a chunk that is loaded but not ticking saves it, and loaded from that save: the
     * save holds the four values, and the animal ends as {@code kept} does.</li>
     * </ul>
     * Without the saved keys, {@code kept} saves none of the four values and
     * {@code starvesAtDawn} counts from 0, so it lives.
     */
    public static void needTimesAndCountsSurviveSaveAndLoad(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_MORNING);
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_LENGTH_TICKS);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        SpeciesData.CarriedOver needs = SpeciesRegistry.get(type).carriedOver();
        helper.assertTrue(needs.maxDaysWithoutFood() >= FEWEST_MOST_DAYS
                        && needs.maxDaysWithoutWater() >= FEWEST_MOST_DAYS,
                "the Velociraptor's most days without food and water, "
                        + needs.maxDaysWithoutFood() + " and " + needs.maxDaysWithoutWater()
                        + ", are not both " + FEWEST_MOST_DAYS + " or more");
        Dinosaur original = HerdGameTests.summon(helper, type, SAVED_POS);
        NeedCopies[] copies = new NeedCopies[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    CompoundTag bare = withoutNeedKeys(save(helper, original));
                    bare.remove(DAY_COUNT_KEY);
                    original.discard();
                    copies[0] = loadNeedCopies(helper, bare, today, needs);
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    NeedCopies loaded = copies[0];
                    checkKept(helper, loaded.kept(), "the kept copy");
                    checkKept(helper, loaded.reloadedBeforeFirstTick(),
                            "the copy reloaded before its first tick");
                    checkDead(helper, loaded.starvesAtDawn(),
                            "the Velociraptor one day from starving");
                    checkDead(helper, loaded.diesOfThirstAtDawn(),
                            "the Velociraptor one day from dying of thirst");
                    checkFedYesterday(helper, loaded.fedYesterday());
                    checkSavedBeforeThisFix(helper, loaded.savedBeforeThisFix(), today);
                    checkBadValues(helper, loaded.badValues());
                })
                .thenSucceed();
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: loads the seven animals from copies of {@code bare}.
     */
    private static NeedCopies loadNeedCopies(GameTestHelper helper, CompoundTag bare, int today,
                                             SpeciesData.CarriedOver needs) {
        int yesterday = today - ONE_DAY;
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        CompoundTag starves = savedYesterdayWith(bare, yesterday, DAYS_WITHOUT_FOOD_KEY,
                needs.maxDaysWithoutFood() - ONE_DAY);
        CompoundTag parched = savedYesterdayWith(bare, yesterday, DAYS_WITHOUT_WATER_KEY,
                needs.maxDaysWithoutWater() - ONE_DAY);
        return new NeedCopies(
                HerdGameTests.loadDinosaur(helper, type, keptTag(bare, today), KEPT_POS),
                HerdGameTests.loadDinosaur(helper, type, starves, STARVES_AT_DAWN_POS),
                HerdGameTests.loadDinosaur(helper, type, parched, DIES_OF_THIRST_AT_DAWN_POS),
                HerdGameTests.loadDinosaur(helper, type, fedYesterdayTag(bare, yesterday),
                        FED_YESTERDAY_POS),
                HerdGameTests.loadDinosaur(helper, type, bare.copy(), SAVED_BEFORE_THIS_FIX_POS),
                HerdGameTests.loadDinosaur(helper, type, badValuesTag(bare, today),
                        BAD_VALUES_POS),
                reloadBeforeFirstTick(helper, keptTag(bare, today)));
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: loads {@code tag}, saves the animal again before its
     * first tick, as a chunk that is loaded but not ticking saves it, checks that save and loads
     * it once more.
     */
    private static Dinosaur reloadBeforeFirstTick(GameTestHelper helper, CompoundTag tag) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur unticked = HerdGameTests.loadDinosaur(helper, type, tag,
                RELOADED_BEFORE_FIRST_TICK_POS);
        CompoundTag saved = save(helper, unticked);
        unticked.discard();
        checkKeptSave(helper, saved, "the copy saved before its first tick");
        return HerdGameTests.loadDinosaur(helper, type, copyOf(saved),
                RELOADED_BEFORE_FIRST_TICK_POS);
    }

    /** needTimesAndCountsSurviveSaveAndLoad: the kept animal's data. */
    private static CompoundTag keptTag(CompoundTag bare, int today) {
        CompoundTag kept = bare.copy();
        kept.putInt(DAY_COUNT_KEY, today);
        kept.putInt(DAYS_WITHOUT_FOOD_KEY, KEPT_DAYS_WITHOUT_FOOD);
        kept.putInt(DAYS_WITHOUT_WATER_KEY, KEPT_DAYS_WITHOUT_WATER);
        putTimes(kept, HUNGER_TIMES_KEY, KEPT_HUNGER_TIMES);
        putTimes(kept, THIRST_TIMES_KEY, KEPT_THIRST_TIMES);
        return kept;
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: data saved on {@code yesterday} with one count,
     * {@code count} under {@code countKey}.
     */
    private static CompoundTag savedYesterdayWith(CompoundTag bare, int yesterday, String countKey,
                                                  int count) {
        CompoundTag tag = bare.copy();
        tag.putInt(DAY_COUNT_KEY, yesterday);
        tag.putInt(countKey, count);
        return tag;
    }

    /** needTimesAndCountsSurviveSaveAndLoad: the data of the animal that ate and drank. */
    private static CompoundTag fedYesterdayTag(CompoundTag bare, int yesterday) {
        CompoundTag fed = savedYesterdayWith(bare, yesterday, DAYS_WITHOUT_FOOD_KEY,
                FED_AND_WATERED);
        fed.putInt(DAYS_WITHOUT_WATER_KEY, FED_AND_WATERED);
        putTimes(fed, HUNGER_TIMES_KEY, List.of(YESTERDAYS_TIME));
        putTimes(fed, THIRST_TIMES_KEY, List.of(YESTERDAYS_TIME));
        return fed;
    }

    /** needTimesAndCountsSurviveSaveAndLoad: data with a bad count and too many hunger times. */
    private static CompoundTag badValuesTag(CompoundTag bare, int today) {
        CompoundTag bad = bare.copy();
        bad.putInt(DAY_COUNT_KEY, today);
        bad.putInt(DAYS_WITHOUT_FOOD_KEY, NEGATIVE_COUNT);
        putTimes(bad, HUNGER_TIMES_KEY, Collections.nCopies(TOO_MANY_TIMES, BAD_VALUES_TIME));
        return bad;
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: an animal loaded with the kept animal's keys has the
     * saved counts as memories, and saves the same counts and times again.
     */
    private static void checkKept(GameTestHelper helper, Dinosaur kept, String who) {
        Integer food = BrainUtil.getMemory(kept, MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get());
        Integer water = BrainUtil.getMemory(kept,
                MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get());
        helper.assertTrue(food != null && food.intValue() == KEPT_DAYS_WITHOUT_FOOD,
                who + "'s days without food are " + food);
        helper.assertTrue(water != null && water.intValue() == KEPT_DAYS_WITHOUT_WATER,
                who + "'s days without water are " + water);
        checkKeptSave(helper, save(helper, kept), who);
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: {@code saved} holds the kept animal's hunger and
     * thirst times, then its days without food and water.
     */
    private static void checkKeptSave(GameTestHelper helper, CompoundTag saved, String who) {
        List<Long> hungerTimes = timesOf(saved, HUNGER_TIMES_KEY);
        List<Long> thirstTimes = timesOf(saved, THIRST_TIMES_KEY);
        helper.assertTrue(KEPT_HUNGER_TIMES.equals(hungerTimes),
                who + " saved hunger_times " + hungerTimes);
        helper.assertTrue(KEPT_THIRST_TIMES.equals(thirstTimes),
                who + " saved thirst_times " + thirstTimes);
        int savedFood = saved.getIntOr(DAYS_WITHOUT_FOOD_KEY, NO_COUNT);
        int savedWater = saved.getIntOr(DAYS_WITHOUT_WATER_KEY, NO_COUNT);
        helper.assertTrue(savedFood == KEPT_DAYS_WITHOUT_FOOD,
                who + " saved days_without_food " + savedFood);
        helper.assertTrue(savedWater == KEPT_DAYS_WITHOUT_WATER,
                who + " saved days_without_water " + savedWater);
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: the animal that ate and drank lives, counted one day
     * without each, and saves none of the day before's times.
     */
    private static void checkFedYesterday(GameTestHelper helper, Dinosaur fed) {
        helper.assertTrue(fed.isAlive(), "the copy fed the day before died");
        Integer food = BrainUtil.getMemory(fed, MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get());
        Integer water = BrainUtil.getMemory(fed, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get());
        helper.assertTrue(food != null && food.intValue() == ONE_DAY,
                "the copy fed the day before counted " + food + " days without food");
        helper.assertTrue(water != null && water.intValue() == ONE_DAY,
                "the copy fed the day before counted " + water + " days without water");
        CompoundTag saved = save(helper, fed);
        List<Long> hungerTimes = timesOf(saved, HUNGER_TIMES_KEY);
        List<Long> thirstTimes = timesOf(saved, THIRST_TIMES_KEY);
        helper.assertTrue(hungerTimes != null && !hungerTimes.contains(YESTERDAYS_TIME),
                "the copy fed the day before saved hunger_times " + hungerTimes);
        helper.assertTrue(thirstTimes != null && !thirstTimes.contains(YESTERDAYS_TIME),
                "the copy fed the day before saved thirst_times " + thirstTimes);
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: the animal saved without the five keys lives as
     * before them, and saves today's day.
     */
    private static void checkSavedBeforeThisFix(GameTestHelper helper, Dinosaur animal,
                                                int today) {
        helper.assertTrue(animal.isAlive(), "the copy saved before the need keys died");
        Integer food = BrainUtil.getMemory(animal,
                MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get());
        helper.assertTrue(food == null || food.intValue() == ONE_DAY,
                "the copy saved before the need keys counted " + food + " days without food");
        int savedDay = save(helper, animal).getIntOr(DAY_COUNT_KEY, NO_DAY_COUNT);
        helper.assertTrue(savedDay == today,
                "the copy saved before the need keys saved day_count " + savedDay);
    }

    /**
     * needTimesAndCountsSurviveSaveAndLoad: the animal with bad values lives, and saves no count
     * and no hunger times.
     */
    private static void checkBadValues(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(animal.isAlive(), "the copy with bad need values died");
        CompoundTag saved = save(helper, animal);
        helper.assertFalse(saved.contains(DAYS_WITHOUT_FOOD_KEY),
                "the copy with bad need values saved days_without_food "
                        + saved.getIntOr(DAYS_WITHOUT_FOOD_KEY, NO_COUNT));
        List<Long> hungerTimes = timesOf(saved, HUNGER_TIMES_KEY);
        helper.assertTrue(hungerTimes != null && hungerTimes.isEmpty(),
                "the copy with bad need values saved hunger_times " + hungerTimes);
    }

    /**
     * A thirsty dinosaur stays thirsty through a save and a load on the day of its save, and the
     * load takes no thirst tick. The {@code IS_THIRSTY} memory, which the walk to water and the
     * drink need, is not saved. A load on the day of the save runs no new day, so before the fix
     * an animal with no thirst time left that day got the memory again only at the next dawn: it
     * ignored water until then. A Velociraptor is summoned on the morning of day 3; the thirst
     * tick of its first new day makes it thirsty. It is saved and discarded, and two animals load
     * from copies of that save with today's day and no hunger or thirst time left today:
     * <ul>
     * <li>{@code thirsty}, the save as it is: it has the memory, and its thirst is the saved
     * thirst. Its stamina is low, so it is tired again too: {@code IS_TIRED} is not saved
     * either;</li>
     * <li>{@code watered}, with a full thirst bar, as an animal that drank after its last thirst
     * tick: it does not have the memory. Its stamina is full, so it is not tired.</li>
     * </ul>
     */
    public static void thirstyDinosaurStaysThirstyAfterSaveAndLoad(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(DAY_THREE_MORNING);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur original = HerdGameTests.summon(helper, type, SAVED_POS);
        ThirstCopies[] copies = new ThirstCopies[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    helper.assertTrue(isThirsty(original),
                            "the summoned Velociraptor is not thirsty after its new day");
                    float maxThirst = DinoNeedsUtils.getMaxThirst(original);
                    CompoundTag saved = withNoTimesLeft(save(helper, original));
                    original.discard();
                    copies[0] = loadThirstCopies(helper, saved, maxThirst);
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    ThirstCopies loaded = copies[0];
                    String thirstyName = "the thirsty copy loaded on the day of its save";
                    helper.assertTrue(isThirsty(loaded.thirsty()), thirstyName + " is not thirsty");
                    float thirst = DinoNeedsUtils.getCurrentThirst(loaded.thirsty());
                    helper.assertTrue(thirst >= loaded.savedThirst(), thirstyName
                            + " took a thirst tick: thirst " + thirst + ", saved "
                            + loaded.savedThirst());
                    helper.assertFalse(isThirsty(loaded.watered()),
                            "the copy with a full thirst bar is thirsty");
                    helper.assertTrue(isTired(loaded.thirsty()),
                            "the copy with little stamina is not tired");
                    helper.assertFalse(isTired(loaded.watered()),
                            "the copy with full stamina is tired");
                })
                .thenSucceed();
    }

    /**
     * thirstyDinosaurStaysThirstyAfterSaveAndLoad: loads the thirsty copy of {@code saved}, whose
     * thirst bar must be below {@code maxThirst}, and the copy with the bar at {@code maxThirst}.
     */
    private static ThirstCopies loadThirstCopies(GameTestHelper helper, CompoundTag saved,
                                                 float maxThirst) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        float savedThirst = saved.getFloatOr(THIRST_BAR_KEY, maxThirst);
        helper.assertTrue(savedThirst < maxThirst, "the summoned Velociraptor saved thirst "
                + savedThirst + ", not below its maximum " + maxThirst);
        CompoundTag thirsty = saved.copy();
        thirsty.putFloat(STAMINA_BAR_KEY, TIRED_STAMINA);
        CompoundTag watered = saved.copy();
        watered.putFloat(THIRST_BAR_KEY, maxThirst);
        return new ThirstCopies(
                HerdGameTests.loadDinosaur(helper, type, thirsty, THIRSTY_POS), savedThirst,
                HerdGameTests.loadDinosaur(helper, type, watered, WATERED_POS));
    }

    /**
     * thirstyDinosaurStaysThirstyAfterSaveAndLoad: a copy of {@code saved} without the UUID
     * ({@link #copyOf}) and with no hunger or thirst time left today.
     */
    private static CompoundTag withNoTimesLeft(CompoundTag saved) {
        CompoundTag copy = copyOf(saved);
        putTimes(copy, HUNGER_TIMES_KEY, List.of());
        putTimes(copy, THIRST_TIMES_KEY, List.of());
        return copy;
    }

    /**
     * An animal that is saved before its first tick, as in a chunk that is loaded but not ticking,
     * is full after the load. Its save holds the full bars and the maxima of its species. That
     * holds for an animal of {@code Dinosaur.prepareSpawn} and for one of {@code /summon}. Before,
     * a summoned one saved bars of 0.
     */
    public static void aSaveBeforeTheFirstTickKeepsFullBars(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(MORNING_DAY_TIME);
        EntityType<? extends Dinosaur> raptor = EntityInit.VELOCIRAPTOR.get();
        EntityType<? extends Dinosaur> brachiosaurus = EntityInit.BRACHIOSAURUS.get();
        List<Loaded> loaded = List.of(
                reloadUnticked(helper, raptor, GrowthGameTests.spawn(helper, raptor, 1),
                        RAPTOR_BARS, SAME_DAY_POS),
                reloadUnticked(helper, raptor, HerdGameTests.summon(helper, raptor, SAVED_POS),
                        RAPTOR_BARS, STARVING_POS),
                reloadUnticked(helper, brachiosaurus,
                        GrowthGameTests.spawn(helper, brachiosaurus, 0), BRACHIOSAURUS_BARS,
                        DAY_BEFORE_POS),
                reloadUnticked(helper, brachiosaurus,
                        HerdGameTests.summon(helper, brachiosaurus, SAVED_POS),
                        BRACHIOSAURUS_BARS, DAYS_BEFORE_POS));

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> checkBars(helper, loaded))
                .thenSucceed();
    }

    /** Saves an animal that has not ticked, checks the bars of the save and loads it. */
    private static Loaded reloadUnticked(GameTestHelper helper, EntityType<? extends Dinosaur> type,
                                         Dinosaur unticked, Bars full, BlockPos pos) {
        CompoundTag saved = save(helper, unticked);
        unticked.discard();
        helper.assertValueEqual(Bars.savedIn(saved, HUNGER_BAR_KEY, THIRST_BAR_KEY), full,
                "the bars in the save before the first tick");
        helper.assertValueEqual(Bars.savedIn(saved, HUNGER_MAX_KEY, THIRST_MAX_KEY), full,
                "the maxima in the save before the first tick");
        return new Loaded(HerdGameTests.loadDinosaur(helper, type, copyOf(saved), pos), full);
    }

    /**
     * A save from before the maxima were saved had bars of 100 for every species. The animal
     * keeps its share: half of the hunger bar and a quarter of the thirst bar of its species now,
     * at the load and after the first tick. Its next save names the maxima, and loads the same.
     */
    public static void anOldSaveKeepsItsShare(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(MORNING_DAY_TIME);
        CompoundTag old = new CompoundTag();
        old.putFloat(HUNGER_BAR_KEY, 50F);
        old.putFloat(THIRST_BAR_KEY, 25F);
        List<Loaded> loaded = List.of(
                new Loaded(HerdGameTests.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(),
                        old.copy(), SAME_DAY_POS), new Bars(13.5F, 5.75F)),
                new Loaded(HerdGameTests.loadDinosaur(helper, EntityInit.BRACHIOSAURUS.get(),
                        old.copy(), DAYS_BEFORE_POS), new Bars(80F, 35F)));
        checkBars(helper, loaded);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    checkBars(helper, loaded);
                    CompoundTag next = save(helper, loaded.getFirst().animal());
                    helper.assertValueEqual(Bars.savedIn(next, HUNGER_MAX_KEY, THIRST_MAX_KEY),
                            RAPTOR_BARS, "the maxima in the next save");
                    checkBars(helper, List.of(new Loaded(
                            HerdGameTests.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(),
                                    copyOf(next), SAVED_POS),
                            loaded.getFirst().expected())));
                })
                .thenSucceed();
    }

    /** The bars of a save of today come back to the last digit, also after a second save. */
    public static void aSaveOfTodayRoundTrips(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(MORNING_DAY_TIME);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur original = GrowthGameTests.spawn(helper, type, 1);
        // Thirds and sevenths have no exact float.
        Bars bars = new Bars(27F / 7F, 23F / 3F);
        DinoNeedsUtils.setCurrentHunger(original, bars.hunger());
        DinoNeedsUtils.setCurrentThirst(original, bars.thirst());
        CompoundTag saved = save(helper, original);
        original.discard();
        Dinosaur once = HerdGameTests.loadDinosaur(helper, type, copyOf(saved), SAVED_POS);
        checkBars(helper, List.of(new Loaded(once, bars)));

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    checkBars(helper, List.of(new Loaded(once, bars)));
                    CompoundTag again = save(helper, once);
                    once.discard();
                    checkBars(helper, List.of(new Loaded(
                            HerdGameTests.loadDinosaur(helper, type, copyOf(again), SAVED_POS),
                            bars)));
                })
                .thenSucceed();
    }

    /** Each loaded animal has exactly its expected bars. */
    private static void checkBars(GameTestHelper helper, List<Loaded> animals) {
        for (Loaded loaded : animals) {
            helper.assertValueEqual(Bars.of(loaded.animal()), loaded.expected(),
                    "the bars of " + loaded.animal());
        }
    }

    /** Whether {@code animal} has the {@code IS_THIRSTY} memory. */
    private static boolean isThirsty(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get());
    }

    /** Whether {@code animal} has the {@code IS_TIRED} memory. */
    private static boolean isTired(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_TIRED.get());
    }

    /** Saves {@code animal} as vanilla saves an entity in a chunk, without its type id. */
    static CompoundTag save(GameTestHelper helper, Dinosaur animal) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess());
        animal.saveWithoutId(output);
        return output.buildResult();
    }

    /**
     * A copy of {@code saved} without the UUID: the level refuses a second entity with a UUID it
     * knows, and the copies of one save would share it.
     */
    private static CompoundTag copyOf(CompoundTag saved) {
        CompoundTag copy = saved.copy();
        copy.remove(UUID_KEY);
        return copy;
    }

    /**
     * A copy of {@code saved} without the UUID ({@link #copyOf}) and without the hunger and
     * thirst times and the days without food and water, as a save from before those keys.
     */
    private static CompoundTag withoutNeedKeys(CompoundTag saved) {
        CompoundTag copy = copyOf(saved);
        copy.remove(HUNGER_TIMES_KEY);
        copy.remove(THIRST_TIMES_KEY);
        copy.remove(DAYS_WITHOUT_FOOD_KEY);
        copy.remove(DAYS_WITHOUT_WATER_KEY);
        return copy;
    }

    /** Puts {@code times} under {@code key} of {@code tag} as a save writes a list of longs. */
    static void putTimes(CompoundTag tag, String key, List<Long> times) {
        tag.put(key, TIMES_CODEC.encodeStart(NbtOps.INSTANCE, times).getOrThrow());
    }

    /**
     * The times under {@code key} of {@code saved}, or null when the key is missing or holds no
     * list of longs.
     */
    static @Nullable List<Long> timesOf(CompoundTag saved, String key) {
        Tag times = saved.get(key);
        if (times == null) {
            return null;
        }
        return TIMES_CODEC.parse(NbtOps.INSTANCE, times).result().orElse(null);
    }

    /** A hunger and a thirst bar, or their two maxima. */
    private record Bars(float hunger, float thirst) {

        /** The current bars of {@code animal}. */
        static Bars of(Dinosaur animal) {
            return new Bars(DinoNeedsUtils.getCurrentHunger(animal),
                    DinoNeedsUtils.getCurrentThirst(animal));
        }

        /** The two values of a save; -1 for a missing key. */
        static Bars savedIn(CompoundTag saved, String hungerKey, String thirstKey) {
            return new Bars(saved.getFloatOr(hungerKey, -1F), saved.getFloatOr(thirstKey, -1F));
        }
    }

    /** An animal that a test loaded, and the bars that it must have. */
    private record Loaded(Dinosaur animal, Bars expected) {
    }

    /** dayCountSurvivesSaveAndLoad: the four animals loaded from copies of one save. */
    private record Copies(Dinosaur sameDay, Dinosaur starving, Dinosaur dayBefore,
                          Dinosaur daysBefore) {
    }

    /** needTimesAndCountsSurviveSaveAndLoad: the seven animals loaded from copies of one save. */
    private record NeedCopies(Dinosaur kept, Dinosaur starvesAtDawn, Dinosaur diesOfThirstAtDawn,
                              Dinosaur fedYesterday, Dinosaur savedBeforeThisFix,
                              Dinosaur badValues, Dinosaur reloadedBeforeFirstTick) {
    }

    /**
     * thirstyDinosaurStaysThirstyAfterSaveAndLoad: the two animals loaded from copies of one save,
     * and the thirst that the thirsty copy's data held.
     */
    private record ThirstCopies(Dinosaur thirsty, float savedThirst, Dinosaur watered) {
    }
}
