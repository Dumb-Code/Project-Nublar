package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F1.4c P15, the Incubator (Task 14). A survival player places the base of an Incubator, puts on
 * the other parts in their order with right-clicks, opens its screen with an empty hand and
 * shift-clicks a stack of oak leaves (plant matter) in the inventory, then shift-clicks the plant
 * matter slot.
 *
 * <p>Code checks, on the server: the first shift-click moves the whole stack of {@value #LEAVES}
 * leaves into the Incubator's plant matter slot and leaves the inventory slot empty; the second
 * moves it back into the inventory and leaves the plant matter slot empty. The open menu on the
 * client shows the same. Then a click on the bed with two eggs on the mouse pointer, whose button
 * is held until the new egg lies under the pointer, leaves one egg on the bed and one on the
 * pointer.
 *
 * <p>{@code f14c_p15_incubator_plant_matter.png}: the Incubator screen with the stack of oak leaves
 * in its plant matter slot (bottom left of the bed), the inventory below without the leaves, and no
 * item on the mouse pointer.
 */
public final class IncubatorShiftClickClientGameTest implements FabricClientGameTest {
    private static final BlockPos CORE = new BlockPos(4, -60, 2);
    private static final Vec3 STAND = Vec3.atBottomCenterOf(CORE).add(0, 0, -3);
    private static final int LEAVES = 16;

    /** The hotbar slot of the base, which goes on the ground; the other parts follow it. */
    private static final int FIRST_PART_SLOT = 0;

    private static final int LEAVES_SLOT = 9;
    private static final int EGGS_SLOT = 20;
    private static final int FIRST_EGG_SLOT = IncubatorMachine.SLOT_FIRST_EGG;

    /** The plant matter slot, in the menu and in the container: after the nine egg places. */
    private static final int PLANT_MATTER_SLOT = IncubatorMachine.SLOT_PLANT_MATTER;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            PlayerInput input = new PlayerInput(context, world);
            input.gameMode(GameType.SURVIVAL);
            var parts = BlockInit.INCUBATOR.partItems();
            Map<Integer, ItemStack> stacks = new HashMap<>();
            for (int part = 0; part < parts.size(); part++) {
                stacks.put(part, new ItemStack(parts.get(part).get()));
            }
            stacks.put(LEAVES_SLOT, new ItemStack(Items.OAK_LEAVES, LEAVES));
            input.give(stacks);
            input.select(FIRST_PART_SLOT);
            input.useOn(STAND, CORE.below(), Direction.UP);
            for (int part = 1; part < parts.size(); part++) {
                input.select(part);
                click(input);
                require(
                        input.stack(part).isEmpty(),
                        "The right-click did not put on " + parts.get(part).get());
            }
            input.select(FIRST_PART_SLOT);
            click(input);
            context.waitForScreen(IncubatorScreen.class);
            input.parkMouse();

            // Intake takes the whole stack in one tick. Keep all 16 available for the return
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
            placeEggWithAHeldButton(input);
            input.closeScreen();
        }
    }

    /**
     * Places one of two equal eggs with a button that stays down until the egg's slot lies under
     * the pointer. The release must not pick the egg up again.
     */
    private static void placeEggWithAHeldButton(PlayerInput input) {
        ItemStack eggs =
                IncubatorMachine.unincubatedEgg(EntityInit.TYRANNOSAURUS_REX.get())
                        .copyWithCount(2);
        input.put(Map.of(EGGS_SLOT, eggs));
        input.clickSlot(input.inventorySlot(EGGS_SLOT), GLFW.GLFW_MOUSE_BUTTON_LEFT);
        requireEggs(input, 0, 2);

        GuiPoint corner =
                input.context.computeOnClient(
                        client -> PlayerInput.corner((IncubatorScreen) client.gui.screen()));
        int x = corner.x() + IncubatorMenu.PANE_X + IncubatorFixtures.MID_PX;
        int y = corner.y() + IncubatorMenu.PANE_Y + IncubatorFixtures.MID_PY;
        input.pointAtGui(x, y);
        input.context.waitTick();
        input.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        try {
            input.context.waitFor(
                    client -> client.player.containerMenu.getSlot(FIRST_EGG_SLOT).isActive());
            // A frame moves the slot to the egg.
            input.context.waitTicks(2);
            input.context.runOnClient(client -> {
                GuiPoint slot = PlayerInput.slotCentre(client, FIRST_EGG_SLOT);
                require(
                        Math.abs(slot.x() - x) < IncubatorRules.MARKER_HALF
                                && Math.abs(slot.y() - y) < IncubatorRules.MARKER_HALF,
                        "The new egg is not under the pointer: " + slot);
            });
        } finally {
            input.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        input.sync();
        requireEggs(input, 1, 1);
        input.parkMouse();
        input.context.runOnClient(client -> {
            var menu = (IncubatorMenu) client.player.containerMenu;
            require(
                    menu.incubator().eggSpot(0) != null
                            && PlayerInput.slotCentre(client, FIRST_EGG_SLOT)
                                    .equals(new GuiPoint(x, y))
                            && ItemStack.matches(menu.getCarried(), eggs.copyWithCount(1)),
                    "The held placement lost the marker or changed the remaining egg");
        });
        ClientGameTestScreenshots.capture(input.context, "f18_shift_held_release");
    }

    private static void requireEggs(PlayerInput input, int onBed, int carried) {
        input.context.runOnClient(
                client -> requireEggs("client", client.player.containerMenu, onBed, carried));
        input.world
                .getServer()
                .runOnServer(server ->
                        requireEggs("server", input.player().containerMenu, onBed, carried));
    }

    private static void requireEggs(
            String side, AbstractContainerMenu menu, int onBed, int carried) {
        int found = menu.getSlot(FIRST_EGG_SLOT).getItem().getCount();
        require(
                found == onBed && menu.getCarried().getCount() == carried,
                "The "
                        + side
                        + " has "
                        + found
                        + " eggs on the bed and carries "
                        + menu.getCarried());
    }

    /** Clicks the pedestal, which stands in the cell west of the core. */
    private static void click(PlayerInput input) {
        input.useAt(
                STAND,
                PlayerInput.faceCentre(CORE.west(), Direction.NORTH),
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
                    ItemStack plant = ((IncubatorBlockEntity) entity).getItem(PLANT_MATTER_SLOT);
                    require(
                            count == 0
                                    ? plant.isEmpty()
                                    : plant.is(Items.OAK_LEAVES) && plant.getCount() == count,
                            "The plant matter slot holds " + plant + ", not " + count + " leaves");
                });
    }
}
