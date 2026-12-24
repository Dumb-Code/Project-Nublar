package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.SlipstreamRule;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Finds out whether a car drives close behind another one, which pulls it along. */
public final class VehicleSlipstream {
    /**
     * No faster than this, in blocks per second, a car feels no slipstream and a leader makes none.
     */
    private static final double MIN_SPEED = 1.0;

    /** The way from the place of a vehicle back to its tail, for the longest one: the truck. */
    private static final double LONGEST_TAIL = 10.04;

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
        if (Math.abs(VehicleDrive.speedHere(leader)) <= MIN_SPEED) {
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
}
