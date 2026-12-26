package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * The bones of one model as a list, in the order in which they draw: each bone comes after its
 * parent. With it a {@link PosedBody} needs no walk through the tree, and nothing that all animals
 * of the model share.
 *
 * <p>Its lists never change, so any thread reads them. Only the render thread takes and gives back
 * bodies.
 */
final class DrawnBones {
    /** The place of a bone that the model does not have, and of the parent of a top bone. */
    static final int NONE = -1;

    private final List<GeoBone> bones;
    private final int[] parents;
    private final CubeMesh[] meshes;
    private final Object2IntMap<String> places = new Object2IntOpenHashMap<>();
    private final int vertices;

    /** The bodies of the frames before. They hold no animal. */
    private final Deque<PosedBody> free = new ArrayDeque<>();

    private DrawnBones(BakedGeoModel model, List<GeoBone> bones, CubeMeshes cubes) {
        this.bones = Collections.unmodifiableList(bones);
        this.parents = new int[bones.size()];
        this.meshes = new CubeMesh[bones.size()];
        // By reference: the hash code of a bone runs without end.
        Map<GeoBone, Integer> known = new IdentityHashMap<>();
        int all = 0;
        for (int i = 0; i < bones.size(); i++) {
            GeoBone bone = bones.get(i);
            known.put(bone, i);
            this.parents[i] = bone.parent() == null ? NONE : known.get(bone.parent());
            this.meshes[i] = cubes.of((CuboidGeoBone) bone);
            all += this.meshes[i].vertices();
        }
        this.vertices = all;
        this.places.defaultReturnValue(NONE);
        model.boneLookup().get().forEach((name, bone) -> this.places.put(name, known.get(bone)));
    }

    /**
     * Lists the bones of a model. Render thread only.
     *
     * @param model the model
     * @param cubes gives the cubes of each bone
     * @return the list, or null when a bone does not hold plain cubes
     */
    static @Nullable DrawnBones of(BakedGeoModel model, CubeMeshes cubes) {
        List<GeoBone> bones = new ArrayList<>();
        for (GeoBone top : model.topLevelBones()) {
            addTree(top, bones);
        }
        return bones.stream().allMatch(CuboidGeoBone.class::isInstance)
                ? new DrawnBones(model, bones, cubes)
                : null;
    }

    private static void addTree(GeoBone bone, List<GeoBone> bones) {
        bones.add(bone);
        for (GeoBone child : bone.children()) {
            addTree(child, bones);
        }
    }

    /** Returns a body with no animal. The caller gives it back after the frame. */
    PosedBody take() {
        PosedBody body = this.free.poll();
        return body == null ? new PosedBody(this) : body;
    }

    /** Takes a body back that holds no animal any more. */
    void giveBack(PosedBody body) {
        this.free.push(body);
    }

    /** Returns every bone of the model, always in this order; unmodifiable. */
    List<GeoBone> all() {
        return this.bones;
    }

    /** Returns the place of a bone in the list, or {@link #NONE}. */
    int placeOf(String bone) {
        return this.places.getInt(bone);
    }

    /** Returns the place of the parent, or {@link #NONE}. */
    int parentOf(int bone) {
        return this.parents[bone];
    }

    CubeMesh meshOf(int bone) {
        return this.meshes[bone];
    }

    /** Returns how many vertices the whole model has. */
    int vertices() {
        return this.vertices;
    }
}
