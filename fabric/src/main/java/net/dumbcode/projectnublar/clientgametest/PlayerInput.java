package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.mixin.client.gametest.input.MouseHandlerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A player's real input for the F1.4c playtests: the crosshair on a block face and a press of a
 * mouse button, the hotbar keys, the inventory key and mouse clicks on the slots of an open screen.
 * The set-up gives only what a player can have: a game mode, items in the inventory and a place to
 * stand. GameTest thread only: each method schedules its own work on the client or the server.
 */
final class PlayerInput {
    private static final int AIM_TIMEOUT_TICKS = 20;
    private static final int SLOT_CENTRE = 8;
    private static final int SETTLE_TICKS = 2;
    private static final Field LEFT_POS = screenField("leftPos");
    private static final Field TOP_POS = screenField("topPos");

    final ClientGameTestContext context;
    final TestSingleplayerContext world;

    PlayerInput(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
    }

    /** Runs a server command with no feedback in the chat. */
    void command(String command) {
        this.world.getServer().runCommand(command);
    }

    /** Returns the server's player. Server thread only. */
    ServerPlayer player() {
        return this.world.getConnection().getServerPlayer();
    }

    /** Switches the game mode and waits until the client has it. */
    void gameMode(GameType mode) {
        command("gamemode " + mode.getName() + " @p");
        this.context.waitFor(client -> client.gameMode.getPlayerMode() == mode);
    }

    /** Empties the inventory, puts each stack in its inventory slot and waits for the client. */
    void give(Map<Integer, ItemStack> stacks) {
        this.world
                .getServer()
                .runOnServer(server -> {
                    Inventory inventory = player().getInventory();
                    inventory.clearContent();
                    stacks.forEach((slot, stack) -> inventory.setItem(slot, stack.copy()));
                });
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitFor(client -> {
            for (Map.Entry<Integer, ItemStack> entry : stacks.entrySet()) {
                ItemStack held = client.player.getInventory().getItem(entry.getKey());
                if (!ItemStack.matches(held, entry.getValue())) {
                    return false;
                }
            }
            return true;
        });
    }

    /** Puts each stack in its inventory slot, keeps the other slots and waits for the client. */
    void put(Map<Integer, ItemStack> stacks) {
        this.world
                .getServer()
                .runOnServer(server ->
                        stacks.forEach((slot, stack) ->
                                player().getInventory().setItem(slot, stack.copy())));
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitFor(client -> {
            for (Map.Entry<Integer, ItemStack> entry : stacks.entrySet()) {
                ItemStack held = client.player.getInventory().getItem(entry.getKey());
                if (!ItemStack.matches(held, entry.getValue())) {
                    return false;
                }
            }
            return true;
        });
    }

    /** Presses the hotbar key of a slot and requires that the server selected it. */
    void select(int hotbarSlot) {
        this.context.getInput().pressKey(options -> options.keyHotbarSlots[hotbarSlot]);
        sync();
        int selected =
                this.world
                        .getServer()
                        .computeOnServer(server -> player().getInventory().getSelectedSlot());
        require(
                selected == hotbarSlot,
                "The hotbar key of slot " + hotbarSlot + " selected " + selected);
    }

    /** Returns a copy of the server player's stack in an inventory slot. */
    ItemStack stack(int inventoryIndex) {
        return this.world
                .getServer()
                .computeOnServer(server -> player().getInventory().getItem(inventoryIndex).copy());
    }

    /** Returns the server's inventory indexes whose stacks pass the check. */
    List<Integer> slots(Predicate<ItemStack> check) {
        return this.world
                .getServer()
                .computeOnServer(server -> {
                    Inventory inventory = player().getInventory();
                    List<Integer> found = new ArrayList<>();
                    for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                        if (check.test(inventory.getItem(slot))) {
                            found.add(slot);
                        }
                    }
                    return List.copyOf(found);
                });
    }

    /** Returns the count of the server inventory's items that pass the check. */
    int count(Predicate<ItemStack> check) {
        return this.world
                .getServer()
                .computeOnServer(server -> {
                    Inventory inventory = player().getInventory();
                    int count = 0;
                    for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                        ItemStack stack = inventory.getItem(slot);
                        if (check.test(stack)) {
                            count += stack.getCount();
                        }
                    }
                    return count;
                });
    }

    /** Stands the player's feet at a place and turns the eyes to a point. */
    void stand(Vec3 feet, Vec3 target) {
        command(
                "execute anchored eyes run tp @p "
                        + feet.x
                        + " "
                        + feet.y
                        + " "
                        + feet.z
                        + " facing "
                        + target.x
                        + " "
                        + target.y
                        + " "
                        + target.z);
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitTick();
    }

    /**
     * Stands at {@code feet}, turns to the middle of a block face and waits until the crosshair is
     * on that face of that block.
     */
    void aim(Vec3 feet, BlockPos pos, Direction face) {
        aim(
                feet,
                faceCentre(pos, face),
                hit -> hit.getBlockPos().equals(pos) && hit.getDirection() == face);
    }

    /** Stands at {@code feet}, turns to a point and waits until the crosshair hit passes. */
    void aim(Vec3 feet, Vec3 target, Predicate<BlockHitResult> wanted) {
        stand(feet, target);
        this.context.waitFor(
                client ->
                        client.hitResult instanceof BlockHitResult hit
                                && hit.getType() == HitResult.Type.BLOCK
                                && wanted.test(hit),
                AIM_TIMEOUT_TICKS);
    }

    /** Aims at a block face and presses the right mouse button, then waits for both sides. */
    void useOn(Vec3 feet, BlockPos pos, Direction face) {
        aim(feet, pos, face);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        sync();
    }

    /**
     * Turns to a point, waits until the crosshair hit passes, presses the right mouse button and
     * waits for both sides. For blocks whose shape does not fill the middle of a face.
     */
    void useAt(Vec3 feet, Vec3 target, Predicate<BlockHitResult> wanted) {
        aim(feet, target, wanted);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        sync();
    }

    /** Aims at a block face and presses the left mouse button, then waits for both sides. */
    void attack(Vec3 feet, BlockPos pos, Direction face) {
        aim(feet, pos, face);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        sync();
    }

    /**
     * Stands at {@code feet}, turns to the middle of an entity's box, waits until the crosshair is
     * on it and presses the right mouse button, then waits for both sides.
     */
    void useOnEntity(Vec3 feet, UUID id) {
        Vec3 target =
                this.context.computeOnClient(client -> {
                    Entity entity = client.level.getEntity(id);
                    require(entity != null, "The client lacks the entity " + id);
                    return entity.getBoundingBox().getCenter();
                });
        stand(feet, target);
        this.context.waitFor(
                client ->
                        client.hitResult instanceof EntityHitResult hit
                                && hit.getEntity().getUUID().equals(id),
                AIM_TIMEOUT_TICKS);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        sync();
    }

    /** Returns the middle of a block's face. */
    static Vec3 faceCentre(BlockPos pos, Direction face) {
        return Vec3.atCenterOf(pos).relative(face, 0.5);
    }

    /** Waits for the packets of both sides and two ticks. */
    void sync() {
        this.world.getConnection().waitForServerboundPackets();
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitTicks(SETTLE_TICKS);
    }

    /** Opens the survival inventory with the inventory key. */
    void openInventory() {
        this.context.getInput().pressKey(options -> options.keyInventory);
        this.context.waitForScreen(InventoryScreen.class);
    }

    /** Closes the open screen with the Escape key and waits for both sides. */
    void closeScreen() {
        this.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        sync();
        this.context.waitFor(client -> client.gui.screen() == null);
    }

    /** Returns the open menu's index of a slot of the player's inventory. */
    int inventorySlot(int inventoryIndex) {
        return this.context.computeOnClient(client -> {
            for (Slot slot : client.player.containerMenu.slots) {
                if (slot.container == client.player.getInventory()
                        && slot.getContainerSlot() == inventoryIndex) {
                    return slot.index;
                }
            }
            throw new IllegalStateException("The menu lacks inventory slot " + inventoryIndex);
        });
    }

    /** Moves the mouse to the middle of a slot of the open container screen. No tick passes. */
    void pointAtSlot(int menuSlot) {
        GuiPoint centre = this.context.computeOnClient(client -> slotCentre(client, menuSlot));
        pointAtGui(centre.x(), centre.y());
    }

    /** Moves the mouse to a place in GUI pixels. No tick passes. */
    void pointAtGui(int x, int y) {
        GuiPoint cursor =
                this.context.computeOnClient(client -> {
                    var window = client.getWindow();
                    return new GuiPoint(
                            x * window.getScreenWidth() / window.getGuiScaledWidth(),
                            y * window.getScreenHeight() / window.getGuiScaledHeight());
                });
        this.context.getInput().setCursorPos(cursor.x(), cursor.y());
    }

    /** Moves the mouse to the window's corner, off every panel. No tick passes. */
    void parkMouse() {
        pointAtGui(2, 2);
    }

    /** Clicks a slot of the open screen with a mouse button and waits for both sides. */
    void clickSlot(int menuSlot, int button) {
        pointAtSlot(menuSlot);
        this.context.getInput().pressMouse(button);
        sync();
    }

    /** Clicks a slot with the left button while Shift is held, as a player moves a stack. */
    void shiftClickSlot(int menuSlot) {
        pointAtSlot(menuSlot);
        this.context.getInput().holdShift();
        try {
            // Fabric's pressMouse always sends modifiers = 0. Vanilla checks the mouse event
            // for Shift, so send both edges through the same mouse handler with Shift set.
            this.context.runOnClient(client -> {
                var mouse = (MouseHandlerAccessor) client.mouseHandler;
                var button = new MouseButtonInfo(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_MOD_SHIFT);
                long window = client.getWindow().handle();
                mouse.invokeOnButton(window, button, GLFW.GLFW_PRESS);
                mouse.invokeOnButton(window, button, GLFW.GLFW_RELEASE);
            });
        } finally {
            this.context.getInput().releaseShift();
        }
        sync();
        this.context.runOnClient(client -> {
            ItemStack carried = client.player.containerMenu.getCarried();
            require(
                    carried.isEmpty(),
                    "Shift-click on slot " + menuSlot + " left " + carried + " on the cursor");
        });
    }

    /** Returns the middle of a slot of the open container screen in GUI pixels. Client thread. */
    static GuiPoint slotCentre(Minecraft client, int menuSlot) {
        require(
                client.gui.screen() instanceof AbstractContainerScreen<?>,
                "No container screen is open: " + client.gui.screen());
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
        Slot slot = screen.getMenu().getSlot(menuSlot);
        GuiPoint corner = corner(screen);
        return new GuiPoint(corner.x() + slot.x + SLOT_CENTRE, corner.y() + slot.y + SLOT_CENTRE);
    }

    /** Returns the top-left corner of a container screen's panel in GUI pixels. */
    static GuiPoint corner(AbstractContainerScreen<?> screen) {
        try {
            return new GuiPoint(LEFT_POS.getInt(screen), TOP_POS.getInt(screen));
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read the panel corner of " + screen, exception);
        }
    }

    private static Field screenField(String name) {
        try {
            Field field = AbstractContainerScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Cannot read AbstractContainerScreen." + name, exception);
        }
    }

    /**
     * A place in GUI pixels.
     *
     * @param x pixels from the left edge
     * @param y pixels from the top edge
     */
    record GuiPoint(int x, int y) {}
}
