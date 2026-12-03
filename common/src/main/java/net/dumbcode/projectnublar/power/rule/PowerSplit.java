package net.dumbcode.projectnublar.power.rule;

import java.util.Arrays;
import java.util.Objects;

/**
 * The split of one tick's energy offer between the endpoints of a power network (F1.11 decision 7).
 * The steps, in order:
 *
 * <ol>
 *   <li>each running consumer gets its rated draw;
 *   <li>each other energy block (a fence post, an old machine) gets what its storage accepts;
 *   <li>each consumer's buffer gets the room it has left;
 *   <li>the generators keep the rest.
 * </ol>
 *
 * In each step the energy is shared evenly; what one receiver cannot take goes to the others, and
 * when a share does not divide evenly, the lower indexes get the spare 1 FE units. The amounts
 * never sum to more than the offer, and the offer is used up while a receiver still has room.
 *
 * <p>A network keeps one split for its member counts and sets each receiver's values every tick
 * before {@link #split}; a new member count needs a new split. Game-thread-only and not
 * thread-safe. Allocates nothing after construction.
 */
public final class PowerSplit {

    private final int[] consumerDraws;
    private final int[] consumerRooms;
    private final int[] consumerAmounts;
    private final int[] otherRooms;
    private final int[] otherAmounts;

    /**
     * Creates a split for a fixed number of receivers, each with no draw and no room.
     *
     * @param consumerCount the consumers (machines, the GameTest consumer), at least 0
     * @param otherCount the other energy blocks, at least 0
     * @throws IllegalArgumentException if a count is below 0
     */
    public PowerSplit(int consumerCount, int otherCount) {
        if (consumerCount < 0 || otherCount < 0) {
            throw new IllegalArgumentException(
                    "split of "
                            + consumerCount
                            + " consumers and "
                            + otherCount
                            + " other blocks: a count is below 0");
        }
        this.consumerDraws = new int[consumerCount];
        this.consumerRooms = new int[consumerCount];
        this.consumerAmounts = new int[consumerCount];
        this.otherRooms = new int[otherCount];
        this.otherAmounts = new int[otherCount];
    }

    /**
     * Sets one consumer's values for the next {@link #split}.
     *
     * @param index the consumer, 0 to the consumer count less 1
     * @param ratedDraw its rated draw this tick in FE, at least 0; 0 while it does not run
     * @param bufferRoom the free room in its buffer now in FE, at least 0. The draw share counts
     *     against it, so the buffer step gives at most {@code bufferRoom} less the draw share
     * @throws IndexOutOfBoundsException if {@code index} is outside the consumers
     * @throws IllegalArgumentException if a value is below 0
     */
    public void setConsumer(int index, int ratedDraw, int bufferRoom) {
        Objects.checkIndex(index, this.consumerDraws.length);
        if (ratedDraw < 0 || bufferRoom < 0) {
            throw new IllegalArgumentException(
                    "consumer "
                            + index
                            + ": draw "
                            + ratedDraw
                            + " FE, room "
                            + bufferRoom
                            + " FE: a value is below 0");
        }
        this.consumerDraws[index] = ratedDraw;
        this.consumerRooms[index] = bufferRoom;
    }

    /**
     * Sets one other energy block's room for the next {@link #split}.
     *
     * @param index the block, 0 to the other count less 1
     * @param room what its storage accepts this tick in FE, at least 0
     * @throws IndexOutOfBoundsException if {@code index} is outside the other blocks
     * @throws IllegalArgumentException if {@code room} is below 0
     */
    public void setOther(int index, int room) {
        Objects.checkIndex(index, this.otherRooms.length);
        if (room < 0) {
            throw new IllegalArgumentException(
                    "other block " + index + ": room " + room + " FE is below 0");
        }
        this.otherRooms[index] = room;
    }

    /**
     * Splits {@code offerFe} by the steps of the class note. The amounts of the last split stay
     * readable through {@link #consumerAmount} and {@link #otherAmount} until the next split.
     *
     * @param offerFe the energy that the network's generators offer this tick, at least 0
     * @return the energy left over, which the generators keep
     * @throws IllegalArgumentException if {@code offerFe} is below 0
     */
    public long split(long offerFe) {
        if (offerFe < 0L) {
            throw new IllegalArgumentException("offer " + offerFe + " FE is below 0");
        }
        Arrays.fill(this.consumerAmounts, 0);
        Arrays.fill(this.otherAmounts, 0);
        long left = fillEvenly(offerFe, this.consumerDraws, this.consumerAmounts);
        left = fillEvenly(left, this.otherRooms, this.otherAmounts);
        return fillEvenly(left, this.consumerRooms, this.consumerAmounts);
    }

    /**
     * Returns what one consumer gets from the last split: its draw share plus its buffer share.
     *
     * @param index the consumer
     * @return the amount in FE
     * @throws IndexOutOfBoundsException if {@code index} is outside the consumers
     */
    public int consumerAmount(int index) {
        return this.consumerAmounts[Objects.checkIndex(index, this.consumerAmounts.length)];
    }

    /**
     * Returns what one other energy block gets from the last split.
     *
     * @param index the block
     * @return the amount in FE
     * @throws IndexOutOfBoundsException if {@code index} is outside the other blocks
     */
    public int otherAmount(int index) {
        return this.otherAmounts[Objects.checkIndex(index, this.otherAmounts.length)];
    }

    /**
     * Raises each {@code amounts[i]} toward {@code targets[i]} with even shares of {@code energy},
     * and returns what is left. Each round either fills a receiver or uses the energy up, so it
     * runs at most one round per receiver and one more.
     */
    private static long fillEvenly(long energy, int[] targets, int[] amounts) {
        long left = energy;
        while (left > 0L) {
            int hungry = 0;
            for (int i = 0; i < targets.length; i++) {
                if (amounts[i] < targets[i]) {
                    hungry++;
                }
            }
            if (hungry == 0) {
                break;
            }
            long share = left / hungry;
            if (share == 0L) {
                // Fewer FE than receivers: 1 FE each to the first ones, in index order.
                for (int i = 0; i < targets.length && left > 0L; i++) {
                    if (amounts[i] < targets[i]) {
                        amounts[i]++;
                        left--;
                    }
                }
                break;
            }
            for (int i = 0; i < targets.length; i++) {
                int need = targets[i] - amounts[i];
                if (need > 0) {
                    int given = (int) Math.min(share, need);
                    amounts[i] += given;
                    left -= given;
                }
            }
        }
        return left;
    }

    @Override
    public String toString() {
        return "PowerSplit[consumers="
                + this.consumerDraws.length
                + ", others="
                + this.otherRooms.length
                + "]";
    }
}
