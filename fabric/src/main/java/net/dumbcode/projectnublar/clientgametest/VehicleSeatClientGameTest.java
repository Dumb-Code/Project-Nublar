package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import java.util.List;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Scene 2, part 2 (F4.3): what a driver sees on his seat, with the HUD on: his hands on the wheel,
 * the speedometer and the speed disc. {@link VehicleSeatItemsClientGameTest} has the items in his
 * hands and the keys.
 *
 * <p>In code: both arms are on the wheel with empty hands; the needle of all four models is drawn
 * in every frame and turns with the speed; the disc shows the speed of the car, and neither a
 * passenger nor a driver with the setting off has one.
 *
 * <p>Each file is a sheet of cells with a white gap between them. The game's own line "Press ... to
 * Dismount" may lie on the steering wheel and the dials for the first seconds: note it, it is no
 * fault.
 *
 * <p>Known from the model of the Jeep, and no fault of a picture: single light pixels at the edge
 * of the inner mirror, a short edge with stripes at the beige inner side beside the front
 * passenger, and the far aerial, a thin line that is broken.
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
 *       each. In each cell a part of at least one needle is in view; the rim of the steering wheel
 *       cuts it and can hide the other one. That is no fault: the disc of the HUD shows the speed
 *       as a number.
 *   <li>{@code f43_seat_hud}: three whole pictures. The parked Jeep: at the lower right are the
 *       list of the keys and a dark round disc with the number 0. The truck at top speed: the disc
 *       shows 20, and the list is gone. The slow Jeep from outside: the disc stands at the same
 *       place, with one digit in its middle.
 * </ul>
 */
public final class VehicleSeatClientGameTest implements FabricClientGameTest {
    /** The colour of the needle of the speedometer. */
    private static final int NEEDLE_RED = 0xFFC8281E;

    /** One flat strip. */
    private static final int NEEDLE_CORNERS = 4;

    /** From rest to top speed the needle goes over 80 % of a dial of 240 degrees. */
    private static final double NEEDLE_TURN = 192;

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
        // It still rolls: the brake is a matter of VehicleDrive, and each tick costs time.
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

    /** Requires this many of the driver's arms on the steering wheel. Client thread. */
    static void requireHandsOnTheWheel(VehicleRun run, VehicleRun.Moment now, int arms) {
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
                        requireDisc(run, now, speedOf(now.car()));
                        run.check(
                                now.car().car().speed > 6,
                                "the Jeep outside goes at only " + now.car().car().speed);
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
    static @Nullable String disc(Minecraft client) {
        // The disc moves its pose and writes at its origin. Nothing else of the HUD does that.
        return VehicleRun.hudText(client).stream()
                .filter(text -> text.x() == 0 && text.y() == 0)
                .map(text -> text.value())
                .filter(text -> text.chars().allMatch(Character::isDigit))
                .findFirst()
                .orElse(null);
    }
}
