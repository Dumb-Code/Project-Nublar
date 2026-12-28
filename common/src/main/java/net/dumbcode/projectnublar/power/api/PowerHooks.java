package net.dumbcode.projectnublar.power.api;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * <p>A machine whose rated draw changes, and a generator whose supply changes, calls {@link
 * #demandChanged}, so the networks compute their sums again; nothing calls it every tick.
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
                public void demandChanged(ServerLevel level, BlockPos pos) {}

                @Override
                public boolean awaitsVerdict(ServerLevel level) {
                    return false;
                }

                @Override
                public boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
                    return false;
                }

                @Override
                public boolean connects(
                        BlockGetter level, BlockPos pos, BlockState state, Direction face) {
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
     * Notes that the rated draw of the consumer at {@code pos} or the supply of the generator at
     * {@code pos} changed: a machine's work edge or tier change, a generator's burning edge or
     * switch. It does nothing on the client and while the caller has no level.
     *
     * @param level the caller's level, or null
     * @param pos the position of the consumer or the generator
     */
    public static void demandChanged(@Nullable Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            handler.demandChanged(serverLevel, pos);
        }
    }

    /**
     * Returns true when a generator or a lab machine may do only the ticks that its line allowed
     * ({@link AwayMember#allowTick}).
     *
     * @param level the caller's level, or null
     * @return false on the client, while the caller has no level, and until a handler is installed
     */
    public static boolean awaitsVerdict(@Nullable Level level) {
        return level instanceof ServerLevel serverLevel && handler.awaitsVerdict(serverLevel);
    }

    /**
     * Returns whether the block is a network member, independent of the face.
     *
     * @param level the level, or any block getter that holds {@code pos}
     * @param pos the neighbour's position
     * @param state the neighbour's block state
     * @return false until a handler is installed
     */
    public static boolean connects(BlockGetter level, BlockPos pos, BlockState state) {
        return handler.connects(level, pos, state);
    }

    /** Returns whether a cable can attach to {@code face} of the neighbour at {@code pos}. */
    public static boolean connects(
            BlockGetter level, BlockPos pos, BlockState state, Direction face) {
        return handler.connects(level, pos, state, face);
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
         * Notes that the rated draw or the supply of the member at {@code pos} changed, so each
         * network that it is on computes its sums again at its next tick.
         *
         * @param level the server level of the member
         * @param pos the position of a consumer or a generator
         */
        void demandChanged(ServerLevel level, BlockPos pos);

        /**
         * Returns true when the members of {@code level} may do only the ticks that their line
         * allowed.
         */
        boolean awaitsVerdict(ServerLevel level);

        /**
         * Returns whether the neighbour is a network member.
         *
         * @param level the level, or any block getter that holds {@code pos}
         * @param pos the neighbour's position
         * @param state the neighbour's block state
         * @return whether the network handles this block
         */
        boolean connects(BlockGetter level, BlockPos pos, BlockState state);

        /** Checks the neighbour's face that the cable would touch. */
        boolean connects(BlockGetter level, BlockPos pos, BlockState state, Direction face);
    }
}
