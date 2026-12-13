package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F1.4c P15, the Sequencer (Task 22). A survival player opens a placed Sequencer, clicks its drive
 * slot on the Sequence tab, shift-clicks a Hard Drive from the inventory into the pop-up and closes
 * the pop-up with a click outside the frame. Then the player shift-clicks the drive's slot on the
 * page. On the Synthesis tab the player shift-clicks the slot of the output test tube.
 *
 * <p>The output tube stands for the result of a synthesis run: the test puts it into the machine's
 * output slot on the server, because only a full run makes one and this line is about the
 * shift-click, not the run.
 *
 * <p>Code checks: after the shift-click on the drive's page slot the drive is in the player's
 * inventory on the server and the machine's drive slot is empty; after the shift-click on the
 * output slot the tube is in the inventory and the machine's output slot is empty. Each time,
 * {@value #POPUP_WAIT_TICKS} ticks later (more than the pop-up's outline time), no pop-up frame, no
 * outline and no dim show, and no inventory slot of the pop-up is switched on.
 *
 * <p>{@code f14c_p15_sequencer_drive_out.png}: the Sequence tab right after the shift-click: the
 * drive slot is empty (the "Insert a drive" look), no pop-up, no dim over the page.
 */
public final class SequencerShiftClickClientGameTest implements FabricClientGameTest {
    private static final Identifier SLOT_DIALOG = Constants.modLoc("machine/slot_dialog");
    private static final Identifier POPUP_OUTLINE = Constants.modLoc("sequencer/popup_outline");
    private static final int POPUP_DIM_RGB = 0xFF_04_0A_10;
    private static final int POPUP_WAIT_TICKS = 12;
    private static final int DRIVE_SLOT = 9;
    private static final GuiPoint AWAY = new GuiPoint(2, 2);
    private static final int SYNTHESIS_TAB_X = 305;
    private static final int TAB_Y = 10;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            ProcessorScene scene = new ProcessorScene(context, world);
            PlayerInput input = new PlayerInput(context, world);
            fixture.view(4.5, -60, -3.5, 1.0);
            world.getServer()
                    .runOnServer(server ->
                            MachineChainClientGameTest.placeSequencer(
                                    server.overworld(), Fixture.MASTER));
            Fixture.waitForMachine(context, Fixture.MASTER, BlockInit.SEQUENCER.block().get());
            input.gameMode(GameType.SURVIVAL);
            input.give(Map.of(DRIVE_SLOT, new ItemStack(ItemInit.HARD_DRIVE.get())));
            try (Restore _ = scene.reducedMotion()) {
                input.select(0);
                input.useAt(
                        new Vec3(4.5, -60, -3.5),
                        PlayerInput.faceCentre(Fixture.MASTER, Direction.NORTH),
                        hit -> hit.getBlockPos().closerThan(Fixture.MASTER, 4));
                context.waitForScreen(SequencerScreen.class);
                input.parkMouse();
                insertDrive(input);
                driveOut(input);
                tubeOut(input);
                input.closeScreen();
            }
        }
    }

    /** Opens the drive's pop-up, shift-clicks the drive in, closes the pop-up outside. */
    private static void insertDrive(PlayerInput input) {
        int display =
                input.context.computeOnClient(
                        client -> screen(client).getMenu().storageDisplaySlot.index);
        input.clickSlot(display, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        input.context.waitFor(client ->
                GuiProbe.hasSprite(
                        client,
                        GuiProbe.screen(client, screen(client), AWAY.x(), AWAY.y()),
                        SLOT_DIALOG));
        input.shiftClickSlot(input.inventorySlot(DRIVE_SLOT));
        input.pointAtGui(AWAY.x(), AWAY.y());
        input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        input.sync();
        input.world
                .getServer()
                .runOnServer(server ->
                        require(
                                sequencer(server.overworld().getBlockEntity(Fixture.MASTER))
                                        .getItem(SequencerMachine.SLOT_STORAGE)
                                        .is(ItemInit.HARD_DRIVE.get()),
                                "The shift-click in the pop-up did not put the drive in the Sequencer"));
        input.context.waitTicks(POPUP_WAIT_TICKS);
        input.context.runOnClient(client -> requireNoPopup(client, "Closing the drive pop-up"));
    }

    private static void driveOut(PlayerInput input) {
        int display =
                input.context.computeOnClient(
                        client -> screen(client).getMenu().storageDisplaySlot.index);
        input.shiftClickSlot(display);
        input.parkMouse();
        input.context.waitTicks(POPUP_WAIT_TICKS);
        input.world
                .getServer()
                .runOnServer(server ->
                        require(
                                sequencer(server.overworld().getBlockEntity(Fixture.MASTER))
                                        .getItem(SequencerMachine.SLOT_STORAGE)
                                        .isEmpty(),
                                "The shift-click on the drive's slot left the drive in the Sequencer"));
        int drives = input.count(stack -> stack.is(ItemInit.HARD_DRIVE.get()));
        require(drives == 1, "The inventory holds " + drives + " drives after the shift-click");
        input.context.runOnClient(client -> {
            requireNoPopup(client, "The shift-click on the drive's slot");
            require(
                    !screen(client).getMenu().storageDisplaySlot.hasItem(),
                    "The drive's page slot still shows a drive");
        });
        ClientGameTestScreenshots.capture(input.context, "f14c_p15_sequencer_drive_out");
    }

    private static void tubeOut(PlayerInput input) {
        GuiPoint tab =
                input.context.computeOnClient(client ->
                        new GuiPoint(
                                screen(client).leftPos() + SYNTHESIS_TAB_X,
                                screen(client).topPos() + TAB_Y));
        input.pointAtGui(tab.x(), tab.y());
        input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        input.sync();
        ItemStack tube = tube();
        input.world
                .getServer()
                .runOnServer(server ->
                        sequencer(server.overworld().getBlockEntity(Fixture.MASTER))
                                .setItem(SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT, tube.copy()));
        input.context.waitFor(
                client -> screen(client).getMenu().dnaTestTubeOutputDisplaySlot.hasItem());
        int display =
                input.context.computeOnClient(
                        client -> screen(client).getMenu().dnaTestTubeOutputDisplaySlot.index);
        input.shiftClickSlot(display);
        input.parkMouse();
        input.context.waitTicks(POPUP_WAIT_TICKS);
        input.world
                .getServer()
                .runOnServer(server ->
                        require(
                                sequencer(server.overworld().getBlockEntity(Fixture.MASTER))
                                        .getItem(SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT)
                                        .isEmpty(),
                                "The shift-click on the output slot left the tube in the Sequencer"));
        int tubes = input.count(stack -> ItemStack.isSameItemSameComponents(stack, tube));
        require(tubes == 1, "The inventory holds " + tubes + " output tubes after the shift-click");
        input.context.runOnClient(
                client -> requireNoPopup(client, "The shift-click on the output slot"));
    }

    private static ItemStack tube() {
        DNAData data = new DNAData();
        data.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        data.setDnaPercentage(1.0);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        data.saveTo(tube);
        return tube;
    }

    /** Requires no pop-up frame, outline or dim, and no switched-on pop-up inventory slot. */
    private static void requireNoPopup(Minecraft client, String action) {
        SequencerScreen screen = screen(client);
        GuiRenderState state = GuiProbe.screen(client, screen, AWAY.x(), AWAY.y());
        require(
                !GuiProbe.hasSprite(client, state, SLOT_DIALOG)
                        && !GuiProbe.hasSprite(client, state, POPUP_OUTLINE),
                action + " opened a pop-up");
        require(
                screen.getMenu().inventorySlots.stream().noneMatch(Slot::isActive),
                action + " switched the pop-up's inventory slots on");
        var area = new ScreenRectangle(0, 0, screen.width, screen.height);
        boolean[] dim = {false};
        state.forEachElement(
                element -> {
                    if (element instanceof ColoredRectangleRenderState fill
                            && area.equals(fill.bounds())
                            && ARGB.opaque(fill.col1()) == POPUP_DIM_RGB
                            && ARGB.alpha(fill.col1()) > 0) {
                        dim[0] = true;
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        require(!dim[0], action + " dimmed the page");
    }

    private static SequencerScreen screen(Minecraft client) {
        require(client.gui.screen() instanceof SequencerScreen, "Expected the Sequencer screen");
        return (SequencerScreen) client.gui.screen();
    }

    private static SequencerBlockEntity sequencer(Object entity) {
        require(entity instanceof SequencerBlockEntity, "No Sequencer at " + Fixture.MASTER);
        return (SequencerBlockEntity) entity;
    }
}
