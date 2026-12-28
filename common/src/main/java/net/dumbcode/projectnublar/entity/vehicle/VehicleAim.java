package net.dumbcode.projectnublar.entity.vehicle;

import it.unimi.dsi.fastutil.ints.IntList;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a player aim at a vehicle where he sees it. The solid boxes of a vehicle stay level, so on a
 * slope the drawn body hangs down below them, and the lower half of a wheel is below them on every
 * ground. The game looks for boxes only: it finds nothing there, or the block behind.
 *
 * <p>The aim is corrected once, on the player's client ({@link #correct}): a look that meets the
 * {@link AimShape} of a vehicle first becomes a look at one of its sections. The click, the hit and
 * the server's test of the reach to the box of that section are those of the game from there on.
 * The server then tests the clicked place against the same shape ({@link #isOnTheBody}).
 *
 * <p>No solid box changes: the gap under the body stays open for whoever walks through it.
 *
 * <p>An object only holds the numbers that a look needs, so that a look in each frame makes none of
 * them anew. It keeps nothing from one look to the next. Not thread-safe: one object per side.
 */
public final class VehicleAim {
    /** The two sides can see the tilt of a vehicle a little differently, in blocks. */
    private static final double MARGIN = 0.1;

    /**
     * On the steepest slope a drawn end is up to half a block farther from the vehicle's place than
     * the vehicle is long, and the eyes of the player are 1.6 blocks above his own place.
     */
    private static final double MORE_ON_A_SLOPE = 3.0;

    /**
     * The server takes a click on a box that is this much farther away than the reach of the
     * player, in blocks, and drops every other one ({@code ServerGamePacketListenerImpl}).
     */
    private static final double SERVER_SLACK = 3.0;

    private final GroundPose jeepPose = new GroundPose(VehicleSpec.JEEP.wheelCount());
    private final GroundPose truckPose = new GroundPose(VehicleSpec.TRUCK.wheelCount());
    private final double[] eyeInBody = new double[DyeTarget.AXES];
    private final double[] wayInBody = new double[DyeTarget.AXES];
    private final AimShape.Hit hit = new AimShape.Hit();

    /**
     * Returns whether a player may reach a drawn part of a vehicle from where he stands.
     *
     * @param player the player
     * @param vehicle the vehicle
     */
    public static boolean isNear(Player player, VehicleEntity vehicle) {
        // No part of a vehicle is farther from its place than its length: the truck, whose place is
        // at its seats, reaches 10 of its 12 blocks back.
        double most = player.entityInteractionRange() + vehicle.spec().length() + MORE_ON_A_SLOPE;
        return player.distanceToSqr(vehicle) <= most * most;
    }

    /**
     * Returns what is under the crosshair of a player: what the game has found, or the drawn body
     * of a vehicle that is nearer and within his reach for entities.
     *
     * <p>A block or an entity that the ray meets first stays the target. So does a box of any
     * vehicle that the game has found: on level ground this adds little but the wheels.
     *
     * <p>The box of a section can stand many blocks above the drawn place, and the server only
     * looks at the box. Where it would drop the click the target stays as it was: else the arm
     * swings for nothing, and the item in the hand or the block behind gets no turn.
     *
     * @param found what the game has found; for a miss, how far it has looked
     * @param player the player
     * @param partialTick the part of the tick that has passed
     * @param vehicles the ids of the vehicles to look at; one that is gone or too far is left out
     * @return {@code found}, or a hit on the section that the ray meets or that stands over the
     *     wheel that it meets
     */
    public HitResult correct(HitResult found, Player player, float partialTick, IntList vehicles) {
        if (isOnAVehicle(found)) {
            return found;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        double free =
                Math.min(player.entityInteractionRange(), found.getLocation().distanceTo(eye));
        Vec3 way = player.getViewVector(partialTick).scale(free);

        VehicleSectionEntity nearest = null;
        double share = 1.0;
        for (int i = 0; i < vehicles.size(); i++) {
            if (!(player.level().getEntity(vehicles.getInt(i)) instanceof VehicleEntity vehicle)
                    || player.getVehicle() == vehicle
                    || !isNear(player, vehicle)) {
                continue;
            }
            if (meets(vehicle, eye, way) && hit.share < share) {
                VehicleSectionEntity section = sectionOf(vehicle, hit);
                if (section != null
                        && player.isWithinEntityInteractionRange(
                                section.getBoundingBox(), SERVER_SLACK)) {
                    nearest = section;
                    share = hit.share;
                }
            }
        }
        return nearest == null ? found : new EntityHitResult(nearest, eye.add(way.scale(share)));
    }

    /** Returns whether a ray meets the drawn body of a vehicle; {@link #hit} takes the place. */
    private boolean meets(VehicleEntity vehicle, Vec3 eye, Vec3 way) {
        turnIntoBody(vehicle, eye, way);
        return AimShape.first(
                vehicle.spec(), vehicle.variation(), vehicle.parts(), eyeInBody, wayInBody, hit);
    }

    /**
     * Returns how far an aimed place is ahead of a vehicle's place, along the body as it lies. This
     * is for a look in each frame: it reads the ground only when the vehicle has moved since.
     *
     * @param vehicle the vehicle
     * @param place the aimed place in the level
     */
    double forwardInBody(VehicleEntity vehicle, Vec3 place) {
        turnIntoBody(vehicle, place, Vec3.ZERO);
        return eyeInBody[0];
    }

    /** Turns a ray into the frame of a vehicle's body, by the last read of the ground under it. */
    private void turnIntoBody(VehicleEntity vehicle, Vec3 eye, Vec3 way) {
        GroundPose pose = vehicle.kind() == VehicleKind.TRUCK ? truckPose : jeepPose;
        pose.setLevel();
        VehicleTerrain.lastGroundPose(vehicle, pose);
        DyeTarget.intoBodyFrame(vehicle, pose, eye, way, eyeInBody, wayInBody);
    }

    private static boolean isOnAVehicle(HitResult found) {
        return found instanceof EntityHitResult hit
                && (hit.getEntity() instanceof VehicleSectionEntity
                        || hit.getEntity() instanceof VehicleEntity);
    }

    /** Returns the section that takes the click, or null while this side does not have it yet. */
    private static @Nullable VehicleSectionEntity sectionOf(
            VehicleEntity vehicle, AimShape.Hit hit) {
        return vehicle.section(
                hit.kind == AimShape.Kind.WHEEL
                        ? AimShape.sectionOfWheel(vehicle.spec(), hit.index)
                        : hit.index);
    }

    /**
     * Returns whether a clicked place lies on the drawn body of a vehicle, at the section that was
     * clicked. A section takes no click on another part of the vehicle: else a changed client could
     * click the nose of a truck and name a place at its tail.
     *
     * @param vehicle the vehicle
     * @param clicked what the player has clicked; only a section has a place on the drawn body
     * @param place the clicked place in the level
     */
    static boolean isOnTheBody(VehicleEntity vehicle, Entity clicked, Vec3 place) {
        if (!(clicked instanceof VehicleSectionEntity section)) {
            return false;
        }
        double[] placeInBody = new double[DyeTarget.AXES];
        DyeTarget.intoBodyFrame(vehicle, place, Vec3.ZERO, placeInBody, new double[DyeTarget.AXES]);
        VehicleSpec spec = vehicle.spec();
        return AimShape.covers(spec.sections().get(section.index()), placeInBody, MARGIN)
                && AimShape.holds(spec, vehicle.variation(), vehicle.parts(), placeInBody, MARGIN);
    }
}
