package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How much of a clone's DNA comes from biomes that favour a pigment condition: one share of 0 to 1
 * for each {@link PigmentClass}. The Sequencer writes it into the egg's genome when a run begins,
 * because the hatch cannot read the drive. Immutable.
 *
 * @param white the DNA share of the biomes that favour white animals
 * @param dark the DNA share of the biomes that favour dark animals
 * @param red the DNA share of the biomes that favour red animals
 * @param pale the DNA share of the biomes that favour pale animals
 * @param shifts the DNA share of the biomes that favour yellow and blue shifts
 */
public record PigmentPull(double white, double dark, double red, double pale, double shifts) {
    /** No DNA from a favouring biome: no chance is raised. */
    public static final PigmentPull NONE = new PigmentPull(0, 0, 0, 0, 0);

    /**
     * The saved form: each share under the name of its class. A share of 0 is not written, and a
     * missing key reads as 0. A share outside 0 to 1 fails the decode.
     */
    public static final Codec<PigmentPull> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    share(PigmentClass.WHITE).forGetter(PigmentPull::white),
                                    share(PigmentClass.DARK).forGetter(PigmentPull::dark),
                                    share(PigmentClass.RED).forGetter(PigmentPull::red),
                                    share(PigmentClass.PALE).forGetter(PigmentPull::pale),
                                    share(PigmentClass.SHIFTS).forGetter(PigmentPull::shifts))
                            .apply(instance, PigmentPull::new));

    /**
     * Checks the shares.
     *
     * @throws IllegalArgumentException if a share is outside 0 to 1
     */
    public PigmentPull {
        PigmentLook.Bounds.checkShare("white", white);
        PigmentLook.Bounds.checkShare("dark", dark);
        PigmentLook.Bounds.checkShare("red", red);
        PigmentLook.Bounds.checkShare("pale", pale);
        PigmentLook.Bounds.checkShare("shifts", shifts);
    }

    private static MapCodec<Double> share(PigmentClass favouring) {
        return PigmentLook.Bounds.SHARE.optionalFieldOf(favouring.getSerializedName(), 0.0);
    }

    /**
     * Returns the factor that the biomes give the chance of a condition: 1 + {@code pull} × the
     * share of the class that favours it.
     *
     * @param condition the condition
     * @param pull how much a full share adds, for example 0.5 for half more
     * @return the factor; 1 for a condition that no class favours
     */
    public double factorOf(PigmentCondition condition, double pull) {
        for (PigmentClass favouring : PigmentClass.values()) {
            if (favouring.favours(condition)) {
                return 1 + pull * shareOf(favouring);
            }
        }
        return 1;
    }

    private double shareOf(PigmentClass favouring) {
        return switch (favouring) {
            case WHITE -> white;
            case DARK -> dark;
            case RED -> red;
            case PALE -> pale;
            case SHIFTS -> shifts;
        };
    }
}
