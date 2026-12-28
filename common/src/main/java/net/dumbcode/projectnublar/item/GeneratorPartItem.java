package net.dumbcode.projectnublar.item;

import java.util.Objects;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;

/**
 * A Chassis starts the footprint. Each other part fits onto any cell of that footprint and brings
 * its own paint.
 */
public final class GeneratorPartItem extends Item {
    private static final int[] REQUIRES_MASKS = AdvancedGeneratorParts.requiresMasks();

    private final int part;

    /**
     * Creates one of the five items in block state bit order.
     *
     * @throws IndexOutOfBoundsException if the part index is outside the five parts
     */
    public GeneratorPartItem(Properties properties, int part) {
        super(properties);
        this.part = Objects.checkIndex(part, AdvancedGeneratorParts.COUNT);
    }

    /** Returns the index of this part ({@link AdvancedGeneratorParts}). */
    public int part() {
        return part;
    }

    /** Returns whether this part is already fitted. A Chassis starts a new generator. */
    public boolean isSpare(int placed) {
        return part != AdvancedGeneratorParts.CHASSIS && (placed & (1 << part)) != 0;
    }

    /**
     * Returns the index of the generator part that a player holds in the main hand, else in the off
     * hand, or {@link MachineAssembly#NO_PART}.
     */
    public static int heldPart(Player player) {
        int inMainHand = partOf(player.getMainHandItem());
        return inMainHand == MachineAssembly.NO_PART ? partOf(player.getOffhandItem()) : inMainHand;
    }

    private static int partOf(ItemStack stack) {
        return stack.getItem() instanceof GeneratorPartItem item
                ? item.part
                : MachineAssembly.NO_PART;
    }

    /**
     * Names the part to add next to an unfinished generator, for the refused use and the hover box
     * ({@link MachineBlock#partFirstMessage}).
     *
     * @param placed the generator's placed parts, with at least one missing
     * @param heldPart the part that the player holds, or {@link MachineAssembly#NO_PART}
     */
    public static MutableComponent partFirstMessage(int placed, int heldPart) {
        return MachineBlock.partFirstMessage(
                placed,
                heldPart,
                REQUIRES_MASKS,
                index -> ItemInit.ADVANCED_GENERATOR_PARTS.get(index).get());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (part == AdvancedGeneratorParts.CHASSIS) {
            return AdvancedGeneratorItem.placeGenerator(new BlockPlaceContext(context));
        }
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AdvancedGeneratorBlock)) {
            return InteractionResult.PASS;
        }

        var core = AdvancedGeneratorBlock.corePos(pos, state);
        var base = state.setValue(AdvancedGeneratorBlock.CELL, 0);
        int placed = base.getValue(AdvancedGeneratorBlock.PARTS);
        var player = context.getPlayer();
        if (!AdvancedGeneratorBlock.tryAddPart(level, core, base, part, player)) {
            // A part that could go on was refused for room, so no part is missing.
            if (player != null
                    && !level.isClientSide()
                    && !AdvancedGeneratorBlock.isComplete(base)
                    && MachineAssembly.nextToward(placed, part, REQUIRES_MASKS) != part) {
                player.sendOverlayMessage(partFirstMessage(placed, part));
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            var paint = context.getItemInHand().get(DataComponentInit.BODY_DYE.get());
            AdvancedGeneratorBlock.paintPart(level, core, part, paint);
            AdvancedGeneratorItem.playPlaceSound(level, core, base);
            context.getItemInHand().consume(1, player);
            int updated = placed | (1 << part);
            if (player instanceof ServerPlayer server
                    && server.connection != null
                    && MachineAssembly.isComplete(updated, AdvancedGeneratorParts.COUNT)) {
                server.sendOverlayMessage(Component.empty());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
