package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.platform.InputConstants;

import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.fabricmc.fabric.mixin.client.gametest.screenshot.DeltaTrackerDefaultValueAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * One drive of a vehicle, tick by tick. After each tick a step looks at the client. A picture is
 * drawn inside that step, so no tick passes for it and none is left out between two looks. Every
 * loop has a limit of ticks and one of time.
 *
 * <p>GameTest thread, but for the methods that take the client.
 */
final class VehicleRun implements AutoCloseable {
    /** A driver looks this far down onto the road, in degrees. */
    private static final float RESTING_PITCH = 8;

    /** The yaw of a vehicle that drives to higher x. Its left side is at lower z. */
    static final float EAST = -90;

    /** Shows a moment as the game does at the end of a tick. */
    static final float END_OF_TICK = 1;

    /** With software drawing one tick can take half a second. */
    private static final long LIMIT_SECONDS = 600;

    /** A Jeep stops from top speed in 28 ticks, a truck in 31. */
    private static final int STOP_LIMIT_TICKS = 60;

    final VehicleScene scene;

    /** The vehicle that the steps look at. */
    final UUID id;

    /** The vehicle and the case in words, for a fault. */
    final String name;

    private final List<CompletableFuture<Void>> pictures = new ArrayList<>();
    private final long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(LIMIT_SECONDS);
    private double fastest = Double.POSITIVE_INFINITY;
    private int tick;

    /**
     * Starts a drive.
     *
     * @param scene the scene
     * @param id the vehicle, which the client has already
     * @param name the vehicle and the case in words
     */
    VehicleRun(VehicleScene scene, UUID id, String name) {
        this.scene = scene;
        this.id = id;
        this.name = name;
    }

    /**
     * What a step sees after a tick. Client thread only.
     *
     * @param client the game
     * @param car the client's vehicle
     * @param tick the number of the tick in this drive, from 1
     */
    record Moment(Minecraft client, VehicleEntity car, int tick) {}

    /**
     * Where the camera stands and how wide it sees.
     *
     * @param place its place
     * @param yaw degrees, not kept inside one turn
     * @param pitch degrees, above 0 it looks down
     * @param fov the camera's own field of view in degrees
     */
    record View(Vec3 place, float yaw, float pitch, double fov) {}

    /** Keeps the vehicle at this speed or below it, in blocks per second, from the next tick on. */
    void atMost(double blocksPerSecond) {
        this.fastest = blocksPerSecond;
    }

    /** Runs a number of ticks with a look after each. */
    void ticks(int count, Consumer<Moment> look) {
        for (int i = 0; i < count; i++) {
            step(moment -> {
                look.accept(moment);
                return false;
            });
        }
    }

    /**
     * Runs until a look says that it is done.
     *
     * @param goal what must happen, in words
     * @param limitTicks the most ticks that it may take
     * @param look looks at one tick and returns whether it is done
     * @return the ticks that it took
     * @throws IllegalStateException when it is not done in time
     */
    int until(String goal, int limitTicks, Predicate<Moment> look) {
        for (int i = 1; i <= limitTicks; i++) {
            if (step(look)) {
                return i;
            }
        }
        throw new IllegalStateException(
                this.name + ": not within " + limitTicks + " ticks: " + goal);
    }

    private boolean step(Predicate<Moment> look) {
        require(
                System.nanoTime() < this.end,
                this.name + ": the drive takes longer than " + LIMIT_SECONDS + " s");
        holdBack();
        this.scene.context.waitTick();
        this.tick++;
        return this.scene.context.computeOnClient(client ->
                look.test(
                        new Moment(
                                client, VehicleScene.vehicle(client.level, this.id), this.tick)));
    }

    /** The side that runs the car holds its speed. The car state is that of the last tick. */
    private void holdBack() {
        if (this.fastest == Double.POSITIVE_INFINITY) {
            return;
        }
        boolean runsHere =
                this.scene.onClient(
                        this.id,
                        car -> {
                            if (car.isLocalInstanceAuthoritative()) {
                                slowDown(car);
                                return true;
                            }
                            return false;
                        });
        if (!runsHere) {
            this.scene.change(level -> slowDown(VehicleScene.vehicle(level, this.id)));
        }
    }

    private void slowDown(VehicleEntity car) {
        car.car().speed = Math.min(car.car().speed, this.fastest);
    }

    /** Notes a fault with the vehicle, the case and the tick. */
    void check(boolean passed, int atTick, String fault) {
        this.scene.check(passed, this.name + ", tick " + atTick + ": " + fault);
    }

    /** Notes a fault with the vehicle and the case. */
    void check(boolean passed, String fault) {
        this.scene.check(passed, this.name + ": " + fault);
    }

    // ---- The set-up of a drive ----

    /** Returns the middle of a block of the field, at the height of its ground. */
    static Vec3 onField(double x, double z) {
        return new Vec3(x + 0.5, VehicleScene.GROUND_Y, z + 0.5);
    }

    /** Puts a vehicle on the field that looks to higher x, with the player at its wheel. */
    static UUID parked(VehicleScene scene, VehicleKind kind, double x, double z) {
        return parked(scene, kind, 1, onField(x, z), EAST);
    }

    /** Puts a vehicle somewhere, with the player at its wheel, who sees through his own eyes. */
    static UUID parked(VehicleScene scene, VehicleKind kind, int variation, Vec3 at, float yaw) {
        UUID id = scene.place(kind, at, yaw, variation);
        scene.seat(id, 0);
        scene.ownView(CameraType.FIRST_PERSON);
        scene.turnView(yaw, RESTING_PITCH);
        scene.settle();
        require(
                scene.onClient(id, VehicleEntity::isLocalInstanceAuthoritative),
                "The player does not drive the " + word(kind));
        return id;
    }

    /** Takes the vehicle away and stands the player on the ground. */
    static void leave(VehicleScene scene, UUID id) {
        scene.releaseAll();
        scene.ownView(CameraType.FIRST_PERSON);
        scene.discard(id);
        scene.until("the player is on foot", 20, client -> !client.player.isPassenger());
    }

    /** Holds the brake until the car of the player stands, and lets every key go. */
    static void stop(VehicleScene scene, UUID id, String name) {
        scene.releaseAll();
        scene.hold(VehicleKeys.BRAKE);
        try (VehicleRun run = new VehicleRun(scene, id, name)) {
            run.until("the brake stops it", STOP_LIMIT_TICKS, now -> now.car().car().speed <= 0);
        }
        scene.releaseAll();
        scene.context.waitTicks(2);
    }

    /** Sets a key as the Controls screen does. */
    static void bind(VehicleScene scene, KeyMapping mapping, int key) {
        scene.context.runOnClient(client -> {
            mapping.setKey(InputConstants.Type.KEYSYM.getOrCreate(key));
            KeyMapping.resetMapping();
        });
    }

    // ---- The pictures ----

    /** Draws what the player sees now into a file. Client thread; no tick passes. */
    void picture(Minecraft client, String file) {
        picture(client, file, END_OF_TICK);
    }

    /** Draws what the player sees at a part of the running tick. Client thread. */
    void picture(Minecraft client, String file, float partialTick) {
        client.gui.hud.getChat().clearMessages(false);
        this.pictures.add(
                VehicleScene.shoot(
                        client, partialTick, image -> VehicleScene.save(image, file + ".png")));
    }

    /**
     * Draws the world from another place into a file, and gives the player his view back in the
     * same moment. The game does not draw the player of the tested client then. Client thread.
     */
    void pictureFrom(Minecraft client, String file, Vec3 eye, Vec3 target) {
        var type = client.options.getCameraType();
        Entity before = client.getCameraEntity();
        this.scene.watch(eye, target);
        picture(client, file);
        client.setCameraEntity(before);
        client.options.setCameraType(type);
        view(client, END_OF_TICK);
    }

    /** Waits until every picture is saved. */
    @Override
    public void close() {
        this.scene.finish(this.pictures);
        this.pictures.clear();
    }

    // ---- Places ----

    /** Puts the camera where the game puts it at a part of the running tick. Client thread. */
    static View view(Minecraft client, float partialTick) {
        client.gameRenderer.update(DeltaTrackerDefaultValueAccessor.create(partialTick));
        Camera camera = client.gameRenderer.mainCamera();
        return new View(camera.position(), camera.yRot(), camera.xRot(), camera.getFov());
    }

    /** Returns where a point of a vehicle is, with no tilt, at the end of the running tick. */
    static Vec3 beside(VehicleEntity car, double forward, double left, double up) {
        return inWorld(car, new VehicleSpec.Point(forward, left, up), END_OF_TICK);
    }

    /** Returns where a point of the body is drawn, on its springs. Client thread. */
    static Vec3 drawn(VehicleEntity car, VehicleSpec.Point point, float partialTick) {
        return inWorld(car, VehicleProbe.stance(car, partialTick).ofBody(point), partialTick);
    }

    /** Returns where a place on a vehicle is in the world at a part of the running tick. */
    static Vec3 inWorld(VehicleEntity car, VehicleSpec.Point place, float partialTick) {
        float yaw = car.getYRot(partialTick);
        return middle(car, partialTick)
                .add(
                        VehicleSpec.offsetX(place.forward(), place.left(), yaw),
                        place.up(),
                        VehicleSpec.offsetZ(place.forward(), place.left(), yaw));
    }

    /** Returns a place of the world as one on a vehicle: ahead, left and up of its place. */
    static VehicleSpec.Point onVehicle(VehicleEntity car, Vec3 place, float partialTick) {
        float yaw = car.getYRot(partialTick);
        Vec3 way = place.subtract(middle(car, partialTick));
        return new VehicleSpec.Point(
                VehicleSpec.forwardOf(way.x, way.z, yaw),
                VehicleSpec.leftOf(way.x, way.z, yaw),
                way.y);
    }

    /** Returns the drawn place of a vehicle at a part of the running tick. */
    private static Vec3 middle(VehicleEntity car, float partialTick) {
        return new Vec3(car.xo, car.yo, car.zo).lerp(car.position(), partialTick);
    }

    /** Returns the top speed of a kind of vehicle on a road, in blocks per second (D1168). */
    static double topSpeed(VehicleKind kind) {
        return switch (kind) {
            case JEEP -> 28;
            case TRUCK -> 20;
        };
    }

    /** Returns the name of a kind of vehicle for a file and a fault. */
    static String word(VehicleKind kind) {
        return switch (kind) {
            case JEEP -> "jeep";
            case TRUCK -> "truck";
        };
    }
}
