package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** {@link IdRedirects}: a saved old id reads as the new id; every other id reads as itself (L9). */
class IdRedirectsTest {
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
}
