package net.dumbcode.projectnublar.client.machine;

import com.mojang.blaze3d.platform.InputConstants;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.client.KeyMapping;

/**
 * The machine framework's key mappings, in their own "Project Nublar" category of the controls
 * screen. Each loader's client set-up registers {@link #CATEGORY} and every key, and calls
 * {@link #clientTick} at the end of each client tick.
 * <p>
 * Client thread only.
 */
public final class MachineKeys {
    /** The language key of {@link #TOGGLE_STATUS_DISPLAY}'s name. */
    public static final String TOGGLE_STATUS_DISPLAY_NAME =
            "key.projectnublar.toggle_status_display";
    /** The path of {@link #CATEGORY}'s id. */
    private static final String CATEGORY_PATH = "main";
    /** The language key of {@link #CATEGORY}'s label, as vanilla builds it from the id. */
    public static final String CATEGORY_NAME = "key.category." + Constants.MODID + "."
            + CATEGORY_PATH;

    /** The mod's key category, "Project Nublar". */
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Constants.modLoc(CATEGORY_PATH));
    /**
     * Shows or hides the status panels above the machines for this player: a press flips
     * {@code status_display.enabled} in the client file and saves it. Unbound by default (G12).
     */
    public static final KeyMapping TOGGLE_STATUS_DISPLAY = new KeyMapping(
            TOGGLE_STATUS_DISPLAY_NAME, InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), CATEGORY);

    private MachineKeys() {
        throw new AssertionError("No instances");
    }

    /**
     * Acts on the presses since the last tick: each press of {@link #TOGGLE_STATUS_DISPLAY} flips
     * the status display. Call it at the end of each client tick.
     */
    public static void clientTick() {
        while (TOGGLE_STATUS_DISPLAY.consumeClick()) {
            NublarConfig.toggleStatusDisplay();
        }
    }
}
