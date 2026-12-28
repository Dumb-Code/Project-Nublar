package net.dumbcode.projectnublar.util;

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
        return start(animal, AnimationChoice.EAT, ticksWithNoClip);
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
        int variant = choice.pick(available, animal.getRandom().nextDouble());
        int clipTicks =
                variant < 0
                        ? AnimationChoice.LENGTH_NOT_DEFINED
                        : DinoAnimationLengths.lengthTicks(model, choice, variant);
        Round round =
                clipTicks > 0
                        ? new Round(variant, choice.entryTicks() + clipTicks, clipTicks)
                        : new Round(-1, ticksWithNoClip, ticksWithNoClip);
        animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) (round.variant + 1));
        return round;
    }
}
