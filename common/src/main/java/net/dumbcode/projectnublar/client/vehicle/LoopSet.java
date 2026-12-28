package net.dumbcode.projectnublar.client.vehicle;

import dev.architectury.registry.registries.RegistrySupplier;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleNoise;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * The sounds of one vehicle that this client plays by itself: the engine, the tyres, the wind of a
 * slipstream, the winch, a horn that goes on, and the short sounds of doors, landings, boosts and
 * the drift charge. The horn of each press and the crashes come from the server ({@link
 * VehicleNoise}).
 *
 * <p>There is at most one loop of each kind. A loop glides up and down and ends in silence, and all
 * but that of the horn start in silence. It starts again when the sound engine has dropped it. When
 * the vehicle ticks no more, each sound ends by itself ({@link VehicleLoop}).
 *
 * <p>The car of the local driver sounds after his own car state and keys, with no delay. Every
 * other car sounds after the state bits that its driver sends. Client thread only.
 */
public final class LoopSet {
    /**
     * A vehicle that comes nearer to the camera than this has its sounds on, in blocks. A sound
     * carries 16 blocks, so the loops of a car at full speed are at their volume before anybody can
     * hear them. One that is farther away takes none of the about 250 places that the sound engine
     * of the game has.
     */
    private static final double NEAR = 32.0;

    /** Its sounds go off beyond this. So a car at the border does not start and stop. */
    private static final double FAR = 40.0;

    /**
     * The driver of a vehicle that has just come into view can be known some ticks later than the
     * vehicle. For so many ticks only one who opens a door starts or stops the engine; the engine
     * of any other one runs already.
     */
    private static final int NEWCOMER_TICKS = 20;

    /** Loops glide up in 8 ticks and down in 4. */
    private static final double FADE_IN = 0.125;

    private static final double FADE_OUT = 0.25;

    /** The gas moves the engine by this in a tick. No loop is quicker, also after a dead stop. */
    private static final double VOLUME_STEP = 0.25;

    /** The tyres bite in 2 ticks. */
    private static final double SKID_FADE_IN = 0.5;

    /** A loop that the sound engine refuses, because too many sounds play, waits this long. */
    private static final int TICKS_BETWEEN_STARTS = 20;

    /** The skid clip is 42 ticks long. The next one starts over its end. */
    private static final int SKID_TICKS = 35;

    private static final double LOWEST_SKID_PITCH = 0.95;
    private static final double SKID_PITCH_RANGE = 0.1;

    /** The state bits of tyres that slide. */
    private static final int SKID_BITS =
            CarModel.DRIFT_LEFT
                    | CarModel.DRIFT_RIGHT
                    | CarModel.WHEELS_LOCKED
                    | CarModel.HARD_BRAKE;

    /** Slower than this the tyres are silent, in blocks per second. */
    private static final double ROLLING = 1.0;

    /**
     * The noise of loose ground at walking speed, and the share of the top speed at its loudest.
     */
    private static final double SOFTEST_DIRT = 0.3;

    private static final double LOUDEST_DIRT_SHARE = 0.5;

    /** The volume of a hop. A fall of 0.7 block per tick, from 6 blocks up, has volume 1. */
    private static final double SOFTEST_LANDING = 0.3;

    /** From this fall speed on a landing has the heavy sound, in blocks per tick. */
    private static final double HEAVY_LANDING = 0.7;

    /**
     * The same short sound does not come again before this many ticks. No honest car is quicker,
     * and a changed client could ask for one in each tick.
     */
    private static final int CLIP_GAP_TICKS = 5;

    /**
     * A drift charges for 20 ticks before it gives a boost. Only a burnout gives the next one
     * sooner, and its sound has the gap {@link #CLIP_GAP_TICKS}.
     */
    private static final int BOOST_GAP_TICKS = 20;

    /** The engine starts, and stops, with a sound at most once per second. */
    private static final int IGNITION_GAP_TICKS = 20;

    /** The sounds that each kind of vehicle has for itself. */
    private record Voice(
            RegistrySupplier<SoundEvent> idle,
            RegistrySupplier<SoundEvent> driving,
            RegistrySupplier<SoundEvent> start,
            RegistrySupplier<SoundEvent> stop,
            RegistrySupplier<SoundEvent> doorOpen,
            RegistrySupplier<SoundEvent> doorClose,
            int doorOpenTicks,
            RegistrySupplier<SoundEvent> hornLoop,
            int hornTicks) {
        /** The clip of the opening door is 0.89 seconds long, and that of the horn 1.17. */
        private static final Voice JEEP =
                new Voice(
                        VehicleInit.JEEP_ENGINE_IDLE,
                        VehicleInit.JEEP_ENGINE_DRIVING,
                        VehicleInit.JEEP_STARTS_AND_STOPS_START,
                        VehicleInit.JEEP_STARTS_AND_STOPS_STOP,
                        VehicleInit.JEEP_DOOR_OPEN,
                        VehicleInit.JEEP_DOOR_CLOSE,
                        18,
                        VehicleInit.JEEP_HORN_LOOP,
                        24);

        /** The clip of the opening door is 1.22 seconds long, and that of the horn 1.10. */
        private static final Voice TRUCK =
                new Voice(
                        VehicleInit.TRUCK_ENGINE_IDLE,
                        VehicleInit.TRUCK_ENGINE_DRIVING,
                        VehicleInit.TRUCK_STARTS_AND_STOPS_START,
                        VehicleInit.TRUCK_STARTS_AND_STOPS_STOP,
                        VehicleInit.TRUCK_DOOR_OPEN,
                        VehicleInit.TRUCK_DOOR_CLOSE,
                        25,
                        VehicleInit.TRUCK_HORN_LOOP,
                        22);

        private static Voice of(VehicleKind kind) {
            return switch (kind) {
                case JEEP -> JEEP;
                case TRUCK -> TRUCK;
            };
        }
    }

    /** What one tick of a vehicle says about its sounds. One object is reused. */
    static final class Tick {
        VehicleKind kind = VehicleKind.JEEP;

        /** The place of the vehicle. */
        double x;

        double y;
        double z;

        /** Whether the listener rides it. */
        boolean inside;

        /** The way to the camera, which is the ear of the game, in blocks; 0 for a rider. */
        double fromCamera;

        /**
         * The way to the player, in blocks; 0 for a rider, infinite with no player. The place of
         * the camera is that of the last frame, so it would make the tone of a car tremble.
         */
        double fromPlayer;

        /** Whether the game was told to keep it silent (the tag {@code Silent}). */
        boolean silent;

        /** Whether the local player drives it, so that the bits come from his own car. */
        boolean drives;

        /** The state bits, {@link VehicleEntity#flags()}. */
        int bits;

        boolean engineOn;

        /** Blocks per second, 0 or more also in reverse. */
        double speed;

        double topSpeed = 1.0;

        /** The ground under it; only looked up while a tyre can be heard. */
        GroundKind ground = GroundKind.ROAD;

        /** The fall speed of a landing in this tick, in blocks per tick; below 0 for none. */
        double landing = -1.0;

        /** Whether this player wants to hear the wind of a slipstream. */
        boolean windOn;

        private boolean has(int bit) {
            return (bits & bit) != 0;
        }
    }

    private final SoundOut out;
    private final RandomSource random = SoundInstance.createUnseededRandom();
    private final VehicleLoop.Place place = new VehicleLoop.Place();
    private final Tick now = new Tick();
    private final EngineSound engine = new EngineSound();

    private final Loop idle = new Loop();
    private final Loop driving = new Loop();
    private final Loop grass = new Loop();
    private final Loop dirt = new Loop();
    private final Loop sand = new Loop();
    private final Loop mud = new Loop();
    private final Loop wind = new Loop();
    private final Loop winch = new Loop();

    /** The horn after that of the press, which it follows with no gap: it starts at its volume. */
    private final Loop horn = new Loop(1.0);

    private final Skid skid = new Skid();

    private final Ignition start = new Ignition();
    private final Ignition stop = new Ignition();
    private final Boost boost = new Boost();
    private final Clip smallCharge = new Clip(CLIP_GAP_TICKS);
    private final Clip fullCharge = new Clip(CLIP_GAP_TICKS);
    private final Clip landing = new Clip(CLIP_GAP_TICKS);
    private final Door leftDoor = new Door();
    private final Door rightDoor = new Door();

    /** Whether somebody can hear the vehicle. */
    private boolean near;

    // The tick before.
    private boolean ran;
    private boolean drove;
    private int seenBits;
    private double seenFall;

    /** The tick of the last press of the horn key that the server has played. */
    private int honked = -VehicleNoise.HORN_TICKS;

    /** Whether a car that this client does not drive has told a landing since the last tick. */
    private boolean landed;

    /** Makes the sounds of one vehicle for the sound engine of the game. */
    public LoopSet() {
        this(SoundOut.GAME);
    }

    /** Makes the sounds of one vehicle for another engine. */
    LoopSet(SoundOut out) {
        this.out = out;
    }

    /** Returns the number of loops that run now: two for a vehicle whose engine is on. */
    public int live() {
        int ground = grass.count() + dirt.count() + sand.count() + mud.count();
        return idle.count()
                + driving.count()
                + ground
                + wind.count()
                + winch.count()
                + horn.count();
    }

    /**
     * Runs at the end of each client tick of the vehicle.
     *
     * @param vehicle the vehicle
     */
    void tick(VehicleEntity vehicle) {
        read(vehicle);
        step(now);
    }

    /**
     * Takes a door or a landing event of the vehicle.
     *
     * @param vehicle the vehicle
     * @param id {@link VehicleEntity#EVENT_LANDING} or one of the three beside it
     */
    void event(VehicleEntity vehicle, byte id) {
        event(id);
    }

    /** Takes an event; the next tick plays its sound. */
    void event(byte id) {
        switch (id) {
            case VehicleEntity.EVENT_DOOR_LEFT -> leftDoor.moves = true;
            case VehicleEntity.EVENT_DOOR_RIGHT -> rightDoor.moves = true;
            case VehicleEntity.EVENT_LANDING, VehicleEntity.EVENT_BAD_LANDING -> landed = true;
            default -> {
                // No sound of ours.
            }
        }
    }

    private void read(VehicleEntity vehicle) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity ear = minecraft.getCameraEntity();
        now.kind = vehicle.kind();
        now.x = vehicle.getX();
        now.y = vehicle.getY();
        now.z = vehicle.getZ();
        now.inside = ear != null && ear.getVehicle() == vehicle;
        if (now.inside) {
            now.fromCamera = 0.0;
            now.fromPlayer = 0.0;
        } else {
            now.fromCamera =
                    minecraft.gameRenderer.mainCamera().position().distanceTo(vehicle.position());
            now.fromPlayer =
                    ear == null
                            ? Double.POSITIVE_INFINITY
                            : Math.sqrt(ear.distanceToSqr(now.x, now.y, now.z));
        }
        now.silent = vehicle.isSilent();
        now.engineOn = vehicle.isEngineOn();
        now.topSpeed = vehicle.topSpeedBlocksPerSecond();
        now.windOn = VehicleConfig.looks().slipstreamSound();

        now.drives = vehicle.isLocalInstanceAuthoritative();
        if (now.drives) {
            CarState car = vehicle.car();
            int ownBits = CarModel.bits(car, CarInput.ofBits(VehicleKeys.held()));
            now.bits = (vehicle.flags() & ~VehicleEntity.DRIVER_BITS) | ownBits;
            now.speed = Math.abs(car.speed);
            now.landing = car.landingSpeed > 0.0 ? car.landingSpeed : -1.0;
        } else {
            now.bits = vehicle.flags();
            // On the deck of another vehicle its engine only idles.
            now.speed =
                    VehicleLashing.isLashed(vehicle)
                            ? 0.0
                            : Math.hypot(now.x - vehicle.xo, now.z - vehicle.zo)
                                    * SharedConstants.TICKS_PER_SECOND;
            // The event comes a little before the drawn vehicle is down.
            now.landing = landed ? seenFall : -1.0;
        }
        landed = false;
        seenFall = Math.max(0.0, vehicle.yo - now.y);
        if (near && now.speed > ROLLING) {
            now.ground = VehicleTerrain.kind(vehicle);
        }
    }

    /**
     * Moves the sounds on by one tick.
     *
     * @param tick what the vehicle does in this tick
     */
    void step(Tick tick) {
        place.x = tick.x;
        place.y = tick.y;
        place.z = tick.z;
        place.inside = tick.inside;
        place.ticks++;
        near = !tick.silent && tick.fromCamera < (near ? FAR : NEAR);

        engine.tick(
                tick.engineOn && tick.has(CarModel.GAS),
                tick.speed / tick.topSpeed,
                tick.fromPlayer);
        Voice voice = Voice.of(tick.kind);
        playLoops(tick, voice);
        playClips(tick, voice);

        ran = tick.engineOn;
        drove = tick.drives;
        seenBits = tick.bits;
    }

    private void playLoops(Tick tick, Voice voice) {
        boolean runs = near && tick.engineOn;
        idle.tick(voice.idle(), runs, engine.idleVolume(), engine.pitch());
        driving.tick(voice.driving(), runs, engine.drivingVolume(), engine.pitch());

        boolean rolls = near && tick.speed > ROLLING && !tick.has(CarModel.AIR);
        skid.tick(rolls && tick.has(SKID_BITS) && tick.ground == GroundKind.ROAD);
        playLooseGround(tick, rolls);

        boolean behindLeader = tick.inside && tick.has(CarModel.SLIPSTREAM);
        wind.tick(VehicleInit.SLIPSTREAM_WIND, near && behindLeader && tick.windOn, 1.0, 1.0);
        winch.tick(VehicleInit.WINCH_WINCH, near && tick.has(VehicleEntity.WINCH_PULL), 1.0, 1.0);
        goOnWithTheHorn(tick, voice);
    }

    /** Each loose ground has its own noise; one fades out while the next one fades in. */
    private void playLooseGround(Tick tick, boolean rolls) {
        double share = tick.speed / (LOUDEST_DIRT_SHARE * tick.topSpeed);
        double volume = Math.clamp(share, SOFTEST_DIRT, 1.0);
        GroundKind under = rolls ? tick.ground : GroundKind.ROAD;
        grass.tick(
                VehicleInit.DRIFT_AND_DRIVE_ON_GRASS_GRASS, under == GroundKind.GRASS, volume, 1.0);
        dirt.tick(VehicleInit.DRIFT_AND_DRIVE_ON_DIRT_DIRT, under == GroundKind.DIRT, volume, 1.0);
        sand.tick(VehicleInit.DRIFT_AND_DRIVE_ON_SAND_SAND, under == GroundKind.SAND, volume, 1.0);
        mud.tick(VehicleInit.DRIFT_AND_DRIVE_ON_MUD_MUD, under == GroundKind.MUD, volume, 1.0);
    }

    /**
     * Sounds the horn again and again while its key is held, from the end of the horn that the
     * server has played for the press. The server plays none for a second press right after the
     * first one, so then the end of the first one counts.
     */
    private void goOnWithTheHorn(Tick tick, Voice voice) {
        boolean held = tick.has(VehicleNoise.HORN);
        boolean pressed = held && (seenBits & VehicleNoise.HORN) == 0;
        if (pressed && place.ticks >= honked + VehicleNoise.HORN_TICKS) {
            honked = place.ticks;
        }
        horn.tick(
                voice.hornLoop(),
                near && held && place.ticks >= honked + voice.hornTicks(),
                VehicleNoise.hornVolume(tick.kind),
                1.0);
    }

    private void playClips(Tick tick, Voice voice) {
        boolean seenToTurn =
                place.ticks > NEWCOMER_TICKS || leftDoor.isOpen() || rightDoor.isOpen();
        boolean turned = tick.engineOn != ran && seenToTurn;
        start.tick(voice.start(), turned, tick.engineOn);
        stop.tick(voice.stop(), turned, !tick.engineOn);

        // When somebody else takes the wheel, the bits come from another side: no step of the car.
        int came = place.ticks > 1 && tick.drives == drove ? tick.bits & ~seenBits : 0;
        boost.tick((came & CarModel.BOOST) != 0, tick.has(CarModel.BURNOUT));
        if ((came & CarModel.CHARGE_SMALL) != 0) {
            smallCharge.play(VehicleInit.DRIFT_CHARGE_SMALL, 1.0);
        }
        if ((came & CarModel.CHARGE_FULL) != 0) {
            fullCharge.play(VehicleInit.DRIFT_CHARGE_FULL, 1.0);
        }
        if (tick.landing >= 0.0) {
            landing.play(
                    tick.landing >= HEAVY_LANDING
                            ? VehicleInit.LANDING_HEAVY
                            : VehicleInit.LANDING_PLAY,
                    Math.min(1.0, SOFTEST_LANDING + tick.landing));
        }
        leftDoor.tick(voice);
        rightDoor.tick(voice);
    }

    /** One loop: from silence up to its volume, and back to silence before it ends. */
    private final class Loop {
        /** The part of the volume with which it starts: 0, or 1 for one that is there at once. */
        private final double firstFade;

        private @Nullable VehicleLoop live;

        /** Whether the engine has played the live one, so that it has not refused it. */
        private boolean played;

        /** The part of the volume that a fade leaves, 0 to 1. */
        private double fade;

        private double volume;
        private double pitch = 1.0;

        /** The ticks until the loop may be started again. */
        private int wait;

        private Loop() {
            this(0.0);
        }

        private Loop(double firstFade) {
            this.firstFade = firstFade;
        }

        private int count() {
            return live == null ? 0 : 1;
        }

        /**
         * Moves the loop on by one tick.
         *
         * @param sound the sound of the loop
         * @param on whether it must run
         * @param newVolume its volume when no fade runs, 0 to 1; above 1 it carries farther
         * @param newPitch its pitch
         */
        private void tick(
                RegistrySupplier<SoundEvent> sound, boolean on, double newVolume, double newPitch) {
            wait = Math.max(0, wait - 1);
            if (live != null && (live.isStopped() || !out.isActive(live))) {
                // One that has played before was dropped, not refused.
                wait = played ? 0 : wait;
                live = null;
            }
            played = live != null;
            pitch = newPitch;
            if (live == null) {
                volume = newVolume;
                if (on && wait == 0) {
                    start(sound);
                }
                return;
            }

            // Who gets in or out hears it from another place: it ends softly and starts there.
            boolean goesOn = on && live.isRelative() == place.inside;
            if (!goesOn && fade == 0.0) {
                out.stop(live);
                live = null;
                wait = 0;
                return;
            }
            if (goesOn) {
                volume += Math.clamp(newVolume - volume, -VOLUME_STEP, VOLUME_STEP);
                fade = Math.min(1.0, fade + FADE_IN);
            } else {
                fade = Math.max(0.0, fade - FADE_OUT);
            }
        }

        private void start(RegistrySupplier<SoundEvent> sound) {
            fade = firstFade;
            wait = TICKS_BETWEEN_STARTS;
            live = new VehicleLoop(sound.getId(), true, place, () -> fade * volume, () -> pitch);
            out.play(live);
        }
    }

    /** The tyres that slide on a road: short clips, each of which starts over the last one. */
    private final class Skid {
        /** The last clip and the one before it, which can still play its end. */
        private final @Nullable VehicleLoop[] clips = new VehicleLoop[2];

        private double fade;

        /** The ticks until the next clip. */
        private int next;

        private void tick(boolean on) {
            if (!on && fade == 0.0) {
                end(0);
                end(1);
                next = 0;
                return;
            }
            fade = on ? Math.min(1.0, fade + SKID_FADE_IN) : Math.max(0.0, fade - FADE_OUT);
            // Who has just got in or out: his last clip ends, and he needs another one at once.
            boolean lost = clips[0] != null && clips[0].isRelative() != place.inside;
            if (on && (next == 0 || lost)) {
                next = SKID_TICKS;
                if (clips[1] != null) {
                    clips[1].fadeAway();
                }
                clips[1] = clips[0];
                double pitch = LOWEST_SKID_PITCH + SKID_PITCH_RANGE * random.nextDouble();
                clips[0] =
                        new VehicleLoop(
                                VehicleInit.DRIFT_ON_ROAD_DRIFT.getId(),
                                false,
                                place,
                                () -> fade,
                                () -> pitch);
                out.play(clips[0]);
            }
            next = Math.max(0, next - 1);
        }

        private void end(int clip) {
            if (clips[clip] != null) {
                out.stop(clips[clip]);
                clips[clip] = null;
            }
        }
    }

    /**
     * The sound of the engine that starts, or of the one that stops. Each is seconds long, so the
     * one ends softly when the other one begins.
     */
    private final class Ignition {
        private @Nullable VehicleLoop clip;
        private int earliest;

        /**
         * Moves the sound on by one tick.
         *
         * @param sound the sound
         * @param turned whether the engine has started or stopped in this tick
         * @param mine whether the engine is in the state that this sound leads to
         */
        private void tick(RegistrySupplier<SoundEvent> sound, boolean turned, boolean mine) {
            if (!mine && clip != null) {
                clip.fadeAway();
                clip = null;
            }
            if (mine && turned && near && place.ticks >= earliest) {
                earliest = place.ticks + IGNITION_GAP_TICKS;
                clip = new VehicleLoop(sound.getId(), false, place, () -> 1.0, () -> 1.0);
                out.play(clip);
            }
        }
    }

    /**
     * The sound of a boost. It is 4 seconds long, and a new boost takes the place of the running
     * one, so the old sound ends softly when the new one begins.
     */
    private final class Boost {
        private @Nullable VehicleLoop clip;

        /** The tick of the last sound, and whether the rear wheels have spun in a burnout since. */
        private int played = -BOOST_GAP_TICKS;

        private boolean burnt;

        /**
         * Moves the sound on by one tick.
         *
         * @param fired whether a boost begins in this tick
         * @param burns whether the car is in a burnout
         */
        private void tick(boolean fired, boolean burns) {
            burnt |= burns;
            int gap = burnt ? CLIP_GAP_TICKS : BOOST_GAP_TICKS;
            if (!fired || !near || place.ticks < played + gap) {
                return;
            }
            played = place.ticks;
            burnt = false;
            if (clip != null) {
                clip.fadeAway();
            }
            clip =
                    new VehicleLoop(
                            VehicleInit.BOOST_PLAY.getId(), false, place, () -> 1.0, () -> 1.0);
            out.play(clip);
        }
    }

    /** A short sound that plays once. */
    private final class Clip {
        private final int gapTicks;
        private int earliest;

        private Clip(int gapTicks) {
            this.gapTicks = gapTicks;
        }

        private void play(RegistrySupplier<SoundEvent> sound, double volume) {
            if (!near || place.ticks < earliest) {
                return;
            }
            earliest = place.ticks + gapTicks;
            out.play(new VehicleLoop(sound.getId(), false, place, () -> volume, () -> 1.0));
        }
    }

    /** One door: the sound of its opening, and that of its closing when the first one is over. */
    private final class Door {
        private final Clip open = new Clip(CLIP_GAP_TICKS);
        private final Clip close = new Clip(CLIP_GAP_TICKS);

        /** Whether somebody has moved it since the last tick. */
        private boolean moves;

        /** The ticks until it closes; 0 = it is shut. */
        private int ticksOpen;

        /** Returns whether somebody gets in or out by it now. */
        private boolean isOpen() {
            return moves || ticksOpen > 0;
        }

        private void tick(Voice voice) {
            if (moves) {
                moves = false;
                if (ticksOpen == 0) {
                    open.play(voice.doorOpen(), 1.0);
                }
                // Who comes next through an open door keeps it open.
                ticksOpen = voice.doorOpenTicks();
            } else if (ticksOpen > 0) {
                ticksOpen--;
                if (ticksOpen == 0) {
                    close.play(voice.doorClose(), 1.0);
                }
            }
        }
    }
}
