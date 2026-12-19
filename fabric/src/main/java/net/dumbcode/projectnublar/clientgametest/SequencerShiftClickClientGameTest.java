package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.registry.BlockInit;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F1.4c P15, the Sequencer (Task 22). A survival player opens a placed Sequencer, clicks its drive
 * slot on the Sequence tab, shift-clicks a Hard Drive from the inventory into the pop-up and closes
 * the pop-up with a click outside the frame. Then the player shift-clicks the drive's slot on the
 * page. The player puts the sequenced drive back, clicks the Synthesis tab and moves water, bone
 * meal, sugar, leaves and a chicken Embryo Syringe into their slots through the pop-ups. With turbo
 * on, clicking Begin (once it is on) runs synthesis for {@value MachineTurbo#RUN_TIME_TICKS} ticks
 * and puts a dinosaur-embryo syringe in the output slot. The player shift-clicks the slot of that
 * output syringe.
 *
 * <p>Code checks: the click on the Synthesis tab shows that tab. After the shift-click on the
 * drive's page slot the drive is in the player's inventory on the server and the machine's drive
 * slot is empty; after the shift-click on the output slot the syringe is in the inventory and the
 * machine's output slot is empty. Each time, {@value #POPUP_WAIT_TICKS} ticks later (more than the
 * pop-up's outline time), no pop-up frame, no outline and no dim show, and no inventory slot of the
 * pop-up is switched on.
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
    private static final int WATER_INDEX = 20;
    private static final int BONE_INDEX = 21;
    private static final int SUGAR_INDEX = 22;
    private static final int LEAVES_INDEX = 23;
    private static final int TUBE_INDEX = 24;
    private static final int INGREDIENTS = 16;
    private static final int RUN_TIMEOUT_TICKS = 200;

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
            input.give(Map.of(DRIVE_SLOT, SequencerPlayer.synthesisDrive()));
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
        require(input.stack(DRIVE_SLOT).isEmpty(), "The drive stayed in the inventory");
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

    /**
     * Chooses the Synthesis tab with a click, makes an output syringe with a turbo run that the
     * player loads and starts, and shift-clicks the output slot.
     */
    private static void tubeOut(PlayerInput input) {
        SequencerPlayer player = new SequencerPlayer(input);
        int drive = input.slots(stack -> stack.is(ItemInit.HARD_DRIVE.get())).getFirst();
        player.insert(menu -> menu.storageDisplaySlot, drive);
        player.tab(SequencerPlayer.SYNTHESIS_TAB_X);
        input.context.runOnClient(client -> {
            var menu = screen(client).getMenu();
            require(
                    menu.waterInputDisplaySlot.isActive() && !menu.storageDisplaySlot.isActive(),
                    "The click on the Synthesis tab did not show it");
        });
        ItemStack tube = synthesize(input, player);
        input.context.waitFor(
                client -> screen(client).getMenu().synthesisOutputDisplaySlot.hasItem());
        int display =
                input.context.computeOnClient(
                        client -> screen(client).getMenu().synthesisOutputDisplaySlot.index);
        input.shiftClickSlot(display);
        input.parkMouse();
        input.context.waitTicks(POPUP_WAIT_TICKS);
        input.world
                .getServer()
                .runOnServer(server ->
                        require(
                                sequencer(server.overworld().getBlockEntity(Fixture.MASTER))
                                        .getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)
                                        .isEmpty(),
                                "The shift-click on the output slot left the syringe in the"
                                        + " Sequencer"));
        int tubes = input.count(stack -> ItemStack.isSameItemSameComponents(stack, tube));
        require(
                tubes == 1,
                "The inventory holds " + tubes + " output syringes after the shift-click");
        input.context.runOnClient(
                client -> requireNoPopup(client, "The shift-click on the output slot"));
    }

    /**
     * Moves the synthesis inputs into their slots through the pop-ups, clicks Begin with turbo on
     * (each run takes {@value MachineTurbo#RUN_TIME_TICKS} ticks) and returns the output syringe.
     */
    private static ItemStack synthesize(PlayerInput input, SequencerPlayer player) {
        input.put(
                Map.of(
                        WATER_INDEX, new ItemStack(Items.WATER_BUCKET),
                        BONE_INDEX, new ItemStack(Items.BONE_MEAL, INGREDIENTS),
                        SUGAR_INDEX, new ItemStack(Items.SUGAR, INGREDIENTS),
                        LEAVES_INDEX, new ItemStack(Items.OAK_LEAVES, INGREDIENTS),
                        TUBE_INDEX, SequencerPlayer.birdEmbryo()));
        player.insert(menu -> menu.waterInputDisplaySlot, WATER_INDEX);
        player.insert(menu -> menu.boneMatterInputDisplaySlot, BONE_INDEX);
        player.insert(menu -> menu.sugarInputDisplaySlot, SUGAR_INDEX);
        player.insert(menu -> menu.plantMatterInputDisplaySlot, LEAVES_INDEX);
        player.insert(menu -> menu.embryoInputDisplaySlot, TUBE_INDEX);
        var server = input.world.getServer();
        boolean turbo = server.computeOnServer(game -> MachineTurbo.isOn());
        server.runOnServer(game -> MachineTurbo.set(true));
        try {
            player.begin();
            server.waitFor(
                    game ->
                            !sequencer(game.overworld().getBlockEntity(Fixture.MASTER))
                                    .getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)
                                    .isEmpty(),
                    RUN_TIMEOUT_TICKS);
        } finally {
            server.runOnServer(game -> MachineTurbo.set(turbo));
        }
        ItemStack tube =
                server.computeOnServer(game ->
                        sequencer(game.overworld().getBlockEntity(Fixture.MASTER))
                                .getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)
                                .copy());
        require(DNADataItem.isDinoEmbryo(tube), "The synthesis run gave " + tube);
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
