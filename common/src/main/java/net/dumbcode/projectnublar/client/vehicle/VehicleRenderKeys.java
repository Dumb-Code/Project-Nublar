package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.dataticket.DataTicket;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import org.joml.Vector2fc;

/**
 * What the renderer of a vehicle reads from the entity for one frame. {@link
 * VehicleRenderer#addRenderData} writes the values into the render state; the model, the bones and
 * the layers read only these.
 */
final class VehicleRenderKeys {
    /** The parts that are on, one bit per part. */
    static final DataTicket<Integer> PARTS = ticket("parts", Integer.class);

    /** The variation, from 1. */
    static final DataTicket<Integer> VARIATION = ticket("variation", Integer.class);

    /** The dyes of the body and the stripes. The entity keeps the object, so a frame makes none. */
    static final DataTicket<MachineDye> DYE = ticket("dye", MachineDye.class);

    /** The colours of all four zones in one number, as {@code VehiclePaint} packs them. */
    static final DataTicket<Integer> PAINT = ticket("paint", Integer.class);

    /** The bit of the part that shows see-through, or {@link GhostPart#NONE}. */
    static final DataTicket<Integer> GHOST_PART = ticket("ghost_part", Integer.class);

    /** Whether the see-through part has no room; it counts only with a part. */
    static final DataTicket<Boolean> GHOST_BLOCKED = ticket("ghost_blocked", Boolean.class);

    /** How far the front wheels have turned, in radians; it grows on the way forward. */
    static final DataTicket<Float> WHEEL_SPIN = ticket("wheel_spin", Float.class);

    /** How far the rear wheels have turned, in radians. */
    static final DataTicket<Float> REAR_WHEEL_SPIN = ticket("rear_wheel_spin", Float.class);

    /** The angle of the front wheels in radians; above 0 they point to the left. */
    static final DataTicket<Float> STEER = ticket("steer", Float.class);

    /** The place of the steering wheel, −1 (full right) to +1 (full left). */
    static final DataTicket<Float> LOCK = ticket("lock", Float.class);

    /** The state bits of the vehicle: brake, lights, boost and the others. */
    static final DataTicket<Integer> FLAGS = ticket("flags", Integer.class);

    /** The tilt, the height, the wheels and the springs. The vehicle keeps the object. */
    static final DataTicket<BodyMotion.Pose> BODY_POSE = ticket("body_pose", BodyMotion.Pose.class);

    /** Whether the local driver looks over the wheel with his hands on it. */
    static final DataTicket<Boolean> WHEEL_MODE = ticket("wheel_mode", Boolean.class);

    /** The stroke of the wipers. */
    static final DataTicket<Float> WIPER = ticket("wiper", Float.class);

    /** How far the doors stand open, in degrees: x the left one, y the right one. */
    static final DataTicket<Vector2fc> DOORS = ticket("doors", Vector2fc.class);

    /**
     * What the instruments show; only the local driver's own car has it. The layer keeps the
     * object, so a frame makes none.
     */
    static final DataTicket<Dashboard> DASHBOARD = ticket("dashboard", Dashboard.class);

    private VehicleRenderKeys() {
        throw new AssertionError("No instances");
    }

    private static <T> DataTicket<T> ticket(String name, Class<T> type) {
        return DataTicket.create("projectnublar_vehicle_" + name, type);
    }
}
