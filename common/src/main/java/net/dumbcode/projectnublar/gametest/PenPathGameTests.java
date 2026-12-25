package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdLeading;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdNeeds;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord.Result;
import net.dumbcode.projectnublar.gametest.RoomScenes.Herd;
import net.dumbcode.projectnublar.gametest.RoomScenes.Pen;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the paths that a member of a herd takes on its own at the fence of its pen (F2.2):
 * none leads out, also not the short way out and in again, and one from outside leads home.
 */
public final class PenPathGameTests {
    private static final int FLOOR_Y = RoomScenes.FLOOR_Y;
    private static final int MIDDLE = RoomScenes.MIDDLE;

    /** The blocks from the middle of the pen to its fence. */
    private static final int REACH = 12;

    /** The first fence row in the north. */
    private static final int NORTH = MIDDLE - REACH;

    /** The two fence rows beside the cut, and the one at its south end. */
    private static final int CUT_WEST = MIDDLE - 2;

    private static final int CUT_EAST = MIDDLE + 2;
    private static final int CUT_SOUTH = NORTH + 16;

    /** The floor of the pen: the square without the cut and its fence. */
    private static final int FLOOR_CELLS = (2 * REACH - 1) * (2 * REACH - 1) - 5 * 16;

    /** Where the leader stands in the east part, and the member in the west part. */
    private static final int LEADER_X = MIDDLE + 7;

    private static final int MEMBER_X = MIDDLE - 5;
    private static final int ROW = NORTH + 3;

    /** The pen in open land: its middle, the blocks from there to its fence, and its floor. */
    private static final int PEN_X = MIDDLE;

    private static final int PEN_Z = 90;
    private static final int PEN_REACH = 10;
    private static final int PEN_CELLS = (2 * PEN_REACH - 1) * (2 * PEN_REACH - 1);

    /** Where the leader roams to. A herd area there does not reach the pen. */
    private static final int FAR_X = PEN_X + 44;

    private PenPathGameTests() {}

    /** Its spot is in the east part, and it is set into the west part: the cut is between them. */
    public static void aGrazingMemberThatIsStuckAtTheFenceOfItsPenNeverLeavesIt(
            GameTestHelper helper) {
        Herd herd = herdInCutPen(helper);
        Dinosaur member = herd.follower(0);
        boolean[] hasPath = watch(helper, herd, member);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, member, FLOOR_CELLS))
                .thenWaitUntil(() -> {
                    Vec3 spot = herd.spotOf(member);
                    helper.assertTrue(spot != null && spot.x > CUT_EAST, "its spot is " + spot);
                })
                .thenExecute(() -> herd.putAt(member, MEMBER_X, ROW))
                .thenExecuteFor(400, () -> {})
                .thenExecute(() -> {
                    helper.assertTrue(hasPath[0], "it asked for no path to its spot");
                    herd.end();
                })
                .thenSucceed();
    }

    /** It has no behaviours, so only the ladder of a stuck animal asks for a path. */
    public static void aMemberThatItsHerdSteersAtTheFenceGetsNoNewPathOverIt(
            GameTestHelper helper) {
        Herd herd = herdInCutPen(helper);
        Dinosaur member = herd.follower(0);
        HerdMoveControl control = (HerdMoveControl) member.getMoveControl();
        Vec3 goal = helper.absoluteVec(new Vec3(LEADER_X + 0.5, FLOOR_Y, ROW + 0.5));
        boolean[] hasPath = watch(helper, herd, member);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, member, FLOOR_CELLS))
                .thenExecute(() -> {
                    member.removeFreeWill();
                    herd.putAt(member, MEMBER_X, ROW);
                })
                .thenExecuteFor(400, () -> control.steerTo(goal.x, goal.z, 1))
                .thenExecute(() -> {
                    helper.assertTrue(hasPath[0], "the ladder gave it no path");
                    herd.end();
                })
                .thenSucceed();
    }

    // A herd in a pen, and one of it outside.

    /**
     * A member stands 26 blocks from the middle of its herd, so it gives up its spot. The herd area
     * reaches over the fence, and there it would find spots outside.
     */
    public static void aMemberOutsideThePenOfItsHerdWithNoSpotComesHome(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        putOutAndAwait(helper, herd, herd.follower(0), PEN_X + 26);
    }

    /**
     * It stands 13 blocks from the middle, as after a drink. The herd area has a radius of 12.7
     * blocks. The area does not move to it, or the pen would be lost.
     */
    public static void aLeaderOutsideThePenOfItsHerdComesHome(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        putOutAndAwait(helper, herd, herd.leader(), PEN_X + 13);
    }

    /**
     * A bank 2 blocks high stands in the pen. The leader is on it, and its half-grown mate cannot
     * get up there. The ground of the mate is measured first, but the leader is not outside of the
     * pen: it takes its herd along on a walk to food that lies out of the herd area.
     */
    public static void aLeaderOnABankThatItsMateCannotClimbIsInThePen(GameTestHelper helper) {
        Pen pen = Pen.oak(helper, REACH);
        BlockPos top = new BlockPos(MIDDLE + 7, FLOOR_Y + 2, MIDDLE);
        BlockPos.betweenClosed(top.offset(-4, -2, -4), top.offset(3, -1, 4))
                .forEach(place -> helper.setBlock(place, Blocks.STONE));
        Herd herd = new Herd(helper, EntityInit.BRACHIOSAURUS.get(), 2, pen);
        Dinosaur leader = herd.leader();
        Dinosaur mate = herd.follower(0);
        // Only the test asks for the ground until the leader has its behaviours again.
        leader.setNoAi(true);
        mate.removeFreeWill();
        herd.putAt(mate, MIDDLE - 7, MIDDLE);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> mate.setGrowthFraction(0.6))
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, mate, top, false))
                .thenExecute(() -> leader.setNoAi(false))
                .thenWaitUntil(() -> {
                    double middle = middleOfArea(helper, herd);
                    helper.assertTrue(Math.abs(middle - MIDDLE) < 2, "the area is at " + middle);
                })
                .thenExecute(() -> leader.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(top))))
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, leader, top, true))
                .thenExecute(() -> {
                    herd.assertPhase(Phase.NONE);
                    BlockPos food = helper.absolutePos(new BlockPos(MIDDLE + 44, FLOOR_Y, MIDDLE));
                    WalkTarget walk = new WalkTarget(food, 1, 1);
                    BrainUtil.setMemory(leader, MemoryModuleType.WALK_TARGET, walk);
                })
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertTrue(
                                    herd.phase() != Phase.NONE, "the leader walks off alone");
                            herd.end();
                        })
                .thenSucceed();
    }

    /** The fence is 3 blocks high, as when a player let the leader out through a gate. */
    public static void theHerdAreaMovesToALeaderThatHasNoWayHome(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        for (int up = 1; up < 3; up++) {
            for (int i = -PEN_REACH; i <= PEN_REACH; i++) {
                for (int side : new int[] {-PEN_REACH, PEN_REACH}) {
                    BlockPos middle = new BlockPos(PEN_X, FLOOR_Y + up, PEN_Z);
                    helper.setBlock(middle.offset(i, 0, side), Blocks.OAK_FENCE);
                    helper.setBlock(middle.offset(side, 0, i), Blocks.OAK_FENCE);
                }
            }
        }
        putOutAndAwaitArea(helper, herd, () -> {}, () -> {});
    }

    /**
     * The pen is 60 blocks long, and the herd is at its west end. The leader stands 44 blocks east
     * of the fence and 94 from its herd. One search reaches 35 blocks at most.
     */
    public static void aLeaderFarFromTheMiddleOfALargePenComesHome(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        RoomScenes.addStorey(helper);
        int west = 4;
        int east = west + 60;
        for (int x = west; x <= east; x++) {
            for (int z = PEN_Z - PEN_REACH; z <= PEN_Z + PEN_REACH; z++) {
                boolean isEnd = x == west || x == east;
                if (isEnd || Math.abs(z - PEN_Z) == PEN_REACH) {
                    helper.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.OAK_FENCE);
                }
            }
        }
        int middle = west + PEN_REACH;
        Pen place = new Pen(helper, middle, PEN_Z, PEN_REACH);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 5, place);
        Dinosaur leader = herd.leader();
        boolean[] mayBeOut = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            for (Dinosaur animal : herd.animals()) {
                boolean isFine = animal.isRemoved() || animal == leader && mayBeOut[0];
                double x = herd.place(animal).x;
                helper.assertTrue(isFine || x < east + 0.5, "an animal is at x " + x);
            }
        });
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, 59 * 19))
                .thenExecute(() -> {
                    mayBeOut[0] = true;
                    herd.putAt(leader, east + 44, PEN_Z);
                })
                .thenWaitUntil(() -> {
                    double x = herd.place(leader).x;
                    helper.assertTrue(x < east, "it is still outside, at x " + x);
                })
                .thenExecute(() -> mayBeOut[0] = false)
                .thenExecuteFor(200, () -> {})
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /** Something holds it out there, though it has a way home. After 1,200 ticks it gives up. */
    public static void theHerdAreaMovesToALeaderThatDoesNotGetHome(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        boolean[] isHeld = new boolean[1];
        helper.onEachTick(() -> {
            if (isHeld[0]) {
                herd.putAt(herd.leader(), PEN_X + 13, PEN_Z);
            }
        });
        putOutAndAwaitArea(helper, herd, () -> isHeld[0] = true, () -> isHeld[0] = false);
    }

    /** As a player who leads it to other land. The low fence would let it jump home. */
    public static void theHerdAreaMovesToALeaderOnALead(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        BlockPos post = new BlockPos(PEN_X + 14, FLOOR_Y, PEN_Z + 2);
        Pig holder = helper.spawnWithNoFreeWill(EntityTypes.PIG, post);
        putOutAndAwaitArea(
                helper,
                herd,
                () -> herd.leader().setLeashedTo(holder, true),
                () -> herd.leader().dropLeash());
    }

    /** The journey begins by hand, before the leader can go home. */
    public static void noMemberJumpsOutOfThePenBehindALeaderThatRoamsOutside(
            GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        Dinosaur leader = herd.leader();
        boolean[] mayBeOut = watchPen(helper, herd, leader);
        double[] farthest = new double[1];
        helper.onEachTick(() -> farthest[0] = Math.max(farthest[0], herd.place(leader).x));
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, PEN_CELLS))
                .thenExecute(() -> {
                    mayBeOut[0] = true;
                    herd.putAt(leader, PEN_X + 13, PEN_Z);
                    roamEast(helper, herd, FAR_X);
                })
                .thenExecuteFor(700, () -> {})
                .thenExecute(() -> {
                    helper.assertTrue(farthest[0] > PEN_X + 20, "it came to " + farthest[0]);
                    herd.end();
                })
                .thenSucceed();
    }

    /**
     * The leader jumped into the large paddock beside its own, just out of the herd area. The area
     * does not move to it, and its herd stays and grazes. Then the leader roams in there, and the
     * area goes along. The others live on in their own paddock, also during the journey.
     */
    public static void theHerdKeepsItsSpotsWhileItsLeaderIsInTheNextPaddock(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        int reach = 2 * PEN_REACH;
        new Pen(helper, PEN_X + PEN_REACH + reach, PEN_Z, reach).build(Blocks.OAK_FENCE);
        int cells = (2 * reach - 1) * (2 * reach - 1);
        Dinosaur leader = herd.leader();
        boolean[] mayBeOut = watchPen(helper, herd, leader);
        var sequence =
                helper.startSequence()
                        .thenWaitUntil(herd::join)
                        .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, PEN_CELLS))
                        .thenExecute(() -> {
                            mayBeOut[0] = true;
                            herd.putAt(leader, PEN_X + 13, PEN_Z);
                        })
                        .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, cells))
                        .thenExecuteFor(200, () -> {})
                        .thenWaitUntil(() -> assertAllHaveSpots(helper, herd))
                        .thenExecute(() -> {
                            double middle = middleOfArea(helper, herd);
                            helper.assertTrue(
                                    middle < PEN_X + PEN_REACH, "the area moved to " + middle);
                            roamEast(helper, herd, FAR_X);
                        });
        watchLifeOnTheJourney(helper, herd, sequence);
        awaitLifeInThePen(helper, herd, sequence);
    }

    /**
     * As to food in there, 21 blocks away and out of the herd area. That is no trip of the herd.
     */
    public static void aLeaderInTheNextPaddockWalksToFoodThereAlone(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        int reach = 2 * PEN_REACH;
        new Pen(helper, PEN_X + PEN_REACH + reach, PEN_Z, reach).build(Blocks.OAK_FENCE);
        int cells = (2 * reach - 1) * (2 * reach - 1);
        Dinosaur leader = herd.leader();
        boolean[] mayBeOut = watchPen(helper, herd, leader);
        double[] farthest = new double[1];
        helper.onEachTick(() -> farthest[0] = Math.max(farthest[0], herd.place(leader).x));
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, PEN_CELLS))
                .thenExecute(() -> {
                    mayBeOut[0] = true;
                    herd.putAt(leader, PEN_X + 13, PEN_Z);
                })
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, cells))
                .thenExecute(() -> {
                    BlockPos food = helper.absolutePos(new BlockPos(PEN_X + 34, FLOOR_Y, PEN_Z));
                    WalkTarget walk = new WalkTarget(food, 1, 1);
                    BrainUtil.setMemory(leader, MemoryModuleType.WALK_TARGET, walk);
                })
                .thenExecuteFor(500, () -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    helper.assertTrue(farthest[0] > PEN_X + 32, "it came to " + farthest[0]);
                    herd.end();
                })
                .thenSucceed();
    }

    /**
     * While the leader roams, no member is without a spot in the pen for more than 200 ticks: one
     * with no spot would walk after the herd and push at the fence. The time counts from the end of
     * the walk that it was on before. And each may eat, drink and rest, as while the herd grazes.
     * The end of the journey does not wait for them.
     */
    private static void watchLifeOnTheJourney(
            GameTestHelper helper, Herd herd, GameTestSequence sequence) {
        int[] without = new int[herd.followers().size()];
        // Who is still on the walk that it was on when the journey began.
        boolean[] goesOn = new boolean[without.length];
        int[] ticks = new int[1];
        // A failure inside of a wait only means "not yet", so what went wrong is told after it.
        String[] fault = {""};
        sequence.thenWaitUntil(
                        () -> {
                            boolean isUnderWay = herd.phase() != Phase.NONE;
                            for (int i = 0; isUnderWay && i < without.length; i++) {
                                Dinosaur member = herd.follower(i);
                                goesOn[i] =
                                        (ticks[0] == 0 || goesOn[i]) && walksInPen(helper, member);
                                Vec3 spot = herd.spotOf(member);
                                boolean hasSpot = spot != null && isInPen(spot);
                                without[i] = hasSpot || goesOn[i] ? 0 : without[i] + 1;
                                if (without[i] > 200) {
                                    fault[0] = "a member had no spot for 200 ticks of the journey";
                                }
                                boolean mayRest = HerdNeeds.mayRest(member) || stepsAside(member);
                                boolean mayLive =
                                        HerdNeeds.mayLeaveFor(member, HerdNeeds.Need.WATER)
                                                && mayRest;
                                // An answer holds for 20 ticks.
                                if (ticks[0] > 40 && !mayLive) {
                                    fault[0] = "a member that is cut off counted as a traveller";
                                }
                            }
                            ticks[0] += isUnderWay ? 1 : 0;
                            helper.assertFalse(isUnderWay, "the leader roams");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(fault[0].isEmpty(), fault[0]);
                    helper.assertTrue(ticks[0] > 260, "a journey of " + ticks[0] + " ticks");
                    String end = HerdLeading.lastJourneyEnd(herd.leader());
                    helper.assertFalse(end.contains("close-up not complete"), end);
                });
    }

    /**
     * Whether a member walks to a place in the pen. The start of a journey takes each graze spot
     * away. A member that is on its way to one then goes on at the graze speed, for some 300 ticks
     * over the whole pen, and picks a new one when it is there.
     */
    private static boolean walksInPen(GameTestHelper helper, Dinosaur member) {
        WalkTarget walk = BrainUtil.getMemory(member, MemoryModuleType.WALK_TARGET);
        return walk != null && isInPen(helper.relativeVec(walk.getTarget().currentPosition()));
    }

    /** No rest begins while a member makes room for a mate, for up to 40 ticks. */
    private static boolean stepsAside(Dinosaur member) {
        return member.getMoveControl() instanceof HerdMoveControl control && control.sideStepping();
    }

    /**
     * The leader leaves its pen on a roaming journey, as for a drink, and the journey ends out
     * there. The pen stays the pen of the herd, and the leader comes home.
     */
    public static void aLeaderWhoseJourneyEndsOutsideThePenComesHome(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        Dinosaur leader = herd.leader();
        boolean[] mayBeOut = watchPen(helper, herd, leader);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, PEN_CELLS))
                .thenExecute(() -> {
                    herd.putAt(leader, PEN_X - 8, PEN_Z);
                    roamEast(helper, herd, PEN_X + 8);
                })
                .thenExecuteAfter(
                        20,
                        () -> {
                            mayBeOut[0] = true;
                            herd.putAt(leader, PEN_X + 13, PEN_Z);
                        })
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    double middle = middleOfArea(helper, herd);
                    helper.assertTrue(middle < PEN_X + PEN_REACH, "the area moved to " + middle);
                })
                .thenWaitUntil(() -> {
                    Vec3 place = herd.place(leader);
                    helper.assertTrue(isInPen(place), "it is still outside, at " + place);
                })
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /**
     * The leader roams outside, and the others graze in the pen. Then the fence gets a gap: each of
     * them follows, though the journey began without them.
     */
    public static void aGapInTheFenceLetsTheMembersFollowOnTheSameJourney(GameTestHelper helper) {
        Herd herd = herdInOpenLand(helper);
        Dinosaur leader = herd.leader();
        boolean[] mayBeOut = watchPen(helper, herd, leader);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, PEN_CELLS))
                .thenExecute(() -> {
                    mayBeOut[0] = true;
                    herd.putAt(leader, PEN_X + 13, PEN_Z);
                    roamEast(helper, herd, FAR_X);
                })
                .thenExecuteAfter(
                        60,
                        () -> {
                            assertSlots(helper, herd, false);
                            for (int z = PEN_Z - 4; z <= PEN_Z + 4; z++) {
                                helper.setBlock(
                                        new BlockPos(PEN_X + PEN_REACH, FLOOR_Y, z), Blocks.AIR);
                            }
                        })
                .thenWaitUntil(() -> {
                    helper.assertTrue(herd.phase() != Phase.NONE, "the journey is over");
                    assertSlots(helper, herd, true);
                })
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /** Whether each follower has a band in the travel order of its herd, or none has. */
    private static void assertSlots(GameTestHelper helper, Herd herd, boolean isExpected) {
        for (Dinosaur follower : herd.followers()) {
            boolean hasPlace = herd.group().bandOf(follower.getUUID()) >= 0;
            helper.assertValueEqual(hasPlace, isExpected, "a place in the travel order");
        }
    }

    /** The leader sets off to a place in the row of the middle of the pen. */
    private static void roamEast(GameTestHelper helper, Herd herd, int x) {
        Vec3 east = helper.absoluteVec(new Vec3(x + 0.5, FLOOR_Y, PEN_Z + 0.5));
        Vec3 goal = new Vec3(east.x, Double.NaN, east.z);
        helper.assertTrue(LeaderJourney.beginRoam(herd.leader(), goal), "no journey");
    }

    /**
     * Five animals in a pen in the south of the field. With the second storey in the north the land
     * around the pen has more cells than a measure takes, so it reads open, as in play.
     */
    private static Herd herdInOpenLand(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        RoomScenes.addStorey(helper);
        Pen pen = new Pen(helper, PEN_X, PEN_Z, PEN_REACH);
        pen.build(Blocks.OAK_FENCE);
        ChunkLoadWatch.guard(helper);
        return new Herd(helper, EntityInit.GALLIMIMUS.get(), 5, pen);
    }

    /** Sets one animal outside, east of the pen. It must come back in, and stay for 200 ticks. */
    private static void putOutAndAwait(GameTestHelper helper, Herd herd, Dinosaur one, int x) {
        boolean[] mayBeOut = watchPen(helper, herd, one);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, PEN_CELLS))
                .thenExecute(() -> {
                    mayBeOut[0] = true;
                    herd.putAt(one, x, PEN_Z);
                })
                .thenWaitUntil(() -> {
                    Vec3 place = herd.place(one);
                    helper.assertTrue(isInPen(place), "it is still outside, at " + place);
                })
                .thenExecute(() -> mayBeOut[0] = false)
                .thenExecuteFor(200, () -> {})
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /**
     * Sets the leader outside, 13 blocks from the middle. The herd area must move to it. Then the
     * leader roams far away, and the others live on in the pen.
     */
    private static void putOutAndAwaitArea(
            GameTestHelper helper, Herd herd, Runnable hold, Runnable release) {
        boolean[] mayBeOut = watchPen(helper, herd, herd.leader());
        var sequence =
                helper.startSequence()
                        .thenWaitUntil(herd::join)
                        .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, PEN_CELLS))
                        .thenExecute(() -> {
                            mayBeOut[0] = true;
                            herd.putAt(herd.leader(), PEN_X + 13, PEN_Z);
                            hold.run();
                        })
                        .thenWaitUntil(() -> {
                            double middle = middleOfArea(helper, herd);
                            helper.assertTrue(
                                    middle > PEN_X + PEN_REACH, "the middle is at x " + middle);
                        })
                        .thenExecute(() -> {
                            release.run();
                            roamEast(helper, herd, FAR_X);
                        });
        watchLifeOnTheJourney(helper, herd, sequence);
        awaitLifeInThePen(helper, herd, sequence);
    }

    /**
     * The herd area is with the leader now, and it does not reach into the pen. The others find
     * spots in the pen, and have some 300 ticks later too.
     */
    private static void awaitLifeInThePen(
            GameTestHelper helper, Herd herd, GameTestSequence sequence) {
        sequence.thenExecute(
                        () -> {
                            double middle = middleOfArea(helper, herd);
                            helper.assertTrue(middle > PEN_X + 30, "the middle is at x " + middle);
                        })
                .thenWaitUntil(() -> assertAllHaveSpots(helper, herd))
                .thenExecuteFor(300, () -> {})
                .thenWaitUntil(() -> assertAllHaveSpots(helper, herd))
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /** Each one but the leader has a graze spot in the pen. */
    private static void assertAllHaveSpots(GameTestHelper helper, Herd herd) {
        for (Dinosaur follower : herd.followers()) {
            Vec3 spot = herd.spotOf(follower);
            helper.assertTrue(spot != null && isInPen(spot), "a member has the spot " + spot);
        }
    }

    /** The place of the middle of the herd area, from west to east. */
    private static double middleOfArea(GameTestHelper helper, Herd herd) {
        DinoGroup group = herd.group();
        return helper.relativeVec(new Vec3(group.centreX(), 0, group.centreZ())).x;
    }

    /** Fails when an animal is outside of the pen, but for one while it may be there. */
    private static boolean[] watchPen(GameTestHelper helper, Herd herd, Dinosaur one) {
        boolean[] mayBeOut = new boolean[1];
        helper.onEachTick(() -> {
            for (Dinosaur animal : herd.animals()) {
                Vec3 place = herd.place(animal);
                boolean isFine = animal.isRemoved() || animal == one && mayBeOut[0];
                if (!isFine && !isInPen(place)) {
                    String herdNow = herd.group().describe(animal.getUUID());
                    helper.fail("an animal is at " + place + ", " + herdNow);
                }
            }
        });
        return mayBeOut;
    }

    private static boolean isInPen(Vec3 place) {
        return Math.abs(place.x - PEN_X - 0.5) < PEN_REACH
                && Math.abs(place.z - PEN_Z - 0.5) < PEN_REACH;
    }

    // The pen with the cut.

    /** A pen with a cut from the north, 3 blocks wide, that lies outside. A herd is east of it. */
    private static Herd herdInCutPen(GameTestHelper helper) {
        Pen.oak(helper, REACH);
        for (int x = CUT_WEST; x <= CUT_EAST; x++) {
            for (int z = NORTH; z <= CUT_SOUTH; z++) {
                boolean isFence = x == CUT_WEST || x == CUT_EAST || z == CUT_SOUTH;
                BlockPos place = new BlockPos(x, FLOOR_Y, z);
                helper.setBlock(place, isFence ? Blocks.OAK_FENCE : Blocks.AIR);
            }
        }
        ChunkLoadWatch.guard(helper);
        return new Herd(helper, EntityInit.GALLIMIMUS.get(), 3, new Pen(helper, LEADER_X, ROW, 1));
    }

    /**
     * Fails when a member is outside of the pen. Returns whether it has had a path from the west
     * part to a place in the east part.
     */
    private static boolean[] watch(GameTestHelper helper, Herd herd, Dinosaur member) {
        boolean[] hasPath = new boolean[1];
        helper.onEachTick(() -> {
            Vec3 place = herd.place(member);
            boolean isInSquare =
                    Math.abs(place.x - MIDDLE - 0.5) < REACH
                            && Math.abs(place.z - MIDDLE - 0.5) < REACH;
            boolean isInCut = place.x > CUT_WEST + 1 && place.x < CUT_EAST && place.z < CUT_SOUTH;
            helper.assertTrue(
                    member.isRemoved() || isInSquare && !isInCut, "it left the pen, to " + place);
            Path path = member.getNavigation().getPath();
            if (place.x < CUT_WEST && path != null && !path.isDone()) {
                Vec3 end = helper.relativeVec(Vec3.atBottomCenterOf(path.getTarget()));
                hasPath[0] |= end.x > CUT_EAST;
            }
        });
        return hasPath;
    }
}
