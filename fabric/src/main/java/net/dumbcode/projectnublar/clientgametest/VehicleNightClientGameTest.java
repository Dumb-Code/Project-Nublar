package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.client.renderer.IrisHook;
import net.dumbcode.projectnublar.client.renderer.RecolourMode;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.DrawnLight.Lie;
import net.dumbcode.projectnublar.clientgametest.DrawnLight.Spot;
import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * F4.3, scene 3, first of three: how the lamps of the Jeep and of the truck look at night, and the
 * soft light on the road. {@link VehicleRealLightClientGameTest} has the walls and the light on
 * blocks and animals, {@link VehicleLightCostClientGameTest} the cost of the light and the rain.
 * Every name below exists twice, with {@code jeep} and with {@code truck}, unless the text says
 * otherwise. No picture has a HUD. The player who looks drives most of the vehicles, and the game
 * does not draw him in a view from outside, so an empty driver's seat is right.
 *
 * <p>The accepted look: {@code docs/mockups/f4.3/vehicles/shots/night-outside.png} and {@code
 * night-tail-jeep.png}. The hard steps at the sides of the light there are what the soft light
 * replaces. A fault in every picture with light on the road: a step in brightness from one block to
 * the next, light that hangs in the air over the ground, light behind a wall or a hill, a green or
 * purple tint, or one block that is far too bright.
 *
 * <p><b>Light on the road.</b> {@code _above} looks down from behind the vehicle. {@code _driver}
 * looks from the driver's seat over the steering wheel and through the windscreen: the light on the
 * road is whole behind the glass and beside the wipers.
 *
 * <ul>
 *   <li>{@code f43_night_jeep_flat_above}, {@code _flat_driver}: on the flat dark road one warm,
 *       soft patch of light ahead of the vehicle, brightest near the lamps, fading out evenly to
 *       its far end and to both sides. A pig stands on the light, a little to the left. It is a
 *       little lighter than in {@code _soft_only}.
 *   <li>{@code f43_night_jeep_uneven_above}, {@code _uneven_driver}: across the road lie, from near
 *       to far, a row of brown path blocks, a row of slabs, a row of stairs, and from there on it
 *       is one block higher. The same light lies on the top of each, with no gap of more than the
 *       front of the step. Before the stairs, on the left, stands one fence post: the light lies
 *       round its foot. On the right lies a thin layer of snow, lit as the road. The hood hides the
 *       path blocks from the driver.
 *   <li>{@code f43_night_jeep_climb_above}, {@code _climb_driver}: the vehicle stands on a climb of
 *       slabs, nose up. The light runs up the climb ahead of it, on the slabs. The driver looks 10
 *       degrees up and sees it in a band above the hood.
 *   <li>{@code f43_night_jeep_hill_top_above}: the vehicle stands on the last blocks of the climb,
 *       nose up. The light lies on the level top of the hill ahead of it.
 *   <li>{@code f43_night_jeep_real_only_above}, {@code _real_only_driver}: the soft light is off.
 *       The road ahead is lit by the game's own light in steps from block to block; that is allowed
 *       here.
 *   <li>{@code f43_night_jeep_soft_only_above}, {@code _soft_only_driver}: the real light is off.
 *       The soft patch as in {@code _flat}, a little darker, with no trace of steps. The pig is
 *       dark.
 *   <li>{@code f43_night_jeep_outline}: a player on foot looks at one block of the lit road, which
 *       is half broken. The thin dark outline of that block and the cracks on it are visible on the
 *       light. This picture has a HUD.
 *   <li>{@code f43_night_jeep_from_far}, Jeep only: three views of the lit road side by side, from
 *       10, from 30 and from 60 blocks away. In each one the light is whole on every block: no
 *       holes, no stripes, no blocks that are missing in it, and no line around it.
 *   <li>{@code f43_night_jeep_behind_water_and_smoke}, Jeep only: from above through a glass box
 *       with water in it, at the left, and through some dark puffs of smoke, at the right. Both are
 *       whole, and the lit road shows behind them. The light is never in front of them.
 * </ul>
 *
 * <p><b>Lamps.</b> The body is dyed white here, so a halo that the dye covers would show.
 *
 * <ul>
 *   <li>{@code f43_night_jeep_front}: from ahead and to the side. The two round (truck: square)
 *       headlight faces are bright, and a faint warm beam hangs in the air ahead of each.
 *   <li>{@code f43_night_jeep_rear}, {@code _corner}, {@code _side}: two views side by side from
 *       behind, from 45 degrees and from the side. In the left one the lights are on: the rear
 *       lamps glow red (Jeep 2, truck 4), each with a soft round red halo that is full from behind,
 *       a little weaker at 45 degrees and almost gone from the side. A faint red shine lies on the
 *       road behind the vehicle. In the right one the driver also brakes: lamps, halos and shine
 *       are clearly stronger, and the shine reaches farther back. No halo is cut by a straight edge
 *       of the body, and the shine has no hole.
 *   <li>{@code f43_night_jeep_rear_no_glow}: the setting for the glow is off. The lamp faces are
 *       still red, with no halo and no shine on the road.
 *   <li>{@code f43_night_jeep_look_back}: the driver brakes and looks back over the tail at the
 *       dark road. A red shine lies on the road at the lower edge of the picture. No red spot fills
 *       the picture.
 *   <li>{@code f43_night_jeep_rear_reverse}: in reverse the Jeep shows white lamps at its rear; the
 *       truck has none.
 * </ul>
 *
 * <p><b>At speed.</b> Each of {@code f43_night_jeep_speed_real}, {@code _speed_soft} and {@code
 * _speed_kerb} is one sheet of 20 views in a row, 60 in a second, four in each line, from the left
 * to the right. They look at the lit road from behind and to the side of the vehicle at its top
 * speed (Jeep 28, truck 20 blocks per second): with both lights on the flat road, with the soft
 * light alone, and with both lights over a kerb of one block. From one view to the next the light
 * keeps its shape, its place ahead of the vehicle and its brightness. A fault: it jumps, pulses,
 * flickers, swims over the road or lags behind. Over the kerb it may only bend with the step. A
 * judge names the sheets with the fault: the real light is off in {@code _speed_soft}.
 *
 * <p><b>With a shader pack.</b> {@code NUBLAR_IRIS_DIR} runs this scene with Iris, as {@link
 * DinosaurRecolourIrisClientGameTest} says. The light on the road is then about as strong against
 * its road as in the plain game: its edges are soft and the stone shows through it. Only that run
 * also has {@code f43_night_jeep_noon_shadow}: the vehicle at noon from the side and above, with
 * its lights on by hand. Only the vehicle throws a shadow. A fault: a dark or coloured plate on the
 * road ahead of it, behind it or at its lamps.
 *
 * <p>The code checks the lamps, the place and the strength of the soft light, in every view at
 * speed too, the halos and the beam.
 */
public final class VehicleNightClientGameTest implements FabricClientGameTest {
    /** The light is this wide at least on a view at speed, in pixels: else nobody can judge it. */
    private static final int LEAST_LIGHT_PIXELS = 200;

    /** Iris compiles the pack when the world first draws: up to a minute. */
    private static final int PACK_LOAD_TICKS = 1200;

    private static final int FRAMES_PER_TICK = 3;
    private static final int SPEED_VIEWS = 20;

    /** At speed the road has a kerb here: the light of the flat views ends before it. */
    private static final int SPEED_KERB_Z = 150;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = scene.setting("headlight_real_light", true);
                Restore _ = scene.setting("headlight_soft_light", true)) {
            scene.stand(new Vec3(-8, VehicleScene.GROUND_Y, 0), new Vec3(0, -60, 0));
            NightRoads.flat(scene);
            NightRoads.uneven(scene);
            NightRoads.climb(scene);
            NightRoads.row(
                    scene,
                    Blocks.STONE.defaultBlockState(),
                    (int) NightRoads.FLAT_X,
                    VehicleScene.GROUND_Y,
                    SPEED_KERB_Z,
                    SPEED_KERB_Z + 40);
            scene.input.command("time set midnight");
            if (NightVehicle.hasPack()) {
                awaitPack(context);
            }
            for (VehicleKind kind : VehicleKind.values()) {
                Looks looks = new Looks(scene, kind);
                looks.part("the flat road", looks::flatRoad);
                looks.part("the uneven road", looks::unevenRoad);
                looks.part("the kerb", looks::overTheKerb);
                looks.part("the climb", looks::climb);
                looks.part("the top of the hill", looks::hillTop);
                looks.part("the lamps", looks::lamps);
                looks.part("the outline", looks::outline);
                looks.part("at speed", () -> looks.atSpeed(true));
                looks.part("at speed with the soft light alone", () -> looks.atSpeed(false));
                if (NightVehicle.hasPack()) {
                    looks.part("the shadow at noon", looks::shadowAtNoon);
                }
            }
            Looks jeep = new Looks(scene, VehicleKind.JEEP);
            jeep.part("the light from far away", jeep::fromFar);
            jeep.part("water and smoke", jeep::behindWaterAndSmoke);
            scene.report();
        }
    }

    /** Else the first pictures could show the plain game, and pass. */
    private static void awaitPack(ClientGameTestContext context) {
        context.waitFor(client -> IrisHook.mode() != RecolourMode.RECOLOUR, PACK_LOAD_TICKS);
        RecolourMode mode = context.computeOnClient(client -> IrisHook.mode());
        require(mode == RecolourMode.PACK_TINT, "The shader pack is not in use: " + mode);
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

    /** One kind of vehicle on the dark roads. */
    private static final class Looks {
        private final VehicleScene scene;
        private final VehicleKind kind;
        private final String name;

        Looks(VehicleScene scene, VehicleKind kind) {
            this.scene = scene;
            this.kind = kind;
            this.name = NightVehicle.name(kind);
        }

        void part(String what, Runnable steps) {
            NightRoads.part(scene, name + ": " + what, steps);
        }

        private NightVehicle lit(double x) {
            return NightVehicle.lit(scene, kind, x, NightRoads.START_Z);
        }

        // ---- The light on the road ----

        void flatRoad() {
            double lamps = kind.spec().headlight().forward();
            NightRoads.animal(
                    scene,
                    EntityTypes.PIG,
                    new Vec3(
                            NightRoads.FLAT_X + 1,
                            VehicleScene.GROUND_Y,
                            NightRoads.START_Z + lamps + 8),
                    90);
            NightVehicle car = lit(NightRoads.FLAT_X);
            Pass pool = car.checkedPool("flat road");
            car.checkSpot(pool, lamps + 6, 0, 0, "on the flat road");
            car.checkSpot(pool, lamps + 18, 5.4, 0, "18 blocks ahead, 5.4 to the left");
            car.checkSpot(pool, lamps + 18, -5.4, 0, "18 blocks ahead, 5.4 to the right");
            car.pictureFromAbove("flat_above", 0);
            car.pictureFromDriver("flat_driver", 5);
            try (Restore _ = scene.setting("headlight_soft_light", false)) {
                scene.context.waitTicks(10);
                scene.check(car.light().pool() == null, name + ": the switch leaves soft light");
                car.pictureFromAbove("real_only_above", 0);
                car.pictureFromDriver("real_only_driver", 5);
            }
            try (Restore _ = scene.setting("headlight_real_light", false)) {
                scene.context.waitTicks(10);
                car.checkedPool("no real light");
                car.pictureFromAbove("soft_only_above", 0);
                car.pictureFromDriver("soft_only_driver", 5);
            }
        }

        void unevenRoad() {
            NightVehicle car = lit(NightRoads.UNEVEN_X);
            Pass pool = car.checkedPool("uneven road");
            // The middles of the rows, from the vehicle's place.
            car.checkSpot(pool, NightRoads.PATH_Z, 0, -1 / 16.0, "on the path blocks");
            car.checkSpot(pool, NightRoads.SLAB_Z, 0, 0.5, "on the slabs");
            car.checkSpot(pool, NightRoads.STAIR_Z - 2, 0, 0, "between the slabs and the stairs");
            car.checkSpot(pool, NightRoads.STAIR_Z + 0.25, 0, 1, "on the upper half of the stairs");
            car.checkSpot(pool, NightRoads.KERB_Z + 2, 0, 1, "on the higher road");
            car.pictureFromAbove("uneven_above", 0);
            car.pictureFromDriver("uneven_driver", 5);
        }

        /**
         * Drives over a kerb of one block: at a place 12 blocks ahead of the lamps, where the road
         * is level all the time, the light changes only with the vehicle.
         */
        void overTheKerb() {
            NightVehicle car = lit(NightRoads.UNEVEN_X);
            scene.hold(VehicleKeys.GAS);
            List<Double> alphas = new ArrayList<>();
            double[] climbed = {0};
            for (int tick = 0; tick < 200; tick++) {
                double z =
                        scene.onClient(
                                car.id,
                                vehicle -> {
                                    // As slow as in a yard, so the crossing takes many ticks.
                                    vehicle.car().speed = 8;
                                    climbed[0] = vehicle.getY() - VehicleScene.GROUND_Y;
                                    return vehicle.getZ();
                                });
                if (z + car.spec.tail() > NightRoads.KERB_Z + 1) {
                    break;
                }
                if (z + car.spec.nose() > NightRoads.KERB_Z - 1) {
                    Spot spot = car.spot(car.light().requirePool(), car.lampAhead() + 12, 0);
                    alphas.add(spot == null ? 0 : spot.alpha());
                }
                scene.context.waitTick();
            }
            scene.release(VehicleKeys.GAS);
            scene.check(
                    climbed[0] > 0.9 && alphas.size() > 10,
                    name + " did not cross the kerb: " + climbed[0] + " up, " + alphas);
            double most = 0;
            for (int i = 1; i < alphas.size(); i++) {
                most = Math.max(most, Math.abs(alphas.get(i) - alphas.get(i - 1)));
            }
            // The opacity of a corner is a whole number of 255.
            scene.check(
                    most <= 0.06 * NightVehicle.ROAD_SHARE + 1 / 255.0
                            && alphas.stream().allMatch(alpha -> alpha > 0),
                    name + ": over the kerb the light jumps by " + most + " in " + alphas);
        }

        /** Places a lit vehicle on the climb, and waits until it stands. */
        private NightVehicle onTheClimb(int z) {
            // Its nose stands higher on the climb than its place, so it comes down from above.
            double up = VehicleScene.GROUND_Y + 0.5 * (z + 1) + 2;
            NightVehicle car =
                    NightVehicle.lit(scene, kind, new Vec3(NightRoads.CLIMB_X, up, z + 0.5));
            scene.context.waitTicks(20);
            return car;
        }

        void climb() {
            NightVehicle car = onTheClimb(12);
            Pass pool = car.checkedPool("climb");
            double reach = 0;
            for (int corner = 0; corner < pool.size(); corner++) {
                if (ARGB.alpha(pool.colour(corner)) > 25 * NightVehicle.ROAD_SHARE) {
                    reach = Math.max(reach, pool.forward(corner) - car.lampAhead());
                }
            }
            scene.check(reach >= 20, name + ": on a climb the light reaches " + reach);
            car.pictureFromAbove("climb_above", 0.5);
            car.pictureFromDriver("climb_driver", -10);
        }

        void hillTop() {
            NightVehicle car = onTheClimb(NightRoads.HILL_TOP_Z - 4);
            Vec3 at = scene.onClient(car.id, VehicleEntity::position);
            car.checkSpot(
                    car.checkedPool("top of the hill"),
                    NightRoads.HILL_TOP_Z + 8.5 - at.z,
                    0,
                    NightRoads.hillTop() - at.y,
                    "on the top of the hill");
            car.pictureFromAbove("hill_top_above", 0.25);
        }

        /** The game lays the light a little nearer to the camera, so that no block hides it. */
        void fromFar() {
            NightVehicle car = lit(NightRoads.FLAT_X);
            FrameSheet sheet = new FrameSheet(3, 640, 480);
            Vec3 road = car.point(car.lampAhead() + 8, 0, 0);
            // From the side and above, where the vehicle hides nothing. From far away with a
            // narrower view, so that the light stays large.
            Vec3 way = car.point(-0.3, 0.75, 0.59).subtract(car.point(0, 0, 0));
            int[][] distancesAndViews = {{10, 70}, {30, 40}, {60, 30}};
            for (int[] view : distancesAndViews) {
                try (Restore _ = scene.fieldOfView(view[1])) {
                    scene.watch(road.add(way.scale(view[0])), road);
                    scene.context.waitTicks(5);
                    scene.picture(sheet);
                }
            }
            sheet.save(car.file("from_far"));
        }

        /** The camera looks at the road through what hangs in the air before it. */
        void behindWaterAndSmoke() {
            int x = (int) NightRoads.FLAT_X;
            int box = VehicleScene.GROUND_Y + 6;
            scene.box(Blocks.GLASS.defaultBlockState(), x + 1, box, 3, x + 5, box + 1, 7);
            scene.box(Blocks.WATER.defaultBlockState(), x + 2, box + 1, 4, x + 4, box + 1, 6);
            NightVehicle car = lit(NightRoads.FLAT_X);
            car.checkedPool("behind water");
            scene.watch(car.point(-5, 0, 17), car.point(14, 0, 0));
            scene.context.runOnClient(client -> {
                for (int i = 0; i < 5; i++) {
                    client.particleEngine.createParticle(
                            ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            NightRoads.FLAT_X - 2.4 + 0.6 * (i % 2),
                            VehicleScene.GROUND_Y + 7,
                            4.5 + 0.5 * i,
                            0,
                            0,
                            0);
                }
            });
            scene.context.waitTicks(3);
            scene.picture(car.file("behind_water_and_smoke"));
        }

        // ---- The lamps ----

        void lamps() {
            NightVehicle car = lit(NightRoads.FLAT_X);
            scene.change(level ->
                    VehicleScene.vehicle(level, car.id)
                            .setDye(new MachineDye(DyeColor.WHITE, DyeColor.WHITE)));
            scene.context.waitTicks(3);
            scene.check(
                    scene.drawn(car.id).corners("_dye_body") > 0,
                    name + ": the dye is not drawn, so it cannot cover a halo");
            DrawnLight on = car.light();
            scene.check(
                    on.lamp("_lamps_head") == 1 && on.lamp("_lamps_reverse") == 0,
                    name + ": the headlight faces glow with " + on.lamp("_lamps_head"));
            scene.check(
                    on.beamReach() > car.lampAhead() + 20,
                    name + ": the beam reaches " + on.beamReach() + " blocks");
            try (Restore _ = scene.setting("headlight_beam", false)) {
                scene.context.waitTicks(2);
                scene.check(car.light().beamReach() == 0, name + ": the switch leaves a beam");
            }
            car.picture(car.point(11, 8, 2.2), car.point(4, 0, 1), "front");

            List<FrameSheet> sheets =
                    List.of(
                            new FrameSheet(2, 800, 720),
                            new FrameSheet(2, 800, 720),
                            new FrameSheet(2, 800, 720));
            Rear lights = rear(car, sheets);
            scene.hold(VehicleKeys.HANDBRAKE);
            scene.context.waitTicks(2);
            double soon = car.light().haloStrength();
            scene.check(
                    soon > 1.4 * lights.halo(),
                    name + ": two ticks after the brake the halo is " + soon);
            Rear braking = rear(car, sheets);
            lookBack(car);
            scene.release(VehicleKeys.HANDBRAKE);
            compare(lights, braking);
            sheets.get(0).save(car.file("side"));
            sheets.get(1).save(car.file("corner"));
            sheets.get(2).save(car.file("rear"));
            noGlow(car);
            reverse(car);
            lightsKey(car);
        }

        /** What the rear lamps look like from straight behind. */
        private record Rear(double lamp, int halos, double halo, double shine) {}

        /** Puts a view on each sheet: from the side, from 45 degrees and from behind. */
        private Rear rear(NightVehicle car, List<FrameSheet> sheets) {
            double tail = car.spec.tail();
            Vec3 lamps = car.point(tail, 0, 1.2);
            Vec3[] eyes = {
                car.point(tail + 0.5, 8, 1.9),
                car.point(tail - 5, 5, 2.4),
                car.point(tail - 7, 0, 2.4)
            };
            Vec3[] targets = {car.point(tail - 0.5, 0, 1), lamps, lamps};
            for (int view = 0; view < eyes.length; view++) {
                scene.watch(eyes[view], targets[view]);
                scene.context.waitTicks(3);
                scene.picture(sheets.get(view));
            }
            DrawnLight light = car.light();
            Pass shine = light.shine();
            return new Rear(
                    light.lamp("_lamps_tail"),
                    light.halos(),
                    light.haloStrength(),
                    shine == null ? 0 : DrawnLight.strongest(shine));
        }

        private void compare(Rear lights, Rear braking) {
            int lamps = kind == VehicleKind.JEEP ? 2 : 4;
            scene.check(
                    lights.halos() == lamps && braking.halos() == lamps,
                    name + ": " + lights.halos() + " halos, and braking " + braking.halos());
            scene.check(
                    lights.lamp() > 0.4
                            && lights.halo() > 0.1
                            && lights.shine() > 0.03 * NightVehicle.ROAD_SHARE
                            && braking.lamp() > 1.5 * lights.lamp()
                            && braking.halo() > 1.4 * lights.halo()
                            && braking.shine() > 1.4 * lights.shine(),
                    name + ": braking is not stronger: " + lights + ", then " + braking);
        }

        /** The camera is right over the rear lamps then. */
        private void lookBack(NightVehicle car) {
            scene.ownView(CameraType.FIRST_PERSON);
            scene.hold(VehicleKeys.LOOK_BACK);
            scene.context.waitTicks(3);
            scene.picture(car.file("look_back"));
            scene.release(VehicleKeys.LOOK_BACK);
        }

        private void noGlow(NightVehicle car) {
            try (Restore _ = scene.setting("tail_light_glow", false)) {
                lookAtTheRear(car);
                DrawnLight light = car.light();
                scene.check(
                        light.halos() == 0
                                && light.shine() == null
                                && light.lamp("_lamps_tail") > 0.4,
                        name + ": the switch leaves " + light.halos() + " halos or a shine");
                scene.picture(car.file("rear_no_glow"));
            }
        }

        private void lookAtTheRear(NightVehicle car) {
            double tail = car.spec.tail();
            scene.watch(car.point(tail - 7, 0, 2.4), car.point(tail, 0, 1.2));
            scene.context.waitTicks(3);
        }

        private void reverse(NightVehicle car) {
            scene.hold(VehicleKeys.BRAKE);
            scene.until(
                    "the vehicle rolls backward",
                    30,
                    client -> VehicleScene.vehicle(client.level, car.id).car().speed < -0.5);
            lookAtTheRear(car);
            double white = car.light().lamp("_lamps_reverse");
            scene.check(
                    white == (kind == VehicleKind.JEEP ? 1 : 0),
                    name + ": the reverse lamps have the strength " + white);
            scene.picture(car.file("rear_reverse"));
            scene.release(VehicleKeys.BRAKE);
            scene.until(
                    "the vehicle stands",
                    60,
                    client -> VehicleScene.vehicle(client.level, car.id).car().speed == 0);
        }

        /** The real key takes every light away and brings it back. */
        private void lightsKey(NightVehicle car) {
            scene.ownView(CameraType.FIRST_PERSON);
            scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
            NightRoads.awaitLights(scene, car.id, false);
            DrawnLight off = car.light();
            scene.check(
                    off.pool() == null
                            && off.shine() == null
                            && off.halos() == 0
                            && off.beamReach() == 0
                            && off.lamp("_lamps_") == 0,
                    name + ": a light is left after the lights key");
            scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
            NightRoads.awaitLights(scene, car.id, true);
            scene.check(car.light().pool() != null, name + ": the lights key brings no light back");
        }

        /** A block of the lit road keeps the outline that tells the player what he aims at. */
        void outline() {
            NightVehicle car = lit(NightRoads.FLAT_X);
            scene.getOut();
            VehicleGuest driver = scene.guest("Lamp" + name, car.point(0, 8, 0));
            scene.seat(car.id, 0, driver);
            NightRoads.awaitLights(scene, car.id, true);
            // The window has the size of the picture, else the HUD is drawn too large.
            scene.context
                    .getInput()
                    .resizeWindow(VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
            try (Restore _ = scene.withHud()) {
                double road = car.lampAhead() + 6;
                scene.stand(car.point(road, 3, 0), car.point(road, 0.4, 0));
                scene.until(
                        "the crosshair is on the road",
                        20,
                        client -> client.hitResult.getType() == HitResult.Type.BLOCK);
                car.checkSpot(car.light().requirePool(), road, 0, 0, "under the crosshair");
                var aimed =
                        scene.context.computeOnClient(client -> (BlockHitResult) client.hitResult);
                int outline =
                        changedPixels(
                                client -> client.hitResult = aimed,
                                client -> client.hitResult = null);
                // A pack blends each frame with the one before, so many other pixels change too.
                scene.check(
                        NightVehicle.hasPack() || outline >= 200,
                        name + ": the outline has " + outline + " pixels");
                int cracks =
                        changedPixels(
                                client -> crack(client, aimed.getBlockPos(), 6),
                                client -> crack(client, aimed.getBlockPos(), -1));
                scene.check(
                        NightVehicle.hasPack() || cracks >= 200,
                        name + ": the cracks have " + cracks + " pixels");
                scene.picture(car.file("outline"));
            } finally {
                scene.context.getInput().resizeWindow(854, 480);
            }
        }

        /** Cracks a block as another player who digs would, 0 to 9; below 0 it is whole again. */
        private static void crack(Minecraft client, BlockPos pos, int progress) {
            client.level.destroyBlockProgress(Integer.MAX_VALUE, pos, progress);
        }

        /** Returns how many pixels of this moment differ with a thing and without it. It stays. */
        private int changedPixels(Consumer<Minecraft> with, Consumer<Minecraft> without) {
            int[][] seen = new int[2][];
            List<CompletableFuture<Void>> open = new ArrayList<>();
            scene.context.runOnClient(client -> {
                with.accept(client);
                open.add(VehicleScene.shoot(client, 1, image -> seen[0] = image.getPixels()));
                without.accept(client);
                open.add(VehicleScene.shoot(client, 1, image -> seen[1] = image.getPixels()));
                with.accept(client);
            });
            scene.finish(open);
            int changed = 0;
            for (int i = 0; i < seen[0].length; i++) {
                changed += seen[0][i] == seen[1][i] ? 0 : 1;
            }
            return changed;
        }

        /** The sun throws the clearest shadows. The light of the lamps must not throw one. */
        void shadowAtNoon() {
            NightVehicle car = lit(NightRoads.FLAT_X);
            // Lights that the driver switches by hand stay on by day.
            scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
            NightRoads.awaitLights(scene, car.id, false);
            scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
            NightRoads.awaitLights(scene, car.id, true);
            scene.input.command("time set noon");
            try {
                scene.context.waitTicks(30);
                scene.check(car.light().pool() != null, name + " has no light on the road at noon");
                car.picture(car.point(3, 16, 14), car.point(3, 0, 0), "noon_shadow");
            } finally {
                scene.input.command("time set midnight");
            }
        }

        // ---- At speed ----

        /** Drives at top speed: 40 frames on the flat road, and 20 over the kerb. */
        void atSpeed(boolean realLight) {
            double topSpeed = kind == VehicleKind.JEEP ? 28 : 20;
            String row = realLight ? "real" : "soft";
            // Else the kerb shakes the camera, and with it the light on the views.
            try (Restore _ = scene.setting("headlight_real_light", realLight);
                    Restore _ = scene.setting("view_shake", false)) {
                NightVehicle car = lit(NightRoads.FLAT_X);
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
                rowOfViews(car, "speed_" + row, middle, flat);
                scene.frames(null, SPEED_VIEWS, FRAMES_PER_TICK, flat);
                checkSpeed(flat, name + " at speed, " + row);
                scene.check(
                        flat.frames == 2 * SPEED_VIEWS && flat.slowest > 0.95 * topSpeed,
                        name + ": " + flat.frames + " frames, the slowest with " + flat.slowest);
                if (realLight) {
                    double nose = car.spec.nose();
                    scene.until(
                            "the vehicle is at the kerb",
                            200,
                            client ->
                                    VehicleScene.vehicle(client.level, car.id).getZ() + nose
                                            > SPEED_KERB_Z - 3);
                    SpeedReading kerb = new SpeedReading(car.id, 1);
                    rowOfViews(car, "speed_kerb", middle, kerb);
                    checkSpeed(kerb, name + " at speed over the kerb");
                    scene.check(
                            kerb.climbed > 0.9,
                            name + " went up the kerb by " + kerb.climbed + " blocks only");
                }
            }
        }

        private void rowOfViews(NightVehicle car, String what, int[] middle, SpeedReading reading) {
            FrameSheet sheet = new FrameSheet(4, 640, 360);
            sheet.aim(middle[0], middle[1]);
            scene.frames(sheet, SPEED_VIEWS, FRAMES_PER_TICK, reading);
            sheet.save(car.file(what));
        }

        /**
         * Returns the pixel in the middle of the light on the road. The camera goes with the car.
         */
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
         * Returns the left, right, upper and lower end of the bright part of the light, in pixels
         * of a picture.
         */
        private static int[] lightOnScreen(
                Minecraft client, NightVehicle car, VehicleEntity vehicle) {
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
    }
}
