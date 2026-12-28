package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.event.entity.CompileEntityRenderStateEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.client.vehicle.VehicleView;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSeats;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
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
 * passenger nor a driver with the setting off has one. In each Jeep the right door opens for a
 * guest who gets in on the right, while the left one stays shut (F1.15). At night a Jeep with roll
 * bars or a soft top draws six beams, the open Jeep and the truck draw two, and none is left when
 * the lights go off (F1.15).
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
 *   <li>{@code f115_seat_arms}: eight cells of the parked vehicle, the lower middle of the driver's
 *       view: one line for the Jeep with roll bars, one for the truck. In each line from left to
 *       right: a skin with wide arms, wheel straight; the same at full lock to the left; a skin
 *       with slim arms, wheel straight; the same at full lock. The accepted look is "Halfway" in
 *       {@code docs/mockups/f1.15/ghosts-and-arms/shots/jeep_roll_bar-arms.png} and {@code
 *       truck_fmtv-arms.png}. The arms are as thick as there, and at full lock as thick as with a
 *       straight wheel. A slim arm is a quarter narrower on its broad side. Each hand still lies on
 *       the rim, in the Jeep no arm covers the needle, and the skin is not torn or stretched.
 *   <li>{@code f115_roof_beams}: eight whole pictures at night with the lights on. The Jeep with
 *       roll bars from its left side and from ahead, then the Jeep with the soft top in the same
 *       two views: from each of the four lamps on the frame of the windscreen goes a faint warm
 *       beam, as from the two headlights, and it begins at the lamp. Then the open Jeep and the
 *       truck from the side: only the headlights have beams. Then the driver's view in the first
 *       two Jeeps: the road ahead can be seen, and no hard edge of a beam stands in the view. The
 *       light on the road is that of the two headlights only.
 *   <li>{@code f115_jeep_door_open}: three cells from ahead of the Jeep: with roll bars, with the
 *       soft top, open. In each cell the right door, at the left of the picture, stands open and
 *       points outward, with its mirror on it; the left door is shut. The guest sits on the right
 *       seat. The driver is the player who looks, so the game does not draw him.
 *   <li>{@code f115_jeep_door_inside}: the same three Jeeps in the same tick, from the right and
 *       behind. Behind the open door are the floor, the sill, the seat and the guest, with no hole
 *       in the body. The red rear end of the sill stays on the body. Under the soft top the canvas
 *       side stays where it is.
 *   <li>{@code f115_jeep_doors_shut}: six cells of the parked Jeep with roll bars: from ahead, from
 *       behind, from its left, from its right, from above and from below. The Jeep looks as in
 *       {@code f43_build} and has no gap, no line and no flicker at the edge of a door or at the
 *       cut in the sill.
 * </ul>
 */
public final class VehicleSeatClientGameTest implements FabricClientGameTest {
    /** The colour of the needle of the speedometer. */
    private static final int NEEDLE_RED = 0xFFC8281E;

    /** One flat strip. */
    private static final int NEEDLE_CORNERS = 4;

    /** From rest to top speed the needle goes over 80 % of a dial of 240 degrees. */
    private static final double NEEDLE_TURN = 192;

    /** The steering wheel goes from one end to the other in less than half of this. */
    private static final int LOCK_LIMIT_TICKS = 40;

    /** {@code DriverHandsLayer} keeps the driver's skin under this name. */
    private static final DataTicket<PlayerSkin> SKIN =
            DataTicket.create("projectnublar_driver_skin", PlayerSkin.class);

    /** The skin that the arms on the wheel show, or null for the player's own. Client thread. */
    private static @Nullable PlayerSkin shownSkin;

    /** With shut doors a Jeep is widest at its mirrors: 1.5 blocks from its middle. */
    private static final double SHUT_REACH = 1.6;

    /** An open door ends 2.29 blocks from the middle of a Jeep. */
    private static final double OPEN_REACH = 2.25;

    /** A door takes 4 ticks to open and stays open for 17. */
    private static final int DOOR_LIMIT_TICKS = 40;

    private static final int DOOR_FIELD_OF_VIEW = 50;

    /** So high above the field the parked Jeep stands on barriers, which nobody sees. */
    private static final int BLOCKS_ABOVE_THE_FIELD = 8;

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
                part(scene, "the arms", () -> theArmsAreAsThickAsApproved(scene));
                part(scene, "the speed disc", () -> theDiscShowsTheSpeed(scene, sheets.hud));
                scene.part("the sheets", () -> sheets.save(scene));
            }
            try (Restore _ = scene.fieldOfView(DOOR_FIELD_OF_VIEW)) {
                part(scene, "an open door", () -> theDoorOfTheGuestSwingsOpen(scene));
                part(scene, "shut doors", () -> theParkedJeepFromSixSides(scene));
                scene.input.command("time set midnight");
                part(scene, "the roof beams", () -> theRoofLampsThrowBeams(scene));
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

    // ---- The arms ----

    /** The player of a test has one skin, so the other one goes into the frame before it draws. */
    private static void theArmsAreAsThickAsApproved(VehicleScene scene) {
        CompileEntityRenderStateEvent.EVENT.register(event -> {
            var state = event.getRenderState();
            if (shownSkin != null && state.getGeckolibData(SKIN) != null) {
                state.addGeckolibData(SKIN, shownSkin);
            }
        });
        List<Model> models =
                MODELS.stream()
                        .filter(model -> List.of("roll_bar", "truck").contains(model.name))
                        .toList();
        List<String> cells =
                models.stream()
                        .flatMap(model ->
                                Stream.of("_wide", "_wide_lock", "_slim", "_slim_lock")
                                        .map(model.name::concat))
                        .toList();
        JudgeSheet sheet =
                new JudgeSheet("f115_seat_arms", 4, cells)
                        .aim(VehicleScene.PICTURE_WIDTH / 2, VehicleScene.PICTURE_HEIGHT);
        try {
            for (Model model : models) {
                UUID id = parked(scene, model.kind, model.variation, onField(0, 0), EAST);
                try (VehicleRun run = new VehicleRun(scene, id, model.name + ", the arms")) {
                    run.ticks(12, now -> {});
                    for (PlayerModelType type :
                            List.of(PlayerModelType.WIDE, PlayerModelType.SLIM)) {
                        armsAtBothPlaces(run, type, sheet, model.name);
                    }
                }
                leave(scene, id);
            }
        } finally {
            scene.context.runOnClient(_ -> shownSkin = null);
        }
        sheet.save(scene);
    }

    private static void armsAtBothPlaces(
            VehicleRun run, PlayerModelType type, JudgeSheet sheet, String model) {
        String cell = model + "_" + type.getSerializedName();
        run.scene.context.runOnClient(_ -> shownSkin = skinOf(type));
        run.ticks(1, now -> armsPicture(run, now, sheet, cell));
        run.scene.hold(VehicleKeys.LEFT);
        run.until("full lock", LOCK_LIMIT_TICKS, now -> now.car().car().lock == 1);
        run.ticks(1, now -> armsPicture(run, now, sheet, cell + "_lock"));
        run.scene.release(VehicleKeys.LEFT);
        run.until("a straight wheel", LOCK_LIMIT_TICKS, now -> now.car().car().lock == 0);
        run.ticks(1, now -> {});
    }

    private static void armsPicture(
            VehicleRun run, VehicleRun.Moment now, JudgeSheet sheet, String cell) {
        requireHandsOnTheWheel(run, now, 2);
        run.picture(now.client(), sheet.cell(cell), VehicleRun.END_OF_TICK);
    }

    /** Returns the skin of the game that the approved pictures of the arms show. */
    private static PlayerSkin skinOf(PlayerModelType type) {
        Identifier file =
                Identifier.withDefaultNamespace(
                        "entity/player/" + type.getSerializedName() + "/efe");
        return PlayerSkin.insecure(new ClientAsset.ResourceTexture(file), null, null, type);
    }

    // ---- The beams of the roof lamps ----

    private static void theRoofLampsThrowBeams(VehicleScene scene) {
        List<String> cells =
                List.of(
                        "roll_bar_side",
                        "roll_bar_ahead",
                        "soft_top_side",
                        "soft_top_ahead",
                        "open_side",
                        "truck_side",
                        "roll_bar_driver",
                        "soft_top_driver");
        JudgeSheet sheet = JudgeSheet.whole("f115_roof_beams", 2, cells);
        for (Model model : MODELS) {
            UUID id = parked(scene, model.kind, model.variation, onField(0, 0), EAST);
            NightRoads.awaitLights(scene, id, true);
            int roofLamps = model.kind.spec().roofLamps(model.variation).size();
            try (VehicleRun run = new VehicleRun(scene, id, model.name + " at night")) {
                run.ticks(
                        1,
                        now -> {
                            requireBeams(run, now, 2 + roofLamps);
                            VehicleEntity car = now.car();
                            run.pictureFrom(
                                    now.client(),
                                    sheet.cell(model.name + "_side"),
                                    VehicleRun.beside(car, 9, 15, 3),
                                    VehicleRun.beside(car, 9, 0, 2));
                            if (roofLamps > 0) {
                                run.pictureFrom(
                                        now.client(),
                                        sheet.cell(model.name + "_ahead"),
                                        VehicleRun.beside(car, 8, 4, 3.4),
                                        VehicleRun.beside(car, 0, 0, 2));
                                run.picture(
                                        now.client(),
                                        sheet.cell(model.name + "_driver"),
                                        VehicleRun.END_OF_TICK);
                            }
                        });
                scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
                NightRoads.awaitLights(scene, id, false);
                run.ticks(1, now -> requireBeams(run, now, 0));
            }
            leave(scene, id);
        }
        sheet.save(scene);
    }

    private static void requireBeams(VehicleRun run, VehicleRun.Moment now, int beams) {
        int drawn =
                DrawnVehicle.of(now.client(), now.car(), VehicleRun.END_OF_TICK)
                        .passes("vehicle_beam")
                        .size();
        run.check(drawn == beams, now.tick(), drawn + " beams hang in the air, not " + beams);
    }

    // ---- The doors of the Jeep ----

    /** A guest gets in beside the driver, as with a click on the Jeep. */
    private static void theDoorOfTheGuestSwingsOpen(VehicleScene scene) {
        List<Model> jeeps =
                MODELS.stream().filter(model -> model.kind == VehicleKind.JEEP).toList();
        List<String> names = jeeps.stream().map(Model::name).toList();
        JudgeSheet ahead = new JudgeSheet("f115_jeep_door_open", names.size(), names);
        JudgeSheet inside = new JudgeSheet("f115_jeep_door_inside", names.size(), names);
        VehicleGuest guest = VehicleRun.guest(scene, "Passenger", onField(0, 6));
        for (Model model : jeeps) {
            UUID id = parked(scene, model.kind, model.variation, onField(0, 0), EAST);
            try (VehicleRun run = new VehicleRun(scene, id, model.name + " with its doors")) {
                run.ticks(1, now -> requireDoors(run, now, false));
                scene.change(level -> VehicleSeats.board(VehicleScene.vehicle(level, id), guest));
                run.until(
                        "the right door is open",
                        DOOR_LIMIT_TICKS,
                        now -> reach(now, false) > OPEN_REACH);
                run.ticks(
                        1,
                        now -> {
                            requireDoors(run, now, true);
                            VehicleEntity car = now.car();
                            run.pictureFrom(
                                    now.client(),
                                    ahead.cell(model.name),
                                    VehicleRun.beside(car, 6.5, 0, 2.4),
                                    VehicleRun.beside(car, 0, -0.3, 1.1));
                            run.pictureFrom(
                                    now.client(),
                                    inside.cell(model.name),
                                    VehicleRun.beside(car, -2.6, -4.4, 2.2),
                                    VehicleRun.beside(car, -0.2, -0.9, 1.1));
                        });
                run.until(
                        "the right door is shut",
                        DOOR_LIMIT_TICKS,
                        now -> reach(now, false) < SHUT_REACH);
            }
            leave(scene, id);
            scene.change(level -> guest.setPos(onField(0, 6)));
        }
        ahead.save(scene);
        inside.save(scene);
    }

    /** Requires a shut left door, and the right one open or shut. Client thread. */
    private static void requireDoors(VehicleRun run, VehicleRun.Moment now, boolean rightIsOpen) {
        double left = reach(now, true);
        double right = reach(now, false);
        run.check(left < SHUT_REACH, now.tick(), "the left door stands out to " + left);
        run.check(
                rightIsOpen ? right > OPEN_REACH : right < SHUT_REACH,
                now.tick(),
                "the right door stands out to " + right);
    }

    /** Returns how far the drawn model reaches to one side of its middle. Client thread. */
    private static double reach(VehicleRun.Moment now, boolean left) {
        DrawnVehicle.Pass model =
                DrawnVehicle.of(now.client(), now.car(), VehicleRun.END_OF_TICK).model();
        double farthest = 0;
        for (int corner = 0; corner < model.size(); corner++) {
            double place = model.left(corner);
            farthest = Math.max(farthest, left ? place : -place);
        }
        return farthest;
    }

    /** The Jeep stands in the air, so that a camera can look at it from below. */
    private static void theParkedJeepFromSixSides(VehicleScene scene) {
        int up = VehicleScene.GROUND_Y + BLOCKS_ABOVE_THE_FIELD;
        scene.box(Blocks.BARRIER.defaultBlockState(), -4, up - 1, -4, 4, up - 1, 4);
        scene.stand(onField(0, 10), onField(0, 0));
        Vec3 at = onField(0, 0).add(0, BLOCKS_ABOVE_THE_FIELD, 0);
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, at, EAST, 1);

        // The Jeep reaches 0.3 farther behind its place than ahead of it.
        VehicleSpec.Point middle = new VehicleSpec.Point(-0.15, 0, 1.2);
        Map<String, VehicleSpec.Point> eyes = new LinkedHashMap<>();
        eyes.put("ahead", new VehicleSpec.Point(8, 0, 1.2));
        eyes.put("behind", new VehicleSpec.Point(-8.6, 0, 1.2));
        eyes.put("left", new VehicleSpec.Point(-0.15, 8.6, 1.2));
        eyes.put("right", new VehicleSpec.Point(-0.15, -8.6, 1.2));
        eyes.put("above", new VehicleSpec.Point(-0.15, 0, 10));
        eyes.put("below", new VehicleSpec.Point(-0.15, 0, -7.4));
        JudgeSheet sheet = new JudgeSheet("f115_jeep_doors_shut", 2, List.copyOf(eyes.keySet()));
        try (VehicleRun run = new VehicleRun(scene, id, "parked jeep")) {
            run.ticks(3, now -> {});
            run.ticks(
                    1,
                    now -> {
                        requireDoors(run, now, false);
                        eyes.forEach((side, eye) ->
                                run.pictureFrom(
                                        now.client(),
                                        sheet.cell(side),
                                        VehicleRun.inWorld(now.car(), eye, VehicleRun.END_OF_TICK),
                                        VehicleRun.inWorld(
                                                now.car(), middle, VehicleRun.END_OF_TICK)));
                    });
        }
        sheet.save(scene);
        scene.discard(id);
        scene.box(Blocks.AIR.defaultBlockState(), -4, up - 1, -4, 4, up - 1, 4);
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
