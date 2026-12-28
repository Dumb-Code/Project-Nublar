package net.dumbcode.projectnublar.gametest;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the push that a walking animal gives a placed egg (PT60, PT5). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animal has no behaviours, so only the walk that the test asks for moves it. It walks to
 * the east along the middle of a row of blocks, and the egg lies on that line or beside it.
 */
public final class EggPushGameTests {
    /** Starts each log line of a pass. */
    private static final String LOG_PREFIX = "[egg push]";

    private static final int ROW = LandPathGameTests.MIDDLE_ROW;
    private static final BlockPos START = new BlockPos(8, LandPathGameTests.FLOOR_Y, ROW);

    /** The way from the start to the egg and from the egg to the goal, as in PlacedEggHatch. */
    private static final int WALK_BLOCKS = 4;

    private static final BlockPos GOAL = START.east(2 * WALK_BLOCKS);

    /** The speed modifier of the walk in the client scene PlacedEggHatch. */
    private static final double WALK_SPEED = 0.8;

    private static final float EAST = -90;
    private static final double[] SIDE_OFFSETS = {0, 0.3, 0.5};
    private static final int RUNS = 3;

    /** The way of a centred egg in the client scene PlacedEggHatch, in blocks. */
    private static final double LEAST_CENTRED_WAY = 0.3;

    /** One contact sends an egg no farther on stone, in blocks (a guess of the F1.15 plan). */
    private static final double MOST_TOUCH_WAY = 1;

    /** The long walk with the egg ahead of the animal, in blocks. */
    private static final int CARRY_BLOCKS = 10;

    private static final double MOST_LEAD_AT_REST = 1;

    /** An egg so far beside the line that the animal does not touch it, in blocks. */
    private static final double CLEAR_OFFSET = 3;

    private static final double LINE_TOLERANCE = 0.01;

    private EggPushGameTests() {
        throw new AssertionError("No EggPushGameTests instances");
    }

    /**
     * An adult Gallimimus passes an egg on its line, 0.3 blocks and 0.5 blocks beside it, three
     * times each. Each pass writes one log line ({@link Pass#log}). The test sets no limit for the
     * way of the egg: it fails only when a body that must touch the egg does not, or the reverse.
     */
    public static void aGallimimusPassRecordsItsPush(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (double sideOffset : SIDE_OFFSETS) {
            for (int run = 1; run <= RUNS; run++) {
                String name =
                        String.format(
                                Locale.ROOT, "line %.1f beside the egg, run %d", sideOffset, run);
                addPass(
                        helper,
                        sequence,
                        sideOffset,
                        pass -> {
                            pass.log(name);
                            double reach = (pass.animal.getBbWidth() + pass.egg.getBbWidth()) / 2;
                            helper.assertValueEqual(
                                    pass.hasTouched(),
                                    sideOffset < reach,
                                    "contact on the " + name);
                        });
            }
        }
        sequence.thenSucceed();
    }

    /** On the line through the egg and 0.3 blocks beside it, as in the table of E4. */
    public static void aCentredGallimimusMovesALyingEggAtLeastThreeTenths(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (double sideOffset : new double[] {0, 0.3}) {
            addPass(
                    helper,
                    sequence,
                    sideOffset,
                    pass -> {
                        helper.assertTrue(pass.egg.isLying(), "the egg stands");
                        helper.assertTrue(
                                pass.eggWay() >= LEAST_CENTRED_WAY,
                                "from "
                                        + sideOffset
                                        + " beside it the egg moved only "
                                        + pass.eggWay());
                    });
        }
        sequence.thenSucceed();
    }

    /** A touch in the outer part of the egg pushes it aside, out of the way of the animal. */
    public static void aGlancingPassMovesItLess(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        double[] centred = new double[1];
        addPass(helper, sequence, 0, pass -> centred[0] = pass.eggWay());
        addPass(
                helper,
                sequence,
                0.5,
                pass -> {
                    double way = pass.eggWay();
                    helper.assertTrue(way > 0, "the animal missed the egg");
                    helper.assertTrue(
                            way < centred[0],
                            "a glancing pass moves it " + way + ", a centred one " + centred[0]);
                });
        sequence.thenSucceed();
    }

    /** The animal is gone in the tick of the first contact, so the egg rolls on alone. */
    public static void oneTouchOnStoneSendsItAtMostOneBlock(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        addTouch(
                helper,
                sequence,
                Blocks.STONE,
                way -> {
                    helper.assertTrue(way > 0, "the touch did not move the egg");
                    helper.assertTrue(way <= MOST_TOUCH_WAY, "one touch sent the egg " + way);
                });
        sequence.thenSucceed();
    }

    /** How far it goes on ice has no limit here. */
    public static void onIceOneTouchSendsItFarther(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        double[] onStone = new double[1];
        addTouch(helper, sequence, Blocks.STONE, way -> onStone[0] = way);
        addTouch(
                helper,
                sequence,
                Blocks.ICE,
                way ->
                        helper.assertTrue(
                                way > onStone[0],
                                "on ice it goes " + way + ", on stone " + onStone[0]));
        sequence.thenSucceed();
    }

    /** The egg goes ahead for as long as the animal walks, and both stop together. */
    public static void anAnimalThatKeepsPushingCarriesTheEggAlong(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        BlockPos start = START.west(2);
        // The animal stops a little before its goal.
        Walk walk = new Walk(start, start.east(3 + CARRY_BLOCKS), 2, 0);
        GameTestSequence sequence = helper.startSequence();
        addPass(
                helper,
                sequence,
                walk,
                pass -> {
                    pass.log("egg ahead for " + CARRY_BLOCKS + " blocks");
                    helper.assertTrue(
                            pass.eggWay() >= CARRY_BLOCKS, "the egg went only " + pass.eggWay());
                    helper.assertTrue(
                            pass.leastLead > 0,
                            "the animal overtook the egg by " + -pass.leastLead);
                    double lead = pass.egg.position().distanceTo(pass.animal.position());
                    helper.assertTrue(
                            lead <= MOST_LEAD_AT_REST,
                            "the egg stopped " + lead + " from the animal");
                });
        sequence.thenSucceed();
    }

    /** With the egg on its line or beside it, the animal walks as with no egg there. */
    public static void theEggDoesNotPushTheAnimalAside(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        Pass[] free = new Pass[1];
        addPass(
                helper,
                sequence,
                CLEAR_OFFSET,
                pass -> {
                    helper.assertFalse(pass.hasTouched(), "the animal touched the far egg");
                    free[0] = pass;
                });
        for (double sideOffset : new double[] {0, 0.3}) {
            addPass(
                    helper,
                    sequence,
                    sideOffset,
                    pass -> {
                        helper.assertTrue(pass.hasTouched(), "the animal missed the egg");
                        double aside = Math.abs(pass.wander - free[0].wander);
                        helper.assertTrue(
                                aside < LINE_TOLERANCE,
                                "the egg pushed the animal " + aside + " aside");
                        // One tick for a place that falls on the other side of the line.
                        helper.assertTrue(
                                Math.abs(pass.ticksToPass - free[0].ticksToPass) <= 1,
                                "the animal needs "
                                        + pass.ticksToPass
                                        + " ticks past the egg and "
                                        + free[0].ticksToPass
                                        + " with no egg");
                    });
        }
        sequence.thenSucceed();
    }

    /**
     * One walk past an egg.
     *
     * @param start where the animal starts
     * @param goal where it goes, on the row of the start
     * @param eggAhead the way from the start to the egg along the row, in blocks
     * @param sideOffset how far beside the row the egg lies, in blocks
     */
    private record Walk(BlockPos start, BlockPos goal, double eggAhead, double sideOffset) {}

    /** Adds a pass on the usual row to the sequence. */
    private static void addPass(
            GameTestHelper helper,
            GameTestSequence sequence,
            double sideOffset,
            Consumer<Pass> check) {
        addPass(helper, sequence, new Walk(START, GOAL, WALK_BLOCKS, sideOffset), check);
    }

    /** Adds a pass to the sequence: the walk, the wait until both bodies rest, then the check. */
    private static void addPass(
            GameTestHelper helper, GameTestSequence sequence, Walk walk, Consumer<Pass> check) {
        Pass[] pass = new Pass[1];
        sequence.thenExecute(() -> pass[0] = startPass(helper, walk))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> sendTo(helper, pass[0].animal, walk.goal()))
                .thenWaitUntil(() -> {
                    pass[0].tick();
                    helper.assertTrue(
                            pass[0].isOver() && pass[0].animal.getNavigation().isDone(),
                            walk + " is not over");
                })
                .thenExecute(() -> {
                    check.accept(pass[0]);
                    pass[0].animal.discard();
                    pass[0].egg.discard();
                });
    }

    /**
     * Adds one contact to the sequence: the animal walks into the egg on a floor of this block and
     * is gone at once. The check gets the way of the egg when it rests.
     */
    private static void addTouch(
            GameTestHelper helper, GameTestSequence sequence, Block floor, DoubleConsumer check) {
        Walk walk = new Walk(START, GOAL, WALK_BLOCKS, 0);
        Pass[] pass = new Pass[1];
        sequence.thenExecute(
                        () -> {
                            layFloor(helper, floor);
                            pass[0] = startPass(helper, walk);
                        })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> sendTo(helper, pass[0].animal, walk.goal()))
                .thenWaitUntil(() -> {
                    pass[0].tick();
                    helper.assertTrue(pass[0].hasTouched(), "no contact");
                })
                .thenExecute(() -> pass[0].animal.discard())
                // The egg ticks before the animal, so the push moves it in the next tick.
                .thenIdle(1)
                .thenWaitUntil(() -> {
                    pass[0].tick();
                    helper.assertTrue(pass[0].eggRests(), "the egg does not rest");
                })
                .thenExecute(() -> {
                    pass[0].log("one touch on " + floor);
                    check.accept(pass[0].eggWay());
                    pass[0].egg.discard();
                });
    }

    /** From under the egg on, so that the animal comes over the same floor in each case. */
    private static void layFloor(GameTestHelper helper, Block floor) {
        for (int x = START.getX() + WALK_BLOCKS; x <= GOAL.getX() + 2; x++) {
            for (int z = ROW - 1; z <= ROW + 1; z++) {
                helper.setBlock(new BlockPos(x, START.getY() - 1, z), floor);
            }
        }
    }

    private static Pass startPass(GameTestHelper helper, Walk walk) {
        ServerLevel level = helper.getLevel();
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()).saveTo(stack);
        Vec3 line = Vec3.atBottomCenterOf(walk.start());
        Vec3 place = helper.absoluteVec(line.add(walk.eggAhead(), 0, walk.sideOffset()));
        PlacedEggEntity egg =
                PlacedEggEntity.place(
                                level,
                                place,
                                stack,
                                EggTestSupport.idWithOutcome(level, stack, true))
                        .orElseThrow(() -> new IllegalStateException("No egg at " + place));

        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), walk.start(), 1);
        Vec3 start = helper.absoluteVec(line);
        animal.snapTo(start.x, start.y, start.z, EAST, 0F);
        animal.setYBodyRot(EAST);
        animal.setYHeadRot(EAST);
        return new Pass(animal, egg);
    }

    private static void sendTo(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        helper.assertTrue(
                LandPathGameTests.findPath(helper, animal, goal).canReach(), "no way to the goal");
        animal.getNavigation().setSpeedModifier(WALK_SPEED);
    }

    /**
     * Measures one walk of an animal along the x axis past a placed egg. It reads places only and
     * judges nothing. The client scene PlacedEggHatch uses it too, so the numbers of both mean the
     * same. Server thread only.
     */
    public static final class Pass {
        /** The animal is past when it is so far behind the first place of the egg, in blocks. */
        private static final double PAST_BLOCKS = 2;

        /** An egg that moves less than this in a tick, in blocks, rests. */
        private static final double STILL_BLOCKS = 1.0E-4;

        private static final int REST_TICKS = 5;

        private final Dinosaur animal;
        private final PlacedEggEntity egg;
        private final float startYaw;
        private final Vec3 eggStart;
        private final double startZ;
        private Vec3 lastAnimal;
        private Vec3 lastEgg;

        /** The z of the animal one tick before the first contact. */
        private double lineZ;

        private int contactTicks;
        private int restTicks;
        private boolean touched;
        private double leastSide = Double.NaN;
        private double speedBefore;
        private double leastSpeed = Double.NaN;
        private double animalAside;
        private double wayAtPass = Double.NaN;

        /** The farthest that the animal went off its line on the whole walk, in blocks. */
        private double wander;

        private int ticksToPass;

        /** How far the egg was ahead of the animal since the contact, at the least. */
        private double leastLead = Double.NaN;

        /** Starts to measure: the egg stands at its first place now. */
        public Pass(Dinosaur animal, PlacedEggEntity egg) {
            this.animal = animal;
            this.egg = egg;
            this.startYaw = animal.getYRot();
            this.eggStart = egg.position();
            this.startZ = animal.getZ();
            this.lastAnimal = animal.position();
            this.lastEgg = this.eggStart;
        }

        /** Returns the id of the animal that walks. */
        public UUID animalId() {
            return this.animal.getUUID();
        }

        /** Reads both bodies. Call it once per game tick. */
        public void tick() {
            Vec3 place = this.animal.position();
            AABB body = this.animal.getBoundingBox();
            AABB shell = this.egg.getBoundingBox();
            boolean overlaps = body.intersects(shell);
            boolean moved = !isStill(this.lastEgg, this.egg.position());
            if (!this.touched) {
                this.lineZ = this.lastAnimal.z;
                // A push can part the two boxes in the tick in which they meet.
                this.touched = overlaps || moved;
                if (this.touched) {
                    // The egg lay still until now. That is not its rest after the push.
                    this.restTicks = 0;
                }
            }

            double speed = place.subtract(this.lastAnimal).horizontalDistance();
            if (!this.touched) {
                this.speedBefore = speed;
            } else {
                this.animalAside = Math.max(this.animalAside, Math.abs(place.z - this.lineZ));
                this.leastLead = leastOf(this.leastLead, this.egg.getX() - place.x);
            }
            this.wander = Math.max(this.wander, Math.abs(place.z - this.startZ));
            if (overlaps) {
                this.contactTicks++;
                this.leastSpeed = leastOf(this.leastSpeed, speed);
            }
            if (body.minX < shell.maxX && body.maxX > shell.minX) {
                this.leastSide = leastOf(this.leastSide, Math.abs(place.z - this.egg.getZ()));
            }
            if (Double.isNaN(this.wayAtPass)) {
                this.ticksToPass++;
                if (place.x > this.eggStart.x + PAST_BLOCKS) {
                    this.wayAtPass = this.eggWay();
                }
            }
            this.restTicks = moved ? 0 : this.restTicks + 1;
            this.lastAnimal = place;
            this.lastEgg = this.egg.position();
        }

        private static boolean isStill(Vec3 from, Vec3 to) {
            return to.subtract(from).horizontalDistance() < STILL_BLOCKS;
        }

        /** Returns the smaller number; the first one is NaN while there is none yet. */
        private static double leastOf(double least, double value) {
            return Double.isNaN(least) ? value : Math.min(least, value);
        }

        /** Returns how far the egg is from its first place now, in blocks. */
        public double eggWay() {
            return this.egg.position().subtract(this.eggStart).horizontalDistance();
        }

        /** Returns whether the animal touched the egg. */
        public boolean hasTouched() {
            return this.touched;
        }

        /** Returns whether the animal is 2 blocks past the egg's first place and the egg rests. */
        public boolean isOver() {
            return !Double.isNaN(this.wayAtPass) && this.eggRests();
        }

        private boolean eggRests() {
            return this.restTicks >= REST_TICKS;
        }

        /** Writes what it measured so far to the log, in one line. */
        public void log(String name) {
            Vec3 way = this.egg.position().subtract(this.eggStart);
            Constants.LOG.info(
                    "{} {}",
                    LOG_PREFIX,
                    String.format(
                            Locale.ROOT,
                            "%s: start yaw %.1f, least side distance %.3f, %d ticks with"
                                    + " overlapping boxes, speed %.3f before and lowest %.3f in"
                                    + " contact, the server egg moved %.3f when the animal was past"
                                    + " and %.3f now (%.3f along x, %.3f along z, at rest for %d"
                                    + " ticks), the animal went %.3f aside",
                            name,
                            this.startYaw,
                            this.leastSide,
                            this.contactTicks,
                            this.speedBefore,
                            this.leastSpeed,
                            this.wayAtPass,
                            this.eggWay(),
                            way.x,
                            way.z,
                            this.restTicks,
                            this.animalAside));
        }
    }
}
