package net.dumbcode.projectnublar.gametest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroundSpeed;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The measuring test of F2.2: each body walks each scene at each pace, and each walk writes one log
 * line that starts with {@value #LOG_PREFIX}. On the code before the new control it records only:
 * it fails when a fixture is not built as its record says, and judges no walk.
 *
 * <p>One table holds the bodies ({@link Bodies}), one the corners ({@link Corners}), and each scene
 * is one method that makes a {@link Stage}. The field has three strips. Each strip plays one walk
 * after the other, so the walks of a test are dealt out to the strips.
 *
 * <p>The animals have no behaviours: they go only where the test sends them. Each test needs an
 * environment of its own and an open sky, because a Brachiosaurus is higher than vanilla's roof.
 */
public final class WalkMeasureGameTests {
    /**
     * The time limit of each test here; public for {@code ModGameTestProvider}. Each walk ends by
     * itself after {@link #RECORD_FACTOR} deadlines, so only a test that hangs comes to it.
     */
    public static final int MAX_TICKS = 60_000;

    private static final String LOG_PREFIX = "[walk measure]";

    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The rows of one strip of the field, and how many strips there are. */
    private static final int STRIP_BLOCKS = 37;

    private static final int STRIPS = 3;

    /** The middle row of a strip. */
    private static final int MIDDLE = STRIP_BLOCKS / 2;

    /** No animal here jumps or steps over a wall of this height, in blocks. */
    private static final int WALL_BLOCKS = 4;

    /** An animal looks to higher x at the start of each scene. */
    private static final float EAST = -90;

    private static final int TICKS_PER_SECOND = 20;

    /** The longest way that a search may plan. The follow range is less than scene (a) needs. */
    private static final float PATH_BLOCKS = 64;

    /** A walk is given up when the navigation has no path for so many ticks (a guess). */
    private static final int GIVEN_UP_TICKS = 20;

    /** The wait that a deadline allows, for the answer of a search and a look (a guess). */
    private static final int WAIT_TICKS = 20;

    /** A walk is watched for so many deadlines, so that the record shows how late it comes. */
    private static final int RECORD_FACTOR = 2;

    /** The rounding of a synced size and a box, in blocks. */
    private static final double BUILT_TOLERANCE = 0.02;

    private WalkMeasureGameTests() {
        throw new AssertionError("No WalkMeasureGameTests instances");
    }

    // The tests, one per scene.

    /** Scene (a): 40 blocks straight ahead. */
    public static void eachBodyWalksFortyBlocksStraight(GameTestHelper helper) {
        measure(helper, body -> List.of(straight(body)));
    }

    /** Scene (b): a square corner in the narrowest lane that passes, and in one a block wider. */
    public static void eachBodyWalksThroughItsPassingCorners(GameTestHelper helper) {
        measure(helper, body -> corners(body, Verdict.PASSES));
    }

    /** Scene (b): a corner whose lane is narrower than the movement box. */
    public static void eachBodyStandsBeforeACornerThatIsNarrowerThanItsBox(GameTestHelper helper) {
        measure(helper, body -> corners(body, Verdict.NO_ENTRY));
    }

    /** Scene (b): a lane that lets the box in, with a corner that no smallest circle gets round. */
    public static void eachBodyComesToACornerThatItCannotTurnIn(GameTestHelper helper) {
        measure(helper, body -> corners(body, Verdict.NO_TURN));
    }

    /** Scene (c): five bends of 60 degrees in open ground. */
    public static void eachBodyWalksFiveBends(GameTestHelper helper) {
        measure(helper, body -> List.of(fiveBends(body)));
    }

    /** Scene (d): a goal 10 blocks behind, one 4 beside and one 1.5 beside. */
    public static void eachBodyWalksToAGoalBehindAndBesideIt(GameTestHelper helper) {
        measure(helper, WalkMeasureGameTests::nearGoals);
    }

    /** Scene (e): a turn round in open ground, to a goal far behind. */
    public static void eachBodyTurnsRoundInOpenGround(GameTestHelper helper) {
        measure(helper, body -> List.of(turnRound(body)));
    }

    /** Scene (f): straight through a lane that is too narrow to turn in. */
    public static void eachBodyWalksThroughALaneThatIsTooNarrowToTurnIn(GameTestHelper helper) {
        measure(helper, body -> List.of(narrowLane(body)));
    }

    /**
     * Every scene with a body that no species has: 1.5 blocks wide, with a smallest circle of 3. It
     * is a Triceratops with another record, so this test runs on the GameTest server only.
     */
    public static void aMadeUpBodyWalksEveryScene(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Body body = Bodies.MADE_UP;
        EntityType<? extends Dinosaur> type = body.species().type();
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        TestCleanup.atEnd(helper, () -> SpeciesRegistry.replace(loaded));
        SpeciesData record = withCircle(SpeciesRegistry.get(type), body.species().radius());
        SpeciesRegistry.replace(SpeciesRecordSwap.withRecord(loaded, type, record));
        List<Stage> stages = new ArrayList<>();
        stages.add(straight(body));
        for (Verdict verdict : Verdict.values()) {
            stages.addAll(corners(body, verdict));
        }
        stages.add(fiveBends(body));
        stages.addAll(nearGoals(body));
        stages.add(turnRound(body));
        stages.add(narrowLane(body));
        new Board(helper, stages).run();
    }

    private static void measure(GameTestHelper helper, Function<Body, List<Stage>> scene) {
        List<Stage> stages = new ArrayList<>();
        Bodies.ALL.forEach(body -> stages.addAll(scene.apply(body)));
        helper.assertFalse(stages.isEmpty(), "no body can walk this scene");
        new Board(helper, stages).run();
    }

    // The bodies.

    /**
     * What the measures need of a species. The width and the circle are those of its file, which
     * {@code CornerWidthTest} checks; the rest is from the design's tables, section 4, and is in no
     * file before W6.
     *
     * @param id the name of its file
     * @param width the width of the movement box of an adult, in blocks
     * @param radius the radius of its smallest circle, in blocks
     * @param halfTurnSeconds its calm half turn on that circle
     * @param speedUp how much faster it gets in a second, in blocks per second
     * @param brake how much slower it gets in a second, in blocks per second
     */
    record Species(
            String id,
            double width,
            double radius,
            double halfTurnSeconds,
            double speedUp,
            double brake) {
        EntityType<? extends Dinosaur> type() {
            return switch (this.id) {
                case "tyrannosaurus_rex" -> EntityInit.TYRANNOSAURUS_REX.get();
                case "triceratops" -> EntityInit.TRICERATOPS.get();
                case "brachiosaurus" -> EntityInit.BRACHIOSAURUS.get();
                case "gallimimus" -> EntityInit.GALLIMIMUS.get();
                case "velociraptor" -> EntityInit.VELOCIRAPTOR.get();
                case "dilophosaurus" -> EntityInit.DILOPHOSAURUS.get();
                default -> throw new IllegalStateException("no species " + this.id);
            };
        }
    }

    /**
     * One body of the table.
     *
     * @param name its name in the log and in {@link Corners}
     * @param size its size against an adult of the species
     * @param genePercent its speed gene and its agility gene
     * @param isYoung whether its size comes from its age, else from its size gene
     */
    record Body(String name, Species species, double size, double genePercent, boolean isYoung) {
        double width() {
            return this.species.width * this.size;
        }

        double radius() {
            return this.species.radius * this.size;
        }

        /** Returns the whole blocks that the movement box needs, as the search counts them. */
        int cells() {
            return BlockReads.cells((float) this.width());
        }

        /**
         * Returns how near to the goal an ended walk has arrived, in blocks. A search ends up to
         * half the cells of the body before its goal; the half block for the stop is a guess.
         */
        double arrivalBlocks() {
            return Math.max(1, this.cells() / 2.0 + 0.5);
        }

        /** Returns the middle of the body at a place of a path. */
        double middle(int cell) {
            return cell + this.cells() / 2.0;
        }

        /** Returns the way from bend to bend in scene (c): it holds two half turns (a guess). */
        double bendLength() {
            return Math.max(6, 2.4 * this.radius());
        }
    }

    /** The table of the bodies. It needs no registry, so a unit test can read it. */
    static final class Bodies {
        /** The strongest edit of a gene: {@code EditGates.sliderRangeAtFull}, in percent. */
        private static final double STRONGEST = 30;

        private static final double YOUNG_SIZE = 0.5;

        /** An adult Triceratops is 1.45 wide. */
        private static final double MADE_UP_SIZE = 1.5 / 1.45;

        private static final List<Species> SPECIES =
                List.of(
                        new Species("tyrannosaurus_rex", 1.56, 5, 4, 2.9, 4.1),
                        new Species("triceratops", 1.45, 4, 6, 1.8, 2.5),
                        new Species("brachiosaurus", 2.37, 6, 9.5, 0.9, 1.2),
                        new Species("gallimimus", 0.8, 2.5, 2.5, 12.9, 18.1),
                        new Species("velociraptor", 0.67, 2, 1.4, 11.2, 15.7),
                        new Species("dilophosaurus", 0.94, 2.5, 2.7, 7.1, 9.9));

        /** Each species as an adult, as a young of half the size, and with its strongest edit. */
        static final List<Body> ALL = bodies();

        static final Body MADE_UP =
                new Body(
                        "made_up",
                        new Species("triceratops", 1.45, 3 / MADE_UP_SIZE, 6, 1.8, 2.5),
                        MADE_UP_SIZE,
                        0,
                        false);

        private Bodies() {
            throw new AssertionError("No Bodies instances");
        }

        private static List<Body> bodies() {
            List<Body> bodies = new ArrayList<>();
            for (Species one : SPECIES) {
                bodies.add(new Body(one.id(), one, 1, 0, false));
                bodies.add(new Body(one.id() + "_young", one, YOUNG_SIZE, 0, true));
                double strongest = 1 + STRONGEST / 100;
                bodies.add(new Body(one.id() + "_strong", one, strongest, STRONGEST, false));
            }
            return List.copyOf(bodies);
        }
    }

    /**
     * The paces of each walk. W10 adds the approved ones here (amble, stroll, top), each with its
     * wish: {@code animal.paceModifier(wish)}. This is the only place that names them.
     */
    private enum Pace {
        WALK {
            @Override
            double modifier(Dinosaur animal) {
                return 1;
            }
        },
        RUN {
            @Override
            double modifier(Dinosaur animal) {
                return animal.runModifier();
            }
        };

        /** Returns the speed modifier of the pace for one animal. */
        abstract double modifier(Dinosaur animal);

        /** Returns the pace of one animal, in blocks per tick. */
        double speed(Dinosaur animal) {
            double attribute = animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
            return GroundSpeed.groundSpeed(this.modifier(animal), attribute);
        }
    }

    // The corners.

    /** What {@code CornerWidthTest} has established for a corner. */
    enum Verdict {
        /** A whole turn on the smallest circle fits. */
        PASSES,
        /** The box fits into the lane, and no turn on the smallest circle gets round the corner. */
        NO_TURN,
        /** The lane is narrower than the movement box. */
        NO_ENTRY
    }

    /**
     * A square corner between two lanes of one width. The first lane goes to higher x, the second
     * one to higher z. The turn of the record is the eased quarter turn on the smallest circle: it
     * begins on a line along the first lane and ends on one along the second.
     *
     * @param body the name of the body
     * @param width the width of both lanes, in blocks
     * @param startAcross from the outer wall of the first lane to the middle of the body
     * @param endAcross from the inner wall of the second lane to the middle of the body
     * @param bendBefore from the place where the turn begins to the outer wall of the second lane
     */
    record Corner(
            Verdict verdict,
            String body,
            int width,
            double startAcross,
            double endAcross,
            double bendBefore) {
        static Corner passes(String body, int width, double start, double end, double before) {
            return new Corner(Verdict.PASSES, body, width, start, end, before);
        }

        /** A corner with no turn: its numbers are those of a turn from middle to middle. */
        static Corner noTurn(String body, int width, double bendBefore) {
            return new Corner(Verdict.NO_TURN, body, width, width / 2.0, width / 2.0, bendBefore);
        }

        /** As {@link #noTurn}, for a lane that is narrower than the movement box. */
        static Corner noEntry(String body, int width, double bendBefore) {
            return new Corner(Verdict.NO_ENTRY, body, width, width / 2.0, width / 2.0, bendBefore);
        }
    }

    /** The record of {@code CornerWidthTest}, which works each row out again and compares. */
    static final class Corners {
        static final List<Corner> ALL =
                List.of(
                        Corner.passes("tyrannosaurus_rex", 4, 1.3, 2.7, 7.33),
                        Corner.passes("tyrannosaurus_rex", 5, 1.8, 3.2, 7.83),
                        Corner.noTurn("tyrannosaurus_rex", 2, 7.03),
                        Corner.noEntry("tyrannosaurus_rex", 1, 6.53),
                        Corner.passes("tyrannosaurus_rex_young", 2, 0.6, 1.3, 3.72),
                        Corner.passes("tyrannosaurus_rex_young", 3, 1.1, 1.8, 4.22),
                        Corner.noTurn("tyrannosaurus_rex_young", 1, 3.52),
                        Corner.passes("tyrannosaurus_rex_strong", 5, 1.5, 3.4, 9.44),
                        Corner.passes("tyrannosaurus_rex_strong", 6, 2.0, 3.9, 9.94),
                        Corner.noTurn("tyrannosaurus_rex_strong", 3, 9.34),
                        Corner.noEntry("tyrannosaurus_rex_strong", 2, 8.84),
                        Corner.passes("triceratops", 3, 0.9, 2.0, 5.83),
                        Corner.passes("triceratops", 4, 1.4, 2.5, 6.33),
                        Corner.noTurn("triceratops", 2, 5.83),
                        Corner.noEntry("triceratops", 1, 5.33),
                        Corner.passes("triceratops_young", 2, 0.7, 1.2, 3.21),
                        Corner.passes("triceratops_young", 3, 1.2, 1.7, 3.71),
                        Corner.noTurn("triceratops_young", 1, 2.91),
                        Corner.passes("triceratops_strong", 4, 1.2, 2.6, 7.67),
                        Corner.passes("triceratops_strong", 5, 1.7, 3.1, 8.17),
                        Corner.noTurn("triceratops_strong", 2, 7.27),
                        Corner.noEntry("triceratops_strong", 1, 6.77),
                        Corner.passes("brachiosaurus", 5, 1.6, 3.2, 9.04),
                        Corner.passes("brachiosaurus", 6, 2.1, 3.7, 9.54),
                        Corner.noTurn("brachiosaurus", 3, 8.74),
                        Corner.noEntry("brachiosaurus", 2, 8.24),
                        Corner.passes("brachiosaurus_young", 3, 1.1, 1.9, 4.72),
                        Corner.passes("brachiosaurus_young", 4, 1.6, 2.4, 5.22),
                        Corner.noTurn("brachiosaurus_young", 2, 4.62),
                        Corner.noEntry("brachiosaurus_young", 1, 4.12),
                        Corner.passes("brachiosaurus_strong", 7, 2.4, 4.4, 12.01),
                        Corner.passes("brachiosaurus_strong", 8, 2.9, 4.9, 12.51),
                        Corner.noTurn("brachiosaurus_strong", 4, 11.41),
                        Corner.noEntry("brachiosaurus_strong", 3, 10.91),
                        Corner.passes("gallimimus", 2, 0.6, 1.3, 3.72),
                        Corner.passes("gallimimus", 3, 1.1, 1.8, 4.22),
                        Corner.noTurn("gallimimus", 1, 3.52),
                        Corner.passes("gallimimus_young", 1, 0.3, 0.6, 1.91),
                        Corner.passes("gallimimus_young", 2, 0.8, 1.1, 2.41),
                        Corner.passes("gallimimus_strong", 3, 1.0, 1.9, 5.02),
                        Corner.passes("gallimimus_strong", 4, 1.5, 2.4, 5.52),
                        Corner.noEntry("gallimimus_strong", 1, 4.42),
                        Corner.passes("velociraptor", 2, 0.7, 1.3, 3.11),
                        Corner.passes("velociraptor", 3, 1.2, 1.8, 3.61),
                        Corner.noTurn("velociraptor", 1, 2.91),
                        Corner.passes("velociraptor_young", 1, 0.4, 0.6, 1.61),
                        Corner.passes("velociraptor_young", 2, 0.9, 1.1, 2.11),
                        Corner.passes("velociraptor_strong", 2, 0.6, 1.4, 3.74),
                        Corner.passes("velociraptor_strong", 3, 1.1, 1.9, 4.24),
                        Corner.noTurn("velociraptor_strong", 1, 3.64),
                        Corner.passes("dilophosaurus", 2, 0.6, 1.2, 3.82),
                        Corner.passes("dilophosaurus", 3, 1.1, 1.7, 4.32),
                        Corner.noTurn("dilophosaurus", 1, 3.52),
                        Corner.passes("dilophosaurus_young", 1, 0.3, 0.6, 1.91),
                        Corner.passes("dilophosaurus_young", 2, 0.8, 1.1, 2.41),
                        Corner.passes("dilophosaurus_strong", 3, 0.9, 1.7, 5.22),
                        Corner.passes("dilophosaurus_strong", 4, 1.4, 2.2, 5.72),
                        Corner.noTurn("dilophosaurus_strong", 2, 4.92),
                        Corner.noEntry("dilophosaurus_strong", 1, 4.42),
                        Corner.passes("made_up", 3, 1.1, 1.8, 4.82),
                        Corner.passes("made_up", 4, 1.6, 2.3, 5.32),
                        Corner.noTurn("made_up", 2, 4.62),
                        Corner.noEntry("made_up", 1, 4.12));

        private Corners() {
            throw new AssertionError("No Corners instances");
        }
    }

    // What a deadline is worked out from.

    /** Works out the feasible way of a scene for an animal with these limits at this pace. */
    @FunctionalInterface
    private interface Plan {
        MoveMetrics.Feasible of(CurveStep.Limits limits, double speed);
    }

    /** What the body can do: the numbers of the design, at its size, its age and its genes. */
    private static CurveStep.Limits limits(Body body, Dinosaur animal) {
        double adultTurn = animal.skinSet().numbers().turnRateDegrees();
        double topTurn = animal.maxTurnDegrees();
        double calmTurn = 180 / (body.species().halfTurnSeconds() * TICKS_PER_SECOND);
        double perTick = 1.0 / (TICKS_PER_SECOND * TICKS_PER_SECOND) / body.size();
        double slowest =
                Math.max(Pace.WALK.speed(animal) / 5, GroundSpeed.MIN_WALK_BLOCKS_PER_TICK);
        return new CurveStep.Limits(
                body.radius(),
                Math.toRadians(calmTurn * topTurn / adultTurn),
                Math.toRadians(topTurn),
                body.species().speedUp() * perTick,
                body.species().brake() * perTick,
                slowest);
    }

    // The scenes.

    /** Full blocks from one column to another, {@link #WALL_BLOCKS} high. */
    private record Wall(int fromX, int fromZ, int toX, int toZ) {}

    /**
     * What a scene builds.
     *
     * @param corner the record of the corner, or null for a scene with none
     */
    private record Built(List<Wall> walls, @Nullable Corner corner) {
        private static final Built NOTHING = new Built(List.of(), null);
    }

    /**
     * One scene for one body, in the columns and rows of its strip.
     *
     * @param name its name in the log
     * @param start the middle of the feet at the start
     * @param goal the path place of the goal
     * @param route the path places of a given path; empty: the animal searches one
     */
    private record Stage(
            String name,
            Body body,
            Vec3 start,
            BlockPos goal,
            List<BlockPos> route,
            Built built,
            Plan plan) {
        static Stage open(String name, Body body, Vec3 start, BlockPos goal, Plan plan) {
            return new Stage(name, body, start, goal, List.of(), Built.NOTHING, plan);
        }
    }

    private static BlockPos cell(int x, int z) {
        return new BlockPos(x, FLOOR_Y, z);
    }

    private static Vec3 feet(double x, double z) {
        return new Vec3(x, FLOOR_Y, z);
    }

    private static Stage straight(Body body) {
        int from = 6;
        int blocks = 40;
        return Stage.open(
                "straight",
                body,
                feet(body.middle(from), body.middle(MIDDLE)),
                cell(from + blocks, MIDDLE),
                (limits, speed) -> MoveMetrics.Feasible.alongBends(limits, speed, 0, blocks));
    }

    private static List<Stage> nearGoals(Body body) {
        return List.of(
                goalAt("goal_10_behind", body, -10, 0),
                goalAt("goal_4_beside", body, 0, 4),
                goalAt("goal_1.5_beside", body, 0, 1.5));
    }

    /** The goal lies three radii of the largest body and more behind it, so the turn is over. */
    private static Stage turnRound(Body body) {
        return goalAt("turn_round", body, -30, 0);
    }

    /** The goal is a whole path place, so the start takes what is left of the distance. */
    private static Stage goalAt(String name, Body body, double ahead, double beside) {
        BlockPos goal = cell(56 + Mth.floor(ahead), MIDDLE);
        return Stage.open(
                name,
                body,
                feet(body.middle(goal.getX()) - ahead, body.middle(goal.getZ()) - beside),
                goal,
                (limits, speed) -> MoveMetrics.Feasible.toPlace(ahead, beside, limits, speed));
    }

    /**
     * Six stretches at 30 degrees to the strip, to one side and the other. The path is given, place
     * by place. A wall on the inside of each bend keeps the animal from walking on in one line.
     */
    private static Stage fiveBends(Body body) {
        int stretches = 6;
        double degrees = 60;
        double length = body.bendLength();
        double stepX = length * Math.cos(Math.toRadians(degrees / 2));
        double stepZ = length * Math.sin(Math.toRadians(degrees / 2));
        double startX = body.middle(3);
        double startZ = MIDDLE - stepZ / 2;
        // The body turns inside the bend, by about a sixth of the radius (a guess: a fifth).
        int clearance = Mth.ceil(body.width() / 2 + body.radius() / 5 + 0.5);
        List<BlockPos> route = new ArrayList<>();
        List<Wall> walls = new ArrayList<>();
        for (int stretch = 0; stretch < stretches; stretch++) {
            boolean goesSouth = stretch % 2 == 0;
            double fromX = startX + stretch * stepX;
            double fromZ = goesSouth ? startZ : startZ + stepZ;
            int places = Mth.ceil(length);
            for (int i = 0; i <= places; i++) {
                double share = (double) i / places;
                double z = fromZ + (goesSouth ? 1 : -1) * stepZ * share;
                addPlace(route, body, fromX + stepX * share, z);
            }
            if (stretch > 0) {
                walls.add(bendWall(fromX, fromZ, goesSouth, clearance, Mth.ceil(stepZ)));
            }
        }
        return new Stage(
                "five_bends",
                body,
                feet(startX, startZ),
                route.getLast(),
                List.copyOf(route),
                new Built(List.copyOf(walls), null),
                (limits, speed) ->
                        MoveMetrics.Feasible.alongEqualBends(
                                limits, speed, degrees, stretches, length));
    }

    /** Returns the wall across the inside of a bend, from the clearance on. */
    private static Wall bendWall(
            double bendX, double bendZ, boolean goesSouth, int clearance, int blocks) {
        int x = Mth.floor(bendX);
        int side = goesSouth ? 1 : -1;
        int near = Mth.floor(bendZ) + side * clearance;
        int far = near + side * blocks;
        return new Wall(x, Math.min(near, far), x, Math.max(near, far));
    }

    /** Adds the path place whose middle is nearest to a point, once. */
    private static void addPlace(List<BlockPos> route, Body body, double x, double z) {
        double half = body.cells() / 2.0;
        BlockPos place = cell((int) Math.round(x - half), (int) Math.round(z - half));
        if (route.isEmpty() || !route.getLast().equals(place)) {
            route.add(place);
        }
    }

    /** A lane as wide as the body needs, 16 long, between two walls across the whole strip. */
    private static Stage narrowLane(Body body) {
        int first = 20;
        int last = 35;
        int north = MIDDLE - 1;
        int south = MIDDLE + body.cells();
        int from = 8;
        int to = 48;
        List<Wall> walls =
                List.of(
                        new Wall(first, 0, first, north),
                        new Wall(last, 0, last, north),
                        new Wall(first, north, last, north),
                        new Wall(first, south, last, south),
                        new Wall(first, south, first, STRIP_BLOCKS - 1),
                        new Wall(last, south, last, STRIP_BLOCKS - 1));
        return new Stage(
                "narrow_lane",
                body,
                feet(body.middle(from), body.middle(MIDDLE)),
                cell(to, MIDDLE),
                List.of(),
                new Built(walls, null),
                (limits, speed) -> MoveMetrics.Feasible.alongBends(limits, speed, 0, to - from));
    }

    private static List<Stage> corners(Body body, Verdict verdict) {
        return Corners.ALL.stream()
                .filter(corner -> corner.verdict() == verdict && corner.body().equals(body.name()))
                .map(corner -> cornerStage(body, corner))
                .toList();
    }

    /**
     * Builds a corner from its record. Both ends of the lane are closed, so no other way leads to
     * the goal. Only a lane that is narrower than the body is open at its start, and the animal
     * stands before it.
     */
    private static Stage cornerStage(Body body, Corner corner) {
        // The straight way before the turn and behind it, in blocks (a guess).
        int before = 8;
        int behind = 10;
        boolean isOpen = corner.verdict() == Verdict.NO_ENTRY;
        int mouth = isOpen ? 12 : 0;
        int width = corner.width();
        // The columns and rows of the walls; the lanes lie between them.
        int north = 2;
        int inner = north + 1 + width;
        int outerX = mouth + Mth.ceil(1 + body.width() + before + corner.bendBefore());
        int innerX = outerX - width - 1;
        double turn = corner.bendBefore() - width + corner.endAcross();
        double startZ = north + 1 + corner.startAcross();
        int goalZ = Mth.floor(startZ + turn + behind);
        int end = goalZ + body.cells() + 1;
        int goalAcross =
                Math.clamp(
                        Math.round(corner.endAcross() - body.cells() / 2.0),
                        0,
                        Math.max(0, width - body.cells()));
        List<Wall> walls = new ArrayList<>();
        walls.add(new Wall(mouth, north, outerX, north));
        walls.add(new Wall(outerX, north, outerX, end));
        walls.add(new Wall(mouth, inner, innerX, inner));
        walls.add(new Wall(innerX, inner, innerX, end));
        walls.add(new Wall(innerX, end, outerX, end));
        if (!isOpen) {
            walls.add(new Wall(mouth, north, mouth, inner));
        }
        return new Stage(
                "corner_" + width + "_wide_" + corner.verdict().name().toLowerCase(Locale.ROOT),
                body,
                feet(isOpen ? mouth / 2.0 : outerX - corner.bendBefore() - before, startZ),
                cell(innerX + 1 + goalAcross, goalZ),
                List.of(),
                new Built(List.copyOf(walls), corner),
                (limits, speed) ->
                        MoveMetrics.Feasible.alongBends(limits, speed, 90, before, behind));
    }

    // The walks.

    /** The walks of one test, dealt out to the strips of the field. */
    private static final class Board {
        private final GameTestHelper helper;
        private final Deque<Run> waiting = new ArrayDeque<>();
        private final @Nullable Run[] strips = new Run[STRIPS];

        Board(GameTestHelper helper, List<Stage> stages) {
            this.helper = helper;
            for (Stage stage : stages) {
                for (Pace pace : Pace.values()) {
                    this.waiting.add(new Run(helper, stage, pace));
                }
            }
        }

        void run() {
            WalkScenes.removeLeftoverDinosaurs(this.helper);
            TestCleanup.atEnd(this.helper, this::clear);
            this.helper.onEachTick(this::tick);
        }

        private void tick() {
            boolean isOver = true;
            for (int strip = 0; strip < STRIPS; strip++) {
                Run run = this.strips[strip];
                if (run != null && run.tick()) {
                    run.clear();
                    run = null;
                } else if (run == null && !this.waiting.isEmpty()) {
                    run = this.waiting.remove();
                    run.build(strip * STRIP_BLOCKS);
                }
                this.strips[strip] = run;
                isOver &= run == null && this.waiting.isEmpty();
            }
            if (isOver) {
                this.helper.succeed();
            }
        }

        private void clear() {
            for (Run run : this.strips) {
                if (run != null) {
                    run.clear();
                }
            }
        }
    }

    /** One walk: it is built, stands for some ticks, is sent off and is measured. */
    private static final class Run {
        private final GameTestHelper helper;
        private final Stage stage;
        private final Pace pace;

        /** The first row of its strip. */
        private int north;

        private int ticks;
        private @Nullable Dinosaur animal;
        private MoveMetrics.Watch watch;
        private MoveMetrics.Feasible feasible;
        private boolean reaches;
        private int idleTicks;

        Run(GameTestHelper helper, Stage stage, Pace pace) {
            this.helper = helper;
            this.stage = stage;
            this.pace = pace;
        }

        void build(int firstRow) {
            this.north = firstRow;
            this.fill(Blocks.STONE);
            Vec3 start = this.stage.start().add(0, 0, firstRow);
            this.animal = spawn(this.helper, this.stage.body(), this.helper.absoluteVec(start));
        }

        void clear() {
            this.fill(Blocks.AIR);
            if (this.animal != null) {
                this.animal.discard();
            }
        }

        private void fill(Block block) {
            for (Wall wall : this.stage.built().walls()) {
                BlockPos from = this.place(cell(wall.fromX(), wall.fromZ()));
                BlockPos to = this.place(cell(wall.toX(), wall.toZ())).above(WALL_BLOCKS - 1);
                BlockPos.betweenClosed(from, to).forEach(pos -> this.helper.setBlock(pos, block));
            }
        }

        /** Returns a place of the strip as one of the test. */
        private BlockPos place(BlockPos ofStrip) {
            return ofStrip.south(this.north);
        }

        /** Returns whether the walk is over. */
        boolean tick() {
            this.ticks++;
            if (this.ticks < LandPathGameTests.STAND_TICKS) {
                return false;
            }
            if (this.ticks == LandPathGameTests.STAND_TICKS) {
                this.assertBuilt();
                this.sendOff();
                return false;
            }
            this.watch.tick();
            MoveMetrics.Walk walk = this.watch.walk();
            this.idleTicks = this.animal.getNavigation().isDone() ? this.idleTicks + 1 : 0;
            String end = null;
            if (this.idleTicks > 0 && walk.isAtGoal(this.stage.body().arrivalBlocks())) {
                end = "arrived";
            } else if (this.idleTicks >= GIVEN_UP_TICKS) {
                end = "given_up";
            } else if (walk.ticks() >= RECORD_FACTOR * this.deadline()) {
                end = "on_its_way";
            }
            if (end == null) {
                return false;
            }
            walk.endOrder(end.equals("arrived"));
            this.log(end);
            return true;
        }

        private int deadline() {
            return this.feasible.ticks() + WAIT_TICKS;
        }

        private void sendOff() {
            CurveStep.Limits limits = limits(this.stage.body(), this.animal);
            double speed = this.pace.speed(this.animal);
            this.feasible = this.stage.plan().of(limits, speed);
            this.helper.assertTrue(this.feasible != null, this.name() + " has no feasible way");
            BlockPos goal = this.helper.absolutePos(this.place(this.stage.goal()));
            this.animal.getNavigation().setRequiredPathLength(PATH_BLOCKS);
            Path path =
                    this.stage.route().isEmpty()
                            ? this.animal.getNavigation().createPath(goal, 0)
                            : this.givenPath(goal);
            this.reaches = path != null && path.canReach();
            this.watch = new MoveMetrics.Watch(this.animal);
            Body body = this.stage.body();
            this.watch
                    .walk()
                    .order(
                            body.middle(goal.getX()),
                            body.middle(goal.getZ()),
                            Pace.WALK.speed(this.animal),
                            Mth.ceil(speed / limits.speedUp()),
                            Mth.ceil(speed / limits.brake()));
            this.animal.getNavigation().moveTo(path, this.pace.modifier(this.animal));
        }

        private Path givenPath(BlockPos goal) {
            List<Node> nodes = new ArrayList<>();
            for (BlockPos place : this.stage.route()) {
                BlockPos pos = this.helper.absolutePos(this.place(place));
                Node node = new Node(pos.getX(), pos.getY(), pos.getZ());
                node.type = PathType.WALKABLE;
                nodes.add(node);
            }
            return new Path(nodes, goal, true);
        }

        // The fixture.

        /** Fails when the body, its place or its lane is not what the tables say. */
        private void assertBuilt() {
            Body body = this.stage.body();
            this.assertNear(this.animal.getBbWidth(), body.width(), "the width");
            this.assertNear(this.animal.turnRadiusBlocks(), body.radius(), "the circle");
            Vec3 place = this.helper.relativeVec(this.animal.position());
            this.assertNear(place.x, this.stage.start().x, "its start x");
            this.assertNear(place.z, this.north + this.stage.start().z, "its start z");
            this.assertNear(Mth.wrapDegrees(this.animal.getYRot() - EAST), 0, "its heading");
            Corner corner = this.stage.built().corner();
            if (corner != null) {
                Wall outer = this.stage.built().walls().get(1);
                int inFirst = outer.fromX() - corner.width() - 2;
                int inSecond = outer.toZ() - 1;
                this.assertLane(cell(inFirst, outer.fromZ() + 1), cell(0, 1), corner.width());
                this.assertLane(cell(outer.fromX() - 1, inSecond), cell(-1, 0), corner.width());
            }
        }

        /** Counts the free blocks from one wall of a lane to the other. */
        private void assertLane(BlockPos first, BlockPos step, int width) {
            BlockPos pos = this.place(first);
            int free = 0;
            while (free <= width && this.helper.getBlockState(pos).isAir()) {
                free++;
                pos = pos.offset(step.getX(), 0, step.getZ());
            }
            this.helper.assertTrue(
                    free == width, this.name() + ": the lane is " + free + ", not " + width);
        }

        private void assertNear(double value, double wanted, String what) {
            this.helper.assertTrue(
                    Math.abs(value - wanted) <= BUILT_TOLERANCE,
                    this.name() + ": " + what + " is " + value + ", not " + wanted);
        }

        // The record.

        private String name() {
            return this.stage.name() + " of " + this.stage.body().name() + " at " + this.pace;
        }

        private void log(String end) {
            MoveMetrics.Walk walk = this.watch.walk();
            String line =
                    String.format(
                            Locale.ROOT,
                            "{\"scene\":\"%s\",\"body\":\"%s\",\"pace\":\"%s\",\"end\":\"%s\","
                                    + "\"path_reaches\":%b,\"ticks\":%d,\"deadline\":%d,"
                                    + "\"blocks_to_goal\":%.2f,\"walked\":%.2f,"
                                    + "\"standing_turn_ticks\":%d,\"standing_body_turn_ticks\":%d,"
                                    + "\"stop_ticks\":%d,\"passes\":%d,\"turned\":%.1f,"
                                    + "\"turn_need\":%.1f,\"turn_beyond_need\":%.1f,"
                                    + "\"side_changes\":%d,"
                                    + "\"diameter\":%.2f}",
                            this.stage.name(),
                            this.stage.body().name(),
                            this.pace.name().toLowerCase(Locale.ROOT),
                            end,
                            this.reaches,
                            walk.ticks(),
                            this.deadline(),
                            walk.goalDistance(),
                            walk.walkedBlocks(),
                            walk.standingTurnTicks(),
                            walk.standingBodyTurnTicks(),
                            walk.stopTicks(),
                            walk.passes(),
                            walk.turnedDegrees(),
                            this.feasible.turnDegrees(),
                            walk.turnBeyond(this.feasible.turnDegrees()),
                            walk.sideChanges(),
                            walk.diameter());
            Constants.LOG.info("{} {}", LOG_PREFIX, line);
        }
    }

    // The animals.

    /** Makes a female of a body with no behaviours and full needs, which looks to higher x. */
    static Dinosaur spawn(GameTestHelper helper, Body body, Vec3 at) {
        EntityType<? extends Dinosaur> type = body.species().type();
        Dinosaur animal = GrowthGameTests.create(helper, type);
        animal.snapTo(at.x, at.y, at.z, EAST, 0);
        animal.setYBodyRot(EAST);
        animal.setYHeadRot(EAST);
        DinoData genome = DefaultBase.cleanGenome(type);
        genome.setGeneValue(GeneInit.GENDER.get(), 1);
        genome.setGeneValue(GeneInit.SPEED.get(), body.genePercent());
        genome.setGeneValue(GeneInit.AGILITY.get(), body.genePercent());
        if (body.isYoung()) {
            growToSize(animal, genome, body.size());
        } else {
            genome.setGeneValue(GeneInit.SIZE.get(), (body.size() - 1) * 100);
            animal.prepareSpawn(genome, 1);
        }
        helper.getLevel().addFreshEntity(animal);
        animal.removeFreeWill();
        return animal;
    }

    /** Gives an animal the age at which it has a size: halves the span of the age 20 times. */
    private static void growToSize(Dinosaur animal, DinoData genome, double size) {
        double young = 0;
        double old = 1;
        for (int i = 0; i < 20; i++) {
            double age = (young + old) / 2;
            animal.prepareSpawn(genome, age);
            if (BodyMass.sizeRatio(animal) < size) {
                young = age;
            } else {
                old = age;
            }
        }
    }

    /** Returns a record with another smallest circle, in blocks. */
    private static SpeciesData withCircle(SpeciesData data, double radius) {
        SpeciesData.Movement old = data.movement();
        SpeciesData.Movement changed =
                new SpeciesData.Movement(
                        old.walkSpeed(),
                        old.runSpeed(),
                        old.walkToRunSwitchSpeed(),
                        old.turnRateDegPerTick(),
                        old.hatchlingTurnRateDegPerTick(),
                        old.twoBlockJump(),
                        radius,
                        old.walkTurnRadiusBlocks(),
                        old.adultStepHeightBlocks(),
                        old.pathNodeCap(),
                        old.leaves(),
                        old.breaksLogsOnCharge(),
                        old.pace(),
                        old.heights(),
                        old.gait(),
                        old.options());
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
                changed,
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }
}
