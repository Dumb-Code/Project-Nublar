package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class GeneratorRulesTest {
    @BeforeAll
    static void loadDefaults() {
        TestBootstrap.ensure();
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(file);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    @AfterAll
    static void unload() {
        NublarConfig.COMMON_SPEC.acceptConfig(null);
    }

    @Test
    void advancedOutputIsFourTimesBasic() {
        assertEquals(200, GeneratorRules.BASIC.outputFePerTick().getAsInt());
        assertEquals(800, GeneratorRules.ADVANCED.outputFePerTick().getAsInt());
    }

    @Test
    void advancedFuelBurnsTwiceAsLong() {
        assertEquals(1, GeneratorRules.BASIC.fuelMultiplier().getAsInt());
        assertEquals(2, GeneratorRules.ADVANCED.fuelMultiplier().getAsInt());
        assertEquals(1, GeneratorRules.BASIC.fuelSlots());
        assertEquals(4, GeneratorRules.ADVANCED.fuelSlots());
    }

    @Test
    void advancedBufferIsEightyThousandFe() {
        assertEquals(20_000, GeneratorRules.BASIC.bufferFe().getAsInt());
        assertEquals(80_000, GeneratorRules.ADVANCED.bufferFe().getAsInt());
    }

    @Test
    void aNewAdvancedGeneratorStartsOff() {
        assertTrue(GeneratorRules.ADVANCED.startsOff());
        assertFalse(GeneratorRules.BASIC.startsOff());
        assertFalse(GeneratorRules.ADVANCED.vanillaSmoke());
        assertTrue(GeneratorRules.BASIC.vanillaSmoke());
    }
}
