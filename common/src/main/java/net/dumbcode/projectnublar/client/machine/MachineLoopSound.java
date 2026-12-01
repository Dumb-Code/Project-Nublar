package net.dumbcode.projectnublar.client.machine;

import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * The work loop sound of one machine ({@code sounds().loop()} of its definition): it plays again
 * and again at the master, in {@code SoundSource.BLOCKS}, while the machine's synced
 * {@code ACTIVE} flag is on. {@link MachineClientHooks} starts it; it stops itself at its first
 * tick after {@code ACTIVE} turns off or the block entity is removed (its block broken or its
 * chunk unloaded). Client thread only.
 */
final class MachineLoopSound extends AbstractTickableSoundInstance {
    /** The offset from a block's corner to its centre, in blocks. */
    private static final double HALF_BLOCK = 0.5;

    private final MachineBlockEntity machine;

    /**
     * Makes the loop sound of a machine, at the centre of its master cell, with no start delay.
     *
     * @param machine the machine's master block entity on the client
     * @param event   the loop sound
     */
    MachineLoopSound(MachineBlockEntity machine, SoundEvent event) {
        super(event, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.machine = machine;
        this.looping = true;
        this.delay = 0;
        BlockPos pos = machine.getBlockPos();
        this.x = pos.getX() + HALF_BLOCK;
        this.y = pos.getY() + HALF_BLOCK;
        this.z = pos.getZ() + HALF_BLOCK;
    }

    /** Stops the sound when the machine no longer works or its block entity is gone. */
    @Override
    public void tick() {
        if (this.machine.isRemoved() || !this.machine.isActive()) {
            stop();
        }
    }
}
