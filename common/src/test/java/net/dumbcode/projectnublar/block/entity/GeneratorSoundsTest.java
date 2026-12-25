package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashSet;
import java.util.List;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

final class GeneratorSoundsTest {

    @Test
    void eachEdgeHasItsOwnEvent() {
        assertEquals(GeneratorSounds.IGNITE_ID, GeneratorSounds.forEdge(false, true));
        assertEquals(GeneratorSounds.FUEL_OUT_ID, GeneratorSounds.forEdge(true, false));
    }

    @Test
    void noEdgeNoSound() {
        assertNull(GeneratorSounds.forEdge(false, false));
        assertNull(GeneratorSounds.forEdge(true, true));
    }

    @Test
    void theThreeIdsDiffer() {
        List<Identifier> ids =
                List.of(
                        GeneratorSounds.IGNITE_ID,
                        GeneratorSounds.RUN_ID,
                        GeneratorSounds.FUEL_OUT_ID);
        assertEquals(ids.size(), new HashSet<>(ids).size());
    }

    @Test
    void theIdsAreThePlannedOnes() {
        assertEquals(
                "projectnublar:block.basic_generator.ignite", GeneratorSounds.IGNITE_ID.toString());
        assertEquals("projectnublar:block.basic_generator.run", GeneratorSounds.RUN_ID.toString());
        assertEquals(
                "projectnublar:block.basic_generator.fuel_out",
                GeneratorSounds.FUEL_OUT_ID.toString());
    }

    @Test
    void theAdvancedGeneratorHasItsOwnEvents() {
        GeneratorSounds.Events events = GeneratorRules.ADVANCED.sounds();
        assertEquals(GeneratorSounds.ADVANCED, events);
        assertEquals("projectnublar:block.advanced_generator.ignite", events.ignite().toString());
        assertEquals("projectnublar:block.advanced_generator.run", events.run().toString());
        assertEquals(
                "projectnublar:block.advanced_generator.fuel_out", events.fuelOut().toString());
    }

    @Test
    void theAdvancedGeneratorWarnsAndTripsWithSeparateEvents() {
        assertEquals(
                "projectnublar:block.advanced_generator.overload",
                GeneratorSounds.OVERLOAD_ID.toString());
        assertEquals(
                "projectnublar:block.advanced_generator.trip", GeneratorSounds.TRIP_ID.toString());
    }

    @Test
    void theBasicEventsKeepTheirIds() {
        GeneratorSounds.Events events = GeneratorRules.BASIC.sounds();
        assertEquals(GeneratorSounds.BASIC, events);
        assertEquals(GeneratorSounds.IGNITE_ID, events.ignite());
        assertEquals(GeneratorSounds.RUN_ID, events.run());
        assertEquals(GeneratorSounds.FUEL_OUT_ID, events.fuelOut());
    }

    @Test
    void theSubtitleKeyNamesTheEvent() {
        assertEquals(
                "subtitles.projectnublar.block.basic_generator.ignite",
                GeneratorSounds.subtitleKey(GeneratorSounds.IGNITE_ID));
    }
}
