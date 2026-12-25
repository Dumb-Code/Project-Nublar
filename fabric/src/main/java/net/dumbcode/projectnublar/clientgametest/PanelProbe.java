package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What a machine's renderer submits for its floating status panel in one frame, read through the
 * same render-state extraction and submission that the frame uses: the text lines, and the corners
 * of the frame, the bars and the bar fills in the pose of the master cell's corner. Client thread
 * only.
 */
final class PanelProbe extends SubmitNodeStorage {
    private static final RenderType FRAME = RenderTypes.text(MachineSprites.STATUS_PANEL_TEXTURE);
    private static final RenderType FILL = RenderTypes.text(MachineSprites.PANEL_BAR_FILL_TEXTURE);
    private static final RenderType TRACK =
            RenderTypes.text(MachineSprites.PANEL_BAR_TRACK_TEXTURE);
    private static final int TEXT_ORDER = 1;

    /** The rows of a line between which a small letter of the game's font lies. */
    private static final float LETTER_TOP = 2F;

    private static final float LETTER_BOTTOM = 7F;

    /** The ticks for which an issue line must stay as it is: about one second. */
    private static final int ISSUE_HOLD_TICKS = 20;

    /** The panel's text lines, in submit order. */
    final List<String> lines = new ArrayList<>();

    /** The frame's vertices. Empty when no panel is drawn. */
    final List<Vertex> frame = new ArrayList<>();

    /** One small letter for each text line, in the order of the lines. */
    final List<Letter> letters = new ArrayList<>();

    /** The vertices of the bars, with their empty part. */
    final List<Vertex> track = new ArrayList<>();

    /** The vertices of the bar fills. */
    final List<Vertex> fill = new ArrayList<>();

    private final List<RenderType> types = new ArrayList<>();
    private final SubmitNodeCollection textLayer = new PanelText();

    PanelProbe() {}

    /** Returns whether the renderer submitted geometry with this panel texture. */
    boolean has(Identifier texture) {
        return this.types.contains(RenderTypes.text(texture));
    }

    /** Extracts and submits the machine at the master as the frame does now. */
    static PanelProbe of(Minecraft client, BlockPos master) {
        BlockEntity entity = client.level.getBlockEntity(master);
        require(entity instanceof MachineBlockEntity, "No machine at " + master);
        var dispatcher = client.getBlockEntityRenderDispatcher();
        var state =
                dispatcher.tryExtractRenderState(
                        entity,
                        client.getDeltaTracker().getGameTimeDeltaPartialTick(false),
                        null,
                        true);
        PanelProbe probe = new PanelProbe();
        if (state != null) {
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), probe, camera);
        }
        return probe;
    }

    /** Returns true when a line equals the text. */
    boolean hasLine(String text) {
        return this.lines.contains(text);
    }

    /** Returns the lines that name a machine issue, such as "No input" or "No filter". */
    List<String> issueLines() {
        List<String> found = new ArrayList<>();
        for (MachineIssue issue : MachineIssue.values()) {
            String text = Component.translatable(issue.translationKey()).getString();
            if (this.lines.contains(text)) {
                found.add(text);
            }
        }
        return List.copyOf(found);
    }

    /**
     * Requires, on each of {@value #ISSUE_HOLD_TICKS} ticks, that the floating panel of the machine
     * at the master shows exactly these issue lines and that the server's issue mask is {@code
     * mask}: a line that comes and goes fails. GameTest thread only.
     *
     * @param input the player whose client and server are read
     * @param master the machine's master cell
     * @param issues the issue lines that the panel shows, in {@link MachineIssue} order
     * @param mask the server's issue mask, one bit per issue
     * @param picture the name of the case, for the failure message
     */
    static void requireIssuesHold(
            PlayerInput input, BlockPos master, List<String> issues, int mask, String picture) {
        for (int tick = 0; tick < ISSUE_HOLD_TICKS; tick++) {
            int server =
                    input.world
                            .getServer()
                            .computeOnServer(game ->
                                    ((MachineBlockEntity) game.overworld().getBlockEntity(master))
                                            .issueMask());
            require(
                    server == mask,
                    picture + ": the server's issue mask is " + server + ", not " + mask);
            String when = picture + ": at tick " + tick;
            input.context.runOnClient(client -> {
                PanelProbe panel = of(client, master);
                require(!panel.lines.isEmpty(), when + " the panel drew no text");
                require(
                        panel.issueLines().equals(issues),
                        when + " the panel reads " + panel.lines + ", not " + issues);
            });
            input.context.waitTick();
        }
    }

    /** Returns the frame's alpha, 0 to 255; 0 when no frame is drawn. */
    int frameAlpha() {
        int alpha = 0;
        for (Vertex vertex : this.frame) {
            alpha = Math.max(alpha, vertex.colour() >>> 24);
        }
        return alpha;
    }

    /** Returns the area that the bar fills cover, in the square units of the panel's pose. */
    double fillArea() {
        double area = 0;
        for (int quad = 0; quad + 3 < this.fill.size(); quad += 4) {
            Vec3 a = this.fill.get(quad).position();
            Vec3 b = this.fill.get(quad + 1).position();
            Vec3 d = this.fill.get(quad + 3).position();
            area += b.subtract(a).cross(d.subtract(a)).length();
        }
        return area;
    }

    @Override
    public void submitCustomGeometry(
            PoseStack pose, RenderType type, CustomGeometryRenderer renderer) {
        this.types.add(type);
        if (type.equals(FRAME)) {
            renderer.render(pose.last(), new Recorder(this.frame));
        } else if (type.equals(FILL)) {
            renderer.render(pose.last(), new Recorder(this.fill));
        } else if (type.equals(TRACK)) {
            renderer.render(pose.last(), new Recorder(this.track));
        }
    }

    @Override
    public SubmitNodeCollection order(int order) {
        // StatusDisplay submits to the collection above the frame, bypassing storage.submitText.
        return order == TEXT_ORDER ? this.textLayer : super.order(order);
    }

    private final class PanelText extends SubmitNodeCollection {
        @Override
        public void submitText(
                PoseStack pose,
                float x,
                float y,
                FormattedCharSequence text,
                boolean shadow,
                Font.DisplayMode mode,
                int light,
                int color,
                int background,
                int outlineColor) {
            lines.add(GuiProbe.string(text));
            Matrix4f place = pose.last().pose();
            letters.add(
                    new Letter(
                            new Vec3(place.transformPosition(x, y + LETTER_TOP, 0, new Vector3f())),
                            new Vec3(
                                    place.transformPosition(
                                            x, y + LETTER_BOTTOM, 0, new Vector3f()))));
        }
    }

    /**
     * The two ends of the height of a small letter such as "x".
     *
     * @param top its top in the pose of the master's corner
     * @param bottom its bottom in the same pose
     */
    record Letter(Vec3 top, Vec3 bottom) {}

    /**
     * One submitted vertex.
     *
     * @param position its place in the pose of the master's corner
     * @param colour its colour as {@code 0xAARRGGBB}
     */
    record Vertex(Vec3 position, int colour) {}

    /** Keeps each vertex's place and colour. */
    private static final class Recorder implements VertexConsumer {
        private final List<Vertex> vertices;
        private Vec3 position = Vec3.ZERO;

        Recorder(List<Vertex> vertices) {
            this.vertices = vertices;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.position = new Vec3(x, y, z);
            this.vertices.add(new Vertex(this.position, 0));
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return setColor((alpha << 24) | (red << 16) | (green << 8) | blue);
        }

        @Override
        public VertexConsumer setColor(int colour) {
            this.vertices.set(this.vertices.size() - 1, new Vertex(this.position, colour));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
