package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.api.util.NublarMath;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.SharedConstants;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The full genetic make-up of a (future) dinosaur: base species, per-entity DNA percentages,
 * explicitly-set gene values, layer colors, and incubation progress.
 *
 * <p>Items carry it as the {@link DataComponentInit#DINO_DATA} component, saved through
 * {@link #CODEC}; every key name below is a frozen save contract. F1.5 adds the layer colours, the
 * gender choice, the look choices, the rolled variation and the source drive under keys of their
 * own, each optional (it replaces ruling P128: the colours are saved and synced now). The pigment
 * genes and the DNA shares of the fossil biomes that favour a condition have such keys too. The
 * final-gene cache is not saved, so it takes no part in {@link #equals}; the {@code version} read
 * from a save takes no part either, so a stack saved before a version change still stacks with the
 * same data saved now (ruling P122).
 */
public class DinoData {
    private static final String BASE_PERCENTAGE_KEY = "basePercentage";
    private static final String ENTITY_PERCENTAGES_KEY = "entityPercentages";
    private static final String ENTITY_ENTRY_PREFIX = "entity_";
    private static final String TYPE_KEY = "type";
    private static final String VARIANT_KEY = "variant";
    private static final String PERCENTAGE_KEY = "percentage";
    private static final String GENES_KEY = "genes";
    private static final String BASE_DINO_KEY = "baseDino";
    private static final String INCUBATION_PROGRESS_KEY = "incubationProgress";
    private static final String INCUBATION_TIME_LEFT_KEY = "incubationTimeLeft";
    private static final String LAYER_COLOURS_KEY = "layerColours";
    private static final String GENDER_CHOICE_KEY = "genderChoice";
    private static final String GENDER_SURE_KEY = "genderSure";
    private static final String LOOK_KEY = "look";
    private static final String VARIATION_KEY = "variation";
    private static final String SOURCE_DRIVE_KEY = "sourceDrive";
    private static final String PIGMENT_KEY = "pigment";
    private static final String PIGMENT_PULL_KEY = "pigmentPull";
    private static final String CREST_KEY = "crest";

    /**
     * The most layer colours a genome holds, each under its {@link VariantLayer} (D811). Today's
     * art has at most 12 colour layer names over both sexes (Gallimimus); the largest species gets
     * four variants (Parasaurolophus, D809): 48 keys, plus 12 keys of the own set, 60. 96 leaves
     * room and keeps the saved list near 10 KiB, under the 32 KiB limit of a packet to the server.
     */
    public static final int MAX_LAYER_COLOURS = 96;

    /** The most donor entries of an edit wish ({@link #WISH_STREAM_CODEC}): the mix has 3 slots. */
    public static final int MAX_WISH_DONORS = 16;

    /** The most gene values of an edit wish ({@link #WISH_STREAM_CODEC}): about 30 genes exist. */
    public static final int MAX_WISH_GENES = 64;

    /** The old gender gene's value for a male; any other value was female (decision 10). */
    private static final double OLD_MALE_GENE_VALUE = 2.0;

    /** The gender gene, a lookup key into the overrides: genes are equal by name. */
    private static final Genes.Gene GENDER_GENE = Genes.byName("gender");

    /** Sentinel meaning "not incubating"/"unknown" for the incubation fields below. */
    private static final int NOT_SET = -1;

    /**
     * An entity type id as 1.20.1's toNBT wrote it and fromNBT read it: the write is {@code getKey},
     * so a null type writes the registry's default key (pig); an unknown id fails the read.
     * The read passes the saved id through the species redirects ({@link IdRedirects}) first.
     */
    private static final Codec<EntityType<?>> ENTITY_TYPE_ID = entityTypeId(IdRedirects.SPECIES);

    /** One {@code entityPercentages} entry: {@code type}, {@code variant} when not null, {@code percentage}. */
    private static final Codec<Map.Entry<EntityInfo, Double>> ENTITY_PERCENTAGE = RecordCodecBuilder.create(
            instance -> instance.group(
                    ENTITY_TYPE_ID.fieldOf(TYPE_KEY).forGetter(entry -> entry.getKey().type()),
                    Codec.STRING.optionalFieldOf(VARIANT_KEY).forGetter(entry -> Optional.ofNullable(entry.getKey().variant())),
                    Codec.DOUBLE.optionalFieldOf(PERCENTAGE_KEY, 0D).forGetter(Map.Entry::getValue)
            ).apply(instance, (type, variant, percentage) -> Map.entry(new EntityInfo(type, variant.orElse(null)), percentage)));

    /** The raw {@code entityPercentages} compound, before its entries are read. */
    private static final Codec<Map<String, Map.Entry<EntityInfo, Double>>> RAW_ENTITY_PERCENTAGES =
            Codec.unboundedMap(Codec.STRING, ENTITY_PERCENTAGE);

    /** The raw {@code genes} compound, before the gene names are resolved. */
    private static final Codec<Map<String, Double>> RAW_GENES =
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE);

    /**
     * The saved form, with the keys, the shape and the missing-key defaults of 1.20.1's toNBT and
     * fromNBT (rulings P127, P146), so items, dinosaurs and Sequencers saved on 1.20.1 load. The root
     * {@code version} key is new: it always writes {@link SaveVersion#CURRENT} and reads 0 when
     * missing. The F1.5 keys (the private {@code EditFields.MAP_CODEC}) sit beside the old ones; a
     * default value is not written, and a missing key reads as its default.
     */
    public static final Codec<DinoData> CODEC = codec(RAW_ENTITY_PERCENTAGES, RAW_GENES);

    /** {@link #CODEC} on the network, as an NBT tag. */
    public static final StreamCodec<RegistryFriendlyByteBuf, DinoData> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /**
     * The edit wish of the Sequencer's screen on the network (F1.5b Task 16): {@link #CODEC}, but
     * a raw {@code entityPercentages} compound of more than {@link #MAX_WISH_DONORS} entries or a
     * raw {@code genes} compound of more than {@link #MAX_WISH_GENES} entries fails the decode,
     * before its entries are merged or dropped. The saved form has no such bound.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, DinoData> WISH_STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(
                    codec(
                            ExtraCodecs.sizeLimitedMap(RAW_ENTITY_PERCENTAGES, MAX_WISH_DONORS),
                            ExtraCodecs.sizeLimitedMap(RAW_GENES, MAX_WISH_GENES)));

    private int version = SaveVersion.CURRENT;
    private double basePercentage;
    private double incubationProgress = NOT_SET;
    private int incubationTimeLeft = NOT_SET;
    private EntityType<?> baseDino = null;
    private Map<EntityInfo, Double> entityPercentages = new HashMap<>();
    private Map<Genes.Gene, Double> advancedGenes = new HashMap<>();
    private Map<Genes.Gene, Double> finalGenes = new HashMap<>();
    /** Immutable; a change sets a new value ({@link #setEditFields}), so a copy may share it. */
    private EditFields editFields = EditFields.NONE;
    /**
     * The renderer reads these each frame, so {@link #setEditFields} works them out once per change
     * of {@link #editFields}: the colour of each layer of the model variant, by layer name, and the
     * rolled gender or null. They follow from {@link #editFields} and take no part in equals.
     */
    private Map<String, LayerColour> modelColours = Map.of();
    private @Nullable Gender rolledGender;

    public DinoData() {
    }

    /**
     * The decoded form; {@link #CODEC} and {@link #copy} build through it. The maps are copied; the
     * F1.5 fields are immutable and shared.
     */
    private DinoData(int version, double basePercentage, Map<EntityInfo, Double> entityPercentages,
                     Map<Genes.Gene, Double> advancedGenes, @Nullable EntityType<?> baseDino,
                     double incubationProgress, int incubationTimeLeft, EditFields editFields) {
        this.version = version;
        this.basePercentage = basePercentage;
        this.entityPercentages = new HashMap<>(entityPercentages);
        this.advancedGenes = new HashMap<>(advancedGenes);
        this.baseDino = baseDino;
        this.incubationProgress = incubationProgress;
        this.incubationTimeLeft = incubationTimeLeft;
        setEditFields(Objects.requireNonNull(editFields, "editFields"));
    }

    /**
     * Builds the {@link #ENTITY_TYPE_ID} codec, which passes each saved id through
     * {@link IdRedirects#species(Identifier, Map)} with {@code table} before the registry lookup.
     * {@link #ENTITY_TYPE_ID} uses the shipped table; a test passes a table of its own.
     */
    static Codec<EntityType<?>> entityTypeId(Map<Identifier, Identifier> table) {
        return Identifier.CODEC.comapFlatMap(
                saved -> {
                    Identifier id = IdRedirects.species(saved, table);
                    return BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                            .<DataResult<EntityType<?>>>map(DataResult::success)
                            .orElseGet(() -> DataResult.error(() -> unknownTypeMessage(saved, id)));
                },
                type -> BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    /** The decode error for an unregistered id; for a redirected id it also names the saved id. */
    private static String unknownTypeMessage(Identifier saved, Identifier id) {
        String message = "Unknown entity type: " + id;
        return id.equals(saved) ? message : message + " (saved as " + saved + ")";
    }

    /**
     * The entity type that 1.20.1's toNBT wrote (ruling P131): {@code getKey(type)}, which is the
     * entity registry's default key (pig) for a null type. fromNBT and {@link #CODEC} read a missing
     * {@code baseDino} key as null.
     */
    private static EntityType<?> savedEntityType(@Nullable EntityType<?> type) {
        return type != null
                ? type
                : BuiltInRegistries.ENTITY_TYPE.getValue(BuiltInRegistries.ENTITY_TYPE.getDefaultKey());
    }

    /**
     * Builds the record codec of {@link #CODEC} on two raw compounds: {@link #CODEC} passes the
     * unbounded ones, {@link #WISH_STREAM_CODEC} the bounded ones, so no other field can differ.
     */
    private static Codec<DinoData> codec(
            Codec<Map<String, Map.Entry<EntityInfo, Double>>> rawEntityPercentages,
            Codec<Map<String, Double>> rawGenes) {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.optionalFieldOf(SaveVersion.KEY, 0)
                        .forGetter(data -> SaveVersion.CURRENT),
                Codec.DOUBLE.optionalFieldOf(BASE_PERCENTAGE_KEY, 0D)
                        .forGetter(data -> data.basePercentage),
                entityPercentagesField(rawEntityPercentages)
                        .forGetter(data -> data.entityPercentages),
                genesField(rawGenes).forGetter(data -> data.advancedGenes),
                ENTITY_TYPE_ID.optionalFieldOf(BASE_DINO_KEY)
                        .forGetter(data -> Optional.of(savedEntityType(data.baseDino))),
                Codec.DOUBLE.optionalFieldOf(INCUBATION_PROGRESS_KEY, (double) NOT_SET)
                        .forGetter(data -> data.incubationProgress),
                Codec.INT.optionalFieldOf(INCUBATION_TIME_LEFT_KEY, NOT_SET)
                        .forGetter(data -> data.incubationTimeLeft),
                EditFields.MAP_CODEC.forGetter(data -> data.editFields)
        ).apply(instance, (version, basePercentage, entityPercentages, genes, baseDino,
                           incubationProgress, incubationTimeLeft, editFields) ->
                new DinoData(version, basePercentage, entityPercentages, genes,
                        baseDino.orElse(null), incubationProgress, incubationTimeLeft,
                        editFields)));
    }

    /**
     * {@code entityPercentages} in 1.20.1's shape (ruling P146): a compound of entries keyed
     * {@code entity_0} to {@code entity_<n-1>}. The read takes every entry whatever its key, as
     * 1.20.1's fromNBT did; a missing key reads as no entity.
     */
    private static MapCodec<Map<EntityInfo, Double>> entityPercentagesField(
            Codec<Map<String, Map.Entry<EntityInfo, Double>>> raw) {
        return raw.optionalFieldOf(ENTITY_PERCENTAGES_KEY, Map.of()).xmap(
                entries -> {
                    Map<EntityInfo, Double> percentages = new HashMap<>();
                    entries.values()
                            .forEach(entry -> percentages.put(entry.getKey(), entry.getValue()));
                    return percentages;
                },
                percentages -> {
                    Map<String, Map.Entry<EntityInfo, Double>> entries = new HashMap<>();
                    int index = 0;
                    for (Map.Entry<EntityInfo, Double> entry : percentages.entrySet()) {
                        entries.put(ENTITY_ENTRY_PREFIX + index++, entry);
                    }
                    return entries;
                });
    }

    /**
     * {@code genes}: gene name to value. A name passes through {@link IdRedirects#gene}, then
     * resolves through {@link Genes#byName} as in 1.20.1's fromNBT; an unknown name is dropped
     * (ruling P129). {@link IdRedirects#putMerged} joins two old names of one gene.
     */
    private static MapCodec<Map<Genes.Gene, Double>> genesField(Codec<Map<String, Double>> raw) {
        return raw.optionalFieldOf(GENES_KEY, Map.of()).xmap(
                names -> {
                    Map<Genes.Gene, Double> genes = new HashMap<>();
                    names.forEach((name, value) -> {
                        Genes.Gene gene = Genes.byName(IdRedirects.gene(name));
                        if (gene != null) {
                            IdRedirects.putMerged(genes, gene, value);
                        }
                    });
                    return genes;
                },
                genes -> {
                    Map<String, Double> names = new HashMap<>();
                    genes.forEach((gene, value) -> names.put(gene.name(), value));
                    return names;
                });
    }

    /** The version the data was saved with: {@code 0} for a save without the key, {@link SaveVersion#CURRENT} when new. */
    public int getVersion() {
        return version;
    }

    /**
     * Returns the colour of each layer that the player coloured, under its variant and layer name
     * (D811): two variants' layers with the same name keep their own colours. An immutable map of
     * at most {@link #MAX_LAYER_COLOURS}; a layer with no entry is unset. The hatch's rolled
     * colours are apart, in {@link CloneVariation#layerColours()}.
     */
    public Map<VariantLayer, LayerColour> layerColours() {
        return editFields.layerColours();
    }

    /**
     * Returns the colour of one layer of one variant.
     *
     * @param key the variant and layer
     * @return its colour; {@link LayerColour#UNSET} when the player did not colour it
     */
    public LayerColour layerColour(VariantLayer key) {
        return editFields.layerColours().getOrDefault(key, LayerColour.UNSET);
    }

    /**
     * Returns the colour of a layer of the skin set that the animal wears: the set of the
     * Phenotype's Variant pick, else the animal's own set ({@link Phenotype#modelVariant()}). The
     * player's colour lies over the hatch's rolled colour. A look with layers of several sets reads
     * the colour of each set ({@code SkinLooks}). One lookup in a map made when the colours, the
     * rolled values or the look change, no allocation.
     *
     * @param layer the layer name; {@code base} for the base pass
     * @return its colour; {@link LayerColour#UNSET} when neither the player nor the hatch coloured
     *     it
     */
    public LayerColour colourOf(String layer) {
        return modelColours.getOrDefault(layer, LayerColour.UNSET);
    }

    /**
     * Returns the colours that {@link #colourOf} reads, by layer name. Each change of the colours,
     * the rolled values or the look sets a new map, also when the legacy Edit page changes this
     * genome in place ({@link #setLayerColours}), so a cache may compare it by identity.
     *
     * @return the colours of the model variant's layers; immutable
     */
    public Map<String, LayerColour> modelColours() {
        return modelColours;
    }

    /**
     * Returns a copy of this genome with {@code colours} as its layer colours.
     *
     * @param colours the colour of each layer by its variant and name; copied, unset entries
     *     left out
     * @return the new genome; this one does not change
     * @throws IllegalArgumentException if there are more than {@link #MAX_LAYER_COLOURS} colours
     * @throws NullPointerException if {@code colours}, a key or a colour is null
     */
    public DinoData withLayerColours(Map<VariantLayer, LayerColour> colours) {
        DinoData data = copy();
        data.setLayerColours(colours);
        return data;
    }

    /**
     * Sets {@code colours} as this genome's layer colours, in place. The legacy Edit page uses it:
     * it changes the client Sequencer's genome in place, and its preview reads that genome. Other
     * code takes {@link #withLayerColours}.
     *
     * @param colours the colour of each layer by its variant and name; copied, unset entries
     *     left out
     * @throws IllegalArgumentException if there are more than {@link #MAX_LAYER_COLOURS} colours
     * @throws NullPointerException if {@code colours}, a key or a colour is null
     */
    public void setLayerColours(Map<VariantLayer, LayerColour> colours) {
        EditFields fields = editFields;
        setEditFields(new EditFields(colours, fields.genderChoice(), fields.genderSure(),
                fields.look(), fields.variation(), fields.sourceDrive(), fields.pigment(),
                fields.pigmentPull(), fields.crest()));
    }

    /** Sets the F1.5 fields and works out again what the renderer reads from them each frame. */
    private void setEditFields(EditFields fields) {
        editFields = fields;
        modelColours = modelColoursOf(fields);
        rolledGender = fields.variation().gender().orElse(null);
    }

    /**
     * The colours of the model variant's layers, by layer name: what {@link #colourOf} reads. The
     * player's colours lie over the hatch's rolled ones.
     */
    private static Map<String, LayerColour> modelColoursOf(EditFields fields) {
        Map<VariantLayer, LayerColour> rolled = fields.variation().layerColours();
        if (fields.layerColours().isEmpty() && rolled.isEmpty()) {
            return Map.of();
        }
        String variant = fields.look().phenotype().modelVariant();
        Map<String, LayerColour> colours = new HashMap<>();
        putVariantColours(colours, rolled, variant);
        putVariantColours(colours, fields.layerColours(), variant);
        return Map.copyOf(colours);
    }

    /** Puts the colours of one variant's layers into {@code colours}, by layer name. */
    private static void putVariantColours(Map<String, LayerColour> colours,
                                          Map<VariantLayer, LayerColour> layers, String variant) {
        for (Map.Entry<VariantLayer, LayerColour> entry : layers.entrySet()) {
            if (entry.getKey().variant().equals(variant)) {
                colours.put(entry.getKey().layer(), entry.getValue());
            }
        }
    }

    /** Returns the gender that the player picked; {@link GenderChoice#RANDOM} when none. */
    public GenderChoice genderChoice() {
        return editFields.genderChoice();
    }

    /**
     * Returns true when the gender pick is sure: the player clicked for it (D906) and the drive
     * allowed it since ({@link EditRules#storedSure}). In an edit packet it is only the click of
     * that edit; the server keeps the flag of its own genome.
     */
    public boolean genderSure() {
        return editFields.genderSure();
    }

    /**
     * Returns a copy of this genome with a gender pick.
     *
     * @param choice the pick
     * @param sure whether the pick is sure
     * @return the new genome; this one does not change
     */
    public DinoData withGenderChoice(GenderChoice choice, boolean sure) {
        EditFields fields = editFields;
        return withEditFields(new EditFields(fields.layerColours(), choice, sure, fields.look(),
                fields.variation(), fields.sourceDrive(), fields.pigment(),
                fields.pigmentPull(), fields.crest()));
    }

    /** Returns the looks that the player picked; {@link LookChoices#NONE} when none. */
    public LookChoices lookChoices() {
        return editFields.look();
    }

    /**
     * Returns a copy of this genome with {@code look} as its look choices.
     *
     * @param look the look choices
     * @return the new genome; this one does not change
     */
    public DinoData withLookChoices(LookChoices look) {
        EditFields fields = editFields;
        return withEditFields(new EditFields(fields.layerColours(), fields.genderChoice(),
                fields.genderSure(), look, fields.variation(), fields.sourceDrive(),
                fields.pigment(), fields.pigmentPull(), fields.crest()));
    }

    /** Returns what the hatch rolled; {@link CloneVariation#EMPTY} before the hatch. */
    public CloneVariation variation() {
        return editFields.variation();
    }

    /**
     * Returns a copy of this genome with {@code variation} as what its hatch rolled.
     *
     * @param variation the rolled values
     * @return the new genome; this one does not change
     */
    public DinoData withVariation(CloneVariation variation) {
        EditFields fields = editFields;
        return withEditFields(new EditFields(fields.layerColours(), fields.genderChoice(),
                fields.genderSure(), fields.look(), variation, fields.sourceDrive(),
                fields.pigment(), fields.pigmentPull(), fields.crest()));
    }

    /**
     * Returns whether the animal is a clone that a player coloured: the lab egg that it hatched
     * from held a colour of the player. False before the hatch and for a bred young.
     */
    public boolean coloursEdited() {
        return editFields.variation().coloursEdited();
    }

    /**
     * Returns the pigment genes, which decide whether the animal is an albino or has another
     * pigment condition; {@link PigmentGenes#NORMAL} for a genome with none. A young gets one copy
     * of each gene from each parent.
     */
    public PigmentGenes pigment() {
        return editFields.pigment();
    }

    /**
     * Returns a copy of this genome with {@code genes} as its pigment genes.
     *
     * @param genes the pigment genes
     * @return the new genome; this one does not change
     */
    public DinoData withPigment(PigmentGenes genes) {
        EditFields fields = editFields;
        return withEditFields(new EditFields(fields.layerColours(), fields.genderChoice(),
                fields.genderSure(), fields.look(), fields.variation(), fields.sourceDrive(),
                genes, fields.pigmentPull(), fields.crest()));
    }

    /**
     * Returns how much of the DNA comes from biomes that raise the chance of a pigment condition
     * at the hatch; {@link PigmentPull#NONE} for a genome that no run of a Sequencer wrote it in.
     */
    public PigmentPull pigmentPull() {
        return editFields.pigmentPull();
    }

    /**
     * Returns a copy of this genome with {@code pull} as the pull of its fossil biomes.
     *
     * @param pull the DNA shares of the favouring biomes
     * @return the new genome; this one does not change
     */
    public DinoData withPigmentPull(PigmentPull pull) {
        EditFields fields = editFields;
        return withEditFields(new EditFields(fields.layerColours(), fields.genderChoice(),
                fields.genderSure(), fields.look(), fields.variation(), fields.sourceDrive(),
                fields.pigment(), pull, fields.crest()));
    }

    /**
     * Returns the crest that the animal was given, by the biomes of its fossils or by a parent;
     * empty for a species with one crest or none, and for an animal of a spawn egg. A pick of the
     * player lies over it ({@link CrestLook#shape}).
     */
    public Optional<String> crest() {
        return editFields.crest();
    }

    /**
     * Returns a copy of this genome with another crest that the animal was given.
     *
     * @param shape one of {@link CrestLook#SHAPES}
     * @return the new genome; this one does not change
     */
    DinoData withCrest(String shape) {
        EditFields fields = editFields;
        return withEditFields(new EditFields(fields.layerColours(), fields.genderChoice(),
                fields.genderSure(), fields.look(), fields.variation(), fields.sourceDrive(),
                fields.pigment(), fields.pigmentPull(), Optional.of(shape)));
    }

    /**
     * Returns the id of the drive that the server checked the genome's last edit against; empty for
     * a genome that no checked edit touched. The edits belong to that drive: with another one in
     * the slot the Sequencer starts from a clean genome ({@link EditRules#ownEdits}).
     */
    public Optional<UUID> sourceDrive() {
        return editFields.sourceDrive();
    }

    /**
     * Returns a copy of this genome that names {@code drive} as its source drive.
     *
     * @param drive the drive's id
     * @return the new genome; this one does not change
     */
    public DinoData withSourceDrive(UUID drive) {
        EditFields fields = editFields;
        return withEditFields(new EditFields(fields.layerColours(), fields.genderChoice(),
                fields.genderSure(), fields.look(), fields.variation(), Optional.of(drive),
                fields.pigment(), fields.pigmentPull(), fields.crest()));
    }

    /**
     * Returns the genome that a bred young of this animal hatches from: a copy with no rolled
     * values, the gender choice Random (not sure), no old gender gene and no named variant: its
     * name and genes are this animal's alone, and the skin stays (D800). The pigment genes stay
     * too, but not the player's picks of a pigment condition and of the yellow tips, which were for
     * this animal ({@link LookChoices#forBredYoung}), and not the pull of the fossil biomes, which
     * acts on a clone from a drive only. The young's own hatch roll ({@link CloneRoll}) then gives
     * it a gender at even odds, as for an unedited egg, whatever gender this genome picked, held or
     * rolled.
     *
     * @return the new genome; this one does not change
     */
    public DinoData toBredYoung() {
        EditFields fields = editFields;
        DinoData young = withEditFields(new EditFields(fields.layerColours(), GenderChoice.RANDOM,
                false, fields.look().forBredYoung(), CloneVariation.EMPTY, fields.sourceDrive(),
                fields.pigment(), PigmentPull.NONE, fields.crest()));
        // The roll keeps an old gene's gender (a creative-tab egg); with no gene it flips a coin.
        young.advancedGenes.remove(GENDER_GENE);
        return NamedVariants.withoutName(young);
    }

    /** A copy of this genome with {@code fields} as its F1.5 fields. */
    private DinoData withEditFields(EditFields fields) {
        DinoData data = copy();
        data.setEditFields(fields);
        return data;
    }

    /**
     * Returns the sum of the donor shares in percent. A genome of the legacy Edit page holds the
     * base species in its donor map (decision 8); that entry is not a donor and is left out.
     */
    public double donorSharePercent() {
        double share = 0;
        for (Map.Entry<EntityInfo, Double> entry : entityPercentages.entrySet()) {
            if (entry.getKey().type() != baseDino) {
                share += entry.getValue();
            }
        }
        return share;
    }

    /**
     * Returns the edit slots that the genome uses (D576): one for each number gene with an edit
     * that is not 0; one for the colour gene when the player coloured any layer (all layers
     * together; the hatch's rolled colours use none); one for a sure Male or Female pick (a pick
     * that is not sure, and Random, use none); one for the horn set; one for the horn colour; one
     * for the yellow tips, picked on or off; one for the pigment pick; one for each special gene.
     * The other picks of the Phenotype gene and a named variant use none (D811, D800).
     */
    public int editCount() {
        int edits = 0;
        for (Map.Entry<Genes.Gene, Double> override : advancedGenes.entrySet()) {
            Genes.Gene gene = override.getKey();
            if (gene != null && gene.kind() == GeneKind.NUMBER && override.getValue() != 0D) {
                edits++;
            }
        }
        // The map holds no unset colour, so any entry is a coloured layer.
        if (!editFields.layerColours().isEmpty()) {
            edits++;
        }
        if (editFields.genderSure() && editFields.genderChoice() != GenderChoice.RANDOM) {
            edits++;
        }
        LookChoices look = editFields.look();
        if (look.hornSet().isPresent()) {
            edits++;
        }
        if (look.hornColour().isPresent()) {
            edits++;
        }
        if (look.yellowTips().isPresent()) {
            edits++;
        }
        if (look.phenotype().pigment().isPresent()) {
            edits++;
        }
        return edits + look.specialGenes().size();
    }

    /**
     * Returns the animal's gender: the rolled gender, else male for the old gender gene value 2.0,
     * else female (decision 10). The renderer calls it each frame: it reads no gene table and no
     * {@code Optional}.
     */
    public Gender gender() {
        if (rolledGender != null) {
            return rolledGender;
        }
        Double oldGene = advancedGenes.get(GENDER_GENE);
        return oldGene != null && oldGene.doubleValue() == OLD_MALE_GENE_VALUE
                ? Gender.MALE
                : Gender.FEMALE;
    }

    /** Returns true when the hatch rolled the gender, as {@link #variation()} holds it. */
    public boolean isGenderRolled() {
        return rolledGender != null;
    }

    /**
     * The stack's {@link DataComponentInit#DINO_DATA} as a new object the caller may change (a
     * {@link #copy}; ruling P120). A stack without the component gives what the 1.20.1 read of a
     * missing compound gave: the decode of an empty compound (no base, no entity, not incubating).
     * A caller that only reads uses {@code stack.get(DINO_DATA)} and never changes the result.
     */
    public static DinoData fromStack(ItemStack stack) {
        DinoData data = stack.get(DataComponentInit.DINO_DATA.get());
        return data != null ? data.copy() : CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow();
    }

    public Map<EntityInfo, Double> getEntityPercentages() {
        return entityPercentages;
    }

    public void addEntity(EntityInfo type, double percentage) {
        entityPercentages.put(type, percentage);
    }

    // TODO(BUG): the map is keyed by EntityInfo, so remove(EntityType) never matches and this
    // method is always a no-op.
    public void removeEntity(EntityType<?> type) {
        entityPercentages.remove(type);
    }

    public void setBasePercentage(double basePercentage) {
        this.basePercentage = basePercentage;
    }

    public void setGeneValue(Genes.Gene gene, double value) {
        advancedGenes.put(gene, value);
    }

    /**
     * Removes the value of a gene, so the genome holds no entry for it. The Edit tab's form
     * ({@link EditForm}) drops with it the entries of the legacy Edit page that are no
     * edit: a 0, and a value of the colour or the gender gene.
     *
     * @param gene the gene
     */
    public void removeGeneValue(Genes.Gene gene) {
        advancedGenes.remove(gene);
    }

    public void addGeneValue(Genes.Gene gene, double value) {
        if (!advancedGenes.containsKey(gene)) {
            advancedGenes.put(gene, value);
        } else {
            advancedGenes.put(gene, advancedGenes.get(gene) + value);
        }
    }

    public double getBasePercentage() {
        return basePercentage;
    }

    /** The gene values set explicitly in the sequencer's edit tab, read-only; the server validates them. */
    public Map<Genes.Gene, Double> getAdvancedGenes() {
        return Collections.unmodifiableMap(advancedGenes);
    }

    public EntityType<?> getBaseDino() {
        return baseDino;
    }

    public double getEntityPercentage(EntityInfo type) {
        return entityPercentages.getOrDefault(type, 0D);
    }

    /**
     * Returns the player's number edits and the genes of a named variant, with donor effects and
     * trade-offs, and the egg's other display values. A hatch roll must affect neither a displayed
     * gene nor the old gender tag.
     */
    public EggValues eggValues() {
        DinoData egg = variation().isEmpty() ? this : withVariation(CloneVariation.EMPTY);
        GenderChoice choice = genderChoice();
        if (choice == GenderChoice.RANDOM && advancedGenes.containsKey(GENDER_GENE)) {
            choice = egg.gender() == Gender.MALE ? GenderChoice.MALE : GenderChoice.FEMALE;
        }

        RiskCoefficients coefficients = riskCoefficients();
        double failure;
        try {
            failure = GenomeRisk.evaluate(egg, coefficients).failureChance();
        } catch (IllegalArgumentException _) {
            // Use CloneRoll's zero risk for bad shares without logging on every hover frame.
            return new EggValues(Map.of(), 0, choice, incubationTimeLeft);
        }

        Map<Genes.Gene, Double> variantGenes = lookChoices().phenotype().namedVariantGenes();
        if (variantGenes.isEmpty() && (advancedGenes.isEmpty()
                || advancedGenes.size() == 1 && advancedGenes.containsKey(GENDER_GENE))) {
            return new EggValues(Map.of(), failure, choice, incubationTimeLeft);
        }
        GeneValues values;
        try {
            values = GeneValues.of(egg, GeneTable.current(), DonorEffects.noDonorJump(baseDino),
                    editGates(), coefficients);
        } catch (IllegalArgumentException _) {
            // As in createToolTip, omit effects if a damaged save has a non-finite gain.
            return new EggValues(Map.of(), failure, choice, incubationTimeLeft);
        }
        Map<String, Double> effects = new LinkedHashMap<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            // As in GeneValues: a gene that the variant sets, also at 0, in place of the own edit.
            Double edit = advancedGenes.get(gene);
            boolean set = variantGenes.containsKey(gene) || edit != null && edit != 0;
            if (gene.kind() == GeneKind.NUMBER && set) {
                effects.put(gene.name(), values.percent(gene));
            }
        }
        return new EggValues(effects, failure, choice, incubationTimeLeft);
    }

    /**
     * The unrolled values of an egg, in gene order.
     *
     * @param effects final percent of each number gene that an edit or a named variant sets, by
     *     gene id
     * @param failureChance incubation failure probability, from 0 to 1
     * @param gender the saved pick or the gender of a legacy gene
     * @param timeLeftTicks remaining incubation ticks, or -1 when unset
     */
    public record EggValues(Map<String, Double> effects, double failureChance,
                            GenderChoice gender, int timeLeftTicks) {
        /** Keeps an immutable snapshot in display order. */
        public EggValues {
            effects = effects.isEmpty() ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(effects));
            Objects.requireNonNull(gender, "gender");
        }
    }

    /**
     * Appends the incubation status, then one line for each number gene whose percent is not 0, in
     * gene order: its {@link GeneValues} percent, the number that the Edit tab's effect panel
     * shows, with the trade-off costs in it (a speed edit lowers the energy line). A genome that
     * {@link GeneValues#of} refuses (a broken save) shows no gene line, as its animal gets no gene
     * effect ({@link GeneFactors}).
     */
    public void createToolTip(Consumer<Component> tooltip) {
        if (incubationProgress != NOT_SET) {
            int incubationPercentage = (int) NublarMath.round(incubationProgress * 100, 0);
            tooltip.accept(Component.literal("Incubation Progress: " + incubationPercentage + "%"));
        }
        if (incubationTimeLeft != NOT_SET) {
            tooltip.accept(Component.literal(
                    StringUtil.formatTickDuration(incubationTimeLeft, SharedConstants.TICKS_PER_SECOND)));
        }
        GeneValues values;
        try {
            values = GeneValues.of(this, GeneTable.current(), DonorEffects.noDonorJump(baseDino),
                    editGates(), riskCoefficients());
        } catch (IllegalArgumentException _) {
            // A donor share below 0 or not a number: no value to show. GeneFactors logs it once
            // for an animal; a tooltip is drawn every frame, so it does not log.
            return;
        }
        for (Genes.Gene gene : GeneInit.getList()) {
            double percent = values.percent(gene);
            if (percent != 0) {
                tooltip.accept(gene.getTooltip(percent));
            }
        }
    }

    public void finalizeGenes() {
        finalGenes.clear();
        for (Genes.Gene gene : GeneInit.getList()) {
            double value = getFinalGeneValue(gene);
            if (value != 0) {
                finalGenes.put(gene, value);
            }
        }
    }

    public void setBaseDino(EntityType<?> baseDino) {
        this.baseDino = baseDino;
    }

    /**
     * Returns the gene's percent delta: what the donors give ({@link DonorEffects#percent}), plus
     * the edit when the gene has one (decision 9). A donor's jump counts as 0 for a base species in
     * {@link DonorEffects#NO_DONOR_JUMP}.
     *
     * @param gene the gene
     * @return the percent delta; 0 for a genome with no donor value and no edit of the gene
     */
    public double getGeneValue(Genes.Gene gene) {
        // get, not getOrDefault(gene, 0D): a size reader calls this every frame, and 0D boxes.
        Double edit = advancedGenes.get(gene);
        return computeInheritedGeneValue(gene) + (edit == null ? 0 : edit);
    }

    /**
     * Returns the same value as {@link #getGeneValue} (donor value plus edit), through the
     * {@code finalGenes} cache that {@link #finalizeGenes} fills.
     *
     * @param gene the gene
     * @return the percent delta
     */
    public double getFinalGeneValue(Genes.Gene gene) {
        Double cached = finalGenes.get(gene);
        return cached != null ? cached : getGeneValue(gene);
    }

    /** Sums what each donor gives the gene; the base dinosaur in the map has no gene data. */
    private double computeInheritedGeneValue(Genes.Gene gene) {
        // One table for the whole sum: a reload can publish another one at any time.
        GeneTable table = GeneTable.current();
        int maxShare = donorMaxShare();
        boolean noDonorJump = DonorEffects.noDonorJump(baseDino);
        double value = 0;
        for (Map.Entry<EntityInfo, Double> entry : entityPercentages.entrySet()) {
            GeneData donor = table.of(entry.getKey().type);
            value += DonorEffects.percent(gene, donor, entry.getValue(), maxShare, noDonorJump);
        }
        return value;
    }

    /**
     * The server file's {@code editing.donor_max_share}, or its default while no server file is
     * loaded (a unit test, or a client before it joins), as the Processor getters do.
     */
    private static int donorMaxShare() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().donorMaxShare()
                : EditGates.DEFAULTS.donorMaxShare();
    }

    /** The server file's edit gates, or their defaults while no server file is loaded. */
    private static EditGates editGates() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().gates()
                : EditGates.DEFAULTS;
    }

    /** The server file's risk numbers, or their defaults while no server file is loaded. */
    private static RiskCoefficients riskCoefficients() {
        return NublarConfig.SERVER_SPEC.isLoaded()
                ? NublarConfig.editing().risk()
                : RiskCoefficients.DEFAULTS;
    }

    /**
     * A copy of every saved field and the version (ruling P130), the F1.5 fields too. The
     * final-gene cache is not saved, so the copy has its default, as a 1.20.1 save and load did.
     */
    public DinoData copy() {
        return new DinoData(version, basePercentage, entityPercentages, advancedGenes, baseDino,
                incubationProgress, incubationTimeLeft, editFields);
    }

    public String getNameSpace() {
        if (baseDino == null) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(baseDino).getNamespace();
    }

    public String getPath() {
        if (baseDino == null) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(baseDino).getPath();
    }

    public MutableComponent getFormattedType() {
        return MutableComponent.create(baseDino.getDescription().getContents());
    }

    public void setIncubationProgress(double progress) {
        incubationProgress = progress;
    }

    /**
     * Stores {@link #storedCopy()} as the stack's {@link DataComponentInit#DINO_DATA}, so a later
     * change to this object does not reach the stack (ruling P120).
     */
    public void saveTo(ItemStack stack) {
        stack.set(DataComponentInit.DINO_DATA.get(), storedCopy());
    }

    /**
     * The value {@link #saveTo} stores: a {@link #copy} whose null entity types (the base and each
     * entity percentage's type) are the entity registry's default (pig). 1.20.1 saved through NBT,
     * which wrote a null type as the default key, so the stored data equals what a 1.20.1 save and
     * load gave (ruling P133).
     */
    DinoData storedCopy() {
        DinoData data = copy();
        data.baseDino = savedEntityType(baseDino);
        for (EntityInfo info : entityPercentages.keySet()) {
            if (info.type() == null) {
                Double percentage = data.entityPercentages.remove(info);
                data.entityPercentages.put(new EntityInfo(savedEntityType(null), info.variant()), percentage);
            }
        }
        return data;
    }

    public double getIncubationProgress() {
        return incubationProgress;
    }

    public void setIncubationTimeLeft(int ticks) {
        incubationTimeLeft = ticks;
    }

    /**
     * Equal when every saved field is equal, the F1.5 fields too; the version and the gene cache
     * are ignored.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DinoData other)) {
            return false;
        }
        return Double.compare(basePercentage, other.basePercentage) == 0
                && Double.compare(incubationProgress, other.incubationProgress) == 0
                && incubationTimeLeft == other.incubationTimeLeft
                && baseDino == other.baseDino
                && entityPercentages.equals(other.entityPercentages)
                && advancedGenes.equals(other.advancedGenes)
                && editFields.equals(other.editFields);
    }

    @Override
    public int hashCode() {
        return Objects.hash(basePercentage, incubationProgress, incubationTimeLeft, baseDino,
                entityPercentages, advancedGenes, editFields);
    }

    public record EntityInfo(EntityType<?> type, @Nullable String variant) {
        public static Codec<EntityInfo> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("type").forGetter(EntityInfo::type),
                        Codec.STRING.optionalFieldOf("variant", null).forGetter(EntityInfo::variant)
                ).apply(instance, EntityInfo::new)
        );

    }

    /**
     * The fields that F1.5 adds: what the Edit tab picks, the drive that the server's check names
     * and what the hatch rolls; and the pigment genes. Immutable.
     *
     * @param layerColours the colour of each coloured layer by its variant and name, at most
     *     {@link #MAX_LAYER_COLOURS}; never an unset colour
     * @param genderChoice the gender pick
     * @param genderSure whether the pick is sure
     * @param look the look choices
     * @param variation what the hatch rolled
     * @param sourceDrive the drive of the last checked edit
     * @param pigment the pigment genes
     * @param pigmentPull the DNA shares of the biomes that favour a pigment condition
     * @param crest the crest that the animal was given ({@link CrestLook})
     */
    private record EditFields(Map<VariantLayer, LayerColour> layerColours,
                              GenderChoice genderChoice, boolean genderSure, LookChoices look,
                              CloneVariation variation, Optional<UUID> sourceDrive,
                              PigmentGenes pigment, PigmentPull pigmentPull,
                              Optional<String> crest) {
        /** Nothing picked, rolled or named: the value of a genome saved before F1.5. */
        static final EditFields NONE = new EditFields(Map.of(), GenderChoice.RANDOM, false,
                LookChoices.NONE, CloneVariation.EMPTY, Optional.empty(), PigmentGenes.NORMAL,
                PigmentPull.NONE, Optional.empty());

        /**
         * The keys, each optional. Too many layer colours, a key twice, a percent outside 0 to 100
         * or a share of the pull outside 0 to 1 fails the decode; an unknown gender choice reads
         * as Random.
         */
        static final MapCodec<EditFields> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        LayerColours.CODEC.optionalFieldOf(LAYER_COLOURS_KEY, Map.of())
                                .forGetter(EditFields::layerColours),
                        GenderChoice.CODEC
                                .lenientOptionalFieldOf(GENDER_CHOICE_KEY, GenderChoice.RANDOM)
                                .forGetter(EditFields::genderChoice),
                        Codec.BOOL.optionalFieldOf(GENDER_SURE_KEY, false)
                                .forGetter(EditFields::genderSure),
                        LookChoices.CODEC.optionalFieldOf(LOOK_KEY, LookChoices.NONE)
                                .forGetter(EditFields::look),
                        CloneVariation.CODEC.optionalFieldOf(VARIATION_KEY, CloneVariation.EMPTY)
                                .forGetter(EditFields::variation),
                        UUIDUtil.CODEC.optionalFieldOf(SOURCE_DRIVE_KEY)
                                .forGetter(EditFields::sourceDrive),
                        PigmentGenes.CODEC.optionalFieldOf(PIGMENT_KEY, PigmentGenes.NORMAL)
                                .forGetter(EditFields::pigment),
                        PigmentPull.CODEC.optionalFieldOf(PIGMENT_PULL_KEY, PigmentPull.NONE)
                                .forGetter(EditFields::pigmentPull),
                        VariantLayer.ID.optionalFieldOf(CREST_KEY)
                                .forGetter(EditFields::crest)
                ).apply(instance, EditFields::new));

        /**
         * Checks the components and copies the colours, leaving out unset ones: an unset colour is
         * the same as no entry.
         */
        EditFields {
            layerColours = LayerColours.checked(layerColours);
            Objects.requireNonNull(genderChoice, "genderChoice");
            Objects.requireNonNull(look, "look");
            Objects.requireNonNull(variation, "variation");
            Objects.requireNonNull(sourceDrive, "sourceDrive");
            Objects.requireNonNull(pigment, "pigment");
            Objects.requireNonNull(pigmentPull, "pigmentPull");
            Objects.requireNonNull(crest, "crest");
        }
    }
}
