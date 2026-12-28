package net.dumbcode.projectnublar.entity.vehicle;

import java.util.List;

/**
 * Where a vehicle takes a click: its solid sections and its wheels, as boxes that stand straight in
 * the frame of its drawn body. On level ground the sections of the shape are where the solid boxes
 * are. On a slope those stay level, and this shape tilts with the picture. A wheel has no solid box
 * at all: its lower half is in the open gap under the body.
 *
 * <p>A place in the frame of the body is forward, left and up from the vehicle's place, in blocks;
 * {@code DyeTarget.intoBodyFrame} brings a ray into it. Pure: only numbers, no level and no entity.
 * It names {@link VehicleSpec}, so it stands here and not in the package of the rules.
 */
public final class AimShape {
    private static final int FORWARD = 0;
    private static final int LEFT = 1;
    private static final int UP = 2;

    private AimShape() {
        throw new AssertionError("No instances");
    }

    /** What a ray meets. */
    public enum Kind {
        /** No box of the vehicle. */
        NONE,

        /** A section of the body: {@link VehicleSpec#sections}. */
        SECTION,

        /** A wheel, in the order of {@link VehicleSpec#wheelForward}. */
        WHEEL
    }

    /** What {@link #first} has found. It is reused, so that a look in each frame makes nothing. */
    public static final class Hit {
        /** What the ray meets first; the other fields count only when this is not NONE. */
        public Kind kind = Kind.NONE;

        /** The number of the section or of the wheel, from 0. */
        public int index;

        /** The place on the box, in blocks ahead of the vehicle's place. */
        public double forward;

        /** The place on the box, in blocks to the left of the vehicle's place. */
        public double left;

        /** The place on the box, in blocks above the vehicle's place. */
        public double up;

        /** The part of the way from the eye to the place: above 1 it lies beyond the way. */
        public double share;

        /** Where the ray enters and leaves the box in hand, as parts of the way. */
        private double enters;

        private double leaves;

        private void startBox() {
            enters = Double.NEGATIVE_INFINITY;
            leaves = Double.POSITIVE_INFINITY;
        }

        /** Leaves of the ray only what lies between two sides of the box in hand. */
        private void cut(double eye, double way, double low, double high) {
            if (way == 0.0) {
                if (eye < low || eye > high) {
                    leaves = Double.NEGATIVE_INFINITY;
                }
                return;
            }
            double toLow = (low - eye) / way;
            double toHigh = (high - eye) / way;
            enters = Math.max(enters, Math.min(toLow, toHigh));
            leaves = Math.min(leaves, Math.max(toLow, toHigh));
        }

        /** Keeps the box in hand when it is the nearest one so far that the ray enters. */
        private void endBox(Kind boxKind, int boxIndex) {
            // A box around the eye does not count, as for the solid boxes: he looks out of it.
            if (enters > 0.0 && enters <= leaves && enters < share) {
                kind = boxKind;
                index = boxIndex;
                share = enters;
            }
        }
    }

    /**
     * Finds the first box of a vehicle that a ray meets. A box that holds the eye does not count.
     *
     * @param spec the measures of the vehicle
     * @param variation its variation, from 1
     * @param parts the parts that it has, one bit per part; a wheel that is not on has no box
     * @param eyeInBody the start of the ray, in the frame of the body
     * @param wayInBody the way of the ray in the same frame, of any length
     * @param out takes the box and the place on it
     * @return false when the ray meets none
     */
    public static boolean first(
            VehicleSpec spec,
            int variation,
            int parts,
            double[] eyeInBody,
            double[] wayInBody,
            Hit out) {
        out.kind = Kind.NONE;
        out.share = Double.POSITIVE_INFINITY;
        boolean allWheelsOn = spec.hasAllWheels(parts);
        boolean closedRoof = spec.closedRoof(variation, parts);
        List<VehicleSpec.Section> sections = spec.sections();
        for (int i = 0; i < sections.size(); i++) {
            VehicleSpec.Section section = sections.get(i);
            double half = section.size() / 2.0;
            double bottom = section.bottom(allWheelsOn);
            out.startBox();
            cut(out, FORWARD, eyeInBody, wayInBody, section.forward(), half);
            cut(out, LEFT, eyeInBody, wayInBody, section.left(), half);
            out.cut(eyeInBody[UP], wayInBody[UP], bottom, section.top(closedRoof));
            out.endBox(Kind.SECTION, i);
        }

        double radius = spec.wheelRadius();
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            if (!hasWheel(spec, parts, wheel)) {
                continue;
            }
            out.startBox();
            cut(out, FORWARD, eyeInBody, wayInBody, spec.wheelForward()[wheel], radius);
            cut(out, LEFT, eyeInBody, wayInBody, spec.wheelLeft()[wheel], spec.tyreWidth() / 2.0);
            cut(out, UP, eyeInBody, wayInBody, radius, radius);
            out.endBox(Kind.WHEEL, wheel);
        }

        if (out.kind == Kind.NONE) {
            return false;
        }
        out.forward = eyeInBody[FORWARD] + wayInBody[FORWARD] * out.share;
        out.left = eyeInBody[LEFT] + wayInBody[LEFT] * out.share;
        out.up = eyeInBody[UP] + wayInBody[UP] * out.share;
        return true;
    }

    /** Cuts the ray along one axis at the two sides of a box. */
    private static void cut(
            Hit out, int axis, double[] eye, double[] way, double middle, double half) {
        out.cut(eye[axis], way[axis], middle - half, middle + half);
    }

    /**
     * Returns whether a place lies on the shape of a vehicle, in it or beside it within a margin:
     * the test of the server for a place that a client says it has clicked.
     *
     * @param spec the measures of the vehicle
     * @param variation its variation, from 1
     * @param parts the parts that it has, one bit per part
     * @param pointInBody the place, in the frame of the body
     * @param margin how far beside a box a place still counts, in blocks
     */
    public static boolean holds(
            VehicleSpec spec, int variation, int parts, double[] pointInBody, double margin) {
        boolean allWheelsOn = spec.hasAllWheels(parts);
        boolean closedRoof = spec.closedRoof(variation, parts);
        List<VehicleSpec.Section> sections = spec.sections();
        for (int i = 0; i < sections.size(); i++) {
            VehicleSpec.Section section = sections.get(i);
            if (covers(section, pointInBody, margin)
                    && pointInBody[UP] >= section.bottom(allWheelsOn) - margin
                    && pointInBody[UP] <= section.top(closedRoof) + margin) {
                return true;
            }
        }

        double radius = spec.wheelRadius() + margin;
        double halfWidth = spec.tyreWidth() / 2.0 + margin;
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            if (hasWheel(spec, parts, wheel)
                    && Math.abs(pointInBody[FORWARD] - spec.wheelForward()[wheel]) <= radius
                    && Math.abs(pointInBody[LEFT] - spec.wheelLeft()[wheel]) <= halfWidth
                    && Math.abs(pointInBody[UP] - spec.wheelRadius()) <= radius) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether a section covers a place, seen from above the body; the height of the place
     * does not count.
     *
     * @param section the section
     * @param pointInBody the place, in the frame of the body
     * @param margin how far beside the section a place still counts, in blocks
     */
    static boolean covers(VehicleSpec.Section section, double[] pointInBody, double margin) {
        double most = section.size() / 2.0 + margin;
        return Math.abs(pointInBody[FORWARD] - section.forward()) <= most
                && Math.abs(pointInBody[LEFT] - section.left()) <= most;
    }

    /**
     * Returns the section over a wheel, the one with the nearest middle. A click on the wheel
     * counts as a click on it.
     *
     * @param spec the measures of the vehicle
     * @param wheel the wheel, from 0, in the order of {@link VehicleSpec#wheelForward}
     */
    public static int sectionOfWheel(VehicleSpec spec, int wheel) {
        double forward = spec.wheelForward()[wheel];
        double left = spec.wheelLeft()[wheel];
        List<VehicleSpec.Section> sections = spec.sections();
        int nearest = 0;
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < sections.size(); i++) {
            VehicleSpec.Section section = sections.get(i);
            double way = Math.hypot(section.forward() - forward, section.left() - left);
            if (way < least) {
                least = way;
                nearest = i;
            }
        }
        return nearest;
    }

    private static boolean hasWheel(VehicleSpec spec, int parts, int wheel) {
        return (parts & (1 << spec.wheelBit(wheel))) != 0;
    }
}
