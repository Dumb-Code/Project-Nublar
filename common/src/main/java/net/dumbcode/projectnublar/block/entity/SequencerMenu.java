package net.dumbcode.projectnublar.block.entity;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.BitSet;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.container.CloneDisplaySlot;
import net.dumbcode.projectnublar.container.ToggleSlot;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequencer's menu on the machine framework, for the Sequence, Edit and Synthesis tabs of the
 * Sequencer screen. Its slots are, in this order:
 *
 * <ol>
 *   <li>the 11 machine slots of {@link SequencerMachine} (menu index = layout index), all at the
 *       pop-up place;
 *   <li>the 36 player inventory slots;
 *   <li>11 display slots ({@link CloneDisplaySlot}) that show the machine slots at their places on
 *       the tabs. A click on one opens its machine slot in the pop-up.
 * </ol>
 *
 * A machine slot or a player inventory slot is on only while the screen opens it ({@link
 * #setActive}); all start off. The data slots are the framework's, then the 17 values of the screen
 * ({@link #getDataSlot}, at the {@code DATA_} indices of {@link SequencerBlockEntity}).
 *
 * <p>The screen's buttons reach the server through {@code clickMenuButton} with the ids of {@link
 * MenuButton}; the tab ids change nothing on the server. The colour buttons of the Edit tab come in
 * a payload of their own, as they name the dinosaur that the tab shows, and go to the server hook
 * that the loader's set-up sets ({@link #setColourButtons}).
 *
 * <p>On the server the menu sends its player the Edit tab's view of the Sequencer through a second
 * hook ({@link #setViewSender}): when it opens, and at a change of the view version ({@link
 * SequencerBlockEntity#viewVersion}) or of the stored genome. Game-thread only.
 */
public final class SequencerMenu extends MachineMenu {
    /**
     * The screen sends fixed {@code clickMenuButton} ids. The tabs use 100–102 and Cancel uses 106.
     */
    public enum MenuButton {
        SEQUENCE_TAB(100),
        EDIT_TAB(101),
        SYNTH_TAB(102),
        CANCEL_SYNTH(106);

        private final int id;

        MenuButton(int id) {
            this.id = id;
        }

        /** Returns the button's wire id. */
        public int getId() {
            return this.id;
        }
    }

    /** The colour buttons of the Edit tab, which {@link #pressColourButton} takes. */
    public enum ColourButton {
        /** Rolls the palettes of the species. */
        NATURAL(0),
        /** Rolls each colour layer. */
        RANDOM(1),
        /** Gives the species default. */
        RESET(2);

        private static final ColourButton[] allButtons = values();

        /** The button on the wire, by its own id, never by its place in the enum. */
        public static final StreamCodec<ByteBuf, ColourButton> STREAM_CODEC =
                ByteBufCodecs.idMapper(ColourButton::byId, button -> button.id);

        private final int id;

        ColourButton(int id) {
            this.id = id;
        }

        private static ColourButton byId(int id) {
            for (ColourButton button : allButtons) {
                if (button.id == id) {
                    return button;
                }
            }
            throw new DecoderException("unknown colour button id " + id);
        }
    }

    /**
     * What the server does at a press of a colour button: nothing until the loader's set-up sets it
     * ({@link #setColourButtons}). Set once at set-up, read on the server thread.
     */
    private static ColourButtons colourButtons =
            (player, menu, sequencer, button, shown, shownSex) -> {};

    /**
     * What sends a player the Edit tab's view: nothing until the loader's set-up sets it ({@link
     * #setViewSender}). Set once at set-up, read on the server thread.
     */
    private static ViewSender viewSender = (player, containerId, sequencer) -> {};

    /** The drive slot. */
    public final Slot storageSlot;

    /** The DNA input slot. */
    public final Slot dnaInputSlot;

    /** The leftover slot. */
    public final Slot emptyVialOutputSlot;

    /** The water bucket slot. */
    public final Slot waterInputSlot;

    /** The bone matter slot. */
    public final Slot boneMatterInputSlot;

    /** The sugar slot. */
    public final Slot sugarInputSlot;

    /** The plant matter slot. */
    public final Slot plantMatterInputSlot;

    /** The embryo input slot of synthesis. */
    public final Slot embryoInputSlot;

    /** The synthesis output slot. */
    public final Slot synthesisOutputSlot;

    /** The computer chip upgrade slot. */
    public final Slot chipSlot;

    /** The tank upgrade slot. */
    public final Slot tankSlot;

    /** The Sequence tab's view of the drive slot. */
    public final CloneDisplaySlot storageDisplaySlot;

    /** The Sequence tab's view of the DNA input slot. */
    public final CloneDisplaySlot dnaInputDisplaySlot;

    /** The Sequence tab's view of the leftover slot. */
    public final CloneDisplaySlot emptyVialOutputDisplaySlot;

    /** The Synthesis tab's view of the water bucket slot. */
    public final CloneDisplaySlot waterInputDisplaySlot;

    /** The Synthesis tab's view of the bone matter slot. */
    public final CloneDisplaySlot boneMatterInputDisplaySlot;

    /** The Synthesis tab's view of the sugar slot. */
    public final CloneDisplaySlot sugarInputDisplaySlot;

    /** The Synthesis tab's view of the plant matter slot. */
    public final CloneDisplaySlot plantMatterInputDisplaySlot;

    /** The Synthesis tab's view of the embryo input slot. */
    public final CloneDisplaySlot embryoInputDisplaySlot;

    /** The Synthesis tab's view of the synthesis output slot. */
    public final CloneDisplaySlot synthesisOutputDisplaySlot;

    /** The Synthesis tab's view of the computer chip. */
    public final CloneDisplaySlot chipDisplaySlot;

    /** The Synthesis tab's view of the tank upgrade. */
    public final CloneDisplaySlot tankDisplaySlot;

    /** The 36 player inventory slots. */
    public final List<Slot> inventorySlots;

    private final SequencerBlockEntity sequencer;

    /** On the server the Sequencer's live values; on the client the values the server sent. */
    private final ContainerData sequencerData;

    /** The menu indices of the machine and player inventory slots that are on. */
    private final BitSet activeSlots = new BitSet();

    /** The player whose menu this is. */
    private final Player viewer;

    /** The view version of the last view sent; only the server sends one. */
    private int viewVersionSent;

    /** The stored genome at the last view sent, by identity; null before the first. */
    private @Nullable DinoData viewGenomeSent;

    /**
     * Makes the server menu; the Sequencer's block entity calls this.
     *
     * @param containerId the menu id
     * @param inventory the inventory of the player who opens the menu
     * @param sequencer the Sequencer's master block entity
     */
    public SequencerMenu(int containerId, Inventory inventory, SequencerBlockEntity sequencer) {
        super(MenuTypeInit.SEQUENCER.get(), containerId, inventory, sequencer);
        this.sequencer = sequencer;
        this.viewer = inventory.player;
        this.storageSlot = this.slots.get(SequencerMachine.SLOT_STORAGE);
        this.dnaInputSlot = this.slots.get(SequencerMachine.SLOT_DNA_INPUT);
        this.emptyVialOutputSlot = this.slots.get(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
        this.waterInputSlot = this.slots.get(SequencerMachine.SLOT_WATER);
        this.boneMatterInputSlot = this.slots.get(SequencerMachine.SLOT_BONE_MATTER);
        this.sugarInputSlot = this.slots.get(SequencerMachine.SLOT_SUGAR);
        this.plantMatterInputSlot = this.slots.get(SequencerMachine.SLOT_PLANT_MATTER);
        this.embryoInputSlot = this.slots.get(SequencerMachine.SLOT_EMBRYO_INPUT);
        this.synthesisOutputSlot = this.slots.get(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
        this.chipSlot = this.slots.get(SequencerMachine.SLOT_CHIP);
        this.tankSlot = this.slots.get(SequencerMachine.SLOT_TANK);
        this.inventorySlots =
                List.copyOf(
                        this.slots.subList(
                                SequencerMachine.SLOT_COUNT,
                                SequencerMachine.SLOT_COUNT + PLAYER_SLOT_COUNT));
        // Each page moves its slots from these places in the wide frame to the narrow ones.
        this.storageDisplaySlot = display(this.storageSlot, 11, 45);
        this.dnaInputDisplaySlot = display(this.dnaInputSlot, 27, 153);
        this.emptyVialOutputDisplaySlot = display(this.emptyVialOutputSlot, 308, 153);
        this.waterInputDisplaySlot = display(this.waterInputSlot, 49, 37);
        this.boneMatterInputDisplaySlot = display(this.boneMatterInputSlot, 49 + 236, 37);
        this.sugarInputDisplaySlot = display(this.sugarInputSlot, 49, 37 + 70);
        this.plantMatterInputDisplaySlot = display(this.plantMatterInputSlot, 49 + 236, 37 + 70);
        this.embryoInputDisplaySlot = display(this.embryoInputSlot, 129, 169);
        this.synthesisOutputDisplaySlot = display(this.synthesisOutputSlot, 205, 169);
        this.chipDisplaySlot = display(this.chipSlot, 65, 159);
        this.tankDisplaySlot = display(this.tankSlot, 86, 159);
        // The client keeps what the server sends; only the server reads the Sequencer itself.
        this.sequencerData =
                inventory.player.level().isClientSide()
                        ? new SimpleContainerData(SequencerBlockEntity.DATA_COUNT)
                        : sequencer.sequencerData();
        addDataSlots(this.sequencerData);
    }

    /**
     * Makes the client menu on the Sequencer whose master cell the server sent; the menu type's
     * factory calls this.
     *
     * @param containerId the menu id that the server sent
     * @param inventory the client player's inventory
     * @param pos the Sequencer's master cell
     * @throws IllegalStateException when the client level holds no Sequencer at {@code pos}
     */
    public SequencerMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, sequencerAt(inventory, pos));
    }

    private static SequencerBlockEntity sequencerAt(Inventory inventory, BlockPos pos) {
        if (machineAt(inventory, pos) instanceof SequencerBlockEntity sequencer) {
            return sequencer;
        }
        throw new IllegalStateException("No Sequencer block entity at " + pos + " for its menu");
    }

    /** Adds a display slot that shows a machine slot at another place; it starts on. */
    private CloneDisplaySlot display(Slot origin, int x, int y) {
        CloneDisplaySlot slot = new CloneDisplaySlot(origin, x, y);
        addSlot(slot);
        return slot;
    }

    /** Returns the Sequencer's master cell, on the client and on the server. */
    public BlockPos pos() {
        return this.sequencer.getBlockPos();
    }

    /**
     * Returns one of the screen's values: on the server the Sequencer's value now, on the client
     * the last value that the server sent.
     *
     * @param slot a {@code DATA_} index of {@link SequencerBlockEntity}
     * @return the value
     */
    public int getDataSlot(int slot) {
        return this.sequencerData.get(slot);
    }

    /**
     * Switches a slot of this menu on or off. A display slot keeps its own switch; a machine slot
     * or a player inventory slot is on while its menu index is in this menu's set. The screen calls
     * it on the client; a slot that is off is neither drawn nor clicked.
     *
     * @param slot a slot of this menu
     * @param active true to switch it on
     */
    public void setActive(Slot slot, boolean active) {
        if (slot instanceof ToggleSlot toggle) {
            toggle.setActive(active);
        } else {
            this.activeSlots.set(slot.index, active);
        }
    }

    /** Returns true while the screen has the machine or player inventory slot switched on. */
    @Override
    protected boolean isSlotActive(int menuIndex) {
        return this.activeSlots.get(menuIndex);
    }

    /**
     * Cancels a run for {@link MenuButton#CANCEL_SYNTH}. Accepts the tab ids and does nothing for
     * them.
     *
     * @return true for a tab or Cancel
     */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == MenuButton.CANCEL_SYNTH.getId()) {
            this.sequencer.cancelSynthesis();
            return true;
        }
        return id == MenuButton.SEQUENCE_TAB.getId()
                || id == MenuButton.EDIT_TAB.getId()
                || id == MenuButton.SYNTH_TAB.getId();
    }

    /**
     * Hands a press of a colour button to the server hook ({@link #setColourButtons}). The server
     * thread only.
     *
     * @param player the player of this menu
     * @param button the colour button
     * @param shown the dinosaur that the player's Edit tab shows, which the Sequencer allows
     *     ({@link SequencerBlockEntity#checkShown})
     * @param shownSex the sex that the preview of the tab draws
     */
    public void pressColourButton(
            ServerPlayer player, ColourButton button, EntityType<?> shown, Gender shownSex) {
        colourButtons.press(player, this, this.sequencer, button, shown, shownSex);
    }

    /** Sends everything to the client as the framework does, then the Edit tab's view. */
    @Override
    public void sendAllDataToRemote() {
        super.sendAllDataToRemote();
        sendView();
    }

    /**
     * Sends the changes as the framework does, and the Edit tab's view when the view version or the
     * stored genome is not the one of the last view sent: one int and one reference compare.
     */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.viewer instanceof ServerPlayer
                && (this.sequencer.viewVersion() != this.viewVersionSent
                        || this.sequencer.getDinoData() != this.viewGenomeSent)) {
            sendView();
        }
    }

    private void sendView() {
        if (this.viewer instanceof ServerPlayer player) {
            this.viewVersionSent = this.sequencer.viewVersion();
            this.viewGenomeSent = this.sequencer.getDinoData();
            viewSender.send(player, this.containerId, this.sequencer);
        }
    }

    /**
     * Sets what the server does at a press of a colour button. Each loader's common set-up sets it
     * once, so this class names no class of the network packages (no package cycle).
     *
     * @param handler answers each press of a {@link ColourButton}
     */
    public static void setColourButtons(ColourButtons handler) {
        colourButtons = Objects.requireNonNull(handler, "handler");
    }

    /**
     * Sets what sends a player the Edit tab's view of the Sequencer, as {@link #setColourButtons}
     * does for the colour buttons: each loader's common set-up sets it once.
     *
     * @param sender sends the view to the player of one menu
     */
    public static void setViewSender(ViewSender sender) {
        viewSender = Objects.requireNonNull(sender, "sender");
    }

    /** Sends the player of an open Sequencer menu the Edit tab's view (F1.5b Task 16). */
    @FunctionalInterface
    public interface ViewSender {
        /**
         * Sends the view on the server thread.
         *
         * @param player the player of the menu
         * @param containerId the menu's id
         * @param sequencer the Sequencer of the menu
         */
        void send(ServerPlayer player, int containerId, SequencerBlockEntity sequencer);
    }

    /** The server's answer to a press of a colour button of the Edit tab (F1.5 Task 11). */
    @FunctionalInterface
    public interface ColourButtons {
        /**
         * Answers one press on the server thread. It sends the player a colour try and changes no
         * state: the genome changes only through the checked edit packet.
         *
         * @param player the player who pressed
         * @param menu the player's open Sequencer menu
         * @param sequencer the Sequencer of the menu
         * @param button the colour button
         * @param shown the dinosaur that the player's Edit tab shows
         * @param shownSex the sex that the preview of the tab draws
         */
        void press(
                ServerPlayer player,
                SequencerMenu menu,
                SequencerBlockEntity sequencer,
                ColourButton button,
                EntityType<?> shown,
                Gender shownSex);
    }
}
