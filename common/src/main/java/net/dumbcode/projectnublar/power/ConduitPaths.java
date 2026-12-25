package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.booleans.BooleanList;
import it.unimi.dsi.fastutil.bytes.ByteList;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntMaps;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongMaps;
import it.unimi.dsi.fastutil.longs.LongHeapPriorityQueue;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongPriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Least loss from a selected line start to each endpoint, using only packed positions. */
final class ConduitPaths {
    static final byte GENERATOR = 0;
    static final byte COPPER = 1;
    static final byte GOLD = 2;
    static final byte GENERATOR_CELL = 3;

    private static final Direction[] directions = Direction.values();
    private static final int UNREACHED = Integer.MAX_VALUE;
    private static final int MAX_CAP = 9000;

    private ConduitPaths() {
        throw new AssertionError("No instances");
    }

    /** The bit for a link from a conductor toward this side. */
    static int bit(Direction side) {
        return 1 << side.get3DDataValue();
    }

    /** How a loaded source can contribute to line pricing. */
    enum Start {
        NONE,
        AVAILABLE,
        KEPT_TRIP
    }

    /**
     * Returns the line start for a source that keeps no trip. Only the first sums and a restart can
     * count a fuelled source before its buffer has energy to offer.
     */
    static Start startFor(boolean restart, boolean supplies, int offerFe) {
        return (restart && supplies) || offerFe > 0 ? Start.AVAILABLE : Start.NONE;
    }

    /**
     * Selects all available sources or, when there are none, all sources with a kept trip. Returns
     * true if the previous paths need to be priced again.
     */
    static boolean selectStarts(Start[] candidates, BooleanList starts) {
        Start selected = Start.KEPT_TRIP;
        for (Start candidate : candidates) {
            if (candidate == Start.AVAILABLE) {
                selected = Start.AVAILABLE;
                break;
            }
        }
        boolean changed = false;
        for (int i = 0; i < candidates.length; i++) {
            boolean start = candidates[i] == selected;
            changed |= starts.set(i, start) != start;
        }
        return changed;
    }

    /**
     * Losses in ten-thousandths. Even an out-of-range cap must leave a positive delivered fraction.
     *
     * @param copper loss per copper block
     * @param gold loss per gold block
     * @param cap maximum loss per line
     */
    record Rates(int copper, int gold, int cap) {
        Rates {
            cap = Math.clamp(cap, 0, MAX_CAP);
        }

        private int step(byte tier) {
            return switch (tier) {
                case GENERATOR, GENERATOR_CELL -> 0;
                case COPPER -> copper;
                case GOLD -> gold;
                default -> throw new IllegalArgumentException("Unknown conductor tier " + tier);
            };
        }
    }

    /**
     * Replaces the loss of every endpoint in {@code losses}. Tiers and links follow conductor
     * order, start flags follow source order, and each contact maps a cell to its endpoint.
     */
    static void compute(
            LongList conductors,
            ByteList tiers,
            ByteList links,
            LongList sources,
            BooleanList starts,
            Long2LongMap contacts,
            Rates rates,
            Long2IntMap losses) {
        if (losses.isEmpty()) {
            return;
        }
        if (!starts.contains(true)
                || rates.cap() == 0
                || (rates.copper() == 0 && rates.gold() == 0)) {
            for (Long2IntMap.Entry endpoint : Long2IntMaps.fastIterable(losses)) {
                endpoint.setValue(0);
            }
            return;
        }

        // One map holds both the cost to enter an unseen block (negative, including a free
        // step encoded as ~0) and its best total cost once reached (nonnegative).
        Long2IntMap costs = new Long2IntOpenHashMap(conductors.size());
        costs.defaultReturnValue(UNREACHED);
        Long2ByteMap sides = new Long2ByteOpenHashMap(conductors.size());
        for (int i = 0; i < conductors.size(); i++) {
            long pos = conductors.getLong(i);
            costs.put(pos, ~rates.step(tiers.getByte(i)));
            sides.put(pos, links.getByte(i));
        }
        LongPriorityQueue queue =
                new LongHeapPriorityQueue(
                        (left, right) -> Integer.compare(costs.get(left), costs.get(right)));
        for (int i = 0; i < sources.size(); i++) {
            if (starts.getBoolean(i)) {
                long start = sources.getLong(i);
                costs.put(start, 0);
                queue.enqueue(start);
            }
        }
        spread(costs, sides, queue, rates.cap());
        assignLosses(costs, sides, contacts, losses);
    }

    private static void spread(
            Long2IntMap costs, Long2ByteMap sides, LongPriorityQueue queue, int cap) {
        while (!queue.isEmpty()) {
            long pos = queue.dequeueLong();
            int cost = costs.get(pos);
            byte links = sides.get(pos);
            for (Direction side : directions) {
                if ((links & bit(side)) == 0) {
                    continue;
                }
                long next = BlockPos.offset(pos, side);
                int step = costs.get(next);
                if (step < 0) {
                    // Every route into this block pays the same step. Its first neighbour out
                    // of the heap is the cheapest, so no later visit can lower its priority.
                    costs.put(next, Math.min(cap, cost + ~step));
                    queue.enqueue(next);
                }
            }
        }
    }

    private static void assignLosses(
            Long2IntMap costs, Long2ByteMap sides, Long2LongMap contacts, Long2IntMap losses) {
        for (Long2IntMap.Entry endpoint : Long2IntMaps.fastIterable(losses)) {
            endpoint.setValue(UNREACHED);
        }
        for (Long2LongMap.Entry contact : Long2LongMaps.fastIterable(contacts)) {
            long endpoint = contact.getLongValue();
            // The live loss map also defines the network's endpoint membership.
            if (!losses.containsKey(endpoint)) {
                continue;
            }
            int best = losses.get(endpoint);
            for (Direction side : directions) {
                long conductor = BlockPos.offset(contact.getLongKey(), side);
                if ((sides.get(conductor) & bit(side.getOpposite())) == 0) {
                    continue;
                }
                int cost = costs.get(conductor);
                if (cost >= 0) {
                    best = Math.min(best, cost);
                }
            }
            losses.put(endpoint, best);
        }
        for (Long2IntMap.Entry endpoint : Long2IntMaps.fastIterable(losses)) {
            if (endpoint.getIntValue() == UNREACHED) {
                endpoint.setValue(0);
            }
        }
    }
}
