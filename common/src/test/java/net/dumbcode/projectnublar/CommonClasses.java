package net.dumbcode.projectnublar;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.net.URISyntaxException;
import java.nio.file.Path;

/**
 * The common module's production classes, for the tests of structure rules.
 *
 * <p>They are read once for all tests, at the first call: a second copy does not fit into the
 * memory of a full test run. They come from the folder that holds common's own compiled {@link
 * Constants}, not from a loader jar, so the rules see exactly what common compiles.
 */
public final class CommonClasses {
    private CommonClasses() {
        throw new AssertionError();
    }

    /** Returns the shared classes. */
    public static JavaClasses get() {
        return Holder.CLASSES;
    }

    private static Path folder() {
        try {
            return Path.of(
                    Constants.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Cannot locate common's compiled classes", e);
        }
    }

    /** Reads the classes when a test first asks for them. */
    private static final class Holder {
        private static final JavaClasses CLASSES = new ClassFileImporter().importPath(folder());
    }
}
