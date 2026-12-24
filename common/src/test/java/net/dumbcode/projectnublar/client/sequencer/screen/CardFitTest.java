package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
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
    void noNameTouchesItsAnimal() {
        List<CardFit.Size> sizes = cardSizes();
        assertEquals(45, sizes.size());
        for (boolean narrow : new boolean[] {false, true}) {
            CardModel.Area area = narrow ? CardModel.Area.NARROW : CardModel.Area.WIDE;
            var room = InfoCardTextTest.placed(narrow).animalRoom();
            int top = new SequenceLayout(narrow).cardPanel().top() + (narrow ? 17 : 2);
            int nameBottom = top + (narrow ? 3 : 2) + 11;
            var view = new PreviewView();
            var card = new CardModel(new LegacyEntityPreview(), view);
            card.setArea(area, room);
            for (CardFit.Size size : sizes) {
                card.fit(size);
                for (int angle : List.of(0, 90, 180, 270)) {
                    view.turn((angle - view.degrees()) / 30);
                    var group = card.group(new EntityRenderState(), room.left(), top, 0, null);
                    float head = group.entities().getFirst().y() - size.height() * group.scale();
                    assertTrue(head > nameBottom, size.toString());
                    // Even at maximum slide, a zoom or pan must stop at the name.
                    assertTrue(group.bounds().top() >= nameBottom + 3, size.toString());
                }
            }
        }
    }

    /** The six model bounds and the vanilla fallback sizes. Task 37 has the live renderers. */
    private static List<CardFit.Size> cardSizes() {
        List<CardFit.Size> sizes = new ArrayList<>();
        sizes.add(new CardFit.Size(2 * 4.666F, 7.723F, 0)); // Brachiosaurus
        sizes.add(new CardFit.Size(2 * 4.915F, 4.248F, 0)); // Dilophosaurus
        sizes.add(new CardFit.Size(2 * 2.950F, 3.301F, 0)); // Gallimimus
        sizes.add(new CardFit.Size(2 * 2.945F, 2.267F, 0)); // Triceratops
        sizes.add(new CardFit.Size(2 * 6.194F, 4.023F, 0)); // Tyrannosaurus
        sizes.add(new CardFit.Size(2 * 5.174F, 3.490F, 0)); // Velociraptor
        for (EntityType<?> type :
                List.of(
                        EntityTypes.ARMADILLO,
                        EntityTypes.AXOLOTL,
                        EntityTypes.BAT,
                        EntityTypes.BEE,
                        EntityTypes.CAMEL,
                        EntityTypes.CAT,
                        EntityTypes.CAVE_SPIDER,
                        EntityTypes.CHICKEN,
                        EntityTypes.COD,
                        EntityTypes.COW,
                        EntityTypes.DOLPHIN,
                        EntityTypes.DONKEY,
                        EntityTypes.FOX,
                        EntityTypes.FROG,
                        EntityTypes.GLOW_SQUID,
                        EntityTypes.GOAT,
                        EntityTypes.HOGLIN,
                        EntityTypes.HORSE,
                        EntityTypes.LLAMA,
                        EntityTypes.MOOSHROOM,
                        EntityTypes.MULE,
                        EntityTypes.NAUTILUS,
                        EntityTypes.OCELOT,
                        EntityTypes.PANDA,
                        EntityTypes.PARROT,
                        EntityTypes.PIG,
                        EntityTypes.POLAR_BEAR,
                        EntityTypes.PUFFERFISH,
                        EntityTypes.RABBIT,
                        EntityTypes.SALMON,
                        EntityTypes.SHEEP,
                        EntityTypes.SILVERFISH,
                        EntityTypes.SNIFFER,
                        EntityTypes.SPIDER,
                        EntityTypes.SQUID,
                        EntityTypes.TROPICAL_FISH,
                        EntityTypes.TURTLE,
                        EntityTypes.VILLAGER,
                        EntityTypes.WOLF)) {
            // Include a mushroom above the back and one above the head.
            List<Vector3fc> points =
                    type == EntityTypes.MOOSHROOM
                            ? List.of(new Vector3f(0, 2, 0.5F), new Vector3f(0, 2.5F, -1))
                            : List.of();
            sizes.add(CardFit.ofPoints(points, type.getWidth(), type.getHeight()));
        }
        return sizes;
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
