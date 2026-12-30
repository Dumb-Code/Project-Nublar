package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of electric fences over deep water (F2.1): no swimmer plans its way through one, and
 * none leaves its pen. Run a test with {@code /test run projectnublar:<name>}, where the name is
 * the method name in lower case.
 *
 * <p>The water is 3 blocks deep, as in {@link WaterPathGameTests}. The posts stand on pillars that
 * end at the surface, so the lowest wire is in the first row over the water. An animal whose way
 * the test looks at has no behaviours. Behind a closed fence at the bank the animals have their own
 * brain, which looks for a way out of the water.
 */
public final class WaterFenceGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The highest cell of the water. */
    private static final int WATER_Y = FLOOR_Y - 1;

    private static final int FIRST_ROW = 1;
    private static final int LAST_ROW = 22;
    private static final int DEEP = 3;

    /** The two rows of posts of the pen, on each axis. The wires are between them. */
    private static final int PEN_FIRST = 7;

    private static final int PEN_LAST = 16;

    private static final int PEN_TICKS = 600;

    /** For so many ticks the test asks again for a way whose search was refused. */
    private static final int MOST_ASKS = 20;

    /** How long an animal in the pen swims towards one place outside. */
    private static final int GOAL_TICKS = 200;

    /** How long the test watches the adult that has no way out. */
    private static final int WATCH_TICKS = 100;

    /** The line of the fence with an opening, and the opening in it. */
    private static final int FENCE_X = 12;

    private static final int OPENING_ROW = 14;

    /** The pond with one low bank, on its east side. The fence stands over its last row. */
    private static final int POND_FIRST = 8;

    private static final int POND_LAST = 14;

    private WaterFenceGameTests() {
        throw new AssertionError("No WaterFenceGameTests instances");
    }

    // The pen in the water.

    public static void noSwimmerLeavesAPenWithAFenceWithNoPower(GameTestHelper helper) {
        staysInThePen(helper, false);
    }

    public static void noSwimmerLeavesAPenWithAFenceWithPower(GameTestHelper helper) {
        staysInThePen(helper, true);
    }

    private static void staysInThePen(GameTestHelper helper, boolean isPowered) {
        BlockPos firstPost = placePen(helper);
        if (isPowered) {
            helper.setBlock(firstPost.west(), BlockInit.CREATIVE_GENERATOR.get());
        }
        int middle = LandPathGameTests.MIDDLE_ROW;
        Prisoner hatchling =
                new Prisoner(
                        helper,
                        0,
                        new BlockPos(PEN_FIRST + 2, WATER_Y, PEN_FIRST + 2),
                        new BlockPos(3, WATER_Y, middle),
                        new BlockPos(middle, WATER_Y, 3));
        Prisoner adult = adultPrisoner(helper);
        int[] ticks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2 * LandPathGameTests.STAND_TICKS,
                        () -> assertPen(helper, firstPost, isPowered))
                .thenExecuteFor(
                        PEN_TICKS,
                        () -> {
                            for (Prisoner prisoner : List.of(hatchling, adult)) {
                                if (ticks[0] % GOAL_TICKS == 0) {
                                    prisoner.goTo(ticks[0] / GOAL_TICKS);
                                }
                                prisoner.assertInThePen();
                            }
                            ticks[0]++;
                        })
                .thenExecute(() -> {
                    assertPen(helper, firstPost, isPowered);
                    hatchling.assertWasAtTheFence();
                    adult.assertWasAtTheFence();
                    WaterPathGameTests.end(helper, hatchling.animal, adult.animal);
                })
                .thenSucceed();
    }

    /** An adult with nothing left in each need bar finds no way out and stays inside. */
    public static void allNeedsAtZeroGiveNoPathThroughAFenceInWater(GameTestHelper helper) {
        BlockPos firstPost = placePen(helper);
        Prisoner adult = adultPrisoner(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        2 * LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertPen(helper, firstPost, false);
                            JumpRuleGameTests.emptyNeeds(adult.animal);
                            adult.goTo(0);
                        })
                .thenExecuteFor(WATCH_TICKS, adult::assertInThePen)
                .thenExecute(() -> WaterPathGameTests.end(helper, adult.animal))
                .thenSucceed();
    }

    /** Fills the arena with water and closes a square of fence in it. Returns its first post. */
    private static BlockPos placePen(GameTestHelper helper) {
        fillArena(helper);
        BlockPos firstPost = new BlockPos(PEN_FIRST, FLOOR_Y, PEN_FIRST);
        placeFence(
                helper,
                BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(),
                firstPost,
                new BlockPos(PEN_LAST, FLOOR_Y, PEN_FIRST),
                new BlockPos(PEN_LAST, FLOOR_Y, PEN_LAST),
                new BlockPos(PEN_FIRST, FLOOR_Y, PEN_LAST),
                firstPost);
        return firstPost;
    }

    /**
     * It faces the far fence, with room for its circle of 2 blocks before it. Two blocks before a
     * fence it would stay there: no animal goes backward to stand nearer to a goal that it cannot
     * reach.
     */
    private static Prisoner adultPrisoner(GameTestHelper helper) {
        int middle = LandPathGameTests.MIDDLE_ROW;
        return new Prisoner(
                helper,
                1,
                new BlockPos(PEN_FIRST + 2, WATER_Y, PEN_LAST - 2),
                new BlockPos(20, WATER_Y, middle),
                new BlockPos(middle, WATER_Y, 20));
    }

    /** Wires close each side in the first row over the water, and the power is as asked. */
    private static void assertPen(GameTestHelper helper, BlockPos post, boolean isPowered) {
        for (int i = PEN_FIRST + 1; i < PEN_LAST; i++) {
            assertWire(helper, new BlockPos(i, FLOOR_Y, PEN_FIRST));
            assertWire(helper, new BlockPos(i, FLOOR_Y, PEN_LAST));
            assertWire(helper, new BlockPos(PEN_FIRST, FLOOR_Y, i));
            assertWire(helper, new BlockPos(PEN_LAST, FLOOR_Y, i));
        }
        helper.assertValueEqual(
                helper.getBlockState(post).getValue(ElectricFencePostBlock.POWERED_PROPERTY),
                isPowered,
                "the power of the fence");
    }

    private static void assertWire(GameTestHelper helper, BlockPos pos) {
        helper.assertTrue(
                helper.getBlockState(pos).is(BlockInit.ELECTRIC_FENCE.get()), "no wire at " + pos);
    }

    /** A Velociraptor in the pen that wants to go to two places outside, in turn. */
    private static final class Prisoner {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final String name;
        private final BlockPos[] goals;

        /** The shortest way from the middle of the body to the line of a fence. */
        private double nearest = Double.MAX_VALUE;

        Prisoner(GameTestHelper helper, double growth, BlockPos start, BlockPos... goals) {
            this.helper = helper;
            this.goals = goals;
            this.name = growth == 0 ? "the hatchling" : "the adult";
            this.animal =
                    LandPathGameTests.walker(
                            helper, EntityInit.VELOCIRAPTOR.get(), start.below(), growth);
        }

        /** It wants to drink there, so a path that does not reach the place is planned twice. */
        void goTo(int turn) {
            BlockPos goal = this.goals[turn % this.goals.length];
            NeedWalkNavigation.name(this.animal, this.helper.absolutePos(goal));
            Path path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            for (int i = 0; i < path.getNodeCount(); i++) {
                BlockPos place = WaterPathGameTests.relative(this.helper, path.getNode(i));
                this.helper.assertTrue(
                        isInside(place.getX() + 0.5) && isInside(place.getZ() + 0.5),
                        this.name + " plans its way over " + place);
            }
            this.helper.assertFalse(path.canReach(), this.name + " has a way to " + goal);
        }

        private static boolean isInside(double coordinate) {
            return coordinate > PEN_FIRST + 0.5 && coordinate < PEN_LAST + 0.5;
        }

        void assertInThePen() {
            Vec3 place = WaterPathGameTests.place(this.helper, this.animal);
            this.helper.assertTrue(this.animal.isAlive(), this.name + " died");
            this.helper.assertTrue(
                    isInside(place.x) && isInside(place.z), this.name + " is at " + place);
            double middle = (PEN_FIRST + PEN_LAST + 1) / 2.0;
            double fromMiddle = Math.max(Math.abs(place.x - middle), Math.abs(place.z - middle));
            this.nearest = Math.min(this.nearest, (PEN_LAST - PEN_FIRST) / 2.0 - fromMiddle);
        }

        /** In the row of water beside the wires, so only the fence stopped it. */
        void assertWasAtTheFence() {
            this.helper.assertTrue(this.nearest < 1.5, this.name + " came only to " + this.nearest);
        }
    }

    // A gate and a door in the fence.

    /** The gate is over the deep water, so the animal swims between its posts. */
    public static void aSwimmerGoesThroughAnOpenGateInAFenceAndNotThroughAClosedOne(
            GameTestHelper helper) {
        BlockState gate =
                Blocks.OAK_FENCE_GATE
                        .defaultBlockState()
                        .setValue(FenceGateBlock.FACING, Direction.EAST);
        BlockPos place = new BlockPos(FENCE_X, FLOOR_Y, OPENING_ROW);
        goesThroughTheOpening(
                helper,
                () -> set(helper, place, gate),
                () -> set(helper, place, gate.setValue(FenceGateBlock.OPEN, true)));
    }

    /** The door stands on a sill, with a shelf of water 1 block deep on both sides of it. */
    public static void aSwimmerGoesThroughAnOpenDoorInAFenceAndNotThroughAClosedOne(
            GameTestHelper helper) {
        BlockPos place = new BlockPos(FENCE_X, FLOOR_Y, OPENING_ROW);
        goesThroughTheOpening(
                helper,
                () -> {
                    helper.setBlock(place.below(2).west(), Blocks.STONE);
                    helper.setBlock(place.below(2).east(), Blocks.STONE);
                    helper.setBlock(place.below(), Blocks.STONE);
                    setDoor(helper, place, false);
                },
                () -> setDoor(helper, place, true));
    }

    private static void setDoor(GameTestHelper helper, BlockPos pos, boolean isOpen) {
        BlockState lower =
                Blocks.OAK_DOOR
                        .defaultBlockState()
                        .setValue(DoorBlock.FACING, Direction.EAST)
                        .setValue(DoorBlock.OPEN, isOpen);
        set(helper, pos, lower);
        set(helper, pos.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Sets a block that needs no block beside it and changes none. */
    private static void set(GameTestHelper helper, BlockPos pos, BlockState state) {
        int flags = Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE;
        helper.getLevel().setBlock(helper.absolutePos(pos), state, flags);
    }

    /** A wall, a fence, the opening and a wall again go from one side of the arena to the other. */
    private static void goesThroughTheOpening(
            GameTestHelper helper, Runnable close, Runnable open) {
        fillArena(helper);
        int firstPost = 4;
        int secondPost = OPENING_ROW - 1;
        fillWall(helper, FIRST_ROW, firstPost - 1);
        fillWall(helper, OPENING_ROW + 1, LAST_ROW);
        placeFence(
                helper,
                BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(),
                new BlockPos(FENCE_X, FLOOR_Y, firstPost),
                new BlockPos(FENCE_X, FLOOR_Y, secondPost));
        close.run();
        // From here its circle has the room to come onto the line of the opening.
        BlockPos start = new BlockPos(3, WATER_Y, 9);
        BlockPos goal = new BlockPos(17, WATER_Y, 9);
        Dinosaur raptor =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), start.below(), 1);
        WaterPathGameTests.Route route = new WaterPathGameTests.Route(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path closed = LandPathGameTests.findPath(helper, raptor, goal);
                            helper.assertFalse(closed.canReach(), "there is a way with it closed");
                            open.run();
                            route.start(goal);
                        })
                .thenWaitUntil(route::assertArrived)
                .thenExecute(() -> {
                    double z = route.zAt(FENCE_X + 0.5);
                    helper.assertTrue(
                            z > OPENING_ROW && z < OPENING_ROW + 1, "it crossed at z " + z);
                    WaterPathGameTests.end(helper, raptor);
                })
                .thenSucceed();
    }

    /**
     * Hatchlings are in the cell of the wire: one on each side of it in the water, and one before a
     * bank on the other side. No path leads there, but a push can. Each plans no way through the
     * wire, and swims off on its own side.
     */
    public static void aSwimmerInTheCellOfTheWirePlansNoWayThroughIt(GameTestHelper helper) {
        fillArena(helper);
        int firstPost = 4;
        int secondPost = OPENING_ROW - 1;
        fillWall(helper, FIRST_ROW, firstPost - 1);
        fillWall(helper, OPENING_ROW, LAST_ROW);
        int bankRow = 11;
        WaterPathGameTests.fill(
                helper,
                FENCE_X + 1,
                FENCE_X + 5,
                WATER_Y - DEEP + 1,
                WATER_Y,
                bankRow - 1,
                bankRow + 1,
                Blocks.STONE);
        placeFence(
                helper,
                BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(),
                new BlockPos(FENCE_X, FLOOR_Y, firstPost),
                new BlockPos(FENCE_X, FLOOR_Y, secondPost));
        BlockPos west = new BlockPos(8, WATER_Y, 6);
        BlockPos east = new BlockPos(17, WATER_Y, 6);
        BlockPos bank = new BlockPos(15, FLOOR_Y, bankRow);
        Dinosaur onWest = hatchlingInTheWire(helper, FENCE_X + 0.2, 6);
        Dinosaur onEast = hatchlingInTheWire(helper, FENCE_X + 0.8, 7);
        Dinosaur beforeBank = hatchlingInTheWire(helper, FENCE_X + 0.2, bankRow);
        List<WaterPathGameTests.Route> routes =
                Stream.of(onWest, onEast, beforeBank)
                        .map(animal -> new WaterPathGameTests.Route(helper, animal))
                        .toList();
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertNoWayFromTheWire(helper, onWest, east);
                            assertNoWayFromTheWire(helper, onEast, west);
                            assertNoWayFromTheWire(helper, beforeBank, bank);
                        })
                // After a search that failed, one to another goal waits for the next tick.
                .thenExecuteAfter(
                        1,
                        () -> {
                            routes.get(0).start(west);
                            routes.get(1).start(east);
                            routes.get(2).start(west.south(3));
                        })
                .thenWaitUntil(() -> routes.forEach(WaterPathGameTests.Route::assertArrived))
                .thenExecute(() -> WaterPathGameTests.end(helper, onWest, onEast, beforeBank))
                .thenSucceed();
    }

    private static Dinosaur hatchlingInTheWire(GameTestHelper helper, double x, int row) {
        Dinosaur hatchling =
                LandPathGameTests.walker(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        new BlockPos(FENCE_X, WATER_Y - 1, row),
                        0);
        hatchling.setPos(helper.absoluteVec(new Vec3(x, FLOOR_Y - 0.3, row + 0.5)));
        return hatchling;
    }

    private static void assertNoWayFromTheWire(
            GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Vec3 place = WaterPathGameTests.place(helper, animal);
        helper.assertValueEqual(Mth.floor(place.x), FENCE_X, "the column of the animal");
        Path path = LandPathGameTests.findPath(helper, animal, goal);
        helper.assertFalse(path.canReach(), "there is a way through the wire to " + goal);
    }

    private static void fillWall(GameTestHelper helper, int firstRow, int lastRow) {
        WaterPathGameTests.fill(
                helper,
                FENCE_X,
                FENCE_X,
                WATER_Y - DEEP + 1,
                FLOOR_Y + 2,
                firstRow,
                lastRow,
                Blocks.STONE);
    }

    // A fence at the bank.

    /**
     * The wire is one row high, with no power. The hatchling would go under it, and the adult would
     * kick itself over it.
     */
    public static void noSwimmerPassesALowSecurityFenceAtTheBank(GameTestHelper helper) {
        staysBehindTheFence(helper, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
    }

    /** The same with one row of the thicker wire. */
    public static void noSwimmerPassesAHighSecurityFenceAtTheBank(GameTestHelper helper) {
        staysBehindTheFence(helper, BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
    }

    private static void staysBehindTheFence(GameTestHelper helper, Block postBlock) {
        fillPondWithOneBank(helper);
        placeFence(
                helper,
                postBlock,
                new BlockPos(POND_LAST, FLOOR_Y, POND_FIRST - 1),
                new BlockPos(POND_LAST, FLOOR_Y, POND_LAST + 1));
        keepLowestWire(helper);
        List<Dinosaur> animals = spawnSwimmers(helper);
        List<Dinosaur> asking = new ArrayList<>(animals);
        BlockPos bank = new BlockPos(POND_LAST + 2, FLOOR_Y, LandPathGameTests.MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            for (int z = POND_FIRST; z <= POND_LAST; z++) {
                                assertWire(helper, new BlockPos(POND_LAST, FLOOR_Y, z));
                            }
                        })
                // They have behaviours. When a search of their own failed in a tick, the one of the
                // test is refused, and it asks again in the next tick.
                .thenExecuteFor(
                        MOST_ASKS,
                        () -> {
                            asking.removeIf(animal -> findsNoWay(helper, animal, bank));
                            assertBehindTheFence(helper, animals);
                        })
                .thenExecute(() ->
                        helper.assertTrue(asking.isEmpty(), "refused for " + MOST_ASKS + " ticks"))
                .thenExecuteFor(PEN_TICKS, () -> assertBehindTheFence(helper, animals))
                .thenExecute(() -> WaterPathGameTests.end(helper, animals.toArray(Dinosaur[]::new)))
                .thenSucceed();
    }

    /** Asks once for the way to the bank. Returns whether the search ran, and then found none. */
    private static boolean findsNoWay(GameTestHelper helper, Dinosaur animal, BlockPos bank) {
        NeedWalkNavigation.name(animal, helper.absolutePos(bank));
        animal.getNavigation().stop();
        Path path = animal.getNavigation().createPath(helper.absolutePos(bank), 0);
        if (SearchControl.isRefused(animal)) {
            return false;
        }
        helper.assertTrue(path != null, "the animal cannot plan a path now");
        helper.assertFalse(path.canReach(), "there is a way to the bank");
        animal.getNavigation().moveTo(path, 1);
        return true;
    }

    private static void assertBehindTheFence(GameTestHelper helper, List<Dinosaur> animals) {
        for (Dinosaur animal : animals) {
            Vec3 place = WaterPathGameTests.place(helper, animal);
            helper.assertTrue(animal.isAlive(), "an animal died");
            helper.assertTrue(place.x < POND_LAST + 0.5, "an animal is at " + place);
        }
    }

    /**
     * The fence has a gap 2 blocks wide. Each animal walks to a place on the bank and has no
     * behaviours, because a stroll of its own would take it away from the gap by chance.
     */
    public static void bothSwimmersLeaveThroughAGapInTheFenceAtTheBank(GameTestHelper helper) {
        fillPondWithOneBank(helper);
        Block postBlock = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
        int gap = POND_LAST - 2;
        placeFence(
                helper,
                postBlock,
                new BlockPos(POND_LAST, FLOOR_Y, POND_FIRST - 1),
                new BlockPos(POND_LAST, FLOOR_Y, gap - 1));
        placeFence(
                helper,
                postBlock,
                new BlockPos(POND_LAST, FLOOR_Y, gap + 2),
                new BlockPos(POND_LAST, FLOOR_Y, POND_LAST + 1));
        keepLowestWire(helper);
        List<Dinosaur> animals = spawnSwimmers(helper);
        animals.forEach(Dinosaur::removeFreeWill);
        double[] crossings = {Double.NaN, Double.NaN};
        helper.onEachTick(() -> {
            for (int i = 0; i < crossings.length; i++) {
                Vec3 place = WaterPathGameTests.place(helper, animals.get(i));
                if (Double.isNaN(crossings[i]) && place.x > POND_LAST + 0.5) {
                    crossings[i] = place.z;
                }
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            for (int i = 0; i < crossings.length; i++) {
                                BlockPos bank = new BlockPos(POND_LAST + 3, FLOOR_Y, gap + i);
                                WaterPathGameTests.assertReaches(helper, animals.get(i), bank);
                            }
                        })
                .thenWaitUntil(() -> {
                    for (double z : crossings) {
                        helper.assertFalse(Double.isNaN(z), "an animal is still in the pond");
                    }
                })
                .thenExecute(() -> {
                    for (double z : crossings) {
                        helper.assertTrue(z > gap && z < gap + 2, "it left at z " + z);
                    }
                    WaterPathGameTests.end(helper, animals.toArray(Dinosaur[]::new));
                })
                .thenSucceed();
    }

    /** Walls stand on three sides of the pond. */
    private static void fillPondWithOneBank(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        int low = POND_FIRST - 1;
        int high = POND_LAST + 1;
        int top = FLOOR_Y + 1;
        WaterPathGameTests.fill(helper, low, high + 3, FLOOR_Y, top, low, low, Blocks.STONE);
        WaterPathGameTests.fill(helper, low, high + 3, FLOOR_Y, top, high, high, Blocks.STONE);
        WaterPathGameTests.fill(helper, low, low, FLOOR_Y, top, low, high, Blocks.STONE);
        WaterPathGameTests.fillWater(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, DEEP);
    }

    private static void keepLowestWire(GameTestHelper helper) {
        BlockPos first = new BlockPos(POND_LAST, FLOOR_Y + 1, POND_FIRST);
        BlockPos last = new BlockPos(POND_LAST, FLOOR_Y + 7, POND_LAST);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (helper.getBlockState(pos).is(BlockInit.ELECTRIC_FENCE.get())) {
                helper.setBlock(pos, Blocks.AIR);
            }
        }
    }

    /** A hatchling and an adult Velociraptor with their own brain. */
    private static List<Dinosaur> spawnSwimmers(GameTestHelper helper) {
        BlockPos middle = new BlockPos(POND_FIRST + 3, WATER_Y - 1, POND_FIRST + 2);
        Dinosaur hatchling =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), middle, 0);
        Dinosaur adult =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), middle.south(2), 1);
        List<Dinosaur> animals = List.of(hatchling, adult);
        animals.forEach(animal -> animal.setNoAi(false));
        return animals;
    }

    // Blocks.

    private static void fillArena(GameTestHelper helper) {
        WaterPathGameTests.fillWater(helper, FIRST_ROW, LAST_ROW, FIRST_ROW, LAST_ROW, DEEP);
    }

    /** Sets posts on pillars and strings the wires from each to the next, as a player does. */
    private static void placeFence(GameTestHelper helper, Block postBlock, BlockPos... posts) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        for (BlockPos post : posts) {
            int x = post.getX();
            int z = post.getZ();
            if (!helper.getBlockState(post).is(postBlock)) {
                WaterPathGameTests.fill(
                        helper, x, x, WATER_Y - DEEP + 1, WATER_Y, z, z, Blocks.STONE);
                WaterPathGameTests.fill(helper, x, x, FLOOR_Y, FLOOR_Y + 1, z, z, Blocks.AIR);
                helper.setBlock(post, postBlock);
            }
            BlockPos place = helper.absolutePos(post);
            BlockHitResult hit =
                    new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false);
            helper.getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            hit);
        }
    }
}
