package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.GrowthGameTests.MIDDLE;
import static net.dumbcode.projectnublar.gametest.GrowthGameTests.RATIO_TOLERANCE;
import static net.dumbcode.projectnublar.gametest.GrowthGameTests.SETTLE_TICKS;
import static net.dumbcode.projectnublar.gametest.GrowthGameTests.TOLERANCE;
import static net.dumbcode.projectnublar.gametest.GrowthGameTests.VELOCIRAPTOR_HEALTH;
import static net.dumbcode.projectnublar.gametest.GrowthGameTests.assertNear;

import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.NublarSaveContainer;
import net.dumbcode.projectnublar.gametest.GrowthGameTests.RecordChange;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;

/**
 * GameTests of what a new {@code growth} block of a species file does to a living animal (F2.1): it
 * keeps its growth fraction and its days as an adult when the growth days change, and its body when
 * the base height changes. Run a test with {@code /test run projectnublar:<name>}, where the name
 * is the method name in lower case.
 *
 * <p>The Velociraptor grows for 29 days, and for 58 days in the changed record. Each test replaces
 * the species records, so it has an environment of its own.
 */
public final class GrowthReloadGameTests {
    private static final int DAYS = 29;
    private static final int LONGER_DAYS = 58;
    private static final long TICKS = 696_000;
    private static final long LONGER_TICKS = 1_392_000;

    /** A few ticks of growth between a change and its check. */
    private static final double FRACTION_TOLERANCE = 2.0E-5;

    private static final int AGE_TOLERANCE = 16;

    /** 17 passes of 0.06 blocks take a Triceratops from 0.96 to 1.98 blocks; and some room. */
    private static final int HELD_GROWTH_TICKS = 160;

    private static final String BIRTH_STAMP_KEY = "birth_stamp";
    private static final String GROWTH_TICKS_KEY = "growth_ticks";
    private static final String BASE_HEIGHT_KEY = "base_height";

    private GrowthReloadGameTests() {
        throw new AssertionError("No GrowthReloadGameTests instances");
    }

    /** An adult keeps its size, its health and its stage with a growth time twice as long. */
    public static void anAdultStaysAdultWhenItsGrowthTimeDoubles(GameTestHelper helper) {
        RecordChange record = velociraptorRecord(helper);
        Dinosaur adult = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);

        record.setGrowthDays(LONGER_DAYS);

        record.step(() -> checkAdult(helper, adult, "right after the reload")).run();
        helper.startSequence()
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> checkAdult(helper, adult, "two passes later")))
                .thenSucceed();
    }

    private static void checkAdult(GameTestHelper helper, Dinosaur animal, String when) {
        assertNear(helper, animal.getGrowthFraction(), 1, 0, "the fraction " + when);
        helper.assertTrue(animal.isAdult(), "the animal is not adult " + when);
        helper.assertValueEqual(animal.getGrowthStage(), 4, "the stage " + when);
        helper.assertValueEqual(animal.getAge(), 0, "vanilla's age " + when);
        assertNear(helper, BodyMass.heightBlocks(animal), 2.1, 0, "the height " + when);
        assertNear(helper, animal.getMaxHealth(), VELOCIRAPTOR_HEALTH, TOLERANCE, "max " + when);
        assertNear(helper, animal.getHealth(), VELOCIRAPTOR_HEALTH, TOLERANCE, "health " + when);
    }

    /**
     * A half grown animal stays half grown, and the 29 days that it had left are now 58 days × 0.5
     * = 29 days. A second reload with the same days moves nothing.
     */
    public static void aHalfGrownAnimalKeepsItsFractionWhenItsGrowthTimeDoubles(
            GameTestHelper helper) {
        RecordChange record = velociraptorRecord(helper);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0.5);
        double height = BodyMass.heightBlocks(animal);
        long[] stamp = new long[1];

        record.setGrowthDays(LONGER_DAYS);

        record.step(() -> checkHalfGrown(helper, animal, height, "right after the reload")).run();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.step(() -> {
                            checkHalfGrown(helper, animal, height, "one pass later");
                            // 0.25 of 58 days.
                            assertNear(helper, animal.getAge(), -348_000, AGE_TOLERANCE, "the age");
                            stamp[0] = animal.getEntityData().get(Dinosaur.BIRTH_STAMP);
                            record.setGrowthDays(LONGER_DAYS);
                        }))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> {
                            checkHalfGrown(helper, animal, height, "after the second reload");
                            helper.assertValueEqual(
                                    animal.getEntityData().get(Dinosaur.BIRTH_STAMP),
                                    stamp[0],
                                    "the birth stamp after the second reload");
                            animal.shiftBirthStamp(DAYS * (long) GrowthCurve.TICKS_PER_DAY);
                            checkAdult(helper, animal, "29 days later");
                        }))
                .thenSucceed();
    }

    /** The other way: with a growth time half as long, 14.5 days are left. */
    public static void aHalfGrownAnimalKeepsItsFractionWhenItsGrowthTimeHalves(
            GameTestHelper helper) {
        RecordChange record = velociraptorRecord(helper);
        record.setGrowthDays(LONGER_DAYS);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0.5);
        double height = BodyMass.heightBlocks(animal);

        record.setGrowthDays(DAYS);

        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> {
                            checkHalfGrown(helper, animal, height, "one pass later");
                            assertNear(helper, animal.getAge(), -174_000, AGE_TOLERANCE, "the age");
                            animal.shiftBirthStamp(TICKS / 4);
                            assertNear(
                                    helper,
                                    animal.getGrowthFraction(),
                                    0.75,
                                    FRACTION_TOLERANCE,
                                    "the fraction 7.25 days later");
                            animal.shiftBirthStamp(TICKS / 4);
                            checkAdult(helper, animal, "14.5 days later");
                        }))
                .thenSucceed();
    }

    /** With growth off the frozen age moves, and the animal grows on from the same fraction. */
    public static void aFrozenAnimalKeepsItsFractionWhenItsGrowthTimeDoubles(
            GameTestHelper helper) {
        RecordChange record = velociraptorRecord(helper);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0.5);
        double height = BodyMass.heightBlocks(animal);
        helper.assertValueEqual(frozenAge(animal), TICKS / 2, "the frozen age before the reload");

        record.setGrowthDays(LONGER_DAYS);

        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> {
                            checkHalfGrown(helper, animal, height, "one pass later");
                            helper.assertValueEqual(
                                    frozenAge(animal), LONGER_TICKS / 2, "the frozen age");
                            // The teardown of this test's environment puts the value back.
                            GrowthGameTests.growthSwitch().set(true);
                            animal.shiftBirthStamp(0);
                            checkHalfGrown(helper, animal, height, "with growth on again");
                            helper.assertValueEqual(frozenAge(animal), -1L, "no frozen age");
                        }))
                .thenSucceed();
    }

    /**
     * An animal that has been an adult for 4 days and 100 ticks has been one for as long after its
     * growth time gets longer and shorter, and with growth off: the frozen age moves with the
     * growth time. So its window for vitiligo does not start again.
     */
    public static void aFullyGrownAnimalKeepsItsAdultDaysWhenItsGrowthTimeChanges(
            GameTestHelper helper) {
        long adultTicks = 4L * GrowthCurve.TICKS_PER_DAY + 100;
        RecordChange record = velociraptorRecord(helper);
        // The teardown of this test's environment puts the value back.
        GrowthGameTests.growthSwitch().set(true);
        Dinosaur adult = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        adult.shiftBirthStamp(adultTicks);
        helper.assertValueEqual(adultTicks(helper, adult), adultTicks, "the time as an adult");

        record.step(
                        () -> {
                            for (int days : new int[] {LONGER_DAYS, 10, DAYS}) {
                                record.setGrowthDays(days);
                                adult.shiftBirthStamp(0);
                                String when = "with " + days + " growth days";
                                helper.assertValueEqual(
                                        adultTicks(helper, adult), adultTicks, when);
                                checkAdult(helper, adult, when);
                            }
                            GrowthGameTests.growthSwitch().set(false);
                            adult.shiftBirthStamp(0);
                            helper.assertValueEqual(
                                    frozenAge(adult), TICKS + adultTicks, "the frozen age");
                            record.setGrowthDays(LONGER_DAYS);
                        })
                .run();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> {
                            helper.assertValueEqual(
                                    frozenAge(adult),
                                    LONGER_TICKS + adultTicks,
                                    "the frozen age one pass later");
                            helper.assertValueEqual(
                                    adultTicks(helper, adult), adultTicks, "with growth off");
                        }))
                .thenSucceed();
    }

    /** How long an animal has been an adult, by its save and the growing time of the world. */
    private static long adultTicks(GameTestHelper helper, Dinosaur animal) {
        CompoundTag growth =
                GrowthGameTests.save(helper, animal).getCompoundOrEmpty(NublarSaveContainer.KEY);
        return GrowthClock.growingTime(helper.getLevel())
                - growth.getLongOr(BIRTH_STAMP_KEY, 0)
                - growth.getLongOr(GROWTH_TICKS_KEY, 0);
    }

    private static long frozenAge(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.FROZEN_AGE);
    }

    /** The growth days changed while the animal was not loaded. */
    public static void aSaveWithTheOldGrowthTimeLoadsWithTheSameFraction(GameTestHelper helper) {
        RecordChange record = velociraptorRecord(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur animal = GrowthGameTests.spawn(helper, type, 0.5);
        double height = BodyMass.heightBlocks(animal);
        CompoundTag saved = GrowthGameTests.save(helper, animal);
        animal.discard();
        helper.assertValueEqual(savedGrowthTicks(saved), TICKS, "the saved growth time");
        Dinosaur[] loaded = new Dinosaur[1];
        record.setGrowthDays(LONGER_DAYS);

        record.step(
                        () -> {
                            loaded[0] = GrowthGameTests.load(helper, type, saved);
                            checkHalfGrown(helper, loaded[0], height, "right after the load");
                        })
                .run();
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        record.lastStep(() -> {
                            checkHalfGrown(helper, loaded[0], height, "after the first tick");
                            helper.assertValueEqual(
                                    savedGrowthTicks(GrowthGameTests.save(helper, loaded[0])),
                                    LONGER_TICKS,
                                    "the growth time of the next save");
                        }))
                .thenSucceed();
    }

    /** A save from before the key: the age in ticks stays, and counts against the days of today. */
    public static void anOldSaveWithNoGrowthTimeTakesTheTimeOfToday(GameTestHelper helper) {
        RecordChange record = velociraptorRecord(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur animal = GrowthGameTests.spawn(helper, type, 0.5);
        long stamp = animal.getEntityData().get(Dinosaur.BIRTH_STAMP);
        CompoundTag saved = GrowthGameTests.save(helper, animal);
        animal.discard();
        saved.getCompoundOrEmpty(NublarSaveContainer.KEY).remove(GROWTH_TICKS_KEY);
        record.setGrowthDays(LONGER_DAYS);

        Dinosaur loaded = GrowthGameTests.load(helper, type, saved);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        record.lastStep(() -> {
                            helper.assertValueEqual(
                                    loaded.getEntityData().get(Dinosaur.BIRTH_STAMP),
                                    stamp,
                                    "the birth stamp");
                            assertNear(
                                    helper,
                                    loaded.getGrowthFraction(),
                                    0.25,
                                    FRACTION_TOLERANCE,
                                    "the fraction of 14.5 days");
                            helper.assertValueEqual(
                                    savedGrowthTicks(GrowthGameTests.save(helper, loaded)),
                                    LONGER_TICKS,
                                    "the growth time of the next save");
                        }))
                .thenSucceed();
    }

    /**
     * A Tyrannosaurus with a small size gene has the least height of its species, 3.78 blocks, at a
     * base height of 4.0 and of 4.4 blocks. So its height stays, and its size ratio does not.
     */
    public static void aNewBaseHeightChangesTheRatioOfAnAnimalWhoseHeightStays(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        RecordChange record = new RecordChange(helper, type);
        Dinosaur animal =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, type),
                        MIDDLE,
                        GrowthGameTests.withSizeRoll(type, 0.8),
                        1);
        checkSmallTyrannosaurus(helper, animal, 0.945, "before the reload");

        record.setBaseHeight(4.4);

        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() ->
                                checkSmallTyrannosaurus(
                                        helper, animal, 0.859091, "after the reload")))
                .thenSucceed();
    }

    /**
     * An adult Triceratops fills the room under a roof 2 blocks above its feet: 1.98 of its 3
     * blocks. A base height of 2 blocks in place of 3 leaves its body as it is.
     */
    public static void aLowerBaseHeightNeverGrowsAHeldAnimalIntoItsRoof(GameTestHelper helper) {
        RecordChange record = new RecordChange(helper, EntityInit.TRICERATOPS.get());
        Dinosaur animal = growUnderRoof(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        HELD_GROWTH_TICKS,
                        record.step(() -> {
                            checkUnderRoof(helper, animal, 1.98, "before the reload");
                            record.setBaseHeight(2);
                        }))
                .thenExecuteAfter(
                        5 * GrowthCurve.PASS_TICKS,
                        record.lastStep(
                                () -> checkUnderRoof(helper, animal, 1.32, "after the reload")))
                .thenSucceed();
    }

    /** The same animal, when the base height changed while it was not loaded. */
    public static void aHeldAnimalLoadsBelowItsRoofAfterALowerBaseHeight(GameTestHelper helper) {
        RecordChange record = new RecordChange(helper, EntityInit.TRICERATOPS.get());
        Dinosaur animal = growUnderRoof(helper);
        Dinosaur[] loaded = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        HELD_GROWTH_TICKS,
                        record.step(() -> {
                            checkUnderRoof(helper, animal, 1.98, "before the save");
                            CompoundTag saved = GrowthGameTests.save(helper, animal);
                            animal.discard();
                            record.setBaseHeight(2);
                            loaded[0] =
                                    GrowthGameTests.load(
                                            helper, EntityInit.TRICERATOPS.get(), saved);
                            checkUnderRoof(helper, loaded[0], 1.32, "right after the load");
                        }))
                .thenExecuteAfter(
                        5 * GrowthCurve.PASS_TICKS,
                        record.lastStep(
                                () -> checkUnderRoof(helper, loaded[0], 1.32, "after the load")))
                .thenSucceed();
    }

    private static Dinosaur growUnderRoof(GameTestHelper helper) {
        GrowthGameTests.placeRoof(helper, MIDDLE.above(2), Blocks.STONE.defaultBlockState());
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        animal.setGrowthFraction(1);
        return animal;
    }

    private static void checkUnderRoof(
            GameTestHelper helper, Dinosaur animal, double height, String when) {
        assertNear(helper, animal.bodyBox().height(), 1.98, TOLERANCE, "the box height " + when);
        assertNear(helper, BodyMass.sizeRatio(animal), 0.66, RATIO_TOLERANCE, "ratio " + when);
        assertNear(helper, BodyMass.heightBlocks(animal), height, TOLERANCE, "height " + when);
        helper.assertTrue(
                GrowthGameTests.isBodyFree(helper, animal), "the body is in the roof " + when);
        GrowthGameTests.assertUnhurt(helper, animal, 140);
    }

    /** A save from before the key: the height in blocks stays. */
    public static void anOldSaveWithNoBaseHeightKeepsItsHeight(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        RecordChange record = new RecordChange(helper, type);
        Dinosaur animal = GrowthGameTests.spawn(helper, type, 0.25);
        CompoundTag saved = GrowthGameTests.save(helper, animal);
        animal.discard();
        CompoundTag growth = saved.getCompoundOrEmpty(NublarSaveContainer.KEY);
        assertNear(helper, growth.getDoubleOr(BASE_HEIGHT_KEY, 0), 3, 0, "the saved base height");
        growth.remove(BASE_HEIGHT_KEY);
        record.setBaseHeight(2);

        record.lastStep(
                        () -> {
                            Dinosaur loaded = GrowthGameTests.load(helper, type, saved);
                            assertNear(
                                    helper,
                                    BodyMass.heightBlocks(loaded),
                                    0.96,
                                    TOLERANCE,
                                    "the height");
                        })
                .run();
        helper.succeed();
    }

    private static void checkSmallTyrannosaurus(
            GameTestHelper helper, Dinosaur animal, double ratio, String when) {
        assertNear(helper, BodyMass.heightBlocks(animal), 3.78, TOLERANCE, "the height " + when);
        assertNear(helper, BodyMass.sizeRatio(animal), ratio, RATIO_TOLERANCE, "ratio " + when);
        // The body box of an adult is 4 blocks high.
        assertNear(
                helper, animal.bodyBox().height(), 4 * ratio, TOLERANCE, "the box height " + when);
    }

    private static void checkHalfGrown(
            GameTestHelper helper, Dinosaur animal, double height, String when) {
        assertNear(
                helper,
                animal.getGrowthFraction(),
                0.5,
                FRACTION_TOLERANCE,
                "the fraction " + when);
        assertNear(helper, BodyMass.heightBlocks(animal), height, 0, "the height " + when);
    }

    private static long savedGrowthTicks(CompoundTag saved) {
        return saved.getCompoundOrEmpty(NublarSaveContainer.KEY).getLongOr(GROWTH_TICKS_KEY, 0);
    }

    private static RecordChange velociraptorRecord(GameTestHelper helper) {
        return new RecordChange(helper, EntityInit.VELOCIRAPTOR.get());
    }
}
