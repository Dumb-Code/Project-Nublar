package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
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
        assertFalse(NublarFeatures.isEnabled("breding"));
    }

    @Test
    void checkNameRefusesBreding() {
        assertEquals("breeding", NublarFeatures.checkName("breeding").getOrThrow());
        String error = NublarFeatures.checkName("breding").error().orElseThrow().message();
        assertTrue(error.contains("breding"), error);
    }

    @Test
    void checkNameTakesEachFeatureAndTheProbeName() {
        assertEquals("gametest_never", NublarFeatures.NEVER_ON);
        for (String name : List.of("breeding", "gametest_never")) {
            assertEquals(name, NublarFeatures.checkName(name).getOrThrow());
        }
        syncBreeding(true);
        assertFalse(NublarFeatures.isEnabled(NublarFeatures.NEVER_ON));
    }

    @Test
    void serverValueWinsOverTheFile() {
        loadFileWithBreedingOff();
        assertFalse(NublarFeatures.breeding(), "before the first sync");

        syncBreeding(true);

        assertTrue(NublarFeatures.breeding());
        assertTrue(NublarFeatures.isEnabled("breeding"));
    }

    @Test
    void afterALogOutTheClientReadsTheFileValue() {
        loadFileWithBreedingOff();
        syncBreeding(true);

        SpeciesRegistry.clearProjections();

        assertFalse(NublarFeatures.breeding());
        assertFalse(NublarFeatures.isEnabled("breeding"));
    }

    /** The file value is the opposite of the default, so a check can see that the file is read. */
    private static void loadFileWithBreedingOff() {
        CommentedConfig common = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(common);
        common.set("features.breeding", false);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(common));
    }

    /** A whole species snapshot in one chunk, with no species. */
    private static void syncBreeding(boolean breeding) {
        SpeciesRegistry.acceptSync(new SpeciesSyncPayload(
                breeding, new SpeciesSyncPayload.Chunk(1, 0, 1), List.of()));
    }

    /** Drops the client snapshot and the cached file value, and unloads the common file. */
    private static void reset() {
        SpeciesRegistry.clearProjections();
        NublarFeatures.resetFileValue();
        NublarConfig.COMMON_SPEC.acceptConfig(null);
    }
}
