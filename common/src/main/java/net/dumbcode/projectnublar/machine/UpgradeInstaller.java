package net.dumbcode.projectnublar.machine;

import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Puts an upgrade from a player's hand into a machine's upgrade slot: the logic of
 * {@link MachineBlockEntity#installUpgrade}, kept out of the block entity class. Game-thread only.
 */
final class UpgradeInstaller {
    private UpgradeInstaller() {
        throw new AssertionError("No instances");
    }

    /**
     * Puts one item of the held stack into the first upgrade slot that takes it, plays the
     * machine's place sound ({@link MachineBlockEntity#playPlaceSound}) and gives the slot's old
     * item back to the player. See {@link MachineBlockEntity#installUpgrade}. On the
     * server a locked machine that the player cannot open ({@code canOpen}, which shows the
     * lock's message) changes nothing, and the use still ends.
     *
     * @param machine the machine
     * @param player  the player who uses the stack
     * @param hand    the hand that holds the stack
     * @return true when an upgrade slot takes the stack, also when the lock refuses the player
     */
    static boolean install(MachineBlockEntity machine, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        UpgradeSlot upgrade = slotFor(machine, held);
        if (upgrade == null) {
            return false;
        }
        Level level = machine.getLevel();
        if (level != null && level.isClientSide()) {
            return true;
        }
        if (!machine.canOpen(player)) {
            // The lock's message shows once; asking for the empty-hand use would show it again.
            return true;
        }
        ItemStack old = machine.getItem(upgrade.slot());
        if (ItemStack.isSameItem(old, held)) {
            return false;
        }
        // setItem ends in setChanged, which updates the tier and calls the upgrade hook.
        machine.setItem(upgrade.slot(), held.copyWithCount(MachineSlot.UPGRADE_STACK_LIMIT));
        machine.playPlaceSound();
        // Take the item first, so the old upgrade can go into the hand's freed slot.
        held.consume(MachineSlot.UPGRADE_STACK_LIMIT, player);
        if (!old.isEmpty()) {
            player.getInventory().placeItemBackInInventory(old);
        }
        return true;
    }

    /**
     * Returns the first upgrade slot whose kind takes the stack and whose layout entry lets it in
     * ({@code canPlaceItem}), the same test as the slot's menu slot; null for none.
     */
    private static @Nullable UpgradeSlot slotFor(MachineBlockEntity machine, ItemStack stack) {
        List<UpgradeSlot> upgrades = machine.definition().upgrades();
        for (int i = 0; i < upgrades.size(); i++) {
            UpgradeSlot upgrade = upgrades.get(i);
            if (upgrade.accepts(stack) && machine.canPlaceItem(upgrade.slot(), stack)) {
                return upgrade;
            }
        }
        return null;
    }
}
