package net.dumbcode.projectnublar.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

/**
 * The fault smoke of one machine (G11): which puffs are due, and one puff of vanilla large smoke
 * above the machine. A power loss ({@code NO_POWER} set) asks for
 * {@link MachineBlockEntity#POWER_LOSS_PUFFS} puffs, one each
 * {@link MachineBlockEntity#PUFF_INTERVAL_TICKS} from the loss
 * ({@link MachineBlockEntity#puffsDue}); the power back ({@code NO_POWER} cleared by a paid
 * tick, so the machine works again) asks for one puff and drops the loss puffs that are still to
 * come. The master's block entity keeps one and
 * asks it for the due puffs at each tick of its work loop while puffs are pending.
 * <p>
 * Server only. Game-thread only.
 */
final class FaultSmoke {
    /**
     * The large smoke particles of one puff. A start value from vanilla's lava fizz (level event
     * 1501), to look at in game.
     */
    private static final int PARTICLES_PER_PUFF = 8;
    /**
     * The spread of a puff's particles around its centre, in blocks, across the two horizontal
     * axes. A start value: vanilla's lava fizz scatters its smoke over one block.
     */
    private static final double PUFF_SPREAD_BLOCKS = 0.25;
    /**
     * How far above the top of the machine a puff starts, in blocks. A start value: vanilla's
     * lava fizz starts its smoke 0.2 above the block.
     */
    private static final double PUFF_HEIGHT_BLOCKS = 0.2;
    /** The particles' speed: none, as in vanilla's lava fizz; large smoke rises on its own. */
    private static final double PUFF_SPEED = 0.0;
    /** The game time of no pending power loss. */
    private static final long NO_LOSS = Long.MAX_VALUE;

    /** The game time of the power loss whose puffs are still to come; {@link #NO_LOSS} for none. */
    private long powerLostAt = NO_LOSS;
    /** The puffs of the current power loss that have gone out. */
    private int lossPuffsDone;
    /** True when the puff of the power back has not gone out yet. */
    private boolean backPuffDue;

    /**
     * Starts the puffs of a power loss: the first is due now.
     *
     * @param gameTime the game time of the loss
     */
    void powerLost(long gameTime) {
        this.powerLostAt = gameTime;
        this.lossPuffsDone = 0;
        this.backPuffDue = false;
    }

    /** Asks for the one puff of the power back and drops the loss puffs still to come. */
    void powerBack() {
        this.powerLostAt = NO_LOSS;
        this.lossPuffsDone = 0;
        this.backPuffDue = true;
    }

    /** Returns true while a puff is still to come. */
    boolean pending() {
        return this.backPuffDue || this.powerLostAt != NO_LOSS;
    }

    /**
     * Returns the puffs due at a game time that have not gone out yet, and counts them as gone
     * out.
     *
     * @param gameTime the game time now
     * @return the puffs to send now, 0 or more
     */
    int takeDue(long gameTime) {
        int due = this.backPuffDue ? 1 : 0;
        this.backPuffDue = false;
        if (this.powerLostAt != NO_LOSS) {
            int done = MachineBlockEntity.puffsDue(gameTime, this.powerLostAt, this.lossPuffsDone);
            due += done - this.lossPuffsDone;
            this.lossPuffsDone = done;
            if (done >= MachineBlockEntity.POWER_LOSS_PUFFS) {
                this.powerLostAt = NO_LOSS;
            }
        }
        return due;
    }

    /**
     * Sends one puff to the players who see it: one {@code sendParticles} of
     * {@code minecraft:large_smoke}, centred over the machine's footprint, just above its top
     * row.
     *
     * @param level   the machine's level
     * @param machine the master's block
     * @param master  the master cell
     * @param facing  the machine's facing
     */
    static void send(ServerLevel level, MachineBlock machine, BlockPos master, Direction facing) {
        // The last cell is the corner of the footprint across from the master, for any facing.
        BlockPos far = machine.cellPos(master, facing, machine.definition().cellCount() - 1);
        double x = (master.getX() + far.getX() + 1) / 2.0;
        double z = (master.getZ() + far.getZ() + 1) / 2.0;
        double y = Math.max(master.getY(), far.getY()) + 1 + PUFF_HEIGHT_BLOCKS;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, PARTICLES_PER_PUFF,
                PUFF_SPREAD_BLOCKS, 0.0, PUFF_SPREAD_BLOCKS, PUFF_SPEED);
    }
}
