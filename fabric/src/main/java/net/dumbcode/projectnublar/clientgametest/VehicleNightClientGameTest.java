package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.client.renderer.IrisHook;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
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
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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
 * purple tint, a lit patch where no lamp shines, or one block that is far too bright.
 *
 * <p>Known and right wherever both lights are on: the game's own light shows through the soft one
 * as pale soft patches beside it and as lighter and darker bands along its middle. The two beams in
 * the air show as thin faint lines over the road, and against the sky past the edge of a hill.
 *
 * <p><b>Light on the road.</b> {@code _above} looks down from behind the vehicle. {@code _driver}
 * looks from the driver's seat over the steering wheel and through the windscreen: the light on the
 * road is whole behind the glass and beside the wipers. The hood, the pillars and the dashboard
 * hide a part of the road.
 *
 * <ul>
 *   <li>{@code f43_night_jeep_flat_above}, {@code _flat_driver}: on the flat dark road one warm,
 *       soft patch of light ahead of the vehicle, bright near the lamps, fading out softly to its
 *       far end and to both sides. A pig stands on the light, a little to the left. It is a little
 *       lighter than in {@code _soft_only}.
 *   <li>{@code f43_night_jeep_uneven_above}, {@code _uneven_driver}: across the road lie, from near
 *       to far, a row of brown path blocks, a row of slabs, a row of stairs, and from there on it
 *       is one block higher. The same light lies on the top of each, with no gap of more than the
 *       front of the step. Before the stairs, on the left, stands one fence post: the light lies
 *       round its foot. On the right lies a thin layer of snow, lit as the road where it is in the
 *       light. The driver may not see the path blocks, the post and the snow.
 *   <li>{@code f43_night_jeep_climb_above}, {@code _climb_driver}: the vehicle stands on a climb of
 *       slabs, nose up; the picture from above may not show it. The light runs up the climb ahead
 *       of it, on the slabs. The driver looks 10 degrees up at the fronts of the steps. The light
 *       lies on their tops, so he sees only a dim band or faint streaks: that is right.
 *   <li>{@code f43_night_jeep_hill_top_above}: the vehicle stands on the last blocks of the climb,
 *       nose up; the picture may not show it. The light lies on the level top of the hill ahead.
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
 *   <li>{@code f43_night_jeep_front}: from ahead and to the side. The headlight faces are small
 *       bright rectangles, and a faint warm beam hangs in the air ahead of each. The tow hook of
 *       the truck covers most of the lamp that is farther away.
 *   <li>{@code f43_night_jeep_rear}, {@code _corner}, {@code _side}: two views side by side from
 *       behind, from 45 degrees and from the side. In the left one the lights are on: the rear
 *       lamps glow red (Jeep 2, truck 4), each with a soft round red halo that is full from behind,
 *       a little weaker at 45 degrees and almost gone from the side. A faint red shine lies on the
 *       road behind the vehicle. In the right one the driver also brakes: lamps, halos and shine
 *       are clearly stronger, and the shine reaches farther back. No halo is cut by a straight edge
 *       of the body, and the shine has no hole. At 45 degrees the spare wheel hides the right lamp
 *       of the Jeep.
 *   <li>{@code f43_night_jeep_rear_no_glow}: the setting for the glow is off. The lamp faces are
 *       still red, with no halo and no shine on the road.
 *   <li>{@code f43_night_jeep_look_back}: the driver brakes and looks back over the tail at the
 *       dark road. A red shine lies on the road at the lower edge of the picture. No red spot fills
 *       the picture.
 *   <li>{@code f43_night_jeep_rear_reverse}: in reverse the Jeep shows white lamps at its rear; the
 *       truck has none.
 * </ul>
 *
 * <p><b>At speed.</b> Each of {@code f43_night_jeep_speed_soft}, {@code _speed_soft_kerb}, {@code
 * _speed_both} and {@code _speed_both_kerb} is one sheet of 20 views in a row, 60 in a second, four
 * in each line, from the left to the right. They look at the lit road from behind and to the side
 * of the vehicle at its top speed (Jeep 28, truck 20 blocks per second), on the flat road and over
 * a kerb of one block.
 *
 * <ul>
 *   <li>With {@code _soft} the soft light is alone. From one view to the next it keeps its shape,
 *       its place ahead of the vehicle and its brightness; over the kerb it only bends with the
 *       step. A fault: it jumps, pulses, flickers, swims over the road or lags behind.
 *   <li>With {@code _both} the game's own light is on too. It moves on in jumps of 2 blocks, so its
 *       pale bands and patches slide back a little and jump on every few views. A fault: the whole
 *       light goes out, blinks or leaves its place ahead of the vehicle, or the body of the vehicle
 *       gets lighter or darker from any view to the next.
 * </ul>
 *
 * <p><b>From the driver's seat.</b> {@link NightDriverView} draws the same drive as the driver sees
 * it, over his hands and the dashboard: {@code f43_night_jeep_driver_real_light_on}, {@code
 * _driver_real_light_on_rule_off} and {@code _driver_real_light_off}, each 20 views, and for the
 * Jeep {@code _driver_convoy} behind another Jeep with its lights off, {@code _driver_three_lit}
 * behind a third Jeep that has its lights on and no real light, and both with {@code
 * _real_light_off}. {@code _driver_patches}, {@code _driver_convoy_patches} and {@code
 * _driver_three_lit_patches} mark the places on the own vehicle and on the road that the code
 * measures in pink. A fault in every one but {@code _rule_off}: the hood, the dashboard, the hands,
 * the Jeep ahead or its driver gets lighter or darker from any view to the next. {@code _rule_off}
 * shows the flicker that the rule takes away.
 *
 * <p>{@link NightTwoVehicles} takes no picture. It logs what the lights key of one Jeep changes on
 * another one.
 *
 * <p><b>With a shader pack.</b> {@code NUBLAR_IRIS_DIR} runs this scene with Iris, as {@link
 * DinosaurRecolourIrisClientGameTest} says. The light on the road is then about as strong against
 * its road as in the plain game: its edges are soft and the stone shows through it. That run takes
 * only the pictures that a pack can change, and one more, {@code f43_night_jeep_noon_shadow}: the
 * vehicle at noon from the side and above, with its lights on by hand. Only the vehicle throws a
 * shadow. A fault: a dark or coloured plate on the road ahead of it, behind it or at its lamps.
 *
 * <p>The code checks the lamps, the place and the strength of the soft light, in every view at
 * speed too, the halos and the beam. {@link EmptyRoad} checks that no light is left on the road.
 */
public final class VehicleNightClientGameTest implements FabricClientGameTest {
    /** Iris compiles the pack when the world first draws: up to a minute. */
    private static final int PACK_LOAD_TICKS = 1200;

    /** The light of a vehicle here goes over the ends of the sections at z 48 and 64. */
    private static final int[] FLASHES_AT_Z = {42, 58};

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = scene.setting("headlight_real_light", true);
                Restore _ = scene.setting("headlight_soft_light", true)) {
            scene.stand(
                    new Vec3(-8, VehicleScene.GROUND_Y, 0), new Vec3(0, VehicleScene.GROUND_Y, 0));
            NightRoads.flat(scene);
            NightRoads.uneven(scene);
            NightRoads.climb(scene);
            NightSpeed.kerb(scene);
            scene.input.command("time set midnight");
            if (NightVehicle.hasPack()) {
                awaitPack(context);
                withPack(scene);
            } else {
                plain(scene);
            }
            scene.report();
        }
    }

    private static void plain(VehicleScene scene) {
        // It looks at the road before the first vehicle comes.
        EmptyRoad road = new EmptyRoad(scene);
        // Flicker can harm a player, so its result comes before all others.
        for (VehicleKind kind : VehicleKind.values()) {
            NightDriverView view = new NightDriverView(scene, kind);
            NightRoads.part(scene, NightVehicle.name(kind) + ": the driver's view", view::sheets);
        }
        NightDriverView jeepView = new NightDriverView(scene, VehicleKind.JEEP);
        NightRoads.part(scene, "jeep: behind a dark one", jeepView::behindADarkJeep);
        NightRoads.part(scene, "jeep: behind a third lit one", jeepView::behindAThirdLitJeep);
        NightRoads.part(scene, "two Jeeps", new NightTwoVehicles(scene)::run);
        for (VehicleKind kind : VehicleKind.values()) {
            Looks looks = new Looks(scene, kind);
            looks.part("the flat road", looks::flatRoad);
            looks.part("the uneven road", looks::unevenRoad);
            looks.part("the kerb", looks::overTheKerb);
            looks.part("the climb", looks::climb);
            looks.part("the top of the hill", looks::hillTop);
            looks.part("the lamps", looks::lamps);
            looks.part("the outline", looks::outline);
            NightSpeed speed = new NightSpeed(scene, kind);
            looks.part("at speed", () -> speed.drive(true));
            looks.part("at speed with the soft light alone", () -> speed.drive(false));
            looks.part("the road after the drives", () -> road.check(looks.name + "_drives"));
        }
        for (int z : FLASHES_AT_Z) {
            NightRoads.part(scene, "flashes of light at " + z, () -> road.flash(z));
        }
        Looks jeep = new Looks(scene, VehicleKind.JEEP);
        jeep.part("the light from far away", jeep::fromFar);
        jeep.part("water and smoke", jeep::behindWaterAndSmoke);
    }

    /** With a pack each picture takes half a minute, so here are only those that it can change. */
    private static void withPack(VehicleScene scene) {
        for (VehicleKind kind : VehicleKind.values()) {
            Looks looks = new Looks(scene, kind);
            looks.part("the flat road", looks::flatRoad);
            looks.part("the uneven road", looks::unevenRoad);
            looks.part("the lamps", looks::lamps);
            looks.part("the shadow at noon", looks::shadowAtNoon);
        }
    }

    /** Else the first pictures could show the plain game, and pass. */
    private static void awaitPack(ClientGameTestContext context) {
        context.waitFor(client -> IrisHook.isShaderPackInUse(), PACK_LOAD_TICKS);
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
            if (!NightVehicle.hasPack()) {
                realLightOnly(car);
            }
            try (Restore _ = scene.setting("headlight_real_light", false)) {
                scene.context.waitTicks(10);
                car.checkedPool("no real light");
                car.pictureFromAbove("soft_only_above", 0);
                if (!NightVehicle.hasPack()) {
                    car.pictureFromDriver("soft_only_driver", 5);
                }
            }
        }

        private void realLightOnly(NightVehicle car) {
            try (Restore _ = scene.setting("headlight_soft_light", false)) {
                scene.context.waitTicks(10);
                scene.check(car.light().pool() == null, name + ": the switch leaves soft light");
                car.pictureFromAbove("real_only_above", 0);
                car.pictureFromDriver("real_only_driver", 5);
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
            if (!NightVehicle.hasPack()) {
                car.pictureFromDriver("uneven_driver", 5);
            }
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
            if (!NightVehicle.hasPack()) {
                lookBack(car);
            }
            scene.release(VehicleKeys.HANDBRAKE);
            compare(lights, braking);
            sheets.get(0).save(car.file("side"));
            sheets.get(1).save(car.file("rear"));
            if (!NightVehicle.hasPack()) {
                sheets.get(2).save(car.file("corner"));
                noGlow(car);
                reverse(car);
                lightsKey(car);
            }
        }

        /** What the rear lamps look like from straight behind. */
        private record Rear(double lamp, int halos, double halo, double shine) {}

        /**
         * Puts a view on each sheet: from the side, from behind and, with no pack, from 45 degrees.
         */
        private Rear rear(NightVehicle car, List<FrameSheet> sheets) {
            double tail = car.spec.tail();
            Vec3 lamps = car.point(tail, 0, 1.2);
            Vec3[] eyes = {
                car.point(tail + 0.5, 8, 1.9),
                car.point(tail - 7, 0, 2.4),
                car.point(tail - 5, 5, 2.4)
            };
            Vec3[] targets = {car.point(tail - 0.5, 0, 1), lamps, lamps};
            int views = NightVehicle.hasPack() ? 2 : eyes.length;
            for (int view = 0; view < views; view++) {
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
            NightVehicle car = NightVehicle.lit(scene, kind, NightRoads.FLAT_X, NightRoads.START_Z);
            scene.getOut();
            VehicleGuest driver = scene.guest("Lamp" + name, car.point(0, 8, 0));
            scene.seat(car.id, 0, driver);
            NightRoads.awaitLights(scene, car.id, true);
            // He has just been in the car, and the game still tells him how to get out.
            scene.context.runOnClient(
                    client -> client.gui.hud.setOverlayMessage(Component.empty(), false));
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
                scene.check(outline >= 200, name + ": the outline has " + outline + " pixels");
                int cracks =
                        changedPixels(
                                client -> crack(client, aimed.getBlockPos(), 6),
                                client -> crack(client, aimed.getBlockPos(), -1));
                scene.check(cracks >= 200, name + ": the cracks have " + cracks + " pixels");
                scene.picture(car.file("outline"));
                // Else they are on the road in the next pictures.
                scene.context.runOnClient(client -> crack(client, aimed.getBlockPos(), -1));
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
    }
}
