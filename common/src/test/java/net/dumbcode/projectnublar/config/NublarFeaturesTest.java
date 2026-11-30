package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The feature switches: lookup by name and the server value over the file value. */
class NublarFeaturesTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void forgetValuesBefore() {
        reset();
    }

    @AfterEach
    void forgetValuesAfter() {
        reset();
    }

    @Test
    void unknownSwitchIsOff() {
        assertFalse(NublarFeatures.isEnabled("gametest_never"));
    }

    @Test
    void serverValueWinsOverTheFile() {
        // The file value is false, the opposite of the default, so the last checks see the file.
        CommentedConfig common = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(common);
        common.set("features.breeding", false);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));

        NublarFeatures.acceptServerValue(true);
        assertTrue(NublarFeatures.breeding());
        assertTrue(NublarFeatures.isEnabled("breeding"));
        NublarFeatures.clearServerValue();
        assertFalse(NublarFeatures.breeding());
        assertFalse(NublarFeatures.isEnabled("breeding"));
    }

    /** Clears the server value and the cached file value, and unloads the common file. */
    private static void reset() {
        NublarFeatures.clearServerValue();
        NublarFeatures.resetFileValue();
        NublarConfig.COMMON_SPEC.acceptConfig(null);
    }
}
