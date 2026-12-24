package net.dumbcode.projectnublar.client.incubator;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The placed parts, the glass dome with its lift, the arm, the nest with its leaves and eggs, and
 * the lights: the lamp under the lid cap and the screen on the arm base. Client render thread only.
 */
public final class IncubatorRenderer extends MachineRenderer<IncubatorBlockEntity> {
    static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/incubator"),
                    IncubatorLooks.file("opaque"),
                    IncubatorLooks.file("dark"),
                    IncubatorLooks.glowMask(0, null));

    static final Identifier DYE_MASK = IncubatorLooks.file("dye_mask");
    private static final Identifier LIGHTS_OFF = IncubatorLooks.file("lights_off");
    private static final Identifier GLASS = IncubatorLooks.file("glass");
    private static final Identifier GLASS_MASK = IncubatorLooks.file("glass_mask");
    private static final Identifier GLINTS = IncubatorLooks.file("glass_glint");
    private static final float UNLIT_SHADE = 0.835F;

    /** The leaf strips that show while plant matter is in. */
    private static final String BEDDING_BONE = "bedding";

    private static final DataTicket<Boolean> BEDDED =
            DataTicket.create("projectnublar_incubator_bedded", Boolean.class);

    private static final RenderPassInfo.BoneUpdater<BlockEntityRenderState> HIDE_BEDDING =
            (_, snapshots) ->
                    snapshots.ifPresent(
                            BEDDING_BONE, bone -> bone.skipRender(true).skipChildrenRender(true));

    /**
     * The lifted lid and the resting arm, which ends in front of its cell, by the machine's facing.
     */
    private static final Map<Direction, VoxelShape> REACH =
            Shapes.rotateHorizontal(Shapes.box(-1.5, 0, -1, 1.5, 3, 1.5));

    private final Map<IncubatorBlockEntity, JoinedBox> boxes = new WeakHashMap<>();
    private final ItemModelResolver itemModelResolver;

    /** Uses the shared renderer for the four-cell model. */
    public IncubatorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK, DYE_MASK);
        itemModelResolver = context.itemModelResolver();
    }

    /** Leaves the lamp and the screen unlit under their glow during a power change. */
    @Override
    protected Identifier lightsOffTexture() {
        return LIGHTS_OFF;
    }

    /** Darkens the body dye with the housing. */
    @Override
    protected int tintColour(IncubatorBlockEntity machine, boolean darkTexture) {
        return MachineDyeTint.bodyTint(machine.dye().body(), darkTexture, UNLIT_SHADE);
    }

    /** The dome with no dye, whose pixels the opaque texture leaves out. */
    @Override
    protected Identifier seeThroughTexture() {
        return GLASS;
    }

    @Override
    protected Identifier glassMask() {
        return GLASS_MASK;
    }

    @Override
    protected int glassColour(IncubatorBlockEntity machine) {
        return IncubatorLooks.glassColour(machine.dye().glass());
    }

    @Override
    protected Identifier glintTexture() {
        return GLINTS;
    }

    @Override
    protected int glintColour(IncubatorBlockEntity machine) {
        return IncubatorLooks.glintColour(machine.dye().glass());
    }

    /** Changes the colour of a screen that would blend into the dyed body. */
    @Override
    protected List<Identifier> shadeOverlays(IncubatorBlockEntity machine, boolean darkTexture) {
        return IncubatorLooks.overlays(machine.dye().body(), darkTexture);
    }

    /** Gives the lamp the colour of its bulb. */
    @Override
    protected Identifier glowMask(IncubatorBlockEntity machine) {
        return IncubatorLooks.glowMask(machine.lampTier(), machine.dye().body());
    }

    /** Records whether the leaves of the nest show, even when the arm and lid rest. */
    @Override
    public void setMolangQueryValues(
            IncubatorBlockEntity machine,
            @Nullable Void relatedObject,
            BlockEntityRenderState renderState,
            float partialTick) {
        renderState.addGeckolibData(BEDDED, machine.bedded());
    }

    /** Turns the model to the facing and hides the leaves of an empty nest at any distance. */
    @Override
    public void adjustRenderPose(RenderPassInfo<BlockEntityRenderState> pass) {
        super.adjustRenderPose(pass);
        if (!pass.getOrDefaultGeckolibData(BEDDED, true)) {
            pass.addBoneUpdater(HIDE_BEDDING);
        }
    }

    @Override
    protected ScreenState createScreenState() {
        return new IncubatorView();
    }

    @Override
    protected boolean keepsDistantContents() {
        return true;
    }

    @Override
    protected void addPoseData(
            IncubatorBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        IncubatorView view = (IncubatorView) renderState.getGeckolibData(SCREEN_STATE);
        var level = machine.getLevel();
        double now = level == null ? partialTick : ClientClock.now(level, partialTick);
        long gameTime = (long) now;
        float part = ClientClock.part(now);
        boolean moving = Boolean.TRUE.equals(renderState.getGeckolibData(POSED));
        view.nest.sample(machine, gameTime, part, moving);
        view.screen.sample(machine, view.housingLight(), gameTime, part);
    }

    /** Draws the progress on the screen. Its colours have the fade of a power change in them. */
    @Override
    protected void submitScreenLayer(
            RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks,
            ScreenState screens) {
        IncubatorScreens screen = ((IncubatorView) screens).screen;
        if (screen.paints()) {
            screen.submitWhole(pass, tasks, SCREEN_ORDER, STEADY_GLOW);
        }
    }

    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        IncubatorView view = (IncubatorView) pass.getGeckolibData(SCREEN_STATE);
        view.nest.poseBones(snapshots);
        var arm = pass.model().boneLookup().get().get("RoboticHand1");
        if (arm != null) {
            keepLightWhileTurned(pass, arm);
        }
    }

    /** Draws the eggs in the nest. They stay on the tray while the lid moves. */
    @Override
    protected void submitInside(
            RenderPassInfo<BlockEntityRenderState> pass, SubmitNodeCollector tasks) {
        IncubatorView view = (IncubatorView) pass.getGeckolibData(SCREEN_STATE);
        view.nest.submit(itemModelResolver, pass.poseStack(), tasks, pass.packedLight());
    }

    /**
     * Returns the box of the cells and the status panel, joined with the room of the lifted lid and
     * the arm. The game asks on each frame, so the joined box is kept until the first one changes.
     */
    @Override
    public AABB getRenderBoundingBox(IncubatorBlockEntity machine) {
        AABB cells = super.getRenderBoundingBox(machine);
        JoinedBox box = boxes.get(machine);
        // The superclass gives the same object until the machine's state changes.
        if (box == null || box.cells != cells) {
            Direction facing = machine.getBlockState().getValue(MachineBlock.FACING);
            box = new JoinedBox(cells, withReach(cells, machine.getBlockPos(), facing));
            boxes.put(machine, box);
        }
        return box.joined;
    }

    /** Returns the framework's box joined with the room of the lifted lid and the arm. */
    static AABB withReach(AABB cells, BlockPos master, Direction facing) {
        return cells.minmax(REACH.get(facing).bounds().move(master));
    }

    private record JoinedBox(AABB cells, AABB joined) {}

    private static final class IncubatorView extends ScreenState {
        private final EggsInNest nest = new EggsInNest();
        private final IncubatorScreens screen = new IncubatorScreens(this);
    }
}
