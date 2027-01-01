package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Surface;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.WaterProbe;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.MealRounds;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of an animal in water (F2.1): wading, swimming, the waterline, lily pads and boats. Run
 * a test with {@code /test run projectnublar:<name>}, where the name is the method name in lower
 * case.
 *
 * <p>Most animals have no behaviours: the test sends them straight ahead, to higher x. The water is
 * a pit in the floor of the arena or a tank of stone on it ({@link Pond}). Its surface is 8/9 of a
 * block above the bottom of its highest block.
 *
 * <p>The heights of the adults, in blocks: Tyrannosaurus 4.0, Velociraptor 2.1, Gallimimus 3.3,
 * Triceratops 3.0 and Brachiosaurus 12.43; a hatchling has 8 % of it. An animal wades in water up
 * to its wade share of this height and floats with its waterline share of it under water:
 * Tyrannosaurus 0.55 and 0.77, Velociraptor 0.55 and 0.61, Dilophosaurus 0.55 and 0.68, Gallimimus
 * 0.52 and 0.64, Triceratops 0.55 and 0.45, Brachiosaurus 0.55 and 0.43, Parasaurolophus 0.55 and
 * 0.65.
 */
public final class WaterGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final double SURFACE_IN_BLOCK = 8.0 / 9.0;

    /** The yaw of an animal that looks to higher x. */
    private static final float AHEAD = -90F;

    // The waterline of each animal times its height: how deep its feet are when it floats.
    private static final double TYRANNOSAURUS_LINE = 3.08;
    private static final double DILOPHOSAURUS_LINE = 2.0468;
    private static final double GALLIMIMUS_LINE = 2.112;
    private static final double PARASAUROLOPHUS_LINE = 2.7625;
    private static final double TRICERATOPS_LINE = 1.35;
    private static final double VELOCIRAPTOR_LINE = 1.281;
    private static final double BRACHIOSAURUS_LINE = 5.3449;
    private static final double HATCHLING_LINE = 0.108;

    private static final double LINE_TOLERANCE = 0.05;
    private static final double TOUCH = 1.0E-4;

    /** The least vertical speed that counts as bobbing, in blocks per tick. */
    private static final double BOB_SPEED = 0.005;

    /** The largest vertical motion of a swimmer, in blocks per tick. */
    private static final double MAX_VERTICAL_SPEED = 0.8;

    /** A tenth of the movement attribute 0.1783: vanilla's speed in water, in blocks per tick. */
    private static final double TRICERATOPS_STROKE = 0.0178;

    /** The run modifiers of the Gallimimus and the Tyrannosaurus. */
    private static final double GALLIMIMUS_RUN = 1.7525;

    private static final double TYRANNOSAURUS_RUN = 1.7189;

    /** Ticks for an animal to reach its speed or its waterline, and for a boat to lie still. */
    private static final int SETTLE_TICKS = 40;

    private static final int WATCH_TICKS = 100;

    /**
     * A Gallimimus swims 0.0252 blocks per tick, a tenth of its movement attribute. The 6 blocks of
     * the ragged bank that are too deep for it take 238 ticks, and it wades for some 12.
     */
    private static final int RAGGED_BANK_TICKS = 250;

    /**
     * The way of a Tyrannosaurus under lily pads. From 2.92 to 3.92 blocks it touches seven rows of
     * pads. At 0.02235 blocks per tick it takes 153 ticks, and the start 5 more.
     */
    private static final double PAD_BLOCKS = 3.42;

    private static final int PAD_TICKS = 158;

    private static final int MORE_TICKS = 5;

    private static final double BOAT_GAP = 0.3;

    /** The bottom of a boat that lies still, below the surface. */
    private static final double BOAT_DRAUGHT = 0.366;

    private static final double BOAT_ON_LINE_BLOCKS = 0.01;

    /** Half of a boat and half of a Tyrannosaurus beside each other. */
    private static final double BOAT_BESIDE = 1.47;

    private static final int LAKE_SIDE = 10;

    private WaterGameTests() {
        throw new AssertionError("No WaterGameTests instances");
    }

    // Wading and swimming.

    /** 1.4 blocks per second on land are 7 blocks in 100 ticks. */
    public static void anAdultTriceratopsWalksThroughAOneDeepRiverAtNineTenthsOfItsLandSpeed(
            GameTestHelper helper) {
        Pond river = Pond.pit(helper, 2, 21, 14, 18, 1);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur wader = walker(helper, type, 1, 3.5, river.floor(), 16.5);
        Dinosaur onLand = walker(helper, type, 1, 3.5, ground(helper), 6.5);
        Runnable walk =
                () -> {
                    goAhead(wader, 1);
                    goAhead(onLand, 1);
                };
        double[] start = new double[2];
        helper.startSequence()
                .thenExecuteFor(SETTLE_TICKS / 2, walk)
                .thenExecute(() -> {
                    assertMode(helper, wader, Mode.WADE);
                    start[0] = wader.getX();
                    start[1] = onLand.getX();
                })
                .thenExecuteFor(WATCH_TICKS, walk)
                .thenExecute(() -> {
                    assertMode(helper, wader, Mode.WADE);
                    double land = onLand.getX() - start[1];
                    assertNear(helper, land, 7.0, 0.35, "the way on land");
                    double share = (wader.getX() - start[0]) / land;
                    assertNear(helper, share, 0.9, 0.045, "the way in water against that on land");
                    river.end(wader, onLand);
                })
                .thenSucceed();
    }

    /** It swims across the same kind of river, 0.89 deep, because it is 0.24 blocks high. */
    public static void aTriceratopsHatchlingSwimsInItWithNoBobbing(GameTestHelper helper) {
        Pond river = Pond.pit(helper, 7, 15, 10, 14, 1);
        Dinosaur hatchling =
                walker(helper, EntityInit.TRICERATOPS.get(), 0, 8.5, river.floor(), 12.5);
        double line = river.surface() - HATCHLING_LINE;
        double[] lastY = new double[1];
        helper.startSequence()
                .thenExecuteFor(
                        60,
                        () -> {
                            goAhead(hatchling, 1);
                            lastY[0] = hatchling.getY();
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            goAhead(hatchling, 1);
                            assertMode(helper, hatchling, Mode.SWIM);
                            assertNear(helper, hatchling.getY(), line, LINE_TOLERANCE, "its feet");
                            double speed = hatchling.getY() - lastY[0];
                            assertNear(helper, speed, 0, BOB_SPEED, "its vertical speed");
                            lastY[0] = hatchling.getY();
                        })
                .thenExecute(() -> river.end(hatchling))
                .thenSucceed();
    }

    /** From 1 block under its line. */
    public static void fromRestTheFeetNeverRiseAboveTheLine(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 4, 19, 8, 15, 5);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        double adultLine = tank.surface() - TRICERATOPS_LINE;
        double hatchlingLine = tank.surface() - HATCHLING_LINE;
        Dinosaur adult = walker(helper, type, 1, 7.5, adultLine - 1, 12);
        Dinosaur hatchling = walker(helper, type, 0, 14.5, hatchlingLine - 1, 12);
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertNotAbove(helper, adult, adultLine);
                            assertNotAbove(helper, hatchling, hatchlingLine);
                        })
                .thenExecute(() -> {
                    assertNear(helper, adult.getY(), adultLine, LINE_TOLERANCE, "the adult");
                    assertNear(
                            helper, hatchling.getY(), hatchlingLine, LINE_TOLERANCE, "the young");
                    tank.end(adult, hatchling);
                })
                .thenSucceed();
    }

    /** In each tick it goes vanilla's way in water times its swim factor, 1 and then 1.5. */
    public static void aSwimmerMovesOnceATick(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 10, 14, 3);
        double line = tank.surface() - TRICERATOPS_LINE;
        Dinosaur swimmer = walker(helper, EntityInit.TRICERATOPS.get(), 1, 5.5, line, 12.5);
        Vec3[] last = new Vec3[1];
        Runnable look =
                () -> {
                    double way = swimmer.position().subtract(last[0]).horizontalDistance();
                    double expected = TRICERATOPS_STROKE * swimmer.swimFactor();
                    assertNear(helper, way, expected, 0.001, "its way in one tick");
                    last[0] = swimmer.position();
                    goAhead(swimmer, 1);
                };
        helper.startSequence()
                .thenExecuteFor(
                        SETTLE_TICKS,
                        () -> {
                            goAhead(swimmer, 1);
                            last[0] = swimmer.position();
                        })
                .thenExecuteFor(SETTLE_TICKS, look)
                .thenExecuteFor(
                        SETTLE_TICKS,
                        () -> {
                            // It speeds up by its own rule, and still makes one step in a tick.
                            double way = swimmer.position().subtract(last[0]).horizontalDistance();
                            last[0] = swimmer.position();
                            double own = swimmer.ownMoveControl().ownMove();
                            assertNear(helper, way, own, 0.001, "its way in one tick");
                            swimmer.setSwimFactor(1.5);
                            goAhead(swimmer, 1);
                        })
                .thenExecute(() -> {
                    double fastest = TRICERATOPS_STROKE * swimmer.swimFactor();
                    double own = swimmer.ownMoveControl().ownMove();
                    assertNear(helper, own, fastest, 0.002, "its way with the factor");
                    tank.end(swimmer);
                })
                .thenSucceed();
    }

    /** A light and a heavy one, half of the time to one side and half to the other. */
    public static void aSwimmerTurnsOnItsCircle(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 2, 21, 2, 21, 3);
        double line = tank.surface() - 1;
        Dinosaur heavy = walker(helper, EntityInit.TRICERATOPS.get(), 1, 5.5, line, 10.5);
        Dinosaur light = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1, 16.5, line, 8.5);
        List<OwnStepGameTests.Driven> swimmers =
                List.of(
                        new OwnStepGameTests.Driven(helper, heavy),
                        new OwnStepGameTests.Driven(helper, light));
        int[] tick = {0};
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        OwnStepGameTests.CURVE_TICKS,
                        () -> {
                            swimmers.forEach(OwnStepGameTests.Driven::assertSwims);
                            boolean isFirstHalf = tick[0]++ < OwnStepGameTests.CURVE_TICKS / 2;
                            swimmers.forEach(swimmer -> swimmer.driveOnCurve(isFirstHalf));
                        })
                .thenExecute(() -> {
                    swimmers.forEach(swimmer -> swimmer.assertTurnedAtLeast(60));
                    tank.end(heavy, light);
                })
                .thenSucceed();
    }

    /** It wants to go to a place behind it, and the water has no room for its circle. */
    public static void inASmallPoolItKeepsItsFacing(GameTestHelper helper) {
        Pond pool = Pond.tank(helper, 11, 12, 11, 12, 3);
        double line = pool.surface() - 1;
        Dinosaur swimmer = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1, 12, line, 12);
        MoveMetrics.noStandingTurn(helper, swimmer);
        Vec3 behind = swimmer.position().subtract(8, 0, 0);
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        100,
                        () -> {
                            assertMode(helper, swimmer, Mode.SWIM);
                            swimmer.getMoveControl()
                                    .setWantedPosition(behind.x, behind.y, behind.z, 1);
                            double off = Mth.degreesDifferenceAbs(swimmer.getYRot(), AHEAD);
                            helper.assertTrue(off < 45, "it turned by " + off + " degrees");
                        })
                .thenExecute(() -> pool.end(swimmer))
                .thenSucceed();
    }

    /** The Triceratops beside it keeps its own 0.45. */
    public static void aGallimimusWithWaterline0Point35SettlesAt0Point35OfItsHeight(
            GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        SpeciesRecordSwap.restoringSpecies(
                        loaded,
                        () -> {
                            SpeciesData high = withWaterline(loaded.get(type), 0.35);
                            SpeciesRegistry.replace(
                                    SpeciesRecordSwap.withRecord(loaded, type, high));
                            settleAtOwnLines(helper, loaded);
                        })
                .run();
    }

    private static void settleAtOwnLines(
            GameTestHelper helper, Map<EntityType<?>, SpeciesData> loaded) {
        Pond tank = Pond.tank(helper, 4, 19, 8, 15, 4);
        Dinosaur gallimimus = walker(helper, EntityInit.GALLIMIMUS.get(), 1, 7.5, tank.floor(), 12);
        Dinosaur triceratops =
                walker(helper, EntityInit.TRICERATOPS.get(), 1, 14.5, tank.floor(), 12);
        helper.startSequence()
                .thenExecuteAfter(
                        WATCH_TICKS,
                        SpeciesRecordSwap.restoringSpecies(
                                loaded,
                                () -> {
                                    double high = tank.surface() - 0.35 * 3.3;
                                    assertNear(
                                            helper,
                                            gallimimus.getY(),
                                            high,
                                            LINE_TOLERANCE,
                                            "the Gallimimus");
                                    double own = tank.surface() - TRICERATOPS_LINE;
                                    assertNear(
                                            helper,
                                            triceratops.getY(),
                                            own,
                                            LINE_TOLERANCE,
                                            "the Triceratops");
                                }))
                .thenExecute(() -> {
                    SpeciesRegistry.replace(loaded);
                    tank.end(gallimimus, triceratops);
                })
                .thenSucceed();
    }

    private static SpeciesData withWaterline(SpeciesData data, double waterline) {
        BodyProfile body = data.bodyProfile();
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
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
                new BodyProfile(
                        body.adultMassKg(), body.accelerationTicks(), body.wadeShare(), waterline));
    }

    /**
     * The depth is 1.70 and 1.89 by turns, then 1.51 for 3 blocks, then 0.51. It starts to swim
     * above 1.716 and wades again below 1.373. It wants to run, but swims at the pace of its walk.
     */
    public static void aGallimimusOnARaggedBankChangesModeExactlyTwice(GameTestHelper helper) {
        Pond bank = Pond.pit(helper, 2, 16, 10, 14, 2);
        for (int x : new int[] {2, 3, 4, 6}) {
            bank.fillRow(x, FLOOR_Y - 2, trapdoor());
        }
        for (int x = 8; x <= 10; x++) {
            bank.fillRow(x, FLOOR_Y - 2, pickles(3));
        }
        for (int x = 11; x <= 16; x++) {
            bank.fillRow(x, FLOOR_Y - 2, Blocks.STONE.defaultBlockState());
            bank.fillRow(x, FLOOR_Y - 1, pickles(3));
        }
        double start = bank.floor() + 3.0 / 16.0;
        Dinosaur gallimimus = wader(helper, EntityInit.GALLIMIMUS.get(), 3.5, start, 12.5);
        List<Mode> modes = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(1, () -> modes.add(gallimimus.waterMode()))
                .thenExecuteFor(
                        RAGGED_BANK_TICKS,
                        () -> {
                            if (LandPathGameTests.relative(helper, gallimimus).x < 13) {
                                goAhead(gallimimus, GALLIMIMUS_RUN);
                            }
                            if (gallimimus.waterMode() != modes.getLast()) {
                                modes.add(gallimimus.waterMode());
                            }
                        })
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            modes, List.of(Mode.WADE, Mode.SWIM, Mode.WADE), "the modes");
                    double x = LandPathGameTests.relative(helper, gallimimus).x;
                    helper.assertTrue(x > 12, "it came only to x " + x);
                    bank.end(gallimimus);
                })
                .thenSucceed();
    }

    /** The ledge is 0.89 under the surface and 0.39 above the feet of the swimmer. */
    public static void aSwimmingVelociraptorStepsUpALedgeUnderTheSurface(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 4, 17, 10, 14, 3);
        for (int x = 9; x <= 17; x++) {
            pond.fillRow(x, FLOOR_Y - 3, Blocks.STONE.defaultBlockState());
            pond.fillRow(x, FLOOR_Y - 2, Blocks.STONE.defaultBlockState());
        }
        double line = pond.surface() - VELOCIRAPTOR_LINE;
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1, 6.5, line, 12.5);
        helper.startSequence()
                .thenExecuteAfter(MORE_TICKS, () -> assertMode(helper, raptor, Mode.SWIM))
                .thenWaitUntil(() -> {
                    goAhead(raptor, 1);
                    assertPast(helper, raptor, 11);
                })
                .thenExecute(() -> {
                    double ledge = pond.surface() - SURFACE_IN_BLOCK;
                    assertNear(helper, raptor.getY(), ledge, TOUCH, "its feet");
                    pond.end(raptor);
                })
                .thenSucceed();
    }

    /**
     * It is 1.4 blocks high, so its feet are 0.854 under the surface. Its step of 1 block would
     * carry it onto the bank, 0.11 above the surface; only the climb-out may do that.
     */
    public static void aSmallSwimmerDoesNotStepOutOntoTheBank(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 12, 10, 14, 3);
        double line = pond.surface() - 0.854;
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur small = walker(helper, type, 0.632, 12, line, 12.5);
        assertNear(helper, small.bodyBox().height(), 1.4, 0.02, "its height");
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            goAhead(small, 1);
                            assertNear(helper, small.maxUpStep(), 1, 0, "its step");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(small.horizontalCollision, "it is not at the bank");
                    assertMode(helper, small, Mode.SWIM);
                    assertNear(helper, small.getY(), line, LINE_TOLERANCE, "its feet");
                    pond.end(small);
                })
                .thenSucceed();
    }

    /**
     * It is 1.1 blocks high in water 0.45 deep, so it swims with its feet on the ground. There
     * vanilla makes a body that pushes against a bank hop out of the water.
     */
    public static void aSwimmerWithItsFeetOnTheGroundDoesNotHopAtTheBank(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 12, 10, 14, 1);
        for (int x = 6; x <= 12; x++) {
            pond.fillRow(x, FLOOR_Y - 1, pickles(4));
        }
        double floor = pond.floor() + 7.0 / 16.0;
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur small = walker(helper, type, 0.475, 12, floor + 0.01, 12.5);
        assertNear(helper, small.bodyBox().height(), 1.1, 0.02, "its height");
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            goAhead(small, 1);
                            assertMode(helper, small, Mode.SWIM);
                            assertNear(helper, small.getY(), floor, LINE_TOLERANCE, "its feet");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(small.horizontalCollision, "it is not at the bank");
                    pond.end(small);
                })
                .thenSucceed();
    }

    /**
     * Its feet are 9 blocks under the surface, more than its probe sees, and 0.9 under the top of
     * the ledge. It steps up in the tick after it touches the ledge; without the step it rises only
     * 0.1 in that time.
     */
    public static void aSwimmerFarUnderTheSurfaceStepsUpALedge(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 8, 16, 10, 14, 11);
        for (int x = 12; x <= 16; x++) {
            tank.fillRow(x, FLOOR_Y, Blocks.STONE.defaultBlockState());
            tank.fillRow(x, FLOOR_Y + 1, Blocks.STONE.defaultBlockState());
        }
        double ledge = tank.floor() + 2;
        Dinosaur swimmer =
                walker(helper, EntityInit.GALLIMIMUS.get(), 1, 11.599, ledge - 0.9, 12.5);
        goAhead(swimmer, GALLIMIMUS_RUN);
        helper.startSequence()
                .thenExecuteFor(2, () -> goAhead(swimmer, GALLIMIMUS_RUN))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            swimmer.waterColumn().surface(), Surface.SUBMERGED, "the surface");
                    assertNear(helper, swimmer.getY(), ledge, TOUCH, "its feet");
                    tank.end(swimmer);
                })
                .thenSucceed();
    }

    /**
     * The water flows to higher x. A Triceratops that stands in it does not move. Only in its first
     * tick, before it has a water mode, the current pushes it once.
     */
    public static void theCurrentDoesNotPushAWader(GameTestHelper helper) {
        Pond stream = Pond.pit(helper, 8, 14, 10, 14, 1);
        for (int x = 9; x <= 14; x++) {
            stream.fillRow(x, FLOOR_Y - 1, flowing(16 - x));
        }
        Dinosaur wader = wader(helper, EntityInit.TRICERATOPS.get(), 11, stream.floor(), 12.5);
        double[] startX = new double[1];
        BlockPos feet = wader.blockPosition();
        Vec3 flow = helper.getLevel().getFluidState(feet).getFlow(helper.getLevel(), feet);
        helper.assertTrue(flow.x > 0.5, "the water flows by " + flow);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> startX[0] = wader.getX())
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertMode(helper, wader, Mode.WADE);
                            assertNear(helper, wader.getX() - startX[0], 0, 0.001, "its way");
                            stream.end(wader);
                        })
                .thenSucceed();
    }

    /** The speed in shallow water is 0.9 of that on land, so its attribute is 0.9487 of it. */
    public static void theWadingSpeedGoesAtTheEndOfTheWade(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 8, 14, 10, 14, 1);
        Dinosaur wader = wader(helper, EntityInit.TRICERATOPS.get(), 11, pond.floor(), 12.5);
        double onLand = wader.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.startSequence()
                .thenExecuteAfter(
                        MORE_TICKS,
                        () -> {
                            assertMode(helper, wader, Mode.WADE);
                            double wading = wader.getAttributeValue(Attributes.MOVEMENT_SPEED);
                            assertNear(helper, wading / onLand, 0.9487, 0.0001, "the share");
                            pond.drain();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertMode(helper, wader, Mode.LAND);
                            double after = wader.getAttributeValue(Attributes.MOVEMENT_SPEED);
                            assertNear(helper, after / onLand, 1, 0.0001, "the share on land");
                            pond.end(wader);
                        })
                .thenSucceed();
    }

    /**
     * The jump flag is on before its first tick, so before it swims, and it gets a jump input in
     * each tick. The loaders have different code for a jump in water: run this on both.
     */
    public static void aSwimmerWithAJumpInputInEachTickStaysAtItsLine(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 4, 19, 8, 16, 5);
        double line = tank.surface() - TYRANNOSAURUS_LINE;
        Dinosaur swimmer = tyrannosaurus(helper, 12, line, 12.5);
        swimmer.setJumping(true);
        helper.assertTrue(swimmer.isJumping(), "the jump flag is off before the swim");
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertNear(helper, swimmer.getY(), line, 0.01, "its feet");
                            swimmer.getJumpControl().jump();
                        })
                .thenExecute(() -> {
                    assertMode(helper, swimmer, Mode.SWIM);
                    tank.end(swimmer);
                })
                .thenSucceed();
    }

    // The first mode, saving and loading.

    /** 1.51 deep, between the two depths of a Triceratops: how it goes on depends on its feet. */
    public static void aSwimmerLoadedBetweenItsDepthsStillSwimsAndAGroundedOneWades(
            GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 5, 16, 10, 14, 2);
        for (int x = 5; x <= 16; x++) {
            pond.fillRow(x, FLOOR_Y - 2, pickles(3));
        }
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        double floor = pond.floor() + 6.0 / 16.0;
        Dinosaur swimmer = walker(helper, type, 1, 7.5, pond.surface() - TRICERATOPS_LINE, 12.5);
        Dinosaur wader = wader(helper, type, 13.5, floor, 12.5);
        Dinosaur[] loaded = new Dinosaur[2];
        Runnable look =
                () -> {
                    assertMode(helper, loaded[0], Mode.SWIM);
                    assertMode(helper, loaded[1], Mode.WADE);
                };
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            loaded[0] = reload(helper, type, swimmer);
                            loaded[1] = reload(helper, type, wader);
                        })
                .thenExecuteAfter(1, look)
                .thenExecuteAfter(MORE_TICKS, look)
                .thenExecute(() -> pond.end(loaded))
                .thenSucceed();
    }

    /** A client gets the flag of a loaded animal before its first tick. */
    public static void aLoadedSwimmerHasItsSwimFlagBeforeItsFirstTick(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 15, 10, 14, 3);
        double line = pond.surface() - VELOCIRAPTOR_LINE;
        Dinosaur swimmer = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1, 10.5, line, 12.5);
        helper.startSequence()
                .thenExecuteAfter(
                        MORE_TICKS,
                        () -> {
                            helper.assertFalse(swimmer.isWaterTired(), "a new animal is tired");
                            swimmer.setWaterTired(true);
                            Dinosaur loaded =
                                    reload(helper, EntityInit.VELOCIRAPTOR.get(), swimmer);
                            helper.assertTrue(hasSwimFlag(loaded), "no swim flag after the load");
                            helper.assertTrue(loaded.isWaterTired(), "it is no longer tired");
                            assertMode(helper, loaded, Mode.UNSET);
                            pond.end(loaded);
                        })
                .thenSucceed();
    }

    public static void aLoadedSwimmerWhoseWaterIsGoneHasNoSwimFlagAfterItsFirstTick(
            GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 15, 10, 14, 3);
        double line = pond.surface() - VELOCIRAPTOR_LINE;
        Dinosaur swimmer = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1, 10.5, line, 12.5);
        Dinosaur[] loaded = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        MORE_TICKS,
                        () -> {
                            pond.drain();
                            loaded[0] = reload(helper, EntityInit.VELOCIRAPTOR.get(), swimmer);
                            helper.assertTrue(hasSwimFlag(loaded[0]), "no flag after the load");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertMode(helper, loaded[0], Mode.LAND);
                            helper.assertFalse(hasSwimFlag(loaded[0]), "the flag stayed on");
                            pond.end(loaded);
                        })
                .thenSucceed();
    }

    /**
     * An animal that no growth pass has seen has no height yet. The test gives it one tick of
     * vanilla's movement by hand, before it is in the world: it sinks by a sixteenth of the
     * gravity.
     */
    public static void aHatchlingWithNoHeightRunsVanillaWaterMovementForOneTickThenSwims(
            GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 15, 10, 14, 2);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur hatchling = GrowthGameTests.create(helper, type);
        face(helper, hatchling, 10.5, pond.surface() - 1, 12.5);
        hatchling.baseTick();
        helper.assertTrue(hatchling.isInWater(), "it is not in the water");
        hatchling.travel(Vec3.ZERO);
        assertMode(helper, hatchling, Mode.UNSET);
        double sinking = hatchling.getDeltaMovement().y;
        assertNear(helper, sinking, -0.005, TOUCH, "its vertical motion");

        hatchling.prepareSpawn(DefaultBase.cleanGenome(type), 0);
        hatchling.removeFreeWill();
        helper.getLevel().addFreshEntity(hatchling);
        helper.startSequence()
                .thenExecuteAfter(1, () -> assertMode(helper, hatchling, Mode.SWIM))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double line = pond.surface() - HATCHLING_LINE;
                            assertNear(helper, hatchling.getY(), line, LINE_TOLERANCE, "its feet");
                            pond.end(hatchling);
                        })
                .thenSucceed();
    }

    // The float step.

    public static void aPushOf0Point4ReturnsToTheLineWithin60TicksAndNeverBelowIt(
            GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 7, 16, 8, 15, 5);
        double line = tank.surface() - GALLIMIMUS_LINE;
        Dinosaur swimmer = walker(helper, EntityInit.GALLIMIMUS.get(), 1, 12, line, 12);
        double[] highest = {line};
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> swimmer.push(0, 0.4, 0))
                .thenExecuteFor(
                        60,
                        () -> {
                            helper.assertTrue(
                                    swimmer.getY() > line - BOB_SPEED,
                                    "it sank to " + (swimmer.getY() - line) + " of its line");
                            highest[0] = Math.max(highest[0], swimmer.getY());
                        })
                .thenExecute(() -> {
                    helper.assertTrue(highest[0] > line + 0.3, "the push did not lift it");
                    assertNear(helper, swimmer.getY(), line, LINE_TOLERANCE, "its feet");
                    tank.end(swimmer);
                })
                .thenSucceed();
    }

    /**
     * The same push with a slab 0.23 blocks above the box by which it moves. The slab is over a
     * side of the body and not over its middle, where it would be the roof of its water.
     */
    public static void aStoneBlockAboveTheSwimmerStopsItWithNoUpwardMotionAfterTheFirstTick(
            GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 7, 16, 8, 15, 5);
        double line = tank.surface() - DILOPHOSAURUS_LINE;
        Dinosaur swimmer = walker(helper, EntityInit.DILOPHOSAURUS.get(), 1, 12.3, line, 12.5);
        // The box is 2.43 high, so its top is 0.383 above the surface and 0.228 below this slab.
        BlockState slab =
                Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        tank.set(new BlockPos(11, tank.topY() + 1, 12), slab);
        double[] lastY = new double[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> swimmer.push(0, 0.4, 0))
                .thenExecuteAfter(
                        1,
                        () -> {
                            lastY[0] = swimmer.getY();
                            assertNear(helper, lastY[0], line + 0.228, 0.01, "its feet");
                        })
                .thenExecuteFor(
                        60,
                        () -> {
                            helper.assertTrue(swimmer.getY() <= lastY[0], "it went up again");
                            lastY[0] = swimmer.getY();
                        })
                .thenExecute(() -> {
                    assertNear(helper, swimmer.getY(), line, LINE_TOLERANCE, "its feet");
                    tank.end(swimmer);
                })
                .thenSucceed();
    }

    /** Its probe sees 3 blocks up, so it does not see the surface at first. */
    public static void aHatchlingTwentyBlocksUnderTheSurfaceRisesToItsLine(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 11, 13, 11, 13, 21);
        double line = tank.surface() - HATCHLING_LINE;
        double start = tank.surface() - 20;
        Dinosaur hatchling = walker(helper, EntityInit.TRICERATOPS.get(), 0, 12.5, start, 12.5);
        double[] lastY = {start};
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            double speed = hatchling.getY() - lastY[0];
                            assertNear(
                                    helper,
                                    speed,
                                    0,
                                    MAX_VERTICAL_SPEED + TOUCH,
                                    "its vertical speed");
                            assertNotAbove(helper, hatchling, line);
                            lastY[0] = hatchling.getY();
                        })
                .thenExecute(() -> {
                    assertNear(helper, hatchling.getY(), line, LINE_TOLERANCE, "its feet");
                    tank.end(hatchling);
                })
                .thenSucceed();
    }

    /** 0.55 of its height are 6.8 blocks. */
    public static void anAdultBrachiosaurusWadesInSixDeepWaterWithItsEyesDry(
            GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 9, 15, 6);
        Dinosaur wader = wader(helper, EntityInit.BRACHIOSAURUS.get(), 6, tank.floor(), 12.5);
        double startX = wader.getX();
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            goAhead(wader, 1);
                            assertMode(helper, wader, Mode.WADE);
                            assertNear(helper, wader.getY(), tank.floor(), TOUCH, "its feet");
                            helper.assertFalse(
                                    wader.isEyeInFluid(FluidTags.WATER), "its eyes are wet");
                        })
                .thenExecute(() -> {
                    double way = wader.getX() - startX;
                    helper.assertTrue(way > 4, "it waded only " + way + " blocks");
                    tank.end(wader);
                })
                .thenSucceed();
    }

    /**
     * The seven adults float at their lines in both size modes, for 400 ticks: with their eyes dry,
     * with all their air and with no damage. Then the test holds them down at the floor, and they
     * lose air. The Brachiosaurus reaches out of the water there too.
     */
    public static void theSixAdultsFloatWithDryEyesInBothSizeModes(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 2, 21, 3, 20, 8);
        List<Dinosaur> swimmers = new ArrayList<>();
        for (boolean isScaleModeOn : new boolean[] {true, false}) {
            for (Map.Entry<EntityType<? extends Dinosaur>, Double> entry : lines().entrySet()) {
                Dinosaur animal =
                        GrowthGameTests.spawnWithScaleMode(
                                helper, entry.getKey(), 1, isScaleModeOn);
                animal.setNoAi(false);
                animal.removeFreeWill();
                int place = swimmers.size();
                double x = 3.7 + 4 * (place % 5);
                double z = 5.5 + 6 * (place / 5);
                face(helper, animal, x, tank.surface() - entry.getValue(), z);
                swimmers.add(animal);
            }
        }
        List<Dinosaur> under =
                swimmers.stream()
                        .filter(animal -> animal.getType() != EntityInit.BRACHIOSAURUS.get())
                        .toList();
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        400, () -> swimmers.forEach(animal -> assertBreathes(helper, animal)))
                .thenExecute(() ->
                        swimmers.forEach(animal ->
                                GrowthGameTests.assertUnhurt(
                                        helper, animal, animal.getMaxHealth())))
                .thenExecuteFor(
                        SETTLE_TICKS,
                        () ->
                                under.forEach(animal ->
                                        animal.setPos(animal.getX(), tank.floor(), animal.getZ())))
                .thenExecute(() -> {
                    for (Dinosaur animal : under) {
                        helper.assertTrue(
                                animal.getAirSupply() < animal.getMaxAirSupply(),
                                animal + " has all its air under water");
                    }
                    tank.end(swimmers.toArray(Entity[]::new));
                })
                .thenSucceed();
    }

    /** How deep the feet of each adult are when it floats. */
    private static Map<EntityType<? extends Dinosaur>, Double> lines() {
        Map<EntityType<? extends Dinosaur>, Double> lines = new LinkedHashMap<>();
        lines.put(EntityInit.TYRANNOSAURUS_REX.get(), TYRANNOSAURUS_LINE);
        lines.put(EntityInit.VELOCIRAPTOR.get(), VELOCIRAPTOR_LINE);
        lines.put(EntityInit.DILOPHOSAURUS.get(), DILOPHOSAURUS_LINE);
        lines.put(EntityInit.GALLIMIMUS.get(), GALLIMIMUS_LINE);
        lines.put(EntityInit.TRICERATOPS.get(), TRICERATOPS_LINE);
        lines.put(EntityInit.BRACHIOSAURUS.get(), BRACHIOSAURUS_LINE);
        lines.put(EntityInit.PARASAUROLOPHUS.get(), PARASAUROLOPHUS_LINE);
        return lines;
    }

    private static void assertBreathes(GameTestHelper helper, Dinosaur animal) {
        assertMode(helper, animal, Mode.SWIM);
        helper.assertFalse(
                animal.isEyeInFluid(FluidTags.WATER), animal + " has its eyes under water");
        helper.assertValueEqual(
                animal.getAirSupply(), animal.getMaxAirSupply(), "the air of " + animal);
    }

    /**
     * The eyes are at 0.85 of the height of the species in both size modes, of an adult and of a
     * hatchling. Those of a Brachiosaurus are far above the box by which it walks, which is 5.96
     * blocks high: a roof over this box, also one at its eyes, is no wall for the animal; a block
     * in the box is one.
     */
    public static void theEyesAreAtOneHeightInBothSizeModes(GameTestHelper helper) {
        double[] eyes = {3.4, 1.785, 2.5585, 2.21, 2.55, 10.5655, 3.6125};
        int species = 0;
        for (EntityType<? extends Dinosaur> type : lines().keySet()) {
            for (boolean isScaleModeOn : new boolean[] {true, false}) {
                assertEyes(helper, type, 1, isScaleModeOn, eyes[species]);
                assertEyes(helper, type, 0, isScaleModeOn, 0.08 * eyes[species]);
            }
            species++;
        }

        Dinosaur low =
                GrowthGameTests.spawnWithScaleMode(
                        helper, EntityInit.BRACHIOSAURUS.get(), 1, false);
        BlockPos inTheBox = GrowthGameTests.MIDDLE.above(5);
        BlockPos overTheBox = GrowthGameTests.MIDDLE.above(6);
        BlockPos atTheEyes = GrowthGameTests.MIDDLE.above(10);
        BlockState stone = Blocks.STONE.defaultBlockState();
        GrowthGameTests.placeRoof(helper, overTheBox, stone);
        GrowthGameTests.placeRoof(helper, atTheEyes, stone);
        helper.assertFalse(low.isInWall(), "the roof over its box is a wall");
        GrowthGameTests.placeRoof(helper, inTheBox, stone);
        helper.assertTrue(low.isInWall(), "the stone in its box is no wall");
        low.discard();
        // The roofs are above the arena, which vanilla does not clear.
        for (BlockPos roof : List.of(inTheBox, overTheBox, atTheEyes)) {
            GrowthGameTests.placeRoof(helper, roof, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    /** A lake on a stone ceiling is not around the animal that walks below it. */
    public static void aBrachiosaurusUnderALakeWalksAsOnLand(GameTestHelper helper) {
        walksUnder(helper, Blocks.WATER.defaultBlockState());
    }

    /** The same with lava, which does not burn it either. */
    public static void aBrachiosaurusUnderALavaLakeWalksAsOnLand(GameTestHelper helper) {
        walksUnder(helper, Blocks.LAVA.defaultBlockState());
    }

    /**
     * An adult Brachiosaurus walks by a box of 5.96 blocks and has its eyes at 10.57, here with the
     * size mode off. It walks under a ceiling that is 6 blocks high, and its eyes are in the lake
     * on that ceiling. A second one walks under the open sky, at 1.3 blocks per second.
     */
    private static void walksUnder(GameTestHelper helper, BlockState fluid) {
        BlockPos lowest = new BlockPos(2, FLOOR_Y + 7, 14);
        Pond lake = new Pond(helper, lowest, new BlockPos(21, FLOOR_Y + 11, 19), fluid);
        Dinosaur below = lowBrachiosaurus(helper, 16.5);
        Dinosaur onLand = lowBrachiosaurus(helper, 5.5);
        Runnable walk =
                () -> {
                    helper.assertFalse(below.isInWater(), "it is in the water over the ceiling");
                    helper.assertFalse(below.isInLava(), "it is in the lava over the ceiling");
                    assertMode(helper, below, Mode.LAND);
                    goAhead(below, 1);
                    goAhead(onLand, 1);
                };
        double[] start = new double[2];
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(SETTLE_TICKS / 2, walk)
                .thenExecute(() -> {
                    start[0] = below.getX();
                    start[1] = onLand.getX();
                })
                .thenExecuteFor(WATCH_TICKS, walk)
                .thenExecute(() -> {
                    double land = onLand.getX() - start[1];
                    helper.assertTrue(land > 5, "the way on land is only " + land);
                    double share = (below.getX() - start[0]) / land;
                    assertNear(helper, share, 1, 0.02, "the way below against that on land");
                    helper.assertValueEqual(
                            below.getAirSupply(), below.getMaxAirSupply(), "its air");
                    GrowthGameTests.assertUnhurt(helper, below, below.getMaxHealth());
                    lake.end(below, onLand);
                })
                .thenSucceed();
    }

    /** An adult with the size mode off and no behaviours. It stands and looks to higher x. */
    private static Dinosaur lowBrachiosaurus(GameTestHelper helper, double z) {
        Dinosaur animal =
                GrowthGameTests.spawnWithScaleMode(
                        helper, EntityInit.BRACHIOSAURUS.get(), 1, false);
        animal.setNoAi(false);
        animal.removeFreeWill();
        face(helper, animal, 5.5, ground(helper), z);
        return animal;
    }

    private static void assertEyes(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double fraction,
            boolean isScaleModeOn,
            double expected) {
        Dinosaur animal = GrowthGameTests.spawnWithScaleMode(helper, type, fraction, isScaleModeOn);
        String what = "the eyes of " + animal + ", grown " + fraction + ", mode " + isScaleModeOn;
        assertNear(helper, animal.getEyeHeight(), expected, 1.0E-3, what);
        animal.discard();
    }

    /** In the animal's next tick it falls; the floor is 1.8 blocks below its feet. */
    public static void aSwimmerWhosePondIsDrainedFallsAndWalks(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 15, 9, 14, 2);
        double line = pond.surface() - HATCHLING_LINE;
        Dinosaur swimmer = walker(helper, EntityInit.TRICERATOPS.get(), 0, 8.5, line, 12.5);
        BlockPos goal = new BlockPos(11, FLOOR_Y - 2, 12);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertMode(helper, swimmer, Mode.SWIM);
                            helper.assertTrue(hasSwimFlag(swimmer), "a swimmer has no swim flag");
                            pond.drain();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertMode(helper, swimmer, Mode.LAND);
                            helper.assertFalse(hasSwimFlag(swimmer), "the swim flag is still on");
                        })
                .thenExecuteAfter(
                        11,
                        () -> {
                            helper.assertTrue(swimmer.onGround(), "it does not stand");
                            assertNear(helper, swimmer.getY(), pond.floor(), TOUCH, "its feet");
                            LandPathGameTests.findPath(helper, swimmer, goal);
                        })
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, swimmer).x;
                    helper.assertTrue(
                            swimmer.getNavigation().isDone() && Math.abs(x - 11.5) < 0.75,
                            "it walked only to x " + x);
                })
                .thenExecute(() -> pond.end(swimmer))
                .thenSucceed();
    }

    // The needs, the flag and the cost.

    /** The found water is taken from its memory, and the next scan is 20 ticks later. */
    public static void aThirstyAnimalInWaterDrinksWhereItStands(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Pond pond = Pond.pit(helper, 6, 17, 8, 15, 1);
        Dinosaur animal =
                GrowthGameTests.spawn(
                        helper, EntityInit.TRICERATOPS.get(), new BlockPos(12, FLOOR_Y - 1, 12), 1);
        animal.setNoAi(false);
        Vec3[] start = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(
                                        animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                                "no scan for water yet"))
                // Else the scan after the first one finds the water again before it drinks.
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                NearestBlockGameTests.hasJustScanned(animal),
                                "the next scan is near"))
                .thenExecute(() -> {
                    assertMode(helper, animal, Mode.WADE);
                    BrainUtil.clearMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
                    BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
                    DinoNeedsUtils.setCurrentThirst(
                            animal, DinoNeedsUtils.getMaxThirst(animal) / 2);
                    animal.ladderGates().mark();
                    start[0] = animal.position();
                })
                .thenExecuteAfter(
                        3 + MealRounds.SETTLE_TICKS,
                        () -> helper.assertTrue(animal.isDrinking(), "it does not drink"))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                DinoNeedsUtils.getCurrentThirst(animal)
                                        > 0.99F * DinoNeedsUtils.getMaxThirst(animal),
                                "it is thirsty"))
                .thenExecute(() -> {
                    double way = animal.position().distanceTo(start[0]);
                    helper.assertTrue(way < 1, "it went " + way + " blocks to its drink");
                    pond.end(animal);
                })
                .thenSucceed();
    }

    /**
     * It walks to its water, and then it strolls to the same block. In that tick the water dries.
     */
    public static void waterThatDriesDoesNotEraseAStrollToTheSameBlock(GameTestHelper helper) {
        driesOnTheWay(helper, true);
    }

    /** The control: it has only the walk to its water when that dries. */
    public static void itDoesEraseTheWalkToThatWater(GameTestHelper helper) {
        driesOnTheWay(helper, false);
    }

    private static void driesOnTheWay(GameTestHelper helper, boolean strolls) {
        LandPathGameTests.setMorning(helper);
        BlockPos place = new BlockPos(19, FLOOR_Y - 1, 12);
        Pond pond = Pond.pit(helper, place.getX(), place.getX(), place.getZ(), place.getZ(), 1);
        BlockPos water = helper.absolutePos(place);
        Dinosaur animal =
                GrowthGameTests.spawn(
                        helper, EntityInit.VELOCIRAPTOR.get(), new BlockPos(3, FLOOR_Y, 12), 1);
        animal.setNoAi(false);
        int[] walkTicks = new int[1];
        WalkTarget[] walk = new WalkTarget[1];
        helper.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS, () -> BabyGameTests.makeThirsty(animal))
                .thenWaitUntil(() -> {
                    boolean walks = TestSwimmer.walksTo(animal, water) && !animal.stoodInLastTick();
                    walkTicks[0] += walks ? 1 : 0;
                    helper.assertTrue(
                            walkTicks[0] >= DrinkGameTests.WALKED_TICKS,
                            "it does not walk to its water");
                })
                .thenExecute(() -> {
                    walk[0] = walkOf(animal);
                    if (strolls) {
                        float speed = walk[0].getSpeedModifier();
                        walk[0] = new WalkTarget(water, speed, 0);
                        animal.setWalk(new Owner(Activity.IDLE, Kind.STROLL), walk[0]);
                    }
                    pond.drain();
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(
                                    BrainUtil.hasMemory(
                                            animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                                    "it still knows the water that dried");
                            helper.assertValueEqual(
                                    walkOf(animal) == walk[0], strolls, "whether its walk goes on");
                        })
                // The water sensor looks twice in this time.
                .thenExecuteFor(
                        SETTLE_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        walkOf(animal) == walk[0],
                                        strolls,
                                        "whether its walk goes on later"))
                .thenExecute(() -> pond.end(animal))
                .thenSucceed();
    }

    private static @Nullable WalkTarget walkOf(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
    }

    /** One write when the swim starts and one when the water is gone. */
    public static void theSwimFlagIsWrittenOncePerModeChange(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 15, 10, 14, 3);
        FlagRaptor raptor = new FlagRaptor(helper.getLevel());
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        GrowthGameTests.place(
                helper, raptor, LandPathGameTests.START, DefaultBase.cleanGenome(type), 1);
        raptor.setNoAi(false);
        raptor.removeFreeWill();
        face(helper, raptor, 9.5, pond.surface() - VELOCIRAPTOR_LINE, 12.5);
        helper.startSequence()
                .thenExecuteFor(SETTLE_TICKS, () -> goAhead(raptor, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(raptor.flagWrites, 1, "the writes of a swim");
                    pond.drain();
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(raptor.flagWrites, 2, "the writes at its end");
                            pond.end(raptor);
                        })
                .thenSucceed();
    }

    /**
     * Each probe makes a new column, so the columns count the probes: an animal that stays in one
     * block probes in each fourth tick. A probe of a Gallimimus reads 9 blocks at most.
     */
    public static void oneHundredSwimmersProbeAtMostNineBlocksEachPerTick(GameTestHelper helper) {
        Pond lake = Pond.pit(helper, 2, 21, 2, 21, 3);
        List<Dinosaur> swimmers = new ArrayList<>();
        for (int i = 0; i < LAKE_SIDE * LAKE_SIDE; i++) {
            Dinosaur swimmer =
                    GrowthGameTests.spawn(
                            helper, EntityInit.GALLIMIMUS.get(), LandPathGameTests.START, 1);
            double x = 3 + 2 * (i % LAKE_SIDE);
            double z = 3 + 2 * (i / LAKE_SIDE);
            face(helper, swimmer, x, lake.surface() - GALLIMIMUS_LINE, z);
            swimmers.add(swimmer);
        }
        WaterMotion.Column[] last = new WaterMotion.Column[swimmers.size()];
        int[] probes = new int[swimmers.size()];
        helper.startSequence()
                .thenExecuteAfter(
                        MORE_TICKS,
                        () -> {
                            for (int i = 0; i < last.length; i++) {
                                last[i] = swimmers.get(i).waterColumn();
                            }
                        })
                .thenExecuteFor(
                        SETTLE_TICKS + 1,
                        () -> {
                            for (int i = 0; i < last.length; i++) {
                                WaterMotion.Column column = swimmers.get(i).waterColumn();
                                probes[i] += column == last[i] ? 0 : 1;
                                last[i] = column;
                            }
                        })
                .thenExecute(() -> {
                    for (int i = 0; i < probes.length; i++) {
                        assertMode(helper, swimmers.get(i), Mode.SWIM);
                        helper.assertValueEqual(probes[i], SETTLE_TICKS / 4, "the probes");
                        int reads = readsOfOneProbe(helper, swimmers.get(i));
                        helper.assertTrue(reads <= 9, "one probe read " + reads + " blocks");
                    }
                    lake.end(swimmers.toArray(Dinosaur[]::new));
                })
                .thenSucceed();
    }

    private static int readsOfOneProbe(GameTestHelper helper, Dinosaur swimmer) {
        CountingLevel level = new CountingLevel(helper.getLevel());
        WaterMotion.Column column =
                WaterProbe.probe(
                        level, swimmer.blockPosition(), 1.716, 3.3, ThinCover.readAsAir(swimmer));
        helper.assertValueEqual(column, swimmer.waterColumn(), "the column of the animal");
        return level.reads;
    }

    /** The column probe loads no chunk: it reads a far column as dry. */
    public static void aProbeOfAnUnloadedColumnLoadsNoChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(100_000, 0, 0);
        helper.assertFalse(level.isLoaded(far), "the far chunk is loaded before the probe");
        WaterMotion.Column column = WaterProbe.probe(level, far, 1.716, 3.3, state -> false);
        helper.assertTrue(column.surface() == Surface.NONE, "water in a far chunk");
        helper.assertFalse(level.isLoaded(far), "the probe loaded the far chunk");
        helper.succeed();
    }

    // Things that lie on the water.

    /**
     * It comes from the bank and goes up the other bank. Its box, 1.45 wide, passes over three rows
     * of the six columns of pads.
     */
    public static void aTriceratopsWadesThroughAPondFullOfLilyPads(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 9, 14, 5, 19, 1);
        pond.cover(Blocks.LILY_PAD.defaultBlockState());
        Dinosaur triceratops =
                walker(helper, EntityInit.TRICERATOPS.get(), 1, 6.5, ground(helper), 12.5);
        Set<Mode> modes = new HashSet<>();
        helper.startSequence()
                .thenIdle(MORE_TICKS)
                .thenWaitUntil(() -> {
                    goAhead(triceratops, 1);
                    modes.add(triceratops.waterMode());
                    assertPast(helper, triceratops, 16.5);
                })
                .thenExecute(() -> {
                    helper.assertValueEqual(modes, Set.of(Mode.LAND, Mode.WADE), "how it went");
                    for (int x = 9; x <= 14; x++) {
                        for (int z = 11; z <= 13; z++) {
                            helper.assertFalse(
                                    hasPad(helper, x, FLOOR_Y, z), "a pad is left on its way");
                        }
                        helper.assertTrue(
                                hasPad(helper, x, FLOOR_Y, 9), "a pad beside its way is gone");
                        helper.assertTrue(
                                hasPad(helper, x, FLOOR_Y, 15), "a pad beside its way is gone");
                    }
                    helper.assertValueEqual(pond.pads(), 6 * 15 - 18, "the pads that are left");
                    helper.assertValueEqual(padItems(pond), 18, "the lily pads as items");
                    pond.end(triceratops);
                })
                .thenSucceed();
    }

    /** The pads lie 2 blocks above the floor, and its step is 2.5 blocks high. */
    public static void aBrachiosaurusDoesNotClimbOnLilyPads(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 8, 16, 2);
        tank.cover(Blocks.LILY_PAD.defaultBlockState());
        Dinosaur wader = wader(helper, EntityInit.BRACHIOSAURUS.get(), 6, tank.floor(), 12.5);
        double startX = wader.getX();
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            goAhead(wader, 1);
                            assertNear(helper, wader.getY(), tank.floor(), TOUCH, "its feet");
                        })
                .thenExecute(() -> {
                    double way = wader.getX() - startX;
                    helper.assertTrue(way > 4, "it waded only " + way + " blocks");
                    helper.assertTrue(tank.pads() > 0, "all pads are gone");
                    tank.end(wader);
                })
                .thenSucceed();
    }

    /**
     * The pads lie 6 blocks above the floor: over the box by which it wades, 5.96 blocks high, and
     * at its neck. From x 12 on the floor is a block higher. It can step up there only when the
     * pads over its back are gone.
     */
    public static void aBrachiosaurusInSixDeepWaterBreaksTheLilyPadsOverItsBack(
            GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 9, 15, 6);
        for (int x = 12; x <= 20; x++) {
            tank.fillRow(x, FLOOR_Y, Blocks.STONE.defaultBlockState());
        }
        tank.cover(Blocks.LILY_PAD.defaultBlockState());
        Dinosaur wader = wader(helper, EntityInit.BRACHIOSAURUS.get(), 6, tank.floor(), 12.5);
        helper.startSequence()
                .thenIdle(1)
                .thenWaitUntil(() -> {
                    goAhead(wader, 1);
                    assertPast(helper, wader, 14.5);
                })
                .thenExecute(() -> {
                    assertNear(helper, wader.getY(), tank.floor() + 1, TOUCH, "its feet");
                    int padY = tank.topY() + 1;
                    for (int x = 6; x <= 14; x++) {
                        for (int z = 11; z <= 13; z++) {
                            helper.assertFalse(
                                    hasPad(helper, x, padY, z), "a pad is left on its way");
                        }
                        helper.assertTrue(
                                hasPad(helper, x, padY, 9), "a pad beside its way is gone");
                    }
                    tank.end(wader);
                })
                .thenSucceed();
    }

    /**
     * It breaks the pads that its box touches, 1.56 wide, with 0.3 blocks to each side: three rows
     * of seven pads on its way. Each pad gives one item. The pads do not slow it, and it wants to
     * run, but only a hunter swims faster than at the pace of its walk.
     */
    public static void aTyrannosaurusSwimsAtItsLineUnderLilyPads(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 8, 16, 5);
        tank.cover(Blocks.LILY_PAD.defaultBlockState());
        double line = tank.surface() - TYRANNOSAURUS_LINE;
        Dinosaur swimmer = tyrannosaurus(helper, 6, line, 12.5);
        double startX = swimmer.getX();
        helper.startSequence()
                .thenIdle(1)
                .thenExecuteFor(
                        PAD_TICKS,
                        () -> {
                            goAhead(swimmer, TYRANNOSAURUS_RUN);
                            assertMode(helper, swimmer, Mode.SWIM);
                            assertNear(helper, swimmer.getY(), line, 0.1, "its feet");
                        })
                .thenExecute(() -> {
                    double way = swimmer.getX() - startX;
                    assertNear(helper, way, PAD_BLOCKS, 0.1, "its way");
                    for (int x = 5; x <= 10; x++) {
                        for (int z = 11; z <= 13; z++) {
                            helper.assertFalse(
                                    hasPad(helper, x, tank.topY() + 1, z),
                                    "a pad is left on its way");
                        }
                    }
                    helper.assertValueEqual(tank.pads(), 18 * 9 - 21, "the pads that are left");
                    helper.assertValueEqual(padItems(tank), 21, "the lily pads as items");
                    tank.end(swimmer);
                })
                .thenSucceed();
    }

    /** The slab begins 1/9 of a block above the surface, and the body is 4 blocks high. */
    public static void aStoneSlabOverTheWaterIsStillARoof(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 8, 16, 8, 16, 5);
        for (int x = 11; x <= 13; x++) {
            for (int z = 11; z <= 13; z++) {
                tank.set(
                        new BlockPos(x, tank.topY() + 1, z),
                        Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
            }
        }
        double underRoof = tank.surface() + 1.0 / 9.0 - 4;
        Dinosaur swimmer = tyrannosaurus(helper, 12.5, underRoof - 0.5, 12.5);
        helper.startSequence()
                .thenExecuteAfter(
                        WATCH_TICKS,
                        () -> {
                            assertMode(helper, swimmer, Mode.SWIM);
                            assertNear(
                                    helper, swimmer.getY(), underRoof, LINE_TOLERANCE, "its feet");
                            tank.end(swimmer);
                        })
                .thenSucceed();
    }

    /** The same Triceratops goes over the pads. The environment of the test sets the game rule. */
    public static void withMobGriefingOffEveryLilyPadStays(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 9, 14, 5, 19, 1);
        pond.cover(Blocks.LILY_PAD.defaultBlockState());
        Dinosaur triceratops =
                walker(helper, EntityInit.TRICERATOPS.get(), 1, 6.5, ground(helper), 12.5);
        helper.startSequence()
                .thenIdle(MORE_TICKS)
                .thenWaitUntil(() -> {
                    goAhead(triceratops, 1);
                    helper.assertValueEqual(pond.pads(), 6 * 15, "the pads");
                    assertPast(helper, triceratops, 16.5);
                })
                .thenExecute(() -> pond.end(triceratops))
                .thenSucceed();
    }

    // Boats.

    /** A small animal and a boat keep vanilla's rule: it rides, and it is not in the water. */
    public static void aVelociraptorInABoatKeepsTheModeLand(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 6, 15, 8, 16, 3);
        double line = pond.surface() - VELOCIRAPTOR_LINE;
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1, 8.5, line, 12.5);
        AbstractBoat boat = boat(helper, EntityTypes.OAK_BOAT, 13, pond.surface(), 12.5);
        helper.startSequence()
                .thenExecuteAfter(
                        MORE_TICKS,
                        () -> {
                            assertMode(helper, raptor, Mode.SWIM);
                            raptor.startRiding(boat, true, true);
                        })
                .thenIdle(2)
                .thenExecuteFor(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(raptor.getVehicle() == boat, "it left the boat");
                            assertMode(helper, raptor, Mode.LAND);
                            helper.assertFalse(hasSwimFlag(raptor), "it has the swim flag");
                        })
                .thenExecute(() -> pond.end(raptor, boat))
                .thenSucceed();
    }

    /**
     * 12 blocks of deep water from wall to wall: with a way round on land it would walk. It needs
     * 5.6 blocks to its bite reach: 167 ticks at the 0.0335 per tick of a sprint, and the time to
     * get to that pace. At its calm pace it would take 250.
     */
    public static void anAdultTyrannosaurusSwimsToAPlayerInAStillBoat(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Pond pond = Pond.pit(helper, 4, 15, 1, 22, 4);
        Dinosaur hunter =
                GrowthGameTests.spawn(
                        helper, EntityInit.TYRANNOSAURUS_REX.get(), LandPathGameTests.START, 1);
        hunter.setNoAi(false);
        face(helper, hunter, 5, pond.surface() - TYRANNOSAURUS_LINE, 12.5);
        AbstractBoat empty = boat(helper, EntityTypes.OAK_BOAT, 9.5, pond.surface(), 12.5);
        AbstractBoat full = boat(helper, EntityTypes.OAK_BOAT, 15.2, pond.surface(), 12.5);
        Player player = seatPlayer(helper, full);
        Vec3 emptyStart = empty.position();
        long[] start = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        MORE_TICKS,
                        () -> {
                            assertMode(helper, hunter, Mode.SWIM);
                            TestSwimmer.hunt(hunter, player);
                            start[0] = helper.getTick();
                        })
                .thenWaitUntil(() -> {
                    double away = hunter.distanceTo(player);
                    helper.assertTrue(
                            hunter.isWithinBiteReach(player, 0), "the player is " + away + " away");
                })
                .thenExecute(() -> {
                    long ticks = helper.getTick() - start[0];
                    helper.assertTrue(ticks <= 200, "it swam for " + ticks + " ticks");
                    helper.assertTrue(player.getVehicle() == full, "the player left the boat");
                    double drift = empty.position().subtract(emptyStart).horizontalDistance();
                    helper.assertTrue(drift > 0.5, "the empty boat moved only " + drift);
                    pond.end(hunter, player, empty, full);
                })
                .thenSucceed();
    }

    /** A second Tyrannosaurus swims beside it with no boat, and both go the same way. */
    public static void aSwimmingTyrannosaurusPassesAnEmptyBoat(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 2, 21, 2, 21, 5);
        double line = tank.surface() - TYRANNOSAURUS_LINE;
        Dinosaur swimmer = tyrannosaurus(helper, 5, line, 6.5);
        Dinosaur alone = tyrannosaurus(helper, 5, line, 16.5);
        AbstractBoat boat = boatAhead(helper, EntityTypes.OAK_BOAT, swimmer, tank.surface());
        Vec3 between = swimmer.position().subtract(alone.position());
        int[] touches = new int[1];
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            goAhead(swimmer, 1);
                            goAhead(alone, 1);
                            Vec3 now = swimmer.position().subtract(alone.position());
                            assertNear(
                                    helper,
                                    now.distanceTo(between),
                                    0,
                                    BOAT_ON_LINE_BLOCKS,
                                    "its way against that with no boat");
                            touches[0] += touch(swimmer, boat) ? 1 : 0;
                        })
                .thenExecute(() -> {
                    helper.assertTrue(touches[0] <= 30, "it touched for " + touches[0] + " ticks");
                    assertBeside(helper, swimmer, boat);
                    tank.end(swimmer, alone, boat);
                })
                .thenSucceed();
    }

    /** 2 blocks of water: it wades up to 2.2. */
    public static void aWadingTyrannosaurusPassesAnEmptyBoat(GameTestHelper helper) {
        passesWading(helper, 9.5, EntityTypes.OAK_BOAT);
    }

    /** The chest boat has items in it and nobody. */
    public static void aChestBoatAndARaftDriftAsideToo(GameTestHelper helper) {
        passesWading(helper, 4.5, EntityTypes.OAK_CHEST_BOAT, EntityTypes.BAMBOO_RAFT);
    }

    /** One animal and one boat in each lane, 10 blocks from one lane to the next. */
    @SafeVarargs
    private static void passesWading(
            GameTestHelper helper, double firstLane, EntityType<? extends AbstractBoat>... types) {
        Pond pond = Pond.pit(helper, 2, 21, 2, 21, 2);
        List<Dinosaur> waders = new ArrayList<>();
        List<AbstractBoat> boats = new ArrayList<>();
        for (int i = 0; i < types.length; i++) {
            EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
            Dinosaur wader = wader(helper, type, 4, pond.floor(), firstLane + 10 * i);
            AbstractBoat boat = boatAhead(helper, types[i], wader, pond.surface());
            if (boat instanceof ChestBoat chest) {
                chest.setItem(0, new ItemStack(Items.STONE, 64));
            }
            waders.add(wader);
            boats.add(boat);
        }
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            for (Dinosaur wader : waders) {
                                goAhead(wader, 1);
                                assertMode(helper, wader, Mode.WADE);
                            }
                        })
                .thenExecute(() -> {
                    for (int i = 0; i < types.length; i++) {
                        assertPast(helper, waders.get(i), 12);
                        assertBeside(helper, waders.get(i), boats.get(i));
                    }
                    pond.end(waders.toArray(Entity[]::new));
                    pond.end(boats.toArray(Entity[]::new));
                })
                .thenSucceed();
    }

    public static void aBoatWithAPigIsSwumThroughAndStays(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 8, 16, 5);
        Dinosaur swimmer = tyrannosaurus(helper, 5, tank.surface() - TYRANNOSAURUS_LINE, 12.5);
        AbstractBoat boat = boatAhead(helper, EntityTypes.OAK_BOAT, swimmer, tank.surface());
        isSwumThrough(helper, tank, swimmer, boat, seatPig(helper, boat));
    }

    public static void aBoatWithAPlayerIsSwumThroughAndStays(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 8, 16, 5);
        Dinosaur swimmer = tyrannosaurus(helper, 5, tank.surface() - TYRANNOSAURUS_LINE, 12.5);
        AbstractBoat boat = boatAhead(helper, EntityTypes.OAK_BOAT, swimmer, tank.surface());
        isSwumThrough(helper, tank, swimmer, boat, seatPlayer(helper, boat));
    }

    private static void isSwumThrough(
            GameTestHelper helper, Pond pond, Dinosaur swimmer, AbstractBoat boat, Entity rider) {
        Vec3[] start = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> start[0] = boat.position())
                .thenWaitUntil(() -> {
                    goAhead(swimmer, TYRANNOSAURUS_RUN);
                    double past = swimmer.getX() - boat.getX();
                    helper.assertTrue(past > BOAT_BESIDE, "it is " + past + " past the boat");
                })
                .thenExecute(() -> {
                    double drift = boat.position().subtract(start[0]).horizontalDistance();
                    helper.assertTrue(drift < 0.01, "the boat moved " + drift);
                    helper.assertTrue(rider.getVehicle() == boat, "the rider left the boat");
                    pond.end(swimmer, rider, boat);
                })
                .thenSucceed();
    }

    /** It is 0.94 wide, so it would fit into the boat, and there is no seat left. */
    public static void aSwimmingDilophosaurusIsStoppedByAFullBoat(GameTestHelper helper) {
        Pond tank = Pond.tank(helper, 3, 20, 8, 16, 5);
        double line = tank.surface() - DILOPHOSAURUS_LINE;
        Dinosaur swimmer = walker(helper, EntityInit.DILOPHOSAURUS.get(), 1, 5, line, 12.5);
        AbstractBoat boat = boatAhead(helper, EntityTypes.OAK_BOAT, swimmer, tank.surface());
        areStopped(helper, tank, List.of(swimmer), List.of(boat));
    }

    public static void aTyrannosaurusOnLandDoesNotGoThroughABoat(GameTestHelper helper) {
        Dinosaur walker = tyrannosaurus(helper, 5, ground(helper), 12.5);
        areStopped(helper, null, List.of(walker), List.of(boatOnLand(helper, walker)));
    }

    /**
     * The Velociraptor swims, and it is narrower than the boat. So does a hatchling of the
     * Tyrannosaurus, 0.12 wide: an adult of the same species goes through the boat.
     */
    public static void aBoatStillStopsAVelociraptorAndATyrannosaurusOnLand(GameTestHelper helper) {
        Pond pond = Pond.pit(helper, 3, 20, 2, 11, 3);
        double line = pond.surface() - VELOCIRAPTOR_LINE;
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1, 5, line, 4.5);
        double youngLine = pond.surface() - 0.16;
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur hatchling = walker(helper, type, 0, 5, youngLine, 9);
        Dinosaur onLand = tyrannosaurus(helper, 5, ground(helper), 16.5);
        areStopped(
                helper,
                pond,
                List.of(raptor, hatchling, onLand),
                List.of(
                        boatAhead(helper, EntityTypes.OAK_BOAT, raptor, pond.surface()),
                        boatAhead(helper, EntityTypes.OAK_BOAT, hatchling, pond.surface()),
                        boatOnLand(helper, onLand)));
    }

    /** Two pigs fill each boat, so it does not move and takes nobody aboard. */
    private static void areStopped(
            GameTestHelper helper,
            @Nullable Pond pond,
            List<Dinosaur> animals,
            List<AbstractBoat> boats) {
        List<Entity> pigs = new ArrayList<>();
        for (AbstractBoat boat : boats) {
            pigs.add(seatPig(helper, boat));
            pigs.add(seatPig(helper, boat));
        }
        double[] nearest = new double[boats.size()];
        Arrays.fill(nearest, BOAT_GAP);
        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            for (int i = 0; i < boats.size(); i++) {
                                Dinosaur animal = animals.get(i);
                                goAhead(animal, 1);
                                AABB boat = boats.get(i).getBoundingBox();
                                helper.assertFalse(
                                        touch(animal, boats.get(i)), animal + " is in the boat");
                                double gap = boat.minX - animal.getBoundingBox().maxX;
                                nearest[i] = Math.min(nearest[i], gap);
                            }
                        })
                .thenExecute(() -> {
                    for (int i = 0; i < boats.size(); i++) {
                        helper.assertTrue(
                                nearest[i] > -TOUCH && nearest[i] < 0.2,
                                animals.get(i) + " came to " + nearest[i] + " of the boat");
                    }
                    animals.forEach(Entity::discard);
                    boats.forEach(Entity::discard);
                    pigs.forEach(Entity::discard);
                    if (pond != null) {
                        pond.end();
                    }
                })
                .thenSucceed();
    }

    /**
     * The bank is 1 block above the highest water block. A boat with a pig lies between the
     * Tyrannosaurus and the bank, inside its box, so with vanilla's rule there is no way up.
     */
    public static void aBoatAtTheBankDoesNotStopTheClimbOut(GameTestHelper helper) {
        Pond pond =
                new Pond(
                        helper, new BlockPos(8, FLOOR_Y - 5, 8), new BlockPos(14, FLOOR_Y - 2, 16));
        pond.fillAbove(Blocks.AIR.defaultBlockState());
        Dinosaur swimmer = tyrannosaurus(helper, 14, pond.surface() - TYRANNOSAURUS_LINE, 12.5);
        AbstractBoat boat = boat(helper, EntityTypes.OAK_BOAT, 14.3, pond.surface(), 12.5);
        Entity pig = seatPig(helper, boat);
        BlockPos goal = new BlockPos(18, FLOOR_Y, 12);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(touch(swimmer, boat), "it does not touch the boat");
                            Path path = LandPathGameTests.findPath(helper, swimmer, goal);
                            helper.assertTrue(path.canReach(), "no way over the bank");
                        })
                .thenWaitUntil(() -> {
                    assertNear(helper, swimmer.getY(), ground(helper), 0.05, "its feet");
                    helper.assertValueEqual(
                            swimmer.ownMoveControl().moveOperation(),
                            MoveOperation.NONE,
                            "the operation");
                })
                .thenExecute(() -> pond.end(swimmer, boat, pig))
                .thenSucceed();
    }

    // Checks.

    private static void assertMode(GameTestHelper helper, Dinosaur animal, Mode expected) {
        helper.assertValueEqual(animal.waterMode(), expected, "the water mode");
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, double tolerance, String what) {
        GrowthGameTests.assertNear(helper, actual, expected, tolerance, what);
    }

    private static void assertNotAbove(GameTestHelper helper, Dinosaur animal, double line) {
        double above = animal.getY() - line;
        helper.assertTrue(above <= 1.0E-6, "its feet are " + above + " above the line");
    }

    private static void assertPast(GameTestHelper helper, Dinosaur animal, double x) {
        double now = LandPathGameTests.relative(helper, animal).x;
        helper.assertTrue(now > x, "it came only to x " + now);
    }

    private static void assertBeside(GameTestHelper helper, Dinosaur animal, AbstractBoat boat) {
        double beside = Math.abs(boat.getZ() - animal.getZ());
        helper.assertTrue(beside >= BOAT_BESIDE, "the boat is only " + beside + " beside its way");
    }

    private static boolean touch(Entity first, Entity second) {
        return first.getBoundingBox().intersects(second.getBoundingBox());
    }

    private static boolean hasSwimFlag(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.IS_SWIMMING_STATE);
    }

    private static boolean hasPad(GameTestHelper helper, int x, int y, int z) {
        return helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.LILY_PAD);
    }

    private static int padItems(Pond pond) {
        int count = 0;
        for (ItemEntity item : pond.items()) {
            count += item.getItem().is(Items.LILY_PAD) ? item.getItem().getCount() : 0;
        }
        return count;
    }

    // Animals.

    /** The height of the ground of the arena, as {@link Entity#getY} gives it. */
    private static double ground(GameTestHelper helper) {
        return helper.absolutePos(BlockPos.ZERO.atY(FLOOR_Y)).getY();
    }

    /**
     * An animal with no behaviours, which looks to higher x.
     *
     * @param x its place in the test
     * @param feetY the height of its feet, as {@link Entity#getY} gives it
     * @param z its place in the test
     */
    private static Dinosaur walker(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double fraction,
            double x,
            double feetY,
            double z) {
        Dinosaur animal = LandPathGameTests.walker(helper, type, LandPathGameTests.START, fraction);
        face(helper, animal, x, feetY, z);
        return animal;
    }

    /**
     * An adult that stands on the ground under the water. In water between the two depths a new
     * animal wades only when it stands.
     */
    private static Dinosaur wader(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double x,
            double feetY,
            double z) {
        Dinosaur animal = walker(helper, type, 1, x, feetY, z);
        animal.setOnGround(true);
        return animal;
    }

    private static Dinosaur tyrannosaurus(GameTestHelper helper, double x, double feetY, double z) {
        return walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1, x, feetY, z);
    }

    static void face(GameTestHelper helper, Dinosaur animal, double x, double feetY, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 0, z));
        animal.snapTo(at.x, feetY, at.z, AHEAD, 0F);
        animal.setYBodyRot(AHEAD);
        animal.setYHeadRot(AHEAD);
    }

    /** Sends an animal straight on for one tick. */
    static void goAhead(Dinosaur animal, double speedModifier) {
        animal.getMoveControl()
                .setWantedPosition(animal.getX() + 4, animal.getY(), animal.getZ(), speedModifier);
    }

    /** Saves an animal, and loads a new one from it at the same place, with no behaviours. */
    private static Dinosaur reload(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Dinosaur animal) {
        CompoundTag saved = GrowthGameTests.save(helper, animal);
        Vec3 at = animal.position();
        animal.discard();
        Dinosaur loaded = GrowthGameTests.load(helper, type, saved);
        loaded.snapTo(at.x, at.y, at.z, AHEAD, 0F);
        loaded.removeFreeWill();
        return loaded;
    }

    // Boats and riders.

    private static AbstractBoat boat(
            GameTestHelper helper,
            EntityType<? extends AbstractBoat> type,
            double x,
            double surface,
            double z) {
        AbstractBoat boat = helper.spawn(type, LandPathGameTests.START);
        Vec3 at = helper.absoluteVec(new Vec3(x, 0, z));
        boat.setPos(at.x, surface - BOAT_DRAUGHT, at.z);
        return boat;
    }

    /** A boat on the way of an animal, with a small gap between the two. */
    static AbstractBoat boatAhead(
            GameTestHelper helper,
            EntityType<? extends AbstractBoat> type,
            Dinosaur animal,
            double surface) {
        AbstractBoat boat = boat(helper, type, 0, surface, 0);
        double way = (animal.getBbWidth() + boat.getBbWidth()) / 2 + BOAT_GAP;
        boat.setPos(animal.getX() + way, boat.getY(), animal.getZ());
        return boat;
    }

    private static AbstractBoat boatOnLand(GameTestHelper helper, Dinosaur animal) {
        return boatAhead(helper, EntityTypes.OAK_BOAT, animal, ground(helper) + BOAT_DRAUGHT);
    }

    static Entity seatPig(GameTestHelper helper, AbstractBoat boat) {
        Entity pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, LandPathGameTests.START);
        pig.startRiding(boat, true, true);
        return pig;
    }

    private static Player seatPlayer(GameTestHelper helper, AbstractBoat boat) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(boat.getX(), boat.getY(), boat.getZ(), 0F, 0F);
        helper.getLevel().addFreshEntity(player);
        helper.runBeforeTestEnd(player::discard);
        player.startRiding(boat, true, true);
        return player;
    }

    // Blocks.

    /** A closed trapdoor in the water: a floor 3/16 of a block high. */
    private static BlockState trapdoor() {
        return Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.WATERLOGGED, true);
    }

    /** Sea pickles in the water: 3 are a floor 6/16 of a block high, 4 are one 7/16 high. */
    private static BlockState pickles(int count) {
        return Blocks.SEA_PICKLE
                .defaultBlockState()
                .setValue(SeaPickleBlock.PICKLES, count)
                .setValue(SeaPickleBlock.WATERLOGGED, true);
    }

    /** Flowing water, 1 to 7 ninths of a block high. */
    private static BlockState flowing(int amount) {
        return Fluids.WATER.getFlowing(amount, false).createLegacyBlock();
    }

    /** A box of water with stone under it and round it. It puts all blocks back at the end. */
    static final class Pond {
        /** No drops and no neighbour updates: water beside a block that goes must not flow. */
        private static final int FLAGS =
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

        private final GameTestHelper helper;
        private final BlockPos lowest;
        private final BlockPos highest;
        private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

        Pond(GameTestHelper helper, BlockPos lowest, BlockPos highest) {
            this(helper, lowest, highest, Blocks.WATER.defaultBlockState());
        }

        Pond(GameTestHelper helper, BlockPos lowest, BlockPos highest, BlockState fluid) {
            this.helper = helper;
            this.lowest = lowest;
            this.highest = highest;
            helper.runBeforeTestEnd(this::end);
            fill(
                    lowest.offset(-1, -1, -1),
                    highest.offset(1, 0, 1),
                    Blocks.STONE.defaultBlockState());
            fill(lowest, highest, fluid);
        }

        /** A pit in the floor of the arena: the surface is 1/9 of a block below the ground. */
        static Pond pit(
                GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ, int depth) {
            return new Pond(
                    helper,
                    new BlockPos(firstX, FLOOR_Y - depth, firstZ),
                    new BlockPos(lastX, FLOOR_Y - 1, lastZ));
        }

        /** A tank on the floor of the arena, which can be as deep as a test needs. */
        static Pond tank(
                GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ, int depth) {
            return new Pond(
                    helper,
                    new BlockPos(firstX, FLOOR_Y, firstZ),
                    new BlockPos(lastX, FLOOR_Y + depth - 1, lastZ));
        }

        /** The height of the surface, as {@link Entity#getY} gives it. */
        double surface() {
            return helper.absolutePos(highest).getY() + SURFACE_IN_BLOCK;
        }

        /** The height of the floor under the water. */
        double floor() {
            return helper.absolutePos(lowest).getY();
        }

        /** The row of the highest water blocks, in the test. */
        int topY() {
            return highest.getY();
        }

        void set(BlockPos pos, BlockState state) {
            before.putIfAbsent(pos.immutable(), helper.getBlockState(pos));
            helper.getLevel().setBlock(helper.absolutePos(pos), state, FLAGS);
        }

        private void fill(BlockPos first, BlockPos last, BlockState state) {
            for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
                set(pos, state);
            }
        }

        /** Fills one row of the pond, from side to side. */
        void fillRow(int x, int y, BlockState state) {
            fill(new BlockPos(x, y, lowest.getZ()), new BlockPos(x, y, highest.getZ()), state);
        }

        /** Fills the layer of blocks above the water. */
        void fillAbove(BlockState state) {
            fill(lowest.atY(topY() + 1), highest.above(), state);
        }

        void cover(BlockState state) {
            fillAbove(state);
        }

        /** Takes the water away, and leaves the stone. */
        void drain() {
            fill(lowest, highest, Blocks.AIR.defaultBlockState());
        }

        /** How many lily pads lie on the water. */
        int pads() {
            int count = 0;
            BlockPos first = lowest.atY(topY() + 1);
            for (BlockPos pos : BlockPos.betweenClosed(first, highest.above())) {
                count += helper.getBlockState(pos).is(Blocks.LILY_PAD) ? 1 : 0;
            }
            return count;
        }

        List<ItemEntity> items() {
            AABB box =
                    AABB.encapsulatingFullBlocks(
                            helper.absolutePos(lowest), helper.absolutePos(highest));
            return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box.inflate(3));
        }

        /** Takes the entities and the items away, and puts the blocks back. */
        void end(Entity... entities) {
            for (Entity entity : entities) {
                entity.discard();
            }
            items().forEach(Entity::discard);
            before.forEach((pos, state) ->
                    helper.getLevel().setBlock(helper.absolutePos(pos), state, FLAGS));
            before.clear();
        }
    }

    /** A Velociraptor that counts the changes of its swim flag. */
    private static final class FlagRaptor extends CarnivoreDinosaur {
        private int flagWrites;

        FlagRaptor(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 1);
        }

        @Override
        public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
            super.onSyncedDataUpdated(accessor);
            if (IS_SWIMMING_STATE.equals(accessor)) {
                this.flagWrites++;
            }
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

    /** The blocks of a level, with a count of the reads. */
    private static final class CountingLevel implements BlockGetter {
        private final BlockGetter level;
        private int reads;

        CountingLevel(BlockGetter level) {
            this.level = level;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.reads++;
            return this.level.getBlockState(pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return this.level.getBlockEntity(pos);
        }

        @Override
        public int getHeight() {
            return this.level.getHeight();
        }

        @Override
        public int getMinY() {
            return this.level.getMinY();
        }
    }
}
