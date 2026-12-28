package net.dumbcode.projectnublar.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Changes to one settings file before the loader checks its keys.
 *
 * @param version the version the spec accepts
 * @param steps one step per update, even if only other files change
 */
public record ConfigMigration(int version, List<Step> steps) {
    private static final TunedDefault AMBER_V2 =
            new TunedDefault("fossils.ore_rarity.amber", 0.2625, 0.525);
    private static final Step UNCHANGED_V2 = new Step(2, List.of(), List.of());

    /** Version 3 drops {@code editing.morph_chance} of the server file. No key takes its value. */
    private static final Step UNCHANGED_V3 = new Step(3, List.of(), List.of());

    private static final Step ADVANCED_GENERATOR_V3 =
            new Step(
                    3,
                    List.of(
                            new Rename(
                                    "power.large_output_multiplier",
                                    "power.advanced_output_multiplier"),
                            new Rename(
                                    "power.large_fuel_multiplier",
                                    "power.advanced_fuel_multiplier"),
                            new Rename("power.large_buffer_fe", "power.advanced_buffer_fe")),
                    List.of());

    /** Version 4 has 20 % fewer amber veins and 35 % fewer fossil veins in new chunks. */
    private static final Step ORES_V4 =
            new Step(
                    4,
                    List.of(),
                    List.of(
                            new TunedDefault("fossils.ore_rarity.single_ore", 1.593, 1.03545),
                            new TunedDefault("fossils.ore_rarity.small_cluster", 0.791, 0.51415),
                            new TunedDefault("fossils.ore_rarity.skeleton_cluster", 0.395, 0.25675),
                            new TunedDefault("fossils.ore_rarity.amber", 0.525, 0.42)));

    /** Version 4 has vehicles that pull away more slowly and a longer, faster winch cable. */
    private static final Step VEHICLES_V4 =
            new Step(
                    4,
                    List.of(),
                    List.of(
                            new TunedDefault("vehicles.jeep.seconds_to_top_speed", 4.0, 8.0),
                            new TunedDefault("vehicles.truck.seconds_to_top_speed", 6.5, 10.0),
                            new TunedDefault("vehicles.jeep.winch_range", 16.0, 24.0),
                            new TunedDefault("vehicles.jeep.winch_speed", 2.0, 3.0)));

    private static final Step UNCHANGED_V4 = new Step(4, List.of(), List.of());

    /** The steps for the common settings file, also used by the loader migration tests. */
    public static final ConfigMigration COMMON =
            new ConfigMigration(
                    NublarConfig.CONFIG_VERSION,
                    List.of(
                            new Step(2, List.of(), List.of(AMBER_V2)),
                            ADVANCED_GENERATOR_V3,
                            ORES_V4));

    static final ConfigMigration SERVER =
            new ConfigMigration(
                    NublarConfig.CONFIG_VERSION, List.of(UNCHANGED_V2, UNCHANGED_V3, VEHICLES_V4));
    static final ConfigMigration CLIENT =
            new ConfigMigration(
                    NublarConfig.CONFIG_VERSION, List.of(UNCHANGED_V2, UNCHANGED_V3, UNCHANGED_V4));

    /** Orders the steps so that a later change can use an earlier name or default. */
    public ConfigMigration {
        steps = steps.stream().sorted(Comparator.comparingInt(Step::toVersion)).toList();
    }

    /**
     * Updates the supplied file in memory and returns one log line per changed setting. A missing
     * version means version 1. The loader adds the key if the file already has today's settings.
     */
    public List<String> migrate(CommentedConfig file) {
        int oldVersion = versionOf(file);
        if (oldVersion >= version) {
            return List.of();
        }
        List<String> changes = new ArrayList<>();
        for (Step step : steps) {
            if (step.toVersion() > oldVersion && step.toVersion() <= version) {
                step.apply(file, changes);
            }
        }
        file.set(NublarConfig.VERSION_KEY, version);
        return List.copyOf(changes);
    }

    static int versionOf(CommentedConfig file) {
        Object value = file.get(NublarConfig.VERSION_KEY);
        return value instanceof Integer number ? number : 1;
    }

    /**
     * Changes for one update. A default uses the name after the move.
     *
     * @param toVersion the version after this step
     * @param renames settings to move, in order
     * @param tunedDefaults settings with new defaults
     */
    public record Step(int toVersion, List<Rename> renames, List<TunedDefault> tunedDefaults) {
        /** Keeps a snapshot of both lists. */
        public Step {
            renames = List.copyOf(renames);
            tunedDefaults = List.copyOf(tunedDefaults);
        }

        private void apply(CommentedConfig file, List<String> changes) {
            for (Rename rename : renames) {
                Object value = file.remove(rename.oldPath());
                if (value != null) {
                    file.set(rename.newPath(), value);
                    String before = rename.oldPath() + " = " + value;
                    changes.add(before + " -> " + rename.newPath() + " = " + value);
                }
            }
            for (TunedDefault setting : tunedDefaults) {
                Object value = file.get(setting.path());
                if (value != null && sameValue(value, setting.oldDefault())) {
                    file.set(setting.path(), setting.newDefault());
                    changes.add(setting.path() + " = " + value + " -> " + setting.newDefault());
                }
            }
        }
    }

    /**
     * A setting that keeps its value under a new name.
     *
     * @param oldPath the old dotted path
     * @param newPath the new dotted path
     */
    public record Rename(String oldPath, String newPath) {}

    /**
     * A change that applies only where the old default is still in use.
     *
     * @param path the dotted path
     * @param oldDefault the previous value
     * @param newDefault its replacement
     */
    public record TunedDefault(String path, Object oldDefault, Object newDefault) {}

    private static boolean sameValue(Object value, Object expected) {
        if (value instanceof List<?> actual && expected instanceof List<?> old) {
            if (actual.size() != old.size()) {
                return false;
            }
            for (int index = 0; index < actual.size(); index++) {
                if (!sameValue(actual.get(index), old.get(index))) {
                    return false;
                }
            }
            return true;
        }
        // TOML can give us 4 for 4.0. Converting both to double can round a large integer.
        if (value instanceof Number actual
                && expected instanceof Number old
                && Double.isFinite(actual.doubleValue())
                && Double.isFinite(old.doubleValue())) {
            return new BigDecimal(actual.toString()).compareTo(new BigDecimal(old.toString())) == 0;
        }
        return Objects.equals(value, expected);
    }
}
