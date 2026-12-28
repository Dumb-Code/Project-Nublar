package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.END_OF_TICK;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.RoofCover;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WeatherEffectRenderer.ColumnInstance;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Rain and vehicles (F1.15, V4): no strip of rain goes through a cab with a closed roof, seen from
 * the wheel and from outside, on level ground, on a slope of 1 in 2 and at top speed. It rains into
 * the Jeep with an open roof, onto the hood, and onto the deck of the truck right behind its cab.
 * Under a roof of blocks the rain is that of the game.
 *
 * <p>The scene takes the strips out of the render state of the weather and follows each of them
 * through the drawn cab: over the cushions, below the roof and behind the windscreen. For the drive
 * it writes how many drops splash inside the cab and where, as a line {@code RAIN} in the log.
 *
 * <ul>
 *   <li>{@code f115_rain_wheel}: four cells, what the driver sees in rain. Above left the Jeep with
 *       its canvas roof closed: rain falls ahead of the windscreen and beside the car, and nothing
 *       of it is nearer than the windscreen, the doors and the canvas. Above right the open Jeep:
 *       strips of rain are also in front of the dashboard and the steering wheel. Below left the
 *       closed Jeep with its nose up on a slope, below right the cab of the truck: both as dry
 *       inside as above left.
 *   <li>{@code f115_rain_outside}: two cells, the closed Jeep and the truck from the side. Rain
 *       falls behind, before and beside the vehicle, down to the ground, and onto the hood of the
 *       Jeep and the front of the truck's deck. Through the windows no rain is seen inside. Right
 *       over the roof the strips end, up to a block above it.
 * </ul>
 */
public final class VehicleRainClientGameTest implements FabricClientGameTest {
    private static final int GROUND = VehicleScene.GROUND_Y;

    private static final int SOFT_TOP = 2;
    private static final int OPEN = 3;

    /** It takes 100 ticks until the rain has its full strength. */
    private static final int RAIN_LIMIT_TICKS = 300;

    private static final int WEATHER_RADIUS = 10;

    /** The camera has 441 columns round it. With fewer strips than this the scene sees no rain. */
    private static final int FEWEST_STRIPS = 300;

    private static final float[] PARTS_OF_A_TICK = {0.0F, 0.33F, 0.67F, END_OF_TICK};

    /** Turned against the blocks, the roof covers other columns. The picture shows the last. */
    private static final float[] YAWS = {EAST + 30.0F, EAST + 45.0F, EAST};

    /** A drop that splashes on the ground is gone after 40 ticks. */
    private static final int SPLASH_TICKS = 40;

    /** The class of a drop of rain on the ground. */
    private static final String DROP = "WaterDropParticle";

    private static final int DRIVE_TICKS = 50;

    private static final int RAMP_WEST = 20;
    private static final int RAMP_EAST = 40;
    private static final int RAMP_HALF_WIDTH = 5;
    private static final int RAMP_HEIGHT = 8;

    /** The steps of the search along a strip and down it, in blocks. */
    private static final double SEARCH_STEP = 0.1;

    /** No cab reaches farther from the place of its vehicle than this, in blocks. */
    private static final double CAB_REACH = 6.0;

    /** The pictures for the judges. */
    private static final class Sheets {
        private final JudgeSheet wheel =
                JudgeSheet.whole("f115_rain_wheel", 2, List.of("closed", "open", "slope", "truck"));
        private final JudgeSheet outside =
                JudgeSheet.whole("f115_rain_outside", 2, List.of("jeep", "truck"));
    }

    /**
     * The inside of a cab in the frame of its vehicle, measured on the models.
     *
     * @param rear the rear wall, in blocks ahead of the vehicle's place
     * @param halfWidth the blocks from the middle to a door
     * @param cushion the bottom, in blocks above the vehicle's place
     * @param roof the lower side of the roof
     * @param foot the foot of the windscreen
     * @param edge its upper edge, which leans back
     */
    private record Cab(
            double rear,
            double halfWidth,
            double cushion,
            double roof,
            VehicleSpec.Point foot,
            VehicleSpec.Point edge) {
        private static final Cab JEEP =
                new Cab(
                        -2.4,
                        0.96,
                        1.14,
                        2.65,
                        new VehicleSpec.Point(0.42, 0, 1.93),
                        new VehicleSpec.Point(0.1, 0, 2.55));
        private static final Cab TRUCK =
                new Cab(
                        -1.04,
                        1.44,
                        2.06,
                        3.63,
                        new VehicleSpec.Point(1.26, 0, 2.79),
                        new VehicleSpec.Point(0.95, 0, 3.63));

        /**
         * So far in from the walls no drop comes from outside, in blocks. The game throws the drops
         * on whole blocks, so a corner of a block in the rain can be under the edge of a vehicle
         * that stands across the blocks, and a drop rolls on.
         */
        private static final double SPLASH_EDGE = 0.5;

        static Cab of(VehicleKind kind) {
            return switch (kind) {
                case JEEP -> JEEP;
                case TRUCK -> TRUCK;
            };
        }

        boolean holds(VehicleSpec.Point place) {
            double lean = (place.up() - foot.up()) / (edge.up() - foot.up());
            double front = Mth.clampedLerp(lean, foot.forward(), edge.forward());
            return place.forward() > rear
                    && place.forward() < front
                    && Math.abs(place.left()) < halfWidth
                    && place.up() > cushion
                    && place.up() < roof;
        }

        /** Returns whether a drop at a place, at any height, has splashed under the roof. */
        boolean keepsOff(VehicleSpec.Point drop) {
            return drop.forward() > rear + SPLASH_EDGE
                    && drop.forward() < edge.forward() - SPLASH_EDGE
                    && Math.abs(drop.left()) < halfWidth - SPLASH_EDGE;
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = fullRain(context)) {
            scene.floor(Blocks.STONE, -24, -24, 120, 24);
            startRain(scene);
            Sheets sheets = new Sheets();
            part(scene, "the closed Jeep", () -> noRainInTheClosedJeep(scene, sheets));
            part(scene, "the open Jeep", () -> itRainsIntoTheOpenJeep(scene, sheets));
            part(scene, "the closed Jeep on a slope", () -> noRainOnASlope(scene, sheets));
            part(scene, "the truck", () -> noRainInTheTruck(scene, sheets));
            part(scene, "a roof of blocks", () -> underBlocksTheRainIsThatOfTheGame(scene));
            part(scene, "from outside", () -> fromOutsideHoodAndDeckAreInTheRain(scene, sheets));
            part(scene, "at top speed", () -> noRainAtTopSpeed(scene));
            scene.part(
                    "the sheets",
                    () -> {
                        sheets.wheel.save(scene);
                        sheets.outside.save(scene);
                    });
            scene.report();
        }
    }

    /** Sets the widest rain and all particles until the restore. */
    private static Restore fullRain(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            int radius = client.options.weatherRadius().get();
            ParticleStatus particles = client.options.particles().get();
            client.options.weatherRadius().set(WEATHER_RADIUS);
            client.options.particles().set(ParticleStatus.ALL);
            return () ->
                    context.runOnClient(_ -> {
                        client.options.weatherRadius().set(radius);
                        client.options.particles().set(particles);
                    });
        });
    }

    /** Lets it rain and waits until the rain has its full strength. */
    static void startRain(VehicleScene scene) {
        scene.input.command("weather rain");
        scene.until(
                "it rains",
                RAIN_LIMIT_TICKS,
                client -> client.level.getRainLevel(END_OF_TICK) >= 1.0F);
    }

    // ---- The parts ----

    private static void noRainInTheClosedJeep(VehicleScene scene, Sheets sheets) {
        for (float yaw : YAWS) {
            UUID jeep = parked(scene, VehicleKind.JEEP, SOFT_TOP, onField(0, 0), yaw);
            String name = "the closed Jeep at yaw " + yaw;
            try (VehicleRun run = new VehicleRun(scene, jeep, name)) {
                run.ticks(3, now -> requireDry(run, now));
                run.ticks(1, now -> run.picture(now.client(), sheets.wheel.cell("closed"), 1));
                int splashes = splashesUnder(run);
                run.check(splashes == 0, splashes + " drops splash under it");
            }
            VehicleRun.leave(scene, jeep);
        }
    }

    /** The same measures as in the closed Jeep: they do find the rain. */
    private static void itRainsIntoTheOpenJeep(VehicleScene scene, Sheets sheets) {
        UUID jeep = parked(scene, VehicleKind.JEEP, OPEN, onField(0, 0), EAST);
        try (VehicleRun run = new VehicleRun(scene, jeep, "the open Jeep")) {
            run.ticks(
                    3,
                    now -> {
                        int strips = stripsInside(run, now, END_OF_TICK);
                        run.check(strips > 0, now.tick(), "no strip of rain goes through it");
                    });
            run.ticks(1, now -> run.picture(now.client(), sheets.wheel.cell("open"), 1));
            int splashes = splashesUnder(run);
            run.check(splashes > 0, "no drop splashes under it");
        }
        VehicleRun.leave(scene, jeep);
    }

    private static void noRainOnASlope(VehicleScene scene, Sheets sheets) {
        Ramp.SLABS.build(
                scene, RAMP_WEST, RAMP_HEIGHT, RAMP_EAST, -RAMP_HALF_WIDTH, RAMP_HALF_WIDTH);
        try {
            for (boolean isUp : new boolean[] {true, false}) {
                // Its higher end is over a higher step than its middle.
                Vec3 at = onField(28, 0).add(0, 6, 0);
                UUID jeep = parked(scene, VehicleKind.JEEP, SOFT_TOP, at, isUp ? EAST : -EAST);
                // With no key held it stands, also on a slope.
                scene.context.waitTicks(20);
                String name = "the closed Jeep with its nose " + (isUp ? "up" : "down");
                try (VehicleRun run = new VehicleRun(scene, jeep, name)) {
                    run.ticks(
                            3,
                            now -> {
                                double pitch =
                                        VehicleProbe.stance(now.car(), END_OF_TICK).groundPitch();
                                run.check(
                                        isUp ? pitch > 20 : pitch < -20,
                                        now.tick(),
                                        "it stands at " + pitch + " degrees");
                                requireDry(run, now);
                                if (isUp) {
                                    run.picture(now.client(), sheets.wheel.cell("slope"), 1);
                                }
                            });
                }
                VehicleRun.leave(scene, jeep);
            }
        } finally {
            Ramp.clear(scene, RAMP_WEST, RAMP_EAST, -RAMP_HALF_WIDTH, RAMP_HALF_WIDTH, RAMP_HEIGHT);
        }
    }

    private static void noRainInTheTruck(VehicleScene scene, Sheets sheets) {
        UUID truck = parked(scene, VehicleKind.TRUCK, 1, onField(0, 0), EAST);
        try (VehicleRun run = new VehicleRun(scene, truck, "the truck")) {
            run.ticks(3, now -> requireDry(run, now));
            run.ticks(1, now -> run.picture(now.client(), sheets.wheel.cell("truck"), 1));
            int splashes = splashesUnder(run);
            run.check(splashes == 0, splashes + " drops splash under its cab");
        }
        VehicleRun.leave(scene, truck);
    }

    private static void underBlocksTheRainIsThatOfTheGame(VehicleScene scene) {
        int height = GROUND + 6;
        scene.box(Blocks.STONE.defaultBlockState(), -5, height, -5, 5, height, 5);
        try {
            UUID jeep = parked(scene, VehicleKind.JEEP, SOFT_TOP, onField(0, 0), EAST);
            try (VehicleRun run = new VehicleRun(scene, jeep, "the closed Jeep under blocks")) {
                run.ticks(
                        3,
                        now -> {
                            Vec3 eye = VehicleRun.view(now.client(), END_OF_TICK).place();
                            List<ColumnInstance> ours = rain(now.client(), eye, END_OF_TICK);
                            RoofCover.offForTests = true;
                            List<ColumnInstance> games = rain(now.client(), eye, END_OF_TICK);
                            RoofCover.offForTests = false;
                            run.check(!games.isEmpty(), now.tick(), "it does not rain at all");
                            run.check(
                                    ours.equals(games), now.tick(), "the rain is not that before");
                        });
            }
            VehicleRun.leave(scene, jeep);
        } finally {
            scene.box(Blocks.AIR.defaultBlockState(), -5, height, -5, 5, height, 5);
        }
    }

    private static void fromOutsideHoodAndDeckAreInTheRain(VehicleScene scene, Sheets sheets) {
        for (VehicleKind kind : VehicleKind.values()) {
            boolean isJeep = kind == VehicleKind.JEEP;
            String word = VehicleRun.word(kind);
            UUID id = VehicleRun.placed(scene, kind, onField(0, 0), EAST, isJeep ? SOFT_TOP : 1);
            scene.watch(scene.point(id, 1, isJeep ? 7 : 9, 3), scene.point(id, -0.5, 0, 1.8));
            scene.settle();
            try (VehicleRun run = new VehicleRun(scene, id, word + " from outside")) {
                run.ticks(
                        3,
                        now -> {
                            requireDry(run, now);
                            if (isJeep) {
                                requireRain(run, now, "hood", 1.5, 2.5);
                            } else {
                                requireRain(run, now, "front of the deck", -2.5, -1.5);
                            }
                            run.picture(now.client(), sheets.outside.cell(word), 1);
                        });
            }
            VehicleRun.leave(scene, id);
        }
    }

    /**
     * Notes a fault when rain is missing on a part of a vehicle that is one block long and three
     * wide. The vehicle stands along the blocks, on the middle of one: the part has three columns.
     *
     * @param from the rear end of the part, in blocks ahead of the vehicle's place
     * @param to its front end
     */
    private static void requireRain(
            VehicleRun run, VehicleRun.Moment now, String part, double from, double to) {
        Vec3 eye = VehicleRun.view(now.client(), END_OF_TICK).place();
        int found = 0;
        for (ColumnInstance column : rain(now.client(), eye, END_OF_TICK)) {
            Vec3 middle = new Vec3(column.x() + 0.5, GROUND, column.z() + 0.5);
            VehicleSpec.Point place = VehicleRun.onVehicle(now.car(), middle, END_OF_TICK);
            if (place.forward() > from
                    && place.forward() < to
                    && Math.abs(place.left()) < 1.5
                    && column.bottomY() == GROUND) {
                found++;
            }
        }
        run.check(
                found == 3, now.tick(), found + " strips of rain fall on the " + part + ", not 3");
    }

    private static void noRainAtTopSpeed(VehicleScene scene) {
        UUID jeep = parked(scene, VehicleKind.JEEP, SOFT_TOP, onField(0, 0), EAST);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(jeep, VehicleRun.topSpeed(VehicleKind.JEEP));
        try (VehicleRun run = new VehicleRun(scene, jeep, "the closed Jeep at top speed")) {
            List<VehicleSpec.Point> drops = new ArrayList<>();
            run.ticks(
                    DRIVE_TICKS,
                    now -> {
                        requireDry(run, now);
                        drops.addAll(dropsInside(now));
                    });
            Constants.LOG.info(
                    "RAIN: {} drops inside the cab in {} ticks at top speed: {}",
                    drops.size(),
                    DRIVE_TICKS,
                    drops);
        }
        stop(scene, jeep, "the closed Jeep in the rain");
        VehicleRun.leave(scene, jeep);
    }

    // ---- The strips ----

    /** Notes a fault when a strip of rain goes through the cab in a frame of this tick. */
    private static void requireDry(VehicleRun run, VehicleRun.Moment now) {
        for (float partialTick : PARTS_OF_A_TICK) {
            int strips = stripsInside(run, now, partialTick);
            run.check(strips == 0, now.tick(), strips + " strips of rain go through the cab");
        }
    }

    /** Returns how many strips of rain go through the cab in one frame. Client thread. */
    private static int stripsInside(VehicleRun run, VehicleRun.Moment now, float partialTick) {
        Vec3 eye = VehicleRun.view(now.client(), partialTick).place();
        List<ColumnInstance> strips = rain(now.client(), eye, partialTick);
        run.check(strips.size() >= FEWEST_STRIPS, now.tick(), "only " + strips.size() + " strips");
        DrawnCab cab = DrawnCab.of(now.car(), partialTick);
        int inside = 0;
        for (ColumnInstance strip : strips) {
            if (goesThrough(strip, eye, cab)) {
                inside++;
            }
        }
        return inside;
    }

    /** Returns the strips that the game draws in a frame with the camera at this place. */
    private static List<ColumnInstance> rain(Minecraft client, Vec3 eye, float partialTick) {
        WeatherRenderState state = new WeatherRenderState();
        client.levelRenderer
                .weatherEffectRenderer()
                .extractRenderState(client.level, partialTick, eye, state);
        return state.rainColumns;
    }

    /** Follows a strip. As the game draws it, it stands across the way from the camera's block. */
    private static boolean goesThrough(ColumnInstance strip, Vec3 eye, DrawnCab cab) {
        Vec3 car = cab.car.position();
        double middleX = strip.x() + 0.5;
        double middleZ = strip.z() + 0.5;
        double awayX = strip.x() - Mth.floor(eye.x);
        double awayZ = strip.z() - Mth.floor(eye.z);
        double away = Math.hypot(awayX, awayZ);
        // The game divides by 0 for the column of the camera, so it draws nothing there.
        if (away == 0.0 || Math.hypot(middleX - car.x, middleZ - car.z) > CAB_REACH) {
            return false;
        }
        double bottom = Math.max(strip.bottomY(), car.y - CAB_REACH);
        double top = Math.min(strip.topY(), car.y + CAB_REACH);
        for (double along = -0.5; along <= 0.5; along += SEARCH_STEP) {
            double x = middleX - along * awayZ / away;
            double z = middleZ + along * awayX / away;
            for (double y = bottom; y <= top; y += SEARCH_STEP) {
                if (cab.holds(new Vec3(x, y, z))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The cab of a vehicle where it is drawn in one frame. Client thread. */
    private record DrawnCab(VehicleEntity car, float partialTick, Matrix4f backToLevel) {
        static DrawnCab of(VehicleEntity car, float partialTick) {
            Matrix4f body = new Matrix4f(VehicleProbe.stance(car, partialTick).body());
            return new DrawnCab(car, partialTick, body.invert());
        }

        /** Returns whether a place in the world is inside the cab. */
        boolean holds(Vec3 place) {
            return Cab.of(car.kind()).holds(onBody(place));
        }

        /** Returns a place in the world as one on the tilted body: ahead, left and up. */
        VehicleSpec.Point onBody(Vec3 place) {
            VehicleSpec.Point level = VehicleRun.onVehicle(car, place, partialTick);
            Vector3f back =
                    backToLevel.transformPosition(
                            (float) -level.left(),
                            (float) level.up(),
                            (float) -level.forward(),
                            new Vector3f());
            return new VehicleSpec.Point(-back.z, -back.x, back.y);
        }
    }

    // ---- The drops ----

    /** Returns how many drops are on the ground under the cab, summed over some ticks. */
    private static int splashesUnder(VehicleRun run) {
        // Those of the time before the vehicle was there.
        run.ticks(1, now -> now.client().particleEngine.clearParticles());
        int[] found = {0};
        run.ticks(
                SPLASH_TICKS,
                now -> {
                    Cab cab = Cab.of(now.car().kind());
                    for (VehicleSpec.Point drop : drops(now)) {
                        found[0] += cab.keepsOff(drop) ? 1 : 0;
                    }
                });
        return found[0];
    }

    /** Returns the drops inside the cab at the end of a tick, as places on the vehicle. */
    private static List<VehicleSpec.Point> dropsInside(VehicleRun.Moment now) {
        Cab cab = Cab.of(now.car().kind());
        return drops(now).stream().filter(cab::holds).toList();
    }

    private static List<VehicleSpec.Point> drops(VehicleRun.Moment now) {
        DrawnCab cab = DrawnCab.of(now.car(), END_OF_TICK);
        return VehicleProbe.particles(now.client(), END_OF_TICK).stream()
                .filter(puff -> puff.kind().equals(DROP))
                .map(puff -> cab.onBody(puff.at(END_OF_TICK)))
                .toList();
    }
}
