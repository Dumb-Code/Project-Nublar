package net.dumbcode.projectnublar;

import com.google.common.collect.MapMaker;
import java.util.concurrent.ConcurrentMap;
import net.blay09.mods.balm.platform.fluid.BalmFluidTankProvider;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.level.material.Fluid;

/**
 * Fabric's droplet view of the single mB tank of a Processor or a Sequencer. Accessed on the game
 * thread.
 */
final class MachineFluidStorage extends SnapshotParticipant<ResourceAmount<Fluid>>
        implements SingleSlotStorage<FluidVariant> {
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;
    // All cells must enlist the same snapshot participant, even in nested pipe transactions.
    // Weak values avoid retaining an unloaded machine through its storage's tank reference.
    private static final ConcurrentMap<FluidTank, MachineFluidStorage> storages =
            new MapMaker().weakKeys().weakValues().makeMap();
    private final FluidTank tank;

    private MachineFluidStorage(FluidTank tank) {
        this.tank = tank;
    }

    static void register() {
        var processor = BlockInit.PROCESSOR_MACHINE;
        var sequencer = BlockInit.SEQUENCER;
        // Fabric tries a block-specific provider before any fallback, including Balm's.
        FluidStorage.SIDED.registerForBlockEntities(
                (entity, side) -> {
                    var tank = ((BalmFluidTankProvider) entity).getFluidTank(side);
                    return tank == null
                            ? Storage.empty()
                            : storages.computeIfAbsent(tank, MachineFluidStorage::new);
                },
                processor.masterType().get(),
                processor.partType().get(),
                sequencer.masterType().get(),
                sequencer.partType().get());
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        int amountMb = wholeMillibuckets(resource, maxAmount);
        if (amountMb == 0 || !tank.canFill(0, resource.getFluid())) {
            return 0;
        }
        updateSnapshots(transaction);
        return tank.fill(0, resource.getFluid(), amountMb, false) * DROPLETS_PER_MB;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        int amountMb = wholeMillibuckets(resource, maxAmount);
        if (amountMb == 0 || !tank.canDrain(0, resource.getFluid())) {
            return 0;
        }
        updateSnapshots(transaction);
        return tank.drain(0, resource.getFluid(), amountMb, false) * DROPLETS_PER_MB;
    }

    private static int wholeMillibuckets(FluidVariant resource, long droplets) {
        StoragePreconditions.notBlankNotNegative(resource, droplets);
        // The shared tank can represent only a bare fluid and a whole number of mB.
        return resource.hasComponents()
                ? 0
                : (int) Math.min(droplets / DROPLETS_PER_MB, Integer.MAX_VALUE);
    }

    @Override
    public boolean supportsExtraction() {
        return tank.canDrain(0, tank.getFluid(0));
    }

    @Override
    public boolean isResourceBlank() {
        return tank.isEmpty(0);
    }

    @Override
    public FluidVariant getResource() {
        return FluidVariant.of(tank.getFluid(0));
    }

    @Override
    public long getAmount() {
        return tank.getAmount(0) * DROPLETS_PER_MB;
    }

    @Override
    public long getCapacity() {
        return tank.getCapacity(0) * DROPLETS_PER_MB;
    }

    @Override
    protected ResourceAmount<Fluid> createSnapshot() {
        return new ResourceAmount<>(tank.getFluid(0), tank.getAmount(0));
    }

    @Override
    protected void readSnapshot(ResourceAmount<Fluid> snapshot) {
        tank.setFluid(0, snapshot.resource(), Math.toIntExact(snapshot.amount()));
    }
}
