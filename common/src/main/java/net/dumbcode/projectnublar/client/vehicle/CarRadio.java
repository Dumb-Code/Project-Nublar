package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleRadio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.JukeboxSong;

/**
 * Plays the song of one car radio on this client, once per start of the radio. Who comes near while
 * a song runs hears it from its beginning. A song that has ended does not start for him, because
 * the server has switched the radio off. Client thread only.
 */
public final class CarRadio {
    /**
     * A radio starts for a player who is this near, in blocks: it carries 64. The game has at most
     * 8 places for long sounds and one is for its own music, so far cars take none.
     */
    static final double NEAR = 68.0;

    /** A song that the sound engine refuses, because too many play, waits this long. */
    static final int TICKS_BETWEEN_TRIES = 20;

    /** Vanilla's hint how to get out stands on the screen for this long. */
    static final int HINT_TICKS = 60;

    private static final int NONE = -1;

    /** The start of the radio whose song has begun here, or {@link #NONE}. */
    private int played = NONE;

    /** The start of the radio whose name this player has seen, or {@link #NONE}. */
    private int told = NONE;

    private int wait;
    private int insideTicks;

    CarRadio() {}

    /**
     * Runs at the end of each client tick of the vehicle.
     *
     * @param vehicle the vehicle
     */
    void tick(VehicleEntity vehicle) {
        insideTicks = isInside(vehicle) ? insideTicks + 1 : 0;
        wait = Math.max(0, wait - 1);
        if (!vehicle.flag(VehicleEntity.RADIO_ON)) {
            return;
        }
        int start = vehicle.radioStart() & 0xFF;
        if (isDue(start, distanceToEar(vehicle))) {
            begin(vehicle, start);
        }
        if (tells(start)) {
            JukeboxSong song = VehicleRadio.song(vehicle);
            if (song != null) {
                Minecraft.getInstance().gui.hud.setNowPlaying(song.description());
            }
        }
    }

    /**
     * Returns whether the song must begin on this client now.
     *
     * @param start the count of the radio's starts
     * @param distance the way from the listener to the vehicle, in blocks
     */
    boolean isDue(int start, double distance) {
        return start != played && wait == 0 && distance < NEAR;
    }

    private void begin(VehicleEntity vehicle, int start) {
        JukeboxSong song = VehicleRadio.song(vehicle);
        if (song == null) {
            return;
        }
        RadioSound sound = new RadioSound(vehicle, song.soundEvent().value(), isInside(vehicle));
        SoundEngine.PlayResult result = Minecraft.getInstance().getSoundManager().play(sound);
        noteTry(start, result != SoundEngine.PlayResult.NOT_STARTED);
    }

    /** Notes whether the sound engine took the song. */
    void noteTry(int start, boolean playing) {
        if (playing) {
            played = start;
        } else {
            wait = TICKS_BETWEEN_TRIES;
        }
    }

    /**
     * Returns whether a rider sees "Now Playing" now: once per song that plays for him. When he has
     * just got in, it waits until vanilla's hint how to get out has gone.
     */
    private boolean tells(int start) {
        if (insideTicks <= HINT_TICKS || start != played || start == told) {
            return false;
        }
        told = start;
        return true;
    }

    /** Returns whether the listener rides a vehicle. */
    static boolean isInside(VehicleEntity vehicle) {
        Entity ear = Minecraft.getInstance().getCameraEntity();
        return ear != null && ear.getVehicle() == vehicle;
    }

    private static double distanceToEar(VehicleEntity vehicle) {
        return Minecraft.getInstance()
                .gameRenderer
                .mainCamera()
                .position()
                .distanceTo(vehicle.position());
    }
}
