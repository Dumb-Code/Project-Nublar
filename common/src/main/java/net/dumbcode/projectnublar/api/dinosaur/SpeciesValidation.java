package net.dumbcode.projectnublar.api.dinosaur;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.ByteBufUtil;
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
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.config.ColourGates;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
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
    private static final Set<String> KNOWN_KEY_PATHS = keyPaths();
    /** A list index in a key path, such as the {@code [1]} of {@code look.palettes[1].offset}. */
    private static final Pattern LIST_INDEX = Pattern.compile("\\[\\d+]");
    private static final String IDLE_ACTS_FIELD = "behaviour.idle.acts";
    private static final String STROLLS_FIELD = "behaviour.idle.strolls";
    /** The least and the most ticks of a walk and of a stand. */
    private static final InclusiveRange<Integer> STROLL_TICKS = new InclusiveRange<>(20, 2_400);
    private static final InclusiveRange<Integer> STROLL_BLOCKS = new InclusiveRange<>(1, 64);
    private static final int MAX_STROLL_WEIGHT = 100;
    private static final int MIN_LOOK_RANGE_BLOCKS = 4;
    private static final int MAX_LOOK_RANGE_BLOCKS = 32;
    /** The most ticks of a time in {@code looks} and of the two times beside it: one day. */
    private static final int MAX_IDLE_TICKS = 24_000;
    private static final int MIN_CHECK_EVERY_TICKS = 20;
    private static final double MAX_SHALLOWS = 4;
    private static final String PALETTES_FIELD = "look.palettes";
    private static final String FAMILIES_FIELD = "look.colour_families";
    private static final String LINKS_FIELD = "look.colour_links";
    private static final String NAMED_VARIANTS_FIELD = "look.named_variants";
    /** The least colour strength of a male: below it he is grey. */
    private static final double MIN_COLOUR_STRENGTH = 0.1;
    /** The largest space that the model of a skin set can need, in blocks. */
    private static final double MAX_BOUNDS_BLOCKS = 64;
    /** The largest hue span of a family: half a turn to each side reaches every hue. */
    private static final int MAX_HUE_SPAN = 180;

    /** Backlog M0.B00: sizes 0.01 to 15 blocks. */
    private static final double MIN_SIZE_BLOCKS = 0.01;
    private static final double MAX_SIZE_BLOCKS = 15;
    private static final String SIZE_WEIGHTS_FIELD = "growth.gender_size_weights";
    /** The highest value of {@code editing.variation_percent} too. */
    private static final double MAX_SIZE_VARIATION_PERCENT = 50;
    /** A young animal is not larger than the adult: 8 for 0.08 is a typing error. */
    private static final double MAX_YOUNG_SIZE_RATIO = 1;
    private static final String YOUNG_SIZE_RATIO_RULE =
            "above 0 and at most " + MAX_YOUNG_SIZE_RATIO + ", a share of the adult height";
    /** The species-wide range of the {@code speed} stat. */
    private static final double MIN_SPEED = 0.05;
    private static final double MAX_SPEED = 2.0;
    /** Bounds for a typing error, not balance values. */
    private static final double MIN_DRINK_SECONDS = 1;
    private static final double MAX_DRINK_SECONDS = 600;
    private static final int MAX_STAY_TICKS = 12_000;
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
     * The days in which hunger or thirst empties a full bar. Bounds for a typing error, not balance
     * values.
     */
    private static final double MIN_DRAIN_DAYS = 0.25;
    private static final double MAX_DRAIN_DAYS = 30;
    /** The least walk and run speed, in blocks per second. */
    private static final double MIN_BODY_SPEED = 0.5;
    private static final double MAX_WALK_SPEED = 8;
    private static final double MAX_RUN_SPEED = 12;
    /** The turn rates of an adult and of a hatchling, in degrees per tick. */
    private static final double MIN_TURN_RATE = 2;
    private static final double MAX_TURN_RATE = 30;
    private static final double MAX_TURN_RADIUS_BLOCKS = 32;
    private static final String AMBLE_FIELD = "movement.pace.amble_speed";
    private static final double MIN_HALF_TURN_SECONDS = 0.5;
    private static final double MAX_HALF_TURN_SECONDS = 30;
    private static final String GAIT_FIELD = "movement.gait";
    private static final String GAIT_BY_MODEL_FIELD = "movement.gait_by_model";
    /** A shift is a part of a step cycle, to either side. */
    private static final double MAX_GAIT_SHIFT = 1;
    private static final double MIN_STEP_HEIGHT_BLOCKS = 0.5;
    private static final double MAX_STEP_HEIGHT_BLOCKS = 4;
    private static final int MIN_PATH_NODE_CAP = 50;
    private static final int MAX_PATH_NODE_CAP = 2000;
    private static final double MAX_GROWTH = 1;
    private static final double MAX_BAND_GAP_BLOCKS = 24;
    /** A bound for a typing error, not a balance value: as far as the longest reach of a body. */
    private static final double MAX_PITCH_BLOCKS = 32;
    private static final String PITCH_RULE = "above 0 and at most " + MAX_PITCH_BLOCKS;
    /** The largest reach and half width of {@code body.spine}, in blocks. */
    private static final double MAX_REACH_BLOCKS = 32;
    /** How far the centre of a trunk box lies from the origin at most, and its largest side. */
    private static final double MAX_TRUNK_BLOCKS = 16;

    /**
     * The lowest and the highest edge of a trunk box from the feet. Each block row between them is
     * read when the animal turns.
     */
    private static final double MIN_TRUNK_HEIGHT = -16;
    private static final double MAX_TRUNK_HEIGHT = 32;
    private static final String TRUNK_SIDE_RULE = "above 0 and at most " + MAX_TRUNK_BLOCKS;
    /** The least tracking range, in chunks: with 0, no player gets the animal. */
    private static final int MIN_TRACKING_RANGE_CHUNKS = 1;
    /**
     * The largest tracking range, in chunks: the largest view distance of vanilla
     * ({@code ChunkMap.MAX_VIEW_DISTANCE}) and the largest range of any vanilla entity type.
     */
    private static final int MAX_TRACKING_RANGE_CHUNKS = 32;
    private static final double MAX_HEARING = 2;
    private static final double MIN_LEAD_SNAP_BLOCKS = 4;
    private static final double MAX_LEAD_SNAP_BLOCKS = 32;
    /** The largest blind spot, as a share of half the view cone (D717). */
    private static final double MAX_BLIND_SPOT_SHARE = 0.6;
    /** How far the spit opening lies from the feet at most, in blocks, on each axis. */
    private static final double MAX_SPIT_OPENING_BLOCKS = 16;
    /**
     * The species that may set {@code movement.two_block_jump} (D754). A design decision adds a
     * species here, not a data pack.
     */
    private static final List<Identifier> JUMPERS =
            List.of(Constants.modLoc("velociraptor"), Constants.modLoc("gallimimus"));
    /**
     * The species that may set {@code behaviour.cornered_defence} (D711). A file of another species
     * cannot give it that capability, and a file of one of these can take it away.
     */
    private static final List<Identifier> CORNERED_DEFENDERS =
            SpeciesCapabilities.speciesWith(SpeciesCapabilities.Capability.CORNERED_DEFENCE);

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
     * Each loader ignores the other key. The keys of the free-form maps {@code fossil.biomes},
     * {@code diet.prey_preferences}, {@code behaviour.idle.acts} and
     * {@code behaviour.idle.act_chances} are data, not checked. So are
     * the names of the models in {@code movement.gait_by_model}, but not the keys inside each
     * entry, which are those of {@code movement.gait}. The known keys come from the codecs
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

    /**
     * Returns every key of one object of a species file that the codec does not know, as {@link
     * #unknownKeys(JsonObject)} does for a whole file.
     *
     * @param path   the path of the object in the file, such as {@code look.variants[1]}
     * @param record the object
     * @return the paths of the unknown keys, empty when there are none; unmodifiable
     * @throws IllegalArgumentException if a species file has no such object
     */
    public static List<String> unknownKeys(String path, JsonObject record) {
        Set<String> known = recordKeysAt(path);
        if (known == null) {
            throw new IllegalArgumentException("No object of a species file: " + path);
        }
        List<String> unknown = new ArrayList<>();
        addUnknown(path, record, known, unknown);
        return List.copyOf(unknown);
    }

    /**
     * Returns the path of every key that {@link #unknownKeys} accepts in a species file: the keys
     * at the root with the two {@link #LOAD_CONDITION_KEYS}, the keys of each block and the keys of
     * each record nested in a block. A key inside a list entry has no list index:
     * {@code behaviour.sleep_windows.start}. A note and a key of a free-form map have no path here.
     *
     * @return the paths, in no fixed order; unmodifiable
     */
    public static Set<String> knownKeyPaths() {
        return KNOWN_KEY_PATHS;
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
            Set<String> recordKeys = recordKeysAt(keyPath);
            if (recordKeys != null) {
                addUnknownInRecord(keyPath, entry.getValue(), recordKeys, unknown);
            } else if (keyPath.equals(GAIT_BY_MODEL_FIELD)) {
                addUnknownOfModels(entry.getValue(), unknown);
            }
        }
    }

    /** Checks each gait of {@code movement.gait_by_model} as {@code movement.gait}. */
    private static void addUnknownOfModels(JsonElement gaits, List<String> unknown) {
        if (!gaits.isJsonObject()) {
            return;
        }
        for (Map.Entry<String, JsonElement> gait : gaits.getAsJsonObject().entrySet()) {
            List<String> inGait = new ArrayList<>();
            addUnknownInRecord(GAIT_FIELD, gait.getValue(), RECORD_KEYS.get(GAIT_FIELD), inGait);
            for (String path : inGait) {
                unknown.add(gaitField(gait.getKey()) + path.substring(GAIT_FIELD.length()));
            }
        }
    }

    /** The path of the gait of a model of its own. */
    private static String gaitField(String model) {
        return GAIT_BY_MODEL_FIELD + "." + model;
    }

    /**
     * The known keys of the object at {@code path}; null for a value that is no such object. An
     * object inside a list entry is known by its path without the list indices.
     */
    private static @Nullable Set<String> recordKeysAt(String path) {
        return RECORD_KEYS.get(LIST_INDEX.matcher(path).replaceAll(""));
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
     * intelligence rating); base height and height range 0.01 to 15 blocks, and each
     * {@code growth.gender_size_weights} times the base height too;
     * {@code growth.growth_days} not negative (0 makes each animal an adult at once); both
     * {@code growth.young_size_ratios} above 0 and at most 1, and the hatchling's at most the
     * infant's; no negative stat;
     * {@code speed} 0.05 to 2.0; {@code stats.drink_seconds_to_full} 1 to 600 and
     * {@code stats.stay_after_drink_ticks} and {@code stats.stay_after_meal_ticks} 0 to 12,000;
     * both hatch rates 0 to 1; a depth pair has both ends or neither;
     * a cathemeral species has {@code sleep_windows}; each dominance weight 0 to 1, and the three
     * sum to 1 (to 0.001); {@code eat_rate_per_day} and {@code drink_rate_per_day} above 0 and at
     * most 100; {@code hunger_drain_days} and {@code thirst_drain_days} 0.25 to 30;
     * {@code body.adult_mass_kg} 0.1 to 200,000, {@code body.acceleration_ticks} 1 to 200,
     * {@code body.wade_share} 0.2 to 1 and {@code body.waterline} 0.2 to 0.9; the four reaches and
     * the half width of {@code body.spine} 0 to 32, and in each of its trunk boxes {@code ahead}
     * -16 to 16, {@code side} above 0 and at most 16, {@code bottom} and {@code top} -16 to 32,
     * and {@code bottom} below {@code top};
     * {@code group.band_limit} and {@code group.band_size} at least 2, and the size at most the
     * limit; {@code group.band_gap_blocks} 0 to 24; {@code group.pitch_open_blocks} and
     * {@code group.pitch_tight_blocks} above 0 and at most 32; both turn rates 2 to
     * 30; {@code movement.walk_speed} 0.5 to 8 and {@code movement.run_speed} 0.5 to 12, both or
     * neither, and the run at least as fast as the walk;
     * {@code movement.turn_radius_blocks} 0 to 32, {@code movement.adult_step_height_blocks} 0.5
     * to 4, {@code movement.path_node_cap} 50 to 2,000 and
     * {@code movement.leaves.break_from_growth} 0 to 1;
     * {@code movement.pace} only in a file with both speeds and a turn radius above 0, its
     * {@code amble_speed} above 0 and below the run speed, its {@code calm_half_turn_seconds} 0.5
     * to 30, its {@code speed_up_per_second} and {@code brake_per_second} above 0; both
     * {@code movement.heights} above 0, and {@code duck} below {@code walk}; in
     * {@code movement.gait} and in each of at most 8 entries of {@code movement.gait_by_model}
     * {@code feet_settle_seconds}, both clip speeds and both ways per cycle above 0, 1.1 of
     * {@code walk_clip_speed} below 0.97 of {@code run_clip_speed}, the same for both numbers of
     * its {@code upright_walk}, each shift -1 to 1 and 2 or 4 legs;
     * {@code behaviour.tracking_range_chunks} 1 to 32; {@code behaviour.idle.calm_ticks} 0 to 600,
     * and {@code behaviour.idle.acts} at most 24 weights that are not 1, each 0 to 100;
     * {@code behaviour.idle.strolls} 1 to 8 kinds, each with {@code walk_ticks} (20 to 2,400) or
     * {@code walk_blocks} (1 to 64), not both and not neither, with {@code stand_ticks} 20 to 2,400
     * and {@code weight} 1 to 100; {@code behaviour.idle.looks.chance} and each value of
     * {@code behaviour.idle.act_chances} 0 or more and below 1, so no data makes an act certain;
     * {@code behaviour.idle.looks.range_blocks} 4 to 32 and {@code behaviour.idle.shallows} 0 to 4;
     * {@code movement.two_block_jump} true only for the Velociraptor and the Gallimimus, and
     * {@code behaviour.cornered_defence} only for the Gallimimus and the Parasaurolophus; {@code behaviour.hearing} 0 to 2;
     * {@code behaviour.blind_spot_degrees} not negative, and above 0 only with a view cone and at
     * most 0.6 of half of it; {@code behaviour.lead_snap_distance} 4 to 32; a clade in one of the
     * three prey lists at most; each number of {@code mouth.spit_opening} -16 to 16;
     * {@code eyeshine.pupil} 0 to 1;
     * any named {@code look.egg_model} in {@link EggModels#all()}; each
     * {@code look.palettes} layer listed once, with palettes or an offset (not both, not neither),
     * each of its palettes weighing more than 0, and an offset from a layer of the same variant
     * that has palettes (not from a missing layer, not from another offset layer);
     * {@code look.colour_range} 0 to 3; each {@code look.colour_families} entry with a member, its
     * lead not among them, its chance 0 to 1 and its hue span 0 to 180; each name of a family or a
     * {@code look.colour_links} entry a layer with palettes, in one family and in one link at most;
     * no link follower in a family or as the lead of a link; each {@code look.named_variants} id
     * listed once, with at least one gene and with the skin of a {@code look.variants} entry or the
     * own set ({@link #unknownSkins}). When the palettes, families and links break no rule, each
     * layer that a whole animal of the base set draws must also have a shade of its own for each
     * sex ({@link ColourSolve}), with each repeated palette counted one time.
     *
     * <p>Each text that {@link SpeciesProjection} sends to the clients is at most as long as its
     * wire codec allows, in UTF-8 bytes: {@code entity_type} 64, {@code fossil.period} 32,
     * {@code look.egg_model} 64, and in each {@code look.palettes} entry the variant 32 and the
     * layer 64, each name of {@code behaviour.idle.acts} 32, and each name of a model in
     * {@code movement.gait_by_model} 64. So a file that loads can always be sent.
     *
     * <p>The entries of {@code look.variants} have rules of their own ({@link #variantBreaks} and
     * {@link #overrideBreaks}), because a mistake in one does not stop the file.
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
        List<String> breaks = new ArrayList<>(valueBreaks(data, colours));
        for (UnknownSkin unknown : unknownSkins(data.look())) {
            breaks.add(message(unknown.field(), unknown.skin(), unknown.rule()));
        }
        return List.copyOf(breaks);
    }

    /**
     * Returns the messages of {@link #ruleBreaks(SpeciesData, ColourGates)} without those of
     * {@link #unknownSkins}: the species load gives these to its report of bad references.
     *
     * @param data a decoded species file
     * @param colours the least difference of two layers, and the window of a link follower
     * @return the messages, empty when the record breaks no such rule; unmodifiable
     */
    public static List<String> valueBreaks(SpeciesData data, ColourGates colours) {
        Breaks breaks = new Breaks();
        checkFinite(data, breaks);
        checkStats(data.stats(), breaks);
        checkGroup(data.group(), breaks);
        checkBreeding(data.breeding(), breaks);
        checkGrowth(data.growth(), breaks);
        checkBehaviour(data.behaviour(), breaks);
        checkFossil(data.fossil(), breaks);
        checkCarriedOver(data.carriedOver(), breaks);
        data.body().ifPresent(body -> checkBody(body, breaks));
        checkMovement(data.movement(), breaks);
        checkSenses(data.behaviour(), breaks);
        checkNamedSpecies(data, breaks);
        checkPreyLists(data.diet(), breaks);
        data.mouth().spitOpening().ifPresent(opening -> checkSpitOpening(opening, breaks));
        data.eyeshine().ifPresent(
                eyeshine -> breaks.within("eyeshine.pupil", eyeshine.pupil(), 0, 1));
        data.look().eggModel().filter(model -> !EggModels.all().contains(model))
                .ifPresent(model -> breaks.add("look.egg_model", model, "known egg model"));
        int breaksBefore = breaks.messages().size();
        checkPalettes(data.look().palettes(), breaks);
        checkFamilies(data.look(), breaks);
        checkLinks(data.look(), breaks);
        if (breaks.messages().size() == breaksBefore) {
            checkShades(data, colours, breaks);
        }
        breaks.within("look.egg_scale", data.look().eggScale(),
                SpeciesData.Look.MIN_EGG_SCALE, SpeciesData.Look.MAX_EGG_SCALE);
        breaks.within("look.colour_range", data.look().colourRange(), 0, MAX_COLOUR_RANGE);
        checkNamedVariants(data.look(), breaks);
        checkSyncedTexts(data, breaks);
        return breaks.messages();
    }

    /**
     * Returns one message per rule that an entry of {@code look.variants} breaks, in the form of
     * {@link #ruleBreaks}: the id and the texture folder at most 32 UTF-8 bytes, the texture folder
     * only characters of an {@link Identifier} path, each biome group a known one
     * ({@link BiomeGroup}), {@code male_colour_strength} 0.1 to 1; and for a model of its own the
     * name of its files at most 64 UTF-8 bytes, {@code height_blocks} 0.01 to 15 and both bounds
     * above 0 and at most 64. An entry that breaks one gives no skin set; its file still loads.
     * {@link #overrideBreaks} checks the overrides.
     *
     * @param path    the path of the entry in the file, such as {@code look.variants[1]}
     * @param variant the decoded entry
     * @return the messages, empty when the entry breaks no rule; unmodifiable
     */
    public static List<String> variantBreaks(String path, SpeciesData.Variant variant) {
        Breaks breaks = new Breaks();
        addNotFinite(path, encoded(SpeciesData.Variant.CODEC, variant), breaks);
        breaks.atMostBytes(path + ".id", variant.id(), SpeciesProjection.MAX_VARIANT_BYTES);
        String textureSet = variant.textureSet();
        breaks.atMostBytes(path + ".texture_set", textureSet, SkinSet.MAX_TEXTURE_SET_BYTES);
        if (!Identifier.isValidPath(textureSet)) {
            breaks.add(path + ".texture_set", textureSet, "only [a-z0-9/._-]");
        }
        for (String group : variant.biomeGroups()) {
            if (BiomeGroup.byName(group) == null) {
                breaks.add(path + ".biome_groups", group, "a known fossil biome group");
            }
        }
        breaks.within(path + ".male_colour_strength", variant.maleColourStrength(),
                MIN_COLOUR_STRENGTH, SkinSet.FULL_COLOUR_STRENGTH);
        variant.model().ifPresent(model -> checkModel(path + ".model", model, breaks));
        return breaks.messages();
    }

    private static void checkModel(String path, SkinModel model, Breaks breaks) {
        breaks.atMostBytes(path + ".files", model.files().toString(), SkinModel.MAX_FILES_BYTES);
        breaks.within(path + ".height_blocks", model.heightBlocks(), MIN_SIZE_BLOCKS,
                MAX_SIZE_BLOCKS);
        String rule = "above 0 and at most " + MAX_BOUNDS_BLOCKS;
        breaks.aboveZeroAtMost(path + ".bounds_width", model.boundsWidth(), MAX_BOUNDS_BLOCKS,
                rule);
        breaks.aboveZeroAtMost(path + ".bounds_height", model.boundsHeight(), MAX_BOUNDS_BLOCKS,
                rule);
    }

    /**
     * Returns one message per rule that the animals of a skin set would break with the overrides of
     * the set: the rules of the {@code growth}, {@code movement} and {@code body} blocks, for the
     * blocks of the species with the overrides laid over them. So the size weights of the species
     * also hold for the height of the set. A message names a key as the rules of the blocks do, such
     * as {@code growth.base_height_blocks}. A set that breaks a rule has the values of its species.
     *
     * @param species   the species record; its own blocks break no rule
     * @param overrides the overrides of the set
     * @return the messages, empty when they break no rule; unmodifiable
     */
    public static List<String> overrideBreaks(SpeciesData species,
                                              SkinProfile.Overrides overrides) {
        Breaks breaks = new Breaks();
        addNotFinite("", encoded(SkinProfile.Overrides.CODEC, overrides), breaks);
        checkGrowth(overrides.growth().over(species.growth()), breaks);
        checkMovement(overrides.movement().over(species.movement()), breaks);
        // No rule of the body joins two of its values, so those of the species need no second look.
        SkinProfile.BodyValues body = overrides.body();
        checkBodyValues(body.accelerationTicks(), body.wadeShare(), body.waterline(), breaks);
        return breaks.messages();
    }

    /**
     * Returns each named variant whose skin is no id of {@code look.variants} and not the own set,
     * in file order. Such a variant stops its file.
     *
     * @param look the look of a decoded species file
     * @return the variants, empty when each skin is known; unmodifiable
     */
    public static List<UnknownSkin> unknownSkins(SpeciesData.Look look) {
        Set<String> skins = look.variants().stream().map(SpeciesData.Variant::id)
                .collect(Collectors.toSet());
        skins.add(VariantLayer.OWN_SET);
        List<UnknownSkin> unknown = new ArrayList<>();
        for (int i = 0; i < look.namedVariants().size(); i++) {
            NamedVariant variant = look.namedVariants().get(i);
            if (!skins.contains(variant.skin())) {
                unknown.add(new UnknownSkin(variant.id(), NAMED_VARIANTS_FIELD + "[" + i + "].skin",
                        variant.skin(), "an id of look.variants"));
            }
        }
        return List.copyOf(unknown);
    }

    /**
     * A named variant that names a skin which its species does not have.
     *
     * @param variantId the id of the named variant
     * @param field     the path of its {@code skin} key, with the list index
     * @param skin      the skin that it names
     * @param rule      what the skin must be
     */
    public record UnknownSkin(String variantId, String field, String skin, String rule) {
    }

    /**
     * Names every number of the record that is not finite. It walks the record's own species
     * file form, so a new key of any block, map or list is checked with no change here.
     */
    private static void checkFinite(SpeciesData data, Breaks breaks) {
        addNotFinite("", encoded(SpeciesData.CODEC, data), breaks);
    }

    private static <T> JsonElement encoded(Codec<T> codec, T value) {
        return codec.encodeStart(JsonOps.INSTANCE, value)
                .getOrThrow(message -> new IllegalStateException(
                        "A species record does not encode: " + message));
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
        breaks.within("stats.drink_seconds_to_full", stats.drinkSecondsToFull(),
                MIN_DRINK_SECONDS, MAX_DRINK_SECONDS);
        checkStay("stats.stay_after_drink_ticks", stats.stayAfterDrinkTicks(), breaks);
        checkStay("stats.stay_after_meal_ticks", stats.stayAfterMealTicks(), breaks);
    }

    private static void checkStay(String field, InclusiveRange<Integer> stay, Breaks breaks) {
        if (stay.minInclusive() < 0 || stay.maxInclusive() > MAX_STAY_TICKS) {
            breaks.add(field, stay, "within 0 to " + MAX_STAY_TICKS);
        }
    }

    private static void checkGroup(SpeciesData.Group group, Breaks breaks) {
        breaks.minNotAboveMax("group.group_size_min", group.groupSizeMin(),
                "group.group_size_max", group.groupSizeMax());
        SpeciesData.DominanceWeights weights = group.dominanceWeights();
        // Each weight alone in 0 to 1, so their weighted sum stays in 0 to 1.
        breaks.within("group.dominance_weights.age", weights.age(), 0, MAX_WEIGHT);
        breaks.within("group.dominance_weights.size", weights.size(), 0, MAX_WEIGHT);
        breaks.within("group.dominance_weights.aggression", weights.aggression(), 0, MAX_WEIGHT);
        double sum = weights.age() + weights.size() + weights.aggression();
        if (Double.isFinite(sum) && Math.abs(sum - WEIGHT_SUM) > WEIGHT_SUM_TOLERANCE) {
            breaks.add("group.dominance_weights", sum,
                    "age, size and aggression sum to 1 (to " + WEIGHT_SUM_TOLERANCE + ")");
        }
        checkBands(group, breaks);
        breaks.within("group.band_gap_blocks", group.bandGapBlocks(), 0, MAX_BAND_GAP_BLOCKS);
        group.pitchOpenBlocks().ifPresent(pitch -> breaks.aboveZeroAtMost(
                "group.pitch_open_blocks", pitch, MAX_PITCH_BLOCKS, PITCH_RULE));
        group.pitchTightBlocks().ifPresent(pitch -> breaks.aboveZeroAtMost(
                "group.pitch_tight_blocks", pitch, MAX_PITCH_BLOCKS, PITCH_RULE));
    }

    /** A herd of the limit is one band, so a band is never larger than the limit. */
    private static void checkBands(SpeciesData.Group group, Breaks breaks) {
        String limitField = "group.band_limit";
        String sizeField = "group.band_size";
        group.bandLimit().ifPresent(
                limit -> breaks.atLeast(limitField, limit, SpeciesData.Group.MIN_BAND_SIZE));
        group.ownBandSize().ifPresent(size -> {
            breaks.atLeast(sizeField, size, SpeciesData.Group.MIN_BAND_SIZE);
            group.bandLimit().ifPresent(
                    limit -> breaks.minNotAboveMax(sizeField, size, limitField, limit));
        });
    }

    private static void checkBreeding(SpeciesData.Breeding breeding, Breaks breaks) {
        breaks.minNotAboveMax("breeding.egg_clutch_min", breeding.eggClutchMin(),
                "breeding.egg_clutch_max", breeding.eggClutchMax());
        breaks.within("breeding.hatch_success", breeding.hatchSuccess(), 0, MAX_CHANCE);
        breaks.within("breeding.lab_hatch_success", breeding.labHatchSuccess(), 0, MAX_CHANCE);
    }

    /**
     * Returns one message per size weight of a sex that breaks its rule: an average adult of the sex
     * is 0.01 to 15 blocks high, as every adult. So a weight is above 0 and finite.
     *
     * @param weights          the {@code growth.gender_size_weights} of a species
     * @param baseHeightBlocks the {@code growth.base_height_blocks} of the species
     * @return the messages, empty when the weights break no rule; unmodifiable
     */
    static List<String> sizeWeightBreaks(
            SpeciesData.GenderSizeWeights weights, double baseHeightBlocks) {
        Breaks breaks = new Breaks();
        addNotFinite(SIZE_WEIGHTS_FIELD, encoded(SpeciesData.GenderSizeWeights.CODEC, weights),
                breaks);
        checkSizeWeights(weights, baseHeightBlocks, breaks);
        return breaks.messages();
    }

    private static void checkSizeWeights(
            SpeciesData.GenderSizeWeights weights, double baseHeightBlocks, Breaks breaks) {
        checkSizeWeight("male", weights.male(), baseHeightBlocks, breaks);
        checkSizeWeight("female", weights.female(), baseHeightBlocks, breaks);
    }

    private static void checkSizeWeight(
            String sex, double weight, double baseHeightBlocks, Breaks breaks) {
        // A base height outside the range has its own message.
        boolean isBaseGood = baseHeightBlocks >= MIN_SIZE_BLOCKS
                && baseHeightBlocks <= MAX_SIZE_BLOCKS;
        double height = weight * baseHeightBlocks;
        if (isBaseGood && Double.isFinite(weight)
                && (height < MIN_SIZE_BLOCKS || height > MAX_SIZE_BLOCKS)) {
            breaks.add(SIZE_WEIGHTS_FIELD + "." + sex, weight,
                    "times growth.base_height_blocks (" + baseHeightBlocks + ") within "
                            + MIN_SIZE_BLOCKS + " to " + MAX_SIZE_BLOCKS);
        }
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
        growth.genderSizeWeights().ifPresent(weights ->
                checkSizeWeights(weights, growth.baseHeightBlocks(), breaks));
        growth.sizeVariationPercent().ifPresent(percent -> breaks.within(
                "growth.size_variation_percent", percent, 0, MAX_SIZE_VARIATION_PERCENT));

        breaks.notNegative("growth.growth_days", growth.growthDays());
        SpeciesData.YoungSizeRatios young = growth.youngSizeRatios();
        breaks.aboveZeroAtMost("growth.young_size_ratios.hatchling", young.hatchling(),
                MAX_YOUNG_SIZE_RATIO, YOUNG_SIZE_RATIO_RULE);
        breaks.aboveZeroAtMost("growth.young_size_ratios.infant", young.infant(),
                MAX_YOUNG_SIZE_RATIO, YOUNG_SIZE_RATIO_RULE);
        breaks.minNotAboveMax("growth.young_size_ratios.hatchling", young.hatchling(),
                "growth.young_size_ratios.infant", young.infant());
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
        int trackingRange = behaviour.trackingRangeChunks();
        if (trackingRange < MIN_TRACKING_RANGE_CHUNKS
                || trackingRange > MAX_TRACKING_RANGE_CHUNKS) {
            breaks.add("behaviour.tracking_range_chunks", trackingRange,
                    "within " + MIN_TRACKING_RANGE_CHUNKS + " to " + MAX_TRACKING_RANGE_CHUNKS
                            + ", in chunks, not in blocks");
        }
        checkIdle(behaviour.idle(), breaks);
    }

    /**
     * The messages of {@link #ruleBreaks} for the idle habits alone: a client checks what it gets.
     */
    static List<String> idleBreaks(IdleHabits idle) {
        Breaks breaks = new Breaks();
        checkIdle(idle, breaks);
        return breaks.messages();
    }

    private static void checkIdle(IdleHabits idle, Breaks breaks) {
        InclusiveRange<Integer> calm = idle.calmTicks();
        if (calm.minInclusive() < 0 || calm.maxInclusive() > IdleHabits.MAX_CALM_TICKS) {
            breaks.add("behaviour.idle.calm_ticks", calm,
                    "within 0 to " + IdleHabits.MAX_CALM_TICKS);
        }
        Map<String, Integer> weights = idle.actWeights();
        if (weights.size() > IdleHabits.MAX_ACTS) {
            breaks.add(IDLE_ACTS_FIELD, weights.size() + " acts",
                    "at most " + IdleHabits.MAX_ACTS + " with a weight that is not 1");
        }
        for (Map.Entry<String, Integer> act : weights.entrySet()) {
            breaks.atMostBytes(IDLE_ACTS_FIELD, act.getKey(), IdleHabits.MAX_ACT_BYTES);
            if (act.getValue() < 0 || act.getValue() > IdleHabits.MAX_WEIGHT) {
                breaks.add(IDLE_ACTS_FIELD + "." + act.getKey(), act.getValue(),
                        "within 0 to " + IdleHabits.MAX_WEIGHT);
            }
        }
        checkStrolls(idle.strolls(), breaks);
        checkLooks(idle.looks(), breaks);
        for (Map.Entry<String, Double> act : idle.actChances().entrySet()) {
            breaks.chance("behaviour.idle.act_chances." + act.getKey(), act.getValue());
        }
        InclusiveRange<Integer> relaxed = idle.relaxedAfterTicks();
        if (relaxed.minInclusive() < 0 || relaxed.maxInclusive() > MAX_IDLE_TICKS) {
            breaks.add("behaviour.idle.relaxed_after_ticks", relaxed,
                    "within 0 to " + MAX_IDLE_TICKS);
        }
        // The time divides: 0 or less would make a look certain.
        checkIdleTicks("used_to_ticks", idle.usedToTicks(), 1, breaks);
        breaks.within("behaviour.idle.shallows", idle.shallows(), 0, MAX_SHALLOWS);
    }

    private static void checkLooks(IdleHabits.Looks looks, Breaks breaks) {
        breaks.chance("behaviour.idle.looks.chance", looks.chance());
        int range = looks.rangeBlocks();
        if (range < MIN_LOOK_RANGE_BLOCKS || range > MAX_LOOK_RANGE_BLOCKS) {
            breaks.add("behaviour.idle.looks.range_blocks", range,
                    "within " + MIN_LOOK_RANGE_BLOCKS + " to " + MAX_LOOK_RANGE_BLOCKS);
        }
        checkIdleTicks("looks.again_after_ticks", looks.againAfterTicks(), 0, breaks);
        checkIdleTicks("looks.check_every_ticks", looks.checkEveryTicks(), MIN_CHECK_EVERY_TICKS,
                breaks);
        checkIdleTicks("looks.own_group_every_ticks", looks.ownGroupEveryTicks(), 0, breaks);
    }

    private static void checkIdleTicks(String key, int ticks, int least, Breaks breaks) {
        if (ticks < least || ticks > MAX_IDLE_TICKS) {
            breaks.add("behaviour.idle." + key, ticks,
                    "within " + least + " to " + MAX_IDLE_TICKS);
        }
    }

    private static void checkStrolls(List<IdleHabits.Stroll> strolls, Breaks breaks) {
        int most = IdleHabits.Stroll.MAX_KINDS;
        if (strolls.isEmpty()) {
            breaks.add(STROLLS_FIELD, "empty", "1 to " + most + " kinds");
        } else if (strolls.size() > most) {
            breaks.add(STROLLS_FIELD + "[" + most + "]", strolls.get(most).name(),
                    "at most " + most + " kinds, not " + strolls.size());
        }
        for (int i = 0; i < strolls.size(); i++) {
            checkStroll(STROLLS_FIELD + "[" + i + "]", strolls.get(i), breaks);
        }
    }

    private static void checkStroll(String path, IdleHabits.Stroll stroll, Breaks breaks) {
        String kind = "for the kind " + stroll.name() + ": ";
        InclusiveRange<Integer> walkTicks = stroll.walkTicks();
        InclusiveRange<Integer> walkBlocks = stroll.walkBlocks();
        if (walkTicks == null && walkBlocks == null) {
            breaks.add(path + ".walk_ticks", "absent", kind + "walk_ticks or walk_blocks");
        } else if (walkTicks != null && walkBlocks != null) {
            breaks.add(path + ".walk_blocks", walkBlocks,
                    kind + "walk_ticks or walk_blocks, not both");
        }
        if (walkTicks != null) {
            checkInside(path + ".walk_ticks", walkTicks, STROLL_TICKS, kind, breaks);
        }
        if (walkBlocks != null) {
            checkInside(path + ".walk_blocks", walkBlocks, STROLL_BLOCKS, kind, breaks);
        }
        checkInside(path + ".stand_ticks", stroll.standTicks(), STROLL_TICKS, kind, breaks);
        if (stroll.weight() < 1 || stroll.weight() > MAX_STROLL_WEIGHT) {
            breaks.add(path + ".weight", stroll.weight(),
                    kind + "within 1 to " + MAX_STROLL_WEIGHT);
        }
    }

    private static void checkInside(String field, InclusiveRange<Integer> value,
                                    InclusiveRange<Integer> allowed, String kind, Breaks breaks) {
        if (!allowed.contains(value)) {
            breaks.add(field, value, kind + "within " + allowed.minInclusive() + " to "
                    + allowed.maxInclusive());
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
     * The rates and the drain days divide the bar of a need step
     * ({@code DinoNeedsUtils.needStep}): 0 divides by zero. The rates also bound a loop, and a huge
     * rate fills memory.
     */
    private static void checkCarriedOver(SpeciesData.CarriedOver carriedOver, Breaks breaks) {
        breaks.aboveZeroAtMost("carried_over.eat_rate_per_day", carriedOver.eatRatePerDay(),
                MAX_RATE_PER_DAY, RATE_RULE);
        breaks.aboveZeroAtMost("carried_over.drink_rate_per_day", carriedOver.drinkRatePerDay(),
                MAX_RATE_PER_DAY, RATE_RULE);
        breaks.within("carried_over.hunger_drain_days", carriedOver.hungerDrainDays(),
                MIN_DRAIN_DAYS, MAX_DRAIN_DAYS);
        breaks.within("carried_over.thirst_drain_days", carriedOver.thirstDrainDays(),
                MIN_DRAIN_DAYS, MAX_DRAIN_DAYS);
    }

    /**
     * A species' own values have the ranges of the {@link WeightClass} values that they replace.
     * The species load checks the class name, because it has the weight classes.
     */
    private static void checkBody(SpeciesData.Body body, Breaks breaks) {
        body.adultMassKg().ifPresent(mass -> breaks.within("body.adult_mass_kg", mass,
                WeightClass.MIN_ADULT_MASS_KG, WeightClass.MAX_ADULT_MASS_KG));
        checkBodyValues(body.accelerationTicks(), body.wadeShare(), body.waterline(), breaks);
        body.wadeMaxBlocks().ifPresent(depth -> breaks.within("body.wade_max_blocks", depth,
                MIN_SIZE_BLOCKS, MAX_SIZE_BLOCKS));
        body.spine().ifPresent(spine -> checkSpine(spine, breaks));
    }

    private static void checkBodyValues(Optional<Integer> accelerationTicks,
                                        Optional<Double> wadeShare, Optional<Double> waterline,
                                        Breaks breaks) {
        accelerationTicks.ifPresent(ticks -> breaks.within("body.acceleration_ticks", ticks,
                WeightClass.MIN_ACCELERATION_TICKS, WeightClass.MAX_ACCELERATION_TICKS));
        wadeShare.ifPresent(share -> breaks.within("body.wade_share", share,
                WeightClass.MIN_WADE_SHARE, WeightClass.MAX_WADE_SHARE));
        waterline.ifPresent(share -> breaks.within("body.waterline", share,
                WeightClass.MIN_WATERLINE, WeightClass.MAX_WATERLINE));
    }

    private static void checkSpine(BodySpine spine, Breaks breaks) {
        String path = "body.spine.";
        breaks.within(path + "nose_reach", spine.noseReach(), 0, MAX_REACH_BLOCKS);
        breaks.within(path + "chest_reach", spine.chestReach(), 0, MAX_REACH_BLOCKS);
        breaks.within(path + "hip_reach", spine.hipReach(), 0, MAX_REACH_BLOCKS);
        breaks.within(path + "tail_reach", spine.tailReach(), 0, MAX_REACH_BLOCKS);
        breaks.within(path + "half_width", spine.halfWidth(), 0, MAX_REACH_BLOCKS);
        List<BodySpine.TrunkBox> trunk = spine.trunk();
        for (int i = 0; i < trunk.size(); i++) {
            BodySpine.TrunkBox box = trunk.get(i);
            String field = path + "trunk[" + i + "].";
            breaks.within(field + "ahead", box.ahead(), -MAX_TRUNK_BLOCKS, MAX_TRUNK_BLOCKS);
            breaks.aboveZeroAtMost(field + "side", box.side(), MAX_TRUNK_BLOCKS, TRUNK_SIDE_RULE);
            breaks.within(field + "bottom", box.bottom(), MIN_TRUNK_HEIGHT, MAX_TRUNK_HEIGHT);
            breaks.within(field + "top", box.top(), MIN_TRUNK_HEIGHT, MAX_TRUNK_HEIGHT);
            breaks.below(field + "bottom", box.bottom(), field + "top", box.top());
        }
    }

    private static void checkMovement(SpeciesData.Movement movement, Breaks breaks) {
        breaks.within("movement.turn_rate_deg_per_tick", movement.turnRateDegPerTick(),
                MIN_TURN_RATE, MAX_TURN_RATE);
        movement.ownHatchlingTurnRate().ifPresent(rate -> breaks.within(
                "movement.hatchling_turn_rate_deg_per_tick", rate, MIN_TURN_RATE, MAX_TURN_RATE));
        checkBodySpeeds(movement.walkSpeed(), movement.runSpeed(), breaks);
        breaks.within("movement.turn_radius_blocks", movement.turnRadiusBlocks(), 0,
                MAX_TURN_RADIUS_BLOCKS);
        movement.adultStepHeightBlocks().ifPresent(step -> breaks.within(
                "movement.adult_step_height_blocks", step, MIN_STEP_HEIGHT_BLOCKS,
                MAX_STEP_HEIGHT_BLOCKS));
        int nodeCap = movement.pathNodeCap();
        if (nodeCap < MIN_PATH_NODE_CAP || nodeCap > MAX_PATH_NODE_CAP) {
            breaks.add("movement.path_node_cap", nodeCap,
                    "within " + MIN_PATH_NODE_CAP + " to " + MAX_PATH_NODE_CAP);
        }
        breaks.within("movement.leaves.break_from_growth", movement.leaves().breakFromGrowth(), 0,
                MAX_GROWTH);
        movement.pace().ifPresent(pace -> checkPace(pace, movement, breaks));
        movement.heights().ifPresent(heights -> checkHeights(heights, breaks));
        checkGaits(movement.gait(), movement.options().gaitByModel(), breaks);
    }

    /** The pace is the slow end of a range that the run speed ends, and its turn needs a circle. */
    private static void checkPace(SpeciesData.Pace pace, SpeciesData.Movement movement,
                                  Breaks breaks) {
        Optional<Double> run = movement.runSpeed();
        // A file with only one of the two speeds has a message already.
        if (run.isEmpty() && movement.walkSpeed().isEmpty()) {
            breaks.add("movement.run_speed", "absent", "present in a file with movement.pace");
        }
        checkAmble(pace.ambleSpeed(), run.orElse(Double.POSITIVE_INFINITY), breaks);
        breaks.within("movement.pace.calm_half_turn_seconds", pace.calmHalfTurnSeconds(),
                MIN_HALF_TURN_SECONDS, MAX_HALF_TURN_SECONDS);
        // A radius below 0 has a message already.
        if (movement.turnRadiusBlocks() == 0) {
            breaks.add("movement.turn_radius_blocks", movement.turnRadiusBlocks(),
                    "above 0 in a file with movement.pace");
        }
        breaks.aboveZero("movement.pace.speed_up_per_second", pace.speedUpPerSecond());
        breaks.aboveZero("movement.pace.brake_per_second", pace.brakePerSecond());
    }

    private static void checkAmble(double amble, double run, Breaks breaks) {
        breaks.aboveZero(AMBLE_FIELD, amble);
        breaks.below(AMBLE_FIELD, amble, "movement.run_speed", run);
    }

    /**
     * The messages of {@link #ruleBreaks} for the amble of an animal alone: a client checks what it
     * gets. A species with no pace of its own ambles at its walk, which its own rules check.
     */
    static List<String> ambleBreaks(double amble, double walk, double run) {
        Breaks breaks = new Breaks();
        if (!Double.isFinite(amble)) {
            breaks.add(AMBLE_FIELD, amble, "a finite number");
        } else if (amble != walk) {
            checkAmble(amble, run, breaks);
        }
        return breaks.messages();
    }

    private static void checkHeights(SpeciesData.Heights heights, Breaks breaks) {
        String walkField = "movement.heights.walk";
        String duckField = "movement.heights.duck";
        breaks.aboveZero(walkField, heights.walk());
        heights.duck().ifPresent(duck -> {
            breaks.aboveZero(duckField, duck);
            breaks.below(duckField, duck, walkField, heights.walk());
        });
    }

    /** The messages of {@link #ruleBreaks} for the gaits alone: a client checks what it gets. */
    static List<String> gaitBreaks(Optional<SpeciesGait> gait,
                                   Map<String, SpeciesGait> gaitByModel) {
        Breaks breaks = new Breaks();
        gait.ifPresent(own ->
                addNotFinite(GAIT_FIELD, encoded(SpeciesGait.CODEC, own), breaks));
        gaitByModel.forEach((model, own) ->
                addNotFinite(gaitField(model), encoded(SpeciesGait.CODEC, own), breaks));
        checkGaits(gait, gaitByModel, breaks);
        return breaks.messages();
    }

    private static void checkGaits(Optional<SpeciesGait> gait,
                                   Map<String, SpeciesGait> gaitByModel, Breaks breaks) {
        gait.ifPresent(own -> checkGait(GAIT_FIELD, own, breaks));
        if (gaitByModel.size() > SpeciesGait.MAX_MODELS) {
            breaks.add(GAIT_BY_MODEL_FIELD, gaitByModel.size() + " models",
                    "at most " + SpeciesGait.MAX_MODELS);
        }
        for (Map.Entry<String, SpeciesGait> own : gaitByModel.entrySet()) {
            breaks.atMostBytes(GAIT_BY_MODEL_FIELD, own.getKey(), SpeciesGait.MAX_MODEL_BYTES);
            checkGait(gaitField(own.getKey()), own.getValue(), breaks);
        }
    }

    private static void checkGait(String field, SpeciesGait gait, Breaks breaks) {
        gait.feetSettleSeconds().ifPresent(
                seconds -> breaks.aboveZero(field + ".feet_settle_seconds", seconds));
        breaks.aboveZero(field + ".run_clip_speed", gait.runClipSpeed());
        checkWalkClip(field, "walk_clip_speed", gait.walkClipSpeed(), gait.runClipSpeed(), breaks);
        breaks.aboveZero(field + ".walk_cycle_blocks", gait.walkCycleBlocks());
        breaks.aboveZero(field + ".run_cycle_blocks", gait.runCycleBlocks());
        gait.stalkCycleBlocks()
                .ifPresent(cycle -> breaks.aboveZero(field + ".stalk_cycle_blocks", cycle));
        gait.uprightWalk().ifPresent(walk -> {
            breaks.aboveZero(field + ".upright_walk.cycle_blocks", walk.cycleBlocks());
            checkWalkClip(field, "upright_walk.clip_speed", walk.clipSpeed(), gait.runClipSpeed(),
                    breaks);
        });
        checkShift(field + ".run_shift", gait.runShift(), breaks);

        SpeciesGait.LegShifts legs = gait.legShifts();
        String legsField = field + ".leg_shifts";
        checkShift(legsField + ".left", legs.left(), breaks);
        checkShift(legsField + ".right", legs.right(), breaks);
        legs.frontLeft().ifPresent(
                shift -> checkShift(legsField + ".front_left", shift, breaks));
        legs.frontRight().ifPresent(
                shift -> checkShift(legsField + ".front_right", shift, breaks));
        if (legs.frontLeft().isPresent() != legs.frontRight().isPresent()) {
            breaks.add(legsField, "3 legs", "2 or 4 legs");
        }
    }

    /** The speed of a walk clip is far enough below that of the run clip, so that both mix. */
    private static void checkWalkClip(String field, String key, double walk, double run,
                                      Breaks breaks) {
        String walkField = field + "." + key;
        breaks.aboveZero(walkField, walk);
        // A speed of 0 or less has its own message; the comparison would blame the other one.
        if (walk > 0 && run > 0 && Double.isFinite(walk) && Double.isFinite(run)
                && !MassRules.canMixClips(walk, run)) {
            breaks.add(walkField, walk,
                    "1.1 of it below 0.97 of " + field + ".run_clip_speed (" + run + ")");
        }
    }

    private static void checkShift(String field, double shift, Breaks breaks) {
        breaks.within(field, shift, -MAX_GAIT_SHIFT, MAX_GAIT_SHIFT);
    }

    /** A file has both speeds or neither, and an animal never runs slower than it walks. */
    private static void checkBodySpeeds(Optional<Double> walkSpeed, Optional<Double> runSpeed,
                                        Breaks breaks) {
        String walkField = "movement.walk_speed";
        String runField = "movement.run_speed";
        walkSpeed.ifPresent(walk ->
                breaks.within(walkField, walk, MIN_BODY_SPEED, MAX_WALK_SPEED));
        runSpeed.ifPresent(run -> breaks.within(runField, run, MIN_BODY_SPEED, MAX_RUN_SPEED));
        if (walkSpeed.isPresent() != runSpeed.isPresent()) {
            String missing = walkSpeed.isPresent() ? runField : walkField;
            String present = walkSpeed.isPresent() ? walkField : runField;
            breaks.add(missing, "absent", "present in a file with " + present);
            return;
        }
        if (walkSpeed.isEmpty()) {
            return;
        }
        double walk = walkSpeed.orElseThrow();
        double run = runSpeed.orElseThrow();
        // A speed outside its range has its own message; the comparison would blame the other one.
        if (walk <= MAX_WALK_SPEED && run >= MIN_BODY_SPEED && run < walk) {
            breaks.add(runField, run, "at or above " + walkField + " (" + walk + ")");
        }
    }

    private static void checkSenses(SpeciesData.Behaviour behaviour, Breaks breaks) {
        SpeciesData.Senses senses = behaviour.senses();
        breaks.within("behaviour.hearing", senses.hearing(), 0, MAX_HEARING);
        breaks.within("behaviour.lead_snap_distance", senses.leadSnapDistance(),
                MIN_LEAD_SNAP_BLOCKS, MAX_LEAD_SNAP_BLOCKS);
        checkBlindSpot(senses.blindSpotDegrees(), behaviour.viewConeDegrees(), breaks);
    }

    private static void checkBlindSpot(double blindSpot, Optional<Double> viewCone,
                                       Breaks breaks) {
        String field = "behaviour.blind_spot_degrees";
        breaks.notNegative(field, blindSpot);
        if (!Double.isFinite(blindSpot) || blindSpot <= 0) {
            return;
        }
        if (viewCone.isEmpty()) {
            breaks.add(field, blindSpot, "0 in a file with no behaviour.view_cone_degrees");
        } else if (blindSpot > MAX_BLIND_SPOT_SHARE * viewCone.orElseThrow() / 2) {
            breaks.add(field, blindSpot, "at most " + MAX_BLIND_SPOT_SHARE
                    + " of half of behaviour.view_cone_degrees (" + viewCone.orElseThrow() + ")");
        }
    }

    /** The two abilities that only named species have. */
    private static void checkNamedSpecies(SpeciesData data, Breaks breaks) {
        breaks.trueOnlyFor("movement.two_block_jump", data.movement().twoBlockJump(), JUMPERS,
                data.entityType());
        breaks.trueOnlyFor("behaviour.cornered_defence",
                data.behaviour().senses().corneredDefence(), CORNERED_DEFENDERS,
                data.entityType());
    }

    /** One clade gets one answer: hunted, avoided or never hunted (D438). */
    private static void checkPreyLists(SpeciesData.Diet diet, Breaks breaks) {
        String rule = "a clade in one of prey_preferences, avoids and never_attacks at most";
        Set<String> listed = new HashSet<>(diet.preyPreferences().keySet());
        for (String clade : new LinkedHashSet<>(diet.avoids())) {
            if (!listed.add(clade)) {
                breaks.add("diet.avoids", clade, rule);
            }
        }
        for (String clade : new LinkedHashSet<>(diet.neverAttacks())) {
            if (!listed.add(clade)) {
                breaks.add("diet.never_attacks", clade, rule);
            }
        }
    }

    private static void checkSpitOpening(SpeciesData.SpitOpening opening, Breaks breaks) {
        breaks.within("mouth.spit_opening.side", opening.side(), -MAX_SPIT_OPENING_BLOCKS,
                MAX_SPIT_OPENING_BLOCKS);
        breaks.within("mouth.spit_opening.up", opening.up(), -MAX_SPIT_OPENING_BLOCKS,
                MAX_SPIT_OPENING_BLOCKS);
        breaks.within("mouth.spit_opening.forward", opening.forward(), -MAX_SPIT_OPENING_BLOCKS,
                MAX_SPIT_OPENING_BLOCKS);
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
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < look.namedVariants().size(); i++) {
            NamedVariant variant = look.namedVariants().get(i);
            String field = NAMED_VARIANTS_FIELD + "[" + i + "]";
            if (!ids.add(variant.id())) {
                breaks.add(field + ".id", variant.id(), "each named variant listed once");
            }
            if (variant.genes().isEmpty()) {
                breaks.add(field + ".genes", "empty", "at least one gene");
            }
        }
    }

    /**
     * The texts that {@link SpeciesProjection} sends, each against the bound of its wire codec. A
     * palette entry may name a variant that is in no {@code look.variants} entry, so its two texts
     * are checked by themselves.
     */
    private static void checkSyncedTexts(SpeciesData data, Breaks breaks) {
        breaks.atMostBytes("entity_type", data.entityType().toString(),
                SpeciesProjection.MAX_TYPE_BYTES);
        breaks.atMostBytes("fossil.period", data.fossil().period(),
                SpeciesProjection.MAX_PERIOD_BYTES);
        SpeciesData.Look look = data.look();
        look.eggModel().ifPresent(model -> breaks.atMostBytes("look.egg_model", model.toString(),
                SpeciesProjection.MAX_EGG_MODEL_BYTES));
        for (int i = 0; i < look.palettes().size(); i++) {
            VariantLayer key = look.palettes().get(i).key();
            String field = PALETTES_FIELD + "[" + i + "]";
            breaks.atMostBytes(field + ".variant", key.variant(),
                    SpeciesProjection.MAX_VARIANT_BYTES);
            breaks.atMostBytes(field + ".layer", key.layer(), SpeciesProjection.MAX_LAYER_BYTES);
        }
    }

    /** The rules need a correct look, so only a file that breaks no other look rule comes here. */
    private static void checkShades(SpeciesData data, ColourGates colours, Breaks breaks) {
        SpeciesData.Look look = data.look().withoutRepeats();
        for (Gender sex : Gender.values()) {
            ColourSolve.unsolvedLayer(data.entityType(), look, sex, colours).ifPresent(
                    layer -> breaks.add(PALETTES_FIELD, nameOf(layer),
                            "a palette color of this layer of a " + sex.getSerializedName() + " "
                                    + data.entityType() + " is at least "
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

    private static Set<String> keyPaths() {
        Set<String> paths = new HashSet<>(ROOT_KEYS);
        for (Map.Entry<String, Set<String>> record : RECORD_KEYS.entrySet()) {
            for (String key : record.getValue()) {
                paths.add(record.getKey() + "." + key);
            }
        }
        return Set.copyOf(paths);
    }

    private static String message(String field, Object value, String rule) {
        return "field=" + field + " value=" + value + " rule=" + rule;
    }

    /**
     * Collects the rule-break messages of one record. Not thread-safe; one per call. The range
     * rules skip a number that is not finite: {@link #checkFinite} names it once.
     */
    private static final class Breaks {
        private final List<String> messages = new ArrayList<>();

        void add(String field, Object value, String rule) {
            messages.add(message(field, value, rule));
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

        /** A draw that can always fail: 1 would make it certain. */
        void chance(String field, double value) {
            if (Double.isFinite(value) && (value < 0 || value >= 1)) {
                add(field, value, "0 or more and below 1");
            }
        }

        void aboveZero(String field, double value) {
            if (Double.isFinite(value) && value <= 0) {
                add(field, value, "above 0");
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

        void atMostBytes(String field, String value, int high) {
            int bytes = ByteBufUtil.utf8Bytes(value);
            if (bytes > high) {
                add(field, value, "at most " + high + " UTF-8 bytes, not " + bytes);
            }
        }

        void minNotAboveMax(String minField, Number min, String maxField, Number max) {
            if (Double.isFinite(min.doubleValue()) && Double.isFinite(max.doubleValue())
                    && min.doubleValue() > max.doubleValue()) {
                add(minField, min, "at most " + maxField + " (" + max + ")");
            }
        }

        void below(String field, double value, String highField, double high) {
            if (Double.isFinite(value) && Double.isFinite(high) && value >= high) {
                add(field, value, "below " + highField + " (" + high + ")");
            }
        }

        void trueOnlyFor(String field, boolean value, List<Identifier> allowed,
                         Identifier entityType) {
            if (value && !allowed.contains(entityType)) {
                add(field, true, "false for " + entityType + ": only " + allowed + " can have it");
            }
        }

        List<String> messages() {
            return List.copyOf(messages);
        }
    }
}
