package net.dumbcode.projectnublar.power;

import static net.dumbcode.projectnublar.power.ConduitPaths.COPPER;
import static net.dumbcode.projectnublar.power.ConduitPaths.GENERATOR;
import static net.dumbcode.projectnublar.power.ConduitPaths.GENERATOR_CELL;
import static net.dumbcode.projectnublar.power.ConduitPaths.GOLD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.dumbcode.projectnublar.power.ConduitPaths.Start;
import net.dumbcode.projectnublar.power.rule.ConduitLoss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** Lines of packed positions with no level, block entities or loaded config. */
class ConduitPathsTest {
    private static final ConduitPaths.Rates DEFAULTS = new ConduitPaths.Rates(25, 10, 5000);

    private final LongArrayList conductors = new LongArrayList();
    private final ByteArrayList tiers = new ByteArrayList();
    private final ByteArrayList links = new ByteArrayList();
    private final LongArrayList sources = new LongArrayList();
    private final BooleanArrayList starts = new BooleanArrayList();
    private final Long2LongOpenHashMap contacts = new Long2LongOpenHashMap();
    private final Long2IntOpenHashMap losses = new Long2IntOpenHashMap();

    @Test
    void aCableRoundTheHousingPaysForItsWholeWay() {
        start(0);
        conductor(pos(1), GENERATOR_CELL);
        conductor(BlockPos.asLong(1, 0, 1), COPPER);
        conductor(BlockPos.asLong(0, 0, 1), COPPER);
        long load = BlockPos.asLong(0, 0, 2);
        contact(load, load);
        compute(DEFAULTS);
        assertEquals(25, losses.get(load));

        // Only the cell at x=1 has a socket to the south.
        close(0, Direction.SOUTH);
        close(3, Direction.NORTH);
        compute(DEFAULTS);
        assertEquals(50, losses.get(load));
    }

    @Test
    void aContactTakesNoLossThroughAFaceWithNoLink() {
        start(0);
        conductor(pos(1), GENERATOR_CELL);
        conductor(BlockPos.asLong(1, 0, 1), COPPER);
        long load = BlockPos.asLong(0, 0, 1);
        contact(load, load);
        compute(DEFAULTS);
        assertEquals(0, losses.get(load));

        close(0, Direction.SOUTH);
        compute(DEFAULTS);
        assertEquals(25, losses.get(load));
    }

    private void close(int index, Direction side) {
        links.set(index, (byte) (links.getByte(index) & ~(1 << side.get3DDataValue())));
    }

    @Test
    void aMachineBesideTheGeneratorLosesNothing() {
        start(0);
        contact(1);
        compute(DEFAULTS);
        assertEquals(0, losses.get(pos(1)));
    }

    @Test
    void aGeneratorCellCarriesPowerWithNoLoss() {
        start(0);
        conductor(pos(1), GENERATOR_CELL);
        conductor(pos(2), GENERATOR_CELL);
        copper(3, 3);
        contact(4);
        compute(DEFAULTS);
        assertEquals(25, losses.get(pos(4)));
    }

    @Test
    void aGeneratorCellIsNoStartOfALine() {
        PowerNetwork network = new PowerNetwork(1);
        network.addConductor(pos(0), GENERATOR);
        network.addConductor(pos(1), GENERATOR_CELL);
        assertEquals(2, network.conductorCount());
        assertEquals(1, network.sourceCount());

        start(0);
        copper(1, 4);
        conductor(pos(5), GENERATOR_CELL);
        contact(6);
        compute(DEFAULTS);
        assertEquals(100, losses.get(pos(6)));
    }

    @Test
    void aKeptTripPricesTheLineAfterATripAndOnARebuild() {
        copperLine(40);
        Start[] candidates = {Start.KEPT_TRIP};
        assertFalse(ConduitPaths.selectStarts(candidates, starts));
        compute(DEFAULTS);
        assertEquals(1000, losses.get(pos(41)));

        starts.set(0, false);
        assertTrue(ConduitPaths.selectStarts(candidates, starts));
        compute(DEFAULTS);
        long price = ConduitLoss.price(800, losses.get(pos(41)));
        assertEquals(889L, ConduitLoss.wholeFe(price));
        assertEquals(10, ConduitLoss.percent(800, price));
    }

    @Test
    void anAvailableSourceAlonePricesTheLineBesideAKeptTrip() {
        idleGenerator(0);
        copper(1, 40);
        start(41);
        copper(42, 42);
        contact(43);
        Start[] candidates = {Start.AVAILABLE, Start.KEPT_TRIP};
        assertTrue(ConduitPaths.selectStarts(candidates, starts));
        compute(DEFAULTS);
        assertEquals(1025, losses.get(pos(43)));

        candidates[0] = Start.NONE;
        assertTrue(ConduitPaths.selectStarts(candidates, starts));
        compute(DEFAULTS);
        assertEquals(25, losses.get(pos(43)));
    }

    @Test
    void allKeptTripsPriceLinesWhenNoSourceIsAvailable() {
        idleGenerator(0);
        copper(1, 4);
        idleGenerator(5);
        long left = BlockPos.asLong(1, 1, 0);
        long right = BlockPos.asLong(4, 1, 0);
        contact(left, left);
        contact(right, right);
        Start[] candidates = {Start.KEPT_TRIP, Start.KEPT_TRIP};
        assertTrue(ConduitPaths.selectStarts(candidates, starts));
        compute(DEFAULTS);
        assertEquals(25, losses.get(left));
        assertEquals(25, losses.get(right));
    }

    @Test
    void aFuelledSourceWithNoOfferDoesNotChangeTheSettledStarts() {
        idleGenerator(0);
        start(1);
        idleGenerator(2);
        Start[] candidates = {
            Start.KEPT_TRIP,
            ConduitPaths.startFor(false, true, 200),
            ConduitPaths.startFor(false, true, 0)
        };
        // The feed already chose the only giver. Another sums pass must keep that choice.
        assertFalse(ConduitPaths.selectStarts(candidates, starts));
        assertFalse(starts.getBoolean(0));
        assertTrue(starts.getBoolean(1));
        assertFalse(starts.getBoolean(2));

        assertEquals(Start.AVAILABLE, ConduitPaths.startFor(true, true, 0));
        assertEquals(Start.NONE, ConduitPaths.startFor(true, false, 0));
        assertEquals(Start.AVAILABLE, ConduitPaths.startFor(false, false, 10));
    }

    @Test
    void twentyCopperConduitsLoseFivePercent() {
        copperLine(20);
        compute(DEFAULTS);
        assertEquals(500, losses.get(pos(21)));
    }

    @Test
    void theShorterOfTwoLinesCounts() {
        copperLine(10);
        detour(COPPER);
        compute(DEFAULTS);
        assertEquals(250, losses.get(pos(11)));
    }

    @Test
    void aLongerGoldLineBeatsAShorterCopperLine() {
        copperLine(10);
        detour(GOLD);
        compute(DEFAULTS);
        assertEquals(200, losses.get(pos(11)));
    }

    @Test
    void theNearestStartCounts() {
        start(0);
        copper(1, 10);
        start(11);
        long machine = BlockPos.asLong(9, 1, 0);
        contact(machine, machine);
        compute(DEFAULTS);
        assertEquals(50, losses.get(machine));
    }

    @Test
    void aGeneratorThatIsNoStartIsPassedLikeAConduitWithNoLoss() {
        start(0);
        copper(1, 2);
        idleGenerator(3);
        copper(4, 5);
        contact(6);
        compute(DEFAULTS);
        assertEquals(100, losses.get(pos(6)));
    }

    @Test
    void anEmptyGeneratorBesideAMachineDoesNotMakeAFarLineFree() {
        start(0);
        copper(1, 20);
        idleGenerator(21);
        contact(22);
        compute(DEFAULTS);
        assertEquals(500, losses.get(pos(22)));
    }

    @Test
    void theLossStopsAtTheCap() {
        copperLine(201);
        compute(DEFAULTS);
        assertEquals(5000, losses.get(pos(202)));
    }

    @Test
    void aCapAboveNinetyPercentCountsAsNinety() {
        copperLine(1);
        compute(new ConduitPaths.Rates(10_000, 10, 10_000));
        assertEquals(9000, losses.get(pos(2)));
    }

    @Test
    void aMachineOfSeveralCellsTakesItsBestContact() {
        copperLine(4);
        contact(BlockPos.asLong(4, 1, 0), pos(5));
        contact(BlockPos.asLong(3, 1, 0), pos(5));
        compute(DEFAULTS);
        assertEquals(75, losses.get(pos(5)));
    }

    @Test
    void aBranchDoesNotChangeAnotherMachinesLoss() {
        copperLine(4);
        conductor(BlockPos.asLong(2, -1, 0), GOLD);
        long branch = BlockPos.asLong(2, -2, 0);
        contact(branch, branch);
        compute(DEFAULTS);
        assertEquals(100, losses.get(pos(5)));
        assertEquals(60, losses.get(branch));
    }

    @Test
    void zeroKeysGiveNoLoss() {
        copperLine(10);
        detour(GOLD);
        compute(DEFAULTS);
        assertEquals(200, losses.get(pos(11)));
        compute(new ConduitPaths.Rates(0, 0, 5000));
        assertEquals(0, losses.get(pos(11)));
    }

    @Test
    void withNoStartNoLossIsGiven() {
        copperLine(2);
        compute(DEFAULTS);
        assertEquals(50, losses.get(pos(3)));
        starts.set(0, false);
        compute(DEFAULTS);
        assertEquals(0, losses.get(pos(3)));
    }

    private void compute(ConduitPaths.Rates rates) {
        ConduitPaths.compute(conductors, tiers, links, sources, starts, contacts, rates, losses);
    }

    private static long pos(int x) {
        return BlockPos.asLong(x, 0, 0);
    }

    private void conductor(long position, byte tier) {
        conductors.add(position);
        tiers.add(tier);
        links.add((byte) 0b11_1111);
    }

    private void start(int x) {
        conductor(pos(x), GENERATOR);
        sources.add(pos(x));
        starts.add(true);
    }

    private void idleGenerator(int x) {
        conductor(pos(x), GENERATOR);
        sources.add(pos(x));
        starts.add(false);
    }

    private void contact(int x) {
        contact(pos(x), pos(x));
    }

    private void contact(long cell, long endpoint) {
        contacts.put(cell, endpoint);
        losses.put(endpoint, -1);
    }

    private void copperLine(int length) {
        start(0);
        copper(1, length);
        contact(length + 1);
    }

    private void copper(int first, int last) {
        for (int x = first; x <= last; x++) {
            conductor(pos(x), COPPER);
        }
    }

    /** A second path of 20 blocks from the generator at x=0 to the contact at x=11. */
    private void detour(byte tier) {
        for (int z = 1; z <= 5; z++) {
            conductor(BlockPos.asLong(0, 0, z), tier);
            conductor(BlockPos.asLong(11, 0, z), tier);
        }
        for (int x = 1; x <= 10; x++) {
            conductor(BlockPos.asLong(x, 0, 5), tier);
        }
    }
}
