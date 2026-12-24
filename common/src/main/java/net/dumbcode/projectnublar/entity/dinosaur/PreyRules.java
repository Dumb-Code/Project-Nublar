package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.CladeResolution;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Who hunts whom, by the three prey lists of a species file ({@code diet.prey_preferences}, {@code
 * diet.avoids} and {@code diet.never_attacks}) and the clade of the target ({@link
 * CladeResolution}).
 *
 * <p>The lists judge a hunt only. The fight of two large carnivores over their place ({@code
 * LargeCarnivoreFight}) is no hunt and does not ask them.
 */
public final class PreyRules {
    private PreyRules() {
        throw new AssertionError("No PreyRules instances");
    }

    /** What the prey lists of a species say about one target. */
    public enum Verdict {
        /** In {@code prey_preferences}: the species hunts it. */
        PREY,
        /** In {@code avoids}: the species hunts it only when it starves. */
        AVOID,
        /** In {@code never_attacks}: the species never hunts it. */
        NEVER,
        /** No clade, or a clade in no list: the lists say nothing, and the other rules decide. */
        NONE
    }

    /**
     * Returns what the lists of {@code hunter} say about a target of this clade. A clade is in one
     * list at most, because the load refuses a species file that lists one twice.
     *
     * @param hunter the species record of the hunter
     * @param targetClade the clade of the target; null for none
     */
    public static Verdict verdict(SpeciesData hunter, @Nullable String targetClade) {
        SpeciesData.Diet lists = hunter.diet();
        if (targetClade == null) {
            return Verdict.NONE;
        }
        if (lists.neverAttacks().contains(targetClade)) {
            return Verdict.NEVER;
        }
        if (lists.avoids().contains(targetClade)) {
            return Verdict.AVOID;
        }
        return lists.preyPreferences().containsKey(targetClade) ? Verdict.PREY : Verdict.NONE;
    }

    /**
     * Returns whether the prey lists of {@code hunter} allow a hunt of {@code target}: never for
     * {@link Verdict#NEVER}, only when the hunter starves for {@link Verdict#AVOID}, else yes. A
     * yes is not a target yet: the other rules of {@link Dinosaur#canTarget} still decide. It
     * allocates nothing, so tick code may call it.
     *
     * <p>Server only: a client has no species records of a dedicated server.
     */
    public static boolean mayHunt(Dinosaur hunter, LivingEntity target) {
        return switch (verdict(hunter.getSpeciesData(), CladeResolution.cladeOf(target))) {
            case NEVER -> false;
            case AVOID -> DinoNeedsUtils.starving(hunter);
            case PREY, NONE -> true;
        };
    }
}
