package net.dumbcode.projectnublar.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineBlockEntity.TaskRow;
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
 * when one is set. The machine body shows no power symbol (G13, N1). The machine says which tasks
 * have a row and of which kind ({@link MachineBlockEntity#taskRow}).
 * <p>
 * {@link MachineRenderer} keeps one panel per machine. Each frame that the panel shows
 * ({@link #visible}), it calls {@link #update} while it reads the machine and then
 * {@link #submit}. The panel reads the machine's synced fields at most once per game tick, and
 * builds a line again and measures the panel only when the line's percent, the kind of its row or
 * the top issue changes. It draws its sprites as quads from the PNG files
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
    /** The language key of the line of a failed task; its argument is the task's name. */
    public static final String TASK_FAILED_KEY = "gui.projectnublar.status_display.task_failed";

    private static final double READABLE_FROM = 2;
    private static final double READABLE_TO = 10;
    private static final int REFERENCE_HEIGHT = 480;
    private static final int SMALL_LETTER_HEIGHT = 5;
    /** Start value. The height of a small letter in an 854 by 480 window, in pixels. */
    private static final int LETTER_PIXELS = 6;
    // Round only the box up to the next scale. The last three sizes cover FOV effects
    // above the 110 degree setting. Camera movement must not allocate a new box.
    private static final float[] boxScales = {
            0, .005F, .010F, .015F, .020F, .025F, .030F, .035F, .040F, .045F, .050F,
            .055F, .060F, .065F, .070F, .075F, .080F, .085F, .090F, .095F, .100F,
            .200F, .400F, .800F
    };
    /** The fraction of the display range at which the panel starts to fade (G5). */
    private static final double FADE_START_FRACTION = 0.75;
    /** How far above the machine's top the panel's bottom edge floats, in blocks. */
    private static final double LIFT_BLOCKS = 0.5;
    /**
     * How far the panel draws nearer to the camera than its place, in blocks. It is smaller by the
     * same share, so the picture stays the same, and seen from the front the fault smoke of a row
     * of machines is behind the panels. Not more than 1: a wall right before the machine still
     * hides it.
     */
    private static final double NEARER_BLOCKS = 1;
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
    private final AABB[] boxes = new AABB[boxScales.length];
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
    /** What each task shows; null until the first update. */
    private final @Nullable TaskRow[] taskRows;
    /** The tasks that have a row, from the top row down; only the first {@link #rowCount} count. */
    private final int[] rowTasks;
    private int rowCount;
    /** Each task's line; null until the first update and for a task with no row. */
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
        this.taskRows = new TaskRow[taskCount];
        this.rowTasks = new int[taskCount];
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

    /** Returns the share of the way to the camera that the panel draws nearer, at most a half. */
    static double nearerShare(double distanceBlocks) {
        return Math.min(NEARER_BLOCKS / distanceBlocks, 0.5);
    }

    /** Converts font pixels to blocks at the depth of the panel, facing the camera. */
    float scale(BlockPos master, CameraRenderState camera, double distanceBlocks) {
        double x = master.getX() - camera.pos.x;
        double y = master.getY() - camera.pos.y;
        double z = master.getZ() - camera.pos.z;
        double ax = x + this.anchorX;
        double ay = y + this.anchorY;
        double az = z + this.anchorZ;
        var view = camera.viewRotationMatrix;
        double depth = -(view.m02() * ax + view.m12() * ay + view.m22() * az);
        double projection = Math.abs(camera.projectionMatrix.m11());
        if (depth <= 0 || projection == 0) {
            return 0;
        }
        double distance = Math.clamp(distanceBlocks, READABLE_FROM, READABLE_TO);
        if (distance != distanceBlocks) {
            // Hold the size at the end of the walk. The panel is above and to one side
            // of the master. Keep the eye height, approach direction and viewing angle.
            double end = anchorDistance(x + .5, y + .5, z + .5, distance);
            depth *= end / Math.sqrt(ax * ax + ay * ay + az * az);
        }
        return (float) (2 * LETTER_PIXELS * depth
                / (SMALL_LETTER_HEIGHT * REFERENCE_HEIGHT * projection));
    }

    private double anchorDistance(double x, double y, double z, double distance) {
        double across = Math.sqrt(x * x + z * z);
        if (across == 0) {
            y = Math.copySign(distance, y);
        } else {
            y = Math.clamp(y, -distance, distance);
            double factor = Math.sqrt(distance * distance - y * y) / across;
            x *= factor;
            z *= factor;
        }
        x += this.anchorX - .5;
        y += this.anchorY - .5;
        z += this.anchorZ - .5;
        return Math.sqrt(x * x + y * y + z * z);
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
     * Takes the machine's synced fields: its power flag, each task's row and progress and its top
     * issue. It builds a task's line again only when the line's percent or its kind of row changes,
     * and the issue line only when the top issue changes; then it measures the panel again. Once
     * per game tick; a later call in the same tick does nothing.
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
            TaskRow row = machine.taskRow(i);
            float fraction = switch (row) {
                case BAR -> machine.progressFraction(i, gameTime, 0.0F);
                case DONE -> 1.0F;
                case HIDDEN, FAILED -> 0.0F;
            };
            this.fillPixels[i] = barPixels(fraction, BAR_WIDTH_PIXELS);
            int percent = (int) (fraction * FULL_PERCENT);
            if (row != this.taskRows[i] || percent != this.linePercents[i]) {
                this.taskRows[i] = row;
                this.linePercents[i] = percent;
                this.taskLines[i] = taskLine(machine, i, row, percent);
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
        this.rowCount = 0;
        for (int i = 0; i < this.taskRows.length; i++) {
            if (this.taskRows[i] != TaskRow.HIDDEN) {
                this.rowTasks[this.rowCount++] = i;
                widest = Math.max(widest, this.font.width(this.taskLines[i]));
            }
        }
        int contentHeight = this.rowCount * ROW_PIXELS;
        if (this.issueLine != null) {
            widest = Math.max(widest, this.font.width(this.issueLine));
            contentHeight += this.font.lineHeight;
        }
        return measure(widest, contentHeight);
    }

    /** Joins the model to the panel at each scale when its size or place changes. */
    void buildBounds(BlockPos master, AABB model) {
        // The farthest corner is half a width across and one height above the pivot.
        // The two axes stay perpendicular when the camera tilts.
        double radius = Math.hypot(this.width / 2.0, this.height);
        double x = master.getX() + this.anchorX;
        double y = master.getY() + this.anchorY;
        double z = master.getZ() + this.anchorZ;
        this.boxes[0] = model;
        for (int i = 1; i < boxScales.length; i++) {
            double scale = boxScales[i];
            double reach = radius * scale;
            this.boxes[i] = new AABB(Math.min(model.minX, x - reach), Math.min(model.minY, y),
                    Math.min(model.minZ, z - reach), Math.max(model.maxX, x + reach),
                    Math.max(model.maxY, y + this.height * scale), Math.max(model.maxZ, z + reach));
        }
    }

    /** Returns the smallest cached box that holds the panel at this frame's scale. */
    AABB bounds(BlockPos master, CameraRenderState camera, int rangeBlocks, boolean enabled,
            boolean assembled) {
        double distanceSqr = master.distToCenterSqr(camera.pos);
        if (!visible(distanceSqr, rangeBlocks, enabled, assembled)) {
            return this.boxes[0];
        }
        float scale = scale(master, camera, Math.sqrt(distanceSqr));
        int index = Arrays.binarySearch(boxScales, scale);
        return this.boxes[index >= 0 ? index : Math.min(-index - 1, this.boxes.length - 1)];
    }

    private @Nullable FormattedCharSequence taskLine(MachineBlockEntity machine, int task,
            TaskRow row, int percent) {
        return switch (row) {
            case HIDDEN -> null;
            case BAR, DONE -> Component.translatable(TASK_KEY, taskName(machine, task), percent)
                    .getVisualOrderText();
            case FAILED -> Component.translatable(TASK_FAILED_KEY, taskName(machine, task))
                    .getVisualOrderText();
        };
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
     * @param master         the machine's master cell
     * @param distanceBlocks the distance from the camera to the master cell's centre
     * @param rangeBlocks    the configured range of the panel
     */
    void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera,
            BlockPos master, double distanceBlocks, int rangeBlocks) {
        int alpha = ARGB.as8BitChannel(opacity(distanceBlocks, rangeBlocks));
        if (alpha == 0) {
            return;
        }
        float scale = scale(master, camera, distanceBlocks);
        if (scale <= 0) {
            return;
        }
        double toCameraX = camera.pos.x - master.getX() - this.anchorX;
        double toCameraY = camera.pos.y - master.getY() - this.anchorY;
        double toCameraZ = camera.pos.z - master.getZ() - this.anchorZ;
        double nearer = nearerShare(Math.sqrt(toCameraX * toCameraX + toCameraY * toCameraY
                + toCameraZ * toCameraZ));
        scale *= (float) (1 - nearer);
        this.panelColour = ARGB.white(alpha);
        poseStack.pushPose();
        poseStack.translate(this.anchorX + toCameraX * nearer, this.anchorY + toCameraY * nearer,
                this.anchorZ + toCameraZ * nearer);
        poseStack.mulPose(camera.orientation);
        // As vanilla's name tags: x to the right and y down, in panel pixels.
        poseStack.scale(scale, -scale, scale);
        poseStack.translate(-this.width / 2.0F, -this.height, 0.0F);
        collector.submitCustomGeometry(poseStack, this.frameType, this.frameDrawer);
        collector.submitCustomGeometry(poseStack, this.trackType, this.trackDrawer);
        collector.submitCustomGeometry(poseStack, this.fillType, this.fillDrawer);
        collector.submitCustomGeometry(poseStack, this.powered ? this.poweredType
                : this.unpoweredType, this.dotDrawer);
        int faultColour = ARGB.color(alpha, HoverInfoProvider.FAULT_COLOUR);
        for (int row = 0; row < this.rowCount; row++) {
            int task = this.rowTasks[row];
            submitLine(poseStack, collector, this.taskLines[task], INSET_PIXELS + row * ROW_PIXELS,
                    this.taskRows[task] == TaskRow.FAILED ? faultColour : this.panelColour);
        }
        if (this.issueLine != null) {
            submitLine(poseStack, collector, this.issueLine,
                    INSET_PIXELS + this.rowCount * ROW_PIXELS, faultColour);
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
     * Draws the bar track of each row, cut in three across its length so that its end columns keep
     * their width; the track is as tall as its source.
     */
    private void drawTracks(PoseStack.Pose pose, VertexConsumer consumer) {
        float capU = (float) MachineSprites.PANEL_BAR_TRACK_BORDER
                / MachineSprites.PANEL_BAR_TRACK_SOURCE_WIDTH;
        int cap = MachineSprites.PANEL_BAR_TRACK_BORDER;
        float z = -2 * LAYER_STEP;
        for (int row = 0; row < this.rowCount; row++) {
            float top = barTop(row);
            float bottom = top + MachineSprites.PANEL_BAR_HEIGHT;
            float right = TEXT_X + BAR_WIDTH_PIXELS;
            quad(consumer, pose, TEXT_X, top, TEXT_X + cap, bottom, 0.0F, 0.0F, capU, 1.0F, z);
            quad(consumer, pose, TEXT_X + cap, top, right - cap, bottom, capU, 0.0F, 1.0F - capU,
                    1.0F, z);
            quad(consumer, pose, right - cap, top, right, bottom, 1.0F - capU, 0.0F, 1.0F, 1.0F,
                    z);
        }
    }

    /** Draws each row's fill; the fill sprite is one colour, so a stretch looks like its tile. */
    private void drawFills(PoseStack.Pose pose, VertexConsumer consumer) {
        for (int row = 0; row < this.rowCount; row++) {
            int fill = this.fillPixels[this.rowTasks[row]];
            if (fill > 0) {
                float top = barTop(row);
                quad(consumer, pose, TEXT_X, top, TEXT_X + fill,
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

    private static float barTop(int row) {
        return INSET_PIXELS + row * ROW_PIXELS + BAR_OFFSET_PIXELS;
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
