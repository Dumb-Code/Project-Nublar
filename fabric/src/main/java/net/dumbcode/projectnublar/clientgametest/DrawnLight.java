package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The light of the lamps in a drawing of a vehicle: the soft picture on the road ahead, the red
 * shine behind, the halos of the rear lamps and the beam in the air. Only reads.
 *
 * @param drawn the drawing
 */
record DrawnLight(DrawnVehicle drawn) {
    /** The start of the names of the two pictures of light on the ground, for each vehicle. */
    private static final String ON_THE_GROUND = "dynamic/vehicle_light_";

    private static final String AHEAD = "_headlight";
    private static final String BEHIND = "_tail";

    /** The halos use a picture of the mod with this in its name, or the game's own soft spot. */
    private static final List<String> HALO = List.of("halo", "particle/flash.png");

    private static final int CORNERS = 4;
    private static final double OPAQUE = 255;

    /** A strip of the beam reaches farther ahead than any part of a vehicle, in blocks. */
    private static final double BEAM_AHEAD = 15;

    /**
     * The light on the ground at one place.
     *
     * @param alpha the opacity of the picture there, 0 to 1; the picture's own fading is not in it
     * @param up the height of the picture above the vehicle's place, in blocks
     */
    record Spot(double alpha, double up) {}

    /** Returns the soft light on the road ahead, or null when none is drawn. */
    @Nullable
    Pass pool() {
        return onTheGround(AHEAD);
    }

    /** Returns the red shine on the road behind, or null when none is drawn. */
    @Nullable
    Pass shine() {
        return onTheGround(BEHIND);
    }

    private @Nullable Pass onTheGround(String use) {
        for (Pass pass : this.drawn.passes(ON_THE_GROUND)) {
            if (pass.size() > 0 && pass.type().toString().contains(use)) {
                return pass;
            }
        }
        return null;
    }

    /** Returns the soft light on the road ahead. */
    Pass requirePool() {
        Pass pool = pool();
        require(pool != null, "No soft light lies on the road");
        return pool;
    }

    /** Returns the number of halos. */
    int halos() {
        return haloPasses().stream().mapToInt(Pass::size).sum() / CORNERS;
    }

    /** Returns the opacity of the strongest halo, 0 to 1. */
    double haloStrength() {
        return haloPasses().stream().mapToDouble(DrawnLight::strongest).max().orElse(0);
    }

    private List<Pass> haloPasses() {
        return this.drawn.passes().stream()
                .filter(pass -> HALO.stream().anyMatch(pass.type().toString()::contains))
                .toList();
    }

    /** Returns the opacity of the strongest corner of a pass, 0 to 1. */
    static double strongest(Pass pass) {
        int most = 0;
        for (int corner = 0; corner < pass.size(); corner++) {
            most = Math.max(most, ARGB.alpha(pass.colour(corner)));
        }
        return most / OPAQUE;
    }

    /** Returns the opacity of the glowing part of a lamp, 0 to 1; 0 when it is not drawn. */
    double lamp(String mask) {
        List<Pass> passes = this.drawn.passes(mask);
        return passes.isEmpty() ? 0 : strongest(passes.getFirst());
    }

    /** Returns how far ahead of the vehicle's place the beam in the air reaches; 0 = no beam. */
    double beamReach() {
        double reach = 0;
        for (Pass pass : this.drawn.passes()) {
            if (!pass.type().toString().contains(ON_THE_GROUND)) {
                for (int corner = 0; corner < pass.size(); corner++) {
                    reach = Math.max(reach, pass.forward(corner));
                }
            }
        }
        return reach > BEAM_AHEAD ? reach : 0;
    }

    /**
     * Returns the light that lies at a place, or null when the pass draws nothing there. The
     * squares of light lie on the blocks, so their sides run along the axes of the world.
     *
     * @param at the place, from the vehicle's place, with the axes of the world
     */
    static @Nullable Spot at(Pass pass, Vec3 at) {
        Spot best = null;
        for (int first = 0; first < pass.size(); first += CORNERS) {
            Vec3 low = pass.place(first);
            Vec3 high = low;
            for (int corner = first + 1; corner < first + CORNERS; corner++) {
                Vec3 place = pass.place(corner);
                low = new Vec3(Math.min(low.x, place.x), low.y, Math.min(low.z, place.z));
                high = new Vec3(Math.max(high.x, place.x), high.y, Math.max(high.z, place.z));
            }
            boolean isInside = at.x >= low.x && at.x <= high.x && at.z >= low.z && at.z <= high.z;
            if (isInside && (best == null || low.y > best.up())) {
                best = new Spot(between(pass, first, low, high, at), low.y);
            }
        }
        return best;
    }

    /** Returns the opacity between the four corners of a square. */
    private static double between(Pass pass, int first, Vec3 low, Vec3 high, Vec3 at) {
        double alongX = (at.x - low.x) / (high.x - low.x);
        double alongZ = (at.z - low.z) / (high.z - low.z);
        double sum = 0;
        for (int corner = first; corner < first + CORNERS; corner++) {
            Vec3 place = pass.place(corner);
            double shareX = place.x > low.x ? alongX : 1 - alongX;
            double shareZ = place.z > low.z ? alongZ : 1 - alongZ;
            sum += shareX * shareZ * ARGB.alpha(pass.colour(corner)) / OPAQUE;
        }
        return sum;
    }

    /**
     * How a picture of light lies on a vehicle: the place on the picture for each place beside and
     * ahead of the vehicle. The picture is fixed to the vehicle when every frame gives the same.
     *
     * @param leftAtZero the place across the picture at the middle of the vehicle, 0 to 1
     * @param perLeft how much it grows with each block to the left
     * @param forwardAtZero the place down the picture at the vehicle's place, 0 to 1
     * @param perForward how much it grows with each block ahead
     */
    record Lie(double leftAtZero, double perLeft, double forwardAtZero, double perForward) {
        /** Reads it from the corners that are farthest from each other. */
        static Lie of(Pass pass) {
            int left = 0;
            int right = 0;
            int near = 0;
            int far = 0;
            for (int corner = 1; corner < pass.size(); corner++) {
                left = pass.left(corner) > pass.left(left) ? corner : left;
                right = pass.left(corner) < pass.left(right) ? corner : right;
                near = pass.forward(corner) < pass.forward(near) ? corner : near;
                far = pass.forward(corner) > pass.forward(far) ? corner : far;
            }
            double perLeft = (pass.u(left) - pass.u(right)) / (pass.left(left) - pass.left(right));
            double perForward =
                    (pass.v(far) - pass.v(near)) / (pass.forward(far) - pass.forward(near));
            return new Lie(
                    pass.u(left) - perLeft * pass.left(left),
                    perLeft,
                    pass.v(far) - perForward * pass.forward(far),
                    perForward);
        }

        /** Returns how far off the picture lies at the worst corner of another frame, 0 to 1. */
        double farthestOff(Pass pass) {
            double most = 0;
            for (int corner = 0; corner < pass.size(); corner++) {
                double u = this.leftAtZero + this.perLeft * pass.left(corner);
                double v = this.forwardAtZero + this.perForward * pass.forward(corner);
                most = Math.max(most, Math.abs(pass.u(corner) - u));
                most = Math.max(most, Math.abs(pass.v(corner) - v));
            }
            return most;
        }
    }
}
