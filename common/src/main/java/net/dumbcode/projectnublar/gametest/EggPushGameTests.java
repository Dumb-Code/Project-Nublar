package net.dumbcode.projectnublar.gametest;

import java.util.Locale;
import java.util.UUID;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the push that a walking animal gives a placed egg (PT60). Run a test with {@code
 * /test run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animal has no behaviours, so only the walk that the test asks for moves it. It walks to
 * the east along the middle of a row of blocks, and the egg stands beside that line.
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
                addPass(helper, sequence, sideOffset, run);
            }
        }
        sequence.thenSucceed();
    }

    private static void addPass(
            GameTestHelper helper, GameTestSequence sequence, double sideOffset, int run) {
        String name =
                String.format(Locale.ROOT, "line %.1f beside the egg, run %d", sideOffset, run);
        Pass[] pass = new Pass[1];
        sequence.thenExecute(() -> pass[0] = startPass(helper, sideOffset))
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walk(helper, pass[0].animal))
                .thenWaitUntil(() -> {
                    pass[0].tick();
                    helper.assertTrue(
                            pass[0].isOver() && pass[0].animal.getNavigation().isDone(),
                            name + " is not over");
                })
                .thenExecute(() -> {
                    pass[0].log(name);
                    double reach = (pass[0].animal.getBbWidth() + pass[0].egg.getBbWidth()) / 2;
                    helper.assertValueEqual(
                            pass[0].hasTouched(), sideOffset < reach, "contact on the " + name);
                    pass[0].animal.discard();
                    pass[0].egg.discard();
                });
    }

    private static Pass startPass(GameTestHelper helper, double sideOffset) {
        ServerLevel level = helper.getLevel();
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()).saveTo(stack);
        Vec3 line = Vec3.atBottomCenterOf(START);
        Vec3 place = helper.absoluteVec(line.add(WALK_BLOCKS, 0, sideOffset));
        PlacedEggEntity egg =
                PlacedEggEntity.place(
                                level,
                                place,
                                stack,
                                EggTestSupport.idWithOutcome(level, stack, true))
                        .orElseThrow(() -> new IllegalStateException("No egg at " + place));

        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        Vec3 start = helper.absoluteVec(line);
        animal.snapTo(start.x, start.y, start.z, EAST, 0F);
        animal.setYBodyRot(EAST);
        animal.setYHeadRot(EAST);
        return new Pass(animal, egg);
    }

    private static void walk(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(
                LandPathGameTests.findPath(helper, animal, GOAL).canReach(), "no way to the goal");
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

        /** Starts to measure: the egg stands at its first place now. */
        public Pass(Dinosaur animal, PlacedEggEntity egg) {
            this.animal = animal;
            this.egg = egg;
            this.startYaw = animal.getYRot();
            this.eggStart = egg.position();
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
            }

            double speed = place.subtract(this.lastAnimal).horizontalDistance();
            if (!this.touched) {
                this.speedBefore = speed;
            } else {
                this.animalAside = Math.max(this.animalAside, Math.abs(place.z - this.lineZ));
            }
            if (overlaps) {
                this.contactTicks++;
                this.leastSpeed = leastOf(this.leastSpeed, speed);
            }
            if (body.minX < shell.maxX && body.maxX > shell.minX) {
                this.leastSide = leastOf(this.leastSide, Math.abs(place.z - this.egg.getZ()));
            }
            if (Double.isNaN(this.wayAtPass) && place.x > this.eggStart.x + PAST_BLOCKS) {
                this.wayAtPass = this.eggWay();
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
            return !Double.isNaN(this.wayAtPass) && this.restTicks >= REST_TICKS;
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
