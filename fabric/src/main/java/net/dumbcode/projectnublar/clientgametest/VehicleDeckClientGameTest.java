package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.END_OF_TICK;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Scene 5, part 2 (F4.3): who stands on a vehicle. The player stands, walks and jumps on the deck
 * of a truck that another player drives.
 *
 * <p>In code, in survival mode: over gentle hills and up a ramp of 16 degrees he never falls
 * through the deck and never leaves it, also after he has died and come back; while he presses no
 * key he keeps his place, and his eyes stay at their height above the drawn deck; a jump goes up
 * from the deck and comes down on it, also with a pause in the middle; in a turn his view goes with
 * the truck. A low beam over the road takes him off the roof of a Jeep, which drives on, and he
 * lands unhurt. A second player on the deck is drawn on it at the start, at 20 blocks per second,
 * in a turn and in a brake, for the driver and for somebody beside the road.
 *
 * <p>The second player has no client. So the scene does for him what his client would: it moves him
 * on the server, some ticks behind the truck, and tells his place on the deck.
 *
 * <p>For V19 (F1.15) a cow and a Gallimimus ride on the deck, for the driver and for somebody
 * beside the road. At 20 blocks per second both are drawn within {@value #NEAR_ITS_PLACE} block of
 * their places on the deck, and neither walks.
 *
 * <p>Three files are sheets of cells with a white gap between them.
 *
 * <ul>
 *   <li>{@code f43_deck_ride}: six cells, from behind the player, who is on the deck of a driving
 *       truck. From left to right on a road with low steps, on a ramp, and on the ramp after he has
 *       died and come back. Above he stands: his feet are on the deck, he does not float, and he
 *       does not stand in it; on the ramp the deck is tilted. Below he jumps: he is in the air
 *       above the deck, not beside it.
 *   <li>{@code f43_deck_gate}: from behind the player, who stands on the road before a low beam of
 *       bricks that hangs over it. Behind the beam a Jeep with a closed canvas roof drives away,
 *       and nobody is on its roof.
 *   <li>{@code f43_deck_guest}: six cells with another player on the deck of a truck, behind the
 *       cab. From left to right at 20 blocks per second, in a turn and in a brake; above in the
 *       outside view of the driver, below for somebody beside the road. In each one his feet are on
 *       the deck, and he is at the same place on it: not behind the truck, in the cab or in the
 *       air.
 *   <li>{@code f115_deck_animals}: four cells with a cow behind the cab of a truck, a Gallimimus in
 *       the middle of its deck and a sleeping one at the tail. On the left at 20 blocks per second,
 *       on the right in a turn; above in the outside view of the driver, below for somebody beside
 *       the road. In each one the first two stand on the deck with still legs, the third lies along
 *       the truck, all are at the same places on it, and their shadows are under them.
 * </ul>
 */
public final class VehicleDeckClientGameTest implements FabricClientGameTest {
    private static final int GROUND = VehicleScene.GROUND_Y;

    /** The top of the deck above the truck's place, and its ends. */
    private static final double DECK = 1.94;

    private static final double DECK_FRONT = -1.9;
    private static final double DECK_END = -10;
    private static final double DECK_HALF_WIDTH = 1.55;

    /** On a slope the deck can come this far up into him for a moment. More is a fall through. */
    private static final double SUNK = 0.55;

    private static final double EYES = 1.62;

    private static final int HILLS_WEST = 30;

    /** The height of the road in half blocks, one step for each six blocks. */
    private static final int[] HILLS = {0, 1, 2, 3, 2, 1, 0, 1, 2, 1, 0};

    private static final int HILL_LENGTH = 6;
    private static final int RAMP_WEST = 110;
    private static final int RAMP_EAST = 180;

    /** With 31 blocks the ramp is long enough to walk and jump on it at a slow speed. */
    private static final int RAMP_HALVES = 18;

    /** Half a block up on each 1.75 blocks is a slope of 16 degrees. */
    private static final double RAMP_STEP = 1.75;

    private static final double SPEED = 12;
    private static final double SPEED_ON_THE_RAMP = 5;

    /** The other player stands here on the deck. */
    private static final double GUEST_FORWARD = -5;

    private static final double GUEST_LEFT = 0.6;

    /** A player's client sees the truck this many ticks late, and so are his moves. */
    private static final int LATE_TICKS = 4;

    private static final VehicleSpec.Point COW_PLACE = new VehicleSpec.Point(-3.4, 0.6, DECK);

    private static final VehicleSpec.Point DINOSAUR_PLACE = new VehicleSpec.Point(-5.8, 0, DECK);
    private static final VehicleSpec.Point SLEEPER_PLACE = new VehicleSpec.Point(-8.6, 0, DECK);

    /** The body of a sleeping dinosaur is drawn along the truck within this, in degrees. */
    private static final double ALONG_THE_TRUCK = 5;

    /** An animal on the deck is drawn at most this far off its place, in blocks. */
    private static final double NEAR_ITS_PLACE = 0.25;

    /** Legs that swing slower than this stand; vanilla's swing at 1 in a run. */
    private static final float LEGS_STAND = 0.05F;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = VehicleRun.smallWindow(context)) {
            scene.floor(Blocks.STONE, -24, -40, 240, 40);
            buildRoad(scene);
            VehicleGuest driver = VehicleRun.guest(scene, "Driver", onField(-20, 20));
            JudgeSheet ride =
                    new JudgeSheet(
                                    "f43_deck_ride",
                                    3,
                                    List.of(
                                            "hills",
                                            "ramp",
                                            "after",
                                            "hills_jump",
                                            "ramp_jump",
                                            "after_jump"))
                            .aim(VehicleScene.PICTURE_WIDTH / 2, VehicleScene.PICTURE_HEIGHT);
            scene.gameMode(GameType.SURVIVAL);
            part(scene, "hills and a ramp", () -> aRideOverHillsAndUpARamp(scene, driver, ride));
            part(scene, "a ride after a death", () -> aRideAfterADeath(scene, driver, ride));
            scene.part("the sheet of the player", () -> ride.save(scene));
            part(scene, "a turn", () -> theViewTurnsWithTheTruck(scene, driver));
            part(scene, "a pause in a jump", () -> aPauseInAJumpDoesNoHarm(scene, driver));
            Ramp.clear(scene, HILLS_WEST, RAMP_EAST, -5, 5, RAMP_HALVES / 2);
            part(scene, "a low gate", () -> aLowGateTakesHimOffTheRoof(scene, driver));
            scene.gameMode(GameType.CREATIVE);

            anotherPlayerOnTheDeck(scene, driver);
            animalsOnTheDeck(scene, driver);
            scene.report();
        }
    }

    private static void buildRoad(VehicleScene scene) {
        for (int step = 0; step < HILLS.length; step++) {
            int west = HILLS_WEST + step * HILL_LENGTH;
            raise(scene, west, west + HILL_LENGTH - 1, HILLS[step]);
        }
        for (int x = RAMP_WEST; x <= RAMP_EAST; x++) {
            int halves = Math.min(RAMP_HALVES, Mth.floor((x - RAMP_WEST) / RAMP_STEP) + 1);
            raise(scene, x, x, halves);
        }
    }

    private static void raise(VehicleScene scene, int west, int east, int halves) {
        int full = halves / 2;
        if (full > 0) {
            scene.box(
                    Blocks.STONE.defaultBlockState(), west, GROUND, -5, east, GROUND + full - 1, 5);
        }
        if (halves % 2 == 1) {
            scene.box(
                    Blocks.STONE_SLAB.defaultBlockState(),
                    west,
                    GROUND + full,
                    -5,
                    east,
                    GROUND + full,
                    5);
        }
    }

    // ---- The player himself ----

    /** Puts a truck with another player at the wheel, and the tested player on its deck. */
    private static UUID board(VehicleScene scene, VehicleGuest driver, double x) {
        UUID id = VehicleRun.placed(scene, VehicleKind.TRUCK, onField(x, 0), EAST, 1);
        scene.seat(id, 0, driver);
        Vec3 feet = scene.point(id, -6, 0.4, DECK + 0.02);
        scene.stand(feet, feet.add(10, EYES, 0));
        scene.settle();
        return id;
    }

    private static void aRideOverHillsAndUpARamp(
            VehicleScene scene, VehicleGuest driver, JudgeSheet sheet) {
        UUID id = board(scene, driver, 0);
        scene.guestKeys(id, CarInput.GAS);
        try (VehicleRun run = new VehicleRun(scene, id, "a player on the deck of a truck")) {
            run.atMost(SPEED);
            Ride ride = new Ride(run);
            VehicleSpec.Point[] start = {null};
            run.ticks(5, ride::look);
            // With no key held he keeps his place, over the first hills too.
            run.ticks(
                    90,
                    now -> {
                        VehicleSpec.Point place = ride.look(now);
                        if (start[0] == null) {
                            start[0] = place;
                        }
                        double way =
                                Math.hypot(
                                        place.forward() - start[0].forward(),
                                        place.left() - start[0].left());
                        run.check(way < 0.4, now.tick(), "he stands still and slides by " + way);
                        if (now.tick() == 80) {
                            run.pictureOutside(now.client(), sheet.cell("hills"), EAST + 40, 20);
                        }
                    });
            walkAndJump(run, ride, sheet.cell("hills_jump"));
            run.until(
                    "the truck comes to the ramp",
                    120,
                    now -> {
                        ride.look(now);
                        return now.car().getX() > RAMP_WEST - 4;
                    });
            upTheRamp(run, ride, sheet, "ramp");
            run.until(
                    "the truck is at the top",
                    120,
                    now -> {
                        ride.look(now);
                        return now.car().getX() > RAMP_WEST + 32;
                    });
            ride.report();
        }
        scene.guestKeys(id, 0);
    }

    /** Goes slowly up the ramp, and walks and jumps while the whole truck is on it. */
    private static void upTheRamp(VehicleRun run, Ride ride, JudgeSheet sheet, String cell) {
        run.atMost(SPEED_ON_THE_RAMP);
        run.until(
                "the truck is on the ramp",
                120,
                now -> {
                    ride.look(now);
                    return now.car().getX() > RAMP_WEST + 11;
                });
        run.ticks(
                1,
                now -> {
                    ride.look(now);
                    run.check(
                            VehicleProbe.stance(now.car(), END_OF_TICK).groundPitch() > 12,
                            now.tick(),
                            "on the ramp the truck is not tilted");
                    run.pictureOutside(now.client(), sheet.cell(cell), EAST + 40, 15);
                });
        walkAndJump(run, ride, sheet.cell(cell + "_jump"));
        run.ticks(
                1,
                now ->
                        run.check(
                                now.car().getX() < RAMP_WEST + RAMP_HALVES * RAMP_STEP,
                                "he was still walking when the truck was at the top"));
    }

    /** Some steps ahead, some back, and two jumps. */
    private static void walkAndJump(VehicleRun run, Ride ride, Consumer<NativeImage> cell) {
        walk(run, ride, options -> options.keyUp);
        walk(run, ride, options -> options.keyDown);
        jump(run, ride, null);
        jump(run, ride, cell);
    }

    private static void walk(VehicleRun run, Ride ride, Function<Options, KeyMapping> key) {
        double before = ride.last.forward();
        KeyMapping mapping = run.scene.context.computeOnClient(client -> key.apply(client.options));
        run.scene.hold(mapping);
        run.ticks(8, ride::look);
        run.scene.release(mapping);
        run.ticks(6, ride::look);
        double way = Math.abs(ride.last.forward() - before);
        run.check(way > 0.8 && way < 3, "in eight ticks he walks " + way + " on the deck");
    }

    private static void jump(VehicleRun run, Ride ride, @Nullable Consumer<NativeImage> cell) {
        KeyMapping mapping = run.scene.context.computeOnClient(client -> client.options.keyJump);
        double[] highest = {0};
        run.scene.hold(mapping);
        run.ticks(2, ride::look);
        run.scene.release(mapping);
        run.ticks(4, now -> highest[0] = Math.max(highest[0], ride.look(now).up()));
        if (cell != null) {
            run.ticks(
                    1,
                    now -> {
                        ride.look(now);
                        run.pictureOutside(now.client(), cell, EAST + 60, 10);
                    });
        }
        run.ticks(14, ride::look);
        // On the way up a slope the deck comes after him.
        run.check(highest[0] > DECK + 0.6, "a jump goes up to only " + highest[0]);
        boolean isDown = run.scene.context.computeOnClient(client -> client.player.onGround());
        run.check(isDown, "20 ticks after a jump he stands on nothing");
    }

    private static void aRideAfterADeath(
            VehicleScene scene, VehicleGuest driver, JudgeSheet sheet) {
        scene.input.command("kill " + scene.playerName());
        scene.until("he is dead", 40, client -> client.player.isDeadOrDying());
        scene.context.waitTicks(25);
        scene.context.runOnClient(client -> client.player.respawn());
        scene.until(
                "he is alive again",
                60,
                client ->
                        client.player != null
                                && !client.player.isDeadOrDying()
                                && client.gui.screen() == null);
        UUID id = board(scene, driver, RAMP_WEST - 10);
        scene.guestKeys(id, CarInput.GAS);
        try (VehicleRun run = new VehicleRun(scene, id, "a player on a deck after his death")) {
            Ride ride = new Ride(run);
            upTheRamp(run, ride, sheet, "after");
            ride.report();
        }
        scene.guestKeys(id, 0);
    }

    private static void theViewTurnsWithTheTruck(VehicleScene scene, VehicleGuest driver) {
        UUID id = board(scene, driver, -5);
        scene.guestKeys(id, CarInput.GAS);
        scene.rollAt(id, 8);
        try (VehicleRun run = new VehicleRun(scene, id, "a player on the deck in a turn")) {
            run.atMost(8);
            Ride ride = new Ride(run);
            run.ticks(8, ride::look);
            float[] truck = {0, 0};
            float[] view = {0, 0};
            run.ticks(
                    1,
                    now -> {
                        truck[0] = now.car().getYRot();
                        view[0] = now.client().player.getYRot();
                    });
            scene.guestKeys(id, CarInput.GAS | CarInput.LEFT);
            run.ticks(
                    30,
                    now -> {
                        ride.look(now);
                        truck[1] = now.car().getYRot();
                        view[1] = now.client().player.getYRot();
                    });
            float truckTurn = Mth.wrapDegrees(truck[1] - truck[0]);
            float viewTurn = Mth.wrapDegrees(view[1] - view[0]);
            run.check(Math.abs(truckTurn) > 20, "the truck turned by only " + truckTurn);
            run.check(
                    Math.abs(viewTurn - truckTurn) < 3,
                    "the truck turned by " + truckTurn + " degrees and his view by " + viewTurn);
            ride.report();
        }
        scene.guestKeys(id, 0);
    }

    private static void aPauseInAJumpDoesNoHarm(VehicleScene scene, VehicleGuest driver) {
        UUID id = board(scene, driver, -5);
        scene.guestKeys(id, CarInput.GAS);
        scene.rollAt(id, SPEED);
        try (VehicleRun run = new VehicleRun(scene, id, "a player who pauses in a jump")) {
            run.atMost(SPEED);
            Ride ride = new Ride(run);
            run.ticks(5, ride::look);
            KeyMapping jump = scene.context.computeOnClient(client -> client.options.keyJump);
            scene.hold(jump);
            run.ticks(2, ride::look);
            scene.release(jump);
            run.ticks(3, ride::look);
            run.check(ride.last.up() > DECK + 0.5, "at the pause he is not in the air");
            scene.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            scene.context.waitForScreen(PauseScreen.class);
            scene.until("the game is paused", 10, Minecraft::isPaused);
            scene.context.waitTicks(20);
            scene.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            scene.until("the game goes on", 10, client -> !client.isPaused());
            run.ticks(25, ride::look);
            ride.report();
        }
        scene.guestKeys(id, 0);
    }

    /** Looks in each tick where the player is on the truck and how high his eyes are. */
    private static final class Ride {
        private final VehicleRun run;
        private VehicleSpec.Point last;
        private int ticks;
        private int ticksInDeck;
        private double deepest;
        private double eyesOff;

        Ride(VehicleRun run) {
            this.run = run;
        }

        VehicleSpec.Point look(VehicleRun.Moment now) {
            VehicleEntity truck = now.car();
            Player player = now.client().player;
            VehicleSpec.Point place = VehicleRun.onVehicle(truck, player.position(), END_OF_TICK);
            this.ticks++;
            this.last = place;
            this.run.check(
                    place.up() > DECK - SUNK, now.tick(), "he falls through the deck, to " + place);
            this.run.check(
                    place.forward() < DECK_FRONT
                            && place.forward() > DECK_END
                            && Math.abs(place.left()) < DECK_HALF_WIDTH,
                    now.tick(),
                    "he is beside the deck, at " + place);
            this.deepest = Math.max(this.deepest, DECK - place.up());
            this.ticksInDeck += place.up() < DECK - 0.1 ? 1 : 0;
            if (player.onGround()) {
                // What he sees: his eyes above the deck under him, as both are drawn.
                VehicleSpec.Point under =
                        new VehicleSpec.Point(place.forward(), place.left(), DECK);
                VehicleProbe.Stance stance = VehicleProbe.stance(truck, END_OF_TICK);
                double deck = VehicleRun.inWorld(truck, stance.ofGround(under), END_OF_TICK).y;
                double eyes = VehicleRun.view(now.client(), END_OF_TICK).place().y - deck - EYES;
                this.eyesOff = Math.max(this.eyesOff, Math.abs(eyes));
                this.run.check(
                        Math.abs(eyes) < 0.35,
                        now.tick(),
                        "he stands, and his eyes are " + eyes + " off their height over the deck");
            }
            return place;
        }

        void report() {
            Constants.LOG.info(
                    "Playtest deck, {}: {} ticks, {} of them more than 0.1 in the deck, at most {};"
                            + " eyes up to {} off",
                    this.run.name,
                    this.ticks,
                    this.ticksInDeck,
                    this.deepest,
                    this.eyesOff);
        }
    }

    // ---- The gate ----

    /** The cab of the truck is higher than the head of a player on its deck, so this is a Jeep. */
    private static void aLowGateTakesHimOffTheRoof(VehicleScene scene, VehicleGuest driver) {
        double roof = 2.66;
        int gate = 40;
        scene.box(Blocks.BRICKS.defaultBlockState(), gate, GROUND + 3, -4, gate, GROUND + 4, 4);
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 2);
        scene.seat(id, 0, driver);
        Vec3 feet = scene.point(id, -1.4, 0.3, roof + 0.02);
        scene.stand(feet, feet.add(10, EYES, 0));
        scene.settle();
        scene.guestKeys(id, CarInput.GAS);
        try (VehicleRun run = new VehicleRun(scene, id, "a player on the roof before a gate")) {
            run.atMost(8);
            float health = scene.context.computeOnClient(client -> client.player.getHealth());
            run.until(
                    "the jeep is close to the gate",
                    120,
                    now -> {
                        VehicleSpec.Point place =
                                VehicleRun.onVehicle(
                                        now.car(), now.client().player.position(), END_OF_TICK);
                        run.check(
                                place.up() > roof - SUNK
                                        && place.forward() < 1
                                        && place.forward() > -3.2,
                                now.tick(),
                                "before the gate he is not on the roof, but at " + place);
                        return now.car().getX() > gate - 2;
                    });
            run.until("the jeep is through", 40, now -> now.car().getX() > gate + 8);
            run.ticks(
                    1,
                    now -> {
                        double x = now.client().player.getX();
                        run.check(x < gate + 0.5, "the gate did not stop him: he is at x " + x);
                    });
            run.until(
                    "he is on the ground",
                    30,
                    now ->
                            now.client().player.onGround()
                                    && now.client().player.getY() < GROUND + 0.1);
            float after = scene.context.computeOnClient(client -> client.player.getHealth());
            run.ticks(1, now -> run.pictureOutside(now.client(), "f43_deck_gate", EAST + 15, 10));
            run.check(after == health, "the gate took his health from " + health + " to " + after);
        } finally {
            Ramp.clear(scene, gate, gate, -4, 4, 4);
        }
        scene.guestKeys(id, 0);
    }

    // ---- Another player on the deck ----

    private static void anotherPlayerOnTheDeck(VehicleScene scene, VehicleGuest driver) {
        VehicleGuest standing = VehicleRun.guest(scene, "Standing", onField(-20, 24));
        JudgeSheet guest =
                new JudgeSheet(
                        "f43_deck_guest",
                        3,
                        List.of(
                                "driver_fast",
                                "driver_turn",
                                "driver_brake",
                                "beside_fast",
                                "beside_turn",
                                "beside_brake"));
        part(
                scene,
                "another player on the deck, for the driver",
                () -> anotherPlayerStaysOnTheDeck(scene, standing, null, guest));
        part(
                scene,
                "another player on the deck, from beside the road",
                () -> anotherPlayerStaysOnTheDeck(scene, standing, driver, guest));
        scene.part("the sheet of the guest", () -> guest.save(scene));
    }

    /**
     * Drives a truck with another player on its deck.
     *
     * @param driver another player at the wheel, while the tested one stands beside the road; null
     *     = the tested player drives
     */
    private static void anotherPlayerStaysOnTheDeck(
            VehicleScene scene,
            VehicleGuest standing,
            @Nullable VehicleGuest driver,
            JudgeSheet sheet) {
        boolean isDriver = driver == null;
        UUID id = truckOf(scene, driver);
        comeAboard(scene, id, standing);
        String view = isDriver ? "driver_" : "beside_";
        try (VehicleRun run =
                new VehicleRun(scene, id, "a player on the deck, seen " + seenBy(isDriver))) {
            Passenger passenger = new Passenger(run, standing);
            passenger.ride(12, null);
            passenger.watches = true;
            keys(scene, id, isDriver, CarInput.GAS);
            passenger.ride(15, null);
            scene.rollAt(id, VehicleRun.topSpeed(VehicleKind.TRUCK));
            passenger.ride(30, sheet.cell(view + "fast"));
            keys(scene, id, isDriver, CarInput.GAS | CarInput.LEFT);
            passenger.ride(20, sheet.cell(view + "turn"));
            keys(scene, id, isDriver, CarInput.BRAKE);
            passenger.ride(12, sheet.cell(view + "brake"));
            // The truck stops after 31 ticks; the brake key would then drive it in reverse.
            passenger.ride(17, null);
            keys(scene, id, isDriver, 0);
            passenger.ride(12, null);
            double speed =
                    isDriver
                            ? scene.onClient(id, car -> car.car().speed)
                            : scene.onServer(id, car -> car.car().speed);
            run.check(Math.abs(speed) < 3, "after the brake the truck still drives at " + speed);
            passenger.report();
        }
        keys(scene, id, isDriver, 0);
    }

    /** Puts a truck at the start of the road, with the tested player or a guest at the wheel. */
    private static UUID truckOf(VehicleScene scene, @Nullable VehicleGuest driver) {
        if (driver == null) {
            return parked(scene, VehicleKind.TRUCK, 0, 0);
        }
        UUID id = VehicleRun.placed(scene, VehicleKind.TRUCK, onField(0, 0), EAST, 1);
        scene.seat(id, 0, driver);
        scene.stand(onField(50, 14), onField(50, 0));
        scene.settle();
        return id;
    }

    private static String seenBy(boolean isDriver) {
        return isDriver ? "by the driver" : "from beside the road";
    }

    /**
     * Puts the guest on the deck. The client draws a player who jumps to another place as one who
     * slides there, and he comes from far away, so the drive waits until he has arrived.
     */
    private static void comeAboard(VehicleScene scene, UUID id, VehicleGuest guest) {
        Vec3 place = scene.point(id, GUEST_FORWARD, GUEST_LEFT, DECK);
        scene.change(level -> guest.setPos(place));
        UUID name = guest.getUUID();
        scene.until(
                "the guest is on the deck",
                60,
                client -> {
                    Player drawn = client.level.getPlayerByUUID(name);
                    return drawn != null && drawn.position().closerThan(place, 0.02);
                });
    }

    /** The driver sees his truck from behind, somebody else sees it from beside the road. */
    private static void photograph(
            VehicleRun run, VehicleRun.Moment now, Consumer<NativeImage> cell) {
        VehicleEntity truck = now.car();
        if (truck.isLocalInstanceAuthoritative()) {
            run.pictureOutside(now.client(), cell, truck.getYRot() + 35, 20);
        } else {
            run.pictureFrom(
                    now.client(),
                    cell,
                    VehicleRun.beside(truck, 1, -11, 4),
                    VehicleRun.beside(truck, -4, 0, 2));
        }
    }

    // ---- A cow and a Gallimimus on the deck ----

    private static void animalsOnTheDeck(VehicleScene scene, VehicleGuest driver) {
        JudgeSheet sheet =
                new JudgeSheet(
                        "f115_deck_animals",
                        2,
                        List.of("driver_fast", "driver_turn", "beside_fast", "beside_turn"));
        part(
                scene,
                "a cow and a Gallimimus on the deck, for the driver",
                () -> animalsRideOnTheDeck(scene, null, sheet));
        part(
                scene,
                "a cow and a Gallimimus on the deck, from beside the road",
                () -> animalsRideOnTheDeck(scene, driver, sheet));
        scene.part("the sheet of the animals", () -> sheet.save(scene));
    }

    /**
     * Drives a truck with a cow and a Gallimimus on its deck. Both are drawn at their places there,
     * and their legs stand.
     *
     * @param driver as in {@link #anotherPlayerStaysOnTheDeck}
     */
    private static void animalsRideOnTheDeck(
            VehicleScene scene, @Nullable VehicleGuest driver, JudgeSheet sheet) {
        boolean isDriver = driver == null;
        UUID id = truckOf(scene, driver);
        List<DeckAnimal> animals =
                List.of(
                        onTheDeck(scene, id, EntityTypes.COW, COW_PLACE, false),
                        onTheDeck(scene, id, EntityInit.GALLIMIMUS.get(), DINOSAUR_PLACE, false),
                        onTheDeck(scene, id, EntityInit.GALLIMIMUS.get(), SLEEPER_PLACE, true));
        String view = isDriver ? "driver_" : "beside_";
        double top = VehicleRun.topSpeed(VehicleKind.TRUCK);
        try (VehicleRun run =
                new VehicleRun(scene, id, "animals on the deck, seen " + seenBy(isDriver))) {
            keys(scene, id, isDriver, CarInput.GAS);
            scene.rollAt(id, top);
            // The way onto the drawn deck takes some ticks, and so does the end of a walk.
            run.ticks(20, now -> {});
            double[] farthest = {0};
            run.ticks(
                    30,
                    now -> {
                        for (DeckAnimal animal : animals) {
                            farthest[0] = Math.max(farthest[0], look(run, now, animal));
                        }
                    });
            run.ticks(1, now -> photograph(run, now, sheet.cell(view + "fast")));
            checkOnTheServer(run, animals);
            keys(scene, id, isDriver, CarInput.GAS | CarInput.LEFT);
            run.ticks(19, now -> lookAtTheSleeper(run, now, animals.getLast()));
            run.ticks(1, now -> photograph(run, now, sheet.cell(view + "turn")));
            checkOnTheServer(run, animals);
            Constants.LOG.info(
                    "RESULT V19: at {} blocks/s {}, up to {} blocks off their places",
                    top,
                    run.name,
                    farthest[0]);
        } finally {
            scene.change(level -> animals.forEach(animal -> level.getEntity(animal.id).discard()));
        }
        keys(scene, id, isDriver, 0);
    }

    /** An animal of the scene and its place on the truck. */
    private record DeckAnimal(UUID id, VehicleSpec.Point place) {}

    /** Puts an animal with no will of its own on the deck and waits until the client has it. */
    private static DeckAnimal onTheDeck(
            VehicleScene scene,
            UUID truck,
            EntityType<? extends Animal> type,
            VehicleSpec.Point point,
            boolean sleeps) {
        Vec3 place = scene.point(truck, point.forward(), point.left(), point.up());
        UUID[] id = new UUID[1];
        scene.change(level -> {
            Animal animal = type.create(level, EntitySpawnReason.COMMAND);
            animal.snapTo(place.x, place.y, place.z, EAST, 0);
            animal.setYBodyRot(EAST);
            animal.setYHeadRot(EAST);
            if (animal instanceof Dinosaur dinosaur) {
                dinosaur.prepareSpawn(DefaultBase.cleanGenome(dinosaur.getType()), 1);
                dinosaur.getEntityData().set(Dinosaur.IS_RESTING_STATE, sleeps);
            }
            animal.removeFreeWill();
            level.addFreshEntity(animal);
            id[0] = animal.getUUID();
        });
        scene.until(
                "the animal is on the deck",
                60,
                client -> {
                    Entity drawn = client.level.getEntity(id[0]);
                    return drawn != null && drawn.position().closerThan(place, 0.02);
                });
        return new DeckAnimal(id[0], point);
    }

    /**
     * Checks that an animal is drawn at its place on the drawn truck and that it does not walk.
     *
     * @return how far it is off its place, at the most
     */
    private static double look(VehicleRun run, VehicleRun.Moment now, DeckAnimal rider) {
        if (!(now.client().level.getEntity(rider.id) instanceof LivingEntity animal)) {
            run.check(false, now.tick(), "the client does not have the animal");
            return Double.POSITIVE_INFINITY;
        }
        double most = 0;
        for (float partialTick : new float[] {0.33F, 0.67F, 1}) {
            var drawn = now.client().getEntityRenderDispatcher().extractEntity(animal, partialTick);
            Vec3 wanted = VehicleRun.inWorld(now.car(), rider.place, partialTick);
            most = Math.max(most, wanted.distanceTo(new Vec3(drawn.x, drawn.y, drawn.z)));
            run.check(
                    drawn instanceof LivingEntityRenderState living
                            && living.walkAnimationSpeed < LEGS_STAND,
                    now.tick(),
                    animal + " walks on the deck");
        }
        run.check(most < NEAR_ITS_PLACE, now.tick(), animal + " is " + most + " off its place");
        if (animal instanceof Dinosaur dinosaur) {
            Set<String> clips = AnimalScene.clips(dinosaur);
            run.check(
                    clips.stream().noneMatch(clip -> clip.contains("walk") || clip.contains("run")),
                    now.tick(),
                    animal + " plays " + clips);
        }
        return most;
    }

    /** The truck turns under it, and the client turns no sleeping animal by itself. */
    private static void lookAtTheSleeper(
            VehicleRun run, VehicleRun.Moment now, DeckAnimal sleeper) {
        if (now.client().level.getEntity(sleeper.id) instanceof Dinosaur animal) {
            double off = Mth.degreesDifferenceAbs(animal.yBodyRot, now.car().getYRot());
            run.check(animal.isResting(), now.tick(), "it does not sleep");
            run.check(
                    off < ALONG_THE_TRUCK, now.tick(), "it lies " + off + " degrees off the truck");
        }
    }

    /** What the client draws says something only while the real animals are at their places. */
    private static void checkOnTheServer(VehicleRun run, List<DeckAnimal> animals) {
        for (DeckAnimal animal : animals) {
            VehicleSpec.Point wanted = animal.place;
            VehicleSpec.Point place =
                    run.scene.onServer(
                            run.id,
                            truck ->
                                    VehicleRun.onVehicle(
                                            truck,
                                            truck.level().getEntity(animal.id).position(),
                                            END_OF_TICK));
            double off =
                    Math.hypot(place.forward() - wanted.forward(), place.left() - wanted.left());
            run.check(
                    off < 0.1 && Math.abs(place.up() - wanted.up()) < 0.1,
                    "on the server it is at " + place + ", not at " + wanted);
        }
    }

    private static void keys(VehicleScene scene, UUID id, boolean isDriver, int bits) {
        if (!isDriver) {
            scene.guestKeys(id, bits);
            return;
        }
        scene.releaseAll();
        CarInput input = CarInput.ofBits(bits);
        if (input.gas()) {
            scene.hold(VehicleKeys.GAS);
        }
        if (input.brake()) {
            scene.hold(VehicleKeys.BRAKE);
        }
        if (input.steer() > 0) {
            scene.hold(VehicleKeys.LEFT);
        }
    }

    /**
     * Does on the server what the client of a player on the deck does, and looks how he is drawn.
     */
    private static final class Passenger {
        /** Where the truck was in one tick. */
        private record Place(Vec3 at, float yaw) {}

        private final VehicleRun run;
        private final VehicleGuest guest;
        private final Deque<Place> places = new ArrayDeque<>();
        private boolean watches;
        private int ticks;
        private double farthest;

        Passenger(VehicleRun run, VehicleGuest guest) {
            this.run = run;
            this.guest = guest;
        }

        /** Rides on for some ticks, and takes a picture in the last one. */
        void ride(int count, @Nullable Consumer<NativeImage> cell) {
            for (int i = 1; i <= count; i++) {
                boolean isLast = i == count;
                this.run.scene.change(this::moveOn);
                this.run.ticks(
                        1,
                        now -> {
                            if (this.watches) {
                                look(now);
                            }
                            if (isLast && cell != null) {
                                photograph(this.run, now, cell);
                            }
                        });
            }
        }

        private void moveOn(ServerLevel level) {
            VehicleEntity truck = VehicleScene.vehicle(level, this.run.id);
            this.places.addLast(new Place(truck.position(), truck.getYRot()));
            if (this.places.size() > LATE_TICKS) {
                this.places.removeFirst();
            }
            Place late = this.places.getFirst();
            this.guest.setPos(
                    late.at.add(
                            VehicleSpec.offsetX(GUEST_FORWARD, GUEST_LEFT, late.yaw),
                            DECK,
                            VehicleSpec.offsetZ(GUEST_FORWARD, GUEST_LEFT, late.yaw)));
            this.guest.setDeltaMovement(Vec3.ZERO);
            // His client tells his place when it changes, and once a second.
            if (this.ticks++ % 20 == 0) {
                new DeckPlacePayload(
                                truck.getId(),
                                true,
                                (float) GUEST_FORWARD,
                                (float) GUEST_LEFT,
                                (float) DECK)
                        .handle(this.guest);
            }
        }

        private void look(VehicleRun.Moment now) {
            Player player = now.client().level.getPlayerByUUID(this.guest.getUUID());
            this.run.check(player != null, now.tick(), "the client does not have him");
            if (player == null) {
                return;
            }
            for (float partialTick : new float[] {0.33F, 0.67F, 1}) {
                DrawnFigure drawn = DrawnFigure.of(now.client(), player, now.car(), partialTick);
                double feet = drawn.least(name -> name.endsWith("_leg"), VehicleSpec.Point::up);
                double forward = middle(drawn, VehicleSpec.Point::forward);
                double left = middle(drawn, VehicleSpec.Point::left);
                double off = Math.hypot(forward - GUEST_FORWARD, left - GUEST_LEFT);
                this.farthest = Math.max(this.farthest, off);
                this.run.check(
                        off < 0.4 && Math.abs(feet - DECK) < 0.25,
                        now.tick(),
                        "at "
                                + partialTick
                                + " of the tick he is drawn "
                                + forward
                                + " ahead and "
                                + left
                                + " to the left, with his feet at "
                                + feet);
            }
        }

        private static double middle(DrawnFigure drawn, ToDoubleFunction<VehicleSpec.Point> value) {
            return (drawn.least(name -> name.equals("body"), value)
                            + drawn.most(name -> name.equals("body"), value))
                    / 2;
        }

        void report() {
            Constants.LOG.info(
                    "Playtest deck, {}: drawn up to {} blocks from his place on the deck",
                    this.run.name,
                    this.farthest);
        }
    }
}
