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
