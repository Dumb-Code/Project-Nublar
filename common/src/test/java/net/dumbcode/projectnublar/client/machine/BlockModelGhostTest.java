package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.BlockFaceLightingTest.LightLevel;
import net.dumbcode.projectnublar.client.machine.BlockFaceLightingTest.Recorder;
import net.dumbcode.projectnublar.client.machine.BlockModelGhost.Faces;
import net.dumbcode.projectnublar.client.machine.BlockModelGhost.Place;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The see-through copy of a block that the game draws from its block model. */
class BlockModelGhostTest {
    private static final int HALF_SEE_THROUGH = 0x80FFFFFF;
    private static final int LIGHT = LightCoordsUtil.pack(3, 11);

    /** The shade of a north face in the Overworld. */
    private static final float NORTH_SHADE = 0.8F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The tinted copy is a file of its own, so the place in the atlas must not stay. */
    @Test
    void aFaceShowsTheSamePixelsOfTheTintedFile() {
        var drawn =
                draw(
                        Direction.UP,
                        UVPair.pack(0.25F, 0.5F),
                        UVPair.pack(0.25F, 1.0F),
                        UVPair.pack(0.5F, 1.0F),
                        UVPair.pack(0.375F, 0.75F));
        assertEquals(
                List.of(
                        new Vertex(5, 1, 0, 0, 0, HALF_SEE_THROUGH, LIGHT),
                        new Vertex(5, 1, 1, 0, 1, HALF_SEE_THROUGH, LIGHT),
                        new Vertex(6, 1, 1, 1, 1, HALF_SEE_THROUGH, LIGHT),
                        new Vertex(6, 1, 0, 0.5F, 0.5F, HALF_SEE_THROUGH, LIGHT)),
                drawn);
    }

    @Test
    void aSideIsAsDarkAsOnTheBlockAndStaysSeeThrough() {
        long corner = UVPair.pack(0.25F, 0.5F);
        for (Vertex vertex : draw(Direction.NORTH, corner, corner, corner, corner)) {
            assertEquals(ARGB.scaleRGB(HALF_SEE_THROUGH, NORTH_SHADE), vertex.colour());
        }
    }

    /** Draws a level square in a cell 5 blocks to the east, as if it was this side of a block. */
    private static List<Vertex> draw(Direction side, long uv0, long uv1, long uv2, long uv3) {
        var lighting = new BlockFaceLighting(() -> false);
        var level = new LightLevel(Map.of(), BlockPos.ZERO.above(2), LIGHT);
        lighting.sample(level, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), 0);

        // The texture has the second quarter of the width of the atlas and its lower half.
        var place = new Place(0.25F, 0.5F, 0.5F, 1.0F);
        var faces = new Faces(Constants.modLoc("textures/block/basic_generator.png"), place);
        faces.quads.add(
                new BakedQuad(
                        new Vector3f(0, 1, 0),
                        new Vector3f(0, 1, 1),
                        new Vector3f(1, 1, 1),
                        new Vector3f(1, 1, 0),
                        uv0,
                        uv1,
                        uv2,
                        uv3,
                        side,
                        new BakedQuad.MaterialInfo(null, null, null, -1, true, 0)));
        faces.light(lighting, HALF_SEE_THROUGH);
        var poses = new PoseStack();
        poses.translate(5, 0, 0);
        List<Vertex> drawn = new ArrayList<>();
        faces.render(poses.last(), new Vertices(drawn));
        return drawn;
    }

    private record Vertex(float x, float y, float z, float u, float v, int colour, int light) {}

    private static final class Vertices extends Recorder {
        private final List<Vertex> drawn;

        Vertices(List<Vertex> drawn) {
            this.drawn = drawn;
        }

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
            drawn.add(new Vertex(x, y, z, u, v, color, light));
        }
    }
}
