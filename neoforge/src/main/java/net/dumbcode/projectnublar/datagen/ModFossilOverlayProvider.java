package net.dumbcode.projectnublar.datagen;

import com.google.common.hash.Hashing;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Generates Poor overlays for fossil pieces that have no artist-supplied Poor texture. */
public final class ModFossilOverlayProvider implements DataProvider {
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
            String poor = TEXTURES + piece.texturePath(Quality.POOR) + ".png";
            if (Files.isRegularFile(artistResources.resolve(poor))) {
                continue;
            }
            try {
                writePoor(cache, generated.resolve(poor), piece);
            } catch (IOException e) {
                return CompletableFuture.failedFuture(new IOException("Generating " + poor, e));
            }
        }
        return CompletableFuture.completedFuture(null);
    }

    @SuppressWarnings("deprecation") // Minecraft's datagen cache uses SHA-1.
    private static void writePoor(CachedOutput cache, Path output, FossilPiece piece)
            throws IOException {
        String source = "/" + TEXTURES + piece.texturePath(Quality.COMMON) + ".png";
        try (InputStream input = ModFossilOverlayProvider.class.getResourceAsStream(source)) {
            if (input == null) {
                throw new IOException("Missing Common overlay " + source);
            }
            int size = PoorLook.FRAME;
            BufferedImage common = ImageIO.read(input);
            if (common == null || common.getWidth() != size || common.getHeight() != size) {
                throw new IOException("Expected a 16 x 16 Common overlay at " + source);
            }
            int[] poor = PoorLook.breakInTwo(common.getRGB(0, 0, size, size, null, 0, size));
            BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            result.setRGB(0, 0, size, size, poor, 0, size);
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(result, "png", png);
            byte[] bytes = png.toByteArray();
            cache.writeIfNeeded(output, bytes, Hashing.sha1().hashBytes(bytes));
        }
    }

    @Override
    public String getName() {
        return "Project Nublar fossil overlays";
    }
}
