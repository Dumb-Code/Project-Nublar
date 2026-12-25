package net.dumbcode.projectnublar.client.machine;

import java.util.List;
import net.dumbcode.projectnublar.item.AdvancedGeneratorItem;
import net.dumbcode.projectnublar.machine.rule.PlacementCells.Cell;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Placement outlines for the local player. Call only inside the client tick. */
public final class PlacementBoxes {
    /** Start value for the time a failed machine click marks blocked cells. */
    private static final int BLOCKED_SHOW_MILLIS = 3000;

    /** Start value for the green outline of a free cell. */
    private static final int FREE_COLOUR = 0xFF55FF55;

    /** Start value for the red outline of a blocked cell. */
    private static final int BLOCKED_COLOUR = 0xFFFF5555;

    /** Start value for the line width in pixels. */
    private static final float LINE_WIDTH = 2.5F;

    /** Start value in blocks to keep the lines off the floor. */
    private static final float INSET = 1.0F / 64.0F;

    private static final GizmoStyle FREE = GizmoStyle.stroke(FREE_COLOUR, LINE_WIDTH);
    private static final GizmoStyle BLOCKED = GizmoStyle.stroke(BLOCKED_COLOUR, LINE_WIDTH);

    private PlacementBoxes() {
        throw new AssertionError("No instances");
    }

    /** Shows the cells at the aimed top face for the first hand that holds a generator. */
    public static void clientTick(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null
                || minecraft.level == null
                || !(minecraft.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK
                || hit.getDirection() != Direction.UP
                || !minecraft.level.tickRateManager().runsNormally()) {
            return;
        }
        if (!showHeld(player, InteractionHand.MAIN_HAND, hit)) {
            showHeld(player, InteractionHand.OFF_HAND, hit);
        }
    }

    private static boolean showHeld(Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!AdvancedGeneratorItem.placesGenerator(stack)) {
            return false;
        }
        var context = new BlockPlaceContext(player, hand, stack, hit);
        showPreview(AdvancedGeneratorItem.placementCells(context));
        return true;
    }

    private static void showPreview(List<Cell> cells) {
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            if (cell.free()) {
                Gizmos.cuboid(cell.pos(), -INSET, FREE);
            } else {
                blockedBox(cell);
            }
        }
    }

    /** Marks only the blocked cells for a short time after a failed machine click. */
    public static void showBlocked(List<Cell> cells) {
        for (Cell cell : cells) {
            if (!cell.free()) {
                blockedBox(cell).persistForMillis(BLOCKED_SHOW_MILLIS);
            }
        }
    }

    private static GizmoProperties blockedBox(Cell cell) {
        // An inset outline would otherwise be hidden inside a solid block.
        return Gizmos.cuboid(cell.pos(), -INSET, BLOCKED).setAlwaysOnTop();
    }
}
