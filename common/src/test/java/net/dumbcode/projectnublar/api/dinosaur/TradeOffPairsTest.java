package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.TradeOffPairs.Direction;
import net.dumbcode.projectnublar.api.dinosaur.TradeOffPairs.TradeOff;
import net.dumbcode.projectnublar.api.gene.Genes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link TradeOffPairs}: the five gains of the backlog and what each costs, and the rule that only
 * a gain pays a cost.
 */
class TradeOffPairsTest {
    private static final double TOLERANCE = 1e-9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theFivePairsAreTheBacklogPairs() {
        List<TradeOff> expected =
                List.of(
                        row("speed", "health", Direction.LOWERS),
                        row("strength", "stomach_capacity", Direction.RAISES),
                        row("size", "speed", Direction.LOWERS),
                        row("size", "stomach_capacity", Direction.RAISES),
                        row("defense", "speed", Direction.LOWERS),
                        row("health", "health_regen", Direction.LOWERS));

        assertEquals(expected, TradeOffPairs.ALL);
        Set<Genes.Gene> gains = new LinkedHashSet<>();
        for (TradeOff tradeOff : TradeOffPairs.ALL) {
            gains.add(tradeOff.gain());
        }
        assertEquals(5, gains.size());
    }

    @Test
    void theTableCannotBeChanged() {
        TradeOff extra = row("speed", "health", Direction.LOWERS);

        assertThrows(UnsupportedOperationException.class, () -> TradeOffPairs.ALL.add(extra));
    }

    @Test
    void onlyAGainHasACost() {
        TradeOff lowers = row("speed", "health", Direction.LOWERS);
        TradeOff raises = row("strength", "stomach_capacity", Direction.RAISES);

        assertEquals(-15.0, lowers.cost(30, 0.5), TOLERANCE);
        assertEquals(15.0, raises.cost(30, 0.5), TOLERANCE);
        assertEquals(0.0, lowers.cost(-30, 0.5), TOLERANCE);
        assertEquals(0.0, raises.cost(0, 0.5), TOLERANCE);
    }

    @Test
    void aNanOrInfiniteGainIsRefused() {
        TradeOff lowers = row("speed", "health", Direction.LOWERS);

        assertThrows(IllegalArgumentException.class, () -> lowers.cost(Double.NaN, 0.5));
        assertThrows(
                IllegalArgumentException.class, () -> lowers.cost(Double.POSITIVE_INFINITY, 0.5));
        assertThrows(
                IllegalArgumentException.class, () -> lowers.cost(Double.NEGATIVE_INFINITY, 0.5));
    }

    @Test
    void aStrengthOutsideZeroToOneIsRefused() {
        TradeOff raises = row("strength", "stomach_capacity", Direction.RAISES);

        assertThrows(IllegalArgumentException.class, () -> raises.cost(30, -0.1));
        assertThrows(IllegalArgumentException.class, () -> raises.cost(30, 1.1));
        assertThrows(IllegalArgumentException.class, () -> raises.cost(30, Double.NaN));
    }

    private static TradeOff row(String gain, String cost, Direction direction) {
        return new TradeOff(Genes.byName(gain), Genes.byName(cost), direction);
    }
}
