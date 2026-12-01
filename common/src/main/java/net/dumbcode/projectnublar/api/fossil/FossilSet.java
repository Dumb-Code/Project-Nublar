package net.dumbcode.projectnublar.api.fossil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.minecraft.util.ExtraCodecs;

/**
 * Immutable weighted fossil pieces from one data pack file.
 *
 * @param pieces the entries in file order, including names without a registered block
 */
public record FossilSet(List<Entry> pieces) {
    private static final Codec<Integer> WHOLE_NUMBER = Codec.DOUBLE.comapFlatMap(
            value -> value == Math.rint(value) && value >= Integer.MIN_VALUE
                    && value <= Integer.MAX_VALUE ? DataResult.success(value.intValue())
                    : DataResult.error(() -> "Expected a whole number in the int range: " + value),
            Integer::doubleValue);

    private static final Codec<Entry> PIECE_FIELDS = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("piece").forGetter(Entry::piece),
            WHOLE_NUMBER.fieldOf("weight").forGetter(Entry::weight),
            WHOLE_NUMBER.fieldOf("quantity_max").forGetter(Entry::quantityMax)
    ).apply(i, Entry::new));
    private static final Codec<Entry> PIECE_CODEC =
            strictObject(PIECE_FIELDS, Set.of("piece", "weight", "quantity_max"));
    private static final Codec<FossilSet> SET_FIELDS = PIECE_CODEC.listOf().fieldOf("pieces")
            .xmap(FossilSet::new, FossilSet::pieces).codec();

    /** The file codec. Underscore-prefixed notes are allowed on the set and its pieces. */
    public static final Codec<FossilSet> CODEC = strictObject(SET_FIELDS, rootKeys());

    /** Copies the entries in file order. */
    public FossilSet {
        pieces = List.copyOf(pieces);
    }

    /** Returns the root keys of a set file: {@code pieces} and the loaders' condition keys. */
    private static Set<String> rootKeys() {
        Set<String> keys = new HashSet<>(SpeciesValidation.LOAD_CONDITION_KEYS);
        keys.add("pieces");
        return Set.copyOf(keys);
    }

    private static <T> Codec<T> strictObject(Codec<T> fields, Set<String> keys) {
        return ExtraCodecs.JSON.flatXmap(json -> {
            if (!json.isJsonObject()) {
                return DataResult.error(() -> "Expected a JSON object");
            }
            for (String key : json.getAsJsonObject().keySet()) {
                if (!key.startsWith("_") && !keys.contains(key)) {
                    return DataResult.error(() -> "Unknown key: " + key);
                }
            }
            return fields.parse(JsonOps.INSTANCE, json);
        }, value -> fields.encodeStart(JsonOps.INSTANCE, value));
    }

    /** Returns the sum of the weights, including pieces without a block. */
    public int totalWeight() {
        int total = 0;
        for (Entry entry : pieces) {
            total = Math.addExact(total, entry.weight());
        }
        return total;
    }

    /** Returns the value errors in one set, in piece order. */
    public static List<String> ruleBreaks(FossilSet set) {
        List<String> errors = new ArrayList<>();
        Set<String> names = new HashSet<>();
        long total = 0;
        for (Entry entry : set.pieces) {
            if (!names.add(entry.piece())) {
                errors.add("Duplicate piece: " + entry.piece());
            }
            if (entry.weight() < 0) {
                errors.add(entry.piece() + " weight must be at least 0: " + entry.weight());
            }
            if (entry.quantityMax() < 1) {
                errors.add(entry.piece() + " quantity_max must be at least 1: "
                        + entry.quantityMax());
            }
            total += entry.weight();
        }
        if (total == 0 || total > Integer.MAX_VALUE) {
            errors.add("Total weight must fit in a positive int: " + total);
        }
        return List.copyOf(errors);
    }

    /**
     * One weighted piece.
     *
     * @param piece the data pack name
     * @param weight the relative chance of drawing this piece
     * @param quantityMax the maximum quantity per skeleton
     */
    public record Entry(String piece, int weight, int quantityMax) {
        /** Requires a piece name. */
        public Entry {
            Objects.requireNonNull(piece);
        }
    }
}
