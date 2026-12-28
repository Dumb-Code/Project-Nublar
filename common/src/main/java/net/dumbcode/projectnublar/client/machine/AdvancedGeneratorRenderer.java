package net.dumbcode.projectnublar.client.machine;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Bolt;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Reading;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Advanced Generator's model, mechanical parts and live displays. Client render thread only.
 */
public final class AdvancedGeneratorRenderer
        extends GeoBlockRenderer<AdvancedGeneratorBlockEntity, BlockEntityRenderState>
        implements PartGhostRenderer<AdvancedGeneratorBlockEntity> {
    private static final Identifier MODEL = Constants.modLoc("block/advanced_generator");
    private static final Identifier LIT = Constants.modLoc("textures/block/advanced_generator.png");
    private static final Identifier DARK =
            Constants.modLoc("textures/block/advanced_generator_dark.png");
    private static final Identifier GLOW =
            Constants.modLoc("textures/block/advanced_generator_glow.png");
    private static final Identifier DYE_MASK =
            Constants.modLoc("textures/block/advanced_generator_dye_mask.png");
    private static final Identifier LIME_LAMPS =
            Constants.modLoc("textures/block/advanced_generator_shade_lime.png");
    private static final Identifier LIME_GLOW =
            Constants.modLoc("textures/block/advanced_generator_shade_lime_glow.png");
    private static final DataTicket<Identifier> TEXTURE =
            DataTicket.create("projectnublar_advanced_generator_texture", Identifier.class);
    private static final DataTicket<MachineDye> DYE =
            DataTicket.create("projectnublar_advanced_generator_dye", MachineDye.class);
    private static final DataTicket<View> VIEW =
            DataTicket.create("projectnublar_advanced_generator_view", View.class);

    /** The look of a frame that draws only a ghost. */
    private static final DataTicket<Ghost> GHOST =
            DataTicket.create("projectnublar_advanced_generator_ghost", Ghost.class);

    private static final int HULL_ORDER = 1;
    private static final int LAMP_ORDER = 2;
    private static final int GLOW_ORDER = 3;
    private static final int LAMP_GLOW_ORDER = 4;
    private static final int CRACK_ORDER = LAMP_GLOW_ORDER + 1;
    private static final int GHOST_ORDER = CRACK_ORDER + 1;
    private static final int WHITE = 0xFFFFFFFF;
    private static final double CENTRE_X = 0.5;
    private static final double CENTRE_Z = -1.5;
    private static final double BOX_MARGIN = 0.5;

    private final RenderType hull = RenderTypes.entityCutout(DYE_MASK);
    private final RenderType limeLamps = RenderTypes.entityCutout(LIME_LAMPS);
    private final RenderType glow = RenderTypes.entityTranslucentEmissive(GLOW);
    private final RenderType limeGlow = RenderTypes.entityTranslucentEmissive(LIME_GLOW);
    private final MiningCracks cracks = MiningCracks.forGenerator();

    /** The dye passes of the core that submits its layers now. */
    private final DyePasses dyes = new DyePasses();

    private final Map<AdvancedGeneratorBlockEntity, View> views = new WeakHashMap<>();
    private final Set<BakedGeoModel> warnedModels = Collections.newSetFromMap(new WeakHashMap<>());

    /** Creates the renderer shared by all Advanced Generator cores. */
    public AdvancedGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new Model());
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<BlockEntityRenderState> pass) {
        super.adjustRenderPose(pass);
        pass.poseStack().translate(CENTRE_X, 0, CENTRE_Z);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public boolean shouldRender(AdvancedGeneratorBlockEntity generator, Vec3 cameraPosition) {
        return Minecraft.getInstance()
                .gameRenderer
                .mainCamera()
                .getCullFrustum()
                .isVisible(getRenderBoundingBox(generator));
    }

    /** Returns the padded footprint for NeoForge's culling test and our test on both loaders. */
    public AABB getRenderBoundingBox(AdvancedGeneratorBlockEntity generator) {
        return view(generator).box;
    }

    static AABB renderBox(BlockPos core, Direction facing) {
        return AdvancedGeneratorCells.footprint(core, facing).inflate(BOX_MARGIN);
    }

    private View view(AdvancedGeneratorBlockEntity generator) {
        Direction facing = generator.getBlockState().getValue(AdvancedGeneratorBlock.FACING);
        View view = views.get(generator);
        if (view == null) {
            view = new View(generator.getBlockPos(), facing);
            views.put(generator, view);
        } else if (view.facing != facing) {
            view.facing = facing;
            view.box = renderBox(generator.getBlockPos(), facing);
        }
        return view;
    }

    @Override
    public void addRenderData(
            AdvancedGeneratorBlockEntity generator,
            @Nullable Void relatedObject,
            BlockEntityRenderState state,
            float partialTick) {
        View view = view(generator);
        view.parts = generator.getBlockState().getValue(AdvancedGeneratorBlock.PARTS);
        generator.read(view.reading, partialTick);
        state.addGeckolibData(DYE, generator.dye());
        state.addGeckolibData(TEXTURE, lit(view.parts, view.reading) ? LIT : DARK);
        Level level = generator.getLevel();
        if (level instanceof ClientLevel client) {
            int stage =
                    cracks.stage(
                            client.destructionProgress(),
                            generator.getBlockPos(),
                            view.facing,
                            MiningCracks.Model.GECKOLIB);
            if (stage >= 0) {
                state.addGeckolibData(MiningCracks.STAGE, ModelBakery.DESTROY_TYPES.get(stage));
            }
        }
        if (level instanceof BlockAndTintGetter blocks) {
            double now = ClientClock.now(level, partialTick);
            view.seconds = now / SharedConstants.TICKS_PER_SECOND;
            view.draws.lighting.sample(
                    blocks, generator.getBlockPos(), generator.getBlockState(), now);
            state.addGeckolibData(VIEW, view);
        }
    }

    @Override
    public void submitRenderTasks(
            RenderPassInfo<BlockEntityRenderState> pass,
            OrderedSubmitNodeCollector tasks,
            @Nullable RenderType renderType) {
        if (pass.getGeckolibData(GHOST) != null) {
            return;
        }
        View view = pass.getGeckolibData(VIEW);
        if (renderType == null || view == null || pass.model().isMissingno()) {
            super.submitRenderTasks(pass, tasks, renderType);
            return;
        }
        view.draws.submit(pass, tasks, renderType, pass.renderColor());
    }

    @Override
    public void adjustModelBonesForRender(
            RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        View view = pass.getGeckolibData(VIEW);
        if (view == null || pass.model().isMissingno()) {
            return;
        }
        // Even snapshots.get(GeoBone) falls back to a name lookup and a new snapshot.
        Pose pose = view.pose;
        if (pose == null || pose.model != pass.model()) {
            pose = newPose(pass.model());
            view.pose = pose;
            view.draws.bind(pose.snapshots, partBones(pass.model()));
            view.draws.lighting.keepLightWhileTurned(
                    pose.pump == null ? null : pose.pump.getBone());
        }
        pose.update(view.reading, view.seconds, view.parts);
        Ghost ghost = pass.getGeckolibData(GHOST);
        if (ghost != null) {
            pose.hideParts(ghost.standing());
        }
    }

    /** Draws only the parts, at rest. An unfinished generator is dark, and so is its ghost. */
    @Override
    public void submitPartGhost(
            AdvancedGeneratorBlockEntity build,
            Ghost ghost,
            PoseStack poses,
            SubmitNodeCollector tasks,
            CameraRenderState camera) {
        BlockEntityRenderState state = createRenderState();
        extractRenderState(build, state, 0, camera.pos, null);
        state.addGeckolibData(GHOST, ghost);
        submit(state, poses, tasks, camera);
    }

    static boolean lit(int parts, Reading reading) {
        return parts == AdvancedGeneratorParts.FULL_MASK
                && AdvancedGeneratorDisplay.powered(reading);
    }

    // A named door or fitting can belong to a different item from its parent.
    static int partOf(GeoBone bone) {
        return switch (bone.name()) {
            case "chassis" -> AdvancedGeneratorParts.CHASSIS;
            case "body",
                    "housing_skirt",
                    "power_port_left",
                    "power_port_right",
                    "light_marker_left",
                    "light_marker_right" ->
                    AdvancedGeneratorParts.HOUSING;
            case "door_left_front", "door_right_front" -> AdvancedGeneratorParts.POWER_RACK;
            case "door_left_rear", "door_right_rear" -> AdvancedGeneratorParts.BREAKER_UNIT;
            case "door_rear" -> AdvancedGeneratorParts.CONTROL_CONSOLE;
            default -> {
                GeoBone parent = bone.parent();
                yield parent == null ? AdvancedGeneratorParts.CHASSIS : partOf(parent);
            }
        };
    }

    static PartBones partBones(BakedGeoModel model) {
        return new PartBones(model, AdvancedGeneratorRenderer::partOf);
    }

    Pose newPose(BakedGeoModel model) {
        Pose pose = new Pose(model);
        if (!pose.missing.isEmpty() && warnedModels.add(model)) {
            Constants.LOG.warn(
                    "Model {} is missing Advanced Generator bones {}", MODEL, pose.missing);
        }
        return pose;
    }

    @Override
    public void applyRenderLayers(
            RenderPassInfo<BlockEntityRenderState> pass, SubmitNodeCollector tasks) {
        super.applyRenderLayers(pass, tasks);
        View view = pass.getGeckolibData(VIEW);
        if (view == null || !pass.willRender() || pass.model().isMissingno()) {
            return;
        }
        Ghost ghost = pass.getGeckolibData(GHOST);
        if (ghost != null) {
            RenderType seeThrough = RenderTypes.entityTranslucent(ghost.tint().apply(DARK));
            view.draws.submit(pass, tasks.order(GHOST_ORDER), seeThrough, ghost.colour());
            return;
        }

        submitLayers(
                pass,
                tasks,
                view.draws,
                pass.getOrDefaultGeckolibData(DYE, MachineDye.NONE),
                view.parts,
                LIT.equals(pass.getGeckolibData(TEXTURE)));
        RenderType stage = pass.getGeckolibData(MiningCracks.STAGE);
        if (stage != null) {
            view.draws.submit(
                    pass, tasks.order(CRACK_ORDER), stage, WHITE, pass.getPreRenderMatrixPose());
        }
    }

    /** Every part has paint, so the mask draws once for each dye among the placed parts. */
    void submitLayers(
            RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks,
            PosedDraw.Pool draws,
            MachineDye dye,
            int placed,
            boolean lit) {
        dyes.select(dye, placed);
        for (int i = 0; i < dyes.count(); i++) {
            int tint = MachineDyeTint.bodyTint(dyes.colour(i), false, 1.0F);
            draws.submitParts(pass, tasks.order(HULL_ORDER), hull, tint, dyes.parts(i));
        }
        // The lamps of the two power ports are on the Housing.
        boolean lime = dye.body(AdvancedGeneratorParts.HOUSING) == DyeColor.LIME;
        if (lime) {
            draws.submit(pass, tasks.order(LAMP_ORDER), limeLamps, WHITE);
        }
        if (lit) {
            draws.submit(pass, tasks.order(GLOW_ORDER), glow, WHITE);
            if (lime) {
                draws.submit(pass, tasks.order(LAMP_GLOW_ORDER), limeGlow, WHITE);
            }
        }
    }

    /** The core owns no client data. Its weak map entry lives through the last queued draw. */
    private static final class View {
        private final Reading reading = new Reading();
        private final PosedDraw.Pool draws =
                new PosedDraw.Pool(new BlockFaceLighting(Services.PLATFORM::blendsSlopedFaceShade));
        private Direction facing;
        private int parts;
        private AABB box;
        private double seconds;
        private @Nullable Pose pose;

        View(BlockPos core, Direction facing) {
            this.facing = facing;
            this.box = renderBox(core, facing);
        }
    }

    /** Resolves a view's bones at setup. Only present bones take part in a deferred draw. */
    private static final class Binding {
        private static final int SEGMENTS = 7;
        private final Map<String, BoneSnapshot> byName = new HashMap<>();
        private final List<String> missing = new ArrayList<>();

        Binding(BakedGeoModel model) {
            model.boneLookup()
                    .get()
                    .forEach((name, bone) -> byName.put(name, BoneSnapshot.create(bone)));
        }

        private @Nullable BoneSnapshot bone(String name) {
            BoneSnapshot found = byName.get(name);
            if (found == null) {
                missing.add(name);
            }
            return found;
        }

        private @Nullable BoneSnapshot raised(String name, float z) {
            BoneSnapshot snapshot = bone(name);
            return snapshot == null ? null : snapshot.setTranslateZ(z);
        }

        private BoneSnapshot[] digit(String prefix) {
            BoneSnapshot[] segments = new BoneSnapshot[SEGMENTS];
            for (int i = 0; i < segments.length; i++) {
                segments[i] = bone(prefix + (char) ('a' + i));
            }
            return segments;
        }
    }

    /** One generator's reusable pose for one baked model. */
    static final class Pose {
        private static final int DRAWERS = 7;
        private final BakedGeoModel model;
        final List<BoneSnapshot> snapshots;
        final List<String> missing;
        private final int[] requiredParts;
        private int lastParts = AdvancedGeneratorParts.FULL_MASK;
        private final @Nullable BoneSnapshot screen;
        private final Display stored;
        private final Display output;
        private final Display fuel;
        private final @Nullable BoneSnapshot outputDigits;
        private final @Nullable BoneSnapshot overloadMeter;
        private final @Nullable BoneSnapshot boltOn;
        private final @Nullable BoneSnapshot boltPulse;
        private final @Nullable BoneSnapshot boltOff;
        private final @Nullable BoneSnapshot boltOverload;
        private final BoneSnapshot[] drawers = new BoneSnapshot[DRAWERS];
        private final BoneSnapshot[] lights;
        private final BoneSnapshot[] tailAndMarker;
        private final BoneSnapshot[] ports;
        private final @Nullable BoneSnapshot harness;
        private final @Nullable BoneSnapshot charged;
        private final @Nullable BoneSnapshot closed;
        private final @Nullable BoneSnapshot close;
        private final @Nullable BoneSnapshot open;
        private final @Nullable BoneSnapshot pump;
        private final @Nullable BoneSnapshot body;
        private final BoneSnapshot[] doors;

        private Pose(BakedGeoModel model) {
            this.model = model;
            Binding binding = new Binding(model);
            screen = binding.bone("screen_content");
            stored = new Display(binding, "stored");
            output = new Display(binding, "output");
            fuel = new Display(binding, "fuel");
            outputDigits = binding.bone("digits_output");
            overloadMeter =
                    binding.raised(
                            "meter_output_overload", AdvancedGeneratorDisplay.OVERLOAD_METER_Z);
            boltOn = binding.bone("screen_bolt_on");
            boltPulse = binding.raised("screen_bolt_pulse", AdvancedGeneratorDisplay.BOLT_Z);
            boltOff = binding.raised("screen_bolt_off", AdvancedGeneratorDisplay.BOLT_Z);
            boltOverload = binding.raised("screen_bolt_overload", AdvancedGeneratorDisplay.BOLT_Z);
            for (int i = 0; i < drawers.length; i++) {
                drawers[i] = binding.bone("sector_" + (i + 1));
            }
            lights = headAndStatusLights(binding);
            tailAndMarker =
                    new BoneSnapshot[] {
                        binding.bone("light_tail_left_bottom"),
                        binding.bone("light_tail_left_top"),
                        binding.bone("light_tail_right_bottom"),
                        binding.bone("light_tail_right_top"),
                        binding.bone("light_marker_left"),
                        binding.bone("light_marker_right")
                    };
            ports =
                    new BoneSnapshot[] {
                        binding.bone("light_port_left"), binding.bone("light_port_right")
                    };
            harness = binding.bone("light_harness");
            charged = binding.bone("flag_charged");
            closed = binding.bone("flag_closed");
            close = binding.bone("button_close");
            open = binding.bone("button_open");
            pump = binding.bone("breaker_pump");
            body = binding.bone("body");
            doors =
                    new BoneSnapshot[] {
                        binding.bone("door_left_front"),
                        binding.bone("door_left_rear"),
                        binding.bone("door_right_front"),
                        binding.bone("door_right_rear")
                    };
            missing = List.copyOf(binding.missing);
            snapshots = List.copyOf(binding.byName.values());
            requiredParts = new int[snapshots.size()];
            for (int i = 0; i < snapshots.size(); i++) {
                GeoBone bone = snapshots.get(i).getBone();
                requiredParts[i] =
                        needsAllParts(bone) ? AdvancedGeneratorParts.FULL_MASK : 1 << partOf(bone);
            }
        }

        // The rear door and the drawer fronts stay in place when the readouts go dark.
        private static boolean needsAllParts(GeoBone bone) {
            for (GeoBone node = bone; node != null; node = node.parent()) {
                String name = node.name();
                if (name.equals("screen_content")
                        || name.startsWith("light_")
                        || name.startsWith("sector_")
                        || name.startsWith("flag_")) {
                    return true;
                }
            }
            return false;
        }

        private static BoneSnapshot[] headAndStatusLights(Binding binding) {
            return new BoneSnapshot[] {
                binding.bone("light_head_left"),
                binding.bone("light_head_right"),
                binding.bone("light_status_left_front"),
                binding.bone("light_status_left_rear"),
                binding.bone("light_status_right_front"),
                binding.bone("light_status_right_rear"),
                binding.bone("light_status_rear"),
                binding.bone("light_status_roof")
            };
        }

        void update(Reading reading, double seconds, int parts) {
            if (parts != lastParts) {
                // Release the previous filter before the normal display rules set this pose.
                for (int i = 0; i < snapshots.size(); i++) {
                    show(snapshots.get(i), true);
                }
                lastParts = parts;
            }
            show(screen, AdvancedGeneratorDisplay.screenShown(reading));
            stored.set(
                    AdvancedGeneratorDisplay.storedShown(reading),
                    AdvancedGeneratorDisplay.storedNumber(reading),
                    AdvancedGeneratorDisplay.storedMeter(reading));
            output.set(
                    AdvancedGeneratorDisplay.outputShown(reading),
                    AdvancedGeneratorDisplay.outputNumber(reading),
                    AdvancedGeneratorDisplay.outputMeter(reading));
            fuel.set(
                    AdvancedGeneratorDisplay.fuelShown(reading),
                    AdvancedGeneratorDisplay.fuelNumber(reading),
                    AdvancedGeneratorDisplay.fuelMeter(reading));
            show(outputDigits, AdvancedGeneratorDisplay.outputDigitsShown(reading));
            show(overloadMeter, AdvancedGeneratorDisplay.overloadMeterShown(reading));

            Bolt bolt = AdvancedGeneratorDisplay.bolt(reading);
            show(boltOn, bolt == Bolt.ON);
            show(boltPulse, bolt == Bolt.ON_PULSE);
            show(boltOff, bolt == Bolt.OFF);
            show(boltOverload, bolt == Bolt.OVERLOAD);

            for (int i = 0; i < drawers.length; i++) {
                show(drawers[i], AdvancedGeneratorDisplay.drawerShown(reading, i + 1));
            }
            showAll(lights, AdvancedGeneratorDisplay.lightsShown(reading));
            showAll(tailAndMarker, AdvancedGeneratorDisplay.tailAndMarkerShown(reading));
            showAll(ports, AdvancedGeneratorDisplay.portLampsShown(reading));
            show(harness, AdvancedGeneratorDisplay.harnessShown(reading));
            moveParts(reading, seconds);
            if (parts != AdvancedGeneratorParts.FULL_MASK) {
                // Filter last. A lamp or a drawer update can otherwise show a missing part.
                for (int i = 0; i < requiredParts.length; i++) {
                    if ((parts & requiredParts[i]) != requiredParts[i]) {
                        snapshots.get(i).skipRender(true);
                    }
                }
            }
        }

        /** Hides the bones of some parts and leaves the bones below them that have other parts. */
        void hideParts(int parts) {
            for (int i = 0; i < snapshots.size(); i++) {
                if ((parts & 1 << partOf(snapshots.get(i).getBone())) != 0) {
                    snapshots.get(i).skipRender(true);
                }
            }
        }

        private void moveParts(Reading reading, double seconds) {
            show(charged, AdvancedGeneratorDisplay.chargedFlagShown(reading));
            show(closed, AdvancedGeneratorDisplay.closedFlagShown(reading));
            press(close, AdvancedGeneratorDisplay.closePressed(reading));
            press(open, AdvancedGeneratorDisplay.openPressed(reading));
            if (pump != null) {
                pump.setRotZ((float) Math.toRadians(AdvancedGeneratorDisplay.pumpDegrees(reading)));
            }

            float x =
                    (float)
                            Math.toRadians(
                                    AdvancedGeneratorDisplay.shakeXDegrees(reading, seconds));
            float z =
                    (float)
                            Math.toRadians(
                                    AdvancedGeneratorDisplay.shakeZDegrees(reading, seconds));
            float lift = AdvancedGeneratorDisplay.doorLiftPixels(reading, seconds);
            if (body != null) {
                body.setRotation(x, 0, z);
            }
            for (BoneSnapshot door : doors) {
                if (door != null) {
                    door.setRotation(x, 0, z).setTranslateY(lift);
                }
            }
        }

        private static void press(@Nullable BoneSnapshot button, boolean pressed) {
            if (button != null) {
                button.setTranslateX(pressed ? AdvancedGeneratorDisplay.BUTTON_PRESS_X : 0);
            }
        }

        private static void showAll(BoneSnapshot[] group, boolean visible) {
            for (BoneSnapshot bone : group) {
                show(bone, visible);
            }
        }
    }

    private static void show(@Nullable BoneSnapshot bone, boolean visible) {
        if (bone != null) {
            bone.skipRender(!visible).skipChildrenRender(!visible);
        }
    }

    private static final class Display {
        private final @Nullable BoneSnapshot parent;
        private final @Nullable BoneSnapshot meter;
        private final BoneSnapshot[] tens;
        private final BoneSnapshot[] ones;

        Display(Binding binding, String kind) {
            parent = binding.bone("display_" + kind);
            meter = binding.bone("meter_" + kind);
            tens = binding.digit("digit_" + kind + "_tens_");
            ones = binding.digit("digit_" + kind + "_ones_");
        }

        void set(boolean visible, int number, float scale) {
            show(parent, visible);
            show(meter, scale > 0);
            // PoseStack divides by the scale even when the cube will be skipped.
            if (meter != null) {
                meter.setScaleY(scale > 0 ? scale : 1);
            }
            // A negative glyph represents a dash in both positions.
            setDigit(tens, number < 0 ? number : number / 10);
            setDigit(ones, number % 10);
        }

        private static void setDigit(BoneSnapshot[] segments, int glyph) {
            for (int i = 0; i < segments.length; i++) {
                show(segments[i], AdvancedGeneratorDisplay.segmentShown(glyph, (char) ('a' + i)));
            }
        }
    }

    private static final class Model extends GeoModel<AdvancedGeneratorBlockEntity> {
        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return MODEL;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return state.getOrDefaultGeckolibData(TEXTURE, DARK);
        }

        @Override
        public Identifier getAnimationResource(AdvancedGeneratorBlockEntity generator) {
            // Required by GeoModel. The core has no controller, so this id is never loaded.
            return MODEL;
        }
    }
}
