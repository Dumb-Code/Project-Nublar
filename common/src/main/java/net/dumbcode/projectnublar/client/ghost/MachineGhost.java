package net.dumbcode.projectnublar.client.ghost;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.item.AdvancedGeneratorItem;
import net.dumbcode.projectnublar.item.GeneratorBlockItem;
import net.dumbcode.projectnublar.item.PartToPlace;
import net.dumbcode.projectnublar.machine.AssembledMachineItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.PlacementCells;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The part of a lab machine or of a generator, or the whole build, that a click of the local player
 * would place now. {@link MachineGhostLayer} draws it see-through at its place, in red when it has
 * no room. The choice asks the checks of the click itself. Nothing is sent.
 *
 * <p>There is one crosshair, so there is at most one ghost. Client thread only.
 */
public final class MachineGhost {
    private static @Nullable Shown shown;

    /**
     * The build as the click would leave it. It gives the renderer the state, the place and the
     * light of the ghost. No level holds it, and the first tick without a ghost drops it.
     */
    private static @Nullable BlockEntity build;

    /** The parts of the build that stand already. */
    private static int standing;

    /**
     * What the ghost shows.
     *
     * @param master the cell that owns the build
     * @param facing the facing of the build
     * @param part the index of the part, 0 for the first piece or for a build in one piece
     * @param blocked true when the part has no room
     */
    public record Shown(BlockPos master, Direction facing, int part, boolean blocked) {}

    private MachineGhost() {
        throw new AssertionError("No instances");
    }

    /** Looks the ghost up. Each loader calls this at the end of each client tick. */
    public static void tick(Minecraft client) {
        Player player = client.player;
        if (player == null
                || player.isSpectator()
                || !(client.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            clear();
            return;
        }
        PartToPlace next = PartToPlace.at(player, hit);
        if (next == null) {
            clear();
            return;
        }
        BlockPos owner = next.owner();
        if (next.part() == PartToPlace.FIRST) {
            ItemStack held = player.getItemInHand(next.hand());
            tickFirstPiece(new BlockPlaceContext(player, next.hand(), held, hit));
        } else if (owner == null) {
            clear();
        } else if (next.stands().getBlock() instanceof MachineBlock machine) {
            tickMachinePart(player.level(), owner, next.stands(), machine, next.part());
        } else {
            tickGeneratorPart(player, owner, next.stands(), next.part());
        }
    }

    /** Returns the ghost that shows now, or null. */
    public static @Nullable Shown shown() {
        return shown;
    }

    /** Returns the build of the ghost as the click would leave it, or null for no ghost. */
    static @Nullable BlockEntity build() {
        return build;
    }

    /** Returns the parts of the build that stand already, one bit per part index. */
    static int standing() {
        return standing;
    }

    private static void tickFirstPiece(BlockPlaceContext context) {
        switch (context.getItemInHand().getItem()) {
            case MachinePartItem base ->
                    showMachine(context.getLevel(), base.basePlacement(context));
            case AssembledMachineItem machine ->
                    showMachine(context.getLevel(), machine.placement(context));
            case GeneratorBlockItem generator -> showGenerator(context, generator);
            default -> showAdvancedGenerator(context);
        }
    }

    private static void showMachine(Level level, MachinePartItem.Placement placement) {
        BlockState state = placement.state();
        Direction facing = state.getValue(MachineBlock.FACING);
        show(level, firstPiece(placement.master(), facing, placement.fits()), state, 0);
    }

    private static void showGenerator(BlockPlaceContext context, GeneratorBlockItem generator) {
        BlockState state = generator.stateToPlace(context);
        // The Creative Generator has no front.
        Direction facing = state.getValueOrElse(GeneratorBlock.FACING, Direction.NORTH);
        Shown ghost = firstPiece(context.getClickedPos(), facing, generator.fits(context));
        show(context.getLevel(), ghost, state, 0);
    }

    private static void showAdvancedGenerator(BlockPlaceContext context) {
        BlockState state = AdvancedGeneratorItem.baseState(context);
        var cells = AdvancedGeneratorItem.placementCells(context);
        Direction facing = state.getValue(AdvancedGeneratorBlock.FACING);
        boolean fits = PlacementCells.canPlace(cells);
        Shown ghost = firstPiece(cells.getFirst().pos(), facing, fits);
        show(context.getLevel(), ghost, state, 0);
    }

    /** Returns the ghost of a first piece at the place that the click gives it. */
    static Shown firstPiece(BlockPos master, Direction facing, boolean fits) {
        return new Shown(master, facing, PartToPlace.FIRST, !fits);
    }

    private static void tickMachinePart(
            Level level, BlockPos master, BlockState stands, MachineBlock machine, int part) {
        int placed = stands.getValue(MachineBlock.PARTS);
        int withPart = placed | 1 << part;
        Shown ghost =
                laterPart(
                        master,
                        stands.getValue(MachineBlock.FACING),
                        placed,
                        part,
                        machine.definition().parts().get(part).requiresMask(),
                        () -> machine.isUnobstructed(level, master, stands, withPart));
        show(level, ghost, stands.setValue(MachineBlock.PARTS, withPart), placed);
    }

    private static void tickGeneratorPart(
            Player player, BlockPos core, BlockState stands, int part) {
        Level level = player.level();
        int placed = stands.getValue(AdvancedGeneratorBlock.PARTS);
        Shown ghost =
                laterPart(
                        core,
                        stands.getValue(AdvancedGeneratorBlock.FACING),
                        placed,
                        part,
                        AdvancedGeneratorParts.requiresMask(part),
                        () -> AdvancedGeneratorBlock.tryAddPart(level, core, stands, part, player));
        BlockState withPart = stands.setValue(AdvancedGeneratorBlock.PARTS, placed | 1 << part);
        show(level, ghost, withPart, placed);
    }

    /**
     * Returns the ghost of a part on a build that stands, or null for a part that is placed already
     * or that needs another part first.
     *
     * @param master the cell that owns the build
     * @param facing the facing of the build
     * @param placed the parts that stand, one bit per part index
     * @param part the index of the held part
     * @param requiresMask the parts that the held part needs
     * @param room asked only for a part that can go on: true when nothing is in its way
     */
    static @Nullable Shown laterPart(
            BlockPos master,
            Direction facing,
            int placed,
            int part,
            int requiresMask,
            BooleanSupplier room) {
        return MachineAssembly.canPlace(placed, part, requiresMask)
                ? new Shown(master, facing, part, !room.getAsBoolean())
                : null;
    }

    /**
     * Shows a ghost, or none for null. The build of an unchanged ghost stays: its renderer keeps
     * the bones and the light with it.
     */
    private static void show(Level level, @Nullable Shown ghost, BlockState state, int placed) {
        if (ghost == null) {
            clear();
            return;
        }
        if (build == null
                || build.getLevel() != level
                || build.getBlockState() != state
                || !build.getBlockPos().equals(ghost.master())
                || standing != placed) {
            var owner = (EntityBlock) state.getBlock();
            BlockEntity next = Objects.requireNonNull(owner.newBlockEntity(ghost.master(), state));
            next.setLevel(level);
            build = next;
            standing = placed;
        }
        shown = ghost;
    }

    private static void clear() {
        shown = null;
        build = null;
    }
}
