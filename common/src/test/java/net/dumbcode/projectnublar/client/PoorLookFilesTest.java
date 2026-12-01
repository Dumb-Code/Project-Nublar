package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import org.junit.jupiter.api.Test;

class PoorLookFilesTest {
    private static final Path SOURCE =
            RepositoryFiles.resolve(Path.of("common/src/main/resources"));
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources"));

    @Test
    void everyPieceHasAPoorLook() throws IOException {
        assertEquals(18, FossilPiece.values().length);
        for (FossilPiece piece : FossilPiece.values()) {
            Path path = poorPath(piece);
            Path artist = SOURCE.resolve(path);
            Path generated = GENERATED.resolve(path);
            if (Files.isRegularFile(artist)) {
                assertFalse(Files.exists(generated), "Generated copy shadows " + artist);
            }
            BufferedImage poor = read(Files.isRegularFile(artist) ? artist : generated);
            BufferedImage common = common(piece);
            assertEquals(common.getWidth(), poor.getWidth(), path.toString());
            assertEquals(common.getHeight(), poor.getHeight(), path.toString());
        }
    }

    @Test
    void transparentBreakDividesTheCommonBoneAndPreservesItsRemainingColours() throws IOException {
        for (FossilPiece piece : FossilPiece.values()) {
            Path path = poorPath(piece);
            if (Files.isRegularFile(SOURCE.resolve(path))) {
                continue; // The artist owns the shape and colours of a replacement.
            }
            BufferedImage common = common(piece);
            BufferedImage poor = read(GENERATED.resolve(path));
            // Raw moments give the centroid and principal axis of the Common silhouette.
            int count = 0;
            double xSum = 0;
            double ySum = 0;
            double xx = 0;
            double yy = 0;
            double xy = 0;
            for (int y = 0; y < common.getHeight(); y++) {
                for (int x = 0; x < common.getWidth(); x++) {
                    if ((common.getRGB(x, y) >>> 24) != 0) {
                        count++;
                        xSum += x;
                        ySum += y;
                        xx += x * x;
                        yy += y * y;
                        xy += x * y;
                    }
                }
            }
            double axis = Math.atan2(2 * (xy - xSum * ySum / count),
                    xx - xSum * xSum / count - yy + ySum * ySum / count) / 2;
            double nx = Math.cos(axis + Math.toRadians(20));
            double ny = Math.sin(axis + Math.toRadians(20));
            double halfWidth = (Math.abs(nx) + Math.abs(ny)) / 2;
            Map<Integer, Integer> remaining = new HashMap<>();
            Map<Integer, Integer> actual = new HashMap<>();
            int cut = 0;
            int left = 0;
            int right = 0;
            for (int y = 0; y < common.getHeight(); y++) {
                for (int x = 0; x < common.getWidth(); x++) {
                    int before = common.getRGB(x, y);
                    int after = poor.getRGB(x, y);
                    double distance = (x - xSum / count) * nx + (y - ySum / count) * ny;
                    if (Math.abs(distance) < halfWidth) {
                        assertEquals(0, after >>> 24, piece + " gap at " + x + "," + y);
                        if ((before >>> 24) != 0) {
                            cut++;
                        }
                    } else if ((before >>> 24) != 0) {
                        remaining.merge(before, 1, Integer::sum);
                    }
                    if ((after >>> 24) != 0) {
                        actual.merge(after, 1, Integer::sum);
                        if (distance < 0) {
                            left++;
                        } else {
                            right++;
                        }
                    }
                }
            }
            assertTrue(cut > 0 && left > 0 && right > 0, piece + " needs two broken ends");
            assertEquals(remaining, actual, piece + " lost or recoloured pixels outside the cut");
        }
    }

    private static Path poorPath(FossilPiece piece) {
        return Path.of("assets/projectnublar/textures/block/fossil_overlay", piece.folder(),
                "poor", piece.getSerializedName() + ".png");
    }

    private static BufferedImage common(FossilPiece piece) throws IOException {
        String path = "/assets/projectnublar/textures/"
                + piece.texturePath(Quality.COMMON) + ".png";
        URL resource = PoorLookFilesTest.class.getResource(path);
        assertNotNull(resource, path);
        BufferedImage image = ImageIO.read(resource);
        assertNotNull(image, path);
        return image;
    }

    private static BufferedImage read(Path file) throws IOException {
        assertTrue(Files.isRegularFile(file), "Missing " + file);
        BufferedImage image = ImageIO.read(file.toFile());
        assertNotNull(image, file.toString());
        return image;
    }
}
