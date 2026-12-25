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
    // "Extracting DNA 100 %" has 17 glyphs at most six pixels wide, plus three
    // four-pixel spaces. The frame, dot and gaps add 18 pixels. Allow 132 in all.
    private static final int HALF_PANEL_PIXELS = 66;
    // The server has no camera. At 110 degrees, six screen pixels per five font
    // pixels on a 480-pixel screen need tan(55 degrees) / 200 blocks per pixel
    // for each block of depth.
    private static final double HALF_WIDTH_PER_BLOCK =
            HALF_PANEL_PIXELS * Math.tan(Math.toRadians(55)) / 200;
    private static final double PARTICLE_RADIUS = 0.375;
    /** Start value. Keep the puff within one block of the machine's outline. */
    private static final double MAX_GAP = 1;
    private static final double PANEL_ABOVE_TOP = 0.5;
    /**
     * How far behind the panels a puff starts, seen from the player, in blocks. The panels hide
     * what is behind them, so in a tight row the smoke never covers the panel of the next machine.
     * A start value: more than the radius of a particle and its drift.
     */
    private static final double BEHIND_PANEL = 1;
    /**
     * How far above the top of the machine a puff starts, in blocks. A start value: vanilla's
     * lava fizz starts its smoke 0.2 above the block.
     */
    private static final double HEIGHT_ABOVE_TOP = 0.2;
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

    FaultSmoke() {}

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
     * Sends one puff beside the panel to each player who can see it. The client scatters a
     * nonzero spread on a Gaussian curve with no limit. Start every particle at the vent.
     *
     * @param level   the machine's level
     * @param machine the master's block
     * @param master  the master cell
     * @param facing  the machine's facing
     */
    static void send(ServerLevel level, MachineBlock machine, BlockPos master, Direction facing) {
        // The last cell is the corner of the footprint across from the master, for any facing.
        BlockPos far = machine.cellPos(master, facing, machine.definition().cellCount() - 1);
        var players = level.players();
        for (int i = 0; i < players.size(); i++) {
            var player = players.get(i);
            send(master, far, player.getX(), player.getEyeY(), player.getZ(),
                    (x, y, z, count, spreadX, spreadY, spreadZ, speed) ->
                            level.sendParticles(player, ParticleTypes.LARGE_SMOKE, false, false,
                                    x, y, z, count, spreadX, spreadY, spreadZ, speed));
        }
    }

    /**
     * Places the puff to the viewer's right, away from the left-aligned bars, and behind the
     * panels of a row of machines.
     */
    static void send(BlockPos master, BlockPos far, double eyeX, double eyeY, double eyeZ,
            PuffSink particles) {
        double x = (master.getX() + far.getX() + 1) / 2.0;
        double z = (master.getZ() + far.getZ() + 1) / 2.0;
        double top = Math.max(master.getY(), far.getY()) + 1;
        double dx = x - eyeX;
        double dz = z - eyeZ;
        double across = Math.hypot(dx, dz);
        double rightX = across == 0 ? 1 : -dz / across;
        double rightZ = across == 0 ? 0 : dx / across;
        double awayX = rightZ;
        double awayZ = -rightX;

        // Project the two sides of the footprint onto the same horizontal axis as the puff.
        int width = Math.abs(far.getX() - master.getX()) + 1;
        int depth = Math.abs(far.getZ() - master.getZ()) + 1;
        double edge = (width * Math.abs(rightX) + depth * Math.abs(rightZ)) / 2;
        double rise = Math.max(Math.abs(top + PANEL_ABOVE_TOP - eyeY),
                Math.abs(top + HEIGHT_ABOVE_TOP - eyeY));
        double halfPanel = Math.hypot(across, rise) * HALF_WIDTH_PER_BLOCK;
        double offset = Math.min(halfPanel + PARTICLE_RADIUS, edge + MAX_GAP);
        particles.send(x + rightX * offset + awayX * BEHIND_PANEL, top + HEIGHT_ABOVE_TOP,
                z + rightZ * offset + awayZ * BEHIND_PANEL,
                PARTICLES_PER_PUFF, 0, 0, 0, PUFF_SPEED);
    }

    /** The particle arguments for one player. */
    @FunctionalInterface
    interface PuffSink {
        void send(double x, double y, double z, int count, double spreadX, double spreadY,
                double spreadZ, double speed);
    }
}
