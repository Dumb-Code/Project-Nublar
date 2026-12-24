package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.platform.InputConstants;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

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

    /** The keys that ask the server for one action per press. */
    private static final Map<KeyMapping, Byte> ACTIONS =
            Map.of(
                    SEAT, VehicleActionPayload.SEAT,
                    LIGHTS, VehicleActionPayload.LIGHTS,
                    ROOF, VehicleActionPayload.ROOF,
                    WINCH, VehicleActionPayload.WINCH,
                    HORN, VehicleActionPayload.HORN);

    /** Whether each key of {@link #ALL} was down at the end of the last tick. */
    private static final boolean[] wasDown = new boolean[ALL.size()];

    private VehicleKeys() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the driving keys that the local player holds now, as the bits of {@link CarInput}: 0
     * while he rides no vehicle, and while a screen such as the chat is open. The vehicle asks in
     * its own tick, so a key acts in the tick in which it goes down.
     */
    static int held() {
        if (ridden() == null || Minecraft.getInstance().gui.screen() != null) {
            return 0;
        }
        return bit(GAS, CarInput.GAS)
                | bit(BRAKE, CarInput.BRAKE)
                | bit(LEFT, CarInput.LEFT)
                | bit(RIGHT, CarInput.RIGHT)
                | bit(HANDBRAKE, CarInput.HANDBRAKE);
    }

    private static int bit(KeyMapping key, int bit) {
        return key.isDown() ? bit : 0;
    }

    /**
     * Sends the presses since the last tick to the server, which decides whether this rider may do
     * that. A press on foot is forgotten, so it does nothing later in a car. Call it at the end of
     * each client tick.
     */
    public static void clientTick() {
        VehicleEntity vehicle = ridden();
        for (int i = 0; i < ALL.size(); i++) {
            KeyMapping key = ALL.get(i);
            boolean clicked = false;
            while (key.consumeClick()) {
                // Each call takes one press off the count.
                clicked = true;
            }
            // The game counts a key that is held down again and again; one press is one action.
            boolean pressed = clicked && !wasDown[i];
            wasDown[i] = key.isDown();
            if (pressed && vehicle != null && ACTIONS.containsKey(key)) {
                Services.NETWORK.sendToServer(
                        new VehicleActionPayload(vehicle.getId(), ACTIONS.get(key)));
            }
        }
    }

    private static @Nullable VehicleEntity ridden() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof VehicleEntity vehicle
                ? vehicle
                : null;
    }

    private static KeyMapping key(String name, int defaultKey) {
        return new KeyMapping(
                "key.projectnublar.vehicle." + name,
                InputConstants.Type.KEYSYM,
                defaultKey,
                CATEGORY);
    }
}
