package net.dumbcode.projectnublar;

import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Finds files of the repository, such as the pages under {@code docs}, from a test. The working
 * directory of a test is not the repository root: {@code common/build.gradle} runs the tests in
 * {@code common/build/test-run}, and an IDE may use another folder. So the lookup walks up from
 * the working directory to the first folder that holds {@value #SETTINGS_FILE}.
 */
public final class RepositoryFiles {
    /** The file at the repository root; the walk up from the working directory stops there. */
    private static final String SETTINGS_FILE = "settings.gradle";

    private RepositoryFiles() {
    }

    /**
     * Resolves a path against the repository root, the folder that holds {@value #SETTINGS_FILE}.
     * The file at the result may not exist. When neither the working directory nor a folder
     * above it holds {@value #SETTINGS_FILE}, it fails the calling test with a message that
     * names the working directory.
     *
     * @param pathInRepository the path below the root, for example {@code docs/config-reference.md}
     * @return the absolute path
     * @throws org.opentest4j.AssertionFailedError if no folder holds {@value #SETTINGS_FILE}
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
