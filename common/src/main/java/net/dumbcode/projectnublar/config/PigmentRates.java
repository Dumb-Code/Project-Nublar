package net.dumbcode.projectnublar.config;

/**
 * The values of the server file's {@code pigment} block, which decide how often a dinosaur hatches
 * albino, melanistic, piebald and so on, and how strong it looks: an immutable snapshot that the
 * pure pigment rolls read, so a test needs no loaded file. {@link AppearanceConfig#pigmentRates()}
 * makes one from the file, and {@link #DEFAULTS} holds the defaults of the keys. Each component has
 * the name of its key. A chance is a share from 0 to 1.
 *
 * <p>A minimum above its maximum counts for both, so a range is never empty.
 *
 * @param commonShowChance the chance that a clone shows one given common condition
 * @param commonCarrierChance the chance that a clone carries one given common condition unseen
 * @param uncommonShowChance as {@code commonShowChance}, for an uncommon condition
 * @param uncommonCarrierChance as {@code commonCarrierChance}, for an uncommon condition
 * @param rareShowChance as {@code commonShowChance}, for a rare condition
 * @param rareCarrierChance as {@code commonCarrierChance}, for a rare condition
 * @param veryRareShowChance as {@code commonShowChance}, for a very rare condition
 * @param veryRareCarrierChance as {@code commonCarrierChance}, for a very rare condition
 * @param biomePull how much DNA from one class of biomes raises the conditions that it favours: a
 *     chance is multiplied by 1 + this value × the share of that DNA
 * @param comboChance the share of unedited lab clones that show two conditions or more
 * @param strengthMin the least strength of a condition, 0 to 1
 * @param strengthMax the most strength of a condition, 0 to 1; never below {@code strengthMin}
 * @param abundantGrowthMin the least growth of an abundant pattern, 0 to 1
 * @param abundantGrowthMax the most growth of an abundant pattern, 0 to 1; never below {@code
 *     abundantGrowthMin}
 * @param vitiligoAdultChance the chance that an animal gets vitiligo in its first adult days
 * @param vitiligoWindowDays the number of those first adult days
 * @param vitiligoStressFactor the factor on the chance of a day on which the animal is stressed
 * @param vitiligoSpreadDaysMin the least days that vitiligo takes to spread
 * @param vitiligoSpreadDaysMax the most days that vitiligo takes to spread; never below {@code
 *     vitiligoSpreadDaysMin}
 * @param vitiligoStopChance the chance that vitiligo stops before it has spread in full
 * @param chimeraChance the chance that an animal hatches as a chimera
 * @param chimeraPatchworkChance the chance that a chimera is a patchwork and not two halves
 * @param donorChanceAxolotl what a full share of pink axolotl DNA adds to the chance to show
 *     leucistic
 * @param donorChanceBlackCat what a full share of black cat DNA adds to the chance to show
 *     melanistic
 * @param donorChanceBlueParrot what a full share of blue parrot DNA adds to the chance to show
 *     axanthic
 * @param donorChanceHorse what a full share of horse DNA adds to {@code vitiligoAdultChance}
 * @param donorChanceCalicoCat what a full share of calico cat DNA adds to {@code chimeraChance}
 */
public record PigmentRates(
        double commonShowChance,
        double commonCarrierChance,
        double uncommonShowChance,
        double uncommonCarrierChance,
        double rareShowChance,
        double rareCarrierChance,
        double veryRareShowChance,
        double veryRareCarrierChance,
        double biomePull,
        double comboChance,
        double strengthMin,
        double strengthMax,
        double abundantGrowthMin,
        double abundantGrowthMax,
        double vitiligoAdultChance,
        int vitiligoWindowDays,
        double vitiligoStressFactor,
        int vitiligoSpreadDaysMin,
        int vitiligoSpreadDaysMax,
        double vitiligoStopChance,
        double chimeraChance,
        double chimeraPatchworkChance,
        double donorChanceAxolotl,
        double donorChanceBlackCat,
        double donorChanceBlueParrot,
        double donorChanceHorse,
        double donorChanceCalicoCat) {

    /**
     * The defaults of the {@code pigment} keys; {@link AppearanceConfig} defines each key with
     * them.
     */
    public static final PigmentRates DEFAULTS =
            new PigmentRates(
                    0.01, 0.125, // common
                    0.00303, 0.05, // uncommon
                    0.00125, 0.025, // rare
                    0.001, 0.01, // very rare
                    0.5, 0.002, // biome pull, two conditions
                    0.6, 1.0, // strength
                    0.2, 1.0, // abundant growth
                    0.02, 10, 2.0, 10, 40, 0.333, // vitiligo
                    0.002, 0.2, // chimera
                    0.05, 0.05, 0.05, 0.05, 0.05); // donors

    /** Raises each maximum that is below its minimum to that minimum. */
    public PigmentRates {
        strengthMax = Math.max(strengthMin, strengthMax);
        abundantGrowthMax = Math.max(abundantGrowthMin, abundantGrowthMax);
        vitiligoSpreadDaysMax = Math.max(vitiligoSpreadDaysMin, vitiligoSpreadDaysMax);
    }
}
