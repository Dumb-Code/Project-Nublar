package net.dumbcode.projectnublar.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The status panel of one machine (G6): a small plate that floats half a block above the
 * machine's top, centred over its footprint, and turns to face the camera. On the
 * {@code status_panel} frame, nine-sliced to the content ({@link WorldNineSlice}), it shows the
 * power dot at the left ({@code power_on} while the machine is powered, else {@code power_off};
 * G4), one line per task ("Processing 42 %") with a bar under it ({@code panel_bar_track} and
 * {@code panel_bar_fill}), and the top issue's words in the fault colour under the task lines
 * when one is set. The machine body shows no power symbol (G13, N1).
 * <p>
 * {@link MachineRenderer} keeps one panel per machine. Each frame that the panel shows
 * ({@link #visible}), it calls {@link #update} while it reads the machine and then
 * {@link #submit}. The panel reads the machine's synced fields at most once per game tick, and
 * builds a line again and measures the panel only when the line's percent or the top issue
 * changes. It draws its sprites as quads from the PNG files
 * ({@code MachineSprites.*_TEXTURE}), because the GUI sprite atlas is not bound in the world
 * (T14). Between two and ten blocks the text keeps its size on screen. The panel scales
 * about its bottom centre and fades over the last quarter of its range.
 * <p>
 * The panel draws at full brightness, so it reads at night, and in layers a small depth step
 * apart (frame, track, fill, then the dot and the text) so that no two layers fight.
 * <p>
 * Client render thread only.
 */
public final class StatusDisplay {
    /** The language key of a task line: the task's name, then its progress in percent. */
    public static final String TASK_KEY = "gui.projectnublar.status_display.task";

    /** The size of one panel pixel at full size, in blocks: vanilla's name tag scale. */
    private static final float BLOCKS_PER_PIXEL = 0.025F;
    private static final double READABLE_FROM = 2;
    private static final double READABLE_TO = 10;
    private static final int REFERENCE_HEIGHT = 480;
    private static final int SMALL_LETTER_HEIGHT = 5;
    /** Start value. The height of a small letter in an 854 by 480 window, in pixels. */
    private static final int LETTER_PIXELS = 6;
    /** Guess for the culling box with a wide field of view and an offset panel anchor. */
    private static final double MAX_BLOCKS_PER_PIXEL = 0.125;
    /** The fraction of the display range at which the panel starts to fade (G5). */
    private static final double FADE_START_FRACTION = 0.75;
    /** The distance from the camera, in blocks, at which the panel reaches full size (G5). */
    private static final double FULL_SIZE_DISTANCE_BLOCKS = 6.0;
    /** The exponent applied to the fraction of the full-size distance to scale the panel (G5). */
    private static final double SIZE_EXPONENT = 1.5;
    /** The distance from the camera, in blocks, below which the panel stops shrinking (G5). */
    private static final double MIN_SIZE_DISTANCE_BLOCKS = 1.5;
    /** How far above the machine's top the panel's bottom edge floats, in blocks. */
    private static final double LIFT_BLOCKS = 0.5;
    /** The visible ring of the {@code status_panel} frame: its outline and its edge row. */
    private static final int FRAME_RING_PIXELS = 2;
    /** The space between the frame's ring and the content. */
    private static final int PADDING_PIXELS = 2;
    /** The distance from the panel's edge to its content. */
    private static final int INSET_PIXELS = FRAME_RING_PIXELS + PADDING_PIXELS;
    /** The space between the power dot and the text. */
    private static final int DOT_GAP_PIXELS = 2;
    /** The left edge of the text and the bars. */
    private static final int TEXT_X = INSET_PIXELS + MachineSprites.POWER_ICON_SIZE
            + DOT_GAP_PIXELS;
    /** The height of one task row: its text line, its bar and the space under them. */
    private static final int ROW_PIXELS = 15;
    /** The top of a task's bar below the top of its row: under the 9 px text line, 1 px apart. */
    private static final int BAR_OFFSET_PIXELS = 10;
    /** The length of a task's bar. */
    private static final int BAR_WIDTH_PIXELS = 40;
    /** The depth between two layers of the panel, in panel pixels: vanilla's text effect step. */
    private static final float LAYER_STEP = 0.01F;
    /** Text must follow the order 0 frame because glyphs write depth even while fading. */
    private static final int TEXT_ORDER = 1;
    /** The percent of a full run. */
    private static final int FULL_PERCENT = 100;
    /** The game time of a panel that has not taken the machine's fields yet. */
    private static final long NEVER = Long.MIN_VALUE;

    private final Font font;
    private final RenderType frameType = RenderTypes.text(MachineSprites.STATUS_PANEL_TEXTURE);
    private final RenderType trackType = RenderTypes.text(MachineSprites.PANEL_BAR_TRACK_TEXTURE);
    private final RenderType fillType = RenderTypes.text(MachineSprites.PANEL_BAR_FILL_TEXTURE);
    private final RenderType poweredType = RenderTypes.text(MachineSprites.POWER_ON_TEXTURE);
    private final RenderType unpoweredType = RenderTypes.text(MachineSprites.POWER_OFF_TEXTURE);
    /** The drawers that the collector calls later in the frame; made once, not per frame. */
    private final SubmitNodeCollector.CustomGeometryRenderer frameDrawer = this::drawFrame;
    private final SubmitNodeCollector.CustomGeometryRenderer trackDrawer = this::drawTracks;
    private final SubmitNodeCollector.CustomGeometryRenderer fillDrawer = this::drawFills;
    private final SubmitNodeCollector.CustomGeometryRenderer dotDrawer = this::drawDot;
    private final WorldNineSlice.QuadSink frameSink = this::frameQuad;
    /** Each task's name; made at the first update. */
    private final @Nullable Component[] taskNames;
    /** Each task's line; null until the first update. */
    private final @Nullable FormattedCharSequence[] taskLines;
    /** The percent that each task's line shows. */
    private final int[] linePercents;
    private final int[] fillPixels;

    /** The pose and the vertex consumer of the frame quads that {@link #drawFrame} sends. */
    private PoseStack.@Nullable Pose framePose;
    private @Nullable VertexConsumer frameConsumer;
    /** White with this frame's alpha, shared by the task lines and the deferred quad drawers. */
    private int panelColour;
    private @Nullable FormattedCharSequence issueLine;
    /** The issue that {@link #issueLine} shows; null for none. */
    private @Nullable MachineIssue shownIssue;
    private boolean powered;
    private int width;
    private int height;
    private long updatedAt = NEVER;
    /** The panel's bottom centre from the master cell's corner, in blocks. */
    private double anchorX;
    private double anchorY;
    private double anchorZ;

    /**
     * Makes the panel of one machine.
     *
     * @param font      the font of the text
     * @param taskCount the machine's number of tasks ({@link MachineDefinition#taskCount})
     */
    StatusDisplay(Font font, int taskCount) {
        this.font = Objects.requireNonNull(font, "font");
        this.taskNames = new Component[taskCount];
        this.taskLines = new FormattedCharSequence[taskCount];
        this.linePercents = new int[taskCount];
        this.fillPixels = new int[taskCount];
        // The size with no text yet, so the render box holds the panel before its first update.
        measure(BAR_WIDTH_PIXELS, taskCount * ROW_PIXELS);
    }

    /**
     * Returns true when a machine shows its status panel: the display is on, the machine has all
     * its parts and it is no farther than the range. An unfinished machine does not run, so it
     * shows no task lines.
     *
     * @param distanceSqr the squared distance from the camera to the machine's master cell
     *                    centre, in blocks
     * @param rangeBlocks the range ({@code status_display.range})
     * @param enabled     the switch ({@code status_display.enabled})
     * @param assembled   whether the machine has all its parts
     *                    ({@code MachineBlockEntity.isAssembled()})
     * @return whether the panel shows
     */
    public static boolean visible(double distanceSqr, int rangeBlocks, boolean enabled,
            boolean assembled) {
        return enabled && assembled && distanceSqr <= (double) rangeBlocks * rangeBlocks;
    }

    /** Returns full opacity until the fade starts, then falls linearly to zero at the range. */
    static float opacity(double distanceBlocks, int rangeBlocks) {
        double fadeBlocks = rangeBlocks * (1.0 - FADE_START_FRACTION);
        return (float) Math.clamp((rangeBlocks - distanceBlocks) / fadeBlocks, 0.0, 1.0);
    }

    /** Converts font pixels to blocks at the depth of the panel, facing the camera. */
    static float scale(double distanceBlocks, double depth, double projectionY) {
        // Compare at render precision. The eye position can round just outside an endpoint.
        float distanceInView = (float) distanceBlocks;
        if (distanceInView > READABLE_TO) {
            return BLOCKS_PER_PIXEL;
        }
        if (distanceInView >= READABLE_FROM && depth > 0 && projectionY > 0) {
            double pixelsPerBlock = REFERENCE_HEIGHT * projectionY / (2 * depth);
            return (float) (LETTER_PIXELS / (SMALL_LETTER_HEIGHT * pixelsPerBlock));
        }
        double distance = Math.clamp(distanceBlocks, MIN_SIZE_DISTANCE_BLOCKS,
                FULL_SIZE_DISTANCE_BLOCKS);
        return BLOCKS_PER_PIXEL * (float) Math.pow(distance / FULL_SIZE_DISTANCE_BLOCKS,
                SIZE_EXPONENT);
    }

    /**
     * Returns the length of a bar's fill: the share of the bar that the fraction gives, rounded
     * down, never below 0 or past the bar.
     *
     * @param fraction    the share of the run that is done; values outside 0 to 1 are clamped
     * @param widthPixels the bar's length, in pixels
     * @return the fill's length, 0 to {@code widthPixels}
     */
    public static int barPixels(float fraction, int widthPixels) {
        int pixels = (int) (fraction * widthPixels);
        return Math.clamp(pixels, 0, widthPixels);
    }

    /**
     * Puts the panel over the machine's footprint, half a block above its top row. The renderer
     * calls it when the machine's block state changes.
     *
     * @param definition the machine's definition
     * @param facing     the machine's facing, a horizontal direction
     */
    void place(MachineDefinition definition, Direction facing) {
        // The far corner of the footprint, as MachineShapes turns it: columns to the
        // counter-clockwise side of the facing, depth to the back.
        Direction side = facing.getCounterClockWise();
        Direction back = facing.getOpposite();
        int columns = definition.columns() - 1;
        int depth = definition.depth() - 1;
        this.anchorX = 0.5 + (side.getStepX() * columns + back.getStepX() * depth) / 2.0;
        this.anchorY = definition.rows() + LIFT_BLOCKS;
        this.anchorZ = 0.5 + (side.getStepZ() * columns + back.getStepZ() * depth) / 2.0;
    }

    /**
     * Takes the machine's synced fields: its power flag, each task's progress and its top issue.
     * It builds a task's line again only when the line's percent changes, and the issue line only
     * when the top issue changes; then it measures the panel again. Once per game tick; a later
     * call in the same tick does nothing.
     *
     * @param machine  the machine
     * @param gameTime the client level's game time
     * @return true when the panel's size changed
     */
    boolean update(MachineBlockEntity machine, long gameTime) {
        if (gameTime == this.updatedAt) {
            return false;
        }
        this.updatedAt = gameTime;
        this.powered = machine.isPowered();
        boolean linesChanged = false;
        for (int i = 0; i < this.taskLines.length; i++) {
            float fraction = machine.progressFraction(i, gameTime, 0.0F);
            this.fillPixels[i] = barPixels(fraction, BAR_WIDTH_PIXELS);
            int percent = (int) (fraction * FULL_PERCENT);
            if (this.taskLines[i] == null || percent != this.linePercents[i]) {
                this.linePercents[i] = percent;
                this.taskLines[i] = Component.translatable(TASK_KEY, taskName(machine, i),
                        percent).getVisualOrderText();
                linesChanged = true;
            }
        }
        MachineIssue top = MachineIssue.top(machine.issueMask());
        if (top != this.shownIssue) {
            this.shownIssue = top;
            this.issueLine = top == null ? null
                    : Component.translatable(top.translationKey()).getVisualOrderText();
            linesChanged = true;
        }
        if (!linesChanged) {
            return false;
        }
        int widest = BAR_WIDTH_PIXELS;
        for (FormattedCharSequence line : this.taskLines) {
            widest = Math.max(widest, this.font.width(line));
        }
        int contentHeight = this.taskLines.length * ROW_PIXELS;
        if (this.issueLine != null) {
            widest = Math.max(widest, this.font.width(this.issueLine));
            contentHeight += this.font.lineHeight;
        }
        return measure(widest, contentHeight);
    }

    /**
     * Returns the box that the panel can cover in the world, whichever way it faces the camera.
     * The panel turns about its bottom centre: its width stays level, and its height leans toward
     * or away from the camera, so the box reaches half the width plus the height to each side
     * and the height up. The renderer joins it to the machine's render box when the panel's size
     * or place changes.
     *
     * @param master the machine's master cell
     * @return a new box in world coordinates
     */
    AABB bounds(BlockPos master) {
        double reach = (this.width / 2.0 + this.height) * MAX_BLOCKS_PER_PIXEL;
        double x = master.getX() + this.anchorX;
        double y = master.getY() + this.anchorY;
        double z = master.getZ() + this.anchorZ;
        return new AABB(x - reach, y, z - reach, x + reach,
                y + this.height * MAX_BLOCKS_PER_PIXEL, z + reach);
    }

    /** Returns a task's name, which it makes at the first call. */
    private Component taskName(MachineBlockEntity machine, int task) {
        Component name = this.taskNames[task];
        if (name == null) {
            List<MachineTask> tasks = machine.tasks();
            name = Component.translatable(tasks.get(task).nameKey());
            this.taskNames[task] = name;
        }
        return name;
    }

    /** Sizes the panel to its widest text and content height; returns true when it changed. */
    private boolean measure(int widestText, int contentHeight) {
        int newWidth = TEXT_X + widestText + INSET_PIXELS;
        int newHeight = 2 * INSET_PIXELS
                + Math.max(contentHeight, MachineSprites.POWER_ICON_SIZE);
        boolean changed = newWidth != this.width || newHeight != this.height;
        this.width = newWidth;
        this.height = newHeight;
        return changed;
    }

    /**
     * Sends the panel to the collector: the frame, the bar tracks, the fills, the power dot and
     * the text, facing the camera.
     *
     * @param poseStack      the pose at the master cell's corner
     * @param collector      the frame's collector
     * @param camera         the camera of the frame
     * @param distanceBlocks the distance from the camera to the master cell's centre
     * @param rangeBlocks    the configured range of the panel
     */
    void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera,
            double distanceBlocks, int rangeBlocks) {
        int alpha = ARGB.as8BitChannel(opacity(distanceBlocks, rangeBlocks));
        if (alpha == 0) {
            return;
        }
        this.panelColour = ARGB.white(alpha);
        poseStack.pushPose();
        poseStack.translate(this.anchorX, this.anchorY, this.anchorZ);
        // LevelRenderer has already subtracted the camera position. The billboard's
        // vertices all have the depth of this anchor, even when the player looks up.
        var anchor = poseStack.last().pose();
        var view = camera.viewRotationMatrix;
        double depth = -(view.m02() * anchor.m30() + view.m12() * anchor.m31()
                + view.m22() * anchor.m32());
        float scale = scale(distanceBlocks, depth, Math.abs(camera.projectionMatrix.m11()));
        poseStack.mulPose(camera.orientation);
        // As vanilla's name tags: x to the right and y down, in panel pixels.
        poseStack.scale(scale, -scale, scale);
        poseStack.translate(-this.width / 2.0F, -this.height, 0.0F);
        collector.submitCustomGeometry(poseStack, this.frameType, this.frameDrawer);
        collector.submitCustomGeometry(poseStack, this.trackType, this.trackDrawer);
        collector.submitCustomGeometry(poseStack, this.fillType, this.fillDrawer);
        collector.submitCustomGeometry(poseStack, this.powered ? this.poweredType
                : this.unpoweredType, this.dotDrawer);
        for (int i = 0; i < this.taskLines.length; i++) {
            submitLine(poseStack, collector, this.taskLines[i], INSET_PIXELS + i * ROW_PIXELS,
                    this.panelColour);
        }
        if (this.issueLine != null) {
            submitLine(poseStack, collector, this.issueLine,
                    INSET_PIXELS + this.taskLines.length * ROW_PIXELS,
                    ARGB.color(alpha, HoverInfoProvider.FAULT_COLOUR));
        }
        poseStack.popPose();
    }

    private void submitLine(PoseStack poseStack, SubmitNodeCollector collector,
            FormattedCharSequence line, int y, int colour) {
        collector.order(TEXT_ORDER).submitText(poseStack, TEXT_X, y, line, false,
                Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, colour, 0, 0);
    }

    private void drawFrame(PoseStack.Pose pose, VertexConsumer consumer) {
        this.framePose = pose;
        this.frameConsumer = consumer;
        WorldNineSlice.quads(this.width, this.height, MachineSprites.PANEL_BORDER,
                MachineSprites.PANEL_SOURCE_SIZE, this.frameSink);
        this.framePose = null;
        this.frameConsumer = null;
    }

    private void frameQuad(float x0, float y0, float x1, float y1, float u0, float v0, float u1,
            float v1) {
        quad(Objects.requireNonNull(this.frameConsumer), Objects.requireNonNull(this.framePose),
                x0, y0, x1, y1, u0, v0, u1, v1, -3 * LAYER_STEP);
    }

    /**
     * Draws each task's bar track, cut in three across its length so that its end columns keep
     * their width; the track is as tall as its source.
     */
    private void drawTracks(PoseStack.Pose pose, VertexConsumer consumer) {
        float capU = (float) MachineSprites.PANEL_BAR_TRACK_BORDER
                / MachineSprites.PANEL_BAR_TRACK_SOURCE_WIDTH;
        int cap = MachineSprites.PANEL_BAR_TRACK_BORDER;
        float z = -2 * LAYER_STEP;
        for (int i = 0; i < this.taskLines.length; i++) {
            float top = barTop(i);
            float bottom = top + MachineSprites.PANEL_BAR_HEIGHT;
            float right = TEXT_X + BAR_WIDTH_PIXELS;
            quad(consumer, pose, TEXT_X, top, TEXT_X + cap, bottom, 0.0F, 0.0F, capU, 1.0F, z);
            quad(consumer, pose, TEXT_X + cap, top, right - cap, bottom, capU, 0.0F, 1.0F - capU,
                    1.0F, z);
            quad(consumer, pose, right - cap, top, right, bottom, 1.0F - capU, 0.0F, 1.0F, 1.0F,
                    z);
        }
    }

    /** Draws each task's fill; the fill sprite is one colour, so a stretch looks like its tile. */
    private void drawFills(PoseStack.Pose pose, VertexConsumer consumer) {
        for (int i = 0; i < this.taskLines.length; i++) {
            if (this.fillPixels[i] > 0) {
                float top = barTop(i);
                quad(consumer, pose, TEXT_X, top, TEXT_X + this.fillPixels[i],
                        top + MachineSprites.PANEL_BAR_HEIGHT, 0.0F, 0.0F, 1.0F, 1.0F,
                        -LAYER_STEP);
            }
        }
    }

    private void drawDot(PoseStack.Pose pose, VertexConsumer consumer) {
        int size = MachineSprites.POWER_ICON_SIZE;
        quad(consumer, pose, INSET_PIXELS, INSET_PIXELS, INSET_PIXELS + size,
                INSET_PIXELS + size, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F);
    }

    private static float barTop(int task) {
        return INSET_PIXELS + task * ROW_PIXELS + BAR_OFFSET_PIXELS;
    }

    /**
     * Adds one textured quad, its front to the camera: corners in the order top left, bottom
     * left, bottom right, top right, as a GUI quad with y down.
     */
    private void quad(VertexConsumer consumer, PoseStack.Pose pose, float x0, float y0,
            float x1, float y1, float u0, float v0, float u1, float v1, float z) {
        vertex(consumer, pose, x0, y0, z, u0, v0);
        vertex(consumer, pose, x0, y1, z, u0, v1);
        vertex(consumer, pose, x1, y1, z, u1, v1);
        vertex(consumer, pose, x1, y0, z, u1, v0);
    }

    private void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y,
            float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(this.panelColour).setUv(u, v)
                .setLight(LightCoordsUtil.FULL_BRIGHT);
    }
}
