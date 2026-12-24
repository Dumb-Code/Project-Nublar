package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.VehicleView.Mode;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.client.CameraType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a rider sees: where his camera is, where it looks and how wide it is open. */
class VehicleViewTest {
    /** The option "FOV" of a new game, in degrees. */
    private static final int FOV = 70;

    private static final double CLOSE = 0.001;

    /** The start values of both kinds: a pull after 30 ticks, which lasts 40 ticks more. */
    private static final VehicleHandling.Slipstream SLIPSTREAM =
            VehicleHandling.JEEP_START.slipstream();

    /** Any length does: the cars of these tests drive straight on. */
    private static final double WHEELBASE = 3.0;

    /** A car at this place, at yaw 0: its nose points to +z and its left side is +x. */
    private static final double X = 100.0;

    private static final double Y = 64.0;
    private static final double Z = 200.0;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        // The game gives the items their defaults during data loading.
        for (var defaults :
                BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(
                        VanillaRegistries.createLookup())) {
            defaults.apply();
        }
    }

    // ---- The boost ----

    @Test
    void theBoostOpensTheViewByElevenDegreesAtFullEffects() {
        assertEquals(81.0, degrees(1.0F, boosted(0.25, 60), 1.0), 0.01);
        // It opens by 22 % of the rest in each tick: 2.42 degrees in the first one.
        assertEquals(72.42, degrees(1.0F, boosted(0.25, 1), 1.0), 0.01);
        assertEquals(
                76.6, degrees(1.0F, boosted(0.15, 60), 1.0), 0.01, "a slipstream opens it less");
    }

    @Test
    void aBoostOfFiftyPercentStillOpensItByElevenDegrees() {
        assertEquals(81.0, degrees(1.0F, boosted(0.5, 60), 1.0), 0.01);
    }

    @Test
    void byHalfOfThatAtFiftyPercentEffectsAndNotAtAllAtZero() {
        assertEquals(75.5, degrees(1.0F, boosted(0.25, 60), 0.5), 0.01);
        assertEquals(70.0, degrees(1.0F, boosted(0.25, 60), 0.0), 0.0);
    }

    @Test
    void afterTheBoostTheViewIsAsBefore() {
        VehicleView view = new VehicleView();
        open(view, 0.25, 40);
        open(view, 0.0, 60);
        assertEquals(70.0, degrees(1.0F, view.opening(), 1.0), 0.01);
    }

    @Test
    void aDrawnBowKeepsItsOwnZoom() {
        // A bow at full draw takes 15 % off the view: 59.5 degrees.
        assertEquals(59.5, degrees(0.85F, 0.0, 1.0), 0.01);
        assertEquals(70.5, degrees(0.85F, boosted(0.25, 60), 1.0), 0.01);
    }

    @Test
    void withASpeedEffectTheBoostStillAddsElevenDegreesAndNoMore() {
        assertEquals(84.0, degrees(1.2F, 0.0, 1.0), 0.01);
        assertEquals(95.0, degrees(1.2F, boosted(0.25, 60), 1.0), 0.01);
    }

    @Test
    void speedOpensTheOutsideViewByUpToSixDegreesMore() {
        assertEquals(6.0, VehicleView.wantedOpening(0.0, 1.0, true), 1.0E-9);
        assertEquals(3.0, VehicleView.wantedOpening(0.0, -0.5, true), 1.0E-9, "in reverse too");
        assertEquals(17.0, VehicleView.wantedOpening(0.25, 1.25, true), 1.0E-9);
        assertEquals(0.0, VehicleView.wantedOpening(0.0, 1.0, false), 1.0E-9);
        assertEquals(11.0, VehicleView.wantedOpening(0.25, 1.25, false), 1.0E-9);
    }

    @Test
    void aPassengerFeelsTheBoostOfTheDriverAndTheSlipstreamAfterThirtyTicks() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        assertEquals(0.0, seen(0, 1).boostSeen(true, jeep));
        assertEquals(0.25, seen(CarModel.BOOST, 1).boostSeen(true, jeep));
        assertEquals(0.0, seen(CarModel.SLIPSTREAM, 29).boostSeen(true, jeep));

        VehicleView view = seen(CarModel.SLIPSTREAM, 30);
        assertEquals(0.15, view.boostSeen(true, jeep));
        view.watchBoost(CarModel.SLIPSTREAM | CarModel.BOOST, SLIPSTREAM);
        assertEquals(0.25, view.boostSeen(true, jeep));
    }

    @Test
    void aPassengersViewDoesNotDipWhenANewBoostReplacesARunningOne() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        CarInput gas = new CarInput(true, false, 0, false);
        CarState car = new CarState();
        VehicleView view = new VehicleView();
        CarModel.boost(car, 0.25, 40);
        double before = 0.0;
        for (int tick = 1; tick <= 50; tick++) {
            CarModel.step(car, gas, jeep, WHEELBASE, 1.0, 1.0, false);
            if (tick == 20) {
                CarModel.boost(car, 0.25, 40);
            }
            int bits = CarModel.bits(car, gas);
            assertEquals(tick != 20, (bits & CarModel.BOOST) != 0, "the bit in tick " + tick);

            view.watchBoost(bits, SLIPSTREAM);
            view.open(VehicleView.wantedOpening(view.boostSeen(false, jeep), 0.0, false));
            assertTrue(view.opening() > before, "the view closes in tick " + tick);
            before = view.opening();
        }
    }

    @Test
    void aBoostBitThatIsOffForUpToThreeTicksIsNoEndOfTheBoost() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        VehicleView view = seen(CarModel.BOOST, 10);
        for (int tick = 1; tick <= 3; tick++) {
            view.watchBoost(0, SLIPSTREAM);
            assertEquals(0.25, view.boostSeen(true, jeep), "tick " + tick);
        }
        view.watchBoost(0, SLIPSTREAM);
        assertEquals(0.0, view.boostSeen(true, jeep));
    }

    /** Driver and passenger feel the same pull for the same time, also after the leader is gone. */
    @Test
    void aSlipstreamKeepsThePassengersViewOpenForFortyTicksAsThatOfTheDriver() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        VehicleView passenger = new VehicleView();
        CarState car = new CarState();
        car.standing = true;
        for (int tick = 1; tick <= 100; tick++) {
            car.speed = 20.0;
            boolean behindLeader = tick <= 35;
            CarModel.step(car, CarInput.ofBits(0), jeep, 3.37, 1.0, 1.0, behindLeader);
            passenger.watchBoost(behindLeader ? CarModel.SLIPSTREAM : 0, SLIPSTREAM);
            double expected = tick >= 30 && tick <= 75 ? 0.15 : 0.0;
            assertEquals(expected, VehicleView.boostFelt(car, true), "the driver, tick " + tick);
            assertEquals(expected, passenger.boostSeen(true, jeep), "the passenger, tick " + tick);
        }
    }

    /** The server stops the car, and with it the pull; a new driver has none yet either. */
    @Test
    void aPassengersViewClosesInASlipstreamAsSoonAsTheDriverIsGone() {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        int nobody = 0;
        int driver = 7;
        int another = 8;
        for (int next : new int[] {nobody, another, driver}) {
            VehicleView view = new VehicleView();
            for (int tick = 0; tick < 60; tick++) {
                watch(view, driver, CarModel.SLIPSTREAM);
            }
            assertEquals(0.15, view.boostSeen(true, jeep));
            assertEquals(6.6, view.opening(), 0.01);

            // With the same driver the car has only left the slipstream, which pulls on for a time.
            double expected = next == driver ? 0.15 : 0.0;
            for (int tick = 1; tick <= 20; tick++) {
                watch(view, next, 0);
                assertEquals(expected, view.boostSeen(true, jeep), next + ", tick " + tick);
            }
            assertEquals(next == driver ? 6.6 : 0.05, view.opening(), 0.05, "driver " + next);
        }
    }

    /** One tick of a passenger who sits in a car with this driver. */
    private static void watch(VehicleView view, int driver, int flags) {
        view.watchDriver(driver);
        view.watchBoost(flags, SLIPSTREAM);
        double boost = view.boostSeen(true, VehicleHandling.JEEP_START);
        view.open(VehicleView.wantedOpening(boost, 0.0, false));
    }

    /** The view of a passenger who has seen these bits for so many ticks. */
    private static VehicleView seen(int flags, int ticks) {
        VehicleView view = new VehicleView();
        for (int i = 0; i < ticks; i++) {
            view.watchBoost(flags, SLIPSTREAM);
        }
        return view;
    }

    // ---- The setting "slipstream_view" ----

    @Test
    void withTheSlipstreamViewOffASlipstreamDoesNotOpenTheDriversViewAndADriftBoostStillDoes() {
        for (VehicleHandling handling :
                List.of(VehicleHandling.JEEP_START, VehicleHandling.TRUCK_START)) {
            CarState car = new CarState();
            follow(car, handling, 60);
            assertEquals(0.15, car.boostShare, 1.0E-9, "the slipstream pulls all the same");
            assertEquals(0.0, VehicleView.boostFelt(car, false));

            CarModel.boost(car, 0.25, 40);
            assertEquals(0.25, VehicleView.boostFelt(car, false));
            follow(car, handling, 39);
            assertEquals(0.25, VehicleView.boostFelt(car, false), "to the last tick of the boost");

            // The boost is over and the slipstream pulls on.
            follow(car, handling, 1);
            assertEquals(0.15, car.boostShare, 1.0E-9);
            assertEquals(0.0, VehicleView.boostFelt(car, false));
        }
    }

    @Test
    void withTheSlipstreamViewOffAPassengersViewOpensOnlyForTheBoostBit() {
        for (VehicleHandling handling :
                List.of(VehicleHandling.JEEP_START, VehicleHandling.TRUCK_START)) {
            assertEquals(0.0, seen(0, 1).boostSeen(false, handling));
            assertEquals(0.25, seen(CarModel.BOOST, 1).boostSeen(false, handling));

            VehicleView view = seen(CarModel.SLIPSTREAM, 30);
            assertEquals(0.0, view.boostSeen(false, handling));
            assertEquals(0.15, view.boostSeen(true, handling), "the switch alone makes this");
            view.watchBoost(CarModel.SLIPSTREAM | CarModel.BOOST, SLIPSTREAM);
            assertEquals(0.25, view.boostSeen(false, handling));
        }
    }

    @Test
    void withItOnTheViewOpensAsBefore() {
        CarState car = new CarState();
        follow(car, VehicleHandling.JEEP_START, 29);
        assertEquals(0.0, VehicleView.boostFelt(car, true));
        follow(car, VehicleHandling.JEEP_START, 1);
        double pull = VehicleView.boostFelt(car, true);
        assertEquals(0.15, pull);
        assertEquals(76.6, degrees(1.0F, boosted(pull, 60), 1.0), 0.01);

        CarModel.boost(car, 0.25, 40);
        double fired = VehicleView.boostFelt(car, true);
        assertEquals(81.0, degrees(1.0F, boosted(fired, 60), 1.0), 0.01);
    }

    /** Drives with the gas held behind a leader. */
    private static void follow(CarState car, VehicleHandling handling, int ticks) {
        CarInput gas = new CarInput(true, false, 0, false);
        for (int i = 0; i < ticks; i++) {
            CarModel.step(car, gas, handling, WHEELBASE, 1.0, 1.0, true);
        }
    }

    private static double boosted(double share, int ticks) {
        VehicleView view = new VehicleView();
        open(view, share, ticks);
        return view.opening();
    }

    private static void open(VehicleView view, double boost, int ticks) {
        for (int i = 0; i < ticks; i++) {
            view.open(VehicleView.wantedOpening(boost, 0.0, false));
        }
    }

    private static double degrees(float vanilla, double opening, double effects) {
        return FOV * VehicleView.fieldOfView(vanilla, opening, effects, FOV);
    }

    // ---- The driver's view ----

    @Test
    void theDriverSitsBehindAndAboveHisOwnEyes() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        assertTrue(view.place(Mode.WHEEL));
        // Seat −0.43, 0.57 to the left, 1.14 up; eye 1.02 above it; camera 0.6 back and 0.19 up.
        assertPlace(X + 0.57, Y + 2.35, Z - 1.03, view);

        view = at(VehicleKind.JEEP, 90.0F, 0.0, 0.0);
        view.place(Mode.WHEEL);
        // The nose points to −x now, so the rear is +x and the left side is +z.
        assertPlace(X + 1.03, Y + 2.35, Z + 0.57, view);

        view = at(VehicleKind.TRUCK, 0.0F, 0.0, 0.0);
        view.place(Mode.WHEEL);
        assertPlace(X + 0.69, Y + 3.39, Z - 0.5, view);
    }

    @Test
    void theDriverLooksWhereHeTurnsHisHeadAndTheSlideOfADriftComesOnTop() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        view.ride().viewYaw = 10.0F;
        view.ride().viewPitch = 5.0F;
        view.place(Mode.WHEEL);
        assertEquals(10.0F, view.yaw(), CLOSE);
        assertEquals(5.0F, view.pitch(), CLOSE);

        // In a drift to the left the nose points 38 degrees left of the way: 38 less in yaw.
        view.slideTo(-38.0);
        view.ride().partialTick = 0.5F;
        view.place(Mode.WHEEL);
        assertEquals(-9.0F, view.yaw(), CLOSE, "half a tick later");
        view.ride().partialTick = 1.0F;
        view.place(Mode.WHEEL);
        assertEquals(-28.0F, view.yaw(), CLOSE);
    }

    /** The body is up by 18 degrees at the nose, and by 18 at the right side. */
    @Test
    void theDriverCameraTakesAThirdOfThePitchAndAtMostTwoDegreesOfRoll() {
        // Straight ahead at yaw 0, that is to +z: 6 degrees up.
        assertPoint(0.0, 0.1045, 0.9945, tilted(18.0, 0.0, 0.0F, 0.0F, 0, 0, -1));
        // At yaw 90, that is to −x, and there 6 degrees up too.
        assertPoint(-0.9945, 0.1045, 0.0, tilted(18.0, 0.0, 90.0F, 90.0F, 0, 0, -1));
        // The right side of the camera, −x at yaw 0: a third would be 6 degrees, 2 is the limit.
        assertPoint(-0.9994, 0.0349, 0.0, tilted(0.0, 18.0, 0.0F, 0.0F, 1, 0, 0));
        assertPoint(-0.9994, -0.0349, 0.0, tilted(0.0, -18.0, 0.0F, 0.0F, 1, 0, 0));
        // A small roll of 3 degrees gives one degree.
        assertPoint(-0.9998, 0.0175, 0.0, tilted(0.0, 3.0, 0.0F, 0.0F, 1, 0, 0));
        // He looks out to the left, to +x, while the nose is up: the view does not go up or down,
        // and its right side, which is the nose, goes up.
        assertPoint(1.0, 0.0, 0.0, tilted(18.0, 0.0, 0.0F, -90.0F, 0, 0, -1));
        assertPoint(0.0, 0.1045, 0.9945, tilted(18.0, 0.0, 0.0F, -90.0F, 1, 0, 0));
    }

    /** Returns where a direction of the camera points in the world after the tilt. */
    private static Vector3f tilted(
            double pitch, double roll, float carYaw, float viewYaw, float x, float y, float z) {
        VehicleView view = at(VehicleKind.JEEP, carYaw, pitch, roll);
        view.ride().viewYaw = viewYaw;
        assertTrue(view.findTilt(Mode.WHEEL));
        return new Quaternionf(view.tilt())
                .mul(vanillaCamera(viewYaw, 0.0F))
                .transform(new Vector3f(x, y, z));
    }

    /** The rotation that the game's camera has for a yaw and a pitch; it looks along −z. */
    private static Quaternionf vanillaCamera(float yaw, float pitch) {
        return new Quaternionf()
                .rotationYXZ(
                        (float) (Math.PI - Math.toRadians(yaw)),
                        (float) -Math.toRadians(pitch),
                        0.0F);
    }

    @Test
    void theDriverCameraMovesWithTheBodyOnASlope() {
        // The nose is up by 20 degrees: the eye 2.35 up and 1.03 back goes back and down.
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 20.0, 0.0);
        view.place(Mode.WHEEL);
        assertPlace(X + 0.57, Y + 1.858, Z - 1.772, view);
    }

    @Test
    void theDriverCameraGoesWithTheBodyInTheOpenAndStaysUnderACeiling() {
        // The nose is down by 30 degrees: the eye 2.35 up and 1.03 back goes up a little.
        VehicleView view = at(VehicleKind.JEEP, 0.0F, -30.0, 0.0);
        view.place(Mode.WHEEL);
        assertEquals(Y + 2.55, view.y(), 0.02);

        view.ride().highest = 2.45;
        view.place(Mode.WHEEL);
        assertEquals(Y + 2.45, view.y(), CLOSE);
    }

    /** The search reads up to 12 blocks in each frame. */
    @Test
    void onlyTheViewOverTheWheelLooksForACeiling() {
        assertTrue(Mode.WHEEL.needsCeiling());
        assertFalse(Mode.OUTSIDE.needsCeiling());
        assertFalse(Mode.VANILLA.needsCeiling());

        // The two views from outside do not go lower under one that another frame has found.
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        view.ride().highest = 1.0;
        view.place(Mode.OUTSIDE);
        assertPlace(X, Y + 1.57, Z, view);
        view.lookBack();
        assertPlace(X, Y + 2.2, Z - 3.29, view);
    }

    /** The right wheels are on a ledge, and a wall can stand 1.40 to the left of the middle. */
    @Test
    void theDriverCameraStaysInTheCarWhenItLeansTowardAWall() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 24.4);
        view.place(Mode.WHEEL);
        // The eye 0.57 to the left and 2.35 up would go 1.49 to the left.
        assertPlace(X + 1.1, Y + 1.905, Z - 1.03, view);

        // The truck ends 1.815 to the left; the eye would go there.
        view = at(VehicleKind.TRUCK, 0.0F, 0.0, 20.1);
        view.place(Mode.WHEEL);
        assertPlace(X + 1.515, Y + 2.9464, Z - 0.5, view);
    }

    /**
     * A drift with the nose 38 degrees to the left ends at a wall. The heading jumps to the nose in
     * that tick, and the view of the rider turns there over some ticks. The camera looks along the
     * nose before, and it goes on doing so.
     */
    @Test
    void aDriftThatEndsInADeadStopDoesNotTurnTheDriversView() {
        for (VehicleKind kind : VehicleKind.values()) {
            CarState car = new CarState();
            car.standing = true;
            car.speed = 15.0;
            car.drift = 1;
            car.slip = Math.toRadians(38.0);
            VehicleView view = at(kind, 0.0F, 0.0, 0.0);
            view.slideTo(VehicleView.slideOf(car.slip, 0.0));
            view.slideTo(VehicleView.slideOf(car.slip, 0.0));
            view.place(Mode.WHEEL);
            assertEquals(-38.0F, view.yaw(), CLOSE);

            car.oldHeading = car.heading;
            CarModel.afterMove(car, 0.0, 0.75, 0.0, 0.0, true);
            double owed = Math.toDegrees(car.oldHeading - car.heading);
            assertEquals(-38.0, owed, CLOSE, "the heading is at the nose now");
            for (int tick = 0; tick < 20; tick++) {
                // As VehicleDrive turns the riders.
                double turn = CarModel.riderTurn(owed, kind.handling(), kind.spec().wheelbase());
                owed -= turn;
                view.ride().viewYaw += (float) turn;
                view.slideTo(VehicleView.slideOf(car.slip, owed));
                view.place(Mode.WHEEL);
                assertEquals(-38.0F, view.yaw(), 0.01, kind + ", tick " + tick);
            }
            assertEquals(0.0, owed, CLOSE, "the riders have turned to the nose");
        }
    }

    // ---- Outside ----

    @Test
    void theOutsideViewLooksAtTheMiddleOfTheVehicle() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        view.ride().viewYaw = 30.0F;
        view.ride().viewPitch = 20.0F;
        assertTrue(view.place(Mode.OUTSIDE));
        assertPlace(X, Y + 1.57, Z, view);
        assertEquals(30.0F, view.yaw(), CLOSE);
        assertEquals(20.0F, view.pitch(), CLOSE);

        view = at(VehicleKind.TRUCK, 90.0F, 0.0, 0.0);
        view.place(Mode.OUTSIDE);
        assertPlace(X + 4.16, Y + 2.35, Z, view);
    }

    @Test
    void theChaseYawLagsBehindAFastTurn() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        // The car turns right by 10 degrees in a tick, three times; the rider's view goes along.
        float viewYaw = 0.0F;
        double[] lags = {-8.4, -15.456, -21.383};
        for (double lag : lags) {
            viewYaw += 10.0F;
            view.chase(10.0);
            view.ride().viewYaw = viewYaw;
            view.place(Mode.OUTSIDE);
            assertEquals(viewYaw + lag, view.yaw(), CLOSE);
        }
        assertTrue(view.yaw() < viewYaw, "the camera has turned less than the car");

        // Between the last two ticks it moves evenly.
        view.ride().partialTick = 0.5F;
        view.place(Mode.OUTSIDE);
        assertEquals(viewYaw - 18.42, view.yaw(), 0.01);

        view.ride().partialTick = 1.0F;
        for (int i = 0; i < 40; i++) {
            view.chase(0.0);
        }
        view.place(Mode.OUTSIDE);
        assertEquals(viewYaw, view.yaw(), 0.05, "after the turn it is behind the car again");
    }

    @Test
    void theLookBackIsBehindTheTailAndLooksToTheRearAndDown() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        view.lookBack();
        assertPlace(X, Y + 2.2, Z - 3.29, view);
        // To the rear is −z at yaw 0, and 8 degrees down.
        Vector3f way =
                vanillaCamera(view.yaw(), view.pitch()).transform(new Vector3f(0.0F, 0.0F, -1.0F));
        assertPoint(0.0, -0.1392, -0.9903, way);

        view = at(VehicleKind.TRUCK, 90.0F, 0.0, 0.0);
        view.lookBack();
        assertPlace(X + 10.24, Y + 2.35, Z, view);
        way = vanillaCamera(view.yaw(), view.pitch()).transform(new Vector3f(0.0F, 0.0F, -1.0F));
        assertPoint(0.9903, -0.1392, 0.0, way);
    }

    @Test
    void aLandingShakesTheViewByLessThanATenthOfABlockAndFadesOutInAQuarterOfASecond() {
        VehicleView view = new VehicleView();
        assertEquals(0.0, view.shakeUp(1.0F), 0.0);
        view.startShake(0.24);
        assertEquals(0.0832, view.shakeUp(1.0F), CLOSE);
        view.startShake(0.1);
        assertEquals(0.0832, view.shakeUp(1.0F), CLOSE, "a smaller one does not cut it");
        double most = 0.0;
        for (int i = 0; i < 5; i++) {
            view.fadeShake();
            for (float part = 0.0F; part <= 1.0F; part += 0.125F) {
                most = Math.max(most, Math.abs(view.shakeUp(part)));
            }
        }
        assertTrue(most > 0.05 && most <= 0.1, "it was " + most);
        assertEquals(0.0, view.shakeUp(1.0F), 0.0);
    }

    /** The client goes on ticking behind the pause screen of a single-player world. */
    @Test
    void inAPauseTheViewStandsStill() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        view.chase(10.0);
        view.startShake(0.24);
        for (int i = 0; i < 20; i++) {
            view.tick(true, null);
        }
        view.place(Mode.OUTSIDE);
        assertEquals(-8.4F, view.yaw(), CLOSE);
        assertEquals(0.0832, view.shakeUp(1.0F), CLOSE);

        // The game goes on, and nobody rides any more.
        view.tick(false, null);
        view.place(Mode.OUTSIDE);
        assertEquals(0.0F, view.yaw(), CLOSE);
    }

    // ---- Wheel mode ----

    @Test
    void wheelModeEndsWithAnItemInUseAMapInTheHandOrTheLookBackKey() {
        ItemStack nothing = ItemStack.EMPTY;
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        map.set(DataComponents.MAP_ID, new MapId(1));
        boolean free = RiderPose.handsAreFree(false, nothing, nothing);
        boolean eats = RiderPose.handsAreFree(true, new ItemStack(Items.BREAD), nothing);
        boolean reads = RiderPose.handsAreFree(false, map, nothing);

        assertTrue(VehicleView.wheelMode(0, CameraType.FIRST_PERSON, true, free, false));
        assertFalse(VehicleView.wheelMode(0, CameraType.FIRST_PERSON, true, eats, false));
        assertFalse(VehicleView.wheelMode(0, CameraType.FIRST_PERSON, true, reads, false));
        assertFalse(VehicleView.wheelMode(0, CameraType.FIRST_PERSON, true, free, true));
        assertFalse(VehicleView.wheelMode(0, CameraType.FIRST_PERSON, false, free, false));
        assertFalse(VehicleView.wheelMode(0, CameraType.THIRD_PERSON_BACK, true, free, false));
        assertFalse(VehicleView.wheelMode(0, CameraType.THIRD_PERSON_FRONT, true, free, false));
        assertFalse(VehicleView.wheelMode(1, CameraType.FIRST_PERSON, true, free, false));
        assertFalse(VehicleView.wheelMode(-1, CameraType.FIRST_PERSON, true, free, false));
    }

    /** They fly where the player looks, and in a drift the view over the wheel looks elsewhere. */
    @Test
    void wheelModeEndsWithAnItemInAHandThatFliesOffAtTheClick() {
        ItemStack nothing = ItemStack.EMPTY;
        ItemStack torch = new ItemStack(Items.TORCH);
        List<Item> thrown =
                List.of(
                        Items.SNOWBALL,
                        Items.EGG,
                        Items.ENDER_PEARL,
                        Items.EXPERIENCE_BOTTLE,
                        Items.SPLASH_POTION,
                        Items.LINGERING_POTION,
                        Items.WIND_CHARGE,
                        Items.FISHING_ROD);
        for (Item item : thrown) {
            ItemStack stack = new ItemStack(item);
            assertFalse(VehicleView.handsStayOnWheel(false, stack, torch), "main hand: " + item);
            assertFalse(VehicleView.handsStayOnWheel(false, torch, stack), "other hand: " + item);
            // He still sits inside the door, as with any other item that he only holds.
            assertTrue(RiderPose.handsAreFree(false, stack, nothing), item::toString);
        }

        List<Item> carried =
                List.of(Items.BOW, Items.BREAD, Items.TRIDENT, Items.ARROW, Items.FIREWORK_ROCKET);
        for (Item item : carried) {
            ItemStack stack = new ItemStack(item);
            assertTrue(VehicleView.handsStayOnWheel(false, stack, torch), item::toString);
            assertTrue(VehicleView.handsStayOnWheel(false, nothing, stack), item::toString);
            assertFalse(VehicleView.handsStayOnWheel(true, stack, nothing), "in use: " + item);
        }
    }

    @Test
    void theEmptyHandIsGoneAtTheWheelAndInTheLookBackButNotWhileAnItemIsInUse() {
        assertTrue(VehicleView.hidesEmptyHand(true, false, false), "at the wheel");
        assertTrue(VehicleView.hidesEmptyHand(false, true, false), "in the look back");
        assertFalse(VehicleView.hidesEmptyHand(false, true, true), "he eats and looks back");
        assertFalse(VehicleView.hidesEmptyHand(false, false, false), "a passenger looks ahead");
        assertFalse(VehicleView.hidesEmptyHand(false, false, true), "the driver eats");
    }

    @Test
    void outOfWheelModeTheCameraHasNoDriftYawNoTiltAndNoOffset() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 20.0, 20.0);
        view.slideTo(-38.0);
        view.chase(10.0);
        assertFalse(view.place(Mode.VANILLA), "the game's own place and aim stay");
        assertFalse(view.findTilt(Mode.VANILLA));
        assertFalse(view.findTilt(Mode.OUTSIDE));
    }

    // ---- The view turns back to the road ----

    @Test
    void theDriversViewGoesBackToTheRoadSixteenTicksAfterTheMouse() {
        VehicleView view = new VehicleView();
        view.watchMouse(40.0F, 20.0F, 0.0F);
        for (int i = 0; i < 15; i++) {
            view.watchMouse(40.0F, 20.0F, 0.0F);
            assertFalse(view.recentre(true, 10.0, 40.0F, 20.0F, 0.0F, 5.7F), "after " + i);
        }
        view.watchMouse(40.0F, 20.0F, 0.0F);
        assertTrue(view.recentre(true, 10.0, 40.0F, 20.0F, 0.0F, 5.7F));
        assertEquals(29.6F, view.yaw(), CLOSE);
        assertEquals(16.282F, view.pitch(), CLOSE);

        assertFalse(view.recentre(true, 1.0, 40.0F, 20.0F, 0.0F, 5.7F), "too slow");
        assertTrue(view.recentre(true, -3.0, 40.0F, 20.0F, 0.0F, 5.7F), "in reverse");
        view.watchMouse(40.2F, 20.0F, 0.0F);
        assertFalse(view.recentre(true, 10.0, 40.2F, 20.0F, 0.0F, 5.7F), "the mouse moved");
    }

    /** The game does not blend the pitch of a rider: without this the view would go in steps. */
    @Test
    void betweenTwoTicksTheViewGoesBackToTheRoadEvenly() {
        VehicleView view = at(VehicleKind.JEEP, 0.0F, 0.0, 0.0);
        for (int i = 0; i < 20; i++) {
            view.watchMouse(0.0F, 20.0F, 0.0F);
        }
        assertTrue(view.recentre(true, 10.0, 0.0F, 20.0F, 0.0F, 5.7F));
        // The tick has set the rider's pitch to 16.282, which is 3.718 less than before.
        view.ride().viewPitch = 16.282F;
        double[] pitches = {20.0, 19.0705, 18.141, 17.2115, 16.282};
        for (int quarter = 0; quarter <= 4; quarter++) {
            view.ride().partialTick = quarter / 4.0F;
            view.place(Mode.WHEEL);
            assertEquals(pitches[quarter], view.pitch(), CLOSE, "at quarter " + quarter);
        }
        // The mouse stays immediate, and a tick with no turn leaves nothing to blend.
        view.ride().viewPitch = 10.0F;
        assertFalse(view.recentre(false, 10.0, 0.0F, 10.0F, 0.0F, 5.7F));
        view.ride().partialTick = 0.0F;
        view.place(Mode.WHEEL);
        assertEquals(10.0F, view.pitch(), CLOSE);
    }

    @Test
    void aTurnOfTheCarIsNoTurnOfTheMouse() {
        VehicleView view = new VehicleView();
        float yaw = 350.0F;
        view.watchMouse(yaw, 0.0F, 0.0F);
        for (int i = 0; i < 16; i++) {
            yaw += 5.0F;
            view.watchMouse(yaw, 0.0F, 5.0F);
        }
        // The road is at yaw 430 = 70, the view goes the short way there.
        assertTrue(view.recentre(true, 10.0, yaw, 0.0F, 70.0F, 0.0F));
        assertEquals(yaw, view.yaw(), CLOSE);
        assertTrue(view.recentre(true, 10.0, yaw, 0.0F, 80.0F, 0.0F));
        assertEquals(yaw + 2.6F, view.yaw(), CLOSE);
    }

    @Test
    void noRecentreOutOfWheelMode() {
        VehicleView view = rested();
        assertTrue(view.recentre(true, 10.0, 0.0F, 0.0F, 50.0F, 5.7F));
        assertFalse(view.recentre(false, 10.0, 0.0F, 0.0F, 50.0F, 5.7F));
    }

    @Test
    void noRecentreForAPassenger() {
        boolean passenger = VehicleView.wheelMode(1, CameraType.FIRST_PERSON, true, true, false);
        assertFalse(rested().recentre(passenger, 10.0, 0.0F, 0.0F, 50.0F, 5.7F));
    }

    private static VehicleView rested() {
        VehicleView view = new VehicleView();
        for (int i = 0; i < 20; i++) {
            view.watchMouse(0.0F, 0.0F, 0.0F);
        }
        return view;
    }

    @Test
    void theRoadIsSeenALittleFromAboveAndGoesUpWithTheNose() {
        assertEquals(5.7F, VehicleView.restingPitch(VehicleKind.JEEP, 0.0, true), CLOSE);
        assertEquals(8.4F, VehicleView.restingPitch(VehicleKind.TRUCK, 0.0, true), CLOSE);
        // The nose is up by 18 degrees. The camera takes 6 of them itself, 12 are left to look up.
        double nose = Math.toRadians(18.0);
        assertEquals(-6.3F, VehicleView.restingPitch(VehicleKind.JEEP, nose, true), CLOSE);
        // With "driver_view_tilt" off nothing of the car's pitch moves the view.
        assertEquals(5.7F, VehicleView.restingPitch(VehicleKind.JEEP, nose, false), CLOSE);
    }

    // ---- Helpers ----

    /** Returns the view of a rider of a car that has this tilt; he looks along the car. */
    private static VehicleView at(VehicleKind kind, float yaw, double pitch, double roll) {
        BodyMotion motion = new BodyMotion();
        motion.step(
                kind,
                VehicleBonesTest.standing(),
                pose -> VehicleBonesTest.tilted(kind, pose, pitch, roll));
        VehicleView view = new VehicleView();
        VehicleView.Ride ride = view.ride();
        ride.kind = kind;
        ride.pose = motion.pose(1.0F);
        ride.x = X;
        ride.y = Y;
        ride.z = Z;
        ride.yaw = yaw;
        ride.viewYaw = yaw;
        ride.eyeUp = 1.02;
        ride.partialTick = 1.0F;
        return view;
    }

    private static void assertPlace(double x, double y, double z, VehicleView view) {
        assertEquals(x, view.x(), CLOSE, "x");
        assertEquals(y, view.y(), CLOSE, "y");
        assertEquals(z, view.z(), CLOSE, "z");
    }

    private static void assertPoint(double x, double y, double z, Vector3f way) {
        assertEquals(x, way.x, CLOSE, "x");
        assertEquals(y, way.y, CLOSE, "y");
        assertEquals(z, way.z, CLOSE, "z");
    }
}
