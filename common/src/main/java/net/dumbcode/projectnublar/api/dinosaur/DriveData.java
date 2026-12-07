package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What a storage drive (Hard Drive, SSD) holds: the DNA percent of each species or variant, the
 * biome-group share and the hatched and failed egg counts of each species, and the tropical-fish
 * colours sampled.
 *
 * <p>An id is {@link DNAData#createStorageKey} of an entity type and its variant, so each variant
 * (a parrot colour, a cat breed) has an entry of its own. A percent is a whole number of hundredths
 * of a percent, 0 to {@link #FULL_HUNDREDTHS}, so that sums and the cap are exact.
 *
 * <p>The drive's {@link DataComponentInit#DISK_STORAGE} component. Immutable and thread-safe: one
 * value is shared by every copy of the stack, so every {@code with} method returns a new value. Two
 * values are equal when all their recorded values are equal. No argument may be null unless it is
 * marked {@code @Nullable}.
 */
public final class DriveData {
    /** A full entry, 100 %, in hundredths of a percent. */
    public static final int FULL_HUNDREDTHS = 10_000;

    private static final double HUNDREDTHS_PER_PERCENT = 100.0;

    /** Every dye colour but black, in dye order: the 15 colours that the colour gene needs. */
    public static final List<DyeColor> GENE_COLOURS =
            DyeColor.VALUES.stream().filter(colour -> colour != DyeColor.BLACK).toList();

    /** The name of the colour gene ({@code GeneInit.COLOR}), a frozen contract. */
    private static final String COLOUR_GENE = "color";

    private static final String SPECIES_KEY = "species";
    private static final String FISH_COLOURS_KEY = "fish_colours";

    /** The M0.P2 port's key: storage key to a whole {@link DNAData} sample. Read, never written. */
    private static final String OLD_ENTRIES_KEY = "entries";

    private static final String ID_KEY = "id";
    private static final String DNA_KEY = "dna";
    private static final String VARIANT_KEY = "variant";
    private static final String HUNDREDTHS_KEY = "hundredths";
    private static final String BIOMES_KEY = "biomes";
    private static final String HATCHED_KEY = "hatched";
    private static final String FAILED_KEY = "failed";

    /**
     * The sync id of each biome group: its index in this list, kept apart from the enum's order. A
     * new group goes at the end, and no group moves.
     */
    private static final List<BiomeGroup> BIOME_SYNC_IDS =
            List.of(
                    BiomeGroup.DESERT,
                    BiomeGroup.BADLANDS,
                    BiomeGroup.PLAINS,
                    BiomeGroup.FOREST,
                    BiomeGroup.TAIGA,
                    BiomeGroup.HILLS,
                    BiomeGroup.SWAMP,
                    BiomeGroup.RIVER,
                    BiomeGroup.CAVES);

    private static final Codec<BiomeGroup> BIOME_GROUP_CODEC =
            StringRepresentable.fromEnum(BiomeGroup::values);

    private static final Codec<VariantDna> VARIANT_DNA_CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Codec.STRING
                                            .optionalFieldOf(VARIANT_KEY)
                                            .forGetter(VariantDna::variant),
                                    Codec.intRange(0, FULL_HUNDREDTHS)
                                            .fieldOf(HUNDREDTHS_KEY)
                                            .forGetter(VariantDna::hundredths))
                            .apply(instance, VariantDna::new));

    private static final Codec<SavedSpecies> SPECIES_CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Identifier.CODEC.fieldOf(ID_KEY).forGetter(SavedSpecies::id),
                                    VARIANT_DNA_CODEC
                                            .listOf()
                                            .optionalFieldOf(DNA_KEY, List.of())
                                            .forGetter(SavedSpecies::dna),
                                    Codec.unboundedMap(
                                                    BIOME_GROUP_CODEC, ExtraCodecs.NON_NEGATIVE_INT)
                                            .optionalFieldOf(BIOMES_KEY, Map.of())
                                            .forGetter(SavedSpecies::biomeHundredths),
                                    ExtraCodecs.NON_NEGATIVE_INT
                                            .optionalFieldOf(HATCHED_KEY, 0)
                                            .forGetter(SavedSpecies::hatched),
                                    ExtraCodecs.NON_NEGATIVE_INT
                                            .optionalFieldOf(FAILED_KEY, 0)
                                            .forGetter(SavedSpecies::failed))
                            .apply(instance, SavedSpecies::new));

    /** A sample of the old form with its saved id: {@link DNAData} reads an unknown id as a pig. */
    private static final Codec<OldSample> OLD_SAMPLE_CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Identifier.CODEC
                                            .optionalFieldOf(DNAData.ENTITY_TYPE_KEY)
                                            .forGetter(OldSample::id),
                                    MapCodec.assumeMapUnsafe(DNAData.CODEC)
                                            .forGetter(OldSample::sample))
                            .apply(instance, OldSample::new));

    /**
     * The saved form: the root {@code version}, then {@code species}, a list of each species with
     * its entries by variant, its biome-group DNA and its egg counts, and {@code fish_colours}.
     * Empty parts are left out. The read also takes the {@code entries} map of whole DNA samples
     * that the M0.P2 port wrote, and adds each sample as {@link #withSample} does. In both forms
     * the read passes a saved id through {@link IdRedirects#species(Identifier)}, and leaves out a
     * species that the game does not have (its mod is gone) with one warning, so that the drive
     * keeps the rest.
     */
    public static final Codec<DriveData> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Codec.INT
                                            .optionalFieldOf(SaveVersion.KEY, 0)
                                            .forGetter(drive -> SaveVersion.CURRENT),
                                    SPECIES_CODEC
                                            .listOf()
                                            .optionalFieldOf(SPECIES_KEY, List.of())
                                            .forGetter(DriveData::toSavedSpecies),
                                    DyeColor.CODEC
                                            .listOf()
                                            .optionalFieldOf(FISH_COLOURS_KEY, List.of())
                                            .forGetter(drive -> List.copyOf(drive.fishColours)),
                                    Codec.unboundedMap(Codec.STRING, OLD_SAMPLE_CODEC)
                                            .optionalFieldOf(OLD_ENTRIES_KEY, Map.of())
                                            .forGetter(drive -> Map.of()))
                            .apply(instance, DriveData::decoded));

    private static final StreamCodec<ByteBuf, Integer> HUNDREDTHS_STREAM =
            ByteBufCodecs.VAR_INT.map(
                    value -> checkedOnRead(value, FULL_HUNDREDTHS), value -> value);
    private static final StreamCodec<ByteBuf, Integer> COUNT_STREAM =
            ByteBufCodecs.VAR_INT.map(
                    value -> checkedOnRead(value, Integer.MAX_VALUE), value -> value);
    private static final StreamCodec<ByteBuf, BiomeGroup> BIOME_GROUP_STREAM =
            ByteBufCodecs.idMapper(DriveData::biomeGroupOfSyncId, DriveData::syncIdOf);

    private static final StreamCodec<ByteBuf, VariantDna> VARIANT_DNA_STREAM =
            StreamCodec.composite(
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8),
                    VariantDna::variant,
                    HUNDREDTHS_STREAM,
                    VariantDna::hundredths,
                    VariantDna::new);

    private static final StreamCodec<ByteBuf, Map<BiomeGroup, Integer>> BIOMES_STREAM =
            ByteBufCodecs.map(
                    size -> new EnumMap<>(BiomeGroup.class),
                    BIOME_GROUP_STREAM,
                    COUNT_STREAM,
                    BIOME_SYNC_IDS.size());

    private static final StreamCodec<RegistryFriendlyByteBuf, SpeciesRecord> SPECIES_STREAM =
            StreamCodec.composite(
                    EntityType.STREAM_CODEC,
                    SpeciesRecord::species,
                    boundedList(VARIANT_DNA_STREAM),
                    SpeciesRecord::dna,
                    BIOMES_STREAM,
                    SpeciesRecord::biomeHundredths,
                    COUNT_STREAM,
                    SpeciesRecord::hatched,
                    COUNT_STREAM,
                    SpeciesRecord::failed,
                    SpeciesRecord::new);

    /**
     * The synced form, with no NBT: the species as registry ids, each with its entries (variant
     * text and hundredths), its biome-group DNA and its egg counts, all as var-ints; then the fish
     * colours by dye id. A species and its id are sent once, not once for each variant.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, DriveData> STREAM_CODEC =
            StreamCodec.composite(
                    boundedList(SPECIES_STREAM),
                    DriveData::toSpeciesRecords,
                    DyeColor.STREAM_CODEC.apply(ByteBufCodecs.list(DyeColor.values().length)),
                    drive -> List.copyOf(drive.fishColours),
                    DriveData::fromRecords);

    /** A drive with nothing on it: what a drive without the component holds. */
    public static final DriveData EMPTY =
            new DriveData(Map.of(), Map.of(), EnumSet.noneOf(DyeColor.class));

    /** Id to entry, in the order the ids were added; a loaded drive has them species by species. */
    private final Map<String, Entry> entries;

    /** Species to its biome-group DNA and egg counts; a species with none has no tally. */
    private final Map<EntityType<?>, SpeciesTally> tallies;

    private final Set<DyeColor> fishColours;

    /** Takes the given collections as they are: each caller passes new ones or this value's own. */
    private DriveData(
            Map<String, Entry> entries,
            Map<EntityType<?>, SpeciesTally> tallies,
            Set<DyeColor> fishColours) {
        this.entries = Collections.unmodifiableMap(entries);
        this.tallies = Collections.unmodifiableMap(tallies);
        if (fishColours.contains(DyeColor.BLACK)) {
            throw new IllegalArgumentException(
                    "black is not a recorded fish colour: " + fishColours);
        }
        this.fishColours = Collections.unmodifiableSet(fishColours);
    }

    /**
     * Returns the drive data of {@code stack}; {@link #EMPTY} when the stack has no {@link
     * DataComponentInit#DISK_STORAGE}.
     */
    public static DriveData fromStack(ItemStack stack) {
        return stack.getOrDefault(DataComponentInit.DISK_STORAGE.get(), EMPTY);
    }

    /**
     * Stores this value as the {@link DataComponentInit#DISK_STORAGE} of {@code stack}; it is
     * immutable, so no copy is needed.
     */
    public void saveTo(ItemStack stack) {
        stack.set(DataComponentInit.DISK_STORAGE.get(), this);
    }

    /**
     * Returns the DNA of the entry {@code id} in hundredths of a percent; 0 when the drive has no
     * such entry.
     */
    public int percentHundredths(String id) {
        Entry entry = entries.get(id);
        return entry == null ? 0 : entry.percentHundredths();
    }

    /**
     * Returns the DNA of the entry {@code id} in percent, 0 to 100; 0 when the drive has no such
     * entry.
     */
    public double percent(String id) {
        return percentHundredths(id) / HUNDREDTHS_PER_PERCENT;
    }

    /**
     * Returns the ids of the entries, read only, in the order they were added; a loaded or synced
     * drive lists them species by species.
     */
    public Set<String> ids() {
        return entries.keySet();
    }

    /**
     * Returns the entry {@code id}, or null when the drive has none. Null, not an {@code Optional}:
     * screens read entries in every frame.
     */
    public @Nullable Entry entry(String id) {
        return entries.get(id);
    }

    /**
     * Returns the DNA of {@code species} in hundredths of a percent: the sum of its variants, at
     * most {@link #FULL_HUNDREDTHS}; 0 when the drive has no entry of it.
     */
    public int speciesHundredths(EntityType<?> species) {
        long total = 0;
        for (Entry entry : entries.values()) {
            if (entry.entityType() == species) {
                total += entry.percentHundredths();
            }
        }
        return (int) Math.min(FULL_HUNDREDTHS, total);
    }

    /** Returns the tropical-fish colours sampled, read only; black is never one of them. */
    public Set<DyeColor> fishColours() {
        return fishColours;
    }

    /** Returns true for the gene that fish colours complete, not animals. */
    public static boolean isColourGene(Genes.Gene gene) {
        return COLOUR_GENE.equals(gene.name());
    }

    /**
     * Returns the share of each biome group in the DNA of {@code species} that came with a biome
     * group, by the DNA it added. The shares sum to 1. Empty when no sample of the species had a
     * biome group. Read only.
     */
    public Map<BiomeGroup, Double> biomeShare(EntityType<?> species) {
        Map<BiomeGroup, Integer> dna = tally(species).biomeHundredths();
        long total = 0;
        for (int hundredths : dna.values()) {
            total += hundredths;
        }
        if (total == 0) {
            return Map.of();
        }
        Map<BiomeGroup, Double> share = new EnumMap<>(BiomeGroup.class);
        for (Map.Entry<BiomeGroup, Integer> group : dna.entrySet()) {
            share.put(group.getKey(), group.getValue() / (double) total);
        }
        return Collections.unmodifiableMap(share);
    }

    /**
     * Returns how complete {@code gene} is, as a fraction: 1 is complete. For the colour gene: the
     * fish colours sampled ÷ 15 (black never counts). For any other gene: the sum of the DNA of the
     * {@code donors} ÷ the donor count; 0 when the gene has no donor. The variants of a donor add
     * up, to 100 % at most ({@link #speciesHundredths}), so a gene is complete only when each of
     * its donors is.
     *
     * @param gene the gene
     * @param donors the species that give the gene
     */
    public double geneCompletion(Genes.Gene gene, Collection<EntityType<?>> donors) {
        Objects.requireNonNull(donors, "donors");
        if (isColourGene(gene)) {
            return fishColours.size() / (double) GENE_COLOURS.size();
        }
        if (donors.isEmpty()) {
            return 0;
        }
        long total = 0;
        for (EntityType<?> donor : donors) {
            total += speciesHundredths(donor);
        }
        return total / (double) FULL_HUNDREDTHS / donors.size();
    }

    /** Returns how many eggs of {@code species} hatched from this drive's DNA. */
    public int hatched(EntityType<?> species) {
        return tally(species).hatched();
    }

    /** Returns how many eggs of {@code species} failed. */
    public int failed(EntityType<?> species) {
        return tally(species).failed();
    }

    /**
     * Returns this drive with the DNA of {@code sample} added. The sample's fraction, rounded half
     * up once to whole hundredths of a percent, goes onto the entry of its species and variant,
     * capped at {@link #FULL_HUNDREDTHS}. The DNA that the entry gained also goes onto the sample's
     * biome group, when it has one, under its species. Each fish colour of the sample that is not
     * black is recorded. The sample's state is not kept: an entry always names its species, so
     * sequencing identifies an amber sample.
     *
     * @param sample the sample; it is read, not kept
     * @throws NullPointerException when the sample has no entity type
     */
    public DriveData withSample(DNAData sample) {
        EntityType<?> species =
                Objects.requireNonNull(sample.getEntityType(), "sample entity type");
        String variant = sample.getVariant();
        String id = DNAData.createStorageKey(species, variant);
        int before = percentHundredths(id);
        int after = Math.min(FULL_HUNDREDTHS, before + toHundredths(sample.getDnaPercentage()));

        Map<String, Entry> changedEntries = new LinkedHashMap<>(entries);
        changedEntries.put(id, new Entry(species, variant, after));

        Map<EntityType<?>, SpeciesTally> changedTallies = tallies;
        BiomeGroup group = sample.getBiomeGroup();
        if (group != null && after > before) {
            changedTallies = new LinkedHashMap<>(tallies);
            changedTallies.put(species, tally(species).withBiomeDna(group, after - before));
        }

        Set<DyeColor> changedColours = EnumSet.noneOf(DyeColor.class);
        changedColours.addAll(fishColours);
        addFishColour(changedColours, sample.gettFish1());
        addFishColour(changedColours, sample.gettFish2());
        return new DriveData(changedEntries, changedTallies, changedColours);
    }

    /** Returns this drive with one more hatched egg of {@code species}. */
    public DriveData withHatch(EntityType<?> species) {
        return withTally(species, tally(species).withHatch());
    }

    /** Returns this drive with one more failed egg of {@code species}. */
    public DriveData withFailedEgg(EntityType<?> species) {
        return withTally(species, tally(species).withFailedEgg());
    }

    /**
     * Returns this drive with {@code colour} recorded; black adds nothing. {@link #withSample}
     * records a sample's colours. Package-private for the tests: no sample can carry a colour until
     * tropical-fish samples keep theirs.
     */
    DriveData withFishColour(DyeColor colour) {
        Set<DyeColor> changed = EnumSet.noneOf(DyeColor.class);
        changed.addAll(fishColours);
        addFishColour(changed, colour);
        return new DriveData(entries, tallies, changed);
    }

    private static void addFishColour(Set<DyeColor> colours, DyeColor colour) {
        if (colour != DyeColor.BLACK) {
            colours.add(colour);
        }
    }

    private SpeciesTally tally(EntityType<?> species) {
        return tallies.getOrDefault(Objects.requireNonNull(species, "species"), SpeciesTally.NONE);
    }

    private DriveData withTally(EntityType<?> species, SpeciesTally tally) {
        Map<EntityType<?>, SpeciesTally> changed = new LinkedHashMap<>(tallies);
        changed.put(species, tally);
        return new DriveData(entries, changed, fishColours);
    }

    /**
     * Returns a sample fraction (1.0 = 100 %) in whole hundredths of a percent, rounded half up on
     * the decimal value; 0 for a value that is not positive. A fraction above 1 counts as 1.
     */
    private static int toHundredths(double fraction) {
        if (Double.isNaN(fraction) || fraction <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(Math.min(fraction, 1.0))
                .multiply(BigDecimal.valueOf(FULL_HUNDREDTHS))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
    }

    /**
     * Builds a drive from its saved form; the version is not needed, the keys tell the old form
     * from the new.
     */
    private static DriveData decoded(
            int savedVersion,
            List<SavedSpecies> species,
            List<DyeColor> colours,
            Map<String, OldSample> oldEntries) {
        Set<Identifier> unknown = new LinkedHashSet<>();
        List<SpeciesRecord> records = new ArrayList<>(species.size());
        for (SavedSpecies saved : species) {
            speciesOf(saved.id())
                    .ifPresentOrElse(
                            type -> records.add(saved.of(type)), () -> unknown.add(saved.id()));
        }
        DriveData drive = fromRecords(records, colours);
        for (OldSample old : oldEntries.values()) {
            Identifier id = old.id().orElse(null);
            if (id != null && speciesOf(id).isEmpty()) {
                unknown.add(id);
            } else {
                drive = drive.withSample(old.sample());
            }
        }
        if (!unknown.isEmpty()) {
            Constants.LOG.warn(
                    "A storage drive has DNA of animals that this game does not have; it loses"
                            + " them and keeps the rest: {}",
                    unknown);
        }
        return drive;
    }

    /** Returns the species of a saved id, also of a renamed one; empty when the game has none. */
    private static Optional<EntityType<?>> speciesOf(Identifier saved) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(IdRedirects.species(saved));
    }

    /** Builds a drive from the codec form. A repeated id or species keeps the last one read. */
    private static DriveData fromRecords(List<SpeciesRecord> species, List<DyeColor> colours) {
        Map<String, Entry> entries = new LinkedHashMap<>();
        Map<EntityType<?>, SpeciesTally> tallies = new LinkedHashMap<>();
        for (SpeciesRecord record : species) {
            for (VariantDna dna : record.dna()) {
                String variant = dna.variant().orElse(null);
                entries.put(
                        DNAData.createStorageKey(record.species(), variant),
                        new Entry(record.species(), variant, dna.hundredths()));
            }
            SpeciesTally tally =
                    new SpeciesTally(record.biomeHundredths(), record.hatched(), record.failed());
            if (!tally.isEmpty()) {
                tallies.put(record.species(), tally);
            }
        }
        Set<DyeColor> fishColours = EnumSet.noneOf(DyeColor.class);
        for (DyeColor colour : colours) {
            addFishColour(fishColours, colour);
        }
        return new DriveData(entries, tallies, fishColours);
    }

    /** Returns the codec form: one record for each species with an entry or a tally. */
    private List<SpeciesRecord> toSpeciesRecords() {
        Map<EntityType<?>, List<VariantDna>> dnaBySpecies = new LinkedHashMap<>();
        for (Entry entry : entries.values()) {
            dnaBySpecies
                    .computeIfAbsent(entry.entityType(), species -> new ArrayList<>())
                    .add(
                            new VariantDna(
                                    Optional.ofNullable(entry.variant()),
                                    entry.percentHundredths()));
        }
        for (EntityType<?> species : tallies.keySet()) {
            dnaBySpecies.putIfAbsent(species, List.of());
        }
        List<SpeciesRecord> records = new ArrayList<>(dnaBySpecies.size());
        for (Map.Entry<EntityType<?>, List<VariantDna>> species : dnaBySpecies.entrySet()) {
            SpeciesTally tally = tally(species.getKey());
            records.add(
                    new SpeciesRecord(
                            species.getKey(),
                            species.getValue(),
                            tally.biomeHundredths(),
                            tally.hatched(),
                            tally.failed()));
        }
        return records;
    }

    private List<SavedSpecies> toSavedSpecies() {
        return toSpeciesRecords().stream().map(SavedSpecies::from).toList();
    }

    /**
     * Returns the codec of a list whose length is checked before the list is read: each element
     * takes one byte or more, so a longer list than the bytes that are left is broken data. A drive
     * has no other limit (D32).
     */
    private static <B extends ByteBuf, V> StreamCodec<B, List<V>> boundedList(
            StreamCodec<? super B, V> element) {
        return StreamCodec.of(
                (buffer, values) -> {
                    VarInt.write(buffer, values.size());
                    for (V value : values) {
                        element.encode(buffer, value);
                    }
                },
                buffer -> {
                    int count = checkedOnRead(VarInt.read(buffer), buffer.readableBytes());
                    List<V> values = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        values.add(element.decode(buffer));
                    }
                    return values;
                });
    }

    private static BiomeGroup biomeGroupOfSyncId(int id) {
        if (id < 0 || id >= BIOME_SYNC_IDS.size()) {
            throw new DecoderException("unknown biome group sync id " + id);
        }
        return BIOME_SYNC_IDS.get(id);
    }

    private static int syncIdOf(BiomeGroup group) {
        int id = BIOME_SYNC_IDS.indexOf(group);
        if (id < 0) {
            throw new EncoderException("biome group " + group + " has no sync id in DriveData");
        }
        return id;
    }

    private static int checkedOnRead(int value, int max) {
        if (value < 0 || value > max) {
            throw new DecoderException("drive value " + value + " is outside 0 to " + max);
        }
        return value;
    }

    /**
     * Equal when the entries, the biome-group DNA, the egg counts and the fish colours are equal.
     */
    @Override
    public boolean equals(Object o) {
        return this == o
                || o instanceof DriveData other
                        && entries.equals(other.entries)
                        && tallies.equals(other.tallies)
                        && fishColours.equals(other.fishColours);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entries, tallies, fishColours);
    }

    @Override
    public String toString() {
        return "DriveData{entries="
                + entries
                + ", tallies="
                + tallies
                + ", fishColours="
                + fishColours
                + "}";
    }

    /**
     * One entry of a drive: a species or one of its variants, and its DNA.
     *
     * @param entityType the species
     * @param variant the variant (a parrot colour, a cat breed), or null for the species itself
     * @param percentHundredths the DNA, in hundredths of a percent, 0 to {@link #FULL_HUNDREDTHS}
     */
    public record Entry(EntityType<?> entityType, @Nullable String variant, int percentHundredths) {
        /**
         * Checks the values.
         *
         * @throws NullPointerException when {@code entityType} is null
         * @throws IllegalArgumentException when {@code percentHundredths} is outside 0 to {@link
         *     #FULL_HUNDREDTHS}
         */
        public Entry {
            Objects.requireNonNull(entityType, "entityType");
            if (percentHundredths < 0 || percentHundredths > FULL_HUNDREDTHS) {
                throw new IllegalArgumentException(
                        "DNA of "
                                + entityType
                                + " "
                                + variant
                                + " is "
                                + percentHundredths
                                + " hundredths, outside 0 to "
                                + FULL_HUNDREDTHS);
            }
        }
    }

    /**
     * What a drive counts for one species besides its DNA entries: DNA by biome group, hatched and
     * failed eggs.
     */
    private record SpeciesTally(Map<BiomeGroup, Integer> biomeHundredths, int hatched, int failed) {
        static final SpeciesTally NONE = new SpeciesTally(Map.of(), 0, 0);

        SpeciesTally {
            Map<BiomeGroup, Integer> copy = new EnumMap<>(BiomeGroup.class);
            copy.putAll(biomeHundredths);
            for (int hundredths : copy.values()) {
                if (hundredths < 0) {
                    throw new IllegalArgumentException("negative biome DNA: " + biomeHundredths);
                }
            }
            if (hatched < 0 || failed < 0) {
                throw new IllegalArgumentException(
                        "negative egg count: hatched " + hatched + ", failed " + failed);
            }
            biomeHundredths = Collections.unmodifiableMap(copy);
        }

        boolean isEmpty() {
            return biomeHundredths.isEmpty() && hatched == 0 && failed == 0;
        }

        SpeciesTally withBiomeDna(BiomeGroup group, int hundredths) {
            Map<BiomeGroup, Integer> changed = new EnumMap<>(BiomeGroup.class);
            changed.putAll(biomeHundredths);
            changed.merge(group, hundredths, Math::addExact);
            return new SpeciesTally(changed, hatched, failed);
        }

        SpeciesTally withHatch() {
            return new SpeciesTally(biomeHundredths, Math.addExact(hatched, 1), failed);
        }

        SpeciesTally withFailedEgg() {
            return new SpeciesTally(biomeHundredths, hatched, Math.addExact(failed, 1));
        }
    }

    /** The codec form of one entry of a species: its variant, if any, and its DNA in hundredths. */
    private record VariantDna(Optional<String> variant, int hundredths) {}

    /**
     * The codec form of one species: its entries by variant, its DNA by biome group and its egg
     * counts.
     */
    private record SpeciesRecord(
            EntityType<?> species,
            List<VariantDna> dna,
            Map<BiomeGroup, Integer> biomeHundredths,
            int hatched,
            int failed) {}

    /** The saved form of a {@link SpeciesRecord}: the id can name a species that is gone. */
    private record SavedSpecies(
            Identifier id,
            List<VariantDna> dna,
            Map<BiomeGroup, Integer> biomeHundredths,
            int hatched,
            int failed) {
        static SavedSpecies from(SpeciesRecord species) {
            return new SavedSpecies(
                    EntityType.getKey(species.species()),
                    species.dna(),
                    species.biomeHundredths(),
                    species.hatched(),
                    species.failed());
        }

        SpeciesRecord of(EntityType<?> species) {
            return new SpeciesRecord(species, dna, biomeHundredths, hatched, failed);
        }
    }

    /** A sample of the old form and the id that it was saved with; a sample with no id is a pig. */
    private record OldSample(Optional<Identifier> id, DNAData sample) {}
}
