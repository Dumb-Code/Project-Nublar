package net.dumbcode.projectnublar.api.dinosaur;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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
    private static final Set<String> ROOT_KEYS = keysOf(SpeciesData.MAP_CODEC);
    /** The known keys of each block and each nested record, by its path in the file. */
    private static final Map<String, Set<String>> RECORD_KEYS = recordKeys();

    /** Backlog M0.B00: sizes 0.01 to 15 blocks. */
    private static final double MIN_SIZE_BLOCKS = 0.01;
    private static final double MAX_SIZE_BLOCKS = 15;
    /** The species-wide range of the {@code speed} stat. */
    private static final double MIN_SPEED = 0.05;
    private static final double MAX_SPEED = 2.0;
    private static final double MAX_CHANCE = 1;
    private static final double WEIGHT_SUM = 1;
    private static final double WEIGHT_SUM_TOLERANCE = 0.001;

    private SpeciesValidation() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns every key of a species file that the codec does not know, in file order: at the
     * root, inside a block, inside a record nested in a block, and inside each entry of a list of
     * records. A key is named by its path: {@code stats.max_helth},
     * {@code group.dominance_weights.rank}, or with the list index counted from 0,
     * {@code behaviour.sleep_windows[1].nap}. A key that starts with {@code _} is a note and never
     * counts, at any level. The keys of the free-form maps {@code fossil.biomes} and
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
            Set<String> recordKeys = RECORD_KEYS.get(keyPath);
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
     * each {@code _min} at most its {@code _max} (group size, clutch, height range, depth,
     * intelligence rating); base height and height range 0.01 to 15 blocks; no negative stat;
     * {@code speed} 0.05 to 2.0; both hatch rates 0 to 1; a depth pair has both ends or neither;
     * a cathemeral species has {@code sleep_windows}; the dominance weights sum to 1 (to 0.001).
     *
     * @param data a decoded species file
     * @return the messages, empty when the record breaks no rule; unmodifiable
     */
    public static List<String> ruleBreaks(SpeciesData data) {
        Breaks breaks = new Breaks();
        checkStats(data.stats(), breaks);
        checkGroup(data.group(), breaks);
        checkBreeding(data.breeding(), breaks);
        checkGrowth(data.growth(), breaks);
        checkBehaviour(data.behaviour(), breaks);
        checkFossil(data.fossil(), breaks);
        return breaks.messages();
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
        double sum = weights.age() + weights.size() + weights.aggression();
        if (Math.abs(sum - WEIGHT_SUM) > WEIGHT_SUM_TOLERANCE) {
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

    /** Collects the rule-break messages of one record. Not thread-safe; one per call. */
    private static final class Breaks {
        private final List<String> messages = new ArrayList<>();

        void add(String field, Object value, String rule) {
            messages.add("field=" + field + " value=" + value + " rule=" + rule);
        }

        void notNegative(String field, Number value) {
            if (value.doubleValue() < 0) {
                add(field, value, "not negative");
            }
        }

        void within(String field, double value, double low, double high) {
            if (value < low || value > high) {
                add(field, value, "within " + low + " to " + high);
            }
        }

        void minNotAboveMax(String minField, Number min, String maxField, Number max) {
            if (min.doubleValue() > max.doubleValue()) {
                add(minField, min, "at most " + maxField + " (" + max + ")");
            }
        }

        List<String> messages() {
            return List.copyOf(messages);
        }
    }
}
