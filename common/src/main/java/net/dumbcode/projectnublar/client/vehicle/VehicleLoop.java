package net.dumbcode.projectnublar.client.vehicle;

import java.util.function.DoubleSupplier;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * A sound that follows one vehicle: a loop, or a clip that plays once. It takes its volume, its
 * pitch and its place anew in each tick.
 *
 * <p>Who rides the vehicle hears it in his ears, at the same volume in every view: the outside view
 * of the truck stands farther away than a sound carries. Everybody else hears it where the vehicle
 * is. The game lets no sound change from the one to the other. So a clip ends when its listener
 * gets in or out, and does not follow him; {@link LoopSet} starts a loop anew then.
 *
 * <p>It ends by itself, in a few soft steps, when its vehicle ticks no more: the vehicle was
 * removed or taken apart, it is out of range, its level is gone or the game is frozen. So no sound
 * can hang. It holds no vehicle, only its {@link Place}. Client thread only.
 */
final class VehicleLoop extends AbstractTickableSoundInstance {
    /** The volume that a sound loses in each tick at its end. */
    private static final float FADE_STEP = 0.25F;

    /** Where a vehicle is for the ears of this client. {@link LoopSet} writes it in each tick. */
    static final class Place {
        double x;
        double y;
        double z;

        /** Whether the listener rides this vehicle. */
        boolean inside;

        /** The ticks of the vehicle so far. When it stands still, the vehicle is gone. */
        int ticks;
    }

    private final Place place;
    private final DoubleSupplier volumeNow;
    private final DoubleSupplier pitchNow;
    private int seenTicks;
    private boolean ends;

    /**
     * Makes a sound at the volume and the pitch that the two suppliers give now.
     *
     * @param sound the id of the sound event
     * @param loops whether it plays again and again, or once
     * @param place where the vehicle is; whether the listener rides it counts at the start only
     * @param volumeNow the volume, 0 to 1
     * @param pitchNow the pitch, 1 = as recorded
     */
    VehicleLoop(
            Identifier sound,
            boolean loops,
            Place place,
            DoubleSupplier volumeNow,
            DoubleSupplier pitchNow) {
        // The engine looks a sound up by the id only.
        super(
                SoundEvent.createVariableRangeEvent(sound),
                SoundSource.NEUTRAL,
                SoundInstance.createUnseededRandom());
        this.place = place;
        this.volumeNow = volumeNow;
        this.pitchNow = pitchNow;
        looping = loops;
        delay = 0;
        relative = place.inside;
        attenuation = relative ? Attenuation.NONE : Attenuation.LINEAR;
        volume = (float) volumeNow.getAsDouble();
        pitch = (float) pitchNow.getAsDouble();
        // Also in the ears: the arrow of the subtitle points to where a sound starts. The first
        // tick, still in the same tick of the game, puts it right.
        follow();
    }

    /** True: a loop starts at volume 0, and the sliders can be at 0 for a while. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    /** Ends the sound in a few soft steps. It cannot go on after that. */
    void fadeAway() {
        ends = true;
    }

    /** The sound engine calls it once per tick, after the vehicles. */
    @Override
    public void tick() {
        ends |= place.ticks == seenTicks || (!looping && relative != place.inside);
        seenTicks = place.ticks;
        if (relative) {
            x = 0.0;
            y = 0.0;
            z = 0.0;
        } else {
            follow();
        }
        if (ends) {
            fadeOut();
        } else {
            volume = (float) volumeNow.getAsDouble();
            pitch = (float) pitchNow.getAsDouble();
        }
    }

    private void follow() {
        x = place.x;
        y = place.y;
        z = place.z;
    }

    /** The engine still has to hear the volume 0, so the end comes one tick after it. */
    private void fadeOut() {
        if (volume <= 0.0F) {
            stop();
        }
        volume = Math.max(0.0F, volume - FADE_STEP);
    }

    /** Returns the volume without that of the sound file, which only the engine knows. */
    float volumeNow() {
        return volume;
    }

    /** Returns the pitch without that of the sound file. */
    float pitchNow() {
        return pitch;
    }
}
