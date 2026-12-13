package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A survival player who uses syringes on still vanilla mobs through the client, for the F1.2
 * syringe playtests (P1 to P3), on the flat world of {@link ProcessorScene}. GameTest thread only.
 *
 * <p>Each use aims the crosshair at the mob and presses the right mouse button, so the game runs a
 * player's use-entity path: on Fabric the use-entity callback that the syringe listens to runs on
 * the client and again on the server. A server GameTest's {@code Player.interactOn} skips it.
 */
final class SyringeScene {
    /** The empty syringes in hotbar slot 0 at the start. */
    static final int HAND_SLOT = 0;

    /** An empty hotbar slot, selected for a use with an empty hand. */
    static final int EMPTY_HAND_SLOT = 8;

    /** The top of the flat world's floor, where the mobs and the player stand. */
    private static final int FLOOR_Y = -60;

    /** How far north of a mob the player stands for a use, inside the survival reach of 3. */
    private static final double STAND_OFF_BLOCKS = 2.0;

    private static final int AIM_TIMEOUT_TICKS = 20;

    /** A tooltip shows with no delay; these ticks let the frame catch up with the mouse. */
    private static final int TOOLTIP_TICKS = 5;

    final ClientGameTestContext context;
    final TestSingleplayerContext world;
    final ProcessorScene scene;

    SyringeScene(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        this.scene = new ProcessorScene(context, world);
    }

    /** Switches the player to survival, where each draw takes one syringe from the hand. */
    void survival() {
        this.scene.command("gamemode survival @p");
        this.context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL);
    }

    /** Puts the empty syringes in the hand slot of an empty inventory and selects that slot. */
    void holdSyringes(int count) {
        this.scene.give(Map.of(HAND_SLOT, new ItemStack(ItemInit.SYRINGE.get(), count)));
        select(HAND_SLOT);
    }

    /** Presses the hotbar key of a slot, as a player selects it. */
    void select(int slot) {
        this.context.getInput().pressKey(options -> options.keyHotbarSlots[slot]);
        this.context.waitTicks(2);
        this.world.getConnection().waitForServerboundPackets();
        int selected =
                this.world
                        .getServer()
                        .computeOnServer(server -> player().getInventory().getSelectedSlot());
        require(selected == slot, "The hotbar key of slot " + slot + " selected " + selected);
    }

    /** Returns the server's player. Server thread only. */
    ServerPlayer player() {
        return this.world.getConnection().getServerPlayer();
    }

    /**
     * Adds an adult mob of this type with no AI on the floor at a block, waits until the client has
     * it, and returns its id. No spawn rules run, so the mob has no rider, no baby form and no
     * random equipment.
     */
    <T extends Mob> UUID spawn(EntityType<T> type, BlockPos at) {
        UUID id =
                this.world
                        .getServer()
                        .computeOnServer(server -> {
                            T mob = type.create(server.overworld(), EntitySpawnReason.COMMAND);
                            require(mob != null, "No " + type + " made at " + at);
                            mob.snapTo(Vec3.atBottomCenterOf(at));
                            require(
                                    server.overworld().addFreshEntity(mob),
                                    "The " + type + " was not added at " + at);
                            mob.setNoAi(true);
                            mob.setPersistenceRequired();
                            return mob.getUUID();
                        });
        this.context.waitFor(client -> client.level.getEntity(id) instanceof LivingEntity);
        return id;
    }

    /** Returns the server's living mob with this id. Server thread only. */
    LivingEntity mob(UUID id) {
        Entity entity = player().level().getEntity(id);
        require(entity instanceof LivingEntity, "Missing the mob " + id + " on the server");
        return (LivingEntity) entity;
    }

    /** Returns the mob's health on the server. */
    float health(UUID id) {
        return this.world.getServer().computeOnServer(server -> mob(id).getHealth());
    }

    /**
     * Stands the player north of the mob, aims the crosshair at the middle of its box and presses
     * the use button once, then waits for both sides.
     */
    void use(UUID id) {
        Vec3 target =
                this.context.computeOnClient(client -> {
                    Entity entity = client.level.getEntity(id);
                    require(entity != null, "The client lacks the mob " + id);
                    return entity.getBoundingBox().getCenter();
                });
        double eyeHeight =
                this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
        Vec3 feet = new Vec3(target.x, FLOOR_Y, target.z - STAND_OFF_BLOCKS);
        double dx = target.x - feet.x;
        double dy = target.y - (feet.y + eyeHeight);
        double dz = target.z - feet.z;
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        this.scene.command(
                "tp @p " + feet.x + " " + feet.y + " " + feet.z + " " + yaw + " " + pitch);
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitFor(
                client ->
                        client.hitResult instanceof EntityHitResult hit
                                && hit.getEntity().getUUID().equals(id),
                AIM_TIMEOUT_TICKS);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        this.scene.scene.machines.sync();
    }

    /** Returns the inventory indexes of the server player's stacks that pass the check. */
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

    /** Returns a copy of the server player's stack in an inventory slot. */
    ItemStack stack(int slot) {
        return this.world
                .getServer()
                .computeOnServer(server -> player().getInventory().getItem(slot).copy());
    }

    /** Waits until the client's inventory slot holds the server's stack. */
    void awaitClientSlot(int slot, ItemStack expected) {
        this.context.waitFor(
                client -> ItemStack.matches(client.player.getInventory().getItem(slot), expected));
    }

    /** Returns the lines of the stack's tooltip as plain text, its name first. Client thread. */
    static List<String> tooltip(Minecraft client, ItemStack stack) {
        List<String> lines = new ArrayList<>();
        for (Component line : Screen.getTooltipFromItem(client, stack)) {
            lines.add(line.getString());
        }
        return List.copyOf(lines);
    }

    /** Requires that the stack's icon draws only this sprite of the mod. Client thread. */
    static void requireSprite(Minecraft client, ItemStack stack, String sprite) {
        var drawn = ItemQuads.sprites(ItemQuads.of(client, stack));
        require(
                drawn.equals(Set.of(Constants.modLoc(sprite))),
                stack + " draws " + drawn + ", not " + sprite);
    }

    /**
     * Opens the survival inventory with its key, puts the mouse on an inventory slot, requires that
     * the frame draws each of these lines, saves the picture and closes the inventory.
     */
    void showTooltip(int inventoryIndex, List<String> lines, String picture) {
        // The survival player opens the inventory with its key, as a player does.
        this.context.getInput().pressKey(options -> options.keyInventory);
        this.context.waitForScreen(InventoryScreen.class);
        this.scene.pointAtSlot(Panel.INVENTORY, this.scene.inventorySlot(inventoryIndex));
        this.context.waitTicks(TOOLTIP_TICKS);
        this.context.runOnClient(client -> {
            var window = client.getWindow();
            List<String> drawn = new ArrayList<>();
            GuiProbe.text(
                            GuiProbe.screen(
                                    client,
                                    client.gui.screen(),
                                    (int) client.mouseHandler.getScaledXPos(window),
                                    (int) client.mouseHandler.getScaledYPos(window)))
                    .forEach(text -> drawn.add(text.value()));
            for (String line : lines) {
                require(drawn.contains(line), picture + " draws " + drawn + ", not " + line);
            }
        });
        this.scene.capture(picture);
        this.context.runOnClient(client -> client.gui.screen().onClose());
        this.context.waitFor(client -> client.gui.screen() == null);
    }
}
