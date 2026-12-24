package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * What a rider reads on the screen. Each loader draws {@link #extract} as a HUD layer above the
 * hotbar ({@link #LAYER_ID}). Client thread only.
 */
public final class VehicleHud {
    /** The id of the HUD layer. */
    public static final Identifier LAYER_ID = Constants.modLoc("vehicle_hud");

    private VehicleHud() {
        throw new AssertionError("No instances");
    }

    /**
     * Draws the layer. It is empty for now.
     *
     * @param graphics the HUD's graphics
     * @param deltaTracker the time of the frame
     */
    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {}
}
