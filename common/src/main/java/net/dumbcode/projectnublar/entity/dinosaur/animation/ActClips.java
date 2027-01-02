package net.dumbcode.projectnublar.entity.dinosaur.animation;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

/**
 * Which small acts the model that an animal draws can play, and how long each one lasts, for the
 * server. The clips and their lengths come from {@link DinoAnimationLengths}; an act of a file that
 * cannot be read never starts.
 *
 * <p>Two acts have a stand-in for a model with no clip of their own. A shake of the body is then
 * the head shake. A look around is the look to the left and then the look to the right, as one act.
 *
 * <p>Thread-safe. After the first question about a model nothing here makes an object.
 */
public final class ActClips {
    private static final Map<Identifier, ActClips> MODELS = new ConcurrentHashMap<>();

    private static final AnimationChoice IDLE = AnimationChoice.IDLE;

    /** The acts with a clip of their own; unmodifiable. */
    private final Set<Act> playable;

    private final Map<Act, Clips> acts;

    /** The ticks of each candidate of {@link AnimationChoice#IDLE} that is an act of the model. */
    private final int[] candidateTicks = new int[IDLE.size()];

    /**
     * The clips of one act of one model.
     *
     * @param candidates the indices in {@link AnimationChoice#IDLE}, of which one plays
     * @param ticks how long the act lasts at the most
     */
    private record Clips(int[] candidates, int ticks) {
        static final Clips NONE = new Clips(new int[0], 0);
    }

    private ActClips(Identifier model) {
        Set<Act> own = EnumSet.noneOf(Act.class);
        this.acts = new EnumMap<>(Act.class);
        for (Act act : Act.values()) {
            Clips clips = this.read(model, act);
            this.acts.put(act, clips);
            if (clips.ticks > 0) {
                own.add(act);
            }
        }
        this.playable = Collections.unmodifiableSet(own);

        if (!own.contains(Act.SHAKE_BODY)) {
            this.acts.put(Act.SHAKE_BODY, this.acts.get(Act.SHAKE_HEAD));
        }
        if (!own.contains(Act.LOOK_AROUND)
                && own.contains(Act.LOOK_LEFT)
                && own.contains(Act.LOOK_RIGHT)) {
            Clips left = this.acts.get(Act.LOOK_LEFT);
            Clips right = this.acts.get(Act.LOOK_RIGHT);
            this.acts.put(Act.LOOK_AROUND, new Clips(left.candidates, left.ticks + right.ticks));
        }
    }

    /** Returns the clips of an act that the model has, and notes the ticks of each one. */
    private Clips read(Identifier model, Act act) {
        int longest = 0;
        for (int candidate : candidatesOf(act)) {
            int ticks =
                    act == Act.TWO_LEGS
                            ? twoLegsTicks(model)
                            : clipTicks(model, IDLE.name(candidate));
            if (ticks > 0) {
                this.candidateTicks[candidate] = IDLE.entryTicks(candidate) + ticks;
                longest = Math.max(longest, this.candidateTicks[candidate]);
            }
        }
        int[] found =
                IntStream.of(candidatesOf(act))
                        .filter(candidate -> this.candidateTicks[candidate] > 0)
                        .toArray();
        return longest == 0 ? Clips.NONE : new Clips(found, longest);
    }

    private static int[] candidatesOf(Act act) {
        List<String> names = act.clips();
        return IDLE.availableIndices(names::contains);
    }

    /**
     * One whole cycle of a clip, at least {@link ModelClips#LEAST_HOLD_TICKS} of one that holds.
     */
    private static int clipTicks(Identifier model, String clip) {
        int ticks = lengthOf(model, clip);
        return ticks > 0 && DinoAnimationLengths.holdsLastFrame(model, clip)
                ? Math.max(ticks, ModelClips.LEAST_HOLD_TICKS)
                : ticks;
    }

    /**
     * Up, the look around and down ({@link TwoLegs}), or 0 when one of the three clips is not
     * there.
     */
    private static int twoLegsTicks(Identifier model) {
        int rise = lengthOf(model, AnimationChoice.RISE);
        int drop = lengthOf(model, TwoLegs.DROP_CLIP);
        boolean canLook = DinoAnimationLengths.hasBones(model, TwoLegs.LOOK_CLIP);
        return rise > 0 && drop > 0 && canLook ? TwoLegs.actTicks(rise, drop) : 0;
    }

    /** The ticks of a clip that moves a bone, or 0 for no such clip and for one with no length. */
    private static int lengthOf(Identifier model, String clip) {
        return DinoAnimationLengths.hasBones(model, clip)
                ? AnimationChoice.ticks(DinoAnimationLengths.clipSeconds(model, clip))
                : 0;
    }

    private static ActClips of(Identifier model) {
        ActClips known = MODELS.get(model);
        return known == null ? MODELS.computeIfAbsent(model, ActClips::new) : known;
    }

    /**
     * Returns the acts for which a model has a clip of its own.
     *
     * @return an unmodifiable set; empty when the file of the model cannot be read
     */
    public static Set<Act> playable(Identifier model) {
        return of(model).playable;
    }

    /**
     * Picks the clip of an act: one of those that the model has, each as often as the others. For a
     * stand-in this is the head shake, or the look to the left with which a look around begins.
     *
     * @param notThisOne the clip that played last, which does not come again while the model has
     *     another one for the act; or {@link AnimationChoice#NO_ACT}
     * @return its index in {@link AnimationChoice#IDLE}, or {@link AnimationChoice#NO_ACT} when the
     *     model cannot play the act
     */
    public static int candidate(Identifier model, Act act, RandomSource random, int notThisOne) {
        int[] candidates = of(model).acts.get(act).candidates;
        if (candidates.length <= 1) {
            return candidates.length == 0 ? AnimationChoice.NO_ACT : candidates[0];
        }
        int picked = random.nextInt(candidates.length);
        if (candidates[picked] != notThisOne) {
            return candidates[picked];
        }
        int step = 1 + random.nextInt(candidates.length - 1);
        return candidates[(picked + step) % candidates.length];
    }

    /**
     * Returns how long one clip of an act plays, with the blend into it, in ticks.
     *
     * @param candidate its index in {@link AnimationChoice#IDLE}
     * @return the ticks, or 0 when the model cannot play it as an act
     */
    public static int ticks(Identifier model, int candidate) {
        return of(model).candidateTicks[candidate];
    }

    /**
     * Returns how long an act lasts at the most, with its blends, in ticks: that of the longest of
     * its clips, or of its stand-in.
     *
     * @return the ticks, or 0 when the model cannot play the act at all
     */
    public static int ticks(Identifier model, Act act) {
        return of(model).acts.get(act).ticks;
    }
}
