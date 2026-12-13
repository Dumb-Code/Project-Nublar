package net.dumbcode.projectnublar.client.sequencer.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

class ScreenColoursTest {
    @Test
    void paletteMatchesTheTextureColoursRecordedByTheMockUpMaker() {
        assertEquals(0x16181F, ScreenColours.paper(0));
        assertEquals(0x1F222A, ScreenColours.paper(1));
        assertEquals(ScreenColours.paper(0), ScreenColours.paper(2));
        assertEquals(0x429ED7, ScreenColours.INK);
        assertEquals(0x3780C5, ScreenColours.DARK_INK);
        assertEquals(0x4DC3E3, ScreenColours.LIGHT_INK);
        assertEquals(0x30B029, ScreenColours.LOW);
        assertEquals(0x47C234, ScreenColours.HIGH);
        assertEquals(0x77D13F, ScreenColours.SHINE);
        assertEquals(0x667685, ScreenColours.TRACK);
        assertEquals(0x4DC3E3, ScreenColours.line(1));
        assertEquals(0xB6EDE4, ScreenColours.line(0));
    }

    @Test
    void everyPaletteColourAppearsInTheSequencerTexture() throws IOException {
        Path file =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/main/resources/assets/projectnublar/textures/block/sequencer.png"));
        BufferedImage texture = ImageIO.read(file.toFile());
        Set<Integer> pixels = new HashSet<>();
        for (int y = 0; y < texture.getHeight(); y++) {
            for (int x = 0; x < texture.getWidth(); x++) {
                int argb = texture.getRGB(x, y);
                if ((argb >>> 24) != 0) {
                    pixels.add(argb & 0xFFFFFF);
                }
            }
        }
        for (int colour :
                new int[] {
                    ScreenColours.paper(0),
                    ScreenColours.paper(1),
                    ScreenColours.INK,
                    ScreenColours.DARK_INK,
                    ScreenColours.LIGHT_INK,
                    ScreenColours.LOW,
                    ScreenColours.HIGH,
                    ScreenColours.SHINE,
                    ScreenColours.TRACK,
                    ScreenColours.line(0)
                }) {
            assertTrue(
                    pixels.contains(colour), () -> "sequencer.png lacks #%06X".formatted(colour));
        }
    }
}
