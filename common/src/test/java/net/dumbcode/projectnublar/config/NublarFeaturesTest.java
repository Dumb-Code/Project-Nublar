package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.dumbcode.projectnublar.TestBootstrap;
import net.neoforged.fml.config.IConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The feature switches: lookup by name and the server value over the file value. */
class NublarFeaturesTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void unknownSwitchIsOff() {
        assertFalse(NublarFeatures.isEnabled("gametest_never"));
    }

    @Test
    void serverValueWinsOverTheFile() {
        CommentedConfig common = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(common);
        common.set("features.breeding", true);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
        try {
            NublarFeatures.acceptServerValue(false);
            assertFalse(NublarFeatures.breeding());
            assertFalse(NublarFeatures.isEnabled("breeding"));
            NublarFeatures.clearServerValue();
            assertTrue(NublarFeatures.breeding());
            assertTrue(NublarFeatures.isEnabled("breeding"));
        } finally {
            NublarFeatures.clearServerValue();
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    /** A loaded file held in memory; saving does nothing. */
    private record InMemoryConfig(CommentedConfig config) implements IConfigSpec.ILoadedConfig {
        @Override
        public void save() {
            // Nothing to write: the test file has no disk copy.
        }
    }
}
