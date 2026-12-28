package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The approved pictures that the client scenes put beside their own are in the repository. */
final class ApprovedPicturesTest {
    private static final Path PICTURES =
            RepositoryFiles.resolve(Path.of("fabric/src/main/resources/templates/approved"));
    private static final Path SCENES =
            RepositoryFiles.resolve(
                    Path.of("fabric/src/main/java/net/dumbcode/projectnublar/clientgametest"));

    /** Git ignores this folder, so a fresh clone does not have it. */
    private static final String IGNORED_FOLDER = "docs/mockups";

    private static final List<String> NAMES =
            List.of(
                    "2026-12-08-dyes-basic-generator.png",
                    "2026-12-08-dyes-egg-printer-glass.png",
                    "2026-12-08-dyes-egg-printer.png",
                    "2026-12-08-dyes-fossil-processor.png",
                    "2026-12-08-dyes-incubator-glass.png",
                    "2026-12-08-dyes-incubator.png",
                    "2026-12-21-egg-printer-cable-port.png",
                    "2026-12-21-egg-printer-ghost-egg.png",
                    "2026-12-21-egg-printer-screen-approved.png",
                    "2026-12-21-egg-printer-tyrannosaurus-egg.png",
                    "2026-12-21-large-generator-screen-approved.png",
                    "2026-12-21-machine-tabs-behind-the-screen.png",
                    "2026-12-22-incubator-cable-port.png",
                    "2026-12-22-incubator-long-arm.png",
                    "2026-12-22-incubator-screen-approved.png",
                    "2026-12-23-eyeshine-dilophosaurus-a-approved.png",
                    "2026-12-23-eyeshine-tyrannosaurus-a-approved.png",
                    "2026-12-23-eyeshine-velociraptor-c-approved.png",
                    "advanced-generator-five-parts.png",
                    "pigment/galli-jp_male.png",
                    "pigment/rex-male.png");

    @Test
    void everyApprovedPictureIsThere() {
        List<String> missing =
                NAMES.stream()
                        .filter(name -> !Files.isRegularFile(PICTURES.resolve(name)))
                        .toList();
        assertEquals(List.of(), missing, "Missing below " + PICTURES);
    }

    @Test
    void noTestSourceReadsTheIgnoredFolder() throws IOException {
        List<Path> scenes;
        try (Stream<Path> files = Files.walk(SCENES)) {
            scenes = files.filter(file -> file.toString().endsWith(".java")).toList();
        }
        assertFalse(scenes.isEmpty(), "No scene source below " + SCENES);
        for (Path scene : scenes) {
            List<String> reads =
                    Files.readAllLines(scene).stream()
                            .filter(line -> line.contains(IGNORED_FOLDER) && !isComment(line))
                            .toList();
            assertEquals(List.of(), reads, scene + " reads " + IGNORED_FOLDER);
        }
    }

    /** A comment may still name the approved look that a scene shows. */
    private static boolean isComment(String line) {
        String text = line.strip();
        return text.startsWith("*") || text.startsWith("/*") || text.startsWith("//");
    }
}
