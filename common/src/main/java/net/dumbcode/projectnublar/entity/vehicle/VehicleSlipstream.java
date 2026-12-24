package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Arrays;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.SlipstreamRule;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

/** Finds out whether a car drives close behind another one, which pulls it along. */
public final class VehicleSlipstream {
    /**
     * No faster than this, in blocks per second, a car feels no slipstream and a leader makes none.
     */
    private static final double MIN_SPEED = 1.0;

    /** The thinnest road that can lie over a vehicle: a slab. */
    private static final double THINNEST_ROAD = 0.5;

    /** The way from the place of a vehicle back to its tail, for the longest kind. */
    private static final double LONGEST_TAIL =
            Arrays.stream(VehicleKind.values())
                    .mapToDouble(kind -> -kind.spec().tail())
                    .max()
                    .orElseThrow();

    private static final EntityTypeTest<Entity, VehicleEntity> VEHICLES =
            EntityTypeTest.forClass(VehicleEntity.class);

    private VehicleSlipstream() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a car is in the slipstream of a moving vehicle now.
     *
     * @param vehicle the vehicle that follows, on the side that runs it
     */
    public static boolean behindLeader(VehicleEntity vehicle) {
        return behindLeader(vehicle, vehicle.car());
    }

    /**
     * Returns whether a car is in the slipstream of a moving vehicle now. A slow car looks for no
     * leader at all, so a parked one costs nothing.
     *
     * @param vehicle the vehicle that follows
     * @param car the state of its car, which can be that of a client
     */
    static boolean behindLeader(VehicleEntity vehicle, CarState car) {
        if (car.speed <= MIN_SPEED) {
            return false;
        }

        VehicleHandling handling = vehicle.kind().handling();
        double nose = vehicle.spec().nose();
        double reach = nose + handling.slipstream().slipstreamRange() + LONGEST_TAIL;
        AABB around = vehicle.getBoundingBox().inflate(reach, reach / 2.0, reach);
        List<VehicleEntity> found = vehicle.drive.vehiclesNear;
        vehicle.level().getEntities(VEHICLES, around, Entity::isAlive, found);
        boolean follows = false;
        for (int i = 0; i < found.size() && !follows; i++) {
            VehicleEntity leader = found.get(i);
            follows = leader != vehicle && pulls(leader, vehicle, car, handling);
        }
        found.clear();
        return follows;
    }

    /** Whether a leader moves, with its tail close enough in front of the nose of a car. */
    private static boolean pulls(
            VehicleEntity leader, VehicleEntity vehicle, CarState car, VehicleHandling handling) {
        if (Math.abs(VehicleDrive.speedHere(leader)) <= MIN_SPEED || !onOneRoad(leader, vehicle)) {
            return false;
        }
        double nose = vehicle.spec().nose();
        double tail = leader.spec().tail();
        float yaw = vehicle.getYRot();
        float leaderYaw = leader.getYRot();
        double x =
                leader.getX()
                        + VehicleSpec.offsetX(tail, 0.0, leaderYaw)
                        - vehicle.getX()
                        - VehicleSpec.offsetX(nose, 0.0, yaw);
        double z =
                leader.getZ()
                        + VehicleSpec.offsetZ(tail, 0.0, leaderYaw)
                        - vehicle.getZ()
                        - VehicleSpec.offsetZ(nose, 0.0, yaw);
        double sin = Math.sin(car.heading);
        double cos = Math.cos(car.heading);
        return SlipstreamRule.follows(x * sin + z * cos, x * cos - z * sin, car.speed, handling);
    }

    /** Whether a car could drive to where its leader is now, uphill, downhill or over a ledge. */
    private static boolean onOneRoad(VehicleEntity leader, VehicleEntity vehicle) {
        double climb = leader.getY() - vehicle.getY();
        VehicleEntity lower = climb > 0.0 ? vehicle : leader;
        return isOneRoad(climb, lower.spec().height(lower.variation()));
    }

    /**
     * Returns whether two cars that drive one behind the other are on one road. They are not when
     * the upper one is so high that a bridge fits between them, over the roof of the lower one.
     *
     * @param climb how far the one stands above the other, in blocks; below 0 when it is lower
     * @param lowerHeight the height of the lower car
     */
    static boolean isOneRoad(double climb, double lowerHeight) {
        return Math.abs(climb) < lowerHeight + THINNEST_ROAD;
    }
}
