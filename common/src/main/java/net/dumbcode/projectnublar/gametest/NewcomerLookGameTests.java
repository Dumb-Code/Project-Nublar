package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TurnIntent;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the look at a newcomer of the herd (F2.2, D732). Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>They read the point that the look control wants and the yaw of the body: the game draws no
 * head turn yet. All animals are Gallimimus, but for one test with Triceratops. In a test that puts
 * the members at fixed places the leader has no AI: the herd then has no herd area, so each
 * follower stands where it is.
 */
public final class NewcomerLookGameTests {
    /** The looks that the members owe each other from the start of their herd are over by then. */
    private static final int SETTLED_TICKS = 230;

    /** Ticks after a join in which each member has begun its look and ended it. */
    private static final int LOOKS_OVER_TICKS = 90;

    private static final int LOOK_TICKS = 40;

    /** The looks begin over 20 ticks; one more, because the test joins the animal after a tick. */
    private static final int LAST_START_TICKS = 21;

    /** Smaller than the members, so it does not become the leader. It is no young either. */
    private static final double NEWCOMER_SIZE = 0.6;

    private static final double MEMBER_SIZE = 0.9;

    /** How far from the way to the newcomer a body may end that turned to it, in degrees. */
    private static final double FACES_DEGREES = 10;

    /** A body that turns by this much in a tick with still legs slides, in degrees. */
    private static final double SLIDE_DEGREES = 1;

    /**
     * A body that turned by no more than this kept its yaw, in degrees: vanilla works the yaw of a
     * standing body out again from that of its head, and that rounds its last digit.
     */
    private static final double SAME_YAW_DEGREES = 0.01;

    /** A standing animal moves less than this in a look, in blocks. */
    private static final double STANDS_BLOCKS = 0.1;

    /** A trunk may lie so deep in a wall: its boxes are measured to a hundredth. In blocks. */
    private static final double IN_WALL_BLOCKS = 0.06;

    /** The scale of a herd area in play: 8.2 blocks round the leader for a herd of two. */
    private static final double PLAY_AREA_SCALE = Math.sqrt(6);

    /** A follower keeps its first graze spot for 600 ticks at least, and the looks take 90. */
    private static final int LAST_JOIN_TICK = 500;

    /** The time at which a Gallimimus sleeps, and wakes only at the next dawn. */
    private static final int NIGHT = 17_000;

    private NewcomerLookGameTests() {
        throw new AssertionError("No NewcomerLookGameTests instances");
    }

    /** What one member does about one newcomer, counted at the end of each tick. */
    private static final class Look {
        private final GameTestHelper helper;
        private final Dinosaur member;
        private final Dinosaur newcomer;
        private final float bodyBefore;
        private int ticks;
        private int starts;
        private int firstTick;
        private int age;
        private boolean wasLooking;
        private boolean hasStepped;
        private float bodyAtLastTick;
        private double blocksInLook;
        private Vec3 lastPlace;

        Look(GameTestHelper helper, Dinosaur member, Dinosaur newcomer) {
            this.helper = helper;
            this.member = member;
            this.newcomer = newcomer;
            this.bodyBefore = member.yBodyRot;
            this.bodyAtLastTick = member.yBodyRot;
            this.lastPlace = member.position();
        }

        void tick() {
            this.age++;
            boolean isLooking = wantsToLookAt(this.member, this.newcomer);
            if (isLooking) {
                this.ticks++;
                this.blocksInLook += this.member.position().distanceTo(this.lastPlace);
                if (!this.wasLooking) {
                    this.starts++;
                    this.firstTick = this.starts == 1 ? this.age : this.firstTick;
                }
            }
            boolean isStepping = this.member.getTurnIntent() != TurnIntent.NONE;
            this.hasStepped |= isStepping;
            double turned = Mth.degreesDifferenceAbs(this.member.yBodyRot, this.bodyAtLastTick);
            boolean isStanding = this.member.position().distanceTo(this.lastPlace) < 0.001;
            this.helper.assertFalse(
                    isStanding && turned >= SLIDE_DEGREES && !isStepping,
                    this.member + " turns " + turned + " degrees with still legs");
            this.wasLooking = isLooking;
            this.bodyAtLastTick = this.member.yBodyRot;
            this.lastPlace = this.member.position();
        }

        void assertLookedOnce() {
            this.helper.assertValueEqual(this.starts, 1, "looks of " + this.member);
            this.helper.assertValueEqual(this.ticks, LOOK_TICKS, "ticks of the look");
            this.helper.assertTrue(
                    this.firstTick <= LAST_START_TICKS,
                    this.member + " began its look after " + this.firstTick + " ticks");
        }

        void assertDidNotLook(String why) {
            this.helper.assertValueEqual(this.ticks, 0, "ticks of a look of one that " + why);
        }

        /** The body stands in the way to the newcomer, and it stepped there. */
        void assertTurnedToIt() {
            double off = degreesOff(this.member, this.newcomer);
            this.helper.assertTrue(
                    off <= FACES_DEGREES, this.member + " stands " + off + " degrees beside it");
            this.helper.assertTrue(this.hasStepped, this.member + " turned with still legs");
        }

        void assertKeptItsBody() {
            double turned = Mth.degreesDifferenceAbs(this.member.yBodyRot, this.bodyBefore);
            this.helper.assertTrue(
                    turned <= SAME_YAW_DEGREES,
                    this.member + " turned its body by " + turned + " degrees");
        }

        void assertStood() {
            this.helper.assertTrue(
                    this.blocksInLook < STANDS_BLOCKS,
                    this.member + " went " + this.blocksInLook + " blocks in its look");
        }
    }

    /**
     * Six members stand 5 to 12 blocks from the newcomer with their backs or sides to it, one
     * stands 18 blocks away. The eighth is the leader, which holds the others in their places. The
     * environment of the test sets {@code attention.newcomer_radius} to 16.
     */
    public static void
            aGrouplessGallimimusJoinsAHerdOfEightAndEachAwakeMemberWithinSixteenBlocksThatSeesItTurnsToItOnce(
                    GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 20.5, 15.5);
        List<Dinosaur> near = new ArrayList<>();
        near.add(memberAt(helper, 6.5, 7.5));
        near.add(memberAt(helper, 12.5, 8.5));
        near.add(memberAt(helper, 18.5, 7.5));
        near.add(memberAt(helper, 8.5, 12.5));
        near.add(memberAt(helper, 16.5, 12.5));
        near.add(memberAt(helper, 12.5, 15.5));
        Dinosaur far = memberAt(helper, 12.5, 21.5);
        List<Dinosaur> herd = new ArrayList<>(near);
        herd.add(far);
        herd.add(leader);
        formHerd(helper, leader, herd);
        ChunkLoadWatch.guard(helper);
        List<Look> looks = new ArrayList<>();
        Look[] farLook = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    Dinosaur newcomer = newcomerAt(helper, 12.5, 3.5);
                    for (Dinosaur member : near) {
                        member.setNoAi(false);
                        looks.add(new Look(helper, member, newcomer));
                    }
                    far.setNoAi(false);
                    farLook[0] = new Look(helper, far, newcomer);
                    joinHerd(helper, newcomer, leader);
                })
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            looks.forEach(Look::tick);
                            farLook[0].tick();
                        })
                .thenExecute(() -> {
                    for (Look look : looks) {
                        look.assertLookedOnce();
                        look.assertTurnedToIt();
                        look.assertStood();
                    }
                    farLook[0].assertDidNotLook("stands 18 blocks away");
                })
                .thenSucceed();
    }

    /**
     * The default of {@code attention.newcomer_radius}: one member stands 25 blocks from the
     * newcomer, about as far as an animal joins a herd, and one stands 29 blocks from it. A config
     * file that an older version of the mod wrote keeps its smaller value, and the test then fails.
     */
    public static void aMemberTwentyFiveBlocksAwayLooksAndOneBeyondTwentyEightDoesNot(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 61.5, 67.5);
        Dinosaur near = memberAt(helper, 56.5, 65.5);
        Dinosaur far = memberAt(helper, 56.5, 69.5);
        formHerd(helper, leader, List.of(leader, near, far));
        ChunkLoadWatch.guard(helper);
        Look[] looks = new Look[2];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    Dinosaur newcomer = newcomerAt(helper, 56.5, 40.5);
                    near.setNoAi(false);
                    far.setNoAi(false);
                    looks[0] = new Look(helper, near, newcomer);
                    looks[1] = new Look(helper, far, newcomer);
                    joinHerd(helper, newcomer, leader);
                })
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            looks[0].tick();
                            looks[1].tick();
                        })
                .thenExecute(() -> {
                    looks[0].assertLookedOnce();
                    looks[0].assertTurnedToIt();
                    looks[0].assertStood();
                    looks[1].assertDidNotLook("stands 29 blocks away");
                })
                .thenSucceed();
    }

    /**
     * The newcomer joins from 30 blocks away over the corner of the box in which it looks for a
     * herd, so nobody looks at it then. The member looks when it has come to 20 blocks.
     */
    public static void aMemberLooksAtANewcomerThatJoinedFromTooFarAwayWhenItHasComeNear(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 64.5, 67.5);
        Dinosaur member = memberAt(helper, 58.5, 67.5);
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    look[0] = joinAt(helper, member, leader, 37.5, 45.5);
                    double blocks = member.distanceTo(look[0].newcomer);
                    helper.assertTrue(blocks > 28, "it joined from " + blocks + " blocks away");
                })
                .thenExecuteFor(LAST_START_TICKS + 1, () -> look[0].tick())
                .thenExecute(() -> {
                    look[0].assertDidNotLook("stands 30 blocks away");
                    Dinosaur newcomer = look[0].newcomer;
                    newcomer.setPos(helper.absoluteVec(BabyGameTests.at(58.5, 47.5)));
                    look[0] = new Look(helper, member, newcomer);
                })
                .thenExecuteFor(LOOKS_OVER_TICKS, () -> look[0].tick())
                .thenExecute(() -> {
                    look[0].assertLookedOnce();
                    look[0].assertTurnedToIt();
                })
                .thenSucceed();
    }

    /** The leader stands near enough at the join and sees it. The member behind it looks later. */
    public static void aMemberThatWasTooFarAwayLooksLaterAlsoWhenTheLeaderLookedAtTheJoin(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 64.5, 65.5);
        Dinosaur member = memberAt(helper, 49.5, 65.5);
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    look[0] = joinAt(helper, member, leader, 64.5, 40.5);
                    Dinosaur newcomer = look[0].newcomer;
                    helper.assertTrue(leader.distanceTo(newcomer) < 28, "too far for the leader");
                    helper.assertTrue(
                            leader.getSensing().hasLineOfSight(newcomer),
                            "the leader does not see it");
                    helper.assertTrue(member.distanceTo(newcomer) > 28, "near the member");
                })
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            look[0].tick();
                        })
                .thenExecute(() -> {
                    look[0].assertDidNotLook("stands 28 blocks away");
                    Dinosaur newcomer = look[0].newcomer;
                    newcomer.setPos(helper.absoluteVec(BabyGameTests.at(49.5, 45.5)));
                    look[0] = new Look(helper, member, newcomer);
                })
                .thenExecuteFor(LOOKS_OVER_TICKS, () -> look[0].tick())
                .thenExecute(() -> look[0].assertLookedOnce())
                .thenSucceed();
    }

    /** The member would not find the newcomer among the eight animals that are nearest to it. */
    public static void aMemberWithEightNearerMatesBetweenStillLooksAtTheNewcomer(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 12.5, 14.5);
        Dinosaur member = memberAt(helper, 12.5, 18.5);
        List<Dinosaur> herd = new ArrayList<>(List.of(leader, member));
        herd.add(memberAt(helper, 8.5, 14.5));
        herd.add(memberAt(helper, 16.5, 14.5));
        herd.add(memberAt(helper, 8.5, 18.5));
        herd.add(memberAt(helper, 16.5, 18.5));
        herd.add(memberAt(helper, 8.5, 22.5));
        herd.add(memberAt(helper, 12.5, 22.5));
        herd.add(memberAt(helper, 16.5, 22.5));
        formHerd(helper, leader, herd);
        ChunkLoadWatch.guard(helper);
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> look[0] = joinAt(helper, member, leader, 12.5, 3.5))
                .thenExecuteFor(LOOKS_OVER_TICKS, () -> look[0].tick())
                .thenExecute(() -> {
                    look[0].assertLookedOnce();
                    look[0].assertTurnedToIt();
                })
                .thenSucceed();
    }

    /**
     * One member lies in the middle of the arena. By day it is awake: it looks at a newcomer behind
     * it, and its body keeps still. In the night it sleeps, and it does not look at the next one.
     */
    public static void aMemberThatLiesAwakeLooksAndOneThatSleepsDoesNot(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 2.5, 2.5);
        Dinosaur member = memberAt(helper, 12.5, 12.5);
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    makeTired(member);
                    member.setNoAi(false);
                })
                .thenWaitUntil(() -> assertLies(helper, member))
                .thenExecute(() -> look[0] = joinAt(helper, member, leader, 12.5, 6.5))
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            assertLies(helper, member);
                            look[0].tick();
                        })
                .thenExecute(() -> {
                    look[0].assertLookedOnce();
                    look[0].assertKeptItsBody();
                    helper.setTime(NIGHT);
                })
                .thenIdle(5)
                .thenExecute(() -> look[0] = joinAt(helper, member, leader, 18.5, 12.5))
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            assertLies(helper, member);
                            look[0].tick();
                        })
                .thenExecute(() -> look[0].assertDidNotLook("sleeps"))
                .thenSucceed();
    }

    /**
     * The member looks at a place in the east. It looks at the newcomer for its 40 ticks, and then
     * at that place again: the look at a newcomer does not touch the look target.
     */
    public static void aLookAtANewcomerComesBeforeTheLookTargetAndLeavesIt(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 2.5, 20.5);
        Dinosaur member = memberAt(helper, 12.5, 12.5);
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        PositionTracker target = lookEast(helper, member);
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> member.setNoAi(false))
                .thenWaitUntil(() -> assertLooksAt(helper, member, target))
                .thenExecute(() -> look[0] = joinAt(helper, member, leader, 12.5, 5.5))
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            look[0].tick();
                            assertHasLookTarget(helper, member, target);
                        })
                .thenExecute(() -> {
                    look[0].assertLookedOnce();
                    assertLooksAt(helper, member, target);
                })
                .thenSucceed();
    }

    /** The walk to water or food leaves its look target behind when the animal lies down. */
    public static void aMemberThatLiesLooksAtANewcomerAndNotAtItsOldLookTarget(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 2.5, 20.5);
        Dinosaur member = memberAt(helper, 12.5, 12.5);
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        PositionTracker target = lookEast(helper, member);
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    makeTired(member);
                    member.setNoAi(false);
                })
                .thenWaitUntil(() -> assertLies(helper, member))
                .thenExecuteFor(20, () -> assertLooksAtNothing(helper, member))
                .thenExecute(() -> look[0] = joinAt(helper, member, leader, 12.5, 5.5))
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            look[0].tick();
                            assertHasLookTarget(helper, member, target);
                        })
                .thenExecute(() -> {
                    look[0].assertLookedOnce();
                    assertLooksAtNothing(helper, member);
                })
                .thenSucceed();
    }

    /** A second member stands beside the end of the wall, and it looks. */
    public static void aMemberBehindAWallDoesNot(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        for (int x = 0; x <= 12; x++) {
            for (int y = 1; y <= 4; y++) {
                helper.setBlock(new BlockPos(x, y, 9), Blocks.STONE);
            }
        }
        Dinosaur leader = leaderAt(helper, 20.5, 19.5);
        Dinosaur behind = memberAt(helper, 5.5, 14.5);
        Dinosaur inSight = memberAt(helper, 17.5, 9.5);
        formHerd(helper, leader, List.of(leader, behind, inSight));
        ChunkLoadWatch.guard(helper);
        List<Look> looks = new ArrayList<>();
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    Dinosaur newcomer = newcomerAt(helper, 5.5, 4.5);
                    for (Dinosaur member : List.of(behind, inSight)) {
                        member.setNoAi(false);
                        looks.add(new Look(helper, member, newcomer));
                    }
                    joinHerd(helper, newcomer, leader);
                })
                .thenExecuteFor(LOOKS_OVER_TICKS, () -> looks.forEach(Look::tick))
                .thenExecute(() -> {
                    looks.get(0).assertDidNotLook("stands behind a wall");
                    looks.get(1).assertLookedOnce();
                })
                .thenSucceed();
    }

    /**
     * A lane 2 wide is too narrow to turn in. A body that turned there for a look would back into
     * the wall on a slant.
     */
    public static void aMemberInALaneLooksAndKeepsItsBody(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        for (int z = 8; z <= 19; z++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(new BlockPos(10, y, z), Blocks.STONE);
                helper.setBlock(new BlockPos(13, y, z), Blocks.STONE);
            }
        }
        Dinosaur leader = leaderAt(helper, 20.5, 19.5);
        Dinosaur member = memberAt(helper, 12, 14.5);
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> member.setNoAi(false))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                member.getMoveControl() instanceof HerdMoveControl control
                                        && control.tightGround(),
                                "the lane is no tight ground"))
                .thenExecute(() -> look[0] = joinAt(helper, member, leader, 12, 4.5))
                .thenExecuteFor(LOOKS_OVER_TICKS, () -> look[0].tick())
                .thenExecute(() -> {
                    look[0].assertLookedOnce();
                    look[0].assertKeptItsBody();
                })
                .thenSucceed();
    }

    /**
     * A Triceratops stands along a wall, its middle one block from it, with open ground at its
     * other side. When it turned right to the newcomer there, its rear would go into the wall.
     */
    public static void aMemberAlongAWallTurnsOnlyAsFarAsTheWallAllows(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        for (BlockPos pos : BlockPos.betweenClosed(9, 1, 4, 9, 4, 20)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur leader = BabyGameTests.still(helper, type, 1, BabyGameTests.at(19.5, 20.5));
        Dinosaur member =
                BabyGameTests.still(helper, type, MEMBER_SIZE, BabyGameTests.at(11, 12.5));
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        double wall = member.getX() - 1;
        Look[] look = new Look[1];
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    member.setNoAi(false);
                    Dinosaur newcomer =
                            BabyGameTests.still(
                                    helper, type, NEWCOMER_SIZE, BabyGameTests.at(21, 12.5));
                    look[0] = new Look(helper, member, newcomer);
                    joinHerd(helper, newcomer, leader);
                })
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            look[0].tick();
                            double inWall = wall - westEdgeOfRear(member);
                            helper.assertTrue(
                                    inWall <= IN_WALL_BLOCKS,
                                    "its rear is " + inWall + " blocks in the wall");
                        })
                .thenExecute(() -> look[0].assertLookedOnce())
                .thenSucceed();
    }

    /** The west edge of the rear box of the trunk, by the yaw of the drawn body. */
    private static double westEdgeOfRear(Dinosaur animal) {
        BodySpine.TrunkBox rear = animal.bodySpine().rear();
        double yaw = Math.toRadians(animal.yBodyRot);
        double middle = animal.getX() - Math.sin(yaw) * rear.ahead() * BodyMass.sizeRatio(animal);
        return middle - rear.side() * BodyMass.sizeRatio(animal) / 2;
    }

    /**
     * The leader stands 2.9 blocks behind the member and faces it. With its whole turn the member
     * would come under the least gap between two animals, and it would walk aside.
     */
    public static void aMemberWithAMateRightBehindItTurnsOnlyAsFarAsThereIsRoom(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 12.5, 11.6);
        Dinosaur member = memberAt(helper, 12.5, 14.5);
        formHerd(helper, leader, List.of(leader, member));
        ChunkLoadWatch.guard(helper);
        Look[] look = new Look[1];
        Vec3 place = member.position();
        helper.startSequence()
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> look[0] = joinAt(helper, member, leader, 12.5, 4.5))
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            look[0].tick();
                            double spare = HerdSpacing.spareGapOf(member, leader);
                            helper.assertTrue(spare >= 0, "it comes too near: " + spare);
                        })
                .thenExecute(() -> {
                    look[0].assertLookedOnce();
                    double off = degreesOff(member, look[0].newcomer);
                    helper.assertTrue(off < 110, "it still stands " + off + " degrees off");
                    helper.assertTrue(
                            member.position().distanceTo(place) < STANDS_BLOCKS, "it walked aside");
                })
                .thenSucceed();
    }

    /**
     * A leader and one follower that graze by themselves. In a larger herd a follower can stand for
     * a while on its way to its graze spot, or find a spot at any time, and then it walks in its
     * look with no link to the newcomer. Here the follower finds a spot at its first try, the test
     * puts it there, and it keeps the spot for longer than the test takes. So only the newcomer can
     * make one of the two walk.
     */
    public static void noMemberWalksForIt(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur leader = leaderAt(helper, 12.5, 12.5);
        Dinosaur follower = memberAt(helper, 8.5, 12.5);
        List<Dinosaur> herd = List.of(leader, follower);
        formHerd(helper, leader, herd);
        // The small area of the other tests has no place for a spot beside the leader.
        GroupManager.groupOf(leader).setAreaScale(PLAY_AREA_SCALE);
        // The leader sets off on no walk of its own.
        BabyGameTests.stopStrolls(leader);
        herd.forEach(animal -> animal.setNoAi(false));
        ChunkLoadWatch.guard(helper);
        List<Look> looks = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> putOnItsSpot(helper, follower))
                .thenIdle(SETTLED_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(
                            helper.getTick() <= LAST_JOIN_TICK, "the follower found a spot late");
                    Dinosaur newcomer = newcomerBehind(helper, leader, follower);
                    for (Dinosaur member : herd) {
                        looks.add(new Look(helper, member, newcomer));
                    }
                    joinHerd(helper, newcomer, leader);
                })
                .thenExecuteFor(
                        LOOKS_OVER_TICKS,
                        () -> {
                            looks.forEach(Look::tick);
                            looks.forEach(look -> assertDoesNotWalkTo(helper, look));
                        })
                .thenExecute(() -> {
                    for (Look look : looks) {
                        look.assertLookedOnce();
                        look.assertStood();
                    }
                })
                .thenSucceed();
    }

    // The set-up.

    /** An adult with no AI. It leads, because it is larger than the others. */
    private static Dinosaur leaderAt(GameTestHelper helper, double x, double z) {
        return BabyGameTests.still(helper, EntityInit.GALLIMIMUS.get(), 1, BabyGameTests.at(x, z));
    }

    /** A member that faces south, away from the newcomers. It has no AI until its test begins. */
    private static Dinosaur memberAt(GameTestHelper helper, double x, double z) {
        return BabyGameTests.still(
                helper, EntityInit.GALLIMIMUS.get(), MEMBER_SIZE, BabyGameTests.at(x, z));
    }

    private static Dinosaur newcomerAt(GameTestHelper helper, double x, double z) {
        return BabyGameTests.still(
                helper, EntityInit.GALLIMIMUS.get(), NEWCOMER_SIZE, BabyGameTests.at(x, z));
    }

    /** Makes one herd of animals that have none, now. */
    private static void formHerd(GameTestHelper helper, Dinosaur leader, List<Dinosaur> animals) {
        animals.forEach(animal -> runJoinStep(helper, animal));
        DinoGroup herd = HerdGameTests.herdOf(animals);
        helper.assertTrue(herd != null, "the animals are no herd");
        helper.assertTrue(GroupManager.isLeader(leader), "the largest animal does not lead");
    }

    /** Wakes a member, and a newcomer joins its herd at a place, now. */
    private static Look joinAt(
            GameTestHelper helper, Dinosaur member, Dinosaur leader, double x, double z) {
        member.setNoAi(false);
        Dinosaur newcomer = newcomerAt(helper, x, z);
        Look look = new Look(helper, member, newcomer);
        joinHerd(helper, newcomer, leader);
        return look;
    }

    private static void joinHerd(GameTestHelper helper, Dinosaur newcomer, Dinosaur leader) {
        runJoinStep(helper, newcomer);
        helper.assertTrue(
                newcomer.hasGroup()
                        && GroupManager.groupOf(newcomer) == GroupManager.groupOf(leader),
                "the newcomer did not join the herd");
        helper.assertTrue(GroupManager.isLeader(leader), "the newcomer leads the herd");
    }

    private static void runJoinStep(GameTestHelper helper, Dinosaur animal) {
        ServerLevel level = helper.getLevel();
        new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
    }

    private static void makeTired(Dinosaur animal) {
        DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal) * 0.1F);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
    }

    /** Gives a member a look target 8 blocks east of it, as a walk to water or food does. */
    private static PositionTracker lookEast(GameTestHelper helper, Dinosaur member) {
        PositionTracker target = new BlockPosTracker(member.blockPosition().east(8));
        BrainUtil.setMemory(member, MemoryModuleType.LOOK_TARGET, target);
        assertHasLookTarget(helper, member, target);
        return target;
    }

    /**
     * A newcomer 5 blocks from the leader, on the side where the follower is not. The graze spot is
     * 8.2 blocks from the leader at most, so both are near enough to look at it, and it stands in
     * the way of none.
     */
    private static Dinosaur newcomerBehind(
            GameTestHelper helper, Dinosaur leader, Dinosaur follower) {
        Vec3 away = leader.position().subtract(follower.position()).normalize().scale(5);
        Vec3 place = helper.relativeVec(leader.position().add(away));
        return newcomerAt(helper, place.x, place.z);
    }

    /** Puts a follower on its graze spot as soon as it has picked one. */
    private static void putOnItsSpot(GameTestHelper helper, Dinosaur follower) {
        DinoGroup herd = GroupManager.groupOf(follower);
        double x = herd.spotX(follower.getUUID());
        double z = herd.spotZ(follower.getUUID());
        helper.assertFalse(Double.isNaN(x), follower + " has no graze spot");
        follower.setPos(x, follower.getY(), z);
    }

    // Checks.

    /** Whether the look control turned to the eyes of the newcomer in this tick. */
    private static boolean wantsToLookAt(Dinosaur member, Dinosaur newcomer) {
        return wantsToLookAt(member, newcomer.getEyePosition());
    }

    private static boolean wantsToLookAt(Dinosaur member, Vec3 point) {
        LookControl look = member.getLookControl();
        Vec3 wanted = new Vec3(look.getWantedX(), look.getWantedY(), look.getWantedZ());
        return look.isLookingAtTarget() && wanted.distanceTo(point) < 0.01;
    }

    private static void assertLooksAt(
            GameTestHelper helper, Dinosaur member, PositionTracker target) {
        helper.assertTrue(
                wantsToLookAt(member, target.currentPosition()),
                member + " does not look at its look target");
    }

    private static void assertLooksAtNothing(GameTestHelper helper, Dinosaur member) {
        helper.assertFalse(member.getLookControl().isLookingAtTarget(), member + " looks around");
    }

    private static void assertHasLookTarget(
            GameTestHelper helper, Dinosaur member, PositionTracker target) {
        helper.assertTrue(
                BrainUtil.getMemory(member, MemoryModuleType.LOOK_TARGET) == target,
                "the look target of " + member + " has changed");
    }

    /** How far the body of the member is turned away from the newcomer, in degrees. */
    private static double degreesOff(Dinosaur member, Dinosaur newcomer) {
        Vec3 way = newcomer.position().subtract(member.position());
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        return Mth.degreesDifferenceAbs(member.yBodyRot, (float) yaw);
    }

    private static void assertLies(GameTestHelper helper, Dinosaur member) {
        helper.assertTrue(member.isResting(), member + " does not lie");
    }

    private static void assertDoesNotWalkTo(GameTestHelper helper, Look look) {
        WalkTarget walk = BrainUtil.getMemory(look.member, MemoryModuleType.WALK_TARGET);
        helper.assertFalse(
                walk != null
                        && walk.getTarget() instanceof EntityTracker tracker
                        && tracker.getEntity() == look.newcomer,
                look.member + " walks to the newcomer");
    }
}
