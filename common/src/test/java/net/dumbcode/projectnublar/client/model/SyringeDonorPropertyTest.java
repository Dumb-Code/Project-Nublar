package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The syringe model selects by the donor's full entity type id. */
final class SyringeDonorPropertyTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aSampleGivesItsDonorId() {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityTypes.SQUID);
        assertEquals(Identifier.parse("projectnublar:syringe_donor"), SyringeDonorProperty.ID);
        assertEquals(Identifier.parse("minecraft:squid"), SyringeDonorProperty.donorId(sample));
    }

    @Test
    void noSampleGivesNoValue() {
        assertNull(SyringeDonorProperty.donorId(null));
    }
}
