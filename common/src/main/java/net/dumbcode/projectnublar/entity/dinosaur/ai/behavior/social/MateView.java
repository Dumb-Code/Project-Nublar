package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * What an animal sees of its herd mates, and where they are on the whole (F2.2). In game an animal
 * waits for a body in front of it and not for one behind it, and a member that has lost its place
 * in the column follows the mates that it sees ahead.
 *
 * <p>All places are offsets from the animal itself, so a herd moves the same at any place in the
 * world. Pure.
 */
final class MateView {
    /**
     * The cosine of the largest angle to a side of the heading that an animal sees: 120 degrees.
     */
    private static final double VIEW_COSINE = -0.5;

    /** Weights below this sum count as none. */
    private static final double NO_WEIGHT = 1.0E-9;

    private MateView() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns whether an animal sees a place: it lies at most 120 degrees to one side of the
     * heading. An animal with no heading sees all round, and so does one that stands on the place.
     *
     * @param headingX the x part of the heading, of any length
     * @param headingZ the z part of the heading
     * @param offsetX the place, from the animal, along x
     * @param offsetZ the place, from the animal, along z
     */
    static boolean sees(double headingX, double headingZ, double offsetX, double offsetZ) {
        double lengths =
                Math.sqrt(
                        (headingX * headingX + headingZ * headingZ)
                                * (offsetX * offsetX + offsetZ * offsetZ));
        return headingX * offsetX + headingZ * offsetZ >= VIEW_COSINE * lengths;
    }

    /**
     * Writes the weighted mean of some offsets.
     *
     * @param offsetsXZ the offsets: x and z of the first one, x and z of the second one, and so on
     * @param weights the weight of each offset
     * @param count how many offsets there are
     * @param out gets the x and the z of the mean; it stays as it is when there is none
     * @return false when the weights sum to 0: then nothing pulls the animal
     */
    static boolean meanOffset(double[] offsetsXZ, double[] weights, int count, double[] out) {
        double x = 0;
        double z = 0;
        double sum = 0;
        for (int i = 0; i < count; i++) {
            x += offsetsXZ[2 * i] * weights[i];
            z += offsetsXZ[2 * i + 1] * weights[i];
            sum += weights[i];
        }
        if (sum < NO_WEIGHT) {
            return false;
        }
        out[0] = x / sum;
        out[1] = z / sum;
        return true;
    }

    /**
     * Whether a mate stands on a place, so that an animal that comes to it would be nearer to the
     * mate than the hard minimum. A mate that walks is gone by then.
     *
     * @param self the animal, where it is now
     * @param x the place
     * @param z the place
     * @param dirX the way that the animal faces there, a unit direction
     * @param dirZ the way that the animal faces there
     */
    static boolean isTaken(
            LevelBodies.Body self,
            LevelBodies.Body mate,
            double x,
            double z,
            double dirX,
            double dirZ) {
        return !mate.isWalking()
                && gapAt(self, mate, x, z, dirX, dirZ) < HerdSpacing.leastGap(self, mate);
    }

    /**
     * Whether a mate stands in a place, so that the two trunks would touch there. It asks less than
     * {@link #isTaken}: an animal can stand in such a place, but it is too near to the mate there.
     * The steering makes room where it can; between two mates that both stand near it cannot
     * always.
     */
    static boolean standsIn(
            LevelBodies.Body self,
            LevelBodies.Body mate,
            double x,
            double z,
            double dirX,
            double dirZ) {
        return !mate.isWalking() && gapAt(self, mate, x, z, dirX, dirZ) < 0;
    }

    /** The gap between the trunks of a mate and of an animal that would stand at a place. */
    private static double gapAt(
            LevelBodies.Body self,
            LevelBodies.Body mate,
            double x,
            double z,
            double dirX,
            double dirZ) {
        HerdSpacing.Trunk there =
                HerdSpacing.Trunk.of(self).facing(dirX, dirZ).movedBy(x - self.x(), z - self.z());
        return there.gapTo(HerdSpacing.Trunk.of(mate));
    }

    /**
     * How an animal gets on that follows its mates: it comes nearer to one of them, or it goes its
     * own way toward them. While all walk at one pace, the distance alone does not change, and it
     * would count as stuck.
     */
    static final class Progress {
        private double gained;

        /** The way and the nearest mate at the last progress; NaN before the first value. */
        private double wayBefore = Double.NaN;

        private double nearestBefore = Double.NaN;

        /** The next value counts from new places. */
        void restart() {
            this.wayBefore = Double.NaN;
        }

        /**
         * Returns a number that grows as the animal gets on, for a {@link ProgressMonitor}. It
         * grows in steps of half a block at the least, so an animal that sways on its place gains
         * nothing.
         *
         * @param way the way that it has come toward its mates so far, in blocks
         * @param nearest how far the nearest mate is, in blocks
         */
        double update(double way, double nearest) {
            double more = Math.max(way - this.wayBefore, this.nearestBefore - nearest);
            boolean isFirst = Double.isNaN(this.wayBefore);
            if (isFirst || more >= ProgressMonitor.MIN_PROGRESS) {
                this.gained += isFirst ? 0 : more;
                this.wayBefore = way;
                this.nearestBefore = nearest;
            }
            return this.gained;
        }
    }
}
