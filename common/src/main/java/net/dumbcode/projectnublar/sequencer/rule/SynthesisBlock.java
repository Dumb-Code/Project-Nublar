package net.dumbcode.projectnublar.sequencer.rule;

/**
 * Why Begin on the Synthesis tab is off, or why a run waits. The server finds the first reason that
 * holds and sends its {@link #id} in the menu data.
 */
public enum SynthesisBlock {
    /** The server has not answered yet, so Begin is off. */
    WAIT(0),
    /** Nothing blocks: Begin can start a run, or the run goes on. */
    NONE(1),
    /** The output slot holds an item. */
    OUTPUT_FULL(2),
    /** No drive is in the machine. */
    DRIVE(3),
    /** There is no dinosaur to make. */
    DINOSAUR(4),
    /** The drive holds too little DNA of the dinosaur to clone it. */
    DNA(5),
    /** The tank holds too little water for one run. */
    WATER(6),
    /** The machine holds too little sugar for one run. */
    SUGAR(7),
    /** The machine holds too little bone matter for one run. */
    BONE_MATTER(8),
    /** The machine holds too little plant matter for one run. */
    PLANT_MATTER(9),
    /** No bird-embryo syringe is in the machine. */
    EMBRYO(10),
    /** The machine has too little energy to work. */
    NO_POWER(11);

    private static final SynthesisBlock[] allReasons = values();

    private final int id;

    SynthesisBlock(int id) {
        this.id = id;
    }

    /** Returns the reason's id in the menu data, never its place in the enum. */
    public int id() {
        return this.id;
    }

    /**
     * Returns the reason with an id.
     *
     * @param id the id from the menu data
     * @return the reason; {@link #WAIT} for an unknown id, so Begin stays off
     */
    public static SynthesisBlock byId(int id) {
        for (SynthesisBlock reason : allReasons) {
            if (reason.id == id) {
                return reason;
            }
        }
        return WAIT;
    }
}
