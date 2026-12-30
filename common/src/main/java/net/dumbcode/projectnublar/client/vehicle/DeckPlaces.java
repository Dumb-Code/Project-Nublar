package net.dumbcode.projectnublar.client.vehicle;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.dumbcode.projectnublar.client.renderer.detail.CarriedAnimals;
import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * Draws the players and the animals who ride on top of a vehicle where they are: on its deck or
 * roof, also while it tilts on a slope. {@link DeckPlace} has the way of one of them; {@link
 * DeckRide} moves the local player himself. Client thread only.
 *
 * <p>Only the picture changes, with its shadow and its name, and the box with which the game
 * decides whether somebody is in view and under the crosshair. The server has the real place of
 * everybody, and it looks there whether a click was near enough.
 */
public final class DeckPlaces {
    /** Whom this client sees on top of a vehicle, by their entity ids. */
    private static final Int2ObjectMap<DeckPlace> PLACES = new Int2ObjectOpenHashMap<>();

    /** A calf takes three swings of its legs for one of a cow, as in the game. */
    private static final float STRIDE_OF_YOUNG = 3.0F;

    /** Used again in each frame, so that nobody on a deck costs a new object there. */
    private static final Vector3d AT = new Vector3d();

    private static final Vector3f ON_BODY = new Vector3f();

    private DeckPlaces() {
        throw new AssertionError("No instances");
    }

    /** Lets the renderers and the clips of the animals ask this class. Called once at the start. */
    static void init() {
        CarriedAnimals.setCarrier(
                new CarriedAnimals.Carrier() {
                    @Override
                    public void draw(
                            LivingEntity animal, LivingEntityRenderState state, float partialTick) {
                        DeckPlaces.drawOnBoard(animal, state, partialTick);
                    }

                    @Override
                    public boolean isCarried(LivingEntity animal) {
                        DeckPlace place = placeOf(animal);
                        return place != null && place.drawn() != null;
                    }

                    @Override
                    public double ownStep(LivingEntity animal, Direction.Axis axis) {
                        return DeckPlaces.ownStep(animal, axis);
                    }
                });
    }

    /**
     * Takes the word of the server about another player or an animal.
     *
     * @param word the place on a vehicle, or that the rider has left it
     */
    static void take(DeckRiderPayload word) {
        DeckPlace place = PLACES.get(word.riderId());
        if (place == null) {
            if (!word.rides()) {
                return;
            }
            place = new DeckPlace();
            PLACES.put(word.riderId(), place);
        }
        place.tell(word.vehicleId(), word.rides(), word.forward(), word.left(), word.up());
        if (word.rides()) {
            place.tellYaw(word.yaw());
        }
    }

    /**
     * Moves every one of them on. Runs at the end of each client tick, after every entity.
     *
     * @param level the level of the client, or null when it is in none
     */
    static void tick(@Nullable ClientLevel level) {
        if (level == null) {
            PLACES.clear();
        }
        if (PLACES.isEmpty()) {
            return;
        }
        ObjectIterator<Int2ObjectMap.Entry<DeckPlace>> places =
                PLACES.int2ObjectEntrySet().iterator();
        while (places.hasNext()) {
            Int2ObjectMap.Entry<DeckPlace> entry = places.next();
            if (!(level.getEntity(entry.getIntKey()) instanceof LivingEntity rider)
                    || rider == Minecraft.getInstance().player
                    || rider.isPassenger()) {
                // He is out of sight, or sits on a seat now.
                places.remove();
            } else if (!move(level, rider, entry.getValue())) {
                // Back to his own box.
                rider.setPos(rider.position());
                places.remove();
            }
        }
    }

    private static boolean move(ClientLevel level, LivingEntity rider, DeckPlace place) {
        Vec3 before = place.drawn();
        if (place.rides() && level.getEntity(place.vehicleId()) instanceof VehicleEntity vehicle) {
            if (before == null) {
                before = new Vec3(rider.xo, rider.yo, rider.zo);
                place.startLegs(
                        rider.walkAnimation.position(),
                        rider.walkAnimation.speed(),
                        rider.isBaby() ? STRIDE_OF_YOUNG : 1.0F);
                place.startBody(rider.yBodyRotO);
            }
            turn(rider, place, vehicle.getYRot());
            place.ride(before, vehicle, DeckPlaces::find);
        } else if (!place.leave(rider.position())) {
            return false;
        } else if (rider instanceof Dinosaur animal) {
            place.turnBack(animal.getYRot());
            DinoBodyRotationControl.turnBody(animal, place.oldBodyYaw(), place.bodyYaw());
        }
        Vec3 now = place.drawn();
        if (now != null) {
            // The game leaves out whoever has his box out of view: at full speed his real place is
            // behind the camera of the driver's outside view.
            rider.setBoundingBox(
                    boxAt(rider, before == null ? now : before).minmax(boxAt(rider, now)));
            if (rider instanceof Dinosaur animal) {
                DinosaurPart.moveToPicture(animal, now);
            }
        }
        return true;
    }

    /**
     * Turns the body of somebody on board with his vehicle, in the tick in which this client turns
     * the vehicle. The yaw of a dinosaur comes from the server some ticks later, so its body has
     * that of the vehicle and its own one on it.
     *
     * @param vehicleYaw the yaw of the vehicle in this tick, in degrees
     */
    static void turn(LivingEntity rider, DeckPlace place, float vehicleYaw) {
        float turned = place.turnWith(vehicleYaw);
        if (rider instanceof Dinosaur animal) {
            DinoBodyRotationControl.turnBody(animal, place.oldBodyYaw(), place.bodyYaw());
        } else {
            turnWhoIsDown(rider, turned);
        }
    }

    /**
     * Turns the body of an animal of the game that is down with its vehicle. A client never turns
     * such a body by itself, and nobody tells it that the vehicle has turned the animal. The body
     * of every other animal follows the yaw, which comes from the server.
     *
     * @param turned how far the vehicle has turned in this tick, in degrees
     */
    private static void turnWhoIsDown(LivingEntity rider, float turned) {
        boolean isDown =
                switch (rider) {
                    case Camel camel -> camel.refuseToMove();
                    case Armadillo armadillo -> armadillo.isScared();
                    default -> false;
                };
        if (isDown) {
            rider.setYBodyRot(rider.yBodyRot + turned);
        }
    }

    /**
     * Returns whether this client draws somebody on a vehicle, or on his way down from it. His real
     * place is some blocks behind it then.
     */
    static boolean isDrawnOn(Entity rider, VehicleEntity vehicle) {
        DeckPlace place = PLACES.isEmpty() ? null : PLACES.get(rider.getId());
        return place != null && place.vehicleId() == vehicle.getId();
    }

    private static AABB boxAt(LivingEntity rider, Vec3 place) {
        return rider.getDimensions(rider.getPose()).makeBoundingBox(place);
    }

    /**
     * Finds where a point on a vehicle is drawn. The solid body is always level; the drawn one goes
     * with the ground and its springs.
     */
    private static void find(
            VehicleEntity vehicle,
            double forward,
            double left,
            double up,
            float partialTick,
            Vector3d out) {
        float yaw = vehicle.getYRot(partialTick);
        BodyMotion.Pose pose = VehicleClientState.of(vehicle).body.pose(partialTick);
        Vector3f moved = pose.moveWithBody(forward, left, up, ON_BODY);
        out.set(
                Mth.lerp(partialTick, vehicle.xo, vehicle.getX())
                        + VehicleSpec.offsetX(-moved.z, -moved.x, yaw),
                Mth.lerp(partialTick, vehicle.yo, vehicle.getY()) + moved.y,
                Mth.lerp(partialTick, vehicle.zo, vehicle.getZ())
                        + VehicleSpec.offsetZ(-moved.z, -moved.x, yaw));
    }

    /**
     * Puts the picture of a player onto the vehicle on which he rides. Called for each player who
     * sits on no seat, when the rest of his state is filled. Everybody else stays as he is.
     *
     * @param avatar the player
     * @param state his render state
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static void draw(Avatar avatar, AvatarRenderState state, float partialTick) {
        if (avatar == Minecraft.getInstance().player) {
            Vec3 shift = DeckRide.shift(partialTick);
            state.x += shift.x;
            state.y += shift.y;
            state.z += shift.z;
            return;
        }
        drawOnBoard(avatar, state, partialTick);
    }

    /** Puts the picture of a player or of an animal onto its vehicle, and makes no new object. */
    private static void drawOnBoard(
            LivingEntity rider, LivingEntityRenderState state, float partialTick) {
        DeckPlace place = placeOf(rider);
        Vec3 drawn = place == null ? null : place.drawn();
        if (drawn == null) {
            return;
        }
        VehicleEntity vehicle = vehicleUnder(rider, place);
        if (place.isOnBoard() && vehicle == null) {
            // The vehicle has gone since the last tick: he stays where he was drawn until the next.
            AT.set(drawn.x, drawn.y, drawn.z);
        } else {
            place.at(partialTick, vehicle, DeckPlaces::find, AT);
        }
        state.x = AT.x;
        state.y = AT.y;
        state.z = AT.z;
        if (place.isOnBoard()) {
            // The game takes the way of the vehicle for his own and lets him run.
            state.walkAnimationPos = place.legSwing(partialTick);
            state.walkAnimationSpeed = place.legSpeed(partialTick);
        }
    }

    /** Returns the way of an animal in this tick, without the way of the vehicle under it. */
    private static double ownStep(LivingEntity animal, Direction.Axis axis) {
        DeckPlace place = placeOf(animal);
        VehicleEntity vehicle = place == null ? null : vehicleUnder(animal, place);
        if (vehicle == null) {
            return CarriedAnimals.wayOf(animal, axis);
        }
        float yaw = vehicle.getYRot();
        return axis.choose(
                VehicleSpec.offsetX(place.stepAhead(), place.stepLeft(), yaw),
                0.0,
                VehicleSpec.offsetZ(place.stepAhead(), place.stepLeft(), yaw));
    }

    private static @Nullable DeckPlace placeOf(LivingEntity rider) {
        return PLACES.isEmpty() ? null : PLACES.get(rider.getId());
    }

    /** Returns the vehicle on which somebody is drawn; null when he has left it or it has gone. */
    private static @Nullable VehicleEntity vehicleUnder(LivingEntity rider, DeckPlace place) {
        return place.isOnBoard()
                        && rider.level().getEntity(place.vehicleId())
                                instanceof VehicleEntity vehicle
                ? vehicle
                : null;
    }
}
