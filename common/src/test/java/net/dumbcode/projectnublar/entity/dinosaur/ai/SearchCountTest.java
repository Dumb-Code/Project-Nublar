package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Search;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The counter of path searches. {@code PathSearchGameTests} counts the searches of an animal. */
class SearchCountTest {
    private static final UUID FIRST = new UUID(0, 1);
    private static final UUID SECOND = new UUID(0, 2);

    /** No test here turns the count on more than twice. */
    @AfterEach
    void turnOff() {
        SearchCount.enable(false);
        SearchCount.enable(false);
    }

    @Test
    void whileOffNothingIsCounted() {
        // There is no animal: a call that does more than the flag test fails.
        SearchCount.record(null, 7, Outcome.FOUND);
        SearchCount.enable(true);
        assertEquals(List.of(), SearchCount.searches());

        SearchCount.add(FIRST, 8, Outcome.FOUND);
        SearchCount.enable(false);
        SearchCount.record(null, 9, Outcome.FOUND);
        assertEquals(List.of(), SearchCount.searches());
    }

    @Test
    void whileOnEachSearchIsCountedPerTickAndOutcome() {
        SearchCount.enable(true);
        SearchCount.add(FIRST, 7, Outcome.PARTIAL);
        SearchCount.add(FIRST, 7, Outcome.PARTIAL);
        SearchCount.add(SECOND, 7, Outcome.REFUSED);
        SearchCount.add(SECOND, 8, Outcome.FOUND);
        SearchCount.add(FIRST, 9, Outcome.UNREACHABLE);

        List<Search> expected =
                List.of(
                        new Search(FIRST, 7, Outcome.PARTIAL),
                        new Search(FIRST, 7, Outcome.PARTIAL),
                        new Search(SECOND, 7, Outcome.REFUSED),
                        new Search(SECOND, 8, Outcome.FOUND),
                        new Search(FIRST, 9, Outcome.UNREACHABLE));
        assertEquals(expected, SearchCount.searches());
    }

    @Test
    void theCountGoesOnUntilTheLastTestTurnsItOff() {
        SearchCount.enable(true);
        SearchCount.add(FIRST, 7, Outcome.FOUND);
        SearchCount.enable(true);
        SearchCount.enable(false);
        assertEquals(List.of(new Search(FIRST, 7, Outcome.FOUND)), SearchCount.searches());

        SearchCount.enable(false);
        assertEquals(List.of(), SearchCount.searches());
    }
}
