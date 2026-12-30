package net.dumbcode.projectnublar.util;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.minecraft.resources.Identifier;

/**
 * The one clip that a meal or a drink plays, for the server and every client. The server picks it
 * and knows how long it is; the clients play it ({@link Dinosaur#ACTION_VARIANT}).
 *
 * <p>Server, game thread only.
 */
public final class ActionClips {
    private ActionClips() {
        throw new AssertionError("No ActionClips instances");
    }

    /**
     * How long an act lasts. The client plays the blend once and then loops the clip.
     *
     * @param variant the candidate index of the choice that plays, -1 for a model with no clip
     * @param firstTicks the ticks of the first round: the blend into the clip and the clip
     * @param clipTicks the ticks of each later round
     */
    public record Round(int variant, int firstTicks, int clipTicks) {}

    /**
     * Starts the clip of a meal: {@link #start} for {@link AnimationChoice#EAT}. A behaviour calls
     * this and {@link #startDrink}: a package of behaviours that names an {@link AnimationChoice}
     * closes a package cycle.
     */
    public static Round startMeal(Dinosaur animal, int ticksWithNoClip) {
        return startMeal(animal, false, ticksWithNoClip);
    }

    /**
     * {@link #startMeal(Dinosaur, int)} for food that can hang high. An animal that walks on four
     * legs and has the clips to go up on two then eats on two.
     *
     * @param isHigh whether the food is out of reach for an animal on four legs
     */
    public static Round startMeal(Dinosaur animal, boolean isHigh, int ticksWithNoClip) {
        Set<String> clips = DinoAnimationLengths.clipNames(animal.drawnModel());
        int[] available = AnimationChoice.EAT.availableIndices(clips::contains);
        boolean standsUp = isHigh && clips.contains(AnimationChoice.WALK_UPRIGHT.name(0));
        int meal =
                AnimationChoice.pickMeal(available, standsUp, animal.getRandom().nextDouble());
        return start(animal, AnimationChoice.EAT, meal, ticksWithNoClip);
    }

    /** Starts the clip of a drink: {@link #start} for {@link AnimationChoice#DRINK}. */
    public static Round startDrink(Dinosaur animal, int ticksWithNoClip) {
        return start(animal, AnimationChoice.DRINK, ticksWithNoClip);
    }

    /**
     * Picks one of the clips that the model of the animal has for {@code choice}, each as often as
     * the others, and tells the clients which one. Call it in the tick in which the state of the
     * act goes on, before that: then both reach a client in one packet.
     *
     * @param ticksWithNoClip both lengths for a model with no clip, or with a clip of no length
     */
    public static Round start(Dinosaur animal, AnimationChoice choice, int ticksWithNoClip) {
        Identifier model = animal.drawnModel();
        int[] available = choice.availableIndices(DinoAnimationLengths.clipNames(model)::contains);
        return start(
                animal,
                choice,
                choice.pick(available, animal.getRandom().nextDouble()),
                ticksWithNoClip);
    }

    private static Round start(
            Dinosaur animal, AnimationChoice choice, int variant, int ticksWithNoClip) {
        int clipTicks =
                variant < 0
                        ? AnimationChoice.LENGTH_NOT_DEFINED
                        : DinoAnimationLengths.lengthTicks(animal.drawnModel(), choice, variant);
        Round round =
                clipTicks > 0
                        ? new Round(variant, choice.entryTicks() + clipTicks, clipTicks)
                        : new Round(-1, ticksWithNoClip, ticksWithNoClip);
        animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) (round.variant + 1));
        return round;
    }
}
