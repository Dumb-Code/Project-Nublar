package net.dumbcode.projectnublar.gametest.power;

import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.dumbcode.projectnublar.power.api.PowerConsumer;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.power.api.PowerLine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The GameTest consumer has a {@value #CAPACITY_FE} FE buffer and a saved {@code powered} flag. Its
 * drain and rated draw each default to a low-security fence post's {@value #DRAW_FE_PER_TICK} FE
 * per tick. A test may set them independently. It saves its energy and the flag, and counts the
 * energy received and drained since it was made.
 *
 * <p>It drains while a network feeds it (a fill call with energy since its last tick, even when its
 * buffer was full and took nothing) or while it is not powered, so it runs on its own charge after
 * its networks lose power. A powered consumer that no network feeds drains nothing: its network
 * keeps its last state while a generator is away (grid memory) and calls no fill, and the consumer
 * keeps its flag and its energy, as a fence post keeps its last power state.
 *
 * <p>It tells the power networks when it loads or leaves ({@link PowerHooks}). It offers nothing to
 * a loader's energy lookup.
 *
 * <p>Game-thread only, as every block entity.
 */
public final class TestConsumerBlockEntity extends BlockEntity implements PowerConsumer {
    /** The buffer size in FE. */
    public static final int CAPACITY_FE = 350;

    /** The default drain and rated draw in FE per tick. */
    public static final int DRAW_FE_PER_TICK = 10;

    private static final String ENERGY_TAG = "energy";
    private static final String POWERED_TAG = "powered";

    private final DefaultEnergyStorage storage = new DefaultEnergyStorage(CAPACITY_FE);
    private boolean powered;
    private long drainedFe;
    private long receivedFe;
    private int drainFePerTick = DRAW_FE_PER_TICK;

    /** True when a network offered energy through a fill since the last tick; not saved. */
    private boolean filledSinceTick;

    /** The rated draw in FE per tick; {@link #DRAW_FE_PER_TICK} unless a test sets it. */
    private int ratedDrawFePerTick = DRAW_FE_PER_TICK;

    /**
     * Makes the block entity of a consumer block.
     *
     * @param pos the block's position
     * @param state the block's state
     */
    public TestConsumerBlockEntity(BlockPos pos, BlockState state) {
        super(PowerTestInit.CONSUMER_BLOCK_ENTITY.get(), pos, state);
    }

    /**
     * Drains up to the configured amount from the buffer when a network fed it since the last tick
     * or the consumer is not powered; the server ticker.
     */
    static void serverTick(
            Level level, BlockPos pos, BlockState state, TestConsumerBlockEntity consumer) {
        boolean filled = consumer.filledSinceTick;
        consumer.filledSinceTick = false;
        if (consumer.powered && !filled) {
            return;
        }
        int drained = consumer.storage.drain(consumer.drainFePerTick, false);
        if (drained > 0) {
            consumer.drainedFe += drained;
            consumer.setChanged();
        }
    }

    /** Returns the energy that the consumer drained since it was made, in FE; not saved. */
    public long drainedFe() {
        return this.drainedFe;
    }

    /** Returns the total FE the buffer accepted since the consumer was made. */
    public long receivedFe() {
        return this.receivedFe;
    }

    /**
     * Sets the drain for each server tick without changing the rated draw. The drain is not saved.
     *
     * @param drainFePerTick the maximum FE to drain per tick, zero to keep all received energy
     * @throws IllegalArgumentException if the drain is negative
     */
    public void setDrainFePerTick(int drainFePerTick) {
        if (drainFePerTick < 0) {
            throw new IllegalArgumentException(
                    "the consumer at " + this.worldPosition + ": drain " + drainFePerTick + " FE");
        }
        this.drainFePerTick = drainFePerTick;
    }

    /** Returns the energy in the buffer, in FE. */
    public int energyFe() {
        return this.storage.getEnergy();
    }

    /** Returns the saved {@code powered} flag. */
    public boolean isPowered() {
        return this.powered;
    }

    /**
     * Sets the saved flag. The power network sets it through {@link #powerLineChanged}.
     *
     * @param powered the new flag
     */
    public void setPowered(boolean powered) {
        if (this.powered != powered) {
            this.powered = powered;
            setChanged();
        }
    }

    /**
     * Sets the rated draw without changing the drain. A change tells the power networks ({@link
     * PowerHooks#demandChanged}). The draw is not saved.
     *
     * @param drawFePerTick the rated draw in FE per tick, at least 0
     * @throws IllegalArgumentException if {@code drawFePerTick} is below 0
     */
    public void setRatedDrawFePerTick(int drawFePerTick) {
        if (drawFePerTick < 0) {
            throw new IllegalArgumentException(
                    "the consumer at " + this.worldPosition + ": draw " + drawFePerTick + " FE");
        }
        if (this.ratedDrawFePerTick != drawFePerTick) {
            this.ratedDrawFePerTick = drawFePerTick;
            PowerHooks.demandChanged(this.level, this.worldPosition);
        }
    }

    @Override
    public int ratedDrawFePerTick() {
        return this.ratedDrawFePerTick;
    }

    @Override
    public int roomFe() {
        return this.storage.getCapacity() - this.storage.getEnergy();
    }

    /** Sets the saved flag ({@link #setPowered}). */
    @Override
    public void powerLineChanged(PowerLine line) {
        setPowered(line == PowerLine.LIT);
    }

    /**
     * Puts up to {@code amountFe} in the buffer. An offer above 0 counts as a feed for the next
     * drain even when the full buffer takes nothing, so a full, powered consumer that loads from a
     * save drains again.
     */
    @Override
    public int fill(int amountFe) {
        if (amountFe > 0) {
            this.filledSinceTick = true;
        }
        int filled = this.storage.fill(amountFe, false);
        if (filled > 0) {
            this.receivedFe += filled;
            setChanged();
        }
        return filled;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(ENERGY_TAG, this.storage.getEnergy());
        output.putBoolean(POWERED_TAG, this.powered);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.storage.setEnergy(Math.clamp(input.getIntOr(ENERGY_TAG, 0), 0, CAPACITY_FE));
        this.powered = input.getBooleanOr(POWERED_TAG, false);
    }

    /** Marks the block entity removed and tells the power networks. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }

    /** Marks the block entity in the level again and tells the power networks. */
    @Override
    public void clearRemoved() {
        super.clearRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }
}
