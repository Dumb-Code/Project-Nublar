package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.locale.Language;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The short and full gene names in the shipped English file (D889, D890). */
class GeneNamesTest {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";
    private static final String KEY = "gene.projectnublar.";
    private static final String FULL = ".full";

    /** The genes whose short name is not their full name: short, then full. */
    private static final Map<String, Names> RENAMED =
            Map.of(
                    "eat_rate", new Names("Appetite", "Eat rate"),
                    "gestation_time", new Names("Gestation", "Gestation time"),
                    "health_regen", new Names("Regen", "Health regen"),
                    "heat_resistance", new Names("Heat", "Heat resistance"),
                    "stomach_capacity", new Names("Stomach", "Stomach capacity"),
                    "stress_tolerance", new Names("Composure", "Stress tolerance"),
                    "underwater_capacity", new Names("Breath", "Underwater capacity"),
                    "social", new Names("Social", "Group size"),
                    "fertility", new Names("Fertility", "Breeding chance and eggs per clutch"));

    private static final Map<String, String> texts = new HashMap<>();

    @BeforeAll
    static void readTheShippedTexts() throws IOException {
        TestBootstrap.ensure();
        try (InputStream stream = GeneNamesTest.class.getResourceAsStream(EN_US)) {
            assertNotNull(stream, EN_US + " is missing from the test classpath");
            Language.loadFromJson(stream, texts::put);
        }
    }

    /** The file has the two lines of each gene and no line of another gene, so no old name. */
    @Test
    void everyGeneHasANameLineAndNoOldNameIsLeft() {
        Set<String> expected = new HashSet<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            expected.add(KEY + gene.name());
            expected.add(KEY + gene.name() + FULL);
        }
        Set<String> shipped = new HashSet<>(texts.keySet());
        shipped.removeIf(key -> !key.startsWith(KEY));

        assertEquals(expected, shipped);
    }

    @Test
    void aRenamedGeneHasItsShortAndItsFullName() {
        for (Map.Entry<String, Names> gene : RENAMED.entrySet()) {
            String key = KEY + gene.getKey();
            assertEquals(gene.getValue(), new Names(texts.get(key), texts.get(key + FULL)), key);
        }
    }

    /** Every other gene has one name, so its tooltip says nothing new. */
    @Test
    void everyOtherGeneHasOneName() {
        for (Genes.Gene gene : GeneInit.getList()) {
            String key = KEY + gene.name();
            assertTrue(
                    RENAMED.containsKey(gene.name())
                            || texts.get(key).equals(texts.get(key + FULL)),
                    key);
        }
    }

    /**
     * The names of one gene.
     *
     * @param shortName the name that the gene views show
     * @param fullName the name in the tooltip
     */
    private record Names(String shortName, String fullName) {}
}
