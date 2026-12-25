package net.dumbcode.projectnublar.block.entity;

import java.util.Objects;
import java.util.function.Supplier;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import org.jetbrains.annotations.Nullable;

/** A generator socket that follows the current complete core. Game thread only. */
final class SocketEnergy implements EnergyStorage {
    static final EnergyStorage EMPTY = new SocketEnergy(() -> null);

    private final Supplier<@Nullable EnergyStorage> findBuffer;
    private @Nullable EnergyStorage donor;

    /** The lookup returns null while the core is absent or unfinished. */
    SocketEnergy(Supplier<@Nullable EnergyStorage> findBuffer) {
        this.findBuffer = Objects.requireNonNull(findBuffer);
    }

    @Override
    public int getEnergy() {
        var buffer = findBuffer.get();
        return buffer == null ? 0 : buffer.getEnergy();
    }

    @Override
    public int getCapacity() {
        var buffer = findBuffer.get();
        return buffer == null ? 0 : buffer.getCapacity();
    }

    @Override
    public boolean canDrain() {
        var buffer = findBuffer.get();
        return buffer != null && buffer.canDrain();
    }

    @Override
    public int drain(int maxDrain, boolean simulate) {
        var buffer = transferBuffer(simulate);
        if (buffer == null) {
            return 0;
        }
        int drained = buffer.drain(maxDrain, simulate);
        if (!simulate && drained > 0) {
            donor = buffer;
        }
        return drained;
    }

    private @Nullable EnergyStorage transferBuffer(boolean simulate) {
        var buffer = findBuffer.get();
        // Balm takes a snapshot even for a refused transfer. Once another core receives
        // a real request, its snapshot must not change the previous core.
        if (!simulate && buffer != null && buffer != donor) {
            donor = null;
        }
        return buffer;
    }

    @Override
    public void setEnergy(int energy) {
        // Both Balm bridges restore a snapshot here. The donor can be gone by then.
        if (donor != null && energy > donor.getEnergy()) {
            donor.setEnergy(energy);
        }
    }

    @Override
    public boolean canFill() {
        return false;
    }

    @Override
    public int fill(int maxFill, boolean simulate) {
        if (donor != null) {
            transferBuffer(simulate);
        }
        return 0;
    }
}
