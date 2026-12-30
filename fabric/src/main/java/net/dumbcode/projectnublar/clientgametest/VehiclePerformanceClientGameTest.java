package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.dumbcode.projectnublar.client.vehicle.RoofCover;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What vehicles cost in the frames and in the ticks of the server: eight of them stand, drive by
 * day, drive in rain, drive at night with every light on and with one kind of light off, and drive
 * past the herds of {@link HerdCostCases}, which walk about. Each of them has a dye on every place
 * that takes one, so it draws as many passes as it can. The window has 2560 x 1440 pixels. With
 * {@link RegularWorld} on, the land is a regular world with every graphics option at its most; else
 * it is flat, with those of the client tests. {@link FramePerformance} says what each number means.
 *
 * <p>At the end the player looks through his own eyes, out of a Jeep and out of a truck, with the
 * gauge on the screen and without it (F1.15 V14b): the median frame with the gauge may be 0.1 ms
 * longer.
 *
 * <p>Every stage saves a picture of its end. A correct one shows the row of vehicles on the stone
 * road from behind the player's Jeep, each part of a vehicle in another colour. The herds stand at
 * the left of the road, and the row has passed them by then. Those of the gauge show the driver's
 * view at night, with three lamps and the message of the winch on the gauge of the Jeep and two
 * lamps on that of the truck.
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class VehiclePerformanceClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(2560, 1440, 4);
    private static final int GROUND = VehicleScene.GROUND_Y;

    /** The road goes to high z. */
    private static final int ROAD_HALF_WIDTH = 16;

    private static final int ROAD_START = -40;
    private static final int ROAD_END = 330;

    /** Where the other seven start: blocks to the left of the player's Jeep and ahead of it. */
    private static final int[][] OTHERS = {
        {-10, 14}, {-5, 14}, {5, 14}, {10, 14}, {-8, 28}, {0, 28}, {8, 28}
    };

    private static final int WARM_UP_FRAMES = 200;
    private static final int STANDING_FRAMES = 600;

    /** Several seconds of a drive. */
    private static final int DRIVE_FRAMES = 600;

    /** A drive is timed from here on, when the cars have their speed. */
    private static final int START_TICKS = 40;

    /**
     * The speed of every vehicle in blocks per second, so that they stay together in view and on
     * the road. A Jeep would else leave the trucks behind.
     */
    private static final double SPEED = 10;

    private static final double LEAST_WAY_BLOCKS = 30;

    /** A dye on each zone, each one another colour. A vehicle draws those that its model has. */
    private static final int ALL_ZONES = allZones();

    /** The variation of the Jeep with a closed roof. */
    private static final int SOFT_TOP = 2;

    private static final int WEATHER_LIMIT_TICKS = 300;

    /**
     * How far a vehicle may be from its place in the row at the end of a drive: the guests start a
     * moment after the player, and all of them must still be ahead of him.
     */
    private static final double PLACE_BLOCKS = 10;

    /** The settings of the lights. A drive with one of them off shows what that light costs. */
    private static final List<String> LIGHTS =
            List.of(
                    "headlight_real_light",
                    "headlight_soft_light",
                    "headlight_beam",
                    "tail_light_glow");

    /** The log for the hook of the Jeep. */
    private static final BlockState LOG = Blocks.OAK_LOG.defaultBlockState();

    private static final int LOG_X = 11;

    private static final int HERD_X = 30;
    private static final int HERD_Z = 70;
    private static final int SKIN_TICKS = 60;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        try (Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = ProcessorScene.window(context, WINDOW);
                Restore _ = scene.setting("headlight_real_light", true);
                Restore _ = scene.setting("headlight_soft_light", true)) {
            scene.stand(new Vec3(-8, GROUND, 0), new Vec3(0, GROUND, 0));
            scene.floor(Blocks.STONE, -ROAD_HALF_WIDTH, ROAD_START, ROAD_HALF_WIDTH, ROAD_END);
            Run run = new Run(scene);
            scene.part("the empty road", run::empty);
            scene.part("standing", run::standing);
            // Not counted: Java compiles the code of the drive, and the land comes into view.
            scene.part("the first drive", () -> run.drive("the first drive, warm-up", false));
            scene.part("a drive by day", () -> run.drive("8 vehicles drive by day", false));
            scene.part("a drive in rain", run::inRain);
            scene.input.command("time set midnight");
            scene.part("a drive at night", () -> run.drive("8 vehicles drive at night", true));
            for (String light : LIGHTS) {
                scene.part("at night, no " + light, () -> run.nightWithout(light));
            }
            scene.part(
                    "past the herds at night",
                    () -> run.pastTheHerds("8 vehicles drive at night past 30 walking dinosaurs"));
            scene.part("the gauge", run::theDriversViewWithTheGauge);
            scene.input.command("time set noon");
            scene.part(
                    "past the herds by day",
                    () -> run.pastTheHerds("8 vehicles drive by day past 30 walking dinosaurs"));
            scene.report();
        }
    }

    private static int allZones() {
        int paint = 0;
        for (VehiclePaint.Zone zone : VehiclePaint.Zone.values()) {
            paint = VehiclePaint.with(paint, zone, DyeColor.byId(zone.ordinal() + 1));
        }
        return paint;
    }

    /** The stages with their scene. GameTest thread only. */
    private record Run(VehicleScene scene) {
        private void empty() {
            scene.stand(new Vec3(0.5, GROUND, 0.5), new Vec3(0.5, GROUND, 40));
            scene.settle();
            try (FramePerformance frames = timer()) {
                frames.settled(
                        "the empty road", WARM_UP_FRAMES, STANDING_FRAMES, 0, ServerPace::text);
            }
            picture("empty");
        }

        private void standing() {
            List<UUID> cars = placeCars();
            try (FramePerformance frames = timer()) {
                frames.settled(
                        "8 vehicles stand with their drivers",
                        WARM_UP_FRAMES,
                        STANDING_FRAMES,
                        0,
                        ServerPace::text);
            }
            picture("standing");
            clear(cars);
        }

        private void drive(String name, boolean isNight) {
            List<UUID> cars = placeCars();
            if (isNight) {
                NightRoads.awaitLights(scene, cars.getLast(), true);
            }
            timedDrive(name, cars, 0);
            clear(cars);
        }

        /**
         * Times the drive in rain with every roof closed, and once more with the roofs letting the
         * rain through ({@link RoofCover#offForTests}). The search for the roofs may cost 0.2 ms
         * per frame at most: so much longer may a frame of the first drive be.
         */
        private void inRain() {
            VehicleRainClientGameTest.startRain(scene);
            try {
                for (boolean isOff : new boolean[] {false, true}) {
                    scene.context.runOnClient(_ -> RoofCover.offForTests = isOff);
                    List<UUID> cars = placeCars();
                    scene.change(level -> {
                        for (UUID car : cars) {
                            VehicleEntity vehicle = VehicleScene.vehicle(level, car);
                            if (vehicle.kind() == VehicleKind.JEEP) {
                                vehicle.setVariation(SOFT_TOP);
                            }
                        }
                    });
                    timedDrive("8 vehicles drive in rain" + (isOff ? ", roofs off" : ""), cars, 0);
                    clear(cars);
                }
            } finally {
                scene.context.runOnClient(_ -> RoofCover.offForTests = false);
                scene.input.command("weather clear");
                scene.until(
                        "the rain ends",
                        WEATHER_LIMIT_TICKS,
                        client -> client.level.getRainLevel(1.0F) <= 0.0F);
            }
        }

        private void nightWithout(String light) {
            try (Restore _ = scene.setting(light, false)) {
                List<UUID> cars = placeCars();
                timedDrive("8 vehicles drive at night, " + light + " off", cars, 0);
                clear(cars);
            }
        }

        private void pastTheHerds(String name) {
            HerdCostCases.place(scene.context, scene.world, new Vec3(HERD_X, GROUND, HERD_Z));
            try {
                List<UUID> cars = placeCars();
                scene.change(level -> {
                    for (Entity entity : level.getAllEntities()) {
                        if (entity instanceof Dinosaur dinosaur) {
                            dinosaur.setNoAi(false);
                        }
                    }
                });
                scene.context.waitTicks(SKIN_TICKS);
                timedDrive(name, cars, 1);
                clear(cars);
            } finally {
                scene.change(level -> {
                    List<Dinosaur> herds = new ArrayList<>();
                    for (Entity entity : level.getAllEntities()) {
                        if (entity instanceof Dinosaur dinosaur) {
                            herds.add(dinosaur);
                        }
                    }
                    herds.forEach(Entity::discard);
                });
            }
        }

        /**
         * Times the driver's view at night with the gauge and without it. The vehicle stands with
         * its lights and its handbrake on, and the hook of the Jeep is on a log. So the gauge draws
         * as much as it can at one time in a game, and the two views differ by nothing else.
         */
        private void theDriversViewWithTheGauge() {
            int ground = VehicleScene.GROUND_Y;
            for (VehicleKind kind : VehicleKind.values()) {
                String name = "the driver's view, " + VehicleRun.word(kind);
                UUID id = VehicleRun.parked(scene, kind, 0, 0);
                try (Restore _ = scene.withHud()) {
                    NightRoads.awaitLights(scene, id, true);
                    if (kind == VehicleKind.JEEP) {
                        scene.box(LOG, LOG_X, ground, 0, LOG_X, ground + 3, 0);
                        scene.hookByHand(id, new BlockPos(LOG_X, ground + 1, 0));
                    }
                    scene.hold(VehicleKeys.HANDBRAKE);
                    for (boolean isOn : new boolean[] {true, false}) {
                        String view = name + (isOn ? ", with the gauge" : ", no gauge");
                        try (Restore _ = scene.setting("speed_display", isOn);
                                FramePerformance frames = timer()) {
                            frames.settled(
                                    view, WARM_UP_FRAMES, STANDING_FRAMES, 0, ServerPace::text);
                        }
                        if (isOn) {
                            picture("gauge_" + VehicleRun.word(kind));
                        }
                    }
                } finally {
                    scene.box(
                            Blocks.AIR.defaultBlockState(), LOG_X, ground, 0, LOG_X, ground + 3, 0);
                }
                VehicleRun.leave(scene, id);
            }
        }

        /** Times a drive of all vehicles, and checks that each of them went a good way. */
        private void timedDrive(String name, List<UUID> cars, int fewestAnimals) {
            List<Double> starts =
                    cars.stream().map(car -> scene.onServer(car, VehicleEntity::getZ)).toList();
            scene.hold(VehicleKeys.GAS);
            cars.subList(1, cars.size()).forEach(car -> scene.guestKeys(car, CarInput.GAS));
            AtomicBoolean isOver = new AtomicBoolean();
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                if (!isOver.get()) {
                    cars.subList(1, cars.size())
                            .forEach(car -> atSpeed(VehicleScene.vehicle(server.overworld(), car)));
                }
            });
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!isOver.get()) {
                    atSpeed(VehicleScene.vehicle(client.level, cars.getFirst()));
                }
            });
            try (FramePerformance frames = timer()) {
                scene.context.waitTicks(START_TICKS);
                scene.context.runOnClient(_ -> ServerPace.restart());
                frames.moving(name, (_, count) -> count >= DRIVE_FRAMES, 0, ServerPace::text);
                picture(name.replaceAll("[^a-z0-9]+", "_"));
            } finally {
                isOver.set(true);
            }
            checkRow(name, cars);
            scene.releaseAll();
            for (int i = 0; i < cars.size(); i++) {
                double way = scene.onServer(cars.get(i), VehicleEntity::getZ) - starts.get(i);
                scene.check(way > LEAST_WAY_BLOCKS, name + ": vehicle " + i + " went " + way);
            }
            if (fewestAnimals > 0) {
                int herds =
                        scene.context.computeOnClient(client -> {
                            int seen = 0;
                            for (Entity entity : client.level.entitiesForRendering()) {
                                if (entity instanceof Dinosaur) {
                                    seen++;
                                }
                            }
                            return seen;
                        });
                scene.check(
                        herds == HerdCostCases.GALLIMIMUS + HerdCostCases.DILOPHOSAURUS,
                        name + ": the client has " + herds + " dinosaurs");
            }
        }

        private static void atSpeed(VehicleEntity car) {
            car.car().speed = Math.min(car.car().speed, SPEED);
        }

        /** Checks that the row is still together: else the frames did not draw eight vehicles. */
        private void checkRow(String name, List<UUID> cars) {
            double mine = scene.onServer(cars.getFirst(), VehicleEntity::getZ);
            for (int i = 0; i < OTHERS.length; i++) {
                double ahead = scene.onServer(cars.get(i + 1), VehicleEntity::getZ) - mine;
                scene.check(
                        Math.abs(ahead - OTHERS[i][1]) < PLACE_BLOCKS,
                        name + ": vehicle " + (i + 1) + " is " + ahead + " blocks ahead");
            }
        }

        /** The player's Jeep is the first; trucks and Jeeps take turns, each with a driver. */
        private List<UUID> placeCars() {
            Vec3 start = new Vec3(0.5, GROUND, 0.5);
            UUID mine = NightRoads.place(scene, VehicleKind.JEEP, start);
            scene.seat(mine, 0);
            List<UUID> cars = new ArrayList<>(List.of(mine));
            for (int i = 0; i < OTHERS.length; i++) {
                Vec3 at = start.add(OTHERS[i][0], 0, OTHERS[i][1]);
                VehicleKind kind = i % 2 == 0 ? VehicleKind.TRUCK : VehicleKind.JEEP;
                UUID car = scene.place(kind, at, 0, 1);
                scene.seat(car, 0, scene.guest("Driver" + i, at.add(0, 3, 0)));
                cars.add(car);
            }
            scene.change(level -> {
                for (UUID car : cars) {
                    VehicleScene.vehicle(level, car).setPaint(ALL_ZONES);
                }
            });
            scene.ownView(CameraType.THIRD_PERSON_BACK);
            scene.turnView(0, 12);
            scene.settle();
            return cars;
        }

        private void clear(List<UUID> cars) {
            scene.releaseAll();
            scene.ownView(CameraType.FIRST_PERSON);
            scene.getOut();
            scene.sendAllHome();
            cars.forEach(scene::discard);
        }

        private void picture(String name) {
            scene.picture("f43_performance_" + name);
        }

        private FramePerformance timer() {
            scene.context.runOnClient(_ -> ServerPace.restart());
            List<EntityType<?>> animals =
                    List.of(Body.GALLIMIMUS.type(), Body.DILOPHOSAURUS.type());
            return FramePerformance.start(scene.context, animals);
        }
    }
}
