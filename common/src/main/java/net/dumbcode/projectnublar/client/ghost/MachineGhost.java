package net.dumbcode.projectnublar.client.ghost;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.item.AdvancedGeneratorItem;
import net.dumbcode.projectnublar.item.GeneratorPartItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.PlacementCells;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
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
 * The part of a lab machine or of the Advanced Generator that a click of the local player would
 * place now. {@link MachineGhostLayer} draws it see-through at its place, in red when it has no
 * room. The choice asks the checks of the click itself. Nothing is sent.
 *
 * <p>There is one crosshair, so there is at most one ghost. Client thread only.
 */
public final class MachineGhost {
    /** The part index that a hand has when a click here would place nothing from it. */
    private static final int NONE = MachineAssembly.NO_PART;

    /** The index of the part that starts a build: a machine's base, and the Chassis. */
    private static final int FIRST = 0;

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
     * @param part the index of the part, 0 for the first piece on a free top face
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
        Level level = player.level();
        BlockPos pos = hit.getBlockPos();
        BlockState aimed = level.getBlockState(pos);
        BlockPos owner = ownerOf(level, pos, aimed);
        // The core of a generator stands in the same state as each of its cells.
        BlockState stands =
                owner == null || aimed.getBlock() instanceof AdvancedGeneratorBlock
                        ? aimed
                        : level.getBlockState(owner);

        int main = partHere(player.getMainHandItem(), stands);
        InteractionHand hand = handThatPlaces(main);
        ItemStack held = player.getItemInHand(hand);
        int part = hand == InteractionHand.MAIN_HAND ? main : partHere(held, stands);
        if (part == FIRST) {
            tickFirstPiece(new BlockPlaceContext(player, hand, held, hit));
        } else if (part == NONE || owner == null) {
            clear();
        } else if (stands.getBlock() instanceof MachineBlock machine) {
            tickMachinePart(level, owner, stands, machine, part);
        } else {
            tickGeneratorPart(player, owner, stands, part);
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

    /** Returns the cell that owns the build at a block, or null for any other block. */
    private static @Nullable BlockPos ownerOf(Level level, BlockPos pos, BlockState aimed) {
        return aimed.getBlock() instanceof AdvancedGeneratorBlock
                ? AdvancedGeneratorBlock.corePos(pos, aimed)
                : MachineBlock.findMaster(level, pos, aimed);
    }

    /**
     * Returns the index of the part that a use of a stack here is about: 0 for an item that starts
     * a build, else the part of the very build that stands here, or {@link #NONE}.
     */
    private static int partHere(ItemStack stack, BlockState stands) {
        if (AdvancedGeneratorItem.placesGenerator(stack)) {
            return FIRST;
        }
        if (stack.getItem() instanceof GeneratorPartItem item) {
            return stands.getBlock() instanceof AdvancedGeneratorBlock ? item.part() : NONE;
        }
        if (stack.getItem() instanceof MachinePartItem item) {
            return item.part() == FIRST || stands.is(item.machine()) ? item.part() : NONE;
        }
        return NONE;
    }

    /**
     * Returns the hand that a click uses: the main hand, unless it holds no part for this block.
     */
    static InteractionHand handThatPlaces(int mainPart) {
        return mainPart == NONE ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private static void tickFirstPiece(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (context.getItemInHand().getItem() instanceof MachinePartItem base) {
            var placement = base.basePlacement(context);
            BlockState state = placement.state();
            Direction facing = state.getValue(MachineBlock.FACING);
            Shown ghost = firstPiece(face, placement.master(), facing, placement.fits());
            show(context.getLevel(), ghost, state, 0);
        } else {
            BlockState state = AdvancedGeneratorItem.baseState(context);
            var cells = AdvancedGeneratorItem.placementCells(context);
            Direction facing = state.getValue(AdvancedGeneratorBlock.FACING);
            boolean fits = PlacementCells.canPlace(cells);
            Shown ghost = firstPiece(face, cells.getFirst().pos(), facing, fits);
            show(context.getLevel(), ghost, state, 0);
        }
    }

    /** Returns the ghost of a first piece, which goes on a top face only, or null. */
    static @Nullable Shown firstPiece(
            Direction face, BlockPos master, Direction facing, boolean fits) {
        return face == Direction.UP ? new Shown(master, facing, FIRST, !fits) : null;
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

    private static void tickGeneratorPart(Player player, BlockPos core, BlockState cell, int part) {
        Level level = player.level();
        BlockState stands = cell.setValue(AdvancedGeneratorBlock.CELL, 0);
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
