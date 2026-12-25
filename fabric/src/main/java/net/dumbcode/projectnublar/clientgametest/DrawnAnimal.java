package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the renderer of a dinosaur or of a carcass draws in one frame: the model with its texture
 * (the base pass) and each colour layer, as vertices relative to the entity's place. The renderer
 * draws once more, into this collector. Filled once by {@link #of}, then only read.
 */
final class DrawnAnimal extends SubmitNodeStorage {
    private static final int CORNERS = 4;
    private static final int AXES = 3;

    /** The sky light is this many bits above the block light in a packed light. */
    private static final int LIGHT_BITS = 16;

    private final List<Pass> passes = new ArrayList<>();
    private final List<Float> shadowRadii = new ArrayList<>();

    private DrawnAnimal() {}

    /** Draws the entity as the world renderer does in this frame. Client thread only. */
    static DrawnAnimal of(Minecraft client, Entity entity) {
        return of(client, entity, client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    /** Draws the entity at a part of a tick, 0 to 1. Client thread only. */
    static DrawnAnimal of(Minecraft client, Entity entity, float partialTick) {
        return of(client, client.getEntityRenderDispatcher().extractEntity(entity, partialTick));
    }

    /** Draws what the game drew from this render state. Client thread only. */
    static DrawnAnimal of(Minecraft client, EntityRenderState state) {
        DrawnAnimal drawn = new DrawnAnimal();
        var dispatcher = client.getEntityRenderDispatcher();
        dispatcher.submit(
                state,
                client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState,
                0,
                0,
                0,
                new PoseStack(),
                drawn);
        require(
                !drawn.passes.isEmpty() && !drawn.basePass().places.isEmpty(),
                "The renderer draws nothing for a " + state.entityType);
        return drawn;
    }

    /** Returns the height of the highest corner of the model above the entity's place. */
    double top() {
        FloatArrayList places = basePass().places;
        double top = Double.NEGATIVE_INFINITY;
        for (int i = 1; i < places.size(); i += AXES) {
            top = Math.max(top, places.getFloat(i));
        }
        return top;
    }

    /** Returns the box round the model of an animal that stands at a place. */
    AABB box(Vec3 feet) {
        FloatArrayList places = basePass().places;
        AABB box = null;
        for (int i = 0; i < places.size(); i += AXES) {
            Vec3 corner =
                    feet.add(places.getFloat(i), places.getFloat(i + 1), places.getFloat(i + 2));
            AABB point = new AABB(corner, corner);
            box = box == null ? point : box.minmax(point);
        }
        return Objects.requireNonNull(box, "box");
    }

    /**
     * Returns the box round that end of the model that points to lower x: the head of an animal
     * that looks west.
     *
     * @param blocks how far the box goes back from the first corner
     */
    AABB westEnd(Vec3 feet, double blocks) {
        FloatArrayList places = basePass().places;
        double end = box(Vec3.ZERO).minX + blocks;
        AABB box = null;
        for (int i = 0; i < places.size(); i += AXES) {
            Vec3 corner =
                    new Vec3(places.getFloat(i), places.getFloat(i + 1), places.getFloat(i + 2));
            if (corner.x <= end) {
                AABB point = new AABB(corner, corner);
                box = box == null ? point : box.minmax(point);
            }
        }
        return Objects.requireNonNull(box, "box").move(feet);
    }

    /** Returns the vertex colours of the passes whose texture has this text in its name. */
    Set<Integer> coloursOf(String texture) {
        Set<Integer> found = new TreeSet<>();
        for (Pass pass : this.passes) {
            if (pass.type().toString().contains(texture)) {
                found.addAll(pass.colours);
            }
        }
        return found;
    }

    /**
     * Returns how many times as large as another drawing of the same model this one is, in any
     * pose: the middle one of the ratios of all edges. A clip turns the parts of a model, and
     * stretches only a few of them.
     */
    double sizeAgainst(DrawnAnimal other) {
        double[] mine = edges();
        double[] others = other.edges();
        require(mine.length == others.length, mine.length + " edges and " + others.length);
        double[] ratios = new double[mine.length];
        int count = 0;
        for (int i = 0; i < mine.length; i++) {
            if (others[i] > 0) {
                ratios[count++] = mine[i] / others[i];
            }
        }
        require(count > 0, "The other drawing has no edge");
        Arrays.sort(ratios, 0, count);
        return ratios[count / 2];
    }

    private double[] edges() {
        FloatArrayList places = basePass().places;
        int corners = places.size() / AXES;
        double[] lengths = new double[corners];
        for (int corner = 0; corner < corners; corner++) {
            int next = corner - corner % CORNERS + (corner + 1) % CORNERS;
            lengths[corner] = distance(places, corner, places, next);
        }
        return lengths;
    }

    /** Returns the longest way of a corner of the model from this drawing to the other. */
    double farthest(DrawnAnimal other) {
        double farthest = 0;
        for (double way : ways(other)) {
            farthest = Math.max(farthest, way);
        }
        return farthest;
    }

    /** Returns the mean way of the corners of the model from this drawing to the other. */
    double mean(DrawnAnimal other) {
        return Arrays.stream(ways(other)).average().orElseThrow();
    }

    private double[] ways(DrawnAnimal other) {
        FloatArrayList mine = basePass().places;
        FloatArrayList others = other.basePass().places;
        require(mine.size() == others.size(), mine.size() + " and " + others.size() + " numbers");
        double[] ways = new double[mine.size() / AXES];
        for (int corner = 0; corner < ways.length; corner++) {
            ways[corner] = distance(mine, corner, others, corner);
        }
        return ways;
    }

    private static double distance(FloatArrayList a, int cornerA, FloatArrayList b, int cornerB) {
        double sum = 0;
        for (int axis = 0; axis < AXES; axis++) {
            double way = a.getFloat(cornerA * AXES + axis) - b.getFloat(cornerB * AXES + axis);
            sum += way * way;
        }
        return Math.sqrt(sum);
    }

    /** Returns the render type of each pass, which holds its texture, in the order of drawing. */
    List<RenderType> types() {
        return this.passes.stream().map(Pass::type).toList();
    }

    /** Returns the number of vertices of all passes. */
    int vertices() {
        int numbers = 0;
        for (Pass pass : this.passes) {
            numbers += pass.places.size();
        }
        return numbers / AXES;
    }

    /** Returns the number of vertices of one pass, counted from 0 in the order of drawing. */
    int vertices(int pass) {
        return this.passes.get(pass).places.size() / AXES;
    }

    /**
     * Returns the corners of one pass in the order of drawing, relative to the entity's place.
     *
     * @param pass the pass, counted from 0 in the order of drawing
     */
    List<Vec3> corners(int pass) {
        FloatArrayList places = this.passes.get(pass).places;
        List<Vec3> corners = new ArrayList<>(places.size() / AXES);
        for (int i = 0; i < places.size(); i += AXES) {
            corners.add(
                    new Vec3(places.getFloat(i), places.getFloat(i + 1), places.getFloat(i + 2)));
        }
        return corners;
    }

    /** Returns the packed light of the vertices of one pass, counted from 0. */
    Set<Integer> lights(int pass) {
        return Collections.unmodifiableSet(this.passes.get(pass).lights);
    }

    /** Returns the vertex colours of each pass, as ARGB, in the order of drawing. */
    List<Set<Integer>> colours() {
        return this.passes.stream().map(pass -> Collections.unmodifiableSet(pass.colours)).toList();
    }

    /** Returns the rows of the overlay texture that the passes use: 3 is the red of a hurt body. */
    Set<Integer> overlayRows() {
        Set<Integer> rows = new TreeSet<>();
        this.passes.forEach(pass -> rows.addAll(pass.overlayRows));
        return rows;
    }

    /** Returns the radius of each shadow on the ground. The game draws none 16 blocks away. */
    List<Float> shadowRadii() {
        return Collections.unmodifiableList(this.shadowRadii);
    }

    private Pass basePass() {
        return this.passes.getFirst();
    }

    @Override
    public SubmitNodeCollection order(int order) {
        return new Recorder(this.passes, this.shadowRadii);
    }

    /** Runs each submitted draw at once and keeps its vertices; the game draws nothing of it. */
    private static final class Recorder extends SubmitNodeCollection {
        private final List<Pass> passes;
        private final List<Float> shadowRadii;

        Recorder(List<Pass> passes, List<Float> shadowRadii) {
            this.passes = passes;
            this.shadowRadii = shadowRadii;
        }

        @Override
        public void submitShadow(
                PoseStack pose, float radius, List<EntityRenderState.ShadowPiece> pieces) {
            this.shadowRadii.add(radius);
        }

        @Override
        public void submitCustomGeometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer geometry) {
            Pass pass = new Pass(type);
            geometry.render(pose.last(), pass);
            this.passes.add(pass);
        }
    }

    /** The vertices of one submitted draw. */
    private static final class Pass extends VertexReader {
        private final RenderType type;
        private final FloatArrayList places = new FloatArrayList();
        private final Set<Integer> colours = new TreeSet<>();
        private final Set<Integer> overlayRows = new TreeSet<>();
        private final Set<Integer> lights = new TreeSet<>();

        Pass(RenderType type) {
            this.type = type;
        }

        RenderType type() {
            return this.type;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.places.add(x);
            this.places.add(y);
            this.places.add(z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return setColor(alpha << 24 | red << 16 | green << 8 | blue);
        }

        @Override
        public VertexConsumer setColor(int colour) {
            this.colours.add(colour);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.overlayRows.add(v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.lights.add(v << LIGHT_BITS | u);
            return this;
        }
    }
}
