package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Which corners of a drawn body belong to which bone, and which texels of the skin each bone shows.
 * It reads the model that GeckoLib loaded, in the order in which GeckoLib draws it, and none of the
 * mod's own masks. Client thread only; a resource reload makes other models.
 */
final class ModelBones {
    private static final int SKIN_SIZE = 1024;
    private static final int CORNERS = 4;

    /** The model of the Brachiosaurus has both crests. An animal draws only the one of its sex. */
    private static final String MALE_CREST = "crestMale1";

    private static final String FEMALE_CREST = "crestFemale1";

    /** The texture rectangles of the faces of each bone, in the order of drawing. */
    private final Map<String, List<Rectangle>> faces = new LinkedHashMap<>();

    private ModelBones(BakedGeoModel model, Set<String> hidden) {
        for (GeoBone bone : model.topLevelBones()) {
            add(bone, hidden);
        }
    }

    /** Returns the bones that an animal draws: those of its model without the other sex's crest. */
    static ModelBones of(Dinosaur animal) {
        String hidden = animal.isMale() ? FEMALE_CREST : MALE_CREST;
        return new ModelBones(baked(SkinLooks.modelOf(animal)), Set.of(hidden));
    }

    /**
     * Returns all bones of a model.
     *
     * @param model its name, such as {@code projectnublar:velociraptor}
     */
    static ModelBones of(Identifier model) {
        return new ModelBones(baked(model), Set.of());
    }

    private static BakedGeoModel baked(Identifier model) {
        BakedGeoModel baked =
                GeckoLibResources.getBakedModels().getModel(model.withPrefix("entity/"));
        require(baked != null && !baked.isMissingno(), "GeckoLib has no model " + model);
        return baked;
    }

    /** Adds a bone and those below it, but for a hidden one and those below that. */
    private void add(GeoBone bone, Set<String> hidden) {
        if (hidden.contains(bone.name())) {
            return;
        }
        List<Rectangle> rectangles = new ArrayList<>();
        if (bone instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                for (GeoQuad quad : cube.quads()) {
                    if (quad != null) {
                        rectangles.add(rectangle(quad));
                    }
                }
            }
        }
        require(this.faces.put(bone.name(), rectangles) == null, "Two bones " + bone.name());
        for (GeoBone child : bone.children()) {
            add(child, hidden);
        }
    }

    private static Rectangle rectangle(GeoQuad quad) {
        Rectangle rectangle = null;
        for (GeoVertex vertex : quad.vertices()) {
            Rectangle corner =
                    new Rectangle(
                            Math.round(vertex.texU() * SKIN_SIZE),
                            Math.round(vertex.texV() * SKIN_SIZE),
                            0,
                            0);
            if (rectangle == null) {
                rectangle = corner;
            } else {
                rectangle.add(corner.getLocation());
            }
        }
        return rectangle;
    }

    /** Returns the number of vertices of the whole model. */
    int vertices() {
        return this.faces.values().stream().mapToInt(List::size).sum() * CORNERS;
    }

    /** Returns the names of the bones, in the order of drawing. */
    Set<String> names() {
        return this.faces.keySet();
    }

    /**
     * Returns the corners of some bones in a drawing of the whole model.
     *
     * @param body the corners of the whole model, in the order of drawing
     * @param bones the names of the bones; each must have a cube
     */
    List<Vec3> cornersOf(List<Vec3> body, Set<String> bones) {
        require(
                body.size() == vertices(),
                "The body has " + body.size() + " vertices, and its model " + vertices());
        List<Vec3> found = new ArrayList<>();
        int next = 0;
        int named = 0;
        for (Map.Entry<String, List<Rectangle>> bone : this.faces.entrySet()) {
            int end = next + bone.getValue().size() * CORNERS;
            if (bones.contains(bone.getKey())) {
                require(end > next, "The bone " + bone.getKey() + " has no cube");
                found.addAll(body.subList(next, end));
                named++;
            }
            next = end;
        }
        require(named == bones.size(), "The model lacks one of the bones " + bones);
        return found;
    }

    /**
     * Returns how much a bone turns against another one in some drawings, in blocks: the largest
     * change of the distance between a corner of the one and a corner of the other. Two bones that
     * only move together give 0, wherever the animal stands and turns.
     *
     * @param drawings drawings of one animal
     * @param moving a bone with a cube
     * @param fixed another bone with a cube
     */
    double bend(List<DrawnAnimal> drawings, String moving, String fixed) {
        double[] least = null;
        double[] most = null;
        for (DrawnAnimal drawing : drawings) {
            List<Vec3> body = drawing.corners(0);
            List<Vec3> ends = cornersOf(body, Set.of(moving));
            List<Vec3> starts = cornersOf(body, Set.of(fixed));
            double[] ways = new double[ends.size() * starts.size()];
            for (int i = 0; i < ways.length; i++) {
                Vec3 end = ends.get(i / starts.size());
                ways[i] = end.distanceTo(starts.get(i % starts.size()));
            }
            if (least == null) {
                least = ways.clone();
                most = ways.clone();
            }
            for (int i = 0; i < ways.length; i++) {
                least[i] = Math.min(least[i], ways[i]);
                most[i] = Math.max(most[i], ways[i]);
            }
        }
        require(least != null, "There is no drawing");
        double bend = 0;
        for (int i = 0; i < least.length; i++) {
            bend = Math.max(bend, most[i] - least[i]);
        }
        return bend;
    }

    /** Returns the texture rectangles of the faces of a bone, in texels. */
    List<Rectangle> facesOf(String bone) {
        require(this.faces.containsKey(bone), "The model has no bone " + bone);
        return this.faces.get(bone);
    }

    /**
     * Returns the faces of a bone that show texels of the skin.
     *
     * @throws IllegalStateException if a face of another bone shows some of the same texels
     */
    List<Rectangle> ownFacesOf(String bone) {
        List<Rectangle> own = facesOf(bone).stream().filter(face -> !face.isEmpty()).toList();
        require(!own.isEmpty(), "The bone " + bone + " shows no texel");
        for (Map.Entry<String, List<Rectangle>> other : this.faces.entrySet()) {
            boolean isShared =
                    other.getValue().stream()
                            .anyMatch(face -> own.stream().anyMatch(face::intersects));
            require(
                    other.getKey().equals(bone) || !isShared,
                    bone + " and " + other.getKey() + " show the same texels");
        }
        return own;
    }
}
