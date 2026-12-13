package net.dumbcode.projectnublar.power.rule;

import java.util.Arrays;
import java.util.Objects;

/**
 * A network's reusable split with one line per endpoint. Consumer and storage indexes follow the
 * same endpoint order. Each index is one or the other, even when an endpoint changes type.
 *
 * <p>Set the receivers before each split. Game-thread only. Allocates nothing after construction.
 */
public final class LineLossSplit {
    private final PowerSplit split;
    private final int[] losses;
    private final int[] targets;
    private final int[] singles;
    private boolean useSingles;
    private boolean unpayable;
    private int passes;

    /**
     * Makes a split for a fixed number of endpoints.
     *
     * @throws IllegalArgumentException if the count is negative
     */
    public LineLossSplit(int count) {
        this.split = new PowerSplit(count, count);
        this.losses = new int[count];
        this.targets = new int[count];
        this.singles = new int[count];
    }

    /**
     * Sets a consumer's rated draw and free room in FE and its loss in ten-thousandths.
     *
     * @throws IndexOutOfBoundsException if the index is outside the endpoints
     * @throws IllegalArgumentException for a negative draw or room or a loss outside 0 to 9000
     */
    public void setConsumer(int index, int draw, int room, int loss) {
        ConduitLoss.checkLoss(loss);
        this.split.setConsumer(index, draw, room);
        this.split.setOther(index, 0);
        this.losses[index] = loss;
        // Another network may already have filled this running consumer before the last FE.
        this.targets[index] = room;
    }

    /**
     * Sets a storage block's free room in FE and its loss in ten-thousandths.
     *
     * @throws IndexOutOfBoundsException if the index is outside the endpoints
     * @throws IllegalArgumentException for negative room or a loss outside 0 to 9000
     */
    public void setOther(int index, int room, int loss) {
        ConduitLoss.checkLoss(loss);
        this.split.setOther(index, room);
        this.split.setConsumer(index, 0, 0);
        this.losses[index] = loss;
        this.targets[index] = room;
    }

    /**
     * Splits an offer in whole FE. Keeps the largest payable split in the usual priority order.
     * Only when the first FE is too expensive does a cheaper line take precedence.
     *
     * @throws IllegalArgumentException if the offer is negative
     */
    public void split(long offerFe) {
        this.passes = 0;
        this.unpayable = false;
        this.useSingles = false;
        if (canPay(offerFe, offerFe)) {
            return;
        }

        // Low is payable, high is not. No receiver's share decreases as the offer rises.
        long low = 0;
        long high = offerFe;
        while (high - low > 1) {
            long middle = low + (high - low) / 2;
            if (canPay(middle, offerFe)) {
                low = middle;
            } else {
                high = middle;
            }
        }
        apply(low);
        if (low == 0) {
            this.useSingles = true;
            this.unpayable = !giveSingles(offerFe);
        }
    }

    private void apply(long amount) {
        this.split.split(amount);
        this.passes++;
    }

    private boolean canPay(long delivery, long offerFe) {
        apply(delivery);
        long total = 0;
        for (int i = 0; i < this.losses.length; i++) {
            total += price(i, amount(i));
        }
        // Rounding the total up is equivalent to comparing hundredths, even for an offer
        // too large to multiply by 100.
        return ConduitLoss.wholeFe(total) <= offerFe;
    }

    // The most expensive first FE costs ten FE, so here at most nine FE can be delivered.
    private boolean giveSingles(long offerFe) {
        Arrays.fill(this.singles, 0);
        long left = offerFe * ConduitLoss.HUNDREDTHS;
        boolean delivered = false;
        while (left >= ConduitLoss.HUNDREDTHS) {
            int best = -1;
            for (int i = 0; i < this.targets.length; i++) {
                if (this.singles[i] < this.targets[i]
                        && (best < 0 || this.losses[i] < this.losses[best])) {
                    best = i;
                }
            }
            if (best < 0) {
                break;
            }
            int given = this.singles[best];
            // Round once per receiver, including when it gets several single FE.
            long extra = price(best, given + 1) - price(best, given);
            if (extra > left) {
                break;
            }
            this.singles[best]++;
            left -= extra;
            delivered = true;
        }
        return delivered;
    }

    /**
     * Returns the endpoint's whole FE from the last split.
     *
     * @throws IndexOutOfBoundsException if the index is outside the endpoints
     */
    public int amount(int index) {
        return this.useSingles
                ? this.singles[index]
                : this.split.consumerAmount(index) + this.split.otherAmount(index);
    }

    /**
     * Returns the price in hundredths of an FE for what the endpoint actually accepted.
     *
     * @throws IndexOutOfBoundsException if the index is outside the endpoints
     * @throws IllegalArgumentException if the delivered amount is negative
     */
    public long price(int index, int deliveredFe) {
        return ConduitLoss.price(
                deliveredFe, this.losses[Objects.checkIndex(index, this.losses.length)]);
    }

    /** Returns true if a positive offer cannot pay for any wanted FE and must be discarded. */
    public boolean isUnpayable() {
        return this.unpayable;
    }

    /** Returns the number of ordinary split passes in the last feed. */
    int passes() {
        return this.passes;
    }
}
