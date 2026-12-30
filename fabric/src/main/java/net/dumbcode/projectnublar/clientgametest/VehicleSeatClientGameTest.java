package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.placed;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.word;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.event.entity.CompileEntityRenderStateEvent;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.client.vehicle.VehicleView;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSeats;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Scene 2, part 2 (F4.3): what a driver sees on his seat, with the HUD on: his hands on the wheel,
 * the instruments on the dashboard, the gauge and the list of the keys. {@link
 * VehicleSeatItemsClientGameTest} has the items in his hands and the keys.
 *
 * <p>In code: both arms are on the wheel with empty hands; the needle of all four models is drawn
 * in every frame and turns by 180 degrees from rest to top speed; the list has the lines of its
 * rider at its place, at GUI scale 1, 2 and 3 and in a narrow window (F1.15); the gauge shows the
 * speed of the car, and neither a passenger nor a driver with the setting off has one. In each Jeep
 * the right door opens for a guest who gets in on the right, while the left one stays shut (F1.15).
 * At night a Jeep with roll bars or a soft top draws six beams, the open Jeep and the truck draw
 * two, and none is left when the lights go off (F1.15).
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
 *       the camera. A small red needle stands on the gauge of the dashboard: it points to the left,
 *       then straight up, then to the right. No second pair of hands hangs in the picture.
 *   <li>{@code f43_seat_truck}: the same three cells for the truck. It has two gauges with a needle
 *       each, in the upper outer corners of its two dials. The rim of the steering wheel hides
 *       neither of them. The left one shows the speed, the right one how fast the engine turns.
 *   <li>{@code f115_seat_inside}: six cells, the lower middle of the driver's view at 14 blocks per
 *       second with the lights on: the Jeep with roll bars, with the soft top, the open Jeep, the
 *       truck; then the parked truck at full lock to the left and to the right. Lay the first,
 *       second and fourth cell beside {@code inside-roll-bar.png}, {@code inside-soft-top.png} and
 *       {@code inside-truck.png} in {@code docs/mockups/f1.15/vehicle-hud/shots/}: gauge, digits,
 *       "b/s", the letter D and the lamps stand at the same places with the same colours. Only the
 *       lamp of the lights is lit, with a bar under it; the page shows the winch lamp lit too. The
 *       open Jeep looks like the one with roll bars. At full lock the speed needle and the digit 0
 *       of the truck can be read; the spoke may cover a part of the letter or of a lamp.
 *   <li>{@code f115_seat_keys_1}, {@code _2} and {@code _3}: the list of the keys at GUI scale 1, 2
 *       and 3, four whole pictures each: the driver of the Jeep (Handbrake, Horn, Lights, Winch,
 *       Soft Top, Change Seat, Look Back, Get Out), the driver of the truck (the same without Winch
 *       and Soft Top), a passenger of the Jeep (Lights, Soft Top, Change Seat, Look Back, Get Out)
 *       and one of the truck (no Soft Top). White lines at the right side, each with its key in
 *       square brackets, none cut by the edge. The last line stands at the same height in all four.
 *   <li>{@code f115_seat_keys_narrow_jeep_driver}, {@code _truck_driver}, {@code _jeep_passenger}
 *       and {@code _truck_passenger}: the same in a small window. The list stands in the left half,
 *       8 GUI pixels from the edge, and the small gauge of the driver at the right.
 *   <li>{@code f115_seat_keys_hook}: the driver of a Jeep whose hook is on a log: "Winch pull [W]"
 *       and under it "Winch off [R]" stand in the place of "Winch [R]".
 *   <li>{@code f43_seat_hud}: three whole pictures. The parked Jeep: at the right is the list of
 *       the keys, and at the lower right the round gauge with 00 and N. The truck at top speed: its
 *       steel gauge shows 20 and D, and the list is gone. The slow Jeep from outside: the gauge
 *       stands at the same place.
 *   <li>{@code f115_gauge_jeep}, {@code f115_gauge_truck}: the gauge at GUI scale 3 in the states
 *       of the page (F1.15 V14b), from left to right and from the top down: driving, boost, full
 *       drift charge, handbrake at rest, song, left-handed player with a torch and the attack
 *       indicator, snow, stalled in deep water, night, and for the Jeep the winch pulling. Lay each
 *       cell beside {@code jeep-<state>.png} or {@code truck-<state>.png} in {@code
 *       docs/mockups/f1.15/vehicle-hud/shots/}: every mark, digit, lamp and colour of the gauge
 *       stands at the same place 4 GUI pixels from the corner. The speed of the drift and of the
 *       winch and the length of the cable differ. In {@code truck-handbrake.png} the page has no
 *       needle in the small rev dial; the game has one, at the left, as in {@code
 *       truck-stalled.png}. Nothing of the gauge touches the hotbar or the slot with the torch.
 *   <li>{@code f115_gauge_jeep_scale_1}, {@code _2} and {@code _4}, {@code f115_gauge_jeep_narrow}
 *       and the same for the truck: driving at the other GUI scales and in the small window. Each
 *       pixel of the gauge is a sharp square. The narrow one looks as {@code jeep-narrow.png} and
 *       {@code truck-narrow.png} and stands over the level of the hotbar.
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
 *       points outward, and its mirror stays on the body; the left door is shut. The guest sits on
 *       the right seat. The driver is the player who looks, so the game does not draw him.
 *   <li>{@code f115_jeep_door_inside}: the same three Jeeps in the same tick, from the right and
 *       behind. Behind the open door are the floor, the sill, the seat and the guest, with no hole
 *       in the body. The red rear end of the sill stays on the body. Under the soft top the canvas
 *       side stays where it is.
 *   <li>{@code f115_jeep_doors_shut}: six cells of the parked Jeep with roll bars: from ahead, from
 *       behind, from its left, from its right, from above and from below. The Jeep looks as in
 *       {@code f43_build} and has no gap, no line and no flicker at the edge of a door or at the
 *       cut in the sill.
 *   <li>{@code f115_aim_slope_jeep}, {@code f115_aim_slope_truck}: two whole pictures (F1.15,
 *       PT43). A Jeep, then a truck, stands nose down on a ramp of slabs, and a player on the ramp
 *       looks at the driver's door. The crosshair in the middle of the picture lies on the drawn
 *       door. In code: with one click there he sits behind the wheel.
 * </ul>
 */
public final class VehicleSeatClientGameTest implements FabricClientGameTest {
    /** The colours of a needle: with roll bars, open and in the truck, and with the soft top. */
    private static final List<Integer> NEEDLE_COLOURS = List.of(0xFFFF6B51, 0xFFFF8060);

    /** The nose of a vehicle on the ramp looks down it. */
    private static final float WEST = 90;

    /** One flat strip. */
    private static final int NEEDLE_CORNERS = 4;

    /** From rest to top speed the needle goes over a half circle. */
    private static final double NEEDLE_TURN = 180;

    /** The speed of the approved pictures of the instruments, in blocks per second. */
    private static final double INSIDE_SPEED = 14;

    /** The list comes when the vehicle has stood for 10 ticks. */
    private static final int LIST_TICKS = 15;

    /** The left edge and the last line of the list, from the right and the lower edge. */
    private static final int LIST_FROM_RIGHT = 114;

    private static final int LIST_LAST_LINE = 132;

    /** The size of the small window in GUI pixels, and the left edge of the list in it. */
    private static final WindowSize NARROW = new WindowSize(640, 480, 2);

    private static final int LIST_NARROW_LEFT = 8;

    /** The name of the values of the instruments in the state of a frame. */
    private static final String DASHBOARD = "projectnublar_vehicle_dashboard";

    private static final int TIMED_WARM_UP_FRAMES = 100;
    private static final int TIMED_FRAMES = 300;

    /** Whether the frame loses its instruments before it draws. Client thread. */
    private static boolean noInstruments;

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

    /**
     * A box around the door on the driver's side, as the model has it on level ground.
     *
     * @param low its lower rear corner on the side of the vehicle: forward, left and up
     * @param high its upper front corner on the outside
     */
    private record Door(Vec3 low, Vec3 high) {}

    private static final Door JEEP_DOOR =
            new Door(new Vec3(-0.98, 0.94, 0.92), new Vec3(0.38, 1.07, 1.57));
    private static final Door TRUCK_DOOR =
            new Door(new Vec3(-0.12, 1.25, 1.85), new Vec3(1.05, 1.70, 2.90));

    /** The ramp of the aim part climbs to the east from here, half a block per block. */
    private static final int RAMP_X = 30;

    private static final int RAMP_LENGTH = 16;

    /** One model with its name in the pictures. */
    private record Model(String name, VehicleKind kind, int variation) {}

    private static final List<Model> MODELS =
            List.of(
                    new Model("roll_bar", VehicleKind.JEEP, 1),
                    new Model("soft_top", VehicleKind.JEEP, 2),
                    new Model("open", VehicleKind.JEEP, 3),
                    new Model("truck", VehicleKind.TRUCK, 1));

    /** One rider of a parked vehicle with the actions that he reads. */
    private record Reader(String name, VehicleKind kind, int seat, List<String> actions) {}

    private static final List<Reader> READERS =
            List.of(
                    new Reader(
                            "jeep_driver",
                            VehicleKind.JEEP,
                            0,
                            List.of(
                                    "Handbrake",
                                    "Horn",
                                    "Lights",
                                    "Winch",
                                    "Soft Top",
                                    "Change Seat",
                                    "Look Back",
                                    "Get Out")),
                    new Reader(
                            "truck_driver",
                            VehicleKind.TRUCK,
                            0,
                            List.of(
                                    "Handbrake",
                                    "Horn",
                                    "Lights",
                                    "Change Seat",
                                    "Look Back",
                                    "Get Out")),
                    new Reader(
                            "jeep_passenger",
                            VehicleKind.JEEP,
                            1,
                            List.of("Lights", "Soft Top", "Change Seat", "Look Back", "Get Out")),
                    new Reader(
                            "truck_passenger",
                            VehicleKind.TRUCK,
                            1,
                            List.of("Lights", "Change Seat", "Look Back", "Get Out")));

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
                part(scene, "the instruments", () -> theInstrumentsStandAsApproved(scene));
                part(scene, "the list of the keys", () -> theListStandsAtItsPlace(scene));
                part(scene, "the hook on a log", () -> theListSaysHowToPull(scene));
                part(scene, "the cost of the instruments", () -> timeTheInstruments(scene));
                part(scene, "the gauge", () -> theGaugeShowsTheSpeed(scene, sheets.hud));
                VehicleGaugePictures.take(scene);
                part(
                        scene,
                        "the Jeep's door on a slope",
                        () -> oneClickOnTheDrawnDoorGetsIn(scene, MODELS.get(2), JEEP_DOOR));
                part(
                        scene,
                        "the truck's door on a slope",
                        () -> oneClickOnTheDrawnDoorGetsIn(scene, MODELS.get(3), TRUCK_DOOR));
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
                double between = between(needle[0], needle[1]);
                run.check(
                        Math.abs(between - NEEDLE_TURN) < 10,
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
     * Returns the way from the middle of the speed gauge to the tip of its drawn needle, or null.
     * The truck has a second needle for the rounds of its engine.
     */
    private static @Nullable Vec3 needle(VehicleRun run, VehicleRun.Moment now, float partialTick) {
        List<Vec3> tips = new ArrayList<>();
        for (DrawnVehicle.Pass pass :
                DrawnVehicle.of(now.client(), now.car(), partialTick).passes("text_background")) {
            for (int i = 0; i < pass.size(); i += NEEDLE_CORNERS) {
                if (NEEDLE_COLOURS.contains(pass.colour(i))) {
                    Vec3 tip = pass.place(i).add(pass.place(i + 3)).scale(0.5);
                    Vec3 middle = pass.place(i + 1).add(pass.place(i + 2)).scale(0.5);
                    tips.add(tip.subtract(middle));
                }
            }
        }
        int dials = now.car().kind() == VehicleKind.TRUCK ? 2 : 1;
        run.check(
                tips.size() == dials,
                now.tick(),
                tips.size() + " needles at " + partialTick + " of the tick, not " + dials);
        return tips.isEmpty() ? null : tips.getFirst();
    }

    private static double between(Vec3 a, Vec3 b) {
        return Math.toDegrees(Math.acos(Math.clamp(a.normalize().dot(b.normalize()), -1, 1)));
    }

    // ---- The instruments ----

    private static void theInstrumentsStandAsApproved(VehicleScene scene) {
        List<String> cells =
                Stream.concat(
                                MODELS.stream().map(Model::name),
                                Stream.of("truck_left", "truck_right"))
                        .toList();
        JudgeSheet sheet =
                new JudgeSheet("f115_seat_inside", 2, cells)
                        .aim(VehicleScene.PICTURE_WIDTH / 2, VehicleScene.PICTURE_HEIGHT);
        for (Model model : MODELS) {
            UUID id = parked(scene, model.kind, model.variation, onField(0, 0), EAST);
            scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
            NightRoads.awaitLights(scene, id, true);
            try (VehicleRun run = new VehicleRun(scene, id, model.name + ", its instruments")) {
                if (model.kind == VehicleKind.TRUCK) {
                    atFullLock(run, VehicleKeys.LEFT, 1, sheet.cell("truck_left"));
                    atFullLock(run, VehicleKeys.RIGHT, -1, sheet.cell("truck_right"));
                }
                scene.hold(VehicleKeys.GAS);
                scene.rollAt(id, INSIDE_SPEED);
                run.atMost(INSIDE_SPEED);
                run.ticks(12, now -> {});
                run.ticks(
                        1,
                        now ->
                                run.picture(
                                        now.client(),
                                        sheet.cell(model.name),
                                        VehicleRun.END_OF_TICK));
            }
            leave(scene, id);
        }
        sheet.save(scene);
    }

    /** Takes a picture of the parked vehicle with its steering wheel at one end. */
    private static void atFullLock(
            VehicleRun run, KeyMapping key, int lock, Consumer<NativeImage> picture) {
        run.scene.hold(key);
        run.until("full lock", LOCK_LIMIT_TICKS, now -> now.car().car().lock == lock);
        run.ticks(1, now -> run.picture(now.client(), picture, VehicleRun.END_OF_TICK));
        run.scene.release(key);
        run.until("a straight wheel", LOCK_LIMIT_TICKS, now -> now.car().car().lock == 0);
    }

    /**
     * Times the driver's view of a Jeep and of a truck by day, with the instruments and without
     * them. A frame may be 0.1 ms longer with them: compare the medians in the log.
     */
    private static void timeTheInstruments(VehicleScene scene) {
        CompileEntityRenderStateEvent.EVENT.register(event ->
                event.getRenderState()
                        .getDataMap()
                        .keySet()
                        .removeIf(value -> noInstruments && value.id().equals(DASHBOARD)));
        try (Restore _ = FramePerformance.fixedSettings(scene.context)) {
            for (VehicleKind kind : VehicleKind.values()) {
                UUID id = parked(scene, kind, 0, 0);
                for (boolean isOff : new boolean[] {false, true}) {
                    scene.context.runOnClient(_ -> noInstruments = isOff);
                    try (FramePerformance frames =
                            FramePerformance.start(scene.context, List.of())) {
                        frames.settled(
                                "the driver's view, "
                                        + VehicleRun.word(kind)
                                        + (isOff ? ", no instruments" : ", with instruments"),
                                TIMED_WARM_UP_FRAMES,
                                TIMED_FRAMES,
                                0,
                                () -> "");
                    }
                }
                leave(scene, id);
            }
        } finally {
            scene.context.runOnClient(_ -> noInstruments = false);
        }
    }

    // ---- The list of the keys ----

    private static void theListStandsAtItsPlace(VehicleScene scene) {
        List<String> names = READERS.stream().map(Reader::name).toList();
        for (int scale = 1; scale <= 3; scale++) {
            WindowSize size =
                    new WindowSize(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT, scale);
            JudgeSheet sheet = JudgeSheet.whole("f115_seat_keys_" + scale, 2, names);
            try (Restore _ = ProcessorScene.window(scene.context, size)) {
                for (Reader reader : READERS) {
                    UUID id = seated(scene, reader);
                    try (VehicleRun run = new VehicleRun(scene, id, reader.name)) {
                        run.ticks(LIST_TICKS, now -> {});
                        run.ticks(
                                1,
                                now -> {
                                    requireList(run, now, reader.actions, false);
                                    run.picture(
                                            now.client(),
                                            sheet.cell(reader.name),
                                            VehicleRun.END_OF_TICK);
                                });
                    }
                    leave(scene, id);
                }
            }
            sheet.save(scene);
        }
        try (Restore _ = ProcessorScene.window(scene.context, NARROW)) {
            for (Reader reader : READERS) {
                UUID id = seated(scene, reader);
                try (VehicleRun run = new VehicleRun(scene, id, reader.name + ", narrow")) {
                    run.ticks(LIST_TICKS, now -> {});
                    run.ticks(1, now -> requireList(run, now, reader.actions, true));
                }
                // At the real size of the window: the HUD must not be laid out for another one.
                scene.context.takeScreenshot("f115_seat_keys_narrow_" + reader.name);
                leave(scene, id);
            }
        }
    }

    private static UUID seated(VehicleScene scene, Reader reader) {
        UUID id = parked(scene, reader.kind, 0, 0);
        if (reader.seat > 0) {
            scene.seat(id, reader.seat);
        }
        return id;
    }

    /** Requires these actions from top to bottom, each with its key, at the approved place. */
    private static void requireList(
            VehicleRun run, VehicleRun.Moment now, List<String> actions, boolean isNarrow) {
        List<GuiProbe.DrawnText> lines =
                VehicleRun.hudText(now.client()).stream()
                        .filter(text -> text.value().matches(".+ \\[.+]"))
                        .toList();
        List<String> shown =
                lines.stream()
                        .map(line -> line.value().substring(0, line.value().indexOf(" [")))
                        .toList();
        run.check(shown.equals(actions), now.tick(), "the list shows " + shown);
        if (lines.isEmpty()) {
            return;
        }
        var window = now.client().getWindow();
        int left = isNarrow ? LIST_NARROW_LEFT : window.getGuiScaledWidth() - LIST_FROM_RIGHT;
        run.check(
                lines.stream().allMatch(line -> line.x() == left),
                now.tick(),
                "the list begins at " + lines.getFirst().x() + ", not " + left);
        int above = window.getGuiScaledHeight() - lines.getLast().y();
        run.check(
                above == LIST_LAST_LINE,
                now.tick(),
                "the last line stands " + above + " above the lower edge");
    }

    private static void theListSaysHowToPull(VehicleScene scene) {
        int logX = 11;
        int ground = VehicleScene.GROUND_Y;
        scene.box(Blocks.OAK_LOG.defaultBlockState(), logX, ground, 0, logX, ground + 3, 0);
        UUID id = parked(scene, VehicleKind.JEEP, 0, 0);
        List<String> actions = new ArrayList<>(READERS.getFirst().actions);
        int winch = actions.indexOf("Winch");
        actions.set(winch, "Winch off");
        actions.add(winch, "Winch pull");
        JudgeSheet sheet = JudgeSheet.whole("f115_seat_keys_hook", 1, List.of("hook"));
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep with its hook on a log")) {
            scene.hookByHand(id, new BlockPos(logX, ground + 1, 0));
            run.until("the hook is on the log", 20, now -> now.car().winchBlock() != null);
            run.ticks(LIST_TICKS, now -> {});
            run.ticks(
                    1,
                    now -> {
                        requireList(run, now, actions, false);
                        run.picture(now.client(), sheet.cell("hook"), VehicleRun.END_OF_TICK);
                    });
        }
        leave(scene, id);
        sheet.save(scene);
        scene.box(Blocks.AIR.defaultBlockState(), logX, ground, 0, logX, ground + 3, 0);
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

    // ---- The gauge ----

    private static void theGaugeShowsTheSpeed(VehicleScene scene, JudgeSheet hud) {
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        try (VehicleRun run = new VehicleRun(scene, jeep, "jeep with its gauge")) {
            run.ticks(3, now -> requireSpeed(run, now, "0"));
            scene.hold(VehicleKeys.GAS);
            run.atMost(7);
            run.ticks(20, now -> requireSpeed(run, now, speedOf(now.car())));
            scene.ownView(CameraType.THIRD_PERSON_BACK);
            scene.turnView(EAST + 30, 14);
            run.ticks(6, now -> requireSpeed(run, now, speedOf(now.car())));
            run.ticks(
                    1,
                    now -> {
                        requireSpeed(run, now, speedOf(now.car()));
                        run.check(
                                now.car().car().speed > 6,
                                "the Jeep outside goes at only " + now.car().car().speed);
                        run.picture(now.client(), hud.cell("outside"), VehicleRun.END_OF_TICK);
                    });
            scene.ownView(CameraType.FIRST_PERSON);
            run.atMost(28);
            run.ticks(30, now -> requireSpeed(run, now, speedOf(now.car())));
            try (Restore _ = scene.setting("speed_display", false)) {
                run.ticks(3, now -> requireSpeed(run, now, null));
            }
            run.ticks(1, now -> requireSpeed(run, now, speedOf(now.car())));
        }
        stop(scene, jeep, "jeep after the gauge");
        scene.seat(jeep, 1);
        try (VehicleRun run = new VehicleRun(scene, jeep, "a passenger")) {
            run.ticks(3, now -> requireSpeed(run, now, null));
        }
        leave(scene, jeep);
    }

    private static String speedOf(VehicleEntity car) {
        return Long.toString(Math.round(Math.abs(car.car().speed)));
    }

    private static void requireSpeed(
            VehicleRun run, VehicleRun.Moment now, @Nullable String wanted) {
        String shown = gaugeSpeed(now.client());
        run.check(
                Objects.equals(shown, wanted),
                now.tick(),
                "the gauge shows " + shown + ", not " + wanted);
    }

    /** Returns the speed that the gauge shows, or null when the HUD draws none. */
    static @Nullable String gaugeSpeed(Minecraft client) {
        // The large digits move the pose and stand at its origin. Nothing else of the HUD does
        // that.
        String digits =
                VehicleRun.hudText(client).stream()
                        .filter(text -> text.x() == 0 && text.y() == 0)
                        .map(GuiProbe.DrawnText::value)
                        .filter(text -> text.chars().allMatch(Character::isDigit))
                        .collect(Collectors.joining());
        // The Jeep writes a leading zero.
        return digits.isEmpty() ? null : Integer.toString(Integer.parseInt(digits));
    }

    // ---- The aim on a slope ----

    /**
     * The nose looks down the ramp, so the solid boxes stand in the air over the drawn body; those
     * of the truck are out of the player's reach. He aims at the middle of the door as the game
     * draws it there.
     */
    private static void oneClickOnTheDrawnDoorGetsIn(VehicleScene scene, Model model, Door door) {
        UUID level = placed(scene, model.kind, onField(0, 0), WEST, model.variation);
        List<Integer> panel = cornersIn(door, scene.drawn(level).model());
        scene.check(panel.size() >= 4, "The door has only the corners " + panel);
        scene.discard(level);

        ramp(scene);
        double x = RAMP_X + 1 + model.kind.spec().nose();
        double y = rampTop(Mth.floor(x - model.kind.spec().tail()));
        UUID id = placed(scene, model.kind, new Vec3(x, y, 0.5), WEST, model.variation);
        scene.context.waitTicks(10);
        DrawnVehicle drawn = scene.drawn(id);
        Vec3 sum = Vec3.ZERO;
        for (int corner : panel) {
            sum = sum.add(drawn.model().place(corner));
        }
        Vec3 aimed = drawn.at().add(sum.scale(1.0 / panel.size()));

        scene.gameMode(GameType.SURVIVAL);
        scene.input.put(Map.of(0, ItemStack.EMPTY));
        // In the middle of a slab, so that the next one does not push him.
        int slab = Mth.floor(aimed.x);
        scene.stand(new Vec3(slab + 0.5, rampTop(slab), aimed.z + 1.7), aimed);
        scene.until(
                "the crosshair is on the drawn door",
                VehicleWorkshop.AIM_LIMIT_TICKS,
                client ->
                        client.hitResult instanceof EntityHitResult hit
                                && hit.getEntity() instanceof VehicleSectionEntity piece
                                && piece.parent() == VehicleScene.vehicle(client.level, id));
        scene.picture("f115_aim_slope_" + word(model.kind));
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        scene.input.sync();
        int seat = scene.onClient(id, car -> car.seatOf(Minecraft.getInstance().player));
        scene.check(seat == 0, "After one click on the door he sits on seat " + seat);

        leave(scene, id);
        scene.gameMode(GameType.CREATIVE);
    }

    /** Returns the corners of a level vehicle that lie in the box of its door. */
    private static List<Integer> cornersIn(Door door, DrawnVehicle.Pass model) {
        AABB box = new AABB(door.low, door.high);
        List<Integer> corners = new ArrayList<>();
        for (int corner = 0; corner < model.size(); corner++) {
            if (box.contains(model.forward(corner), model.left(corner), model.up(corner))) {
                corners.add(corner);
            }
        }
        return corners;
    }

    private static void ramp(VehicleScene scene) {
        for (int step = 0; step < RAMP_LENGTH; step++) {
            int x = RAMP_X + step;
            int ground = VehicleScene.GROUND_Y;
            int whole = step / 2;
            if (whole > 0) {
                scene.box(
                        Blocks.STONE.defaultBlockState(), x, ground, -6, x, ground + whole - 1, 6);
            }
            if (step % 2 == 1) {
                int y = ground + whole;
                scene.box(Blocks.STONE_SLAB.defaultBlockState(), x, y, -6, x, y, 6);
            }
        }
        scene.settle();
    }

    private static double rampTop(int x) {
        return VehicleScene.GROUND_Y + (x - RAMP_X) / 2.0;
    }
}
