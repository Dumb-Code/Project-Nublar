package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/**
 * The natural heal of the seven shipped species files (D922): each file has {@code
 * stats.health_regen_ticks_per_half_heart}, and an animal left alone heals from 0 to its {@code
 * max_health} in the time that the lead picked on 2026-12-17.
 */
class SpeciesHealingTest {
    private static final String FOLDER = "/data/projectnublar/species/";

    private static final double TICKS_PER_MINUTE = 1200;

    /** The rates are whole ticks, so a full heal lies within 1 % of the lead's time. */
    private static final double SHARE = 0.01;

    /** The lead's full-heal time of each species, in minutes (D922). */
    private static final Map<String, Integer> FULL_HEAL_MINUTES =
            Map.of(
                    "gallimimus", 8,
                    "velociraptor", 10,
                    "dilophosaurus", 12,
                    "parasaurolophus", 30,
                    "tyrannosaurus_rex", 40,
                    "triceratops", 45,
                    "brachiosaurus", 60);

    @Test
    void everyFileHasARate() throws IOException {
        for (String species : FULL_HEAL_MINUTES.keySet()) {
            int ticks =
                    stats(species)
                            .healthRegenTicksPerHalfHeart()
                            .orElseThrow(() -> new AssertionError(species + " has no rate"));
            assertTrue(ticks > 0, species + " heals every tick: " + ticks);
        }
    }

    @Test
    void eachOfTheSixHealsInTheLeadsTime() throws IOException {
        for (Map.Entry<String, Integer> species : FULL_HEAL_MINUTES.entrySet()) {
            SpeciesData.Stats stats = stats(species.getKey());
            int ticks = stats.healthRegenTicksPerHalfHeart().orElseThrow();
            double minutes = ticks * stats.maxHealth() / TICKS_PER_MINUTE;
            int expected = species.getValue();
            assertEquals(
                    expected,
                    minutes,
                    expected * SHARE,
                    species.getKey() + ": " + ticks + " ticks × " + stats.maxHealth() + " health");
        }
    }

    private static SpeciesData.Stats stats(String species) throws IOException {
        InputStream stream =
                SpeciesHealingTest.class.getResourceAsStream(FOLDER + species + ".json");
        assertNotNull(stream, species + " species file is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return SpeciesData.CODEC
                    .parse(JsonOps.INSTANCE, GsonHelper.parse(reader))
                    .getOrThrow()
                    .stats();
        }
    }
}
