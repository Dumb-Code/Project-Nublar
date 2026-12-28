package net.dumbcode.projectnublar.entity.dinosaur;

import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.OptionalDouble;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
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
 * animal's birth and the growth clock; nothing counts per tick.
 *
 * <p>The age of an animal is the {@linkplain GrowthClock#growingTime growing time} since its birth,
 * so it counts exactly the time in which {@code growth.enabled} was on, also while the animal is
 * not loaded. A client does not know that time: a pass gives it the birth stamp on the whole clock,
 * or a frozen age while growth is off ({@link #syncAge}). A dead animal keeps the age of its death
 * ({@link #stopAge}).
 *
 * <p>A pass gives the animal its age for vanilla, its stage, its stats and its size, and writes
 * only what changed. The size follows the wanted height in steps ({@link GrowthCurve#sizeMoved}),
 * and only when the body has room: the animal keeps its size under a roof, or goes to a free place
 * beside a wall. An animal that has no room is <em>held</em>: from then on it asks for {@link
 * #HELD_STEP_SHARE} of its adult height at a time, so it fills the room that it has, and grows on
 * in steps when the room gets larger. {@link #commit} is the one place that changes the size.
 *
 * <p>An animal keeps its growth fraction when the growth days of its species change: it knows the
 * growth time that its age belongs to, and the next pass moves its birth ({@link
 * #followGrowthTime}). Only its pace from then on is new. A fully grown animal stays so and keeps
 * the days that it has been an adult ({@link #ageForGrowthTime}): {@link VitiligoWatch} counts
 * them. In the same way an animal keeps its size ratio, and so its body, when the base height of
 * its species changes ({@link #followBaseHeight}).
 *
 * <p>The size, the stage and vanilla's age follow the real fraction. The stats rise in 1,000 steps
 * ({@link GrowthCurve#statFraction}), because each new value is a packet to every player in range.
 *
 * <p>Cost: most passes, of a growing animal too, cost two clock look-ups, one division, one square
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

    /** {@link State#birth}. */
    private static final String BIRTH_STAMP_KEY = "birth_stamp";

    /**
     * Written only for a dead animal: its age at the death. Older saves also have it for a living
     * animal that was saved with growth off.
     */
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
        resolveBirthStamp(animal);
        followGrowthTime(animal);
        // The first pass is the birth of an animal with no stamp: from here on a save keeps it.
        state.stampFromRule = false;
        long ageTicks = syncAge(animal);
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
            // A reload of the species records or the config can change the mass, or its rules, and
            // the step of an animal whose size stays.
            writeMassValues(animal, state);
            writeStepHeight(animal);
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

    /** Server: gives the animal the age of a growth fraction, by the growth time of its species. */
    static void setAge(Dinosaur animal, double fraction) {
        State state = animal.growth();
        state.birth =
                GrowthCurve.birthStampFor(
                        GrowthClock.growingTime(animal.level()),
                        fraction,
                        animal.getSpeciesData().growth().growthDays());
        state.growthTicks = speciesGrowthTicks(animal);
        state.stampFromRule = false;
        syncAge(animal);
    }

    /**
     * Server: when the growth days of the species changed since the last pass, moves the birth so
     * that the animal has the age of {@link #ageForGrowthTime}. An animal that was not loaded has
     * grown at the old pace until now.
     */
    static void followGrowthTime(Dinosaur animal) {
        State state = animal.growth();
        long growthTicks = speciesGrowthTicks(animal);
        if (state.growthTicks != growthTicks) {
            long ageTicks = ageForGrowthTime(ageTicks(animal), state.growthTicks, growthTicks);
            state.birth = GrowthClock.growingTime(animal.level()) - ageTicks;
            state.growthTicks = growthTicks;
            state.stampFromRule = false;
            syncAge(animal);
        }
    }

    /**
     * Returns the age of an animal after the growth time of its species changed. A growing animal
     * keeps its growth fraction. A fully grown one is fully grown in the new time too, and keeps
     * every tick that it has lived since: the fraction stops at 1, so by the fraction alone its
     * days as an adult would start again.
     *
     * @param ageTicks the age before the change, in ticks
     * @param oldGrowthTicks the ticks from birth to adult before the change
     * @param newGrowthTicks the ticks from birth to adult after it
     * @return the new age, in ticks
     */
    public static long ageForGrowthTime(long ageTicks, long oldGrowthTicks, long newGrowthTicks) {
        long adultTicks = ageTicks - oldGrowthTicks;
        return adultTicks >= 0
                ? newGrowthTicks + adultTicks
                : Math.round(GrowthCurve.fractionOfAge(ageTicks, oldGrowthTicks) * newGrowthTicks);
    }

    /**
     * Server: makes the animal older, as if that time had passed. With {@code growth.enabled} off
     * time does not make an animal older, so nothing happens. The next pass syncs the new age.
     */
    static void addAge(Dinosaur animal, long ticks) {
        if (NublarConfig.species().growthEnabled()) {
            animal.growth().birth -= ticks;
        }
    }

    /**
     * Server: gives the two synced values the age of now, and returns it in ticks. While growth is
     * on, that is the birth stamp on the whole clock, which a client knows too; it stays the same
     * until growth goes off. While growth is off, it is the frozen age. So a value changes, and is
     * sent, only at a change of the switch or of the birth.
     */
    private static long syncAge(Dinosaur animal) {
        SynchedEntityData values = animal.getEntityData();
        long ageTicks = ageTicks(animal);
        boolean isGrowing = NublarConfig.species().growthEnabled();
        if (isGrowing || !hasBirthStamp(animal)) {
            values.set(Dinosaur.BIRTH_STAMP, GrowthClock.now(animal.level()) - ageTicks);
        }
        values.set(Dinosaur.FROZEN_AGE, isGrowing ? Dinosaur.NO_FROZEN_AGE : Math.max(0, ageTicks));
        return ageTicks;
    }

    /**
     * Server: freezes the age of an animal that died, for its carcass: a body does not grow. An
     * animal that lives again grows on: its next growth pass takes the frozen age away.
     */
    static void stopAge(Dinosaur animal) {
        if (hasBirthStamp(animal)) {
            animal.getEntityData().set(Dinosaur.FROZEN_AGE, Math.max(0, ageTicks(animal)));
        }
    }

    /** Server: the age of the animal in ticks; a frozen age stands still. */
    static long ageTicks(Dinosaur animal) {
        return GrowthClock.growingTime(animal.level()) - animal.growth().birth;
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
     *
     * <p>Vanilla's search looks at blocks only, so the place that it finds has the same test as the
     * animal's own: a boat or the world border there makes it no place.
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
        Optional<Vec3> place =
                findPlace(animal, ratioOf(animal, state.heightInUse), newRatio)
                        .filter(found -> BodyRoom.hasRoom(animal, newRatio, found));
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
     *
     * <p>A Gallimimus walks by a box that is narrower than its body. When that box touches a wall,
     * the body is in the wall by the difference, so the search goes as much farther to each side.
     */
    private static Optional<Vec3> findPlace(Dinosaur animal, double oldRatio, double newRatio) {
        EntityDimensions oldBox = BodyRoom.standingBox(animal, oldRatio);
        EntityDimensions newBox = BodyRoom.standingBox(animal, newRatio);
        Vec3 oldMiddle = animal.position().add(0, oldBox.height() / 2.0, 0);
        float overhang = animal.adultBodyBox().width() - animal.correctedBaseBox().width();
        double farther = Math.max(0, overhang * newRatio) + SEARCH_MARGIN;
        double wider = Math.max(0, newBox.width() - oldBox.width()) + farther;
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
     * ratio, the box, and what follows from the mass, the box and the size.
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
        writeStepHeight(animal);
    }

    /** The step of the species file at this size, or by the movement box when the file has none. */
    private static void writeStepHeight(Dinosaur animal) {
        double step =
                animal.getSpeciesData()
                        .movement()
                        .adultStepHeightBlocks()
                        .map(adult ->
                                MassRules.speciesStepHeight(adult, BodyMass.sizeRatio(animal)))
                        .orElseGet(() -> MassRules.stepHeight(animal.getBbHeight()));
        DinoNeedsUtils.setBaseValue(animal, Attributes.STEP_HEIGHT, step);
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
     * again, and {@code {Age:-1}} on an egg with no {@code SPAWN_EGG} component must then give a
     * hatchling. An egg with that component has given the animal its birth stamp by then, and the
     * stamp wins over {@code Age} ({@link Dinosaur#applyImplicitComponents}).
     */
    static void save(Dinosaur animal) {
        State state = animal.growth();
        boolean isKnown = !state.stampFromRule && hasBirthStamp(animal);
        long frozenAge = animal.getEntityData().get(Dinosaur.FROZEN_AGE);
        boolean hasDeathAge = isKnown && animal.isDeadOrDying() && frozenAge >= 0;
        NublarSaveContainer container = animal.saveContainer();
        container.put(BIRTH_STAMP_KEY, Codec.LONG, isKnown ? state.birth : null);
        container.put(FROZEN_AGE_KEY, Codec.LONG, hasDeathAge ? frozenAge : null);
        container.put(GROWTH_TICKS_KEY, Codec.LONG, isKnown ? state.growthTicks : null);
        boolean hasSize = isKnown && !Double.isNaN(state.heightInUse);
        container.put(HEIGHT_IN_USE_KEY, Codec.DOUBLE, hasSize ? state.heightInUse : null);
        container.put(BASE_HEIGHT_KEY, Codec.DOUBLE, hasSize ? state.baseHeight : null);
        container.put(HELD_KEY, Codec.BOOL, hasSize && state.held ? true : null);
    }

    /**
     * Takes the growth out of the loaded container; the size waits for {@link #firstSize}. Call it
     * after the health is loaded: a dead animal keeps its age.
     */
    static void load(Dinosaur animal) {
        NublarSaveContainer container = animal.saveContainer();
        State state = animal.growth();
        state.growthTicks = container.get(GROWTH_TICKS_KEY, Codec.LONG).orElse(NO_GROWTH_TICKS);
        Optional<Long> birth = container.get(BIRTH_STAMP_KEY, Codec.LONG);
        if (birth.isPresent()) {
            loadAge(animal, birth.orElseThrow());
        } else {
            SynchedEntityData values = animal.getEntityData();
            values.set(Dinosaur.BIRTH_STAMP, Dinosaur.NO_BIRTH_STAMP);
            values.set(Dinosaur.FROZEN_AGE, Dinosaur.NO_FROZEN_AGE);
        }
        dropSize(animal);
        // After dropSize, which clears it: a held animal goes on in small steps.
        animal.growth().held = container.get(HELD_KEY, Codec.BOOL).orElse(false);
    }

    /** A saved frozen age wins over the birth: it is the age now, however long ago the save was. */
    private static void loadAge(Dinosaur animal, long birth) {
        State state = animal.growth();
        long frozenAge =
                animal.saveContainer()
                        .get(FROZEN_AGE_KEY, Codec.LONG)
                        .orElse(Dinosaur.NO_FROZEN_AGE);
        state.birth = frozenAge >= 0 ? GrowthClock.growingTime(animal.level()) - frozenAge : birth;
        syncAge(animal);
        if (animal.isDeadOrDying()) {
            stopAge(animal);
        }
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
     * What the growth of one animal keeps between two passes. The birth, the height in use, its
     * base height, the growth time and whether the animal is held are saved.
     */
    static final class State {
        private final Runnable changes;

        /**
         * The {@linkplain GrowthClock#growingTime growing time} at the birth: the one source of the
         * age. It has a meaning only for an animal with a birth stamp ({@link #hasBirthStamp}).
         */
        private long birth;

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

        /** The adult height, and the values and the factors that it was computed from. */
        private double adultHeight;

        /** The values of the animal's skin set: each set of each load has an object of its own. */
        private @Nullable SkinProfile adultHeightProfile;

        private @Nullable GeneFactors adultHeightFactors;

        private final VitiligoWatch vitiligoWatch = new VitiligoWatch();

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

        VitiligoWatch vitiligoWatch() {
            return this.vitiligoWatch;
        }

        /** {@link GenomeEffects}: a stat got a new value outside of a pass. */
        void markRefreshDue() {
            this.refreshDue = true;
        }

        /**
         * The height of the animal's skin set, or else of its species, × the size factor, inside
         * the height range of the same; cached.
         */
        private double adultHeight(Dinosaur animal) {
            SkinProfile profile = animal.skinProfile();
            GeneFactors factors = animal.geneFactors();
            if (profile != this.adultHeightProfile || factors != this.adultHeightFactors) {
                SpeciesData.Growth growth = profile.growth();
                this.adultHeight =
                        MassRules.adultHeight(
                                growth.baseHeightBlocks(),
                                factors.factor(GeneInit.SIZE.get()),
                                limit(growth.heightRangeMin()),
                                limit(growth.heightRangeMax()));
                this.adultHeightProfile = profile;
                this.adultHeightFactors = factors;
            }
            return this.adultHeight;
        }

        private static OptionalDouble limit(Optional<Double> blocks) {
            return blocks.isPresent() ? OptionalDouble.of(blocks.get()) : OptionalDouble.empty();
        }
    }
}
