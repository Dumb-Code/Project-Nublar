package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleRadio;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.EngineTone;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import org.jetbrains.annotations.Nullable;

/**
 * What the instruments of a vehicle show in one frame: the one source for the painted dashboard and
 * for the screen. {@link #of} works it out from the values of one {@link Car}.
 *
 * <p>Whoever draws it keeps one object and fills it again in each frame, so a frame makes no new
 * one. Client render thread only.
 */
final class Dashboard {
    /** A boost can bring a vehicle to this many times its top speed. */
    static final double MOST_SPEED = 1.25;

    // A slow engine turns at 700 rounds per minute and a fast one at 2800 (a guess of the page).
    private static final double IDLE_RPM = 700.0;
    private static final double MORE_RPM = 2100.0;
    private static final double RPM_STEP = 10.0;

    private static final double IDLE_PITCH = EngineTone.pitch(0.0, 0.0);
    private static final double PITCH_RANGE = EngineTone.pitch(1.0, 1.0) - IDLE_PITCH;

    /** From this length on, the line of the winch is written shorter. */
    private static final int LONG_CABLE = 10;

    /** The direction in which the vehicle rolls. */
    enum Gear {
        REVERSE("R"),
        NEUTRAL("N"),
        DRIVE("D");

        private final String letter;

        Gear(String letter) {
            this.letter = letter;
        }

        /** Returns the letter that the driver reads. */
        String letter() {
            return letter;
        }

        private static Gear of(double speed) {
            if (speed == 0.0) {
                return NEUTRAL;
            }
            return speed < 0.0 ? REVERSE : DRIVE;
        }
    }

    /** How far a drift is charged; a change of the picture goes with each step. */
    enum Charge {
        NONE,
        SMALL,
        FULL
    }

    /** What the winch does. */
    enum Winch {
        OFF,
        HOOKED,
        PULLS
    }

    /** The one message that shows; the first ones win. */
    enum Message {
        STALL,
        WINCH,
        SONG,
        NONE
    }

    /** The speed in whole blocks per second, with no sign. */
    int speed;

    Gear gear = Gear.NEUTRAL;

    /** The top speed in whole blocks per second. */
    int topSpeed;

    /** The speed as a share of the top speed, 0 to 1: the place of a needle. */
    double speedShare;

    /** How fast the engine turns, 0 to 1, as its sound tells. */
    double revs;

    /** The same in rounds per minute; 0 in a stall. */
    int rpm;

    boolean lights;
    boolean handbrake;
    Charge drift = Charge.NONE;
    Winch winch = Winch.OFF;
    Message message = Message.NONE;

    /** The length of the cable in whole blocks, and the longest one that the winch has. */
    int cable;

    int longestCable;

    /** The name of the song that the radio plays, or null. */
    @Nullable Component song;

    /**
     * Works out what the instruments show.
     *
     * @param car the values of the vehicle
     * @param out takes the result; every value is written
     * @return {@code out}
     */
    static Dashboard of(Car car, Dashboard out) {
        double most = car.topSpeed * MOST_SPEED;
        double speed = car.stalled ? 0.0 : Mth.clamp(car.speed, -most, most);
        out.speed = (int) Math.round(Math.abs(speed));
        out.gear = Gear.of(speed);
        out.topSpeed = (int) Math.round(car.topSpeed);
        out.speedShare = Math.min(1.0, Math.abs(speed) / car.topSpeed);

        double pitch = EngineTone.pitch(car.gas ? 1.0 : 0.0, out.speedShare);
        out.revs = car.stalled ? 0.0 : (pitch - IDLE_PITCH) / PITCH_RANGE;
        double rounds = IDLE_RPM + MORE_RPM * out.revs;
        out.rpm = car.stalled ? 0 : (int) (Math.round(rounds / RPM_STEP) * RPM_STEP);

        out.lights = car.lights;
        out.handbrake = car.handbrake;
        out.drift = car.driftAllowed ? car.drift : Charge.NONE;
        out.winch = car.winch;
        out.longestCable = WinchRule.shownBlocks(car.longestCable);
        // A tight cable is a hair longer than its longest, and that of a tow some blocks.
        out.cable = Math.min(WinchRule.shownBlocks(car.cable), out.longestCable);
        out.song = car.song;
        out.message = messageOf(car);
        return out;
    }

    private static Message messageOf(Car car) {
        if (car.stalled) {
            return Message.STALL;
        }
        if (car.winch != Winch.OFF) {
            return Message.WINCH;
        }
        return car.song != null ? Message.SONG : Message.NONE;
    }

    /**
     * Returns the place of a needle on a printed scale, 0 to 1. A faster vehicle leaves it at the
     * end.
     *
     * @param end the speed at the end of the scale, in blocks per second; the scale begins at 0
     */
    double speedOn(int end) {
        return Math.min(1.0, (double) speed / end);
    }

    /** Returns the text of the message, or null when there is none. It is made anew each time. */
    @Nullable
    Component messageText() {
        return switch (message) {
            case STALL -> Component.translatable("gui.projectnublar.vehicle.stalled");
            case WINCH ->
                    Component.translatable(
                            cable < LONG_CABLE
                                    ? "gui.projectnublar.vehicle.cable"
                                    : "gui.projectnublar.vehicle.cable_long",
                            cable,
                            longestCable);
            case SONG -> song;
            case NONE -> null;
        };
    }

    /** As {@link #messageText}, in the words for a narrow window. */
    @Nullable
    Component shortMessageText() {
        return switch (message) {
            case STALL -> Component.translatable("gui.projectnublar.vehicle.stalled_short");
            case WINCH ->
                    Component.translatable(
                            "gui.projectnublar.vehicle.cable_short", cable, longestCable);
            case SONG, NONE -> messageText();
        };
    }

    /** What the driver's client knows of his vehicle in one frame. It is filled again and again. */
    static final class Car {
        /** The speed in blocks per second; below 0 in reverse. */
        double speed;

        double topSpeed;

        /** Whether the driver holds the gas, or the wheels spin in a burnout. */
        boolean gas;

        boolean lights;

        /** Whether the handbrake holds the rear wheels still. */
        boolean handbrake;

        Charge drift = Charge.NONE;
        boolean driftAllowed;
        Winch winch = Winch.OFF;

        /** The length of the cable in blocks; NaN while the hook is on the bumper. */
        double cable;

        double longestCable;
        boolean stalled;

        /** The name of the song that the radio plays, or null. */
        @Nullable Component song;

        /** The disc whose name {@link #song} is: to ask a disc for it makes new objects. */
        private @Nullable ItemStack disc;

        /**
         * Reads the vehicle that the local player drives.
         *
         * @param vehicle the vehicle
         * @param partialTick the part of the running tick, 0 to 1
         */
        void read(VehicleEntity vehicle, float partialTick) {
            CarState state = vehicle.car();
            speed = Mth.lerp(partialTick, state.oldSpeed, state.speed);
            topSpeed = vehicle.kind().handling().engine().topSpeed();
            gas = (VehicleKeys.held() & CarInput.GAS) != 0 || state.burnTicks > 0;
            lights = vehicle.flag(VehicleEntity.LIGHTS);
            handbrake = state.wheelsLocked;
            drift = chargeOf(state);
            driftAllowed = vehicle.kind().handling().drift().enabled();
            winch = winchOf(vehicle);
            cable = VehicleWinch.cableLength(vehicle);
            longestCable = vehicle.kind().handling().extras().winchRange();
            stalled = VehicleTerrain.isStalled(vehicle);
            readSong(vehicle);
        }

        /** Only the driver has the gauge, and his own car is ahead of the flags of the server. */
        private static Charge chargeOf(CarState car) {
            int bits = CarModel.bits(car, CarInput.ofBits(VehicleKeys.held()));
            if ((bits & CarModel.CHARGE_FULL) != 0) {
                return Charge.FULL;
            }
            return (bits & CarModel.CHARGE_SMALL) != 0 ? Charge.SMALL : Charge.NONE;
        }

        private static Winch winchOf(VehicleEntity vehicle) {
            if (!VehicleWinch.isHooked(vehicle)) {
                return Winch.OFF;
            }
            return vehicle.flag(VehicleEntity.WINCH_PULL) ? Winch.PULLS : Winch.HOOKED;
        }

        private void readSong(VehicleEntity vehicle) {
            ItemStack playing = vehicle.flag(VehicleEntity.RADIO_ON) ? vehicle.disc() : null;
            if (playing != disc) {
                disc = playing;
                JukeboxSong found = playing == null ? null : VehicleRadio.song(vehicle);
                song = found == null ? null : found.description();
            }
        }
    }
}
