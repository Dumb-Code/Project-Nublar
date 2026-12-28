package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.config.ConfigMigration.Rename;
import net.dumbcode.projectnublar.config.ConfigMigration.Step;
import net.dumbcode.projectnublar.config.ConfigMigration.TunedDefault;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Version changes before the loader has a chance to discard an old setting. */
class ConfigMigrationTest {
    private static final String AMBER = "fossils.ore_rarity.amber";
    private static final String SINGLE_ORE = "fossils.ore_rarity.single_ore";
    private static final String SMALL_CLUSTER = "fossils.ore_rarity.small_cluster";
    private static final String SKELETON_CLUSTER = "fossils.ore_rarity.skeleton_cluster";
    private static final String JEEP_SECONDS = "vehicles.jeep.seconds_to_top_speed";
    private static final String TRUCK_SECONDS = "vehicles.truck.seconds_to_top_speed";
    private static final String WINCH_RANGE = "vehicles.jeep.winch_range";
    private static final String WINCH_SPEED = "vehicles.jeep.winch_speed";
    private static final Step SECOND =
            new Step(
                    2,
                    List.of(new Rename("old.rate", "machine.rate")),
                    List.of(new TunedDefault("cost", 4.0, 6.0)));
    private static final ConfigMigration UPDATE = new ConfigMigration(2, List.of(SECOND));

    @TempDir Path root;

    @Test
    void anUntouchedV1FileGoesThroughBothAmberSteps() {
        CommentedConfig file = versionOne();
        file.set(AMBER, 0.2625);
        assertEquals(
                List.of(AMBER + " = 0.2625 -> 0.525", AMBER + " = 0.525 -> 0.42"),
                ConfigMigration.COMMON.migrate(file));
        assertEquals(0.42, (double) file.get(AMBER), 1.0E-9);
    }

    @Test
    void anUntouchedV3FileGetsTheFourNewDefaults() {
        CommentedConfig file = version(3);
        setOldOreRates(file);
        assertEquals(4, ConfigMigration.COMMON.migrate(file).size());
        assertEquals(1.03545, (double) file.get(SINGLE_ORE), 1.0E-9);
        assertEquals(0.51415, (double) file.get(SMALL_CLUSTER), 1.0E-9);
        assertEquals(0.25675, (double) file.get(SKELETON_CLUSTER), 1.0E-9);
        assertEquals(0.42, (double) file.get(AMBER), 1.0E-9);
        assertEquals(4, file.getInt("config_version"));
    }

    @Test
    void anUntouchedV3ServerFileGetsTheFourVehicleDefaults() {
        CommentedConfig file = version(3);
        setOldVehicleValues(file);
        assertEquals(4, ConfigMigration.SERVER.migrate(file).size());
        assertEquals(8.0, (double) file.get(JEEP_SECONDS), 1.0E-9);
        assertEquals(10.0, (double) file.get(TRUCK_SECONDS), 1.0E-9);
        assertEquals(24.0, (double) file.get(WINCH_RANGE), 1.0E-9);
        assertEquals(3.0, (double) file.get(WINCH_SPEED), 1.0E-9);
        assertEquals(4, file.getInt("config_version"));
    }

    @Test
    void anOwnersVehicleValueStays() {
        CommentedConfig file = version(3);
        setOldVehicleValues(file);
        file.set(JEEP_SECONDS, 5.0);
        file.set(WINCH_RANGE, 32.0);
        assertEquals(2, ConfigMigration.SERVER.migrate(file).size());
        assertEquals(5.0, (double) file.get(JEEP_SECONDS), 1.0E-9);
        assertEquals(32.0, (double) file.get(WINCH_RANGE), 1.0E-9);
        assertEquals(10.0, (double) file.get(TRUCK_SECONDS), 1.0E-9);
    }

    /** The switches need no step: the loader adds a key that the file does not have. */
    @Test
    void anOldServerFileGetsBothDriftSwitchesOn() {
        TestBootstrap.ensure();
        CommentedConfig file = version(3);
        setOldVehicleValues(file);
        ConfigMigration.SERVER.migrate(file);
        NublarConfig.SERVER_SPEC.correct(file);
        assertEquals(true, file.get("vehicles.jeep.drift"));
        assertEquals(true, file.get("vehicles.truck.drift"));
        assertEquals(8.0, (double) file.get(JEEP_SECONDS), 1.0E-9);
    }

    private static void setOldVehicleValues(CommentedConfig file) {
        file.set(JEEP_SECONDS, 4.0);
        file.set(TRUCK_SECONDS, 6.5);
        file.set(WINCH_RANGE, 16.0);
        file.set(WINCH_SPEED, 2.0);
    }

    @Test
    void anOwnersValueStays() {
        CommentedConfig file = version(3);
        setOldOreRates(file);
        file.set(SMALL_CLUSTER, 0.8);
        file.set(AMBER, 0.0);
        assertEquals(2, ConfigMigration.COMMON.migrate(file).size());
        assertEquals(0.8, (double) file.get(SMALL_CLUSTER), 1.0E-9);
        assertEquals(0.0, (double) file.get(AMBER), 1.0E-9);
        assertEquals(1.03545, (double) file.get(SINGLE_ORE), 1.0E-9);
    }

    @Test
    void aV2FileGoesThroughBothSteps() {
        CommentedConfig file = version(2);
        setOldOreRates(file);
        setOldGeneratorSettings(file);
        assertEquals(7, ConfigMigration.COMMON.migrate(file).size());
        assertAdvancedGeneratorSettings(file);
        assertEquals(0.42, (double) file.get(AMBER), 1.0E-9);
        assertEquals(4, file.getInt("config_version"));
    }

    private static void setOldOreRates(CommentedConfig file) {
        file.set(SINGLE_ORE, 1.593);
        file.set(SMALL_CLUSTER, 0.791);
        file.set(SKELETON_CLUSTER, 0.395);
        file.set(AMBER, 0.525);
    }

    @Test
    void anOwnAmberValueStays() {
        CommentedConfig file = versionOne();
        file.set(AMBER, 0.26);
        assertTrue(ConfigMigration.COMMON.migrate(file).isEmpty());
        assertEquals(0.26, (double) file.get(AMBER), 1.0E-9);
        assertEquals(4, file.getInt("config_version"));
    }

    @Test
    void aFileWithNoVersionAndAFileOfVersion1BothEndAtVersion4() {
        for (var migration :
                List.of(ConfigMigration.COMMON, ConfigMigration.SERVER, ConfigMigration.CLIENT)) {
            for (var file : List.of(CommentedConfig.inMemory(), versionOne())) {
                file.set(AMBER, 0.2625);
                migration.migrate(file);
                assertEquals(4, file.getInt("config_version"));
                double expected = migration == ConfigMigration.COMMON ? 0.42 : 0.2625;
                assertEquals(expected, (double) file.get(AMBER), 1.0E-9);
            }
        }
    }

    @Test
    void anOwnersLargeGeneratorSettingsMoveToTheNewNames() {
        for (int version = 0; version <= 2; version++) {
            CommentedConfig file = CommentedConfig.inMemory();
            if (version > 0) {
                file.set("config_version", version);
            }
            setOldGeneratorSettings(file);

            assertEquals(3, ConfigMigration.COMMON.migrate(file).size());
            assertEquals(4, file.getInt("config_version"));
            assertAdvancedGeneratorSettings(file);
        }
    }

    @Test
    void aV4FileIsNotTouched() throws IOException {
        Path file = root.resolve(NublarConfig.COMMON_FILE);
        String current =
                """
                # Owner settings
                config_version = 4
                [fossils.ore_rarity]
                single_ore = 1.593
                amber = 0.525
                [power]
                advanced_output_multiplier = 5
                advanced_fuel_multiplier = 3
                advanced_buffer_fe = 95000
                """;
        Files.writeString(file, current);
        Files.setLastModifiedTime(file, FileTime.fromMillis(1000));
        FileTime savedTime = Files.getLastModifiedTime(file);

        assertTrue(ConfigFiles.migrateExisting(file, ConfigMigration.COMMON).isEmpty());
        assertEquals(savedTime, Files.getLastModifiedTime(file));
        assertEquals(current, Files.readString(file));
        assertAdvancedGeneratorSettings(read(file));
    }

    private static void setOldGeneratorSettings(CommentedConfig file) {
        file.set("power.large_output_multiplier", 5);
        file.set("power.large_fuel_multiplier", 3);
        file.set("power.large_buffer_fe", 95_000);
    }

    private static void assertAdvancedGeneratorSettings(CommentedConfig file) {
        assertFalse(file.contains("power.large_output_multiplier"));
        assertFalse(file.contains("power.large_fuel_multiplier"));
        assertFalse(file.contains("power.large_buffer_fe"));
        assertEquals(5, file.getInt("power.advanced_output_multiplier"));
        assertEquals(3, file.getInt("power.advanced_fuel_multiplier"));
        assertEquals(95_000, file.getInt("power.advanced_buffer_fe"));
    }

    @Test
    void aSecondLoadChangesNothing() {
        CommentedConfig file = versionOne();
        file.set(AMBER, 0.2625);
        setOldGeneratorSettings(file);
        assertEquals(5, ConfigMigration.COMMON.migrate(file).size());
        assertTrue(ConfigMigration.COMMON.migrate(file).isEmpty());
        assertAdvancedGeneratorSettings(file);
        assertEquals(0.42, (double) file.get(AMBER), 1.0E-9);
        assertEquals(4, file.getInt("config_version"));
    }

    @Test
    void aFileOfVersion2EndsAtVersion4WithTheSameSettings() {
        for (var migration :
                List.of(ConfigMigration.COMMON, ConfigMigration.SERVER, ConfigMigration.CLIENT)) {
            CommentedConfig file = CommentedConfig.inMemory();
            file.set("config_version", 2);
            // The old default of version 1 is an owner's own value in version 2.
            file.set(AMBER, 0.2625);
            assertTrue(migration.migrate(file).isEmpty());
            assertEquals(4, file.getInt("config_version"));
            assertEquals(0.2625, (double) file.get(AMBER), 1.0E-9);
        }
    }

    @Test
    void aRenamedKeyAt7Has7UnderTheNewName() {
        CommentedConfig file = versionOne();
        file.set("old.rate", 7);
        UPDATE.migrate(file);
        assertFalse(file.contains("old.rate"));
        assertEquals(7, file.getInt("machine.rate"));
        assertEquals(2, file.getInt("config_version"));
    }

    @Test
    void aTunedKeyAtTheOldDefaultGetsTheNewDefault() {
        CommentedConfig file = versionOne();
        file.set("cost", 4.0);
        UPDATE.migrate(file);
        assertEquals(6.0, (double) file.get("cost"), 1.0E-9);
    }

    @Test
    void aTunedKeyAtAnOwnValueKeepsIt() {
        CommentedConfig file = versionOne();
        file.set("cost", 4.01);
        assertTrue(UPDATE.migrate(file).isEmpty());
        assertEquals(4.01, (double) file.get("cost"), 1.0E-9);
        assertEquals(2, file.getInt("config_version"));
        assertFalse(file.contains("machine.rate"));
    }

    @Test
    void anIntEqualsADoubleOfTheSameValue() {
        CommentedConfig file = versionOne();
        file.set("cost", 4);
        UPDATE.migrate(file);
        assertEquals(6.0, (double) file.get("cost"), 1.0E-9);
    }

    @Test
    void aListOfNumbersChangesOnlyWhenAllOfThemMatch() {
        var tuning = new TunedDefault("costs", List.of(1.0, 2.0), List.of(2.0, 3.0));
        var update = new ConfigMigration(2, List.of(new Step(2, List.of(), List.of(tuning))));
        CommentedConfig file = versionOne();
        file.set("costs", List.of(1, 2));
        assertEquals(1, update.migrate(file).size());
        assertEquals(List.of(2.0, 3.0), file.get("costs"));

        CommentedConfig custom = versionOne();
        custom.set("costs", List.of(1, 5));
        assertTrue(update.migrate(custom).isEmpty());
        assertEquals(List.of(1, 5), custom.get("costs"));
    }

    @Test
    void theLogHasOneLinePerChange() {
        CommentedConfig file = versionOne();
        file.set("old.rate", 7);
        file.set("cost", 4.0);
        assertEquals(
                List.of("old.rate = 7 -> machine.rate = 7", "cost = 4.0 -> 6.0"),
                UPDATE.migrate(file));
    }

    @Test
    void theFirstLoadLogsBothChangesAndTheSecondLogsNothing() throws IOException {
        Path file = root.resolve("settings.toml");
        Files.writeString(file, "config_version = 1\ncost = 4.0\n[old]\nrate = 7\n");
        var output = new StringWriter();
        var appender =
                WriterAppender.newBuilder()
                        .setName("config-migration-test")
                        .setTarget(output)
                        .setLayout(PatternLayout.newBuilder().setPattern("%m%n").build())
                        .build();
        var logger = (Logger) LogManager.getLogger(Constants.LOG.getName());
        appender.start();
        logger.addAppender(appender);
        try {
            ConfigFiles.migrateExisting(file, UPDATE);
            assertEquals(
                    List.of(
                            "Updated " + file + ": old.rate = 7 -> machine.rate = 7",
                            "Updated " + file + ": cost = 4.0 -> 6.0"),
                    output.toString().lines().toList());

            output.getBuffer().setLength(0);
            ConfigFiles.migrateExisting(file, UPDATE);
            assertEquals("", output.toString());
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
    }

    @Test
    void aFileAtTodaysVersionIsNotTouched() {
        CommentedConfig file = versionOne();
        file.set("config_version", 2);
        file.set("old.rate", 7);
        file.set("cost", 4);
        assertTrue(UPDATE.migrate(file).isEmpty());
        assertEquals(7, file.getInt("old.rate"));
        assertFalse(file.contains("machine.rate"));
        assertEquals(4, file.getInt("cost"));
        assertEquals(2, file.getInt("config_version"));
    }

    @Test
    void aFileWithNoVersionKeyIsVersion1() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("old.rate", 7);
        assertTrue(new ConfigMigration(1, List.of()).migrate(file).isEmpty());
        assertFalse(file.contains("config_version"));
        UPDATE.migrate(file);
        assertEquals(7, file.getInt("machine.rate"));
        assertEquals(2, file.getInt("config_version"));
    }

    @Test
    void twoStepsRunInOrder() {
        Step third = new Step(3, List.of(new Rename("machine.rate", "speed")), List.of());
        ConfigMigration update = new ConfigMigration(3, List.of(third, SECOND));
        CommentedConfig file = versionOne();
        file.set("old.rate", 7);
        assertEquals(2, update.migrate(file).size());
        assertFalse(file.contains("old.rate"));
        assertFalse(file.contains("machine.rate"));
        assertEquals(7, file.getInt("speed"));
        assertEquals(3, file.getInt("config_version"));
        assertTrue(update.migrate(file).isEmpty());
    }

    @Test
    void anAlreadyAppliedStepDoesNotRunAgain() {
        CommentedConfig file = versionOne();
        file.set("config_version", 2);
        file.set("cost", 4);
        Step third = new Step(3, List.of(), List.of());
        ConfigMigration update = new ConfigMigration(3, List.of(SECOND, third));
        assertTrue(update.migrate(file).isEmpty());
        assertEquals(4, file.getInt("cost"));
        assertEquals(3, file.getInt("config_version"));
    }

    @Test
    void neoForgeMigratesAtTheInitServerCall() throws IOException {
        // A GameTest starts too late to detect a failure outside the server's crash handler.
        Path mixin =
                Path.of(
                        "neoforge/src/main/java/net/dumbcode/projectnublar/mixin",
                        "MinecraftServerMixin.java");
        String source = Files.readString(RepositoryFiles.resolve(mixin));
        assertTrue(source.contains("\"runServer()V\""));
        assertTrue(source.contains("\"INVOKE\""));
        assertTrue(source.contains("\"Lnet/minecraft/server/MinecraftServer;initServer()Z\""));
        assertFalse(source.contains("At.Shift.AFTER"));
    }

    @Test
    void anExistingWorldFileIsMigratedInPlaceAndKeepsIts7() throws IOException {
        Path global = write("config", 9);
        Path pack = write("defaultconfigs", 5);
        Path world = write("world/serverconfig", 7);
        String original = Files.readString(world);
        ConfigFiles.migrateWorld(root.resolve("world"), UPDATE);
        assertMigrated(world, 7);
        assertEquals(original, Files.readString(backup(world)));
        assertEquals(9, read(global).getInt("old.rate"));
        assertEquals(5, read(pack).getInt("old.rate"));
    }

    @Test
    void aMissingWorldFileIsNeverMade() throws IOException {
        Path global = write("config", 9);
        Path pack = write("defaultconfigs", 5);
        Path world = root.resolve("world/serverconfig").resolve(NublarConfig.SERVER_FILE);
        ConfigFiles.migrateConfig(global, pack.getParent(), UPDATE);
        ConfigFiles.migrateWorld(root.resolve("world"), UPDATE);
        assertFalse(Files.exists(world));
        assertMigrated(global, 9);
    }

    @Test
    void aMissingConfigFileIsMadeFromThePackDefaultWith5() throws IOException {
        Path pack = write("defaultconfigs", 5);
        Path global = root.resolve("config").resolve(NublarConfig.SERVER_FILE);
        String original = Files.readString(pack);
        ConfigFiles.migrateConfig(global, pack.getParent(), UPDATE);
        assertMigrated(global, 5);
        assertEquals(original, Files.readString(pack));
        assertEquals(original, Files.readString(backup(global)));
        assertFalse(Files.exists(backup(pack)));
    }

    @Test
    void aDefaultFolderWithAnotherNameIsUsed() throws IOException {
        write("defaultconfigs", 1);
        Path pack = write("packdefaults", 5);
        Path global = root.resolve("config").resolve(NublarConfig.SERVER_FILE);
        ConfigFiles.migrateConfig(global, pack.getParent(), UPDATE);
        assertMigrated(global, 5);
    }

    @Test
    void anExistingConfigFileIsNeverReplacedByThePackDefault() throws IOException {
        Path global = write("config", 9);
        Path pack = write("defaultconfigs", 5);
        write("world/serverconfig", 7);
        ConfigFiles.migrateConfig(global, pack.getParent(), UPDATE);
        assertMigrated(global, 9);
        assertEquals(5, read(pack).getInt("old.rate"));
    }

    @Test
    void aLeftoverTemporaryFileDoesNotCountAsABackup() throws IOException {
        Path file = write("config", 9);
        String original = Files.readString(file);
        Path backup = backup(file);
        Path temporary = backup.resolveSibling(backup.getFileName() + ".tmp");
        Files.writeString(temporary, "config_ver");

        ConfigFiles.migrateExisting(file, UPDATE);
        assertEquals(original, Files.readString(backup));
        assertFalse(Files.exists(temporary));
        assertMigrated(file, 9);
    }

    @Test
    void aFailedWorldBackupLeavesTheOriginalIntact() throws IOException {
        Path file = write("world/serverconfig", 7);
        String original = Files.readString(file);
        Path backup = Files.createDirectory(backup(file));
        Path temporary = backup.resolveSibling(backup.getFileName() + ".tmp");
        Files.writeString(temporary, "config_ver");

        assertThrows(
                UncheckedIOException.class,
                () -> ConfigFiles.migrateWorld(root.resolve("world"), UPDATE));
        assertEquals(original, Files.readString(file));
        assertFalse(Files.exists(temporary));
    }

    @Test
    void aSecondLoadDoesNotWriteAndARetryKeepsTheFirstBackup() throws IOException {
        Path global = write("config", 9);
        String original = Files.readString(global);
        ConfigFiles.migrateExisting(global, UPDATE);
        Files.setLastModifiedTime(global, FileTime.fromMillis(1000));
        FileTime time = Files.getLastModifiedTime(global);
        assertTrue(ConfigFiles.migrateExisting(global, UPDATE).isEmpty());
        assertEquals(time, Files.getLastModifiedTime(global));
        write("config", 8);
        ConfigFiles.migrateExisting(global, UPDATE);
        assertMigrated(global, 8);
        assertEquals(original, Files.readString(backup(global)));
    }

    @Test
    void aBrokenFileIsLeftToTheLoader() throws IOException {
        Path global = write("config", 9);
        Path pack = write("defaultconfigs", 5);
        Files.writeString(global, "cost = [");
        assertTrue(ConfigFiles.migrateConfig(global, pack.getParent(), UPDATE).isEmpty());
        assertEquals("cost = [", Files.readString(global));
        assertFalse(Files.exists(backup(global)));
    }

    @Test
    void aBrokenPackFileIsLeftToTheLoaderToo() throws IOException {
        Path pack = write("packdefaults", 5);
        Path global = root.resolve("config").resolve(NublarConfig.SERVER_FILE);
        Files.writeString(pack, "cost = [");
        assertTrue(ConfigFiles.migrateConfig(global, pack.getParent(), UPDATE).isEmpty());
        assertFalse(Files.exists(global));
        assertFalse(Files.exists(backup(global)));
    }

    @Test
    void aCurrentPackFileIsCopiedWithoutRewritingIt() throws IOException {
        Path pack = write("packdefaults", 5);
        Path global = root.resolve("config").resolve(NublarConfig.SERVER_FILE);
        String current = "# Pack settings\nconfig_version = 2\ncost = 4\n";
        Files.writeString(pack, current);
        assertTrue(ConfigFiles.migrateConfig(global, pack.getParent(), UPDATE).isEmpty());
        assertEquals(current, Files.readString(global));
        assertFalse(Files.exists(backup(global)));
    }

    private static CommentedConfig versionOne() {
        return version(1);
    }

    private static CommentedConfig version(int version) {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("config_version", version);
        return file;
    }

    private Path write(String folder, int rate) throws IOException {
        Path directory = Files.createDirectories(root.resolve(folder));
        return Files.writeString(
                directory.resolve(NublarConfig.SERVER_FILE),
                "config_version = 1\n[old]\nrate = " + rate + "\n");
    }

    private static Path backup(Path file) {
        return file.resolveSibling(file.getFileName() + ".v1.bak");
    }

    private static CommentedConfig read(Path file) throws IOException {
        return new TomlParser().parse(Files.readString(file));
    }

    private static void assertMigrated(Path file, int rate) throws IOException {
        CommentedConfig config = read(file);
        assertEquals(2, config.getInt("config_version"));
        assertEquals(rate, config.getInt("machine.rate"));
        assertFalse(config.contains("old.rate"));
    }
}
