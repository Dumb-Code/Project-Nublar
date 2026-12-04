package net.dumbcode.projectnublar.gametest.power;

import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block entity of the GameTest cable. At each server tick it first takes energy from its six
 * neighbours through the loader's energy lookup ({@code IPlatformHelper.extractEnergy}), asking
 * each for all that it can give, then offers all that it holds to its neighbours through the same
 * lookup ({@code IPlatformHelper.insertEnergy}); the neighbours are asked in {@link Direction}
 * order and each takes what it accepts. It has no size and no rate limit of its own, so it stands
 * in for the hungriest cable of another mod: what it cannot pass on it keeps.
 *
 * <p>It offers nothing to a loader's energy lookup itself (it is no {@code
 * BalmEnergyStorageProvider}), so energy moves only by its own pulls and pushes, and it is on no
 * power network (plan decision 15). It counts the energy that it took and gave since it was made,
 * for the GameTests. It saves nothing: no GameTest reloads it.
 *
 * <p>Game-thread only, as every block entity.
 */
public final class TestCableBlockEntity extends BlockEntity {
    private static final Direction[] DIRECTIONS = Direction.values();

    /** The six blocks next to the cable, by {@link Direction#get3DDataValue()}. */
    private final BlockPos[] neighbours = new BlockPos[DIRECTIONS.length];

    private int heldFe;
    private long takenFe;
    private long givenFe;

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

    /** Takes from the neighbours, then gives to them; the server ticker. */
    static void serverTick(
            Level level, BlockPos pos, BlockState state, TestCableBlockEntity cable) {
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
        return this.heldFe;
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
