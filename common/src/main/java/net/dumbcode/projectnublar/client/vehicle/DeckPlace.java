package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

/**
 * Where one player or one animal is drawn who stands on the truck's deck or on a roof, for a client
 * that watches him. The game has him some ticks behind the vehicle, up to 13 blocks at full speed.
 * The server tells his place on the vehicle, so he is drawn there, on the vehicle as this client
 * sees it. The ways onto it and off it take some ticks, so nobody ever sees him jump.
 *
 * <p>In each tick call {@link #ride} while {@link #rides} says so, else {@link #leave} until it
 * answers false. Client thread only.
 */
final class DeckPlace {
    /** Without a word about him for this long he counts as gone. It comes once a second. */
    private static final int WORD_LASTS_TICKS = 40;

    /** The part of the way to the place that was told, in each tick. */
    private static final double STEP_SHARE = 0.5;

    /** The part of the way onto the vehicle that is left after each tick. */
    private static final double JOIN_REST = 0.7;

    /** Nobody sees a rest of that way that is shorter than this, in blocks. */
    private static final double NO_GAP_BLOCKS = 0.01;

    /** The part of the way back to his real place in the first tick; it grows in each one. */
    private static final double LEAVE_SHARE = 0.2;

    private static final double LEAVE_GROWTH = 0.06;

    /** Further off than this he was teleported, in blocks. */
    private static final double TELEPORT_BLOCKS = 48.0;

    /** Vanilla's numbers for the legs of a living entity. */
    private static final double LEGS_PER_BLOCK = 4.0;

    private static final float LEGS_SHARE = 0.4F;

    /**
     * Finds a point on a vehicle in the world. It takes the vehicle and the object for its answer,
     * so that a frame makes no new object.
     *
     * @param <V> the vehicle
     */
    @FunctionalInterface
    interface Finder<V> {
        /**
         * Finds the drawn place of a point.
         *
         * @param vehicle the vehicle
         * @param forward blocks ahead of the vehicle's place
         * @param left blocks to the left of it
         * @param up blocks above it
         * @param partialTick the part of the running tick, 0 to 1
         * @param out takes the place
         */
        void find(
                V vehicle, double forward, double left, double up, float partialTick, Vector3d out);
    }

    private int vehicleId;
    private boolean told;
    private int silentTicks;

    /** The place on the vehicle that was told last: ahead (x), up (y) and left (z). */
    private Vec3 word = Vec3.ZERO;

    /** The place on the vehicle where he is drawn, now and one tick ago. */
    private Vec3 spot = Vec3.ZERO;

    private Vec3 oldSpot = Vec3.ZERO;

    /** How far he is still off that place on the way onto the vehicle, in the world. */
    private Vec3 gap = Vec3.ZERO;

    private Vec3 oldGap = Vec3.ZERO;

    /** Where he was drawn at the end of this tick and of the last one; null before the first. */
    private @Nullable Vec3 drawn;

    private @Nullable Vec3 oldDrawn;

    /** The yaw of the vehicle at the end of the last tick on it, in degrees. */
    private float vehicleYaw;

    /** How far he is turned against the vehicle: by the last word, and as drawn, in degrees. */
    private float wordYaw;

    private float yaw;

    /** The yaw of his body in the world, now and one tick ago, in degrees. */
    private float bodyYaw;

    private float oldBodyYaw;

    /** Whether the last tick had him on the vehicle, and how long he has been off it. */
    private boolean onBoard;

    private int leavingTicks;

    private float legSpeed;
    private float oldLegSpeed;
    private float legSwing;

    /** How far his legs swing for the same way, against those of an adult. */
    private float stride = 1.0F;

    /**
     * Takes a word about him. When he steps from one vehicle onto another, the server can send on
     * that he has left the first one after his place on the second one: he stays there then.
     *
     * @param vehicle the entity id of the vehicle
     * @param rides whether he rides on it now; the place counts only then
     */
    void tell(int vehicle, boolean rides, double forward, double left, double up) {
        if (!rides && vehicle != vehicleId) {
            return;
        }
        silentTicks = 0;
        told = rides;
        if (!rides) {
            return;
        }
        if (vehicle != vehicleId) {
            // From one vehicle onto another: a new way onto it, from where he is drawn.
            onBoard = false;
        }
        vehicleId = vehicle;
        word = new Vec3(forward, up, left);
    }

    /**
     * Takes how far he is turned against the vehicle, from a word that he rides on it.
     *
     * @param againstVehicle the yaw of his body less that of the vehicle, in degrees
     */
    void tellYaw(float againstVehicle) {
        wordYaw = againstVehicle;
    }

    /** Returns the entity id of the vehicle of the last word. */
    int vehicleId() {
        return vehicleId;
    }

    /** Whether he is on that vehicle, by a word that is not too old. */
    boolean rides() {
        return told && silentTicks < WORD_LASTS_TICKS;
    }

    /**
     * Takes the yaw of the vehicle in this tick, and turns his body with it. His drawn yaw stays
     * where it is no farther from the word than the step of a packet: that is no turn of his. Call
     * it before {@link #ride}.
     *
     * @param vehicleNow the yaw of the vehicle, in degrees
     * @return how far the vehicle has turned him since the last tick, in degrees; 0 in the first
     *     tick on it
     */
    float turnWith(float vehicleNow) {
        float turned = onBoard ? Mth.wrapDegrees(vehicleNow - vehicleYaw) : 0.0F;
        vehicleYaw = vehicleNow;
        float drawn = onBoard ? yaw : Mth.wrapDegrees(bodyYaw - vehicleNow);
        if (Mth.degreesDifferenceAbs(drawn, wordYaw) <= DinoBodyRotationControl.YAW_STEP) {
            yaw = drawn;
        } else {
            yaw = onBoard ? Mth.rotLerp((float) STEP_SHARE, drawn, wordYaw) : wordYaw;
        }
        oldBodyYaw = bodyYaw;
        bodyYaw = vehicleNow + yaw;
        return turned;
    }

    /** Goes on from the yaw with which the game has drawn his body, in degrees. */
    void startBody(float drawnYaw) {
        bodyYaw = drawnYaw;
    }

    /** Turns his body one tick nearer to its real yaw. Call it after {@link #leave}. */
    void turnBack(float real) {
        oldBodyYaw = bodyYaw;
        bodyYaw = Mth.rotLerp((float) Math.min(leaveShare(), 1.0), bodyYaw, real);
    }

    /** Returns the yaw of his body in the world at the end of the last tick, in degrees. */
    float bodyYaw() {
        return bodyYaw;
    }

    /** Returns {@link #bodyYaw} one tick before. */
    float oldBodyYaw() {
        return oldBodyYaw;
    }

    /**
     * Moves him on by one tick on the vehicle, after it has moved.
     *
     * @param realBefore where the game had him at the start of this tick, so where it drew him last
     * @param vehicle the vehicle
     * @param finder finds a point on the vehicle
     */
    <V> void ride(Vec3 realBefore, V vehicle, Finder<V> finder) {
        silentTicks++;
        if (onBoard) {
            oldSpot = spot;
            spot = spot.lerp(word, STEP_SHARE);
            oldGap = gap;
        } else {
            onBoard = true;
            spot = word;
            oldSpot = word;
            oldGap = (drawn == null ? realBefore : drawn).subtract(find(vehicle, finder, 0.0F));
        }
        Vec3 rest = oldGap.scale(JOIN_REST);
        gap = rest.lengthSqr() < NO_GAP_BLOCKS * NO_GAP_BLOCKS ? Vec3.ZERO : rest;
        moveLegs(Math.hypot(stepAhead(), stepLeft()));
        oldDrawn = drawn;
        drawn = find(vehicle, finder, 1.0F).add(gap);
    }

    /**
     * Moves him one tick nearer to his real place, when he does not ride any more.
     *
     * @param real where the game has him
     * @return false when he is there, and the game can draw him again
     */
    boolean leave(Vec3 real) {
        if (drawn == null || drawn.distanceToSqr(real) > TELEPORT_BLOCKS * TELEPORT_BLOCKS) {
            return false;
        }
        leavingTicks = onBoard ? 0 : leavingTicks + 1;
        onBoard = false;
        double share = leaveShare();
        oldDrawn = drawn;
        drawn = drawn.lerp(real, Math.min(share, 1.0));
        return share < 1.0;
    }

    private double leaveShare() {
        return LEAVE_SHARE + LEAVE_GROWTH * leavingTicks;
    }

    /**
     * Finds where he is drawn in a frame, and makes no new object.
     *
     * @param partialTick the part of the running tick, 0 to 1
     * @param vehicle the vehicle; when he has left it nobody asks for it, and it can be null
     * @param finder finds a point on the vehicle
     * @param out takes the place
     * @return {@code out}
     */
    <V> Vector3d at(float partialTick, @Nullable V vehicle, Finder<V> finder, Vector3d out) {
        if (onBoard) {
            finder.find(
                    vehicle,
                    Mth.lerp(partialTick, oldSpot.x, spot.x),
                    Mth.lerp(partialTick, oldSpot.z, spot.z),
                    Mth.lerp(partialTick, oldSpot.y, spot.y),
                    partialTick,
                    out);
            return out.add(
                    Mth.lerp(partialTick, oldGap.x, gap.x),
                    Mth.lerp(partialTick, oldGap.y, gap.y),
                    Mth.lerp(partialTick, oldGap.z, gap.z));
        }
        if (drawn == null) {
            throw new IllegalStateException("No tick has run yet");
        }
        Vec3 from = oldDrawn == null ? drawn : oldDrawn;
        return out.set(
                Mth.lerp(partialTick, from.x, drawn.x),
                Mth.lerp(partialTick, from.y, drawn.y),
                Mth.lerp(partialTick, from.z, drawn.z));
    }

    /** Whether he is drawn on the vehicle, and not on his way back from it. */
    boolean isOnBoard() {
        return onBoard;
    }

    /** Returns where he was drawn at the end of the last tick, or null before the first. */
    @Nullable
    Vec3 drawn() {
        return drawn;
    }

    /** Returns where his place on the vehicle is in the world. */
    private <V> Vec3 find(V vehicle, Finder<V> finder, float partialTick) {
        Vector3d found = new Vector3d();
        finder.find(vehicle, spot.x, spot.z, spot.y, partialTick, found);
        return new Vec3(found.x, found.y, found.z);
    }

    // ---- The legs: only his own steps on the vehicle move them ----

    /** Returns how far he went ahead on the vehicle in the last tick, in blocks. */
    double stepAhead() {
        return spot.x - oldSpot.x;
    }

    /** Returns how far he went to the left on the vehicle in the last tick, in blocks. */
    double stepLeft() {
        return spot.z - oldSpot.z;
    }

    /**
     * Goes on from the legs as the game has them, so that they do not jump.
     *
     * @param swing how far their swing has come
     * @param speed how fast they swing, 0 to 1
     * @param strideShare how far they swing for the same way, against those of an adult
     */
    void startLegs(float swing, float speed, float strideShare) {
        legSwing = swing;
        legSpeed = speed;
        oldLegSpeed = speed;
        stride = strideShare;
    }

    private void moveLegs(double way) {
        oldLegSpeed = legSpeed;
        float wanted = (float) Math.min(way * LEGS_PER_BLOCK, 1.0);
        legSpeed += (wanted - legSpeed) * LEGS_SHARE;
        legSwing += legSpeed * stride;
    }

    /** Returns how fast the legs swing, 0 to 1. */
    float legSpeed(float partialTick) {
        return Math.min(Mth.lerp(partialTick, oldLegSpeed, legSpeed), 1.0F);
    }

    /** Returns how far the swing of the legs has come. */
    float legSwing(float partialTick) {
        return legSwing - legSpeed * stride * (1.0F - partialTick);
    }
}
