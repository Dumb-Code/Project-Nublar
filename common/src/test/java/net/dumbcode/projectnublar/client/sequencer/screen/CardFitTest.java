package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Unit;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The size of an animal on the info card, from the corners of the model that its renderer draws
 * (F1.4d). Which corners a real animal has needs the game's renderers: the agent playtest looks at
 * every animal.
 */
class CardFitTest {
    private static final double TOLERANCE = 1.0e-4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theLengthIsTwiceTheFarthestPointFromTheAxis() {
        CardFit.Size size =
                CardFit.ofPoints(
                        List.of(new Vector3f(-3, 1, 4), new Vector3f(2, 9, 0)), 0.5F, 0.5F);

        assertEquals(10, size.length(), TOLERANCE);
    }

    @Test
    void theHeightIsTheHighestPointAboveTheFeet() {
        CardFit.Size size =
                CardFit.ofPoints(
                        List.of(new Vector3f(1, 0, 0), new Vector3f(0, 2.5F, 0)), 0.5F, 0.5F);

        assertEquals(2.5, size.height(), TOLERANCE);
        assertEquals(0, size.below(), TOLERANCE);
    }

    /** A squid's arms hang below its feet. */
    @Test
    void aPointBelowTheFeetCountsOnItsOwn() {
        CardFit.Size size =
                CardFit.ofPoints(
                        List.of(new Vector3f(0, 0.8F, 0), new Vector3f(0, -1.25F, 0)), 0.8F, 0.8F);

        assertEquals(0.8, size.height(), TOLERANCE);
        assertEquals(1.25, size.below(), TOLERANCE);
    }

    @Test
    void noPointsGiveTheHitboxRule() {
        assertEquals(new CardFit.Size(1.5F, 3, 0), CardFit.ofPoints(List.of(), 0.75F, 2));
    }

    /** A cube of 16 model pixels, 2 blocks up and drawn at double size: 2 to 4 blocks up. */
    @Test
    void aSubmittedModelGivesTheCornersOfItsCubesAsItDraws() {
        ModelPart.Cube cube =
                new ModelPart.Cube(
                        0,
                        0,
                        -8,
                        0,
                        -8,
                        16,
                        16,
                        16,
                        0,
                        0,
                        0,
                        false,
                        64,
                        64,
                        EnumSet.allOf(Direction.class));
        Model.Simple model =
                new Model.Simple(new ModelPart(List.of(cube), Map.of()), texture -> null);
        PoseStack pose = new PoseStack();
        pose.translate(0, 2, 0);
        pose.scale(2, 2, 2);
        List<Vector3fc> points = new ArrayList<>();

        CardFit.addPoints(
                new ModelFeatureRenderer.Submit<>(
                        null, pose.last(), model, Unit.INSTANCE, 0, 0, 0, null, null),
                points);
        CardFit.Size size = CardFit.ofPoints(points, 0.5F, 0.5F);

        assertEquals(2 * Math.sqrt(2), size.length(), TOLERANCE);
        assertEquals(4, size.height(), TOLERANCE);
    }
}
