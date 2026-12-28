package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleSeatClientGameTest.gaugeSpeed;
import static net.dumbcode.projectnublar.clientgametest.VehicleSeatClientGameTest.requireHandsOnTheWheel;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Scene 2, part 5 (F4.3): what a driver does on his seat, with the HUD on: a bow, bread and a map
 * in his hands, for a right-handed and a left-handed player, the keys for the lights and the seats,
 * and the HUD in a narrow window. {@link VehicleSeatClientGameTest} has his view on the road.
 *
 * <p>In code: an arm leaves the wheel for an item in its hand, both leave it for a bow that is
 * drawn, bread that is eaten and an open map, and both come back to it; the arrow hits the target
 * under the crosshair with either main hand; the keys J and Z work and open no screen.
 *
 * <p>The files of the items are sheets of cells with a white gap between them.
 *
 * <p>Known from the model of the Jeep, and no fault of a picture: single light pixels at the edge
 * of the inner mirror, a short edge with stripes at the beige inner side beside the front
 * passenger, and the far aerial, a thin line that is broken.
 *
 * <ul>
 *   <li>{@code f43_seat_items_right}, {@code f43_seat_items_left}: four whole pictures of a player
 *       whose main hand is the one of the name. Above left he only holds a bow: the other arm is on
 *       the steering wheel, and the arm with the bow is the game's own, not on the wheel. Above
 *       right he draws the bow at a round target ahead, seen over the hood: the bow is in the hand
 *       of the name, as on foot, no arm is on the steering wheel, and the crosshair is on the
 *       target. Below left he eats bread, which is large near the middle; below right an open map
 *       lies large before him, and no hand is in the picture; in both no arm is on the steering
 *       wheel.
 *   <li>{@code f43_seat_narrow}: a small window of 640 by 480 pixels, for a left-handed player with
 *       a torch in his other hand. The slot with the torch is at the right end of the hotbar. The
 *       gauge and the list stand above it: neither covers the slot, the hotbar or the other one.
 *       The game's own line "Press ... to Dismount" may lie on the list for the first seconds: note
 *       it, it is no fault.
 * </ul>
 */
public final class VehicleSeatItemsClientGameTest implements FabricClientGameTest {
    private static final int BOW_SLOT = 0;
    private static final int BREAD_SLOT = 1;
    private static final int MAP_SLOT = 2;
    private static final int EMPTY_SLOT = 3;
    private static final int ARROW_SLOT = 9;

    /** A bow has its full power after 20 ticks, and bread is eaten after 32. */
    private static final int DRAW_TICKS = 24;

    private static final int EAT_LIMIT_TICKS = 45;
    private static final int FLIGHT_LIMIT_TICKS = 20;

    /**
     * Near enough that every arrow hits it: at 8 blocks it comes down by up to 0.4 block, with the
     * random spread of a bow. At 13 blocks it falls half a block, to the lower edge of the target.
     */
    private static final BlockPos TARGET = new BlockPos(8, VehicleScene.GROUND_Y + 2, 0);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        // The HUD takes its layout from the real size of the window.
        context.getInput().resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.floor(Blocks.STONE, -24, -24, 60, 24);
            try (Restore _ = scene.withHud()) {
                part(scene, "the keys", () -> theKeysSwitchLightsAndSeats(scene));
                for (HumanoidArm mainArm : List.of(HumanoidArm.RIGHT, HumanoidArm.LEFT)) {
                    part(
                            scene,
                            "the items, main hand " + mainArm,
                            () -> theDriverUsesHisItems(scene, mainArm));
                }
                part(scene, "a narrow window", () -> theGaugeStandsClearInANarrowWindow(scene));
            }
            scene.report();
        } finally {
            context.getInput().resizeWindow(854, 480);
        }
    }

    // ---- The keys ----

    private static void theKeysSwitchLightsAndSeats(VehicleScene scene) {
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        boolean before = scene.onClient(jeep, car -> car.flag(VehicleEntity.LIGHTS));
        for (boolean wanted : new boolean[] {!before, before}) {
            scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
            scene.until(
                    "the lights key switches the lights to " + wanted,
                    10,
                    client ->
                            VehicleScene.vehicle(client.level, jeep).flag(VehicleEntity.LIGHTS)
                                    == wanted);
            requireNoScreen(scene, "the lights key");
        }
        for (int seat : new int[] {1, 2, 3, 0}) {
            scene.context.getInput().pressKey(VehicleKeys.SEAT);
            scene.until(
                    "the seat key moves him to seat " + seat,
                    10,
                    client -> {
                        VehicleEntity car = VehicleScene.vehicle(client.level, jeep);
                        return car.seatOf(client.player) == seat;
                    });
            requireNoScreen(scene, "the seat key");
        }
        leave(scene, jeep);
    }

    private static void requireNoScreen(VehicleScene scene, String key) {
        scene.context.runOnClient(client ->
                scene.check(client.gui.screen() == null, key + " opened " + client.gui.screen()));
    }

    // ---- The items ----

    private static void theDriverUsesHisItems(VehicleScene scene, HumanoidArm mainArm) {
        JudgeSheet sheet =
                JudgeSheet.whole(
                        "f43_seat_items_" + mainArm.getSerializedName(),
                        2,
                        List.of("carry", "bow", "bread", "map"));
        scene.box(
                Blocks.BRICKS.defaultBlockState(),
                TARGET.getX(),
                TARGET.getY() - 1,
                -2,
                TARGET.getX(),
                TARGET.getY() + 1,
                2);
        scene.change(level -> level.setBlockAndUpdate(TARGET, Blocks.TARGET.defaultBlockState()));
        mainArm(scene, mainArm);
        scene.gameMode(GameType.SURVIVAL);
        ItemStack map =
                scene.world
                        .getServer()
                        .computeOnServer(server ->
                                MapItem.create(server.overworld(), 0, 0, (byte) 0, true, false));
        scene.input.give(
                Map.of(
                        BOW_SLOT, new ItemStack(Items.BOW),
                        BREAD_SLOT, new ItemStack(Items.BREAD, 3),
                        MAP_SLOT, map,
                        ARROW_SLOT, new ItemStack(Items.ARROW, 8)));
        scene.change(level -> scene.input.player().getFoodData().setFoodLevel(10));
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        try (VehicleRun run =
                new VehicleRun(scene, jeep, "a driver whose main hand is the " + mainArm)) {
            drawBow(run, sheet);
            eatBread(run, sheet);
            readMap(run, sheet);
        } finally {
            // What there is of the pictures helps to find a fault.
            sheet.save(scene);
        }
        leave(scene, jeep);
        scene.input.command("kill @e[type=arrow]");
        scene.gameMode(GameType.CREATIVE);
        mainArm(scene, HumanoidArm.RIGHT);
    }

    /** Sets the main hand in the player's options, which tell the server. */
    private static void mainArm(VehicleScene scene, HumanoidArm arm) {
        scene.context.runOnClient(client -> {
            client.options.mainHand().set(arm);
            client.options.broadcastOptions();
        });
        scene.until("the main hand is the " + arm, 40, client -> client.player.getMainArm() == arm);
    }

    private static void drawBow(VehicleRun run, JudgeSheet sheet) {
        VehicleScene scene = run.scene;
        scene.input.select(BOW_SLOT);
        run.ticks(10, now -> {});
        run.ticks(
                1,
                now -> {
                    // The other hand is empty, so its arm stays on the wheel.
                    requireHandsOnTheWheel(run, now, 1);
                    run.picture(now.client(), sheet.cell("carry"), VehicleRun.END_OF_TICK);
                    now.client()
                            .player
                            .lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(TARGET));
                });
        scene.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        run.ticks(DRAW_TICKS, now -> {});
        run.ticks(
                1,
                now -> {
                    run.check(now.client().player.isUsingItem(), "he does not draw the bow");
                    requireHandsOnTheWheel(run, now, 0);
                    run.picture(now.client(), sheet.cell("bow"), VehicleRun.END_OF_TICK);
                });
        scene.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        run.until(
                "the arrow hits the target under the crosshair",
                FLIGHT_LIMIT_TICKS,
                now ->
                        now.client()
                                        .level
                                        .getBlockState(TARGET)
                                        .getValue(BlockStateProperties.POWER)
                                > 0);
    }

    private static void eatBread(VehicleRun run, JudgeSheet sheet) {
        VehicleScene scene = run.scene;
        scene.input.select(BREAD_SLOT);
        run.ticks(8, now -> {});
        scene.turnView(EAST, 5);
        scene.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        run.ticks(16, now -> {});
        run.ticks(
                1,
                now -> {
                    run.check(now.client().player.isUsingItem(), "he does not eat");
                    requireHandsOnTheWheel(run, now, 0);
                    run.picture(now.client(), sheet.cell("bread"), VehicleRun.END_OF_TICK);
                });
        run.until(
                "one bread is eaten",
                EAT_LIMIT_TICKS,
                now -> now.client().player.getMainHandItem().getCount() == 2);
        scene.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        int food =
                scene.world
                        .getServer()
                        .computeOnServer(
                                server -> scene.input.player().getFoodData().getFoodLevel());
        run.check(food > 10, "after the bread his food is " + food);
    }

    private static void readMap(VehicleRun run, JudgeSheet sheet) {
        VehicleScene scene = run.scene;
        scene.input.select(MAP_SLOT);
        scene.turnView(EAST, 20);
        run.ticks(12, now -> {});
        run.ticks(
                1,
                now -> {
                    requireHandsOnTheWheel(run, now, 0);
                    run.picture(now.client(), sheet.cell("map"), VehicleRun.END_OF_TICK);
                });
        scene.input.select(EMPTY_SLOT);
        run.ticks(10, now -> {});
        run.ticks(1, now -> requireHandsOnTheWheel(run, now, 2));
        require(
                scene.onClient(run.id, VehicleEntity::isLocalInstanceAuthoritative),
                "The driver lost his wheel");
    }

    // ---- The narrow window ----

    private static void theGaugeStandsClearInANarrowWindow(VehicleScene scene) {
        scene.input.give(Map.of(EMPTY_SLOT, ItemStack.EMPTY));
        scene.change(level ->
                scene.input
                        .player()
                        .setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH)));
        scene.input.select(EMPTY_SLOT);
        mainArm(scene, HumanoidArm.LEFT);
        scene.context.getInput().resizeWindow(640, 480);
        int scale = scene.context.computeOnClient(client -> client.options.guiScale().get());
        scene.context.runOnClient(client -> client.options.guiScale().set(2));
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        try {
            scene.context.waitTicks(15);
            scene.context.runOnClient(client -> {
                int width = client.getWindow().getGuiScaledWidth();
                scene.check(width == 320, "The small window is " + width + " GUI pixels wide");
                scene.check(
                        client.player.getOffhandItem().is(Items.TORCH),
                        "He holds no torch in his other hand");
                scene.check("0".equals(gaugeSpeed(client)), "The small window shows no gauge");
                client.gui.hud.getChat().clearMessages(false);
            });
            // At the real size of the window: the HUD must not be laid out for another one.
            scene.context.takeScreenshot("f43_seat_narrow");
        } finally {
            scene.context.runOnClient(client -> client.options.guiScale().set(scale));
            mainArm(scene, HumanoidArm.RIGHT);
            scene.context
                    .getInput()
                    .resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        }
        leave(scene, jeep);
    }
}
