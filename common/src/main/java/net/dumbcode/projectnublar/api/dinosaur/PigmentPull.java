package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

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

    /**
     * Returns the pull of the DNA of one species on a drive. The DNA of a remembered biome counts
     * for the class of the biome, and all other DNA for the class of its biome group ({@link
     * PigmentBiomes#classOfGroup}). A share is a part of the DNA that came with a biome group.
     *
     * @param drive the drive
     * @param species the species
     * @param classOf the class of a remembered biome by its id; null for a biome that has none now
     *     (a data pack or a mod is gone), whose DNA then counts by its group
     * @return the pull; {@link #NONE} for a species with no DNA from a biome group
     */
    static PigmentPull of(
            DriveData drive,
            EntityType<?> species,
            Function<Identifier, @Nullable PigmentClass> classOf) {
        SpeciesTally tally = drive.tally(species);
        long total = tally.totalBiomeHundredths();
        if (total == 0) {
            return NONE;
        }
        Map<PigmentClass, Long> dna = new EnumMap<>(PigmentClass.class);
        for (Map.Entry<BiomeGroup, Integer> group : tally.biomeHundredths().entrySet()) {
            add(dna, PigmentBiomes.classOfGroup(group.getKey()), group.getValue());
        }
        for (Map.Entry<Identifier, SpeciesTally.BiomeDna> biome :
                tally.pigmentBiomes().entrySet()) {
            PigmentClass favouring = classOf.apply(biome.getKey());
            BiomeGroup group = biome.getValue().group();
            add(
                    dna,
                    favouring == null ? PigmentBiomes.classOfGroup(group) : favouring,
                    biome.getValue().hundredths());
        }
        return new PigmentPull(
                shareOf(dna, PigmentClass.WHITE, total),
                shareOf(dna, PigmentClass.DARK, total),
                shareOf(dna, PigmentClass.RED, total),
                shareOf(dna, PigmentClass.PALE, total),
                shareOf(dna, PigmentClass.SHIFTS, total));
    }

    /** Adds whole numbers, so that the shares of one class never sum to more than 1. */
    private static void add(
            Map<PigmentClass, Long> dna, @Nullable PigmentClass favouring, long hundredths) {
        if (favouring != null) {
            dna.merge(favouring, hundredths, Long::sum);
        }
    }

    private static double shareOf(Map<PigmentClass, Long> dna, PigmentClass favouring, long total) {
        return dna.getOrDefault(favouring, 0L) / (double) total;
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
