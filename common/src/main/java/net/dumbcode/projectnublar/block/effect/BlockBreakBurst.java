package net.dumbcode.projectnublar.block.effect;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A single block's break effect for machines whose outline spans several blocks. */
public final class BlockBreakBurst {
    /** Vanilla breaks a full cube into four chips along each axis. */
    private static final int CHIP_COUNT = 64;

    private static final double SPREAD_BLOCKS = 0.25;
    private static final double SPEED = 0.05;
    private static final float BREAK_PITCH_SCALE = 0.8F;

    private BlockBreakBurst() {
        throw new AssertionError("No instances");
    }

    /**
     * Plays the break sound and sends one burst from the cell the player broke. Called on each
     * side's game thread. The player hears the sound locally and receives the server's chips.
     *
     * @throws NullPointerException if any argument is null
     */
    public static void spawn(Level level, Player player, BlockPos pos, BlockState state) {
        Objects.requireNonNull(level);
        Objects.requireNonNull(player);
        Objects.requireNonNull(pos);
        Objects.requireNonNull(state);

        // Match level event 2001's sound without spawning chips for every box in the outline.
        SoundType sound = state.getSoundType();
        level.playSound(
                player,
                pos,
                sound.getBreakSound(),
                SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F,
                sound.getPitch() * BREAK_PITCH_SCALE);

        if (level instanceof ServerLevel server) {
            Vec3 center = Vec3.atCenterOf(pos);
            server.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, state),
                    center.x,
                    center.y,
                    center.z,
                    CHIP_COUNT,
                    SPREAD_BLOCKS,
                    SPREAD_BLOCKS,
                    SPREAD_BLOCKS,
                    SPEED);
        }
    }
}
