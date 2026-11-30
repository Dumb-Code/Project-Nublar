package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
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
