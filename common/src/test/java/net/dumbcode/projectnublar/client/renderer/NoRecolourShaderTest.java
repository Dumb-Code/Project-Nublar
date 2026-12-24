package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/**
 * Dinosaurs draw with vanilla's own render types and have no shader of the mod, so no resource pack
 * and no shader pack can break their colours. The rules hold for the files of every module that is
 * in the mod.
 */
class NoRecolourShaderTest {
    private static final List<String> MODULES =
            List.of("common", "fabric", "neoforge", "nublar-gui");

    private static final Pattern MAKES_A_RENDER_TYPE =
            Pattern.compile("\\bRenderType\\s*(\\.\\s*create\\s*\\(|::\\s*create\\b)");

    /** The light of the vehicles on the ground. It is no dinosaur. */
    private static final String VEHICLE_LIGHT = "LightPicture.java";

    @Test
    void theResourcesHaveNoRecolourShader() throws IOException {
        assertEquals(2, accessFiles().size(), "the resources are not found");
        assertEquals(
                List.of(),
                files(
                        "resources",
                        file -> isIn(file, "shaders") && file.toString().contains("recolour")));
    }

    @Test
    void noFileNamesTheRecolourShader() throws IOException {
        List<Path> texts = new ArrayList<>(sources());
        texts.addAll(files("resources", file -> isIn(file, "shaders") || isAccessFile(file)));

        assertEquals(List.of(), those(texts, file -> read(file).contains("dino_recolour")));
    }

    /**
     * A render type of the mod needs a pipeline. A shader pack does not know one of the mod's own,
     * so only the light of the vehicles makes a type, and it takes a pipeline of vanilla.
     */
    @Test
    void theModMakesNoRenderTypeWithCreate() throws IOException {
        assertTrue(MAKES_A_RENDER_TYPE.matcher("RenderType.create(\"name\", setup)").find());
        assertTrue(MAKES_A_RENDER_TYPE.matcher("RenderType\n    .create(name)").find());
        List<Path> makers =
                those(sources(), file -> MAKES_A_RENDER_TYPE.matcher(read(file)).find());
        assertEquals(1, makers.size(), makers.toString());
        assertEquals(VEHICLE_LIGHT, makers.getFirst().getFileName().toString());
        assertTrue(read(makers.getFirst()).contains("RenderSetup.builder(RenderPipelines.EYES)"));
    }

    @Test
    void noPipelineIsHandedToIris() throws IOException {
        assertEquals(List.of(), those(sources(), file -> read(file).contains("assignPipeline")));
    }

    /**
     * GeckoLib draws an invisible animal that the player still sees in a faint colour, with a type
     * that blends. The renderer of the dinosaurs keeps both.
     */
    @Test
    void theRendererKeepsTheTypeAndTheColourOfGeckoLib() throws IOException {
        Path file = Path.of("common/src/main/java/net/dumbcode/projectnublar/client/renderer");
        String source = read(RepositoryFiles.resolve(file.resolve("DinosaurRenderer.java")));

        assertTrue(source.contains("extends GeoEntityRenderer<"));
        assertFalse(source.contains(" getRenderType("));
        assertFalse(source.contains(" getRenderColor("));
    }

    @Test
    void withNoIrisNoShaderPackIsInUse() {
        assertFalse(IrisHook.isShaderPackInUse(), "the first question looks Iris up");
        assertFalse(IrisHook.isShaderPackInUse());
    }

    private static boolean isIn(Path file, String folder) {
        for (Path part : file) {
            if (part.toString().equals(folder)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAccessFile(Path file) {
        String name = file.getFileName().toString();
        return name.equals("accesstransformer.cfg") || name.endsWith(".accesswidener");
    }

    /** The file of each loader that opens classes of the game. */
    private static List<Path> accessFiles() throws IOException {
        return files("resources", NoRecolourShaderTest::isAccessFile);
    }

    /** Every Java file of the mod. */
    private static List<Path> sources() throws IOException {
        List<Path> sources = files("java", file -> file.toString().endsWith(".java"));
        assertTrue(
                sources.stream().anyMatch(file -> file.endsWith("client/renderer/IrisHook.java")),
                "the sources are not found");
        return sources;
    }

    /** The files of one kind in the main sources of every module. */
    private static List<Path> files(String kind, Predicate<Path> wanted) throws IOException {
        List<Path> found = new ArrayList<>();
        for (String module : MODULES) {
            Path folder = RepositoryFiles.resolve(Path.of(module, "src", "main", kind));
            if (!Files.isDirectory(folder)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(folder)) {
                files.filter(Files::isRegularFile)
                        .filter(file -> wanted.test(folder.relativize(file)))
                        .forEach(found::add);
            }
        }
        return found;
    }

    private static List<Path> those(List<Path> files, Predicate<Path> which) {
        return files.stream().filter(which).toList();
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }
}
