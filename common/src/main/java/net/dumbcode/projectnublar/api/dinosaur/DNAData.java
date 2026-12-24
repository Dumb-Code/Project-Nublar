package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.FossilYield;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A single DNA sample: source entity type (plus optional variant), DNA percentage, originating
 * fossil piece and quality, embryo flag, biome group, remembered biome, sample source and state.
 *
 * <p>Items carry it as the {@link DataComponentInit#DNA_DATA} component, saved through
 * {@link #CODEC}; a storage drive adds its DNA to the drive's {@link DriveData}. Every key name
 * below is a frozen save contract. Missing tropical-fish colours read as black. A creative sample
 * can hold every variant of its species at once ({@link #getAllVariants}). The saved
 * {@code version} is excluded from equality (ruling P122). The syringe's embryo flag is a
 * separate flag on the stack, not {@link #isEmbryo()}.
 */
public class DNAData {
    /** The end of the key of a variant's name with no animal ("Tabby"), beside "Tabby Cat". */
    public static final String SHORT_LABEL_SUFFIX = ".short";

    /** The key of the entity type id, which {@link DriveData} reads from an old drive too. */
    static final String ENTITY_TYPE_KEY = "entityType";
    private static final String DNA_PERCENTAGE_KEY = "dnaPercentage";
    private static final String VARIANT_KEY = "variant";
    private static final String FOSSIL_PIECE_KEY = "fossilPiece";
    private static final String QUALITY_KEY = "quality";
    private static final String IS_EMBRYO_KEY = "isEmbryo";
    private static final String BIOME_GROUP_KEY = "biomeGroup";
    private static final String BIOME_KEY = "biome";
    private static final String SOURCE_KEY = "source";
    private static final String STATE_KEY = "state";
    private static final String FISH_PATTERN_COLOR_KEY = "fishPatternColor";
    private static final String FISH_BASE_COLOR_KEY = "fishBaseColor";
    private static final String ALL_VARIANTS_KEY = "all_variants";

    /** The most variants that one sample can list: far above any animal's, also with data packs. */
    static final int MAX_VARIANTS = 1_024;

    /** The most characters of one listed variant id. */
    static final int MAX_VARIANT_LENGTH = 256;

    private static final String QUALITY_TRANSLATION_PREFIX = "quality.";
    private static final String TROPICAL_TOOLTIP_KEY = "tooltip." + Constants.MODID + ".tropical";
    private static final String COLOR_TRANSLATION_PREFIX = "color.minecraft.";
    private static final String DONOR_LABEL_PREFIX = "tooltip." + Constants.MODID + ".syringe.";

    /**
     * {@code entityType} as 1.20.1's saveToNBT and loadFromNBT had it: both use the defaulted entity
     * registry, so a null type writes the default key (pig), and a missing or unknown id reads as pig.
     * A saved id passes through {@link IdRedirects#species(Identifier)} before the lookup.
     */
    private static final MapCodec<EntityType<?>> ENTITY_TYPE_FIELD = Identifier.CODEC.optionalFieldOf(ENTITY_TYPE_KEY).xmap(
            saved -> BuiltInRegistries.ENTITY_TYPE.getValue(
                    saved.map(IdRedirects::species).orElse(null)),
            entityType -> Optional.of(BuiltInRegistries.ENTITY_TYPE.getKey(entityType)));

    /**
     * The saved form, with the keys and missing-key defaults of 1.20.1's saveToNBT and loadFromNBT
     * (ruling P127): a fossil piece or quality name that no longer exists reads as null, and the
     * root {@code version} key always writes {@link SaveVersion#CURRENT} and reads 0 when missing.
     */
    public static final Codec<DNAData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf(SaveVersion.KEY, 0).forGetter(data -> SaveVersion.CURRENT),
            ENTITY_TYPE_FIELD.forGetter(data -> data.entityType),
            Codec.DOUBLE.optionalFieldOf(DNA_PERCENTAGE_KEY, 0D).forGetter(data -> data.dnaPercentage),
            Codec.STRING.optionalFieldOf(VARIANT_KEY).forGetter(data -> Optional.ofNullable(data.variant)),
            Codec.STRING.optionalFieldOf(FOSSIL_PIECE_KEY).forGetter(data -> Optional.ofNullable(data.fossilPiece).map(FossilPiece::getSerializedName)),
            Codec.STRING.optionalFieldOf(QUALITY_KEY).forGetter(data -> Optional.ofNullable(data.quality).map(Quality::getName)),
            Codec.BOOL.optionalFieldOf(IS_EMBRYO_KEY, false).forGetter(data -> data.isEmbryo),
            Codec.STRING.optionalFieldOf(BIOME_GROUP_KEY).forGetter(data ->
                    Optional.ofNullable(data.biomeGroup).map(BiomeGroup::getSerializedName)),
            Codec.STRING.optionalFieldOf(SOURCE_KEY).forGetter(data ->
                    Optional.ofNullable(data.source).map(DnaSource::getSerializedName)),
            Codec.STRING.optionalFieldOf(STATE_KEY, DnaState.IDENTIFIED.getSerializedName())
                    .forGetter(data -> data.state.getSerializedName()),
            DyeColor.CODEC.optionalFieldOf(FISH_PATTERN_COLOR_KEY, DyeColor.BLACK)
                    .forGetter(DNAData::gettFish1),
            DyeColor.CODEC.optionalFieldOf(FISH_BASE_COLOR_KEY, DyeColor.BLACK)
                    .forGetter(DNAData::gettFish2),
            Codec.string(1, MAX_VARIANT_LENGTH).sizeLimitedListOf(MAX_VARIANTS)
                    .optionalFieldOf(ALL_VARIANTS_KEY, List.of())
                    .forGetter(DNAData::getAllVariants),
            Identifier.CODEC.optionalFieldOf(BIOME_KEY)
                    .forGetter(data -> Optional.ofNullable(data.biome))
    ).apply(instance, DNAData::decoded));

    /** {@link #CODEC} on the network, as an NBT tag. */
    public static final StreamCodec<RegistryFriendlyByteBuf, DNAData> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    private int version = SaveVersion.CURRENT;
    private EntityType<?> entityType;
    private double dnaPercentage;
    private String variant;
    private FossilPiece fossilPiece;
    private Quality quality;
    private boolean isEmbryo;
    private @Nullable BiomeGroup biomeGroup;
    private @Nullable Identifier biome;
    private @Nullable DnaSource source;
    private DnaState state = DnaState.IDENTIFIED;
    /** Tropical-fish pattern/base colors; BLACK doubles as the "not a tropical fish" sentinel. */
    private DyeColor tFish1 = DyeColor.BLACK;
    private DyeColor tFish2 = DyeColor.BLACK;
    private List<String> allVariants = List.of();

    public DNAData() {
    }

    /** Builds a sample from the fields {@link #CODEC} read, resolving the names as 1.20.1's loadFromNBT did. */
    private static DNAData decoded(int version, EntityType<?> entityType, double dnaPercentage, Optional<String> variant,
                                   Optional<String> fossilPiece, Optional<String> quality,
                                   boolean isEmbryo, Optional<String> biomeGroup,
                                   Optional<String> source, String state,
                                   DyeColor patternColor, DyeColor baseColor,
                                   List<String> allVariants, Optional<Identifier> biome) {
        DNAData data = new DNAData();
        data.version = version;
        data.entityType = entityType;
        data.dnaPercentage = dnaPercentage;
        data.variant = variant.orElse(null);
        data.fossilPiece = fossilPiece.map(FossilPiece::byName).orElse(null);
        data.quality = quality.map(Quality::byName).orElse(null);
        data.isEmbryo = isEmbryo;
        data.biomeGroup = biomeGroup.map(BiomeGroup::byName).orElse(null);
        data.source = source.map(DnaSource::byName).orElse(null);
        data.state = DnaState.byName(state);
        data.tFish1 = patternColor;
        data.tFish2 = baseColor;
        data.setAllVariants(allVariants);
        data.biome = biome.orElse(null);
        return data;
    }

    /** The version the data was saved with: {@code 0} for a save without the key, {@link SaveVersion#CURRENT} when new. */
    public int getVersion() {
        return version;
    }

    /** Returns the fish pattern colour, or black when absent. */
    public DyeColor gettFish1() {
        return tFish1;
    }

    /** Returns the fish base colour, or black when absent. */
    public DyeColor gettFish2() {
        return tFish2;
    }

    public EntityType<?> getEntityType() {
        return entityType;
    }

    public void setEntityType(EntityType<?> entityType) {
        this.entityType = entityType;
    }

    /** A fossil sample yields the configured DNA of its quality; any other sample its own percentage. */
    public double getDnaPercentage() {
        if (quality != null) {
            return FossilYield.fraction(NublarConfig.getQuality(quality.getName()).yieldPercent(),
                    fossilPiece != null && fossilPiece.special(),
                    NublarConfig.specialPieceYieldMultiplier());
        }
        return dnaPercentage;
    }

    public void setDnaPercentage(double dnaPercentage) {
        this.dnaPercentage = dnaPercentage;
    }

    public String getVariant() {
        return variant;
    }

    public void setVariant(String variant) {
        this.variant = variant;
    }

    /**
     * Returns every variant that the sample holds at once, read only: variant ids, or colour names
     * for a tropical fish. Empty for a normal sample, which has at most {@link #getVariant()}.
     */
    public List<String> getAllVariants() {
        return allVariants;
    }

    /**
     * Makes this a sample of every listed variant, each at the sample's percent. An empty list
     * makes it a normal sample.
     *
     * @param variants the variant ids, or the colour names for a tropical fish
     * @throws IllegalArgumentException if the list or an id is longer than a save can hold
     */
    public void setAllVariants(List<String> variants) {
        List<String> copy = List.copyOf(variants);
        if (copy.size() > MAX_VARIANTS) {
            throw new IllegalArgumentException("too many variants: " + copy.size());
        }
        for (String id : copy) {
            if (id.isEmpty() || id.length() > MAX_VARIANT_LENGTH) {
                throw new IllegalArgumentException("bad variant id length: " + id.length());
            }
        }
        this.allVariants = copy;
    }

    public boolean isEmbryo() {
        return isEmbryo;
    }

    public void setEmbryo(boolean embryo) {
        isEmbryo = embryo;
    }

    public FossilPiece getFossilPiece() {
        return fossilPiece;
    }

    public void setFossilPiece(FossilPiece fossilPiece) {
        this.fossilPiece = fossilPiece;
    }

    public Quality getQuality() {
        return quality;
    }

    public void setQuality(Quality quality) {
        this.quality = quality;
    }

    /** Returns the biome group of origin, when known. */
    public @Nullable BiomeGroup getBiomeGroup() {
        return biomeGroup;
    }

    /** Records the biome group of origin, or clears it with null. */
    public void setBiomeGroup(@Nullable BiomeGroup biomeGroup) {
        this.biomeGroup = biomeGroup;
    }

    /**
     * Returns the biome of origin, only for a fossil or amber from one that favours a pigment
     * condition ({@code PigmentBiomes.stored}); null for every other sample, which counts by its
     * {@link #getBiomeGroup() group} alone.
     */
    public @Nullable Identifier getBiome() {
        return biome;
    }

    /** Records the biome that the sample remembers, or clears it with null. */
    public void setBiome(@Nullable Identifier biome) {
        this.biome = biome;
    }

    /** Returns the source of the sample, when known. */
    public @Nullable DnaSource getSource() {
        return source;
    }

    /** Records the source of the sample, or clears it with null. */
    public void setSource(@Nullable DnaSource source) {
        this.source = source;
    }

    /** Returns the sample's current identification or synthesis state. */
    public DnaState getState() {
        return state;
    }

    /** Records the sample's identification or synthesis state. */
    public void setState(DnaState state) {
        this.state = Objects.requireNonNull(state);
    }

    public String getNameSpace() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getNamespace();
    }

    public String getPath() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getPath();
    }

    public String getStorageName() {
        return createStorageKey(entityType, variant);
    }

    /**
     * Returns the name of a test tube with this sample: the species without its variant, or the
     * unidentified name that hides the species.
     */
    public Component getTubeName() {
        return state == DnaState.UNIDENTIFIED
                ? Component.translatable("item.projectnublar.test_tube_unidentified")
                : Component.translatable("item.projectnublar.test_tube2",
                        entityType.getDescription());
    }

    /** Adds the tooltip lines of the stack's sample, or none when the stack has no sample. */
    public static void createTooltip(ItemStack stack, Consumer<Component> tooltip) {
        // read only: component values are shared between stack copies
        DNAData dnaData = stack.get(DataComponentInit.DNA_DATA.get());
        if (dnaData != null) {
            dnaData.createTooltip(tooltip);
        }
    }

    /**
     * Adds the facts that the tube's name does not give: DNA percent, quality, variant (one line
     * for a sample of every variant), fish colours, the origin of a sample that remembers its
     * biome and a full sample's state. An unidentified sample hides its variant and colours; its
     * origin is no secret, because the amber shows it too.
     */
    void createTooltip(Consumer<Component> tooltip) {
        if (getDnaPercentage() > 0) {
            tooltip.accept(getFormattedDNA());
        }
        if (quality != null) {
            tooltip.accept(Component.translatable(QUALITY_TRANSLATION_PREFIX + Constants.MODID
                    + "." + quality.getName()));
        }
        if (state != DnaState.UNIDENTIFIED) {
            if (!allVariants.isEmpty()) {
                tooltip.accept(Component.translatable("tooltip.projectnublar.dna.all_variants"));
            } else if (variant != null && !variant.isBlank()) {
                tooltip.accept(getVariantLabel());
            }
            addTFishTT(tooltip);
        }
        if (biomeGroup != null && biome != null) {
            tooltip.accept(PigmentBiomes.originLine(biomeGroup, biome));
        }
        if (state == DnaState.FULL) {
            tooltip.accept(Component.translatable("dna_state.projectnublar.full"));
        }
    }

    /**
     * Returns the animal of the sample with its variant, as the syringe names it ("Tabby Cat");
     * only the species for a sample with no variant. The words of the id stand for a variant that
     * the language has no line for, so two variants of a data pack do not share one name.
     */
    public Component getDonorLabel() {
        Component species = entityType.getDescription();
        Identifier id = variant == null ? null : Identifier.tryParse(variant);
        if (id == null) {
            return species;
        }
        String words = ProjectNublar.checkReplace(AnimalVariants.coatKey(variant));
        return variantLabel(id, "", words + " %s", species);
    }

    /**
     * Returns the variant alone ("Tabby"), because the tube's name has the species (D890); the
     * words of its id when the language has no line for it.
     */
    private Component getVariantLabel() {
        String words = ProjectNublar.checkReplace(AnimalVariants.coatKey(variant));
        Identifier id = Identifier.tryParse(variant);
        return id == null ? Component.literal(words)
                : variantLabel(id, SHORT_LABEL_SUFFIX, words);
    }

    /**
     * Returns the coat alone ("Rusty"): the variant with no marking of a horse, because a marking
     * gives no colour; the species for a sample with no variant.
     */
    public Component getCoatLabel() {
        if (variant == null) {
            return entityType.getDescription();
        }
        DNAData coat = new DNAData();
        coat.setEntityType(entityType);
        coat.setVariant(entityType == EntityTypes.HORSE ? AnimalVariants.coatKey(variant) : variant);
        return coat.getVariantLabel();
    }

    /**
     * Returns the line of the variant whose key ends with the suffix. The line of a horse's marking
     * goes around the line of its coat.
     */
    private Component variantLabel(
            Identifier id, String suffix, String fallback, Object... arguments) {
        String prefix = DONOR_LABEL_PREFIX + getPath();
        String coat = AnimalVariants.coatKey(variant);
        boolean hasMarking = entityType == EntityTypes.HORSE && !coat.equals(id.getPath());
        Identifier look = hasMarking ? id.withPath(coat) : id;
        Component label = Component.translatableWithFallback(
                look.toLanguageKey(prefix) + suffix, fallback, arguments);
        if (!hasMarking) {
            return label;
        }
        Identifier marking = id.withPath(id.getPath().substring(coat.length() + 1));
        return Component.translatableWithFallback(
                marking.toLanguageKey(prefix + ".marking"), "%s", label);
    }

    /** Adds the tropical-fish colour line when the sample came from a tropical fish. */
    public void addTFishTT(Consumer<Component> tooltip) {
        if (tFish1 != DyeColor.BLACK) {
            tooltip.accept(getFormattedFishColours());
        }
    }

    /** Returns the fish's translated pattern and base colours, in that order. */
    public Component getFormattedFishColours() {
        return Component.translatable(TROPICAL_TOOLTIP_KEY,
                Component.translatable(COLOR_TRANSLATION_PREFIX + tFish1.getName()),
                Component.translatable(COLOR_TRANSLATION_PREFIX + tFish2.getName()));
    }

    /** Combines matching samples and keeps the first sample's origin and state. */
    public static DNAData combineDNA(DNAData dna1, DNAData dna2) {
        DNAData dnaData = new DNAData();
        if (dna1.getStorageName().equals(dna2.getStorageName())) {
            dnaData.setEntityType(dna1.getEntityType());
            dnaData.setDnaPercentage(Math.min(1.0d, dna1.getDnaPercentage() + dna2.getDnaPercentage()));
            dnaData.setVariant(dna1.getVariant());
            dnaData.setFossilPiece(dna1.getFossilPiece());
            dnaData.setQuality(dna1.getQuality());
            dnaData.setBiomeGroup(dna1.biomeGroup);
            dnaData.setBiome(dna1.biome);
            dnaData.setSource(dna1.source);
            dnaData.setState(dna1.state);
            dnaData.setEmbryo(false);
            return dnaData;
        }
        return null;
    }

    /** Returns the species label with its variant prefix when applicable. */
    public MutableComponent getFormattedType() {
        String localVariant = "";
        if (getVariant() != null) {
            if (entityType.getDescription().getString().toLowerCase().contains("parrot")) {
                localVariant = ProjectNublar.checkReplace(variant);
            } else if (entityType.getDescription().getString().toLowerCase().contains("cat")) {
                localVariant = ProjectNublar.checkReplace(Identifier.parse(variant).getPath());
            }
        }
        var species = getEntityType().getDescription();
        return localVariant.isEmpty() ? species.copy()
                : Component.literal(localVariant).append(species);
    }

    /** Formats a DNA fraction as a percentage with up to two decimal places. */
    public static String percentText(double fraction) {
        if (!Double.isFinite(fraction)) {
            return "0";
        }
        return BigDecimal.valueOf(fraction).movePointRight(2).setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
    }

    /** Returns the translated DNA percentage label. */
    public MutableComponent getFormattedDNA() {
        return Component.translatable("tooltip.projectnublar.dna_percent",
                percentText(getDnaPercentage()));
    }

    public MutableComponent getFormattedDNANoDescriptor() {
        return Component.literal(Mth.floor(getDnaPercentage() * 100) + "%");
    }

    /** Records the drawn fish's pattern and base colours. */
    public void addTFish(TropicalFish tropicalFish) {
        tFish1 = tropicalFish.getPatternColor();
        tFish2 = tropicalFish.getBaseColor();
    }

    /**
     * The stack's {@link DataComponentInit#DNA_DATA} as a new object the caller may change (a
     * {@link #copy}; ruling P120). A stack without the component gives {@link #missing()}. A caller
     * that only reads uses {@code stack.get(DNA_DATA)} and never changes the result.
     */
    public static DNAData fromStack(ItemStack stack) {
        DNAData data = stack.get(DataComponentInit.DNA_DATA.get());
        return data != null ? data.copy() : missing();
    }

    /**
     * What 1.20.1 read from a missing compound (ruling P131): the decode of an empty compound, a new
     * pig sample with no DNA.
     */
    static DNAData missing() {
        return CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow();
    }

    /**
     * Stores {@link #storedCopy()} as the stack's {@link DataComponentInit#DNA_DATA}, so a later
     * change to this object does not reach the stack (ruling P120).
     */
    public void saveTo(ItemStack stack) {
        stack.set(DataComponentInit.DNA_DATA.get(), storedCopy());
    }

    /**
     * The value {@link #saveTo} stores: a {@link #copy} whose null entity type is the entity
     * registry's default (pig). 1.20.1 saved through NBT, which wrote a null type as the default key,
     * so the stored sample equals what a 1.20.1 save and load gave (ruling P133).
     */
    DNAData storedCopy() {
        DNAData data = copy();
        if (data.entityType == null) {
            data.entityType = BuiltInRegistries.ENTITY_TYPE.getValue(BuiltInRegistries.ENTITY_TYPE.getDefaultKey());
        }
        return data;
    }

    /** Returns a separate sample with every saved field and the version. */
    public DNAData copy() {
        DNAData data = new DNAData();
        data.version = version;
        data.entityType = entityType;
        data.dnaPercentage = dnaPercentage;
        data.variant = variant;
        data.fossilPiece = fossilPiece;
        data.quality = quality;
        data.isEmbryo = isEmbryo;
        data.biomeGroup = biomeGroup;
        data.biome = biome;
        data.source = source;
        data.state = state;
        data.tFish1 = tFish1;
        data.tFish2 = tFish2;
        data.allVariants = allVariants;
        return data;
    }

    public static String createStorageKey(EntityType<?> entityType, String variant) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entityType) + (variant == null ? "" : "_" + variant);
    }

    public DinoData.EntityInfo getEntityInfo() {
        return new DinoData.EntityInfo(entityType, variant);
    }

    /** Compares all saved sample fields except the version. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DNAData other)) {
            return false;
        }
        return entityType == other.entityType
                && Double.compare(dnaPercentage, other.dnaPercentage) == 0
                && Objects.equals(variant, other.variant)
                && Objects.equals(fossilPiece, other.fossilPiece)
                && quality == other.quality
                && biomeGroup == other.biomeGroup
                && Objects.equals(biome, other.biome)
                && source == other.source
                && state == other.state
                && tFish1 == other.tFish1
                && tFish2 == other.tFish2
                && allVariants.equals(other.allVariants)
                && isEmbryo == other.isEmbryo;
    }

    @Override
    public int hashCode() {
        return Objects.hash(entityType, dnaPercentage, variant, fossilPiece, quality, isEmbryo,
                biomeGroup, biome, source, state, tFish1, tFish2, allVariants);
    }
}
