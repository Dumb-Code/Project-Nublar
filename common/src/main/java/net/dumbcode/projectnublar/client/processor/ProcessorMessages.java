package net.dumbcode.projectnublar.client.processor;

/** Changes to the visible message as synchronized Processor readings arrive. */
final class ProcessorMessages {
    enum Change {
        NONE,
        WATER,
        TUBE
    }

    private final double slideInSeconds;
    private final double lifeSeconds;
    private int previousWaterMb = -1;
    private int settlements;
    private long waterGainMb;
    private double startedAtSeconds;
    private Change shown = Change.NONE;

    ProcessorMessages(double slideInSeconds, double lifeSeconds) {
        this.slideInSeconds = slideInSeconds;
        this.lifeSeconds = lifeSeconds;
    }

    /**
     * Lets the next reading give no message when the count of {@code ProcessorMenu.settlements}
     * changed: a tube or water that came while the Processor was away is no news.
     */
    void settled(int count) {
        if (count != this.settlements) {
            this.settlements = count;
            this.previousWaterMb = -1;
        }
    }

    Change read(int waterMb, int capacityMb, boolean tubeAdded, double now) {
        if (capacityMb <= 0) {
            this.previousWaterMb = -1;
            this.shown = Change.NONE;
            return Change.NONE;
        }
        int previous = this.previousWaterMb;
        this.previousWaterMb = waterMb;
        if (previous < 0) {
            return Change.NONE;
        }
        if (tubeAdded) {
            this.shown = Change.TUBE;
            this.startedAtSeconds = now;
            return Change.TUBE;
        }
        if (waterMb <= previous) {
            return Change.NONE;
        }
        boolean visible = now - this.startedAtSeconds < this.lifeSeconds;
        if (visible && this.shown == Change.TUBE) {
            return Change.NONE;
        }
        int rise = waterMb - previous;
        if (visible && this.shown == Change.WATER) {
            this.waterGainMb += rise;
            this.startedAtSeconds = Math.max(this.startedAtSeconds, now - this.slideInSeconds);
        } else {
            this.waterGainMb = rise;
            this.startedAtSeconds = now;
        }
        this.shown = Change.WATER;
        return Change.WATER;
    }

    boolean hasReadings() {
        return this.previousWaterMb >= 0;
    }

    long waterGainMb() {
        return this.waterGainMb;
    }

    double startedAtSeconds() {
        return this.startedAtSeconds;
    }
}
