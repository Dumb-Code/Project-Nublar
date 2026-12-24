package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;

/**
 * The short list of keys that a rider reads while his vehicle stands, such as "Horn [H]". Each line
 * names the key that the player has bound now. A passenger reads only the keys that do something
 * for him.
 */
final class KeyList {
    /**
     * The list comes when the vehicle has not moved for this many ticks. A driver who brakes and
     * goes into reverse stands for six ticks; the list would only flash up then.
     */
    static final int STILL_TICKS = 10;

    /** The step from one line to the next, in GUI pixels. */
    static final int LINE_STEP = 10;

    /** A line of the vanilla font with its shadow, in GUI pixels. */
    private static final int LINE_HEIGHT = 9;

    /**
     * The game's own line "Press Left Shift to Dismount" shows for this many ticks after a player
     * gets in; it fades in the last twenty.
     */
    private static final int HINT_TICKS = 60;

    /** When that line has gone, the list goes down to its usual place in this many ticks. */
    private static final int DOWN_TICKS = 5;

    /**
     * The last pixel row of a list above that line, from the lower edge of the window. The line
     * stands at 72, its backdrop begins 2 pixels higher, and one pixel stays free.
     */
    private static final int ABOVE_HINT = 75;

    private static final int HINT_PADDING = 2;

    private static final String GET_OUT = "gui.projectnublar.vehicle.get_out";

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
     * @param seat the seat of the rider; 0 is the driver's
     * @param sneak the game's own key for sneaking, with which a rider gets out
     */
    static List<Component> lines(int seat, KeyMapping sneak) {
        List<Component> lines = new ArrayList<>();
        if (seat == 0) {
            // The server takes the horn from the driver only (VehicleHooks.mayAct).
            lines.add(line(VehicleKeys.HANDBRAKE));
            lines.add(line(VehicleKeys.HORN));
        }
        lines.add(line(VehicleKeys.SEAT));
        lines.add(line(VehicleKeys.LOOK_BACK));
        lines.add(line(GET_OUT, sneak));
        return List.copyOf(lines);
    }

    /**
     * Returns the game's own line for a player who gets in, which names the same key.
     *
     * @param sneak the game's own key for sneaking
     */
    static Component hint(KeyMapping sneak) {
        return Component.translatable("mount.onboard", sneak.getTranslatedKeyMessage());
    }

    /**
     * Returns whether that line, in the middle of a narrow window, reaches the list at its right.
     *
     * @param guiWidth the width of the window in GUI pixels
     * @param hintWidth the width of the line
     * @param listLeft where the lines of the list begin
     */
    static boolean hintReaches(int guiWidth, int hintWidth, int listLeft) {
        int hintLeft = guiWidth / 2 - hintWidth / 2;
        return hintLeft + hintWidth + HINT_PADDING >= listLeft;
    }

    /**
     * Returns the top of a list that the game's own line reaches. It stands above that line until
     * the line has gone, and then goes down to its usual place. A list that would leave the window
     * at the top keeps its usual place.
     *
     * @param usualTop the usual top of the list, in GUI pixels from the top of the window
     * @param lineCount the number of its lines
     * @param guiHeight the height of the window
     * @param ridingTicks the ticks since the player got in, with the part of the running one
     */
    static int topAboveHint(int usualTop, int lineCount, int guiHeight, float ridingTicks) {
        int usualBottom = usualTop + (lineCount - 1) * LINE_STEP + LINE_HEIGHT;
        int way = usualBottom - (guiHeight - ABOVE_HINT);
        if (way <= 0 || way > usualTop) {
            return usualTop;
        }
        float share = Math.clamp((HINT_TICKS + DOWN_TICKS - ridingTicks) / DOWN_TICKS, 0.0F, 1.0F);
        return usualTop - Math.round(way * share);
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
