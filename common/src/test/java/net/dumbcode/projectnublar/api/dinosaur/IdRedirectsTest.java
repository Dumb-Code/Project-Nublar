package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** {@link IdRedirects}: a saved old id reads as the new id; every other id reads as itself (L9). */
class IdRedirectsTest {
    private static final double TOLERANCE = 1e-9;
    private static final Identifier OLD_REX = Identifier.parse("projectnublar:tyrannosaurus");
    private static final Identifier NEW_REX = Identifier.parse("projectnublar:tyrannosaurus_rex");
    private static final Map<Identifier, Identifier> TABLE = Map.of(OLD_REX, NEW_REX);

    @Test
    void anOldSpeciesIdMapsToTheNewOne() {
        assertEquals(NEW_REX, IdRedirects.species(OLD_REX, TABLE));
    }

    @Test
    void anUnknownIdPassesThrough() {
        Identifier velociraptor = Identifier.parse("projectnublar:velociraptor");
        assertEquals(velociraptor, IdRedirects.species(velociraptor, TABLE));
        assertEquals(NEW_REX, IdRedirects.species(NEW_REX, TABLE), "a new id is not redirected");

        Identifier unknown = Identifier.parse("projectnublar:no_such_species");
        assertEquals(unknown, IdRedirects.species(unknown), "the shipped species table");
        assertEquals("no_such_gene", IdRedirects.gene("no_such_gene"), "the shipped gene table");
    }

    /** D889: Egg clutch went into Fertility, and Herd size and Pack size are Social. */
    @Test
    void theOldGeneNamesPointAtTheMergedGenes() {
        assertEquals("fertility", IdRedirects.gene("egg_clutch"));
        assertEquals("social", IdRedirects.gene("herd_size"));
        assertEquals("social", IdRedirects.gene("pack_size"));

        assertEquals("fertility", IdRedirects.gene("fertility"), "a name of today");
        assertEquals("social", IdRedirects.gene("social"), "a name of today");
    }

    @Test
    void putMergedKeepsTheValueFartherFromZero() {
        assertEquals(20, merged(5, 20), TOLERANCE);
        assertEquals(20, merged(20, 5), TOLERANCE);
        assertEquals(-30, merged(-30, 10), TOLERANCE);
        assertEquals(-30, merged(10, -30), TOLERANCE);
        assertEquals(25, merged(25, -25), TOLERANCE, "a tie keeps the larger value");
        assertEquals(25, merged(-25, 25), TOLERANCE, "a tie keeps the larger value");
    }

    private static double merged(double first, double second) {
        Genes.Gene social = new Genes.Gene("social", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);
        Map<Genes.Gene, Double> genes = new HashMap<>();
        IdRedirects.putMerged(genes, social, first);
        IdRedirects.putMerged(genes, social, second);
        assertEquals(1, genes.size());
        return genes.get(social);
    }
}
