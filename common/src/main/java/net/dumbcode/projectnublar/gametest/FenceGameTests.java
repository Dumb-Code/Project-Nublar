package net.dumbcode.projectnublar.gametest;

import java.util.Collections;
import java.util.List;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of fence power and of the light of a powered post. The power test strings a six-block
 * Low Security run between two posts with a creative player's Wire Spool and feeds the first post
 * from a Creative Generator. The light tests read every post state, and a Low Security post beside
 * a Creative Generator. These tests use the herd arena template and {@code minecraft:default}. The
 * test with a starving animal needs a growth clock environment of its own, because the animal sees
 * 35 blocks far. {@code GameTestInit} registers the tests, and {@code ModGameTestProvider} writes
 * their test instances.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 100 for {@code
 * farpoststayspoweredwhenthebottomrowiscut} (20 + 40 ticks), 20 for {@code
 * onlythepoweredtopofapostgiveslight}, 60 for {@code apoweredpostlightstheairbesideitstop}, 1,300
 * for {@code astarvinganimaldoesnotbreakafence} (2 + 1,200 ticks), 200 for {@code
 * allneedsatzerogivenopaththroughafence} (5 + 130 ticks).
 */
public final class FenceGameTests {
    /** The arena floor is template y=0; blocks stand at y=1. */
    private static final int FLOOR_Y = 1;

    private static final BlockPos GENERATOR = new BlockPos(1, FLOOR_Y, 4);
    private static final BlockPos SOURCE_POST = new BlockPos(2, FLOOR_Y, 4);
    private static final BlockPos FAR_POST = new BlockPos(8, FLOOR_Y, 4);

    /** The middle wire cell of the bottom row. */
    private static final BlockPos BOTTOM_ROW_CUT = new BlockPos(5, FLOOR_Y, 4);

    /** Blocks in a Low Security post column (fence parity F1). */
    private static final int POST_HEIGHT = 3;

    private static final int POWER_SETTLE_TICKS = 20;

    /** Longer than a full far post lasts on its own charge: 350 FE at 10 FE per tick. */
    private static final int AFTER_CUT_TICKS = 40;

    /** How long a starving animal stands beside a fence. */
    private static final int STARVING_TICKS = 1_200;

    /** From the middle of a wire to an animal beside it: near enough to break the wire. */
    private static final double BESIDE_WIRE = 1.1;

    /** The light of the top block of a powered Low Security post. */
    private static final int LOW_SECURITY_LIGHT = 10;

    /** The light of the top block of a powered High Security post. */
    private static final int HIGH_SECURITY_LIGHT = 15;

    /**
     * The most that the game dims the light through a block that is not a solid cube: 1, or 0 when
     * the block lets the sky light through.
     */
    private static final int MOST_SHAPE_DIMMING = 1;

    private FenceGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A fed fence keeps its far post powered when one wire cell of the bottom row goes, because the
     * two upper rows still connect the posts ("one fed post powers the whole connected fence"). The
     * far post stays powered on every tick of the 40 ticks after the cut.
     */
    public static void farPostStaysPoweredWhenTheBottomRowIsCut(GameTestHelper helper) {
        placeFence(helper, helper.absolutePos(SOURCE_POST), helper.absolutePos(FAR_POST));
        helper.setBlock(GENERATOR, BlockInit.CREATIVE_GENERATOR.get());

        helper.startSequence()
                .thenExecuteAfter(
                        POWER_SETTLE_TICKS,
                        () -> {
                            assertPostPowered(helper, FAR_POST, "before the cut");
                            helper.assertTrue(
                                    helper.getBlockState(BOTTOM_ROW_CUT)
                                            .is(BlockInit.ELECTRIC_FENCE.get()),
                                    "no wire cell at " + BOTTOM_ROW_CUT + " to cut");
                            helper.destroyBlock(BOTTOM_ROW_CUT);
                        })
                .thenExecuteFor(
                        AFTER_CUT_TICKS,
                        () -> assertPostPowered(helper, FAR_POST, "after the bottom-row cut"))
                .thenSucceed();
    }

    /**
     * A Velociraptor with an empty hunger bar stands at the wires of a fence with no power, and
     * sees a cow behind them.
     */
    public static void aStarvingAnimalDoesNotBreakAFence(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        BlockPos wire = TargetGameTests.WIRE_POS;
        TargetGameTests.placeElectricFence(helper);
        CompoundTag whole = TargetGameTests.saveWire(helper);
        helper.spawnWithNoFreeWill(EntityTypes.COW, wire.east(5)).setNoAi(true);
        Dinosaur animal =
                GrowthGameTests.spawn(
                        helper, EntityInit.VELOCIRAPTOR.get(), TargetGameTests.HUNTER_POS, 1);
        animal.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(wire)).add(-BESIDE_WIRE, 0, 0));
        animal.setNoAi(false);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            TargetGameTests.stopWalking(animal);
                            DinoNeedsUtils.setCurrentHunger(animal, 0);
                        })
                .thenExecuteFor(
                        STARVING_TICKS,
                        () -> {
                            helper.assertTrue(
                                    animal.isAlive() && DinoNeedsUtils.starving(animal),
                                    "the animal does not starve");
                            TargetGameTests.assertNoWishToBreakAFence(helper, animal);
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                TargetGameTests.saveWire(helper).equals(whole),
                                "the fence is broken"))
                .thenSucceed();
    }

    /**
     * The fence is 2.77 blocks high, more than a Velociraptor jumps, and it has no power. With
     * nothing left in each need bar the animal still plans no way through it.
     */
    public static void allNeedsAtZeroGiveNoPathThroughAFence(GameTestHelper helper) {
        JumpRuleGameTests.placeLowFence(helper);
        int fenceX = LandPathGameTests.BANK_X;
        BlockPos goal = new BlockPos(fenceX + 6, FLOOR_Y, LandPathGameTests.MIDDLE_ROW);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), LandPathGameTests.START, 1);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            JumpRuleGameTests.emptyNeeds(animal);
                            Path path = LandPathGameTests.findPath(helper, animal, goal);
                            helper.assertFalse(path.canReach(), "there is a way to " + goal);
                            BlockPos end = helper.relativePos(path.getEndNode().asBlockPos());
                            helper.assertTrue(end.getX() < fenceX, "the path ends at " + end);
                        })
                .thenExecuteFor(
                        LandPathGameTests.NO_WAY_TICKS,
                        () -> {
                            double x = LandPathGameTests.relative(helper, animal).x;
                            helper.assertTrue(x < fenceX + 0.5, "the animal is at x " + x);
                        })
                .thenSucceed();
    }

    /** Places two Low Security posts at absolute places and strings the wires between them. */
    public static void placeFence(GameTestHelper helper, BlockPos from, BlockPos to) {
        for (BlockPos post : List.of(from, to)) {
            helper.getLevel()
                    .setBlockAndUpdate(
                            post,
                            BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get().defaultBlockState());
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get()));
        useSpool(helper, player, from);
        useSpool(helper, player, to);
    }

    /** Uses the player's Wire Spool on the side of a post's base block, as a right-click does. */
    private static void useSpool(GameTestHelper helper, Player player, BlockPos absolute) {
        BlockHitResult hit =
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false);
        BlockState state = helper.getLevel().getBlockState(absolute);
        state.useItemOn(
                player.getMainHandItem(),
                helper.getLevel(),
                player,
                InteractionHand.MAIN_HAND,
                hit);
    }

    private static void assertPostPowered(GameTestHelper helper, BlockPos base, String when) {
        int energy =
                helper.getBlockEntity(base, BlockEntityElectricFencePole.class)
                        .getEnergyStorage()
                        .getEnergy();
        for (int row = 0; row < POST_HEIGHT; row++) {
            BlockState state = helper.getBlockState(base.above(row));
            helper.assertTrue(
                    state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                            && state.getValue(ElectricFencePostBlock.POWERED_PROPERTY),
                    "post block "
                            + base.above(row)
                            + " "
                            + when
                            + " is "
                            + state
                            + ", with "
                            + energy
                            + " FE in its pole");
        }
    }

    /**
     * Every state of both post blocks gives light only at the top block of a powered post: 10 for
     * Low Security, 15 for High Security. Every lower block and every unpowered block gives 0, and
     * no state dims the light more than a block that is not a solid cube does.
     */
    public static void onlyThePoweredTopOfAPostGivesLight(GameTestHelper helper) {
        assertLightOfEveryState(
                helper, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(), LOW_SECURITY_LIGHT);
        assertLightOfEveryState(
                helper, BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get(), HIGH_SECURITY_LIGHT);
        helper.succeed();
    }

    /**
     * A Low Security post beside a Creative Generator: once the post is powered, its top block
     * gives light 10 and the air beside the top has block light 9. The two lower blocks give none.
     */
    public static void aPoweredPostLightsTheAirBesideItsTop(GameTestHelper helper) {
        helper.setBlock(SOURCE_POST, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        helper.setBlock(GENERATOR, BlockInit.CREATIVE_GENERATOR.get());
        BlockPos top = SOURCE_POST.above(POST_HEIGHT - 1);

        helper.succeedWhen(() -> {
            assertPostPowered(helper, SOURCE_POST, "beside a Creative Generator");
            for (int row = 0; row < POST_HEIGHT - 1; row++) {
                helper.assertValueEqual(
                        lightEmission(helper, SOURCE_POST.above(row)),
                        0,
                        "the light of post block " + SOURCE_POST.above(row));
            }
            helper.assertValueEqual(
                    lightEmission(helper, top), LOW_SECURITY_LIGHT, "the light of the top");
            helper.assertValueEqual(
                    helper.getLevel()
                            .getBrightness(LightLayer.BLOCK, helper.absolutePos(top.north())),
                    LOW_SECURITY_LIGHT - 1,
                    "the block light beside the top");
        });
    }

    /** Checks every state of a post block; its top is the highest index of its column. */
    private static void assertLightOfEveryState(GameTestHelper helper, Block block, int topLight) {
        ElectricFencePostBlock post = (ElectricFencePostBlock) block;
        int top = Collections.max(post.getIndexProperty().getPossibleValues());
        for (BlockState state : post.getStateDefinition().getPossibleStates()) {
            boolean poweredTop =
                    state.getValue(ElectricFencePostBlock.POWERED_PROPERTY)
                            && state.getValue(post.getIndexProperty()) == top;
            helper.assertValueEqual(
                    stateLight(state), poweredTop ? topLight : 0, "the light of " + state);
            helper.assertTrue(
                    state.getLightDampening() <= MOST_SHAPE_DIMMING,
                    state + " dims the light by " + state.getLightDampening());
        }
    }

    // NeoForge deprecates the state's light for its form with a level and a position, which
    // common code cannot call; the post overrides neither, so both give the same light.
    @SuppressWarnings("deprecation")
    private static int stateLight(BlockState state) {
        return state.getLightEmission();
    }

    private static int lightEmission(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getLightEmission(helper.absolutePos(pos));
    }
}
