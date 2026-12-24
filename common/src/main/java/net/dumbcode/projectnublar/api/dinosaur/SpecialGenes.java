package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Set;

/**
 * The special genes that a species file can name in {@code behaviour.default_special_gene}
 * (engineering backlog F2.7). The special gene list of the Edit tab ({@link EditRules}) is empty
 * until F2.7, which adds the genes themselves and replaces this constant.
 */
public final class SpecialGenes {
    /** The names of the seven decided special genes; the iteration order is unspecified. */
    public static final Set<String> NAMES =
            Set.of(
                    "poison",
                    "gender_swapping",
                    "lysine_contingency",
                    "camouflage",
                    "bioluminescence",
                    "hyper_intelligence",
                    "thermal_detection");

    private SpecialGenes() {
        throw new AssertionError("No SpecialGenes instances");
    }
}
