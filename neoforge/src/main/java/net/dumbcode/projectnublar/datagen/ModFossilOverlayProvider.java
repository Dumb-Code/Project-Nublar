package net.dumbcode.projectnublar.datagen;

import com.google.common.hash.Hashing;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Generates missing Poor overlays and the three translucent copies of each fossil look. */
public final class ModFossilOverlayProvider implements DataProvider {
    static final int FULL_OPACITY = 100;
    static final List<Integer> OPACITY_LEVELS = List.of(15, 43, 72, FULL_OPACITY);
    private static final String TEXTURES = "assets/projectnublar/textures/";
    private final Path generated;
    private final Path artistResources;

    /** Writes to the shared generated resources and checks the adjacent main source set for art. */
    public ModFossilOverlayProvider(PackOutput output) {
        generated = output.getOutputFolder();
        // The data run targets common/src/generated/resources. Its class path also contains
        // yesterday's generated textures, so a class-path lookup cannot identify an artist file.
        artistResources = generated.getParent().resolveSibling("main").resolve("resources");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        for (FossilPiece piece : FossilPiece.values()) {
            for (Quality quality : Quality.values()) {
                String path = TEXTURES + piece.texturePath(quality) + ".png";
                try {
                    BufferedImage source = readOverlayOrWriteMissingPoor(cache, piece, quality, path);
                    for (int level : OPACITY_LEVELS) {
                        if (level < FULL_OPACITY) {
                            String copy = TEXTURES + texturePath(piece, quality, level) + ".png";
                            write(cache, generated.resolve(copy), scaleAlpha(source, level));
                        }
                    }
                } catch (IOException e) {
                    return CompletableFuture.failedFuture(new IOException("Generating " + path, e));
                }
            }
        }
        return CompletableFuture.completedFuture(null);
    }

    static String texturePath(FossilPiece piece, Quality quality, int level) {
        return level == FULL_OPACITY ? piece.texturePath(quality)
                : "block/fossil_overlay_opacity/" + level + "/" + piece.folder() + "/"
                        + quality.artFolder() + "/" + piece.getSerializedName();
    }

    private static BufferedImage read(Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new IOException("Unreadable overlay " + path);
        }
        return image;
    }

    private BufferedImage readOverlayOrWriteMissingPoor(CachedOutput cache, FossilPiece piece,
            Quality quality, String path) throws IOException {
        Path artist = artistResources.resolve(path);
        if (quality != Quality.POOR || Files.isRegularFile(artist)) {
            return read(artist);
        }
        Path source = artistResources.resolve(
                TEXTURES + piece.texturePath(Quality.COMMON) + ".png");
        BufferedImage common = read(source);
        int size = PoorLook.FRAME;
        if (common.getWidth() != size || common.getHeight() != size) {
            throw new IOException("Expected a 16 x 16 Common overlay at " + source);
        }
        int[] poor = PoorLook.breakInTwo(common.getRGB(0, 0, size, size, null, 0, size));
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, size, size, poor, 0, size);
        write(cache, generated.resolve(path), result);
        return result;
    }

    private static BufferedImage scaleAlpha(BufferedImage source, int percent) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int pixel = source.getRGB(x, y);
                int alpha = Math.round((pixel >>> 24) * percent / (float) FULL_OPACITY);
                result.setRGB(x, y, (alpha << 24) | (pixel & 0xFFFFFF));
            }
        }
        return result;
    }

    @SuppressWarnings("deprecation") // Minecraft's datagen cache uses SHA-1.
    private static void write(CachedOutput cache, Path output, BufferedImage image)
            throws IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        byte[] bytes = png.toByteArray();
        cache.writeIfNeeded(output, bytes, Hashing.sha1().hashBytes(bytes));
    }

    @Override
    public String getName() {
        return "Project Nublar fossil overlays";
    }
}
