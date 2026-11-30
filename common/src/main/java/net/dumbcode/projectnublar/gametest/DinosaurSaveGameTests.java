package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueOutput;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests for what a dinosaur keeps through a save and a load, as after a relog or a chunk
 * reload (the lead's decision 7 of 2026-11-30: the day counter and the dead state are saved with
 * the animal). Each test saves a living animal as vanilla saves it ({@link #save}) and loads
 * copies of that data as a chunk load does ({@code HerdGameTests.loadDinosaur}). Each runs in an
 * empty environment of its own ({@code ModGameTestProvider}, a species test). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 * <ul>
 * <li>{@code daycountsurvivessaveandload}</li>
 * <li>{@code starveddinosaurstaysdeadaftersaveandload}</li>
 * </ul>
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
    /** Ticks for an animal's first server tick, and the new-day check of that tick, to have run. */
    private static final int SETTLE_TICKS = 2;
    /** The save key of a dinosaur's day count ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String DAY_COUNT_KEY = "day_count";
    /** The save key of a dinosaur's hunger bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String HUNGER_BAR_KEY = "hunger_bar";
    /** Vanilla's save key of an entity's UUID ({@code Entity.saveWithoutId}). */
    private static final String UUID_KEY = "UUID";
    /** The day count a save without the {@link #DAY_COUNT_KEY} reads as in these checks. */
    private static final int NO_DAY_COUNT = -1;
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
    /** The animal that the test saves: the middle of the arena. */
    private static final BlockPos SAVED_POS = new BlockPos(12, FLOOR_Y, 12);
    /** starvedDinosaurStaysDeadAfterSaveAndLoad: the animal that dies of thirst. */
    private static final BlockPos PARCHED_POS = new BlockPos(18, FLOOR_Y, 12);
    private static final BlockPos SAME_DAY_POS = new BlockPos(6, FLOOR_Y, 6);
    private static final BlockPos STARVING_POS = new BlockPos(18, FLOOR_Y, 6);
    private static final BlockPos DAY_BEFORE_POS = new BlockPos(6, FLOOR_Y, 18);
    private static final BlockPos DAYS_BEFORE_POS = new BlockPos(18, FLOOR_Y, 18);

    private DinosaurSaveGameTests() {
        throw new AssertionError("no instances");
    }

    /**
     * A dinosaur saves the world day of its last new day as {@code day_count}, and a load keeps
     * it. A Velociraptor is summoned on a morning and saved after its first tick: the save holds
     * today's day. Four copies of that save are loaded, the original is discarded first:
     * <ul>
     * <li>{@code sameDay}, the save as it is: no new day runs, so it counts no day without food;</li>
     * <li>{@code starving}, with a hunger of 0 and today's day: no new day runs, so it lives;</li>
     * <li>{@code dayBefore}, saved one day before: exactly one new day runs, the count is 1;</li>
     * <li>{@code daysBefore}, saved three days before, as an animal unloaded for three dawns:
     * also exactly one new day, the count is 1, not 3.</li>
     * </ul>
     * Without the saved key, {@code sameDay} and {@code dayBefore} load the same, so one of them
     * fails on any world day.
     */
    public static void dayCountSurvivesSaveAndLoad(GameTestHelper helper) {
        helper.setTime(MORNING_DAY_TIME);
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
                    copies[0] = loadCopies(helper, type, saved, today);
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

    /** starvedDinosaurStaysDeadAfterSaveAndLoad: {@code animal} has health 0 and is not alive. */
    private static void checkDead(GameTestHelper helper, Dinosaur animal, String who) {
        helper.assertFalse(animal.isAlive(), who + " is alive");
        helper.assertTrue(animal.getHealth() == 0F, who + " has health " + animal.getHealth());
    }

    /** Saves {@code animal} as vanilla saves an entity in a chunk, without its type id. */
    private static CompoundTag save(GameTestHelper helper, Dinosaur animal) {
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

    /** dayCountSurvivesSaveAndLoad: the four animals loaded from copies of one save. */
    private record Copies(Dinosaur sameDay, Dinosaur starving, Dinosaur dayBefore,
                          Dinosaur daysBefore) {
    }
}
