package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * F4.3, scene 3, third of three: how many chunk sections the moving real light makes the game
 * build, and the wipers in the rain. No picture has a HUD.
 *
 * <p><b>The reading.</b> The Jeep drives the same 280 blocks at 28 blocks per second four times.
 * The first drive only loads the land. Then it drives without the real light, with it, and without
 * it again. The counts are the result, in the log line {@code HEADLIGHT READING}: whoever reads
 * them decides. The two drives without the light show how much a count can be off.
 *
 * <p><b>The pictures</b> of the rain:
 *
 * <ul>
 *   <li>{@code f43_night_jeep_wipers}: by day, over the steering wheel through the windscreen. In
 *       the upper view both wiper blades are in the middle of their way, in the lower one at its
 *       far end, flat on the glass. Nothing shines through the frame of the windscreen.
 *   <li>{@code f43_night_truck_wipers}: the same two moments of the truck, by day, from ahead, with
 *       a driver behind the glass: each wiper hangs from the top of its pane and swings to its own
 *       side, the blades stay on the glass, as in {@code wipers-outside-truck.png} in {@code
 *       docs/mockups/f4.3/vehicles/shots}.
 *   <li>{@code f43_night_jeep_rain}: at night, from the driver's seat. The rain streaks before the
 *       lit road are whole: the light cuts none of them and is never in front of one. The road
 *       behind them is lit softly.
 * </ul>
 */
public final class VehicleLightCostClientGameTest implements FabricClientGameTest {
    private static final double TOP_SPEED = 28;
    private static final double ROUTE_BLOCKS = 280;

    /** The route takes 200 ticks. */
    private static final int ROUTE_LIMIT_TICKS = 300;

    private static final int IDLE_LIMIT_TICKS = 400;

    /** One stroke of the wipers in rain takes 1.1 seconds. */
    private static final int STROKE_TICKS = 22;

    private static final int GROUND = VehicleScene.GROUND_Y;
    private static final Vec3 START = new Vec3(NightRoads.FLAT_X, GROUND, NightRoads.START_Z);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = scene.setting("headlight_real_light", true);
                Restore _ = scene.setting("headlight_soft_light", true)) {
            scene.stand(new Vec3(-8, GROUND, 0), new Vec3(0, -60, 0));
            NightRoads.flat(scene);
            scene.input.command("time set midnight");
            NightRoads.part(scene, "the cost of the real light", () -> cost(scene));
            scene.input.command("time set noon");
            // The body rests, so only the wipers move.
            try (Restore _ = scene.setting("body_movement", BodySprings.Setting.OFF)) {
                NightRoads.part(scene, "rain on the Jeep", () -> rainOnTheJeep(scene));
                scene.input.command("time set noon");
                NightRoads.part(scene, "rain on the truck", () -> rainOnTheTruck(scene));
            }
            scene.input.command("weather clear");
            scene.report();
        }
    }

    // ---- The cost ----

    /**
     * What one drive cost.
     *
     * @param sections the chunk sections that the client built
     * @param ticks the ticks of the drive
     */
    private record Drive(int sections, int ticks) {}

    private static void cost(VehicleScene scene) {
        CompileCount.on = true;
        try {
            checkCounter(scene);
            drive(scene, false);
            Drive before = drive(scene, false);
            Drive with = drive(scene, true);
            Drive after = drive(scene, false);
            double without = (before.sections + after.sections) / 2.0;
            Constants.LOG.info(
                    "HEADLIGHT READING: over {} blocks the client built {} chunk sections without"
                            + " the real light ({} ticks), {} with it ({} ticks) and {} without it"
                            + " again ({} ticks): {} more per tick with it",
                    ROUTE_BLOCKS,
                    before.sections,
                    before.ticks,
                    with.sections,
                    with.ticks,
                    after.sections,
                    after.ticks,
                    (with.sections - without) / with.ticks);
            scene.check(
                    before.sections > 0 && after.sections > 0,
                    "A drive built no section, so the counts say nothing");
        } finally {
            CompileCount.on = false;
        }
    }

    /** A block that the test sets makes the client build its section. */
    private static void checkCounter(VehicleScene scene) {
        scene.stand(START, START.add(0, 0, 5));
        scene.settle();
        awaitIdle(scene, "before the first block");
        int before = CompileCount.done.get();
        scene.box(Blocks.GLASS.defaultBlockState(), 3, GROUND, 3, 3, GROUND, 3);
        scene.until(
                "the counter sees the section of a new block",
                40,
                client -> CompileCount.done.get() > before);
        scene.box(Blocks.AIR.defaultBlockState(), 3, GROUND, 3, 3, GROUND, 3);
    }

    /**
     * Drives the Jeep over the whole route and counts the sections that the client builds for it.
     * The count goes from a standing car with an empty queue to a standing car with an empty queue.
     * So it needs no moment on the way in which the client has nothing to build.
     */
    private static Drive drive(VehicleScene scene, boolean realLight) {
        try (Restore _ = scene.setting("headlight_real_light", realLight)) {
            NightVehicle car = NightVehicle.lit(scene, VehicleKind.JEEP, START);
            scene.ownView(CameraType.FIRST_PERSON);
            scene.turnView(0, 5);
            scene.settle();
            awaitIdle(scene, "before a drive");
            int before = CompileCount.done.get();
            checkCells(scene, car.id, realLight, "at the start");
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(car.id, TOP_SPEED);
            int ticks =
                    scene.until(
                            "the Jeep has driven " + ROUTE_BLOCKS + " blocks",
                            ROUTE_LIMIT_TICKS,
                            client ->
                                    VehicleScene.vehicle(client.level, car.id).getZ()
                                            >= START.z + ROUTE_BLOCKS);
            // Light that is lost on the way would make the cost look small.
            checkCells(scene, car.id, realLight, "at the end");
            // It stops at once, so no new part of the road comes into view.
            scene.releaseAll();
            scene.rollAt(car.id, 0);
            scene.settle();
            awaitIdle(scene, "after a drive");
            int built = CompileCount.done.get() - before;
            scene.getOut();
            scene.discard(car.id);
            return new Drive(built, ticks);
        }
    }

    private static void checkCells(VehicleScene scene, UUID id, boolean realLight, String when) {
        double z = scene.onClient(id, VehicleEntity::getZ);
        int cells = NightRoads.lightBlocks(scene, (int) z, (int) z + 40).size();
        scene.check(
                cells == (realLight ? 3 : 0),
                "The Jeep has "
                        + cells
                        + " light blocks "
                        + when
                        + " of a drive, real light "
                        + realLight);
    }

    /** Waits for the empty queue. When it does not come, that is a fault, and the count goes on. */
    private static void awaitIdle(VehicleScene scene, String when) {
        boolean isIdle = false;
        for (int tick = 0; tick < IDLE_LIMIT_TICKS && !isIdle; tick++) {
            scene.context.waitTick();
            isIdle = scene.context.computeOnClient(VehicleLightCostClientGameTest::isIdle);
        }
        scene.check(
                isIdle,
                "The game still builds sections after " + IDLE_LIMIT_TICKS + " ticks, " + when);
    }

    private static boolean isIdle(Minecraft client) {
        return client.levelRenderer.hasRenderedAllSections() && CompileCount.running.get() == 0;
    }

    // ---- The rain ----

    private static void rainOnTheJeep(VehicleScene scene) {
        UUID jeep = NightRoads.place(scene, VehicleKind.JEEP, START);
        scene.seat(jeep, 0);
        scene.ownView(CameraType.FIRST_PERSON);
        scene.turnView(0, 8);
        scene.context.waitTicks(30);
        DrawnVehicle atRest = scene.drawn(jeep);
        scene.check(largestWay(scene, jeep, atRest, 10) == 0, "The Jeep's wipers move in the dry");
        startRain(scene);
        pictureOfStroke(scene, jeep, atRest, "jeep");
        underARoof(scene, jeep, atRest);

        scene.input.command("time set midnight");
        NightRoads.awaitLights(scene, jeep, true);
        scene.turnView(0, 5);
        scene.context.waitTicks(3);
        scene.check(
                new DrawnLight(scene.drawn(jeep)).pool() != null,
                "The Jeep has no soft light in the rain");
        scene.picture("f43_night_jeep_rain");
    }

    private static void startRain(VehicleScene scene) {
        scene.input.command("weather rain");
        scene.until("it rains", 200, client -> client.level.isRaining());
    }

    private static void rainOnTheTruck(VehicleScene scene) {
        UUID truck = NightRoads.place(scene, VehicleKind.TRUCK, START);
        VehicleGuest driver = scene.guest("Driver", scene.point(truck, 0, 6, 0));
        scene.context.waitTicks(30);
        DrawnVehicle atRest = scene.drawn(truck);
        scene.seat(truck, 0, driver);
        scene.watch(scene.point(truck, 5, 0, 3), scene.point(truck, 0, 0, 2.6));
        startRain(scene);
        pictureOfStroke(scene, truck, atRest, "truck");
        scene.input.command("weather clear");
        scene.until("the rain ends", 300, client -> !client.level.isRaining());
        scene.context.waitTicks(40);
        scene.check(
                largestWay(scene, truck, atRest, 10) == 0,
                "The truck's wipers are not at rest 40 ticks after the rain");
    }

    /** Measures one stroke, then takes a view in the middle and one at the end of the way. */
    private static void pictureOfStroke(
            VehicleScene scene, UUID id, DrawnVehicle atRest, String name) {
        double far = largestWay(scene, id, atRest, 2 * STROKE_TICKS);
        // The shortest arm is half a block long and swings by 64 degrees.
        scene.check(far > 0.4, "The wipers of the " + name + " go " + far + " blocks in the rain");
        if (far == 0) {
            return;
        }
        FrameSheet sheet =
                new FrameSheet(1, VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        double[][] shares = {{0.45, 0.75}, {0.97, 1.1}};
        for (double[] share : shares) {
            List<CompletableFuture<Void>> open = new ArrayList<>();
            scene.until(
                    "the wipers have gone " + share[0] + " of their way",
                    2 * STROKE_TICKS,
                    client -> {
                        VehicleEntity car = VehicleScene.vehicle(client.level, id);
                        double now = DrawnVehicle.of(client, car, 1).farthestWay(atRest) / far;
                        if (now < share[0] || now > share[1]) {
                            return false;
                        }
                        open.add(VehicleScene.shoot(client, 1, sheet.next()));
                        return true;
                    });
            scene.finish(open);
        }
        sheet.save("f43_night_" + name + "_wipers");
    }

    private static void underARoof(VehicleScene scene, UUID id, DrawnVehicle atRest) {
        int up = GROUND + 5;
        try {
            scene.box(Blocks.STONE.defaultBlockState(), -5, up, -5, 5, up, 5);
            scene.context.waitTicks(40);
            double way = largestWay(scene, id, atRest, STROKE_TICKS);
            scene.check(way == 0, "Under a roof the wipers go " + way + " blocks");
        } finally {
            // Else the wipers of the truck rest under it too.
            scene.box(Blocks.AIR.defaultBlockState(), -5, up, -5, 5, up, 5);
        }
    }

    /** Returns the longest way of a corner of the model from its rest within these ticks. */
    private static double largestWay(VehicleScene scene, UUID id, DrawnVehicle atRest, int ticks) {
        double most = 0;
        for (int tick = 0; tick < ticks; tick++) {
            most = Math.max(most, scene.drawn(id).farthestWay(atRest));
            scene.context.waitTick();
        }
        return most < 0.01 ? 0 : most;
    }
}
