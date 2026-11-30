package net.dumbcode.projectnublar;

import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Finds files of the repository, such as the pages under {@code docs}, from a test. Gradle runs a
 * test with the module folder as working directory, so the lookup walks up from there.
 */
public final class RepositoryFiles {
    /** The file at the repository root; the walk up from the working directory stops there. */
    private static final String SETTINGS_FILE = "settings.gradle";

    private RepositoryFiles() {
    }

    /**
     * Resolves a path against the repository root, the folder that holds {@value #SETTINGS_FILE}.
     * The file at the result may not exist.
     *
     * @param pathInRepository the path below the root, for example {@code docs/config-reference.md}
     * @return the absolute path
     */
    public static Path resolve(Path pathInRepository) {
        Path start = Path.of("").toAbsolutePath();
        for (Path folder = start; folder != null; folder = folder.getParent()) {
            if (Files.isRegularFile(folder.resolve(SETTINGS_FILE))) {
                return folder.resolve(pathInRepository);
            }
        }
        return fail("no " + SETTINGS_FILE + " in " + start + " or a folder above it");
    }
}
