package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests for where a dinosaur drinks: at water, never at lava (F1.4d). Each species has three
 * tests: lava that replaces the water it found, lava alone, and lava that replaces the water during
 * a drink. Each test ends with a drink of real water, so it cannot pass with an animal that never
 * drinks.
 *
 * <p>The animal stands beside a pool of one block in the arena's floor, held in place, so it is
 * always near enough to drink and never touches the fluid. Its needs change only by a drink: it
 * loads with no hunger or thirst time left in a day that is not new, at a time when no species
 * sleeps. The tests set the world's clock, so they run only on the GameTest server, each in an
 * environment of its own.
 */
public final class DrinkGameTests {

    /** Ticks in a Minecraft day ({@code Dinosaur.DAY_LENGTH}). */
    private static final long DAY_LENGTH_TICKS = 24_000L;

    private static final int DAY = 3;

    /** The morning of {@link #DAY}: outside the sleep windows of all six species. */
    private static final long MORNING = DAY * DAY_LENGTH_TICKS + 1000L;

    /** The save keys of a dinosaur's day count and need data ({@code Dinosaur}). */
    private static final String DAY_COUNT_KEY = "day_count";

    private static final String THIRST_BAR_KEY = "thirst_bar";
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";

    /** The pool, in the arena's floor. */
    private static final BlockPos POOL = new BlockPos(13, 0, 12);

    /** A second pool, too far from the animal to drink from, so a thirsty animal walks to it. */
    private static final BlockPos FAR_POOL = new BlockPos(19, 0, 12);

    /** Where the animal stands: on the floor, about one block from the pool's centre. */
    private static final BlockPos BESIDE_POOL = new BlockPos(12, 1, 12);

    /** The thirst bars of the save data, which names no maximum: they are percents. */
    private static final float FULL_PERCENT = 100F;

    private static final float THIRSTY_PERCENT = 50F;

    /** The length of a drink: the delay of {@code Drink} in {@code Dinosaur.getIdleBehaviours}. */
    private static final int DRINK_TICKS = 100;

    private static final int HALF_DRINK_TICKS = DRINK_TICKS / 2;

    /** Ticks between two scans of the water sensor. */
    private static final int SCAN_TICKS = 20;

    /** Ticks for the animal's brain to have run after a change of the pool. */
    private static final int SETTLE_TICKS = 2;

    private DrinkGameTests() {
        throw new AssertionError("no instances");
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Brachiosaurus. */
    public static void aBrachiosaurusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.BRACHIOSAURUS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Dilophosaurus. */
    public static void aDilophosaurusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Gallimimus. */
    public static void aGallimimusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.GALLIMIMUS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Triceratops. */
    public static void aTriceratopsDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.TRICERATOPS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Tyrannosaurus. */
    public static void aTyrannosaurusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Velociraptor. */
    public static void aVelociraptorDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.VELOCIRAPTOR.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Brachiosaurus. */
    public static void aBrachiosaurusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.BRACHIOSAURUS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Dilophosaurus. */
    public static void aDilophosaurusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Gallimimus. */
    public static void aGallimimusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.GALLIMIMUS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Triceratops. */
    public static void aTriceratopsNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.TRICERATOPS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Tyrannosaurus. */
    public static void aTyrannosaurusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Velociraptor. */
    public static void aVelociraptorNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.VELOCIRAPTOR.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Brachiosaurus. */
    public static void aBrachiosaurusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.BRACHIOSAURUS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Dilophosaurus. */
    public static void aDilophosaurusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Gallimimus. */
    public static void aGallimimusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.GALLIMIMUS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Triceratops. */
    public static void aTriceratopsStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.TRICERATOPS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Tyrannosaurus. */
    public static void aTyrannosaurusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Velociraptor. */
    public static void aVelociraptorStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.VELOCIRAPTOR.get());
    }

    /**
     * The brain forgets water that turned to lava, in three cases, and the animal then drinks real
     * water.
     *
     * <ul>
     *   <li>Not thirsty, so neither the walk nor the drink reads the spot: the sensor alone forgets
     *       it, and no later scan brings it back.
     *   <li>Beside the spot, and thirsty from the tick in which the water turns to lava: for the
     *       length of a drink the animal neither drinks nor walks there. Before the fix the sensor
     *       kept the spot for good and the drink checked only the distance, so it drank the lava.
     *   <li>Thirsty, on its way to water too far off to drink from: the walk ends.
     * </ul>
     */
    private static void doesNotDrinkWhereWaterTurnedToLava(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = besidePool(helper, type, Blocks.WATER, FULL_PERCENT);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenWaitUntil(() -> checkFound(helper, animal, POOL))
                        .thenExecute(() -> helper.setBlock(POOL, Blocks.LAVA))
                        .thenIdle(SCAN_TICKS + SETTLE_TICKS)
                        .thenExecuteFor(2 * SCAN_TICKS, () -> checkHoldsNoSpot(helper, animal))
                        .thenExecute(() -> helper.setBlock(POOL, Blocks.WATER))
                        .thenWaitUntil(() -> checkFound(helper, animal, POOL))
                        .thenExecute(() -> makeThirstyAsWaterTurnsToLava(helper, animal))
                        .thenExecuteFor(SETTLE_TICKS, () -> checkDoesNotDrink(helper, animal))
                        .thenExecuteFor(DRINK_TICKS, () -> checkIgnoresLava(helper, animal, POOL))
                        .thenExecute(() -> helper.setBlock(FAR_POOL, Blocks.WATER))
                        .thenWaitUntil(() -> checkWalksTo(helper, animal, FAR_POOL))
                        .thenExecute(() -> helper.setBlock(FAR_POOL, Blocks.LAVA))
                        .thenIdle(SETTLE_TICKS)
                        .thenExecuteFor(
                                2 * SCAN_TICKS, () -> checkIgnoresLava(helper, animal, FAR_POOL));
        endWithADrinkOfWater(helper, sequence, animal);
    }

    /** Turns the water that the brain holds to lava and makes the animal thirsty, in one tick. */
    private static void makeThirstyAsWaterTurnsToLava(GameTestHelper helper, Dinosaur animal) {
        helper.setBlock(POOL, Blocks.LAVA);
        DinoNeedsUtils.setCurrentThirst(animal, thirstyBar(animal));
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    /**
     * A thirsty animal beside lava alone never takes it for water. A guard: the sensor's block test
     * refused lava before the fix too.
     */
    private static void neverPicksLavaAsADrinkSpot(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = besidePool(helper, type, Blocks.LAVA, THIRSTY_PERCENT);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteFor(
                                2 * SCAN_TICKS, () -> checkIgnoresLava(helper, animal, POOL));
        endWithADrinkOfWater(helper, sequence, animal);
    }

    /**
     * Water that turns to lava during a drink ends the drink: the animal stops at once and its
     * thirst bar does not fill. It stays thirsty, so it drinks again when the water is back.
     */
    private static void stopsItsDrinkWhenTheWaterTurnsToLava(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = besidePool(helper, type, Blocks.WATER, THIRSTY_PERCENT);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenWaitUntil(() -> checkDrinks(helper, animal))
                        .thenIdle(HALF_DRINK_TICKS)
                        .thenExecute(() -> checkDrinks(helper, animal))
                        .thenExecute(() -> helper.setBlock(POOL, Blocks.LAVA))
                        .thenIdle(SETTLE_TICKS)
                        .thenExecuteFor(DRINK_TICKS, () -> checkIgnoresLava(helper, animal, POOL));
        endWithADrinkOfWater(helper, sequence, animal);
    }

    /**
     * Ends a test of lava: the pool becomes water, and the animal drinks until its thirst bar
     * fills. So it was thirsty, near enough and free to drink all the time, and only the lava held
     * it back.
     */
    private static void endWithADrinkOfWater(
            GameTestHelper helper, GameTestSequence sequence, Dinosaur animal) {
        sequence.thenExecute(() -> helper.setBlock(POOL, Blocks.WATER))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                DinoNeedsUtils.getCurrentThirst(animal) > thirstyBar(animal),
                                "the animal does not drink the water"))
                .thenSucceed();
    }

    /**
     * Loads a {@code type} with this thirst, in percent, beside a pool of {@code fluid} and holds
     * it there.
     */
    private static Dinosaur besidePool(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            Block fluid,
            float thirstPercent) {
        HerdGameTests.requireClockChangeAllowed(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING);
        // The floor is one block thick; without a bed the fluid runs out below the arena.
        helper.setBlock(POOL.below(), Blocks.STONE);
        helper.setBlock(FAR_POOL.below(), Blocks.STONE);
        helper.setBlock(POOL, fluid);

        CompoundTag tag = new CompoundTag();
        tag.putInt(DAY_COUNT_KEY, DAY);
        tag.putFloat(THIRST_BAR_KEY, thirstPercent);
        DinosaurSaveGameTests.putTimes(tag, HUNGER_TIMES_KEY, List.of());
        DinosaurSaveGameTests.putTimes(tag, THIRST_TIMES_KEY, List.of());
        Dinosaur animal = HerdGameTests.loadDinosaur(helper, type, tag, BESIDE_POOL);
        animal.addEffect(
                new MobEffectInstance(
                        MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION));
        Vec3 place = animal.position();
        helper.onEachTick(() -> animal.setPos(place));
        return animal;
    }

    /** The animal holds no drink spot, does not walk to the lava in {@code pool}, or drink it. */
    private static void checkIgnoresLava(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        checkHoldsNoSpot(helper, animal);
        helper.assertFalse(walksTo(helper, animal, pool), "the animal walks to the lava");
        checkDoesNotDrink(helper, animal);
    }

    private static void checkHoldsNoSpot(GameTestHelper helper, Dinosaur animal) {
        BlockPos spot = foundWater(animal);
        // The water of a test beside this one stays, and the animal may find it.
        helper.assertTrue(
                spot == null || !helper.getBounds().contains(Vec3.atCenterOf(spot)),
                "the animal's brain holds a drink spot: " + spot);
    }

    /** The animal lives, is not in a drink, and its thirst bar did not fill. */
    private static void checkDoesNotDrink(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(animal.isAlive(), "the animal died");
        helper.assertFalse(isDrinking(animal), "the animal drinks the lava");
        float thirst = DinoNeedsUtils.getCurrentThirst(animal);
        helper.assertTrue(
                thirst <= thirstyBar(animal), "the lava filled the thirst bar to " + thirst);
    }

    /** The thirst bar of the animal at {@link #THIRSTY_PERCENT}. */
    private static float thirstyBar(Dinosaur animal) {
        return THIRSTY_PERCENT / FULL_PERCENT * DinoNeedsUtils.getMaxThirst(animal);
    }

    private static void checkDrinks(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(isDrinking(animal), "the animal does not drink the water");
    }

    private static void checkFound(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        helper.assertTrue(
                helper.absolutePos(pool).equals(foundWater(animal)),
                "the animal does not find the water");
    }

    private static void checkWalksTo(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        helper.assertTrue(
                walksTo(helper, animal, pool), "the thirsty animal does not walk to the water");
    }

    private static boolean isDrinking(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    /** Whether {@code pool} is the block that the animal's brain walks to. */
    private static boolean walksTo(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget().currentBlockPosition().equals(helper.absolutePos(pool));
    }

    /** The drink spot that the animal's brain holds, or null. */
    private static @Nullable BlockPos foundWater(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
    }
}
