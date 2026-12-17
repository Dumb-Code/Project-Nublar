package net.dumbcode.projectnublar.api.gene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.registry.registries.RegistrySupplier;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.TradeOffPairs;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The gene registry: its frozen ids, the group and kind of each gene, and the equality of genes.
 * The registry itself is not built in a unit test, so the tests read the register's ids and the
 * genes that {@link GeneInit} defines.
 */
class GeneRegistryTest {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";
    private static final List<String> NEW_GENES =
            List.of("thirst", "energy", "gestation_time", "stress_tolerance");

    /** Every gene in register order, with its group and kind: the old genes, then the new ones. */
    private static final List<Row> GENES =
            List.of(
                    number("aggression", GeneGroup.BEHAVIOUR),
                    number("defense", GeneGroup.CORE),
                    number("eat_rate", GeneGroup.NEEDS),
                    number("health", GeneGroup.CORE),
                    number("health_regen", GeneGroup.CORE),
                    number("heat_resistance", GeneGroup.BREEDING_SURVIVAL),
                    number("social", GeneGroup.BEHAVIOUR),
                    number("immunity", GeneGroup.BREEDING_SURVIVAL),
                    number("intelligence", GeneGroup.BEHAVIOUR),
                    number("jump", GeneGroup.BREEDING_SURVIVAL),
                    number("nocturnal", GeneGroup.BEHAVIOUR),
                    number("fertility", GeneGroup.BREEDING_SURVIVAL),
                    number("size", GeneGroup.CORE),
                    number("speed", GeneGroup.CORE),
                    number("stomach_capacity", GeneGroup.NEEDS),
                    number("strength", GeneGroup.CORE),
                    number("tamability", GeneGroup.BEHAVIOUR),
                    number("underwater_capacity", GeneGroup.BREEDING_SURVIVAL),
                    new Row("color", GeneGroup.LOOK, GeneKind.COLOUR),
                    new Row("gender", GeneGroup.LOOK, GeneKind.GENDER),
                    number("thirst", GeneGroup.NEEDS),
                    number("energy", GeneGroup.NEEDS),
                    number("gestation_time", GeneGroup.BREEDING_SURVIVAL),
                    number("stress_tolerance", GeneGroup.BEHAVIOUR),
                    number("agility", GeneGroup.CORE));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static Row number(String name, GeneGroup group) {
        return new Row(name, group, GeneKind.NUMBER);
    }

    private static List<Identifier> registeredIds() {
        List<Identifier> ids = new ArrayList<>();
        for (RegistrySupplier<Genes.Gene> gene : GeneInit.GENES) {
            ids.add(gene.getId());
        }
        return ids;
    }

    private static List<Row> definedRows() {
        List<Row> rows = new ArrayList<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            rows.add(new Row(gene.name(), gene.group(), gene.kind()));
        }
        return rows;
    }

    /** The old genes first, then the four that F1.5 added; D889 left no Egg clutch. */
    @Test
    void theFourNewGenesAreRegistered() {
        List<Identifier> expected = new ArrayList<>();
        for (Row row : GENES) {
            expected.add(Constants.modLoc(row.name()));
        }

        List<Identifier> ids = registeredIds();

        assertEquals(expected, ids);
        for (String gene : NEW_GENES) {
            assertTrue(ids.contains(Constants.modLoc(gene)), gene);
        }
    }

    /** Agility (D757) is the last gene; a core number gene. */
    @Test
    void agilityIsRegisteredInCoreStats() {
        List<Identifier> ids = registeredIds();
        assertEquals(Constants.modLoc("agility"), ids.getLast());

        Genes.Gene agility = Genes.byName("agility");
        assertNotNull(agility);
        assertEquals(GeneGroup.CORE, agility.group());
        assertEquals(GeneKind.NUMBER, agility.kind());
        assertFalse(agility.attackOrDefense());
    }

    /** Agility has no D45 trade-off: no gain costs it, and its gain costs nothing (D757). */
    @Test
    void agilityHasNoTradeOffPair() {
        Genes.Gene agility = Genes.byName("agility");
        assertNotNull(agility);

        for (TradeOffPairs.TradeOff tradeOff : TradeOffPairs.ALL) {
            assertNotEquals(agility, tradeOff.gain(), tradeOff.toString());
            assertNotEquals(agility, tradeOff.cost(), tradeOff.toString());
        }
    }

    /** Equal genes are equal by name, so the group and the kind are compared one by one. */
    @Test
    void everyGeneHasAGroupAndAKind() {
        assertEquals(GENES, definedRows());
    }

    @Test
    void onlyStrengthAndDefenseAreAttackOrDefense() {
        List<String> attackOrDefense = new ArrayList<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.attackOrDefense()) {
                attackOrDefense.add(gene.name());
            }
        }

        assertEquals(List.of("defense", "strength"), attackOrDefense);
    }

    /** Beta has no scent gene (D48) and no vision gene (D262). */
    @Test
    void noVisionAndNoScentGeneIsRegistered() {
        for (Identifier id : registeredIds()) {
            for (String word : List.of("vision", "sight", "scent", "smell")) {
                assertFalse(id.getPath().contains(word), id + " is a " + word + " gene");
            }
        }
    }

    /** D889: one gene sizes the group, and Fertility took Egg clutch. */
    @Test
    void theMergedGenesLeaveNoOldId() {
        for (String old : List.of("herd_size", "pack_size", "egg_clutch")) {
            assertFalse(registeredIds().contains(Constants.modLoc(old)), old);
        }
    }

    @Test
    void immunityStays() {
        assertTrue(registeredIds().contains(Constants.modLoc("immunity")));
        Genes.Gene immunity = Genes.byName("immunity");
        assertNotNull(immunity);
        assertEquals(GeneGroup.BREEDING_SURVIVAL, immunity.group());
        assertEquals(GeneKind.NUMBER, immunity.kind());
    }

    @Test
    void equalGenesHaveEqualHashCodes() {
        Genes.Gene speed = new Genes.Gene("speed", GeneGroup.CORE, GeneKind.NUMBER);
        Genes.Gene sameName = new Genes.Gene("speed", GeneGroup.LOOK, GeneKind.COLOUR);
        Map<Genes.Gene, Double> values = new HashMap<>();
        values.put(speed, 30.0);

        assertEquals(speed, sameName);
        assertEquals(speed.hashCode(), sameName.hashCode());
        assertEquals(30.0, values.get(sameName));
    }

    @Test
    void everyGeneAndEveryGroupHasAnEnglishName() throws IOException {
        InputStream stream = GeneRegistryTest.class.getResourceAsStream(EN_US);
        assertNotNull(stream, EN_US + " is missing from the test classpath");

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject language = JsonParser.parseReader(reader).getAsJsonObject();
            for (Genes.Gene gene : GeneInit.getList()) {
                String key = "gene." + Constants.MODID + "." + gene.name();
                assertTrue(language.has(key), key + " has no English name");
            }
            for (GeneGroup group : GeneGroup.values()) {
                assertTrue(
                        language.has(group.translationKey()),
                        group.translationKey() + " has no English name");
            }
        }
    }

    /**
     * One gene of the table.
     *
     * @param name the gene id in the mod's namespace
     * @param group its group
     * @param kind its kind
     */
    private record Row(String name, GeneGroup group, GeneKind kind) {}
}
