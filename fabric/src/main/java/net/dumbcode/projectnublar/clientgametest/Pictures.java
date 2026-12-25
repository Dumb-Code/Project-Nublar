package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Pixel reads of saved pictures, and the items that a block entity's renderer submits in one frame.
 * The pictures are the files that {@code takeScreenshot} wrote.
 */
final class Pictures {
    /** A channel difference above this counts as a changed pixel. */
    static final int CHANGE = 24;

    /** The machine renderer's own ticket: true for the whole model, false for cracks alone. */
    private static final DataTicket<Boolean> DRAWS_BODY =
            DataTicket.create("projectnublar_machine_draw_model", Boolean.class);

    private Pictures() {
        throw new AssertionError("No instances");
    }

    /** Reads a saved picture. */
    static BufferedImage read(Path picture) {
        try {
            BufferedImage image = ImageIO.read(picture.toFile());
            require(image != null, "No image in " + picture);
            return image;
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + picture, exception);
        }
    }

    /**
     * Returns the pixels of {@code after} that differ from {@code before}, with their places, in
     * the whole picture.
     */
    static List<Pixel> changedPixels(BufferedImage before, BufferedImage after) {
        require(
                before.getWidth() == after.getWidth() && before.getHeight() == after.getHeight(),
                "The pictures have different sizes");
        List<Pixel> changed = new ArrayList<>();
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                int a = before.getRGB(x, y) & 0xFF_FF_FF;
                int b = after.getRGB(x, y) & 0xFF_FF_FF;
                if (differs(a, b, CHANGE)) {
                    changed.add(new Pixel(x, y, b));
                }
            }
        }
        return changed;
    }

    /** Returns the middle part of a picture, a {@code share} of each side. */
    static PixelBox middle(BufferedImage image, double share) {
        int marginX = (int) (image.getWidth() * (1 - share) / 2);
        int marginY = (int) (image.getHeight() * (1 - share) / 2);
        return new PixelBox(
                marginX, marginY, image.getWidth() - marginX, image.getHeight() - marginY);
    }

    /** Returns true when a channel of the two colours differs by more than {@code slack}. */
    static boolean differs(int a, int b, int slack) {
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs(((a >> shift) & 0xFF) - ((b >> shift) & 0xFF)) > slack) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the opaque colours of a sprite's texture file, as {@code 0xRRGGBB}. Client thread
     * only.
     */
    static Set<Integer> spriteColours(Minecraft client, Identifier sprite) {
        return textureColours(client, sprite.withPath(path -> "textures/" + path + ".png"));
    }

    /**
     * Returns the opaque colours of a texture file, as {@code 0xRRGGBB}. Client thread only.
     *
     * @param file the full path of the texture, such as {@code ns:textures/x.png}
     */
    static Set<Integer> textureColours(Minecraft client, Identifier file) {
        Set<Integer> colours = new HashSet<>();
        try (InputStream stream = client.getResourceManager().getResourceOrThrow(file).open()) {
            BufferedImage image = ImageIO.read(stream);
            require(image != null, "No image in " + file);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getRGB(x, y);
                    if ((argb >>> 24) > 0) {
                        colours.add(argb & 0xFF_FF_FF);
                    }
                }
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
        return Set.copyOf(colours);
    }

    /**
     * Returns true when the pixel equals one of the colours, darkened by a shade of 50 to 100 % as
     * the game's face shading and light can make it, within a small slack.
     */
    static boolean isShadeOf(int pixel, Set<Integer> colours) {
        for (int colour : colours) {
            for (int percent = 50; percent <= 100; percent += 5) {
                int shaded = scale(colour, percent);
                if (!differs(pixel, shaded, 10)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int scale(int colour, int percent) {
        int red = ((colour >> 16) & 0xFF) * percent / 100;
        int green = ((colour >> 8) & 0xFF) * percent / 100;
        int blue = (colour & 0xFF) * percent / 100;
        return (red << 16) | (green << 8) | blue;
    }

    /**
     * Returns the sprites of the items that the block entity's renderer submits in this frame.
     * Client thread only.
     */
    static Set<Identifier> submittedItemSprites(Minecraft client, BlockPos pos) {
        return ItemQuads.sprites(submittedItems(client, pos).quads);
    }

    /**
     * Returns the sprites of those item faces that the game draws in its later pass for clear
     * faces. Client thread only.
     */
    static Set<Identifier> submittedClearSprites(Minecraft client, BlockPos pos) {
        return ItemQuads.sprites(
                submittedItems(client, pos).quads.stream()
                        .filter(quad -> quad.materialInfo().layer().translucent())
                        .toList());
    }

    /**
     * Returns the number of item faces that the block entity's renderer submits in this frame, so
     * that a check can tell an item that is drawn twice from one that is drawn once. Client thread
     * only.
     */
    static int submittedItemFaces(Minecraft client, BlockPos pos) {
        return submittedItems(client, pos).quads.size();
    }

    /**
     * Returns the corners of the item faces that the block entity's renderer submits in this frame,
     * in blocks from the block's own corner; an empty list when it submits none. Client thread
     * only.
     */
    static List<Vec3> submittedItemCorners(Minecraft client, BlockPos pos) {
        return submittedItems(client, pos).corners.stream().map(Vec3::new).toList();
    }

    /**
     * Returns the box that the faces of the items which the block entity's renderer submits in this
     * frame cover in a picture of the game camera's view, {@code width} by {@code height} pixels.
     * Client thread only.
     *
     * @throws IllegalStateException if the renderer submits no item or a face lies behind the
     *     camera
     */
    static PixelBox submittedItemBox(Minecraft client, BlockPos pos, int width, int height) {
        ItemCollector items = submittedItems(client, pos);
        require(!items.corners.isEmpty(), "The renderer at " + pos + " submits no item");
        var camera = client.gameRenderer.mainCamera();
        Matrix4f viewProjection = camera.getViewRotationProjectionMatrix(new Matrix4f());
        Vec3 eye = camera.position();
        double left = Double.MAX_VALUE;
        double top = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        for (Vector3f corner : items.corners) {
            // The renderer's poses start at the block; the camera matrix works from the eye.
            Vector4f clip =
                    new Vector4f(
                                    (float) (pos.getX() + corner.x() - eye.x),
                                    (float) (pos.getY() + corner.y() - eye.y),
                                    (float) (pos.getZ() + corner.z() - eye.z),
                                    1F)
                            .mul(viewProjection);
            require(clip.w > 0F, "An item face at " + pos + " lies behind the camera");
            double x = (clip.x / clip.w + 1) / 2 * width;
            double y = (1 - clip.y / clip.w) / 2 * height;
            left = Math.min(left, x);
            top = Math.min(top, y);
            right = Math.max(right, x);
            bottom = Math.max(bottom, y);
        }
        return new PixelBox(
                (int) Math.floor(left),
                (int) Math.floor(top),
                (int) Math.ceil(right),
                (int) Math.ceil(bottom));
    }

    /**
     * Returns true while a machine's renderer draws the machine's body in this frame, also in the
     * ticks after the block model has it back. False says that the renderer draws nothing, or only
     * what lies on the block model, such as the ghost egg. Client thread only.
     */
    static boolean rendererDrawsBody(Minecraft client, BlockPos pos) {
        BlockEntity entity = client.level.getBlockEntity(pos);
        require(entity != null, "No block entity at " + pos);
        var state =
                client.getBlockEntityRenderDispatcher()
                        .tryExtractRenderState(
                                entity,
                                client.getDeltaTracker().getGameTimeDeltaPartialTick(false),
                                null,
                                true);
        return state != null && Boolean.TRUE.equals(state.getGeckolibData(DRAWS_BODY));
    }

    private static ItemCollector submittedItems(Minecraft client, BlockPos pos) {
        BlockEntity entity = client.level.getBlockEntity(pos);
        require(entity != null, "No block entity at " + pos);
        var dispatcher = client.getBlockEntityRenderDispatcher();
        var state =
                dispatcher.tryExtractRenderState(
                        entity,
                        client.getDeltaTracker().getGameTimeDeltaPartialTick(false),
                        null,
                        true);
        ItemCollector items = new ItemCollector();
        if (state != null) {
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), items, camera);
        }
        return items;
    }

    /**
     * A changed pixel of a picture.
     *
     * @param x the column
     * @param y the row
     * @param rgb the new colour as {@code 0xRRGGBB}
     */
    record Pixel(int x, int y, int rgb) {}

    /**
     * A box of picture pixels: {@code left} and {@code top} inside, {@code right} and {@code
     * bottom} just outside.
     *
     * @param left the first column
     * @param top the first row
     * @param right the column after the last
     * @param bottom the row after the last
     */
    record PixelBox(int left, int top, int right, int bottom) {
        /** Returns true when the pixel lies in the box. */
        boolean contains(Pixel pixel) {
            return pixel.x() >= this.left
                    && pixel.x() < this.right
                    && pixel.y() >= this.top
                    && pixel.y() < this.bottom;
        }

        /** Returns the count of pixels in the box. */
        int area() {
            return Math.max(0, this.right - this.left) * Math.max(0, this.bottom - this.top);
        }

        /** Returns the box grown by {@code side} pixels left and right, {@code end} up and down. */
        PixelBox grow(int side, int end) {
            return new PixelBox(
                    this.left - side, this.top - end, this.right + side, this.bottom + end);
        }
    }

    /**
     * Keeps the faces of every submitted item and their corners in the block's space. The ghost egg
     * of the printer counts as an item: it draws its item faces as ordered geometry.
     */
    private static final class ItemCollector extends SubmitNodeStorage {
        private static final RenderType GHOST_SHEET =
                RenderTypes.bannerPattern(TextureAtlas.LOCATION_BLOCKS);

        private final List<BakedQuad> quads = new ArrayList<>();
        private final List<Vector3f> corners = new ArrayList<>();

        @Override
        public void submitItem(
                PoseStack pose,
                ItemDisplayContext display,
                int light,
                int overlay,
                int outlineColour,
                int[] tints,
                List<BakedQuad> submitted,
                ItemStackRenderState.FoilType foil) {
            for (BakedQuad quad : submitted) {
                add(pose.last(), quad);
            }
        }

        @Override
        public SubmitNodeCollection order(int order) {
            return new SubmitNodeCollection() {
                @Override
                public void submitCustomGeometry(
                        PoseStack pose, RenderType type, CustomGeometryRenderer geometry) {
                    if (type == GHOST_SHEET) {
                        geometry.render(pose.last(), new FaceReader(ItemCollector.this));
                    }
                }
            };
        }

        private void add(PoseStack.Pose pose, BakedQuad quad) {
            this.quads.add(quad);
            for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                this.corners.add(
                        pose.pose().transformPosition(quad.position(vertex), new Vector3f()));
            }
        }
    }

    /** Hands each drawn item face to the collector and draws nothing. */
    private static final class FaceReader extends VertexReader {
        private final ItemCollector items;

        private FaceReader(ItemCollector items) {
            this.items = items;
        }

        @Override
        public void putBakedQuad(PoseStack.Pose pose, BakedQuad quad, QuadInstance look) {
            this.items.add(pose, quad);
        }
    }
}
