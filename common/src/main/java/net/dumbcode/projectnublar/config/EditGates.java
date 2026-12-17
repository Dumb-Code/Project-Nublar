package net.dumbcode.projectnublar.config;

import java.util.List;

/**
 * The values of the server file's {@code editing} block that decide what a drive allows in the
 * Sequencer's Edit tab and how a clone varies at hatch: an immutable snapshot that the pure edit
 * rules read, so a test needs no loaded file. {@link EditingConfig#gates()} makes one from the
 * file, and {@link #DEFAULTS} holds the defaults of the keys. A percent of DNA is 0 to 100.
 *
 * @param cloneThreshold the base DNA percent from which a dinosaur can be cloned
 * @param editThreshold the base DNA percent from which a gene can be edited
 * @param genderSureThreshold the base DNA percent from which a picked gender is sure
 * @param genderRandomChance the chance, 0 to 1, that a gender that is not sure comes out random
 * @param donorSlotThresholds the base DNA percent that opens each of the three donor slots
 * @param donorMaxShare the most share in percent that one donor can have in the mix
 * @param attackDefenseThreshold the base DNA percent from which attack and defense can be edited
 * @param clonesPerEditSlot how many clones of a species, hatched or failed, add one edit slot
 * @param startingEditSlots the edit slots that a new drive has
 * @param specialSlotThresholds the base DNA percent that opens each of the three special slots
 * @param variationPercent how far in percent each stat of a clone can differ, up or down
 * @param morphChance the chance, 0 to 1, that a clone hatches albino or melanistic
 * @param sliderRangeAtEditThreshold how far in percent a gene slider moves at the edit threshold
 * @param sliderRangeAtFull how far in percent a gene slider moves at 100 % DNA
 * @param previewCensorBelow the base DNA percent below which the preview shows a black animal
 * @param hornListThreshold the Triceratops DNA percent that opens the horn set and colour lists
 * @param randomGeneRange the most percent, up or down, that a random-gene donor gives each gene
 * @param rabbitAlbinoChance the albino chance, 0 to 1, that rabbit DNA adds at a share of {@code
 *     donorMaxShare} or more; a lower share adds less (D579)
 * @param baseMinShare the least share in percent that the base dinosaur keeps in the mix (D919)
 */
public record EditGates(
        int cloneThreshold,
        int editThreshold,
        int genderSureThreshold,
        double genderRandomChance,
        List<Integer> donorSlotThresholds,
        int donorMaxShare,
        int attackDefenseThreshold,
        int clonesPerEditSlot,
        int startingEditSlots,
        List<Integer> specialSlotThresholds,
        double variationPercent,
        double morphChance,
        int sliderRangeAtEditThreshold,
        int sliderRangeAtFull,
        int previewCensorBelow,
        int hornListThreshold,
        double randomGeneRange,
        double rabbitAlbinoChance,
        int baseMinShare) {

    /** How many thresholds each slot list has: one per slot. */
    static final int SLOTS = 3;

    private static final int FULL_PERCENT = 100;

    /**
     * The defaults of the {@code editing} keys; {@link EditingConfig} defines each key with them.
     */
    public static final EditGates DEFAULTS =
            new EditGates(
                    50,
                    70,
                    80,
                    0.30,
                    List.of(50, 75, 100),
                    50,
                    90,
                    3,
                    2,
                    List.of(50, 75, 100),
                    8.0,
                    0.05,
                    10,
                    30,
                    30,
                    75,
                    15.0,
                    0.05,
                    50);

    /**
     * Copies the two slot lists, then checks the copies and the values that the rules divide by or
     * count with.
     *
     * @throws IllegalArgumentException if a slot list is not {@link #isThresholdList a threshold
     *     list}, {@code clonesPerEditSlot} or {@code donorMaxShare} is below 1, or {@code
     *     baseMinShare} is not 0 to 100
     * @throws NullPointerException if a slot list or one of its values is null
     */
    public EditGates {
        // Copy first, so a caller that changes its list later cannot change a checked value.
        donorSlotThresholds = List.copyOf(donorSlotThresholds);
        specialSlotThresholds = List.copyOf(specialSlotThresholds);
        if (!isThresholdList(donorSlotThresholds) || !isThresholdList(specialSlotThresholds)) {
            throw new IllegalArgumentException(
                    "a slot list must hold "
                            + SLOTS
                            + " whole percents from 0 to 100 that do not fall: donor "
                            + donorSlotThresholds
                            + ", special "
                            + specialSlotThresholds);
        }
        if (clonesPerEditSlot < 1 || donorMaxShare < 1) {
            throw new IllegalArgumentException(
                    "clonesPerEditSlot "
                            + clonesPerEditSlot
                            + " and donorMaxShare "
                            + donorMaxShare
                            + " must be 1 or more");
        }
        if (baseMinShare < 0 || baseMinShare > FULL_PERCENT) {
            throw new IllegalArgumentException(
                    "baseMinShare " + baseMinShare + " must be 0 to " + FULL_PERCENT);
        }
    }

    /**
     * Makes the values with the default {@link #baseMinShare()}. The record names every other
     * component.
     *
     * @throws IllegalArgumentException if the canonical constructor refuses a value
     * @throws NullPointerException if a slot list or one of its values is null
     */
    public EditGates(
            int cloneThreshold,
            int editThreshold,
            int genderSureThreshold,
            double genderRandomChance,
            List<Integer> donorSlotThresholds,
            int donorMaxShare,
            int attackDefenseThreshold,
            int clonesPerEditSlot,
            int startingEditSlots,
            List<Integer> specialSlotThresholds,
            double variationPercent,
            double morphChance,
            int sliderRangeAtEditThreshold,
            int sliderRangeAtFull,
            int previewCensorBelow,
            int hornListThreshold,
            double randomGeneRange,
            double rabbitAlbinoChance) {
        this(
                cloneThreshold,
                editThreshold,
                genderSureThreshold,
                genderRandomChance,
                donorSlotThresholds,
                donorMaxShare,
                attackDefenseThreshold,
                clonesPerEditSlot,
                startingEditSlots,
                specialSlotThresholds,
                variationPercent,
                morphChance,
                sliderRangeAtEditThreshold,
                sliderRangeAtFull,
                previewCensorBelow,
                hornListThreshold,
                randomGeneRange,
                rabbitAlbinoChance,
                DEFAULTS.baseMinShare());
    }

    /**
     * Whether a value is a slot list: three whole numbers ({@code Integer} or {@code Long}, as TOML
     * reads them) from 0 to 100, none below the one before it. The config file's check of the two
     * slot keys, and this record's own check.
     *
     * @param value the value to test; any object
     */
    static boolean isThresholdList(Object value) {
        if (!(value instanceof List<?> thresholds) || thresholds.size() != SLOTS) {
            return false;
        }
        long previous = 0;
        for (Object threshold : thresholds) {
            if (!(threshold instanceof Integer || threshold instanceof Long)) {
                return false;
            }
            long percent = ((Number) threshold).longValue();
            if (percent < previous || percent > FULL_PERCENT) {
                return false;
            }
            previous = percent;
        }
        return true;
    }
}
