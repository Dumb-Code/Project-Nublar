package net.dumbcode.projectnublar.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.gametest.RoundTripCases.Case;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The list of the saved values itself ({@link RoundTripCases}). The GameTests of {@link
 * DinosaurRoundTripGameTests} save and load the values: an animal needs a level.
 */
class RoundTripCasesTest {
    /**
     * The positions that an animal saves today. A new {@code Vec3}, {@code BlockPos} or {@code
     * GlobalPos} must be added here. The test does not see a position in another type, or one in
     * separate numbers.
     */
    private static final Set<String> POSITIONS =
            Set.of("headx, heady, headz", "projectnublar.hatch_pos");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void noKeyPathIsListedTwice() {
        Set<String> seen = new HashSet<>();
        for (Case<?> saved : RoundTripCases.all()) {
            for (String path : saved.keyPaths()) {
                assertTrue(seen.add(path), path + " is listed twice");
            }
        }
        assertEquals(RoundTripCases.keyPaths(), seen);
    }

    @Test
    void everyCaseHasASampleAndAnAbsentForm() {
        for (Case<?> saved : RoundTripCases.all()) {
            assertFalse(saved.keyPaths().isEmpty(), "a case with no key");
            assertFalse(saved.samples().isEmpty(), saved + " has no sample");
            assertTrue(saved.absent() != null, saved + " has no absent form");
        }
    }

    @Test
    void everyPositionHasAZeroANegativeAndAPositiveSample() {
        Set<String> positions = new HashSet<>();
        for (Case<?> saved : RoundTripCases.all()) {
            List<Vec3> places =
                    saved.samples().stream().flatMap(sample -> place(sample).stream()).toList();
            if (places.isEmpty()) {
                continue;
            }
            positions.add(saved.toString());
            assertTrue(places.contains(Vec3.ZERO), saved + " has no sample 0, 0, 0");
            assertTrue(
                    places.stream().anyMatch(place -> place.x < 0 && place.z < 0),
                    saved + " has no sample with a negative x and z");
            assertTrue(
                    places.stream().anyMatch(place -> place.x > 0 && place.y > 0 && place.z > 0),
                    saved + " has no positive sample");
        }
        assertEquals(POSITIONS, positions);
    }

    private static Optional<Vec3> place(Object sample) {
        return switch (sample) {
            case Optional<?> held -> held.flatMap(RoundTripCasesTest::place);
            case GlobalPos global -> place(global.pos());
            case BlockPos block -> Optional.of(Vec3.atLowerCornerOf(block));
            case Vec3 point -> Optional.of(point);
            default -> Optional.empty();
        };
    }
}
