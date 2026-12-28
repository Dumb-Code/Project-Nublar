package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The live instruments on the painted dashboard: needles, numbers, the letter of the gear and small
 * lamps. The local driver sees them through his own eyes. {@link Dashboard} says what they show and
 * {@link DashFace} where they stand; they have the light of the dashboard.
 *
 * <p>Client render thread only.
 */
final class SpeedNeedleLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    /** A needle points this far to the left of the top at 0, and to the right at its end. */
    private static final double END_DEGREES = 90.0;

    /** The end of the dial for the rounds per minute. */
    private static final double MOST_RPM = 3000.0;

    /** The faces lie this far in front of the paint, in blocks, so the two never flicker. */
    private static final float ABOVE_PAINT = 0.005F;

    /** The middle of a page pixel. */
    private static final float HALF = 0.5F;

    /** The bar under a lit lamp, from the top of its picture. */
    private static final int BAR_TOP = 8;

    private static final int BAR_WIDTH = 9;

    private final VehicleKind kind;
    private final Font font;

    // Only the local driver sees instruments, and he has one car.
    private final Dashboard.Car car = new Dashboard.Car();
    private final Dashboard dashboard = new Dashboard();
    private final List<List<Face>> facesOfVariation = new ArrayList<>();

    /**
     * Makes the layer.
     *
     * @param renderer the renderer of the vehicle
     * @param kind the kind of vehicle
     * @param font the font of the game
     */
    SpeedNeedleLayer(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer,
            VehicleKind kind,
            Font font) {
        super(renderer);
        this.kind = kind;
        this.font = font;
        for (int variation = 1; variation <= kind.spec().variationCount(); variation++) {
            facesOfVariation.add(DashFace.of(kind, variation).stream().map(Face::new).toList());
        }
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        if (seenByDriver(vehicle)) {
            car.read(vehicle, partialTick);
            state.addGeckolibData(VehicleRenderKeys.DASHBOARD, Dashboard.of(car, dashboard));
        }
    }

    private static boolean seenByDriver(VehicleEntity vehicle) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        return player != null
                && player.getVehicle() == vehicle
                && seenByDriver(
                        vehicle.seatOf(player),
                        minecraft.options.getCameraType(),
                        player == minecraft.getCameraEntity());
    }

    /**
     * Returns whether a rider sees the dashboard as its driver.
     *
     * @param seat his seat; 0 is the driver's
     * @param camera the view that he has chosen
     * @param ownEyes whether he sees through his own eyes and not through those of another creature
     */
    static boolean seenByDriver(int seat, CameraType camera, boolean ownEyes) {
        return seat == 0 && camera.isFirstPerson() && ownEyes;
    }

    /**
     * Returns where a needle points, in degrees to the right of the top of its gauge.
     *
     * @param share its place, 0 to 1
     */
    static double needleDegrees(double share) {
        return (2.0 * share - 1.0) * END_DEGREES;
    }

    @Override
    public void addPerBoneRender(
            RenderPassInfo<EntityRenderState> pass,
            BiConsumer<GeoBone, PerBoneRender<EntityRenderState>> consumer) {
        if (pass.getGeckolibData(VehicleRenderKeys.DASHBOARD) == null) {
            return;
        }
        int variation = pass.getGeckolibData(VehicleRenderKeys.VARIATION);
        List<Face> faces = facesOfVariation.get(variation - 1);
        for (int i = 0; i < faces.size(); i++) {
            Face face = faces.get(i);
            // The model's own getBone makes an Optional.
            GeoBone bone = pass.model().boneLookup().get().get(face.place.bone());
            if (bone != null) {
                consumer.accept(bone, face);
            }
        }
    }

    /** The instruments of one face, in page pixels with y down. */
    private final class Face
            implements PerBoneRender<EntityRenderState>,
                    SubmitNodeCollector.CustomGeometryRenderer {
        private final DashFace place;
        private final Quaternionf turn;
        private final List<Dial> dials;
        private final List<Label> labels;
        private final Quads quads = new Quads();

        // Of this frame.
        private Dashboard shown = dashboard;
        private int light;

        Face(DashFace place) {
            this.place = place;
            // The far end of a lying face is the top of its page.
            turn = Axis.XP.rotationDegrees(place.isLying() ? -90.0F : 0.0F);
            dials = place.gauges().stream().map(gauge -> new Dial(gauge, place.colours())).toList();
            labels = place.texts().stream().map(text -> new Label(text, font)).toList();
        }

        /**
         * Hands the instruments on. The pose stands at the pivot of the bone, with x to the right
         * of the driver, y up and z toward him.
         */
        @Override
        public void submitRenderTask(
                RenderPassInfo<EntityRenderState> pass, GeoBone bone, SubmitNodeCollector tasks) {
            shown = pass.getGeckolibData(VehicleRenderKeys.DASHBOARD);
            light = pass.packedLight();

            // The pose counts blocks of the model file, and a face has its size in the game.
            float toGame = 1.0F / (float) kind.spec().scale();
            PoseStack poses = pass.poseStack();
            poses.scale(toGame, toGame, toGame);
            poses.translate(place.right(), place.up(), place.back());
            poses.mulPose(turn);
            poses.translate(0.0F, 0.0F, ABOVE_PAINT);
            poses.scale(place.pixel(), -place.pixel() * place.stretch(), place.pixel());
            tasks.submitCustomGeometry(poses, RenderTypes.textBackground(), this);
            for (int i = 0; i < labels.size(); i++) {
                labels.get(i).submit(shown, poses, tasks, light);
            }
        }

        /** Draws all but the texts. */
        @Override
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            quads.begin(pose, buffer, light);
            for (int i = 0; i < dials.size(); i++) {
                dials.get(i).draw(shown, quads);
            }
            for (int i = 0; i < place.lamps().size(); i++) {
                drawLamp(place.lamps().get(i));
            }
        }

        /** Draws the picture of a lamp over its shadow, and a bar under a lit one. */
        private void drawLamp(DashFace.Lamp lamp) {
            DashFace.Colours colours = place.colours();
            boolean isLit = lamp.sign().isLit(shown);
            int colour = isLit ? lamp.sign().litColour(colours) : colours.off();
            List<DashFace.Run> runs = lamp.sign().runs();
            for (int i = 0; i < runs.size(); i++) {
                DashFace.Run run = runs.get(i);
                float left = lamp.x() + run.left();
                float right = lamp.x() + run.right();
                float top = lamp.y() + run.row();
                quads.box(
                        left + 1,
                        top + 1,
                        right + 1,
                        top + 2,
                        Quads.SHADOW,
                        isLit ? DashFace.INK : colours.offShade());
                quads.box(left, top, right, top + 1, Quads.MARK, colour);
            }
            if (isLit) {
                float top = lamp.y() + BAR_TOP;
                quads.box(lamp.x() + 1, top, lamp.x() + 1 + BAR_WIDTH, top + 1, Quads.MARK, colour);
            }
        }
    }

    /** A half circle with its marks and its needle. */
    private static final class Dial {
        /** The first, the middle and the last mark are this long, the others 2 pixels. */
        private static final int LONG_MARK = 4;

        private static final int SHORT_MARK = 2;

        /** The needle ends this far inside the outer end of the marks. */
        private static final int NEEDLE_GAP = 3;

        private final DashFace.Gauge gauge;
        private final DashFace.Colours colours;

        // The way to each mark from the middle: to the right, and down.
        private final float[] markRight;
        private final float[] markDown;

        Dial(DashFace.Gauge gauge, DashFace.Colours colours) {
            this.gauge = gauge;
            this.colours = colours;
            markRight = new float[gauge.steps() + 1];
            markDown = new float[gauge.steps() + 1];
            for (int i = 0; i <= gauge.steps(); i++) {
                double angle = Math.toRadians(needleDegrees((double) i / gauge.steps()));
                markRight[i] = (float) Math.sin(angle);
                markDown[i] = (float) -Math.cos(angle);
            }
        }

        void draw(Dashboard shown, Quads quads) {
            float x = gauge.x() + HALF;
            float end = gauge.radius() + HALF;
            for (int i = 0; i < markRight.length; i++) {
                int length = i % (gauge.steps() / 2) == 0 ? LONG_MARK : SHORT_MARK;
                float start = gauge.radius() - length - HALF;
                int colour = i == gauge.steps() ? colours.accent() : DashFace.WHITE;
                quads.way(markRight[i], markDown[i]);
                quads.strip(x + 1, HALF + 1, start, end, HALF, Quads.SHADOW, DashFace.INK);
                quads.strip(x, HALF, start, end, HALF, Quads.MARK, colour);
            }

            double share =
                    gauge.shows() == DashFace.Shows.RPM ? shown.rpm / MOST_RPM : shown.speedShare;
            double angle = Math.toRadians(needleDegrees(share));
            float tip = end - NEEDLE_GAP;
            quads.way((float) Math.sin(angle), (float) -Math.cos(angle));
            quads.strip(x + HALF, HALF + HALF, 0.0F, tip, 1.0F, Quads.NEEDLE_INK, DashFace.INK);
            quads.strip(x, HALF, 0.0F, tip, HALF, Quads.NEEDLE, colours.needle());

            // The hub: a round spot 5 pixels wide, and a cross of 3 pixels on it.
            int left = gauge.x();
            quads.box(left - 1, -2, left + 2, 3, Quads.HUB_INK, DashFace.INK);
            quads.box(left - 2, -1, left + 3, 2, Quads.HUB_INK, DashFace.INK);
            quads.box(left - 1, 0, left + 2, 1, Quads.HUB, colours.lip());
            quads.box(left, -1, left + 1, 2, Quads.HUB, colours.lip());
        }
    }

    /** One text. It is written and measured anew only when its value changes. */
    private static final class Label {
        private final DashFace.Text text;
        private final Font font;
        private int number = -1;
        private String content = "";
        private FormattedCharSequence written = FormattedCharSequence.EMPTY;
        private int left;

        Label(DashFace.Text text, Font font) {
            this.text = text;
            this.font = font;
        }

        void submit(Dashboard shown, PoseStack poses, SubmitNodeCollector tasks, int light) {
            switch (text.shows()) {
                case SPEED -> write(shown.speed);
                case TOP_SPEED -> write(shown.topSpeed);
                case RPM -> write(shown.rpm);
                case GEAR -> write(shown.gear.letter());
                case PRINT -> write(text.print());
            }
            poses.pushPose();
            poses.translate(left, text.y(), 0.0F);
            poses.scale(text.size(), text.size(), 1.0F);
            tasks.submitText(
                    poses,
                    0.0F,
                    0.0F,
                    written,
                    true,
                    Font.DisplayMode.NORMAL,
                    light,
                    text.colour(),
                    0,
                    0);
            poses.popPose();
        }

        private void write(int value) {
            if (value != number) {
                number = value;
                write(Integer.toString(value));
            }
        }

        private void write(String value) {
            if (value.equals(content)) {
                return;
            }
            content = value;
            written = FormattedCharSequence.forward(value, Style.EMPTY.withBold(text.isBold()));
            // The width in the font ends with the gap after the last sign, one pixel wide.
            int width = font.width(written) - 1;
            left = text.x() - width * text.size() / 2;
        }
    }

    /** Writes flat pieces with their front to the driver. */
    private static final class Quads {
        // The way of each piece toward the driver, in page pixels: a later one covers the others.
        static final float SHADOW = 0.0F;
        static final float MARK = 0.2F;
        static final float NEEDLE_INK = 0.4F;
        static final float NEEDLE = 0.6F;
        static final float HUB_INK = 0.8F;
        static final float HUB = 1.0F;

        private PoseStack.@Nullable Pose pose;
        private @Nullable VertexConsumer buffer;
        private int light;
        private float wayX;
        private float wayY;

        void begin(PoseStack.Pose pose, VertexConsumer buffer, int light) {
            this.pose = pose;
            this.buffer = buffer;
            this.light = light;
        }

        void box(float left, float top, float right, float bottom, float z, int colour) {
            corner(left, top, z, colour);
            corner(left, bottom, z, colour);
            corner(right, bottom, z, colour);
            corner(right, top, z, colour);
        }

        /** Sets the way of the next strips: a step of length 1, to the right and down. */
        void way(float right, float down) {
            wayX = right;
            wayY = down;
        }

        /** Writes a strip along the way, from one distance of a point to another. */
        void strip(float x, float y, float from, float to, float halfWidth, float z, int colour) {
            float sideX = -wayY * halfWidth;
            float sideY = wayX * halfWidth;
            corner(x + wayX * to - sideX, y + wayY * to - sideY, z, colour);
            corner(x + wayX * from - sideX, y + wayY * from - sideY, z, colour);
            corner(x + wayX * from + sideX, y + wayY * from + sideY, z, colour);
            corner(x + wayX * to + sideX, y + wayY * to + sideY, z, colour);
        }

        private void corner(float x, float y, float z, int colour) {
            buffer.addVertex(pose, x, y, z).setColor(colour).setLight(light);
        }
    }
}
