package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.sequencer.screen.BeginButton;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A player at a Sequencer: opens its screen with a right-click, chooses a tab with a click and
 * moves stacks through the slot pop-up with the mouse. GameTest thread only.
 */
final class SequencerPlayer {
    /** The left edges of the tabs on the frame, from the screen's left edge, and their row. */
    static final int SEQUENCE_TAB_X = 131;

    static final int SYNTHESIS_TAB_X = 305;
    static final int TAB_Y = 10;
    static final GuiPoint AWAY = new GuiPoint(2, 2);
    private static final int BEGIN_TIMEOUT_TICKS = 100;
    private static final int COVERED_TICKS = 20;
    private static final Identifier SLOT_DIALOG = Constants.modLoc("machine/slot_dialog");

    final PlayerInput input;

    SequencerPlayer(PlayerInput input) {
        this.input = input;
    }

    /** A Hard Drive with a dinosaur that Begin can pick on a fresh Sequencer. */
    static ItemStack synthesisDrive() {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        sample.setDnaPercentage(1.0);
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY.withSample(sample).saveTo(drive);
        return drive;
    }

    /**
     * A bird Embryo Syringe of a chicken, as a draw from a chicken gives it: synthesis takes it.
     */
    static ItemStack birdEmbryo() {
        ItemStack embryo = new ItemStack(ItemInit.SYRINGE.get());
        embryo.set(DataComponentInit.EMBRYO.get(), true);
        embryo.set(DataComponentInit.EMBRYO_DONOR.get(), EntityTypes.CHICKEN);
        return embryo;
    }

    /**
     * Rigs the Sequencer at {@code master} for a synthesis run beside a sequencing run ({@link
     * SequencerMachine#rigSynthesis} and {@link SequencerMachine#rigOtherSample}), waits until its
     * first intake lets Begin start, and begins on the server. Both jobs then work.
     */
    static void beginRiggedSynthesis(TestSingleplayerContext world, BlockPos master) {
        var server = world.getServer();
        server.runOnServer(game -> {
            SequencerBlockEntity machine = sequencer(game, master);
            SequencerMachine.rigSynthesis(machine);
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        });
        server.waitFor(game -> sequencer(game, master).canSynth(), BEGIN_TIMEOUT_TICKS);
        server.runOnServer(game ->
                require(
                        sequencer(game, master).beginSynthesis(null)
                                && sequencer(game, master).isSynthesizing(),
                        "Begin did not start the rigged synthesis"));
    }

    private static SequencerBlockEntity sequencer(MinecraftServer server, BlockPos master) {
        require(
                server.overworld().getBlockEntity(master) instanceof SequencerBlockEntity,
                "Missing the Sequencer at " + master);
        return (SequencerBlockEntity) server.overworld().getBlockEntity(master);
    }

    /** Right-clicks the Sequencer's front from {@code feet} and waits for its screen. */
    void open(BlockPos master, Vec3 feet) {
        this.input.useAt(
                feet,
                PlayerInput.faceCentre(master, Direction.NORTH),
                hit -> hit.getBlockPos().closerThan(master, 4));
        this.input.context.waitForScreen(SequencerScreen.class);
        this.input.parkMouse();
    }

    /**
     * Lays another screen over the open Sequencer for a second and goes back to it, as a dialog of
     * the server does. The menu stays open, and the server sends nothing again.
     */
    void coverAndReturn() {
        var context = this.input.context;
        SequencerScreen sequencer =
                context.computeOnClient(client -> {
                    SequencerScreen open = screen(client);
                    client.gui.setScreen(new Cover());
                    return open;
                });
        context.waitForScreen(Cover.class);
        context.waitTicks(COVERED_TICKS);
        context.runOnClient(client -> {
            require(
                    client.player.containerMenu == sequencer.getMenu(),
                    "The other screen closed the menu of the Sequencer");
            client.gui.setScreen(sequencer);
        });
        context.waitForScreen(SequencerScreen.class);
        this.input.parkMouse();
    }

    /** Clicks a tab of the frame. */
    void tab(int tabX) {
        GuiPoint tab =
                this.input.context.computeOnClient(client ->
                        new GuiPoint(
                                screen(client).leftPos() + tabX, screen(client).topPos() + TAB_Y));
        click(tab);
    }

    /** Clicks a place in GUI pixels with the left button and waits for both sides. */
    void click(GuiPoint point) {
        this.input.pointAtGui(point.x(), point.y());
        this.input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.input.sync();
    }

    /**
     * Opens a page slot's pop-up with a click, shift-clicks the stack of an inventory slot into it
     * and closes the pop-up with a click outside the frame.
     */
    void insert(Function<SequencerMenu, Slot> display, int inventoryIndex) {
        openPopup(display);
        this.input.shiftClickSlot(this.input.inventorySlot(inventoryIndex));
        closePopup();
    }

    /**
     * Opens a page slot's pop-up with a click, takes the machine slot's stack with the mouse into
     * an empty inventory slot and closes the pop-up with a click outside the frame.
     */
    void remove(
            Function<SequencerMenu, Slot> display,
            Function<SequencerMenu, Slot> machine,
            int inventoryIndex) {
        openPopup(display);
        int slot =
                this.input.context.computeOnClient(
                        client -> machine.apply(screen(client).getMenu()).index);
        this.input.clickSlot(slot, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.input.clickSlot(this.input.inventorySlot(inventoryIndex), GLFW.GLFW_MOUSE_BUTTON_LEFT);
        closePopup();
    }

    /** Clicks a page slot and waits until its pop-up's frame shows. */
    void openPopup(Function<SequencerMenu, Slot> display) {
        int slot =
                this.input.context.computeOnClient(
                        client -> display.apply(screen(client).getMenu()).index);
        this.input.clickSlot(slot, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.input.context.waitFor(SequencerPlayer::showsPopup);
    }

    /** Closes the pop-up with a click outside the frame and waits until it is gone. */
    void closePopup() {
        click(AWAY);
        this.input.context.waitFor(client -> !showsPopup(client));
    }

    /**
     * Waits until the Begin button of the Synthesis tab takes clicks, then clicks it. Begin stays
     * off until the server has taken every input and names no reason.
     */
    void begin() {
        try {
            this.input.context.waitFor(
                    client -> {
                        BeginButton button = beginButton(client);
                        return button.visible && button.active;
                    },
                    BEGIN_TIMEOUT_TICKS);
        } catch (AssertionError timeout) {
            throw new IllegalStateException("The Begin button stayed off", timeout);
        }
        GuiPoint centre =
                this.input.context.computeOnClient(client -> {
                    BeginButton button = beginButton(client);
                    return new GuiPoint(
                            button.getX() + button.getWidth() / 2,
                            button.getY() + button.getHeight() / 2);
                });
        click(centre);
    }

    private static BeginButton beginButton(Minecraft client) {
        for (var child : screen(client).children()) {
            if (child instanceof BeginButton button) {
                return button;
            }
        }
        throw new IllegalStateException("The Synthesis tab shows no Begin button");
    }

    static boolean showsPopup(Minecraft client) {
        SequencerScreen screen = screen(client);
        return GuiProbe.hasSprite(
                client, GuiProbe.screen(client, screen, AWAY.x(), AWAY.y()), SLOT_DIALOG);
    }

    static SequencerScreen screen(Minecraft client) {
        require(client.gui.screen() instanceof SequencerScreen, "Expected the Sequencer screen");
        return (SequencerScreen) client.gui.screen();
    }

    /** An empty screen that does not stop the game. */
    private static final class Cover extends Screen {
        private Cover() {
            super(Component.empty());
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
