package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.jetbrains.annotations.Nullable;

/**
 * The steps of an animal's bones from tick to tick, with every tick in it. GameTest thread only.
 */
final class ClipSteps {
    private static final double SAME_AGE = 0.01;

    /** A bone that turns less than this in a tick makes no jump that a person sees. */
    private static final double LEAST_TURN_DEGREES = 1;

    /** The same for a move, in units. */
    private static final double LEAST_MOVE_UNITS = 0.25;

    /** A bone that stands still in the clips counts as if it made these small steps there. */
    private static final double STILL_TURN_DEGREES = 0.1;

    private static final double STILL_MOVE_UNITS = 0.025;
    private static final int MOST_BONES = 5;

    private final Predicate<String> isWanted;
    private final List<Entry> entries = new ArrayList<>();
    private @Nullable BonePose before;

    /**
     * Makes an empty row.
     *
     * @param isWanted the bones that count, by their name
     */
    ClipSteps(Predicate<String> isWanted) {
        this.isWanted = isWanted;
    }

    /**
     * Adds the pose of a tick.
     *
     * @throws IllegalStateException when it is not one tick after the pose before it: a step over
     *     two ticks would hide a jump in one of them
     */
    void add(int tick, BonePose pose) {
        BonePose last = this.before;
        this.before = pose;
        if (last == null) {
            return;
        }
        double ticks = pose.age() - last.age();
        require(Math.abs(ticks - 1) < SAME_AGE, "Two poses are " + ticks + " ticks apart");
        this.entries.add(
                new Entry(tick, pose.turns(last, this.isWanted), pose.moves(last, this.isWanted)));
    }

    /** Returns whether a bone turns or moves in one of these ticks. */
    boolean isMoving(IntPredicate ticks) {
        return largest(Entry::turns, ticks).values().stream().anyMatch(peak -> peak.amount() > 0)
                || largest(Entry::moves, ticks).values().stream()
                        .anyMatch(peak -> peak.amount() > 0);
    }

    /**
     * Compares each bone at a change with its own largest step inside the clips, and returns the
     * worst bones as one line for the log.
     *
     * @param change the ticks of the change
     * @param clips the ticks inside the clips before and after it
     */
    String compare(IntPredicate change, IntPredicate clips) {
        return "turns in one tick: "
                + worst(
                        largest(Entry::turns, change),
                        largest(Entry::turns, clips),
                        LEAST_TURN_DEGREES,
                        STILL_TURN_DEGREES,
                        "degrees")
                + "; moves in one tick: "
                + worst(
                        largest(Entry::moves, change),
                        largest(Entry::moves, clips),
                        LEAST_MOVE_UNITS,
                        STILL_MOVE_UNITS,
                        "units");
    }

    private static String worst(
            Map<String, Peak> change,
            Map<String, Peak> clips,
            double least,
            double still,
            String unit) {
        List<Ratio> ratios = new ArrayList<>();
        change.forEach((bone, peak) -> {
            if (peak.amount() >= least) {
                Peak own = clips.get(bone);
                double usual = own == null ? 0 : own.amount();
                ratios.add(new Ratio(bone, peak, usual, peak.amount() / Math.max(usual, still)));
            }
        });
        if (ratios.isEmpty()) {
            return "no bone goes " + least + " " + unit + " or more";
        }
        ratios.sort(Comparator.comparingDouble(Ratio::times).reversed());
        return "worst ratio "
                + ratios.stream()
                        .limit(MOST_BONES)
                        .map(ratio -> ratio.text(unit))
                        .collect(Collectors.joining(", then "));
    }

    private Map<String, Peak> largest(
            Function<Entry, Map<String, Double>> steps, IntPredicate ticks) {
        Map<String, Peak> largest = new HashMap<>();
        for (Entry entry : this.entries) {
            if (ticks.test(entry.tick())) {
                steps.apply(entry)
                        .forEach((bone, amount) ->
                                largest.merge(
                                        bone,
                                        new Peak(entry.tick(), amount),
                                        (a, b) -> b.amount() > a.amount() ? b : a));
            }
        }
        return largest;
    }

    /**
     * The steps of every bone into one tick.
     *
     * @param tick the tick
     * @param turns degrees by the bone's name
     * @param moves units by the bone's name
     */
    private record Entry(int tick, Map<String, Double> turns, Map<String, Double> moves) {}

    /**
     * The largest step of a bone.
     *
     * @param tick the tick into which it goes
     * @param amount degrees or units
     */
    private record Peak(int tick, double amount) {}

    /**
     * A bone at a change against itself inside the clips.
     *
     * @param bone the bone's name
     * @param peak its largest step at the change
     * @param usual its largest step inside the clips
     * @param times how many times as large the first is
     */
    private record Ratio(String bone, Peak peak, double usual, double times) {
        String text(String unit) {
            return "%.2f (%s: %.2f %s into tick %d, %.2f in the clips)"
                    .formatted(
                            this.times,
                            this.bone,
                            this.peak.amount(),
                            unit,
                            this.peak.tick(),
                            this.usual);
        }
    }
}
