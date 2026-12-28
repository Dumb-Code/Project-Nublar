package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.END_OF_TICK;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Scene 4, part 1 (F4.3): jumps, landings, slopes and uneven ground. The side edges of a ramp are
 * in {@link VehicleEdgeClientGameTest}.
 *
 * <p>In code: at top speed a Jeep and a truck fly off a ramp of two blocks. With the gas key held
 * the nose goes down in each tick from the fifth on, and they come down with no harm; with the
 * brake key held the nose stays up. In every flight the turn of the drawn nose changes by at most
 * 0.5 degrees from one tick to the next (F1.15). In both cases a ring of dust comes up at the
 * wheels, in the ticks in which the drawn wheels touch the ground and not before, the view shakes,
 * no spark flies and the speed stays. After a longer flight with the gas held, the Jeep from a ramp
 * of three blocks and the truck from a cliff of four, they land on the nose: sparks fly and half of
 * the speed is lost. With "view_shake" off the view stands still. Another player's Jeep shows the
 * same dust and sparks. On a slope of 1 in 2 the drawn body has the pitch of the slope within 3
 * ticks, and the camera of the driver and of a passenger stays at his seat. At a cliff a vehicle
 * stays level until it falls. A wheel on a slab stands higher than the others, and a block that is
 * dug away under a wheel of a parked Jeep tilts it.
 *
 * <p>Each file but one is a sheet of cells with a white gap between them. Where the camera stands
 * beside the vehicle the player's seat is empty, because the game never draws the tested player in
 * a view that is not his own. That is no fault. Where a vehicle is on the ground and near enough to
 * see its shadow, it is one round one, with no second, smaller one in it. Known from the model of
 * the Jeep, and no fault of a picture: its far aerial is a thin line that is broken.
 *
 * <ul>
 *   <li>{@code f43_jump_jeep}, {@code f43_jump_truck}: six cells.
 *       <ul>
 *         <li>Above left: the vehicle as it leaves a ramp, seen from its side. The front wheels are
 *             in the air, and the nose points up or straight ahead. The rear wheels can still be
 *             over the ramp or right at its edge.
 *         <li>Above middle: the same flight with the gas held, near its end. The nose points down.
 *         <li>Above right: a landing on the nose. Many short bright orange sparks fly away from
 *             under the vehicle.
 *         <li>Below left: from behind and above, 5 ticks after the rear wheels have come down from
 *             a jump with the brake held. The vehicle has rolled on and is farther up in the cell;
 *             the truck can be cut by its edge. Behind it on the stone lie two low rings of grey
 *             dust side by side, one where each rear wheel came down, wider than a wheel and open
 *             to all sides. More dust of the other wheels can lie ahead of them, and there is no
 *             spark.
 *         <li>Below middle: the vehicle in the middle of a long slope of slabs, from its side. The
 *             body lies along the slope: the line under its doors has the same tilt as the edge of
 *             the slope, and every wheel stands on the slope.
 *         <li>Below right: the nose of the vehicle is already over the edge of a wall of three
 *             blocks. It is level: the nose does not hang down.
 *       </ul>
 *   <li>{@code f43_jump_guest_landing}: a whole picture. Another player's Jeep has just come down
 *       on its nose in front of the camera, with sparks under it and grey dust at its wheels. Its
 *       driver sits in it, and it does not hang above its own dust.
 *   <li>{@code f43_jump_wheels}: two cells. Left: a parked Jeep with its front left wheel on a
 *       slab. That wheel stands higher than the other three, on the slab, and the other three stand
 *       on the ground. Right: a parked Jeep, whose front left wheel has sunk into a hole of one
 *       block. The body leans to that corner, and no other wheel hangs far above the ground.
 * </ul>
 */
public final class VehicleJumpClientGameTest implements FabricClientGameTest {
    private static final int GROUND = VehicleScene.GROUND_Y;
    private static final int RAMP_WEST = 40;

    /** The jump of the brief: with the gas held the nose comes down by less than 30 degrees. */
    private static final int LOW_RAMP = 2;

    /** From here the Jeep flies long enough to land on its nose. */
    private static final int HIGH_RAMP = 3;

    /** The truck is slower: only a deep fall puts it on its nose. */
    private static final int TRUCK_CLIFF = 4;

    private static final int RAMP_NORTH = -5;
    private static final int RAMP_SOUTH = 5;

    /** The brief asks for a flight of ten ticks; the Jeep has about 25 and the truck 18. */
    private static final int LEAST_FLIGHT = 10;

    /** In this tick of a flight its picture with the nose down is taken. The truck falls sooner. */
    private static final int JEEP_NOSE_DOWN = 20;

    private static final int TRUCK_NOSE_DOWN = 14;

    /** In the first ticks of a flight the drawn body still turns to the slope of the ramp. */
    private static final int TURNS_IN = 3;

    /**
     * A nose that comes up on a short ramp goes on with that turn in the first ticks of a flight.
     */
    private static final int RISES_ON = 4;

    /** The turn of the drawn nose changes by at most 0.5 degrees in a tick, and the rounding. */
    private static final double MOST_JERK = 0.51;

    private static final int FLIGHT_LIMIT_TICKS = 60;

    /** The dust waits for the drawn wheel, but for no more than 10 ticks. */
    private static final int LANDING_TICKS = 10;

    /**
     * The picture of the dust comes so many ticks after the rear wheels have thrown it up. Its ring
     * grows by 0.15 block in a tick, while its puffs fade and break up into specks. The product of
     * width and cover is largest at 4 to 7 ticks; at 5 the ring is 1.5 blocks wide, without the
     * width of its puffs, and the vehicle has rolled away from it.
     */
    private static final int RING_AGE = 5;

    private static final int LANDING_SPARK = 0xFFAC37;
    private static final int LEAST_SPARKS = 20;
    private static final int LEAST_DUST = 24;

    /**
     * A drawn wheel is down when it is no higher than this above the ground: from there on the game
     * lets the dust come, so that the last wheels of a tilted vehicle have some too.
     */
    private static final double DOWN = 0.6;

    /** The shake moves the camera by up to 0.1 block. */
    private static final double LEAST_SHAKE = 0.02;

    private static final double SLOPE_DEGREES = 26.565;
    private static final int SLOPE_LENGTH = 24;
    private static final double SLOPE_SPEED = 8;

    /** The eyes of a seated player are this far above his cushion, along his body. */
    private static final double EYE_UP = 1.02;

    private static final int CLIFF_HEIGHT = 3;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = VehicleRun.smallWindow(context)) {
            scene.floor(Blocks.STONE, -16, -32, 200, 32);
            Sheets sheets = new Sheets();
            Ramp.SLABS.build(scene, RAMP_WEST, LOW_RAMP, RAMP_WEST, RAMP_NORTH, RAMP_SOUTH);
            for (VehicleKind kind : VehicleKind.values()) {
                String word = VehicleRun.word(kind);
                JudgeSheet sheet = sheets.of.get(kind);
                part(scene, word + ": gas in the air", () -> aJumpWithGas(scene, kind, sheet));
                part(scene, word + ": brake in the air", () -> aJumpWithBrake(scene, kind, sheet));
            }
            clearField(scene);

            Ramp.SLABS.build(scene, RAMP_WEST, HIGH_RAMP, RAMP_WEST, RAMP_NORTH, RAMP_SOUTH);
            part(
                    scene,
                    "the jeep on its nose",
                    () ->
                            aLongJumpLandsOnTheNose(
                                    scene, VehicleKind.JEEP, onField(RAMP_WEST - 20, 0), sheets));
            part(scene, "another player's jump", () -> anotherPlayerLands(scene));
            clearField(scene);
            cliff(scene, TRUCK_CLIFF);
            part(
                    scene,
                    "the truck on its nose",
                    () ->
                            aLongJumpLandsOnTheNose(
                                    scene,
                                    VehicleKind.TRUCK,
                                    onField(RAMP_WEST - 8, 0).add(0, TRUCK_CLIFF, 0),
                                    sheets));
            clearField(scene);
            slopesAndEdges(scene, sheets);
            scene.part("the sheets", () -> sheets.save(scene));
            scene.report();
        }
    }

    /** The parts with every wheel on the ground. */
    private static void slopesAndEdges(VehicleScene scene, Sheets sheets) {
        Ramp.SLABS.build(
                scene, RAMP_WEST, SLOPE_LENGTH / 2, RAMP_WEST + 40, RAMP_NORTH, RAMP_SOUTH);
        for (VehicleKind kind : VehicleKind.values()) {
            part(
                    scene,
                    VehicleRun.word(kind) + ": a slope",
                    () -> aSlopeTiltsIt(scene, kind, sheets.of.get(kind)));
        }
        part(scene, "passengers on a slope", () -> aPassengerStaysAtHisSeat(scene));
        clearField(scene);

        cliff(scene, CLIFF_HEIGHT);
        for (VehicleKind kind : VehicleKind.values()) {
            part(
                    scene,
                    VehicleRun.word(kind) + ": a cliff",
                    () -> aCliffIsLevel(scene, kind, sheets.of.get(kind)));
        }
        clearField(scene);
        part(scene, "a slab", () -> aWheelOnASlabStandsHigher(scene, sheets.wheels));
        part(scene, "a hole", () -> aHoleUnderAWheelTiltsAParkedJeep(scene, sheets.wheels));
    }

    /** The pictures for the judges. */
    private static final class Sheets {
        private final Map<VehicleKind, JudgeSheet> of = new EnumMap<>(VehicleKind.class);
        private final JudgeSheet wheels =
                new JudgeSheet("f43_jump_wheels", 2, List.of("slab", "hole"));

        Sheets() {
            for (VehicleKind kind : VehicleKind.values()) {
                this.of.put(
                        kind,
                        new JudgeSheet(
                                "f43_jump_" + VehicleRun.word(kind),
                                3,
                                List.of("air", "nose", "sparks", "dust", "slope", "cliff")));
            }
        }

        void save(VehicleScene scene) {
            this.of.values().forEach(sheet -> sheet.save(scene));
            this.wheels.save(scene);
        }
    }

    /** Builds a wall with a level top, whose edge is behind the block {@link #RAMP_WEST}. */
    private static void cliff(VehicleScene scene, int height) {
        scene.box(
                Blocks.STONE.defaultBlockState(),
                RAMP_WEST - 20,
                GROUND,
                RAMP_NORTH,
                RAMP_WEST,
                GROUND + height - 1,
                RAMP_SOUTH);
    }

    private static void clearField(VehicleScene scene) {
        Ramp.clear(scene, RAMP_WEST - 20, RAMP_WEST + 41, RAMP_NORTH, RAMP_SOUTH, SLOPE_LENGTH / 2);
    }

    // ---- The jumps ----

    /** Drives at top speed with the gas held until the vehicle has left the ground. */
    private static VehicleRun takeOff(
            VehicleScene scene, VehicleKind kind, Vec3 start, String name) {
        double top = VehicleRun.topSpeed(kind);
        UUID id = parked(scene, kind, 1, start, EAST);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(id, top);
        VehicleRun run = new VehicleRun(scene, id, VehicleRun.word(kind) + " " + name);
        run.atMost(top);
        try {
            run.until("it leaves the ground", 40, now -> now.car().car().airTicks > 0);
        } catch (RuntimeException failure) {
            run.close();
            throw failure;
        }
        return run;
    }

    /** What the player sees of a flight, up to its landing. */
    private static final class Flight {
        private final VehicleRun run;
        private final Landing landing;
        private final double first;
        private double last;

        /** How far the drawn nose turned in the last tick; NaN before the second one. */
        private double turn = Double.NaN;

        private int ticks;
        private double speed;

        Flight(VehicleRun run, Landing landing) {
            this.run = run;
            this.landing = landing;
            this.first = run.scene.onClient(run.id, Flight::nose);
            this.last = this.first;
        }

        private static double nose(VehicleEntity car) {
            return VehicleProbe.stance(car, END_OF_TICK).groundPitch();
        }

        /** Looks at a tick in the air; returns true in the tick of the landing. */
        boolean look(VehicleRun.Moment now, boolean isGasHeld) {
            if (VehicleDrive.landing(now.car()) != VehicleStatePayload.NO_LANDING) {
                this.landing.look(now);
                return true;
            }
            this.landing.requireNoDustInTheAir(now);
            double pitch = nose(now.car());
            this.ticks = now.car().car().airTicks;
            this.run.check(
                    !isGasHeld || this.ticks <= RISES_ON || pitch < this.last + 0.1,
                    now.tick(),
                    "with the gas held the nose goes up from " + this.last + " to " + pitch);
            double change = pitch - this.last;
            this.run.check(
                    Double.isNaN(this.turn) || Math.abs(change - this.turn) <= MOST_JERK,
                    now.tick(),
                    "the drawn nose turned by " + this.turn + " degrees and then by " + change);
            this.turn = change;
            this.last = pitch;
            this.speed = now.car().car().speed;
            return false;
        }

        /** Requires the share of the speed that is left in the tick of the landing. */
        void requireSpeed(double least, double most) {
            double after = this.run.scene.onClient(this.run.id, car -> car.car().speed);
            this.run.check(
                    after > least * this.speed && after < most * this.speed,
                    "in the landing its speed went from " + this.speed + " to " + after);
        }
    }

    private static void aJumpWithGas(VehicleScene scene, VehicleKind kind, JudgeSheet sheet) {
        Vec3 start = onField(RAMP_WEST - 20, 0);
        try (VehicleRun run = takeOff(scene, kind, start, "that jumps with the gas held")) {
            Landing landing = new Landing(run, null, false);
            Flight flight = new Flight(run, landing);
            int noseDown = kind == VehicleKind.JEEP ? JEEP_NOSE_DOWN : TRUCK_NOSE_DOWN;
            run.until(
                    "it lands",
                    FLIGHT_LIMIT_TICKS,
                    now -> {
                        int ticks = now.car().car().airTicks;
                        if (ticks == TURNS_IN || ticks == noseDown) {
                            photograph(run, now, sheet.cell(ticks == TURNS_IN ? "air" : "nose"));
                        }
                        return flight.look(now, true);
                    });
            run.check(flight.ticks >= LEAST_FLIGHT, "it flew for only " + flight.ticks + " ticks");
            run.check(
                    flight.last < -10 && flight.last < flight.first - 15,
                    "the drawn nose went from " + flight.first + " to " + flight.last);
            // Below 30 degrees it is a good landing.
            flight.requireSpeed(0.9, 1.05);
            run.ticks(LANDING_TICKS, landing::look);
            landing.requireGood();
        }
    }

    /** The brake key lifts the nose against its own weight. */
    private static void aJumpWithBrake(VehicleScene scene, VehicleKind kind, JudgeSheet sheet) {
        Vec3 start = onField(RAMP_WEST - 20, 0);
        try (VehicleRun run = takeOff(scene, kind, start, "that jumps and brakes in the air")) {
            scene.release(VehicleKeys.GAS);
            scene.hold(VehicleKeys.BRAKE);
            Landing landing = new Landing(run, sheet.cell("dust"), false);
            Flight flight = new Flight(run, landing);
            run.until("it lands", FLIGHT_LIMIT_TICKS, now -> flight.look(now, false));
            run.check(
                    flight.last > flight.first - 15,
                    "with the brake held the drawn nose went from "
                            + flight.first
                            + " to "
                            + flight.last);
            flight.requireSpeed(0.9, 1.05);
            // A braking tyre would smoke too.
            scene.release(VehicleKeys.BRAKE);
            run.ticks(LANDING_TICKS, landing::look);
            landing.awaitPicture();
            landing.requireGood();
        }
    }

    private static void aLongJumpLandsOnTheNose(
            VehicleScene scene, VehicleKind kind, Vec3 start, Sheets sheets) {
        try (VehicleRun run = takeOff(scene, kind, start, "that flies far with the gas held")) {
            Landing landing = new Landing(run, sheets.of.get(kind).cell("sparks"), true);
            Flight flight = new Flight(run, landing);
            run.until("it lands", FLIGHT_LIMIT_TICKS, now -> flight.look(now, true));
            run.check(flight.last < -30, "the drawn nose is at only " + flight.last + " degrees");
            flight.requireSpeed(0.4, 0.6);
            run.ticks(LANDING_TICKS, landing::look);
            landing.requireDust();
            landing.requireShake();
            landing.requireSparks();
        }
    }

    /** Takes a picture of a flight from the side, with the ground in it. */
    private static void photograph(
            VehicleRun run, VehicleRun.Moment now, Consumer<NativeImage> cell) {
        VehicleSpec spec = now.car().spec();
        double middle = (spec.nose() + spec.tail()) / 2;
        double away = now.car().kind() == VehicleKind.JEEP ? 10 : 15;
        Vec3 eye = VehicleRun.beside(now.car(), middle, -away, 0);
        run.pictureFrom(
                now.client(),
                cell,
                new Vec3(eye.x, GROUND + 2.5, eye.z),
                VehicleRun.beside(now.car(), middle, 0, 0));
    }

    /** Looks from behind and above at the place where the rear wheels have come down. */
    private static void photographRings(
            VehicleRun run, VehicleRun.Moment now, Vec3 rings, Consumer<NativeImage> cell) {
        // The vehicle drives to higher x, so it is ahead of its dust and hides none of it.
        run.pictureFrom(now.client(), cell, rings.add(-6, 5.5, 3.5), rings.add(2.5, 0.8, 0));
    }

    private static void anotherPlayerLands(VehicleScene scene) {
        VehicleGuest driver = VehicleRun.guest(scene, "Jumper", onField(0, 20));
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(RAMP_WEST - 20, 0), EAST, 1);
        scene.seat(id, 0, driver);
        // From the higher ramp it comes down about 54 blocks behind it. The start must be less than
        // 80 blocks away, or the client does not have the jeep.
        scene.stand(onField(RAMP_WEST + 52, 13), onField(RAMP_WEST + 55, 0));
        scene.settle();
        double top = VehicleRun.topSpeed(VehicleKind.JEEP);
        scene.guestKeys(id, CarInput.GAS);
        scene.rollAt(id, top);
        try (VehicleRun run = new VehicleRun(scene, id, "another player's jeep that jumps")) {
            run.atMost(top);
            run.until("it is in the air", 50, now -> now.car().flag(CarModel.AIR));
            Landing landing = new Landing(run, null, true);
            int flight =
                    run.until(
                            "it lands",
                            FLIGHT_LIMIT_TICKS + LANDING_TICKS,
                            now -> {
                                landing.look(now);
                                return landing.dust > 0;
                            });
            run.check(flight >= LEAST_FLIGHT, "its dust came up after " + flight + " ticks");
            run.ticks(
                    1,
                    now -> {
                        landing.look(now);
                        run.picture(now.client(), "f43_jump_guest_landing");
                    });
            run.ticks(LANDING_TICKS, now -> landing.look(now));
            landing.requireDust();
            landing.requireSparks();
        }
        scene.guestKeys(id, 0);
        scene.discard(id);
        scene.sendHome(driver);
    }

    /** Looks at the dust, the sparks and the shake of a landing. */
    private static final class Landing {
        private final VehicleRun run;

        /** Takes the picture of the landing, or null for none. */
        private final @Nullable Consumer<NativeImage> cell;

        /** The picture is one of the sparks, right after the first dust, and else of the dust. */
        private final boolean fromBeside;

        /** The middle of the rear wheels when they threw up their dust, or null before that. */
        private @Nullable Vec3 rings;

        private int ringAge;
        private int dust;
        private int sparks;
        private double shake;
        private boolean isShown;

        Landing(VehicleRun run, @Nullable Consumer<NativeImage> cell, boolean fromBeside) {
            this.run = run;
            this.cell = cell;
            this.fromBeside = fromBeside;
        }

        void look(VehicleRun.Moment now) {
            if (this.cell != null && this.fromBeside && this.dust > 0 && !this.isShown) {
                this.isShown = true;
                photograph(this.run, now, this.cell);
            }
            this.ringAge += this.rings == null ? 0 : 1;
            for (SingleQuadParticle puff : dustOf(now)) {
                this.dust++;
                int wheel = requireAtALowWheel(now, puff);
                int axles = now.car().spec().wheelCount() / 2;
                if (this.rings == null && wheel % axles == axles - 1) {
                    this.rings =
                            VehicleRun.contact(now.car(), axles - 1, END_OF_TICK)
                                    .lerp(
                                            VehicleRun.contact(
                                                    now.car(), 2 * axles - 1, END_OF_TICK),
                                            0.5);
                }
            }
            if (this.cell != null && !this.fromBeside && this.ringAge == RING_AGE) {
                this.isShown = true;
                photographRings(this.run, now, this.rings, this.cell);
            }
            for (SingleQuadParticle spark : DrawnPuff.born(now.client(), DrawnPuff.SPARK)) {
                DrawnPuff drawn = DrawnPuff.at(now.client(), spark, END_OF_TICK);
                this.sparks += drawn != null && drawn.rgb() == LANDING_SPARK ? 1 : 0;
            }
            this.shake = Math.max(this.shake, shakeOf(now));
        }

        /** Goes on until the picture is taken, if the rear wheels came down late. */
        void awaitPicture() {
            if (!this.isShown) {
                this.run.until(
                        "the dust of its rear wheels is shown",
                        LANDING_TICKS + RING_AGE,
                        now -> {
                            look(now);
                            return this.isShown;
                        });
            }
        }

        void requireNoDustInTheAir(VehicleRun.Moment now) {
            int puffs = dustOf(now).size();
            this.run.check(puffs == 0, now.tick(), puffs + " puffs of its tyres in the air");
        }

        private static List<SingleQuadParticle> dustOf(VehicleRun.Moment now) {
            List<SingleQuadParticle> exhaust = DrawnPuff.fromExhaust(now);
            return DrawnPuff.born(now.client(), DrawnPuff.SMOKE).stream()
                    .filter(puff -> !exhaust.contains(puff))
                    .toList();
        }

        /** Requires a new puff at a wheel that is down, and returns the index of the wheel. */
        private int requireAtALowWheel(VehicleRun.Moment now, SingleQuadParticle puff) {
            DrawnPuff drawn = DrawnPuff.at(now.client(), puff, END_OF_TICK);
            require(drawn != null, "New dust never shows");
            double nearest = Double.POSITIVE_INFINITY;
            double height = 0;
            int at = 0;
            for (int wheel = 0; wheel < now.car().spec().wheelCount(); wheel++) {
                Vec3 low = VehicleRun.contact(now.car(), wheel, END_OF_TICK);
                Vec3 way = drawn.place().subtract(low);
                if (way.horizontalDistance() < nearest) {
                    nearest = way.horizontalDistance();
                    height = low.y - GROUND;
                    at = wheel;
                }
            }
            this.run.check(
                    nearest < 0.8 && drawn.place().y < GROUND + 0.6,
                    now.tick(),
                    "dust begins " + nearest + " from a wheel, at " + drawn.place());
            this.run.check(
                    height < DOWN,
                    now.tick(),
                    "dust begins under a wheel that is drawn " + height + " above the ground");
            return at;
        }

        /** Returns how far the setting "view_shake" moves the camera in the running tick. */
        private double shakeOf(VehicleRun.Moment now) {
            double most = 0;
            for (float partialTick : new float[] {0.25F, 0.5F, 0.75F, 1}) {
                Vec3 shaken = VehicleRun.view(now.client(), partialTick).place();
                try (Restore _ = this.run.scene.setting("view_shake", false)) {
                    Vec3 still = VehicleRun.view(now.client(), partialTick).place();
                    most = Math.max(most, shaken.distanceTo(still));
                }
            }
            return most;
        }

        void requireDust() {
            this.run.check(
                    this.dust >= LEAST_DUST, "it landed with " + this.dust + " puffs of dust");
        }

        /** Dust and a shake, but no harm. */
        void requireGood() {
            requireDust();
            requireShake();
            this.run.check(this.sparks == 0, "a good landing made " + this.sparks + " sparks");
        }

        void requireSparks() {
            this.run.check(
                    this.sparks >= LEAST_SPARKS,
                    "it landed on its nose with " + this.sparks + " sparks");
        }

        void requireShake() {
            this.run.check(
                    this.shake >= LEAST_SHAKE && this.shake <= 0.11,
                    "the landing shakes the view by " + this.shake + " blocks");
        }
    }

    // ---- The slope ----

    private static void aSlopeTiltsIt(VehicleScene scene, VehicleKind kind, JudgeSheet sheet) {
        try (Restore _ = scene.setting("driver_hands", false)) {
            UUID id = parked(scene, kind, RAMP_WEST - 6, 0);
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(id, SLOPE_SPEED);
            String word = VehicleRun.word(kind);
            try (VehicleRun run = new VehicleRun(scene, id, word + " on a slope of 1 in 2")) {
                run.atMost(SLOPE_SPEED);
                Slope slope = new Slope(run, 0, sheet.cell("slope"));
                run.until("it is at the top", 140, slope::look);
                slope.requireSeen();
            }
        }
    }

    /** With a guest at the wheel, on each of the other three seats of the Jeep. */
    private static void aPassengerStaysAtHisSeat(VehicleScene scene) {
        VehicleGuest driver = VehicleRun.guest(scene, "Climber", onField(0, 20));
        for (int seat = 1; seat <= 3; seat++) {
            UUID id =
                    VehicleRun.placed(scene, VehicleKind.JEEP, onField(RAMP_WEST - 6, 0), EAST, 1);
            scene.seat(id, 0, driver);
            scene.seat(id, seat);
            scene.turnView(EAST, 0);
            scene.settle();
            scene.guestKeys(id, CarInput.GAS);
            scene.rollAt(id, SLOPE_SPEED);
            try (VehicleRun run = new VehicleRun(scene, id, "a passenger on seat " + seat)) {
                run.atMost(SLOPE_SPEED);
                Slope slope = new Slope(run, seat, null);
                run.until("it is at the top", 140, slope::look);
                slope.requireSeen();
            }
            scene.guestKeys(id, 0);
            VehicleRun.leave(scene, id);
        }
        scene.sendHome(driver);
    }

    /** Looks at the body and the camera while every wheel is on the slope. */
    private static final class Slope {
        private final VehicleRun run;
        private final int seat;
        private final @Nullable Consumer<NativeImage> cell;
        private int ticks;
        private double farthest;

        Slope(VehicleRun run, int seat, @Nullable Consumer<NativeImage> cell) {
            this.run = run;
            this.seat = seat;
            this.cell = cell;
        }

        /** Looks at one tick and returns whether the front wheels are at the top. */
        boolean look(VehicleRun.Moment now) {
            VehicleSpec spec = now.car().spec();
            double front = now.car().getX() + spec.wheelForward()[0];
            double rear = now.car().getX() + spec.wheelForward()[spec.wheelCount() - 1];
            requireAtTheSeat(now);
            if (front > RAMP_WEST + SLOPE_LENGTH - 1) {
                return true;
            }
            if (rear < RAMP_WEST) {
                return false;
            }
            this.ticks++;
            if (this.ticks > 3) {
                for (float partialTick : new float[] {0.33F, 0.67F, 1}) {
                    double pitch = VehicleProbe.stance(now.car(), partialTick).bodyPitch();
                    this.run.check(
                            Math.abs(pitch - SLOPE_DEGREES) <= 3,
                            now.tick(),
                            "on the slope for " + this.ticks + " ticks, its pitch is " + pitch);
                }
            }
            if (this.ticks == 8 && this.cell != null) {
                photographSlope(now);
            }
            return false;
        }

        private void photographSlope(VehicleRun.Moment now) {
            VehicleSpec spec = now.car().spec();
            double middle = (spec.nose() + spec.tail()) / 2;
            double away = now.car().kind() == VehicleKind.JEEP ? 9 : 14;
            this.run.pictureFrom(
                    now.client(),
                    this.cell,
                    VehicleRun.beside(now.car(), middle, -away, 1.5),
                    VehicleRun.drawn(now.car(), new VehicleSpec.Point(middle, 0, 1), END_OF_TICK));
        }

        /** The rider moves with the body, on the ground before the slope, too. */
        private void requireAtTheSeat(VehicleRun.Moment now) {
            VehicleSpec spec = now.car().spec();
            VehicleSpec.Point seatPoint = spec.seats().get(this.seat);
            VehicleSpec.Point eyes =
                    new VehicleSpec.Point(
                            seatPoint.forward(),
                            seatPoint.left(),
                            spec.seatUp(this.seat, now.car().variation()) + EYE_UP);
            for (float partialTick : new float[] {0.5F, 1}) {
                Vec3 eye = VehicleRun.drawn(now.car(), eyes, partialTick);
                double off = VehicleRun.view(now.client(), partialTick).place().distanceTo(eye);
                this.farthest = Math.max(this.farthest, off);
                this.run.check(
                        off <= 0.2, now.tick(), "his eyes are " + off + " blocks from his seat");
            }
        }

        void requireSeen() {
            this.run.check(this.ticks >= 13, "it was on the slope for " + this.ticks + " ticks");
        }
    }

    // ---- The cliff ----

    private static void aCliffIsLevel(VehicleScene scene, VehicleKind kind, JudgeSheet sheet) {
        String word = VehicleRun.word(kind);
        Vec3 start = onField(RAMP_WEST - 8, 0).add(0, CLIFF_HEIGHT, 0);
        UUID id = parked(scene, kind, 1, start, EAST);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(id, 6);
        try (VehicleRun run = new VehicleRun(scene, id, word + " at a cliff")) {
            run.atMost(6);
            int[] over = {0};
            run.until(
                    "it falls",
                    120,
                    now -> {
                        if (now.car().car().airTicks > 0) {
                            return true;
                        }
                        double nose = now.car().getX() + now.car().spec().nose();
                        if (nose > RAMP_WEST + 1) {
                            over[0]++;
                            VehicleProbe.Stance stance =
                                    VehicleProbe.stance(now.car(), END_OF_TICK);
                            run.check(
                                    Math.abs(stance.groundPitch()) < 1
                                            && Math.abs(stance.bodyRoll()) < 1,
                                    now.tick(),
                                    "its nose is over the edge, and it is tilted to "
                                            + stance.groundPitch());
                            if (over[0] == 3) {
                                photographCliff(run, now, sheet.cell("cliff"));
                            }
                        }
                        return false;
                    });
            run.check(over[0] >= 3, "its nose was over the edge for only " + over[0] + " ticks");
            run.until(
                    "it is down",
                    FLIGHT_LIMIT_TICKS,
                    now -> now.car().car().airTicks == 0 && now.car().getY() < GROUND + 0.1);
        }
    }

    private static void photographCliff(
            VehicleRun run, VehicleRun.Moment now, Consumer<NativeImage> cell) {
        run.pictureFrom(
                now.client(),
                cell,
                new Vec3(RAMP_WEST + 6, GROUND + 4, 14),
                new Vec3(RAMP_WEST - 1, GROUND + CLIFF_HEIGHT, 0));
    }

    // ---- Single wheels ----

    /** Returns the block that the front left wheel of the parked Jeep stands in. */
    private static BlockPos frontLeft(VehicleScene scene, UUID id) {
        return scene.onClient(
                id, car -> BlockPos.containing(VehicleRun.contact(car, 0, END_OF_TICK)));
    }

    private static void aWheelOnASlabStandsHigher(VehicleScene scene, JudgeSheet sheet) {
        // The ground under a wheel goes evenly from the middle of a block to the next one, so only
        // in the middle of the slab the wheel has its height.
        UUID id = parked(scene, VehicleKind.JEEP, 0.31, 0.08);
        BlockPos under = frontLeft(scene, id).atY(GROUND);
        set(scene, under, Blocks.STONE_SLAB);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep with a wheel on a slab")) {
            run.ticks(50, now -> {});
            run.ticks(
                    1,
                    now -> {
                        for (int wheel = 0; wheel < 4; wheel++) {
                            double up =
                                    VehicleRun.contact(now.car(), wheel, END_OF_TICK).y - GROUND;
                            double wanted = wheel == 0 ? 0.5 : 0;
                            run.check(
                                    Math.abs(up - wanted) < 0.1,
                                    "wheel " + wheel + " stands at " + up + ", not at " + wanted);
                        }
                        photographWheel(run, now, sheet.cell("slab"));
                    });
        } finally {
            set(scene, under, Blocks.AIR);
        }
    }

    private static void aHoleUnderAWheelTiltsAParkedJeep(VehicleScene scene, JudgeSheet sheet) {
        UUID id = parked(scene, VehicleKind.JEEP, 0, 0);
        BlockPos under = frontLeft(scene, id).atY(GROUND - 1);
        try (VehicleRun run = new VehicleRun(scene, id, "a parked jeep over a new hole")) {
            run.ticks(
                    5,
                    now -> {
                        VehicleProbe.Stance stance = VehicleProbe.stance(now.car(), END_OF_TICK);
                        run.check(
                                Math.abs(stance.groundPitch()) < 0.1
                                        && Math.abs(stance.bodyRoll()) < 0.3,
                                now.tick(),
                                "on flat ground it is tilted");
                    });
            set(scene, under, Blocks.AIR);
            int ticks =
                    run.until(
                            "the hole tilts it",
                            40,
                            now -> {
                                VehicleProbe.Stance stance =
                                        VehicleProbe.stance(now.car(), END_OF_TICK);
                                // The nose and the left side go down.
                                return stance.groundPitch() < -1 && stance.bodyRoll() > 1;
                            });
            // It looks at the ground under it once a second, and then it turns.
            run.check(ticks <= 23, "the hole tilts it only after " + ticks + " ticks");
            // One more look at the ground, and the slow turn after it.
            run.ticks(45, now -> {});
            run.ticks(
                    1,
                    now -> {
                        double up = VehicleRun.contact(now.car(), 0, END_OF_TICK).y - GROUND;
                        run.check(up < -0.3, "the wheel over the hole is at " + up);
                        photographWheel(run, now, sheet.cell("hole"));
                    });
        } finally {
            set(scene, under, Blocks.STONE);
        }
    }

    private static void set(VehicleScene scene, BlockPos pos, Block block) {
        scene.change(level -> level.setBlockAndUpdate(pos, block.defaultBlockState()));
    }

    private static void photographWheel(
            VehicleRun run, VehicleRun.Moment now, Consumer<NativeImage> cell) {
        VehicleEntity car = now.car();
        run.pictureFrom(
                now.client(),
                cell,
                VehicleRun.beside(car, 6, 5, 2.2),
                VehicleRun.beside(car, 0.5, 0, 0.5));
    }
}
