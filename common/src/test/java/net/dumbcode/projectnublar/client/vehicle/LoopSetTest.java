package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleNoise;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What a player hears of one vehicle, tick by tick. A sound engine with no device stands in for the
 * game's own. The numbers of the engine come from the page of Task 2: idle volume 1 minus the gas,
 * driving volume the gas, pitch 0.8 at rest and 0.25 more with full gas.
 */
class LoopSetTest {
    private static final String IDLE = "vehicle.jeep_engine.idle";
    private static final String DRIVING = "vehicle.jeep_engine.driving";
    private static final String START = "vehicle.jeep_starts_and_stops.start";
    private static final String STOP = "vehicle.jeep_starts_and_stops.stop";
    private static final String SKID = "vehicle.drift_on_road.drift";
    private static final String GRASS = "vehicle.drift_and_drive_on_grass.grass";
    private static final String DIRT = "vehicle.drift_and_drive_on_dirt.dirt";
    private static final String SAND = "vehicle.drift_and_drive_on_sand.sand";
    private static final String MUD = "vehicle.drift_and_drive_on_mud.mud";
    private static final String WIND = "vehicle.slipstream.wind";
    private static final String BOOST = "vehicle.boost.play";
    private static final String LANDING = "vehicle.landing.play";
    private static final String HEAVY_LANDING = "vehicle.landing.heavy";
    private static final String HORN = "vehicle.jeep_horn.loop";

    /** The horn of the server is 1.17 seconds long. */
    private static final int FIRST_HORN_TICKS = 24;

    /** No volume may change by more than this in a tick: 0.25 by the gas and 0.125 by a fade. */
    private static final double LARGEST_STEP = 0.375;

    private static final double EXACT = 1.0E-6;

    private final FakeEngine engine = new FakeEngine();
    private final LoopSet loops = new LoopSet(engine);
    private final LoopSet.Tick car = new LoopSet.Tick();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void aParkedJeepBesideThePlayerForASecond() {
        car.kind = VehicleKind.JEEP;
        car.fromCamera = 4.0;
        car.fromPlayer = 4.0;
        car.topSpeed = 28.0;
        car.windOn = true;
        run(25);
        assertEquals(List.of(), engine.started);
    }

    // ---- The engine ----

    @Test
    void tenSwitchesBetweenGasAndCoastingLeaveOneLoopOfEachKind() {
        car.engineOn = true;
        for (int change = 0; change < 10; change++) {
            car.bits = change % 2 == 0 ? CarModel.GAS : 0;
            for (int tick = 0; tick < 7; tick++) {
                run(1);
                assertEquals(1, engine.playing(IDLE).size());
                assertEquals(1, engine.playing(DRIVING).size());
                assertEquals(2, loops.live());
            }
        }
        assertEquals(1, engine.count(IDLE));
        assertEquals(1, engine.count(DRIVING));
    }

    @Test
    void fullGasAtRestGivesTheDrivingLoopItsVolume() {
        startEngine();
        assertEquals(1.0, engine.volume(IDLE), EXACT);
        assertEquals(0.0, engine.volume(DRIVING), EXACT);
        assertEquals(0.8, engine.pitch(IDLE), 1.0E-3);

        car.bits = CarModel.GAS;
        run(20);
        assertEquals(0.0, engine.volume(IDLE), EXACT);
        assertEquals(1.0, engine.volume(DRIVING), EXACT);
        assertEquals(1.05, engine.pitch(DRIVING), 1.0E-3);
    }

    @Test
    void theEngineStartsInSilenceAndNoVolumeJumps() {
        car.engineOn = true;
        car.bits = CarModel.GAS;
        run(1);
        assertEquals(0.0, engine.volume(IDLE), EXACT);
        assertEquals(0.0, engine.volume(DRIVING), EXACT);
        run(30);
        car.bits = 0;
        run(30);
        car.engineOn = false;
        run(10);
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    @Test
    void theLoopsEndSoonAfterTheDriverGetsOutAndTheClipsPlayOnce() {
        startEngine();
        car.engineOn = false;
        run(8);
        assertEquals(List.of(), engine.playing(IDLE));
        assertEquals(List.of(), engine.playing(DRIVING));
        assertEquals(0, loops.live());
        assertEquals(1, engine.count(START));
        assertEquals(1, engine.count(STOP));
    }

    @Test
    void anotherDriverInTheSameTickGoesOnWithTheSameLoops() {
        startEngine();
        car.drives = true;
        run(5);
        car.drives = false;
        run(5);
        assertEquals(1, engine.count(IDLE));
        assertEquals(1, engine.count(START));
        assertEquals(0, engine.count(STOP));
        assertEquals(1.0, engine.volume(IDLE), EXACT);
    }

    /** The clip of the starting engine is 3.4 seconds long. */
    @Test
    void aDriverWhoGetsOutAtOnceEndsTheSoundOfTheStartingEngine() {
        car.engineOn = true;
        run(3);
        assertEquals(1, engine.playing(START).size());
        car.engineOn = false;
        run(8);
        assertEquals(List.of(), engine.playing(START));
        assertEquals(1, engine.playing(STOP).size());
    }

    /** A changed client can change its seat in each tick, and each time the engine turns. */
    @Test
    void aDriverWhoJumpsInAndOutGivesOneStartAndOneStopPerSecond() {
        for (int tick = 0; tick < 60; tick++) {
            car.engineOn = tick % 2 == 0;
            run(1);
        }
        assertEquals(3, engine.count(START));
        assertEquals(3, engine.count(STOP));
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    @Test
    void aVehicleThatComesIntoViewWithItsDriverDoesNotStartItsEngineAgain() {
        FakeEngine another = new FakeEngine();
        LoopSet newcomer = new LoopSet(another);
        for (int tick = 0; tick < 30; tick++) {
            car.engineOn = tick >= 2;
            newcomer.step(car);
            another.tick();
        }
        assertEquals(0, another.count(START));
        assertEquals(1.0, another.volume(IDLE), EXACT);
    }

    /** The door tells of him in the same tick as his seat, or one tick before it. */
    @Test
    void aDriverWhoGetsInAndOutRightAfterTheVehicleHasAppearedStartsAndStopsTheEngine() {
        for (int in : new int[] {1, 2, 10, 18}) {
            for (int late = 0; late <= 1; late++) {
                FakeEngine another = new FakeEngine();
                LoopSet newcomer = new LoopSet(another);
                int out = in + 7;
                for (int tick = 0; tick < 40; tick++) {
                    if (tick == in || tick == out) {
                        newcomer.event(VehicleEntity.EVENT_DOOR_LEFT);
                    }
                    car.engineOn = tick >= in + late && tick < out + late;
                    newcomer.step(car);
                    another.tick();
                }
                String when = "in at tick " + in + ", the seat " + late + " later";
                assertEquals(1, another.count(START), when);
                assertEquals(1, another.count(STOP), when);
            }
        }
    }

    @Test
    void theTruckHasSoundsOfItsOwn() {
        car.kind = VehicleKind.TRUCK;
        startEngine();
        assertEquals(1, engine.playing("vehicle.truck_engine.idle").size());
        assertEquals(1, engine.playing("vehicle.truck_engine.driving").size());
        assertEquals(1, engine.count("vehicle.truck_starts_and_stops.start"));
        assertEquals(0, engine.count(IDLE));
    }

    // ---- The end of a loop ----

    @Test
    void aDroppedLoopStartsAgain() {
        startEngine();
        engine.playing.clear();
        run(2);
        assertEquals(1, engine.playing(IDLE).size());
        assertEquals(1, engine.playing(DRIVING).size());
        assertEquals(2, engine.count(IDLE));
        run(12);
        assertEquals(1.0, engine.volume(IDLE), EXACT);
        assertEquals(1, engine.playing(IDLE).size());
    }

    @Test
    void anEngineThatRefusesALoopIsAskedOnceInTwentyTicks() {
        engine.refuses = true;
        car.engineOn = true;
        run(60);
        assertEquals(3, engine.count(IDLE));
        engine.refuses = false;
        run(30);
        assertEquals(4, engine.count(IDLE));
        assertEquals(1.0, engine.volume(IDLE), EXACT);
    }

    /** Nobody ticks a vehicle that was removed, is out of range or in another level. */
    @Test
    void removingTheVehicleEndsItsLoops() {
        car.bits = CarModel.CHARGE_SMALL;
        startEngine();
        assertFalse(engine.playing.isEmpty());
        for (int tick = 0; tick < 7; tick++) {
            engine.tick();
        }
        assertEquals(List.of(), engine.playing);
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    @Test
    void aVehicleThatTicksAgainHasItsLoopsAgain() {
        startEngine();
        for (int tick = 0; tick < 7; tick++) {
            engine.tick();
        }
        run(25);
        assertEquals(1, engine.playing(IDLE).size());
        assertEquals(1.0, engine.volume(IDLE), EXACT);
    }

    @Test
    void aVehicleFarAwayPlaysNothing() {
        car.fromCamera = 45.0;
        startEngine();
        assertEquals(List.of(), engine.started);
        car.fromCamera = 31.0;
        run(12);
        assertEquals(1.0, engine.volume(IDLE), EXACT);
        car.fromCamera = 39.0;
        run(12);
        assertEquals(1, engine.playing(IDLE).size());
        car.fromCamera = 41.0;
        run(8);
        assertEquals(List.of(), engine.playing);
    }

    // ---- Where it is heard ----

    @Test
    void aBystanderHearsTheCarWhereItIsAndARiderInHisEars() {
        car.x = 100.0;
        car.y = 64.0;
        car.z = -20.0;
        startEngine();
        car.x = 101.4;
        run(1);
        VehicleLoop outside = engine.playing(IDLE).getFirst();
        assertFalse(outside.isRelative());
        assertSame(SoundInstance.Attenuation.LINEAR, outside.getAttenuation());
        assertEquals(101.4, outside.getX(), EXACT);
        assertEquals(64.0, outside.getY(), EXACT);
        assertEquals(-20.0, outside.getZ(), EXACT);

        car.inside = true;
        car.fromCamera = 0.0;
        car.fromPlayer = 0.0;
        int most = 0;
        for (int tick = 0; tick < 20; tick++) {
            run(1);
            most = Math.max(most, engine.playing(IDLE).size());
        }
        VehicleLoop inside = engine.playing(IDLE).getFirst();
        assertEquals(1, most, "two idle loops at once");
        assertTrue(inside.isRelative());
        assertSame(SoundInstance.Attenuation.NONE, inside.getAttenuation());
        assertEquals(0.0, inside.getX(), EXACT);
        assertEquals(0.0, inside.getY(), EXACT);
        assertEquals(0.0, inside.getZ(), EXACT);
        assertEquals(1.0, engine.volume(IDLE), EXACT);
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    /** The boost clip is 4 seconds long, and the car drives away with it. */
    @Test
    void whoJumpsOutOfABoostDoesNotKeepItsSoundInHisEars() {
        car.inside = true;
        car.bits = CarModel.BOOST;
        run(5);
        assertEquals(1.0, engine.volume(BOOST), EXACT);
        car.inside = false;
        run(5);
        assertEquals(List.of(), engine.playing(BOOST));
        assertEquals(1, engine.count(BOOST));
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    @Test
    void whoJumpsOutOfADriftHearsItsTyresFromTheRoadAtOnce() {
        car.inside = true;
        car.speed = 20.0;
        car.bits = CarModel.DRIFT_LEFT;
        run(10);
        assertTrue(engine.playing(SKID).getFirst().isRelative());
        car.inside = false;
        run(6);
        assertEquals(1, engine.playing(SKID).size());
        assertFalse(engine.playing(SKID).getFirst().isRelative());
    }

    /** It passes at 28 blocks per second and 3 blocks away, with full gas. */
    @Test
    void aPassingCarSoundsHigherBeforeItPassesThanAfterAndItsPitchGlides() {
        car.engineOn = true;
        car.bits = CarModel.GAS;
        car.speed = 28.0;
        double comes = 0.0;
        double last = 0.0;
        for (int tick = 0; tick <= 40; tick++) {
            double along = -28.0 + 1.4 * tick;
            car.fromPlayer = Math.hypot(along, 3.0);
            car.fromCamera = car.fromPlayer;
            run(1);
            double pitch = engine.pitch(DRIVING);
            double step = tick == 0 ? 0.0 : Math.abs(pitch - last);
            assertTrue(step < 0.0501, "a step of " + step + " at " + along + " blocks");
            comes = tick == 12 ? pitch : comes;
            last = pitch;
        }
        // 1.2 x (1 + 1.4 / 17) and 1.2 x (1 - 1.4 / 17), and a little less beside its way.
        assertEquals(1.295, comes, 0.005);
        assertEquals(1.101, last, 0.002);
    }

    @Test
    void eachSoundFollowsTheSliderForNeutralCreatures() {
        car.bits = CarModel.GAS | CarModel.BOOST | CarModel.DRIFT_LEFT | VehicleEntity.WINCH_PULL;
        car.speed = 20.0;
        startEngine();
        car.ground = GroundKind.GRASS;
        loops.event(VehicleEntity.EVENT_DOOR_LEFT);
        run(20);
        assertTrue(engine.started.size() >= 8, engine.started.toString());
        for (VehicleLoop sound : engine.started) {
            assertSame(SoundSource.NEUTRAL, sound.getSource(), sound.toString());
        }
    }

    // ---- The tyres ----

    @Test
    void aDriftLongerThanTheClipStartsASecondClipAtTickThirtyFive() {
        car.speed = 20.0;
        car.bits = CarModel.DRIFT_RIGHT;
        run(35);
        assertEquals(1, engine.count(SKID));
        run(1);
        assertEquals(2, engine.count(SKID));
        assertEquals(2, engine.playing(SKID).size());
        for (VehicleLoop clip : engine.playing(SKID)) {
            assertTrue(clip.pitchNow() >= 0.95 && clip.pitchNow() <= 1.05, "" + clip.pitchNow());
            assertFalse(clip.isLooping());
        }
        run(34);
        assertEquals(2, engine.count(SKID));
        run(1);
        assertEquals(3, engine.count(SKID));
    }

    @Test
    void theTyresAreSilentSoonAfterTheDrift() {
        car.speed = 20.0;
        car.bits = CarModel.DRIFT_LEFT;
        run(6);
        assertEquals(1.0, engine.volume(SKID), EXACT);
        car.bits = 0;
        run(6);
        assertEquals(List.of(), engine.playing(SKID));
    }

    @Test
    void aLockedWheelAndAHardBrakeSquealOnARoadOnlyWhileTheCarRollsOnIt() {
        car.speed = 20.0;
        car.bits = CarModel.WHEELS_LOCKED;
        assertTrue(squeals());
        car.bits = CarModel.HARD_BRAKE;
        assertTrue(squeals());
        car.bits = CarModel.BRAKING;
        assertFalse(squeals());
        // The handbrake of a parked car.
        car.speed = 0.0;
        car.bits = CarModel.WHEELS_LOCKED;
        assertFalse(squeals());
        car.speed = 20.0;
        car.bits = CarModel.DRIFT_LEFT | CarModel.AIR;
        assertFalse(squeals());
        car.bits = CarModel.DRIFT_LEFT;
        for (GroundKind ground : GroundKind.values()) {
            car.ground = ground;
            assertEquals(ground == GroundKind.ROAD, squeals(), ground.toString());
        }
    }

    @Test
    void looseGroundMakesNoiseFromOneBlockPerSecondOn() {
        for (GroundKind ground : GroundKind.values()) {
            car.ground = ground;
            boolean loose = ground != GroundKind.ROAD && ground != GroundKind.ICE;
            car.speed = 1.1;
            run(15);
            assertEquals(loose ? 1 : 0, loops.live(), ground.toString());
            car.speed = 0.9;
            run(15);
            assertEquals(0, loops.live(), ground.toString());
        }
        car.ground = GroundKind.DIRT;
        car.speed = 14.0;
        run(15);
        assertEquals(1.0, engine.volume(DIRT), EXACT);
        car.speed = 7.0;
        run(2);
        assertEquals(0.5, engine.volume(DIRT), EXACT);
        car.bits = CarModel.AIR;
        run(8);
        assertEquals(List.of(), engine.playing(DIRT));
    }

    /** It rolls from one ground onto the next one: the one noise goes while the other one comes. */
    @Test
    void grassSandAndMudEachHaveTheirEventAndRoadHasNone() {
        car.speed = 14.0;
        assertGroundSounds(GroundKind.GRASS, GRASS);
        assertGroundSounds(GroundKind.SAND, SAND);
        assertGroundSounds(GroundKind.MUD, MUD);
        assertGroundSounds(GroundKind.DIRT, DIRT);
        car.ground = GroundKind.ROAD;
        run(15);
        assertEquals(List.of(), engine.playing);
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    private void assertGroundSounds(GroundKind ground, String event) {
        car.ground = ground;
        run(15);
        assertEquals(1, engine.playing.size(), ground.toString());
        assertEquals(1.0, engine.volume(event), EXACT);
    }

    /** A car at full speed hits a wall: the noise of the ground goes, but not in one step. */
    @Test
    void aDeadStopDoesNotCutTheNoiseOfTheGround() {
        car.ground = GroundKind.DIRT;
        car.speed = 28.0;
        run(15);
        assertEquals(1.0, engine.volume(DIRT), EXACT);
        car.speed = 2.0;
        run(15);
        assertEquals(0.3, engine.volume(DIRT), EXACT);
        car.speed = 28.0;
        run(15);
        car.speed = 0.0;
        run(8);
        assertEquals(List.of(), engine.playing(DIRT));
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    // ---- The wind and the winch ----

    @Test
    void theWindOfASlipstreamIsForTheRidersOnly() {
        car.bits = CarModel.SLIPSTREAM;
        run(15);
        assertEquals(0, engine.count(WIND));
        car.inside = true;
        run(15);
        assertEquals(1.0, engine.volume(WIND), EXACT);
        car.bits = 0;
        run(8);
        assertEquals(List.of(), engine.playing(WIND));
    }

    @Test
    void withTheSlipstreamSoundOffNoWindLoopStartsAndARunningOneEnds() {
        car.inside = true;
        car.windOn = false;
        car.bits = CarModel.SLIPSTREAM;
        run(15);
        assertEquals(0, engine.count(WIND));
        car.windOn = true;
        run(15);
        assertEquals(1, engine.playing(WIND).size());
        car.windOn = false;
        run(8);
        assertEquals(List.of(), engine.playing(WIND));
    }

    @Test
    void theWinchRunsWhileItPulls() {
        car.bits = VehicleEntity.WINCH_PULL;
        run(15);
        assertEquals(1.0, engine.volume("vehicle.winch.winch"), EXACT);
        car.bits = 0;
        run(8);
        assertEquals(List.of(), engine.playing("vehicle.winch.winch"));
    }

    // ---- The horn ----

    @Test
    void whileTheHornBitIsOnTheHornPlaysAgainWhenTheFirstOneHasEndedAndStopsWithTheBit() {
        car.bits = VehicleNoise.HORN;
        run(FIRST_HORN_TICKS);
        assertEquals(0, engine.count(HORN), "the horn of the server still sounds");
        run(1);
        assertEquals(1.0, engine.volume(HORN), EXACT);
        // The game plays the clip again each time it ends.
        assertTrue(engine.playing(HORN).getFirst().isLooping());
        run(100);
        assertEquals(1, engine.count(HORN));
        car.bits = 0;
        run(6);
        assertEquals(List.of(), engine.playing);
    }

    /** The server plays the one horn of a tap. */
    @Test
    void aTapStartsNoClientHorn() {
        for (int ticksHeld : new int[] {1, 5, FIRST_HORN_TICKS}) {
            car.bits = VehicleNoise.HORN;
            run(ticksHeld);
            car.bits = 0;
            run(40);
        }
        assertEquals(List.of(), engine.started);
    }

    /** The server has played no horn for the second press: only the end of the first one counts. */
    @Test
    void aShortHonkAndThenALongOneLeaveNoGap() {
        car.bits = VehicleNoise.HORN;
        run(3);
        car.bits = 0;
        run(3);
        car.bits = VehicleNoise.HORN;
        run(FIRST_HORN_TICKS - 6);
        assertEquals(0, engine.count(HORN));
        run(1);
        assertEquals(1, engine.playing(HORN).size());
    }

    /** The game takes the reach of a sound from its volume at the start: 2 is 32 blocks. */
    @Test
    void theHornOfATruckGoesOnWithTheVolumeOfItsFirstOne() {
        car.kind = VehicleKind.TRUCK;
        car.bits = VehicleNoise.HORN;
        run(22);
        assertEquals(List.of(), engine.started);
        loops.step(car);
        assertEquals(2.0, engine.volume("vehicle.truck_horn.loop"), EXACT);
    }

    // ---- The short sounds ----

    /** The bit goes off for one tick when a new boost replaces a running one. */
    @Test
    void eachBoostIsOneSound() {
        car.bits = CarModel.BOOST;
        run(20);
        assertEquals(1, engine.count(BOOST));
        car.bits = 0;
        run(1);
        car.bits = CarModel.BOOST;
        run(20);
        assertEquals(2, engine.count(BOOST));
    }

    /** The bit of a changed client can go on in every second tick. */
    @Test
    void aBoostInEverySecondTickIsOneSoundPerSecond() {
        for (int tick = 0; tick < 60; tick++) {
            car.bits = tick % 2 == 0 ? CarModel.BOOST : 0;
            run(1);
        }
        assertEquals(3, engine.count(BOOST));
    }

    /**
     * The nose of a Jeep is at a wall. Its driver holds the gas and lets the brake go twice, 7
     * ticks apart. The model of the car makes the bits, and each boost also pops in the exhaust.
     */
    @Test
    void aSecondBurnoutInTheSameSecondIsHeardToo() {
        CarState atTheWall = new CarState();
        atTheWall.standing = true;
        TestDrive exhaust = new TestDrive(VehicleKind.JEEP, 0.0F);
        List<Integer> boosts = new ArrayList<>();
        List<Integer> pops = new ArrayList<>();
        for (int tick = 0; tick < 20; tick++) {
            boolean brakes = tick < 3 || (tick >= 6 && tick < 9);
            CarInput keys = new CarInput(true, brakes, 0, false);
            CarModel.step(atTheWall, keys, VehicleHandling.JEEP_START, 3.37, 1.0, 1.0, false);
            CarModel.afterMove(atTheWall, 0.0, atTheWall.speed / 20.0, 0.0, 0.0, true);
            car.bits = CarModel.bits(atTheWall, keys);
            int before = engine.count(BOOST);
            run(1);
            if (engine.count(BOOST) > before) {
                boosts.add(tick);
            }
            exhaust.tick.flags = car.bits;
            if (exhaust.go(0.0, 1).backfire(0.0F) == 0.0F) {
                pops.add(tick);
            }
        }
        // The bit goes off for one tick when the second boost replaces the first one.
        assertEquals(List.of(3, 10), boosts);
        assertEquals(boosts, pops);
        assertEquals(1, engine.playing(BOOST).size(), "the first sound has ended softly");
        assertTrue(engine.largestStep <= LARGEST_STEP, "a step of " + engine.largestStep);
    }

    /** The bits of a changed client can say in every second tick that a burnout is over. */
    @Test
    void aBurnoutInEverySecondTickNeverStacksItsSounds() {
        for (int tick = 0; tick < 60; tick++) {
            car.bits = tick % 2 == 0 ? CarModel.BURNOUT : CarModel.BOOST;
            run(1);
            assertTrue(engine.playing(BOOST).size() <= 2, "tick " + tick);
        }
        assertEquals(10, engine.count(BOOST));
    }

    @Test
    void eachStepOfTheChargeClicksOnce() {
        car.bits = CarModel.CHARGE_SMALL;
        run(20);
        assertEquals(1, engine.count("vehicle.drift_charge.small"));
        assertEquals(0, engine.count("vehicle.drift_charge.full"));
        car.bits = CarModel.CHARGE_SMALL | CarModel.CHARGE_FULL;
        run(20);
        assertEquals(1, engine.count("vehicle.drift_charge.small"));
        assertEquals(1, engine.count("vehicle.drift_charge.full"));
    }

    @Test
    void aNewDriverIsNoBoost() {
        run(1);
        car.drives = true;
        car.bits = CarModel.BOOST | CarModel.CHARGE_SMALL;
        run(10);
        assertEquals(List.of(), engine.started);
    }

    @Test
    void aHighFallLandsLouderThanAHopAndNeverAboveOne() {
        car.landing = 0.04;
        run(1);
        car.landing = -1.0;
        run(10);
        car.landing = 0.9;
        run(1);
        assertEquals(1, engine.count(LANDING));
        assertEquals(0.34, engine.of(LANDING).getFirst().volumeNow(), EXACT);
        assertEquals(1, engine.count(HEAVY_LANDING));
        assertEquals(1.0, engine.of(HEAVY_LANDING).getFirst().volumeNow(), EXACT);
    }

    @Test
    void aFallOfSevenTenthsPlaysTheHeavyLanding() {
        car.landing = 0.69;
        run(1);
        assertEquals(1, engine.count(LANDING));
        assertEquals(0, engine.count(HEAVY_LANDING));
        car.landing = -1.0;
        run(10);
        car.landing = 0.7;
        run(1);
        assertEquals(1, engine.count(LANDING));
        assertEquals(1, engine.count(HEAVY_LANDING));
    }

    /** A changed client can tell a landing in each tick. */
    @Test
    void aLandingInEachTickIsOneSoundInFiveTicks() {
        car.landing = 0.5;
        run(20);
        assertEquals(4, engine.count(LANDING));
    }

    @Test
    void aDoorClosesWhenTheSoundOfItsOpeningIsOver() {
        assertDoor("vehicle.jeep_door", VehicleKind.JEEP, 18);
        assertDoor("vehicle.truck_door", VehicleKind.TRUCK, 25);
    }

    @Test
    void anOpenDoorDoesNotOpenAgainAndTheOtherDoorIsItsOwn() {
        loops.event(VehicleEntity.EVENT_DOOR_LEFT);
        run(10);
        loops.event(VehicleEntity.EVENT_DOOR_LEFT);
        run(17);
        assertEquals(1, engine.count("vehicle.jeep_door.open"));
        assertEquals(0, engine.count("vehicle.jeep_door.close"));
        loops.event(VehicleEntity.EVENT_DOOR_RIGHT);
        run(2);
        assertEquals(2, engine.count("vehicle.jeep_door.open"));
        assertEquals(1, engine.count("vehicle.jeep_door.close"));
    }

    @Test
    void aSilentVehicleIsSilent() {
        car.silent = true;
        car.bits = CarModel.GAS | CarModel.DRIFT_LEFT;
        car.speed = 20.0;
        car.landing = 0.5;
        startEngine();
        loops.event(VehicleEntity.EVENT_DOOR_LEFT);
        run(30);
        assertEquals(List.of(), engine.started);
    }

    // ---- Helpers ----

    private void run(int count) {
        for (int tick = 0; tick < count; tick++) {
            loops.step(car);
            engine.tick();
        }
    }

    /** The driver gets in, and the loops are at their volume. */
    private void startEngine() {
        car.engineOn = true;
        run(15);
    }

    private boolean squeals() {
        int before = engine.count(SKID);
        run(4);
        int bits = car.bits;
        car.bits = 0;
        run(8);
        car.bits = bits;
        return engine.count(SKID) > before;
    }

    private void assertDoor(String door, VehicleKind kind, int ticksOpen) {
        car.kind = kind;
        loops.event(VehicleEntity.EVENT_DOOR_LEFT);
        run(ticksOpen);
        assertEquals(1, engine.count(door + ".open"));
        assertEquals(0, engine.count(door + ".close"));
        run(1);
        assertEquals(1, engine.count(door + ".close"));
    }

    /**
     * Plays nothing, but does with the sounds what the engine of the game does: it ticks them after
     * the vehicles and forgets the ones that have ended.
     */
    private static final class FakeEngine implements SoundOut {
        /** The skid clip at its own pitch; the other clips do not matter here. */
        private static final int CLIP_TICKS = 42;

        private final List<VehicleLoop> started = new ArrayList<>();
        private final List<VehicleLoop> playing = new ArrayList<>();
        private final List<Integer> ages = new ArrayList<>();
        private boolean refuses;
        private double largestStep;

        @Override
        public void play(VehicleLoop sound) {
            assertFalse(started.contains(sound), "a sound can play only once");
            started.add(sound);
            ages.add(0);
            if (!refuses) {
                playing.add(sound);
            }
        }

        @Override
        public boolean isActive(VehicleLoop sound) {
            return playing.contains(sound);
        }

        @Override
        public void stop(VehicleLoop sound) {
            largestStep = Math.max(largestStep, playing.contains(sound) ? sound.volumeNow() : 0.0);
            playing.remove(sound);
        }

        private void tick() {
            for (VehicleLoop sound : List.copyOf(playing)) {
                double before = sound.volumeNow();
                sound.tick();
                largestStep = Math.max(largestStep, Math.abs(sound.volumeNow() - before));
                int age = ages.get(started.indexOf(sound)) + 1;
                ages.set(started.indexOf(sound), age);
                if (sound.isStopped()) {
                    largestStep = Math.max(largestStep, before);
                }
                if (sound.isStopped() || (!sound.isLooping() && age >= CLIP_TICKS)) {
                    playing.remove(sound);
                }
            }
        }

        private List<VehicleLoop> of(String event) {
            return pick(started, event);
        }

        private List<VehicleLoop> playing(String event) {
            return pick(playing, event);
        }

        private int count(String event) {
            return of(event).size();
        }

        private double volume(String event) {
            return playing(event).getFirst().volumeNow();
        }

        private double pitch(String event) {
            return playing(event).getFirst().pitchNow();
        }

        private static List<VehicleLoop> pick(List<VehicleLoop> sounds, String event) {
            return sounds.stream()
                    .filter(sound ->
                            sound.getIdentifier().toString().equals("projectnublar:" + event))
                    .toList();
        }
    }
}
