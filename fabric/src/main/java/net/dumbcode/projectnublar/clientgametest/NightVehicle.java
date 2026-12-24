package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.clientgametest.DrawnLight.Spot;
import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * A vehicle with its lights on that stands on one of the {@link NightRoads}: the pictures and the
 * measures of its light that the night scenes share.
 */
final class NightVehicle {
    /** The local run with Iris sets this property to the name of the shader pack. */
    private static final String PACK_PROPERTY = "nublar.clientgametest.iris";

    /**
     * The part of its opacity that light on the road has. A shader pack shows it far brighter, so
     * the mod draws it weaker then; the halos stay as they are.
     */
    static final double ROAD_SHARE = hasPack() ? 0.27 : 1;

    /** The largest opacity of a corner of the soft light, with half a step of rounding. */
    static final double MOST_ALPHA = 0.30 * ROAD_SHARE + 0.5 / 255;

    final VehicleKind kind;
    final VehicleSpec spec;
    final UUID id;

    /** The kind in the names of the pictures and in the faults. */
    final String name;

    private final VehicleScene scene;

    private NightVehicle(VehicleScene scene, VehicleKind kind, UUID id) {
        this.scene = scene;
        this.kind = kind;
        this.spec = kind.spec();
        this.id = id;
        this.name = name(kind);
    }

    /** Returns whether this is the local run with Iris and a shader pack. */
    static boolean hasPack() {
        return !System.getProperty(PACK_PROPERTY, "").isBlank();
    }

    static String name(VehicleKind kind) {
        return kind.name().toLowerCase(Locale.ROOT);
    }

    /** Places a vehicle, seats the player at its wheel and waits until its lights are on. */
    static NightVehicle lit(VehicleScene scene, VehicleKind kind, double x, double z) {
        return lit(scene, kind, new Vec3(x, VehicleScene.GROUND_Y, z));
    }

    static NightVehicle lit(VehicleScene scene, VehicleKind kind, Vec3 at) {
        UUID id = NightRoads.place(scene, kind, at);
        scene.seat(id, 0);
        NightRoads.awaitLights(scene, id, true);
        return new NightVehicle(scene, kind, id);
    }

    /** Returns how far ahead of the vehicle's place its headlights are. */
    double lampAhead() {
        return this.spec.headlight().forward();
    }

    Vec3 point(double forward, double left, double up) {
        return this.scene.point(this.id, forward, left, up);
    }

    /** Returns the name of a picture of this vehicle. */
    String file(String what) {
        return "f43_night_" + this.name + "_" + what;
    }

    // ---- The pictures ----

    void picture(Vec3 eye, Vec3 target, String what) {
        this.scene.watch(eye, target);
        // The far ground is in these pictures too.
        this.scene.settle();
        this.scene.picture(file(what));
    }

    /**
     * Looks down on the road from behind and above.
     *
     * @param slope how much the road rises per block
     */
    void pictureFromAbove(String what, double slope) {
        picture(point(-5, 0, 17), point(14, 0, 14 * slope), what);
    }

    /**
     * Looks through the windscreen from the driver's seat.
     *
     * @param pitch degrees; above 0 he looks down
     */
    void pictureFromDriver(String what, float pitch) {
        this.scene.ownView(CameraType.FIRST_PERSON);
        this.scene.turnView(0, pitch);
        this.scene.settle();
        this.scene.picture(file(what));
    }

    // ---- The soft light ----

    DrawnLight light() {
        return new DrawnLight(this.scene.drawn(this.id));
    }

    /** Checks what holds for the soft light everywhere, and returns it. */
    Pass checkedPool(String where) {
        Pass pool = light().requirePool();
        double strongest = DrawnLight.strongest(pool);
        this.scene.check(
                strongest > 0.1 * ROAD_SHARE && strongest <= MOST_ALPHA,
                this.name + ", " + where + ": the soft light has the opacity " + strongest);
        return pool;
    }

    /** Returns the soft light at a place, or null where none lies. */
    @Nullable
    Spot spot(Pass pool, double forward, double left) {
        float yaw = this.scene.onClient(this.id, VehicleEntity::getYRot);
        return DrawnLight.at(
                pool,
                new Vec3(
                        VehicleSpec.offsetX(forward, left, yaw),
                        0,
                        VehicleSpec.offsetZ(forward, left, yaw)));
    }

    /** Requires soft light at a place, on the ground there. */
    void checkSpot(Pass pool, double forward, double left, double up, String where) {
        Spot spot = spot(pool, forward, left);
        this.scene.check(
                spot != null && spot.alpha() > 0.1 * ROAD_SHARE && Math.abs(spot.up() - up) < 0.02,
                this.name + ": the light " + where + " is " + spot + ", not " + up + " up");
    }
}
