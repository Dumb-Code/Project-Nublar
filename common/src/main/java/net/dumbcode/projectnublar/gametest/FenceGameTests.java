package net.dumbcode.projectnublar.gametest;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of fence power. A test strings a six-block Low Security run between two posts with a
 * creative player's Wire Spool and feeds the first post from a Creative Generator. The test uses
 * the herd arena template and {@code minecraft:default}; {@code GameTestInit} registers it, and
 * {@code ModGameTestProvider} writes its test instance.
 *
 * <p><b>Time limit</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 100 for {@code
 * farpoststayspoweredwhenthebottomrowiscut} (20 + 40 ticks).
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
}
