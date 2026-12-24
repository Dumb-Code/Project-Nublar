package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.GeoEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * The faces of the base pass that the renderer of a fence post or of a dinosaur submits in this
 * frame, at their places in the world, with the texture of that pass. {@link #measure} tells how
 * bright each face is in a picture of the same frame. Filled once, then only read.
 */
final class DrawnFaces {
    /** The game does not draw a texel that is nearly clear. */
    private static final int LEAST_ALPHA = 26;

    /** Two faces nearer than this to each other are one: the two sides of a flat cube. */
    private static final double SAME_DEPTH = 1.0e-4;

    /** What the rounding of three channels adds to a dark pixel at the most. */
    private static final int ROUNDING = 12;

    private final List<Face> faces;
    private final BufferedImage texture;

    private DrawnFaces(List<Face> faces, BufferedImage texture) {
        require(!faces.isEmpty(), "The renderer draws no face");
        this.faces = faces;
        this.texture = texture;
    }

    /** Draws a fence post by its lowest block. Client thread only. */
    static DrawnFaces ofPost(Minecraft client, BlockPos base) {
        if (!(client.level.getBlockEntity(base) instanceof BlockEntityElectricFencePole post)) {
            throw new IllegalStateException("No fence post at " + base);
        }
        var dispatcher = client.getBlockEntityRenderDispatcher();
        BlockEntityRenderState state =
                dispatcher.tryExtractRenderState(
                        post,
                        client.getDeltaTracker().getGameTimeDeltaPartialTick(false),
                        null,
                        true);
        require(state != null, "The renderer does not draw the post at " + base);
        Passes passes = new Passes(Vec3.atLowerCornerOf(base));
        var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        dispatcher.submit(state, new PoseStack(), passes, camera);
        @SuppressWarnings("unchecked") // The posts have one renderer, with these two types.
        var renderer =
                (GeoBlockRenderer<BlockEntityElectricFencePole, BlockEntityRenderState>)
                        dispatcher.getRenderer(post);
        return new DrawnFaces(
                passes.first(), readTexture(client, renderer.getTextureLocation(state)));
    }

    /** Draws a dinosaur. Client thread only. */
    static DrawnFaces ofDinosaur(Minecraft client, Dinosaur animal) {
        var dispatcher = client.getEntityRenderDispatcher();
        var state =
                (LivingEntityRenderState)
                        dispatcher.extractEntity(
                                animal,
                                client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        Passes passes = new Passes(animal.position());
        var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        dispatcher.submit(state, camera, 0, 0, 0, new PoseStack(), passes);
        @SuppressWarnings("unchecked") // Every dinosaur has a renderer with these two types.
        var renderer =
                (GeoEntityRenderer<Dinosaur, LivingEntityRenderState>)
                        dispatcher.getRenderer(animal);
        return new DrawnFaces(
                passes.first(), readTexture(client, renderer.getTextureLocation(state)));
    }

    private static BufferedImage readTexture(Minecraft client, Identifier file) {
        try (InputStream stream = client.getResourceManager().getResourceOrThrow(file).open()) {
            BufferedImage image = ImageIO.read(stream);
            require(image != null, "No image in " + file);
            return image;
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
    }

    /** Returns the faces that pass the check. */
    List<Face> matching(Predicate<Face> check) {
        return this.faces.stream().filter(check).toList();
    }

    /** Returns the box round these faces. */
    static AABB box(List<Face> faces) {
        require(!faces.isEmpty(), "No face for a box");
        Vec3 first = faces.getFirst().corners().getFirst().place();
        AABB box = new AABB(first, first);
        for (Face face : faces) {
            for (Corner corner : face.corners()) {
                box = box.minmax(new AABB(corner.place(), corner.place()));
            }
        }
        return box;
    }

    /**
     * Finds the pixels that each face has in a picture of the present view, and compares their
     * brightness with that of the texture there. Only faces with enough pixels are in the answer,
     * those with enough covered ones too. Client thread only.
     *
     * @param picture a picture of this frame, with the shape of the window
     * @param leastPixels the pixels that a face needs
     * @param mostShare a pixel that is brighter than this many times its texel, which no light of
     *     the game does, shows something in front of the face and counts only as covered
     */
    List<Shade> measure(
            Minecraft client, BufferedImage picture, int leastPixels, double mostShare) {
        int width = picture.getWidth();
        int height = picture.getHeight();
        double[] nearness = new double[width * height];
        int[] owner = new int[width * height];
        int[] texels = new int[width * height];
        Arrays.fill(owner, -1);
        var camera = client.gameRenderer.mainCamera();
        Matrix4f view = camera.getViewRotationProjectionMatrix(new Matrix4f());
        for (int index = 0; index < this.faces.size(); index++) {
            ScreenPoint[] points =
                    this.faces.get(index).corners().stream()
                            .map(corner ->
                                    ScreenPoint.of(corner, camera.position(), view, width, height))
                            .toArray(ScreenPoint[]::new);
            var canvas = new Canvas(width, height, nearness, owner, texels, index);
            fill(canvas, points[0], points[1], points[2]);
            fill(canvas, points[0], points[2], points[3]);
        }

        long[] seen = new long[this.faces.size()];
        long[] painted = new long[this.faces.size()];
        int[] pixels = new int[this.faces.size()];
        int[] covered = new int[this.faces.size()];
        for (int pixel = 0; pixel < owner.length; pixel++) {
            int face = owner[pixel];
            if (face < 0) {
                continue;
            }
            int bright = channels(picture.getRGB(pixel % width, pixel / width));
            int paint = channels(texels[pixel]);
            if (bright > paint * mostShare + ROUNDING) {
                covered[face]++;
            } else {
                seen[face] += bright;
                painted[face] += paint;
                pixels[face]++;
            }
        }
        List<Shade> shades = new ArrayList<>();
        for (int index = 0; index < pixels.length; index++) {
            boolean isLit = pixels[index] >= leastPixels && painted[index] > 0;
            if (isLit || covered[index] >= leastPixels) {
                Face face = this.faces.get(index);
                Vec3 toEye = camera.position().subtract(face.centre());
                shades.add(
                        new Shade(
                                face,
                                face.towards(toEye),
                                isLit ? (double) seen[index] / painted[index] : Double.NaN,
                                pixels[index],
                                covered[index]));
            }
        }
        return List.copyOf(shades);
    }

    private static int channels(int rgb) {
        return ((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF);
    }

    /** Fills one triangle; a texel that is clear leaves what lies behind it. */
    private void fill(Canvas canvas, ScreenPoint a, ScreenPoint b, ScreenPoint c) {
        // A corner behind the eyes: the pictures show the whole model or a part well in front.
        if (a.nearness <= 0 || b.nearness <= 0 || c.nearness <= 0) {
            return;
        }
        double area = side(a, b, c.x, c.y);
        if (Math.abs(area) < 1.0e-9) {
            return;
        }
        int left = Math.max(0, (int) Math.floor(Math.min(a.x, Math.min(b.x, c.x))));
        int right = Math.min(canvas.width - 1, (int) Math.max(a.x, Math.max(b.x, c.x)));
        int top = Math.max(0, (int) Math.floor(Math.min(a.y, Math.min(b.y, c.y))));
        int bottom = Math.min(canvas.height - 1, (int) Math.max(a.y, Math.max(b.y, c.y)));
        for (int y = top; y <= bottom; y++) {
            for (int x = left; x <= right; x++) {
                double shareA = side(b, c, x + 0.5, y + 0.5) / area;
                double shareB = side(c, a, x + 0.5, y + 0.5) / area;
                double shareC = 1 - shareA - shareB;
                if (shareA >= 0 && shareB >= 0 && shareC >= 0) {
                    // One over the distance, and the texture's place times that, are even on the
                    // screen.
                    double near = shareA * a.nearness + shareB * b.nearness + shareC * c.nearness;
                    double u = (shareA * a.u + shareB * b.u + shareC * c.u) / near;
                    double v = (shareA * a.v + shareB * b.v + shareC * c.v) / near;
                    canvas.put(x, y, near, texel(u, v));
                }
            }
        }
    }

    private static double side(ScreenPoint from, ScreenPoint to, double x, double y) {
        return (to.x - from.x) * (y - from.y) - (to.y - from.y) * (x - from.x);
    }

    private int texel(double u, double v) {
        int x = Math.clamp((int) (u * this.texture.getWidth()), 0, this.texture.getWidth() - 1);
        int y = Math.clamp((int) (v * this.texture.getHeight()), 0, this.texture.getHeight() - 1);
        return this.texture.getRGB(x, y);
    }

    /**
     * The nearest texel of each pixel so far.
     *
     * @param width the picture's width
     * @param height the picture's height
     * @param nearness one over the distance of the nearest face
     * @param owner the index of that face, -1 for none
     * @param texels its texel there
     * @param face the index of the face that is drawn now
     */
    private record Canvas(
            int width, int height, double[] nearness, int[] owner, int[] texels, int face) {
        void put(int x, int y, double near, int texel) {
            int pixel = y * this.width + x;
            // Of two faces at one place the game keeps the one that it draws last.
            if (texel >>> 24 >= LEAST_ALPHA && near >= this.nearness[pixel] * (1 - SAME_DEPTH)) {
                this.nearness[pixel] = near;
                this.owner[pixel] = this.face;
                this.texels[pixel] = texel;
            }
        }
    }

    /** A corner in a picture. */
    private static final class ScreenPoint {
        private final double x;
        private final double y;
        private final double nearness;
        private final double u;
        private final double v;

        private ScreenPoint(double x, double y, double nearness, Corner corner) {
            this.x = x;
            this.y = y;
            this.nearness = nearness;
            this.u = corner.u() * nearness;
            this.v = corner.v() * nearness;
        }

        static ScreenPoint of(Corner corner, Vec3 eye, Matrix4f view, int width, int height) {
            Vec3 seen = corner.place().subtract(eye);
            Vector4f clip =
                    new Vector4f((float) seen.x, (float) seen.y, (float) seen.z, 1F).mul(view);
            return new ScreenPoint(
                    (clip.x / clip.w + 1) / 2 * width,
                    (1 - clip.y / clip.w) / 2 * height,
                    1 / clip.w,
                    corner);
        }
    }

    /**
     * A corner of a face.
     *
     * @param place in the world
     * @param u across the texture, 0 to 1
     * @param v down the texture, 0 to 1
     */
    record Corner(Vec3 place, float u, float v) {}

    /**
     * One face with four corners.
     *
     * @param corners in the order of drawing
     * @param light the direction by which the game lights the face
     */
    record Face(List<Corner> corners, Vec3 light) {
        /** Returns the middle of the four corners. */
        Vec3 centre() {
            Vec3 sum = Vec3.ZERO;
            for (Corner corner : this.corners) {
                sum = sum.add(corner.place());
            }
            return sum.scale(1.0 / this.corners.size());
        }

        /** Returns the direction of the face from its corners; zero for a face with no area. */
        Vec3 normal() {
            Vec3 first = this.corners.get(2).place().subtract(this.corners.get(0).place());
            Vec3 second = this.corners.get(3).place().subtract(this.corners.get(1).place());
            return first.cross(second).normalize();
        }

        /** Returns the direction of the side of the face that shows there. */
        Vec3 towards(Vec3 direction) {
            Vec3 normal = normal();
            return normal.dot(direction) < 0 ? normal.scale(-1) : normal;
        }

        /** Returns the degrees between the lit direction and the face's line, on either side. */
        double lightError() {
            double dot = Math.abs(normal().dot(this.light));
            return Math.toDegrees(Math.acos(Math.min(1, dot)));
        }

        /** Returns whether each corner has a place in this box of the texture. */
        boolean isInTexture(double left, double top, double right, double bottom) {
            for (Corner corner : this.corners) {
                if (corner.u() < left
                        || corner.u() > right
                        || corner.v() < top
                        || corner.v() > bottom) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * How bright a face is in a picture.
     *
     * @param face the face
     * @param towards the direction of the side that shows
     * @param share the brightness of its pixels against that of its texels; not a number when
     *     nearly all of it is covered
     * @param pixels how many pixels it has
     * @param covered how many more have something in front of them
     */
    record Shade(Face face, Vec3 towards, double share, int pixels, int covered) {}

    /** Keeps the faces of each submitted draw; the first draw is the base pass. */
    private static final class Passes extends SubmitNodeStorage {
        private final List<List<Face>> passes = new ArrayList<>();
        private final Vec3 origin;

        Passes(Vec3 origin) {
            this.origin = origin;
        }

        List<Face> first() {
            require(!this.passes.isEmpty(), "The renderer draws nothing at " + this.origin);
            return List.copyOf(this.passes.getFirst());
        }

        @Override
        public SubmitNodeCollection order(int order) {
            return new SubmitNodeCollection() {
                @Override
                public void submitCustomGeometry(
                        PoseStack pose,
                        RenderType type,
                        SubmitNodeCollector.CustomGeometryRenderer geometry) {
                    FaceReader reader = new FaceReader(Passes.this.origin);
                    geometry.render(pose.last(), reader);
                    if (!reader.faces.isEmpty()) {
                        Passes.this.passes.add(reader.faces);
                    }
                }
            };
        }
    }

    /** Puts four vertices each into a face. */
    private static final class FaceReader extends VertexReader {
        private static final int CORNERS = 4;

        private final Vec3 origin;
        private final List<Face> faces = new ArrayList<>();
        private final List<Corner> corners = new ArrayList<>();
        private @Nullable Vec3 place;
        private float u;
        private float v;

        FaceReader(Vec3 origin) {
            this.origin = origin;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.place = this.origin.add(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        /** The normal is the last part of a vertex. */
        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            require(this.place != null, "A normal comes before its vertex");
            this.corners.add(new Corner(this.place, this.u, this.v));
            if (this.corners.size() == CORNERS) {
                Vec3 light = new Vec3(new Vector3f(x, y, z).normalize());
                this.faces.add(new Face(List.copyOf(this.corners), light));
                this.corners.clear();
            }
            return this;
        }
    }
}
