package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

class ProcessorReadoutFilesTest {
    private static final Path TEXTURES =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures"));
    private static final int WIDTH = 8;
    private static final int HEIGHT = 20;
    private static final int MONITOR_X = 78;
    private static final int MONITOR_Y = 79;
    private static final int MONITOR_ROWS = 7;
    // The monitor and EXTRA use the same three inks before the Sequencer's gain.
    private static final Map<Integer, Integer> RECOLOUR =
            Map.of(0xFF3780C5, 0xFF306EB6, 0xFF429ED7, 0xFF3780C5, 0xFF4DC3E3, 0xFF409BCF);
    private static final Map<Character, Integer> INK =
            Map.of('D', 0xFF3780C5, 'M', 0xFF429ED7, 'L', 0xFF4DC3E3, '.', 0);
    private static final List<String> EXTRA =
            List.of(
                    "MMDD.LLM",
                    "........",
                    "MMM.MD.M",
                    "M.D.....",
                    "DDD.LMMD",
                    "........",
                    "M.......",
                    "MD.LLMMD",
                    "........",
                    "MDD.MMDD",
                    "........",
                    "MMMDD.MD",
                    "........");

    @Test
    void theStripRecoloursTheUngainedCropIncludingItsBlankRows() throws IOException {
        BufferedImage monitor = read("block/sequencer");
        BufferedImage strip = read("machine/processor_readout");
        assertEquals(WIDTH, strip.getWidth());
        assertEquals(HEIGHT, strip.getHeight());
        boolean hasInk = false;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int source =
                        y < MONITOR_ROWS
                                ? monitor.getRGB(MONITOR_X + x, MONITOR_Y + y)
                                : INK.get(EXTRA.get(y - MONITOR_ROWS).charAt(x));
                int pixel = strip.getRGB(x, y);
                assertEquals(RECOLOUR.getOrDefault(source, 0).intValue(), pixel, x + "," + y);
                assertTrue(pixel == 0 || RECOLOUR.containsValue(pixel), x + "," + y);
                hasInk |= pixel != 0;
            }
        }
        assertTrue(hasInk);
    }

    @Test
    void allThreeInksComeFromTheProcessor() throws IOException {
        BufferedImage texture = read("block/processor");
        for (int ink : RECOLOUR.values()) {
            boolean found = false;
            for (int y = 0; y < texture.getHeight(); y++) {
                for (int x = 0; x < texture.getWidth(); x++) {
                    found |= texture.getRGB(x, y) == ink;
                }
            }
            assertTrue(found, Integer.toHexString(ink));
        }
    }

    private static BufferedImage read(String name) throws IOException {
        return ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
    }
}
