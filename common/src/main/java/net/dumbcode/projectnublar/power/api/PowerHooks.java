package net.dumbcode.projectnublar.power.api;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Holds the power network handler that the mod's blocks call. The network package installs it once
 * at start-up ({@link #install}); until then a member change goes nowhere and a conduit connects to
 * nothing.
 *
 * <p>A member block entity (a conduit, a generator, a machine cell, the GameTest consumer) calls
 * {@link #memberChanged} from {@code clearRemoved} and {@code setRemoved}: when its block is placed
 * or broken and when its chunk loads or unloads. At a chunk load the game calls {@code
 * clearRemoved} before the chunk is in the level, so the handler may only note the position; it
 * reads the world later, at its own tick.
 *
 * <p>The handler is installed on the mod loading thread before any game thread starts, and read on
 * the server and client threads; the field is volatile, so each thread sees the installed one.
 */
public final class PowerHooks {
    /** The handler before {@link #install}: it notes nothing and connects to nothing. */
    private static final Handler NONE =
            new Handler() {
                @Override
                public void memberChanged(ServerLevel level, BlockPos pos) {}

                @Override
                public boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
                    return false;
                }
            };

    private static volatile Handler handler = NONE;

    private PowerHooks() {
        throw new AssertionError("No instances");
    }

    /**
     * Installs the power network handler; the loader entry points call it once at start-up.
     *
     * @param installed the handler
     * @throws NullPointerException if {@code installed} is null
     */
    public static void install(Handler installed) {
        handler = Objects.requireNonNull(installed, "installed");
    }

    /**
     * Notes a change at {@code pos}: the member block entity there was placed, loaded, broken or
     * unloaded, or the block next to a conduit came or went. It does nothing on the client and
     * while the caller has no level.
     *
     * @param level the caller's level, or null
     * @param pos the position that changed
     */
    public static void memberChanged(@Nullable Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            handler.memberChanged(serverLevel, pos);
        }
    }

    /**
     * Returns true when a conduit connects to the block {@code state} at {@code pos}: another
     * conduit, a generator, a machine cell or another energy block of the mod.
     *
     * @param level the level, or any block getter that holds {@code pos}
     * @param pos the neighbour's position
     * @param state the neighbour's block state
     * @return false until a handler is installed
     */
    public static boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
        return handler.connects(level, pos, state);
    }

    /** What the power networks do for the mod's blocks. Game-thread only. */
    public interface Handler {
        /**
         * Notes a member change at {@code pos}. It must not read the world: at a chunk load the
         * chunk is not yet in the level.
         *
         * @param level the server level of the member
         * @param pos the member's position
         */
        void memberChanged(ServerLevel level, BlockPos pos);

        /**
         * Returns true when a conduit connects to the block {@code state} at {@code pos}.
         *
         * @param level the level, or any block getter that holds {@code pos}
         * @param pos the neighbour's position
         * @param state the neighbour's block state
         * @return whether the conduit shows an arm toward the neighbour
         */
        boolean connects(BlockGetter level, BlockPos pos, BlockState state);
    }
}
