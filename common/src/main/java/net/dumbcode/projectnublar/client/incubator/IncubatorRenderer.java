package net.dumbcode.projectnublar.client.incubator;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.Map;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.machine.MachineBlock;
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
 * The placed parts, the glass dome with its lift, the arm, and the nest with its leaves and eggs.
 * Client render thread only.
 */
public final class IncubatorRenderer extends MachineRenderer<IncubatorBlockEntity> {
    private static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/incubator"),
                    Constants.modLoc("textures/block/incubator_opaque.png"),
                    null,
                    null);

    private static final Identifier GLASS = Constants.modLoc("textures/block/incubator_glass.png");

    /** The leaf strips that show while plant matter is in. */
    private static final String BEDDING_BONE = "bedding";

    static final DataTicket<Boolean> BEDDED =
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
        super(context, LOOK);
        itemModelResolver = context.itemModelResolver();
    }

    /** The dome, whose pixels the opaque texture leaves out. */
    @Override
    protected Identifier seeThroughTexture() {
        return GLASS;
    }

    /**
     * Takes whether the leaves of the nest show. GeckoLib calls this for each frame that draws the
     * model, also far away, where {@link #addPoseData} is not called.
     */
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
    protected void addPoseData(
            IncubatorBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        IncubatorView view = (IncubatorView) renderState.getGeckolibData(SCREEN_STATE);
        var level = machine.getLevel();
        view.nest.sample(machine, level == null ? 0 : level.getGameTime(), partialTick);
    }

    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        IncubatorView view = (IncubatorView) pass.getGeckolibData(SCREEN_STATE);
        view.nest.poseBones(snapshots);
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
    }
}
