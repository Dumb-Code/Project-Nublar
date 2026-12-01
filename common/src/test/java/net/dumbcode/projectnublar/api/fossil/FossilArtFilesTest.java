package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class FossilArtFilesTest {

    private static final String TEXTURES = "/assets/projectnublar/textures/";

    @Test
    void everyBlockPieceHasItsThreeSourceLooks() throws IOException {
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilPiece piece : SpeciesPieces.of(species)) {
                assertLook(piece, Quality.PRISTINE, "fresh");
                assertLook(piece, Quality.FRAGMENTED, "fragmented");
                assertLook(piece, Quality.COMMON, "fossilized");
            }
        }
    }

    @Test
    void noSauropedSpelling() throws IOException, URISyntaxException {
        Path root = Path.of(resource("block/fossil_overlay").toURI());
        try (Stream<Path> paths = Files.walk(root)) {
            assertTrue(paths.noneMatch(path -> path.getFileName().toString()
                    .contains("sauroped")));
        }
    }

    @Test
    void amberItemSpriteExists() throws IOException {
        assertImage("item/amber.png");
    }

    @Test
    void thePouchSpriteIsAHardEdgedSixteenBySixteen() throws IOException {
        URL pouch = resource("item/fossil_pouch.png");
        BufferedImage sprite = ImageIO.read(pouch);
        assertNotNull(sprite, "Fossil pouch must be a readable image");
        assertEquals(16, sprite.getWidth());
        assertEquals(16, sprite.getHeight());

        Set<Integer> palette = new HashSet<>();
        int opaquePixels = 0;
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                int pixel = sprite.getRGB(x, y);
                palette.add(pixel);
                int alpha = pixel >>> 24;
                if (alpha == 255) {
                    opaquePixels++;
                } else {
                    assertEquals(0, alpha, "Partial alpha at " + x + ", " + y);
                }
            }
        }
        assertTrue(palette.size() <= 12, "Pouch colours: " + palette.size());
        assertTrue(opaquePixels >= 60, "Opaque pouch pixels: " + opaquePixels);

        String bundlePath = "/assets/minecraft/textures/item/bundle.png";
        try (InputStream bundle = FossilArtFilesTest.class.getResourceAsStream(bundlePath);
                InputStream picked = pouch.openStream()) {
            assertNotNull(bundle, bundlePath);
            assertFalse(Arrays.equals(bundle.readAllBytes(), picked.readAllBytes()),
                    "Fossil pouch is byte-equal to the vanilla bundle");
        }
    }

    @Test
    void theAmberLayerHoldsOnlyTheAmberPixels() throws IOException {
        String folder = "block/fossil_overlay/amber/";
        BufferedImage layer = ImageIO.read(resource(folder + "amber_ore_layer.png"));
        assertNotNull(layer, "Amber ore layer must be a readable image");
        assertEquals(16, layer.getWidth());
        assertEquals(16, layer.getHeight());

        int opaquePixels = 0;
        int transparentPixels = 0;
        for (int y = 0; y < layer.getHeight(); y++) {
            for (int x = 0; x < layer.getWidth(); x++) {
                Color pixel = new Color(layer.getRGB(x, y), true);
                if (pixel.getAlpha() == 255) {
                    boolean gray = pixel.getRed() == pixel.getGreen()
                            && pixel.getGreen() == pixel.getBlue();
                    assertFalse(gray, "Opaque gray pixel at " + x + ", " + y);
                    opaquePixels++;
                } else {
                    assertEquals(0, pixel.getAlpha(), "Partial alpha at " + x + ", " + y);
                    transparentPixels++;
                }
            }
        }
        assertEquals(77, opaquePixels);
        assertEquals(179, transparentPixels);
        assertNull(FossilArtFilesTest.class.getResource(TEXTURES + folder + "amber.png"),
                "Obsolete amber ore overlay still exists");
    }

    private static void assertLook(FossilPiece piece, Quality quality, String look)
            throws IOException {
        String path = "block/fossil_overlay/" + piece.folder() + "/" + look + "/"
                + piece.getSerializedName();
        assertEquals(path, piece.texturePath(quality));
        assertImage(path + ".png");
    }

    private static void assertImage(String path) throws IOException {
        assertNotNull(ImageIO.read(resource(path)), path);
    }

    private static URL resource(String path) {
        URL url = FossilArtFilesTest.class.getResource(TEXTURES + path);
        assertNotNull(url, path);
        return url;
    }
}
