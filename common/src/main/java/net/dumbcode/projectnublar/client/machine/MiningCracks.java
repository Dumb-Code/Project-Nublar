package net.dumbcode.projectnublar.client.machine;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.EnumMap;
import java.util.Map;
import java.util.SortedSet;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.BlockDestructionProgress;

/** One set of part offsets for all the machines of one renderer. */
final class MiningCracks {
    /** The stage's existing render type. A frame without cracks needs no entry. */
    static final DataTicket<RenderType> STAGE =
            DataTicket.create("projectnublar_mining_cracks", RenderType.class);

    enum Model {
        BLOCK,
        GECKOLIB
    }

    @FunctionalInterface
    private interface CellOffset {
        Vec3i get(Direction facing, int cell);
    }

    private final Map<Direction, Vec3i[]> parts = new EnumMap<>(Direction.class);

    private MiningCracks(int cellCount, CellOffset offset) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Vec3i[] offsets = new Vec3i[cellCount - 1];
            for (int cell = 1; cell < cellCount; cell++) {
                offsets[cell - 1] = offset.get(facing, cell);
            }
            parts.put(facing, offsets);
        }
    }

    static MiningCracks forMachine(MachineDefinition definition) {
        MachineShapes shapes = new MachineShapes(definition);
        return new MiningCracks(definition.cellCount(), shapes::turnedCellOffset);
    }

    static MiningCracks forGenerator() {
        return new MiningCracks(
                AdvancedGeneratorCells.CELLS,
                (facing, cell) -> AdvancedGeneratorCells.cellPos(BlockPos.ZERO, facing, cell));
    }

    /** Returns the highest stage to draw, or -1 if no cell needs a pass over the model. */
    int stage(
            Long2ObjectMap<SortedSet<BlockDestructionProgress>> progress,
            BlockPos master,
            Direction facing,
            Model model) {
        if (progress.isEmpty()) {
            return -1;
        }
        long origin = master.asLong();
        int highest = -1;
        for (Vec3i offset : parts.get(facing)) {
            long cell = BlockPos.offset(origin, offset.getX(), offset.getY(), offset.getZ());
            highest = Math.max(highest, stageAt(progress, cell));
        }
        // Vanilla covers the whole idle block model when only its master is mined.
        if (highest < 0 && model == Model.BLOCK) {
            return -1;
        }
        return Math.max(highest, stageAt(progress, origin));
    }

    private static int stageAt(
            Long2ObjectMap<SortedSet<BlockDestructionProgress>> progress, long cell) {
        SortedSet<BlockDestructionProgress> players = progress.get(cell);
        return players == null || players.isEmpty() ? -1 : players.last().getProgress();
    }

    /** Projects the cracks with the real face normals, before face lighting replaces them. */
    static VertexConsumer decal(VertexConsumer buffer, PoseStack.Pose masterPose) {
        return new SheetedDecalTextureGenerator(buffer, masterPose, 1.0F);
    }
}
