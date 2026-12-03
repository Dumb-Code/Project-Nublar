package net.dumbcode.projectnublar.power.rule;

/**
 * The power budget of the spec (feature-specs, F1.11 "Power numbers"), as named values for the
 * tests of lab power and of the machine packages. The game reads its tuned values from the config,
 * never from here: these are the spec's sums at the config defaults.
 */
public final class PowerBudget {

    /** The Basic Generator's output while it burns, FE per tick. */
    public static final int BASIC_GENERATOR_FE_PER_TICK = 200;

    /** The Basic Generator's buffer, FE: 5 s of full output. */
    public static final int BASIC_GENERATOR_BUFFER_FE = 20_000;

    /** The drain of one low-security fence post, FE per tick. */
    public static final int POST_DRAW_FE_PER_TICK = 10;

    /** The fence posts of the first paddock of the starter park. */
    public static final int STARTER_PARK_POSTS = 10;

    /** The four lab machines at work at the base tier, FE per tick. */
    public static final int LAB_PEAK_BASE_FE_PER_TICK = 80;

    /** The four lab machines at work at tier 2, FE per tick. */
    public static final int LAB_PEAK_TIER_2_FE_PER_TICK = 169;

    /** The four lab machines at work at tier 3, FE per tick. */
    public static final int LAB_PEAK_TIER_3_FE_PER_TICK = 311;

    /** The Sequencer with both jobs running at the base tier, FE per tick (D506). */
    public static final int SEQUENCER_BOTH_JOBS_BASE_FE_PER_TICK = 40;

    /** The Sequencer with both jobs at their top tiers, FE per tick (D506). */
    public static final int SEQUENCER_BOTH_JOBS_TOP_FE_PER_TICK = 157;

    /** The starter park: four base machines and the first paddock's posts, FE per tick. */
    public static final int STARTER_PARK_FE_PER_TICK = 180;

    /** The starter park and a second paddock of posts, FE per tick: one generator trips. */
    public static final int SECOND_PADDOCK_FE_PER_TICK = 280;

    private PowerBudget() {
        throw new AssertionError("No instances");
    }
}
