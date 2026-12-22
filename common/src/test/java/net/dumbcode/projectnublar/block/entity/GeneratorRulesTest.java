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
    void largeOutputIsFourTimesBasic() {
        assertEquals(200, GeneratorRules.BASIC.outputFePerTick().getAsInt());
        assertEquals(800, GeneratorRules.LARGE.outputFePerTick().getAsInt());
    }

    @Test
    void largeFuelBurnsTwiceAsLong() {
        assertEquals(1, GeneratorRules.BASIC.fuelMultiplier().getAsInt());
        assertEquals(2, GeneratorRules.LARGE.fuelMultiplier().getAsInt());
        assertEquals(1, GeneratorRules.BASIC.fuelSlots());
        assertEquals(4, GeneratorRules.LARGE.fuelSlots());
    }

    @Test
    void largeBufferIsEightyThousandFe() {
        assertEquals(20_000, GeneratorRules.BASIC.bufferFe().getAsInt());
        assertEquals(80_000, GeneratorRules.LARGE.bufferFe().getAsInt());
    }

    @Test
    void aNewLargeGeneratorStartsOff() {
        assertTrue(GeneratorRules.LARGE.startsOff());
        assertFalse(GeneratorRules.BASIC.startsOff());
        assertFalse(GeneratorRules.LARGE.vanillaSmoke());
        assertTrue(GeneratorRules.BASIC.vanillaSmoke());
    }
}
