package net.dumbcode.projectnublar.config;

import java.util.Objects;

/**
 * The feature switches, by name: the value that the game uses, which is the server's value on a
 * client that got one, else the common file's value. Today there is one switch, {@code breeding}
 * ({@code features.breeding} in {@code projectnublar-common.toml}).
 *
 * <p>The file value is read once, at the first call that needs it, so a change to the file takes
 * effect after a restart, not after {@code /reload}.
 *
 * <p>Thread-safe: the getters can run on the data-pack reload worker threads, because both
 * loaders test their load conditions there; {@link #acceptServerValue} and
 * {@link #clearServerValue} run on the client thread.
 *
 * <p>The values are static, so an integrated server reads the same server value as its client.
 * The client must therefore call {@link #clearServerValue} when it leaves a server; else a world
 * that it opens next loads its data with the old server's value.
 */
public final class NublarFeatures {

    /**
     * The path of the load condition id {@code projectnublar:feature_enabled}, which both loaders
     * register; its {@code test} calls {@link #isEnabled(String)}.
     */
    public static final String LOAD_CONDITION_PATH = "feature_enabled";

    private static final String BREEDING = "breeding";

    /**
     * The file value of {@code breeding}, cached at the first read; {@code UNKNOWN} until then.
     * Two threads that read it at the same time read the same file value, so the race is harmless.
     */
    private static volatile Switch fileBreeding = Switch.UNKNOWN;

    /** The server's value of {@code breeding} on a client that got one; else {@code UNKNOWN}. */
    private static volatile Switch serverBreeding = Switch.UNKNOWN;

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
        Switch server = serverBreeding;
        if (server != Switch.UNKNOWN) {
            return server == Switch.ON;
        }
        Switch file = fileBreeding;
        if (file == Switch.UNKNOWN) {
            file = Switch.of(NublarConfig.breedingEnabledInFile());
            fileBreeding = file;
        }
        return file == Switch.ON;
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
     * Sets the value that the server sent. It wins over the file value until
     * {@link #clearServerValue()}.
     *
     * @param breeding the server's {@code features.breeding}
     */
    public static void acceptServerValue(boolean breeding) {
        serverBreeding = Switch.of(breeding);
    }

    /** Removes the server's value, for example when the client leaves the server. */
    public static void clearServerValue() {
        serverBreeding = Switch.UNKNOWN;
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
