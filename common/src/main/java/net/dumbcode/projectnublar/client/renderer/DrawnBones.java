package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.client.renderer.bake.SkinHoles;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import org.jetbrains.annotations.Nullable;

/**
 * The bones of one model as a list, in the order in which they draw: each bone comes after its
 * parent. With it a {@link PosedBody} needs no walk through the tree, and nothing that all animals
 * of the model share.
 *
 * <p>Its lists never change, so any thread reads them. Only the render thread takes and gives back
 * bodies.
 */
final class DrawnBones implements SkinHoles.Model {
    /** The place of a bone that the model does not have, and of the parent of a top bone. */
    static final int NONE = -1;

    private final List<GeoBone> bones;
    private final int[] parents;
    private final CubeMesh[] meshes;

    /** For each bone the number of its first face, over all bones. */
    private final int[] firstFaces;

    private final Object2IntMap<String> places = new Object2IntOpenHashMap<>();
    private final int vertices;

    /** The cheek skins, which code draws in place of the boxes of the cheek bones. */
    private final List<CheekSkin> cheeks;

    /** The bodies of the frames before. They hold no animal. */
    private final Deque<PosedBody> free = new ArrayDeque<>();

    private DrawnBones(
            BakedGeoModel model, List<GeoBone> bones, CubeMeshes cubes, boolean hasCheekSkins) {
        this.bones = Collections.unmodifiableList(bones);
        this.parents = new int[bones.size()];
        this.meshes = new CubeMesh[bones.size()];
        // By reference: the hash code of a bone runs without end.
        Map<GeoBone, Integer> known = new IdentityHashMap<>();
        this.firstFaces = new int[bones.size()];
        for (int i = 0; i < bones.size(); i++) {
            known.put(bones.get(i), i);
        }
        this.cheeks = hasCheekSkins ? CheekSkin.of(model, known) : List.of();
        int all = 0;
        int faces = 0;
        for (CheekSkin cheek : this.cheeks) {
            for (int bone : cheek.cheeks()) {
                this.meshes[bone] = CubeMesh.EMPTY;
            }
            all += CheekPose.mostVertices(cheek);
        }
        for (int i = 0; i < bones.size(); i++) {
            GeoBone bone = bones.get(i);
            this.parents[i] = bone.parent() == null ? NONE : known.get(bone.parent());
            if (this.meshes[i] == null) {
                this.meshes[i] = cubes.of((CuboidGeoBone) bone);
            }
            this.firstFaces[i] = faces;
            all += this.meshes[i].vertices();
            faces += this.meshes[i].faces();
        }
        this.vertices = all;
        this.places.defaultReturnValue(NONE);
        model.boneLookup().get().forEach((name, bone) -> this.places.put(name, known.get(bone)));
    }

    /**
     * Lists the bones of a model that draws only its boxes. Render thread only.
     *
     * @param model the model
     * @param cubes gives the cubes of each bone
     * @return the list, or null when a bone does not hold plain cubes
     */
    static @Nullable DrawnBones of(BakedGeoModel model, CubeMeshes cubes) {
        return of(model, cubes, false);
    }

    /**
     * Lists the bones of an animal, whose cheeks are skins ({@link CheekSkin}) and not the boxes of
     * the cheek bones. Render thread only.
     *
     * @param model the model
     * @param cubes gives the cubes of each bone
     * @return the list, or null when a bone does not hold plain cubes
     */
    static @Nullable DrawnBones ofAnimal(BakedGeoModel model, CubeMeshes cubes) {
        return of(model, cubes, true);
    }

    private static @Nullable DrawnBones of(
            BakedGeoModel model, CubeMeshes cubes, boolean hasCheekSkins) {
        List<GeoBone> bones = new ArrayList<>();
        for (GeoBone top : model.topLevelBones()) {
            addTree(top, bones);
        }
        return bones.stream().allMatch(CuboidGeoBone.class::isInstance)
                ? new DrawnBones(model, bones, cubes, hasCheekSkins)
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

    /** Returns the cheek skins; unmodifiable. */
    List<CheekSkin> cheeks() {
        return this.cheeks;
    }

    /** Returns the number of the first face of a bone in {@link #solidSides}. */
    int firstFaceOf(int bone) {
        return this.firstFaces[bone];
    }

    /**
     * {@inheritDoc}
     *
     * <p>A side is a face of a cube, numbered over all bones ({@link CubeMesh#addSolid}).
     */
    @Override
    public BitSet solidSides(Occupancy clear) {
        BitSet solid = new BitSet();
        for (int i = 0; i < this.meshes.length; i++) {
            this.meshes[i].addSolid(clear, solid, this.firstFaces[i]);
        }
        return solid;
    }

    /** Returns how many vertices the whole model has, with its mouth open. */
    int vertices() {
        return this.vertices;
    }
}
