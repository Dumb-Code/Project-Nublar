package net.dumbcode.projectnublar.gametest;

import java.util.Collections;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of fence power and of the light of a powered post. The power test strings a six-block
 * Low Security run between two posts with a creative player's Wire Spool and feeds the first post
 * from a Creative Generator. The light tests read every post state, and a Low Security post beside
 * a Creative Generator. The tests use the herd arena template and {@code minecraft:default}; {@code
 * GameTestInit} registers them, and {@code ModGameTestProvider} writes their test instances.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 100 for {@code
 * farpoststayspoweredwhenthebottomrowiscut} (20 + 40 ticks), 20 for {@code
 * onlythepoweredtopofapostgiveslight}, 60 for {@code apoweredpostlightstheairbesideitstop}.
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
        helper.setBlock(SOURCE_POST, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        helper.setBlock(FAR_POST, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get()));
        useSpool(helper, player, SOURCE_POST);
        useSpool(helper, player, FAR_POST);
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

    /** Uses the player's Wire Spool on the side of a post's base block, as a right-click does. */
    private static void useSpool(GameTestHelper helper, Player player, BlockPos post) {
        BlockPos absolute = helper.absolutePos(post);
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
