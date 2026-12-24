package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Bank;
import org.junit.jupiter.api.Test;

/** The rays on which a tired swimmer looks for a bank ({@link WaterMotion#bankRays}). */
class SwimEffortTest {
    private static final int RADIUS = 32;
    private static final int ROW = 63;

    @Test
    void landAtSixBlocksEastAndTenNorthGivesBothHitsNearestFirst() {
        FakeColumns columns = new FakeColumns();
        columns.addLand(0, -10);
        columns.addLand(6, 0);
        // Farther on a ray that has its place already.
        columns.addLand(8, 0);

        assertEquals(
                List.of(new Bank(6, 0, ROW), new Bank(0, -10, ROW)),
                WaterMotion.bankRays(RADIUS, columns));
    }

    @Test
    void noLandWithin32BlocksReadsExactly128ColumnsAndWithin64Exactly256() {
        FakeColumns near = new FakeColumns();
        assertEquals(List.of(), WaterMotion.bankRays(RADIUS, near));
        assertEquals(128, near.read.size());
        assertEquals(128, new HashSet<>(near.read).size(), "different columns");

        FakeColumns far = new FakeColumns();
        assertEquals(List.of(), WaterMotion.bankRays(2 * RADIUS, far));
        assertEquals(256, far.read.size());
    }

    @Test
    void aColumnThatIsNotTickingStopsItsRayWithNoHit() {
        FakeColumns columns = new FakeColumns();
        columns.addLand(6, 0);
        columns.addLand(-6, 0);
        columns.still.add(new Place(4, 0));

        assertEquals(List.of(new Bank(-6, 0, ROW)), WaterMotion.bankRays(RADIUS, columns));
        assertEquals(
                List.of(new Place(2, 0)),
                columns.read.stream().filter(place -> place.x > 0 && place.z == 0).toList(),
                "the columns read in the east");
    }

    /** The reader gives no row for a place that is too small, so the ray goes on. */
    @Test
    void aCellWhereTheBoxDoesNotFitIsSkipped() {
        FakeColumns columns = new FakeColumns();
        columns.rows.put(new Place(6, 0), OptionalInt.empty());
        columns.addLand(10, 0);

        assertEquals(List.of(new Bank(10, 0, ROW)), WaterMotion.bankRays(RADIUS, columns));
    }

    private record Place(int x, int z) {}

    /** Open water, but for the columns that a test sets. It notes each column that it reads. */
    private static final class FakeColumns implements WaterMotion.BankColumns {
        private final Map<Place, OptionalInt> rows = new HashMap<>();
        private final Set<Place> still = new HashSet<>();
        private final List<Place> read = new ArrayList<>();

        void addLand(int x, int z) {
            this.rows.put(new Place(x, z), OptionalInt.of(ROW));
        }

        @Override
        public boolean isTicking(int blocksX, int blocksZ) {
            return !this.still.contains(new Place(blocksX, blocksZ));
        }

        @Override
        public OptionalInt standRow(int blocksX, int blocksZ) {
            Place place = new Place(blocksX, blocksZ);
            this.read.add(place);
            return this.rows.getOrDefault(place, OptionalInt.empty());
        }
    }
}
