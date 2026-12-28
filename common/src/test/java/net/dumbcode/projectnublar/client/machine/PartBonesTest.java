package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.minecraft.world.level.CardinalLighting;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The bones of each part on the real models, and the paint that the dye masks have on them. */
class PartBonesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));

    /** The least alpha that the cutout pass of a dye mask draws. */
    private static final int MIN_ALPHA = 26;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static BakedGeoModel bake(String name) throws IOException {
        Path file = ASSETS.resolve("geckolib/models/block/" + name + ".geo.json");
        try (var reader = Files.newBufferedReader(file)) {
            return Geometry.GSON
                    .fromJson(JsonParser.parseReader(reader), Geometry.class)
                    .bake(Constants.modLoc("block/" + name));
        }
    }

    /** Collects the UVs of the drawn faces, four corners each. */
    private static final class Faces extends BlockFaceLightingTest.Recorder {
        private final List<float[]> corners = new ArrayList<>();

        @Override
        public void addVertex(
                float x,
                float y,
                float z,
                int color,
                float u,
                float v,
                int overlay,
                int light,
                float normalX,
                float normalY,
                float normalZ) {
            corners.add(new float[] {u, v});
        }

        /** Returns true when a face shows a pixel that the dye mask paints. */
        boolean show(BufferedImage mask) {
            for (int face = 0; face < corners.size(); face += 4) {
                var quad = corners.subList(face, face + 4);
                if (shows(quad, mask)) {
                    return true;
                }
            }
            return false;
        }

        private static boolean shows(List<float[]> quad, BufferedImage mask) {
            int left = edge(quad, 0, mask.getWidth(), false);
            int right = edge(quad, 0, mask.getWidth(), true);
            int top = edge(quad, 1, mask.getHeight(), false);
            int bottom = edge(quad, 1, mask.getHeight(), true);
            for (int y = top; y < bottom; y++) {
                for (int x = left; x < right; x++) {
                    if (mask.getRGB(x, y) >>> 24 >= MIN_ALPHA) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static int edge(List<float[]> quad, int axis, int size, boolean far) {
            var edges = quad.stream().mapToDouble(corner -> corner[axis] * size);
            return (int) Math.round(far ? edges.max().orElseThrow() : edges.min().orElseThrow());
        }
    }

    private static Faces draw(BakedGeoModel model, PartBones bones, int parts) {
        var pass = new LitPass(new PoseStack(), model, CardinalLighting.DEFAULT, false);
        var faces = new Faces();
        pass.renderPosed(() -> bones.render(pass, faces, parts, -1));
        return faces;
    }

    private static void check(
            String name, int partCount, int painted, ToIntFunction<GeoBone> partOf)
            throws IOException {
        BakedGeoModel model = bake(name);
        PartBones bones = new PartBones(model, partOf);
        BufferedImage mask =
                ImageIO.read(ASSETS.resolve("textures/block/" + name + "_dye_mask.png").toFile());
        int drawn = 0;
        for (int part = 0; part < partCount; part++) {
            Faces faces = draw(model, bones, 1 << part);
            assertFalse(faces.corners.isEmpty(), name + " part " + part + " has no bone");
            assertEquals(
                    (painted & 1 << part) != 0, faces.show(mask), name + " paint of part " + part);
            drawn += faces.corners.size();
        }
        var pass = new LitPass(new PoseStack(), model, CardinalLighting.DEFAULT, false);
        var whole = new Faces();
        pass.renderPosed(() -> model.render(pass, whole, 0, 0, -1));
        assertEquals(whole.corners.size(), drawn, name + " bones drawn once in one part");
        assertTrue(bones.isOf(model));
        assertFalse(bones.isOf(bake(name)), "bones of the model before a resource reload");
    }

    private static void check(MachineDefinition machine) throws IOException {
        var parts = machine.parts();
        check(
                machine.name(),
                parts.size(),
                machine.paintedMask(),
                bone -> MachineRenderer.partOf(parts, bone));
    }

    @Test
    void eachPaintedPartHasBonesInTheDyeMaskAndNoOtherPartHas() throws IOException {
        check(ProcessorMachine.DEFINITION);
        check(SequencerMachine.DEFINITION);
        check(EggPrinterMachine.DEFINITION);
        check(IncubatorMachine.DEFINITION);
        check(
                "advanced_generator",
                AdvancedGeneratorParts.COUNT,
                AdvancedGeneratorParts.FULL_MASK,
                AdvancedGeneratorRenderer::partOf);
    }

    @Test
    void aPartDrawsAtItsPlaceUnderAHiddenParent() throws IOException {
        BakedGeoModel model = bake("incubator");
        var parts = IncubatorMachine.DEFINITION.parts();
        PartBones bones = new PartBones(model, bone -> MachineRenderer.partOf(parts, bone));
        // The arm base is a child of the body, whose faces must not come with it.
        var body = draw(model, bones, 1 << IncubatorMachine.BASE);
        var armBase = draw(model, bones, 1 << IncubatorMachine.ARM_BASE);
        var both = draw(model, bones, 1 << IncubatorMachine.BASE | 1 << IncubatorMachine.ARM_BASE);
        assertEquals(7 * 6 * 4, armBase.corners.size());
        assertEquals(both.corners.size(), body.corners.size() + armBase.corners.size());
    }
}
