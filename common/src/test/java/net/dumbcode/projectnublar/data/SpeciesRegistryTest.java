package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The client half of {@link SpeciesRegistry} (engineering backlog M0.B00 "Species data"): the
 * projections that a client keeps from the server's {@link SpeciesSyncPayload}, and the payload
 * that the server builds from its current load. Each test puts back the static state it changed.
 * No field reads {@code EntityTypes}: that class needs the bootstrap of {@link #bootstrap()}.
 */
class SpeciesRegistryTest {
    private static final double DELTA = 1e-6;
    /** An entity id that no registry of the unit tests holds, as a server mod the client lacks. */
    private static final Identifier ABSENT_TYPE =
            Identifier.fromNamespaceAndPath("othermod", "raptor");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * A projection of a type the client has is kept; one it does not have is left out, not filed
     * under the entity registry's default type (the pig).
     */
    @Test
    void acceptProjectionsKeepsKnownTypesAndSkipsTheRest() {
        assertTrue(BuiltInRegistries.ENTITY_TYPE.getOptional(ABSENT_TYPE).isEmpty());
        SpeciesProjection cow = new SpeciesProjection(EntityType.getKey(EntityTypes.COW), 1.4F);
        try {
            SpeciesRegistry.acceptProjections(
                    List.of(cow, new SpeciesProjection(ABSENT_TYPE, 9F)));

            assertEquals(cow, SpeciesRegistry.projection(EntityTypes.COW));
            assertNull(SpeciesRegistry.projection(EntityTypes.PIG), "the absent id is left out");
            assertNull(SpeciesRegistry.projection(EntityTypes.SHEEP), "no projection came for it");
        } finally {
            SpeciesRegistry.clearProjections();
        }
    }

    @Test
    void clearProjectionsRemovesWhatTheServerSent() {
        SpeciesRegistry.acceptProjections(
                List.of(new SpeciesProjection(EntityType.getKey(EntityTypes.COW), 1.4F)));

        SpeciesRegistry.clearProjections();

        assertNull(SpeciesRegistry.projection(EntityTypes.COW));
    }

    @Test
    void theSyncPayloadCarriesOneProjectionPerRecordWithItsBaseHeight() {
        Identifier cow = EntityType.getKey(EntityTypes.COW);
        Identifier sheep = EntityType.getKey(EntityTypes.SHEEP);
        Map<EntityType<?>, SpeciesData> recordsBefore = SpeciesRegistry.records();
        NublarFeatures.acceptServerValue(true);
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, withBaseHeight(1.4),
                    EntityTypes.SHEEP, withBaseHeight(1.3)));

            SpeciesSyncPayload payload = SpeciesRegistry.syncPayload();

            assertTrue(payload.breedingEnabled());
            assertEquals(2, payload.species().size(), payload.species().toString());
            Set<Identifier> types = new HashSet<>();
            for (SpeciesProjection projection : payload.species()) {
                types.add(projection.entityType());
                double expected = projection.entityType().equals(cow) ? 1.4 : 1.3;
                assertEquals(expected, projection.baseHeightBlocks(), DELTA,
                        projection.toString());
            }
            assertEquals(Set.of(cow, sheep), types);
        } finally {
            SpeciesRegistry.replace(recordsBefore);
            NublarFeatures.clearServerValue();
        }
    }

    /** The fallback record with {@code baseHeightBlocks} as its adult height. */
    private static SpeciesData withBaseHeight(double baseHeightBlocks) {
        SpeciesData base = SpeciesData.FALLBACK;
        SpeciesData.Growth growth = base.growth();
        SpeciesData.Growth tall = new SpeciesData.Growth(growth.growthDays(), baseHeightBlocks,
                growth.heightRangeMin(), growth.heightRangeMax(), growth.youngSizeRatios(),
                growth.genderSizeWeights());
        return new SpeciesData(base.entityType(), base.clade(), base.stats(), base.group(),
                base.breeding(), tall, base.behaviour(), base.diet(), base.fossil(),
                base.movement(), base.look(), base.carriedOver());
    }
}
