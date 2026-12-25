package net.dumbcode.projectnublar.client.renderer.detail;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.junit.jupiter.api.Test;

/** The pose that a far animal holds between two new ones. */
class PoseStoreTest {
    private static final float[] FIRST = {1.1F, 1.2F, 1.3F, 2.1F, 2.2F, 2.3F, 3.1F, 3.2F, 3.3F};
    private static final float[] SECOND = {4.1F, 4.2F, 4.3F, 5.1F, 5.2F, 5.3F, 6.1F, 6.2F, 6.3F};

    /** A bone with no pose: full size, not moved, not turned. */
    private static final float[] REST = {1, 1, 1, 0, 0, 0, 0, 0, 0};

    private final Object model = new Object();
    private final PoseStore store = new PoseStore();

    @Test
    void aStoredPoseLoadsWithTheSameNineValuesPerBone() {
        BoneSnapshot shared = snapshot(FIRST);
        store.begin(model, 3);
        assertTrue(store.isEmpty());
        store.store(0, shared);
        store.store(2, snapshot(SECOND));
        assertFalse(store.isEmpty());

        // Another animal poses the same bone: the store has copied the values.
        set(shared, SECOND);
        // The next frame of the same model keeps the pose.
        store.begin(model, 3);
        assertFalse(store.isEmpty());

        BoneSnapshot loaded = snapshot(REST);
        assertTrue(store.load(0, loaded));
        assertArrayEquals(FIRST, valuesOf(loaded));
        assertTrue(store.load(2, loaded));
        assertArrayEquals(SECOND, valuesOf(loaded));

        BoneSnapshot untouched = snapshot(REST);
        assertFalse(store.load(1, untouched));
        assertArrayEquals(REST, valuesOf(untouched));
    }

    @Test
    void anotherModelClearsTheStore() {
        store.begin(model, 2);
        store.store(1, snapshot(FIRST));

        store.begin(new Object(), 2);
        assertNothingStored();

        store.store(1, snapshot(FIRST));
        store.begin(model, 3);
        assertNothingStored();

        // The same model with another bone count is another model too.
        store.store(1, snapshot(FIRST));
        store.begin(model, 2);
        assertNothingStored();
    }

    private void assertNothingStored() {
        BoneSnapshot untouched = snapshot(REST);
        assertTrue(store.isEmpty());
        assertFalse(store.load(1, untouched));
        assertArrayEquals(REST, valuesOf(untouched));
    }

    private static BoneSnapshot snapshot(float[] values) {
        BoneSnapshot snapshot = BoneSnapshot.create(new TestBone());
        set(snapshot, values);
        return snapshot;
    }

    private static void set(BoneSnapshot snapshot, float[] values) {
        snapshot.setScaleX(values[0]).setScaleY(values[1]).setScaleZ(values[2]);
        snapshot.setTranslateX(values[3]).setTranslateY(values[4]).setTranslateZ(values[5]);
        snapshot.setRotX(values[6]).setRotY(values[7]).setRotZ(values[8]);
    }

    private static float[] valuesOf(BoneSnapshot snapshot) {
        return new float[] {
            snapshot.getScaleX(),
            snapshot.getScaleY(),
            snapshot.getScaleZ(),
            snapshot.getTranslateX(),
            snapshot.getTranslateY(),
            snapshot.getTranslateZ(),
            snapshot.getRotX(),
            snapshot.getRotY(),
            snapshot.getRotZ()
        };
    }

    /** A bone with no cubes, no parent and no children. */
    private static final class TestBone extends GeoBone {
        private TestBone() {
            super(null, "bone", new GeoBone[0], new GeoLocator[0], 0, 0, 0, 0, 0, 0);
        }

        @Override
        public <R extends GeoRenderState> void render(
                RenderPassInfo<R> renderPassInfo,
                PoseStack poseStack,
                VertexConsumer buffer,
                int packedLight,
                int packedOverlay,
                int renderColor) {
            // Nothing to draw.
        }
    }
}
