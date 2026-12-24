package net.dumbcode.projectnublar;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.config.ConfigFiles;
import net.dumbcode.projectnublar.config.ConfigMigration;
import net.dumbcode.projectnublar.config.ConfigMigration.Rename;
import net.dumbcode.projectnublar.config.ConfigMigration.Step;
import net.dumbcode.projectnublar.config.ConfigMigration.TunedDefault;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;

/** A private tracker loads a temporary STARTUP file during registration on NeoForge. */
final class NeoForgeConfigMigrationGameTest {
    private static final ModConfig.Type TYPE = ModConfig.Type.STARTUP;
    private static final Step STEP =
            new Step(
                    2,
                    List.of(new Rename("old_rate", "rate")),
                    List.of(new TunedDefault("cost", 4, 6), new TunedDefault("limit", 4, 6)));
    private static final ConfigMigration UPDATE = new ConfigMigration(2, List.of(STEP));

    private NeoForgeConfigMigrationGameTest() {
        throw new AssertionError("No instances");
    }

    static void anUpdateKeepsOwnerSettingsThroughTwoLoads(GameTestHelper helper) {
        Path directory = FMLPaths.CONFIGDIR.get();
        try {
            Path file = Files.createTempFile(directory, "nublar-migration-", ".toml");
            try {
                Files.writeString(file, "config_version = 1\nold_rate = 7\ncost = 4\nlimit = 9\n");
                List<String> lines = load(helper, file);
                helper.assertTrue(
                        lines.equals(List.of("old_rate = 7 -> rate = 7", "cost = 4 -> 6")),
                        "Unexpected changes " + lines);
                String first = Files.readString(file);
                helper.assertTrue(load(helper, file).isEmpty(), "The second load logged a change");
                helper.assertTrue(
                        first.equals(Files.readString(file)), "The second load wrote changes");
            } finally {
                Files.deleteIfExists(file);
                Files.deleteIfExists(file.resolveSibling(file.getFileName() + ".v1.bak"));
                String name = file.getFileName().toString();
                String stem = name.substring(0, name.length() - ".toml".length());
                Files.deleteIfExists(file.resolveSibling(stem + "-1.toml.bak"));
            }
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot test migration in " + directory, failure);
        }
        helper.succeed();
    }

    private static List<String> load(GameTestHelper helper, Path file) {
        var builder = new ModConfigSpec.Builder();
        var version = builder.define("config_version", 2, Integer.valueOf(2)::equals);
        var rate = builder.define("rate", 1);
        var cost = builder.define("cost", 6);
        var limit = builder.define("limit", 6);
        var tracker = new ConfigTracker();
        List<String> lines = ConfigFiles.migrateExisting(file, UPDATE);
        try {
            tracker.registerConfig(
                    TYPE,
                    builder.build(),
                    ModList.get().getModContainerById(Constants.MODID).orElseThrow(),
                    file.getFileName().toString());
            helper.assertTrue(version.get() == 2, "The file did not reach version 2");
            helper.assertTrue(rate.get() == 7, "The renamed setting lost its value");
            helper.assertTrue(cost.get() == 6, "The old default did not change");
            helper.assertTrue(limit.get() == 9, "The owner's limit changed");
            return lines;
        } finally {
            tracker.unloadConfigs(TYPE);
        }
    }
}
