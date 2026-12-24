package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.client.vehicle.VehicleView;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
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
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Scene 2, part 2 (F4.3): what a driver sees and does on his seat, with the HUD on: his hands on
 * the wheel, the speedometer, the speed disc, a bow, bread and a map in his hands, and the keys for
 * the lights and the seats.
 *
 * <p>In code: both arms are on the wheel with empty hands, and an arm leaves it for an item, a bow
 * that is drawn, bread that is eaten and a map in both hands; the arrow hits the target under the
 * crosshair; the needle of all four models is drawn in every frame and turns with the speed; the
 * disc shows the speed of the car, and neither a passenger nor a driver with the setting off has
 * one; the keys J and Z work and open no screen.
 *
 * <p>Each file but the last one is a sheet of cells with a white gap between them.
 *
 * <ul>
 *   <li>{@code f43_seat_jeep}: nine cells, the lower middle of the driver's view: one line for the
 *       Jeep with roll bars, one with the closed soft top, one with no roof. In each line from left
 *       to right: parked, at half of the top speed, at top speed. Two bare arms come from below and
 *       hold the steering wheel, one on each side; the wheel is whole, and no seat stands before
 *       the camera. A small red needle lies on the dial of the dashboard: it points down to the
 *       left, then up and a little to the left, then to the right side of the dial. No second pair
 *       of hands hangs in the picture.
 *   <li>{@code f43_seat_truck}: the same three cells for the truck. It has two dials with a needle
 *       each that show the same; in each cell at least one of them is in full view.
 *   <li>{@code f43_seat_hud}: three whole pictures. The parked Jeep: at the lower right are the
 *       list of the keys and a dark round disc with the number 0. The truck at top speed: the disc
 *       shows 20, and the list is gone. The slow Jeep from outside: the disc stands at the same
 *       place, with one digit in its middle.
 *   <li>{@code f43_seat_items_right}, {@code f43_seat_items_left}: four whole pictures of a player
 *       whose main hand is the one of the name. Above left he only holds a bow: the other arm is on
 *       the steering wheel, and the arm with the bow is the game's own, not on the wheel. Above
 *       right he draws the bow at a round target ahead, seen over the hood: the bow is in the hand
 *       of the name, as on foot, no arm is on the steering wheel, and the crosshair is on the
 *       target. Below left he eats bread, which is large near the middle; below right he holds an
 *       open map in two hands before him, as on foot; in both no arm is on the steering wheel.
 *   <li>{@code f43_seat_narrow}: a small window of 640 by 480 pixels, for a left-handed player with
 *       a torch in his other hand. The slot with the torch is at the right end of the hotbar. The
 *       disc and the list stand above it: neither covers the slot, the hotbar or the other one. The
 *       game's own line "Press ... to Dismount" may lie on the list for the first seconds: note it,
 *       it is no fault.
 * </ul>
 */
public final class VehicleSeatClientGameTest implements FabricClientGameTest {
    /** The colour of the needle of the speedometer. */
    private static final int NEEDLE_RED = 0xFFC8281E;

    /** One flat strip. */
    private static final int NEEDLE_CORNERS = 4;

    /** From rest to top speed the needle goes over 80 % of a dial of 240 degrees. */
    private static final double NEEDLE_TURN = 192;

    private static final int BOW_SLOT = 0;
    private static final int BREAD_SLOT = 1;
    private static final int MAP_SLOT = 2;
    private static final int EMPTY_SLOT = 3;
    private static final int ARROW_SLOT = 9;

    /** A bow has its full power after 20 ticks, and bread is eaten after 32. */
    private static final int DRAW_TICKS = 24;

    private static final int EAT_LIMIT_TICKS = 45;
    private static final int FLIGHT_LIMIT_TICKS = 20;

    private static final BlockPos TARGET = new BlockPos(13, VehicleScene.GROUND_Y + 2, 0);

    /** One model with its name in the pictures. */
    private record Model(String name, VehicleKind kind, int variation) {}

    private static final List<Model> MODELS =
            List.of(
                    new Model("roll_bar", VehicleKind.JEEP, 1),
                    new Model("soft_top", VehicleKind.JEEP, 2),
                    new Model("open", VehicleKind.JEEP, 3),
                    new Model("truck", VehicleKind.TRUCK, 1));

    /** The pictures for the judges. */
    private static final class Sheets {
        private static final List<String> SPEEDS = List.of("_rest", "_half", "_top");

        private final JudgeSheet jeep = wheel("f43_seat_jeep", VehicleKind.JEEP);
        private final JudgeSheet truck = wheel("f43_seat_truck", VehicleKind.TRUCK);
        private final JudgeSheet hud =
                JudgeSheet.whole("f43_seat_hud", 2, List.of("rest", "top", "outside"));
        private final Map<HumanoidArm, JudgeSheet> items = new EnumMap<>(HumanoidArm.class);

        Sheets() {
            for (HumanoidArm arm : HumanoidArm.values()) {
                this.items.put(
                        arm,
                        JudgeSheet.whole(
                                "f43_seat_items_" + arm.getSerializedName(),
                                2,
                                List.of("carry", "bow", "bread", "map")));
            }
        }

        /** The steering wheel is in the lower middle of the driver's view. */
        private static JudgeSheet wheel(String name, VehicleKind kind) {
            List<String> cells =
                    MODELS.stream()
                            .filter(model -> model.kind == kind)
                            .flatMap(model -> SPEEDS.stream().map(model.name::concat))
                            .toList();
            return new JudgeSheet(name, SPEEDS.size(), cells)
                    .aim(VehicleScene.PICTURE_WIDTH / 2, VehicleScene.PICTURE_HEIGHT);
        }

        /** Takes the driver's view of a model, and the whole picture for the HUD when asked. */
        void wheel(VehicleRun run, VehicleRun.Moment now, Model model, String speed) {
            JudgeSheet sheet = model.kind == VehicleKind.JEEP ? this.jeep : this.truck;
            run.picture(now.client(), sheet.cell(model.name + speed), VehicleRun.END_OF_TICK);
            if (model.name.equals("roll_bar") && speed.equals("_rest")) {
                run.picture(now.client(), this.hud.cell("rest"), VehicleRun.END_OF_TICK);
            } else if (model.name.equals("truck") && speed.equals("_top")) {
                run.picture(now.client(), this.hud.cell("top"), VehicleRun.END_OF_TICK);
            }
        }

        void save(VehicleScene scene) {
            this.jeep.save(scene);
            this.truck.save(scene);
            this.hud.save(scene);
            this.items.values().forEach(sheet -> sheet.save(scene));
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        // The HUD takes its layout from the real size of the window.
        context.getInput().resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.floor(Blocks.STONE, -24, -24, 120, 24);
            Sheets sheets = new Sheets();
            try (Restore _ = scene.withHud()) {
                for (Model model : MODELS) {
                    part(
                            scene,
                            model.name + ": the driver's view",
                            () -> theDriverSeesHisHandsAndTheNeedle(scene, model, sheets));
                }
                part(scene, "the speed disc", () -> theDiscShowsTheSpeed(scene, sheets.hud));
                part(scene, "the keys", () -> theKeysSwitchLightsAndSeats(scene));
                for (HumanoidArm mainArm : List.of(HumanoidArm.RIGHT, HumanoidArm.LEFT)) {
                    part(
                            scene,
                            "the items, main hand " + mainArm,
                            () -> theDriverUsesHisItems(scene, mainArm, sheets.items.get(mainArm)));
                }
                part(scene, "a narrow window", () -> theDiscStandsClearInANarrowWindow(scene));
                scene.part("the sheets", () -> sheets.save(scene));
            }
            scene.report();
        } finally {
            context.getInput().resizeWindow(854, 480);
        }
    }

    // ---- The hands and the needle ----

    private static void theDriverSeesHisHandsAndTheNeedle(
            VehicleScene scene, Model model, Sheets sheets) {
        double top = VehicleRun.topSpeed(model.kind);
        UUID id = parked(scene, model.kind, model.variation, onField(0, 0), EAST);
        try (VehicleRun run = new VehicleRun(scene, id, model.name)) {
            Vec3[] needle = {null, null};
            run.ticks(12, now -> {});
            run.ticks(
                    1,
                    now -> {
                        requireHandsOnTheWheel(run, now, 2);
                        needle[0] = needle(run, now, VehicleRun.END_OF_TICK);
                        sheets.wheel(run, now, model, "_rest");
                    });
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(id, top / 2);
            run.atMost(top / 2);
            run.ticks(12, now -> {});
            run.ticks(1, now -> sheets.wheel(run, now, model, "_half"));
            scene.rollAt(id, top);
            run.atMost(top);
            run.ticks(10, now -> {});
            run.ticks(10, now -> needle[1] = steadyNeedle(run, now, needle[1]));
            run.ticks(
                    1,
                    now -> {
                        requireHandsOnTheWheel(run, now, 2);
                        sheets.wheel(run, now, model, "_top");
                    });
            if (needle[0] != null && needle[1] != null) {
                // The way over the top is longer than a half turn: the angle between is the rest.
                double between = between(needle[0], needle[1]);
                run.check(
                        Math.abs(between - (360 - NEEDLE_TURN)) < 10,
                        "from rest to top speed the needle turned to " + between + " degrees");
            }
        }
        stop(scene, id, model.name);
        leave(scene, id);
    }

    /** Requires the needle in three frames of a tick, with no jump, and returns the last one. */
    private static @Nullable Vec3 steadyNeedle(
            VehicleRun run, VehicleRun.Moment now, @Nullable Vec3 before) {
        Vec3 last = before;
        for (int frame = 1; frame <= 3; frame++) {
            Vec3 next = needle(run, now, frame / 3.0F);
            if (last != null && next != null) {
                double turn = between(last, next);
                run.check(
                        turn < 5,
                        now.tick(),
                        "in frame " + frame + " the needle jumped by " + turn + " degrees");
            }
            last = next;
        }
        return last;
    }

    private static void requireHandsOnTheWheel(VehicleRun run, VehicleRun.Moment now, int arms) {
        run.check(
                VehicleView.wheelMode() == (arms > 0),
                now.tick(),
                "the driver's view over the wheel is " + VehicleView.wheelMode());
        int drawn = DrawnFigure.armsOnTheWheel(now.client(), now.car());
        run.check(drawn == arms, now.tick(), drawn + " arms are on the wheel, not " + arms);
    }

    /**
     * Returns the way from the middle of a dial to the tip of its drawn needle, or null. The truck
     * has two dials that show the same, because the steering wheel can hide one of them.
     */
    private static @Nullable Vec3 needle(VehicleRun run, VehicleRun.Moment now, float partialTick) {
        List<DrawnVehicle.Pass> needles =
                DrawnVehicle.of(now.client(), now.car(), partialTick)
                        .passes("text_background")
                        .stream()
                        .filter(pass -> pass.colour(0) == NEEDLE_RED)
                        .toList();
        int dials = now.car().kind() == VehicleKind.TRUCK ? 2 : 1;
        run.check(
                needles.size() == dials
                        && needles.stream().allMatch(pass -> pass.size() == NEEDLE_CORNERS),
                now.tick(),
                needles.size() + " needles at " + partialTick + " of the tick, not " + dials);
        if (needles.isEmpty()) {
            return null;
        }
        DrawnVehicle.Pass needle = needles.getFirst();
        Vec3 middle = needle.place(0).add(needle.place(1)).scale(0.5);
        Vec3 tip = needle.place(2).add(needle.place(3)).scale(0.5);
        return tip.subtract(middle);
    }

    private static double between(Vec3 a, Vec3 b) {
        return Math.toDegrees(Math.acos(Math.clamp(a.normalize().dot(b.normalize()), -1, 1)));
    }

    // ---- The speed disc ----

    private static void theDiscShowsTheSpeed(VehicleScene scene, JudgeSheet hud) {
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        try (VehicleRun run = new VehicleRun(scene, jeep, "jeep with its speed disc")) {
            run.ticks(3, now -> requireDisc(run, now, "0"));
            scene.hold(VehicleKeys.GAS);
            run.atMost(7);
            run.ticks(12, now -> requireDisc(run, now, speedOf(now.car())));
            scene.ownView(CameraType.THIRD_PERSON_BACK);
            scene.turnView(EAST + 30, 14);
            run.ticks(6, now -> requireDisc(run, now, speedOf(now.car())));
            run.ticks(
                    1,
                    now -> {
                        requireDisc(run, now, "7");
                        run.picture(now.client(), hud.cell("outside"), VehicleRun.END_OF_TICK);
                    });
            scene.ownView(CameraType.FIRST_PERSON);
            run.atMost(28);
            run.ticks(30, now -> requireDisc(run, now, speedOf(now.car())));
            try (Restore _ = scene.setting("speed_display", false)) {
                run.ticks(3, now -> requireDisc(run, now, null));
            }
            run.ticks(1, now -> requireDisc(run, now, speedOf(now.car())));
        }
        stop(scene, jeep, "jeep after the disc");
        scene.seat(jeep, 1);
        try (VehicleRun run = new VehicleRun(scene, jeep, "a passenger")) {
            run.ticks(3, now -> requireDisc(run, now, null));
        }
        leave(scene, jeep);
    }

    private static String speedOf(VehicleEntity car) {
        return Long.toString(Math.round(Math.abs(car.car().speed)));
    }

    private static void requireDisc(
            VehicleRun run, VehicleRun.Moment now, @Nullable String wanted) {
        String shown = disc(now.client());
        run.check(
                Objects.equals(shown, wanted),
                now.tick(),
                "the disc shows " + shown + ", not " + wanted);
    }

    /** Returns the number in the speed disc, or null when the HUD draws none. */
    private static @Nullable String disc(Minecraft client) {
        // The disc moves its pose and writes at its origin. Nothing else of the HUD does that.
        return VehicleRun.hudText(client).stream()
                .filter(text -> text.x() == 0 && text.y() == 0)
                .map(text -> text.value())
                .filter(text -> text.chars().allMatch(Character::isDigit))
                .findFirst()
                .orElse(null);
    }

    private static void theDiscStandsClearInANarrowWindow(VehicleScene scene) {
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
                scene.check("0".equals(disc(client)), "The small window shows no speed disc");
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

    private static void theDriverUsesHisItems(
            VehicleScene scene, HumanoidArm mainArm, JudgeSheet sheet) {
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
}
