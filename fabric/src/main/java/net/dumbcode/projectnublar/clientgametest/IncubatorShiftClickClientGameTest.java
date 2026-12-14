package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.client.screen.IncubatorScreen;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * F1.4c P15, the Incubator (Task 14). A survival player places an Incubator with its item, puts on
 * its nest, lid, arm base and arm with right-clicks, opens its screen with an empty hand and
 * shift-clicks a stack of oak leaves (plant matter) in the inventory, then shift-clicks the plant
 * matter slot.
 *
 * <p>Code checks, on the server: the first shift-click moves the whole stack of {@value #LEAVES}
 * leaves into the Incubator's plant matter slot and leaves the inventory slot empty; the second
 * moves it back into the inventory and leaves the plant matter slot empty. The open menu on the
 * client shows the same.
 *
 * <p>{@code f14c_p15_incubator_plant_matter.png}: the Incubator screen with the stack of oak leaves
 * in its plant matter slot (bottom left of the bed), the inventory below without the leaves, and no
 * item on the mouse pointer.
 */
public final class IncubatorShiftClickClientGameTest implements FabricClientGameTest {
    private static final BlockPos CORE = new BlockPos(4, -60, 2);
    private static final Vec3 STAND = Vec3.atBottomCenterOf(CORE).add(0, 0, -3);
    private static final int LEAVES = 16;
    private static final int INCUBATOR_SLOT = 0;
    private static final int LEAVES_SLOT = 9;

    /** The plant matter slot: menu slot 0, container slot 9 (after the nine egg places). */
    private static final int PLANT_MATTER_SLOT = 0;

    private static final int PLANT_MATTER_CONTAINER_SLOT = 9;
    private static final List<Supplier<Item>> PARTS =
            List.of(
                    ItemInit.INCUBATOR_NEST,
                    ItemInit.INCUBATOR_LID,
                    ItemInit.INCUBATOR_ARM_BASE,
                    ItemInit.INCUBATOR_ARM);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            PlayerInput input = new PlayerInput(context, world);
            input.gameMode(GameType.SURVIVAL);
            Map<Integer, ItemStack> stacks = new HashMap<>();
            stacks.put(INCUBATOR_SLOT, new ItemStack(BlockInit.INCUBATOR.get()));
            for (int part = 0; part < PARTS.size(); part++) {
                stacks.put(part + 1, new ItemStack(PARTS.get(part).get()));
            }
            stacks.put(LEAVES_SLOT, new ItemStack(Items.OAK_LEAVES, LEAVES));
            input.give(stacks);
            input.select(INCUBATOR_SLOT);
            input.useOn(STAND, CORE.below(), Direction.UP);
            for (int part = 0; part < PARTS.size(); part++) {
                input.select(part + 1);
                click(input);
                require(
                        input.stack(part + 1).isEmpty(),
                        "The right-click did not put on " + PARTS.get(part).get());
            }
            input.select(INCUBATOR_SLOT);
            click(input);
            context.waitForScreen(IncubatorScreen.class);
            input.parkMouse();

            // Intake consumes one leaf per world tick. Keep all 16 available for the return
            // click while the player, menu and network continue to run.
            try (Restore _ = new ProcessorScene(context, world).frozenTicks()) {
                input.shiftClickSlot(input.inventorySlot(LEAVES_SLOT));
                requirePlantMatter(input, LEAVES);
                require(
                        input.stack(LEAVES_SLOT).isEmpty(),
                        "The leaves stayed in the inventory: " + input.stack(LEAVES_SLOT));
                input.parkMouse();
                context.waitTicks(2);
                ClientGameTestScreenshots.capture(context, "f14c_p15_incubator_plant_matter");

                input.shiftClickSlot(PLANT_MATTER_SLOT);
                requirePlantMatter(input, 0);
                int back = input.count(stack -> stack.is(Items.OAK_LEAVES));
                require(
                        back == LEAVES,
                        "The inventory holds " + back + " leaves after the move back");
            }
            input.closeScreen();
        }
    }

    private static void click(PlayerInput input) {
        input.useAt(
                STAND,
                PlayerInput.faceCentre(CORE, Direction.NORTH),
                IncubatorShiftClickClientGameTest::isIncubator);
    }

    private static boolean isIncubator(BlockHitResult hit) {
        return hit.getBlockPos().distManhattan(CORE) <= 2
                && hit.getBlockPos().getY() >= CORE.getY();
    }

    private static void requirePlantMatter(PlayerInput input, int count) {
        input.context.runOnClient(client -> {
            var menu = client.player.containerMenu;
            ItemStack plant = menu.getSlot(PLANT_MATTER_SLOT).getItem();
            require(
                    menu.getCarried().isEmpty()
                            && (count == 0
                                    ? plant.isEmpty()
                                    : plant.is(Items.OAK_LEAVES) && plant.getCount() == count),
                    "The client shows " + plant + " with " + menu.getCarried() + " carried");
        });
        input.world
                .getServer()
                .runOnServer(server -> {
                    var entity = server.overworld().getBlockEntity(CORE);
                    require(
                            entity instanceof IncubatorBlockEntity,
                            "No Incubator at " + CORE + ": " + entity);
                    ItemStack plant =
                            ((IncubatorBlockEntity) entity).getItem(PLANT_MATTER_CONTAINER_SLOT);
                    require(
                            count == 0
                                    ? plant.isEmpty()
                                    : plant.is(Items.OAK_LEAVES) && plant.getCount() == count,
                            "The plant matter slot holds " + plant + ", not " + count + " leaves");
                });
    }
}
