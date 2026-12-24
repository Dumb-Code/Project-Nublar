package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * What a drive keeps for one species besides its DNA entries ({@link DriveData}): DNA by biome
 * group and by remembered biome, hatched and failed eggs, the hatches of each look variant (D811),
 * the unlocked pigment conditions and the colour presets (D584). A hatch counts in {@code hatched}
 * and under its look variant; a drive saved before F1.5 has hatches under no look variant.
 * Immutable.
 *
 * <p>Each part of the DNA counts once: in {@code pigmentBiomes} when it came from a fossil or amber
 * that remembers its biome, else in {@code biomeHundredths}. So a drive of an older save is a drive
 * with no remembered biome.
 *
 * @param biomeHundredths the DNA that came with a biome group and no remembered biome, by group, in
 *     hundredths of a percent
 * @param pigmentBiomes the DNA that came with a remembered biome, by biome, at most {@link
 *     #MAX_PIGMENT_BIOMES}
 * @param hatched the hatched eggs
 * @param failed the failed eggs
 * @param lookHatches the hatches by look variant
 * @param unlockedPigment the pigment conditions that hatched clones unlocked, without {@link
 *     PigmentCondition#NORMAL}
 * @param colourPresets the colour presets
 */
record SpeciesTally(
        Map<BiomeGroup, Integer> biomeHundredths,
        Map<Identifier, BiomeDna> pigmentBiomes,
        int hatched,
        int failed,
        Map<String, Integer> lookHatches,
        Set<PigmentCondition> unlockedPigment,
        ColourPresets colourPresets) {
    /** The most biomes that a drive remembers for one species. */
    static final int MAX_PIGMENT_BIOMES = 16;

    /** Nothing kept: what a drive holds for a species that it has no tally of. */
    static final SpeciesTally NONE =
            new SpeciesTally(Map.of(), Map.of(), 0, 0, Map.of(), Set.of(), ColourPresets.NONE);

    /**
     * Copies the collections and checks the values.
     *
     * @throws IllegalArgumentException if a count is below 0, a look variant id is too long, there
     *     are too many remembered biomes or {@link PigmentCondition#NORMAL} is unlocked
     * @throws NullPointerException if a collection, a key or the presets are null
     */
    SpeciesTally {
        Map<BiomeGroup, Integer> copy = new EnumMap<>(BiomeGroup.class);
        copy.putAll(biomeHundredths);
        for (int hundredths : copy.values()) {
            if (hundredths < 0) {
                throw new IllegalArgumentException("negative biome DNA: " + biomeHundredths);
            }
        }
        if (pigmentBiomes.size() > MAX_PIGMENT_BIOMES) {
            throw new IllegalArgumentException("too many biomes: " + pigmentBiomes.size());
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
        Set<PigmentCondition> unlocked = EnumSet.noneOf(PigmentCondition.class);
        unlocked.addAll(unlockedPigment);
        if (unlocked.contains(PigmentCondition.NORMAL)) {
            throw new IllegalArgumentException("a normal copy is no condition to unlock");
        }
        biomeHundredths = Collections.unmodifiableMap(copy);
        pigmentBiomes = Collections.unmodifiableMap(new LinkedHashMap<>(pigmentBiomes));
        lookHatches = Collections.unmodifiableMap(looks);
        unlockedPigment = Collections.unmodifiableSet(unlocked);
        Objects.requireNonNull(colourPresets, "colourPresets");
    }

    boolean isEmpty() {
        return equals(NONE);
    }

    /** Returns the DNA that came with each biome group, with the DNA of its remembered biomes. */
    Map<BiomeGroup, Long> groupHundredths() {
        Map<BiomeGroup, Long> sums = new EnumMap<>(BiomeGroup.class);
        for (Map.Entry<BiomeGroup, Integer> group : biomeHundredths.entrySet()) {
            sums.merge(group.getKey(), (long) group.getValue(), Long::sum);
        }
        for (BiomeDna biome : pigmentBiomes.values()) {
            sums.merge(biome.group(), (long) biome.hundredths(), Long::sum);
        }
        return sums;
    }

    /** Returns the DNA that came with a biome group, of all groups and remembered biomes. */
    long totalBiomeHundredths() {
        long total = 0;
        for (int hundredths : biomeHundredths.values()) {
            total += hundredths;
        }
        for (BiomeDna biome : pigmentBiomes.values()) {
            total += biome.hundredths();
        }
        return total;
    }

    /**
     * Returns this tally with the DNA of one sample added: to the biome that the sample remembers,
     * else to its group. The DNA counts by its group alone when {@link #MAX_PIGMENT_BIOMES} other
     * biomes are there, or when the biome came with another group before (a data pack changed the
     * groups).
     */
    SpeciesTally withBiomeDna(BiomeGroup group, @Nullable Identifier biome, int hundredths) {
        BiomeDna before = biome == null ? null : pigmentBiomes.get(biome);
        boolean isRoom = biome != null && pigmentBiomes.size() < MAX_PIGMENT_BIOMES;
        if (before == null ? isRoom : before.group() == group) {
            int sum = before == null ? hundredths : Math.addExact(before.hundredths(), hundredths);
            Map<Identifier, BiomeDna> biomes = new LinkedHashMap<>(pigmentBiomes);
            biomes.put(biome, new BiomeDna(group, sum));
            return new SpeciesTally(
                    biomeHundredths,
                    biomes,
                    hatched,
                    failed,
                    lookHatches,
                    unlockedPigment,
                    colourPresets);
        }
        Map<BiomeGroup, Integer> groups = new EnumMap<>(BiomeGroup.class);
        groups.putAll(biomeHundredths);
        groups.merge(group, hundredths, Math::addExact);
        return new SpeciesTally(
                groups,
                pigmentBiomes,
                hatched,
                failed,
                lookHatches,
                unlockedPigment,
                colourPresets);
    }

    SpeciesTally withHatch(String lookVariant) {
        Map<String, Integer> looks = new LinkedHashMap<>(lookHatches);
        looks.merge(lookVariant, 1, Math::addExact);
        return new SpeciesTally(
                biomeHundredths,
                pigmentBiomes,
                Math.addExact(hatched, 1),
                failed,
                looks,
                unlockedPigment,
                colourPresets);
    }

    SpeciesTally withFailedEgg() {
        return new SpeciesTally(
                biomeHundredths,
                pigmentBiomes,
                hatched,
                Math.addExact(failed, 1),
                lookHatches,
                unlockedPigment,
                colourPresets);
    }

    SpeciesTally withUnlockedPigment(PigmentCondition condition) {
        return new SpeciesTally(
                biomeHundredths,
                pigmentBiomes,
                hatched,
                failed,
                lookHatches,
                union(unlockedPigment, Set.of(condition)),
                colourPresets);
    }

    SpeciesTally withColourPresets(ColourPresets presets) {
        return new SpeciesTally(
                biomeHundredths,
                pigmentBiomes,
                hatched,
                failed,
                lookHatches,
                unlockedPigment,
                presets);
    }

    /**
     * Returns this tally with what hatched and failed eggs left in {@code other}: its egg counts
     * and its unlocked pigment conditions. Its DNA and its presets are not read.
     */
    SpeciesTally plusEggs(SpeciesTally other) {
        Map<String, Integer> looks = new LinkedHashMap<>(lookHatches);
        for (Map.Entry<String, Integer> look : other.lookHatches.entrySet()) {
            looks.merge(look.getKey(), look.getValue(), Math::addExact);
        }
        return new SpeciesTally(
                biomeHundredths,
                pigmentBiomes,
                Math.addExact(hatched, other.hatched),
                Math.addExact(failed, other.failed),
                looks,
                union(unlockedPigment, other.unlockedPigment),
                colourPresets);
    }

    private static Set<PigmentCondition> union(
            Set<PigmentCondition> first, Set<PigmentCondition> second) {
        Set<PigmentCondition> both = EnumSet.noneOf(PigmentCondition.class);
        both.addAll(first);
        both.addAll(second);
        return both;
    }

    /**
     * The DNA of one remembered biome.
     *
     * @param group the biome group that the fossils of the biome came with
     * @param hundredths the DNA, in hundredths of a percent
     */
    record BiomeDna(BiomeGroup group, int hundredths) {
        /**
         * Checks the values.
         *
         * @throws IllegalArgumentException if {@code hundredths} is below 0
         */
        BiomeDna {
            Objects.requireNonNull(group, "group");
            if (hundredths < 0) {
                throw new IllegalArgumentException("negative biome DNA: " + hundredths);
            }
        }
    }
}
