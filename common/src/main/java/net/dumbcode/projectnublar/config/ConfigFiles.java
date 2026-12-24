package net.dumbcode.projectnublar.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import net.dumbcode.projectnublar.Constants;

/**
 * Updates settings before the loader removes unknown keys. Call once before registration or world
 * load, with exclusive access to the file. A failed backup or write stops the load so the loader
 * cannot reset the old values.
 */
public final class ConfigFiles {
    private ConfigFiles() {
        throw new AssertionError("No instances");
    }

    /** Prepares the two shared files with the loader's resolved pack defaults folder. */
    public static void migrateCommonAndServer(Path config, Path defaults) {
        migrateConfig(config.resolve(NublarConfig.COMMON_FILE), defaults, ConfigMigration.COMMON);
        migrateConfig(config.resolve(NublarConfig.SERVER_FILE), defaults, ConfigMigration.SERVER);
    }

    /** Prepares the client file only on a physical client. */
    public static void migrateClient(Path config, Path defaults) {
        migrateConfig(config.resolve(NublarConfig.CLIENT_FILE), defaults, ConfigMigration.CLIENT);
    }

    /** Updates an existing world override. Creating one would hide the owner's server settings. */
    public static void migrateWorld(Path world) {
        migrateWorld(world, ConfigMigration.SERVER);
    }

    static void migrateWorld(Path world, ConfigMigration migration) {
        Path file = world.resolve("serverconfig").resolve(NublarConfig.SERVER_FILE);
        migrateExisting(file, migration);
    }

    static List<String> migrateConfig(Path file, Path defaults, ConfigMigration migration) {
        Path source = Files.notExists(file) ? defaults.resolve(file.getFileName()) : file;
        return migrate(source, file, migration);
    }

    /** Updates only an existing file and returns the changes logged after the write. */
    public static List<String> migrateExisting(Path file, ConfigMigration migration) {
        return migrate(file, file, migration);
    }

    private static List<String> migrate(Path source, Path file, ConfigMigration migration) {
        if (!Files.isRegularFile(source)) {
            return List.of();
        }

        try {
            CommentedConfig config = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
            try (var reader = Files.newBufferedReader(source)) {
                new TomlParser().parse(reader, config, ParsingMode.REPLACE);
            } catch (ParsingException failure) {
                Constants.LOG.warn(
                        "The loader will handle the unreadable settings in {}", source, failure);
                return List.of();
            }

            if (!source.equals(file)) {
                Files.createDirectories(file.getParent());
                Files.copy(source, file);
            }
            int oldVersion = ConfigMigration.versionOf(config);
            if (oldVersion >= migration.version()) {
                return List.of();
            }

            List<String> changes = migration.migrate(config);
            Path backup = file.resolveSibling(file.getFileName() + ".v" + oldVersion + ".bak");
            if (!Files.isRegularFile(backup)) {
                Files.copy(file, backup);
            }
            new TomlWriter().write(config, file, WritingMode.REPLACE_ATOMIC);
            for (String change : changes) {
                Constants.LOG.info("Updated {}: {}", file, change);
            }
            return changes;
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot update settings in " + file, failure);
        }
    }
}
