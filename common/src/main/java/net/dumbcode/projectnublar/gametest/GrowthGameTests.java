package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.Stat;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.BodyRoom;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.GrowthPass;
import net.dumbcode.projectnublar.entity.dinosaur.NublarSaveContainer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.Dominance;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the smooth growth of the animals (F2.1): the size, the stats, the health and the
 * room that a body needs. Run a test with {@code /test run projectnublar:<name>}, where the name is
 * the method name in lower case.
 *
 * <p>No test waits for a day: each gives its own animal an age ({@link Dinosaur#setGrowthFraction},
 * {@link Dinosaur#shiftBirthStamp}). The animals have no AI unless a test needs it, so they stay at
 * their place; growth runs in the entity tick, not in the AI step. Their genome has their own
 * species only and no rolled values, so each value of a test comes from the species file.
 *
 * <p>The tests share one environment under an open sky, because a body higher than the arena may
 * not grow under vanilla's barrier roof. A test that replaces the species records, changes the
 * server file or moves the day time has an environment of its own.
 */
public final class GrowthGameTests {
    /** First walkable layer of the arena. */
    private static final int FLOOR_Y = 1;

    static final BlockPos MIDDLE = new BlockPos(12, FLOOR_Y, 12);

    static final double TOLERANCE = 1.0E-3;
    static final double RATIO_TOLERANCE = 1.0E-4;
    private static final double HEALTH_TOLERANCE = 0.05;
    private static final double STAT_TOLERANCE = 5.0E-5;
    private static final double SPEED_TOLERANCE = 5.0E-4;

    /** Ticks for a new animal's first server tick to have run. */
    static final int SETTLE_TICKS = 2;

    /** The size of a hatchling against an adult. */
    private static final double HATCHLING_SIZE = 0.08;

    /**
     * The least adult height of a Tyrannosaurus (3.78 blocks) against its base height (4.0): a
     * rolled size below it does not make the animal smaller.
     */
    private static final double SMALLEST_TYRANNOSAURUS = 0.945;

    static final int VELOCIRAPTOR_HEALTH = 35;

    /** The room tests of the brief: the wound tests hurt the animal to 30 of 35. */
    private static final float WOUNDED_HEALTH = 30F;

    /** The space between an animal and a boat, in blocks: too small for one growth step. */
    private static final double BOAT_GAP = 0.01;

    /** Two boxes that only touch are not in each other, in blocks. */
    private static final double TOUCH = 1.0E-7;

    /** A fixed roof of a room test reaches this far from its middle, in blocks. */
    private static final int ROOF_RADIUS = 2;

    private static final String BIRTH_STAMP_KEY = "birth_stamp";
    private static final String FROZEN_AGE_KEY = "frozen_age";
    private static final String HEIGHT_IN_USE_KEY = "height_in_use";

    /** The ticks in which a Tyrannosaurus grows from 0.25 to 0.75. */
    private static final int HALF_OF_A_TYRANNOSAURUS_TICKS = 540_000;

    /**
     * scaleFollowsGrowthStage: the T. rex spawned with the scale switch on, and the one with it
     * off.
     */
    private static final BlockPos SCALE_ON_POS = new BlockPos(6, FLOOR_Y, 12);

    private static final BlockPos SCALE_OFF_POS = new BlockPos(18, FLOOR_Y, 12);

    /** Ticks for a new animal's first server tick, which fixes its scale mode and sets its size. */
    private static final int SCALE_SETTLE_TICKS = 2;

    private static final double SCALE_TOLERANCE = 1.0E-4D;

    private static final double BOX_TOLERANCE = 1.0E-3D;

    private GrowthGameTests() {
        throw new AssertionError("No GrowthGameTests instances");
    }

    // Size and stats.

    /**
     * Six adults made as {@code /summon} makes them have the stats of their species files, and each
     * species has its own pace.
     */
    public static void eachSummonedSpeciesHasTheStatsOfItsFile(GameTestHelper helper) {
        List<AdultStats> species =
                List.of(
                        new AdultStats(EntityInit.TYRANNOSAURUS_REX.get(), 155, 16, 12, 0.2235),
                        new AdultStats(EntityInit.VELOCIRAPTOR.get(), 35, 8, 4, 0.2235),
                        new AdultStats(EntityInit.DILOPHOSAURUS.get(), 40, 6, 3, 0.2285),
                        new AdultStats(EntityInit.GALLIMIMUS.get(), 40, 3, 2, 0.2521),
                        new AdultStats(EntityInit.TRICERATOPS.get(), 140, 13, 14, 0.1783),
                        new AdultStats(EntityInit.BRACHIOSAURUS.get(), 300, 12, 10, 0.1718));
        Dinosaur[] animals = new Dinosaur[species.size()];
        for (int i = 0; i < animals.length; i++) {
            BlockPos pos = new BlockPos(5 + 7 * (i % 3), FLOOR_Y, 6 + 10 * (i / 3));
            animals[i] = WalkScenes.summon(helper, species.get(i).type(), pos);
            animals[i].setNoAi(true);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            for (int i = 0; i < animals.length; i++) {
                                checkAdultStats(helper, animals[i], species.get(i));
                            }
                        })
                .thenSucceed();
    }

    private static void checkAdultStats(
            GameTestHelper helper, Dinosaur animal, AdultStats expected) {
        String who = " of " + animal.getType();
        assertStat(helper, animal, Stat.HEALTH, expected.health(), "health" + who);
        assertNear(helper, animal.getHealth(), expected.health(), TOLERANCE, "health now" + who);
        assertStat(helper, animal, Stat.ATTACK, expected.attack(), "attack" + who);
        assertStat(helper, animal, Stat.DEFENSE, expected.armour(), "armour" + who);
        assertNear(
                helper,
                animal.getEffectiveStat(Stat.SPEED),
                expected.speed(),
                SPEED_TOLERANCE,
                "movement attribute" + who);
    }

    /**
     * The speed gene changes the attribute of an adult and of a hatchling by the root of its
     * factor, because the ground speed rises with the square of the attribute.
     */
    public static void aSpeedGeneStillChangesTheMovementAttribute(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        DinoData fast = withSpeedRoll(type, 1.1);
        Dinosaur adult = place(helper, create(helper, type), MIDDLE, fast, 1);
        Dinosaur hatchling = place(helper, create(helper, type), MIDDLE.east(4), fast, 0);

        assertStat(helper, adult, Stat.SPEED, 0.23438, "movement attribute of the adult");
        assertStat(helper, hatchling, Stat.SPEED, 0.18155, "movement attribute of the hatchling");
        helper.succeed();
    }

    /**
     * Three adult Velociraptors walk side by side to a target 30 blocks away: one with no speed
     * gene, one with +30 % and one with -30 %. The first walks 2.2 blocks per second, which is 0.11
     * blocks per tick; after the start-up the others walk 1.30 and 0.70 times as fast.
     */
    public static void aSpeedGeneOfThirtyPercentMovesThirtyPercentFaster(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        LaneWalk plain = new LaneWalk(helper, 4, 0);
        LaneWalk fast = new LaneWalk(helper, 12, GenomeGameTests.SPEED_EDIT);
        LaneWalk slow = new LaneWalk(helper, 20, -GenomeGameTests.SPEED_EDIT);
        List<LaneWalk> walks = List.of(plain, fast, slow);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> walks.forEach(LaneWalk::start))
                .thenWaitUntil(() -> {
                    walks.forEach(LaneWalk::measure);
                    walks.forEach(LaneWalk::assertDone);
                })
                .thenExecute(() -> {
                    double speed = plain.blocksPerTick;
                    assertNear(helper, speed, 0.11, 0.05 * 0.11, "blocks per tick with no gene");
                    assertNear(
                            helper, fast.blocksPerTick / speed, 1.30, 0.03 * 1.30, "+30 % gives");
                    assertNear(
                            helper, slow.blocksPerTick / speed, 0.70, 0.03 * 0.70, "-30 % gives");
                    walks.forEach(walk -> walk.animal.discard());
                })
                .thenSucceed();
    }

    /**
     * A living animal whose species loses both speeds in a reload goes at the base attribute, at
     * one pace for each wish.
     */
    public static void aSpeciesWithNoWalkSpeedKeepsTheBaseAttribute(GameTestHelper helper) {
        RecordChange record = new RecordChange(helper, EntityInit.VELOCIRAPTOR.get());
        Dinosaur animal = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, record.step(record::removeSpeeds))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> {
                            assertStat(
                                    helper,
                                    animal,
                                    Stat.SPEED,
                                    0.25,
                                    "movement attribute with no walk speed");
                            for (double wish : new double[] {0, Dinosaur.STROLL, 1}) {
                                assertNear(
                                        helper,
                                        animal.paceModifier(wish),
                                        1,
                                        0,
                                        "the modifier of the wish " + wish);
                            }
                        }))
                .thenSucceed();
    }

    /** What a hatch prepares: a Velociraptor of 8 % of the adult's height, health and attack. */
    public static void aHatchedVelociraptorStartsAtFractionZero(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur hatchling = create(helper, type);
        hatchling.prepareHatchling(DefaultBase.cleanGenome(type));

        assertNear(helper, hatchling.getGrowthFraction(), 0, 0, "the growth fraction");
        helper.assertTrue(hatchling.isYoung(), "a hatchling is not young");
        helper.assertFalse(hatchling.isAdult(), "a hatchling is an adult");
        helper.assertTrue(hatchling.isDinoBaby(), "a hatchling has no baby flag");
        assertNear(helper, hatchling.bodyBox().width(), 0.0536, TOLERANCE, "the box width");
        assertNear(helper, hatchling.bodyBox().height(), 0.168, TOLERANCE, "the box height");
        assertStat(helper, hatchling, Stat.HEALTH, 2.8, "the maximum health");
        assertNear(helper, hatchling.getHealth(), 2.8, TOLERANCE, "the health");
        assertStat(helper, hatchling, Stat.ATTACK, 0.64, "the attack");
        assertStat(helper, hatchling, Stat.SPEED, 0.17310, "the movement attribute");
        helper.succeed();
    }

    /** The body box and the hitbox, by which the animal walks; the same in both size modes. */
    public static void eachHatchlingBoxIsEightPercentOfItsAdultBox(GameTestHelper helper) {
        List<EntityType<? extends Dinosaur>> types = allSpecies();
        double[] heights = {0.32, 0.168, 0.2408, 0.208, 0.24, 0.9944};
        double[] widths = {0.1248, 0.0536, 0.0752, 0.096, 0.116, 0.1896};
        double[] hitboxHeights = {0.3048, 0.1224, 0.1944, 0.1912, 0.2248, 0.4592};
        double[] hitboxWidths = {0.1248, 0.0536, 0.0752, 0.064, 0.116, 0.1896};
        for (boolean isScaleModeOn : new boolean[] {true, false}) {
            for (int i = 0; i < heights.length; i++) {
                EntityType<? extends Dinosaur> type = types.get(i);
                Dinosaur animal = spawnWithScaleMode(helper, type, 0, isScaleModeOn);
                String whose = " of " + type + ", scale mode " + isScaleModeOn;
                EntityDimensions body = animal.bodyBox();
                assertNear(helper, body.height(), heights[i], TOLERANCE, "height" + whose);
                assertNear(helper, body.width(), widths[i], TOLERANCE, "width" + whose);
                assertNear(
                        helper,
                        animal.getBbHeight(),
                        hitboxHeights[i],
                        TOLERANCE,
                        "hitbox height" + whose);
                assertNear(
                        helper,
                        animal.getBbWidth(),
                        hitboxWidths[i],
                        TOLERANCE,
                        "hitbox width" + whose);
                animal.discard();
            }
        }
        helper.succeed();
    }

    /**
     * A size ratio below the least {@code SCALE} attribute: the box and the model take the rest.
     */
    public static void aHatchlingWithASizeFactorOfOneHalfIsStillRight(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        DinoData small = withSizeRoll(type, 0.5);
        Dinosaur hatchling = place(helper, create(helper, type), MIDDLE, small, 0);

        assertNear(helper, BodyMass.sizeRatio(hatchling), 0.04, RATIO_TOLERANCE, "size ratio");
        assertNear(
                helper,
                hatchling.getAttributeBaseValue(Attributes.SCALE),
                0.0625,
                RATIO_TOLERANCE,
                "the scale attribute");
        assertNear(helper, hatchling.bodyBox().height(), 0.084, TOLERANCE, "the box height");
        assertNear(helper, hatchling.scaleFactor(), 0.024, RATIO_TOLERANCE, "the drawn size");
        assertNear(
                helper,
                hatchling.handScale() * hatchling.getScale(),
                0.024,
                RATIO_TOLERANCE,
                "what the renderer and GeckoLib scale by together");
        helper.succeed();
    }

    /** An infant (a quarter grown) is 32 % of the adult's height. */
    public static void anInfantVelociraptorIsThirtyTwoPercent(GameTestHelper helper) {
        Dinosaur infant = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0.25);

        assertNear(helper, BodyMass.heightBlocks(infant), 0.672, TOLERANCE, "the height");
        assertNear(helper, infant.bodyBox().height(), 0.672, TOLERANCE, "the box height");
        helper.succeed();
    }

    /** Four times a quarter of its 45 growth days takes a hatchling to the adult Tyrannosaurus. */
    public static void aTyrannosaurusIsFullSizeAfter45Days(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0);
        double[] fractions = {0.25, 0.5, 0.75, 1};
        double[] heights = {1.28, 2.1867, 3.0933, 4.0};
        double[] health = {83.7, 113.23, 135.90, 155};
        for (int i = 0; i < fractions.length; i++) {
            animal.shiftBirthStamp(270_000);
            String when = " at fraction " + fractions[i];
            assertNear(helper, animal.getGrowthFraction(), fractions[i], 1.0E-9, "age" + when);
            assertNear(
                    helper,
                    BodyMass.heightBlocks(animal),
                    heights[i],
                    RATIO_TOLERANCE,
                    "height" + when);
            assertNear(helper, animal.bodyBox().height(), heights[i], TOLERANCE, "box" + when);
            assertNear(helper, animal.getMaxHealth(), health[i], HEALTH_TOLERANCE, "health" + when);
        }
        helper.assertTrue(
                animal.getEntityData().get(Dinosaur.ADULT_DATA_ID), "the adult flag is not set");
        helper.assertValueEqual(animal.getAge(), 0, "vanilla's age of the adult");
        helper.succeed();
    }

    /** Both boxes and the drawn model have one size at every age, in both size modes. */
    public static void theHitboxGrowsWithTheModel(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        double[] fractions = {0, 0.25, 0.625, 1};
        double[] sizes = {0.08, 0.32, 0.66, 1};
        for (boolean isScaleModeOn : new boolean[] {true, false}) {
            Dinosaur animal = spawnWithScaleMode(helper, type, 0, isScaleModeOn);
            for (int i = 0; i < fractions.length; i++) {
                animal.setGrowthFraction(fractions[i]);
                String when = " at " + fractions[i] + ", scale mode " + isScaleModeOn;
                assertNear(helper, animal.getBbHeight() / 3.81, sizes[i], 0.01, "hitbox" + when);
                assertNear(helper, animal.bodyBox().height() / 4.0, sizes[i], 0.01, "body" + when);
                assertNear(
                        helper,
                        animal.scaleFactor() / animal.adultScaleOffset(),
                        sizes[i],
                        0.01,
                        "drawn size" + when);
            }
            animal.discard();
        }
        helper.succeed();
    }

    /** The last step is smaller than 0.01 blocks and still takes the animal to its adult values. */
    public static void theLastStepReachesTheAdultValues(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.9995);
        helper.assertTrue(
                BodyMass.heightBlocks(animal) < 4.0, "the animal is an adult before its last step");

        animal.setGrowthFraction(1);

        assertNear(helper, BodyMass.heightBlocks(animal), 4.0, 0, "the height");
        assertNear(helper, animal.getMaxHealth(), 155, TOLERANCE, "the maximum health");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.SCALE),
                1.0,
                0,
                "the scale attribute");
        helper.succeed();
    }

    /** A newborn's stats rise from its first pass on, also in one that does not change the size. */
    public static void aNewbornsHealthRisesInItsFirstPass(GameTestHelper helper) {
        Dinosaur newborn = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0);
        assertNear(helper, newborn.getMaxHealth(), 12.40, 0.01, "the maximum health at birth");
        double height = BodyMass.heightBlocks(newborn);

        newborn.shiftBirthStamp(GrowthCurve.PASS_TICKS);

        assertNear(helper, newborn.getMaxHealth(), 12.69, 0.01, "the maximum health 8 ticks on");
        assertNear(helper, newborn.getHealth(), 12.69, 0.01, "the health 8 ticks on");
        assertNear(helper, BodyMass.heightBlocks(newborn), height, 0, "the height 8 ticks on");
        helper.succeed();
    }

    /**
     * The stats rise in 1,000 steps. A Velociraptor at 0.25 takes the next one after 697 ticks: 80
     * passes up to 640 ticks of age write no attribute, so nothing goes to the players, and the
     * pass at 704 ticks writes them one time.
     */
    public static void aGrowingAnimalSendsNothingInsideOneStep(GameTestHelper helper) {
        TestRaptor animal = new TestRaptor(helper.getLevel());
        place(helper, animal, MIDDLE, DefaultBase.cleanGenome(animal.getType()), 0.25);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            // The animal grew for some ticks; back to the start of its step.
                            animal.setGrowthFraction(0.25);
                            assertNoAttributeWrite(helper, animal, "before the test");
                            int steps = animal.growthSteps;
                            for (int pass = 1; pass <= 80; pass++) {
                                animal.shiftBirthStamp(GrowthCurve.PASS_TICKS);
                            }
                            assertNear(
                                    helper,
                                    animal.getGrowthFraction(),
                                    0.25092,
                                    1.0E-5,
                                    "the growth fraction after 640 ticks");
                            helper.assertValueEqual(
                                    animal.growthSteps - steps, 0, "growth steps in 640 ticks");
                            assertNoAttributeWrite(helper, animal, "in 640 ticks");

                            animal.shiftBirthStamp(8 * GrowthCurve.PASS_TICKS);
                            helper.assertValueEqual(
                                    animal.growthSteps - steps, 1, "growth steps in 704 ticks");
                            helper.assertFalse(
                                    animal.getAttributes().getAttributesToUpdate().isEmpty(),
                                    "the step wrote no attribute");
                        })
                .thenSucceed();
    }

    /** Vanilla collects each changed attribute until the next tick of the animal. */
    private static void assertNoAttributeWrite(
            GameTestHelper helper, Dinosaur animal, String when) {
        int written = animal.getAttributes().getAttributesToUpdate().size();
        helper.assertValueEqual(written, 0, "attributes written " + when);
    }

    /** The size changes when the wanted height is more than 0.01 blocks away, not before. */
    public static void theSizeChangesOnlyBySteps(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.25);
        assertNear(helper, BodyMass.heightBlocks(animal), 1.28, 1.0E-6, "the height at 0.25");

        animal.shiftBirthStamp(1_080);
        assertNear(helper, BodyMass.heightBlocks(animal), 1.28, 1.0E-6, "after 1,080 ticks");

        // 4,320 ticks from the same start.
        animal.shiftBirthStamp(3_240);
        assertNear(helper, BodyMass.heightBlocks(animal), 1.2945, 1.0E-4, "after 4,320 ticks");
        helper.succeed();
    }

    /** A new genome changes the size of an adult without a reload. */
    public static void aChangedSizeGeneChangesTheBodyAtTheNextPass(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur animal = spawn(helper, type, 1);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> animal.setDinoData(withSizeRoll(type, 1.2)))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        () -> {
                            assertNear(
                                    helper,
                                    BodyMass.heightBlocks(animal),
                                    2.52,
                                    TOLERANCE,
                                    "the height");
                            assertNear(helper, BodyMass.currentKg(animal), 734.4, 0.5, "the mass");
                        })
                .thenSucceed();
    }

    /**
     * The body box of the Gallimimus (1.2 x 2.6) is lower than the animal, whose height is 3.3
     * blocks. It walks by a box that is narrower still.
     */
    public static void theGallimimusBoxIsLowerThanItsHeight(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.GALLIMIMUS.get(), 1);

        assertNear(helper, animal.bodyBox().width(), 1.2, TOLERANCE, "the box width");
        assertNear(helper, animal.bodyBox().height(), 2.6, TOLERANCE, "the box height");
        assertNear(helper, animal.getBbWidth(), 0.8, TOLERANCE, "the hitbox width");
        assertNear(helper, animal.getBbHeight(), 2.39, TOLERANCE, "the hitbox height");
        assertNear(helper, BodyMass.heightBlocks(animal), 3.3, TOLERANCE, "the height");
        helper.succeed();
    }

    /** A night's sleep, 12,000 ticks of the day clock, makes a baby 12,000 ticks older. */
    public static void aNightsSleepGrowsABabyVelociraptor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur baby = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);

        level.getServer()
                .clockManager()
                .addTicks(GrowthClockGameTests.overworldClock(level), 12_000);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                assertNear(
                                        helper,
                                        baby.getGrowthFraction(),
                                        0.017241,
                                        1.0E-5,
                                        "the growth fraction"))
                .thenSucceed();
    }

    /**
     * Moves the day time on, as a night's sleep does, and shows it to the growth clock in this
     * tick. A test that calls it needs the {@code growth_clock} environment.
     */
    static void skipTicks(GameTestHelper helper, int ticks) {
        ServerLevel level = helper.getLevel();
        level.getServer()
                .clockManager()
                .addTicks(GrowthClockGameTests.overworldClock(level), ticks);
        GrowthClock.get(level.getServer()).tick(level);
    }

    /**
     * Four dawns by the day clock, with a drink and a meal on each day. Before the drink of a day
     * its thirst is down by at least the step of the dawn.
     */
    public static void aDinosaurThatDrinksEachDayLivesPastDayThree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur animal = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0.25);
        // The first tick on a late world day takes a step already.
        var sequence =
                helper.startSequence().thenExecuteAfter(SETTLE_TICKS, () -> fillBars(animal));
        for (int day = 1; day <= 4; day++) {
            sequence.thenExecute(() ->
                            level.getServer()
                                    .clockManager()
                                    .addTicks(
                                            GrowthClockGameTests.overworldClock(level),
                                            GrowthCurve.TICKS_PER_DAY))
                    .thenExecuteAfter(
                            SETTLE_TICKS,
                            () -> {
                                float thirst = DinoNeedsUtils.getCurrentThirst(animal);
                                float maximum = DinoNeedsUtils.getMaxThirst(animal);
                                helper.assertTrue(
                                        thirst < 0.81F * maximum,
                                        "the thirst after a dawn: " + thirst + " of " + maximum);
                                fillBars(animal);
                            });
        }
        sequence.thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(animal.isAlive(), "the animal died");
                            helper.assertValueEqual(
                                    animal.getHealth(), animal.getMaxHealth(), "the health");
                        })
                .thenSucceed();
    }

    private static void fillBars(Dinosaur animal) {
        DinoNeedsUtils.graze(animal, DinoNeedsUtils.getMaxHunger(animal));
        DinoNeedsUtils.sip(animal, DinoNeedsUtils.getMaxThirst(animal));
    }

    /**
     * D-g (Review Focus 8, P10): the scale switch {@code size.use_scale_attribute} decides how a
     * dinosaur's size follows its growth (F2.1). With the switch on (the default), the {@code
     * SCALE} attribute holds the size against an adult, 0.08 for a hatchling, and the box is the
     * species' corrected box times it. With the switch off, the attribute stays at 1 and the box is
     * the same corrected box times {@code getAgeScale()}, which holds the size. The render offset
     * is in neither. The {@code SIZE} gene is 0, so an adult has a size of 1.
     *
     * <p>Steps, {@link #SCALE_SETTLE_TICKS} apart: an adult with the switch on; the same animal as
     * a hatchling; the switch off and a second adult; that one as a hatchling. The test changes the
     * switch, so it runs in its own environment, {@code projectnublar:scale_switch}, where no other
     * test spawns animals. The switch goes back to {@code true}, the default (lead, 2026-10-27), on
     * every exit: after the last step, when a step or the set-up fails ({@link
     * #restoringScaleSwitch}), and one tick before the 100-tick limit.
     */
    public static void scaleFollowsGrowthStage(GameTestHelper helper) {
        NublarConfig.USE_SCALE_ATTRIBUTE.set(true);
        helper.runBeforeTestEnd(() -> NublarConfig.USE_SCALE_ATTRIBUTE.set(true));
        restoringScaleSwitch(
                        () -> {
                            Dinosaur scaled = sizeZeroTyrannosaurus(helper, SCALE_ON_POS);
                            Dinosaur[] unscaled = new Dinosaur[1];
                            helper.startSequence()
                                    .thenExecuteAfter(
                                            SCALE_SETTLE_TICKS,
                                            restoringScaleSwitch(() -> {
                                                checkScaled(helper, scaled, 1D, "adult");
                                                scaled.setGrowthFraction(0D);
                                                checkScaled(
                                                        helper,
                                                        scaled,
                                                        HATCHLING_SIZE,
                                                        "hatchling");
                                            }))
                                    .thenExecuteAfter(
                                            SCALE_SETTLE_TICKS,
                                            restoringScaleSwitch(() -> {
                                                checkScaled(
                                                        helper,
                                                        scaled,
                                                        HATCHLING_SIZE,
                                                        "hatchling two ticks later");
                                                NublarConfig.USE_SCALE_ATTRIBUTE.set(false);
                                                unscaled[0] =
                                                        sizeZeroTyrannosaurus(
                                                                helper, SCALE_OFF_POS);
                                            }))
                                    .thenExecuteAfter(
                                            SCALE_SETTLE_TICKS,
                                            restoringScaleSwitch(() -> {
                                                checkUnscaled(helper, unscaled[0], 1D, "adult");
                                                unscaled[0].setGrowthFraction(0D);
                                                checkUnscaled(
                                                        helper,
                                                        unscaled[0],
                                                        HATCHLING_SIZE,
                                                        "hatchling");
                                                NublarConfig.USE_SCALE_ATTRIBUTE.set(true);
                                            }))
                                    .thenSucceed();
                        })
                .run();
    }

    /**
     * Switch on: the attribute is the size against an adult and the box the corrected box times it.
     */
    private static void checkScaled(
            GameTestHelper helper, Dinosaur animal, double size, String who) {
        assertNear(
                helper,
                animal.getAttribute(Attributes.SCALE).getBaseValue(),
                size,
                SCALE_TOLERANCE,
                "the " + who + "'s scale attribute (switch on)");
        checkBox(helper, animal, animal.correctedBaseBox(), size, who + " (switch on)");
    }

    /**
     * Switch off: the attribute stays 1, and the box is the same corrected box times the size
     * against an adult.
     */
    private static void checkUnscaled(
            GameTestHelper helper, Dinosaur animal, double size, String who) {
        assertNear(
                helper,
                animal.getAttribute(Attributes.SCALE).getBaseValue(),
                1D,
                SCALE_TOLERANCE,
                "the " + who + "'s scale attribute (switch off)");
        assertNear(
                helper,
                animal.getAgeScale(),
                size,
                SCALE_TOLERANCE,
                "the " + who + "'s age scale (switch off)");
        checkBox(helper, animal, animal.correctedBaseBox(), size, who + " (switch off)");
    }

    private static void checkBox(
            GameTestHelper helper,
            Dinosaur animal,
            EntityDimensions adult,
            double size,
            String who) {
        assertNear(
                helper,
                animal.getBbWidth(),
                adult.width() * size,
                BOX_TOLERANCE,
                "the width of the " + who);
        assertNear(
                helper,
                animal.getBbHeight(),
                adult.height() * size,
                BOX_TOLERANCE,
                "the height of the " + who);
    }

    /**
     * Wraps a scale-test step: when it throws (a failed assertion ends the test), the scale switch
     * goes back to its default first, so a failed run does not leave it off for the tests after it.
     */
    private static Runnable restoringScaleSwitch(Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                NublarConfig.USE_SCALE_ATTRIBUTE.set(true);
                throw e;
            }
        };
    }

    /** An adult T. rex of {@link WalkScenes#hatch}, with its {@code SIZE} gene set to 0. */
    private static Dinosaur sizeZeroTyrannosaurus(GameTestHelper helper, BlockPos pos) {
        Dinosaur animal = WalkScenes.hatch(helper, EntityInit.TYRANNOSAURUS_REX.get(), pos);
        DinoData data = animal.getDinoData().copy();
        data.setGeneValue(GeneInit.SIZE.get(), 0D);
        animal.setDinoData(data);
        return animal;
    }

    // Age.

    /** With {@code growth.enabled} off, 270,000 ticks change nothing on a Tyrannosaurus. */
    public static void withGrowthOffTheAnimalKeepsItsSizeForATimeShift(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.25);

        animal.shiftBirthStamp(270_000);

        checkInfantTyrannosaurus(helper, animal, "after the shift");
        helper.succeed();
    }

    /** The frozen animal has the age that the switch found, then grows on from it. */
    public static void growsOnFromItWhenGrowthGoesOnAgain(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.25);
        animal.shiftBirthStamp(270_000);
        checkInfantTyrannosaurus(helper, animal, "with growth off");

        // The teardown of this test's environment puts the value back.
        growthSwitch().set(true);
        animal.shiftBirthStamp(0);
        checkInfantTyrannosaurus(helper, animal, "in the first pass with growth on");

        animal.shiftBirthStamp(270_000);
        assertNear(helper, animal.getGrowthFraction(), 0.5, 1.0E-6, "the fraction after the shift");
        assertNear(helper, BodyMass.heightBlocks(animal), 2.1867, 1.0E-4, "the height after it");
        helper.succeed();
    }

    private static void checkInfantTyrannosaurus(
            GameTestHelper helper, Dinosaur animal, String when) {
        assertNear(helper, animal.getGrowthFraction(), 0.25, 1.0E-6, "the fraction " + when);
        assertNear(helper, BodyMass.heightBlocks(animal), 1.28, 1.0E-6, "the height " + when);
    }

    // The value has the type of the key, which the next line checks.
    @SuppressWarnings("unchecked")
    static ModConfigSpec.ConfigValue<Boolean> growthSwitch() {
        ModConfigSpec.ConfigValue<?> value =
                (ModConfigSpec.ConfigValue<?>)
                        NublarConfig.SERVER_SPEC.getValues().get("growth.enabled");
        if (!(value.get() instanceof Boolean)) {
            throw new IllegalStateException("growth.enabled is no switch");
        }
        return (ModConfigSpec.ConfigValue<Boolean>) value;
    }

    /**
     * The age of an animal counts exactly the time in which growth was on, also while it is not
     * loaded. Of two Velociraptors of one age, one stays in the world and one is away in each step:
     * with growth on, with growth off, then on again, and with both states in one step.
     */
    public static void anAnimalThatIsAwayAgesOnlyWhileGrowthIsOn(GameTestHelper helper) {
        boolean before = growthSwitch().get();
        try {
            TwoRaptors raptors = new TwoRaptors(helper);
            raptors.skip(true, 24_000);
            raptors.comeBack(198_000, "with growth on");
            raptors.skip(false, 50_000);
            raptors.comeBack(198_000, "with growth off");
            raptors.skip(true, 10_000);
            raptors.comeBack(208_000, "with growth on again");
            raptors.skip(false, 30_000);
            raptors.skip(true, 12_000);
            raptors.comeBack(220_000, "with growth off and then on");
            raptors.skip(true, 5_000);
            raptors.skip(false, 40_000);
            raptors.comeBack(225_000, "with growth on and then off");
            raptors.stays.discard();
        } finally {
            growthSwitch().set(before);
        }
        helper.succeed();
    }

    /**
     * An older save holds the frozen age of a living animal: with growth off a load takes it,
     * though the world's time went on.
     */
    public static void aFrozenAgeIsSavedAndLoaded(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.25);
        CompoundTag saved = save(helper, animal);
        animal.discard();
        addSavedAge(helper, saved, HALF_OF_A_TYRANNOSAURUS_TICKS);
        saved.getCompoundOrEmpty(NublarSaveContainer.KEY).putLong(FROZEN_AGE_KEY, 270_000);

        Dinosaur loaded = load(helper, EntityInit.TYRANNOSAURUS_REX.get(), saved);

        checkInfantTyrannosaurus(helper, loaded, "right after the load");
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> checkInfantTyrannosaurus(helper, loaded, "after its first tick"))
                .thenSucceed();
    }

    /** With growth off an animal still takes the age that a command or a test gives it. */
    public static void aFrozenAnimalTakesANewGrowthFraction(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.25);

        animal.setGrowthFraction(1);

        assertNear(helper, animal.getGrowthFraction(), 1, 0, "the fraction");
        assertNear(helper, animal.bodyBox().height(), 4.0, TOLERANCE, "the box height");
        helper.assertValueEqual(
                animal.getEntityData().get(Dinosaur.FROZEN_AGE), 1_080_000L, "the frozen age");
        helper.succeed();
    }

    /** Moves the birth stamp of a saved animal back, as if the time had passed. */
    private static void addSavedAge(GameTestHelper helper, CompoundTag saved, long ticks) {
        CompoundTag growth = saved.getCompoundOrEmpty(NublarSaveContainer.KEY);
        helper.assertTrue(growth.contains(BIRTH_STAMP_KEY), "no birth stamp in " + growth);
        growth.putLong(BIRTH_STAMP_KEY, growth.getLongOr(BIRTH_STAMP_KEY, 0) - ticks);
    }

    /**
     * Vanilla's age is the time to adulthood, below 0: 0.75 of the growth days less the age. A
     * young animal counts it down with the clock, and an adult has 0.
     */
    public static void vanillasAgeHoldsTheTicksUntilAdult(GameTestHelper helper) {
        Dinosaur newborn = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        Dinosaur half = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), MIDDLE.east(5), 0.5);
        Dinosaur adult = spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE.west(5), 1);
        assertNear(helper, newborn.getAge(), -522_000, 8, "the age of a newborn");
        assertNear(helper, half.getAge(), -270_000, 8, "the age of a half grown animal");
        helper.assertValueEqual(adult.getAge(), 0, "the age of an adult");

        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            assertNear(
                                    helper,
                                    newborn.getAge(),
                                    -521_900,
                                    8,
                                    "the age of the newborn 100 ticks on");
                            helper.assertValueEqual(
                                    adult.getAge(), 0, "the age of the adult 100 ticks on");
                        })
                .thenSucceed();
    }

    /** With growth off nothing counts vanilla's age. */
    public static void withGrowthOffVanillasAgeStandsStill(GameTestHelper helper) {
        Dinosaur newborn = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        int before = newborn.getAge();
        assertNear(helper, before, -522_000, 8, "the age of a newborn");

        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () ->
                                helper.assertValueEqual(
                                        newborn.getAge(), before, "the age 100 ticks on"))
                .thenSucceed();
    }

    /** Vanilla counts the breeding cooldown of an adult, a positive age, down by itself. */
    public static void anAdultKeepsItsBreedingCooldown(GameTestHelper helper) {
        Dinosaur adult = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        adult.setAge(6_000);
        helper.startSequence()
                .thenExecuteAfter(
                        40, () -> assertNear(helper, adult.getAge(), 5_960, 1, "the cooldown"))
                .thenSucceed();
    }

    /** Of three animals with the same genes the older one always ranks above the younger one. */
    public static void dominanceRisesWithTheGrowthFraction(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        float hatchling = Dominance.of(spawn(helper, type, 0));
        float half = Dominance.of(spawn(helper, type, MIDDLE.east(4), 0.5));
        float adult = Dominance.of(spawn(helper, type, MIDDLE.west(4), 1));

        helper.assertTrue(
                hatchling < half, "dominance of a hatchling " + hatchling + ", half grown " + half);
        helper.assertTrue(half < adult, "dominance half grown " + half + ", adult " + adult);
        helper.succeed();
    }

    /** Vanilla's golden dandelion locks the age of a baby animal; it does nothing here. */
    public static void aGoldenDandelionDoesNothing(GameTestHelper helper) {
        Dinosaur baby = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        int age = baby.getAge();
        ItemStack flower = new ItemStack(Items.GOLDEN_DANDELION);

        useOn(helper, baby, flower);

        helper.assertFalse(baby.isAgeLocked(), "the dandelion locked the age");
        helper.assertValueEqual(flower.getCount(), 1, "dandelions left");
        helper.assertValueEqual(baby.getAge(), age, "vanilla's age");
        assertNear(helper, baby.getGrowthFraction(), 0, 0, "the growth fraction");
        helper.succeed();
    }

    /**
     * A hatchling Triceratops of 12 cm, hungry and thirsty, walks to a feeder with wheat and to
     * water, each about 8 blocks away, and eats and drinks within 1,200 ticks of its hatch.
     */
    public static void aHatchlingEatsAndDrinksAtOnceAfterTheHatch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos feeder = new BlockPos(13, FLOOR_Y, 12);
        BlockPos water = new BlockPos(13, 0, 15);
        helper.setBlock(water.below(), Blocks.STONE);
        helper.setBlock(water, Blocks.WATER);
        helper.setBlock(feeder, BlockInit.CARNIVORE_FEEDER_ONE.get());
        DinosaurFeederBlockEntity food =
                helper.getBlockEntity(feeder, DinosaurFeederBlockEntity.class);
        helper.assertTrue(food.fill(new ItemStack(Items.WHEAT, 64)), "the feeder took no wheat");
        helper.setTime(1_000);

        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur hatchling = create(helper, type);
        moveTo(helper, hatchling, new BlockPos(5, FLOOR_Y, 12));
        hatchling.prepareHatchling(DefaultBase.cleanGenome(type));
        level.addFreshEntity(hatchling);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            DinoNeedsUtils.setCurrentHunger(
                                    hatchling, DinoNeedsUtils.getMaxHunger(hatchling) / 2);
                            DinoNeedsUtils.setCurrentThirst(
                                    hatchling, DinoNeedsUtils.getMaxThirst(hatchling) / 2);
                            BrainUtil.setMemory(
                                    hatchling, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
                        })
                .thenWaitUntil(() -> {
                    float hunger = DinoNeedsUtils.getCurrentHunger(hatchling);
                    float thirst = DinoNeedsUtils.getCurrentThirst(hatchling);
                    helper.assertTrue(
                            hunger > 0.75F * DinoNeedsUtils.getMaxHunger(hatchling)
                                    && thirst > 0.9F * DinoNeedsUtils.getMaxThirst(hatchling),
                            "hunger " + hunger + " and thirst " + thirst);
                })
                .thenExecute(() -> {
                    helper.assertTrue(hatchling.isAlive(), "the hatchling died");
                    helper.setBlock(feeder, Blocks.AIR);
                })
                .thenSucceed();
    }

    /** In vanilla food makes a baby older; a dinosaur grows with time alone. */
    public static void aFedYoungAnimalKeepsItsGrowth(GameTestHelper helper) {
        Dinosaur young = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        int age = young.getAge();
        double fraction = young.getGrowthFraction();

        useOn(helper, young, new ItemStack(Items.WHEAT, 8));
        young.ageUp(600, true);
        // A pass, to show that nothing waits for one.
        young.shiftBirthStamp(0);

        helper.assertValueEqual(young.getAge(), age, "vanilla's age");
        assertNear(helper, young.getGrowthFraction(), fraction, 0, "the growth fraction");
        helper.succeed();
    }

    /** Before F2.1 every one of the four flags loaded from the key of the first. */
    public static void theFourStageFlagsLoadFromTheirOwnKeys(GameTestHelper helper) {
        List<String> keys =
                List.of(
                        "baby_age_boolean",
                        "juvenile_age_boolean",
                        "sub_adult_age_boolean",
                        "adult_age_boolean");
        for (int stage = 1; stage <= keys.size(); stage++) {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean(keys.get(stage - 1), true);
            Dinosaur loaded =
                    WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(), tag, MIDDLE);
            SynchedEntityData values = loaded.getEntityData();
            String what = " of an animal saved with " + keys.get(stage - 1);
            helper.assertValueEqual(values.get(Dinosaur.BABY_DATA_ID), stage == 1, "baby" + what);
            helper.assertValueEqual(
                    values.get(Dinosaur.JUVENILE_DATA_ID), stage == 2, "juvenile" + what);
            helper.assertValueEqual(
                    values.get(Dinosaur.SUB_ADULT_DATA_ID), stage == 3, "sub-adult" + what);
            helper.assertValueEqual(values.get(Dinosaur.ADULT_DATA_ID), stage == 4, "adult" + what);
            loaded.discard();
        }
        helper.succeed();
    }

    /** An adult with nothing new runs its passes and changes nothing in them. */
    public static void anIdleAdultRunsNoGrowthStepIn1200Ticks(GameTestHelper helper) {
        TestRaptor adult = new TestRaptor(helper.getLevel());
        place(helper, adult, MIDDLE, DefaultBase.cleanGenome(adult.getType()), 1);
        int[] before = new int[3];
        helper.startSequence()
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        () -> {
                            before[0] = adult.passes;
                            before[1] = adult.growthSteps;
                            before[2] = adult.attributeUpdates;
                        })
                .thenExecuteAfter(
                        1_200,
                        () -> {
                            helper.assertValueEqual(adult.passes - before[0], 150, "growth passes");
                            helper.assertValueEqual(
                                    adult.growthSteps - before[1], 0, "growth steps");
                            helper.assertValueEqual(
                                    adult.attributeUpdates - before[2], 0, "attribute writes");
                        })
                .thenSucceed();
    }

    /** One reload of the species records gives each animal one step, and no second one. */
    public static void aReloadRunsOneStepPerAnimalWithin8Ticks(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        TestRaptor first = new TestRaptor(helper.getLevel());
        TestRaptor second = new TestRaptor(helper.getLevel());
        place(helper, first, MIDDLE, DefaultBase.cleanGenome(first.getType()), 1);
        place(helper, second, MIDDLE.east(4), DefaultBase.cleanGenome(second.getType()), 1);
        int[] before = new int[2];
        helper.startSequence()
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        () -> {
                            before[0] = first.growthSteps;
                            before[1] = second.growthSteps;
                            // The same records in a new load.
                            SpeciesRegistry.replace(loaded);
                        })
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    first.growthSteps - before[0], 1, "steps of the first");
                            helper.assertValueEqual(
                                    second.growthSteps - before[1], 1, "steps of the second");
                        })
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        first.growthSteps + second.growthSteps,
                                        before[0] + before[1] + 2,
                                        "steps of both after two more passes"))
                .thenSucceed();
    }

    // Health.

    /** The health rises by the same points as the maximum: a wound stays as large as it was. */
    public static void aGrowthStepRaisesHealthByTheRiseOfTheMaximum(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.25);
        animal.setHealth(animal.getMaxHealth() - 10);

        animal.setGrowthFraction(0.5);

        assertNear(helper, animal.getMaxHealth(), 113.23, HEALTH_TOLERANCE, "maximum health");
        assertNear(helper, animal.getHealth(), 103.23, HEALTH_TOLERANCE, "the health");
        helper.succeed();
    }

    /** A Velociraptor at 30 of 35: 15 with a record of 20, then 45 with one of 50, and no more. */
    public static void aReloadThatChangesMaxHealthKeepsTheWound(GameTestHelper helper) {
        RecordChange record = new RecordChange(helper, EntityInit.VELOCIRAPTOR.get());
        Dinosaur animal = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        record.step(() -> {
                            animal.setHealth(WOUNDED_HEALTH);
                            record.setMaximum(20);
                        }))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.step(() -> checkWound(helper, animal, 15, record)))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.step(() -> checkWound(helper, animal, 45, record)))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.step(() -> checkWound(helper, animal, 45, record)))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> checkWound(helper, animal, 45, record)))
                .thenSucceed();
    }

    /** Checks the health after one reload, then loads a record with a maximum of 50. */
    private static void checkWound(
            GameTestHelper helper, Dinosaur animal, double health, RecordChange record) {
        assertNear(helper, animal.getHealth(), health, TOLERANCE, "the health after a reload");
        record.setMaximum(50);
    }

    /** A cut below the wound leaves 1 health point, and a dead animal stays dead. */
    public static void neverKillsAndNeverHeals(GameTestHelper helper) {
        RecordChange record = new RecordChange(helper, EntityInit.VELOCIRAPTOR.get());
        Dinosaur weak = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Dinosaur dead = spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE.east(4), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        record.step(() -> {
                            weak.setHealth(3F);
                            dead.setHealth(0F);
                            record.setMaximum(20);
                            // A pass by hand: the tick of a dead animal runs none.
                            dead.setGrowthFraction(1);
                        }))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        record.lastStep(() -> {
                            assertNear(helper, weak.getHealth(), 1, TOLERANCE, "health");
                            helper.assertTrue(weak.isAlive(), "the reload killed it");
                            assertNear(helper, dead.getHealth(), 0, 0, "the dead one's");
                            helper.assertFalse(dead.isAlive(), "the dead animal lives");
                        }))
                .thenSucceed();
    }

    /** The record fell from 35 to 20 while the animal was not loaded: 5 points stay missing. */
    public static void anAnimalSavedAt30Of35LoadsAt15WhenItsRecordFellTo20(GameTestHelper helper) {
        loadsWithItsWound(helper, 20, 15);
    }

    /** The record rose from 35 to 50 while the animal was not loaded: 5 points stay missing. */
    public static void anAnimalSavedAt30Of35LoadsAt45WhenItsRecordRoseTo50(GameTestHelper helper) {
        loadsWithItsWound(helper, 50, 45);
    }

    private static void loadsWithItsWound(GameTestHelper helper, double maximum, double health) {
        RecordChange record = new RecordChange(helper, EntityInit.VELOCIRAPTOR.get());
        Dinosaur animal = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        animal.setHealth(WOUNDED_HEALTH);
        CompoundTag saved = save(helper, animal);
        animal.discard();
        record.setMaximum(maximum);
        Dinosaur loaded = load(helper, EntityInit.VELOCIRAPTOR.get(), saved);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        record.lastStep(() -> {
                            assertNear(
                                    helper,
                                    loaded.getMaxHealth(),
                                    maximum,
                                    TOLERANCE,
                                    "the maximum health after the load");
                            assertNear(
                                    helper,
                                    loaded.getHealth(),
                                    health,
                                    TOLERANCE,
                                    "the health after the load");
                        }))
                .thenSucceed();
    }

    /** {@code /summon} with a health and no attributes: the number in the command counts. */
    public static void aSummonWithHealth30AndNoAttributesKeeps30(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Health", WOUNDED_HEALTH);
        Dinosaur animal =
                WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(), tag, MIDDLE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertNear(
                                    helper,
                                    animal.getMaxHealth(),
                                    VELOCIRAPTOR_HEALTH,
                                    TOLERANCE,
                                    "the maximum health");
                            assertNear(helper, animal.getHealth(), 30, TOLERANCE, "the health");
                        })
                .thenSucceed();
    }

    /** A wrapper inside a wrapper sets the health one time: 35 to 20 gives 15, not 1. */
    public static void aNestedHealthWrapperMovesTheWoundOnce(GameTestHelper helper) {
        RecordChange record = new RecordChange(helper, EntityInit.VELOCIRAPTOR.get());
        Dinosaur nested = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Dinosaur passed = spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE.east(4), 1);
        nested.setHealth(WOUNDED_HEALTH);
        passed.setHealth(WOUNDED_HEALTH);
        record.setMaximum(20);

        record.lastStep(
                        () -> {
                            nested.withHealthKept(() -> GenomeEffects.apply(nested));
                            // A growth pass has a wrapper of its own round the one of the stats.
                            passed.setGrowthFraction(1);
                            assertNear(helper, nested.getMaxHealth(), 20, TOLERANCE, "maximum");
                            assertNear(helper, nested.getHealth(), 15, TOLERANCE, "the health");
                            assertNear(helper, passed.getHealth(), 15, TOLERANCE, "in a pass");
                        })
                .run();
        helper.succeed();
    }

    // Room.

    /**
     * An infant Triceratops under a roof 1.5 blocks above its feet becomes an adult: its body fills
     * the room and stops, with no damage, while its health is an adult's at once. When the roof
     * goes, it grows on in small steps to its full size, mass and resistance.
     */
    public static void aTriceratopsUnderALowRoofFillsTheRoomAndGrowsInStepsWhenTheRoofGoes(
            GameTestHelper helper) {
        BlockPos roof = MIDDLE.above();
        placeRoof(helper, roof, topSlab());
        Dinosaur animal = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        assertNear(helper, animal.bodyBox().height(), 0.96, TOLERANCE, "the infant's box height");
        animal.setGrowthFraction(1);
        float[] lastHeight = {animal.bodyBox().height()};
        helper.onEachTick(() -> {
            float height = animal.bodyBox().height();
            helper.assertTrue(
                    height - lastHeight[0] <= 0.061F,
                    "one pass added " + (height - lastHeight[0]) + " blocks");
            lastHeight[0] = height;
        });
        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            float height = animal.bodyBox().height();
                            helper.assertTrue(
                                    height >= 1.43F && height <= 1.5F,
                                    "the box height under the roof is " + height);
                            assertUnhurt(helper, animal, 140);
                            placeRoof(helper, roof, Blocks.AIR.defaultBlockState());
                        })
                .thenExecuteAfter(216, () -> checkAdultTriceratops(helper, animal))
                .thenSucceed();
    }

    private static void checkAdultTriceratops(GameTestHelper helper, Dinosaur animal) {
        assertNear(helper, animal.bodyBox().height(), 3.0, TOLERANCE, "the box height");
        assertNear(helper, BodyMass.currentKg(animal), 6_940, 1, "the mass");
        assertNear(
                helper,
                animal.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),
                1.0,
                RATIO_TOLERANCE,
                "the knockback resistance");
        assertNear(
                helper,
                animal.getEntityData().get(Dinosaur.SIZE_RATIO),
                1.0,
                RATIO_TOLERANCE,
                "the size ratio");
    }

    /**
     * A roof 1 block above the floor holds a Triceratops at its infant height of 0.96 blocks. When
     * the roof goes, 34 growth passes of 2 % of the adult height, 0.06 blocks, take it to its 3
     * blocks.
     */
    public static void aTriceratopsHeldAtInfantSizeIsFullSizeAfter34Passes(GameTestHelper helper) {
        HeldTriceratops held = new HeldTriceratops(helper);
        held.startSequence()
                .thenExecuteFor(34 * GrowthCurve.PASS_TICKS + 1, held::countStep)
                .thenExecute(() -> {
                    helper.assertValueEqual(held.steps, 34, "the passes that added height");
                    checkAdultTriceratops(helper, held.animal);
                })
                .thenSucceed();
    }

    /**
     * The roof of the same animal goes up by 1 block, to 2 blocks above the floor: 17 passes take
     * it to 1.98 blocks, and there it stays. After each search that finds no free place, the next
     * one waits 100 ticks.
     */
    public static void underACeilingOneBlockHigherItStopsThere(GameTestHelper helper) {
        HeldTriceratops held = new HeldTriceratops(helper);
        List<Long> searches = new ArrayList<>();
        int[] known = {GrowthPass.placeSearches(held.animal)};
        helper.onEachTick(() -> {
            int now = GrowthPass.placeSearches(held.animal);
            if (now != known[0]) {
                helper.assertValueEqual(now, known[0] + 1, "searches up to this tick");
                known[0] = now;
                searches.add(helper.getTick());
            }
        });
        placeRoof(helper, MIDDLE.above(2), Blocks.STONE.defaultBlockState());
        held.startSequence()
                .thenExecuteFor(17 * GrowthCurve.PASS_TICKS + 1, held::countStep)
                .thenExecuteFor(
                        250,
                        () -> {
                            held.countStep();
                            helper.assertValueEqual(held.steps, 17, "the passes that added height");
                            assertNear(
                                    helper,
                                    held.animal.bodyBox().height(),
                                    1.98,
                                    TOLERANCE,
                                    "stops at");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(searches.size() >= 3, "only the searches at " + searches);
                    for (int i = 1; i < searches.size(); i++) {
                        helper.assertTrue(
                                searches.get(i) - searches.get(i - 1) >= 100,
                                "a search too soon: " + searches);
                    }
                    assertUnhurt(helper, held.animal, 140);
                    placeRoof(helper, MIDDLE.above(2), Blocks.AIR.defaultBlockState());
                })
                .thenSucceed();
    }

    /** The room is for the drawn head, not for the box alone, which ends below it. */
    public static void aGallimimusUnderAThreeBlockRoofKeepsItsHeadFree(GameTestHelper helper) {
        BlockPos roof = MIDDLE.above(3);
        placeRoof(helper, roof, Blocks.STONE.defaultBlockState());
        Dinosaur animal = spawn(helper, EntityInit.GALLIMIMUS.get(), 0.25);
        animal.setGrowthFraction(1);
        helper.startSequence()
                .thenExecuteAfter(
                        260,
                        () -> {
                            assertNear(
                                    helper, animal.bodyBox().height(), 2.34, 0.01, "the held box");
                            placeRoof(helper, roof, Blocks.AIR.defaultBlockState());
                        })
                .thenExecuteAfter(
                        48,
                        () ->
                                assertNear(
                                        helper,
                                        animal.bodyBox().height(),
                                        2.6,
                                        TOLERANCE,
                                        "the box"))
                .thenSucceed();
    }

    /** The drawn top of each adult, or its box where the box is higher. */
    public static void theStandingHeightOfEachAdult(GameTestHelper helper) {
        double[] heights = {4.02, 2.10, 3.01, 3.30, 3.00, 12.43};
        List<EntityType<? extends Dinosaur>> types = allSpecies();
        for (int i = 0; i < heights.length; i++) {
            Dinosaur animal = create(helper, types.get(i));
            animal.prepareSpawn(DefaultBase.cleanGenome(types.get(i)), 1);
            assertNear(
                    helper,
                    BodyRoom.standingBox(animal, 1).height(),
                    heights[i],
                    0.01,
                    "the standing height of " + types.get(i));
        }
        helper.succeed();
    }

    /** A wall in the way of the body but not of the animal: it steps aside and grows at once. */
    public static void aBrachiosaurusBesideACliffMovesClearAndGrows(GameTestHelper helper) {
        BlockPos wall = MIDDLE.west(2);
        for (int side = -4; side <= 4; side++) {
            for (int up = 0; up < 16; up++) {
                helper.setBlock(wall.offset(0, up, side), Blocks.STONE);
            }
        }
        Dinosaur animal = spawn(helper, EntityInit.BRACHIOSAURUS.get(), MIDDLE.west(), 0.25);
        // The infant's side is 0.02 blocks from the wall.
        animal.setPos(animal.position().add(-0.1, 0, 0));
        Vec3 start = animal.position();

        animal.setGrowthFraction(1);

        assertNear(helper, animal.bodyBox().height(), 12.43, TOLERANCE, "the box height");
        helper.assertTrue(isBodyFree(helper, animal), "the body touches a block of the wall");
        helper.assertTrue(
                animal.position().x > start.x, "the animal did not step away from the wall");
        assertNear(helper, animal.getY(), start.y, TOLERANCE, "the height of its feet");
        clearColumn(helper, wall, 16, 4);
        helper.succeed();
    }

    /**
     * The seat of a minecart holds its passenger beside a wall. A young Tyrannosaurus becomes
     * nearly adult there: it fills the room to the wall, and the wall never hurts it.
     */
    public static void aPassengerBesideAWallNeverGrowsIntoIt(GameTestHelper helper) {
        BlockPos wall = MIDDLE.east();
        for (int side = -2; side <= 2; side++) {
            for (int up = 0; up < 4; up++) {
                helper.setBlock(wall.offset(0, up, side), Blocks.STONE);
            }
        }
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.3);
        helper.assertTrue(
                animal.startRiding(helper.spawn(EntityTypes.MINECART, MIDDLE), true, false),
                "the animal does not ride the minecart");

        // From 0.3 to 0.9 of 45 days.
        animal.shiftBirthStamp(648_000);

        helper.onEachTick(
                () -> helper.assertFalse(animal.isInWall(), "the animal is inside the wall"));
        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertTrue(animal.isPassenger(), "the animal left its seat");
                            // Half a block from the seat to the wall, on each side.
                            assertNear(
                                    helper, animal.bodyBox().width(), 0.98, 0.021, "the box width");
                            helper.assertTrue(isBodyFree(helper, animal), "the body is in a wall");
                            assertUnhurt(helper, animal, 147.585);
                        })
                .thenSucceed();
    }

    /** In a pit of 2 x 2 blocks, 14 deep, the width stops the growth just below 2 blocks. */
    public static void aBrachiosaurusInAPitFillsThePitAndStops(GameTestHelper helper) {
        BlockPos corner = MIDDLE;
        placePit(helper, corner, Blocks.STONE.defaultBlockState());
        Dinosaur animal = spawn(helper, EntityInit.BRACHIOSAURUS.get(), corner, 0.25);
        // The middle of the four floor blocks, so that all sides have the same room.
        animal.setPos(animal.position().add(0.5, 0, 0.5));
        animal.setGrowthFraction(1);
        helper.onEachTick(() ->
                helper.assertTrue(
                        animal.bodyBox().width() <= 2.0F,
                        "the box is " + animal.bodyBox().width() + " wide in the pit"));
        helper.startSequence()
                .thenExecuteAfter(
                        260,
                        () -> {
                            assertNear(
                                    helper, animal.bodyBox().width(), 1.99, 0.01, "the box width");
                            assertUnhurt(helper, animal, 300);
                            placePit(helper, corner, Blocks.AIR.defaultBlockState());
                        })
                .thenSucceed();
    }

    /** A held animal keeps its held size through a save, though it is an adult by age. */
    public static void aHeldSizeSurvivesSaveAndLoad(GameTestHelper helper) {
        placeRoof(helper, MIDDLE.above(), topSlab());
        Dinosaur animal = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        animal.setGrowthFraction(1);
        double[] held = new double[1];
        Dinosaur[] loaded = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            held[0] = BodyMass.heightBlocks(animal);
                            helper.assertTrue(held[0] < 1.6, "the animal is not held: " + held[0]);
                            CompoundTag saved = save(helper, animal);
                            animal.discard();
                            loaded[0] = load(helper, EntityInit.TRICERATOPS.get(), saved);
                            assertNear(
                                    helper,
                                    BodyMass.heightBlocks(loaded[0]),
                                    held[0],
                                    0,
                                    "the height right after the load");
                        })
                .thenExecuteAfter(
                        3 * GrowthCurve.PASS_TICKS,
                        () -> {
                            assertNear(
                                    helper,
                                    BodyMass.heightBlocks(loaded[0]),
                                    held[0],
                                    TOLERANCE,
                                    "the height three passes after the load");
                            assertUnhurt(helper, loaded[0], 140);
                        })
                .thenSucceed();
    }

    /** A carcass keeps its size, however long it was not loaded. */
    public static void aDeadAnimalDoesNotGrowAtALoad(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.25);
        CompoundTag saved = save(helper, animal);
        animal.discard();
        saved.putFloat("Health", 0);
        addSavedAge(helper, saved, HALF_OF_A_TYRANNOSAURUS_TICKS);
        Dinosaur loaded = load(helper, EntityInit.TYRANNOSAURUS_REX.get(), saved);
        helper.startSequence()
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        () -> {
                            helper.assertTrue(loaded.isDeadOrDying(), "the loaded animal lives");
                            assertNear(
                                    helper, loaded.bodyBox().height(), 1.28, TOLERANCE, "the box");
                        })
                .thenSucceed();
    }

    /**
     * A dead animal keeps the age of its death. When a command heals it in its save, it grows on
     * from that age.
     */
    public static void aDeadAnimalKeepsItsAgeUntilItLivesAgain(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0.25);
        ServerLevel level = helper.getLevel();
        animal.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
        helper.assertTrue(animal.isDeadOrDying(), "the animal lives");

        skipTicks(helper, 24_000);
        assertNear(helper, animal.getGrowthFraction(), 0.25, 0, "the fraction of the dead animal");
        CompoundTag saved = save(helper, animal);
        animal.discard();
        saved.putFloat("Health", 10);
        Dinosaur healed = load(helper, EntityInit.VELOCIRAPTOR.get(), saved);

        assertNear(helper, healed.getGrowthFraction(), 0.25, 0, "the fraction after the load");
        helper.assertValueEqual(
                healed.getEntityData().get(Dinosaur.FROZEN_AGE), -1L, "no frozen age");
        skipTicks(helper, 24_000);
        assertNear(helper, healed.getGrowthFraction(), 0.284483, 1.0E-6, "a day later");
        healed.discard();
        helper.succeed();
    }

    /**
     * The roof of a held Triceratops goes while it is not loaded. It loads at its saved size, and
     * grows back over some seconds as if it had seen the roof go, not in one jump: a save keeps
     * that the animal is held. A second save and load half way changes nothing. In all 34 passes
     * add 0.06 blocks each, 2 % of the adult height.
     */
    public static void aFreedAnimalGrowsBackInSmallStepsAfterALoad(GameTestHelper helper) {
        placeRoof(helper, MIDDLE.above(), topSlab());
        Dinosaur animal = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        animal.setGrowthFraction(1);
        CompoundTag saved = save(helper, animal);
        animal.discard();
        placeRoof(helper, MIDDLE.above(), Blocks.AIR.defaultBlockState());

        Dinosaur[] loaded = {load(helper, EntityInit.TRICERATOPS.get(), saved)};
        double[] height = {BodyMass.heightBlocks(loaded[0])};
        int[] steps = new int[1];
        Runnable countStep =
                () -> {
                    double added = BodyMass.heightBlocks(loaded[0]) - height[0];
                    helper.assertTrue(added <= 0.02 * 3 + 1.0E-9, "one pass added " + added);
                    height[0] += added;
                    steps[0] += added > 0 ? 1 : 0;
                };
        assertNear(helper, height[0], 0.96, TOLERANCE, "the height with no tick");
        helper.startSequence()
                .thenExecuteFor(SETTLE_TICKS, countStep)
                .thenExecute(() ->
                        assertNear(helper, height[0], 1.02, TOLERANCE, "after its first pass"))
                .thenExecuteFor(16 * GrowthCurve.PASS_TICKS, countStep)
                .thenExecute(() -> {
                    // A pass can fall into the tick in which thenExecuteFor ends, unchecked.
                    countStep.run();
                    helper.assertTrue(
                            height[0] > 1.5 && height[0] < 2.5, "not half way: " + height[0]);
                    CompoundTag halfWay = save(helper, loaded[0]);
                    loaded[0].discard();
                    loaded[0] = load(helper, EntityInit.TRICERATOPS.get(), halfWay);
                    assertNear(
                            helper,
                            BodyMass.heightBlocks(loaded[0]),
                            height[0],
                            0,
                            "the height at the second load");
                })
                .thenExecuteFor(18 * GrowthCurve.PASS_TICKS, countStep)
                .thenExecute(() -> {
                    helper.assertValueEqual(steps[0], 34, "the passes that added height");
                    checkAdultTriceratops(helper, loaded[0]);
                })
                .thenSucceed();
    }

    /** A body that gets smaller needs no room, so it never waits, also under a roof. */
    public static void anAnimalThatGetsSmallerNeverWaits(GameTestHelper helper) {
        placeRoof(helper, MIDDLE.above(), topSlab());
        Dinosaur animal = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        animal.setGrowthFraction(1);
        assertNear(helper, animal.bodyBox().height(), 0.96, TOLERANCE, "the held box");

        animal.setGrowthFraction(0);

        assertNear(helper, animal.bodyBox().height(), 0.24, TOLERANCE, "the smaller box");
        helper.succeed();
    }

    /** The answer of {@code sizeMayChange} counts, also with room on every side. */
    public static void anAnimalWhoseSizeMayNotChangeKeepsItsSizeInFreeSpace(GameTestHelper helper) {
        TestRaptor animal = new TestRaptor(helper.getLevel());
        place(helper, animal, MIDDLE, DefaultBase.cleanGenome(animal.getType()), 0.25);
        animal.mayGrow = false;
        animal.setGrowthFraction(1);
        helper.startSequence()
                .thenExecuteAfter(
                        3 * GrowthCurve.PASS_TICKS,
                        () -> {
                            assertNear(
                                    helper, animal.bodyBox().height(), 0.672, TOLERANCE, "the box");
                            animal.mayGrow = true;
                        })
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        () ->
                                helper.assertTrue(
                                        animal.bodyBox().height() > 0.68F,
                                        "the animal does not grow when it may: "
                                                + animal.bodyBox().height()))
                .thenSucceed();
    }

    /**
     * A boat on land is as solid as a wall for a body. A young Triceratops beside one is held: the
     * place that vanilla finds for its larger body, by the blocks alone, is in the boat, so it
     * counts as no place. When the boat goes, 34 passes take it to its full size. All in one tick:
     * a boat takes a small animal on board in its own tick.
     */
    public static void aYoungTriceratopsNeverGrowsIntoABoat(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        float height = animal.bodyBox().height();
        Vec3 start = animal.position();
        Entity boat = helper.spawn(EntityTypes.OAK_BOAT, MIDDLE);
        double toBoat = (animal.bodyBox().width() + boat.getBbWidth()) / 2.0 + BOAT_GAP;
        boat.setPos(start.add(toBoat, 0, 0));

        animal.setGrowthFraction(1);
        for (int pass = 1; pass <= 20; pass++) {
            helper.assertTrue(isBodyFree(helper, animal), "the body is in the boat, pass " + pass);
            assertNear(
                    helper,
                    animal.bodyBox().height(),
                    height,
                    TOLERANCE,
                    "the height, pass " + pass);
            animal.shiftBirthStamp(0);
        }
        helper.assertValueEqual(GrowthPass.placeSearches(animal), 1, "searches in one tick");
        assertNear(helper, animal.position().distanceTo(start), 0, 0, "the way that it moved");

        boat.discard();
        for (int pass = 0; pass < 34; pass++) {
            animal.shiftBirthStamp(0);
        }
        checkAdultTriceratops(helper, animal);
        animal.discard();
        helper.succeed();
    }

    /** A held animal that fills its room tests its place each pass, and searches seldom. */
    public static void aHeldAnimalSearchesForAPlaceOncePer100Ticks(GameTestHelper helper) {
        placeRoof(helper, MIDDLE.above(), topSlab());
        Dinosaur animal = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        animal.setGrowthFraction(1);
        int[] before = new int[2];
        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            before[0] = GrowthPass.placeTests(animal);
                            before[1] = GrowthPass.placeSearches(animal);
                        })
                .thenExecuteAfter(
                        400,
                        () -> {
                            assertNear(
                                    helper,
                                    GrowthPass.placeTests(animal) - before[0],
                                    50,
                                    1,
                                    "place tests in 400 ticks");
                            int searches = GrowthPass.placeSearches(animal) - before[1];
                            helper.assertTrue(
                                    searches >= 1 && searches <= 5,
                                    "searches in 400 ticks: " + searches);
                        })
                .thenSucceed();
    }

    // The first size.

    /** The real box of an adult before it is in the world and before any tick. */
    public static void aPreparedAdultBrachiosaurusHasItsRealBoxBeforeItIsInTheWorld(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Dinosaur animal = create(helper, type);

        animal.prepareSpawn(DefaultBase.cleanGenome(type), 1);

        assertNear(helper, animal.bodyBox().width(), 2.37, TOLERANCE, "the box width");
        assertNear(helper, animal.bodyBox().height(), 12.43, TOLERANCE, "the box height");
        assertNear(helper, animal.getHealth(), 300, TOLERANCE, "the health");
        helper.succeed();
    }

    /** The young of a pair has the size of a hatchling in the first values that a player gets. */
    public static void aBredYoungHasItsSizeBeforeItJoins(GameTestHelper helper) {
        for (EntityType<? extends Dinosaur> type : allSpecies()) {
            Dinosaur mother = spawn(helper, type, 1);
            Dinosaur father = spawn(helper, type, 1);
            // As for a pair that found each other: the young joins the family.
            mother.setDinoFamilyUuid(UUID.randomUUID());
            mother.spawnChildFromBreeding(helper.getLevel(), father);
            List<Dinosaur> young = new ArrayList<>(helper.getEntities(type));
            young.removeAll(List.of(mother, father));
            helper.assertValueEqual(young.size(), 1, "the young of a pair of " + type);
            checkHatchlingSize(helper, young.getFirst());
            helper.getEntities(type).forEach(Dinosaur::discard);
        }
        helper.succeed();
    }

    /** The young of an egg has the size of a hatchling in the first values that a player gets. */
    public static void aHatchedYoungHasItsSizeBeforeItJoins(GameTestHelper helper) {
        for (EntityType<? extends Dinosaur> type : allSpecies()) {
            ItemStack egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
            DefaultBase.cleanGenome(type).saveTo(egg);
            Dinosaur young = EggTestSupport.hatchEgg(helper, egg);
            checkHatchlingSize(helper, young);
            young.discard();
        }
        helper.succeed();
    }

    private static void checkHatchlingSize(GameTestHelper helper, Dinosaur young) {
        double factor = young.geneFactors().factor(GeneInit.SIZE.get());
        if (young.getType() == EntityInit.TYRANNOSAURUS_REX.get()) {
            factor = Math.max(factor, SMALLEST_TYRANNOSAURUS);
        }
        helper.assertValueEqual(young.tickCount, 0, "ticks of the young " + young.getType());
        assertNear(
                helper,
                syncedSizeRatio(helper, young),
                HATCHLING_SIZE * factor,
                RATIO_TOLERANCE,
                "the synced size ratio of a " + young.getType());
    }

    /** {@code /summon} and a spawn egg, each also with the data of a baby. */
    public static void aSummonedAnimalAndASpawnEggHaveTheirSizeBeforeTheFirstTick(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        CompoundTag baby = new CompoundTag();
        baby.putInt("Age", -1);

        Dinosaur summoned = WalkScenes.summon(helper, type, MIDDLE);
        Dinosaur summonedBaby = WalkScenes.loadDinosaur(helper, type, baby, MIDDLE.east(4));
        Dinosaur fromEgg = useSpawnEgg(helper, type, new CompoundTag(), MIDDLE.west(4));
        Dinosaur babyFromEgg = useSpawnEgg(helper, type, baby, MIDDLE.south(4));

        assertSizeRatio(helper, summoned, 1, "a summoned animal");
        assertSizeRatio(helper, summonedBaby, HATCHLING_SIZE, "a summoned baby");
        assertSizeRatio(helper, fromEgg, 1, "an animal from a spawn egg");
        assertSizeRatio(helper, babyFromEgg, HATCHLING_SIZE, "a baby from a spawn egg");
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertSizeRatio(helper, summoned, 1, "the ticked animal");
                            assertSizeRatio(helper, babyFromEgg, HATCHLING_SIZE, "the ticked baby");
                            assertNear(helper, babyFromEgg.getHealth(), 2.8, 0.05, "its health");
                        })
                .thenSucceed();
    }

    /** Spawns an animal from an item with entity data, as a spawn egg does. */
    static Dinosaur useSpawnEgg(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            CompoundTag data,
            BlockPos pos) {
        ItemStack egg = new ItemStack(Items.STICK);
        egg.set(DataComponents.ENTITY_DATA, TypedEntityData.of(type, data));
        Dinosaur animal =
                type.spawn(
                        helper.getLevel(),
                        egg,
                        null,
                        helper.absolutePos(pos),
                        EntitySpawnReason.SPAWN_ITEM_USE,
                        false,
                        false);
        helper.assertTrue(animal != null, "the item spawned no " + type);
        return animal;
    }

    /** A load takes the saved height in use, not the height of the age. */
    public static void aLoadedHatchlingHasItsSizeBeforeItsFirstTick(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        CompoundTag saved = save(helper, animal);
        animal.discard();
        CompoundTag growth = saved.getCompoundOrEmpty(NublarSaveContainer.KEY);
        helper.assertTrue(growth.contains(BIRTH_STAMP_KEY), "no birth stamp in " + growth);
        assertNear(helper, growth.getDoubleOr(HEIGHT_IN_USE_KEY, 0), 0.168, TOLERANCE, "saved");
        growth.putDouble(HEIGHT_IN_USE_KEY, 0.5);

        Dinosaur loaded = load(helper, EntityInit.VELOCIRAPTOR.get(), saved);

        assertNear(helper, BodyMass.heightBlocks(loaded), 0.5, 0, "the height in use");
        assertNear(helper, loaded.bodyBox().height(), 0.5, TOLERANCE, "the box height");
        assertSizeRatio(helper, loaded, 0.5 / 2.1, "the loaded animal");
        helper.succeed();
    }

    /** A first size never waits for room, so the height is a number, also under a low roof. */
    public static void anAdultBrachiosaurusSummonedUnderAThreeBlockRoofHasAFiniteHeight(
            GameTestHelper helper) {
        BlockPos roof = MIDDLE.above(3);
        placeRoof(helper, roof, Blocks.STONE.defaultBlockState());
        Dinosaur animal = WalkScenes.summon(helper, EntityInit.BRACHIOSAURUS.get(), MIDDLE);
        animal.setNoAi(true);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double height = BodyMass.heightBlocks(animal);
                            assertNear(helper, height, 12.43, TOLERANCE, "the height in use");
                            placeRoof(helper, roof, Blocks.AIR.defaultBlockState());
                        })
                .thenSucceed();
    }

    /**
     * From hatching to adult the genome stays one object, so there is nothing to send. The animal
     * is one that gets no vitiligo as an adult, because that is a new genome.
     */
    public static void growthSendsNoGenome(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur animal = create(helper, type);
        animal.setUUID(VitiligoGameTests.idWithHitOn(helper, type, VitiligoRoll.NO_DAY, "growth"));
        place(helper, animal, MIDDLE, DefaultBase.cleanGenome(type), 0);
        DinoData genome = animal.getDinoData();
        for (int step = 1; step <= 4; step++) {
            animal.shiftBirthStamp(270_000);
            helper.assertTrue(
                    animal.getDinoData() == genome, "growth step " + step + " set a new genome");
        }
        helper.assertTrue(animal.isAdult(), "the animal is no adult after four steps");
        helper.succeed();
    }

    // What a player sees and clicks.

    /** By its box alone vanilla stops drawing a hatchling 5 cm wide a few blocks away. */
    public static void aVelociraptorHatchlingIsDrawnFrom48Blocks(GameTestHelper helper) {
        Dinosaur hatchling = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);

        helper.assertTrue(
                hatchling.shouldRenderAtSqrDistance(47 * 47), "not drawn from 47 blocks away");
        helper.assertFalse(
                hatchling.shouldRenderAtSqrDistance(49 * 49), "drawn from 49 blocks away");
        helper.succeed();
    }

    /**
     * The call of the crosshair: a line 0.10 blocks beside the middle of a hatchling 0.054 blocks
     * wide, outside its box, picks it, and one at 0.13 blocks does not; a line 0.1 blocks outside
     * the box of an adult picks nothing.
     */
    public static void aLineBesideAHatchlingPicksIt(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Dinosaur hatchling = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        Dinosaur adult = spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE.east(6), 1);

        EntityHitResult near = pickPast(player, hatchling, 0.1);
        helper.assertTrue(near != null && near.getEntity() == hatchling, "the line picked " + near);
        EntityHitResult beside = pickPast(player, hatchling, 0.13);
        helper.assertTrue(beside == null, "a line 0.13 blocks beside the hatchling hit " + beside);
        EntityHitResult wide = pickPast(player, adult, adult.bodyBox().width() / 2 + 0.1);
        helper.assertTrue(wide == null, "a line outside the adult picked " + wide);
        helper.succeed();
    }

    /** Picks along a line that passes the middle of an animal at {@code side} blocks. */
    private static EntityHitResult pickPast(Player player, Dinosaur animal, double side) {
        Vec3 middle = animal.getBoundingBox().getCenter();
        Vec3 from = middle.add(side, 0, -2);
        Vec3 to = middle.add(side, 0, 2);
        return ProjectileUtil.getEntityHitResult(
                player, from, to, new AABB(from, to).inflate(1), EntitySelector.CAN_BE_PICKED, 16);
    }

    /** Whether the whole body, with its neck and its head, is in no block and no solid entity. */
    static boolean isBodyFree(GameTestHelper helper, Dinosaur animal) {
        return helper.getLevel().noCollision(animal, animal.bodyBoxInWorld().deflate(TOUCH));
    }

    // Set-up.

    /** The species in the order of the plan's value lists. */
    private static List<EntityType<? extends Dinosaur>> allSpecies() {
        return List.of(
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.VELOCIRAPTOR.get(),
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.GALLIMIMUS.get(),
                EntityInit.TRICERATOPS.get(),
                EntityInit.BRACHIOSAURUS.get());
    }

    /**
     * One adult Velociraptor that walks east along a lane of the track, to a target 30 blocks away.
     * Its speed counts from the end of the start-up to just before the target.
     */
    private static final class LaneWalk {
        private static final int TARGET_BLOCKS = 30;
        private static final double START_UP_BLOCKS = 3;
        private static final double END_BLOCKS = TARGET_BLOCKS - 1;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos start;
        private final double startX;
        private double fromX = Double.NaN;
        private int fromTick;
        private double blocksPerTick = Double.NaN;

        LaneWalk(GameTestHelper helper, int lane, int speedPercent) {
            EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
            DinoData genome = DefaultBase.cleanGenome(type);
            if (speedPercent != 0) {
                genome.setGeneValue(GeneInit.SPEED.get(), speedPercent);
            }
            this.helper = helper;
            this.start = new BlockPos(3, FLOOR_Y, lane);
            this.animal = place(helper, create(helper, type), this.start, genome, 1);
            this.startX = this.animal.getX();
            // It faces the goal, and it has no behaviours: it goes only where the test sends it.
            this.animal.setYRot(-90F);
            this.animal.setNoAi(false);
            this.animal.removeFreeWill();
        }

        void start() {
            BlockPos target = this.start.east(TARGET_BLOCKS);
            Path path = LandPathGameTests.findPath(this.helper, this.animal, target);
            this.helper.assertTrue(path.canReach(), "no way across the flat ground");
        }

        /** Each tick: takes the first place after the start-up, and the speed at the end. */
        void measure() {
            double x = this.animal.getX();
            if (Double.isNaN(this.fromX) && x - this.startX >= START_UP_BLOCKS) {
                this.fromX = x;
                this.fromTick = this.animal.tickCount;
            }
            if (Double.isNaN(this.blocksPerTick) && x - this.startX >= END_BLOCKS) {
                this.blocksPerTick = (x - this.fromX) / (this.animal.tickCount - this.fromTick);
            }
        }

        void assertDone() {
            this.helper.assertFalse(
                    Double.isNaN(this.blocksPerTick),
                    "it walked "
                            + (this.animal.getX() - this.startX)
                            + " of "
                            + END_BLOCKS
                            + " blocks");
        }
    }

    /**
     * Two Velociraptors that begin with one age, a quarter of 696,000 growth ticks. One stays in
     * the world. The other is saved, and comes back only for a look at its age.
     */
    private static final class TwoRaptors {
        private static final int GROWTH_TICKS = 696_000;

        private final GameTestHelper helper;
        private final Dinosaur stays;
        private CompoundTag away;

        TwoRaptors(GameTestHelper helper) {
            this.helper = helper;
            this.stays = spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0.25);
            this.away = save(helper, this.stays);
        }

        /** Sets the switch and moves the clock, each with the growth pass that comes after it. */
        void skip(boolean isGrowthOn, int ticks) {
            growthSwitch().set(isGrowthOn);
            this.stays.shiftBirthStamp(0);
            skipTicks(this.helper, ticks);
            this.stays.shiftBirthStamp(0);
        }

        /** Loads the animal that is away, compares the two ages, and saves it again. */
        void comeBack(int ageTicks, String when) {
            Dinosaur loaded = load(this.helper, EntityInit.VELOCIRAPTOR.get(), this.away);
            this.checkAge(this.stays, ageTicks, "the loaded animal " + when);
            this.checkAge(loaded, ageTicks, "the animal that was away " + when);
            loaded.shiftBirthStamp(0);
            this.checkAge(loaded, ageTicks, "its age after a growth pass " + when);
            this.away = save(this.helper, loaded);
            loaded.discard();
        }

        private void checkAge(Dinosaur animal, int ageTicks, String what) {
            this.helper.assertValueEqual(
                    Math.round(animal.getGrowthFraction() * GROWTH_TICKS), (long) ageTicks, what);
        }
    }

    /** An infant Triceratops with the age of an adult, under a roof 1 block above the floor. */
    private static final class HeldTriceratops {
        private static final BlockPos ROOF = MIDDLE.above();

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private double lastHeight;
        private int steps;

        HeldTriceratops(GameTestHelper helper) {
            this.helper = helper;
            placeRoof(helper, ROOF, Blocks.STONE.defaultBlockState());
            this.animal = spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
            this.animal.setGrowthFraction(1);
            this.lastHeight = BodyMass.heightBlocks(this.animal);
        }

        /**
         * Holds the animal for 100 ticks, and then takes the roof away. The first check of a step
         * that follows still runs in that tick.
         */
        GameTestSequence startSequence() {
            return this.helper
                    .startSequence()
                    .thenExecuteFor(
                            100,
                            () ->
                                    assertNear(
                                            this.helper,
                                            this.animal.bodyBox().height(),
                                            0.96,
                                            TOLERANCE,
                                            "held at"))
                    .thenExecute(
                            () -> placeRoof(this.helper, ROOF, Blocks.AIR.defaultBlockState()));
        }

        /** Each tick: counts a growth of the animal, which is 2 % of its 3 blocks at most. */
        void countStep() {
            double height = BodyMass.heightBlocks(this.animal);
            double added = height - this.lastHeight;
            this.helper.assertTrue(added <= 0.02 * 3 + 1.0E-9, "one pass added " + added);
            this.lastHeight = height;
            this.steps += added > 0 ? 1 : 0;
        }
    }

    /** An animal that is not in the world yet. */
    static Dinosaur create(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = type.create(helper.getLevel(), EntitySpawnReason.EVENT);
        helper.assertTrue(animal != null, "no animal of " + type);
        return animal;
    }

    /** The genome of a species alone, with a rolled speed factor and nothing else rolled. */
    private static DinoData withSpeedRoll(EntityType<? extends Dinosaur> type, double factor) {
        CloneVariation none = CloneVariation.EMPTY;
        return DefaultBase.cleanGenome(type)
                .withVariation(
                        new CloneVariation(
                                Map.of(GeneInit.SPEED.get(), factor),
                                none.sizeFactor(),
                                none.gender(),
                                none.riskBehaviour(),
                                none.randomGenePercents(),
                                none.layerColours()));
    }

    /** The genome of a species alone, with a rolled size factor and nothing else rolled. */
    static DinoData withSizeRoll(EntityType<? extends Dinosaur> type, double factor) {
        CloneVariation none = CloneVariation.EMPTY;
        return DefaultBase.cleanGenome(type)
                .withVariation(
                        new CloneVariation(
                                none.statFactors(),
                                factor,
                                none.gender(),
                                none.riskBehaviour(),
                                none.randomGenePercents(),
                                none.layerColours()));
    }

    static Dinosaur spawn(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction) {
        return spawn(helper, type, MIDDLE, fraction);
    }

    /** An animal of its own species with no AI and with every value of its growth fraction. */
    static Dinosaur spawn(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            double fraction) {
        return place(helper, create(helper, type), pos, DefaultBase.cleanGenome(type), fraction);
    }

    static Dinosaur place(
            GameTestHelper helper,
            Dinosaur animal,
            BlockPos pos,
            DinoData genome,
            double fraction) {
        moveTo(helper, animal, pos);
        animal.setNoAi(true);
        animal.prepareSpawn(genome, fraction);
        helper.getLevel().addFreshEntity(animal);
        return animal;
    }

    private static void moveTo(GameTestHelper helper, Dinosaur animal, BlockPos pos) {
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        animal.snapTo(at.x, at.y, at.z, 0F, 0F);
    }

    /**
     * Spawns an animal in one of the two size modes. The config value changes in this tick only;
     * the animal keeps its mode.
     */
    static Dinosaur spawnWithScaleMode(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double fraction,
            boolean isScaleModeOn) {
        boolean before = NublarConfig.useScaleAttribute();
        NublarConfig.USE_SCALE_ATTRIBUTE.set(isScaleModeOn);
        try {
            return spawn(helper, type, fraction);
        } finally {
            NublarConfig.USE_SCALE_ATTRIBUTE.set(before);
        }
    }

    private static void useOn(GameTestHelper helper, Dinosaur animal, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    static BlockState topSlab() {
        return Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    /** Sets every block of a roof, or takes the roof away with air. */
    static void placeRoof(GameTestHelper helper, BlockPos middle, BlockState state) {
        for (int x = -ROOF_RADIUS; x <= ROOF_RADIUS; x++) {
            for (int z = -ROOF_RADIUS; z <= ROOF_RADIUS; z++) {
                helper.setBlock(middle.offset(x, 0, z), state);
            }
        }
    }

    /** Sets the walls of a pit of 2 x 2 blocks and 14 high; {@code corner} is its first block. */
    private static void placePit(GameTestHelper helper, BlockPos corner, BlockState state) {
        for (int x = -1; x <= 2; x++) {
            for (int z = -1; z <= 2; z++) {
                boolean isInside = x >= 0 && x <= 1 && z >= 0 && z <= 1;
                for (int up = 0; !isInside && up < 14; up++) {
                    helper.setBlock(corner.offset(x, up, z), state);
                }
            }
        }
    }

    /** Takes a wall away: its upper blocks are above the arena, which vanilla does not clear. */
    private static void clearColumn(GameTestHelper helper, BlockPos wall, int height, int sides) {
        for (int side = -sides; side <= sides; side++) {
            for (int up = 0; up < height; up++) {
                helper.setBlock(wall.offset(0, up, side), Blocks.AIR);
            }
        }
    }

    static CompoundTag save(GameTestHelper helper, Dinosaur animal) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        animal.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        // A new animal of its own, so that the old one's removal cannot get in its way.
        tag.remove("UUID");
        return tag;
    }

    static Dinosaur load(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, CompoundTag saved) {
        return WalkScenes.loadDinosaur(helper, type, saved, MIDDLE);
    }

    // Checks.

    private static void assertStat(
            GameTestHelper helper, Dinosaur animal, Stat stat, double expected, String what) {
        assertNear(helper, animal.getEffectiveStat(stat), expected, STAT_TOLERANCE, what);
    }

    private static void assertSizeRatio(
            GameTestHelper helper, Dinosaur animal, double expected, String who) {
        assertNear(
                helper,
                syncedSizeRatio(helper, animal),
                expected,
                RATIO_TOLERANCE,
                "the synced size ratio of " + who);
    }

    /** The size ratio in the values that a player gets when it starts to see the animal. */
    private static double syncedSizeRatio(GameTestHelper helper, Dinosaur animal) {
        List<SynchedEntityData.DataValue<?>> values = animal.getEntityData().getNonDefaultValues();
        helper.assertTrue(values != null, "the animal has no synced values");
        for (SynchedEntityData.DataValue<?> value : values) {
            if (value.id() == Dinosaur.SIZE_RATIO.id()) {
                return (Float) value.value();
            }
        }
        throw helper.assertionException(
                Component.literal("no size ratio in the first values of the animal"));
    }

    static void assertUnhurt(GameTestHelper helper, Dinosaur animal, double maxHealth) {
        assertNear(helper, animal.getMaxHealth(), maxHealth, TOLERANCE, "the maximum health");
        assertNear(helper, animal.getHealth(), maxHealth, TOLERANCE, "the health");
        helper.assertTrue(
                animal.getLastDamageSource() == null,
                "the animal took damage from " + animal.getLastDamageSource());
    }

    static void assertNear(
            GameTestHelper helper, double actual, double expected, double tolerance, String what) {
        // Not NaN: every compare with NaN is false.
        helper.assertTrue(
                Math.abs(actual - expected) <= tolerance,
                what + " is " + actual + ", expected " + expected);
    }

    /**
     * Gives the record of one species other values, as reloads. The loaded records go back on every
     * exit: after the last step, when a step fails and one tick before the time limit.
     */
    static final class RecordChange {
        private final EntityType<?> type;
        private final Map<EntityType<?>, SpeciesData> loaded;

        RecordChange(GameTestHelper helper, EntityType<?> type) {
            SpeciesRecordSwap.require(helper);
            this.type = type;
            this.loaded = SpeciesRegistry.records();
            helper.runBeforeTestEnd(this::restore);
        }

        void setMaximum(double maxHealth) {
            set(HealingGameTests.withMaxHealth(this.loaded.get(this.type), maxHealth));
        }

        void setGrowthDays(int growthDays) {
            setGrowth(growthDays, this.loaded.get(this.type).growth().baseHeightBlocks());
        }

        void setBaseHeight(double blocks) {
            setGrowth(this.loaded.get(this.type).growth().growthDays(), blocks);
        }

        /** Gives the stay after a meal and the one after a drink this length. */
        void setStays(int ticks) {
            SpeciesData data = this.loaded.get(this.type);
            SpeciesData.Stats stats = data.stats();
            InclusiveRange<Integer> stay = new InclusiveRange<>(ticks);
            set(
                    new SpeciesData(
                            data.entityType(),
                            data.clade(),
                            new SpeciesData.Stats(
                                    stats.maxHealth(),
                                    stats.healthRegenTicksPerHalfHeart(),
                                    stats.attackDamage(),
                                    stats.defense(),
                                    stats.speed(),
                                    stats.energy(),
                                    stats.hunger(),
                                    stats.thirst(),
                                    stats.drinkSecondsToFull(),
                                    stay,
                                    stay),
                            data.group(),
                            data.breeding(),
                            data.growth(),
                            data.behaviour(),
                            data.diet(),
                            data.fossil(),
                            data.movement(),
                            data.look(),
                            data.carriedOver(),
                            data.body(),
                            data.mouth(),
                            data.bodyProfile()));
        }

        /** Takes both speeds out, because a file with only one of them fails. */
        void removeSpeeds() {
            SpeciesData data = this.loaded.get(this.type);
            SpeciesData.Movement movement = data.movement();
            set(
                    data.growth(),
                    new SpeciesData.Movement(
                            Optional.empty(),
                            Optional.empty(),
                            movement.walkToRunSwitchSpeed(),
                            movement.turnRateDegPerTick(),
                            movement.hatchlingTurnRateDegPerTick(),
                            movement.twoBlockJump()));
        }

        private void setGrowth(int growthDays, double baseHeightBlocks) {
            SpeciesData data = this.loaded.get(this.type);
            SpeciesData.Growth growth = data.growth();
            set(
                    new SpeciesData.Growth(
                            growthDays,
                            baseHeightBlocks,
                            growth.heightRangeMin(),
                            growth.heightRangeMax(),
                            growth.youngSizeRatios(),
                            growth.genderSizeWeights()),
                    data.movement());
        }

        private void set(SpeciesData.Growth growth, SpeciesData.Movement movement) {
            SpeciesData data = this.loaded.get(this.type);
            set(
                    new SpeciesData(
                            data.entityType(),
                            data.clade(),
                            data.stats(),
                            data.group(),
                            data.breeding(),
                            growth,
                            data.behaviour(),
                            data.diet(),
                            data.fossil(),
                            movement,
                            data.look(),
                            data.carriedOver(),
                            data.body(),
                            data.mouth(),
                            data.bodyProfile()));
        }

        private void set(SpeciesData record) {
            SpeciesRegistry.replace(SpeciesRecordSwap.withRecord(this.loaded, this.type, record));
        }

        Runnable step(Runnable step) {
            return SpeciesRecordSwap.restoringSpecies(this.loaded, step);
        }

        Runnable lastStep(Runnable step) {
            return () -> {
                try {
                    step.run();
                } finally {
                    restore();
                }
            };
        }

        void restore() {
            SpeciesRegistry.replace(this.loaded);
        }
    }

    /** An adult's values in its species file. */
    private record AdultStats(
            EntityType<? extends Dinosaur> type,
            double health,
            double attack,
            double armour,
            double speed) {}

    /** A Velociraptor that counts what its growth does, and that can refuse a larger size. */
    private static final class TestRaptor extends Dinosaur {
        private int passes;
        private int growthSteps;
        private int attributeUpdates;
        private boolean mayGrow = true;

        TestRaptor(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 1);
        }

        @Override
        protected void onGrowthStep() {
            super.onGrowthStep();
            this.growthSteps++;
        }

        @Override
        protected void afterGrowthPass() {
            super.afterGrowthPass();
            this.passes++;
        }

        @Override
        protected boolean sizeMayChange() {
            return this.mayGrow;
        }

        @Override
        protected void onAttributeUpdated(Holder<Attribute> attribute) {
            super.onAttributeUpdated(attribute);
            this.attributeUpdates++;
        }

        @Override
        public float adultScaleOffset() {
            return 0.6F;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return EntityDimensions.scalable(0.67F, 2.1F);
        }

        @Override
        public EntityDimensions modelBounds() {
            return EntityDimensions.scalable(10.35F, 3.49F);
        }
    }
}
