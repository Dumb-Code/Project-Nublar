package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.DrawnLight.Lie;
import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The drives of the night scene at top speed: the sheets of views in a row, and what the soft light
 * does in each of them. Every drive goes over the flat road and then over a kerb of one block.
 */
final class NightSpeed {
    /** The light is this wide at least on a view, in pixels: else nobody can judge it. */
    private static final int LEAST_LIGHT_PIXELS = 200;

    private static final int FRAMES_PER_TICK = 3;
    private static final int VIEWS = 20;

    /** The road has a kerb here: the light of the flat views ends before it. */
    private static final int KERB_Z = 150;

    private final VehicleScene scene;
    private final VehicleKind kind;
    private final String name;

    NightSpeed(VehicleScene scene, VehicleKind kind) {
        this.scene = scene;
        this.kind = kind;
        this.name = NightVehicle.name(kind);
    }

    /** Lays the kerb on the flat road. */
    static void kerb(VehicleScene scene) {
        NightRoads.row(
                scene,
                Blocks.STONE.defaultBlockState(),
                (int) NightRoads.FLAT_X,
                VehicleScene.GROUND_Y,
                KERB_Z,
                KERB_Z + 40);
    }

    /** Drives at top speed: 40 frames on the flat road, and 20 over the kerb. */
    void drive(boolean realLight) {
        double topSpeed = kind == VehicleKind.JEEP ? 28 : 20;
        String row = realLight ? "speed_both" : "speed_soft";
        // Else the kerb shakes the camera, and with it the light on the views.
        try (Restore _ = scene.setting("headlight_real_light", realLight);
                Restore _ = scene.setting("view_shake", false)) {
            NightVehicle car = NightVehicle.lit(scene, kind, NightRoads.FLAT_X, NightRoads.START_Z);
            int blocks = NightRoads.lightBlocks(scene, 0, 40).size();
            scene.check(
                    blocks == (realLight ? 3 : 0),
                    name + ", " + row + ": " + blocks + " blocks of the real light");
            scene.ownView(CameraType.THIRD_PERSON_BACK);
            scene.turnView(45, 35);
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(car.id, topSpeed);
            scene.context.waitTicks(40);
            int[] middle = middleOfTheLight(car);
            SpeedReading flat = new SpeedReading(car.id, 0);
            rowOfViews(car, row, middle, flat);
            scene.frames(null, VIEWS, FRAMES_PER_TICK, flat);
            checkSpeed(flat, name + ", " + row);
            scene.check(
                    flat.frames == 2 * VIEWS && flat.slowest > 0.95 * topSpeed,
                    name + ": " + flat.frames + " frames, the slowest with " + flat.slowest);
            double nose = car.spec.nose();
            scene.until(
                    "the vehicle is at the kerb",
                    200,
                    client ->
                            VehicleScene.vehicle(client.level, car.id).getZ() + nose > KERB_Z - 3);
            SpeedReading kerb = new SpeedReading(car.id, 1);
            rowOfViews(car, row + "_kerb", middle, kerb);
            checkSpeed(kerb, name + ", " + row + " over the kerb");
            scene.check(
                    kerb.climbed > 0.9,
                    name + " went up the kerb by " + kerb.climbed + " blocks only");
        }
    }

    private void rowOfViews(NightVehicle car, String what, int[] middle, SpeedReading reading) {
        FrameSheet sheet = new FrameSheet(4, 640, 360);
        sheet.aim(middle[0], middle[1]);
        scene.frames(sheet, VIEWS, FRAMES_PER_TICK, reading);
        sheet.save(car.file(what));
    }

    /** Returns the pixel in the middle of the light on the road. The camera goes with the car. */
    private int[] middleOfTheLight(NightVehicle car) {
        List<CompletableFuture<Void>> open = new ArrayList<>();
        int[] sides = new int[4];
        scene.context.runOnClient(client -> {
            // Brings the camera to this moment.
            open.add(VehicleScene.shoot(client, 1, image -> {}));
            VehicleEntity vehicle = VehicleScene.vehicle(client.level, car.id);
            System.arraycopy(lightOnScreen(client, car, vehicle), 0, sides, 0, 4);
        });
        scene.finish(open);
        scene.check(
                sides[1] - sides[0] >= LEAST_LIGHT_PIXELS,
                name + ": the light is " + (sides[1] - sides[0]) + " pixels wide at speed");
        return new int[] {(sides[0] + sides[1]) / 2, (sides[2] + sides[3]) / 2};
    }

    /**
     * Returns the left, right, upper and lower end of the bright part of the light, in pixels of a
     * picture.
     */
    private static int[] lightOnScreen(Minecraft client, NightVehicle car, VehicleEntity vehicle) {
        DrawnVehicle drawn = DrawnVehicle.of(client, vehicle, 1);
        Pass pool = new DrawnLight(drawn).requirePool();
        Vec3 eye = client.gameRenderer.mainCamera().position();
        Vec3 ahead = new Vec3(client.gameRenderer.mainCamera().forwardVector());
        int[] sides = {VehicleScene.PICTURE_WIDTH, 0, VehicleScene.PICTURE_HEIGHT, 0};
        for (int corner = 0; corner < pool.size(); corner++) {
            Vec3 at = drawn.at().add(pool.place(corner));
            double fromLamps = pool.forward(corner) - car.lampAhead();
            boolean isBright = fromLamps < 25 && Math.abs(pool.left(corner)) < 5;
            if (isBright && at.subtract(eye).dot(ahead) > 0.5) {
                Vec3 seen = client.gameRenderer.projectPointToScreen(at);
                int x = pixel(seen.x, VehicleScene.PICTURE_WIDTH);
                int y = pixel(-seen.y, VehicleScene.PICTURE_HEIGHT);
                sides[0] = Math.min(sides[0], x);
                sides[1] = Math.max(sides[1], x);
                sides[2] = Math.min(sides[2], y);
                sides[3] = Math.max(sides[3], y);
            }
        }
        return sides;
    }

    /** Returns the pixel of a place on the screen, which goes from −1 to 1. */
    private static int pixel(double place, int size) {
        return (int) ((Math.clamp(place, -1, 1) + 1) / 2 * size);
    }

    private void checkSpeed(SpeedReading read, String who) {
        Lie lie = read.first;
        scene.check(
                Math.abs(lie.perLeft()) > 0.02 && Math.abs(lie.perForward()) > 0.01,
                who + ": the picture of the light does not lie on the road: " + lie);
        scene.check(read.slide <= 0.01, who + ": the light slides by " + read.slide);
        scene.check(
                read.offBlocks <= 0.01 && read.offRoad <= 0.01,
                who
                        + ": the light lies "
                        + read.offBlocks
                        + " blocks beside the blocks and "
                        + read.offRoad
                        + " above or below the road");
        // Full light is 0.30; a kerb takes 0.02 of it.
        scene.check(
                read.weakest > 0.25 * NightVehicle.ROAD_SHARE
                        && read.strongest <= NightVehicle.MOST_ALPHA,
                who + ": its opacity goes from " + read.weakest + " to " + read.strongest);
    }

    /** Reads in each frame how the soft light lies on the road. */
    private static final class SpeedReading implements VehicleScene.FrameStep {
        private final UUID id;

        /** The blocks that the road ahead can be higher: 0, or 1 over the kerb. */
        private final int step;

        private @Nullable Lie first;
        private int frames;
        private double slide;
        private double offBlocks;
        private double offRoad;
        private double strongest;
        private double weakest = 1;
        private double slowest = Double.POSITIVE_INFINITY;
        private double climbed;

        SpeedReading(UUID id, int step) {
            this.id = id;
            this.step = step;
        }

        @Override
        public void run(Minecraft client, int frame, float partialTick) {
            VehicleEntity car = VehicleScene.vehicle(client.level, id);
            DrawnVehicle drawn = DrawnVehicle.of(client, car, partialTick);
            Pass pool = new DrawnLight(drawn).requirePool();
            if (first == null) {
                first = Lie.of(pool);
            }
            frames++;
            slowest = Math.min(slowest, car.car().speed);
            climbed = Math.max(climbed, car.getY() - VehicleScene.GROUND_Y);
            slide = Math.max(slide, first.farthestOff(pool));
            strongest = Math.max(strongest, DrawnLight.strongest(pool));
            weakest = Math.min(weakest, DrawnLight.strongest(pool));
            for (int corner = 0; corner < pool.size(); corner++) {
                // The mod works out the place on the picture from the same place of the vehicle as
                // the corner, so only the corner in the world shows a light that lags behind.
                Vec3 at = drawn.at().add(pool.place(corner));
                offBlocks = Math.max(offBlocks, Math.max(offWhole(at.x), offWhole(at.z)));
                double up = at.y - VehicleScene.GROUND_Y;
                offRoad = Math.max(offRoad, Math.min(Math.abs(up), Math.abs(up - step)));
            }
        }

        private static double offWhole(double value) {
            return Math.abs(value - Math.rint(value));
        }
    }
}
