package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import org.joml.Vector3f;

/**
 * Where the closed roof of one vehicle keeps the rain off, as seen from above, and how high the
 * roof is. The places are blocks to the east, up and to the south of the vehicle's place.
 *
 * <p>Rain falls straight down, but the room under the roof tilts with the drawn body. On a slope
 * the riders' laps are no longer below the roof itself. So the outline goes round the whole room,
 * from the driver's cushion up to the roof. Each side of it lies along a side of the body.
 *
 * <p>One object is used again in each frame. Client render thread only.
 */
final class RoofShape {
    /**
     * The game draws rain and snow as one upright strip in each block column. Whatever way the
     * camera looks, the strip ends this many blocks from the middle of its column.
     */
    static final double STRIP_REACH = 0.5;

    /** The canvas of the soft top, with the frame of the windscreen before it. */
    private static final Room JEEP = Room.of(VehicleSpec.JEEP, -2.62, 0.14, 0.45, 1.05);

    /** The cab alone: its solid boxes reach over a part of the deck, and there it rains. */
    private static final Room TRUCK = Room.of(VehicleSpec.TRUCK, -1.1, 0.97, 1.28, 1.58);

    private static final int CORNERS = 8;

    /** The last point that {@link #move} has moved. */
    private final Vector3f moved = new Vector3f();

    /** The way in which a place is measured along the body: a step of 1 across its sides. */
    private double alongX;

    private double alongZ;

    /** The same from its right to its left side. */
    private double acrossX;

    private double acrossZ;

    /** The outline, with {@link #STRIP_REACH} in it. */
    private double rear;

    private double front;
    private double right;
    private double left;
    private double top;

    /**
     * The room under a closed roof, in the frame of a level vehicle.
     *
     * @param rear the rear wall, in blocks ahead of the vehicle's place
     * @param front the front edge of the roof
     * @param windscreen the foot of the windscreen, which leans, so it stands ahead of the roof
     * @param halfWidth the blocks from the middle to each side
     * @param cushion the bottom of the room, in blocks above the vehicle's place
     * @param roof the top of the roof
     */
    private record Room(
            double rear,
            double front,
            double windscreen,
            double halfWidth,
            double cushion,
            double roof) {
        /**
         * Returns the room of a vehicle: its edges are measured on the exported model, because the
         * solid boxes of the vehicle stand out from it. The heights are those of the vehicle.
         */
        static Room of(
                VehicleSpec spec, double rear, double front, double windscreen, double halfWidth) {
            VehicleSpec.Point driver = spec.seats().getFirst();
            double roof = spec.topAt(driver.forward(), true);
            return new Room(rear, front, windscreen, halfWidth, driver.up(), roof);
        }
    }

    /**
     * Takes the closed roof of a vehicle, as it is drawn.
     *
     * @param kind the kind of vehicle
     * @param variation its variation, from 1
     * @param parts the parts that are on, one bit per part
     * @param pose how its body is drawn
     * @param yaw its drawn yaw in degrees
     * @return false when it has no closed roof; the shape then stays as it was
     */
    boolean take(VehicleKind kind, int variation, int parts, BodyMotion.Pose pose, float yaw) {
        if (!kind.spec().closedRoof(variation, parts)) {
            return false;
        }
        Room room =
                switch (kind) {
                    case JEEP -> JEEP;
                    case TRUCK -> TRUCK;
                };
        findSides(pose, yaw);
        rear = Double.POSITIVE_INFINITY;
        front = Double.NEGATIVE_INFINITY;
        right = Double.POSITIVE_INFINITY;
        left = Double.NEGATIVE_INFINITY;
        top = Double.NEGATIVE_INFINITY;
        for (int corner = 0; corner < CORNERS; corner++) {
            boolean isAtTheRoof = (corner & 1) == 0;
            double ahead = isAtTheRoof ? room.front() : room.windscreen();
            move(
                    pose,
                    (corner & 2) == 0 ? ahead : room.rear(),
                    (corner & 4) == 0 ? room.halfWidth() : -room.halfWidth(),
                    isAtTheRoof ? room.roof() : room.cushion(),
                    yaw);
            double along = moved.x * alongX + moved.z * alongZ;
            double across = moved.x * acrossX + moved.z * acrossZ;
            rear = Math.min(rear, along - STRIP_REACH);
            front = Math.max(front, along + STRIP_REACH);
            right = Math.min(right, across - STRIP_REACH);
            left = Math.max(left, across + STRIP_REACH);
            top = Math.max(top, moved.y);
        }
        return true;
    }

    /** On a slope to the side the length and the width of the body are not square from above. */
    private void findSides(BodyMotion.Pose pose, float yaw) {
        move(pose, 0.0, 0.0, 0.0, yaw);
        double x = moved.x;
        double z = moved.z;
        move(pose, 1.0, 0.0, 0.0, yaw);
        double forwardX = moved.x - x;
        double forwardZ = moved.z - z;
        move(pose, 0.0, 1.0, 0.0, yaw);
        double leftX = moved.x - x;
        double leftZ = moved.z - z;

        double width = Math.hypot(leftX, leftZ);
        alongX = -leftZ / width;
        alongZ = leftX / width;
        double length = Math.hypot(forwardX, forwardZ);
        acrossX = forwardZ / length;
        acrossZ = -forwardX / length;
    }

    /** Moves a place on the vehicle with its drawn body, into {@link #moved}. */
    private void move(BodyMotion.Pose pose, double forward, double aside, double up, float yaw) {
        pose.moveWithBody(forward, aside, up, moved);
        double x = VehicleSpec.offsetX(-moved.z, -moved.x, yaw);
        double z = VehicleSpec.offsetZ(-moved.z, -moved.x, yaw);
        moved.set((float) x, moved.y, (float) z);
    }

    /**
     * Returns whether the strip of rain of a column can come under the roof.
     *
     * @param x the middle of the column, in blocks to the east of the vehicle's place
     * @param z the middle of the column, in blocks to the south of it
     */
    boolean covers(double x, double z) {
        double along = x * alongX + z * alongZ;
        double across = x * acrossX + z * acrossZ;
        return along > rear && along < front && across > right && across < left;
    }

    /** Returns the highest corner of the roof, in blocks above the vehicle's place. */
    double top() {
        return top;
    }
}
