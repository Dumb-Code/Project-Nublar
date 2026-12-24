package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * The song of one car radio. It comes from the vehicle and goes along with it, as far as vanilla's
 * jukebox carries, and it plays once. It ends when the radio goes off, when another song starts or
 * when the vehicle is gone; a change of the level ends every sound of the game. Client thread only.
 */
final class RadioSound extends AbstractTickableSoundInstance {
    /** The volume of vanilla's jukebox. It carries 16 blocks per point: 64 blocks. */
    static final float JUKEBOX_VOLUME = 4.0F;

    /**
     * Riders hear the song from this high above the car, in blocks. The game sets the place of a
     * sound once per tick and the camera once per frame, 1.4 blocks apart at top speed. A sound
     * beside the ear would jump from one ear to the other 20 times per second.
     */
    static final double OVER_THE_RIDERS = 8.0;

    /** Who gets in or out hears the song move up or down by this per tick, in blocks. */
    private static final double GLIDE = 0.4;

    private final VehicleEntity vehicle;
    private final byte start;
    private double above;

    /**
     * Makes the sound at the place of the vehicle.
     *
     * @param vehicle the vehicle, of the client's level
     * @param song the sound of the disc
     * @param inside whether the listener rides the vehicle
     */
    RadioSound(VehicleEntity vehicle, SoundEvent song, boolean inside) {
        super(song, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.vehicle = vehicle;
        start = vehicle.radioStart();
        volume = JUKEBOX_VOLUME;
        above = inside ? OVER_THE_RIDERS : 0.0;
        follow();
    }

    /** True: a player whose slider is at 0 can turn it up in the middle of the song. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean canPlaySound() {
        return !vehicle.isSilent();
    }

    /** The sound engine calls it once per tick, after the vehicles. */
    @Override
    public void tick() {
        if (vehicle.isRemoved()
                || !vehicle.flag(VehicleEntity.RADIO_ON)
                || vehicle.radioStart() != start) {
            stop();
            return;
        }
        above = glide(above, CarRadio.isInside(vehicle));
        follow();
    }

    /** Returns the height of the song over the car one tick later. */
    static double glide(double above, boolean inside) {
        double wanted = inside ? OVER_THE_RIDERS : 0.0;
        return above + Math.clamp(wanted - above, -GLIDE, GLIDE);
    }

    /** The camera goes from the last place to this one until the next tick: the middle is best. */
    private void follow() {
        x = (vehicle.xo + vehicle.getX()) / 2.0;
        y = (vehicle.yo + vehicle.getY()) / 2.0 + above;
        z = (vehicle.zo + vehicle.getZ()) / 2.0;
    }
}
