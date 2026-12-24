package net.dumbcode.projectnublar.client.vehicle;

import net.minecraft.client.Minecraft;

/**
 * The way from {@link LoopSet} to the sound engine of the game. A unit test gives an engine of its
 * own that plays nothing. Client thread only.
 */
interface SoundOut {
    /** The sound engine of the game. */
    SoundOut GAME =
            new SoundOut() {
                @Override
                public void play(VehicleLoop sound) {
                    Minecraft.getInstance().getSoundManager().play(sound);
                }

                @Override
                public boolean isActive(VehicleLoop sound) {
                    return Minecraft.getInstance().getSoundManager().isActive(sound);
                }

                @Override
                public void stop(VehicleLoop sound) {
                    Minecraft.getInstance().getSoundManager().stop(sound);
                }
            };

    /**
     * Starts a sound. The engine can refuse it, for example when too many sounds play.
     *
     * @param sound a sound that has not played yet
     */
    void play(VehicleLoop sound);

    /** Returns whether the engine plays a sound. It drops one when the sounds are loaded anew. */
    boolean isActive(VehicleLoop sound);

    /** Ends a sound at once. */
    void stop(VehicleLoop sound);
}
