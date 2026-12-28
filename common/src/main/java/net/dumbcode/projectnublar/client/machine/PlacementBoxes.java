package net.dumbcode.projectnublar.client.machine;

import java.util.List;
import net.dumbcode.projectnublar.machine.rule.PlacementCells.Cell;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;

/**
 * The outlines of the cells that were in the way of a build that did not fit. Before a click, a
 * ghost shows where the build goes ({@code MachineGhost}). Call only inside the client tick.
 */
public final class PlacementBoxes {
    /** Start value for the time a failed click marks blocked cells. */
    private static final int BLOCKED_SHOW_MILLIS = 3000;

    /** Start value for the red outline of a blocked cell. */
    private static final int BLOCKED_COLOUR = 0xFFFF5555;

    /** Start value for the line width in pixels. */
    private static final float LINE_WIDTH = 2.5F;

    /** Start value in blocks to keep the lines off the floor. */
    private static final float INSET = 1.0F / 64.0F;

    private static final GizmoStyle BLOCKED = GizmoStyle.stroke(BLOCKED_COLOUR, LINE_WIDTH);

    private PlacementBoxes() {
        throw new AssertionError("No instances");
    }

    /** Marks only the blocked cells for a short time after a click that did not fit. */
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
