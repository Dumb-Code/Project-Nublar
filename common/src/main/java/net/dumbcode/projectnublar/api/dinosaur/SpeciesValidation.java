package net.dumbcode.projectnublar.api.dinosaur;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.config.ColourGates;
import org.jetbrains.annotations.Nullable;

/**
 * The checks of a species file that its codec does not make (engineering backlog M0.B00
 * "Validation"): keys the codec does not know, and value rules after the decode. Backlog M0.B00:
 * a file with any result fails loudly at load, and the game leaves that species out.
 *
 * <p>Thread-safe: it keeps no mutable state, so a reload worker thread may call it.
 */
public final class SpeciesValidation {
    /** A key that starts with this is a note, such as {@code _basis}, not a field. */
    private static final String NOTE_PREFIX = "_";
    /**
     * The loaders' load-condition keys at the root of a data file. Each loader reads its own
     * key and ignores the other. The species codec and the fossil set codec allow both keys.
     * When a file's conditions are met, Fabric leaves its key in the file and NeoForge removes
     * its own key.
     */
    public static final Set<String> LOAD_CONDITION_KEYS =
            Set.of("fabric:load_conditions", "neoforge:conditions");
    private static final Set<String> ROOT_KEYS = rootKeys();
    /** The known keys of each block and each nested record, by its path in the file. */
    private static final Map<String, Set<String>> RECORD_KEYS = recordKeys();
    /** A list index in a key path, such as the {@code [1]} of {@code look.palettes[1].offset}. */
    private static final Pattern LIST_INDEX = Pattern.compile("\\[\\d+]");
    private static final String PALETTES_FIELD = "look.palettes";
    private static final String FAMILIES_FIELD = "look.colour_families";
    private static final String LINKS_FIELD = "look.colour_links";
    private static final String NAMED_VARIANTS_FIELD = "look.named_variants";
    /** The largest hue span of a family: half a turn to each side reaches every hue. */
    private static final int MAX_HUE_SPAN = 180;

    /** Backlog M0.B00: sizes 0.01 to 15 blocks. */
    private static final double MIN_SIZE_BLOCKS = 0.01;
    private static final double MAX_SIZE_BLOCKS = 15;
    /** The species-wide range of the {@code speed} stat. */
    private static final double MIN_SPEED = 0.05;
    private static final double MAX_SPEED = 2.0;
    private static final double MAX_CHANCE = 1;
    private static final int MAX_BIOME_PERCENT = 100;
    private static final double WEIGHT_SUM = 1;
    private static final double WEIGHT_SUM_TOLERANCE = 0.001;
    private static final double MAX_WEIGHT = 1;
    /** A bound for a typing error, not a balance value (F1.4d). */
    private static final double MAX_COLOUR_RANGE = 3;
    /**
     * The safety ceiling for a species' daily eat and drink rates. It bounds each animal's
     * hunger and thirst ticks per day, including one tick of each at day rollover.
     */
    private static final double MAX_RATE_PER_DAY = 100;
    private static final String RATE_RULE = "above 0 and at most " + MAX_RATE_PER_DAY
            + " (a safety ceiling for the daily need schedule, not a balance value)";
    /**
     * The fewest days without food or water: the need ticks kill an animal when its days without
     * reach the maximum, so a maximum of 0 kills it at its first need tick.
     */
    private static final int MIN_DAYS_WITHOUT_NEED = 1;

    private SpeciesValidation() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns every key of a species file that the codec does not know, in file order: at the
     * root, inside a block, inside a record nested in a block, and inside each entry of a list of
     * records. A key is named by its path: {@code stats.max_helth},
     * {@code group.dominance_weights.rank}, or with the list index counted from 0,
     * {@code behaviour.sleep_windows[1].nap}. A key that starts with {@code _} is a note and never
     * counts, at any level. Both root load-condition keys are allowed. Fabric reads only
     * {@code fabric:load_conditions}, and NeoForge reads only {@code neoforge:conditions}.
     * Each loader ignores the other key. The keys of the free-form maps {@code fossil.biomes} and
     * {@code diet.prey_preferences} are data, not checked. The known keys come from the codecs
     * ({@link SpeciesData#BLOCK_CODECS} and {@code SpeciesData.NESTED_CODECS}), so this list
     * cannot drift from them.
     *
     * @param root the species file
     * @return the unknown keys, empty when there are none; unmodifiable
     */
    public static List<String> unknownKeys(JsonObject root) {
        List<String> unknown = new ArrayList<>();
        addUnknown("", root, ROOT_KEYS, unknown);
        return List.copyOf(unknown);
    }

    /** Adds each unknown key of {@code object}, then checks each known key that is a record. */
    private static void addUnknown(String path, JsonObject object, Set<String> known,
                                   List<String> unknown) {
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(NOTE_PREFIX)) {
                continue;
            }
            String keyPath = path.isEmpty() ? key : path + "." + key;
            if (!known.contains(key)) {
                unknown.add(keyPath);
                continue;
            }
            // A record inside a list entry is known by its path without the list indices.
            Set<String> recordKeys = RECORD_KEYS.get(LIST_INDEX.matcher(keyPath).replaceAll(""));
            if (recordKeys != null) {
                addUnknownInRecord(keyPath, entry.getValue(), recordKeys, unknown);
            }
        }
    }

    /**
     * Checks a record value: one object, or a list whose object entries are named by index. A
     * value of another shape, or a list entry that is not an object, fails in the codec, which
     * names it.
     */
    private static void addUnknownInRecord(String path, JsonElement value, Set<String> known,
                                           List<String> unknown) {
        if (value.isJsonObject()) {
            addUnknown(path, value.getAsJsonObject(), known, unknown);
        } else if (value.isJsonArray()) {
            JsonArray entries = value.getAsJsonArray();
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).isJsonObject()) {
                    addUnknown(path + "[" + i + "]", entries.get(i).getAsJsonObject(), known,
                            unknown);
                }
            }
        }
    }

    /**
     * Returns one message per value rule that {@code data} breaks, in the form
     * {@code field=<key> value=<value> rule=<rule>}, the key as {@code <block>.<key>}. The rules:
     * every number is finite (no NaN or infinity, at any level; such a number breaks only this
     * rule); each {@code _min} at most its {@code _max} (group size, clutch, height range, depth,
     * intelligence rating); base height and height range 0.01 to 15 blocks; no negative stat;
     * {@code speed} 0.05 to 2.0; both hatch rates 0 to 1; a depth pair has both ends or neither;
     * a cathemeral species has {@code sleep_windows}; each dominance weight 0 to 1, and the three
     * sum to 1 (to 0.001); {@code eat_rate_per_day} and {@code drink_rate_per_day} above 0 and at
     * most 100; {@code max_days_without_food} and {@code max_days_without_water} at least 1;
     * any named {@code look.egg_model} in {@link EggModels#all()}; each
     * {@code look.palettes} layer listed once, with palettes or an offset (not both, not neither),
     * each of its palettes weighing more than 0, and an offset from a layer of the same variant
     * that has palettes (not from a missing layer, not from another offset layer);
     * {@code look.colour_range} 0 to 3; each {@code look.colour_families} entry with a member, its
     * lead not among them, its chance 0 to 1 and its hue span 0 to 180; each name of a family or a
     * {@code look.colour_links} entry a layer with palettes, in one family and in one link at most;
     * no link follower in a family or as the lead of a link; each {@code look.named_variants} id
     * listed once, with at least one gene and with the skin of a {@code look.variants} entry or the
     * own set. When the palettes, families and links break no rule, each layer must also have a
     * shade of its own for each sex ({@link ColourSolve}), with each repeated palette counted one
     * time.
     *
     * <p>This form checks the shades with the default {@code colors} values.
     *
     * @param data a decoded species file
     * @return the messages, empty when the record breaks no rule; unmodifiable
     */
    public static List<String> ruleBreaks(SpeciesData data) {
        return ruleBreaks(data, ColourGates.DEFAULTS);
    }

    /**
     * {@link #ruleBreaks(SpeciesData)} with the {@code colors} values that the shades must pass.
     *
     * @param data a decoded species file
     * @param colours the least difference of two layers, and the window of a link follower
     * @return the messages, empty when the record breaks no rule; unmodifiable
     */
    public static List<String> ruleBreaks(SpeciesData data, ColourGates colours) {
        Breaks breaks = new Breaks();
        checkFinite(data, breaks);
        checkStats(data.stats(), breaks);
        checkGroup(data.group(), breaks);
        checkBreeding(data.breeding(), breaks);
        checkGrowth(data.growth(), breaks);
        checkBehaviour(data.behaviour(), breaks);
        checkFossil(data.fossil(), breaks);
        checkCarriedOver(data.carriedOver(), breaks);
        data.look().eggModel().filter(model -> !EggModels.all().contains(model))
                .ifPresent(model -> breaks.add("look.egg_model", model, "known egg model"));
        int breaksBefore = breaks.messages().size();
        checkPalettes(data.look().palettes(), breaks);
        checkFamilies(data.look(), breaks);
        checkLinks(data.look(), breaks);
        if (breaks.messages().size() == breaksBefore) {
            checkShades(data, colours, breaks);
        }
        breaks.within("look.colour_range", data.look().colourRange(), 0, MAX_COLOUR_RANGE);
        checkNamedVariants(data.look(), breaks);
        return breaks.messages();
    }

    /**
     * Names every number of the record that is not finite. It walks the record's own species
     * file form, so a new key of any block, map or list is checked with no change here.
     */
    private static void checkFinite(SpeciesData data, Breaks breaks) {
        JsonElement file = SpeciesData.CODEC.encodeStart(JsonOps.INSTANCE, data)
                .getOrThrow(message -> new IllegalStateException(
                        "A species record does not encode: " + message));
        addNotFinite("", file, breaks);
    }

    private static void addNotFinite(String path, JsonElement element, Breaks breaks) {
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                String key = entry.getKey();
                addNotFinite(path.isEmpty() ? key : path + "." + key, entry.getValue(), breaks);
            }
        } else if (element.isJsonArray()) {
            JsonArray entries = element.getAsJsonArray();
            for (int i = 0; i < entries.size(); i++) {
                addNotFinite(path + "[" + i + "]", entries.get(i), breaks);
            }
        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            double value = element.getAsDouble();
            if (!Double.isFinite(value)) {
                breaks.add(path, value, "a finite number");
            }
        }
    }

    private static void checkStats(SpeciesData.Stats stats, Breaks breaks) {
        breaks.notNegative("stats.max_health", stats.maxHealth());
        stats.healthRegenTicksPerHalfHeart().ifPresent(
                ticks -> breaks.notNegative("stats.health_regen_ticks_per_half_heart", ticks));
        breaks.notNegative("stats.attack_damage", stats.attackDamage());
        breaks.notNegative("stats.defense", stats.defense());
        breaks.within("stats.speed", stats.speed(), MIN_SPEED, MAX_SPEED);
        breaks.notNegative("stats.energy", stats.energy());
        breaks.notNegative("stats.hunger", stats.hunger());
        breaks.notNegative("stats.thirst", stats.thirst());
    }

    private static void checkGroup(SpeciesData.Group group, Breaks breaks) {
        breaks.minNotAboveMax("group.group_size_min", group.groupSizeMin(),
                "group.group_size_max", group.groupSizeMax());
        SpeciesData.DominanceWeights weights = group.dominanceWeights();
        // Each weight alone in 0 to 1, so Dominance.compute keeps its 0 to 1 result.
        breaks.within("group.dominance_weights.age", weights.age(), 0, MAX_WEIGHT);
        breaks.within("group.dominance_weights.size", weights.size(), 0, MAX_WEIGHT);
        breaks.within("group.dominance_weights.aggression", weights.aggression(), 0, MAX_WEIGHT);
        double sum = weights.age() + weights.size() + weights.aggression();
        if (Double.isFinite(sum) && Math.abs(sum - WEIGHT_SUM) > WEIGHT_SUM_TOLERANCE) {
            breaks.add("group.dominance_weights", sum,
                    "age, size and aggression sum to 1 (to " + WEIGHT_SUM_TOLERANCE + ")");
        }
    }

    private static void checkBreeding(SpeciesData.Breeding breeding, Breaks breaks) {
        breaks.minNotAboveMax("breeding.egg_clutch_min", breeding.eggClutchMin(),
                "breeding.egg_clutch_max", breeding.eggClutchMax());
        breaks.within("breeding.hatch_success", breeding.hatchSuccess(), 0, MAX_CHANCE);
        breaks.within("breeding.lab_hatch_success", breeding.labHatchSuccess(), 0, MAX_CHANCE);
    }

    private static void checkGrowth(SpeciesData.Growth growth, Breaks breaks) {
        breaks.within("growth.base_height_blocks", growth.baseHeightBlocks(), MIN_SIZE_BLOCKS,
                MAX_SIZE_BLOCKS);
        Optional<Double> min = growth.heightRangeMin();
        Optional<Double> max = growth.heightRangeMax();
        min.ifPresent(height -> breaks.within("growth.height_range_min", height, MIN_SIZE_BLOCKS,
                MAX_SIZE_BLOCKS));
        max.ifPresent(height -> breaks.within("growth.height_range_max", height, MIN_SIZE_BLOCKS,
                MAX_SIZE_BLOCKS));
        if (min.isPresent() && max.isPresent()) {
            breaks.minNotAboveMax("growth.height_range_min", min.orElseThrow(),
                    "growth.height_range_max", max.orElseThrow());
        }
    }

    private static void checkBehaviour(SpeciesData.Behaviour behaviour, Breaks breaks) {
        breaks.minNotAboveMax("behaviour.intelligence_rating_min",
                behaviour.intelligenceRatingMin(), "behaviour.intelligence_rating_max",
                behaviour.intelligenceRatingMax());
        if (behaviour.activityWindow() == ActivityWindow.CATHEMERAL
                && behaviour.sleepWindows().isEmpty()) {
            breaks.add("behaviour.sleep_windows", "empty",
                    "a cathemeral species has its own sleep windows");
        }
    }

    private static void checkFossil(SpeciesData.Fossil fossil, Breaks breaks) {
        for (var entry : fossil.biomes().entrySet()) {
            String name = entry.getKey();
            int percent = entry.getValue();
            String field = "fossil.biomes." + name;
            if (BiomeGroup.byName(name) == null) {
                breaks.add(field, name, "a known fossil biome group");
            }
            if (percent < 0 || percent > MAX_BIOME_PERCENT) {
                breaks.add(field, percent, "within 0 to " + MAX_BIOME_PERCENT);
            }
        }
        Optional<Integer> min = fossil.depthMin();
        Optional<Integer> max = fossil.depthMax();
        if (min.isPresent() && max.isPresent()) {
            breaks.minNotAboveMax("fossil.depth_min", min.orElseThrow(), "fossil.depth_max",
                    max.orElseThrow());
        } else if (min.isPresent()) {
            breaks.add("fossil.depth_max", "absent", "a depth pair has both ends or neither");
        } else if (max.isPresent()) {
            breaks.add("fossil.depth_min", "absent", "a depth pair has both ends or neither");
        }
    }

    /**
     * The rates bound a loop and divide the need ticks ({@code DinoNeedsUtils.tickHunger},
     * {@code tickThirst}): 0 divides by zero and a huge rate fills memory. The same ticks kill an
     * animal when its days without food or water reach the maximum days, so 0 kills every animal
     * of the species at its first need tick.
     */
    private static void checkCarriedOver(SpeciesData.CarriedOver carriedOver, Breaks breaks) {
        breaks.aboveZeroAtMost("carried_over.eat_rate_per_day", carriedOver.eatRatePerDay(),
                MAX_RATE_PER_DAY, RATE_RULE);
        breaks.aboveZeroAtMost("carried_over.drink_rate_per_day", carriedOver.drinkRatePerDay(),
                MAX_RATE_PER_DAY, RATE_RULE);
        breaks.atLeast("carried_over.max_days_without_food", carriedOver.maxDaysWithoutFood(),
                MIN_DAYS_WITHOUT_NEED);
        breaks.atLeast("carried_over.max_days_without_water", carriedOver.maxDaysWithoutWater(),
                MIN_DAYS_WITHOUT_NEED);
    }

    /**
     * The hatch roll ({@link CloneRoll}) colours a layer from its palettes, then an offset layer
     * from its source's colour: an offset from a layer with no palettes for the same sex, or from
     * another offset layer, would never get a colour. A layer is listed once for each sex, or once
     * for both (D587).
     */
    private static void checkPalettes(List<Palette.Layer> layers, Breaks breaks) {
        Set<SexLayer> withPalettes = new HashSet<>();
        Set<SexLayer> offsetLayers = new HashSet<>();
        for (Palette.Layer layer : layers) {
            if (!layer.palettes().isEmpty()) {
                withPalettes.add(SexLayer.of(layer.key(), layer));
            } else if (layer.offset().isPresent()) {
                offsetLayers.add(SexLayer.of(layer.key(), layer));
            }
        }
        List<Palette.Layer> listed = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++) {
            Palette.Layer layer = layers.get(i);
            String field = PALETTES_FIELD + "[" + i + "]";
            String name = nameOf(layer.key());
            if (listed.stream().anyMatch(earlier -> overlaps(earlier, layer))) {
                breaks.add(field, name, "each layer listed once for each sex, or once for both");
            }
            listed.add(layer);
            if (layer.palettes().isEmpty() == layer.offset().isEmpty()) {
                breaks.add(field, name, "palettes or an offset, not both and not neither");
            }
            checkWeights(field, layer.palettes(), breaks);
            layer.offset().ifPresent(offset -> checkOffset(field, layer, offset,
                    withPalettes, offsetLayers, breaks));
        }
    }

    /** Whether two entries name the same layer for a sex that they share. */
    private static boolean overlaps(Palette.Layer first, Palette.Layer second) {
        return first.key().equals(second.key())
                && (first.sex().isEmpty() || second.sex().isEmpty()
                        || first.sex().equals(second.sex()));
    }

    /**
     * The source of an offset entry has palettes for the entry's sex: an entry of one sex follows
     * that sex's source or a source for both; an entry for both needs a source for both.
     */
    private static void checkOffset(String field, Palette.Layer layer, Palette.Offset offset,
                                    Set<SexLayer> withPalettes,
                                    Set<SexLayer> offsetLayers, Breaks breaks) {
        VariantLayer source = offset.source(layer.key());
        SexLayer sameSex = SexLayer.of(source, layer);
        SexLayer bothSexes = new SexLayer(source, null);
        if (withPalettes.contains(sameSex) || withPalettes.contains(bothSexes)) {
            return;
        }
        boolean fromOffset = offsetLayers.contains(sameSex) || offsetLayers.contains(bothSexes);
        breaks.add(field + ".offset.from", offset.from(), fromOffset
                ? "a layer with palettes, not another offset layer"
                : "a layer of the same variant and sex that has palettes");
    }

    /**
     * A palette entry's layer and sex.
     *
     * @param key the layer
     * @param sex the sex; null for both sexes
     */
    private record SexLayer(VariantLayer key, @Nullable Gender sex) {
        /** A layer with the sex of a palette entry. */
        static SexLayer of(VariantLayer key, Palette.Layer entry) {
            return new SexLayer(key, entry.sex().orElse(null));
        }
    }

    /** A palette of weight 0 never rolls, so it is a mistake of the file (D436). */
    private static void checkWeights(String field, List<Palette> palettes, Breaks breaks) {
        for (int i = 0; i < palettes.size(); i++) {
            int weight = palettes.get(i).weight();
            if (weight <= 0) {
                breaks.add(field + ".palettes[" + i + "].weight", weight, "above 0");
            }
        }
    }

    /**
     * A family names colour layers that get their own colour: a link follower takes its lead's and
     * an offset layer its source's, so neither is in a family.
     */
    private static void checkFamilies(SpeciesData.Look look, Breaks breaks) {
        Set<String> followers = new HashSet<>();
        for (SpeciesData.ColourLink link : look.colourLinks()) {
            followers.add(link.follower());
        }
        Set<String> inFamily = new HashSet<>();
        for (int i = 0; i < look.colourFamilies().size(); i++) {
            SpeciesData.ColourFamily family = look.colourFamilies().get(i);
            String field = FAMILIES_FIELD + "[" + i + "]";
            if (family.members().isEmpty()) {
                breaks.add(field + ".members", "empty", "at least one member");
            }
            if (family.members().contains(family.lead())) {
                breaks.add(field + ".members", family.lead(), "the members without the lead");
            }
            // A set: a member that the file names two times is one member.
            Set<String> layers = new LinkedHashSet<>();
            layers.add(family.lead());
            layers.addAll(family.members());
            for (String layer : layers) {
                checkHasPalettes(field, layer, look, breaks);
                if (followers.contains(layer)) {
                    breaks.add(field, layer, "a layer that follows no other in "
                            + LINKS_FIELD);
                }
                if (!inFamily.add(layer)) {
                    breaks.add(field, layer, "each layer in one family at most");
                }
            }
            family.chance().ifPresent(
                    chance -> breaks.within(field + ".chance", chance, 0, MAX_CHANCE));
            family.hueSpan().ifPresent(
                    span -> breaks.within(field + ".hue_span", span, 0, MAX_HUE_SPAN));
        }
    }

    /**
     * A link is one lead and one follower, and no chain: a follower has one colour to follow, and a
     * lead moves one layer.
     */
    private static void checkLinks(SpeciesData.Look look, Breaks breaks) {
        Set<String> leads = new HashSet<>();
        Set<String> chained = new HashSet<>();
        for (SpeciesData.ColourLink link : look.colourLinks()) {
            leads.add(link.lead());
            chained.add(link.follower());
        }
        chained.retainAll(leads);
        Set<String> linked = new HashSet<>();
        for (int i = 0; i < look.colourLinks().size(); i++) {
            SpeciesData.ColourLink link = look.colourLinks().get(i);
            String field = LINKS_FIELD + "[" + i + "]";
            if (chained.contains(link.follower())) {
                breaks.add(field + ".follower", link.follower(), "a layer that leads no link");
            }
            for (String layer : new LinkedHashSet<>(List.of(link.lead(), link.follower()))) {
                checkHasPalettes(field, layer, look, breaks);
                // A chain puts its layer in two links too: the message above names it.
                if (!linked.add(layer) && !chained.contains(layer)) {
                    breaks.add(field, layer, "each layer in one link at most");
                }
            }
        }
    }

    /**
     * A layer that a family or a link names is a colour layer, and has palettes in each variant and
     * sex that lists it.
     */
    private static void checkHasPalettes(
            String field, String layer, SpeciesData.Look look, Breaks breaks) {
        List<Palette.Layer> entries = look.palettes().stream()
                .filter(entry -> entry.key().layer().equals(layer)).toList();
        if (entries.isEmpty()) {
            breaks.add(field, layer, "a color layer of " + PALETTES_FIELD);
        } else if (entries.stream().anyMatch(entry -> entry.offset().isPresent())) {
            breaks.add(field, layer, "a layer with palettes, not an offset layer");
        }
    }

    /**
     * The codec checks the id, the genes and their values of each entry ({@link NamedVariant}). A
     * genome saves a pick by its genes, so an entry with no gene would not stay picked.
     */
    private static void checkNamedVariants(SpeciesData.Look look, Breaks breaks) {
        Set<String> skins = look.variants().stream().map(SpeciesData.Variant::id)
                .collect(Collectors.toSet());
        skins.add(VariantLayer.OWN_SET);
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < look.namedVariants().size(); i++) {
            NamedVariant variant = look.namedVariants().get(i);
            String field = NAMED_VARIANTS_FIELD + "[" + i + "]";
            if (!ids.add(variant.id())) {
                breaks.add(field + ".id", variant.id(), "each named variant listed once");
            }
            if (!skins.contains(variant.skin())) {
                breaks.add(field + ".skin", variant.skin(), "an id of look.variants");
            }
            if (variant.genes().isEmpty()) {
                breaks.add(field + ".genes", "empty", "at least one gene");
            }
        }
    }

    /** The rules need a correct look, so only a file that breaks no other look rule comes here. */
    private static void checkShades(SpeciesData data, ColourGates colours, Breaks breaks) {
        SpeciesData.Look look = data.look().withoutRepeats();
        for (Gender sex : Gender.values()) {
            ColourSolve.unsolvedLayer(look, sex, colours).ifPresent(layer -> breaks.add(
                    PALETTES_FIELD, nameOf(layer), "a palette color of this layer of a "
                            + sex.getSerializedName() + " " + data.entityType() + " is at least "
                            + colours.minDifference()
                            + " (delta E 2000) from the layers before it"));
        }
    }

    /** A layer as a message names it: {@code body}, or {@code sorna/body} for a variant's. */
    private static String nameOf(VariantLayer layer) {
        return layer.variant().isEmpty() ? layer.layer() : layer.variant() + "/" + layer.layer();
    }

    private static Set<String> rootKeys() {
        Set<String> keys = new HashSet<>(keysOf(SpeciesData.MAP_CODEC));
        keys.addAll(LOAD_CONDITION_KEYS);
        return Set.copyOf(keys);
    }

    private static Set<String> keysOf(MapCodec<?> codec) {
        return codec.keys(JsonOps.INSTANCE).map(JsonElement::getAsString)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Map<String, Set<String>> recordKeys() {
        Map<String, Set<String>> keys = new HashMap<>();
        for (Map.Entry<String, MapCodec<?>> block : SpeciesData.BLOCK_CODECS.entrySet()) {
            keys.put(block.getKey(), keysOf(block.getValue()));
        }
        for (Map.Entry<String, MapCodec<?>> nested : SpeciesData.NESTED_CODECS.entrySet()) {
            keys.put(nested.getKey(), keysOf(nested.getValue()));
        }
        return Map.copyOf(keys);
    }

    /**
     * Collects the rule-break messages of one record. Not thread-safe; one per call. The range
     * rules skip a number that is not finite: {@link #checkFinite} names it once.
     */
    private static final class Breaks {
        private final List<String> messages = new ArrayList<>();

        void add(String field, Object value, String rule) {
            messages.add("field=" + field + " value=" + value + " rule=" + rule);
        }

        void notNegative(String field, Number value) {
            if (Double.isFinite(value.doubleValue()) && value.doubleValue() < 0) {
                add(field, value, "not negative");
            }
        }

        void within(String field, double value, double low, double high) {
            if (Double.isFinite(value) && (value < low || value > high)) {
                add(field, value, "within " + low + " to " + high);
            }
        }

        void aboveZeroAtMost(String field, double value, double high, String rule) {
            if (Double.isFinite(value) && (value <= 0 || value > high)) {
                add(field, value, rule);
            }
        }

        void atLeast(String field, int value, int low) {
            if (value < low) {
                add(field, value, "at least " + low);
            }
        }

        void minNotAboveMax(String minField, Number min, String maxField, Number max) {
            if (Double.isFinite(min.doubleValue()) && Double.isFinite(max.doubleValue())
                    && min.doubleValue() > max.doubleValue()) {
                add(minField, min, "at most " + maxField + " (" + max + ")");
            }
        }

        List<String> messages() {
            return List.copyOf(messages);
        }
    }
}
