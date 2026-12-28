// Data table: no file length reminder.
package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.NeedState;
import net.dumbcode.projectnublar.entity.dinosaur.NublarSaveContainer;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The list of every key that {@link Dinosaur#saveOwnData} writes (F2.1, BD-34 row G134a), with
 * values for a save and a load. {@link DinosaurRoundTripGameTests} runs over it, and the unit test
 * {@code DinosaurFieldsTest} holds it against the fields of the animal.
 *
 * <p>A new saved key needs one case here: {@link #atRoot} for a key at the root of the save, {@link
 * #inContainer} for one in the compound {@link NublarSaveContainer#KEY}. A path is the key, or
 * {@code projectnublar.<key>}.
 *
 * <p>The animal of a case is a Velociraptor at the growth fraction {@link #FRACTION} that has not
 * ticked. Its numbers below come from its species file: 2.1 blocks high and 29 growth days.
 */
public final class RoundTripCases {
    /** The growth fraction of the animal that is saved: an infant, 0.32 of the adult height. */
    static final double FRACTION = 0.25;

    private static final String IN_CONTAINER = NublarSaveContainer.KEY + ".";

    private static final double RAPTOR_BASE_HEIGHT = 2.1;
    private static final long RAPTOR_GROWTH_TICKS = 696_000;
    private static final double INFANT_SHARE = 0.32;
    private static final double TYRANNOSAURUS_BASE_HEIGHT = 4.0;
    private static final int TYRANNOSAURUS_HUNGER = 80;
    private static final int TYRANNOSAURUS_THIRST = 70;

    /** The maximum of both bars in a save with no such key. */
    private static final int OLD_BAR_MAXIMUM = 100;

    /** Rounds what a reader computes, in blocks, so that it can be compared with equals. */
    private static final double ROUNDING = 1.0E6;

    private static final UUID SOME_ID = UUID.fromString("6f1d3c52-8a0b-4c7e-9d21-5b3e7a904c18");

    private RoundTripCases() {
        throw new AssertionError("No RoundTripCases instances");
    }

    /**
     * One saved value: how a test sets it, reads it and which values it uses.
     *
     * @param <V> the type of the value, with an {@code equals} by content
     * @param keyPaths the paths that hold the value; more than one for a value in parts
     * @param samples the values to save, the first one not the default
     * @param absent the value after a load with none of the keys; it takes the loaded animal
     * @param setter gives the animal the value
     * @param reader reads the value of an animal that has not ticked
     * @param savedAs the species of the animal that is saved; the loaded one is a Velociraptor
     */
    record Case<V>(
            List<String> keyPaths,
            List<V> samples,
            Function<Dinosaur, V> absent,
            BiConsumer<Dinosaur, V> setter,
            Function<Dinosaur, V> reader,
            Supplier<? extends EntityType<? extends Dinosaur>> savedAs) {
        Case {
            keyPaths = List.copyOf(keyPaths);
            samples = List.copyOf(samples);
            Objects.requireNonNull(absent, "absent");
            Objects.requireNonNull(setter, "setter");
            Objects.requireNonNull(reader, "reader");
            Objects.requireNonNull(savedAs, "savedAs");
        }

        /** Gives the animal the first sample. */
        void setFirst(Dinosaur animal) {
            this.setter.accept(animal, this.samples.getFirst());
        }

        @Override
        public String toString() {
            return String.join(", ", this.keyPaths);
        }
    }

    /** Returns every case. Setting the first sample of each on one animal keeps them all. */
    static List<Case<?>> all() {
        return Stream.of(genomeAndNeeds(), bodyAndGrowth()).<Case<?>>flatMap(List::stream).toList();
    }

    /** The genome with the hidden colours, the need values and the counts of the days. */
    private static List<Case<?>> genomeAndNeeds() {
        return List.of(
                atRoot(
                        "dino_data",
                        List.of(genome()),
                        new DinoData(),
                        Dinosaur::setDinoData,
                        Dinosaur::getDinoData),
                atRoot(
                        "hidden_colours",
                        List.of(new HiddenColours(Map.of(VariantLayer.ownSet("base"), 0x12_34_56))),
                        HiddenColours.NONE,
                        Dinosaur::setHiddenColours,
                        Dinosaur::hiddenColours),
                hungerBar(),
                thirstBar(),
                barMaximum(
                        "hunger_max",
                        TYRANNOSAURUS_HUNGER,
                        NeedState::setHunger,
                        animal -> animal.needs().getHunger() / DinoNeedsUtils.getMaxHunger(animal)),
                barMaximum(
                        "thirst_max",
                        TYRANNOSAURUS_THIRST,
                        NeedState::setThirst,
                        animal -> animal.needs().getThirst() / DinoNeedsUtils.getMaxThirst(animal)),
                need("stamina_bar", 23F, NeedState::setStamina, NeedState::getStamina),
                need("social_bar", 24F, NeedState::setSocial, NeedState::getSocial),
                need("trust_threshold", 25F, NeedState::setTamingScore, NeedState::getTamingScore),
                need("dino_vision", 26F, NeedState::setVision, NeedState::getVision),
                need("dino_aggression", 27F, NeedState::setAggression, NeedState::getAggression),
                need("dino_fertility", 28F, NeedState::setFertility, NeedState::getFertility),
                need("dino_domesticity", 29F, NeedState::setDomesticity, NeedState::getDomesticity),
                need("dino_size", 30F, NeedState::setSize, NeedState::getSize),
                need(
                        "dino_intelligence",
                        31F,
                        NeedState::setIntelligence,
                        NeedState::getIntelligence),
                need("dino_immunity", 32F, NeedState::setImmunity, NeedState::getImmunity),
                withNoAccessor("day_count", Codec.INT, 7, 0),
                withNoAccessor(
                        "hunger_times", Codec.LONG.listOf(), List.of(6000L, 9000L), List.of()),
                withNoAccessor("thirst_times", Codec.LONG.listOf(), List.of(7000L), List.of()),
                daysWithout("days_without_food", 2, MemoryModuleTypeInit.DAYS_SINCE_LAST_FED),
                daysWithout("days_without_water", 1, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK));
    }

    /** The size mode, the head and the ids at the root, and every key of the container. */
    private static List<Case<?>> bodyAndGrowth() {
        return List.of(
                stage("baby_age_boolean", Dinosaur.BABY_DATA_ID),
                stage("juvenile_age_boolean", Dinosaur.JUVENILE_DATA_ID),
                stage("sub_adult_age_boolean", Dinosaur.SUB_ADULT_DATA_ID),
                stage("adult_age_boolean", Dinosaur.ADULT_DATA_ID),
                // The config decides for an animal with no saved mode; its default is true.
                synced("scale_mode", Dinosaur.SCALE_MODE, List.of(false, true), true),
                atRoot(
                        "WaterTired",
                        List.of(true),
                        false,
                        Dinosaur::setWaterTired,
                        Dinosaur::isWaterTired),
                id("mate_uuid", Dinosaur.DINO_MATE),
                id("family_uuid", Dinosaur.DINO_FAMILY_UUID),
                birthStamp(),
                ageAtDeath(),
                note("death_game_time", Codec.LONG, List.of(5000L)),
                growthTicks(),
                heightInUse(),
                baseHeight(),
                held(),
                inContainer(
                        "died_cooked",
                        List.of(true),
                        false,
                        (animal, value) ->
                                reload(
                                        animal,
                                        saved -> container(saved).putBoolean("died_cooked", value)),
                        Dinosaur::diedCooked),
                synced(IN_CONTAINER + "swimming", Dinosaur.IS_SWIMMING_STATE, List.of(true), false),
                hatchPosition(),
                note("herd", UUIDUtil.CODEC, List.of(SOME_ID)),
                note("herd_former", UUIDUtil.CODEC, List.of(SOME_ID)),
                note("herd_former_since", Codec.LONG, List.of(5000L)),
                note("herd_former_merged", Codec.BOOL, List.of(true)),
                note("herd_social_factor", Codec.DOUBLE, List.of(1.25)),
                note("herd_apart_since", Codec.LONG, List.of(5000L)),
                note("herd_size", Codec.INT, List.of(12)),
                note("herd_size_at", Codec.LONG, List.of(5000L)),
                note("herd_reserved_since", Codec.LONG, List.of(5000L)),
                raisedBy(),
                note("companion", UUIDUtil.CODEC, List.of(SOME_ID)),
                note("companion_apart_since", Codec.LONG, List.of(5000L)));
    }

    /** Returns the paths of all cases, each a root key or {@code projectnublar.<key>}. */
    public static Set<String> keyPaths() {
        return all().stream()
                .flatMap(saved -> saved.keyPaths().stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    // The cases that need more than one line.

    /**
     * Returns a new genome with a value that is not the default in each saved field. The gene comes
     * from the saved form, by its name, so a unit test, which has no gene registry, gets no gene.
     */
    public static DinoData genome() {
        CompoundTag genes = new CompoundTag();
        genes.putDouble("speed", 10);
        CompoundTag savedForm = new CompoundTag();
        savedForm.put("genes", genes);
        DinoData genome =
                DinoData.CODEC
                        .parse(NbtOps.INSTANCE, savedForm)
                        .getOrThrow()
                        .withGenderChoice(GenderChoice.MALE, true)
                        .withSourceDrive(SOME_ID)
                        .withLayerColours(
                                Map.of(VariantLayer.ownSet("base"), LayerColour.of(0x65_43_21)));
        genome.setBaseDino(EntityTypes.COW);
        genome.setBasePercentage(60);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.CHICKEN, null), 40);
        genome.setIncubationProgress(0.5);
        genome.setIncubationTimeLeft(40);
        return genome;
    }

    private static Case<Float> hungerBar() {
        return new Case<>(
                List.of("hunger_bar"),
                List.of(21F, 0F),
                DinoNeedsUtils::getMaxHunger,
                (animal, value) -> animal.needs().setHunger(value),
                animal -> animal.needs().getHunger(),
                EntityInit.VELOCIRAPTOR);
    }

    private static Case<Float> thirstBar() {
        return new Case<>(
                List.of("thirst_bar"),
                List.of(22F, 0F),
                DinoNeedsUtils::getMaxThirst,
                (animal, value) -> animal.needs().setThirst(value),
                animal -> animal.needs().getThirst(),
                EntityInit.VELOCIRAPTOR);
    }

    /**
     * The maximum that a saved bar belongs to. A load gives the bar the same share of the maximum
     * of the species now, so the case saves a Tyrannosaurus with half a bar and loads it as a
     * Velociraptor: the share of the new bar shows which maximum the load took.
     *
     * @param key the key of the maximum
     * @param maximum the maximum of a Tyrannosaurus
     * @param setter sets the bar
     * @param share reads the bar as a share of the maximum of the animal
     */
    private static Case<Integer> barMaximum(
            String key,
            int maximum,
            BiConsumer<NeedState, Float> setter,
            Function<Dinosaur, Float> share) {
        float savedBar = maximum / 2F;
        return new Case<>(
                List.of(key),
                List.of(maximum),
                animal -> OLD_BAR_MAXIMUM,
                (animal, value) -> setter.accept(animal.needs(), savedBar),
                animal -> Math.round(savedBar / share.apply(animal)),
                EntityInit.TYRANNOSAURUS_REX);
    }

    /**
     * The growing time at the birth. With no stamp an animal that vanilla calls a baby, as this
     * one, is born at the load. The synced stamp is later by the ticks with growth off.
     */
    private static Case<Long> birthStamp() {
        return new Case<>(
                List.of(IN_CONTAINER + "birth_stamp"),
                List.of(-123_456_789L, 0L, 4321L),
                animal -> GrowthClock.growingTime(animal.level()),
                (animal, value) ->
                        reload(animal, saved -> container(saved).putLong("birth_stamp", value)),
                animal ->
                        animal.getEntityData().get(Dinosaur.BIRTH_STAMP)
                                - GrowthClock.now(animal.level())
                                + GrowthClock.growingTime(animal.level()),
                EntityInit.VELOCIRAPTOR);
    }

    /**
     * The age of a dead animal, in ticks. With no such key a load takes the age by the birth stamp:
     * {@link #FRACTION} of 29 days. A living animal saves no such key.
     */
    private static Case<Long> ageAtDeath() {
        return inContainer(
                "frozen_age",
                List.of(5000L),
                Math.round(FRACTION * RAPTOR_GROWTH_TICKS),
                (animal, value) -> {
                    animal.setHealth(0);
                    animal.getEntityData().set(Dinosaur.FROZEN_AGE, value);
                },
                animal -> animal.getEntityData().get(Dinosaur.FROZEN_AGE));
    }

    /**
     * The growth time that the age belongs to: 45 days in place of the 29 of the species. The
     * growth fraction of a loaded animal shows it, before its first pass follows the species.
     */
    private static Case<Long> growthTicks() {
        return inContainer(
                "growth_ticks",
                List.of(1_080_000L),
                RAPTOR_GROWTH_TICKS,
                (animal, value) ->
                        reload(animal, saved -> container(saved).putLong("growth_ticks", value)),
                animal ->
                        Math.round(
                                (GrowthClock.now(animal.level())
                                                - animal.getEntityData().get(Dinosaur.BIRTH_STAMP))
                                        / animal.getGrowthFraction()));
    }

    /** A height that the age does not give, as an animal has that grew under a low roof. */
    private static Case<Double> heightInUse() {
        return inContainer(
                "height_in_use",
                List.of(1.5, 0.25),
                rounded(RAPTOR_BASE_HEIGHT * INFANT_SHARE),
                (animal, value) ->
                        reload(animal, saved -> container(saved).putDouble("height_in_use", value)),
                animal -> rounded(BodyMass.heightBlocks(animal)));
    }

    /**
     * The base height that the saved height belongs to. A load changes the height to the base
     * height of the species now, so the case saves a Tyrannosaurus and loads it as a Velociraptor:
     * the new height shows which base height the load took. The setter has nothing to do.
     */
    private static Case<Double> baseHeight() {
        double savedHeight = TYRANNOSAURUS_BASE_HEIGHT * INFANT_SHARE;
        return new Case<>(
                List.of(IN_CONTAINER + "base_height"),
                List.of(TYRANNOSAURUS_BASE_HEIGHT),
                animal -> RAPTOR_BASE_HEIGHT,
                (animal, value) -> {},
                animal -> rounded(savedHeight * RAPTOR_BASE_HEIGHT / BodyMass.heightBlocks(animal)),
                EntityInit.TYRANNOSAURUS_REX);
    }

    /** An animal that has had no room for its whole size, and grows in small steps from then on. */
    private static Case<Boolean> held() {
        return inContainer(
                "held",
                List.of(true),
                false,
                (animal, value) ->
                        reload(animal, saved -> container(saved).putBoolean("held", value)),
                animal ->
                        ownData(animal)
                                .getCompoundOrEmpty(NublarSaveContainer.KEY)
                                .getBooleanOr("held", false));
    }

    /** The place where a lab hatchling hatched. */
    private static Case<Optional<GlobalPos>> hatchPosition() {
        return note(
                "hatch_pos",
                GlobalPos.CODEC,
                List.of(
                        GlobalPos.of(Level.OVERWORLD, new BlockPos(-17, 64, -3)),
                        GlobalPos.of(Level.OVERWORLD, new BlockPos(0, 64, 0)),
                        GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO),
                        GlobalPos.of(Level.NETHER, new BlockPos(120, 70, 45))));
    }

    /** The player who placed the egg. With no key nobody gets the advancement. */
    private static Case<Optional<UUID>> raisedBy() {
        return note("raised_by", UUIDUtil.CODEC, List.of(SOME_ID));
    }

    // The kinds of cases.

    private static <V> Case<V> atRoot(
            String path,
            List<V> samples,
            V absent,
            BiConsumer<Dinosaur, V> setter,
            Function<Dinosaur, V> reader) {
        return new Case<>(
                List.of(path), samples, animal -> absent, setter, reader, EntityInit.VELOCIRAPTOR);
    }

    private static <V> Case<V> inContainer(
            String key,
            List<V> samples,
            V absent,
            BiConsumer<Dinosaur, V> setter,
            Function<Dinosaur, V> reader) {
        return atRoot(IN_CONTAINER + key, samples, absent, setter, reader);
    }

    /** A value that lives only in the save container, with no field of the animal. */
    private static <T> Case<Optional<T>> note(String key, Codec<T> codec, List<T> samples) {
        return inContainer(
                key,
                samples.stream().map(Optional::of).toList(),
                Optional.empty(),
                (animal, value) -> animal.saveContainer().put(key, codec, value.orElse(null)),
                animal -> animal.saveContainer().get(key, codec));
    }

    private static <V> Case<V> synced(
            String path, EntityDataAccessor<V> value, List<V> samples, V absent) {
        return atRoot(
                path,
                samples,
                absent,
                (animal, sample) -> animal.getEntityData().set(value, sample),
                animal -> animal.getEntityData().get(value));
    }

    /** A flag of the growth stage. Both values, because a new animal already has the adult flag. */
    private static Case<Boolean> stage(String key, EntityDataAccessor<Boolean> flag) {
        return synced(key, flag, List.of(true, false), false);
    }

    private static Case<Optional<UUID>> id(String key, EntityDataAccessor<Optional<UUID>> value) {
        return synced(key, value, List.of(Optional.of(SOME_ID)), Optional.empty());
    }

    /** A need value: 0 with no key; the first tick then fills the stamina bar. */
    private static Case<Float> need(
            String key,
            float sample,
            BiConsumer<NeedState, Float> setter,
            Function<NeedState, Float> reader) {
        return atRoot(
                key,
                List.of(sample),
                0F,
                (animal, value) -> setter.accept(animal.needs(), value),
                animal -> reader.apply(animal.needs()));
    }

    /**
     * A value of a private field with no accessor. The setter loads it, and the reader takes it out
     * of what the loaded animal itself writes. The save writes it from the field, so a load that
     * does not read the key gives the default here.
     */
    private static <V> Case<V> withNoAccessor(String key, Codec<V> codec, V sample, V absent) {
        return atRoot(
                key,
                List.of(sample),
                absent,
                (animal, value) ->
                        reload(
                                animal,
                                saved ->
                                        saved.put(
                                                key,
                                                codec.encodeStart(NbtOps.INSTANCE, value)
                                                        .getOrThrow())),
                animal -> written(animal, key, codec).orElseThrow());
    }

    /**
     * A count of days, which is a memory of the brain. The first tick after a load sets the memory;
     * until then only the save of the loaded animal shows the count.
     */
    private static Case<Optional<Integer>> daysWithout(
            String key, int sample, Supplier<MemoryModuleType<Integer>> memory) {
        return atRoot(
                key,
                List.of(Optional.of(sample)),
                Optional.empty(),
                (animal, value) -> BrainUtil.setMemory(animal, memory.get(), value.orElse(null)),
                animal -> written(animal, key, Codec.INT));
    }

    // Saves.

    /** Returns what {@link Dinosaur#saveOwnData} writes for an animal. */
    static CompoundTag ownData(Dinosaur animal) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, animal.registryAccess());
        animal.saveOwnData(output);
        return output.buildResult();
    }

    private static <V> Optional<V> written(Dinosaur animal, String key, Codec<V> codec) {
        Tag value = ownData(animal).get(key);
        return value == null ? Optional.empty() : codec.parse(NbtOps.INSTANCE, value).result();
    }

    /** Saves an animal, changes the save and loads it into the same animal. */
    private static void reload(Dinosaur animal, Consumer<CompoundTag> change) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, animal.registryAccess());
        animal.saveWithoutId(output);
        CompoundTag saved = output.buildResult();
        change.accept(saved);
        animal.load(
                TagValueInput.create(ProblemReporter.DISCARDING, animal.registryAccess(), saved));
    }

    private static CompoundTag container(CompoundTag saved) {
        return saved.getCompound(NublarSaveContainer.KEY).orElseThrow();
    }

    private static double rounded(double blocks) {
        return Math.round(blocks * ROUNDING) / ROUNDING;
    }
}
