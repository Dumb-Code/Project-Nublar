package net.dumbcode.projectnublar.client.vehicle;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where one player is drawn who stands on the truck's deck or on a roof, for a client that watches
 * him. The game has him some ticks behind the vehicle, up to 13 blocks at full speed. His own
 * client tells his place on the vehicle, so he is drawn there, on the vehicle as this client sees
 * it. The ways onto it and off it take some ticks, so nobody ever sees him jump.
 *
 * <p>In each tick call {@link #ride} while {@link #rides} says so, else {@link #leave} until it
 * answers false. Client thread only.
 */
final class DeckPlace {
    /** Without a word from his client for this long he counts as gone. It tells once a second. */
    private static final int WORD_LASTS_TICKS = 40;

    /** The part of the way to the place that his client has told, in each tick. */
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

    /** Finds a point on the vehicle in the world. */
    @FunctionalInterface
    interface Finder {
        /**
         * Returns the drawn place of a point.
         *
         * @param forward blocks ahead of the vehicle's place
         * @param left blocks to the left of it
         * @param up blocks above it
         * @param partialTick the part of the running tick, 0 to 1
         */
        Vec3 find(double forward, double left, double up, float partialTick);
    }

    private int vehicleId;
    private boolean told;
    private int silentTicks;

    /** The place on the vehicle that his client told last: ahead (x), up (y) and left (z). */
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

    /** Whether the last tick had him on the vehicle, and how long he has been off it. */
    private boolean onBoard;

    private int leavingTicks;

    private float legSpeed;
    private float oldLegSpeed;
    private float legSwing;

    /**
     * Takes a word of his client. When he steps from one vehicle onto another, the server can send
     * on that he has left the first one after his place on the second one: he stays there then.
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

    /** Returns the entity id of the vehicle of the last word. */
    int vehicleId() {
        return vehicleId;
    }

    /** Whether his client has him on that vehicle, by a word that is not too old. */
    boolean rides() {
        return told && silentTicks < WORD_LASTS_TICKS;
    }

    /**
     * Moves him on by one tick on the vehicle, after it has moved.
     *
     * @param realBefore where the game had him at the start of this tick, so where it drew him last
     * @param finder finds a point on the vehicle
     */
    void ride(Vec3 realBefore, Finder finder) {
        silentTicks++;
        if (onBoard) {
            oldSpot = spot;
            spot = spot.lerp(word, STEP_SHARE);
            oldGap = gap;
        } else {
            onBoard = true;
            spot = word;
            oldSpot = word;
            oldGap = (drawn == null ? realBefore : drawn).subtract(find(finder, spot, 0.0F));
        }
        Vec3 rest = oldGap.scale(JOIN_REST);
        gap = rest.lengthSqr() < NO_GAP_BLOCKS * NO_GAP_BLOCKS ? Vec3.ZERO : rest;
        moveLegs(Math.hypot(spot.x - oldSpot.x, spot.z - oldSpot.z));
        oldDrawn = drawn;
        drawn = find(finder, spot, 1.0F).add(gap);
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
        double share = LEAVE_SHARE + LEAVE_GROWTH * leavingTicks;
        oldDrawn = drawn;
        drawn = drawn.lerp(real, Math.min(share, 1.0));
        return share < 1.0;
    }

    /**
     * Returns where he is drawn in a frame.
     *
     * @param partialTick the part of the running tick, 0 to 1
     * @param finder finds a point on the vehicle; not asked when he has left it
     */
    Vec3 at(float partialTick, Finder finder) {
        if (onBoard) {
            return find(finder, oldSpot.lerp(spot, partialTick), partialTick)
                    .add(oldGap.lerp(gap, partialTick));
        }
        if (drawn == null) {
            throw new IllegalStateException("No tick has run yet");
        }
        return oldDrawn == null ? drawn : oldDrawn.lerp(drawn, partialTick);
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

    private static Vec3 find(Finder finder, Vec3 point, float partialTick) {
        return finder.find(point.x, point.z, point.y, partialTick);
    }

    // ---- The legs: only his own steps on the vehicle move them ----

    /** Goes on from the legs as the game has them, so that they do not jump. */
    void startLegs(float swing, float speed) {
        legSwing = swing;
        legSpeed = speed;
        oldLegSpeed = speed;
    }

    private void moveLegs(double way) {
        oldLegSpeed = legSpeed;
        float wanted = (float) Math.min(way * LEGS_PER_BLOCK, 1.0);
        legSpeed += (wanted - legSpeed) * LEGS_SHARE;
        legSwing += legSpeed;
    }

    /** Returns how fast the legs swing, 0 to 1. */
    float legSpeed(float partialTick) {
        return Math.min(Mth.lerp(partialTick, oldLegSpeed, legSpeed), 1.0F);
    }

    /** Returns how far the swing of the legs has come. */
    float legSwing(float partialTick) {
        return legSwing - legSpeed * (1.0F - partialTick);
    }
}
