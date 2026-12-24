package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix3d;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * What the game draws of a vehicle in one frame: each pass with its texture, and the corners of its
 * faces from the vehicle's place, with the axes of the world. The vehicle's own renderer draws once
 * more, into this collector, with the camera of the last frame. Filled once by {@link #of}, then
 * only read. Client thread only.
 */
final class DrawnVehicle extends SubmitNodeStorage {
    /** How the text of the render type of an opaque model begins. */
    private static final String SOLID = "RenderType[entity_cutout";

    /** Four marks on the body, above the wheels: the drawn tilt is read from them. */
    private static final double MARKS_FROM_UP = 1.5;

    private final float yaw;
    private final Vec3 at;
    private final List<Pass> passes = new ArrayList<>();
    private int shadowPieces;

    private DrawnVehicle(float yaw, Vec3 at) {
        this.yaw = yaw;
        this.at = at;
    }

    /**
     * Draws a vehicle.
     *
     * @param vehicle a vehicle of the client's level
     * @param partialTick the part of the running tick, 0 to 1
     */
    static DrawnVehicle of(Minecraft client, VehicleEntity vehicle, float partialTick) {
        var dispatcher = client.getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.extractEntity(vehicle, partialTick);
        DrawnVehicle drawn =
                new DrawnVehicle(vehicle.getYRot(partialTick), new Vec3(state.x, state.y, state.z));
        drawn.shadowPieces = state.shadowPieces.size();
        dispatcher.submit(
                state,
                client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState,
                0,
                0,
                0,
                new PoseStack(),
                drawn);
        require(drawn.model().size() > 0, "The renderer draws an empty " + vehicle.kind());
        return drawn;
    }

    /** Returns the pass of the solid model with its own texture. The light can be drawn before. */
    Pass model() {
        for (Pass pass : this.passes) {
            String type = pass.type.toString();
            if (type.startsWith(SOLID)
                    && (type.contains("/vehicle/jeep_") || type.contains("/vehicle/truck_"))
                    && !type.contains("_dye_")
                    && !type.contains("_lamps_")) {
                return pass;
            }
        }
        throw new IllegalStateException("No pass draws the model: " + this.passes);
    }

    /** Returns the place in the world where the game draws the vehicle in this frame. */
    Vec3 at() {
        return this.at;
    }

    /** Returns every pass whose render type names this text, as a part of a texture's path. */
    List<Pass> passes(String text) {
        return this.passes.stream().filter(pass -> pass.type.toString().contains(text)).toList();
    }

    /** Returns the number of corners in the passes whose render type names this text. */
    int corners(String text) {
        return passes(text).stream().mapToInt(Pass::size).sum();
    }

    /** Returns every pass in the order of drawing. */
    List<Pass> passes() {
        return List.copyOf(this.passes);
    }

    /** Returns the number of blocks that the round shadow of the game lies on. */
    int shadowPieces() {
        return this.shadowPieces;
    }

    /**
     * Returns the drawn tilt of the body against a drawing of the same parts on level ground, read
     * from the corners themselves: the springs are in it, the wheels are not.
     */
    Tilt tilt(DrawnVehicle level) {
        Pass mine = model();
        Pass flat = level.model();
        require(mine.size() == flat.size(), mine.size() + " corners, not " + flat.size());
        int noseLeft = flat.farthest(MARKS_FROM_UP, 1, 1);
        int noseRight = flat.farthest(MARKS_FROM_UP, 1, -1);
        int tailLeft = flat.farthest(MARKS_FROM_UP, -1, 1);
        int tailRight = flat.farthest(MARKS_FROM_UP, -1, -1);

        Matrix3d now = mine.axes(noseLeft, noseRight, tailLeft, tailRight);
        Matrix3d before = flat.axes(noseLeft, noseRight, tailLeft, tailRight);
        // The columns of the turn: ahead, left and up of the level body, turned.
        Matrix3d turn = now.mul(before.transpose());
        Vector3d ahead = turn.transform(new Vector3d(1, 0, 0));
        Vector3d left = turn.transform(new Vector3d(0, 1, 0));
        Vector3d mark = turn.transform(flat.mark(noseLeft));
        return new Tilt(
                Math.toDegrees(Math.asin(Math.clamp(ahead.z, -1, 1))),
                -Math.toDegrees(Math.asin(Math.clamp(left.z, -1, 1))),
                mine.mark(noseLeft).z - mark.z);
    }

    /** Returns the longest way of a corner of the model from another drawing of the same parts. */
    double farthestWay(DrawnVehicle other) {
        Pass mine = model();
        Pass others = other.model();
        require(mine.size() == others.size(), mine.size() + " corners, not " + others.size());
        double most = 0;
        for (int corner = 0; corner < mine.size(); corner++) {
            most = Math.max(most, mine.place(corner).distanceTo(others.place(corner)));
        }
        return most;
    }

    @Override
    public SubmitNodeCollection order(int order) {
        return new Recorder(this);
    }

    /**
     * How a body is drawn against level ground.
     *
     * @param pitch degrees; above 0 the nose is up
     * @param roll degrees; above 0 it leans to the left, as {@code VehicleEntity.roll()}
     * @param rise blocks that the point at the vehicle's place, at wheel level, is higher
     */
    record Tilt(double pitch, double roll, double rise) {}

    /** Runs each submitted draw at once and keeps its corners; the game draws nothing of it. */
    private static final class Recorder extends SubmitNodeCollection {
        private final DrawnVehicle drawn;

        Recorder(DrawnVehicle drawn) {
            this.drawn = drawn;
        }

        @Override
        public void submitShadow(
                PoseStack pose, float radius, List<EntityRenderState.ShadowPiece> pieces) {
            // The count comes from the render state.
        }

        @Override
        public void submitCustomGeometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer geometry) {
            Pass pass = new Pass(type, this.drawn.yaw);
            geometry.render(pose.last(), pass);
            this.drawn.passes.add(pass);
        }
    }

    /** The corners of one submitted draw, four for each face. */
    static final class Pass extends VertexReader {
        private static final int OPAQUE = 0xFFFFFFFF;

        private final RenderType type;
        private final float yaw;
        private final FloatArrayList places = new FloatArrayList();
        private final FloatArrayList texture = new FloatArrayList();
        private final IntArrayList colours = new IntArrayList();

        private Pass(RenderType type, float yaw) {
            this.type = type;
            this.yaw = yaw;
        }

        /** Returns the render type, which holds the texture. */
        RenderType type() {
            return this.type;
        }

        @Override
        public String toString() {
            return size() + " corners of " + this.type;
        }

        /** Returns the number of corners. */
        int size() {
            return this.places.size() / 3;
        }

        /** Returns a corner from the vehicle's place, with the axes of the world. */
        Vec3 place(int corner) {
            return new Vec3(
                    this.places.getFloat(3 * corner),
                    this.places.getFloat(3 * corner + 1),
                    this.places.getFloat(3 * corner + 2));
        }

        /** Returns how far ahead of the vehicle's place a corner is. */
        double forward(int corner) {
            Vec3 place = place(corner);
            return VehicleSpec.forwardOf(place.x, place.z, this.yaw);
        }

        /** Returns how far to the left of the vehicle's place a corner is. */
        double left(int corner) {
            Vec3 place = place(corner);
            return VehicleSpec.leftOf(place.x, place.z, this.yaw);
        }

        /** Returns how far above the vehicle's place a corner is. */
        double up(int corner) {
            return this.places.getFloat(3 * corner + 1);
        }

        /** Returns the place of a corner on the texture, across, 0 to 1. */
        float u(int corner) {
            return this.texture.getFloat(2 * corner);
        }

        /** Returns the place of a corner on the texture, down, 0 to 1. */
        float v(int corner) {
            return this.texture.getFloat(2 * corner + 1);
        }

        /** Returns the colour of a corner as ARGB. */
        int colour(int corner) {
            return this.colours.getInt(corner);
        }

        /** Returns the corner that is farthest to a nose or tail end and side, at rest. */
        private int farthest(double fromUp, int ahead, int side) {
            int best = -1;
            double most = Double.NEGATIVE_INFINITY;
            for (int corner = 0; corner < size(); corner++) {
                double way = ahead * forward(corner) + side * left(corner);
                if (up(corner) > fromUp && way > most) {
                    best = corner;
                    most = way;
                }
            }
            require(best >= 0, "The model has no corner above " + fromUp);
            return best;
        }

        /** Returns a corner as ahead, left and up. */
        private Vector3d mark(int corner) {
            return new Vector3d(forward(corner), left(corner), up(corner));
        }

        /** Returns the three axes of the body as columns, from four corners of it. */
        private Matrix3d axes(int noseLeft, int noseRight, int tailLeft, int tailRight) {
            Vector3d along = mark(noseLeft).sub(mark(tailRight));
            Vector3d across = mark(tailLeft).sub(mark(noseRight));
            Vector3d first = along.normalize();
            Vector3d third = new Vector3d(first).cross(across).normalize();
            return new Matrix3d(first, new Vector3d(third).cross(first), third);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.places.add(x);
            this.places.add(y);
            this.places.add(z);
            this.texture.add(0);
            this.texture.add(0);
            this.colours.add(OPAQUE);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return setColor(alpha << 24 | red << 16 | green << 8 | blue);
        }

        @Override
        public VertexConsumer setColor(int colour) {
            this.colours.set(this.colours.size() - 1, colour);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.texture.set(this.texture.size() - 2, u);
            this.texture.set(this.texture.size() - 1, v);
            return this;
        }
    }
}
