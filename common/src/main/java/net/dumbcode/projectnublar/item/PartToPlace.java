package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.machine.AssembledMachineItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The part of a machine or a generator that a click with the held items is about. It reads the
 * world and changes nothing, on either side.
 *
 * @param hand the hand that holds the part
 * @param part the index of the part; {@link #FIRST} starts a new build
 * @param owner the cell that owns the build under the aim, or null for any other block
 * @param stands the state of the owner, or of the aimed block when there is no owner
 */
public record PartToPlace(
        InteractionHand hand, int part, @Nullable BlockPos owner, BlockState stands) {
    /**
     * The index of the part that starts a build: a Base, a Chassis, a generator, or a finished
     * machine in the hand of a creative player.
     */
    public static final int FIRST = 0;

    /**
     * Returns the part that a click would try to place, or null when the click does something else.
     * Whether the part can go on there, and whether it has room, is for the caller to ask.
     *
     * @param player the player who clicks; in adventure mode the held item must allow the block
     * @param hit the block under the aim
     */
    public static @Nullable PartToPlace at(Player player, BlockHitResult hit) {
        Level level = player.level();
        BlockPos pos = hit.getBlockPos();
        BlockState aimed = level.getBlockState(pos);
        BlockPos owner = ownerOf(level, pos, aimed);
        BlockState stands = owner == null ? aimed : ownerState(level, owner, aimed);

        int main = partHere(player, player.getMainHandItem(), stands);
        InteractionHand hand = handThatPlaces(main);
        ItemStack held = player.getItemInHand(hand);
        int part = hand == InteractionHand.MAIN_HAND ? main : partHere(player, held, stands);
        if (part == MachineAssembly.NO_PART || !mayUseOn(player, held, level, pos)) {
            return null;
        }
        if (hand == InteractionHand.OFF_HAND && mainHandEndsClick(player, level, pos, aimed)) {
            return null;
        }
        if (part == FIRST
                && (!startsOn(held, hit.getDirection()) || !passesBlock(player, stands))) {
            return null;
        }
        return new PartToPlace(hand, part, owner, stands);
    }

    /** Returns the cell that owns the build at a block, or null for any other block. */
    private static @Nullable BlockPos ownerOf(Level level, BlockPos pos, BlockState aimed) {
        return aimed.getBlock() instanceof AdvancedGeneratorBlock
                ? AdvancedGeneratorBlock.corePos(pos, aimed)
                : MachineBlock.findMaster(level, pos, aimed);
    }

    /** The core of a generator stands in the same state as each of its cells, but for the cell. */
    private static BlockState ownerState(Level level, BlockPos owner, BlockState aimed) {
        return aimed.getBlock() instanceof AdvancedGeneratorBlock
                ? aimed.setValue(AdvancedGeneratorBlock.CELL, 0)
                : level.getBlockState(owner);
    }

    /**
     * Returns the index of the part that a use of a stack here is about: {@link #FIRST} for an item
     * that starts a build, else the part of the very build that stands here, or {@link
     * MachineAssembly#NO_PART}.
     */
    private static int partHere(Player player, ItemStack stack, BlockState stands) {
        if (startsWholeBuild(player, stack)) {
            return FIRST;
        }
        if (stack.getItem() instanceof GeneratorPartItem item) {
            return stands.getBlock() instanceof AdvancedGeneratorBlock
                    ? item.part()
                    : MachineAssembly.NO_PART;
        }
        if (stack.getItem() instanceof MachinePartItem item
                && (item.part() == FIRST || stands.is(item.machine()))) {
            return item.part();
        }
        return MachineAssembly.NO_PART;
    }

    /** Returns whether a click with a stack places a Chassis or a whole build, on any block. */
    private static boolean startsWholeBuild(Player player, ItemStack stack) {
        Item item = stack.getItem();
        return AdvancedGeneratorItem.placesGenerator(stack)
                || item instanceof GeneratorBlockItem
                || item instanceof AssembledMachineItem && AssembledMachineItem.placesFor(player);
    }

    /** Only a generator of one block goes on any face, as every block does. */
    private static boolean startsOn(ItemStack held, Direction face) {
        return face == Direction.UP || held.getItem() instanceof GeneratorBlockItem;
    }

    /**
     * Returns true when the main hand uses the click up, so that the off hand gets no turn: it
     * holds a block, which goes down or is refused, or a dye that the aimed generator takes.
     */
    private static boolean mainHandEndsClick(
            Player player, Level level, BlockPos pos, BlockState aimed) {
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof BlockItem && mayUseOn(player, held, level, pos)) {
            return true;
        }
        return !player.isSecondaryUseActive()
                && aimed.getBlock() instanceof GeneratorBlock generator
                && generator.takesAsDye(held, level, pos, aimed);
    }

    /**
     * Returns the hand that a click uses: the main hand, unless it holds no part for this block.
     *
     * @param mainPart the part in the main hand, or {@link MachineAssembly#NO_PART}
     */
    public static InteractionHand handThatPlaces(int mainPart) {
        return mainPart == MachineAssembly.NO_PART
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND;
    }

    /** The game's own condition for the use of an item on a block ({@code ItemStack.useOn}). */
    private static boolean mayUseOn(Player player, ItemStack held, Level level, BlockPos pos) {
        return player.getAbilities().mayBuild
                || held.canPlaceOnBlockInAdventureMode(new BlockInWorld(level, pos, false));
    }

    /**
     * Returns false when a machine or a generator takes the click before the item gets it, for
     * example to open its menu. A player who sneaks with an item in a hand skips the block.
     */
    private static boolean passesBlock(Player player, BlockState stands) {
        if (player.isSecondaryUseActive()) {
            return true;
        }
        if (stands.getBlock() instanceof MachineBlock machine) {
            return machine.passesFirstPiece(player, stands);
        }
        return !(stands.getBlock() instanceof GeneratorBlock generator)
                || generator.passesFirstPiece(player, stands);
    }
}
