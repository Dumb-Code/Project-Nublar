package net.dumbcode.projectnublar.entity.dinosaur;

import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.OptionalDouble;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

/**
 * The growth of an animal on the server (F2.1): one pass each {@link GrowthCurve#PASS_TICKS} ticks
 * that takes everything from the growth fraction of that tick. The fraction itself comes from the
 * animal's birth stamp and the growth clock; nothing counts per tick.
 *
 * <p>A pass gives the animal its age for vanilla, its stage, its stats and its size, and writes
 * only what changed. The size follows the wanted height in steps ({@link GrowthCurve#sizeMoved}),
 * and only when the body has room: the animal keeps its size under a roof, or goes to a free place
 * beside a wall. An animal that has no room is <em>held</em>: from then on it asks for {@link
 * #HELD_STEP_SHARE} of its adult height at a time, so it fills the room that it has, and grows on
 * in steps when the room gets larger. {@link #commit} is the one place that changes the size.
 *
 * <p>An animal keeps its growth fraction when the growth days of its species change: it knows the
 * growth time that its age belongs to, and the next pass moves its birth stamp ({@link
 * #followGrowthTime}). Only its pace from then on is new. In the same way it keeps its size ratio,
 * and so its body, when the base height of its species changes ({@link #followBaseHeight}).
 *
 * <p>The size, the stage and vanilla's age follow the real fraction. The stats rise in 1,000 steps
 * ({@link GrowthCurve#statFraction}), because each new value is a packet to every player in range.
 *
 * <p>Cost: most passes, of a growing animal too, cost one clock look-up, one division, one square
 * root and a few compares. A stat step costs one stat computation and two packets: the attributes
 * and the health. A held animal costs one collision test per pass and one search for a free place
 * per {@link #ROOM_SEARCH_TICKS} ticks. The passes of the animals are spread over the ticks by
 * entity id.
 *
 * <p>Game-thread only.
 */
public final class GrowthPass {
    /** The share of the adult height that a held animal asks for in one pass (start value). */
    static final double HELD_STEP_SHARE = 0.02;

    /** The ticks that a held animal waits after a search that found no place (start value). */
    static final int ROOM_SEARCH_TICKS = 100;

    /** Vanilla's margin of a free-place search, so that a place with no spare room counts. */
    private static final double SEARCH_MARGIN = 1.0E-6;

    // The saved keys of the growth, in the compound NublarSaveContainer.KEY.
    private static final String BIRTH_STAMP_KEY = "birth_stamp";
    private static final String FROZEN_AGE_KEY = "frozen_age";
    private static final String GROWTH_TICKS_KEY = "growth_ticks";
    private static final String HEIGHT_IN_USE_KEY = "height_in_use";
    private static final String BASE_HEIGHT_KEY = "base_height";

    /** Written only for a held animal ({@link State#held}). */
    private static final String HELD_KEY = "held";

    /** {@link State#growthTicks} of an animal loaded from a save with no such key. */
    private static final long NO_GROWTH_TICKS = -1;

    private GrowthPass() {
        throw new AssertionError("No GrowthPass instances");
    }

    /** Whether the regular pass of this animal is due in this tick. */
    static boolean isDue(Dinosaur animal) {
        return (animal.tickCount + animal.getId()) % GrowthCurve.PASS_TICKS == 0;
    }

    /**
     * Server: runs one growth pass. The animal keeps its missing health points under a new maximum.
     * When the size or a stat got a new value, also from {@link GenomeEffects#apply} since the last
     * pass, the growth-step hook runs at the end.
     *
     * @param animal the animal
     */
    static void run(Dinosaur animal) {
        State state = animal.growth();
        // One Runnable per animal, so a pass of an adult allocates nothing.
        animal.withHealthKept(state.changes);
        boolean stepped = state.refreshDue;
        state.refreshDue = false;
        if (stepped) {
            animal.onGrowthStep();
        }
        animal.afterGrowthPass();
    }

    /** The changes of one pass, in the order in which they depend on each other. */
    private static void applyChanges(Dinosaur animal) {
        State state = animal.growth();
        long clock = GrowthClock.now(animal.level());
        followGrowthSwitch(animal, clock);
        followGrowthTime(animal);
        // The first pass is the birth of an animal with no stamp: from here on a save keeps it.
        state.stampFromRule = false;
        long ageTicks = ageTicks(animal, clock);
        double fraction = GrowthCurve.fractionOfAge(ageTicks, state.growthTicks);

        writeAge(animal, fraction, ticksToAdult(state.growthTicks, ageTicks));
        writeStage(animal, GrowthCurve.stage(fraction));
        if (GenomeEffects.applyInPass(animal, fraction)) {
            state.refreshDue = true;
        }
        followBaseHeight(animal, state);
        if (followSize(animal, state, fraction)) {
            state.refreshDue = true;
        } else if (state.massRuleLoads != RuleReloads.count()) {
            // A reload of the species records or the config can change the mass, or its rules, of
            // an animal whose size stays.
            writeMassValues(animal, state);
        }
    }

    // The age.

    /**
     * Server: gives an animal with no birth stamp its stamp and its size, before a player can see
     * it. Vanilla copies the synced values when the animal joins the world, which is before its
     * first tick. The size is the saved one ({@link #savedHeight}), else the wanted height, with no
     * test for room: the animal has no size to keep. The stats, the health and the needs wait for
     * the first tick. Does nothing for an animal that has a size.
     *
     * @param animal the animal
     */
    static void firstSize(Dinosaur animal) {
        State state = animal.growth();
        if (!Double.isNaN(state.heightInUse)) {
            return;
        }
        animal.fixScaleMode();
        resolveBirthStamp(animal);
        GenomeEffects.readFactors(animal);
        double saved = savedHeight(animal);
        double wanted = state.adultHeight(animal) * sizeShare(animal, animal.getGrowthFraction());
        animal.commitSize(saved > 0 && Double.isFinite(saved) ? saved : wanted);
    }

    /**
     * The saved height in use, for the base height of the species now: the animal has the body with
     * which it was saved, also when the base height changed while it was not loaded. A save with no
     * base height counts as one of today. NaN with no saved height.
     */
    private static double savedHeight(Dinosaur animal) {
        NublarSaveContainer container = animal.saveContainer();
        double baseHeight = baseHeight(animal);
        double savedBaseHeight = container.get(BASE_HEIGHT_KEY, Codec.DOUBLE).orElse(baseHeight);
        return container.get(HEIGHT_IN_USE_KEY, Codec.DOUBLE).orElse(Double.NaN)
                * (baseHeight / savedBaseHeight);
    }

    /**
     * An animal with no stamp: born now when vanilla calls it a baby, else adult. The age of a save
     * with no growth time belongs to the growth time of the species now.
     */
    static void resolveBirthStamp(Dinosaur animal) {
        State state = animal.growth();
        if (!hasBirthStamp(animal)) {
            setAge(animal, animal.isBaby() ? 0 : 1);
            state.stampFromRule = true;
        } else if (state.growthTicks == NO_GROWTH_TICKS) {
            state.growthTicks = speciesGrowthTicks(animal);
        }
    }

    /** Whether the animal has a birth stamp, not {@link Dinosaur#NO_BIRTH_STAMP}. Both sides. */
    static boolean hasBirthStamp(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.BIRTH_STAMP) != Dinosaur.NO_BIRTH_STAMP;
    }

    private static long speciesGrowthTicks(Dinosaur animal) {
        return GrowthCurve.growthTicks(animal.getSpeciesData().growth().growthDays());
    }

    /**
     * Server: gives the animal the birth stamp, or the frozen age, of a growth fraction now, by the
     * growth time of its species.
     */
    static void setAge(Dinosaur animal, double fraction) {
        long clock = GrowthClock.now(animal.level());
        long stamp =
                GrowthCurve.birthStampFor(
                        clock, fraction, animal.getSpeciesData().growth().growthDays());
        SynchedEntityData values = animal.getEntityData();
        values.set(Dinosaur.BIRTH_STAMP, stamp);
        values.set(
                Dinosaur.FROZEN_AGE,
                NublarConfig.species().growthEnabled() ? Dinosaur.NO_FROZEN_AGE : clock - stamp);
        animal.growth().growthTicks = speciesGrowthTicks(animal);
        animal.growth().stampFromRule = false;
    }

    /**
     * Server: when the growth days of the species changed since the last pass, moves the birth
     * stamp, or the frozen age, so that the animal keeps its growth fraction. An animal that was
     * not loaded has grown at the old pace until now.
     */
    static void followGrowthTime(Dinosaur animal) {
        if (animal.growth().growthTicks != speciesGrowthTicks(animal)) {
            // The fraction still comes from the old growth time here.
            setAge(animal, animal.getGrowthFraction());
        }
    }

    /**
     * With {@code growth.enabled} off the animal keeps its age in ticks. When the switch goes on
     * again, the animal grows on from that age.
     */
    private static void followGrowthSwitch(Dinosaur animal, long clock) {
        SynchedEntityData values = animal.getEntityData();
        resolveBirthStamp(animal);
        boolean isFrozen = values.get(Dinosaur.FROZEN_AGE) >= 0;
        boolean isEnabled = NublarConfig.species().growthEnabled();
        if (isEnabled && isFrozen) {
            values.set(Dinosaur.BIRTH_STAMP, clock - values.get(Dinosaur.FROZEN_AGE));
            values.set(Dinosaur.FROZEN_AGE, Dinosaur.NO_FROZEN_AGE);
        } else if (!isEnabled && !isFrozen) {
            values.set(Dinosaur.FROZEN_AGE, Math.max(0, clock - values.get(Dinosaur.BIRTH_STAMP)));
        }
    }

    private static long ageTicks(Dinosaur animal, long clock) {
        SynchedEntityData values = animal.getEntityData();
        long frozen = values.get(Dinosaur.FROZEN_AGE);
        return frozen >= 0 ? frozen : clock - values.get(Dinosaur.BIRTH_STAMP);
    }

    private static long ticksToAdult(long growthTicks, long ageTicks) {
        return Math.round(GrowthCurve.ADULT_ABOVE * growthTicks) - ageTicks;
    }

    /**
     * Vanilla's age is the time to adulthood: other mods show it, and vanilla reads its sign. An
     * adult with a positive age has a breeding cooldown, which only vanilla counts down.
     */
    private static void writeAge(Dinosaur animal, double fraction, long ticksToAdult) {
        if (!GrowthCurve.isAdult(fraction)) {
            animal.setAge(-Math.clamp(ticksToAdult, 1, Integer.MAX_VALUE));
        } else if (animal.getAge() < 0) {
            animal.setAge(0);
        }
    }

    /** The four stage flags are a view of the fraction; vanilla sends a flag only on a change. */
    private static void writeStage(Dinosaur animal, int stage) {
        SynchedEntityData values = animal.getEntityData();
        values.set(Dinosaur.BABY_DATA_ID, stage == 1);
        values.set(Dinosaur.JUVENILE_DATA_ID, stage == 2);
        values.set(Dinosaur.SUB_ADULT_DATA_ID, stage == 3);
        values.set(Dinosaur.ADULT_DATA_ID, stage == 4);
    }

    // The size.

    /**
     * When the base height of the species changed since the last size, the height in use changes by
     * the same factor. So the size ratio stays, and with it the box and the model: they never get
     * larger here, where nothing tests for room. {@link #followSize} then goes on from there.
     */
    private static void followBaseHeight(Dinosaur animal, State state) {
        double baseHeight = baseHeight(animal);
        if (Double.compare(baseHeight, state.baseHeight) != 0) {
            // An animal with no size keeps none: NaN stays NaN.
            state.heightInUse *= baseHeight / state.baseHeight;
            state.baseHeight = baseHeight;
        }
    }

    private static double baseHeight(Dinosaur animal) {
        return animal.getSpeciesData().growth().baseHeightBlocks();
    }

    private static double sizeShare(Dinosaur animal, double fraction) {
        SpeciesData.YoungSizeRatios young = animal.getSpeciesData().growth().youngSizeRatios();
        return GrowthCurve.sizeShare(
                fraction,
                young.hatchling(),
                young.infant(),
                NublarConfig.species().infantFraction());
    }

    /** Brings the size in use to the wanted size, as far as the room allows; whether it changed. */
    private static boolean followSize(Dinosaur animal, State state, double fraction) {
        double adultHeight = state.adultHeight(animal);
        double wanted = adultHeight * sizeShare(animal, fraction);
        double inUse = state.heightInUse;
        if (!state.held && !GrowthCurve.sizeMoved(inUse, wanted, adultHeight)) {
            return false;
        }
        // The first size, and a smaller one, never wait. The compare with NaN is false.
        if (!(wanted > inUse)) {
            state.held = false;
            if (Double.compare(wanted, inUse) == 0) {
                return false;
            }
            animal.commitSize(wanted);
            return true;
        }
        double next = state.held ? Math.min(wanted, inUse + HELD_STEP_SHARE * adultHeight) : wanted;
        if (!makeRoom(animal, state, next)) {
            state.held = true;
            return false;
        }
        animal.commitSize(next);
        state.held = Double.compare(next, wanted) != 0;
        return true;
    }

    /**
     * Whether the body can stand with the new height: at its place, or at the nearest free place
     * inside the margin by which it grows. In the second case the animal goes there. A passenger
     * has only its seat: the vehicle puts it back there in each tick, also into a wall.
     */
    private static boolean makeRoom(Dinosaur animal, State state, double newHeight) {
        if (!animal.sizeMayChange()) {
            return false;
        }
        double newRatio = ratioOf(animal, newHeight);
        state.placeTests++;
        if (BodyRoom.hasRoom(animal, newRatio, animal.position())) {
            return true;
        }
        long now = animal.level().getGameTime();
        if (animal.isPassenger() || now < state.nextSearchTime) {
            return false;
        }
        state.placeSearches++;
        Optional<Vec3> place = findPlace(animal, ratioOf(animal, state.heightInUse), newRatio);
        if (place.isEmpty()) {
            state.nextSearchTime = now + ROOM_SEARCH_TICKS;
            return false;
        }
        animal.setPos(place.get());
        return true;
    }

    /**
     * Returns where the feet can stand with the new size, by the rule of vanilla's {@code
     * Entity.fudgePositionAfterSizeChange}, for a body of any size: the middle of the new box stays
     * inside the box by which the body grows, round the old middle.
     */
    private static Optional<Vec3> findPlace(Dinosaur animal, double oldRatio, double newRatio) {
        EntityDimensions oldBox = BodyRoom.standingBox(animal, oldRatio);
        EntityDimensions newBox = BodyRoom.standingBox(animal, newRatio);
        Vec3 oldMiddle = animal.position().add(0, oldBox.height() / 2.0, 0);
        double wider = Math.max(0, newBox.width() - oldBox.width()) + SEARCH_MARGIN;
        double higher = Math.max(0, newBox.height() - oldBox.height()) + SEARCH_MARGIN;
        AABB middles = AABB.ofSize(oldMiddle, wider, higher, wider);
        return animal.level()
                .findFreePosition(
                        animal,
                        Shapes.create(middles),
                        oldMiddle,
                        newBox.width(),
                        newBox.height(),
                        newBox.width())
                .map(middle -> middle.add(0, -newBox.height() / 2.0, 0));
    }

    private static double ratioOf(Dinosaur animal, double height) {
        return MassRules.sizeRatio(height, baseHeight(animal));
    }

    /**
     * Server: takes a new size into use ({@link Dinosaur#commitSize}): the height, the synced size
     * ratio, the box, and what follows from the mass and the box.
     *
     * @param animal the animal
     * @param heightBlocks the new height in use, in blocks
     */
    static void commit(Dinosaur animal, double heightBlocks) {
        State state = animal.growth();
        state.heightInUse = heightBlocks;
        state.baseHeight = baseHeight(animal);
        animal.getEntityData().set(Dinosaur.SIZE_RATIO, (float) ratioOf(animal, heightBlocks));
        animal.updateScale();
        writeMassValues(animal, state);
        DinoNeedsUtils.setBaseValue(
                animal, Attributes.STEP_HEIGHT, MassRules.stepHeight(animal.getBbHeight()));
    }

    /** A blast and a wind charge read one of the two attributes, a hit the other. */
    private static void writeMassValues(Dinosaur animal, State state) {
        state.massRuleLoads = RuleReloads.count();
        SpeciesCoreConfig config = NublarConfig.species();
        double resistance =
                MassRules.knockbackResistance(
                        BodyMass.currentKg(animal),
                        config.knockbackMassZeroKg(),
                        config.knockbackMassFullKg(),
                        config.knockbackMaxResistance());
        DinoNeedsUtils.setBaseValue(animal, Attributes.KNOCKBACK_RESISTANCE, resistance);
        DinoNeedsUtils.setBaseValue(animal, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, resistance);
    }

    // The save.

    /**
     * Puts the growth into the animal's save container. An animal whose stamp only comes from the
     * rule for an animal with none ({@link #firstSize}) and that has not ticked saves no stamp and
     * no height: vanilla saves a new animal, puts the data of its spawn egg over that and loads it
     * again, and {@code {Age:-1}} on the egg must then give a hatchling.
     */
    static void save(Dinosaur animal) {
        State state = animal.growth();
        SynchedEntityData values = animal.getEntityData();
        boolean isKnown = !state.stampFromRule && hasBirthStamp(animal);
        long frozenAge = values.get(Dinosaur.FROZEN_AGE);
        NublarSaveContainer container = animal.saveContainer();
        container.put(
                BIRTH_STAMP_KEY, Codec.LONG, isKnown ? values.get(Dinosaur.BIRTH_STAMP) : null);
        container.put(FROZEN_AGE_KEY, Codec.LONG, isKnown && frozenAge >= 0 ? frozenAge : null);
        container.put(GROWTH_TICKS_KEY, Codec.LONG, isKnown ? state.growthTicks : null);
        boolean hasSize = isKnown && !Double.isNaN(state.heightInUse);
        container.put(HEIGHT_IN_USE_KEY, Codec.DOUBLE, hasSize ? state.heightInUse : null);
        container.put(BASE_HEIGHT_KEY, Codec.DOUBLE, hasSize ? state.baseHeight : null);
        container.put(HELD_KEY, Codec.BOOL, hasSize && state.held ? true : null);
    }

    /** Takes the growth out of the loaded container; the size waits for {@link #firstSize}. */
    static void load(Dinosaur animal) {
        SynchedEntityData values = animal.getEntityData();
        NublarSaveContainer container = animal.saveContainer();
        values.set(
                Dinosaur.BIRTH_STAMP,
                container.get(BIRTH_STAMP_KEY, Codec.LONG).orElse(Dinosaur.NO_BIRTH_STAMP));
        values.set(
                Dinosaur.FROZEN_AGE,
                container.get(FROZEN_AGE_KEY, Codec.LONG).orElse(Dinosaur.NO_FROZEN_AGE));
        animal.growth().growthTicks =
                container.get(GROWTH_TICKS_KEY, Codec.LONG).orElse(NO_GROWTH_TICKS);
        dropSize(animal);
        // After dropSize, which clears it: a held animal goes on in small steps.
        animal.growth().held = container.get(HELD_KEY, Codec.BOOL).orElse(false);
    }

    /** Leaves the animal with no size, so that its next size does not wait for room. */
    static void dropSize(Dinosaur animal) {
        State state = animal.growth();
        state.heightInUse = Double.NaN;
        state.held = false;
        animal.getEntityData().set(Dinosaur.SIZE_RATIO, Float.NaN);
    }

    // For the GameTests, which live in another package.

    /**
     * Returns how many times this animal tested its place for a larger body. For tests.
     *
     * @param animal the animal
     * @return the count since the animal was made
     */
    public static int placeTests(Dinosaur animal) {
        return animal.growth().placeTests;
    }

    /**
     * Returns how many times this animal searched for a free place beside its own. For tests.
     *
     * @param animal the animal
     * @return the count since the animal was made
     */
    public static int placeSearches(Dinosaur animal) {
        return animal.growth().placeSearches;
    }

    /**
     * What the growth of one animal keeps between two passes. The height in use, its base height,
     * the growth time and whether the animal is held are saved.
     */
    static final class State {
        private final Runnable changes;
        private double heightInUse = Double.NaN;

        /** The base height of the species that the height in use belongs to, in blocks. */
        private double baseHeight = Double.NaN;

        /** The animal had no room for its whole wanted size, and grows in small steps. */
        private boolean held;

        /** The game time from which a held animal may search for a place again. */
        private long nextSearchTime;

        /** The size or a stat got a new value, and the growth-step hook has not run for it. */
        private boolean refreshDue;

        /**
         * The ticks from birth to adult that the animal's age belongs to: those of its species at
         * the last pass, or at the last {@link #setAge}.
         */
        private long growthTicks = NO_GROWTH_TICKS;

        /** The birth stamp is that of the rule for an animal with none; no pass has run since. */
        private boolean stampFromRule;

        /** {@link RuleReloads#count()} at the last write of the resistances. */
        private int massRuleLoads;

        /** The adult height, and the record and the factors that it was computed from. */
        private double adultHeight;

        private @Nullable SpeciesData adultHeightSpecies;
        private @Nullable GeneFactors adultHeightFactors;

        private int placeTests;
        private int placeSearches;

        State(Dinosaur animal) {
            this.changes = () -> applyChanges(animal);
        }

        double heightInUse() {
            return this.heightInUse;
        }

        long growthTicks() {
            return this.growthTicks;
        }

        /** {@link GenomeEffects}: a stat got a new value outside of a pass. */
        void markRefreshDue() {
            this.refreshDue = true;
        }

        /** The species' base height × the size factor, inside the species' range; cached. */
        private double adultHeight(Dinosaur animal) {
            SpeciesData species = animal.getSpeciesData();
            GeneFactors factors = animal.geneFactors();
            if (species != this.adultHeightSpecies || factors != this.adultHeightFactors) {
                SpeciesData.Growth growth = species.growth();
                this.adultHeight =
                        MassRules.adultHeight(
                                growth.baseHeightBlocks(),
                                factors.factor(GeneInit.SIZE.get()),
                                limit(growth.heightRangeMin()),
                                limit(growth.heightRangeMax()));
                this.adultHeightSpecies = species;
                this.adultHeightFactors = factors;
            }
            return this.adultHeight;
        }

        private static OptionalDouble limit(Optional<Double> blocks) {
            return blocks.isPresent() ? OptionalDouble.of(blocks.get()) : OptionalDouble.empty();
        }
    }
}
