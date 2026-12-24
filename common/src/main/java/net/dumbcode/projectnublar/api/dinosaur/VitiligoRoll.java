package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DonorShare.Donor;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.RandomSupport;

/**
 * Which grown animals get vitiligo, white flecks that spread over the body in some days: about 1 in
 * 50, in the first {@code pigment.vitiligo_window_days} days after an animal is fully grown. Horse
 * DNA raises the chance.
 *
 * <p>Each of those days has one number for each animal, which follows from the id of the animal and
 * the day alone. So an animal gets the same answer for a day however often it is asked, also after
 * a load, and a day that passed while the animal was not loaded still counts. Nothing is saved but
 * the vitiligo itself, and that comes at most once.
 *
 * <p>An animal that shows a pigment condition never gets it, nor does a chimera with a condition on
 * its second half.
 *
 * <p>Pure functions of their arguments.
 */
public final class VitiligoRoll {
    /** The answer of {@link #hitDay} for an animal that gets no vitiligo by now. */
    public static final int NO_DAY = -1;

    /** Parts the numbers of this roll from everything else that follows from the id. */
    private static final long SALT = 0x5649_5449_4C49_474FL;

    /** The bits of a random number that a double holds. */
    private static final int DOUBLE_BITS = 53;

    /** The least stop point: one step, so that every animal with vitiligo shows it. */
    private static final double FIRST_STEP = 1.0 / PigmentLook.VITILIGO_STEPS;

    private VitiligoRoll() {
        throw new AssertionError("No VitiligoRoll instances");
    }

    /**
     * Returns the genome that an animal has by now: with vitiligo when one of its days as an adult
     * has hit. Every rolled value follows from the id of the animal and the day of the hit.
     *
     * <p>The flecks lie by the patch seed of the animal, and its eyes change by its strength. A
     * hatch rolls both. An animal with no hatch roll, such as one of a spawn egg or of an older
     * world, gets its own here, so that two of them do not have the same flecks.
     *
     * @param genome the genome of the animal; it does not change
     * @param animal the id of the animal
     * @param age how long it has been fully grown
     * @param todayFactor the factor on the chance of the present day; a past day has none
     * @param gates the most share of one donor
     * @param rates the chances and the ranges
     * @return a new genome with the vitiligo; {@code genome} itself when the animal gets none by
     *     now, cannot get it or has it already
     */
    public static DinoData ofNow(
            DinoData genome,
            UUID animal,
            AdultAge age,
            double todayFactor,
            EditGates gates,
            PigmentRates rates) {
        int day = hitDay(genome, animal, age.day(), todayFactor, gates, rates);
        if (day == NO_DAY) {
            return genome;
        }
        RandomSource random = RandomSource.create(seed(animal, day));
        Vitiligo vitiligo = rolled(random, age.startOfDay(day), rates);
        HalfLook main = genome.variation().pigmentLook().main();
        if (main.equals(HalfLook.NONE)) {
            // Last, so that the vitiligo is the one of an animal with a hatch roll.
            main = PigmentRoll.look(genome.pigment(), rates, random);
        }
        return with(genome, main, vitiligo);
    }

    /**
     * Returns the first day on which an animal gets vitiligo, of all its days as an adult up to the
     * present one.
     *
     * @param genome the genome of the animal
     * @param animal the id of the animal
     * @param presentDay the present day, 0 for the first one as an adult; below 0 for an animal
     *     that still grows
     * @param todayFactor the factor on the chance of the present day; a past day has none
     * @param gates the most share of one donor
     * @param rates the chances
     * @return the day, or {@link #NO_DAY}: also for an animal that cannot get it or has it already
     */
    public static int hitDay(
            DinoData genome,
            UUID animal,
            long presentDay,
            double todayFactor,
            EditGates gates,
            PigmentRates rates) {
        if (!canGet(genome)) {
            return NO_DAY;
        }
        double chance = dayChance(windowChance(genome, gates, rates), rates.vitiligoWindowDays());
        for (int day = 0; day <= presentDay && day < rates.vitiligoWindowDays(); day++) {
            double chanceOfDay = day == presentDay ? chance * todayFactor : chance;
            if (numberOf(animal, day) < chanceOfDay) {
                return day;
            }
        }
        return NO_DAY;
    }

    /** Whether an animal can still get vitiligo: it has none and shows no condition. */
    private static boolean canGet(DinoData genome) {
        return genome.variation().pigmentLook().vitiligo().isEmpty() && !showsCondition(genome);
    }

    /**
     * Returns whether an animal shows a pigment condition, such as albino: on its body, or on the
     * second half of a chimera. A carrier shows none. It allocates nothing.
     *
     * @param genome the genome of the animal
     */
    public static boolean showsCondition(DinoData genome) {
        Optional<PigmentLook.Chimera> chimera = genome.variation().pigmentLook().chimera();
        return !genome.pigment().shown().isEmpty()
                || chimera.isPresent() && !chimera.get().genes().shown().isEmpty();
    }

    /**
     * Returns the genome of an animal with a vitiligo. All other values stay.
     *
     * @param genome the genome; it does not change
     * @param vitiligo the vitiligo
     * @throws NullPointerException if an argument is null
     */
    public static DinoData with(DinoData genome, Vitiligo vitiligo) {
        return with(genome, genome.variation().pigmentLook().main(), vitiligo);
    }

    private static DinoData with(DinoData genome, HalfLook main, Vitiligo vitiligo) {
        Objects.requireNonNull(vitiligo, "vitiligo");
        CloneVariation rolled = genome.variation();
        return genome.withVariation(
                new CloneVariation(
                        rolled.statFactors(),
                        rolled.sizeFactor(),
                        rolled.gender(),
                        rolled.riskBehaviour(),
                        rolled.randomGenePercents(),
                        rolled.layerColours(),
                        rolled.horns(),
                        rolled.yellowTips(),
                        rolled.coloursEdited(),
                        new PigmentLook(
                                main, Optional.of(vitiligo), rolled.pigmentLook().chimera())));
    }

    /**
     * Returns the genome of a dead animal: its vitiligo spreads no more and stays at the step that
     * it had at the death, whatever the clock says later.
     *
     * @param genome the genome at the death; it does not change
     * @param growthClockAtDeath the growth clock at the death ({@link GrowthClock#now})
     * @return the genome of the body; {@code genome} itself for an animal with no vitiligo
     */
    public static DinoData stopped(DinoData genome, long growthClockAtDeath) {
        PigmentLook look = genome.variation().pigmentLook();
        Vitiligo spread = look.vitiligo().orElse(null);
        if (spread == null) {
            return genome;
        }
        // The spread is past this step already, so it is at its stop point from now on.
        double stopPoint =
                look.vitiligoStep(growthClockAtDeath) / (double) PigmentLook.VITILIGO_STEPS;
        return with(
                genome,
                new Vitiligo(
                        spread.pattern(),
                        spread.startTick(),
                        spread.seeds(),
                        spread.coverage(),
                        spread.spreadTicks(),
                        stopPoint));
    }

    /** The chance to get vitiligo on one of the days of the window, with the horse DNA. */
    static double windowChance(DinoData genome, EditGates gates, PigmentRates rates) {
        double horse = DonorShare.factor(genome, Donor.HORSE, gates);
        return Math.min(1, rates.vitiligoAdultChance() + rates.donorChanceHorse() * horse);
    }

    /** The chance of one day that gives the chance of the whole window over all its days. */
    private static double dayChance(double windowChance, int windowDays) {
        return 1 - Math.pow(1 - windowChance, 1.0 / windowDays);
    }

    /** The number of an animal on a day, 0 to 1: one SplitMix64 draw, with no generator made. */
    private static double numberOf(UUID animal, int day) {
        long bits = RandomSupport.mixStafford13(seed(animal, day));
        return (bits >>> Long.SIZE - DOUBLE_BITS) * 0x1.0p-53;
    }

    private static long seed(UUID animal, int day) {
        long id =
                RandomSupport.mixStafford13(animal.getMostSignificantBits() ^ SALT)
                        + animal.getLeastSignificantBits();
        return RandomSupport.mixStafford13(id) + day * RandomSupport.GOLDEN_RATIO_64;
    }

    private static Vitiligo rolled(RandomSource random, long startTick, PigmentRates rates) {
        VitiligoPattern[] patterns = VitiligoPattern.values();
        VitiligoPattern pattern = patterns[random.nextInt(patterns.length)];
        PatchRanges ranges = pattern.ranges();
        int seeds = random.nextIntBetweenInclusive(ranges.minSeeds(), ranges.maxSeeds());
        double coverage = Mth.lerp(random.nextDouble(), ranges.minCoverage(), ranges.maxCoverage());
        int spreadTicks =
                random.nextIntBetweenInclusive(
                        ticksOf(rates.vitiligoSpreadDaysMin()),
                        ticksOf(rates.vitiligoSpreadDaysMax()));
        double stopPoint =
                random.nextDouble() < rates.vitiligoStopChance()
                        ? Mth.lerp(random.nextDouble(), FIRST_STEP, 1)
                        : 1;
        return new Vitiligo(pattern, startTick, seeds, coverage, spreadTicks, stopPoint);
    }

    private static int ticksOf(int days) {
        return Math.toIntExact(GrowthCurve.growthTicks(days));
    }

    /**
     * How long an animal has been fully grown. Its days as an adult count from its age and not from
     * the clock, so a frozen age adds no day.
     *
     * @param ticks the age beyond the growth time of its species, in ticks; below 0 for an animal
     *     that still grows
     * @param growthClockNow the growth clock now ({@link GrowthClock#now})
     */
    public record AdultAge(long ticks, long growthClockNow) {
        /** Returns the present day: 0 for the first one, below 0 for an animal that still grows. */
        public long day() {
            return Math.floorDiv(this.ticks, (long) GrowthCurve.TICKS_PER_DAY);
        }

        /** The growth clock at the start of a day, by the age that the animal has now. */
        private long startOfDay(int day) {
            return this.growthClockNow - this.ticks + (long) day * GrowthCurve.TICKS_PER_DAY;
        }
    }
}
