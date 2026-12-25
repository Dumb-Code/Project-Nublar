package net.dumbcode.projectnublar.item;

import java.util.Objects;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;

/** A Chassis starts the footprint. Each other part fits onto any cell of that footprint. */
public final class GeneratorPartItem extends Item {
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

    /** Returns whether this part is already fitted. A Chassis starts a new generator. */
    public boolean isSpare(int placed) {
        return part != AdvancedGeneratorParts.CHASSIS && (placed & (1 << part)) != 0;
    }

    /** Names the first required part still missing from the generator on the server. */
    public static void sendPartFirst(Player player, int placed, int required) {
        int missing = MachineAssembly.firstMissing(placed, required);
        if (missing >= 0) {
            var needed = ItemInit.ADVANCED_GENERATOR_PARTS.get(missing).get();
            player.sendOverlayMessage(
                    Component.translatable(
                            MachineBlock.PART_FIRST_KEY,
                            Component.translatable(needed.getDescriptionId())));
        }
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
            if (player != null && !level.isClientSide()) {
                int required =
                        isSpare(placed)
                                ? AdvancedGeneratorParts.FULL_MASK
                                : AdvancedGeneratorParts.requiresMask(part);
                sendPartFirst(player, placed, required);
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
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
