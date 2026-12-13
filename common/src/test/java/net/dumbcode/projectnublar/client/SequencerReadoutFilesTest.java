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

/** Checks the D518 scrolling strip against the monitor and the approved mock-up's extra rows. */
class SequencerReadoutFilesTest {
    private static final Path TEXTURES =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/textures"));
    // D551, the three source inks after the mask's gain, ties to even and clipped at white.
    private static final Map<Integer, Integer> GAINED =
            Map.of(0xFF429ED7, 0xFF56CDFF, 0xFF3780C5, 0xFF48A6FF, 0xFF4DC3E3, 0xFF64FEFF);
    private static final Map<Character, Integer> INKS =
            Map.of(
                    'M', GAINED.get(0xFF429ED7),
                    'D', GAINED.get(0xFF3780C5),
                    'L', GAINED.get(0xFF4DC3E3));

    /** Left edge of the artist's monitor readout (the maker's SX). */
    private static final int MONITOR_LEFT = 78;

    /** Top of the artist's monitor readout (the maker's SY). */
    private static final int MONITOR_TOP = 79;

    /** Width of the readout strip (the maker's SW). */
    private static final int STRIP_WIDTH = 13;

    /** Number of rows copied from the monitor (the maker's SH). */
    private static final int ARTIST_ROWS = 7;

    private static final List<String> EXTRA =
            List.of(
                    "MMDD.LLMD.MD.",
                    ".............",
                    "MMM.MD.MMMDD.",
                    "M.D..........",
                    "DDD.LMMD.MMDD",
                    ".............",
                    "M............",
                    "MD.LLMMDD.MMD",
                    ".............",
                    "MDD.MMDD.LMD.",
                    ".............",
                    "MMMDD.MD.LLMD",
                    ".............");

    private static final int STRIP_HEIGHT = ARTIST_ROWS + EXTRA.size();

    @Test
    void theReadoutStripIsThirteenPixelsWideAndTwentyRowsTall() throws IOException {
        BufferedImage strip = read("machine/sequencer_readout");
        assertEquals(STRIP_WIDTH, strip.getWidth());
        assertEquals(STRIP_HEIGHT, strip.getHeight());
    }

    @Test
    void theFirstSevenRowsKeepOnlyTheArtistsMonitorInk() throws IOException {
        BufferedImage texture = read("block/sequencer");
        BufferedImage strip = read("machine/sequencer_readout");
        for (int y = 0; y < ARTIST_ROWS; y++) {
            for (int x = 0; x < STRIP_WIDTH; x++) {
                int source = texture.getRGB(MONITOR_LEFT + x, MONITOR_TOP + y);
                assertEquals(
                        GAINED.getOrDefault(source, 0).intValue(), strip.getRGB(x, y), x + "," + y);
            }
        }
    }

    @Test
    void theExtraRowsFollowTheMockupAndEveryInkIsOneOfItsThreeBlues() throws IOException {
        BufferedImage strip = read("machine/sequencer_readout");
        for (int y = 0; y < strip.getHeight(); y++) {
            for (int x = 0; x < strip.getWidth(); x++) {
                int pixel = strip.getRGB(x, y);
                assertTrue(
                        pixel == 0 || INKS.containsValue(pixel),
                        "unexpected ink at " + x + "," + y);
                if (y >= ARTIST_ROWS) {
                    char mark = EXTRA.get(y - ARTIST_ROWS).charAt(x);
                    assertEquals(INKS.getOrDefault(mark, 0).intValue(), pixel, x + "," + y);
                }
            }
        }
    }

    private static BufferedImage read(String name) throws IOException {
        return ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
    }
}
