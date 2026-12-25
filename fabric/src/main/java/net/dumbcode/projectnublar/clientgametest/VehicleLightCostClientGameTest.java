package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * F4.3, scene 3, third of three: how many chunk sections the moving real light makes the game
 * build, and the wipers in the rain. No picture has a HUD.
 *
 * <p><b>The reading</b> has three cases, each with a log line that begins with {@code HEADLIGHT
 * READING}: one Jeep on a bare flat road; one Jeep on a road through a wood, on land whose surface
 * is at the border of two chunk sections; and four Jeeps there, the player's behind the three
 * others. Only his car and one other of them have the real light then: the mod gives it to the two
 * nearest cars. The bare road is the cheapest land. The player drives the same 112 blocks at 28
 * blocks per second, about 80 ticks, without the real light, with it and without it again. One
 * drive over each road before that only loads the land. The counts are the result: whoever reads
 * them decides. The two drives without the light show how much a count can be off. The soft light
 * is on in every drive, as a player has it.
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

    /** Seven chunks, so each drive begins and ends at the same place in a chunk. */
    private static final double ROUTE_BLOCKS = 112;

    /** The route takes 80 ticks. */
    private static final int ROUTE_LIMIT_TICKS = 160;

    /** So many cars have the real light at most, the player's own one first. */
    private static final int REAL_LIGHT_CARS = 2;

    /** All light blocks of the cars are in this many blocks ahead of the player's car. */
    private static final int LIT_BLOCKS = 60;

    /**
     * Where the other three cars drive: blocks to the left of the player's car and ahead of it. No
     * car is in the slipstream of another one, which would make it faster.
     */
    private static final double[][] OTHER_CARS = {{-5, 10}, {5, 10}, {0, 24}};

    private static final int IDLE_LIMIT_TICKS = 400;

    /** One stroke of the wipers in rain takes 1.1 seconds. */
    private static final int STROKE_TICKS = 22;

    private static final int GROUND = VehicleScene.GROUND_Y;
    private static final Land FLAT = new Land(NightRoads.FLAT_X, GROUND);
    private static final Land WOOD = new Land(NightRoads.WOOD_X, NightRoads.WOOD_GROUND);
    private static final Vec3 START = FLAT.at(0, 0);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = scene.setting("headlight_real_light", true);
                Restore _ = scene.setting("headlight_soft_light", true)) {
            scene.stand(new Vec3(-8, GROUND, 0), new Vec3(0, GROUND, 0));
            NightRoads.flat(scene);
            NightRoads.wood(scene);
            scene.input.command("time set midnight");
            CompileCount.on = true;
            try {
                NightRoads.part(scene, "the cost on a flat road", () -> flatCost(scene));
                NightRoads.part(scene, "the cost in a wood", () -> woodCost(scene));
            } finally {
                CompileCount.on = false;
            }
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
     * A road, and the height of what stands on it.
     *
     * @param x the middle of the road
     * @param ground the y of a vehicle on it
     */
    private record Land(double x, int ground) {
        /** Returns a place on the road, from the place where the player's car starts. */
        Vec3 at(double left, double ahead) {
            return new Vec3(x + left, ground, NightRoads.START_Z + ahead);
        }
    }

    /**
     * What one drive cost.
     *
     * @param sections the chunk sections that the client built
     * @param ticks the ticks of the drive
     */
    private record Drive(int sections, int ticks) {
        double perTick() {
            return (double) sections / ticks;
        }
    }

    private static void flatCost(VehicleScene scene) {
        checkCounter(scene);
        // Not counted: it loads the land.
        drive(scene, FLAT, List.of(), false);
        read(scene, "flat, one car", FLAT, List.of());
    }

    private static void woodCost(VehicleScene scene) {
        drive(scene, WOOD, List.of(), false);
        read(scene, "trees, one car", WOOD, List.of());

        scene.stand(WOOD.at(6, 0), WOOD.at(0, 0));
        scene.settle();
        List<VehicleGuest> drivers = new ArrayList<>();
        for (int i = 0; i < OTHER_CARS.length; i++) {
            drivers.add(scene.guest("Nightdriver" + i, WOOD.at(8 + i, 0)));
        }
        read(scene, "trees, four cars", WOOD, drivers);
    }

    /** Drives without the real light, with it and without it again, and logs what each cost. */
    private static void read(
            VehicleScene scene, String what, Land land, List<VehicleGuest> drivers) {
        Drive before = drive(scene, land, drivers, false);
        Drive with = drive(scene, land, drivers, true);
        Drive after = drive(scene, land, drivers, false);
        double without = (before.perTick() + after.perTick()) / 2;
        Constants.LOG.info(
                "HEADLIGHT READING, {}: {} chunk sections per tick with the real light, {} without"
                        + " it, so {} more. Counted: {} in {} ticks with it, {} in {} ticks and {}"
                        + " in {} ticks without it.",
                what,
                rounded(with.perTick()),
                rounded(without),
                rounded(with.perTick() - without),
                with.sections,
                with.ticks,
                before.sections,
                before.ticks,
                after.sections,
                after.ticks);
        scene.check(
                before.sections > 0 && after.sections > 0,
                what + ": a drive built no section, so the counts say nothing");
    }

    private static String rounded(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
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
     * The count goes from standing cars with an empty queue to standing cars with an empty queue.
     * So it needs no moment on the way in which the client has nothing to build.
     *
     * @param drivers the drivers of the other cars, which keep their places to the player's car
     */
    private static Drive drive(
            VehicleScene scene, Land land, List<VehicleGuest> drivers, boolean realLight) {
        try (Restore _ = scene.setting("headlight_real_light", realLight)) {
            NightVehicle car = NightVehicle.lit(scene, VehicleKind.JEEP, land.at(0, 0));
            List<UUID> others = placeOthers(scene, land, drivers);
            scene.ownView(CameraType.FIRST_PERSON);
            scene.turnView(0, 5);
            scene.settle();
            scene.context.waitTicks(NightRoads.MENDED_TICKS);
            awaitIdle(scene, "before a drive");
            int before = CompileCount.done.get();
            checkCars(scene, land, car.id, others, realLight, "at the start");

            scene.hold(VehicleKeys.GAS);
            scene.rollAt(car.id, TOP_SPEED);
            for (UUID other : others) {
                scene.guestKeys(other, CarInput.GAS);
                scene.rollAt(other, TOP_SPEED);
            }
            int ticks =
                    scene.until(
                            "the Jeep has driven " + ROUTE_BLOCKS + " blocks",
                            ROUTE_LIMIT_TICKS,
                            client ->
                                    VehicleScene.vehicle(client.level, car.id).getZ()
                                            >= NightRoads.START_Z + ROUTE_BLOCKS);
            // Light that is lost on the way would make the cost look small.
            checkCars(scene, land, car.id, others, realLight, "at the end");

            // They stop at once, so no new part of the road comes into view.
            scene.releaseAll();
            scene.rollAt(car.id, 0);
            for (UUID other : others) {
                scene.guestKeys(other, 0);
                scene.rollAt(other, 0);
            }
            scene.settle();
            // The sections that the mod builds once more are a part of the cost.
            scene.context.waitTicks(NightRoads.MENDED_TICKS);
            awaitIdle(scene, "after a drive");
            int built = CompileCount.done.get() - before;
            scene.getOut();
            scene.discard(car.id);
            others.forEach(scene::discard);
            return new Drive(built, ticks);
        }
    }

    private static List<UUID> placeOthers(
            VehicleScene scene, Land land, List<VehicleGuest> drivers) {
        List<UUID> others = new ArrayList<>();
        for (int i = 0; i < drivers.size(); i++) {
            Vec3 at = land.at(OTHER_CARS[i][0], OTHER_CARS[i][1]);
            UUID other = scene.place(VehicleKind.JEEP, at, 0, 1);
            scene.seat(other, 0, drivers.get(i));
            others.add(other);
        }
        if (!others.isEmpty()) {
            NightRoads.awaitLights(scene, others.getLast(), true);
        }
        return others;
    }

    /**
     * Each car with the real light has three light blocks, and the others are where they belong.
     * Two cars are equally near to the player's, so either of them can have the light.
     */
    private static void checkCars(
            VehicleScene scene,
            Land land,
            UUID car,
            List<UUID> others,
            boolean realLight,
            String when) {
        double z = scene.onClient(car, VehicleEntity::getZ);
        int from = (int) z;
        int cells = NightRoads.lightBlocks(scene, land.ground, from, from + LIT_BLOCKS).size();
        int wanted = realLight ? 3 * Math.min(REAL_LIGHT_CARS, 1 + others.size()) : 0;
        scene.check(
                cells == wanted,
                cells
                        + " light blocks and not "
                        + wanted
                        + " for "
                        + (1 + others.size())
                        + " cars "
                        + when
                        + " of a drive");
        for (int i = 0; i < others.size(); i++) {
            double ahead = scene.onClient(others.get(i), VehicleEntity::getZ) - z;
            // The client shows the cars of others a few ticks late, 1.4 blocks for each.
            scene.check(
                    Math.abs(ahead - OTHER_CARS[i][1]) < 14,
                    "Car "
                            + (i + 2)
                            + " is "
                            + ahead
                            + " blocks ahead "
                            + when
                            + " of a drive, not "
                            + OTHER_CARS[i][1]);
        }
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
