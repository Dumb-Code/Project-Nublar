package net.dumbcode.projectnublar.gametest.power;

import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The block entity of the GameTest cable. At each server tick it first takes energy from its six
 * neighbours through the loader's energy lookup ({@code IPlatformHelper.extractEnergy}), asking
 * each for all that it can give, then offers all that it holds to its neighbours through the same
 * lookup ({@code IPlatformHelper.insertEnergy}); the neighbours are asked in {@link Direction}
 * order and each takes what it accepts. It has no size and no rate limit of its own, so it stands
 * in for the hungriest cable of another mod: what it cannot pass on it keeps.
 *
 * <p>By default the cable exposes no storage and counts its own pulls and pushes. A test can call
 * {@link #receiveOnly} on a new cable to disable both and measure only incoming pushes through the
 * loader's energy lookup. Neither mode joins a power network or saves any data.
 *
 * <p>Game-thread only, as every block entity.
 */
public final class TestCableBlockEntity extends BlockEntity implements BalmEnergyStorageProvider {
    private static final Direction[] DIRECTIONS = Direction.values();

    /** The six blocks next to the cable, by {@link Direction#get3DDataValue()}. */
    private final BlockPos[] neighbours = new BlockPos[DIRECTIONS.length];

    private int heldFe;
    private long takenFe;
    private long givenFe;
    private @Nullable EnergyStorage receiver;

    /**
     * Makes the block entity of a cable block.
     *
     * @param pos the block's position
     * @param state the block's state
     */
    public TestCableBlockEntity(BlockPos pos, BlockState state) {
        super(PowerTestInit.CABLE_BLOCK_ENTITY.get(), pos, state);
        for (Direction side : DIRECTIONS) {
            this.neighbours[side.get3DDataValue()] = pos.relative(side);
        }
    }

    /** Makes a freshly placed cable accept pushes without initiating any transfers. */
    void receiveOnly() {
        this.receiver = new DefaultEnergyStorage(Integer.MAX_VALUE, Integer.MAX_VALUE, 0);
    }

    @Override
    public @Nullable EnergyStorage getEnergyStorage() {
        return this.receiver;
    }

    /** Takes from the neighbours and gives to them only in the default mode. */
    static void serverTick(
            Level level, BlockPos pos, BlockState state, TestCableBlockEntity cable) {
        if (cable.receiver != null) {
            return;
        }
        cable.takeFromNeighbours(level);
        cable.giveToNeighbours(level);
    }

    /** Returns the energy that the cable took from its neighbours since it was made, in FE. */
    public long takenFe() {
        return this.takenFe;
    }

    /** Returns the energy that the cable gave to its neighbours since it was made, in FE. */
    public long givenFe() {
        return this.givenFe;
    }

    /** Returns the energy that the cable holds now, in FE. */
    public int heldFe() {
        return this.receiver == null ? this.heldFe : this.receiver.getEnergy();
    }

    /** Asks each neighbour for all that it can give, up to the room left in an {@code int}. */
    private void takeFromNeighbours(Level level) {
        for (Direction side : DIRECTIONS) {
            int room = Integer.MAX_VALUE - this.heldFe;
            if (room == 0) {
                return;
            }
            int taken =
                    Math.clamp(
                            Services.PLATFORM.extractEnergy(
                                    level,
                                    this.neighbours[side.get3DDataValue()],
                                    side.getOpposite(),
                                    room,
                                    false),
                            0,
                            room);
            this.heldFe += taken;
            this.takenFe += taken;
        }
    }

    /** Offers all that the cable holds to each neighbour in turn. */
    private void giveToNeighbours(Level level) {
        for (Direction side : DIRECTIONS) {
            if (this.heldFe == 0) {
                return;
            }
            int given =
                    Math.clamp(
                            Services.PLATFORM.insertEnergy(
                                    level,
                                    this.neighbours[side.get3DDataValue()],
                                    side.getOpposite(),
                                    this.heldFe,
                                    false),
                            0,
                            this.heldFe);
            this.heldFe -= given;
            this.givenFe += given;
        }
    }
}
