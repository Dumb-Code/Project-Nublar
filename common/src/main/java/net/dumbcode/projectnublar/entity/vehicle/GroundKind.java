package net.dumbcode.projectnublar.entity.vehicle;

/** The kinds of ground that change how fast a vehicle drives and how well its tyres hold. */
public enum GroundKind {
    /** Stone, planks, concrete, bricks, paths, slabs and stairs. */
    ROAD,
    /** Grass and moss, and every block that is of no other kind. */
    GRASS,
    /** Dirt, farmland and gravel. */
    DIRT,
    /** Sand and snow. */
    SAND,
    /** Mud and clay. */
    MUD,
    /** Every kind of ice. */
    ICE;

    /**
     * What the ground under a vehicle does to it. One object is reused, so a tick makes no new one.
     */
    public static final class Factors {
        /** The share of the top speed that the ground allows. */
        public double speed = 1.0;

        /** The share of the grip that the tyres have. */
        public double grip = 1.0;

        /**
         * Sets both factors.
         *
         * @param speed the share of the top speed
         * @param grip the share of the grip
         */
        public void set(double speed, double grip) {
            this.speed = speed;
            this.grip = grip;
        }
    }
}
