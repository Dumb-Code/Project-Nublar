package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;

/**
 * The short list of keys that a rider reads while his vehicle stands, such as "Horn [H]". Each line
 * names the key that the player has bound now. A rider reads only the keys that do something for
 * him in this vehicle. The places are those of the approved page {@code vehicle-hud} of F1.15.
 */
final class KeyList {
    /**
     * The list comes when the vehicle has not moved for this many ticks. A driver who brakes and
     * goes into reverse stands for six ticks; the list would only flash up then.
     */
    static final int STILL_TICKS = 10;

    /** The step from one line to the next, in GUI pixels. */
    static final int LINE_STEP = 10;

    /** The top of the last line above the lower edge of the window: clear of the gauge. */
    private static final int LAST_LINE = 132;

    /** The usual left edge of the lines from the right edge of the window. */
    private static final int FROM_RIGHT = 114;

    /** The left edge of the lines from the middle of a narrow window. */
    private static final int LEFT_OF_MIDDLE = 152;

    /** The widths of the approved gauges, and the free pixels at their right. */
    private static final int JEEP_GAUGE = 80;

    private static final int TRUCK_GAUGE = 85;
    private static final int GAUGE_INSET = 4;

    /** A line with a long key name ends this far from the right edge of the window. */
    private static final int LINE_INSET = 4;

    /** The hotbar with all that vanilla draws beside it ends this far from the middle. */
    private static final int HALF_HOTBAR = 120;

    private static final String GET_OUT = "gui.projectnublar.vehicle.get_out";
    private static final String WINCH_PULL = "gui.projectnublar.vehicle.winch_pull";
    private static final String WINCH_OFF = "gui.projectnublar.vehicle.winch_off";

    private KeyList() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether the list shows.
     *
     * @param wanted the setting "key_list"
     * @param stillTicks for how many ticks the vehicle has not moved; 0 while it moves
     * @param seat the seat of the rider, or −1 while the client does not know it yet
     */
    static boolean shows(boolean wanted, int stillTicks, int seat) {
        return wanted && stillTicks >= STILL_TICKS && seat >= 0;
    }

    /**
     * Returns the lines from top to bottom.
     *
     * @param kind the vehicle; a truck has no winch and no soft top
     * @param seat the seat of the rider; 0 is the driver's
     * @param hookOnBlock whether the hook of the winch is on a block: the driver then reads how to
     *     pull and how to let go
     * @param sneak the game's own key for sneaking, with which a rider gets out
     */
    static List<Component> lines(
            VehicleKind kind, int seat, boolean hookOnBlock, KeyMapping sneak) {
        List<Component> lines = new ArrayList<>();
        // The server takes the horn and the winch from the driver only (VehicleHooks.mayAct).
        boolean drives = seat == 0;
        boolean isJeep = kind == VehicleKind.JEEP;
        if (drives) {
            lines.add(line(VehicleKeys.HANDBRAKE));
            lines.add(line(VehicleKeys.HORN));
        }
        lines.add(line(VehicleKeys.LIGHTS));
        if (drives && isJeep && hookOnBlock) {
            lines.add(line(WINCH_PULL, VehicleKeys.GAS));
            lines.add(line(WINCH_OFF, VehicleKeys.WINCH));
        } else if (drives && isJeep) {
            lines.add(line(VehicleKeys.WINCH));
        }
        if (isJeep) {
            lines.add(line(VehicleKeys.ROOF));
        }
        lines.add(line(VehicleKeys.SEAT));
        lines.add(line(VehicleKeys.LOOK_BACK));
        lines.add(line(GET_OUT, sneak));
        return List.copyOf(lines);
    }

    /**
     * Returns the left edge of the lines. Where the wide gauge of the vehicle would come too near
     * to the hotbar, the window is narrow and the list stands in its left half. In a wide window
     * the list moves to the left when the name of a key is so long that its line would be cut.
     *
     * @param kind the vehicle
     * @param guiWidth the width of the window in GUI pixels
     * @param widest the width of the widest line
     */
    static int left(VehicleKind kind, int guiWidth, int widest) {
        int gauge = kind == VehicleKind.JEEP ? JEEP_GAUGE : TRUCK_GAUGE;
        int middle = guiWidth / 2;
        boolean isNarrow = guiWidth - GAUGE_INSET - gauge < middle + HALF_HOTBAR;
        return isNarrow
                ? middle - LEFT_OF_MIDDLE
                : guiWidth - Math.max(FROM_RIGHT, LINE_INSET + widest);
    }

    /**
     * Returns the top of the first line. The last one always stands at the same height.
     *
     * @param lineCount the number of lines
     * @param guiHeight the height of the window in GUI pixels
     */
    static int top(int lineCount, int guiHeight) {
        return guiHeight - LAST_LINE - (lineCount - 1) * LINE_STEP;
    }

    /** Names a key as the Controls screen does. */
    private static Component line(KeyMapping key) {
        return line(key.getName(), key);
    }

    private static Component line(String action, KeyMapping key) {
        return Component.translatable(action)
                .append(CommonComponents.SPACE)
                .append(ComponentUtils.wrapInSquareBrackets(key.getTranslatedKeyMessage()));
    }
}
