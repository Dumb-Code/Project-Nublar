package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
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
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What a storage drive (Hard Drive, SSD) holds: the DNA percent of each species or variant, the
 * share of each biome group and of the biomes that favour a pigment condition, the hatched and
 * failed egg counts of each species, the hatches of each look variant of a species (D811), its
 * unlocked pigment conditions and its colour presets (D584), the tropical-fish colours sampled, and
 * the drive's own id.
 *
 * <p>An id is {@link DNAData#createStorageKey} of an entity type and its variant, so each variant
 * (a parrot colour, a cat breed) has an entry of its own. A percent is a whole number of hundredths
 * of a percent, 0 to {@link #FULL_HUNDREDTHS}, so that sums and the cap are exact.
 *
 * <p>The drive's own id ({@link #id}) is another thing: a Sequencer gives it when a player opens
 * the screen, and the hatch ledger ({@link HatchLedger}) counts each clone for the drive that its
 * genome names. A look variant is the variant whose model an animal draws ({@link
 * Phenotype#modelVariant()}), not a DNA variant.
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
    private static final String HATCHED_LOOKS_KEY = "hatched_looks";
    private static final String COLOUR_PRESETS_KEY = "colour_presets";
    private static final String PIGMENT_BIOMES_KEY = "pigment_biomes";
    private static final String BIOME_KEY = "biome";
    private static final String GROUP_KEY = "group";
    private static final String UNLOCKED_PIGMENT_KEY = "unlocked_pigment";
    private static final String DRIVE_ID_KEY = "drive_id";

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

    /**
     * The sync id of each pigment condition that a clone can unlock: its index in this list, kept
     * apart from the enum's order. A new condition goes at the end, and no condition moves.
     */
    private static final List<PigmentCondition> PIGMENT_SYNC_IDS =
            List.of(
                    PigmentCondition.ALBINO,
                    PigmentCondition.AMELANISTIC,
                    PigmentCondition.INO,
                    PigmentCondition.HYPOMELANISTIC,
                    PigmentCondition.ISABELLINE,
                    PigmentCondition.MELANISTIC,
                    PigmentCondition.AXANTHIC,
                    PigmentCondition.XANTHIC,
                    PigmentCondition.CYAN,
                    PigmentCondition.ANERYTHRISTIC,
                    PigmentCondition.ERYTHRISTIC,
                    PigmentCondition.LEUCISTIC,
                    PigmentCondition.PIEBALD,
                    PigmentCondition.ABUNDANT);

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

    /**
     * One look variant's hatches: {@code variant} (left out for the own set) and {@code hatched}.
     */
    private static final Codec<LookHatches> LOOK_HATCHES_CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    VariantLayer.VARIANT_ID
                                            .optionalFieldOf(VARIANT_KEY, VariantLayer.OWN_SET)
                                            .forGetter(LookHatches::variant),
                                    ExtraCodecs.NON_NEGATIVE_INT
                                            .fieldOf(HATCHED_KEY)
                                            .forGetter(LookHatches::hatched))
                            .apply(instance, LookHatches::new));

    /** One remembered biome's DNA: {@code biome}, its {@code group} and {@code hundredths}. */
    private static final Codec<PigmentBiome> PIGMENT_BIOME_CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Identifier.CODEC
                                            .fieldOf(BIOME_KEY)
                                            .forGetter(PigmentBiome::biome),
                                    BIOME_GROUP_CODEC
                                            .fieldOf(GROUP_KEY)
                                            .forGetter(PigmentBiome::group),
                                    ExtraCodecs.NON_NEGATIVE_INT
                                            .fieldOf(HUNDREDTHS_KEY)
                                            .forGetter(PigmentBiome::hundredths))
                            .apply(instance, PigmentBiome::new));

    /** An unlocked condition by its name; {@code normal} fails the decode. */
    private static final Codec<PigmentCondition> UNLOCKED_CODEC =
            PigmentCondition.CODEC.validate(condition ->
                    condition == PigmentCondition.NORMAL
                            ? DataResult.error(() -> "normal is no condition to unlock")
                            : DataResult.success(condition));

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
                                            .forGetter(SavedSpecies::failed),
                                    LOOK_HATCHES_CODEC
                                            .listOf()
                                            .optionalFieldOf(HATCHED_LOOKS_KEY, List.of())
                                            .forGetter(SavedSpecies::lookHatches),
                                    ColourPresets.CODEC
                                            .optionalFieldOf(COLOUR_PRESETS_KEY, ColourPresets.NONE)
                                            .forGetter(SavedSpecies::colourPresets),
                                    PIGMENT_BIOME_CODEC
                                            .sizeLimitedListOf(SpeciesTally.MAX_PIGMENT_BIOMES)
                                            .optionalFieldOf(PIGMENT_BIOMES_KEY, List.of())
                                            .forGetter(SavedSpecies::pigmentBiomes),
                                    UNLOCKED_CODEC
                                            .sizeLimitedListOf(PIGMENT_SYNC_IDS.size())
                                            .optionalFieldOf(UNLOCKED_PIGMENT_KEY, List.of())
                                            .forGetter(SavedSpecies::unlockedPigment))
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
     * its entries by variant, its biome-group DNA, its egg counts, its hatches by look variant
     * ({@code hatched_looks}), its colour presets ({@code colour_presets}), the DNA of the biomes
     * that its fossils remember ({@code pigment_biomes}, not counted in the biome-group DNA) and
     * its unlocked pigment conditions ({@code unlocked_pigment}), then {@code fish_colours} and
     * {@code drive_id}. Empty parts are left out, so a drive without a part saves as before the
     * part was made, and an older save loads without it. The read also takes the {@code entries}
     * map of whole DNA samples that the M0.P2 port wrote, and adds each sample as {@link
     * #withSample} does. In both forms the read passes a saved id through {@link
     * IdRedirects#species(Identifier)}, and leaves out a species that the game does not have (its
     * mod is gone) with one warning, so that the drive keeps the rest.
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
                                            .forGetter(drive -> Map.of()),
                                    UUIDUtil.CODEC
                                            .optionalFieldOf(DRIVE_ID_KEY)
                                            .forGetter(DriveData::id))
                            .apply(
                                    instance,
                                    (savedVersion, species, colours, oldEntries, driveId) ->
                                            decoded(
                                                    savedVersion,
                                                    species,
                                                    colours,
                                                    oldEntries,
                                                    driveId.orElse(null))));

    private static final StreamCodec<ByteBuf, Integer> HUNDREDTHS_STREAM =
            ByteBufCodecs.VAR_INT.map(
                    value -> checkedOnRead(value, FULL_HUNDREDTHS), value -> value);
    private static final StreamCodec<ByteBuf, Integer> COUNT_STREAM =
            ByteBufCodecs.VAR_INT.map(
                    value -> checkedOnRead(value, Integer.MAX_VALUE), value -> value);
    private static final StreamCodec<ByteBuf, BiomeGroup> BIOME_GROUP_STREAM =
            bySyncId(BIOME_SYNC_IDS, "biome group");
    private static final StreamCodec<ByteBuf, PigmentCondition> UNLOCKED_STREAM =
            bySyncId(PIGMENT_SYNC_IDS, "pigment condition");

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

    private static final StreamCodec<ByteBuf, PigmentBiome> PIGMENT_BIOME_STREAM =
            StreamCodec.composite(
                    Identifier.STREAM_CODEC,
                    PigmentBiome::biome,
                    BIOME_GROUP_STREAM,
                    PigmentBiome::group,
                    COUNT_STREAM,
                    PigmentBiome::hundredths,
                    PigmentBiome::new);

    /** A look variant's id, at most as long as a saved one, and its hatches. */
    private static final StreamCodec<ByteBuf, LookHatches> LOOK_HATCHES_STREAM =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                    LookHatches::variant,
                    COUNT_STREAM,
                    LookHatches::hatched,
                    LookHatches::new);

    /**
     * The colour presets of a species: a list with no cap (D584), its count checked against the
     * bytes left like every list of the drive. It lives here, not in {@link ColourPresets}, so that
     * class needs nothing of this one when it loads.
     */
    private static final StreamCodec<ByteBuf, ColourPresets> COLOUR_PRESETS_STREAM =
            DriveData.<ByteBuf, Map<VariantLayer, LayerColour>>boundedList(
                            ColourPresets.LAYER_COLOURS_STREAM_CODEC)
                    .map(ColourPresets::of, ColourPresets::presets);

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
                    boundedList(LOOK_HATCHES_STREAM),
                    SpeciesRecord::lookHatches,
                    COLOUR_PRESETS_STREAM,
                    SpeciesRecord::colourPresets,
                    PIGMENT_BIOME_STREAM.apply(ByteBufCodecs.list(SpeciesTally.MAX_PIGMENT_BIOMES)),
                    SpeciesRecord::pigmentBiomes,
                    UNLOCKED_STREAM.apply(ByteBufCodecs.list(PIGMENT_SYNC_IDS.size())),
                    SpeciesRecord::unlockedPigment,
                    SpeciesRecord::new);

    /**
     * The synced form, with no NBT: the species as registry ids, each with its entries (variant
     * text and hundredths), its biome-group DNA, its egg counts and its hatches by look variant,
     * all as var-ints, its colour presets, its remembered biomes (id text, group and DNA) and its
     * unlocked pigment conditions; then the fish colours by dye id, then the drive's id if it has
     * one. A species and its id are sent once, not once for each variant.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, DriveData> STREAM_CODEC =
            StreamCodec.composite(
                    boundedList(SPECIES_STREAM),
                    DriveData::toSpeciesRecords,
                    DyeColor.STREAM_CODEC.apply(ByteBufCodecs.list(DyeColor.values().length)),
                    drive -> List.copyOf(drive.fishColours),
                    ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC),
                    DriveData::id,
                    (species, colours, driveId) ->
                            fromRecords(species, colours, driveId.orElse(null)));

    /** A drive with nothing on it and no id: what a drive without the component holds. */
    public static final DriveData EMPTY =
            new DriveData(null, Map.of(), Map.of(), EnumSet.noneOf(DyeColor.class));

    /** The drive's own id; null until a Sequencer's screen names the drive. */
    private final @Nullable UUID id;

    /** Id to entry, in the order the ids were added; a loaded drive has them species by species. */
    private final Map<String, Entry> entries;

    /** Species to what the drive keeps besides its DNA entries; a species with none has none. */
    private final Map<EntityType<?>, SpeciesTally> tallies;

    private final Set<DyeColor> fishColours;

    /** Takes the given collections as they are: each caller passes new ones or this value's own. */
    private DriveData(
            @Nullable UUID id,
            Map<String, Entry> entries,
            Map<EntityType<?>, SpeciesTally> tallies,
            Set<DyeColor> fishColours) {
        this.id = id;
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
     * Returns the drive's own id: a Sequencer gives a drive one when a player opens its screen, and
     * a checked edit writes it into the genome ({@link DinoData#sourceDrive()}). Every copy of the
     * stack has the same id, and a hatch counts for the id ({@link HatchLedger}): the first copy
     * that is in a Sequencer collects the counts that wait, and the other copies keep the counts
     * that they had. Empty for a drive that no Sequencer's screen has named.
     */
    public Optional<UUID> id() {
        return Optional.ofNullable(id);
    }

    /**
     * Returns whether the drive has its own id ({@link #id}). It makes no object, so the machine
     * tick can call it.
     */
    public boolean hasId() {
        return id != null;
    }

    /** Returns the drive's own id, or null: {@link HatchTally}'s lookup, which makes no object. */
    @Nullable
    UUID idOrNull() {
        return id;
    }

    /**
     * Returns this drive with {@code id} as its id.
     *
     * @param id the id
     * @return the new value; this one does not change
     */
    public DriveData withId(UUID id) {
        return new DriveData(Objects.requireNonNull(id, "id"), entries, tallies, fishColours);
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
     * group, by the DNA it added; the DNA of a remembered biome ({@link #pigmentBiomeShare}) counts
     * in its group too. The shares sum to 1. Empty when no sample of the species had a biome group.
     * Read only.
     */
    public Map<BiomeGroup, Double> biomeShare(EntityType<?> species) {
        SpeciesTally tally = tally(species);
        long total = tally.totalBiomeHundredths();
        if (total == 0) {
            return Map.of();
        }
        Map<BiomeGroup, Double> share = new EnumMap<>(BiomeGroup.class);
        for (Map.Entry<BiomeGroup, Long> group : tally.groupHundredths().entrySet()) {
            share.put(group.getKey(), group.getValue() / (double) total);
        }
        return Collections.unmodifiableMap(share);
    }

    /**
     * Returns the share of each biome that the fossils and amber of {@code species} remember, in
     * the same DNA as {@link #biomeShare}. A biome is remembered only when it favours a pigment
     * condition ({@code PigmentBiomes}), and at most 16 are: the shares sum to 1 or less. Empty for
     * a drive of an older save. Read only.
     */
    public Map<Identifier, Double> pigmentBiomeShare(EntityType<?> species) {
        SpeciesTally tally = tally(species);
        long total = tally.totalBiomeHundredths();
        if (total == 0) {
            return Map.of();
        }
        Map<Identifier, Double> share = new LinkedHashMap<>();
        for (Map.Entry<Identifier, SpeciesTally.BiomeDna> biome :
                tally.pigmentBiomes().entrySet()) {
            share.put(biome.getKey(), biome.getValue().hundredths() / (double) total);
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

    /**
     * Returns how many eggs of {@code species} hatched as animals of the look variant {@code
     * lookVariant} (D811): the variant whose model the animal draws ({@link
     * Phenotype#modelVariant()}). A drive saved before F1.5 has no such count.
     *
     * @param species the species
     * @param lookVariant the look variant; {@link VariantLayer#OWN_SET} for the animal's own set
     */
    public int hatched(EntityType<?> species, String lookVariant) {
        Objects.requireNonNull(lookVariant, "lookVariant");
        return tally(species).lookHatches().getOrDefault(lookVariant, 0);
    }

    /** Returns how many eggs of {@code species} failed. */
    public int failed(EntityType<?> species) {
        return tally(species).failed();
    }

    /**
     * Returns the clone count of {@code species} on this drive (D577): its hatched and its failed
     * eggs, as a failed egg counts as a clone (D304). Clones of another species do not count.
     * {@link EditRules#editSlots} takes it.
     */
    public int cloneCount(EntityType<?> species) {
        SpeciesTally tally = tally(species);
        return (int) Math.min(Integer.MAX_VALUE, (long) tally.hatched() + tally.failed());
    }

    /**
     * Returns the pigment conditions of {@code species} that hatched clones of this drive unlocked,
     * without {@link PigmentCondition#NORMAL}. Read only.
     */
    public Set<PigmentCondition> unlockedPigment(EntityType<?> species) {
        return tally(species).unlockedPigment();
    }

    /**
     * Returns this drive with {@code condition} unlocked for {@code species}; a condition that is
     * unlocked already changes nothing.
     *
     * @throws IllegalArgumentException if {@code condition} is {@link PigmentCondition#NORMAL}
     */
    public DriveData withUnlockedPigment(EntityType<?> species, PigmentCondition condition) {
        return withTally(species, tally(species).withUnlockedPigment(condition));
    }

    /**
     * Returns the colour presets of {@code species} on this drive (D584), oldest first: the layer
     * colours that players saved with "Save preset". Every copy of the drive has them.
     *
     * @return an immutable list; each preset an immutable map
     */
    public List<Map<VariantLayer, LayerColour>> colourPresets(EntityType<?> species) {
        return tally(species).colourPresets().presets();
    }

    /**
     * Returns this drive with {@code colours} as the newest colour preset of {@code species}.
     *
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours that are not unset
     */
    public DriveData withColourPreset(
            EntityType<?> species, Map<VariantLayer, LayerColour> colours) {
        SpeciesTally tally = tally(species);
        return withTally(species, tally.withColourPresets(tally.colourPresets().with(colours)));
    }

    /**
     * Returns this drive with the DNA of {@code sample} added. The sample's fraction, rounded half
     * up once to whole hundredths of a percent, goes onto the entry of its species and variant,
     * capped at {@link #FULL_HUNDREDTHS}; a sample of every variant ({@link
     * DNAData#getAllVariants}) puts that fraction onto the entry of each one. The DNA that the
     * entries gained also goes onto the biome that the sample remembers, else onto its biome group,
     * when it has one, under its species. Each fish colour of the sample that is not black is
     * recorded. The sample's state is not kept: an entry always names its species, so sequencing
     * identifies an amber sample.
     *
     * @param sample the sample; it is read, not kept
     * @throws NullPointerException when the sample has no entity type
     */
    public DriveData withSample(DNAData sample) {
        EntityType<?> species =
                Objects.requireNonNull(sample.getEntityType(), "sample entity type");
        int added = toHundredths(sample.getDnaPercentage());
        Map<String, Entry> changedEntries = new LinkedHashMap<>(entries);
        int gained = 0;
        for (String variant : variantsOf(sample)) {
            String id = DNAData.createStorageKey(species, variant);
            int before = percentHundredths(id);
            int after = Math.min(FULL_HUNDREDTHS, before + added);
            changedEntries.put(id, new Entry(species, variant, after));
            gained += after - before;
        }

        Map<EntityType<?>, SpeciesTally> changedTallies = tallies;
        BiomeGroup group = sample.getBiomeGroup();
        if (group != null && gained > 0) {
            changedTallies = new LinkedHashMap<>(tallies);
            changedTallies.put(
                    species, tally(species).withBiomeDna(group, sample.getBiome(), gained));
        }

        Set<DyeColor> changedColours = EnumSet.noneOf(DyeColor.class);
        changedColours.addAll(fishColours);
        for (DyeColor colour : coloursOf(sample)) {
            addFishColour(changedColours, colour);
        }
        return new DriveData(this.id, changedEntries, changedTallies, changedColours);
    }

    /**
     * Returns true when {@code sample} has nothing left to add: each entry that {@link #withSample}
     * would raise is at {@link #FULL_HUNDREDTHS}, and each of its fish colours is black or recorded
     * (D562).
     *
     * @param sample the sample; it is read, not kept
     */
    public boolean hasAllOf(DNAData sample) {
        for (String variant : variantsOf(sample)) {
            String id = DNAData.createStorageKey(sample.getEntityType(), variant);
            if (percentHundredths(id) < FULL_HUNDREDTHS) {
                return false;
            }
        }
        for (DyeColor colour : coloursOf(sample)) {
            if (colour != DyeColor.BLACK && !fishColours.contains(colour)) {
                return false;
            }
        }
        return true;
    }

    /** Returns the variants whose entries the sample raises; null stands for the species itself. */
    private static List<@Nullable String> variantsOf(DNAData sample) {
        return sample.getAllVariants().isEmpty() || listsColours(sample)
                ? Collections.singletonList(sample.getVariant())
                : sample.getAllVariants();
    }

    /** Returns the fish colours of the sample; black, also for an unknown name, stands for none. */
    private static List<DyeColor> coloursOf(DNAData sample) {
        if (!listsColours(sample)) {
            return List.of(sample.gettFish1(), sample.gettFish2());
        }
        return sample.getAllVariants().stream()
                .map(name -> DyeColor.byName(name, DyeColor.BLACK))
                .toList();
    }

    /** Returns true for a tropical-fish sample of every colour: one entry, many colours. */
    private static boolean listsColours(DNAData sample) {
        return sample.getEntityType() == EntityTypes.TROPICAL_FISH
                && !sample.getAllVariants().isEmpty();
    }

    /**
     * Returns this drive with one more hatched egg of {@code species}, an animal of its own set
     * ({@link VariantLayer#OWN_SET}).
     */
    public DriveData withHatch(EntityType<?> species) {
        return withHatch(species, VariantLayer.OWN_SET);
    }

    /**
     * Returns this drive with one more hatched egg of {@code species}, an animal of the look
     * variant {@code lookVariant} (D811).
     *
     * @param species the species
     * @param lookVariant the variant whose model the animal draws; {@link VariantLayer#OWN_SET} for
     *     the animal's own set
     * @throws IllegalArgumentException if {@code lookVariant} is longer than {@link
     *     VariantLayer#MAX_ID_LENGTH}
     */
    public DriveData withHatch(EntityType<?> species, String lookVariant) {
        VariantLayer.checkVariantId("lookVariant", lookVariant);
        return withTally(species, tally(species).withHatch(lookVariant));
    }

    /** Returns this drive with one more failed egg of {@code species}. */
    public DriveData withFailedEgg(EntityType<?> species) {
        return withTally(species, tally(species).withFailedEgg());
    }

    /**
     * Returns this drive with the egg counts of {@code waiting} added, species by species: its
     * hatched and failed eggs, its hatches by look variant and the pigment conditions that its
     * hatches unlocked. The rest of {@code waiting} (DNA, biome DNA, fish colours, id) is not read.
     * {@link HatchTally} keeps the counts that wait for a drive in such a value.
     */
    DriveData withEggCountsOf(DriveData waiting) {
        Map<EntityType<?>, SpeciesTally> changed = new LinkedHashMap<>(tallies);
        for (Map.Entry<EntityType<?>, SpeciesTally> species : waiting.tallies.entrySet()) {
            changed.put(species.getKey(), tally(species.getKey()).plusEggs(species.getValue()));
        }
        return new DriveData(id, entries, changed, fishColours);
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
        return new DriveData(id, entries, tallies, changed);
    }

    private static void addFishColour(Set<DyeColor> colours, DyeColor colour) {
        if (colour != DyeColor.BLACK) {
            colours.add(colour);
        }
    }

    /** Returns what the drive keeps for {@code species} besides its DNA entries. */
    SpeciesTally tally(EntityType<?> species) {
        return tallies.getOrDefault(Objects.requireNonNull(species, "species"), SpeciesTally.NONE);
    }

    private DriveData withTally(EntityType<?> species, SpeciesTally tally) {
        Map<EntityType<?>, SpeciesTally> changed = new LinkedHashMap<>(tallies);
        changed.put(species, tally);
        return new DriveData(id, entries, changed, fishColours);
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
            Map<String, OldSample> oldEntries,
            @Nullable UUID driveId) {
        Set<Identifier> unknown = new LinkedHashSet<>();
        List<SpeciesRecord> records = new ArrayList<>(species.size());
        for (SavedSpecies saved : species) {
            speciesOf(saved.id())
                    .ifPresentOrElse(
                            type -> records.add(saved.of(type)), () -> unknown.add(saved.id()));
        }
        DriveData drive = fromRecords(records, colours, driveId);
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

    /**
     * Builds a drive from the codec form. A repeated id, species or look variant keeps the last one
     * read.
     */
    private static DriveData fromRecords(
            List<SpeciesRecord> species, List<DyeColor> colours, @Nullable UUID driveId) {
        Map<String, Entry> entries = new LinkedHashMap<>();
        Map<EntityType<?>, SpeciesTally> tallies = new LinkedHashMap<>();
        for (SpeciesRecord record : species) {
            for (VariantDna dna : record.dna()) {
                String variant = dna.variant().orElse(null);
                entries.put(
                        DNAData.createStorageKey(record.species(), variant),
                        new Entry(record.species(), variant, dna.hundredths()));
            }
            SpeciesTally tally = record.tally();
            if (!tally.isEmpty()) {
                tallies.put(record.species(), tally);
            }
        }
        Set<DyeColor> fishColours = EnumSet.noneOf(DyeColor.class);
        for (DyeColor colour : colours) {
            addFishColour(fishColours, colour);
        }
        return new DriveData(driveId, entries, tallies, fishColours);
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
                            tally.failed(),
                            LookHatches.listOf(tally.lookHatches()),
                            tally.colourPresets(),
                            PigmentBiome.listOf(tally.pigmentBiomes()),
                            List.copyOf(tally.unlockedPigment())));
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

    /** Returns the codec of a value that travels as its index in {@code syncIds}. */
    private static <V> StreamCodec<ByteBuf, V> bySyncId(List<V> syncIds, String what) {
        return ByteBufCodecs.idMapper(
                id -> {
                    if (id < 0 || id >= syncIds.size()) {
                        throw new DecoderException("unknown " + what + " sync id " + id);
                    }
                    return syncIds.get(id);
                },
                value -> {
                    int id = syncIds.indexOf(value);
                    if (id < 0) {
                        throw new EncoderException(
                                what + " " + value + " has no sync id in DriveData");
                    }
                    return id;
                });
    }

    private static int checkedOnRead(int value, int max) {
        if (value < 0 || value > max) {
            throw new DecoderException("drive value " + value + " is outside 0 to " + max);
        }
        return value;
    }

    /**
     * Equal when the ids, the entries, the biome DNA, the egg counts, the hatches by look variant,
     * the unlocked pigment conditions, the colour presets and the fish colours are equal. A drive
     * with no id equals {@link #EMPTY} when it holds nothing.
     */
    @Override
    public boolean equals(Object o) {
        return this == o
                || o instanceof DriveData other
                        && Objects.equals(id, other.id)
                        && entries.equals(other.entries)
                        && tallies.equals(other.tallies)
                        && fishColours.equals(other.fishColours);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, entries, tallies, fishColours);
    }

    @Override
    public String toString() {
        return "DriveData{id="
                + id
                + ", entries="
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

    /** The codec form of one entry of a species: its variant, if any, and its DNA in hundredths. */
    private record VariantDna(Optional<String> variant, int hundredths) {}

    /**
     * The codec form of one look variant's hatches of a species.
     *
     * @param variant the look variant; {@link VariantLayer#OWN_SET} for the animal's own set
     * @param hatched its hatches
     */
    private record LookHatches(String variant, int hatched) {
        /** Returns the codec form of a tally's hatches by look variant, in their order. */
        static List<LookHatches> listOf(Map<String, Integer> lookHatches) {
            List<LookHatches> list = new ArrayList<>(lookHatches.size());
            for (Map.Entry<String, Integer> look : lookHatches.entrySet()) {
                list.add(new LookHatches(look.getKey(), look.getValue()));
            }
            return list;
        }

        /**
         * Returns the hatches by look variant of a codec form; a repeated variant keeps the last.
         */
        static Map<String, Integer> mapOf(List<LookHatches> list) {
            Map<String, Integer> lookHatches = new LinkedHashMap<>();
            for (LookHatches look : list) {
                lookHatches.put(look.variant(), look.hatched());
            }
            return lookHatches;
        }
    }

    /**
     * The codec form of the DNA of one remembered biome of a species.
     *
     * @param biome the id of the biome
     * @param group the biome group that its fossils came with
     * @param hundredths the DNA, in hundredths of a percent
     */
    private record PigmentBiome(Identifier biome, BiomeGroup group, int hundredths) {
        /** Returns the codec form of a tally's remembered biomes, in their order. */
        static List<PigmentBiome> listOf(Map<Identifier, SpeciesTally.BiomeDna> biomes) {
            List<PigmentBiome> list = new ArrayList<>(biomes.size());
            for (Map.Entry<Identifier, SpeciesTally.BiomeDna> biome : biomes.entrySet()) {
                SpeciesTally.BiomeDna dna = biome.getValue();
                list.add(new PigmentBiome(biome.getKey(), dna.group(), dna.hundredths()));
            }
            return list;
        }

        /** Returns the remembered biomes of a codec form; a repeated biome keeps the last. */
        static Map<Identifier, SpeciesTally.BiomeDna> mapOf(List<PigmentBiome> list) {
            Map<Identifier, SpeciesTally.BiomeDna> biomes = new LinkedHashMap<>();
            for (PigmentBiome biome : list) {
                biomes.put(
                        biome.biome(),
                        new SpeciesTally.BiomeDna(biome.group(), biome.hundredths()));
            }
            return biomes;
        }
    }

    /**
     * The codec form of one species: its entries by variant, its DNA by biome group, its egg
     * counts, its hatches by look variant, its colour presets, its remembered biomes and its
     * unlocked pigment conditions.
     */
    private record SpeciesRecord(
            EntityType<?> species,
            List<VariantDna> dna,
            Map<BiomeGroup, Integer> biomeHundredths,
            int hatched,
            int failed,
            List<LookHatches> lookHatches,
            ColourPresets colourPresets,
            List<PigmentBiome> pigmentBiomes,
            List<PigmentCondition> unlockedPigment) {
        /** Returns what the drive keeps for the species besides its DNA entries. */
        SpeciesTally tally() {
            return new SpeciesTally(
                    biomeHundredths,
                    PigmentBiome.mapOf(pigmentBiomes),
                    hatched,
                    failed,
                    LookHatches.mapOf(lookHatches),
                    Set.copyOf(unlockedPigment),
                    colourPresets);
        }
    }

    /** The saved form of a {@link SpeciesRecord}: the id can name a species that is gone. */
    private record SavedSpecies(
            Identifier id,
            List<VariantDna> dna,
            Map<BiomeGroup, Integer> biomeHundredths,
            int hatched,
            int failed,
            List<LookHatches> lookHatches,
            ColourPresets colourPresets,
            List<PigmentBiome> pigmentBiomes,
            List<PigmentCondition> unlockedPigment) {
        static SavedSpecies from(SpeciesRecord species) {
            return new SavedSpecies(
                    EntityType.getKey(species.species()),
                    species.dna(),
                    species.biomeHundredths(),
                    species.hatched(),
                    species.failed(),
                    species.lookHatches(),
                    species.colourPresets(),
                    species.pigmentBiomes(),
                    species.unlockedPigment());
        }

        SpeciesRecord of(EntityType<?> species) {
            return new SpeciesRecord(
                    species,
                    dna,
                    biomeHundredths,
                    hatched,
                    failed,
                    lookHatches,
                    colourPresets,
                    pigmentBiomes,
                    unlockedPigment);
        }
    }

    /** A sample of the old form and the id that it was saved with; a sample with no id is a pig. */
    private record OldSample(Optional<Identifier> id, DNAData sample) {}
}
