package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine.TrunkBox;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the way out backward (F2.2). Run a test with {@code /test run projectnublar:<name>},
 * where the name is the method name in lower case.
 *
 * <p>The field has a strip for each animal. A lane goes along x in it, with its closed end to the
 * west, and the animal in it looks to that end. It has no behaviours: the test sends it out.
 */
public final class BackOutGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;

    /** Higher than the trunk of a Brachiosaurus, in blocks. */
    private static final int WALL_BLOCKS = 6;

    /** The column of the closed end of a lane. */
    private static final int END_X = 24;

    private static final int LANE_BLOCKS = 10;

    /** From the end of such a lane the planner sees no way out: the way out backward has it. */
    private static final int LONG_LANE_BLOCKS = 26;

    /** So far behind the mouth of a lane lies the goal, in blocks. */
    private static final int GOAL_BLOCKS = 14;

    /** An animal that is so near its goal is there, in blocks. */
    private static final double THERE_BLOCKS = 2.5;

    /** The front of an animal is so far from the end of its lane, in blocks. */
    private static final double GAP_BLOCKS = 0.3;

    /** A body that turned so far has turned round, in degrees. */
    private static final float HALF_TURN = 180;

    /** A body that turned so far looks beside its first heading, in degrees. */
    private static final double TURNED_DEGREES = 90;

    /** What comes behind a body is so far from its back, in blocks. */
    private static final int BEHIND_BLOCKS = 3;

    /** An animal that went so far is on its way back, in blocks. */
    private static final double ON_ITS_WAY_BLOCKS = 2;

    /** So long an animal is watched after something closed its way, in ticks. */
    private static final int WATCH_TICKS = 300;

    /** The calf behind its parent goes away after so many ticks in which that says it waits. */
    private static final int WAIT_TICKS = 40;

    /** One that is let out of a cage stood so far from its place before, in blocks. */
    private static final int CAGE_BLOCKS = 12;

    private static final double TOUCH = 1.0E-3;

    /** Before the posts and the rails of a fence at most so much of its cell is free, in blocks. */
    private static final double BEFORE_FENCE = 0.75;

    private BackOutGameTests() {
        throw new AssertionError("No BackOutGameTests instances");
    }

    /** The adults, with the least width of a lane that has a block more than the body. */
    private enum Adult {
        TYRANNOSAURUS(3, 4),
        GALLIMIMUS(2, 2),
        BRACHIOSAURUS(4, 5),
        VELOCIRAPTOR(2, 2),
        TRICERATOPS(3, 3),
        DILOPHOSAURUS(2, 2),
        PARASAUROLOPHUS(3, 4);

        /** The rows of its narrow lane, and of the narrowest lane round whose corner it gets. */
        private final int rows;

        private final int cornerRows;

        Adult(int rows, int cornerRows) {
            this.rows = rows;
            this.cornerRows = cornerRows;
        }

        /** Returns its body in the measured walks, or that of a young with this ending. */
        private WalkMeasureGameTests.Body body(String ending) {
            String name = EntityType.getKey(this.type()).getPath() + ending;
            return WalkMeasureGameTests.Bodies.ALL.stream()
                    .filter(body -> body.name().equals(name))
                    .findAny()
                    .orElseThrow();
        }

        private EntityType<? extends Dinosaur> type() {
            return switch (this) {
                case TYRANNOSAURUS -> EntityInit.TYRANNOSAURUS_REX.get();
                case GALLIMIMUS -> EntityInit.GALLIMIMUS.get();
                case BRACHIOSAURUS -> EntityInit.BRACHIOSAURUS.get();
                case VELOCIRAPTOR -> EntityInit.VELOCIRAPTOR.get();
                case TRICERATOPS -> EntityInit.TRICERATOPS.get();
                case DILOPHOSAURUS -> EntityInit.DILOPHOSAURUS.get();
                case PARASAUROLOPHUS -> EntityInit.PARASAUROLOPHUS.get();
            };
        }
    }

    // Out of a dead end.

    /** It goes back once and out forward once, and comes to its goal. */
    public static void itBacksOutOfADeadEndOnce(GameTestHelper helper) {
        Field field = deadEnds(helper);
        field.comeOut(deadEndScenes(field), Lane::assertWentOutOnce);
    }

    /** Its curve out begins with a part of its trunk still between the walls. */
    public static void theYawTurnsWhileATrunkBoxIsStillInside(GameTestHelper helper) {
        Field field = deadEnds(helper);
        field.comeOut(
                deadEndScenes(field),
                lane ->
                        helper.assertTrue(
                                lane.trunkFrontAtTurn < lane.mouthX,
                                lane + " turned with its front at " + lane.trunkFrontAtTurn));
    }

    /** From its last step backward to its first one forward it never stands. */
    public static void noTickStandsBetweenBackwardAndForward(GameTestHelper helper) {
        Field field = deadEnds(helper);
        field.comeOut(
                deadEndScenes(field),
                lane -> helper.assertFalse(lane.stoodInChange, lane + " stood between the two"));
    }

    /** It goes over from backward to forward, and never from forward to backward. */
    public static void oneSignChangeBackwardAndOneForwardAtMostPerTurn(GameTestHelper helper) {
        Field field = deadEnds(helper);
        field.comeOut(
                deadEndScenes(field),
                lane -> helper.assertValueEqual(lane.changes, 1, lane + ": its changes"));
    }

    private static Field deadEnds(GameTestHelper helper) {
        return new Field(helper, Adult.values().length);
    }

    /**
     * Returns the lanes of all adults: each one block wider than the body, and then each in the
     * width of the narrowest lane round whose corner the body gets.
     */
    private static List<Runnable> deadEndScenes(Field field) {
        return List.of(
                () -> addAll(adult -> field.add(adult, adult.rows, LANE_BLOCKS)),
                () -> addAll(adult -> field.add(adult, adult.cornerRows, LANE_BLOCKS)));
    }

    /** Builds one lane for each adult. */
    private static void addAll(Consumer<Adult> build) {
        List.of(Adult.values()).forEach(build);
    }

    /** The lane is 40 blocks long: there is no limit of blocks or ticks. */
    public static void aDeadEndFortyBlocksLong(GameTestHelper helper) {
        Field field = deadEnds(helper);
        for (Adult adult : Adult.values()) {
            field.add(adult, adult.rows, 40);
        }
        field.comeOut(Lane::assertWentOutOnce);
    }

    /** Its smallest circle is 8 blocks wide: it has room for its turn only before the lane. */
    public static void itBacksOutOfOne3AndOne5Wide(GameTestHelper helper) {
        Field field = new Field(helper, 4);
        field.add(Adult.TRICERATOPS, 3, LANE_BLOCKS);
        field.add(Adult.TRICERATOPS, 5, LANE_BLOCKS);
        field.comeOut(Lane::assertWentOutOnce);
    }

    /** It stands beside one wall, and its half circle ends beside the other one. */
    public static void anAdultTriceratopsTurnsRoundInADeadEndWhereItsCircleAndTrunkFit(
            GameTestHelper helper) {
        Field field = new Field(helper, 3);
        Lane lane = field.add(Adult.TRICERATOPS, 13, 20);
        lane.place(END_X + 11, lane.firstRow + 2.5);
        field.comeOut(Lane::assertTurnedInside);
    }

    /** The end of its lane lies a block higher, and before the mouth it wades through a ford. */
    public static void aDeadEndWithAStepAndAFord(GameTestHelper helper) {
        Field field = deadEnds(helper);
        for (Adult adult : Adult.values()) {
            Lane lane = field.add(adult, adult.rows, LONG_LANE_BLOCKS);
            field.lay(END_X + 1, lane.behind() - 1, lane, FLOOR_Y, Blocks.STONE);
            field.lay(lane.mouthX - 8, lane.mouthX - 5, lane, FLOOR_Y - 2, Blocks.STONE);
            field.lay(lane.mouthX - 8, lane.mouthX - 5, lane, FLOOR_Y - 1, Blocks.WATER);
            lane.place(lane.startX, FLOOR_Y + 1, lane.middleZ());
        }
        field.comeOut(Lane::assertWentOutOnce);
    }

    /**
     * The lane has a corner that is too narrow for the circle of the animal. Another way leads
     * round the wall, and it is longer. After its way out the animal takes that one.
     */
    public static void afterItsWayOutItGoesTheLongWayRound(GameTestHelper helper) {
        Field field = new Field(helper, 1);
        int row = 60;
        int mouthX = 46;
        // In along the rows 60 to 62, and out at row 39 along the columns 58 to 60.
        field.fill(20, 57, row - 1, row - 1);
        field.fill(mouthX, 61, row + 3, row + 3);
        field.fill(61, 61, 40, row + 3);
        field.fill(57, 57, 40, row - 1);
        Vec3 start = new Vec3(51.5, FLOOR_Y, row + 1.5);
        BlockPos goal = new BlockPos(59, FLOOR_Y, 30);
        field.addAt(Adult.TYRANNOSAURUS, start, Direction.EAST, goal);
        field.comeOut(lane -> {
            helper.assertValueEqual(lane.watch.starts, 1, lane + ": its ways backward");
            helper.assertTrue(lane.leastX < mouthX, lane + " never left the lane");
        });
    }

    // Something is in its way back.

    /** What no animal goes into backward. */
    private enum Barrier {
        STONE,
        OAK_FENCE,
        FENCE_POST,
        FIRE,
        MAGMA,
        DEEP_WATER,
        EDGE;

        /** Over a narrower hole a body only steps, in blocks. */
        private static final int HOLE_BLOCKS = 3;

        /** Sets it on a column and the rows, the last one too. A hole goes on behind that. */
        private void set(Field field, int x, int firstZ, int lastZ) {
            if (this == DEEP_WATER || this == EDGE) {
                field.dig(x, x + HOLE_BLOCKS - 1, firstZ, lastZ, this == EDGE);
                return;
            }
            for (int z = firstZ; z <= lastZ; z++) {
                BlockPos cell = new BlockPos(x, FLOOR_Y, z);
                switch (this) {
                    case STONE -> {
                        // One alone is a step, and two are one for a Brachiosaurus.
                        field.set(cell, Blocks.STONE);
                        field.set(cell.above(), Blocks.STONE);
                        field.set(cell.above(2), Blocks.STONE);
                    }
                    case OAK_FENCE -> field.set(cell, Blocks.OAK_FENCE);
                    case FENCE_POST ->
                            field.set(cell, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
                    case FIRE -> {
                        field.set(cell.below(), Blocks.NETHERRACK);
                        field.set(cell, Blocks.FIRE);
                    }
                    case MAGMA -> field.set(cell.below(), Blocks.MAGMA_BLOCK);
                    case DEEP_WATER, EDGE -> {}
                }
            }
        }

        /**
         * Whether an animal is in it: over a hole the middle of a body counts, else its box. A
         * fence is thinner than its cell.
         */
        private boolean holds(AABB cells, Vec3 at, AABB box) {
            return switch (this) {
                case STONE, FIRE, MAGMA -> cells.intersects(box.deflate(TOUCH));
                case OAK_FENCE, FENCE_POST ->
                        cells.setMinX(cells.minX + BEFORE_FENCE).intersects(box);
                case DEEP_WATER, EDGE ->
                        cells.expandTowards(HOLE_BLOCKS - 1, 0, 0).contains(at.x, cells.minY, at.z);
            };
        }
    }

    /**
     * It stands beside one wall of its lane, and the thing is behind it in its row. The way out
     * goes past that, where no body gets backward. It finds another way, or says that there is
     * none.
     */
    public static void aBlockedWayBackEndsInAnotherWayOrNoWay(GameTestHelper helper) {
        Field field = new Field(helper, Barrier.values().length);
        List<Runnable> scenes = new ArrayList<>();
        for (Adult adult : Adult.values()) {
            scenes.add(() -> {
                for (Barrier barrier : Barrier.values()) {
                    // Its own rows, as many beside them, and one more.
                    int own = Mth.ceil(adult.type().getWidth());
                    Lane lane = field.add(adult, 2 * own + 1, LANE_BLOCKS);
                    lane.place(lane.startX, lane.firstRow + own / 2.0);
                    lane.close(barrier, lane.behind(), lane.firstRow + own - 1);
                }
            });
        }
        field.watchBarriers();
        field.run(
                scenes,
                lane ->
                        helper.assertTrue(
                                lane.isThere() || lane.saysNoWay(),
                                lane + " is at " + lane.at() + " and says " + lane.answer()),
                lane -> {});
    }

    /** The thing closes the whole lane while the animal is on its way back. */
    public static void whatClosesTheLaneBehindItStopsIt(GameTestHelper helper) {
        Field field = new Field(helper, Barrier.values().length);
        for (Barrier barrier : Barrier.values()) {
            Lane lane = field.add(Adult.TRICERATOPS, 5, LONG_LANE_BLOCKS);
            lane.onItsWay = () -> lane.close(barrier, lane.behind(), lane.firstRow + lane.rows - 1);
        }
        field.watchBarriers();
        field.run(
                lane ->
                        helper.assertTrue(
                                lane.ticksOnItsWay > WATCH_TICKS,
                                lane + " is only at " + lane.at()),
                lane -> {});
    }

    // The way in.

    /**
     * The food lies at the end of a lane, below the ground on which the animal stands. Down a step
     * it goes, for it backs out up that again. From a bank that is higher than its step it goes
     * down only where it can turn round.
     */
    public static void itDoesNotEnterADeadEndThatItCannotLeave(GameTestHelper helper) {
        Field field = new Field(helper, 4);
        List<Runnable> scenes = new ArrayList<>();
        for (Adult adult : Adult.values()) {
            scenes.add(() -> {
                WalkMeasureGameTests.Body body = adult.body("");
                // From its middle a whole circle fits to either side.
                int wide = Mth.ceil(4 * body.radius() + body.width()) + 1;
                addBelowABank(field, adult, adult.rows, true);
                addBelowABank(field, adult, adult.rows, false).isTooDeep = true;
                // A Brachiosaurus steps 2 blocks, and goes down no farther.
                if (adult != Adult.BRACHIOSAURUS) {
                    addBelowABank(field, adult, wide, false);
                }
            });
        }
        // It may go down beside the lane: that is open ground.
        helper.onEachTick(() ->
                field.lanes.forEach(lane ->
                        helper.assertFalse(lane.isTooDeep && lane.isInside(), lane + " went in")));
        field.run(
                scenes,
                lane ->
                        helper.assertTrue(
                                lane.isTooDeep ? lane.saysNoWay() : lane.isThere(),
                                lane + " is at " + lane.at() + " and says " + lane.answer()),
                lane -> {});
    }

    /** Builds a lane with its food at the end, and a bank before its mouth with the animal. */
    private static Lane addBelowABank(Field field, Adult adult, int rows, boolean isAStep) {
        Lane lane = field.add(adult, rows, LANE_BLOCKS);
        int up = Mth.floor(lane.animal.maxUpStep()) + (isAStep ? 0 : 1);
        int beside = Math.max(10, rows / 2 + 1);
        BlockPos bank = new BlockPos(lane.mouthX, FLOOR_Y, lane.firstRow + rows / 2);
        field.lay(bank.north(beside), bank.offset(20, up - 1, beside), Blocks.STONE);
        lane.place(lane.mouthX + 8, FLOOR_Y + up, lane.middleZ());
        lane.goal = new BlockPos(END_X + 3, FLOOR_Y, bank.getZ());
        return lane;
    }

    // More of what is behind it.

    /**
     * An attacker stands behind it: it goes no nearer to that, and stops at once when the attacker
     * hurts it on its way. Its own target is no such threat, also when that hits back.
     */
    public static void itGoesBackToNoAttackerButToItsTarget(GameTestHelper helper) {
        Field field = new Field(helper, 6);
        Lane attacked = field.add(Adult.GALLIMIMUS, 2, LANE_BLOCKS);
        Lane attackedLater = field.add(Adult.GALLIMIMUS, 2, LANE_BLOCKS);
        Lane alsoLater = field.add(Adult.TRICERATOPS, 3, LONG_LANE_BLOCKS);
        Lane hunter = field.add(Adult.TYRANNOSAURUS, 3, LANE_BLOCKS);
        attacked.attacker = attacked.mobBehind();
        for (Lane lane : List.of(attackedLater, alsoLater)) {
            Mob mob = lane.mobBehind();
            lane.onItsWay = () -> lane.attacker = mob;
        }
        hunter.attacker = hunter.mobBehind();
        BrainUtil.setTargetOfEntity(hunter.animal, hunter.attacker);
        double[] farthest = {Double.NaN, Double.NaN};
        helper.onEachTick(() -> {
            for (int i = 0; i < farthest.length; i++) {
                Lane lane = i == 0 ? attackedLater : alsoLater;
                if (lane.ticksOnItsWay == 2) {
                    farthest[i] = lane.at().x;
                }
                helper.assertTrue(
                        !(lane.at().x > farthest[i] + TOUCH), lane + " goes on to its attacker");
            }
        });
        field.run(
                lane ->
                        helper.assertTrue(
                                lane == attacked
                                        ? lane.ticks > WATCH_TICKS
                                        : lane == hunter
                                                ? lane.isThere()
                                                : lane.ticksOnItsWay > WATCH_TICKS / 2,
                                lane + " is only at " + lane.at()),
                lane -> {
                    if (lane == attacked) {
                        helper.assertValueEqual(lane.watch.starts, 0, lane + ": its ways backward");
                    }
                });
    }

    /**
     * A calf stands behind its parent in the lane, on the ground or at the foot of a step. The
     * parent waits for it and never covers it. When the calf is gone it goes on, on the same way.
     */
    public static void anAnimalBehindItMakesItWaitAndSaySo(GameTestHelper helper) {
        Field field = deadEnds(helper);
        field.comeOut(
                List.of(
                        () -> addAll(adult -> addWithCalf(field, adult, false)),
                        () -> addAll(adult -> addWithCalf(field, adult, true))),
                lane -> helper.assertValueEqual(lane.changes, 1, lane + ": its changes"));
    }

    private static void addWithCalf(Field field, Adult adult, boolean isBelow) {
        GameTestHelper helper = field.helper;
        Lane lane = field.add(adult, adult.rows, LONG_LANE_BLOCKS);
        if (isBelow) {
            field.lay(END_X + 1, lane.behind() - 1, lane, FLOOR_Y, Blocks.STONE);
            lane.place(lane.startX, FLOOR_Y + 1, lane.middleZ());
        }
        Dinosaur calf = LandPathGameTests.walker(helper, adult.type(), lane.goal, 0);
        calf.setNoAi(true);
        lane.set(calf, lane.behind() + 0.5);
        int[] waited = new int[1];
        helper.onEachTick(() -> {
            helper.assertFalse(
                    calf.isAlive()
                            && lane.animal.getBoundingBox().intersects(calf.getBoundingBox()),
                    lane + " stands on its calf");
            waited[0] += lane.answer() == Answer.WAITING ? 1 : 0;
            if (waited[0] == WAIT_TICKS) {
                calf.discard();
            }
        });
    }

    /**
     * A calf stands behind an adult that faces a wall in the open. The adult goes straight back
     * with no way out of a narrow place, and that waits for the calf too.
     */
    public static void anAnimalBehindItAtAWallMakesItWaitAndSaySo(GameTestHelper helper) {
        Field field = new Field(helper, 4);
        for (Adult adult : List.of(Adult.TRICERATOPS, Adult.TYRANNOSAURUS)) {
            Lane lane = field.addAtWall(adult);
            Dinosaur calf = calfBehind(lane);
            int[] waited = new int[1];
            helper.onEachTick(() -> {
                waited[0] += lane.answer() == Answer.WAITING ? 1 : 0;
                if (waited[0] == WAIT_TICKS) {
                    calf.discard();
                }
            });
        }
        field.comeOut(lane -> helper.assertValueEqual(lane.changes, 1, lane + ": its changes"));
    }

    /** Sets a calf that does not move behind an adult in the open. */
    private static Dinosaur calfBehind(Lane lane) {
        GameTestHelper helper = lane.field.helper;
        Dinosaur calf = LandPathGameTests.walker(helper, lane.adult.type(), lane.goal, 0);
        calf.setNoAi(true);
        Vec3 at = helper.absoluteVec(new Vec3(lane.behind() + 0.5, FLOOR_Y, lane.at().z));
        calf.snapTo(at.x, at.y, at.z, Direction.WEST.toYRot(), 0);
        return calf;
    }

    /**
     * The calf stays there, and meanwhile the adult gets another order. After a while it gives its
     * way back up. That is no fault of the new order: it keeps all its tries.
     */
    public static void aWayBackAtAWallThatIsHeldUsesNoTryOfTheNextOrder(GameTestHelper helper) {
        Field field = new Field(helper, 4);
        Lane lane = field.addAtWall(Adult.TRICERATOPS);
        calfBehind(lane);
        FenceAwareNavigation navigation = (FenceAwareNavigation) lane.animal.getNavigation();
        int[] waited = new int[1];
        int[] oldOrder = {-1};
        int[] ticksAfter = new int[1];
        helper.onEachTick(() -> {
            OrderProgress order = lane.animal.orderProgress();
            waited[0] += order.answer() == Answer.WAITING ? 1 : 0;
            if (oldOrder[0] < 0 && waited[0] == WAIT_TICKS) {
                helper.assertTrue(navigation.isBackingOut(), "it is on no way back");
                oldOrder[0] = order.order();
                lane.goal = lane.goal.offset(-4, 0, 6);
                lane.walkOn();
            } else if (oldOrder[0] >= 0 && !navigation.isBackingOut()) {
                ticksAfter[0]++;
                helper.assertTrue(order.order() != oldOrder[0], "it has no new order");
                helper.assertValueEqual(order.triesLeft(), OrderProgress.TRIES, "its tries");
            }
        });
        field.run(
                one ->
                        helper.assertTrue(
                                ticksAfter[0] >= STAND_TICKS, one + " is still on its way back"),
                one -> {});
    }

    /** A boat is no body that goes away. A wall holds it, so nothing pushes it out of the lane. */
    public static void aBoatBehindItEndsItsWayBack(GameTestHelper helper) {
        Field field = new Field(helper, 4);
        for (int blocks : new int[] {LANE_BLOCKS, LONG_LANE_BLOCKS}) {
            Lane lane = field.add(Adult.TRICERATOPS, 3, blocks);
            Entity boat = helper.spawn(EntityTypes.OAK_BOAT, lane.goal);
            lane.set(boat, lane.behind() + boat.getBbWidth() / 2);
            int wallX = Mth.ceil(lane.behind() + boat.getBbWidth());
            field.lay(wallX, wallX, lane, FLOOR_Y, Blocks.STONE);
            helper.onEachTick(() ->
                    helper.assertFalse(
                            lane.animal
                                    .getBoundingBox()
                                    .deflate(TOUCH)
                                    .intersects(boat.getBoundingBox()),
                            lane + " is in the boat"));
        }
        field.run(
                lane ->
                        helper.assertTrue(
                                lane.saysNoWay(),
                                lane + " says " + lane.answer() + " at " + lane.at()),
                lane -> {});
    }

    /** At a feeder animals stand side by side, and their boxes touch. That holds none of them. */
    public static void neighboursAtItsSidesDoNotHoldIt(GameTestHelper helper) {
        Field field = new Field(helper, 3);
        for (Adult adult : List.of(Adult.TRICERATOPS, Adult.GALLIMIMUS)) {
            int middleRow = field.nextMiddleRow();
            field.fill(END_X, END_X, middleRow - 6, middleRow + 6);
            Vec3 at = new Vec3(END_X + 3, FLOOR_Y, middleRow + 0.5);
            Lane lane =
                    field.addAt(
                            adult,
                            at,
                            Direction.WEST,
                            new BlockPos(END_X + 25, FLOOR_Y, middleRow));
            lane.place(lane.startX, middleRow + 0.5);
            for (int side : new int[] {-1, 1}) {
                Dinosaur neighbour = LandPathGameTests.walker(helper, adult.type(), lane.goal, 1);
                neighbour.setNoAi(true);
                double beside = side * (neighbour.getBbWidth() - 0.05);
                neighbour.setPos(lane.animal.position().add(0, 0, beside));
                WalkScenes.face(neighbour, Direction.WEST.toYRot());
            }
        }
        field.comeOut(Lane::assertWentOutOnce);
    }

    /**
     * Another order comes on its way back. It goes on to the end of that, and then to the place.
     */
    public static void aNewOrderOnItsWayBackStartsNoSecondOne(GameTestHelper helper) {
        Field field = new Field(helper, 3);
        for (Adult adult : List.of(Adult.TRICERATOPS, Adult.TYRANNOSAURUS, Adult.GALLIMIMUS)) {
            Lane lane = field.add(adult, adult.rows, LONG_LANE_BLOCKS);
            lane.onItsWay =
                    () -> {
                        lane.goal = lane.goal.offset(-4, 0, 12);
                        lane.walkOn();
                    };
        }
        field.comeOut(Lane::assertWentOutOnce);
    }

    /**
     * On its way back it comes 2 blocks nearer to its goal than before. That gives an order all its
     * tries again and its next way back, but not one for this turn.
     */
    public static void anAwardInsideTheWayBackStartsNoSecondOne(GameTestHelper helper) {
        Field field = deadEnds(helper);
        addAll(adult -> {
            Lane lane = field.add(adult, adult.rows, LONG_LANE_BLOCKS);
            lane.onItsWay =
                    () -> {
                        OrderProgress order = lane.animal.orderProgress();
                        long now = helper.getLevel().getGameTime();
                        order.useTry(now);
                        // The way of its path is shorter than the first of these.
                        order.noteWayLeft(LONG_LANE_BLOCKS + 2 * GOAL_BLOCKS, 2, now);
                        order.noteWayLeft(LONG_LANE_BLOCKS, 2, now);
                        helper.assertValueEqual(order.triesLeft(), 3, lane + ": its tries");
                    };
        });
        field.comeOut(Lane::assertWentOutOnce);
    }

    /** One that dies on its way back does not go on with it. */
    public static void whoDiesOnItsWayBackGoesBackNoMore(GameTestHelper helper) {
        Field field = new Field(helper, 1);
        Lane lane = field.add(Adult.TRICERATOPS, 3, LONG_LANE_BLOCKS);
        lane.onItsWay =
                () -> {
                    helper.assertTrue(lane.watch.isOn, "it does not go backward");
                    lane.animal.kill(helper.getLevel());
                };
        field.run(
                it -> helper.assertTrue(it.ticksOnItsWay > 2, "it is only at " + it.at()),
                it -> helper.assertFalse(it.watch.isOn, "it still goes backward"));
    }

    // Where it comes from.

    /**
     * It walked in round the corner of its lane, and it backs out round that by the same way. The
     * lanes are the narrowest one round whose corner the body gets, and one a block wider. It comes
     * in as in the measured walks. Such a lane needs 18 rows, so there is room for six at once.
     */
    public static void aDeadEndWithABend(GameTestHelper helper) {
        Field field = new Field(helper, 6);
        List<Adult> six = List.of(Adult.values()).subList(0, 6);
        field.comeOut(
                List.of(
                        () -> six.forEach(adult -> addWithABend(field, adult, 0)),
                        () -> six.forEach(adult -> addWithABend(field, adult, 1)),
                        () -> {
                            addWithABend(field, Adult.PARASAUROLOPHUS, 0);
                            addWithABend(field, Adult.PARASAUROLOPHUS, 1);
                        }),
                Lane::assertWentOutOnce);
    }

    /**
     * Builds a lane that comes from the east and turns off to the north.
     *
     * @param wider how many blocks it is wider than the narrowest one
     */
    private static void addWithABend(Field field, Adult adult, int wider) {
        String name = adult.body("").name();
        WalkMeasureGameTests.Corner corner =
                WalkMeasureGameTests.Corners.ALL.stream()
                        .filter(one -> one.verdict() == WalkMeasureGameTests.Verdict.PASSES)
                        .filter(one -> one.body().equals(name))
                        .skip(wider)
                        .findFirst()
                        .orElseThrow();
        int rows = corner.width();
        int end = field.nextMiddleRow() - 9;
        int outer = end + 17;
        int inner = outer - rows - 1;
        int cornerX = END_X + rows + 1;
        int mouthX = cornerX + 2 * LANE_BLOCKS;
        field.fill(END_X, END_X, end, outer);
        field.fill(END_X, cornerX, end, end);
        field.fill(cornerX, cornerX, end, inner);
        field.fill(cornerX, mouthX, inner, inner);
        field.fill(END_X, mouthX, outer, outer);
        double startX = END_X + 1 + corner.bendBefore() + 8;
        Vec3 start = new Vec3(startX, FLOOR_Y, outer - corner.startAcross());
        BlockPos inside = new BlockPos(END_X + (rows + 1) / 2, FLOOR_Y, end + 3);
        Lane lane = field.addAt(adult, start, Direction.WEST, inside);
        lane.nextGoal = new BlockPos(mouthX + GOAL_BLOCKS, FLOOR_Y, inner + (rows + 1) / 2);
    }

    /** How an animal came to where it stands. */
    private enum Origin {
        SPAWNED,
        LOADED,
        WOKEN,
        /** It stood elsewhere, and is put down here, as one that is let out of a cage. */
        LET_OUT
    }

    /** Returns one scene for each way by which an animal can come to its place. */
    private static List<Runnable> scenesOfOrigins(BiConsumer<Adult, Origin> build) {
        List<Runnable> scenes = new ArrayList<>();
        for (Origin origin : Origin.values()) {
            scenes.add(() -> addAll(adult -> build.accept(adult, origin)));
        }
        return scenes;
    }

    /** Its front is at a wall, and behind it all is free. */
    public static void facingAWallWithRoomBehindItBacksOut(GameTestHelper helper) {
        Field field = deadEnds(helper);
        field.comeOut(
                scenesOfOrigins((adult, origin) -> field.addAtWall(adult).comesFrom(origin)),
                Lane::assertWentOutOnce);
    }

    /**
     * It has a wall on each side. The first stuck step takes it to the free end of its pen, forward
     * or backward. It turns nowhere, says that there is no way, and stands.
     */
    public static void inAPenOfOneBodyLengthItStandsAndSaysNoWay(GameTestHelper helper) {
        Field field = deadEnds(helper);
        field.run(
                scenesOfOrigins((adult, origin) -> {
                    Lane lane = field.add(adult, adult.rows, LONG_LANE_BLOCKS);
                    BodySpine spine = lane.animal.bodySpine();
                    int length = Mth.ceil(spine.noseReach() + spine.tailReach());
                    int wallX = END_X + 1 + length;
                    int lastRow = lane.firstRow + lane.rows;
                    field.fill(wallX, wallX, lane.firstRow - 1, lastRow);
                    lane.place(END_X + 1 + length / 2.0, lane.middleZ());
                    lane.comesFrom(origin);
                }),
                lane -> helper.assertTrue(lane.saysNoWay(), lane + " says " + lane.answer()),
                lane -> {
                    helper.assertValueEqual(lane.turnedDegrees, 0F, lane + ": its turn");
                    helper.assertTrue(
                            lane.watch.starts <= 1, lane + " went back " + lane.watch.starts);
                });
    }

    // Where it need not go back.

    /** The lane is open at both ends, and its goal lies ahead. */
    public static void throughALaneTooNarrowToTurnInItWalksOn(GameTestHelper helper) {
        Field field = deadEnds(helper);
        for (Adult adult : Adult.values()) {
            Lane lane = field.addOpen(adult, adult.rows, LONG_LANE_BLOCKS);
            lane.goal = new BlockPos(END_X - GOAL_BLOCKS, FLOOR_Y, lane.goal.getZ());
            lane.place(lane.mouthX - 6, lane.middleZ());
        }
        field.comeOut(lane -> helper.assertValueEqual(lane.watch.starts, 0, lane + ": its ways"));
    }

    /** The dead end has room for its half circle, but a post stands where that goes. */
    public static void aPostInsideTheTurnMakesItBackOut(GameTestHelper helper) {
        Field field = new Field(helper, 3);
        Lane lane = field.add(Adult.TRICERATOPS, 13, 20);
        lane.place(END_X + 11, lane.firstRow + 2.8);
        BlockPos post = new BlockPos(END_X + 8, FLOOR_Y, lane.firstRow + 3);
        Barrier.FENCE_POST.set(field, post.getX(), post.getZ(), post.getZ());
        field.comeOut(Lane::assertWentOutOnce);
    }

    /** Until it has turned round it never goes backward, and never turns to the other side. */
    public static void aBrachiosaurusInOpenGroundTurnsRoundOnOneCurve(GameTestHelper helper) {
        Field field = new Field(helper, 1);
        BlockPos goal = new BlockPos(85, FLOOR_Y, 63);
        field.addAt(Adult.BRACHIOSAURUS, new Vec3(50.5, FLOOR_Y, 50.5), Direction.WEST, goal);
        // The check of a walk needs a wall. This one is far away.
        field.fill(20, 20, 20, 20);
        field.comeOut(lane -> {
            helper.assertValueEqual(lane.watch.starts, 0, "its ways backward");
            helper.assertValueEqual(lane.sideChanges, 0, "its turns to the other side");
        });
    }

    /** It has half the size of the adult and half its circle, and the dead end is half as wide. */
    public static void aHalfSizeOneTurnsRoundWhereHalfFits(GameTestHelper helper) {
        Field field = new Field(helper, 3);
        Lane lane = field.add(Adult.TRICERATOPS, 7, LANE_BLOCKS);
        WalkMeasureGameTests.Body half = Adult.TRICERATOPS.body("_young");
        lane.replace(WalkMeasureGameTests.spawn(helper, half, Vec3.atBottomCenterOf(lane.goal)));
        lane.place(END_X + 6, lane.firstRow + 1.5);
        field.comeOut(Lane::assertTurnedInside);
    }

    /** The scene of one lane, and what its animal did. */
    private static final class Lane {
        private final Field field;
        private final Adult adult;
        private final int firstRow;
        private final int rows;
        private final int mouthX;
        private Dinosaur animal;
        private BackWatch watch;
        private final double startX;
        private BlockPos goal;

        /** Where it goes after its goal; null when that is the last one. */
        private BlockPos nextGoal;

        /** What is in its way back, and where; null for nothing. */
        private Barrier barrier;

        private AABB barrierCells;

        /** How it came here; null when that does not matter. */
        private Origin origin;

        /** What happens when it is on its way back. */
        private Runnable onItsWay = () -> {};

        /** So long ago that was, and it was sent out. */
        private int ticksOnItsWay;

        private int ticks;

        /** What hurts it in each tick; null for nothing. */
        private Mob attacker;

        /** How often it went over from forward to backward, or from backward to forward. */
        private int changes;

        private double lastMove;

        /** Whether it stood between its way backward and its way forward. */
        private boolean stoodInChange;

        /** Whether it stands after a way backward. */
        private boolean standsAfterIt;

        /** Whether its order ended with no way. */
        private boolean saidNoWay;

        /** Whether it cannot turn round in its lane, nor get back up out of that. */
        private boolean isTooDeep;

        /** The column of the front of its trunk when it began to turn; NaN before that. */
        private double trunkFrontAtTurn = Double.NaN;

        /** How often it turned to the other side before it had turned round. */
        private int sideChanges;

        /** How far it turned since its start, in degrees; one side is negative. */
        private float turnedDegrees;

        private boolean hasTurnedRound;

        private float lastYaw;
        private float lastTurn;

        /** The column at which it looked beside its first heading; NaN before that. */
        private double turnedAtX = Double.NaN;

        private double leastX;

        /** The scene of an animal in the open, or in walls that the test sets. */
        Lane(Field field, Adult adult, BlockPos goal, int firstRow, int rows, int mouthX) {
            this.field = field;
            this.adult = adult;
            this.goal = goal;
            this.firstRow = firstRow;
            this.rows = rows;
            this.mouthX = mouthX;
            this.take(LandPathGameTests.walker(field.helper, adult.type(), goal, 1));
            this.startX = END_X + 1 + GAP_BLOCKS + this.animal.getBbWidth() / 2;
        }

        private void take(Dinosaur animal) {
            this.animal = animal;
            this.watch = new BackWatch(animal);
            animal.getNavigation().setRequiredPathLength(WalkScenes.FIELD_BLOCKS);
        }

        /** Puts another animal in the place of its own. The test says where it stands. */
        private void replace(Dinosaur other) {
            this.animal.discard();
            this.take(other);
        }

        /** The animal has its place already. */
        private void comesFrom(Origin origin) {
            this.origin = origin;
            Vec3 at = this.at();
            if (origin == Origin.LOADED) {
                GameTestHelper helper = this.field.helper;
                CompoundTag saved = GrowthGameTests.save(helper, this.animal);
                this.replace(GrowthGameTests.load(helper, this.adult.type(), saved));
                this.animal.removeFreeWill();
                this.place(at, Direction.WEST);
            } else if (origin == Origin.WOKEN) {
                BrainUtil.setMemory(this.animal, MemoryModuleTypeInit.IS_RESTING.get(), true);
            } else if (origin == Origin.LET_OUT) {
                this.place(at.add(CAGE_BLOCKS, 0, 0), Direction.WEST);
            }
        }

        /** Puts the animal at a place in its lane. It looks to the end. */
        private void place(double x, double z) {
            this.place(x, FLOOR_Y, z);
        }

        private void place(double x, double y, double z) {
            this.place(new Vec3(x, y, z), Direction.WEST);
        }

        private void place(Vec3 at, Direction heading) {
            Vec3 place = this.field.helper.absoluteVec(at);
            this.animal.snapTo(place.x, place.y, place.z, heading.toYRot(), 0);
            WalkScenes.face(this.animal, heading.toYRot());
            this.leastX = at.x;
        }

        /** The column that is {@link #BEHIND_BLOCKS} behind its back. */
        private int behind() {
            return Mth.ceil(this.at().x + this.animal.getBbWidth() / 2) + BEHIND_BLOCKS;
        }

        private double middleZ() {
            return this.firstRow + this.rows / 2.0;
        }

        /** Puts something else in the middle of the lane, on the floor. It looks as the animal. */
        private void set(Entity entity, double x) {
            Vec3 at = this.field.helper.absoluteVec(new Vec3(x, FLOOR_Y, this.middleZ()));
            entity.snapTo(at.x, at.y, at.z, Direction.WEST.toYRot(), 0);
        }

        /** Sets a mob that does not move before the mouth of the lane, beside the way out. */
        private Mob mobBehind() {
            Mob mob = this.field.helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, this.goal);
            mob.setNoAi(true);
            Vec3 at = new Vec3(this.startX + 12, FLOOR_Y, this.firstRow + this.rows + 3);
            mob.setPos(this.field.helper.absoluteVec(at));
            return mob;
        }

        /** Sets a barrier from its first row to another one. */
        private void close(Barrier barrier, int x, int lastRow) {
            barrier.set(this.field, x, this.firstRow, lastRow);
            this.barrier = barrier;
            this.barrierCells =
                    new AABB(x, FLOOR_Y - 1, this.firstRow, x + 1, FLOOR_Y + 2, lastRow + 1);
        }

        private Vec3 at() {
            return LandPathGameTests.relative(this.field.helper, this.animal);
        }

        private Answer answer() {
            return this.animal.orderProgress().answer();
        }

        private boolean saysNoWay() {
            return this.saidNoWay;
        }

        /** Whether it is in its lane. */
        private boolean isInside() {
            Vec3 at = this.at();
            return at.x < this.mouthX && Math.abs(at.z - this.middleZ()) < this.rows / 2.0;
        }

        private boolean isThere() {
            return this.nextGoal == null && this.isAtGoal();
        }

        private boolean isAtGoal() {
            return this.at().closerThan(Vec3.atBottomCenterOf(this.goal), THERE_BLOCKS);
        }

        private void tick() {
            if (this.ticks == 0) {
                BrainUtil.clearMemory(this.animal, MemoryModuleTypeInit.IS_RESTING.get());
                if (this.origin == Origin.LET_OUT) {
                    this.place(this.at().subtract(CAGE_BLOCKS, 0, 0), Direction.WEST);
                }
            }
            if (this.nextGoal != null
                    && this.isAtGoal()
                    && this.animal.ownMoveControl().ownMove() == 0) {
                this.goal = this.nextGoal;
                this.nextGoal = null;
                this.watch = new BackWatch(this.animal);
                this.changes = 0;
                this.lastMove = 0;
                this.stoodInChange = false;
            }
            if (this.field.verdict != null) {
                this.field.verdict.check(this.animal);
            }
            this.watch.tick();
            this.countChanges(this.animal.ownMoveControl().ownMove());
            this.countSides();
            this.leastX = Math.min(this.leastX, this.at().x);
            double turned =
                    Mth.degreesDifferenceAbs(this.animal.getYRot(), Direction.WEST.toYRot());
            if (Double.isNaN(this.turnedAtX) && turned >= TURNED_DEGREES) {
                this.turnedAtX = this.at().x;
            }
            this.ticks++;
            if (this.ticksOnItsWay > 0 || this.at().x > this.startX + ON_ITS_WAY_BLOCKS) {
                if (this.ticksOnItsWay == 0) {
                    this.onItsWay.run();
                }
                this.ticksOnItsWay++;
            }
            if (this.attacker != null) {
                this.animal.setLastHurtByMob(this.attacker);
            }
            this.saidNoWay |= this.answer() == Answer.NO_WAY;
            if (this.isThere() || this.saidNoWay) {
                BrainUtil.clearMemory(this.animal, MemoryModuleType.WALK_TARGET);
            } else if (this.animal.getNavigation().isDone() && this.animal.onGround()) {
                this.walkOn();
            }
        }

        private void countSides() {
            float yaw = this.animal.getYRot();
            float turn = this.ticks == 0 ? 0 : Mth.degreesDifference(this.lastYaw, yaw);
            this.turnedDegrees += turn;
            this.hasTurnedRound |= Math.abs(this.turnedDegrees) >= HALF_TURN;
            this.sideChanges += !this.hasTurnedRound && turn * this.lastTurn < 0 ? 1 : 0;
            this.lastTurn = turn == 0 ? this.lastTurn : turn;
            this.lastYaw = yaw;
            if (turn != 0 && Double.isNaN(this.trunkFrontAtTurn)) {
                TrunkBox chest = this.animal.bodySpine().front();
                this.trunkFrontAtTurn = this.at().x - chest.ahead() - chest.side() / 2;
            }
        }

        /** A step down is no stand: the body falls, and makes no move of its own. */
        private void countChanges(double move) {
            if (move == 0) {
                this.standsAfterIt |= this.lastMove < 0 && this.animal.onGround();
                return;
            }
            if (move * this.lastMove < 0) {
                this.changes++;
                this.stoodInChange |= this.standsAfterIt && move > 0;
            }
            this.standsAfterIt = false;
            this.lastMove = move;
        }

        private void walkOn() {
            BlockPos place = this.field.helper.absolutePos(this.goal);
            // An order is a walk target: with one it has its three tries.
            BrainUtil.setMemory(
                    this.animal, MemoryModuleType.WALK_TARGET, new WalkTarget(place, 1F, 0));
            Path path = this.animal.getNavigation().createPath(place, 0);
            this.animal.getNavigation().moveTo(path, 1);
        }

        private void assertNotInTheBarrier() {
            if (this.barrier == null) {
                return;
            }
            AABB box = this.animal.getBoundingBox();
            Vec3 at = this.at();
            AABB here = box.move(at.subtract(this.animal.position()));
            this.field.helper.assertFalse(
                    this.barrier.holds(this.barrierCells, at, here), this + " is in it at " + at);
        }

        private void assertWentOutOnce() {
            GameTestHelper helper = this.field.helper;
            helper.assertValueEqual(this.watch.starts, 1, this + ": its ways backward");
            helper.assertValueEqual(this.changes, 1, this + ": its changes of direction");
            helper.assertFalse(this.stoodInChange, this + " stood between the two");
        }

        private void assertTurnedInside() {
            GameTestHelper helper = this.field.helper;
            helper.assertValueEqual(this.watch.starts, 0, this + ": its ways backward");
            helper.assertTrue(
                    this.turnedAtX < this.mouthX, this + " turned at x " + this.turnedAtX);
        }

        @Override
        public String toString() {
            String rows = this.rows == 0 ? "" : " in " + this.rows + " rows";
            String thing = this.barrier == null ? "" : ", " + this.barrier;
            return this.adult + rows + thing + (this.origin == null ? "" : ", " + this.origin);
        }
    }

    /** All lanes of a test. */
    private static final class Field {
        private final GameTestHelper helper;
        private final int stripRows;
        private final List<AABB> walls = new ArrayList<>();
        private final List<Lane> lanes = new ArrayList<>();

        /** What stood where a scene has its blocks. */
        private final Map<BlockPos, BlockState> before = new HashMap<>();

        /** Whether the animals are on their way: before that they only stand. */
        private boolean goes;

        /** Fails when an animal of this scene is in a wall; null when the test looks itself. */
        private @Nullable WalkVerdict verdict;

        Field(GameTestHelper helper, int strips) {
            this.helper = helper;
            this.stripRows = WalkScenes.FIELD_BLOCKS / strips;
            WalkScenes.removeLeftoverDinosaurs(helper);
        }

        /** Returns the row in the middle of the strip of the next lane. */
        int nextMiddleRow() {
            return this.lanes.size() * this.stripRows + this.stripRows / 2;
        }

        /** Builds a lane with an adult in the next strip. */
        Lane add(Adult adult, int rows, int blocks) {
            Lane lane = this.addOpen(adult, rows, blocks);
            this.fill(END_X, END_X, lane.firstRow - 1, lane.firstRow + rows);
            return lane;
        }

        /** Builds such a lane with no closed end. */
        Lane addOpen(Adult adult, int rows, int blocks) {
            int middleRow = this.nextMiddleRow();
            int firstRow = middleRow - rows / 2;
            int mouthX = END_X + 1 + blocks;
            this.fill(END_X, mouthX - 1, firstRow - 1, firstRow - 1);
            this.fill(END_X, mouthX - 1, firstRow + rows, firstRow + rows);
            BlockPos goal = new BlockPos(mouthX + GOAL_BLOCKS, FLOOR_Y, middleRow);
            Lane lane = new Lane(this, adult, goal, firstRow, rows, mouthX);
            lane.place(lane.startX, firstRow + rows / 2.0);
            this.lanes.add(lane);
            return lane;
        }

        /** Sets an adult at a place. */
        Lane addAt(Adult adult, Vec3 at, Direction heading, BlockPos goal) {
            Lane lane = new Lane(this, adult, goal, 0, 0, 0);
            lane.place(at, heading);
            this.lanes.add(lane);
            return lane;
        }

        /**
         * Sets an adult with its front at a wall. All is free behind it, and its goal lies there.
         */
        Lane addAtWall(Adult adult) {
            int row = this.nextMiddleRow();
            this.fill(END_X, END_X, row - 8, row + 7);
            Vec3 at = new Vec3(END_X + 3, FLOOR_Y, row + 0.5);
            BlockPos goal = new BlockPos(END_X + 25, FLOOR_Y, row);
            Lane lane = this.addAt(adult, at, Direction.WEST, goal);
            lane.place(lane.startX, row + 0.5);
            return lane;
        }

        /** Lays blocks from wall to wall of a lane, from a column to another one. */
        void lay(int firstX, int lastX, Lane lane, int y, Block block) {
            BlockPos first = new BlockPos(firstX, y, lane.firstRow);
            this.lay(first, first.offset(lastX - firstX, 0, lane.rows - 1), block);
        }

        void lay(BlockPos first, BlockPos last, Block block) {
            BlockPos.betweenClosed(first, last).forEach(pos -> this.set(pos, block));
        }

        void set(BlockPos cell, Block block) {
            this.before.computeIfAbsent(cell.immutable(), this.helper::getBlockState);
            this.helper.setBlock(cell, block);
        }

        /** Takes a scene away, for the next one. */
        private void clear() {
            this.goes = false;
            this.lanes.forEach(lane -> lane.animal.discard());
            this.lanes.clear();
            this.walls.clear();
            this.before.forEach(this.helper::setBlock);
            this.before.clear();
        }

        /** Digs a hole 3 blocks deep, with stone round it. It is dry, or full of water. */
        void dig(int firstX, int lastX, int firstZ, int lastZ, boolean isDry) {
            BlockPos first = new BlockPos(firstX, FLOOR_Y - 3, firstZ);
            BlockPos last = new BlockPos(lastX, FLOOR_Y - 1, lastZ);
            for (BlockPos pos :
                    BlockPos.betweenClosed(first.offset(-1, -1, -1), last.offset(1, 0, 1))) {
                this.set(pos, Blocks.STONE);
            }
            for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
                this.set(pos, isDry ? Blocks.AIR : Blocks.WATER);
            }
        }

        /** Sets a wall on the columns and the rows, the last ones too. */
        void fill(int firstX, int lastX, int firstZ, int lastZ) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(firstX, FLOOR_Y, firstZ),
                            new BlockPos(lastX, FLOOR_Y + WALL_BLOCKS - 1, lastZ))) {
                this.set(pos, Blocks.STONE);
            }
            this.walls.add(
                    new AABB(firstX, FLOOR_Y, firstZ, lastX + 1, FLOOR_Y + WALL_BLOCKS, lastZ + 1));
        }

        void watchBarriers() {
            this.helper.onEachTick(() -> this.lanes.forEach(Lane::assertNotInTheBarrier));
        }

        /** Sends all animals out. The test ends when each is at its goal and has passed. */
        void comeOut(Consumer<Lane> check) {
            this.comeOut(List.of(() -> {}), check);
        }

        /** The same for scenes that come one after the other: each is built and then taken away. */
        void comeOut(List<Runnable> scenes, Consumer<Lane> check) {
            this.play(
                    scenes,
                    () -> this.verdict = WalkVerdict.of(this.helper, List.copyOf(this.walls)),
                    lane ->
                            this.helper.assertTrue(
                                    lane.isThere(),
                                    lane + " is only at " + lane.at() + " and " + lane.answer()),
                    check);
        }

        /** Sends all animals out, waits for the end of each, and checks each then. */
        void run(Consumer<Lane> end, Consumer<Lane> check) {
            this.run(List.of(() -> {}), end, check);
        }

        void run(List<Runnable> scenes, Consumer<Lane> end, Consumer<Lane> check) {
            this.play(scenes, () -> {}, end, check);
        }

        private void play(
                List<Runnable> scenes, Runnable watch, Consumer<Lane> end, Consumer<Lane> check) {
            this.helper.onEachTick(() -> {
                if (this.goes) {
                    this.lanes.forEach(Lane::tick);
                }
            });
            // The blocks of a scene are no land that an animal loads.
            Runnable last = scenes.getLast();
            GameTestSequence sequence = this.helper.startSequence();
            for (Runnable scene : scenes) {
                sequence.thenExecute(
                                () -> {
                                    if (this.goes) {
                                        this.clear();
                                    }
                                    scene.run();
                                    if (scene == last) {
                                        ChunkLoadWatch.guard(this.helper);
                                    }
                                    this.lanes.forEach(lane ->
                                            MoveMetrics.noStandingTurn(this.helper, lane.animal));
                                    watch.run();
                                })
                        .thenExecuteAfter(STAND_TICKS, () -> this.goes = true)
                        .thenWaitUntil(() -> this.lanes.forEach(end))
                        .thenExecute(() -> this.lanes.forEach(check));
            }
            sequence.thenSucceed();
        }
    }
}
