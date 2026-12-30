package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the box, the tip and the pose of a lying egg against the shipped shells. */
final class LyingEggTest {
    private static final float EPSILON = 1.0E-5F;

    /** The shell has no raised cracks, whose 0.02 pixels the lying pose allows for. */
    private static final float CRACK_BLOCKS = 0.02F / 16;

    /** The first tick on which the egg is down. The rock follows. */
    private static final int DOWN_TICK = 14;

    private static final EntityDimensions STANDING = EntityDimensions.scalable(0.5F, 0.8F);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The egg falls without a stop, rocks a little about its side and never stands up again. */
    @Test
    void theTipGoesFromUprightToLying() {
        assertEquals(0, LyingEgg.tipDegrees(100, 99, 0.5F));
        assertEquals(0, LyingEgg.tipDegrees(100, 100, 0));
        float before = 0;
        for (int tick = 1; tick <= DOWN_TICK; tick++) {
            float now = LyingEgg.tipDegrees(100, 100 + tick, 0);
            assertTrue(now > before, "tick " + tick + ": " + before + ", then " + now);
            before = now;
        }
        for (int tick = DOWN_TICK; tick < LyingEgg.TIP_TICKS; tick++) {
            assertEquals(90, LyingEgg.tipDegrees(100, 100 + tick, 0.5F), 4, "tick " + tick);
        }
        assertEquals(90, LyingEgg.tipDegrees(100, 100 + LyingEgg.TIP_TICKS, 0));
        assertEquals(90, LyingEgg.tipDegrees(100, 5_000_000_000L, 0.5F));
    }

    /** The frame of a tick starts where the tick before it ends. */
    @Test
    void theTipUsesThePartOfTheTick() {
        assertEquals(LyingEgg.tipDegrees(100, 107, 1), LyingEgg.tipDegrees(100, 108, 0));
        // The frame "Tip" of the page lying-egg.
        assertEquals(40.12F, LyingEgg.tipDegrees(100, 108, 0), 0.01F);
    }

    @Test
    void theLyingBoxIsAsWideAsTheShellIsLong() throws IOException {
        // The length and the thickness of each shell, in blocks: model pixels / 16 x the scale.
        Map<String, EntityDimensions> boxes =
                Map.of(
                        "brachiosaurus", EntityDimensions.scalable(0.6F, 0.46875F),
                        "tyrannosaurus_rex", EntityDimensions.scalable(0.7875F, 0.25F),
                        "triceratops", EntityDimensions.scalable(0.61875F, 0.25F),
                        "gallimimus", EntityDimensions.scalable(0.63125F, 0.3125F),
                        "parasaurolophus", EntityDimensions.scalable(0.63125F, 0.3125F),
                        "velociraptor", EntityDimensions.scalable(0.63125F, 0.3125F),
                        "dilophosaurus", EntityDimensions.scalable(0.63125F, 0.3125F));
        for (var expected : boxes.entrySet()) {
            var look = SpeciesDataCodecTest.shipped(expected.getKey()).look();
            Identifier model = look.resolvedEggModel();
            var lying = LyingEgg.box(model, look.eggScale(), true, STANDING);
            assertEquals(expected.getValue().width(), lying.width(), EPSILON, expected.getKey());
            assertEquals(expected.getValue().height(), lying.height(), EPSILON, expected.getKey());
            assertEquals(STANDING, LyingEgg.box(model, look.eggScale(), false, STANDING));
        }
    }

    /** A reload and each client know the same id. A thousand of them fall into two halves. */
    @Test
    void theWayComesFromTheEggsIdAlone() {
        int throughEnd = 0;
        for (int n = 0; n < 1_000; n++) {
            byte[] name = ("egg-" + n).getBytes(StandardCharsets.UTF_8);
            UUID id = UUID.nameUUIDFromBytes(name);
            LyingEgg.Opening way = LyingEgg.opening(id);
            UUID copy = new UUID(id.getMostSignificantBits(), id.getLeastSignificantBits());
            assertEquals(way, LyingEgg.opening(copy), id.toString());
            if (way == LyingEgg.Opening.THROUGH_END) {
                throughEnd++;
            }
        }
        assertTrue(throughEnd > 450 && throughEnd < 550, throughEnd + " of 1,000 through the end");
    }

    @Test
    void eachWayHasItsOwnSyncedId() {
        for (LyingEgg.Opening way : LyingEgg.Opening.values()) {
            assertEquals(way, LyingEgg.Opening.byId(way.id()));
        }
        assertNull(LyingEgg.Opening.byId((byte) 0));
    }

    /** It neither sinks into the grass nor flies, also with a roll and in the middle of a rock. */
    @Test
    void theShellTouchesTheGroundInEachPose() throws IOException {
        for (Identifier model : EggModels.all()) {
            List<Vector3f> shell = EggOpeningTest.corners(EggModels.itemModel(model));
            for (int tick = 0; tick <= LyingEgg.TIP_TICKS; tick++) {
                float tip = LyingEgg.tipDegrees(0, tick, 0);
                for (float roll : List.of(0F, 37F, -90F)) {
                    for (float rock : List.of(0F, 6F)) {
                        Matrix4f pose = LyingEgg.pose(model, 1.5F, tip, roll, rock);
                        float lowest = Float.POSITIVE_INFINITY;
                        for (Vector3f corner : shell) {
                            Vector3f placed = pose.transformPosition(new Vector3f(corner));
                            lowest = Math.min(lowest, placed.y);
                        }
                        assertEquals(0, lowest, EPSILON, model + " at tick " + tick);
                    }
                }
            }
        }
    }

    /**
     * As in the frame "At rest" of the page: the top ahead, the front with the code to the left.
     */
    @Test
    void aLyingShellIsOverItsPlaceWithItsTopAhead() {
        for (Identifier model : EggModels.all()) {
            float length = EggOpening.height(model, 1);
            Matrix4f rest = LyingEgg.pose(model, 1, 90, 0, 0);
            Vector3f middle = rest.transformPosition(new Vector3f(0, length / 2, 0));
            assertEquals(0, middle.x, EPSILON, model.toString());
            assertEquals(EggOpening.width(model, 1) / 2, middle.y, EPSILON, model.toString());
            assertEquals(0, middle.z, CRACK_BLOCKS + EPSILON, model.toString());
            assertDirection(rest, new Vector3f(0, 1, 0), new Vector3f(0, 0, -1));
            assertDirection(rest, new Vector3f(0, 0, -1), new Vector3f(-1, 0, 0));

            // A roll of a quarter turn to the right brings the front up.
            Matrix4f rolled = LyingEgg.pose(model, 1, 90, 90, 0);
            assertDirection(rolled, new Vector3f(0, 1, 0), new Vector3f(0, 0, -1));
            assertDirection(rolled, new Vector3f(0, 0, -1), new Vector3f(0, 1, 0));
        }
    }

    /** The lengths come from the page's own sum over its heel. */
    @Test
    void theShellRollsOverItsHeelToItsPlace() {
        assertEquals(0.4469F, LyingEgg.heelWay(EggModels.VELOCIRAPTOR, 1, 0), 1.0E-3F);
        assertEquals(0.4949F, LyingEgg.heelWay(EggModels.TYRANNOSAURUS, 1, 0), 1.0E-3F);
        assertEquals(1.5F * 0.3388F, LyingEgg.heelWay(EggModels.ROUND, 1.5F, 0), 1.0E-3F);
        for (Identifier model : EggModels.all()) {
            assertEquals(0, LyingEgg.heelWay(model, 1, 90), model.toString());
            float before = LyingEgg.heelWay(model, 1, 0);
            for (int degrees = 1; degrees <= 90; degrees++) {
                float now = LyingEgg.heelWay(model, 1, degrees);
                assertTrue(now < before, model + " at " + degrees + " degrees");
                before = now;
            }
        }
    }

    private static void assertDirection(Matrix4f pose, Vector3f of, Vector3f expected) {
        Vector3f actual = pose.transformDirection(new Vector3f(of));
        assertEquals(0, actual.distance(expected), EPSILON, of + " points to " + actual);
    }
}
