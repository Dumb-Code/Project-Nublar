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
}
