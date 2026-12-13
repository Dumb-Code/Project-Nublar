package net.dumbcode.projectnublar.machine.rule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import org.jetbrains.annotations.Nullable;

/**
 * A reason why a machine does not work. A machine keeps its issues in one {@code int} mask, with
 * bit {@link #bit()} set for each issue; the declaration order is the bit order, 0 to 6. Each
 * machine package lists the bits that its machine raises. There is no {@code NO_BULB}: the
 * Incubator lamp is the base bulb.
 * <p>
 * When several bits are set, the hover box and the status panel show the {@link #top} one. The
 * fault order (D414) is power, then setup, then input, then output:
 * {@code NO_POWER}, {@code SPECIES_MISSING}, {@code NO_FILTER}, {@code NO_INPUT},
 * {@code NO_PLANT_MATTER}, {@code NO_EGG}, {@code OUTPUT_FULL}.
 * <p>
 * A mask bit above 6 belongs to no issue; every method here ignores it.
 */
public enum MachineIssue {
    /** The machine has too little stored energy to work. */
    NO_POWER(0, IssueClass.POWER, 0),
    /** A job waits for a missing input, such as a test tube for a fossil in the Processor. */
    NO_INPUT(1, IssueClass.INPUT, 3),
    /** The output has no room for the result. */
    OUTPUT_FULL(2, IssueClass.OUTPUT, 6),
    /** The filter is missing or spent (Processor); "No filter" (D531). */
    NO_FILTER(3, IssueClass.SETUP, 2),
    /** The Incubator has no plant matter. */
    NO_PLANT_MATTER(4, IssueClass.INPUT, 4),
    /** The Incubator has no egg. */
    NO_EGG(5, IssueClass.INPUT, 5),
    /** The species that the run needs is missing. */
    SPECIES_MISSING(6, IssueClass.SETUP, 1);

    /** The issues by priority, the top one first. */
    private static final MachineIssue[] issuesByPriority = byPriority();

    private final int bit;
    private final IssueClass issueClass;
    private final int priority;
    private final String translationKey;

    MachineIssue(int bit, IssueClass issueClass, int priority) {
        this.bit = bit;
        this.issueClass = issueClass;
        this.priority = priority;
        this.translationKey = "issue." + Constants.MODID + "." + name().toLowerCase(Locale.ROOT);
    }

    /**
     * Returns the index of this issue's bit in the issue mask, 0 to 6. The bit's value in the mask
     * is {@code 1 << bit()}.
     */
    public int bit() {
        return this.bit;
    }

    /** Returns the class of this issue, which places it in the fault order. */
    public IssueClass issueClass() {
        return this.issueClass;
    }

    /**
     * Returns this issue's place in the fault order: 0 for the top issue, {@code NO_POWER}, up to
     * 6 for {@code OUTPUT_FULL}. A lower number wins, as with vanilla goal priorities.
     */
    public int priority() {
        return this.priority;
    }

    /** Returns the language key of this issue's reason, {@code issue.projectnublar.<name>}. */
    public String translationKey() {
        return this.translationKey;
    }

    /**
     * Returns the issue to show when the mask has several bits set: the set issue that comes first
     * in the fault order. Allocates nothing, so a tick or render path may call it.
     *
     * @param mask an issue mask
     * @return the top issue, or {@code null} when no issue bit is set
     */
    public static @Nullable MachineIssue top(int mask) {
        for (MachineIssue issue : issuesByPriority) {
            if ((mask & (1 << issue.bit)) != 0) {
                return issue;
            }
        }
        return null;
    }

    /**
     * Returns every issue that the mask sets, in fault order. It makes a new list, so it is not
     * for tick or render paths; use {@link #top} there.
     *
     * @param mask an issue mask
     * @return the set issues, the top one first; an unmodifiable list, empty when none is set
     */
    public static List<MachineIssue> inOrder(int mask) {
        List<MachineIssue> issues = new ArrayList<>(issuesByPriority.length);
        for (MachineIssue issue : issuesByPriority) {
            if ((mask & (1 << issue.bit)) != 0) {
                issues.add(issue);
            }
        }
        return List.copyOf(issues);
    }

    /**
     * Returns a mask with the bit of each given issue set. A repeated issue sets its bit once. A
     * varargs call can make an array, so a tick path writes {@code 1 << issue.bit()} instead.
     *
     * @param first the first issue
     * @param rest  more issues
     * @return the mask
     * @throws NullPointerException if an issue is null
     */
    public static int maskOf(MachineIssue first, MachineIssue... rest) {
        int mask = 1 << Objects.requireNonNull(first, "first").bit;
        for (MachineIssue issue : rest) {
            mask |= 1 << Objects.requireNonNull(issue, "issue").bit;
        }
        return mask;
    }

    private static MachineIssue[] byPriority() {
        MachineIssue[] issues = values();
        Arrays.sort(issues, Comparator.comparingInt(MachineIssue::priority));
        return issues;
    }

    /**
     * The kind of an issue. The fault order takes the classes in declaration order: power, setup,
     * input, output.
     */
    public enum IssueClass {
        /** The machine has no power. */
        POWER,
        /** The machine is not set up for the run: a filter or a species is missing. */
        SETUP,
        /** An input of the run is missing. */
        INPUT,
        /** The result has nowhere to go. */
        OUTPUT
    }
}
