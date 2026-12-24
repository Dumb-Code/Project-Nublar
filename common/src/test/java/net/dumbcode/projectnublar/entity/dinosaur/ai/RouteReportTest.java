package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport.Exit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.junit.jupiter.api.Test;

class RouteReportTest {
    private static final int LIMIT = 200;

    @Test
    void twoEqualRoutesAreTheSame() {
        assertEquals(RouteReport.SAME_ROUTE, report(30, 0).firstDifference(report(30, 0)));
    }

    @Test
    void aChangeAtNodeSevenIsNamed() {
        assertEquals(7, report(30, 7).firstDifference(report(30, 0)));
    }

    @Test
    void aChangeAtTheLastKeptNodeIsNamedAndOneBehindItIsNot() {
        assertEquals(24, report(30, 24).firstDifference(report(30, 0)));
        assertEquals(25, report(30, 25).firstDifference(report(30, 0)));
        assertEquals(25, report(30, 29).firstDifference(report(30, 0)));
    }

    @Test
    void oneNodeMoreBehindTheKeptOnesIsAnotherRoute() {
        assertEquals(25, report(31, 0).firstDifference(report(30, 0)));
    }

    @Test
    void aShortRouteDiffersWhereItEnds() {
        assertEquals(11, report(10, 0).firstDifference(report(12, 0)));
        assertEquals(11, report(12, 0).firstDifference(report(10, 0)));
    }

    @Test
    void theOrderOfTheNodesCounts() {
        List<Node> nodes = nodes(30, 0);
        nodes.add(26, nodes.remove(27));
        RouteReport turned = RouteReport.of(new Path(nodes, BlockPos.ZERO, true), 1, LIMIT);

        assertEquals(25, turned.firstDifference(report(30, 0)));
    }

    @Test
    void aReportKeepsTheFirstNodesTheCountAndTheEnd() {
        RouteReport.Route route = report(30, 0).route();

        assertEquals(30, route.count());
        assertEquals(new BlockPos(29, 64, -5), route.end());
        assertEquals(24, route.first().size());
        assertEquals(new BlockPos(23, 64, -5), route.first().getLast());
    }

    @Test
    void anAskWithNoRouteHoldsNone() {
        assertEquals(SearchResult.REFUSED, RouteReport.REFUSED.result());
        assertEquals(SearchResult.FAILED, RouteReport.NO_PATH.result());
        assertNull(RouteReport.NO_PATH.route().end());
        assertEquals(1, report(3, 0).firstDifference(RouteReport.NO_PATH));
    }

    @Test
    void aSearchThatDidNotReachItsGoalStoppedAtTheLimitOrRanOutOfPlaces() {
        assertEquals(Exit.LIMIT, exit(false, 199));
        assertEquals(Exit.NO_MORE_PLACES, exit(false, 198));
        assertEquals(Exit.REACHED, exit(true, 199));
    }

    private static Exit exit(boolean reaches, int placesLookedAt) {
        Path path = new Path(nodes(3, 0), BlockPos.ZERO, reaches);
        return RouteReport.of(path, placesLookedAt, LIMIT).exit();
    }

    /** A straight route; the place with a number from 1 on lies beside it, with 0 none does. */
    private static RouteReport report(int count, int changed) {
        return RouteReport.of(new Path(nodes(count, changed), BlockPos.ZERO, true), 40, LIMIT);
    }

    private static List<Node> nodes(int count, int changed) {
        List<Node> nodes = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            nodes.add(new Node(i - 1, 64, i == changed ? -4 : -5));
        }
        return nodes;
    }
}
