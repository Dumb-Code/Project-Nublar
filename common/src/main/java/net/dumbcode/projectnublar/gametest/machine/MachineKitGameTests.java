package net.dumbcode.projectnublar.gametest.machine;

import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;

/** The parts and upgrades that the machine kit gives a player. */
public final class MachineKitGameTests {
    private static final Set<String> DEV_UPGRADES =
            Set.of("projectnublar:dev_computer_chip", "projectnublar:dev_bulb");

    private MachineKitGameTests() {
        throw new AssertionError();
    }

    /** Checks every registered item against the actual upgrade slots, including future kinds. */
    public static void theKitHoldsEveryUpgradeThatAMachineTakes(GameTestHelper helper) {
        var kit = giveKit(helper);
        for (var entry : BuiltInRegistries.ITEM.entrySet()) {
            var id = entry.getKey().identifier();
            if (DEV_UPGRADES.contains(id.toString())) {
                continue;
            }
            Item item = entry.getValue();
            var stack = item.getDefaultInstance();
            for (var machine : MachineDefinitions.all()) {
                for (var slot : machine.definition().upgrades()) {
                    if (slot.accepts(stack)) {
                        helper.assertTrue(kit.contains(item), "Missing upgrade " + id);
                    }
                }
            }
        }
        helper.succeed();
    }

    /** Checks the three filters, which have no upgrade kind. */
    public static void theKitHoldsTheIronTheGoldAndTheDiamondFilter(GameTestHelper helper) {
        var kit = giveKit(helper);
        helper.assertTrue(kit.contains(ItemInit.IRON_FILTER.get()), "Missing iron filter");
        helper.assertTrue(kit.contains(ItemInit.GOLD_FILTER.get()), "Missing gold filter");
        helper.assertTrue(kit.contains(ItemInit.DIAMOND_FILTER.get()), "Missing diamond filter");
        helper.succeed();
    }

    /** Rejects development items, including filters and drives. */
    public static void theKitHoldsNoDevItem(GameTestHelper helper) {
        for (Item item : giveKit(helper)) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            helper.assertTrue(!id.getPath().startsWith("dev_"), "Development item " + id);
        }
        helper.succeed();
    }

    /** Checks that only the playable machines contribute parts. */
    public static void theKitHoldsNoPartOfTheTestMachine(GameTestHelper helper) {
        var kit = giveKit(helper);
        for (Item item : kit) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            helper.assertTrue(!id.getPath().startsWith("gametest_"), "Test item " + id);
        }
        for (var machine : MachineDefinitions.all()) {
            if (machine != TestMachineInit.MACHINE) {
                for (var part : machine.partItems()) {
                    helper.assertTrue(kit.contains(part.get()), "Missing part " + part.get());
                }
            }
        }
        helper.succeed();
    }

    private static Set<Item> giveKit(GameTestHelper helper) {
        var near = new BlockPos(4, MachineFrameworkGameTests.FLOOR_Y, 4);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, near);
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withEntity(player).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "projectnublar machine kit");

        Set<Item> kit = new HashSet<>();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            var stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                kit.add(stack.getItem());
            }
        }
        // The command drops anything that does not fit at the player's feet.
        var feet = near.offset(0, 0, MachineFrameworkGameTests.START_BLOCKS);
        for (var drop :
                helper.getEntities(EntityTypes.ITEM, feet, MachineFrameworkGameTests.DROP_RADIUS)) {
            kit.add(drop.getItem().getItem());
        }
        helper.assertTrue(kit.contains(ItemInit.IRON_COMPUTER_CHIP.get()), "Kit command failed");
        return kit;
    }
}
