package net.dumbcode.projectnublar.entity.dinosaur.animation;

import net.dumbcode.projectnublar.api.animation.IdleHabits;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Predicate;

/**
 * Which animation each action state plays (fix P10). Pure: names only, no GeckoLib or Minecraft.
 * <p>
 * Animation files name their animations differently, so each state has an ordered list of candidate names. A state
 * plays the first candidate that the file of the animal's model has, or (for variants: attack, eat, drink, idle) a
 * random one of the candidates it has. A state with no candidate in the file plays its {@link #resolve fallback}:
 * run falls back to walk; rest to the lie-down clip, held on its last frame; eat, drink and get up fall back to the
 * idle choice, so the model does not freeze in its base pose. Dead has no fallback: a corpse plays nothing rather than
 * idles (controller ruling). A get-up fallback, and every idle while the herd travels or the animal floats, plays the
 * main idle only ({@link #mainIdleOnly}, P13b). A model with no main idle stands still in its place
 * ({@link #pickIdle}): no other idle ever replaces it.
 * {@code DinoAnimationAvailability} answers "does the file of this model have this name" and caches the
 * result per model file and state; {@code DinoAnimator} plays the result.
 */
public enum AnimationChoice {
    WALK(Loop.LOOP, "move.walk"),
    /** The walk on two legs of an animal that else walks on four: the Parasaurolophus ({@link TwoLegs}). */
    WALK_UPRIGHT(Loop.LOOP, "move.walk_upright"),
    /** {@code "Sprint "} with a trailing space is how {@code triceratops.animation.json} names its run. */
    RUN(Loop.LOOP, "run", "Sprint", "Sprint "),
    ATTACK(Loop.LOOP, DinoAnimator.REACTION_TRANSITION_TICKS, "attack1", "attack2", "Attack2"),
    /** Plays once and holds (P12a): the state outlasts the animation by a tick or two, and a loop restarted it. */
    FLINCH(Loop.HOLD, DinoAnimator.REACTION_TRANSITION_TICKS, "flinch"),
    /** The roar state ({@code ThreatDisplay}). */
    ROAR(Loop.LOOP, "roar", "calling", "call"),
    /** One-shot: the herd leader calls before a roaming journey. */
    CALL(Loop.HOLD, "calling", "call"),
    /** One-shot: the herd leader keeps watch while the herd grazes. */
    SENTRY(Loop.HOLD, "sentry"),
    /** One-shot: a threat came close. */
    STARTLED(Loop.HOLD, "startled"),
    /**
     * Standing idle. The first name is the main idle ({@link #MAIN_IDLE}), in which the animal is
     * calm; the others are acts, which it does now and then ({@link IdleRhythm}). The model's
     * always-on sway ({@code IdleSway}) shows the breathing motion in every idle (P12a). An act is
     * picked with {@link #pickIdle}, not with {@link #pick}.
     */
    IDLE(Loop.FILE, "misc.idle", "idle2", "sniffair", "sniffground", "lookleft", "lookright", "lookaround",
            "shakehead", "headshake", "head_shake", "shakebody", "scratch",
            "scratch_2", "sneeze", "yawn", "sniffair_2", "curious", "snort", "head_tilt", "peek_left", "peek_right",
            "claw_tap", AnimationChoice.RISE),
    /** Sitting down. The file's own loop type: some species hold the last frame, some loop. */
    SIT(Loop.FILE, DinoAnimator.FAR_TRANSITION_TICKS, "rest"),
    REST(Loop.LOOP, DinoAnimator.FAR_TRANSITION_TICKS, "restidle"),
    SWIM(Loop.LOOP, "swim"),
    /** The last one only comes for food that hangs high ({@code ActionClips}), and never by chance. */
    EAT(Loop.LOOP, DinoAnimator.FAR_TRANSITION_TICKS, "eat1", "eat2", AnimationChoice.EAT_HIGH),
    DRINK(Loop.LOOP, DinoAnimator.FAR_TRANSITION_TICKS, "drink", "drink2", "Drinking2"),
    GET_UP(Loop.FILE, DinoAnimator.FAR_TRANSITION_TICKS, "getup"),
    DEAD(Loop.HOLD, "dead");

    /** How a state's animation repeats. */
    public enum Loop {
        /** Loops while the state lasts. */
        LOOP,
        /** The loop type written in the animation file. */
        FILE,
        /** Plays once and holds its last frame until the state ends. */
        HOLD
    }

    /** Animation length answer: the species' file is loaded and has none of the candidates. */
    public static final int LENGTH_NOT_DEFINED = -1;
    /** Animation length answer: the file is not loaded (a dedicated server, or before the first resource load). */
    public static final int LENGTH_UNKNOWN = 0;
    /** Animation file lengths are in seconds; the game counts ticks. */
    public static final int TICKS_PER_SECOND = 20;
    /** A length this close above a whole tick is that tick: GeckoLib reads 1.2 seconds as 1.20000005. */
    private static final double TICK_ROUNDING = 1.0E-3;
    /** Flinch length when the file cannot be read: the Gallimimus flinch, 1.21 s. */
    public static final int FLINCH_FALLBACK_TICKS = 25;
    /** The candidate index of the main idle ({@code misc.idle}) of {@link #IDLE}. */
    public static final int MAIN_IDLE = 0;
    /** In place of the index of an act of {@link #IDLE}: none. */
    public static final int NO_ACT = -1;
    /** The act of an animal that goes up on two legs to look around: how it rises ({@link TwoLegs}). */
    static final String RISE = "quadruped_to_stand";
    /** The meal of an animal that stands on two legs. */
    static final String EAT_HIGH = "eat_tall";
    /** The act that puts the head on the ground. */
    private static final String GROUND_SNIFF = "sniffground";

    private final Loop loop;
    private final int entryTicks;
    private final String[] names;

    AnimationChoice(Loop loop, String... names) {
        this(loop, DinoAnimator.MAIN_TRANSITION_TICKS, names);
    }

    AnimationChoice(Loop loop, int entryTicks, String... names) {
        this.loop = loop;
        this.entryTicks = entryTicks;
        this.names = names;
    }

    public Loop loop() {
        return this.loop;
    }

    /**
     * Returns the blend into the clip of this state, in ticks. GeckoLib plays it before the first
     * frame of the clip, so an act lasts this and its clip. The server counts with it, and the
     * client blends with it.
     */
    public int entryTicks() {
        return this.entryTicks;
    }

    /**
     * Returns the blend into one clip of this state, in ticks. It is the one of the state, but
     * longer for an idle that puts the head on the ground: that pose is as far from a stand as the
     * one of a drink.
     */
    public int entryTicks(int candidate) {
        return this.names[candidate].equals(GROUND_SNIFF)
                ? DinoAnimator.FAR_TRANSITION_TICKS
                : this.entryTicks;
    }

    /**
     * Returns the blend from the clip of one state into the clip of another, in ticks: the longer
     * of their two entries ({@link #entryTicks}). So a head that takes 10 ticks down to the water
     * takes 10 ticks up again.
     * <p>
     * A hit, a bite, a fright and a death have their own entry after every state. The first two
     * must not lag. The server gives the last two a time that knows nothing of the state before
     * them, so a longer blend would cut the end of the clip.
     *
     * @param from the state whose clip played last, or null when none did
     * @param to   the state whose clip starts
     */
    public static int blendTicks(@Nullable AnimationChoice from, AnimationChoice to) {
        return blendTicks(from == null ? 0 : from.entryTicks, to, 0);
    }

    /**
     * Returns the same for a clip that can cut a blend. The pose on screen is then on its way
     * between two states before this one, so the new blend is no shorter than the one it cuts.
     *
     * @param fromTicks the entry of the clip that played last ({@link #entryTicks(int)}), or 0 when
     *     none did
     * @param cutTicks the length of the blend that the clip cuts, or 0 when none runs
     */
    static int blendTicks(int fromTicks, AnimationChoice to, int cutTicks) {
        boolean hasItsOwn = to == FLINCH || to == ATTACK || to == STARTLED || to == DEAD;
        return hasItsOwn
                ? to.entryTicks
                : Math.max(Math.max(fromTicks, to.entryTicks), cutTicks);
    }

    /** Number of candidate names. */
    public int size() {
        return this.names.length;
    }

    public String name(int index) {
        return this.names[index];
    }

    /** The candidate indices the species has, in candidate order. Allocates: callers cache the result. */
    public int[] availableIndices(Predicate<String> has) {
        int[] found = new int[this.names.length];
        int count = 0;
        for (int i = 0; i < this.names.length; i++) {
            if (has.test(this.names[i])) {
                found[count++] = i;
            }
        }
        int[] result = new int[count];
        System.arraycopy(found, 0, result, 0, count);
        return result;
    }

    /**
     * A random pick from the available candidates, each as often as the others.
     *
     * @param available candidate indices from {@link #availableIndices}
     * @param roll      a random number in [0, 1)
     * @return a candidate index from {@code available}, or -1 when it is empty
     */
    public int pick(int[] available, double roll) {
        return available.length == 0 ? -1 : available[(int) (roll * available.length)];
    }

    /**
     * Returns the candidate for food that hangs high, or else a random one of the others.
     *
     * @param available the candidate indices of {@link #EAT} from {@link #availableIndices}
     * @param isHigh    whether the animal has to stand up on two legs for its food
     * @param roll      a random number in [0, 1)
     * @return a candidate index from {@code available}, or -1 when none fits
     */
    public static int pickMeal(int[] available, boolean isHigh, double roll) {
        int high = EAT.names.length - 1;
        boolean hasHigh = available.length > 0 && available[available.length - 1] == high;
        if (hasHigh && isHigh) {
            return high;
        }
        int others = hasHigh ? available.length - 1 : available.length;
        return others == 0 ? -1 : available[(int) (roll * others)];
    }

    /** Whether a file with these candidates of {@link #IDLE} has the main idle. */
    public static boolean hasMainIdle(int[] availableIdles) {
        return availableIdles.length > 0 && availableIdles[0] == MAIN_IDLE;
    }

    /**
     * Returns the next act of a standing animal: a random idle that is not the main one, by the
     * weights of its species. The two acts before it do not come again while a third one is free,
     * and the last one does not while another one is. An act of the weight 0 never comes.
     *
     * @param availableIdles the candidate indices of {@link #IDLE} from {@link #availableIndices}
     * @param habits         the weights of the species
     * @param lastAct        the last act, or {@link #NO_ACT}
     * @param actBeforeLast  the one before it, or {@link #NO_ACT}
     * @param roll           a random number in [0, 1)
     * @return an index from {@code availableIdles}, or {@link #NO_ACT} when no act can come
     */
    public static int pickIdle(int[] availableIdles, IdleHabits habits, int lastAct,
            int actBeforeLast, double roll) {
        int act = pickAct(availableIdles, habits, lastAct, actBeforeLast, roll);
        if (act == NO_ACT) {
            act = pickAct(availableIdles, habits, lastAct, lastAct, roll);
        }
        return act == NO_ACT ? pickAct(availableIdles, habits, NO_ACT, NO_ACT, roll) : act;
    }

    /**
     * A pick by weight without the main idle and without two acts, or {@link #NO_ACT} when none is
     * left.
     */
    private static int pickAct(int[] availableIdles, IdleHabits habits, int leftOut,
            int alsoLeftOut, double roll) {
        int total = 0;
        for (int act : availableIdles) {
            total += actWeight(act, habits, leftOut, alsoLeftOut);
        }
        double target = roll * total;
        for (int act : availableIdles) {
            target -= actWeight(act, habits, leftOut, alsoLeftOut);
            if (target < 0D) {
                return act;
            }
        }
        return NO_ACT;
    }

    private static int actWeight(int idle, IdleHabits habits, int leftOut, int alsoLeftOut) {
        boolean isFree = idle != MAIN_IDLE && idle != leftOut && idle != alsoLeftOut;
        return isFree ? habits.weightOf(IDLE.names[idle]) : 0;
    }

    /**
     * The state to play: {@code choice} when the file has one of its candidates, otherwise its fallback
     * (run: walk; rest: the lie-down clip; eat, drink, get up: idle), or {@code null} (the controller stops; dead
     * included).
     */
    public static AnimationChoice resolve(AnimationChoice choice, boolean anyAvailable) {
        if (anyAvailable) {
            return choice;
        }
        return switch (choice) {
            case RUN -> WALK;
            case REST -> SIT;
            case EAT, DRINK, GET_UP -> IDLE;
            default -> null;
        };
    }

    /**
     * The length in ticks (rounded up) of the first candidate the species has.
     *
     * @param secondsByName the species' animations: name to {@code animation_length} in seconds, NaN when a name
     *                      has no length
     * @return the ticks, {@link #LENGTH_NOT_DEFINED} when the species has no candidate, or {@link #LENGTH_UNKNOWN}
     *         when the first one it has has no length
     */
    public int lengthTicks(Map<String, Double> secondsByName) {
        for (String name : this.names) {
            Double seconds = secondsByName.get(name);
            if (seconds != null) {
                return ticks(seconds);
            }
        }
        return LENGTH_NOT_DEFINED;
    }

    /**
     * The length in ticks (rounded up) of one candidate (P12a: the idle pick's own cycle).
     *
     * @param secondsByName as in {@link #lengthTicks(Map)}
     * @return the ticks, {@link #LENGTH_NOT_DEFINED} when the species does not have it, or {@link #LENGTH_UNKNOWN}
     *         when it has no length
     */
    public int lengthTicks(Map<String, Double> secondsByName, int candidate) {
        Double seconds = secondsByName.get(this.names[candidate]);
        return seconds == null ? LENGTH_NOT_DEFINED : ticks(seconds);
    }

    /**
     * The length in ticks (rounded up) of a clip, or {@link #LENGTH_UNKNOWN} for one with no length: NaN, or
     * {@code Double.MAX_VALUE}, which GeckoLib gives a clip that has neither a length nor a keyframe.
     */
    public static int ticks(double seconds) {
        boolean isKnown = seconds > 0D && seconds < Double.MAX_VALUE;
        return isKnown ? (int) Math.ceil(seconds * TICKS_PER_SECOND - TICK_ROUNDING) : LENGTH_UNKNOWN;
    }

    /**
     * How long the flinch state lasts, in ticks. A positive species value is kept (it was set on purpose);
     * otherwise the flinch animation's length, the fallback when the file cannot be read, or 0 when the species
     * has no flinch animation (as before).
     *
     * @param configured the species' {@code flinchAnimLength}
     * @param known      {@link #lengthTicks} for {@link #FLINCH}, or {@link #LENGTH_UNKNOWN}
     */
    public static int flinchTicks(int configured, int known) {
        if (configured > 0) {
            return configured;
        }
        if (known == LENGTH_UNKNOWN) {
            return FLINCH_FALLBACK_TICKS;
        }
        return Math.max(known, 0);
    }

    /**
     * Whether an idle plays only the main idle ({@link #MAIN_IDLE}, {@code misc.idle}; a model without it stands
     * still) with the always-on sway, and no variants (P13b): while the animal's herd travels, the journey's pauses included
     * (ruling 3b), and for a get-up that falls back to the idle because the species has no get-up animation
     * (ruling 3c: the Gallimimus). A look left or right then does not start each time the herd stops or an animal
     * gets up. Also while the animal floats in deep water: the variants are made for land, and one that sniffs the
     * ground puts its eyes under water.
     *
     * @param state       the state the idle plays for: {@link #IDLE} for a standing idle, or the state that fell
     *                    back to the idle ({@link #resolve})
     * @param herdTravels the server's synced flag: the animal's herd is in TRAVEL
     * @param floats      the server's synced flag: the animal is in deep water, whether it moves or not
     */
    public static boolean mainIdleOnly(AnimationChoice state, boolean herdTravels, boolean floats) {
        return herdTravels || floats || state == GET_UP;
    }
}
