package net.dumbcode.projectnublar.block.entity;

import java.util.BitSet;
import java.util.List;
import net.dumbcode.projectnublar.container.CloneDisplaySlot;
import net.dumbcode.projectnublar.container.ToggleSlot;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;

/**
 * The Sequencer's menu on the machine framework, for the Sequence, Edit and Synthesis tabs of the
 * Sequencer screen. Its slots are, in this order:
 *
 * <ol>
 *   <li>the 11 machine slots of {@link SequencerMachine} (menu index = layout index), all at the
 *       pop-up place;
 *   <li>the 36 player inventory slots;
 *   <li>9 display slots ({@link CloneDisplaySlot}) that show the first 9 machine slots at their
 *       places on the tabs. A click on one opens its machine slot in the pop-up.
 * </ol>
 *
 * A machine slot or a player inventory slot is on only while the screen opens it ({@link
 * #setActive}); all start off, so the chip and the tank slot, which the screen never opens, stay
 * hidden. The data slots are the framework's, then the 11 values of the screen ({@link
 * #getDataSlot}, at the {@code DATA_} indices of {@link SequencerBlockEntity}).
 *
 * <p>The screen's buttons reach the server through {@code clickMenuButton} with the ids of {@link
 * MenuButton}; the tab ids change nothing on the server. Game-thread only.
 */
public final class SequencerMenu extends MachineMenu {
    /**
     * The {@code clickMenuButton} ids sent by the Sequencer screen. The numeric wire values
     * (99–102) are a frozen network contract.
     */
    public enum MenuButton {
        TOGGLE_SYNTH(99),
        SEQUENCE_TAB(100),
        EDIT_TAB(101),
        SYNTH_TAB(102);

        private final int id;

        MenuButton(int id) {
            this.id = id;
        }

        /** Returns the button's wire id. */
        public int getId() {
            return this.id;
        }
    }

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

    /** The empty test tube slot. */
    public final Slot emptyVialInputSlot;

    /** The synthesis output slot. */
    public final Slot dnaTestTubeOutputSlot;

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

    /** The Synthesis tab's view of the empty test tube slot. */
    public final CloneDisplaySlot emptyVialInputDisplaySlot;

    /** The Synthesis tab's view of the synthesis output slot. */
    public final CloneDisplaySlot dnaTestTubeOutputDisplaySlot;

    /** The 36 player inventory slots. */
    public final List<Slot> inventorySlots;

    private final SequencerBlockEntity sequencer;

    /** On the server the Sequencer's live values; on the client the values the server sent. */
    private final ContainerData sequencerData;

    /** The menu indices of the machine and player inventory slots that are on. */
    private final BitSet activeSlots = new BitSet();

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
        this.storageSlot = this.slots.get(SequencerMachine.SLOT_STORAGE);
        this.dnaInputSlot = this.slots.get(SequencerMachine.SLOT_DNA_INPUT);
        this.emptyVialOutputSlot = this.slots.get(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
        this.waterInputSlot = this.slots.get(SequencerMachine.SLOT_WATER);
        this.boneMatterInputSlot = this.slots.get(SequencerMachine.SLOT_BONE_MATTER);
        this.sugarInputSlot = this.slots.get(SequencerMachine.SLOT_SUGAR);
        this.plantMatterInputSlot = this.slots.get(SequencerMachine.SLOT_PLANT_MATTER);
        this.emptyVialInputSlot = this.slots.get(SequencerMachine.SLOT_EMPTY_TUBE_INPUT);
        this.dnaTestTubeOutputSlot = this.slots.get(SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT);
        this.inventorySlots =
                List.copyOf(
                        this.slots.subList(
                                SequencerMachine.SLOT_COUNT,
                                SequencerMachine.SLOT_COUNT + PLAYER_SLOT_COUNT));
        // The places in the wide frame; the Sequence tab moves its three slots in the narrow one.
        this.storageDisplaySlot = display(this.storageSlot, 11, 45);
        this.dnaInputDisplaySlot = display(this.dnaInputSlot, 27, 153);
        this.emptyVialOutputDisplaySlot = display(this.emptyVialOutputSlot, 308, 153);
        this.waterInputDisplaySlot = display(this.waterInputSlot, 49, 37);
        this.boneMatterInputDisplaySlot = display(this.boneMatterInputSlot, 49 + 236, 37);
        this.sugarInputDisplaySlot = display(this.sugarInputSlot, 49, 37 + 70);
        this.plantMatterInputDisplaySlot = display(this.plantMatterInputSlot, 49 + 236, 37 + 70);
        this.emptyVialInputDisplaySlot = display(this.emptyVialInputSlot, 129, 169);
        this.dnaTestTubeOutputDisplaySlot = display(this.dnaTestTubeOutputSlot, 129 + 76, 169);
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
     * Switches synthesis on or off for {@link MenuButton#TOGGLE_SYNTH}; accepts the tab ids and
     * does nothing for them.
     *
     * @return true for an id of {@link MenuButton}
     */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == MenuButton.TOGGLE_SYNTH.getId()) {
            this.sequencer.toggleSynth();
            return true;
        }
        return id == MenuButton.SEQUENCE_TAB.getId()
                || id == MenuButton.EDIT_TAB.getId()
                || id == MenuButton.SYNTH_TAB.getId();
    }
}
