package net.dumbcode.projectnublar.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The menu of a framework machine, built from its layout record. Its slots are, in this order:
 * one {@link MachineSlot} per layout entry (menu index = layout index), the 27 slots of the
 * player's main inventory and the 9 hotbar slots, placed from the layout's {@code inventoryX} and
 * {@code inventoryY}. Its data slots are the machine's {@link MachineBlockEntity#menuData()}, at
 * the {@code DATA_} indices of this class; their count comes from the machine's definition
 * ({@link #dataSlotCount}), so the client menu and the server menu have the same count.
 * <p>
 * The menu stays valid only while its block entity still stands at its position and the player's
 * eyes are at most {@link #TAB_REACH_BLOCKS} blocks from the centre of its master cell (D434: the
 * screen closes when the player is more than 8 blocks away), the same test as a tab's reach
 * ({@link #isInTabReach}). Shift-click moves a machine slot's stack into the player inventory,
 * and a player stack into the machine slots that take it. A subclass may add slots after the
 * player inventory; shift-click never moves a stack onto them.
 * <p>
 * <b>Slots that are off.</b> A machine slot or a player inventory slot is on while
 * {@link #isSlotActive} says so (default: always). A screen neither draws a slot that is off nor
 * lets the player click it; a screen with pop-up slots overrides the hook.
 * <p>
 * <b>Linked-machine tabs.</b> The server menu shows one tab per machine of the machine's network
 * ({@link MachineBlockEntity#linkedMachines()}) that stands assembled in a loaded chunk
 * ({@link #loadedMachineAt}), in chain order, at most {@link MachineTabsPayload#MAX_TABS}. It
 * sends them in a {@link MachineTabsPayload} once the menu opens, then checks them every
 * {@link #TAB_CHECK_TICKS} ticks and sends them again when they changed. A tab is in reach
 * ({@link #isInTabReach}) when the player's eyes are at most {@link #TAB_REACH_BLOCKS} blocks
 * from the centre of the machine's master cell (D475); beyond that the tab says "Too far". The
 * open machine's own tab is always in reach while its menu is valid, because both use that test.
 * The client menu keeps the tabs that the server sent ({@link #tabs}).
 * <p>
 * <b>Screen open.</b> On the server the menu tells its machine when it opens
 * ({@link #sendAllDataToRemote}) and when it is removed ({@link #removed}), once each, so the
 * machine counts the players that have its screen open ({@link MachineBlockEntity#screenOpen}).
 * <p>
 * A machine package subclasses it with its menu type. Its client constructor finds the machine
 * with {@link #machineAt}, from the position that {@code IPlatformHelper.openMenu} sends; the
 * server opens every machine menu through {@link #open}, which sends the master's block first.
 * Game-thread only.
 */
public abstract class MachineMenu extends AbstractContainerMenu {
    /** The data slot of the machine's issue bits, one bit per {@code MachineIssue}. */
    public static final int DATA_ISSUES = 0;
    /**
     * The data slot of the machine's state flags: {@link MachineBlockEntity#FLAG_ACTIVE} and
     * {@link MachineBlockEntity#FLAG_POWERED}.
     */
    public static final int DATA_FLAGS = 1;
    /** The data slot of the energy buffer's fill, in per-mille of its capacity. */
    public static final int DATA_ENERGY_PER_MILLE = 2;
    /** The data slot of the first task's progress in per-mille; the next tasks follow it. */
    public static final int DATA_FIRST_TASK = 3;
    /** The ticks between two checks of the linked-machine tabs on the server. */
    public static final int TAB_CHECK_TICKS = 20;
    /**
     * The most blocks from the player's eyes to the centre of a machine's master cell at which
     * its tab is in reach and its open menu stays valid (D434 and D475: "more than 8 blocks away"
     * is too far).
     */
    public static final int TAB_REACH_BLOCKS = 8;
    private static final double TAB_REACH_SQUARED = (double) TAB_REACH_BLOCKS * TAB_REACH_BLOCKS;
    /** The player inventory slots of the menu: the 27 main inventory slots, then the hotbar. */
    public static final int PLAYER_SLOT_COUNT = 36;
    /** The rows of the player's main inventory. */
    private static final int INVENTORY_ROWS = 3;
    /** The slots of one inventory row and of the hotbar. */
    private static final int INVENTORY_COLUMNS = 9;
    /** The distance between two slots, in GUI pixels. */
    private static final int SLOT_SPACING = 18;
    /** The distance from the top of the main inventory to the hotbar, as in vanilla. */
    private static final int HOTBAR_OFFSET_Y = 58;

    /**
     * What the client does with each tab list that the server sends ({@link #acceptClientTabs});
     * nothing until the client set-up sets it. Set and read on the client thread only.
     */
    private static Consumer<MachineTabsPayload> clientTabsListener = payload -> {
    };

    private final MachineBlockEntity machine;
    private final int machineSlotCount;
    /** On the server the machine's live values; on the client the values the server sent. */
    private final ContainerData data;
    /** The player whose menu this is. */
    private final Player player;
    /** On the server the tabs last sent; on the client the tabs that the server sent. */
    private List<MachineTabsPayload.Tab> tabs = List.of();
    /** The game time of the next tab check on the server. */
    private long nextTabCheckAt;
    /**
     * True from the server menu's open until its {@link #removed}: the machine counts this menu
     * among its open screens ({@link MachineBlockEntity#screenOpen}). False on the client.
     */
    private boolean countedOpen;

    /**
     * Adds the machine slots, the player inventory and the data slots.
     *
     * @param type        the machine's menu type
     * @param containerId the menu id
     * @param inventory   the inventory of the player who opens the menu
     * @param machine     the machine's master block entity; on the client, the one at the
     *                    position the server sent
     * @throws IllegalArgumentException when the machine has fewer slots than its layout
     */
    protected MachineMenu(MenuType<?> type, int containerId, Inventory inventory,
            MachineBlockEntity machine) {
        super(type, containerId);
        this.machine = Objects.requireNonNull(machine, "machine");
        this.player = inventory.player;
        MachineLayout layout = machine.definition().layout();
        checkContainerSize(machine, layout.slots().size());
        // The slots read the hook only when a screen asks them, after the subclass is built.
        IntPredicate active = this::isSlotActive;
        for (Slot slot : machineSlots(machine.definition(), machine, active)) {
            addSlot(slot);
        }
        this.machineSlotCount = layout.slots().size();
        addPlayerSlots(inventory, layout.inventoryX(), layout.inventoryY(), active);
        // The client keeps what the server sends; only the server reads the machine itself.
        this.data = inventory.player.level().isClientSide()
                ? new SimpleContainerData(dataSlotCount(machine.definition()))
                : machine.menuData();
        addDataSlots(this.data);
    }

    /**
     * Returns the number of data slots of a machine's menu: the three fixed slots, then one per
     * task of the definition.
     *
     * @param definition the machine's definition
     * @return {@code DATA_FIRST_TASK + definition.taskCount()}
     */
    static int dataSlotCount(MachineDefinition definition) {
        return DATA_FIRST_TASK + definition.taskCount();
    }

    /**
     * Returns the value of a data slot: on the server the machine's value now, on the client the
     * last value that the server sent.
     *
     * @param index a {@code DATA_} index of this class; {@code DATA_FIRST_TASK + t} for task t
     * @return the value
     * @throws IndexOutOfBoundsException if the menu has no data slot at that index
     */
    public int data(int index) {
        Objects.checkIndex(index, this.data.getCount());
        return this.data.get(index);
    }

    /**
     * Returns true while the slot at a menu index is on: the screen draws it and lets the player
     * click it. The machine slots and the player inventory slots ask it; a slot that a subclass
     * adds after them has its own {@code isActive}. Vanilla reads it on the client only, so the
     * server's answer changes nothing. The default is true for every slot.
     *
     * @param menuIndex the slot's index in this menu: a layout index, or a player inventory slot
     *                  from {@code layout().slots().size()} on
     * @return true while the slot is on
     */
    protected boolean isSlotActive(int menuIndex) {
        return true;
    }

    /**
     * Makes one {@link MachineSlot} per entry of the definition's layout, in index order. The slot
     * of an upgrade ({@code definition.upgrades()}) holds at most
     * {@link MachineSlot#UPGRADE_STACK_LIMIT} item; the other slots have the container's limit.
     *
     * @param definition the machine's definition
     * @param container  the machine's container, with at least one slot per layout entry
     * @param active     gets a slot's layout index and returns true while the slot is on
     * @return the slots; slot i reads container index i
     */
    static List<Slot> machineSlots(MachineDefinition definition, Container container,
            IntPredicate active) {
        List<SlotEntry> entries = definition.layout().slots();
        List<Slot> slots = new ArrayList<>(entries.size());
        for (SlotEntry entry : entries) {
            int stackLimit = isUpgradeSlot(definition, entry.index())
                    ? MachineSlot.UPGRADE_STACK_LIMIT
                    : Item.ABSOLUTE_MAX_STACK_SIZE;
            slots.add(new MachineSlot(container, entry, stackLimit, active));
        }
        return slots;
    }

    /**
     * Adds the 27 main inventory slots, then the 9 hotbar slots, at the places of vanilla's
     * {@code addStandardInventorySlots}; each one is on while {@code active} says so.
     */
    private void addPlayerSlots(Inventory inventory, int left, int top, IntPredicate active) {
        for (int row = 0; row < INVENTORY_ROWS; row++) {
            for (int column = 0; column < INVENTORY_COLUMNS; column++) {
                addSlot(new PlayerSlot(inventory, column + (row + 1) * INVENTORY_COLUMNS,
                        left + column * SLOT_SPACING, top + row * SLOT_SPACING, active));
            }
        }
        for (int column = 0; column < INVENTORY_COLUMNS; column++) {
            addSlot(new PlayerSlot(inventory, column, left + column * SLOT_SPACING,
                    top + HOTBAR_OFFSET_Y, active));
        }
    }

    /** Returns true when an upgrade slot of the definition uses the layout slot. */
    static boolean isUpgradeSlot(MachineDefinition definition, int layoutSlot) {
        for (UpgradeSlot upgrade : definition.upgrades()) {
            if (upgrade.slot() == layoutSlot) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the machine block entity at the position that the server sent, for a client menu.
     *
     * @param inventory the client player's inventory
     * @param pos       the machine's master cell
     * @return the machine
     * @throws IllegalStateException when the client level holds no machine there; the server
     *                               opens a menu only on a standing machine near the player, and
     *                               {@link #open} sends the block before the menu
     */
    protected static MachineBlockEntity machineAt(Inventory inventory, BlockPos pos) {
        if (inventory.player.level().getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            return machine;
        }
        throw new IllegalStateException("No machine block entity at " + pos + " for its menu");
    }

    /**
     * Opens a machine's menu for a player: first sends the block of the master cell, then the menu
     * with the master's position ({@code Services.PLATFORM.openMenu}). The server sends block
     * changes only at the end of the tick but the menu at once, so a machine placed or finished in
     * the same tick as the use would reach the client after its menu, and the client menu would
     * find no block entity ({@link #machineAt}). The block sent first makes the client create it,
     * as vanilla does before the sign editor ({@code ServerPlayer.openTextEdit}). On a client that
     * already has the block, the packet changes nothing.
     *
     * @param player  the player who opens the screen
     * @param machine the machine's master block entity, in the player's level
     */
    public static void open(ServerPlayer player, MachineBlockEntity machine) {
        BlockPos pos = machine.getBlockPos();
        player.connection.send(new ClientboundBlockUpdatePacket(player.level(), pos));
        Services.PLATFORM.openMenu(player, machine, pos);
    }

    /** Returns the machine's master block entity. */
    public MachineBlockEntity machine() {
        return this.machine;
    }

    /**
     * Returns the linked-machine tabs: on the server the tabs last sent to the client, on the
     * client the last tabs that the server sent. One tab or none means that the screen shows no
     * tab bar.
     *
     * @return an unmodifiable list, replaced, never changed, when the tabs change
     */
    public List<MachineTabsPayload.Tab> tabs() {
        return this.tabs;
    }

    /**
     * Keeps the tabs that the server sent for this menu. Client only: the client tab listener
     * ({@link #setClientTabsListener}) calls it for the menu that the payload names.
     *
     * @param tabs the tabs of a {@link MachineTabsPayload}
     */
    public void acceptTabs(List<MachineTabsPayload.Tab> tabs) {
        this.tabs = List.copyOf(tabs);
    }

    /**
     * Sets what the client does with each tab list that the server sends. The client set-up sets
     * it, so this common class names no client class. Call it on the client thread.
     *
     * @param listener finds the menu that the payload names and gives it the tabs
     */
    public static void setClientTabsListener(Consumer<MachineTabsPayload> listener) {
        clientTabsListener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Hands a tab list from the server to the client tab listener. The payload's client handler
     * ({@code NublarPayloads}) calls it on the client thread.
     *
     * @param payload the tabs and the id of the menu they belong to
     */
    public static void acceptClientTabs(MachineTabsPayload payload) {
        clientTabsListener.accept(payload);
    }

    /**
     * Sends everything to the client, the tabs included when there are any; the server calls it
     * when the menu opens. The next tab check is {@link #TAB_CHECK_TICKS} ticks later. At the
     * first call, the open, it tells the machine that one more player has its screen open
     * ({@link MachineBlockEntity#screenOpen}); the game calls it again later to send everything
     * once more (a click while the state does not match), which counts nothing. A menu that is
     * made and never opened, as some tests make one, is never counted.
     */
    @Override
    public void sendAllDataToRemote() {
        super.sendAllDataToRemote();
        Level level = this.machine.getLevel();
        if (!(this.player instanceof ServerPlayer serverPlayer) || level == null) {
            return;
        }
        if (!this.countedOpen) {
            this.countedOpen = true;
            this.machine.screenOpened();
        }
        this.nextTabCheckAt = level.getGameTime() + TAB_CHECK_TICKS;
        this.tabs = findTabs(serverPlayer);
        // A new client menu starts with no tabs, so an empty list needs no packet.
        if (!this.tabs.isEmpty()) {
            sendTabs(serverPlayer);
        }
    }

    /**
     * Closes the menu as vanilla does, and on the server tells the machine that one player fewer
     * has its screen open, once for a counted menu. Every path that takes the menu from a player
     * ends here: a close (the close packet and a switch to a linked machine's tab both call
     * {@code ServerPlayer.doCloseContainer}), a walk out of reach or a broken machine (the
     * player's tick closes a menu that is no longer valid), a logout and a respawn after a death
     * (each removes the player, which closes its menu).
     */
    @Override
    public void removed(Player player) {
        super.removed(player);
        if (this.countedOpen) {
            this.countedOpen = false;
            this.machine.screenClosed();
        }
    }

    /** Sends the changes to the client, and the tabs when they changed at a tab check. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        Level level = this.machine.getLevel();
        if (!(this.player instanceof ServerPlayer serverPlayer) || level == null
                || level.getGameTime() < this.nextTabCheckAt) {
            return;
        }
        this.nextTabCheckAt = level.getGameTime() + TAB_CHECK_TICKS;
        List<MachineTabsPayload.Tab> found = findTabs(serverPlayer);
        if (!found.equals(this.tabs)) {
            this.tabs = found;
            sendTabs(serverPlayer);
        }
    }

    private void sendTabs(ServerPlayer serverPlayer) {
        Services.NETWORK.sendToPlayer(serverPlayer,
                new MachineTabsPayload(this.containerId, this.tabs));
    }

    /**
     * Returns one tab per linked machine that stands assembled in a loaded chunk, in chain order,
     * at most {@link MachineTabsPayload#MAX_TABS}. It loads no chunk.
     */
    private List<MachineTabsPayload.Tab> findTabs(ServerPlayer serverPlayer) {
        List<BlockPos> linked = this.machine.linkedMachines();
        Level level = this.machine.getLevel();
        if (linked.isEmpty() || level == null) {
            return List.of();
        }
        List<MachineTabsPayload.Tab> found =
                new ArrayList<>(Math.min(linked.size(), MachineTabsPayload.MAX_TABS));
        for (BlockPos pos : linked) {
            if (found.size() == MachineTabsPayload.MAX_TABS) {
                break;
            }
            MachineBlockEntity other = loadedMachineAt(level, pos);
            if (other != null && other.isAssembled()) {
                found.add(new MachineTabsPayload.Tab(pos, other.definition().name(),
                        isInTabReach(other, serverPlayer)));
            }
        }
        return List.copyOf(found);
    }

    /**
     * Returns true when a machine is in reach of the player: the vanilla container test passes
     * ({@code Container.stillValidBlockEntity}: the block entity stands and the player is within
     * the vanilla container distance), and the player's eyes are at most
     * {@link #TAB_REACH_BLOCKS} blocks from the centre of its master cell. The tab list, the
     * server's check of a tab switch and the open menu's validity ({@link #stillValid}) all use
     * it.
     *
     * @param machine the linked machine's master block entity
     * @param player  the player whose menu shows the tab
     * @return true when the tab is in reach; false when it is "Too far"
     */
    public static boolean isInTabReach(MachineBlockEntity machine, Player player) {
        return Container.stillValidBlockEntity(machine, player)
                && player.getEyePosition().distanceToSqr(Vec3.atCenterOf(machine.getBlockPos()))
                        <= TAB_REACH_SQUARED;
    }

    /**
     * Returns the machine master block entity at {@code pos} when its chunk is in the level now
     * ({@code ChunkSource.getChunkNow}). It loads no chunk and never waits for one:
     * {@code Level.isLoaded} is true while a chunk is still on its way, and a read then waits for
     * it. The tab list and the server's check of a tab switch use it.
     *
     * @param level the machine's level
     * @param pos   a linked machine's master cell
     * @return the machine, or null when its chunk is not in the level or no machine stands there
     */
    public static @Nullable MachineBlockEntity loadedMachineAt(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(
                SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()));
        return chunk != null && chunk.getBlockEntity(pos) instanceof MachineBlockEntity machine
                ? machine
                : null;
    }

    /**
     * Returns true while the block entity at the machine's position is this menu's machine and
     * the machine is in reach of the player ({@link #isInTabReach}): its eyes at most
     * {@link #TAB_REACH_BLOCKS} blocks from the centre of the master cell (D434).
     */
    @Override
    public boolean stillValid(Player player) {
        return isInTabReach(this.machine, player);
    }

    /**
     * Moves the stack of a machine slot into the player inventory, or a player stack into the
     * machine slots that take it, in layout order: the first one that takes it gets as much as
     * fits, the next ones the rest. A stack that no slot takes stays where it is. A slot that a
     * subclass adds after the player inventory never gets a stack. A different upgrade replaces
     * the installed one only if the player can take the old one back.
     *
     * @return the stack before a normal move, or an empty stack after one swap or no move
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (slotIndex >= this.machineSlotCount
                && slotIndex < this.machineSlotCount + PLAYER_SLOT_COUNT
                && swapUpgrade(slot)) {
            // Keep the returned upgrade in the source slot and stop vanilla's repeat loop.
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = slotIndex < this.machineSlotCount
                ? moveItemStackTo(stack, this.machineSlotCount,
                        this.machineSlotCount + PLAYER_SLOT_COUNT, true)
                : moveIntoMachine(stack);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    /** Returns true when an occupied upgrade slot handles the click, even if it refuses it. */
    private boolean swapUpgrade(Slot from) {
        ItemStack incoming = from.getItem();
        for (UpgradeSlot upgrade : this.machine.definition().upgrades()) {
            Slot target = this.slots.get(upgrade.slot());
            if (!target.hasItem() || !target.mayPlace(incoming)) {
                continue;
            }
            ItemStack old = target.getItem();
            if (ItemStack.isSameItem(old, incoming)) {
                return true;
            }
            if (incoming.getCount() == 1) {
                target.setByPlayer(incoming);
                from.setByPlayer(old);
            } else if (old.getCount() == MachineSlot.UPGRADE_STACK_LIMIT
                    && moveItemStackTo(old.copy(), this.machineSlotCount,
                            this.machineSlotCount + PLAYER_SLOT_COUNT, true)) {
                // A single old upgrade cannot move only part of the way into the inventory.
                target.setByPlayer(incoming.split(1));
                from.setChanged();
            }
            return true;
        }
        return false;
    }

    /** Moves the stack into each machine slot that takes it, in layout order, until it is gone. */
    private boolean moveIntoMachine(ItemStack stack) {
        boolean moved = false;
        for (int index = 0; index < this.machineSlotCount && !stack.isEmpty(); index++) {
            if (this.slots.get(index).mayPlace(stack)) {
                moved |= moveItemStackTo(stack, index, index + 1, false);
            }
        }
        return moved;
    }

    /** A player inventory slot that is on while the menu's hook says so for its menu index. */
    private static final class PlayerSlot extends Slot {
        private final IntPredicate active;

        PlayerSlot(Container inventory, int slot, int x, int y, IntPredicate active) {
            super(inventory, slot, x, y);
            this.active = active;
        }

        @Override
        public boolean isActive() {
            return this.active.test(this.index);
        }
    }
}
