package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.client.vehicle.VehicleClientState;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.VehicleProbe.Puff;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Scene 2, part 4 (F4.3): the slipstream with the player's three switches, how far a boost opens
 * the view, and the live sounds of a vehicle. How a sound sounds is for a person to judge.
 *
 * <p>In code, for a Jeep behind a Jeep and a truck behind a truck, both at top speed, in the
 * driver's view: the camera's own field of view opens by 6.6 degrees, one loop of wind plays and
 * lines of wind fly along the car; each of the three goes away with its own switch and only with
 * it; with all three off the car is still faster than its top speed. The same view for a passenger.
 * A boost opens a passenger's view, and it does not dip when a second boost replaces the first. At
 * "FOV Effects" 100 %, 50 % and 0 % a boost opens the driver's view by 11, 5.5 and 0 degrees. Ten
 * switches of the gas leave two engine loops, and a Jeep that is gone leaves none. A Jeep that
 * passes a player has a higher pitch before than after. The landing of another player's Jeep sounds
 * once, and so does the horn key of each vehicle, with its own horn.
 *
 * <ul>
 *   <li>{@code f43_slip_jeep}, {@code f43_slip_truck}: three whole pictures with a white gap
 *       between them. Above left, from behind and above: the player's vehicle close behind another
 *       one of the same kind on a stone field. Short, thin white lines lie on the air beside its
 *       body, about 2 blocks from its middle, along its length; they are straight, and none crosses
 *       the body or stands across the way. There are some on both sides, but the deck of the truck
 *       can hide those of one side. Above right, the same from the driver's seat: the tail of the
 *       leader is right ahead. The lines begin beside the vehicle and fly back, so none is to be
 *       seen through the windscreen; one can show at the side of the picture. Below, from outside
 *       with the three switches off: the same two vehicles, a little nearer to one another but
 *       apart, and no white line. Where a vehicle is near enough to see its shadow, it is one round
 *       one, with no second, smaller one in it; far away it fades.
 * </ul>
 *
 * <p>Known from the model of the Jeep, and no fault of a picture: single light pixels at the edge
 * of the inner mirror, a short edge with stripes at the beige inner side beside the front
 * passenger, and the far aerial, a thin line that is broken.
 */
public final class VehicleSlipstreamClientGameTest implements FabricClientGameTest {
    /** The option "FOV" of a new game, in degrees. */
    private static final double FOV = 70;

    /** A boost of 25 % opens the view by 11 degrees, and a slipstream of 15 % by its share. */
    private static final double BOOST_DEGREES = 11;

    private static final double SLIPSTREAM_DEGREES = 6.6;
    private static final double SPEED_DEGREES = 6;
    private static final double CLOSE = 0.6;

    /** The slipstream pulls after 30 ticks, and the view needs some more to open. */
    private static final int PULL_TICKS = 50;

    /** In this time the view and a loop go up or down, and the last lines fade. */
    private static final int SWITCH_TICKS = 16;

    private static final int ENGINE_LOOPS = 2;
    private static final String WIND_LINE = "WindLineParticle";

    /**
     * The gap at the start, in blocks. The Jeep gains about 3 on its leader in the whole drive, and
     * a car that touches its leader is no faster than he is.
     */
    private static final double START_GAP = 5;

    /** Nearer than this, in blocks, a car can touch its leader; farther away nothing pulls it. */
    private static final double LEAST_GAP = 0.5;

    private static final double MOST_GAP = 6;
    private static final double FAST = 28;

    /** The speed for circles on a small field, above the least speed of a drift. */
    private static final double DRIFT_SPEED = 14;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            requireSoundEngine(scene);
            scene.floor(Blocks.STONE, -24, -28, 296, 28);
            VehicleGuest leader = VehicleRun.guest(scene, "Leader", onField(0, 12));
            VehicleGuest driver = VehicleRun.guest(scene, "Driver", onField(2, 12));
            for (VehicleKind kind : VehicleKind.values()) {
                part(
                        scene,
                        VehicleRun.word(kind) + ": the slipstream",
                        () -> theDriverFeelsTheSlipstreamThatHeWants(scene, kind, leader));
            }
            part(
                    scene,
                    "a passenger in the slipstream",
                    () -> aPassengerFeelsTheSlipstreamToo(scene, leader, driver));
            part(
                    scene,
                    "a passenger and two boosts",
                    () -> aPassengersViewDoesNotDipBetweenTwoBoosts(scene, driver));
            for (double effects : new double[] {1, 0.5, 0}) {
                part(
                        scene,
                        "a boost with FOV effects at " + effects,
                        () -> aBoostOpensTheViewAsFarAsTheOptionSays(scene, effects));
            }
            part(scene, "the engine loops", () -> tenSwitchesOfTheGasLeaveTwoLoops(scene));
            part(
                    scene,
                    "a passing jeep",
                    () -> aPassingJeepSoundsHigherBeforeThanAfter(scene, driver));
            for (VehicleKind kind : VehicleKind.values()) {
                part(scene, VehicleRun.word(kind) + ": the horn", () -> theHornSounds(scene, kind));
            }
            part(
                    scene,
                    "the sound of a landing",
                    () -> aLandingOfAnotherPlayerSoundsOnce(scene, driver));
            scene.report();
        }
    }

    // ---- The slipstream of the driver ----

    private static void theDriverFeelsTheSlipstreamThatHeWants(
            VehicleScene scene, VehicleKind kind, VehicleGuest leadingDriver) {
        String word = VehicleRun.word(kind);
        double top = VehicleRun.topSpeed(kind);
        VehicleSpec spec = kind.spec();
        UUID id = parked(scene, kind, 0, 0);
        UUID leader = VehicleRun.placed(scene, kind, onField(length(spec) + 2.5, 0), EAST, 1);
        scene.seat(leader, 0, leadingDriver);
        scene.settle();
        scene.guestKeys(leader, CarInput.GAS);
        scene.rollAt(leader, top);
        JudgeSheet sheet =
                JudgeSheet.whole("f43_slip_" + word, 2, List.of("outside", "driver", "off"));
        try (VehicleRun run = new VehicleRun(scene, id, word + " behind a leader")) {
            // The client sees the leader some ticks late, so the player starts by what he sees.
            run.until("the leader is ahead", 20, now -> gap(now, leader) > START_GAP);
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(id, top);
            run.atMost(top);
            run.ticks(PULL_TICKS, now -> requireLinesAlongTheCar(run, now));
            Feel all = feel(run, leader);
            run.check(all.opened(SLIPSTREAM_DEGREES), "with every switch on: " + all);
            run.check(
                    all.loops == ENGINE_LOOPS + 1 && all.lines > 0, "with every switch on: " + all);
            run.ticks(
                    1,
                    now -> {
                        run.picture(now.client(), sheet.cell("driver"), VehicleRun.END_OF_TICK);
                        run.pictureOutside(now.client(), sheet.cell("outside"), EAST + 25, 22);
                    });

            requireEachSwitch(run, leader);
            requireSpeedWithNoSwitch(run, leader, kind, sheet);
        }
        sheet.save(scene);
        scene.guestKeys(leader, 0);
        stop(scene, id, word + " after a slipstream");
        leave(scene, id);
        scene.discard(leader);
    }

    /** Each switch takes away its own effect and leaves the other two. */
    private static void requireEachSwitch(VehicleRun run, UUID leader) {
        VehicleScene scene = run.scene;
        try (Restore _ = scene.setting("slipstream_view", false)) {
            Feel feel = feel(run, leader);
            run.check(feel.opened(0), "with slipstream_view off: " + feel);
            run.check(
                    feel.loops == ENGINE_LOOPS + 1 && feel.lines > 0,
                    "slipstream_view off took the sound or the lines too: " + feel);
        }
        try (Restore _ = scene.setting("slipstream_sound", false)) {
            Feel feel = feel(run, leader);
            run.check(feel.loops == ENGINE_LOOPS, "with slipstream_sound off: " + feel);
            run.check(
                    feel.opened(SLIPSTREAM_DEGREES) && feel.lines > 0,
                    "slipstream_sound off took the view or the lines too: " + feel);
        }
        try (Restore _ = scene.setting("slipstream_lines", false)) {
            Feel feel = feel(run, leader);
            run.check(feel.lines == 0, "with slipstream_lines off: " + feel);
            run.check(
                    feel.opened(SLIPSTREAM_DEGREES) && feel.loops == ENGINE_LOOPS + 1,
                    "slipstream_lines off took the view or the sound too: " + feel);
        }
    }

    /** The speed is a matter of the server, not of the player's switches. */
    private static void requireSpeedWithNoSwitch(
            VehicleRun run, UUID leader, VehicleKind kind, JudgeSheet sheet) {
        double top = VehicleRun.topSpeed(kind);
        VehicleScene scene = run.scene;
        try (Restore _ = scene.setting("slipstream_view", false);
                Restore _ = scene.setting("slipstream_sound", false);
                Restore _ = scene.setting("slipstream_lines", false)) {
            run.atMost(Double.POSITIVE_INFINITY);
            Feel feel = feel(run, leader);
            run.check(
                    feel.opened(0) && feel.loops == ENGINE_LOOPS && feel.lines == 0,
                    "with every switch off: " + feel);
            run.ticks(1, now -> run.pictureOutside(now.client(), sheet.cell("off"), EAST + 25, 22));
            run.check(
                    feel.speed > top + 0.4,
                    "with every switch off it is no faster than its top speed: " + feel);
        }
    }

    /** What a rider feels of the slipstream at the end of some ticks. */
    private record Feel(double fov, int loops, int lines, double speed) {
        /** Returns whether the view is open by some degrees, and no more. */
        boolean opened(double degrees) {
            return Math.abs(this.fov - FOV - degrees) < CLOSE;
        }
    }

    /**
     * Drives on until a change of the switches shows in full. The car must be behind its leader in
     * each of these ticks, or the scene proves nothing.
     */
    private static Feel feel(VehicleRun run, UUID leader) {
        int[] lines = {0};
        Feel[] feel = {null};
        run.ticks(
                SWITCH_TICKS,
                now -> {
                    double gap = gap(now, leader);
                    require(
                            gap >= LEAST_GAP && gap <= MOST_GAP,
                            run.name
                                    + ", tick "
                                    + now.tick()
                                    + ": the leader is "
                                    + gap
                                    + " blocks ahead");
                    // The lines of the last ticks: at the start some are left from before.
                    if (now.tick() % 2 == 0) {
                        lines[0] = lines(now.client()).size();
                    }
                    double fov = VehicleRun.view(now.client(), VehicleRun.END_OF_TICK).fov();
                    int loops = VehicleClientState.of(now.car()).loops.live();
                    feel[0] = new Feel(fov, loops, lines[0], now.car().car().speed);
                });
        return feel[0];
    }

    private static List<Puff> lines(Minecraft client) {
        return VehicleProbe.particles(client, VehicleRun.END_OF_TICK).stream()
                .filter(puff -> puff.kind().equals(WIND_LINE))
                .toList();
    }

    /** Each line flies along the length of the car, and not across it. */
    private static void requireLinesAlongTheCar(VehicleRun run, VehicleRun.Moment now) {
        for (Puff line : lines(now.client())) {
            Vec3 way = line.to().subtract(line.from());
            double aside = Math.abs(VehicleSpec.leftOf(way.x, way.z, now.car().getYRot()));
            run.check(
                    aside < 0.05 + 0.1 * way.length(),
                    now.tick(),
                    "a line of wind flies " + aside + " to the side on a way of " + way);
        }
    }

    /** Returns the blocks between the nose of the car and the tail of its leader. */
    private static double gap(VehicleRun.Moment now, UUID leader) {
        VehicleEntity ahead = VehicleScene.vehicle(now.client().level, leader);
        VehicleEntity car = now.car();
        return ahead.getX() + ahead.spec().tail() - car.getX() - car.spec().nose();
    }

    private static double length(VehicleSpec spec) {
        return spec.nose() - spec.tail();
    }

    // ---- The view of a passenger ----

    private static void aPassengerFeelsTheSlipstreamToo(
            VehicleScene scene, VehicleGuest leadingDriver, VehicleGuest driver) {
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 1);
        UUID leader =
                VehicleRun.placed(
                        scene, VehicleKind.JEEP, onField(length(VehicleSpec.JEEP) + 4, 0), EAST, 1);
        scene.seat(id, 0, driver);
        scene.seat(id, 1);
        scene.seat(leader, 0, leadingDriver);
        scene.turnView(EAST, 0);
        scene.settle();
        scene.guestKeys(leader, CarInput.GAS);
        scene.guestKeys(id, CarInput.GAS);
        scene.rollAt(leader, FAST);
        scene.rollAt(id, FAST);
        try (VehicleRun run = new VehicleRun(scene, id, "a passenger behind a leader")) {
            run.atMost(FAST);
            run.ticks(PULL_TICKS, now -> {});
            Feel on = feel(run, leader);
            run.check(
                    on.opened(SLIPSTREAM_DEGREES) && on.loops == ENGINE_LOOPS + 1,
                    "with slipstream_view on: " + on);
            try (Restore _ = scene.setting("slipstream_view", false)) {
                Feel off = feel(run, leader);
                run.check(off.opened(0), "with slipstream_view off: " + off);
            }
            Feel again = feel(run, leader);
            run.check(again.opened(SLIPSTREAM_DEGREES), "with slipstream_view on again: " + again);
        }
        scene.discard(leader);
        leave(scene, id);
    }

    /**
     * His driver drifts for a boost of 40 ticks, and drifts again at once for one of 20. The second
     * one replaces the first one, and the bit of the boost is off for a tick.
     */
    private static void aPassengersViewDoesNotDipBetweenTwoBoosts(
            VehicleScene scene, VehicleGuest driver) {
        int drift = CarInput.GAS | CarInput.LEFT | CarInput.HANDBRAKE;
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(40, 8), EAST, 1);
        scene.seat(id, 0, driver);
        scene.seat(id, 1);
        scene.settle();
        scene.guestKeys(id, drift);
        scene.rollAt(id, DRIFT_SPEED);
        try (VehicleRun run = new VehicleRun(scene, id, "a passenger in two boosts")) {
            run.atMost(DRIFT_SPEED);
            run.ticks(43, now -> {});
            scene.guestKeys(id, CarInput.GAS | CarInput.LEFT);
            run.ticks(2, now -> {});
            int first = boostTicks(scene, id);
            require(first > 30, "The first drift fired no full boost: " + first + " ticks");
            scene.guestKeys(id, drift);
            double[] fov = {0, Double.POSITIVE_INFINITY, 0};
            run.ticks(24, now -> watchFov(run, now, fov, 14));
            int left = boostTicks(scene, id);
            scene.guestKeys(id, CarInput.GAS | CarInput.LEFT);
            run.ticks(2, now -> watchFov(run, now, fov, 0));
            int second = boostTicks(scene, id);
            require(
                    left > 0 && second > left,
                    "The second boost replaced none: " + left + " ticks, then " + second);
            run.ticks(12, now -> watchFov(run, now, fov, 0));
            run.check(
                    Math.abs(fov[0] - FOV - BOOST_DEGREES) < CLOSE,
                    "the boosts opened his view to " + fov[0]);
            run.check(
                    fov[1] > FOV + BOOST_DEGREES - 1,
                    "between the two boosts his view went back to " + fov[1]);
        }
        scene.guestKeys(id, 0);
        leave(scene, id);
    }

    private static int boostTicks(VehicleScene scene, UUID id) {
        return scene.onServer(id, car -> car.car().boostTicks);
    }

    /** Keeps the widest view, and the narrowest one after the first {@code opening} ticks. */
    private static void watchFov(VehicleRun run, VehicleRun.Moment now, double[] fov, int opening) {
        double seen = fov(now);
        fov[0] = Math.max(fov[0], seen);
        fov[2]++;
        if (fov[2] > opening) {
            fov[1] = Math.min(fov[1], seen);
        }
    }

    // ---- The view of the driver in a boost ----

    private static void aBoostOpensTheViewAsFarAsTheOptionSays(VehicleScene scene, double effects) {
        double before =
                scene.context.computeOnClient(client -> {
                    double was = client.options.fovEffectScale().get();
                    client.options.fovEffectScale().set(effects);
                    return was;
                });
        UUID id = parked(scene, VehicleKind.JEEP, 0, 0);
        String name = "a burnout start at FOV effects " + effects;
        try (VehicleRun run = new VehicleRun(scene, id, name)) {
            // The boost of the part before still closes the view for some ticks.
            run.until("the view is at rest", 20, now -> Math.abs(fov(now) - FOV) < 0.01);
            scene.hold(VehicleKeys.GAS, VehicleKeys.BRAKE);
            run.ticks(
                    15,
                    now ->
                            run.check(
                                    Math.abs(fov(now) - FOV) < 0.01,
                                    now.tick(),
                                    "before the boost the view is open"));
            scene.release(VehicleKeys.BRAKE);
            double[] widest = {0};
            int[] boosted = {0};
            run.ticks(
                    24,
                    now -> {
                        widest[0] = Math.max(widest[0], fov(now));
                        boosted[0] += now.car().car().boostTicks > 0 ? 1 : 0;
                    });
            run.check(boosted[0] >= 18, "the boost ran for only " + boosted[0] + " ticks");
            double wanted = FOV + BOOST_DEGREES * effects;
            run.check(
                    widest[0] < wanted + 0.05 && widest[0] > wanted - 0.7 * effects - 0.05,
                    "the boost opened the view to " + widest[0] + ", not to " + wanted);

            scene.ownView(CameraType.THIRD_PERSON_BACK);
            scene.rollAt(id, FAST);
            run.ticks(30, now -> {});
            double outside = FOV + SPEED_DEGREES * effects;
            run.ticks(
                    1,
                    now ->
                            run.check(
                                    Math.abs(fov(now) - outside) < 0.3,
                                    "at top speed the outside view is "
                                            + fov(now)
                                            + ", not "
                                            + outside));
        } finally {
            scene.context.runOnClient(client -> client.options.fovEffectScale().set(before));
        }
        stop(scene, id, name);
        leave(scene, id);
    }

    private static double fov(VehicleRun.Moment now) {
        return VehicleRun.view(now.client(), VehicleRun.END_OF_TICK).fov();
    }

    // ---- The sounds ----

    private static void requireSoundEngine(VehicleScene scene) {
        scene.context.runOnClient(client ->
                require(
                        (boolean)
                                VehicleProbe.field(
                                        SoundEngine.class, "loaded", soundEngine(client)),
                        "The sound engine did not start, so no loop can live"
                                + " (start the run with ALSOFT_DRIVERS=null)"));
    }

    private static Object soundEngine(Minecraft client) {
        return VehicleProbe.field(SoundManager.class, "soundEngine", client.getSoundManager());
    }

    /** Returns every loop of a vehicle that the sound engine plays now, also a forgotten one. */
    private static List<SoundInstance> loops(Minecraft client) {
        Map<?, ?> playing =
                (Map<?, ?>)
                        VehicleProbe.field(
                                SoundEngine.class, "instanceToChannel", soundEngine(client));
        List<SoundInstance> loops = new ArrayList<>();
        for (Object sound : playing.keySet()) {
            if (sound.getClass().getSimpleName().equals("VehicleLoop")
                    && sound instanceof SoundInstance loop
                    && loop.isLooping()) {
                loops.add(loop);
            }
        }
        return loops;
    }

    private static void tenSwitchesOfTheGasLeaveTwoLoops(VehicleScene scene) {
        UUID id = parked(scene, VehicleKind.JEEP, 0, 0);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep whose gas goes on and off")) {
            run.ticks(12, now -> {});
            for (int turn = 1; turn <= 10; turn++) {
                scene.hold(VehicleKeys.GAS);
                run.ticks(3, now -> {});
                scene.release(VehicleKeys.GAS);
                run.ticks(3, now -> {});
            }
            run.ticks(
                    1,
                    now -> {
                        List<SoundInstance> loops = loops(now.client());
                        run.check(
                                VehicleClientState.of(now.car()).loops.live() == ENGINE_LOOPS
                                        && loops.size() == ENGINE_LOOPS,
                                "after ten switches of the gas these loops play: "
                                        + loops.stream()
                                                .map(SoundInstance::getIdentifier)
                                                .toList());
                        run.check(
                                loops.stream().map(SoundInstance::getIdentifier).distinct().count()
                                        == loops.size(),
                                "one loop plays twice");
                    });
        }
        leave(scene, id);
        scene.until("no loop of a removed jeep plays", 20, client -> loops(client).isEmpty());
    }

    private static void aPassingJeepSoundsHigherBeforeThanAfter(
            VehicleScene scene, VehicleGuest driver) {
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(20, 0), EAST, 1);
        scene.seat(id, 0, driver);
        scene.stand(onField(70, 5), onField(70, 0));
        scene.settle();
        scene.guestKeys(id, CarInput.GAS);
        scene.rollAt(id, FAST);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep that passes")) {
            double[] coming = {0, 0};
            double[] going = {0, 0};
            run.until(
                    "it has passed the player",
                    90,
                    now -> {
                        double ahead = now.client().player.getX() - now.car().getX();
                        if (Math.abs(ahead) > 6 && Math.abs(ahead) < 16) {
                            for (SoundInstance loop : loops(now.client())) {
                                double[] sum = ahead > 0 ? coming : going;
                                sum[0] += loop.getPitch();
                                sum[1]++;
                            }
                        }
                        return ahead < -20;
                    });
            run.check(
                    coming[1] >= 10 && going[1] >= 10,
                    "beside the player only " + coming[1] + " and " + going[1] + " loops played");
            double before = coming[0] / coming[1];
            double after = going[0] / going[1];
            // At 28 blocks per second the tone is 8 % higher before and 8 % lower after.
            run.check(
                    before > after * 1.1,
                    "its pitch was " + before + " before, " + after + " after");
        }
        scene.guestKeys(id, 0);
        scene.discard(id);
    }

    /** One press on the parked vehicle, with the horn of its kind. */
    private static void theHornSounds(VehicleScene scene, VehicleKind kind) {
        UUID id = parked(scene, kind, 0, 0);
        var horn =
                switch (kind) {
                    case JEEP -> VehicleInit.JEEP_HORN_PLAY;
                    case TRUCK -> VehicleInit.TRUCK_HORN_PLAY;
                };
        List<Integer> played = new ArrayList<>();
        int[] tick = {0};
        SoundEventListener listener =
                (sound, _, _) -> {
                    if (sound.getIdentifier().equals(horn.getId())) {
                        played.add(tick[0]);
                    }
                };
        scene.context.runOnClient(client -> client.getSoundManager().addListener(listener));
        try (VehicleRun run =
                new VehicleRun(
                        scene, id, VehicleRun.word(kind) + " whose driver sounds the horn")) {
            run.ticks(10, now -> tick[0] = now.tick());
            run.check(played.isEmpty(), "the horn sounds with no key");
            scene.context.getInput().pressKey(VehicleKeys.HORN);
            run.ticks(15, now -> tick[0] = now.tick());
            run.check(
                    played.size() == 1,
                    "one press of the horn key sounds " + played.size() + " times: " + played);
            run.check(
                    scene.context.computeOnClient(client -> client.gui.screen() == null),
                    "the horn key opened a screen");
        } finally {
            scene.context.runOnClient(client -> client.getSoundManager().removeListener(listener));
        }
        leave(scene, id);
    }

    private static void aLandingOfAnotherPlayerSoundsOnce(VehicleScene scene, VehicleGuest driver) {
        int height = 3;
        scene.box(
                Blocks.STONE.defaultBlockState(),
                0,
                VehicleScene.GROUND_Y,
                -4,
                40,
                VehicleScene.GROUND_Y + height - 1,
                4);
        UUID id =
                VehicleRun.placed(
                        scene, VehicleKind.JEEP, onField(24, 0).add(0, height, 0), EAST, 1);
        scene.seat(id, 0, driver);
        scene.stand(onField(50, 10), onField(50, 0));
        scene.settle();
        List<Integer> landings = new ArrayList<>();
        int[] tick = {0};
        SoundEventListener listener =
                (sound, _, _) -> {
                    if (sound.getIdentifier().equals(VehicleInit.LANDING_PLAY.getId())) {
                        landings.add(tick[0]);
                    }
                };
        scene.context.runOnClient(client -> client.getSoundManager().addListener(listener));
        try (VehicleRun run = new VehicleRun(scene, id, "another player's jeep off a ledge")) {
            // It rolls off with no key held, so it lands flat.
            scene.rollAt(id, DRIFT_SPEED);
            int[] air = {0};
            run.ticks(
                    60,
                    now -> {
                        tick[0] = now.tick();
                        air[0] += now.car().flag(CarModel.AIR) ? 1 : 0;
                    });
            run.check(air[0] > 3, "it flew for only " + air[0] + " ticks");
            run.check(
                    landings.size() == 1,
                    "its landing sounded " + landings.size() + " times, in the ticks " + landings);
        } finally {
            scene.context.runOnClient(client -> client.getSoundManager().removeListener(listener));
        }
        scene.discard(id);
    }
}
