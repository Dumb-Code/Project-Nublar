package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.bind;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.client.vehicle.VehicleClientState;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.client.vehicle.WheelSpin;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.VehicleRun.View;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLights;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

/**
 * Scene 2, part 1 (F4.3): a player drives a Jeep and a truck over a stone field with real keys, and
 * what his view does. Items, the disc and the needle are in {@link VehicleSeatClientGameTest},
 * smoke and marks in {@link VehicleEffectsClientGameTest}, the slipstream and the sounds in {@link
 * VehicleSlipstreamClientGameTest}.
 *
 * <p>In code: a changed gas key drives and leaves the walking key as it was; at rest the front
 * wheels turn and the car does not; a full turn at top speed costs no speed; the outside views show
 * the whole vehicle, and stop at a wall; the look back stands behind the tail; the body dips in a
 * brake; a passenger who takes the wheel at 17 blocks per second feels no jump; a car that is
 * teleported stays where it was put and drives on; after a drift that ends at a wall the driver's
 * view turns by at most 8 degrees in a tick; water three blocks deep stops the engine, and the gas
 * does nothing in it; nothing moves in a pause; the pitch of the view goes smoothly between two
 * ticks; a pause and a hitch of a second do not set the driver back.
 *
 * <p>Each file is a sheet of cells with a white gap between them. Where the camera stands beside
 * the vehicle the driver's seat is empty, because the game never draws the tested player in a view
 * that is not his own. That is no fault. Where a vehicle is near enough to see its shadow, it is
 * one round one, with no second, smaller one in it; far away it fades. A person far away on the
 * grass is another player of the test.
 *
 * <p>Known from the model of the Jeep, and no fault of a picture: single light pixels at the edge
 * of the inner mirror, a short edge with stripes at the beige inner side beside the front
 * passenger, and the far aerial, a thin line that is broken.
 *
 * <ul>
 *   <li>{@code f43_drive_steer}: two cells, a parked Jeep from the front, a little from above, on
 *       stone. In the right one both front wheels point to the left side of the Jeep, which is the
 *       right side of the picture, by about a third of a right angle, and the Jeep itself stands
 *       exactly as in the left one. The wheels do not reach through the wheel arches or the bumper.
 *   <li>{@code f43_drive_turn}: four cells, the Jeep above and the truck below in a left turn at
 *       top speed. Left: the player's view from outside. The whole vehicle is in the cell, seen
 *       from behind and a little from above, and a little of its side shows. In the Jeep the player
 *       sits at the wheel on the left; the cab of the truck hides him. The body leans to the
 *       outside of the turn (to the right), and all wheels stand on the stone. Right: the same
 *       moment, mirrored: the whole vehicle from the front.
 *   <li>{@code f43_drive_wall}: four cells, the Jeep above and the truck below beside a wall of
 *       bricks. Left: from the free side. The whole vehicle is in the cell, and the wall is behind
 *       it. Right: the camera would stand behind the wall, so it stands in front of the wall and
 *       nearer to the vehicle. The cell shows the side of the vehicle large, perhaps cut at the
 *       edges, and nowhere the inside of a brick or a view through one.
 *   <li>{@code f43_drive_look_back}: two cells, the Jeep and the truck: what the driver sees while
 *       he holds the key to look back: the stone field behind the vehicle up to the horizon, a
 *       little from above. No part of the vehicle, no hand and no steering wheel is in the cell.
 *   <li>{@code f43_drive_dip}: four cells, the Jeep on the left and the truck on the right, from
 *       the right side: above at an even speed, below in a hard brake. Below, the front of the body
 *       is lower and its rear is higher than above, by a few pixels; the wheels stand on the stone
 *       in all four, and no wheel is cut by the body.
 *   <li>{@code f43_drive_drift_stop}: four cells, the driver's view, five ticks apart: above twice
 *       in a drift to the left, below twice after the Jeep has hit the wall. There the bricks are
 *       close ahead, and the Jeep stands or rolls out, because Space is still held: the last two
 *       cells can be almost the same. The hood stays in the same part of all four, and the view
 *       does not swing away from the nose of the Jeep.
 *   <li>{@code f115_drive_stall}: three cells of a Jeep in a basin of glass that is three blocks
 *       deep, with the gas held in the last two. First, from its side: the basin is dry, and the
 *       engine runs. Second, from the same place, after 30 ticks in the water: the Jeep stands on
 *       the bottom at the same place as before, the water reaches over its roof, both headlights
 *       are on, and no smoke or bubble comes from the left end of its tail. Third, what its driver
 *       sees then: water around him, and above the hotbar the line "Engine stalled: too deep. Use
 *       the winch."
 * </ul>
 */
public final class VehicleDriveClientGameTest implements FabricClientGameTest {
    private static final int GROUND = VehicleScene.GROUND_Y;

    private static final int FIELD_WEST = -24;
    private static final int FIELD_EAST = 232;
    private static final int FIELD_NORTH = -40;
    private static final int FIELD_SOUTH = 40;

    private static final double TICKS_PER_SECOND = 20;

    /** The wheels point this far to the side at full lock, in degrees (config: 34). */
    private static final double FULL_LOCK = 34;

    /** The body is at its lowest in a full brake after this many ticks. */
    private static final int DEEPEST_DIP_TICKS = 8;

    /**
     * In this time the view has turned the whole slide after the nose. The handbrake is held all
     * the time, so a car that the wall has stopped stands.
     */
    private static final int AFTER_THE_WALL_TICKS = 15;

    /**
     * A teleport over more blocks than this ends where the client has no ground yet. That holds for
     * the flat world only: in the regular one the client sees so far that it has the ground.
     */
    private static final double OUT_OF_VIEW_BLOCKS = 80;

    /**
     * The client has a teleported vehicle again so many ticks after it has the ground there. The
     * server sends it when the player moves, and a player who stands still tells his place every 20
     * ticks.
     */
    private static final int BACK_TICKS = 30;

    private static final int BACK_LIMIT_TICKS = 200;

    /** The view of the driver turns by no more than this in a tick, in degrees. */
    private static final double MOST_VIEW_TURN = 8;

    /** A tick of a car goes no farther than this share of what its speed says. */
    private static final double MOST_WAY_SHARE = 1.3;

    /** The pictures for the judges. */
    private static final class Sheets {
        private final JudgeSheet steer =
                new JudgeSheet("f43_drive_steer", 2, List.of("middle", "left"));
        private final JudgeSheet turn =
                JudgeSheet.whole(
                        "f43_drive_turn",
                        2,
                        List.of("jeep_back", "jeep_front", "truck_back", "truck_front"));
        private final JudgeSheet wall =
                JudgeSheet.whole(
                        "f43_drive_wall",
                        2,
                        List.of("jeep_far", "jeep_near", "truck_far", "truck_near"));
        private final JudgeSheet lookBack =
                JudgeSheet.whole("f43_drive_look_back", 2, List.of("jeep", "truck"));
        private final JudgeSheet dip =
                new JudgeSheet(
                        "f43_drive_dip",
                        2,
                        List.of("jeep_even", "truck_even", "jeep_dip", "truck_dip"));
        private final JudgeSheet driftStop =
                JudgeSheet.whole("f43_drive_drift_stop", 2, List.of("0", "1", "2", "3"));
        private final JudgeSheet stall =
                JudgeSheet.whole("f115_drive_stall", 2, List.of("dry", "stalled", "driver"));

        void save(VehicleScene scene) {
            for (JudgeSheet sheet :
                    List.of(
                            this.steer,
                            this.turn,
                            this.wall,
                            this.lookBack,
                            this.dip,
                            this.driftStop,
                            this.stall)) {
                sheet.save(scene);
            }
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.floor(Blocks.STONE, FIELD_WEST, FIELD_NORTH, FIELD_EAST, FIELD_SOUTH);
            Sheets sheets = new Sheets();
            part(
                    scene,
                    "a changed gas key",
                    () -> aChangedGasKeyDrivesAndTheWalkingKeyWalks(scene));
            part(
                    scene,
                    "steering at rest",
                    () -> atRestTheWheelsTurnAndTheCarDoesNot(scene, sheets));
            for (VehicleKind kind : VehicleKind.values()) {
                String word = VehicleRun.word(kind);
                part(
                        scene,
                        word + ": a full turn",
                        () -> aFullTurnCostsNoSpeedAndTheVehicleStaysInView(scene, kind, sheets));
                part(
                        scene,
                        word + ": the look back",
                        () -> theLookBackStandsBehindTheTail(scene, kind, sheets));
                part(scene, word + ": the brake", () -> theBodyDipsInABrake(scene, kind, sheets));
                part(
                        scene,
                        word + ": a drift into a wall",
                        () -> aDriftThatEndsAtAWallKeepsTheView(scene, kind, sheets));
            }
            part(scene, "a new driver", () -> aPassengerTakesTheWheelWithNoJump(scene));
            part(scene, "a teleport", () -> aTeleportedCarStaysAndDrivesOn(scene));
            part(scene, "a pause", () -> nothingMovesInAPause(scene));
            part(scene, "the pitch of the view", () -> thePitchOfTheViewIsSmooth(scene));
            part(scene, "a hitch", () -> aHitchOfASecondDoesNotSetTheDriverBack(scene));
            part(scene, "a stall", () -> waterThreeDeepStallsTheEngine(scene, sheets));
            for (VehicleKind kind : VehicleKind.values()) {
                part(
                        scene,
                        VehicleRun.word(kind) + ": the view at a wall",
                        () -> theOutsideViewStopsAtAWall(scene, kind, sheets));
            }
            scene.part("the sheets", () -> sheets.save(scene));
            scene.report();
        }
    }

    // ---- Deep water ----

    /** The client finds the stall itself: it drives, and the server tells it nothing. */
    private static void waterThreeDeepStallsTheEngine(VehicleScene scene, Sheets sheets) {
        int top = GROUND + 2;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        scene.box(Blocks.GLASS.defaultBlockState(), -6, GROUND, -5, 8, top, 5);
        scene.box(air, -5, GROUND, -4, 7, top, 4);
        Vec3 side = onField(1, 14).add(0, 4, 0);
        Vec3 middle = onField(0, 0).add(0, 1.5, 0);
        try (Restore _ = scene.withHud()) {
            UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
            scene.change(level -> VehicleLights.toggle(VehicleScene.vehicle(level, jeep)));
            Vec3 start = scene.onClient(jeep, VehicleEntity::position);
            try (VehicleRun run = new VehicleRun(scene, jeep, "jeep in water three deep")) {
                run.ticks(20, now -> {});
                scene.context.runOnClient(
                        client -> run.pictureFrom(client, sheets.stall.cell("dry"), side, middle));
                scene.box(water, -5, GROUND, -4, 7, top, 4);
                run.until("it stalls", 20, now -> VehicleTerrain.isStalled(now.car()));
                // The last smoke of the running engine must not stay for the picture.
                scene.context.runOnClient(client -> client.particleEngine.clearParticles());
                scene.hold(VehicleKeys.GAS);
                // The line of the stall begins to fade after 40 ticks.
                run.ticks(
                        30,
                        now -> {
                            VehicleEntity car = now.car();
                            run.check(!car.isEngineOn(), now.tick(), "the engine runs");
                            run.check(
                                    car.position().closerThan(start, 0.01),
                                    now.tick(),
                                    "the gas moved it to " + car.position());
                        });
                scene.context.runOnClient(client -> {
                    run.pictureFrom(client, sheets.stall.cell("stalled"), side, middle);
                    run.picture(client, sheets.stall.cell("driver"), VehicleRun.END_OF_TICK);
                    boolean says =
                            VehicleRun.hudText(client).stream()
                                    .anyMatch(text -> text.value().startsWith("Engine stalled:"));
                    run.check(says, "no text says that the engine has stalled");
                });
            }
            leave(scene, jeep);
        } finally {
            scene.box(air, -6, GROUND, -5, 8, top, 5);
        }
    }

    // ---- The keys ----

    private static void aChangedGasKeyDrivesAndTheWalkingKeyWalks(VehicleScene scene) {
        UUID jeep = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 1);
        scene.settle();
        bind(scene, VehicleKeys.GAS, GLFW.GLFW_KEY_UP);
        try {
            scene.stand(onField(0, 10), onField(20, 10).add(0, 1.62, 0));
            double walked = wayOfPlayer(scene, GLFW.GLFW_KEY_W);
            scene.check(walked > 2, "On foot W moved the player by only " + walked);
            double byUp = wayOfPlayer(scene, GLFW.GLFW_KEY_UP);
            scene.check(byUp < 0.05, "On foot the gas key moved the player by " + byUp);

            scene.seat(jeep, 0);
            double byW = wayOfCar(scene, jeep, GLFW.GLFW_KEY_W);
            scene.check(byW < 0.01, "W still drives the Jeep: it went " + byW);
            double byGas = wayOfCar(scene, jeep, GLFW.GLFW_KEY_UP);
            // The Jeep pulls away in 8 seconds: about 3.4 blocks in the first 20 ticks.
            scene.check(byGas > 2.5, "The new gas key moved the Jeep by only " + byGas);
            stop(scene, jeep, "the Jeep with another gas key");
        } finally {
            bind(scene, VehicleKeys.GAS, InputConstants.KEY_W);
        }
        scene.discard(jeep);
    }

    /** Returns how far a key moves the player on foot in 20 ticks. */
    private static double wayOfPlayer(VehicleScene scene, int key) {
        Vec3 before = scene.context.computeOnClient(client -> client.player.position());
        scene.context.getInput().holdKeyFor(key, 20);
        scene.context.waitTicks(10);
        Vec3 after = scene.context.computeOnClient(client -> client.player.position());
        return after.distanceTo(before);
    }

    /** Returns how far a key moves the car in 20 ticks. */
    private static double wayOfCar(VehicleScene scene, UUID id, int key) {
        Vec3 before = scene.onClient(id, VehicleEntity::position);
        scene.context.getInput().holdKeyFor(key, 20);
        return scene.onClient(id, VehicleEntity::position).distanceTo(before);
    }

    // ---- Steering ----

    private static void atRestTheWheelsTurnAndTheCarDoesNot(VehicleScene scene, Sheets sheets) {
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        Vec3 place = scene.onClient(jeep, VehicleEntity::position);
        float yaw = scene.onClient(jeep, VehicleEntity::getYRot);
        try (VehicleRun run = new VehicleRun(scene, jeep, "a parked jeep")) {
            run.ticks(1, now -> steerPicture(run, now, sheets.steer.cell("middle")));
            scene.hold(VehicleKeys.LEFT);
            run.ticks(
                    20,
                    now -> {
                        run.check(
                                now.car().getYRot() == yaw && now.car().position().equals(place),
                                now.tick(),
                                "steering at rest moved it to "
                                        + now.car().position()
                                        + ", yaw "
                                        + now.car().getYRot());
                    });
            run.ticks(
                    1,
                    now -> {
                        double angle = Math.toDegrees(drawnSteer(now.car(), "steer"));
                        run.check(
                                Math.abs(angle - FULL_LOCK) < 1,
                                "the drawn front wheels point " + angle + " degrees to the left");
                        double lock = drawnSteer(now.car(), "lock");
                        run.check(
                                lock > 0.99,
                                "the drawn steering wheel is at " + lock + " of the left");
                        steerPicture(run, now, sheets.steer.cell("left"));
                    });
            scene.release(VehicleKeys.LEFT);
            run.ticks(8, now -> {});
            run.ticks(
                    1,
                    now -> {
                        double angle = Math.toDegrees(drawnSteer(now.car(), "steer"));
                        run.check(
                                Math.abs(angle) < 0.5, "the wheels stay at " + angle + " degrees");
                    });
        }
        leave(scene, jeep);
    }

    private static void steerPicture(
            VehicleRun run, VehicleRun.Moment now, Consumer<NativeImage> cell) {
        run.pictureFrom(
                now.client(),
                cell,
                VehicleRun.beside(now.car(), 6.5, 0.6, 2.6),
                VehicleRun.beside(now.car(), 1.5, 0, 0.7));
    }

    /** Returns a value of the drawn steering, above 0 to the left. */
    private static double drawnSteer(VehicleEntity car, String name) {
        return (float)
                VehicleProbe.call(
                        WheelSpin.class,
                        VehicleClientState.of(car).wheels,
                        name,
                        new Class<?>[] {float.class},
                        VehicleRun.END_OF_TICK);
    }

    private static void aFullTurnCostsNoSpeedAndTheVehicleStaysInView(
            VehicleScene scene, VehicleKind kind, Sheets sheets) {
        double top = VehicleRun.topSpeed(kind);
        String word = VehicleRun.word(kind);
        UUID id = parked(scene, kind, 0, 30);
        scene.ownView(CameraType.THIRD_PERSON_BACK);
        scene.turnView(EAST, 14);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(id, top);
        try (VehicleRun run = new VehicleRun(scene, id, word + " in a full turn")) {
            run.ticks(3, now -> {});
            scene.hold(VehicleKeys.LEFT);
            float end = VehicleRun.END_OF_TICK;
            float[] yaw = {scene.onClient(id, VehicleEntity::getYRot)};
            double[] turned = {0};
            run.ticks(
                    40,
                    now -> {
                        VehicleEntity car = now.car();
                        float turn = Mth.wrapDegrees(car.getYRot() - yaw[0]);
                        yaw[0] = car.getYRot();
                        turned[0] -= turn;
                        run.check(turn <= 0, now.tick(), "it turned to the right by " + turn);
                        run.check(
                                car.car().speed > 0.98 * top,
                                now.tick(),
                                "the turn slowed it to " + car.car().speed);
                        if (now.tick() >= 23) {
                            requireWhole(run, now, "from behind");
                        }
                        if (now.tick() == 33) {
                            run.picture(now.client(), sheets.turn.cell(word + "_back"), end);
                            scene.ownView(CameraType.THIRD_PERSON_FRONT);
                            run.picture(now.client(), sheets.turn.cell(word + "_front"), end);
                            requireWhole(run, now, "from the front");
                            scene.ownView(CameraType.THIRD_PERSON_BACK);
                        }
                    });
            // The Jeep turns by 2.0 degrees per tick at top speed, the truck by 1.6.
            run.check(
                    turned[0] > 45 && turned[0] < 95,
                    "40 ticks of a full turn at top speed turned it by " + turned[0]);
            requireTurnToTheRight(run);
        }
        stop(scene, id, word + " after a turn");
        leave(scene, id);
    }

    // ---- The view from outside ----

    /** The other key turns it to the other side. */
    private static void requireTurnToTheRight(VehicleRun run) {
        run.scene.release(VehicleKeys.LEFT);
        run.scene.hold(VehicleKeys.RIGHT);
        // The wheels go over from the full left first.
        run.ticks(12, now -> {});
        float before = run.scene.onClient(run.id, VehicleEntity::getYRot);
        run.ticks(10, now -> {});
        float after = run.scene.onClient(run.id, VehicleEntity::getYRot);
        float turn = Mth.degreesDifference(before, after);
        run.check(turn > 8, "ten ticks with the right key turned it by " + turn + " to the right");
        run.scene.release(VehicleKeys.RIGHT);
    }

    /** Notes a fault when a corner of the drawn vehicle is not in the picture. */
    private static void requireWhole(VehicleRun run, VehicleRun.Moment now, String side) {
        VehicleRun.view(now.client(), VehicleRun.END_OF_TICK);
        double edge = farthestOnScreen(now.client(), now.car());
        run.check(
                edge <= 1,
                now.tick(),
                "seen " + side + " a corner is at " + edge + " of the way to the edge");
    }

    /** Returns how far the outermost corner is from the middle; 1 = at the edge of the picture. */
    private static double farthestOnScreen(Minecraft client, VehicleEntity car) {
        Camera camera = client.gameRenderer.mainCamera();
        Matrix4f toScreen = camera.getViewRotationProjectionMatrix(new Matrix4f());
        VehicleSpec spec = car.spec();
        double farthest = 0;
        for (double forward : new double[] {spec.nose(), spec.tail()}) {
            for (int side = -1; side <= 1; side += 2) {
                for (double up : new double[] {0, spec.height(car.variation())}) {
                    var corner = new VehicleSpec.Point(forward, side * spec.width() / 2, up);
                    Vec3 way =
                            VehicleRun.drawn(car, corner, VehicleRun.END_OF_TICK)
                                    .subtract(camera.position());
                    Vector4f seen =
                            toScreen.transform(
                                    new Vector4f((float) way.x, (float) way.y, (float) way.z, 1));
                    if (seen.w <= 0) {
                        return Double.POSITIVE_INFINITY;
                    }
                    farthest = Math.max(farthest, Math.abs(seen.x) / seen.w);
                    farthest = Math.max(farthest, Math.abs(seen.y) / seen.w);
                }
            }
        }
        return farthest;
    }

    private static void theOutsideViewStopsAtAWall(
            VehicleScene scene, VehicleKind kind, Sheets sheets) {
        String word = VehicleRun.word(kind);
        double full = kind == VehicleKind.JEEP ? 6.8 : 13.4;
        int wall = 17;
        scene.box(Blocks.BRICKS.defaultBlockState(), -24, GROUND, wall, 40, GROUND + 5, wall);
        UUID id = parked(scene, kind, 8, wall + 3.5);
        try (VehicleRun run = new VehicleRun(scene, id, word + " beside a wall")) {
            int[] seen = {0, 0};
            for (CameraType type :
                    List.of(CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT)) {
                for (float yaw : new float[] {0, 180, EAST}) {
                    scene.ownView(type);
                    scene.turnView(yaw, type.isMirrored() ? -10 : 10);
                    String name = type + ", yaw " + yaw;
                    run.ticks(3, now -> {});
                    run.ticks(
                            1,
                            now -> {
                                View view = VehicleRun.view(now.client(), VehicleRun.END_OF_TICK);
                                VehicleSpec.Point target = kind.spec().viewTarget();
                                double distance =
                                        view.place()
                                                .distanceTo(
                                                        VehicleRun.beside(
                                                                now.car(),
                                                                target.forward(),
                                                                target.left(),
                                                                target.up()));
                                run.check(
                                        view.place().z >= wall + 1,
                                        name
                                                + ": the camera is in or behind the wall: "
                                                + view.place());
                                if (distance > full - 0.05) {
                                    seen[0]++;
                                    requireWhole(run, now, name);
                                } else {
                                    seen[1]++;
                                }
                                if (type == CameraType.THIRD_PERSON_BACK && yaw != EAST) {
                                    run.picture(
                                            now.client(),
                                            sheets.wall.cell(word + (yaw == 0 ? "_near" : "_far")),
                                            VehicleRun.END_OF_TICK);
                                }
                            });
                }
            }
            // Along the wall and from the free side; across the wall from behind and from ahead.
            run.check(
                    seen[0] == 4 && seen[1] == 2, "the wall cut " + seen[1] + " of 6 views, not 2");
        }
        leave(scene, id);
        scene.box(Blocks.AIR.defaultBlockState(), -24, GROUND, wall, 40, GROUND + 5, wall);
    }

    private static void theLookBackStandsBehindTheTail(
            VehicleScene scene, VehicleKind kind, Sheets sheets) {
        String word = VehicleRun.word(kind);
        UUID id = parked(scene, kind, 20, 0);
        double up = kind == VehicleKind.JEEP ? 2.2 : 2.35;
        try (VehicleRun run = new VehicleRun(scene, id, word + " that looks back")) {
            scene.hold(VehicleKeys.LOOK_BACK);
            run.ticks(3, now -> {});
            run.ticks(
                    1,
                    now -> {
                        View view = VehicleRun.view(now.client(), VehicleRun.END_OF_TICK);
                        Vec3 wanted = VehicleRun.beside(now.car(), kind.spec().tail() - 0.2, 0, up);
                        run.check(
                                view.place().closerThan(wanted, 0.1),
                                "the camera is at " + view.place() + ", not at " + wanted);
                        run.check(
                                Mth.degreesDifferenceAbs(view.yaw(), EAST + 180) < 0.5
                                        && Math.abs(view.pitch() - 8) < 0.5,
                                "it looks to yaw " + view.yaw() + ", pitch " + view.pitch());
                        run.picture(
                                now.client(), sheets.lookBack.cell(word), VehicleRun.END_OF_TICK);
                    });
            scene.release(VehicleKeys.LOOK_BACK);
            run.ticks(2, now -> {});
            run.ticks(
                    1,
                    now -> {
                        View view = VehicleRun.view(now.client(), VehicleRun.END_OF_TICK);
                        run.check(
                                Mth.degreesDifferenceAbs(view.yaw(), EAST) < 0.5,
                                "after the key it looks to yaw " + view.yaw());
                    });
        }
        leave(scene, id);
    }

    // ---- The body ----

    private static void theBodyDipsInABrake(VehicleScene scene, VehicleKind kind, Sheets sheets) {
        String word = VehicleRun.word(kind);
        double top = VehicleRun.topSpeed(kind);
        UUID id = parked(scene, kind, 0, 0);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(id, top);
        try (VehicleRun run = new VehicleRun(scene, id, word + " that brakes")) {
            run.atMost(top);
            int evenTicks = 25;
            run.ticks(
                    evenTicks,
                    now -> {
                        if (now.tick() == evenTicks) {
                            double even = nose(now.car());
                            run.check(
                                    Math.abs(even) < 0.7,
                                    "at an even speed the nose is at " + even);
                            sidePicture(run, now, sheets.dip.cell(word + "_even"));
                        }
                    });
            scene.release(VehicleKeys.GAS);
            scene.hold(VehicleKeys.BRAKE);
            double[] lowest = {0};
            run.ticks(
                    12,
                    now -> {
                        lowest[0] = Math.min(lowest[0], nose(now.car()));
                        if (now.tick() == evenTicks + DEEPEST_DIP_TICKS) {
                            sidePicture(run, now, sheets.dip.cell(word + "_dip"));
                        }
                    });
            run.check(
                    lowest[0] < -1.5 && lowest[0] > -5.5,
                    "in a full brake the nose went to " + lowest[0] + " degrees");
        }
        stop(scene, id, word + " after a brake");
        leave(scene, id);
    }

    /** Returns the pitch of the drawn body on its springs in degrees; below 0 the nose is down. */
    private static double nose(VehicleEntity car) {
        VehicleProbe.Stance stance = VehicleProbe.stance(car, VehicleRun.END_OF_TICK);
        return stance.bodyPitch() - stance.groundPitch();
    }

    private static void sidePicture(
            VehicleRun run, VehicleRun.Moment now, Consumer<NativeImage> cell) {
        VehicleSpec spec = now.car().spec();
        double middle = (spec.nose() + spec.tail()) / 2;
        // Far enough for the whole length in a cell.
        double share = now.car().kind() == VehicleKind.TRUCK ? 0.9 : 0.75;
        run.pictureFrom(
                now.client(),
                cell,
                VehicleRun.beside(now.car(), middle, -share * spec.length() - 2, 1.4),
                VehicleRun.beside(now.car(), middle, 0, 1.2));
    }

    // ---- The driver's view ----

    /**
     * A drift that turns by about 40 degrees ends straight against a wall. The slide is 38 degrees
     * then, and the driver's view must not swing by it.
     */
    private static void aDriftThatEndsAtAWallKeepsTheView(
            VehicleScene scene, VehicleKind kind, Sheets sheets) {
        String word = VehicleRun.word(kind);
        double top = VehicleRun.topSpeed(kind);
        boolean isJeep = kind == VehicleKind.JEEP;
        int wall = isJeep ? 28 : 21;
        scene.box(Blocks.BRICKS.defaultBlockState(), wall, GROUND, -30, wall, GROUND + 3, 38);
        UUID id = VehicleRun.placed(scene, kind, onField(0, 0), EAST + (isJeep ? 38 : 28), 1);
        scene.seat(id, 0);
        scene.turnView(EAST + (isJeep ? 38 : 28), 8);
        scene.settle();
        scene.hold(VehicleKeys.GAS, VehicleKeys.LEFT, VehicleKeys.HANDBRAKE);
        scene.rollAt(id, top);
        try (VehicleRun run = new VehicleRun(scene, id, word + " that drifts against a wall")) {
            run.atMost(top);
            Swing swing = new Swing();
            int hit =
                    run.until(
                            "the wall stops it",
                            40,
                            now -> {
                                swing.look(run, now);
                                if (isJeep && (now.tick() == 8 || now.tick() == 13)) {
                                    run.picture(
                                            now.client(),
                                            sheets.driftStop.cell(now.tick() == 8 ? "0" : "1"),
                                            VehicleRun.END_OF_TICK);
                                }
                                return swing.fastest - now.car().car().speed > 8;
                            });
            run.check(
                    swing.widestSlide > 25,
                    "it hit the wall with a slide of only " + swing.widestSlide + " degrees");
            // The keys stay held. Space holds a car that has come to a stop, so it does not drift
            // anew, and the view has time to turn the whole slide.
            run.ticks(
                    AFTER_THE_WALL_TICKS,
                    now -> {
                        swing.look(run, now);
                        if (isJeep && (now.tick() == hit + 5 || now.tick() == hit + 10)) {
                            run.picture(
                                    now.client(),
                                    sheets.driftStop.cell(now.tick() == hit + 5 ? "2" : "3"),
                                    VehicleRun.END_OF_TICK);
                        }
                    });
        }
        scene.releaseAll();
        scene.context.waitTicks(5);
        leave(scene, id);
        scene.box(Blocks.AIR.defaultBlockState(), wall, GROUND, -30, wall, GROUND + 3, 38);
    }

    /** Follows the yaw of the driver's view from tick to tick. */
    private static final class Swing {
        private double widestSlide;
        private double fastest;
        private float seen = Float.NaN;

        void look(VehicleRun run, VehicleRun.Moment now) {
            float yaw = VehicleRun.view(now.client(), VehicleRun.END_OF_TICK).yaw();
            if (!Float.isNaN(this.seen)) {
                double turn = Mth.degreesDifferenceAbs(this.seen, yaw);
                run.check(
                        turn <= MOST_VIEW_TURN,
                        now.tick(),
                        "the driver's view turned by " + turn + " degrees");
            }
            this.seen = yaw;
            this.widestSlide =
                    Math.max(this.widestSlide, Math.abs(Math.toDegrees(now.car().car().slip)));
            this.fastest = Math.max(this.fastest, now.car().car().speed);
        }
    }

    private static void thePitchOfTheViewIsSmooth(VehicleScene scene) {
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(jeep, 20);
        try (VehicleRun run = new VehicleRun(scene, jeep, "jeep whose view turns back")) {
            run.atMost(20);
            run.ticks(5, now -> {});
            // He looks up and aside, and lets the mouse rest.
            scene.turnView(EAST + 30, -25);
            List<View> before = new ArrayList<>();
            int[] turning = {0};
            run.ticks(
                    45,
                    now -> {
                        View start = VehicleRun.view(now.client(), 0);
                        View middle = VehicleRun.view(now.client(), 0.5F);
                        View end = VehicleRun.view(now.client(), VehicleRun.END_OF_TICK);
                        if (Math.abs(end.pitch() - start.pitch()) > 1) {
                            turning[0]++;
                        }
                        requireBetween(
                                run, now, "pitch", start.pitch(), middle.pitch(), end.pitch());
                        requireBetween(run, now, "yaw", start.yaw(), middle.yaw(), end.yaw());
                        if (!before.isEmpty()) {
                            double jump =
                                    Math.max(
                                            Math.abs(start.pitch() - before.getLast().pitch()),
                                            Mth.degreesDifferenceAbs(
                                                    start.yaw(), before.getLast().yaw()));
                            run.check(
                                    jump < 0.1,
                                    now.tick(),
                                    "the view jumped by " + jump + " degrees");
                        }
                        before.add(end);
                    });
            View last = before.getLast();
            run.check(
                    turning[0] >= 4,
                    "its pitch turned back in only " + turning[0] + " ticks; it is " + last);
            run.check(
                    Mth.degreesDifferenceAbs(last.yaw(), EAST) < 2 && Math.abs(last.pitch()) < 10,
                    "the view did not turn back to the road: " + last);
        }
        stop(scene, jeep, "jeep after a look aside");
        leave(scene, jeep);
    }

    /** The middle of a tick is drawn near the middle of its two ends. */
    private static void requireBetween(
            VehicleRun run,
            VehicleRun.Moment now,
            String what,
            float start,
            float middle,
            float end) {
        double way = Mth.wrapDegrees(end - start);
        double half = Mth.wrapDegrees(middle - start);
        run.check(
                Math.abs(half - way / 2) <= 0.05 + 0.15 * Math.abs(way),
                now.tick(),
                "in the middle of the tick the " + what + " has gone " + half + " of " + way);
    }

    // ---- Who drives, and where from ----

    private static void aPassengerTakesTheWheelWithNoJump(VehicleScene scene) {
        double speed = 17;
        UUID jeep = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 1);
        VehicleGuest driver = VehicleRun.guest(scene, "Driver", onField(0, 6));
        scene.seat(jeep, 0, driver);
        // From the last seat the next free one is the driver's.
        scene.seat(jeep, 3);
        scene.settle();
        scene.guestKeys(jeep, CarInput.GAS);
        scene.rollAt(jeep, speed);
        try (VehicleRun run = new VehicleRun(scene, jeep, "jeep whose passenger takes over")) {
            run.atMost(speed);
            Vec3[] place = {null};
            run.ticks(12, now -> place[0] = now.car().position());
            scene.change(level -> driver.stopRiding());
            scene.hold(VehicleKeys.SEAT);
            double[] least = {Double.POSITIVE_INFINITY};
            int[] drives = {0};
            run.ticks(
                    25,
                    now -> {
                        double way = now.car().position().distanceTo(place[0]);
                        place[0] = now.car().position();
                        least[0] = Math.min(least[0], way);
                        run.check(
                                way < MOST_WAY_SHARE * speed / TICKS_PER_SECOND,
                                now.tick(),
                                "it went " + way + " blocks in one tick at " + speed + " blocks/s");
                        if (drives[0] == 0 && now.car().isLocalInstanceAuthoritative()) {
                            drives[0] = now.tick();
                        }
                    });
            run.check(drives[0] > 0, "the passenger never got the wheel with the seat key");
            // It coasts: 3 blocks per second slower each second.
            run.check(
                    least[0] > 0.4 * speed / TICKS_PER_SECOND,
                    "it stopped short: the smallest way of a tick is " + least[0]);
            run.ticks(
                    1,
                    now ->
                            run.check(
                                    now.car().car().speed > speed - 6
                                            && now.client().gui.screen() == null,
                                    "it rolls at "
                                            + now.car().car().speed
                                            + ", screen "
                                            + now.client().gui.screen()));
        }
        stop(scene, jeep, "jeep of a new driver");
        leave(scene, jeep);
    }

    /**
     * Beyond the view distance the driver's client loses the vehicle, as it loses a vanilla boat,
     * until it has the ground there. On the server the driver keeps his seat all the time.
     */
    private static void awaitTheRider(VehicleScene scene, UUID jeep, String name) {
        scene.context.waitTicks(5);
        scene.settle();
        int ticks =
                scene.until(
                        name + ": the client has the jeep with its driver again",
                        BACK_LIMIT_TICKS,
                        client ->
                                client.level.getEntity(jeep) instanceof VehicleEntity car
                                        && client.player.getVehicle() == car);
        scene.check(
                ticks <= BACK_TICKS,
                name + ": its driver sits in it again only after " + ticks + " ticks");
        int riders = scene.onServer(jeep, car -> car.getPassengers().size());
        scene.check(riders == 1, name + ": the server has " + riders + " riders in it");
    }

    private static void aTeleportedCarStaysAndDrivesOn(VehicleScene scene) {
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        // Vanilla draws the first one as a movement. The second one goes out of the client's view.
        for (double x : new double[] {24, 190}) {
            String name = "jeep that is teleported to x " + x;
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(jeep, 20);
            try (VehicleRun run = new VehicleRun(scene, jeep, name)) {
                run.ticks(8, now -> {});
                scene.releaseAll();
                Vec3 target = onField(x, 14);
                scene.input.command(
                        "tp " + jeep + " " + target.x + " " + target.y + " " + target.z);
                if (x > OUT_OF_VIEW_BLOCKS) {
                    awaitTheRider(scene, jeep, name);
                }
                run.ticks(20, now -> {});
                run.ticks(
                        10,
                        now -> {
                            double off = now.car().position().distanceTo(target);
                            run.check(
                                    off < 0.5,
                                    now.tick(),
                                    "it is " + off + " blocks from the target");
                            run.check(
                                    now.client().player.getVehicle() == now.car()
                                            && now.car().car().speed == 0,
                                    now.tick(),
                                    "it rolls on at " + now.car().car().speed);
                        });
                requireServerNear(run, 0.5);

                scene.settle();
                scene.hold(VehicleKeys.GAS);
                run.ticks(20, now -> {});
                run.ticks(
                        1,
                        now ->
                                run.check(
                                        now.car().getX() > target.x + 3,
                                        "it does not drive on: it is at " + now.car().position()));
                requireServerNear(run, 3);
            }
            stop(scene, jeep, name);
        }
        leave(scene, jeep);
    }

    /** The server has the car where the driver has it: it has not set him back. */
    private static void requireServerNear(VehicleRun run, double blocks) {
        Vec3 server = run.scene.onServer(run.id, VehicleEntity::position);
        Vec3 client = run.scene.onClient(run.id, VehicleEntity::position);
        run.check(
                server.closerThan(client, blocks),
                "the server has it at " + server + ", the driver at " + client);
    }

    // ---- Pauses ----

    private static void nothingMovesInAPause(VehicleScene scene) {
        double speed = 20;
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 20);
        for (CameraType type : List.of(CameraType.THIRD_PERSON_BACK, CameraType.FIRST_PERSON)) {
            boolean isOutside = type == CameraType.THIRD_PERSON_BACK;
            scene.ownView(type);
            scene.hold(VehicleKeys.GAS);
            if (isOutside) {
                // The camera hangs behind the turn, and must not catch up in the pause.
                scene.hold(VehicleKeys.LEFT);
            }
            scene.rollAt(jeep, speed);
            String name =
                    "jeep that pauses, seen " + (isOutside ? "from outside" : "by the driver");
            try (VehicleRun run = new VehicleRun(scene, jeep, name)) {
                run.atMost(speed);
                run.ticks(15, now -> {});
                if (!isOutside) {
                    // The view would turn back to the road 16 ticks after this look.
                    scene.turnView(EAST + 40, 5);
                    run.ticks(2, now -> {});
                }
                scene.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
                scene.context.waitForScreen(PauseScreen.class);
                scene.until("the game is paused", 10, Minecraft::isPaused);
                View[] still = {null};
                run.ticks(
                        30,
                        now -> {
                            View view = VehicleRun.view(now.client(), 0.5F);
                            if (still[0] == null) {
                                still[0] = view;
                            }
                            run.check(
                                    view.equals(still[0]),
                                    now.tick(),
                                    "in the pause the view moved from " + still[0] + " to " + view);
                        });

                scene.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
                scene.until("the game goes on", 10, client -> !client.isPaused());
                requireSteadyDrive(run, speed, 20);
            }
            stop(scene, jeep, name);
            scene.input.command("tp " + jeep + " 0.5 " + GROUND + " 0.5 " + EAST + " 0");
            scene.context.waitTicks(10);
        }
        leave(scene, jeep);
    }

    private static void aHitchOfASecondDoesNotSetTheDriverBack(VehicleScene scene) {
        double speed = 25;
        UUID jeep = parked(scene, VehicleKind.JEEP, 0, 0);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(jeep, speed);
        try (VehicleRun run = new VehicleRun(scene, jeep, "jeep with a hitch of a second")) {
            run.atMost(speed);
            run.ticks(10, now -> {});
            Vec3 before = scene.onClient(jeep, VehicleEntity::position);
            // The client does a second of ticks in one moment, and the server gets all its packets
            // in one tick: this is what a game that hung for a second does.
            scene.context.runOnClient(client -> {
                for (int tick = 0; tick < TICKS_PER_SECOND; tick++) {
                    client.tick();
                }
            });
            double way = scene.onClient(jeep, VehicleEntity::position).distanceTo(before);
            run.check(way > 0.9 * speed, "in the hitch it went only " + way + " blocks");
            requireSteadyDrive(run, speed, 20);
            requireServerNear(run, 3);
        }
        stop(scene, jeep, "jeep after a hitch");
        leave(scene, jeep);
    }

    /** The car goes on at its speed in every tick: nothing sets it back, stops it or throws it. */
    private static void requireSteadyDrive(VehicleRun run, double speed, int ticks) {
        Vec3[] place = {run.scene.onClient(run.id, VehicleEntity::position)};
        run.ticks(
                ticks,
                now -> {
                    VehicleEntity car = now.car();
                    Vec3 step = car.position().subtract(place[0]);
                    place[0] = car.position();
                    double ahead = VehicleSpec.forwardOf(step.x, step.z, car.getYRot());
                    run.check(
                            ahead > 0.7 * speed / TICKS_PER_SECOND
                                    && step.length() < MOST_WAY_SHARE * speed / TICKS_PER_SECOND,
                            now.tick(),
                            "it went " + ahead + " blocks ahead at " + speed + " blocks/s");
                });
    }
}
