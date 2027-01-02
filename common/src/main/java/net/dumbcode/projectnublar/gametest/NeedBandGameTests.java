package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands.Band;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.SteppedRaptor;
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.registry.AttributesInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the need bands of a dinosaur (F2.3): how pressing its hunger, its thirst and its
 * stamina are, and when a client hears of it. {@code NeedBandsTest} holds the rule. Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animals are Velociraptors. Their day has no hunger and no thirst time left, so the bars
 * change only by the test and by what they eat and drink. Each test sets the clock, so it needs an
 * environment of its own.
 */
public final class NeedBandGameTests {
    private static final BlockPos MIDDLE = LadderGameTests.MIDDLE;

    /** Where a second animal stands, out of the way of the first one. */
    private static final BlockPos ASIDE = MIDDLE.offset(-6, 0, -6);

    private static final BlockPos FEEDER = MIDDLE.east(4);

    /** A block of water in the floor. */
    private static final BlockPos WATER = MIDDLE.offset(-4, 0, 0);

    private static final int SETTLE_TICKS = GrowthGameTests.SETTLE_TICKS;
    private static final int WATCH_TICKS = 40;

    /** In this time after a reload each animal has a growth pass, which reads the new rules. */
    private static final int RELOAD_TICKS = GrowthCurve.PASS_TICKS + 1;

    /** A round of a meal and one of a drink last longer than this. */
    private static final int LEAST_ROUND_TICKS = 20;

    private static final String HUNGER_URGENT_KEY = "needs.band.hunger.urgent";
    private static final double SHARE_TOLERANCE = 1.0E-4;

    private NeedBandGameTests() {
        throw new AssertionError("No NeedBandGameTests instances");
    }

    // The byte.

    /**
     * The hunger falls from 80 to 20 percent in steps of 6, and two of the steps cross a line. The
     * animal has its AI, so its brain and its needs run in each of these ticks.
     */
    public static void aBandChangeWritesTheByteOnceAndNoTickWritesItAgain(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        WatchedRaptor raptor =
                WatchedRaptor.spawn(
                        helper, LadderGameTests.bars(LadderGameTests.FULL, LadderGameTests.FULL));
        GameTestSequence steps =
                helper.startSequence()
                        .thenExecuteAfter(
                                SETTLE_TICKS,
                                () -> {
                                    assertBands(
                                            helper,
                                            raptor,
                                            Band.SATISFIED,
                                            Band.SATISFIED,
                                            Band.SATISFIED);
                                    LadderGameTests.setHunger(raptor, 80);
                                    raptor.bytes.clear();
                                });
        for (int percent = 74; percent >= 20; percent -= 6) {
            int next = percent;
            steps.thenExecuteAfter(1, () -> LadderGameTests.setHunger(raptor, next));
        }
        steps.thenExecute(
                        () -> {
                            helper.assertValueEqual(
                                    raptor.bytes,
                                    List.of(packed(Band.WANTS, 0), packed(Band.URGENT, 0)),
                                    "the bytes of the two changes");
                            helper.assertValueEqual(
                                    raptor.hungerBand(), Band.URGENT, "its hunger at 20 percent");
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> helper.assertValueEqual(raptor.bytes.size(), 2, "writes of the byte"))
                .thenSucceed();
    }

    /**
     * Each bar stands exactly on each of its lines, and then the least step below it. The lines are
     * those of the config and of the species file. The urgent line of the stamina is not here: no
     * number of the game is a bar at exactly 0.33 of its maximum.
     */
    public static void aBarExactlyOnALineHasTheBandAbove(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            SpeciesCoreConfig config = NublarConfig.species();
                            double thirsty =
                                    raptor.getSpeciesData().carriedOver().uncomfortableThreshold();
                            NeedBar hunger = NeedBar.HUNGER;
                            hunger.assertLine(
                                    helper, raptor, config.hungerWantsLine(), Band.SATISFIED);
                            hunger.assertLine(
                                    helper, raptor, config.hungerUrgentLine(), Band.WANTS);
                            NeedBar thirst = NeedBar.THIRST;
                            thirst.assertLine(helper, raptor, thirsty, Band.SATISFIED);
                            thirst.assertLine(
                                    helper, raptor, config.thirstUrgentLine(), Band.WANTS);
                            NeedBar.STAMINA.assertLine(
                                    helper, raptor, config.staminaWantsLine(), Band.SATISFIED);
                            for (NeedBar bar : NeedBar.values()) {
                                bar.assertBand(helper, raptor, Float.MIN_VALUE, Band.URGENT);
                                bar.assertBand(helper, raptor, 0, Band.HARMFUL);
                            }
                        })
                .thenSucceed();
    }

    // What changes a band without a meal, a drink or a step.

    /**
     * The loaded animal has its bands at once, and the same ones after its first ticks. It has no
     * AI, so no step takes from its stamina.
     */
    public static void theBandComesBackAfterSaveAndLoadWithNoBarChange(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        Dinosaur[] raptor = {
            GrowthGameTests.load(
                    helper,
                    EntityInit.VELOCIRAPTOR.get(),
                    LadderGameTests.bars(60, LadderGameTests.URGENT))
        };
        Map<NeedBar, Float> bars = new EnumMap<>(NeedBar.class);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            raptor[0].setNoAi(true);
                            LadderGameTests.setStamina(raptor[0], 50);
                            assertBands(helper, raptor[0], Band.WANTS, Band.URGENT, Band.WANTS);
                            bars.putAll(NeedBar.allOf(raptor[0]));
                            CompoundTag saved = GrowthGameTests.save(helper, raptor[0]);
                            raptor[0].discard();
                            raptor[0] =
                                    GrowthGameTests.load(
                                            helper, EntityInit.VELOCIRAPTOR.get(), saved);
                            assertBands(helper, raptor[0], Band.WANTS, Band.URGENT, Band.WANTS);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertBands(helper, raptor[0], Band.WANTS, Band.URGENT, Band.WANTS);
                            helper.assertValueEqual(NeedBar.allOf(raptor[0]), bars, "the bars");
                        })
                .thenSucceed();
    }

    /**
     * The species file doubles all three maxima. The hunger and the thirst keep their share, and no
     * byte names another band of theirs in between. The stamina keeps its points, so its share
     * halves, and that is the one change.
     */
    public static void aChangedMaximumKeepsTheShareAndTheBand(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        TestCleanup.atEnd(helper, () -> SpeciesRegistry.replace(loaded));
        SteppedRaptor.prepare(helper);
        WatchedRaptor raptor =
                WatchedRaptor.spawn(
                        helper, LadderGameTests.bars(LadderGameTests.HALF, LadderGameTests.URGENT));
        double[] maximum = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            LadderGameTests.setStamina(raptor, 80);
                            assertBands(helper, raptor, Band.WANTS, Band.URGENT, Band.SATISFIED);
                            maximum[0] = DinoNeedsUtils.getMaxHunger(raptor);
                            raptor.bytes.clear();
                            replaceRecord(loaded, NeedBandGameTests::withDoubledMaxima);
                        })
                .thenExecuteAfter(
                        RELOAD_TICKS,
                        () -> {
                            GrowthGameTests.assertNear(
                                    helper,
                                    DinoNeedsUtils.getMaxHunger(raptor),
                                    2 * maximum[0],
                                    SHARE_TOLERANCE,
                                    "the new maximum");
                            NeedBar.HUNGER.assertShare(helper, raptor, 0.5);
                            NeedBar.THIRST.assertShare(helper, raptor, 0.2);
                            assertBands(helper, raptor, Band.WANTS, Band.URGENT, Band.WANTS);
                            helper.assertValueEqual(
                                    raptor.bytes.size(), 1, "the writes of the byte");
                        })
                .thenSucceed();
    }

    /** What {@code /attribute} does: it changes the maximum of a need, and no bar. */
    public static void aMaximumThatACommandDoublesMovesTheBandOfItsNeed(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Map<NeedBar, Float> bars = new EnumMap<>(NeedBar.class);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertBands(
                                    helper, raptor, Band.SATISFIED, Band.SATISFIED, Band.SATISFIED);
                            bars.putAll(NeedBar.allOf(raptor));
                            for (NeedBar bar : NeedBar.values()) {
                                AttributeInstance maximum = bar.maximumOf(raptor);
                                maximum.setBaseValue(2 * maximum.getBaseValue());
                            }
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertBands(helper, raptor, Band.WANTS, Band.WANTS, Band.WANTS);
                            helper.assertValueEqual(NeedBar.allOf(raptor), bars, "the bars");
                        })
                .thenSucceed();
    }

    /**
     * First the config calls a hunger of 40 percent urgent, and then the species file calls a
     * thirst of 60 percent satisfied. An animal with no AI follows too.
     */
    public static void aReloadThatMovesALineChangesTheBandWithNoBarChange(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        TestCleanup.atEnd(helper, () -> SpeciesRegistry.replace(loaded));
        var urgentLine = new ServerConfigTestEnvironment(HUNGER_URGENT_KEY, "0.5");
        SteppedRaptor.prepare(helper);
        CompoundTag saved = LadderGameTests.bars(40, 60);
        Dinosaur raptor = GrowthGameTests.load(helper, EntityInit.VELOCIRAPTOR.get(), saved.copy());
        Dinosaur still =
                WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(), saved, ASIDE);
        still.setNoAi(true);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertBands(helper, raptor, Band.WANTS, Band.WANTS, Band.SATISFIED);
                            assertBands(helper, still, Band.WANTS, Band.WANTS, Band.SATISFIED);
                            Object before = urgentLine.setup(helper.getLevel());
                            TestCleanup.atEnd(
                                    helper, () -> urgentLine.teardown(helper.getLevel(), before));
                            RuleReloads.changed();
                        })
                .thenExecuteAfter(
                        RELOAD_TICKS,
                        () -> {
                            assertBands(helper, raptor, Band.URGENT, Band.WANTS, Band.SATISFIED);
                            assertBands(helper, still, Band.URGENT, Band.WANTS, Band.SATISFIED);
                            replaceRecord(loaded, NeedBandGameTests::withThirstLineAtHalf);
                        })
                .thenExecuteAfter(
                        RELOAD_TICKS,
                        () -> {
                            for (Dinosaur animal : List.of(raptor, still)) {
                                assertBands(
                                        helper,
                                        animal,
                                        Band.URGENT,
                                        Band.SATISFIED,
                                        Band.SATISFIED);
                                NeedBar.HUNGER.assertShare(helper, animal, 0.4);
                                NeedBar.THIRST.assertShare(helper, animal, 0.6);
                            }
                        })
                .thenSucceed();
    }

    // The flags keep their own lines.

    /**
     * From 60 percent a first bite gives 78 and a second one 97, and from 40 percent a first drink
     * gives 90. So between two rounds its band is satisfied already, and it eats and drinks on.
     */
    public static void hungerStillEndsAMealAt90PercentAndADrinkWhenFull(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks blocks =
                new PlacedBlocks(helper)
                        .openFeeder(FEEDER, Items.BEEF)
                        .water(WATER.getX(), WATER.getZ());
        Dinosaur raptor =
                LadderGameTests.needy(
                        helper, EntityInit.VELOCIRAPTOR.get(), 60, LadderGameTests.FULL, MIDDLE);
        int[] satisfiedTicks = new int[2];
        helper.onEachTick(() -> {
            satisfiedTicks[0] += isHungry(raptor) && raptor.hungerBand() == Band.SATISFIED ? 1 : 0;
            satisfiedTicks[1] += isThirsty(raptor) && raptor.thirstBand() == Band.SATISFIED ? 1 : 0;
        });
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isHungry(raptor), "it is not hungry"))
                .thenWaitUntil(() -> helper.assertFalse(isHungry(raptor), "it is still hungry"))
                .thenExecute(() -> {
                    double share = NeedBar.HUNGER.shareOf(raptor);
                    helper.assertTrue(share > 0.9, "its meal ends at " + share);
                    helper.assertTrue(
                            satisfiedTicks[0] > LEAST_ROUND_TICKS,
                            "satisfied and hungry for only " + satisfiedTicks[0] + " ticks");
                    DinoNeedsUtils.setCurrentThirst(
                            raptor, 0.4F * DinoNeedsUtils.getMaxThirst(raptor));
                    DinoNeedsUtils.updateThirstyFlag(raptor);
                })
                .thenWaitUntil(() -> helper.assertFalse(isThirsty(raptor), "it is still thirsty"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            DinoNeedsUtils.isThirstFull(raptor),
                            "its drink ends at " + NeedBar.THIRST.shareOf(raptor));
                    helper.assertTrue(
                            satisfiedTicks[1] > LEAST_ROUND_TICKS,
                            "satisfied and thirsty for only " + satisfiedTicks[1] + " ticks");
                })
                .thenSucceed();
    }

    private static boolean isHungry(Dinosaur animal) {
        return DinoNeedsUtils.isHungry(animal);
    }

    private static boolean isThirsty(Dinosaur animal) {
        return LadderGameTests.knows(animal, MemoryModuleTypeInit.IS_THIRSTY.get());
    }

    // The species file.

    private static void replaceRecord(
            Map<EntityType<?>, SpeciesData> loaded, Function<SpeciesData, SpeciesData> change) {
        EntityType<?> type = EntityInit.VELOCIRAPTOR.get();
        SpeciesRegistry.replace(
                SpeciesRecordSwap.withRecord(loaded, type, change.apply(loaded.get(type))));
    }

    private static SpeciesData withDoubledMaxima(SpeciesData record) {
        SpeciesData.Stats old = record.stats();
        SpeciesData.Stats doubled =
                new SpeciesData.Stats(
                        old.maxHealth(),
                        old.healthRegenTicksPerHalfHeart(),
                        old.attackDamage(),
                        old.defense(),
                        old.speed(),
                        2 * old.energy(),
                        2 * old.hunger(),
                        2 * old.thirst(),
                        old.drinkSecondsToFull(),
                        old.stayAfterDrinkTicks(),
                        old.stayAfterMealTicks());
        return with(record, doubled, record.carriedOver());
    }

    private static SpeciesData withThirstLineAtHalf(SpeciesData record) {
        SpeciesData.CarriedOver old = record.carriedOver();
        SpeciesData.CarriedOver changed =
                new SpeciesData.CarriedOver(
                        old.eatRatePerDay(),
                        old.drinkRatePerDay(),
                        old.hungerDrainDays(),
                        old.thirstDrainDays(),
                        old.staminaDrainPerSecond(),
                        0.5,
                        old.rageThreshold(),
                        old.canFormGroup(),
                        old.maxSocialNeed(),
                        old.tamingTrustThreshold(),
                        old.visionQuality(),
                        old.aggressionLevel(),
                        old.intelligence(),
                        old.fertilityChance(),
                        old.immunity());
        return with(record, record.stats(), changed);
    }

    private static SpeciesData with(
            SpeciesData record, SpeciesData.Stats stats, SpeciesData.CarriedOver carriedOver) {
        return new SpeciesData(
                record.entityType(),
                record.clade(),
                stats,
                record.group(),
                record.breeding(),
                record.growth(),
                record.behaviour(),
                record.diet(),
                record.fossil(),
                record.movement(),
                record.look(),
                carriedOver,
                record.body(),
                record.mouth(),
                record.bodyProfile(),
                record.eyeshine());
    }

    // The bands of an animal.

    /** The three bands, and the byte that a client gets of them. */
    private static void assertBands(
            GameTestHelper helper, Dinosaur animal, Band hunger, Band thirst, Band stamina) {
        helper.assertValueEqual(animal.hungerBand(), hunger, "the band of the hunger");
        helper.assertValueEqual(animal.thirstBand(), thirst, "the band of the thirst");
        helper.assertValueEqual(animal.staminaBand(), stamina, "the band of the stamina");
        int expected = packed(hunger, 0) | packed(thirst, 2) | packed(stamina, 4);
        helper.assertValueEqual(
                (int) animal.getEntityData().get(Dinosaur.NEED_BANDS), expected, "the byte");
    }

    private static byte packed(Band band, int firstBit) {
        return (byte) (band.id() << firstBit);
    }

    /** One of the three bars with a band. */
    private enum NeedBar {
        HUNGER(
                DinoNeedsUtils::setCurrentHunger,
                DinoNeedsUtils::getCurrentHunger,
                Dinosaur::hungerBand),
        THIRST(
                DinoNeedsUtils::setCurrentThirst,
                DinoNeedsUtils::getCurrentThirst,
                Dinosaur::thirstBand),
        STAMINA(
                DinoNeedsUtils::setCurrentStamina,
                DinoNeedsUtils::getCurrentStamina,
                Dinosaur::staminaBand);

        private final BiConsumer<Dinosaur, Float> setter;
        private final ToDoubleFunction<Dinosaur> getter;
        private final Function<Dinosaur, Band> band;

        NeedBar(
                BiConsumer<Dinosaur, Float> setter,
                ToDoubleFunction<Dinosaur> getter,
                Function<Dinosaur, Band> band) {
            this.setter = setter;
            this.getter = getter;
            this.band = band;
        }

        static Map<NeedBar, Float> allOf(Dinosaur animal) {
            Map<NeedBar, Float> bars = new EnumMap<>(NeedBar.class);
            for (NeedBar bar : values()) {
                bars.put(bar, (float) bar.getter.applyAsDouble(animal));
            }
            return bars;
        }

        AttributeInstance maximumOf(Dinosaur animal) {
            Attribute maximum =
                    switch (this) {
                        case HUNGER -> AttributesInit.DINO_HUNGER_NEED.get();
                        case THIRST -> AttributesInit.DINO_THIRST_NEED.get();
                        case STAMINA -> AttributesInit.DINO_ENERGY_NEED.get();
                    };
            return animal.getAttribute(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(maximum));
        }

        double shareOf(Dinosaur animal) {
            return this.getter.applyAsDouble(animal) / this.maximumOf(animal).getValue();
        }

        void assertShare(GameTestHelper helper, Dinosaur animal, double expected) {
            GrowthGameTests.assertNear(
                    helper,
                    this.shareOf(animal),
                    expected,
                    SHARE_TOLERANCE,
                    "the share of the " + this);
        }

        /**
         * Checks the band on a line and right below it.
         *
         * @param line a line for which the maximum of the animal has a bar that is exactly on it
         * @param above the band on the line; the next worse one is below it
         */
        void assertLine(GameTestHelper helper, Dinosaur animal, double line, Band above) {
            float onLine = (float) (line * this.maximumOf(animal).getValue());
            this.setter.accept(animal, onLine);
            helper.assertTrue(
                    this.shareOf(animal) == line,
                    "no bar of the " + this + " is exactly at " + line);
            this.assertBand(helper, animal, onLine, above);
            Band below = above == Band.SATISFIED ? Band.WANTS : Band.URGENT;
            this.assertBand(helper, animal, Math.nextDown(onLine), below);
        }

        void assertBand(GameTestHelper helper, Dinosaur animal, float bar, Band expected) {
            this.setter.accept(animal, bar);
            helper.assertValueEqual(
                    this.band.apply(animal), expected, "the band of the " + this + " at " + bar);
        }
    }

    /** A raptor with its AI that keeps each value of the byte of its bands. */
    private static final class WatchedRaptor extends SteppedRaptor {
        private final List<Byte> bytes = new ArrayList<>();

        private WatchedRaptor(Level level) {
            super(level);
        }

        /** Loads one in the middle of the arena, which looks east and takes no strolls. */
        static WatchedRaptor spawn(GameTestHelper helper, CompoundTag saved) {
            WatchedRaptor raptor = new WatchedRaptor(helper.getLevel());
            raptor.load(
                    TagValueInput.create(
                            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
            raptor.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
            BabyGameTests.stopStrolls(raptor);
            helper.getLevel().addFreshEntity(raptor);
            return raptor;
        }

        @Override
        public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
            super.onSyncedDataUpdated(accessor);
            // The load in the constructor of the animal has no list yet.
            if (this.bytes != null && Dinosaur.NEED_BANDS.equals(accessor)) {
                this.bytes.add(this.getEntityData().get(Dinosaur.NEED_BANDS));
            }
        }
    }
}
