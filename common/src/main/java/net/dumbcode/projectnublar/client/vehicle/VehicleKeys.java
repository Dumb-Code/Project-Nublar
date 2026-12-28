package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;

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

    /** Sounds the horn while it is held. */
    public static final KeyMapping HORN =
            new ActionKey("horn", InputConstants.KEY_H, VehicleActionPayload.HORN);

    /** Moves to the next free seat. */
    public static final KeyMapping SEAT =
            new ActionKey("seat", InputConstants.KEY_Z, VehicleActionPayload.SEAT);

    /** Looks to the rear while it is held. */
    public static final KeyMapping LOOK_BACK = key("look_back", InputConstants.KEY_C);

    /** Switches the lights. */
    public static final KeyMapping LIGHTS =
            new ActionKey("lights", InputConstants.KEY_J, VehicleActionPayload.LIGHTS);

    /** Takes the hook of the winch off what holds it. */
    public static final KeyMapping WINCH =
            new ActionKey("winch", InputConstants.KEY_R, VehicleActionPayload.WINCH);

    /** Opens or closes the Jeep's soft top. */
    public static final KeyMapping ROOF =
            new ActionKey("roof", InputConstants.KEY_Y, VehicleActionPayload.ROOF);

    /** Every vehicle key, in the order of the controls screen. */
    public static final List<KeyMapping> ALL =
            List.of(GAS, BRAKE, LEFT, RIGHT, HANDBRAKE, HORN, SEAT, LOOK_BACK, LIGHTS, WINCH, ROOF);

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
     * that, and tells it when the horn key goes up. A press on foot is forgotten, so it does
     * nothing later in a car. Call it at the end of each client tick.
     */
    public static void clientTick() {
        VehicleEntity vehicle = ridden();
        for (int i = 0; i < ALL.size(); i++) {
            if (!(ALL.get(i) instanceof ActionKey key)) {
                continue;
            }
            int presses = key.takePresses();
            boolean released = key.takeRelease();
            if (vehicle == null) {
                continue;
            }
            for (int press = 0; press < presses; press++) {
                send(vehicle, key.action);
            }
            if (released && key == HORN) {
                send(vehicle, VehicleActionPayload.HORN_OFF);
            }
        }
    }

    private static void send(VehicleEntity vehicle, byte action) {
        Services.NETWORK.sendToServer(new VehicleActionPayload(vehicle.getId(), action));
    }

    private static @Nullable VehicleEntity ridden() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof VehicleEntity vehicle
                ? vehicle
                : null;
    }

    private static KeyMapping key(String name, int defaultKey) {
        return new KeyMapping(translationKey(name), defaultKey, CATEGORY);
    }

    private static String translationKey(String name) {
        return "key.projectnublar.vehicle." + name;
    }

    /**
     * A key that asks the server for one action per press. The game's own count of clicks also
     * grows while a key is held, because the system repeats it. So this key counts how often it
     * goes down after it was up, also when that happens twice between two ticks.
     */
    static final class ActionKey extends KeyMapping {
        private final byte action;
        private boolean wasDown;
        private int presses;

        /** Whether the key has not come up again since the last press that was taken. */
        private boolean held;

        private ActionKey(String name, int defaultKey, byte action) {
            super(translationKey(name), defaultKey, CATEGORY);
            this.action = action;
        }

        /** Hears of each press, each repeat and each release at once, not once per tick. */
        @Override
        public void setDown(boolean down) {
            if (down && !wasDown) {
                presses++;
            }
            wasDown = down;
            super.setDown(down);
        }

        /** Forgets the presses too: a screen opens. */
        @Override
        protected void release() {
            super.release();
            presses = 0;
        }

        /**
         * Returns how often the player pressed the key since the last call. When a screen closes,
         * the game sets every key down that is still held. That is no press, and no click either.
         */
        int takePresses() {
            int clicks = 0;
            while (consumeClick()) {
                clicks++;
            }
            int taken = Math.min(presses, clicks);
            presses = 0;
            held |= taken > 0;
            return taken;
        }

        /**
         * Returns whether the key has come up after a press that {@link #takePresses} gave, also
         * when a screen has opened. Each press gives it once at most.
         */
        boolean takeRelease() {
            boolean released = held && !isDown();
            held &= !released;
            return released;
        }
    }
}
