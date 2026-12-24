package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The patterns against the masks of the tool that made the approved pictures ({@code
 * tools/pigment/patterns.py}): three animals with six patterns each. A pattern that changes here
 * changes every saved animal that shows it.
 */
class PatchFixturesTest {
    private static final int FIXTURES = 18;
    private static final int BLOCKS = 256;
    private static final int GRID = 4;

    /**
     * How many blocks of one mask may differ, by one level each. The corners of a baked model are
     * floats and those of the tool doubles, so two blocks with nearly one score can change places.
     */
    private static final int MOST_DIFFERENT = 10;

    /** The strengths of the patterns, the weakest first: "one level" is one place in this list. */
    private static final Map<String, List<Integer>> LEVELS =
            Map.of(
                    "splashes", List.of(0, 64, 102, 128, 255),
                    "frosting", List.of(0, 51, 77, 102, 128, 191, 255));

    /** The strengths of a pattern that is not graded. */
    private static final List<Integer> SOLID = List.of(0, 255);

    private static final String MODELS = "geckolib/models/entity/";
    private static final String TEXTURES = "textures/entity/";

    @Test
    void everyFixtureEqualsItsMask() throws IOException, URISyntaxException {
        List<Path> fixtures = fixtures();
        assertEquals(FIXTURES, fixtures.size());
        for (Path fixture : fixtures) {
            JsonObject numbers =
                    JsonParser.parseString(Files.readString(fixture)).getAsJsonObject();
            String model = name(numbers, "model", MODELS, ".geo.json");
            ModelSurface surface = ShippedSurface.asTheToolReadsIt(model);
            assertEquals(numbers.get("blocks").getAsInt(), surface.size(), fixture.toString());

            String pattern = numbers.get("pattern").getAsString();
            int[] eyes = ShippedSurface.layer(name(numbers, "eyes", TEXTURES, ".png"));
            PatchMask mask =
                    PatchMask.of(
                            surface,
                            Occupancy.of(eyes, ShippedSurface.SKIN, ShippedSurface.SKIN),
                            PatchKind.valueOf(pattern.toUpperCase(Locale.ROOT)),
                            numbers.get("seed").getAsLong(),
                            numbers.get("seeds").getAsInt(),
                            numbers.get("coverage").getAsDouble(),
                            0);
            BufferedImage grid =
                    ImageIO.read(
                            fixture.resolveSibling(numbers.get("grid").getAsString()).toFile());
            List<Integer> levels = LEVELS.getOrDefault(pattern, SOLID);
            int differences = differences(mask, grid, levels);
            assertTrue(
                    differences <= MOST_DIFFERENT,
                    differences + " blocks differ in " + fixture.getFileName());
        }
    }

    @Test
    void onlyTwoStrengthsOfThePatternThatFollowEachOtherAreOneLevelApart() {
        List<Integer> graded = LEVELS.get("splashes");

        assertTrue(areOneLevelApart(0, 255, SOLID));
        assertTrue(areOneLevelApart(102, 64, graded));
        assertFalse(areOneLevelApart(64, 128, graded), "two levels");
        assertFalse(areOneLevelApart(0, 254, SOLID), "254 is no strength of a solid pattern");
        assertFalse(areOneLevelApart(50, 0, graded), "50 is no strength of the splashes");
        assertFalse(areOneLevelApart(50, 51, graded), "neither is one");
    }

    private static boolean areOneLevelApart(int one, int other, List<Integer> levels) {
        return levels.contains(one)
                && levels.contains(other)
                && Math.abs(levels.indexOf(one) - levels.indexOf(other)) == 1;
    }

    /** Counts the blocks with another strength than the grid. */
    private static int differences(PatchMask mask, BufferedImage grid, List<Integer> levels) {
        assertEquals(BLOCKS, grid.getWidth());
        assertEquals(BLOCKS, grid.getHeight());
        int differences = 0;
        for (int row = 0; row < BLOCKS; row++) {
            for (int column = 0; column < BLOCKS; column++) {
                int wanted = grid.getRaster().getSample(column, row, 0);
                int texel = (row * ShippedSurface.SKIN + column) * GRID;
                int found = mask.strengthAt(texel);
                if (wanted != found) {
                    differences++;
                    assertTrue(
                            areOneLevelApart(wanted, found, levels), found + " and not " + wanted);
                }
            }
        }
        return differences;
    }

    private static String name(JsonObject numbers, String key, String folder, String ending) {
        String path = numbers.get(key).getAsString();
        assertTrue(path.startsWith(folder) && path.endsWith(ending), path);
        return path.substring(folder.length(), path.length() - ending.length());
    }

    private static List<Path> fixtures() throws IOException, URISyntaxException {
        var folder = PatchFixturesTest.class.getResource("/patterns");
        assertNotNull(folder, "no fixture is on the test class path");
        try (Stream<Path> files = Files.list(Path.of(folder.toURI()))) {
            return files.filter(file -> file.toString().endsWith(".json")).sorted().toList();
        }
    }
}
