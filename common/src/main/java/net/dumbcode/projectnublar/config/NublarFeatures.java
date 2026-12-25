package net.dumbcode.projectnublar.config;

import com.mojang.serialization.DataResult;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.util.TriState;

/**
 * The feature switches, by name: the value that the game uses, which is the server's value on a
 * client that got one, else the common file's value. Today there is one switch, {@code breeding}
 * ({@code features.breeding} in {@code projectnublar-common.toml}).
 *
 * <p>The server's value is a part of the species snapshot that a client installs in one step, so
 * this class keeps no copy of it: {@code SpeciesRegistry}, which holds the snapshot, gives it
 * through {@link #readServerValueFrom}. This package may not name that class, because that would
 * close a package cycle.
 *
 * <p>The file value is read once, at the first call that needs it, so a change to the file takes
 * effect after a restart, not after {@code /reload}.
 *
 * <p>Thread-safe: the getters can run on the data-pack reload worker threads, because both
 * loaders test their load conditions there.
 *
 * <p>The values are static, so an integrated server reads the same server value as its client.
 * The client must therefore drop the species snapshot when it leaves a server; else a world that
 * it opens next loads its data with the old server's value.
 */
public final class NublarFeatures {

    /**
     * The path of the load condition id {@code projectnublar:feature_enabled}, which both loaders
     * register; its {@code test} calls {@link #isEnabled(String)}.
     */
    public static final String LOAD_CONDITION_PATH = "feature_enabled";

    /** An always-off switch for the GameTest recipe {@code gametest/feature_off_probe}. */
    public static final String NEVER_ON = "gametest_never";

    private static final String BREEDING = "breeding";
    private static final Set<String> NAMES = Set.of(BREEDING, NEVER_ON);

    /**
     * The file value of {@code breeding}, cached at the first read; {@code UNKNOWN} until then.
     * Two threads that read it at the same time read the same file value, so the race is harmless.
     */
    private static volatile Switch fileBreeding = Switch.UNKNOWN;

    /**
     * Gives the server's value of {@code breeding} on a client that got one, else {@code DEFAULT}.
     * Until {@code SpeciesRegistry} sets it there is no species snapshot, so there is no value.
     */
    private static volatile Supplier<TriState> serverBreeding = () -> TriState.DEFAULT;

    private NublarFeatures() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether the breeding feature is on: the server's value on a client that got one,
     * else the file value of {@code features.breeding}, read once at the first call.
     *
     * @return {@code true} when breeding is on
     * @throws IllegalStateException if the file value is needed before the loader loads the common
     *                               file
     */
    public static boolean breeding() {
        TriState server = serverBreeding.get();
        if (server != TriState.DEFAULT) {
            return server == TriState.TRUE;
        }
        Switch file = fileBreeding;
        if (file == Switch.UNKNOWN) {
            file = Switch.of(NublarConfig.breedingEnabledInFile());
            fileBreeding = file;
        }
        return file == Switch.ON;
    }

    /** Checks a load condition's feature name without reading the switch value. */
    public static DataResult<String> checkName(String name) {
        Objects.requireNonNull(name, "name");
        return NAMES.contains(name)
                ? DataResult.success(name)
                : DataResult.error(() -> "Unknown Project Nublar feature: " + name);
    }

    /**
     * Returns whether the switch with this name is on. The load condition
     * {@code projectnublar:feature_enabled} of both loaders calls it.
     *
     * @param name the switch name, for example {@code breeding}
     * @return {@link #breeding()} for {@code breeding}; {@code false} for any other name
     * @throws NullPointerException  if {@code name} is {@code null}
     * @throws IllegalStateException if the name is {@code breeding} and the file value is needed
     *                               before the loader loads the common file
     */
    public static boolean isEnabled(String name) {
        Objects.requireNonNull(name, "name");
        return switch (name) {
            case BREEDING -> breeding();
            default -> false;
        };
    }

    /**
     * Sets where {@link #breeding()} reads the server's value. {@code SpeciesRegistry} calls it
     * once, when the class loads, which is before any species snapshot exists.
     *
     * @param breeding gives the server's {@code features.breeding}, or {@code DEFAULT} while the
     *                 client has none; safe on any thread
     * @throws NullPointerException if {@code breeding} is null
     */
    public static void readServerValueFrom(Supplier<TriState> breeding) {
        serverBreeding = Objects.requireNonNull(breeding, "breeding");
    }

    /**
     * Sets the breeding value for an isolated server GameTest. Returns the previous source.
     * Restore it with {@link #readServerValueFrom} in a {@code finally} block.
     */
    public static Supplier<TriState> acceptServerValue(boolean breeding) {
        Supplier<TriState> previous = serverBreeding;
        serverBreeding = () -> TriState.from(breeding);
        return previous;
    }

    /**
     * Does nothing. The server's value lies in the client's species snapshot, and
     * {@code SpeciesRegistry.clearProjections()} drops that when the client leaves the server.
     */
    public static void clearServerValue() {
        // Kept for the log-out hooks of both loaders, which call the registry's method too.
    }

    /** Forgets the cached file value, so the next call reads the file again; for tests only. */
    static void resetFileValue() {
        fileBreeding = Switch.UNKNOWN;
    }

    /** One switch value, or no value yet. */
    private enum Switch {
        UNKNOWN,
        OFF,
        ON;

        static Switch of(boolean on) {
            return on ? ON : OFF;
        }
    }
}
