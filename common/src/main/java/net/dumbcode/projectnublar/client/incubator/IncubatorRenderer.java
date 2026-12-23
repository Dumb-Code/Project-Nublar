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
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The placed parts, the glass dome and the leaves of the nest. Client render thread only. */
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

    private static final DataTicket<Boolean> BEDDED =
            DataTicket.create("projectnublar_incubator_bedded", Boolean.class);

    /**
     * The lifted lid and the resting arm, which ends in front of its cell, by the machine's facing.
     */
    private static final Map<Direction, VoxelShape> REACH =
            Shapes.rotateHorizontal(Shapes.box(-1.5, 0, -1, 1.5, 3, 1.5));

    private final Map<IncubatorBlockEntity, JoinedBox> boxes = new WeakHashMap<>();

    /** Uses the shared renderer for the four-cell model. */
    public IncubatorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK);
    }

    /** The dome, whose pixels the opaque texture leaves out. */
    @Override
    protected Identifier seeThroughTexture() {
        return GLASS;
    }

    @Override
    protected void addPoseData(
            IncubatorBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        renderState.addGeckolibData(BEDDED, machine.bedded());
    }

    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        if (!pass.getOrDefaultGeckolibData(BEDDED, true)) {
            snapshots.ifPresent(
                    BEDDING_BONE, bone -> bone.skipRender(true).skipChildrenRender(true));
        }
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
            AABB reach = REACH.get(facing).bounds().move(machine.getBlockPos());
            box = new JoinedBox(cells, cells.minmax(reach));
            boxes.put(machine, box);
        }
        return box.joined;
    }

    private record JoinedBox(AABB cells, AABB joined) {}
}
