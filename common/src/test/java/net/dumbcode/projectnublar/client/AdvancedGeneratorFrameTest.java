package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdvancedGeneratorFrameTest {
    private static final int STEEL = 0xFF575757;
    private BufferedImage basic;
    private BufferedImage advanced;

    @BeforeEach
    void readFrames() throws IOException {
        Path containers =
                RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"))
                        .resolve("textures/gui/sprites/container");
        basic = ImageIO.read(containers.resolve("basic_generator.png").toFile());
        advanced = ImageIO.read(containers.resolve("advanced_generator.png").toFile());
    }

    @Test
    void theFrameIs176By182() {
        assertEquals(176, advanced.getWidth());
        assertEquals(182, advanced.getHeight());
    }

    @Test
    void outsideTheSevenChangesEveryRowIsItsBasicRow() {
        assertRows(0, 42, 0);
        assertRows(27, 42, 43);
        assertRows(43, 165, 59);
    }

    private void assertRows(int first, int last, int top) {
        for (int row = first; row <= last; row++) {
            int y = top + row - first;
            for (int x = 0; x < 176; x++) {
                if (hasSeparatePixelCheck(x, y)) {
                    continue;
                }
                boolean intake = x >= 4 && x <= 53 && y >= 17 && y <= 58;
                boolean lowerEdge = x >= 4 && x <= 29 && y >= 59 && y <= 60;
                int expected = intake || lowerEdge ? STEEL : basic.getRGB(x, row);
                assertPixel(expected, x, y);
            }
        }
    }

    private static boolean hasSeparatePixelCheck(int x, int y) {
        boolean slots = x >= 7 && x <= 42 && y >= 20 && y <= 55;
        boolean bolt = x >= 8 && x <= 23 && y >= 63 && y <= 78;
        boolean border = x >= 2 && x <= 3 && y >= 43 && y <= 45;
        boolean title = x >= 104 && x <= 108 && y >= 3 && y <= 15;
        return slots || bolt || border || title || (x == 56 && y == 43);
    }

    @Test
    void thePlateOfTheTitleIsFourPixelsWider() {
        // "Advanced Generator" is 104 pixels wide with its shadow.
        for (int y = 3; y <= 15; y++) {
            for (int x = 104; x <= 107; x++) {
                assertPixel(advanced.getRGB(6, y == 14 ? 13 : y), x, y);
            }
            assertPixel(basic.getRGB(104, y), 108, y);
        }
    }

    @Test
    void thePipeKeepsEveryPixel() {
        assertCopy(basic.getSubimage(54, 15, 50, 8), 54, 15);
    }

    @Test
    void thePlateKeepsEveryPixelSixteenRowsLower() {
        assertCopy(basic.getSubimage(30, 43, 28, 23), 30, 59);
    }

    @Test
    void thePlayerInventoryKeepsEveryPixelSixteenRowsLower() {
        assertCopy(basic.getSubimage(0, 69, 176, 97), 0, 85);
    }

    @Test
    void eachOfTheFourSlotFramesEqualsTheBasicSlotFrame() {
        BufferedImage slot = basic.getSubimage(7, 46, 18, 18);
        assertCopy(slot, 7, 20);
        assertCopy(slot, 25, 20);
        assertCopy(slot, 7, 38);
        assertCopy(slot, 25, 38);
    }

    private void assertCopy(BufferedImage source, int left, int top) {
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                assertPixel(source.getRGB(x, y), left + x, top + y);
            }
        }
    }

    @Test
    void theBoltBoxHasTheDarkFill() {
        for (int y = 63; y <= 78; y++) {
            for (int x = 8; x <= 23; x++) {
                assertPixel(0xFF292929, x, y);
            }
        }
    }

    @Test
    void theDarkInnerBorderIsWholeFromY43To45() {
        for (int y = 43; y <= 45; y++) {
            for (int x = 2; x <= 3; x++) {
                assertPixel(0xFF3B3B3B, x, y);
            }
        }
    }

    @Test
    void thePixelAt56And43IsSteel() {
        assertPixel(STEEL, 56, 43);
    }

    private void assertPixel(int expected, int x, int y) {
        assertEquals(expected, advanced.getRGB(x, y), x + "," + y);
    }
}
