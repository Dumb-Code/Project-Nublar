package net.dumbcode.projectnublar.gametest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GroundSpeed;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The measuring test of F2.2: each body walks each scene at each pace, and each walk writes one log
 * line that starts with {@value #LOG_PREFIX}. It fails when a fixture is not built as its record
 * says, and when a walk does not hold the mark of its scene ({@link Mark}). {@link Misses} names
 * the walks that do not hold theirs today: they are only recorded.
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

    /**
     * An animal that stands may look so long for its way through the wood (a guess): that is the
     * time before it sets off, and no stop on its way. A small body tests its way in shorter parts,
     * so its look takes longer. The number is the same for all species.
     */
    private static final int FIRST_LOOK_TICKS = 2;

    /** A walk is watched for so many deadlines, so that the record shows how late it comes. */
    private static final int RECORD_FACTOR = 2;

    /** From here a walk over ground that is not level goes so far on, and so far to the side. */
    private static final int OVER_FROM = 6;

    private static final int OVER_BLOCKS = 48;
    private static final int OVER_ASIDE = 6;

    /**
     * The most that a body turns on such a walk, in degrees: into one diagonal stretch of its path
     * and out of it again, by 45 each. A loop has 360.
     */
    private static final double MOST_TURNED = 90;

    /** Onto its ring round the prey a hunter turns by less than one whole circle, in degrees. */
    private static final double MOST_HUNT_TURN = 360;

    /** The end of a walk at its goal. */
    private static final String ARRIVED = "arrived";

    /** The end of a hunt: the animal stands where it can bite its prey, beside its goal. */
    private static final String ON_ITS_RING = "on_its_ring";

    /** A turn round in open ground is at most so many smallest circles wide (check 2). */
    private static final double MOST_CIRCLE = 1.3;

    /** The rounding of a synced size and a box, in blocks. */
    private static final double BUILT_TOLERANCE = 0.02;

    private WalkMeasureGameTests() {
        throw new AssertionError("No WalkMeasureGameTests instances");
    }

    // The tests, one per scene.

    /** Scene (a): 40 blocks straight ahead. */
    public static void eachBodyWalksFortyBlocksStraight(GameTestHelper helper) {
        measure(helper, body -> List.of(straight(body)), Mark.COMES);
    }

    /** Scene (b): a square corner in the narrowest lane that passes, and in one a block wider. */
    public static void eachBodyWalksThroughItsPassingCorners(GameTestHelper helper) {
        measure(helper, body -> corners(body, Verdict.PASSES), Mark.IN_TIME);
    }

    /**
     * Scene (b): a corner whose lane is narrower than the movement box. With a mark: {@link
     * Mark#ENDS}.
     */
    public static void eachBodyStandsBeforeACornerThatIsNarrowerThanItsBox(GameTestHelper helper) {
        measure(helper, body -> corners(body, Verdict.NO_ENTRY), Mark.ENDS);
    }

    /**
     * Scene (b): a lane that lets the box in, with a corner that no smallest circle gets round.
     * With a mark: {@link Mark#ENDS}.
     */
    public static void eachBodyComesToACornerThatItCannotTurnIn(GameTestHelper helper) {
        measure(helper, body -> corners(body, Verdict.NO_TURN), Mark.ENDS);
    }

    /**
     * Scene (c): five bends of 60 degrees in open ground. It logs why each way of the Brachiosaurus
     * was refused.
     */
    public static void eachBodyWalksFiveBends(GameTestHelper helper) {
        measure(helper, body -> List.of(fiveBends(body)), Mark.IN_TIME);
    }

    /** Scene (d): a goal 10 blocks behind, one 4 beside and one 1.5 beside. */
    public static void eachBodyWalksToAGoalBehindAndBesideIt(GameTestHelper helper) {
        measure(helper, WalkMeasureGameTests::nearGoals, Mark.TO_PLACE);
    }

    /** Scene (e): a turn round in open ground, to a goal far behind. */
    public static void eachBodyTurnsRoundInOpenGround(GameTestHelper helper) {
        measure(helper, body -> List.of(turnRound(body)), Mark.ON_ITS_CIRCLE);
    }

    /** Scene (f): straight through a lane that is too narrow to turn in. */
    public static void eachBodyWalksThroughALaneThatIsTooNarrowToTurnIn(GameTestHelper helper) {
        measure(helper, body -> List.of(narrowLane(body)), Mark.NONE);
    }

    /**
     * A wood, with a mark of its own (design, check 10): each adult arrives and stops nowhere on
     * its way, and none turns where it stands. Each walk is alone in its strip and has its path at
     * the start, so it waits for no path and for no other animal.
     */
    public static void eachSpeciesWalksThroughAWoodWithNoStop(GameTestHelper helper) {
        walkOver(helper, WalkMeasureGameTests::wood, Mark.ARRIVES);
    }

    /**
     * As {@link #eachSpeciesWalksThroughAWoodWithNoStop}, over a hill of three terraces. Their
     * edges lie at a slant to the way, and the goal is on the other side, a little beside it. None
     * walks a loop.
     */
    public static void eachSpeciesWalksOverAHillWithNoStop(GameTestHelper helper) {
        walkOver(helper, WalkMeasureGameTests::hill, Mark.NO_LOOP);
    }

    /** As {@link #eachSpeciesWalksOverAHillWithNoStop}, up five stairs and down again. */
    public static void eachSpeciesWalksUpAndDownStairsWithNoStop(GameTestHelper helper) {
        walkOver(helper, WalkMeasureGameTests::stairs, Mark.NO_LOOP);
    }

    /** As {@link #eachSpeciesWalksOverAHillWithNoStop}, up and down in steps of half a block. */
    public static void eachSpeciesWalksOverSlabsWithNoStop(GameTestHelper helper) {
        walkOver(helper, WalkMeasureGameTests::slabs, Mark.NO_LOOP);
    }

    private static void walkOver(GameTestHelper helper, Function<Body, Stage> scene, Mark mark) {
        Board board = new Board(helper);
        board.add(Bodies.ALL.stream().filter(body -> body.size() == 1).map(scene).toList(), mark);
        board.run();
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
        Board board = new Board(helper);
        board.add(List.of(straight(body)), Mark.COMES);
        for (Verdict verdict : Verdict.values()) {
            board.add(corners(body, verdict), Mark.IN_TIME);
        }
        board.add(List.of(fiveBends(body)), Mark.IN_TIME);
        board.add(nearGoals(body), Mark.TO_PLACE);
        board.add(List.of(turnRound(body)), Mark.ON_ITS_CIRCLE);
        board.add(List.of(narrowLane(body)), Mark.NONE);
        board.run();
    }

    /**
     * Something happens to a Velociraptor on its way (design, check 13): a push, a fence before it,
     * a pit before it, a gate that closes. Its order goes on by another way and arrives, or it ends
     * in "no way", as behind the closed gate: there is no other way. It never turns where it
     * stands.
     */
    public static void afterEachInterventionItFindsAnotherWayOrHasNoWay(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Body body =
                Bodies.ALL.stream()
                        .filter(one -> one.name().equals("velociraptor"))
                        .findFirst()
                        .orElseThrow();
        GameTestSequence sequence = helper.startSequence();
        for (Intervention intervention : Intervention.values()) {
            Dinosaur[] animal = new Dinosaur[1];
            MoveMetrics.Watch[] watch = new MoveMetrics.Watch[1];
            sequence.thenExecute(
                            () -> {
                                intervention.prepare(helper);
                                Vec3 start = helper.absoluteVec(feet(6.5, MIDDLE + 0.5));
                                animal[0] = spawn(helper, body, start);
                                watch[0] = new MoveMetrics.Watch(animal[0]);
                            })
                    .thenIdle(LandPathGameTests.STAND_TICKS)
                    .thenExecute(() -> wish(animal[0], helper.absolutePos(cell(30, MIDDLE)), 1))
                    .thenWaitUntil(() -> {
                        watch[0].tick();
                        double x = helper.relativeVec(animal[0].position()).x;
                        helper.assertTrue(x > 13, intervention + ": it is only at x " + x);
                    })
                    .thenExecute(() -> intervention.happen(helper, animal[0]))
                    .thenWaitUntil(() -> {
                        watch[0].tick();
                        Answer answer = animal[0].orderProgress().answer();
                        helper.assertTrue(
                                answer == intervention.end(),
                                intervention
                                        + ": "
                                        + answer
                                        + " at "
                                        + helper.relativeVec(animal[0].position()));
                    })
                    .thenExecute(() -> {
                        MoveMetrics.Walk walk = watch[0].walk();
                        helper.assertValueEqual(
                                walk.standingTurnTicks() + walk.standingBodyTurnTicks(),
                                0,
                                intervention + ": the ticks in which it turned and stood");
                        animal[0].discard();
                        intervention.clear(helper);
                    })
                    .thenIdle(2);
        }
        sequence.thenSucceed();
    }

    /** Gives an animal with no behaviours a goal and its first path to it. */
    private static void wish(Dinosaur animal, BlockPos goal, double modifier) {
        BrainUtil.setMemory(
                animal, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, (float) modifier, 0));
        animal.getNavigation().moveTo(animal.getNavigation().createPath(goal, 0), modifier);
    }

    /** What happens to an animal in the middle of its walk along the middle row. */
    private enum Intervention {
        PUSH(Answer.ARRIVED) {
            @Override
            void happen(GameTestHelper helper, Dinosaur animal) {
                animal.setDeltaMovement(0, 0.2, 0.8);
            }
        },
        FENCE(Answer.ARRIVED) {
            @Override
            void happen(GameTestHelper helper, Dinosaur animal) {
                fill(helper, 17, 17, MIDDLE - 5, MIDDLE + 5, FLOOR_Y, Blocks.OAK_FENCE);
                fill(helper, 17, 17, MIDDLE - 5, MIDDLE + 5, FLOOR_Y + 1, Blocks.OAK_FENCE);
            }
        },
        PIT(Answer.ARRIVED) {
            @Override
            void happen(GameTestHelper helper, Dinosaur animal) {
                for (int y = FLOOR_Y - 1; y > FLOOR_Y - 5; y--) {
                    fill(helper, 17, 21, MIDDLE - 5, MIDDLE + 5, y, Blocks.AIR);
                }
            }
        },
        GATE(Answer.NO_WAY) {
            private static final BlockPos PLACE = new BlockPos(18, FLOOR_Y, MIDDLE);

            @Override
            void prepare(GameTestHelper helper) {
                for (int y = FLOOR_Y; y < FLOOR_Y + WALL_BLOCKS; y++) {
                    fill(helper, 2, 34, MIDDLE - 4, MIDDLE - 4, y, Blocks.STONE);
                    fill(helper, 2, 34, MIDDLE + 4, MIDDLE + 4, y, Blocks.STONE);
                    fill(helper, 2, 2, MIDDLE - 4, MIDDLE + 4, y, Blocks.STONE);
                    fill(helper, 34, 34, MIDDLE - 4, MIDDLE + 4, y, Blocks.STONE);
                    fill(helper, 18, 18, MIDDLE - 4, MIDDLE + 4, y, Blocks.STONE);
                }
                fill(helper, 18, 18, MIDDLE, MIDDLE, FLOOR_Y + 1, Blocks.AIR);
                this.setGate(helper, true);
            }

            @Override
            void happen(GameTestHelper helper, Dinosaur animal) {
                this.setGate(helper, false);
                fill(helper, 18, 18, MIDDLE, MIDDLE, FLOOR_Y + 1, Blocks.STONE);
            }

            private void setGate(GameTestHelper helper, boolean isOpen) {
                BlockState gate =
                        Blocks.OAK_FENCE_GATE
                                .defaultBlockState()
                                .setValue(FenceGateBlock.FACING, Direction.EAST)
                                .setValue(FenceGateBlock.OPEN, isOpen);
                helper.setBlock(PLACE, gate);
            }
        };

        private final Answer end;

        Intervention(Answer end) {
            this.end = end;
        }

        Answer end() {
            return this.end;
        }

        void prepare(GameTestHelper helper) {}

        abstract void happen(GameTestHelper helper, Dinosaur animal);

        void clear(GameTestHelper helper) {
            fill(helper, 17, 21, MIDDLE - 5, MIDDLE + 5, FLOOR_Y - 1, Blocks.STONE);
            for (int y = FLOOR_Y; y < FLOOR_Y + WALL_BLOCKS; y++) {
                fill(helper, 2, 34, MIDDLE - 5, MIDDLE + 5, y, Blocks.AIR);
            }
        }

        private static void fill(
                GameTestHelper helper, int fromX, int toX, int fromZ, int toZ, int y, Block block) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(fromX, y, fromZ), new BlockPos(toX, y, toZ))) {
                helper.setBlock(pos, block);
            }
        }
    }

    private static void measure(
            GameTestHelper helper, Function<Body, List<Stage>> scene, Mark mark) {
        List<Stage> stages = new ArrayList<>();
        Bodies.ALL.forEach(body -> stages.addAll(scene.apply(body)));
        helper.assertFalse(stages.isEmpty(), "no body can walk this scene");
        Board board = new Board(helper);
        board.add(stages, mark);
        board.run();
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
                case "parasaurolophus" -> EntityInit.PARASAUROLOPHUS.get();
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

        /** Returns the paces at which it is measured. */
        List<Pace> paces() {
            return this.species == Bodies.PARASAUROLOPHUS
                    ? List.of(Pace.AMBLE, Pace.STROLL, Pace.TOP)
                    : List.of(Pace.values());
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

        /**
         * It came after F2.2 began, so it has no walk and no run of before that. It is measured as
         * an adult.
         */
        private static final Species PARASAUROLOPHUS =
                new Species("parasaurolophus", 1.63, 3.5, 5, 2.7, 3.8);

        /**
         * Each other species as an adult, as a young of half the size, and with its strongest edit.
         */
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
            bodies.add(new Body(PARASAUROLOPHUS.id(), PARASAUROLOPHUS, 1, 0, false));
            return List.copyOf(bodies);
        }
    }

    /**
     * The paces of each walk: the approved ones (amble, stroll, top), each with its wish, and the
     * walk and the run of before F2.2. Only the run is a sprint, and so a hunt.
     */
    enum Pace {
        AMBLE {
            @Override
            double modifier(Dinosaur animal) {
                return animal.paceModifier(0);
            }
        },
        STROLL {
            @Override
            double modifier(Dinosaur animal) {
                return animal.paceModifier(Dinosaur.STROLL);
            }
        },
        TOP {
            @Override
            double modifier(Dinosaur animal) {
                return animal.paceModifier(1);
            }
        },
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
                        Corner.passes("brachiosaurus", 5, 1.7, 3.2, 9.04),
                        Corner.passes("brachiosaurus", 6, 2.2, 3.7, 9.54),
                        Corner.noTurn("brachiosaurus", 3, 8.74),
                        Corner.noEntry("brachiosaurus", 2, 8.24),
                        Corner.passes("brachiosaurus_young", 3, 1.1, 1.9, 4.72),
                        Corner.passes("brachiosaurus_young", 4, 1.6, 2.4, 5.22),
                        Corner.noTurn("brachiosaurus_young", 2, 4.62),
                        Corner.noEntry("brachiosaurus_young", 1, 4.12),
                        Corner.passes("brachiosaurus_strong", 7, 2.5, 4.5, 11.91),
                        Corner.passes("brachiosaurus_strong", 8, 3.0, 5.0, 12.41),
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
                        Corner.passes("parasaurolophus", 4, 1.4, 2.2, 6.02),
                        Corner.passes("parasaurolophus", 5, 1.9, 2.7, 6.52),
                        Corner.noTurn("parasaurolophus", 2, 5.22),
                        Corner.noEntry("parasaurolophus", 1, 4.72),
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
    static CurveStep.Limits limits(Body body, Dinosaur animal) {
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

    /** A block of the ground of a scene, which the animal walks on. */
    private record Ground(BlockPos pos, BlockState state) {}

    /**
     * What a scene builds.
     *
     * @param corner the record of the corner, or null for a scene with none
     */
    private record Built(List<Wall> walls, @Nullable Corner corner, List<Ground> ground) {
        private static final Built NOTHING = new Built(List.of(), null);

        Built(List<Wall> walls, @Nullable Corner corner) {
            this(walls, corner, List.of());
        }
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
        // The body turns inside the bend, by about a sixth of the radius (a guess: a fifth). With a
        // wall one block beside the path a step from block to block would cut its corner.
        int clearance = Math.max(2, Mth.ceil(body.width() / 2 + body.radius() / 5 + 0.5));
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
                BENDS,
                body,
                feet(startX, startZ),
                route.getLast(),
                List.copyOf(route),
                new Built(List.copyOf(walls), null),
                (limits, speed) ->
                        MoveMetrics.Feasible.alongEqualBends(
                                limits, speed, degrees, stretches, length));
    }

    /** The name of scene (c) in the log. */
    private static final String BENDS = "five_bends";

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

    /**
     * Trunks with 9 free blocks between them (a guess), in lines that stand half a gap beside each
     * other. The first one stands right in the way.
     */
    private static Stage wood(Body body) {
        int from = 6;
        int to = 46;
        List<Wall> trunks = new ArrayList<>();
        for (int line = 0; line < 3; line++) {
            int x = 18 + 10 * line;
            for (int z = line % 2 == 0 ? MIDDLE % 10 : MIDDLE % 5; z < STRIP_BLOCKS; z += 10) {
                trunks.add(new Wall(x, z, x, z));
            }
        }
        return new Stage(
                "wood",
                body,
                feet(body.middle(from), MIDDLE + 0.5),
                cell(to, MIDDLE),
                List.of(),
                new Built(List.copyOf(trunks), null),
                (limits, speed) -> MoveMetrics.Feasible.alongBends(limits, speed, 0, to - from));
    }

    /** Each terrace is one block high and four wide, and its edge goes two blocks on per three. */
    private static Stage hill(Body body) {
        List<Ground> ground = new ArrayList<>();
        for (int x = 16; x < 48; x++) {
            for (int z = 0; z < STRIP_BLOCKS; z++) {
                int slant = 2 * (z - MIDDLE) / 3;
                int up = Math.floorDiv(x - 26 - slant, 4) + 1;
                int down = Math.floorDiv(45 - x + slant, 4) + 1;
                int height = Math.clamp(Math.min(up, down), 0, 3);
                for (int y = 0; y < height; y++) {
                    ground.add(new Ground(cell(x, z).above(y), Blocks.STONE.defaultBlockState()));
                }
            }
        }
        return over("hill", body, List.of(), ground);
    }

    /** The stairs go over the whole strip, with ten blocks of level ground at the top. */
    private static Stage stairs(Body body) {
        int steps = 5;
        List<Ground> ground = new ArrayList<>();
        for (int x = 18; x < 38; x++) {
            int up = x - 18;
            int down = 37 - x;
            int height = Math.min(Math.min(up, down), steps - 1);
            BlockState stair =
                    Blocks.STONE_STAIRS
                            .defaultBlockState()
                            .setValue(
                                    BlockStateProperties.HORIZONTAL_FACING,
                                    up < down ? Direction.EAST : Direction.WEST);
            boolean isStep = Math.min(up, down) < steps;
            for (int z = 0; z < STRIP_BLOCKS; z++) {
                for (int y = 0; y < height; y++) {
                    ground.add(new Ground(cell(x, z).above(y), Blocks.STONE.defaultBlockState()));
                }
                BlockState top = isStep ? stair : Blocks.STONE.defaultBlockState();
                ground.add(new Ground(cell(x, z).above(height), top));
            }
        }
        // The search of the widest body looks at its 200 places before it is over the stairs.
        List<BlockPos> route = body.cells() < 3 ? List.of() : routeOverStairs(body, steps);
        return over("stairs", body, route, ground);
    }

    /** A way straight up the stairs, and on their top over to the row of the goal. */
    private static List<BlockPos> routeOverStairs(Body body, int steps) {
        List<BlockPos> route = new ArrayList<>();
        for (int x = OVER_FROM; x <= OVER_FROM + OVER_BLOCKS; x++) {
            int highest = 0;
            for (int column = x; column < x + body.cells(); column++) {
                highest = Math.max(highest, Math.min(Math.min(column - 17, 38 - column), steps));
            }
            int aside = Math.clamp(x - 24, 0, OVER_ASIDE);
            route.add(cell(x, MIDDLE + aside).above(highest));
        }
        return List.copyOf(route);
    }

    /** Slabs and blocks in turn, each two blocks long, up to three blocks high and down again. */
    private static Stage slabs(Body body) {
        List<Ground> ground = new ArrayList<>();
        for (int x = 16; x < 42; x++) {
            int halves = Math.min(Math.min((x - 16) / 2, (41 - x) / 2) + 1, 6);
            for (int z = 0; z < STRIP_BLOCKS; z++) {
                for (int y = 0; y < halves / 2; y++) {
                    ground.add(new Ground(cell(x, z).above(y), Blocks.STONE.defaultBlockState()));
                }
                if (halves % 2 == 1) {
                    BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
                    ground.add(new Ground(cell(x, z).above(halves / 2), slab));
                }
            }
        }
        return over("slabs", body, List.of(), ground);
    }

    /**
     * A walk over ground that is not level, to a goal a little beside it.
     *
     * @param route the path places of a given path; empty: the animal searches one
     */
    private static Stage over(String name, Body body, List<BlockPos> route, List<Ground> ground) {
        return new Stage(
                name,
                body,
                feet(body.middle(OVER_FROM), body.middle(MIDDLE)),
                cell(OVER_FROM + OVER_BLOCKS, MIDDLE + OVER_ASIDE),
                route,
                new Built(List.of(), null, List.copyOf(ground)),
                (limits, speed) -> MoveMetrics.Feasible.alongBends(limits, speed, 0, OVER_BLOCKS));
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

    private static String walkName(String scene, String body, Pace pace) {
        return scene + " of " + body + " at " + pace;
    }

    /**
     * What a walk has to do besides being recorded. With each mark but the first one it never turns
     * where it stands.
     */
    private enum Mark {
        /** Nothing. */
        NONE,
        /**
         * It turns in at most {@link #MOST_CIRCLE} of the width of its smallest circle (check 2).
         */
        ON_ITS_CIRCLE,
        /** It arrives. */
        COMES,
        /** It arrives inside its deadline and stops nowhere on its way (checks 5, 6 and 8). */
        IN_TIME,
        /**
         * It arrives inside its deadline, turns by no more than {@link
         * MoveMetrics.Feasible#mostTurn}, passes the goal at most once and changes the side of its
         * turn at most once (check 9). A hunt can end on its ring round the prey: inside the same
         * deadline, and with no whole circle.
         */
        TO_PLACE,
        /** It arrives and stops nowhere on its way. */
        ARRIVES,
        /** As {@link #ARRIVES}, and it turns by no more than {@link #MOST_TURNED}. */
        NO_LOOP,
        /** It arrives by another way or ends in "no way". */
        ENDS
    }

    /**
     * The walks that do not hold their mark today, below the cause: the scene, the pace, the body,
     * and what the walk did when it was measured, as {@link Miss} names it. None may do worse, turn
     * where it stands or go backward twice for one turn. A walk that holds its mark again fails the
     * test, and leaves this list. Each run lies elsewhere in the world, so a walk can hold its mark
     * in some runs only: it has {@link #VARIES} at the end of its line, and may do both.
     */
    private static final class Misses {
        private static final String TABLE =
                """
                # It swings out before a bend and so walks some blocks more than its deadline
                # allows, or it waits for its next curve. The gallimimus at TOP makes steps longer
                # than the parts in which a step is tested: a wall takes a part of one, it stands,
                # and goes back.
                five_bends AMBLE brachiosaurus arrived 3195 0 794
                five_bends AMBLE brachiosaurus_strong arrived 3109 0 370
                five_bends AMBLE brachiosaurus_young arrived 1576 0 272
                five_bends AMBLE dilophosaurus arrived 381 0 263
                five_bends AMBLE dilophosaurus_strong arrived 413 0 258
                five_bends AMBLE gallimimus arrived 644 0 273
                five_bends AMBLE gallimimus_strong arrived 707 0 252
                five_bends AMBLE gallimimus_young arrived 757 1 294
                five_bends AMBLE made_up arrived 1392 0 292
                five_bends AMBLE parasaurolophus arrived 518 0 451
                five_bends AMBLE triceratops_strong arrived 1912 0 464
                five_bends AMBLE tyrannosaurus_rex_strong arrived 720 0 468
                five_bends AMBLE tyrannosaurus_rex_young arrived 423 0 262
                five_bends AMBLE velociraptor arrived 640 0 239
                five_bends AMBLE velociraptor_young arrived 736 1 235
                five_bends STROLL brachiosaurus arrived 1650 0 804
                five_bends STROLL brachiosaurus_strong arrived 1517 0 611
                five_bends STROLL brachiosaurus_young arrived 798 0 272
                five_bends STROLL dilophosaurus_strong arrived 253 0 251 varies
                five_bends STROLL gallimimus arrived 247 0 278
                five_bends STROLL gallimimus_young arrived 282 2 289
                five_bends STROLL made_up arrived 568 0 280
                five_bends STROLL triceratops arrived 1035 0 694
                five_bends STROLL triceratops_strong arrived 803 0 492
                five_bends STROLL triceratops_young arrived 578 0 241
                five_bends STROLL velociraptor_strong arrived 231 3 244
                five_bends WALK brachiosaurus arrived 1741 0 405
                five_bends WALK brachiosaurus_strong arrived 1673 0 616
                five_bends WALK brachiosaurus_young arrived 895 0 280
                five_bends WALK dilophosaurus arrived 329 0 271
                five_bends WALK dilophosaurus_strong arrived 365 0 268
                five_bends WALK gallimimus_young arrived 311 1 278
                five_bends WALK made_up arrived 659 0 278
                five_bends WALK triceratops_strong arrived 937 0 482
                five_bends WALK triceratops_young arrived 671 0 229
                five_bends WALK tyrannosaurus_rex_young arrived 433 0 184
                five_bends WALK velociraptor_young arrived 378 1 200
                five_bends TOP brachiosaurus arrived 952 0 494
                five_bends TOP dilophosaurus_young arrived 183 2 291 varies
                five_bends TOP gallimimus arrived 205 13 263
                five_bends TOP gallimimus_young arrived 134 1 242 varies
                five_bends TOP made_up arrived 601 0 649
                five_bends TOP triceratops_strong arrived 593 0 536
                five_bends TOP tyrannosaurus_rex_strong arrived 385 0 253
                five_bends RUN velociraptor_young arrived 124 2 282 varies
                wood RUN dilophosaurus arrived 138 1 22 varies

                # It is at the end of its curve in the corner before it has the next one.
                corner_1_wide_passes RUN dilophosaurus_young arrived 107 2 91
                corner_1_wide_passes RUN gallimimus_young arrived 82 2 92 varies
                corner_2_wide_passes AMBLE gallimimus_young arrived 440 1 100
                corner_2_wide_passes STROLL gallimimus_young arrived 165 1 101
                corner_2_wide_passes WALK gallimimus_young arrived 187 1 117

                # Its path ends where it stands, 1.5 blocks beside the goal, so it takes no step.
                goal_1.5_beside AMBLE brachiosaurus_young given_up 21 14 0
                goal_1.5_beside AMBLE dilophosaurus_strong given_up 21 12 0
                goal_1.5_beside AMBLE gallimimus_strong given_up 21 18 0
                goal_1.5_beside AMBLE made_up given_up 21 13 0
                goal_1.5_beside STROLL brachiosaurus_young given_up 21 8 0
                goal_1.5_beside STROLL dilophosaurus_strong given_up 21 5 0
                goal_1.5_beside STROLL gallimimus_strong given_up 21 13 0
                goal_1.5_beside STROLL made_up given_up 21 2 0
                goal_1.5_beside WALK brachiosaurus_young given_up 21 9 0
                goal_1.5_beside WALK dilophosaurus_strong given_up 21 10 0
                goal_1.5_beside WALK gallimimus_strong given_up 21 14 0
                goal_1.5_beside WALK made_up given_up 21 5 0
                goal_1.5_beside TOP brachiosaurus_young given_up 21 0 0
                goal_1.5_beside TOP dilophosaurus_strong given_up 21 0 0
                goal_1.5_beside TOP gallimimus_strong given_up 21 0 0
                goal_1.5_beside TOP made_up given_up 21 0 0

                # Its path ends up to half its cells before the goal, and its curve up to half its
                # width beside that: together that is farther than counts as an arrival.
                goal_4_beside AMBLE triceratops_strong given_up 808 20 294
                goal_4_beside AMBLE tyrannosaurus_rex given_up 298 19 294
                goal_4_beside STROLL triceratops_strong given_up 363 20 296
                goal_4_beside STROLL tyrannosaurus_rex given_up 199 20 298
                goal_4_beside WALK triceratops_strong given_up 413 20 295
                goal_4_beside WALK tyrannosaurus_rex given_up 304 20 296
                goal_4_beside TOP brachiosaurus_strong given_up 435 20 331
                goal_4_beside TOP triceratops_strong given_up 267 20 298
                goal_4_beside TOP tyrannosaurus_rex given_up 196 19 298

                # At its top pace the turn rate of a body allows no circle of that width, and it
                # does not slow down for a turn in open ground. The young dilophosaurus is 0.02
                # wider.
                turn_round TOP brachiosaurus arrived 469 0 214
                turn_round TOP brachiosaurus_young arrived 467 0 238
                turn_round TOP dilophosaurus arrived 164 0 234
                turn_round TOP dilophosaurus_strong arrived 146 0 234
                turn_round TOP dilophosaurus_young arrived 165 0 210
                turn_round TOP gallimimus arrived 134 0 248
                turn_round TOP gallimimus_strong arrived 119 0 250
                turn_round TOP gallimimus_young arrived 127 0 215
                turn_round TOP made_up arrived 304 0 255
                turn_round TOP parasaurolophus arrived 302 0 271
                turn_round TOP triceratops arrived 309 0 238
                turn_round TOP triceratops_strong arrived 288 0 217
                turn_round TOP triceratops_young arrived 307 0 226
                turn_round TOP tyrannosaurus_rex arrived 208 0 220
                turn_round TOP tyrannosaurus_rex_young arrived 199 0 230
                turn_round TOP velociraptor arrived 117 0 213
                turn_round TOP velociraptor_young arrived 125 0 198
                turn_round STROLL dilophosaurus_young arrived 262 0 197
                turn_round STROLL parasaurolophus arrived 296 0 231

                # It turns by some tenths of a degree more than its 270.
                goal_10_behind TOP gallimimus_strong arrived 94 0 270

                # It stands for some ticks at an edge, or turns more than the way over it needs.
                hill STROLL gallimimus arrived 319 2 8
                hill STROLL parasaurolophus arrived 308 1 10
                hill WALK velociraptor arrived 451 2 55
                slabs STROLL tyrannosaurus_rex arrived 282 0 125
                stairs TOP triceratops arrived 324 5 20
                stairs STROLL parasaurolophus arrived 330 2 39
                """;

        private static final String VARIES = "varies";

        private static final Map<String, Miss> ALL = read();

        private static Map<String, Miss> read() {
            Map<String, Miss> misses = new HashMap<>();
            TABLE.lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .map(line -> line.split(" "))
                    .forEach(row ->
                            misses.put(
                                    walkName(row[0], row[2], Pace.valueOf(row[1])),
                                    new Miss(
                                            row[3],
                                            Integer.parseInt(row[4]),
                                            Integer.parseInt(row[5]),
                                            Integer.parseInt(row[6]),
                                            row.length > 7 && row[7].equals(VARIES))));
            return Map.copyOf(misses);
        }

        /** Returns what a walk did when it was measured; null when it has to hold its mark. */
        static @Nullable Miss of(String walk) {
            return ALL.get(walk);
        }
    }

    /**
     * What a walk that does not hold its mark did when it was measured. It may do no worse.
     *
     * @param end how it ended
     * @param ticks its time
     * @param stopTicks the ticks in which it stopped
     * @param turned how far it turned, in degrees
     * @param varies whether it holds its mark in some runs
     */
    private record Miss(String end, int ticks, int stopTicks, int turned, boolean varies) {
        /** The same walk differs by so much from run to run (a guess). */
        private static final double SPARE_SHARE = 0.05;

        private static final int SPARE_STOPS = 3;
        private static final int SPARE_DEGREES = 15;

        int mostTicks() {
            return Mth.ceil((1 + SPARE_SHARE) * this.ticks);
        }

        int mostStopTicks() {
            return this.stopTicks + SPARE_STOPS;
        }

        int mostTurned() {
            return this.turned + SPARE_DEGREES;
        }
    }

    /** The walks of one test, dealt out to the strips of the field. */
    private static final class Board {
        private final GameTestHelper helper;
        private final Deque<Run> waiting = new ArrayDeque<>();
        private final @Nullable Run[] strips = new Run[STRIPS];

        Board(GameTestHelper helper) {
            this.helper = helper;
        }

        /**
         * Adds a walk at each pace of its body. A walk to a corner that is known to have no way has
         * the mark {@link Mark#ENDS}, whatever the others have.
         */
        void add(List<Stage> stages, Mark mark) {
            for (Stage stage : stages) {
                Corner corner = stage.built().corner();
                boolean hasWay = corner == null || corner.verdict() == Verdict.PASSES;
                for (Pace pace : stage.body().paces()) {
                    this.waiting.add(new Run(helper, stage, pace, hasWay ? mark : Mark.ENDS));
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
        private final Mark mark;

        /** The first row of its strip. */
        private int north;

        private int ticks;
        private @Nullable Dinosaur animal;
        private MoveMetrics.Watch watch;
        private MoveMetrics.Feasible feasible;
        private boolean reaches;

        /** The pace of the walk, in blocks per tick, and the length of its first path. */
        private double speed;

        private double pathBlocks;
        private int idleTicks;

        /** Its ways back in all, those for the turn that it makes now, and the most for one. */
        private int waysBack;

        private int waysBackNow;
        private int mostWaysBack;
        private double lastOwnMove;

        /** Where its last way back began, and how many tries its order had left then. */
        private @Nullable Vec3 backPlace;

        private int backTries;

        Run(GameTestHelper helper, Stage stage, Pace pace, Mark mark) {
            this.helper = helper;
            this.stage = stage;
            this.pace = pace;
            this.mark = mark;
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
            for (Ground ground : this.stage.built().ground()) {
                BlockState state =
                        block == Blocks.AIR ? Blocks.AIR.defaultBlockState() : ground.state();
                this.helper.setBlock(this.place(ground.pos()), state);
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
            this.countWaysBack();
            MoveMetrics.Walk walk = this.watch.walk();
            this.idleTicks = this.animal.getNavigation().isDone() ? this.idleTicks + 1 : 0;
            boolean ends = this.mark == Mark.ENDS;
            String end = null;
            if (this.idleTicks > 0 && walk.isAtGoal(this.stage.body().arrivalBlocks())) {
                end = ARRIVED;
            } else if (this.idleTicks > 0 && this.isOnItsRing()) {
                end = ON_ITS_RING;
            } else if (ends && this.animal.orderProgress().answer() == Answer.NO_WAY) {
                end = "no_way";
            } else if (!ends && this.idleTicks >= GIVEN_UP_TICKS) {
                end = "given_up";
            } else if (walk.ticks() >= RECORD_FACTOR * this.deadline() + this.tryTicks()) {
                end = "on_its_way";
            }
            if (end == null) {
                return false;
            }
            walk.endOrder(end.equals(ARRIVED) || end.equals(ON_ITS_RING));
            this.log(end);
            this.check(end, walk);
            return true;
        }

        /** Whether it hunts, and can bite its prey from where it is. */
        private boolean isOnItsRing() {
            LivingEntity prey = BrainUtil.getTargetOfEntity(this.animal);
            return prey != null && this.animal.canBite(prey, 0);
        }

        /**
         * A way back is one for the same turn as the one before it when it begins in the same try,
         * and nearer to there than from bend to bend.
         */
        private void countWaysBack() {
            double own = this.animal.ownMoveControl().ownMove();
            if (own < 0 && this.lastOwnMove >= 0) {
                Vec3 now = this.animal.position();
                int tries = this.animal.orderProgress().triesLeft();
                boolean isForSameTurn =
                        this.backPlace != null
                                && tries == this.backTries
                                && now.distanceTo(this.backPlace) < this.stage.body().bendLength();
                this.waysBack++;
                this.waysBackNow = isForSameTurn ? this.waysBackNow + 1 : 1;
                this.mostWaysBack = Math.max(this.mostWaysBack, this.waysBackNow);
                this.backPlace = now;
                this.backTries = tries;
            }
            this.lastOwnMove = own;
        }

        /**
         * Fails when the walk does not hold its mark. For a known miss it fails when that is worse
         * than it was, or holds the mark again.
         */
        private void check(String end, MoveMetrics.Walk walk) {
            this.assertAtMost(1, this.mostWaysBack, "its ways back for one turn");
            if (this.mark == Mark.NONE) {
                return;
            }
            int turned = walk.standingTurnTicks() + walk.standingBodyTurnTicks();
            this.assertAtMost(0, turned, "the ticks in which it turned and stood");
            if (this.mark == Mark.ENDS) {
                this.helper.assertFalse(end.equals("on_its_way"), this.name() + " is " + end);
                return;
            }
            String fault = this.faultOf(end, walk);
            Miss miss = Misses.of(this.name());
            if (miss == null || (miss.varies() && fault == null)) {
                this.helper.assertTrue(fault == null, this.name() + ": " + fault);
                return;
            }
            this.helper.assertTrue(
                    fault != null, this.name() + " holds its mark: take it out of the misses");
            this.helper.assertValueEqual(end, miss.end(), this.name() + ": its end");
            this.assertAtMost(miss.mostTicks(), walk.ticks(), "the ticks of its way");
            this.assertAtMost(
                    miss.mostStopTicks(), walk.stopTicks(), "the ticks in which it stopped");
            int degrees = Mth.ceil(walk.turnedDegrees());
            this.assertAtMost(miss.mostTurned(), degrees, "the degrees of its turns");
        }

        /** Returns why a walk does not hold its mark; null when it holds it. */
        private @Nullable String faultOf(String end, MoveMetrics.Walk walk) {
            boolean isToPlace = this.mark == Mark.TO_PLACE;
            boolean isHunt = isToPlace && end.equals(ON_ITS_RING);
            if (!isHunt && !end.equals(ARRIVED)) {
                return "it ends " + end;
            }
            if ((isToPlace || this.mark == Mark.IN_TIME) && walk.ticks() > this.deadline()) {
                return "it takes " + walk.ticks() + " ticks, not " + this.deadline();
            }
            double mostTurned = isHunt ? MOST_HUNT_TURN : this.mostTurned();
            if (walk.turnedDegrees() > mostTurned) {
                return "it turns by " + walk.turnedDegrees() + " degrees, not " + mostTurned;
            }
            double widest = MOST_CIRCLE * 2 * this.stage.body().radius();
            if (this.mark == Mark.ON_ITS_CIRCLE && walk.diameter() > widest) {
                return "it turns " + walk.diameter() + " wide, not " + widest;
            }
            if (isToPlace && !isHunt && Math.max(walk.passes(), walk.sideChanges()) > 1) {
                return "it passes its goal %d times and changes the side of its turn %d times"
                        .formatted(walk.passes(), walk.sideChanges());
            }
            boolean mayStop =
                    switch (this.mark) {
                        case IN_TIME, ARRIVES, NO_LOOP -> false;
                        default -> true;
                    };
            return mayStop || walk.stopTicks() == 0
                    ? null
                    : "it stops for " + walk.stopTicks() + " ticks";
        }

        /** Returns how far it may turn on its way to its goal, in degrees. */
        private double mostTurned() {
            return switch (this.mark) {
                case NO_LOOP -> MOST_TURNED;
                case TO_PLACE -> this.feasible.mostTurn();
                default -> Double.POSITIVE_INFINITY;
            };
        }

        private void assertAtMost(int most, int value, String what) {
            this.helper.assertTrue(
                    value <= most, this.name() + ": " + what + " are " + value + ", not " + most);
        }

        /**
         * Returns the time that a walk has besides, when it may end in "no way": the time before
         * its first try and that of its 3 tries, and the time for a way round all the walls, at
         * half the pace. A path into a closed lane ends beside the goal, behind the far wall.
         */
        private int tryTicks() {
            if (this.mark != Mark.ENDS) {
                return 0;
            }
            return 4 * OrderProgress.OVERDUE_TICKS + Mth.ceil(2 * this.pathBlocks / this.speed);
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
            this.speed = speed;
            for (int i = 1; path != null && i < path.getNodeCount(); i++) {
                this.pathBlocks += path.getNode(i).distanceTo(path.getNode(i - 1));
            }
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
            if (this.mark == Mark.ARRIVES) {
                this.watch.walk().mayLookFirst(FIRST_LOOK_TICKS);
            }
            if (this.stage.name().equals(BENDS) && body.name().equals("brachiosaurus")) {
                ((FenceAwareNavigation) this.animal.getNavigation()).tellRefusals(this::logRefusal);
            }
            if (this.pace == Pace.RUN) {
                WalkScenes.letSprintAfterPrey(
                        this.helper, this.animal, this.place(this.stage.goal()));
            }
            if (this.mark == Mark.ENDS) {
                // An order is a walk target: with one it has its three tries.
                BrainUtil.setMemory(
                        this.animal,
                        MemoryModuleType.WALK_TARGET,
                        new WalkTarget(goal, (float) this.pace.modifier(this.animal), 0));
            }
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
            this.assertNear(this.animal.turnLimits().radius(), body.radius(), "the circle");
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
            return walkName(this.stage.name(), this.stage.body().name(), this.pace);
        }

        private void logRefusal(String refusal) {
            int tick = this.watch.walk().ticks();
            Constants.LOG.info("{} in tick {} refused {}", this.name(), tick, refusal);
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
                                    + "\"turn_most\":%.1f,"
                                    + "\"side_changes\":%d,\"ways_back\":%d,"
                                    + "\"ways_back_in_a_turn\":%d,"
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
                            this.feasible.mostTurn(),
                            walk.sideChanges(),
                            this.waysBack,
                            this.mostWaysBack,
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
                        old.turnRateDegPerTick(),
                        old.hatchlingTurnRateDegPerTick(),
                        old.twoBlockJump(),
                        radius,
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
