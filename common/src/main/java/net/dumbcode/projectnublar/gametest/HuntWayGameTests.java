package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the straight run of a hunter (F2.1): it cuts the corners of its path, but it runs
 * into nothing that the path goes round, and it does not run back.
 */
public final class HuntWayGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The run of an animal with the best speed gene, as a factor of its species' run. */
    private static final double BEST_GENE = 1.3;

    /** Hungry (below 75 of 100), and far from starving. */
    private static final float HUNGRY = 50;

    /** Resistance IV: a bite takes a fifth. Prey that dies is meat, and that ends the next hunt. */
    private static final int PREY_RESISTANCE = 3;

    /** Longer than from one tick of a test to the next. */
    private static final int HELD_BITE_TICKS = 5;

    private HuntWayGameTests() {
        throw new AssertionError("No HuntWayGameTests instances");
    }

    /** Lava level with the floor on the straight line to the prey, with a free way round it. */
    public static void aHunterRunsRoundLava(GameTestHelper helper) {
        fillField(helper, 11, 13, 7, 17, Blocks.LAVA, Blocks.AIR);
        runsRoundTheField(helper);
    }

    /** As the test with lava. The fire stands on netherrack, so rain does not put it out. */
    public static void aHunterRunsRoundFire(GameTestHelper helper) {
        fillField(helper, 11, 13, 7, 17, Blocks.NETHERRACK, Blocks.FIRE);
        runsRoundTheField(helper);
    }

    private static void runsRoundTheField(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Vec3 from = new Vec3(6.5, FLOOR_Y, 12.5);
        Vec3 to = new Vec3(17.5, FLOOR_Y, 12.5);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
            Run run = new Run(helper, type);
            sequence.thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> run.start(from, to))
                    .thenWaitUntil(run::assertArrivesUnhurt)
                    .thenExecute(run::end);
        }
        sequence.thenSucceed();
    }

    /**
     * One block of lava that flowed out to 3 blocks on each side. The hunter starts beside the
     * lava, faces it and turns away: it must not swing into it.
     */
    public static void aHunterTurnsAwayFromFlowingLava(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        helper.setBlock(new BlockPos(12, FLOOR_Y, 12), Blocks.LAVA);
        Vec3 from = new Vec3(6.5, FLOOR_Y, 12.5);
        Vec3 to = new Vec3(17.5, FLOOR_Y, 12.5);
        GameTestSequence sequence = helper.startSequence().thenIdle(100);
        for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
            Run run = new Run(helper, type);
            sequence.thenExecute(() -> run.start(from, to))
                    .thenWaitUntil(run::assertArrivesUnhurt)
                    .thenExecute(run::end);
        }
        sequence.thenExecute(() -> helper.setBlock(new BlockPos(12, FLOOR_Y, 12), Blocks.AIR))
                .thenSucceed();
    }

    /**
     * A hunter runs past a field of fire, and a blow throws it to the side of the field. The corner
     * of the field then lies between the hunter and the place that it ran to. A faster hunter must
     * look farther ahead, so each one runs a second time with the best speed gene.
     */
    public static void aHunterThrownOffItsWayRunsRoundTheCornerOfAFire(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillField(helper, 10, 14, 10, 14, Blocks.NETHERRACK, Blocks.FIRE);
        Vec3 from = new Vec3(3.5, FLOOR_Y, 8);
        Vec3 to = new Vec3(19.5, FLOOR_Y, 8);
        GameTestSequence sequence = helper.startSequence();
        for (double factor : new double[] {1, BEST_GENE}) {
            for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
                Run run = new Run(helper, type);
                sequence.thenExecuteAfter(
                                LandPathGameTests.STAND_TICKS,
                                () -> {
                                    run.start(from, to);
                                    run.speedUp(factor);
                                })
                        .thenWaitUntil(
                                () -> helper.assertTrue(run.place().x > 7.2, "it is not there"))
                        .thenExecute(() -> run.hunter().setDeltaMovement(0, 0.2, 0.8))
                        .thenWaitUntil(run::assertArrivesUnhurt)
                        .thenExecute(run::end);
            }
        }
        sequence.thenSucceed();
    }

    /**
     * The step ends the free way in front of the prey. The hunter must go on along its path there:
     * a hunter that turned back to an older place of the path ran to and fro for up to 9 seconds.
     */
    public static void aHunterDoesNotRunBackBeforePreyOnAStep(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Vec3 from = new Vec3(4.5, FLOOR_Y, 3.5);
        double slant = Math.toRadians(22.5);
        Vec3 way = new Vec3(20 * Math.cos(slant), 0, 20 * Math.sin(slant));
        BlockPos step = BlockPos.containing(from.add(way));
        for (BlockPos pos : BlockPos.betweenClosed(step.offset(-1, 0, -1), step.offset(1, 0, 1))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
            Run run = new Run(helper, type);
            sequence.thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> run.start(from, Vec3.atBottomCenterOf(step.above())))
                    .thenWaitUntil(run::assertArrivesWithoutRunningBack)
                    .thenExecute(run::end);
        }
        sequence.thenSucceed();
    }

    /**
     * A stair of four steps winds round one block, so its top lies above the first place of the
     * path. A hunter that calls the top a place to run straight at stays below it.
     */
    public static void aHunterClimbsAWindingStairToItsPrey(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        BlockPos start = new BlockPos(12, FLOOR_Y, 12);
        helper.setBlock(start.east(), Blocks.STONE);
        helper.setBlock(start.east().south().above(), Blocks.STONE);
        helper.setBlock(start.south().above(2), Blocks.STONE);
        for (int west = 0; west <= 7; west++) {
            helper.setBlock(start.above(3).west(west), Blocks.STONE);
        }
        Run run = new Run(helper, EntityInit.VELOCIRAPTOR.get());
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                run.start(
                                        Vec3.atBottomCenterOf(start),
                                        Vec3.atBottomCenterOf(start.above(4).west(7))))
                .thenWaitUntil(run::assertArrives)
                .thenExecute(run::end)
                .thenSucceed();
    }

    /**
     * Two hunters of one herd, first the leader and then the other one: the one that is hungry goes
     * to the prey and bites it. The fed one may hunt that prey with it, as a pack does, and no
     * other animal. The test holds its bite: the game drops an equal bite within 10 ticks of the
     * last one, so the bites of two hunters that bite in step can all count for the same one.
     *
     * <p>No {@link ChunkLoadWatch}: a hunter that sees no prey picks a random place up to 40 blocks
     * away, and vanilla's pick reads a block there, also in land that is not loaded.
     */
    public static void aVelociraptorWithAGroupMateStillHunts(GameTestHelper helper) {
        JourneyScenes.Scene pack =
                JourneyScenes.Scene.onTrack(helper, EntityInit.VELOCIRAPTOR.get(), 2);
        GameTestSequence sequence = helper.startSequence().thenWaitUntil(pack::join);
        for (Dinosaur hunter : List.of(pack.leader(), pack.follower(0))) {
            Dinosaur mate = hunter == pack.leader() ? pack.follower(0) : pack.leader();
            Cow[] prey = new Cow[1];
            sequence.thenExecute(
                            () -> {
                                prey[0] = spawnToughCow(helper);
                                pack.always(() -> {
                                    HerdScenes.assertOneHerd(helper, pack.animalList);
                                    LivingEntity target = BrainUtil.getTargetOfEntity(mate);
                                    helper.assertTrue(
                                            target == null || target == prey[0],
                                            "the fed mate hunts " + target);
                                    BrainUtil.setForgettableMemory(
                                            mate,
                                            MemoryModuleType.ATTACK_COOLING_DOWN,
                                            true,
                                            HELD_BITE_TICKS);
                                });
                                pack.setBars(hunter, HUNGRY, JourneyScenes.FULL);
                            })
                    .thenWaitUntil(() ->
                            helper.assertTrue(
                                    prey[0].getLastHurtByMob() == hunter,
                                    (hunter == pack.leader() ? "the leader" : "the follower")
                                            + " has not bitten the prey, it is at "
                                            + LandPathGameTests.relative(helper, hunter)))
                    .thenExecute(() -> {
                        prey[0].discard();
                        pack.setBars(hunter, JourneyScenes.FULL, JourneyScenes.FULL);
                    })
                    .thenWaitUntil(() ->
                            helper.assertTrue(
                                    BrainUtil.getTargetOfEntity(hunter) == null,
                                    "it still hunts the prey that is gone"));
        }
        sequence.thenExecute(pack::end).thenSucceed();
    }

    private static Cow spawnToughCow(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityTypes.COW, new BlockPos(22, FLOOR_Y, 12));
        cow.setNoAi(true);
        // Not more health: a hunter leaves prey alone that is stronger than it is.
        cow.addEffect(
                new MobEffectInstance(
                        MobEffects.RESISTANCE,
                        MobEffectInstance.INFINITE_DURATION,
                        PREY_RESISTANCE));
        return cow;
    }

    /**
     * A straight run ends before each block that the path search refuses or takes only at a price.
     * The body stands on the block or touches it with its feet or its head.
     */
    public static void aStraightRunEndsBeforeEachBlockThatAPathGoesRound(GameTestHelper helper) {
        BlockPos floor = new BlockPos(12, FLOOR_Y - 1, 12);
        BlockPos feet = floor.above();
        Dinosaur animal =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), feet, 1);
        assertHazard(helper, animal, floor, Blocks.STONE, false);
        for (Block block :
                List.of(
                        Blocks.WATER,
                        Blocks.LAVA,
                        Blocks.POWDER_SNOW,
                        Blocks.MAGMA_BLOCK,
                        Blocks.HONEY_BLOCK,
                        Blocks.CACTUS)) {
            assertHazard(helper, animal, floor, block, true);
        }
        helper.setBlock(
                floor,
                Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        helper.assertTrue(touchesHazard(helper, animal), "a lit campfire is a hazard");

        helper.setBlock(floor, Blocks.GRASS_BLOCK);
        assertHazard(helper, animal, feet, Blocks.SHORT_GRASS, false);
        assertHazard(helper, animal, feet, Blocks.SWEET_BERRY_BUSH, true);
        assertHazard(helper, animal, feet, Blocks.RAIL, true);
        helper.setBlock(feet, Blocks.AIR);
        helper.setBlock(floor, Blocks.STONE);
        assertHazard(helper, animal, feet.above(2), Blocks.LAVA, true);
        helper.succeed();
    }

    private static void assertHazard(
            GameTestHelper helper, Dinosaur animal, BlockPos pos, Block block, boolean isHazard) {
        helper.setBlock(pos, block);
        helper.assertValueEqual(
                touchesHazard(helper, animal), isHazard, block + " at " + pos + " is a hazard");
    }

    private static boolean touchesHazard(GameTestHelper helper, Dinosaur animal) {
        return BodyFit.touchesHazard(helper.getLevel(), animal.getBoundingBox());
    }

    /** Fills the floor of a field and what is on it. The floor lies on stone. */
    private static void fillField(
            GameTestHelper helper,
            int firstX,
            int lastX,
            int firstZ,
            int lastZ,
            Block floor,
            Block above) {
        for (int x = firstX; x <= lastX; x++) {
            for (int z = firstZ; z <= lastZ; z++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y - 2, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, FLOOR_Y - 1, z), floor);
                helper.setBlock(new BlockPos(x, FLOOR_Y, z), above);
            }
        }
    }

    /** One hunter that faces east, and one cow that stands still. */
    private static final class Run {
        /** A hunter that goes back farther than this runs back. In blocks. */
        private static final double BACK_BLOCKS = 1;

        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private @Nullable Dinosaur hunter;
        private @Nullable Cow prey;
        private double nearest = Double.MAX_VALUE;
        private boolean isHurt;
        private boolean ranBack;

        Run(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
            this.helper = helper;
            this.type = type;
        }

        void start(Vec3 from, Vec3 to) {
            this.hunter = GrowthGameTests.spawn(this.helper, this.type, LandPathGameTests.START, 1);
            this.hunter.setPos(this.helper.absoluteVec(from));
            this.hunter.setYRot(-90);
            this.hunter.setNoAi(false);
            DinoNeedsUtils.setCurrentStamina(
                    this.hunter, DinoNeedsUtils.getMaxStamina(this.hunter));
            this.prey = this.helper.spawn(EntityTypes.COW, LandPathGameTests.START);
            this.prey.setNoAi(true);
            this.prey.setPos(this.helper.absoluteVec(to));
            BrainUtil.setTargetOfEntity(this.hunter, this.prey);
        }

        /** The ground speed grows with the square of the attribute. */
        void speedUp(double factor) {
            AttributeInstance speed = this.hunter.getAttribute(Attributes.MOVEMENT_SPEED);
            speed.setBaseValue(speed.getBaseValue() * Math.sqrt(factor));
        }

        void end() {
            this.hunter.discard();
            this.prey.discard();
        }

        Dinosaur hunter() {
            return this.hunter;
        }

        Vec3 place() {
            return LandPathGameTests.relative(this.helper, this.hunter);
        }

        /** A hurt is kept, so that the test fails with this message at its end. */
        void assertArrivesUnhurt() {
            this.isHurt |=
                    this.hunter.isInLava()
                            || this.hunter.isOnFire()
                            || this.hunter.getHealth() < this.hunter.getMaxHealth();
            this.helper.assertFalse(this.isHurt, this.type + " touched the hazard");
            this.assertArrives();
        }

        /** A run back is kept, so that the test fails with this message at its end. */
        void assertArrivesWithoutRunningBack() {
            double gap = this.hunter.distanceTo(this.prey);
            this.nearest = Math.min(this.nearest, gap);
            this.ranBack |= gap > this.nearest + BACK_BLOCKS;
            this.helper.assertFalse(this.ranBack, this.type + " ran back from its prey");
            this.assertArrives();
        }

        void assertArrives() {
            this.helper.assertTrue(
                    this.hunter.isWithinMeleeAttackRange(this.prey),
                    this.type + " is not at its prey, it is at " + this.place());
        }
    }
}
