package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.KeyMapping;

/**
 * The eleven vehicle keys, under their own heading "Project Nublar: Vehicles" of the controls
 * screen. A player changes each of them without touching the vanilla key that shares its button.
 * Each loader's client set-up registers {@link #CATEGORY} and every key of {@link #ALL}.
 *
 * <p>Client thread only.
 */
public final class VehicleKeys {
    /** The heading of the vehicle keys. */
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Constants.modLoc("vehicles"));

    /** Drives forward. */
    public static final KeyMapping GAS = key("gas", InputConstants.KEY_W);

    /** Brakes, then drives in reverse. */
    public static final KeyMapping BRAKE = key("brake", InputConstants.KEY_S);

    /** Steers to the left. */
    public static final KeyMapping LEFT = key("left", InputConstants.KEY_A);

    /** Steers to the right. */
    public static final KeyMapping RIGHT = key("right", InputConstants.KEY_D);

    /** Locks the rear wheels; with steering the car drifts. */
    public static final KeyMapping HANDBRAKE = key("handbrake", InputConstants.KEY_SPACE);

    /** Sounds the horn. */
    public static final KeyMapping HORN = key("horn", InputConstants.KEY_H);

    /** Moves to the next free seat. */
    public static final KeyMapping SEAT = key("seat", InputConstants.KEY_Z);

    /** Looks to the rear while it is held. */
    public static final KeyMapping LOOK_BACK = key("look_back", InputConstants.KEY_C);

    /** Switches the lights. */
    public static final KeyMapping LIGHTS = key("lights", InputConstants.KEY_J);

    /** Hooks the winch or lets it go. */
    public static final KeyMapping WINCH = key("winch", InputConstants.KEY_R);

    /** Opens or closes the Jeep's soft top. */
    public static final KeyMapping ROOF = key("roof", InputConstants.KEY_Y);

    /** Every vehicle key, in the order of the controls screen. */
    public static final List<KeyMapping> ALL =
            List.of(GAS, BRAKE, LEFT, RIGHT, HANDBRAKE, HORN, SEAT, LOOK_BACK, LIGHTS, WINCH, ROOF);

    private VehicleKeys() {
        throw new AssertionError("No instances");
    }

    /**
     * Forgets the presses since the last tick, so a press on foot does nothing later in a car. Call
     * it at the end of each client tick.
     */
    public static void clientTick() {
        for (int i = 0; i < ALL.size(); i++) {
            KeyMapping key = ALL.get(i);
            while (key.consumeClick()) {
                // Each call takes one press off the count.
            }
        }
    }

    private static KeyMapping key(String name, int defaultKey) {
        return new KeyMapping(
                "key.projectnublar.vehicle." + name,
                InputConstants.Type.KEYSYM,
                defaultKey,
                CATEGORY);
    }
}
