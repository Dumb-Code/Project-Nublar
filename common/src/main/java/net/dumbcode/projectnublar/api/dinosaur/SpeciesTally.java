package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;

/**
 * What a drive keeps for one species besides its DNA entries ({@link DriveData}): DNA by biome
 * group, hatched and failed eggs, the hatches of each look variant (D811) and the colour presets
 * (D584). A hatch counts in {@code hatched} and under its look variant; a drive saved before F1.5
 * has hatches under no look variant. Immutable.
 *
 * @param biomeHundredths the DNA that came with each biome group, in hundredths of a percent
 * @param hatched the hatched eggs
 * @param failed the failed eggs
 * @param lookHatches the hatches by look variant
 * @param colourPresets the colour presets
 */
record SpeciesTally(
        Map<BiomeGroup, Integer> biomeHundredths,
        int hatched,
        int failed,
        Map<String, Integer> lookHatches,
        ColourPresets colourPresets) {
    /** Nothing kept: what a drive holds for a species that it has no tally of. */
    static final SpeciesTally NONE = new SpeciesTally(Map.of(), 0, 0, Map.of(), ColourPresets.NONE);

    /**
     * Copies the maps and checks the values.
     *
     * @throws IllegalArgumentException if a count is below 0 or a look variant id is too long
     * @throws NullPointerException if a map, a key or the presets are null
     */
    SpeciesTally {
        Map<BiomeGroup, Integer> copy = new EnumMap<>(BiomeGroup.class);
        copy.putAll(biomeHundredths);
        for (int hundredths : copy.values()) {
            if (hundredths < 0) {
                throw new IllegalArgumentException("negative biome DNA: " + biomeHundredths);
            }
        }
        if (hatched < 0 || failed < 0) {
            throw new IllegalArgumentException(
                    "negative egg count: hatched " + hatched + ", failed " + failed);
        }
        Map<String, Integer> looks = new LinkedHashMap<>(lookHatches);
        for (Map.Entry<String, Integer> look : looks.entrySet()) {
            VariantLayer.checkVariantId("look variant", look.getKey());
            if (look.getValue() < 0) {
                throw new IllegalArgumentException("negative look hatches: " + lookHatches);
            }
        }
        biomeHundredths = Collections.unmodifiableMap(copy);
        lookHatches = Collections.unmodifiableMap(looks);
        Objects.requireNonNull(colourPresets, "colourPresets");
    }

    boolean isEmpty() {
        return biomeHundredths.isEmpty()
                && hatched == 0
                && failed == 0
                && lookHatches.isEmpty()
                && colourPresets.isEmpty();
    }

    SpeciesTally withBiomeDna(BiomeGroup group, int hundredths) {
        Map<BiomeGroup, Integer> changed = new EnumMap<>(BiomeGroup.class);
        changed.putAll(biomeHundredths);
        changed.merge(group, hundredths, Math::addExact);
        return new SpeciesTally(changed, hatched, failed, lookHatches, colourPresets);
    }

    SpeciesTally withHatch(String lookVariant) {
        Map<String, Integer> looks = new LinkedHashMap<>(lookHatches);
        looks.merge(lookVariant, 1, Math::addExact);
        return new SpeciesTally(
                biomeHundredths, Math.addExact(hatched, 1), failed, looks, colourPresets);
    }

    SpeciesTally withFailedEgg() {
        return new SpeciesTally(
                biomeHundredths, hatched, Math.addExact(failed, 1), lookHatches, colourPresets);
    }

    SpeciesTally withColourPresets(ColourPresets presets) {
        return new SpeciesTally(biomeHundredths, hatched, failed, lookHatches, presets);
    }

    /**
     * Returns this tally with the egg counts of {@code other} added; its DNA and its presets are
     * not read.
     */
    SpeciesTally plusEggs(SpeciesTally other) {
        Map<String, Integer> looks = new LinkedHashMap<>(lookHatches);
        for (Map.Entry<String, Integer> look : other.lookHatches.entrySet()) {
            looks.merge(look.getKey(), look.getValue(), Math::addExact);
        }
        return new SpeciesTally(
                biomeHundredths,
                Math.addExact(hatched, other.hatched),
                Math.addExact(failed, other.failed),
                looks,
                colourPresets);
    }
}
