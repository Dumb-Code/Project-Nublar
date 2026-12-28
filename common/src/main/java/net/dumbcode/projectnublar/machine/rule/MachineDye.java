package net.dumbcode.projectnublar.machine.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The immutable colours of one machine. Each part has its own body colour. A machine without glass
 * leaves its glass colour empty.
 *
 * <p>Most machines have one colour, so the colours of the parts are kept only where they differ.
 * This value does not know which parts a machine has, which are placed and which have paint: the
 * caller asks for those alone.
 *
 * @param body the dye on the base (part 0) and on every part that {@code parts} does not hold, or
 *     null for the original paint
 * @param glass the dye on the glass, or null for clear glass
 * @param parts the dye of each part by its index, null for the original paint; empty when every
 *     part has the colour {@code body}
 */
public record MachineDye(
        @Nullable DyeColor body, @Nullable DyeColor glass, List<@Nullable DyeColor> parts) {
    /** The original appearance of both zones. */
    public static final MachineDye NONE = new MachineDye(null, null);

    /** The glass tint covers 30 percent of the colour behind it. */
    public static final int GLASS_ALPHA = 77;

    /** The saved body colour, also used at the root of a Sequencer save. */
    public static final String BODY_KEY = "dye_color";

    /** The saved glass colour. */
    public static final String GLASS_KEY = "glass_dye_color";

    /** The saved colour names by part index, written only when the parts differ. */
    public static final String PARTS_KEY = "part_dye_colors";

    /** The parts of the largest machine, the same number as {@code MachineDefinition.MAX_PARTS}. */
    private static final int MAX_PARTS = 5;

    /** The name of a part with no dye in {@link #PARTS_KEY}. */
    private static final String NO_NAME = "";

    private static final Codec<List<@Nullable DyeColor>> PARTS_CODEC =
            Codec.STRING.sizeLimitedListOf(MAX_PARTS).xmap(MachineDye::colours, MachineDye::names);

    /** The sync form omits each zone that has no dye, and the parts when they do not differ. */
    public static final Codec<MachineDye> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    DyeColor.CODEC
                                            .optionalFieldOf("body")
                                            .forGetter(dye -> Optional.ofNullable(dye.body)),
                                    DyeColor.CODEC
                                            .optionalFieldOf("glass")
                                            .forGetter(dye -> Optional.ofNullable(dye.glass)),
                                    PARTS_CODEC
                                            .optionalFieldOf("parts", List.of())
                                            .forGetter(MachineDye::parts))
                            .apply(
                                    instance,
                                    (body, glass, parts) ->
                                            restored(
                                                    body.orElse(null), glass.orElse(null), parts)));

    /**
     * Keeps the parts only where they differ from the base, so equal colours are equal values.
     *
     * @throws IllegalArgumentException if the parts give the base another colour than {@code body}
     */
    public MachineDye {
        if (!parts.isEmpty() && parts.getFirst() != body) {
            throw new IllegalArgumentException(
                    "the base is " + body + " and " + parts.getFirst() + " by its part");
        }
        int size = parts.size();
        while (size > 0 && parts.get(size - 1) == body) {
            size--;
        }
        // List.copyOf refuses the null of a part with no dye.
        parts =
                Collections.unmodifiableList(
                        Arrays.asList(parts.subList(0, size).toArray(DyeColor[]::new)));
    }

    /** Makes the colours of a machine whose parts all have one body colour. */
    public MachineDye(@Nullable DyeColor body, @Nullable DyeColor glass) {
        this(body, glass, List.of());
    }

    /** Takes the base's colour from the list of the parts, if there is one. */
    private static MachineDye restored(
            @Nullable DyeColor body, @Nullable DyeColor glass, List<@Nullable DyeColor> parts) {
        return new MachineDye(parts.isEmpty() ? body : parts.getFirst(), glass, parts);
    }

    /** The part of a machine that a click can colour. */
    public enum Zone {
        BODY,
        GLASS
    }

    /**
     * Returns the body dye of one part, or null for its original paint. A part that the machine has
     * not placed, or that has no paint, gives a colour that means nothing.
     *
     * @param part the part's index in the machine's definition
     * @throws IndexOutOfBoundsException if no machine has a part with this index
     */
    public @Nullable DyeColor body(int part) {
        Objects.checkIndex(part, MAX_PARTS);
        return part < parts.size() ? parts.get(part) : body;
    }

    /**
     * Sets or clears the body dye of one part in a new value and keeps the other parts. An
     * unchanged colour returns this same value.
     *
     * @param part the part's index in the machine's definition
     * @param colour the part's dye, or null for its original paint
     * @throws IndexOutOfBoundsException if no machine has a part with this index
     */
    public MachineDye withBody(int part, @Nullable DyeColor colour) {
        if (body(part) == colour) {
            return this;
        }
        DyeColor[] all = new DyeColor[MAX_PARTS];
        for (int i = 0; i < all.length; i++) {
            all[i] = i == part ? colour : body(i);
        }
        return new MachineDye(all[0], glass, Arrays.asList(all));
    }

    /**
     * Gives every part this body dye in a new value: the base when it is placed, since each other
     * part brings its own colour later, and a dye click on the standing machine. An unchanged
     * colour returns this same value.
     *
     * @param colour the dye, or null for the original paint
     */
    public MachineDye withBodyOfAll(@Nullable DyeColor colour) {
        return body == colour && parts.isEmpty() ? this : new MachineDye(colour, glass);
    }

    /** Returns the colour of one zone, or null if that zone has no dye. The body is the base's. */
    public @Nullable DyeColor colour(Zone zone) {
        return switch (Objects.requireNonNull(zone, "zone")) {
            case BODY -> body;
            case GLASS -> glass;
        };
    }

    /**
     * Sets or clears one zone in a new value. The body is every part. An unchanged colour returns
     * this same value.
     */
    public MachineDye with(Zone zone, @Nullable DyeColor colour) {
        return switch (Objects.requireNonNull(zone, "zone")) {
            case BODY -> withBodyOfAll(colour);
            case GLASS -> glass == colour ? this : new MachineDye(body, colour, parts);
        };
    }

    /** Returns true when no part and no glass has a dye. */
    public boolean isNone() {
        return body == null && glass == null && parts.isEmpty();
    }

    /**
     * Reads the saved names. A missing or unknown name leaves that zone or part without dye. A save
     * without {@link #PARTS_KEY} has its one colour on every part.
     */
    public static MachineDye load(CompoundTag added) {
        Objects.requireNonNull(added, "added");
        return restored(
                DyeColor.byName(added.getStringOr(BODY_KEY, NO_NAME), null),
                DyeColor.byName(added.getStringOr(GLASS_KEY, NO_NAME), null),
                added.read(PARTS_KEY, PARTS_CODEC).orElse(List.of()));
    }

    /** Updates only the three colour keys and removes the key of each zone without dye. */
    public void save(CompoundTag added) {
        Objects.requireNonNull(added, "added");
        saveColour(added, BODY_KEY, body);
        saveColour(added, GLASS_KEY, glass);
        if (parts.isEmpty()) {
            added.remove(PARTS_KEY);
        } else {
            added.store(PARTS_KEY, PARTS_CODEC, parts);
        }
    }

    /** Reads the body colours at the root of a save, where a Sequencer has them. */
    public static MachineDye loadBody(ValueInput root) {
        Objects.requireNonNull(root, "root");
        return restored(
                root.read(BODY_KEY, DyeColor.CODEC).orElse(null),
                null,
                root.read(PARTS_KEY, PARTS_CODEC).orElse(List.of()));
    }

    /** Writes the body colours at the root of a save, where a Sequencer has them. */
    public void saveBody(ValueOutput root) {
        Objects.requireNonNull(root, "root");
        root.storeNullable(BODY_KEY, DyeColor.CODEC, body);
        root.storeNullable(PARTS_KEY, PARTS_CODEC, parts.isEmpty() ? null : parts);
    }

    private static void saveColour(CompoundTag added, String key, @Nullable DyeColor colour) {
        if (colour == null) {
            added.remove(key);
        } else {
            added.store(key, DyeColor.CODEC, colour);
        }
    }

    private static List<@Nullable DyeColor> colours(List<String> names) {
        DyeColor[] colours = new DyeColor[names.size()];
        for (int i = 0; i < colours.length; i++) {
            colours[i] = DyeColor.byName(names.get(i), null);
        }
        return Arrays.asList(colours);
    }

    private static List<String> names(List<@Nullable DyeColor> colours) {
        List<String> names = new ArrayList<>(colours.size());
        for (DyeColor colour : colours) {
            names.add(colour == null ? NO_NAME : colour.getSerializedName());
        }
        return names;
    }
}
