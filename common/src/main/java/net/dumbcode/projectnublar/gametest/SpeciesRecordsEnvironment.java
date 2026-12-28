package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;

/**
 * The GameTest environment of a test that swaps species records ({@code
 * projectnublar:species_records}). Its setup keeps the loaded records; its teardown puts them back
 * when the batch ends, whether the test passed, failed, timed out or was stopped. So a swapped
 * record never reaches another batch.
 *
 * <p>Each such test has an environment of this type under its own key, in {@code
 * ModGameTestProvider.SPECIES_RECORD_ENVIRONMENTS}. Each environment needs its own instance,
 * because a registry refuses one value under two keys; so this is a class and no record, whose
 * instances would be equal. {@link GameTestInit} registers its type.
 */
public final class SpeciesRecordsEnvironment
        implements TestEnvironmentDefinition<Map<EntityType<?>, SpeciesData>> {
    /** The codec of the type {@code projectnublar:species_records}; it has no settings. */
    static final MapCodec<SpeciesRecordsEnvironment> CODEC =
            MapCodec.unit(SpeciesRecordsEnvironment::new);

    private static final String REFUSAL =
            "This test swaps a species record, and its environment would not put it back: add its"
                    + " key to ModGameTestProvider.SPECIES_RECORD_ENVIRONMENTS.";

    /** Whether a batch with such an environment runs now. Batches run one after the other. */
    private static boolean active;

    /** Makes a species records environment definition; it has no settings. */
    public SpeciesRecordsEnvironment() {}

    /**
     * Fails a test at once, before it swaps a record, when its environment would not put the record
     * back or when its server is a world of players ({@link SpeciesRecordSwap}).
     */
    static void require(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        helper.assertTrue(active, REFUSAL);
    }

    /** Returns the records at the start of the batch; it changes none. */
    @Override
    public Map<EntityType<?>, SpeciesData> setup(ServerLevel level) {
        active = true;
        return SpeciesRegistry.records();
    }

    /** Puts the records of the start back, when the test has swapped one. */
    @Override
    public void teardown(ServerLevel level, Map<EntityType<?>, SpeciesData> loaded) {
        active = false;
        if (SpeciesRegistry.records() != loaded) {
            SpeciesRegistry.replace(loaded);
        }
    }

    @Override
    public MapCodec<SpeciesRecordsEnvironment> codec() {
        return CODEC;
    }
}
