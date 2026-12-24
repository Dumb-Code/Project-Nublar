package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll.AdultAge;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import org.jetbrains.annotations.Nullable;

/**
 * Gives a grown animal its vitiligo, the white flecks that spread over some animals in the days
 * after they are fully grown ({@link VitiligoRoll}). Each growth pass asks for every day that the
 * animal has been an adult; the first day that hits puts the start and the values into its genome,
 * and from then on both sides compute the spread from the growth clock.
 *
 * <p>The days come from the age of the animal, so they stand still while {@code growth.enabled} is
 * off, and nothing of its own is saved.
 *
 * <p>Cost: the answer stays the same until the day, the genome, the stress or the rules change. So
 * a pass of an adult has two clock look-ups and a few compares and allocates nothing, and one pass
 * per animal and day does the roll. The start itself sends the genome once.
 *
 * <p>Game-thread only; each animal has one.
 */
final class VitiligoWatch {
    // What the last answer, "none", was asked with.
    private @Nullable DinoData askedGenome;
    private long askedDay;
    private double askedFactor;
    private int askedRules;

    /**
     * Server: starts the vitiligo of an animal when one of its days as an adult has hit. Does
     * nothing for an animal that still grows or is dead.
     *
     * @param animal the animal, at the end of its growth pass
     */
    static void tick(Dinosaur animal) {
        GrowthPass.State growth = animal.growth();
        long adultTicks = GrowthPass.ageTicks(animal) - growth.growthTicks();
        // A command can make a dead animal older, and vitiligo ends at the death.
        if (adultTicks >= 0 && !animal.isDeadOrDying()) {
            growth.vitiligoWatch().ask(animal, adultTicks);
        }
    }

    /**
     * Server: ends the spread of the vitiligo of an animal that dies. Its genome holds the step of
     * the death from then on, so neither a night that the players sleep through nor a save in the
     * death clip adds white. It sends the genome once, and nothing for an animal with no vitiligo.
     *
     * @param dying the animal, at its death
     */
    static void stop(Dinosaur dying) {
        DinoData genome = dying.getDinoData();
        DinoData stopped = VitiligoRoll.stopped(genome, GrowthClock.now(dying.level()));
        if (stopped != genome) {
            dying.getEntityData().set(Dinosaur.DINO_DATA, stopped);
        }
    }

    /**
     * Server: returns the genome of the body of a dead animal, with the vitiligo step of its death.
     * An animal that a command killed with no death has the step of now.
     *
     * @param dead the dead animal
     * @return a genome of its own, which the body may keep
     */
    static DinoData genomeOfBody(Dinosaur dead) {
        return VitiligoRoll.stopped(dead.getDinoData().copy(), GrowthClock.now(dead.level()));
    }

    private void ask(Dinosaur animal, long adultTicks) {
        DinoData genome = animal.getDinoData();
        long day = adultTicks / GrowthCurve.TICKS_PER_DAY;
        double factor = animal.vitiligoStressFactor();
        int rules = RuleReloads.count();
        if (genome == this.askedGenome
                && day == this.askedDay
                && Double.compare(factor, this.askedFactor) == 0
                && rules == this.askedRules) {
            return;
        }
        Vitiligo started =
                VitiligoRoll.start(
                        genome,
                        animal.getUUID(),
                        new AdultAge(adultTicks, GrowthClock.now(animal.level())),
                        factor,
                        gates(),
                        NublarConfig.appearance().pigmentRates());
        if (started != null) {
            genome = VitiligoRoll.with(genome, started);
            // The value alone: no stat follows from it, so no rebuild and no growth step.
            animal.getEntityData().set(Dinosaur.DINO_DATA, genome);
        }
        this.askedGenome = genome;
        this.askedDay = day;
        this.askedFactor = factor;
        this.askedRules = rules;
    }

    /** The server file's edit gates, or their defaults while no server file is loaded. */
    private static EditGates gates() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().gates()
                : EditGates.DEFAULTS;
    }
}
