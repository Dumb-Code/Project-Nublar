package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Builds a herd of any size for a GameTest: {@link #swapCapacity}, then {@link #hatch} on flat open
 * ground, then wait with {@link #assertOneHerd} until the animals are one herd. The herd keeps the
 * default scale of its herd area, so it spreads as a herd in play does.
 *
 * <p>The size comes from a swapped species record, so a scene of 20 or 100 does not need a species
 * file that says so. Each test that swaps a record has a key of its own in {@code
 * ModGameTestProvider.SPECIES_RECORD_ENVIRONMENTS}: its {@link SpeciesRecordsEnvironment} puts the
 * loaded records back when the test ends in any way.
 *
 * <p>No block of a neighbour test may lie inside the herd area. {@link #FIELD} holds the area of up
 * to 50 Gallimimus round a herd in its middle; a larger herd takes an arena of its own, or a
 * padding round it.
 */
public final class HerdScenes {
    /**
     * Template {@code data/projectnublar/structure/herd_field.nbt}: flat open ground of {@link
     * #FIELD_BLOCKS} by {@link #FIELD_BLOCKS}. Public for {@code ModGameTestProvider}.
     */
    public static final String FIELD = WalkScenes.FIELD;

    /**
     * The side of {@link #FIELD}: twice the herd radius of 50 Gallimimus at the default area scale
     * (42.5 blocks), and the ground on which they start (22 blocks), rounded up to whole chunks.
     */
    static final int FIELD_BLOCKS = WalkScenes.FIELD_BLOCKS;

    private HerdScenes() {
        throw new AssertionError("no instances");
    }

    /**
     * Gives a herd of the species room for {@code capacity} animals: it swaps the {@code
     * group_size_max} of the species record. Call it before the animals hatch. The environment of
     * the test puts the record back ({@link SpeciesRecordsEnvironment}); the test fails here when
     * it has another environment.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link SpeciesRecordSwap}).
     */
    static void swapCapacity(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, int capacity) {
        SpeciesRecordSwap.require(helper);
        helper.assertTrue(
                SpeciesRecordsEnvironment.isActive(),
                "This test swaps a species record, and its environment would not put it back: add"
                        + " its key to ModGameTestProvider.SPECIES_RECORD_ENVIRONMENTS.");
        SpeciesData record = withCapacity(SpeciesRegistry.get(type), capacity);
        SpeciesRegistry.replace(HerdGameTests.withRecord(SpeciesRegistry.records(), type, record));
    }

    /**
     * Spawns one adult with full need bars for each place ({@code HerdGameTests.hatch}).
     *
     * @param feet the places, relative to the test; several animals may share one
     */
    static List<Dinosaur> hatch(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, List<Vec3> feet) {
        List<Dinosaur> animals = new ArrayList<>(feet.size());
        for (Vec3 place : feet) {
            animals.add(HerdGameTests.hatch(helper, type, place, 0D));
        }
        return animals;
    }

    /**
     * Returns {@code count} places in rows, from the bottom centre of {@code first} on: {@code
     * columns} places along x in each row, {@code step} blocks from place to place and from row to
     * row.
     */
    static List<Vec3> grid(BlockPos first, int columns, int count, double step) {
        Vec3 corner = Vec3.atBottomCenterOf(first);
        List<Vec3> places = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            places.add(corner.add(step * (i % columns), 0, step * (i / columns)));
        }
        return places;
    }

    /**
     * Returns the herd of the animals, or null unless all of them are in one herd that has no other
     * member. It changes nothing: the herd keeps the default scale of its area.
     */
    static @Nullable DinoGroup herdOf(List<Dinosaur> animals) {
        DinoGroup herd = GroupManager.groupOf(animals.getFirst());
        if (herd == null || herd.size() != animals.size()) {
            return null;
        }
        for (Dinosaur animal : animals) {
            if (GroupManager.groupOf(animal) != herd) {
                return null;
            }
        }
        return herd;
    }

    /** Fails while the animals are not one herd. A step of a sequence waits with it. */
    static void assertOneHerd(GameTestHelper helper, List<Dinosaur> animals) {
        DinoGroup first = GroupManager.groupOf(animals.getFirst());
        helper.assertTrue(
                herdOf(animals) != null,
                "the "
                        + animals.size()
                        + " animals are not one herd; the herd of the first has "
                        + (first == null ? 0 : first.size())
                        + " members");
    }

    /** {@code data} with its {@code group.group_size_max} set to {@code capacity}. */
    private static SpeciesData withCapacity(SpeciesData data, int capacity) {
        SpeciesData.Group group = data.group();
        SpeciesData.Group changed =
                new SpeciesData.Group(
                        Math.min(group.groupSizeMin(), capacity),
                        capacity,
                        group.dominanceWeights(),
                        group.bandLimit(),
                        group.bandSize(),
                        group.bandGapBlocks(),
                        group.roamsFreely(),
                        group.pitchOpenBlocks(),
                        group.pitchTightBlocks());
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
                changed,
                data.breeding(),
                data.growth(),
                data.behaviour(),
                data.diet(),
                data.fossil(),
                data.movement(),
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }

    /**
     * The GameTest environment of a test that swaps species records ({@code
     * projectnublar:species_records}). Its setup keeps the loaded records; its teardown puts them
     * back when the batch ends, whether the test passed, failed, timed out or was stopped. So a
     * swapped record never reaches another batch.
     *
     * <p>Each such test has an environment of this type under its own key. Each environment needs
     * its own instance, because a registry refuses one value under two keys; so this is a class and
     * no record, whose instances would be equal. {@link GameTestInit} registers its type.
     */
    public static final class SpeciesRecordsEnvironment
            implements TestEnvironmentDefinition<Map<EntityType<?>, SpeciesData>> {
        /** The codec of the type {@code projectnublar:species_records}; it has no settings. */
        static final MapCodec<SpeciesRecordsEnvironment> CODEC =
                MapCodec.unit(SpeciesRecordsEnvironment::new);

        /** Whether a batch with such an environment runs now. Batches run one after the other. */
        private static boolean active;

        /** Makes a species records environment definition; it has no settings. */
        public SpeciesRecordsEnvironment() {}

        private static boolean isActive() {
            return active;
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
}
