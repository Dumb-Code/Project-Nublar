package net.dumbcode.projectnublar.machine;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A creative-only item that places a finished machine in one use: every cell, with the full
 * {@code PARTS} mask, and a full energy buffer. The {@link Variant#MAX_UPGRADED} item also puts
 * the definition's best upgrades into the upgrade slots. Then the definition's
 * {@code onCreativePlace} hook runs (a machine package fills its tank there). It places the
 * machine as the base part's item does ({@link MachinePartItem}): on a top face, facing the
 * player, when every cell can be replaced.
 * <p>
 * A player who is not in creative mode, or a use with no player, places nothing. The stack keeps
 * its count. {@link MachineRegistration} registers one item of each variant per machine.
 */
public class AssembledMachineItem extends Item {
    private final Supplier<MachineBlock> machine;
    private final Variant variant;

    /**
     * Makes the item of one variant.
     *
     * @param properties the item properties, with the item's registry key
     * @param machine    gives the machine's master block once it is registered
     * @param variant    what the item puts in the placed machine
     */
    public AssembledMachineItem(Properties properties, Supplier<MachineBlock> machine,
            Variant variant) {
        super(properties);
        this.machine = Objects.requireNonNull(machine, "machine");
        this.variant = Objects.requireNonNull(variant, "variant");
    }

    /** Returns what the item puts in the placed machine. */
    public Variant variant() {
        return this.variant;
    }

    /** Returns whether these items place their machine for a player: only in creative mode. */
    public static boolean placesFor(@Nullable Player player) {
        return player != null && player.isCreative();
    }

    /**
     * Returns where a use of this item on a top face would put its machine, and whether it fits. It
     * changes nothing, on either side.
     */
    public MachinePartItem.Placement placement(UseOnContext context) {
        MachineBlock master = this.machine.get();
        return MachinePartItem.placement(context, master, master.definition().fullPartsMask());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!placesFor(context.getPlayer())) {
            return InteractionResult.PASS;
        }
        MachineBlock master = this.machine.get();
        Level level = context.getLevel();
        return MachinePartItem.placeMachine(context, master, master.definition().fullPartsMask(),
                masterPos -> fill(level, masterPos));
    }

    /**
     * Fills the placed machine: the energy buffer to its capacity, the best upgrades for
     * {@link Variant#MAX_UPGRADED}, then the definition's {@code onCreativePlace} hook.
     */
    private void fill(Level level, BlockPos masterPos) {
        if (!(level.getBlockEntity(masterPos) instanceof MachineBlockEntity placed)) {
            return;
        }
        MachineDefinition definition = placed.definition();
        var buffer = placed.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        if (this.variant == Variant.MAX_UPGRADED) {
            List<UpgradeSlot> upgrades = definition.upgrades();
            List<Supplier<Item>> best = definition.bestUpgrades();
            for (int i = 0; i < best.size(); i++) {
                placed.setItem(upgrades.get(i).slot(), new ItemStack(best.get(i).get()));
            }
        }
        definition.onCreativePlace().accept(placed, this.variant);
    }

    /** What a creative machine item puts in the machine that it places. */
    public enum Variant {
        /** Every part and a full energy buffer; empty upgrade slots. */
        ASSEMBLED,
        /** As {@link #ASSEMBLED}, plus the definition's best upgrade in each upgrade slot. */
        MAX_UPGRADED
    }
}
