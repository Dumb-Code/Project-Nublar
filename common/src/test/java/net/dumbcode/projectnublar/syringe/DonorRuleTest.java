package net.dumbcode.projectnublar.syringe;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The loaded or synced gene rows decide which animal a syringe can sample. */
class DonorRuleTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aTypeWithARowIsADonorAndATypeWithoutOneIsNot() {
        var before = GeneTable.loaded().animals();
        var row = new GeneData(Map.of(), Map.of());
        try {
            GeneTable.publishLoaded(Map.of(EntityTypes.COW, row));
            assertTrue(DonorRule.isDonor(EntityTypes.COW));
            assertFalse(DonorRule.isDonor(EntityTypes.ALLAY));

            GeneTable.acceptSynced(Map.of(EntityTypes.ALLAY, row));
            assertTrue(DonorRule.isDonor(EntityTypes.ALLAY));
            assertFalse(DonorRule.isDonor(EntityTypes.COW));
        } finally {
            GeneTable.publishLoaded(before);
        }
    }

    @Test
    void aTraderLlamaGivesTheLlamaType() {
        assertSame(EntityTypes.LLAMA, DonorRule.donorType(EntityTypes.TRADER_LLAMA));
        assertSame(EntityTypes.COW, DonorRule.donorType(EntityTypes.COW));
    }

    @Test
    void theShippedGeneDataHasNoAllayFile() {
        assertNotNull(getClass().getResource("/data/minecraft/gene_data/cow.json"));
        assertNull(getClass().getResource("/data/minecraft/gene_data/allay.json"));
    }
}
