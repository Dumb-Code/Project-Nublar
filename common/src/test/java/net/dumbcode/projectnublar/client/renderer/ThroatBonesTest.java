package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.client.model.GlowRig;
import org.junit.jupiter.api.Test;

/** Which throat bones turn with a neck bone that code turns. */
class ThroatBonesTest {
    private static final float DELTA = 1.0E-6F;

    private final GlowRig rig = new GlowRig();

    /**
     * The second throat bone of the Tyrannosaurus hangs on the first, beside the second neck bone.
     */
    @Test
    void aThroatBoneOutsideItsNeckTakesTheCodeTurn() throws IOException {
        Pose pose = new Pose(this.rig.shippedModel("tyrannosaurus_rex"));

        pose.turn("neck2", 0.1F, -0.2F);
        pose.assertTurn("neck2", 0.1F, -0.2F);
        pose.assertTurn("throat2", 0.1F, -0.2F);
        assertEquals(Set.of("neck2", "throat2"), pose.moved());

        // Two turns of one frame, as by the sway and by a look, add up.
        pose.turn("neck2", 0.3F, 0);
        pose.assertTurn("throat2", 0.4F, -0.2F);

        pose.turn("neck4", 0.5F, 0);
        pose.assertTurn("throat4", 0.5F, 0);
        assertEquals(Set.of("neck2", "throat2", "neck4", "throat4"), pose.moved());
    }

    /** The first throat bone of a Triceratops hangs on its jaw, far below its first neck bone. */
    @Test
    void aThroatBoneUnderItsNeckIsNotTurnedTwice() throws IOException {
        Pose triceratops = new Pose(this.rig.shippedModel("triceratops"));
        assertTrue(triceratops.isBelow("throat1", "jawLowerUnder2"));
        assertTrue(triceratops.isBelow("throat1", "neck1"));
        assertTrue(triceratops.isBelow("throat2", "neck2"));

        triceratops.turn("neck1", 0.1F, 0.2F);
        triceratops.turn("neck2", 0.1F, 0.2F);
        assertEquals(Set.of("neck1", "neck2"), triceratops.moved());

        // The same number is not enough: the first throat bone here is a child of the first neck.
        Pose tyrannosaurus = new Pose(this.rig.shippedModel("tyrannosaurus_rex"));
        tyrannosaurus.turn("neck1", 0.1F, 0.2F);
        assertEquals(Set.of("neck1"), tyrannosaurus.moved());
    }

    @Test
    void aClipKeyOnTheThroatStaysAsTheArtistMadeIt() {
        Pose pose =
                new Pose(
                        this.rig.model(
                                "beside", "body - 0 0", "neck1 body 4 0", "throat1 body 8 0"));
        pose.of("neck1").setRotation(0.5F, 0.6F, 0.7F);
        pose.of("throat1").setRotation(0.3F, 0, -0.1F).setTranslateY(2);

        pose.turn("neck1", 0.1F, 0.2F);

        pose.assertTurn("neck1", 0.6F, 0.8F);
        pose.assertTurn("throat1", 0.4F, 0.2F);
        assertEquals(-0.1F, pose.of("throat1").getRotZ(), DELTA);
        assertEquals(2, pose.of("throat1").getTranslateY(), DELTA);
    }

    /**
     * The breathing sway after 0.9 seconds, a quarter of a cycle of the pitch: the neck is 1 degree
     * down, and the throat bone beside it with it.
     */
    @Test
    void theBonesOfTheModelSwayAndTheThroatFollows() {
        Pose pose =
                new Pose(
                        this.rig.model(
                                "sway",
                                "hips - 0 0",
                                "neck1 hips 4 0",
                                "throat1 hips 8 0",
                                "head neck1 12 0",
                                "tail1 hips 0 2",
                                "arm hips 4 2"));
        pose.of("tail1").setRotX(1);

        pose.throats.sway(pose.snapshots, 0.9, 1);

        pose.assertTurn("neck1", radians(1), 0);
        pose.assertTurn("throat1", radians(1), 0);
        pose.assertTurn("head", radians(-2.954423), 0);
        pose.assertTurn("tail1", 1 + radians(-1.732051), radians(1.931852));
        pose.assertTurn("arm", 0, 0);
    }

    /** The sway fades while an animal walks out of its range. */
    @Test
    void halfASwayTurnsEachBoneHalfAsFar() {
        Pose pose = new Pose(this.rig.model("half", "tail1 - 0 0", "neck1 tail1 4 0"));

        pose.throats.sway(pose.snapshots, 0.9, 0.5F);

        pose.assertTurn("neck1", radians(0.5), 0);
        pose.assertTurn("tail1", radians(-0.866025), radians(0.965926));
    }

    private static float radians(double degrees) {
        return (float) Math.toRadians(degrees);
    }

    /** Only the names {@code neck} and {@code throat} with one number make a pair. */
    @Test
    void anotherBoneOfTheNeckTurnsNoThroat() {
        Pose pose =
                new Pose(
                        this.rig.model(
                                "names",
                                "body - 0 0",
                                "neck body 4 0",
                                "neckFlap1 body 4 0",
                                "neck3_cube body 4 0",
                                "neck12 body 4 0",
                                "throat body 8 0",
                                "throatFlap1 body 8 0",
                                "throat3 body 8 0",
                                "throat1 body 8 0",
                                "throat12 body 8 0"));

        for (String bone : new String[] {"body", "neck", "neckFlap1", "neck3_cube", "throat3"}) {
            pose.turn(bone, 0.1F, 0);
        }
        assertEquals(Set.of("body", "neck", "neckFlap1", "neck3_cube", "throat3"), pose.moved());

        pose.turn("neck12", 0.1F, 0);
        assertTrue(pose.moved().contains("throat12"));
        assertFalse(pose.moved().contains("throat1"));
    }

    /** The pose of one animal in one frame. */
    private static final class Pose {
        private final BakedGeoModel model;
        private final ThroatBones throats;
        private final Map<String, BoneSnapshot> bones = new HashMap<>();
        private final BoneSnapshots snapshots;

        private Pose(BakedGeoModel model) {
            this.model = model;
            this.throats = ThroatBones.of(model);
            this.snapshots =
                    name ->
                            model.getBone(name)
                                    .map(bone ->
                                            this.bones.computeIfAbsent(
                                                    name, _ -> BoneSnapshot.create(bone)));
        }

        private GeoBone bone(String name) {
            return this.model.getBone(name).orElseThrow();
        }

        private BoneSnapshot of(String name) {
            return this.snapshots.get(bone(name));
        }

        private void turn(String name, float pitch, float yaw) {
            this.throats.turn(this.snapshots, bone(name), pitch, yaw);
        }

        private void assertTurn(String name, float pitch, float yaw) {
            assertEquals(pitch, of(name).getRotX(), DELTA, name);
            assertEquals(yaw, of(name).getRotY(), DELTA, name);
        }

        /** The bones that have another pose than at rest. */
        private Set<String> moved() {
            Set<String> moved = new TreeSet<>();
            this.bones.forEach((name, pose) -> {
                if (pose.hasRotation()) {
                    moved.add(name);
                }
            });
            return moved;
        }

        private boolean isBelow(String name, String ancestor) {
            GeoBone next = bone(name).parent();
            while (next != null && !next.name().equals(ancestor)) {
                next = next.parent();
            }
            return next != null;
        }
    }
}
