package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The hidden colour of each colour layer of a genome (D799): the colour that the layer showed
 * before the player edited it, for the young of the animal. It rides beside the genome and is never
 * a part of it (D927): the Sequencer, the item component {@link DataComponentInit#HIDDEN_COLOURS}
 * of a syringe or an egg, and the animal each keep one. No entity data accessor and no block update
 * tag holds it, so a player who only sees the animal or the machine does not get it. The Edit tab's
 * view sends it to the player at the Sequencer, and an item goes to a client with all its
 * components, as vanilla sends it. Immutable.
 *
 * @param byLayer the hidden colour of each layer, {@code 0xRRGGBB}; no entry is none. At most
 *     {@link DinoData#MAX_LAYER_COLOURS}
 */
public record HiddenColours(Map<VariantLayer, Integer> byLayer) {
    /** No layer has a hidden colour. */
    public static final HiddenColours NONE = new HiddenColours(Map.of());

    /** The order of the saved entries, so that a save does not depend on the map's order. */
    private static final Comparator<VariantLayer> SAVED_ORDER =
            Comparator.comparing(VariantLayer::variant).thenComparing(VariantLayer::layer);

    /** One entry: the keys of {@link VariantLayer}, and {@code rgb}. */
    private static final Codec<Map.Entry<VariantLayer, Integer>> ENTRY =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    VariantLayer.MAP_CODEC.forGetter(Map.Entry::getKey),
                                    Codec.intRange(0, LayerColour.MAX_RGB)
                                            .fieldOf("rgb")
                                            .forGetter(Map.Entry::getValue))
                            .apply(instance, Map::entry));

    /**
     * The saved form: a list of {@code {variant?, layer, rgb}}. A layer that the species no longer
     * has stays. A layer that comes twice keeps its first colour, with one log line.
     */
    public static final Codec<HiddenColours> CODEC =
            ENTRY.sizeLimitedListOf(DinoData.MAX_LAYER_COLOURS)
                    .xmap(HiddenColours::fromSaved, HiddenColours::toSaved);

    /**
     * Copies the colours and checks them.
     *
     * @throws NullPointerException if the map, a layer or a colour is null
     * @throws IllegalArgumentException if there are more than {@link DinoData#MAX_LAYER_COLOURS}
     *     colours, or one is outside 0 to {@link LayerColour#MAX_RGB}
     */
    public HiddenColours {
        byLayer = Map.copyOf(byLayer);
        if (byLayer.size() > DinoData.MAX_LAYER_COLOURS) {
            throw new IllegalArgumentException(
                    "At most " + DinoData.MAX_LAYER_COLOURS + " hidden colours: " + byLayer.size());
        }
        for (int rgb : byLayer.values()) {
            if (rgb < 0 || rgb > LayerColour.MAX_RGB) {
                throw new IllegalArgumentException("Not a colour: " + rgb);
            }
        }
    }

    private static HiddenColours fromSaved(List<Map.Entry<VariantLayer, Integer>> entries) {
        Map<VariantLayer, Integer> colours = new HashMap<>();
        List<VariantLayer> repeats = new ArrayList<>();
        for (Map.Entry<VariantLayer, Integer> entry : entries) {
            if (colours.putIfAbsent(entry.getKey(), entry.getValue()) != null) {
                repeats.add(entry.getKey());
            }
        }
        if (!repeats.isEmpty()) {
            Constants.LOG.warn("Hidden colours list a layer twice; kept the first: {}", repeats);
        }
        return new HiddenColours(colours);
    }

    private List<Map.Entry<VariantLayer, Integer>> toSaved() {
        List<Map.Entry<VariantLayer, Integer>> entries = new ArrayList<>(byLayer.entrySet());
        entries.sort(Map.Entry.comparingByKey(SAVED_ORDER));
        return entries;
    }

    /** Returns true when no layer has a hidden colour. */
    public boolean isEmpty() {
        return byLayer.isEmpty();
    }

    /**
     * Returns the hidden colours after an edit. Each layer whose colour the edit changed hides its
     * old colour when it hides none yet. A hidden colour equal to the new one becomes none. Another
     * base species has other layers, so it starts with none, and so does the first edit on another
     * drive: the colours before it belong to the first drive ({@link EditRules#ownEdits}).
     *
     * @param before the stored genome before the edit
     * @param after the genome that the server stores
     * @return the new hidden colours; these do not change
     */
    public HiddenColours afterEdit(DinoData before, DinoData after) {
        if (before.getBaseDino() != after.getBaseDino() || namesAnotherDrive(before, after)) {
            return NONE;
        }
        Map<VariantLayer, LayerColour> shown = after.layerColours();
        Map<VariantLayer, Integer> hidden = new HashMap<>(byLayer);
        // First, so that the colours that become none make room for the new ones.
        shown.forEach((layer, colour) -> hidden.remove(layer, colour.rgb()));
        for (Map.Entry<VariantLayer, LayerColour> old : before.layerColours().entrySet()) {
            VariantLayer layer = old.getKey();
            LayerColour now = shown.get(layer);
            boolean isOtherColour = now == null || now.rgb() != old.getValue().rgb();
            // Full only with names that the species no longer has: those are never dropped.
            if (isOtherColour
                    && !byLayer.containsKey(layer)
                    && hidden.size() < DinoData.MAX_LAYER_COLOURS) {
                hidden.put(layer, old.getValue().rgb());
            }
        }
        return new HiddenColours(hidden);
    }

    /** Whether both genomes name a drive and not the same one. */
    private static boolean namesAnotherDrive(DinoData before, DinoData after) {
        return before.sourceDrive().isPresent()
                && after.sourceDrive().isPresent()
                && !before.sourceDrive().equals(after.sourceDrive());
    }

    /**
     * Returns these hidden colours without those of some layers. A hatch leaves out the layers that
     * it rolled: the animal shows a new colour there, not an edited one.
     *
     * @param layers the layers
     */
    public HiddenColours without(Set<VariantLayer> layers) {
        Map<VariantLayer, Integer> hidden = new HashMap<>(byLayer);
        hidden.keySet().removeAll(layers);
        return new HiddenColours(hidden);
    }

    /**
     * Returns the hidden colours of a syringe or an egg.
     *
     * @param stack the stack
     * @return the colours; {@link #NONE} for a stack with no such component
     */
    public static HiddenColours of(ItemStack stack) {
        return stack.getOrDefault(DataComponentInit.HIDDEN_COLOURS.get(), NONE);
    }

    /**
     * Puts these colours on a stack that gets the genome. With none, the stack gets no component,
     * so it stacks with one from before this component.
     *
     * @param stack the stack; it changes
     */
    public void saveTo(ItemStack stack) {
        stack.set(DataComponentInit.HIDDEN_COLOURS.get(), isEmpty() ? null : this);
    }

    /**
     * Gives a stack the hidden colours of another one: each place that copies a genome from stack
     * to stack calls it. With none on {@code from}, {@code to} has none after it.
     *
     * @param from the stack that has the genome
     * @param to the stack that gets it; it changes
     */
    public static void carry(ItemStack from, ItemStack to) {
        to.copyFrom(DataComponentInit.HIDDEN_COLOURS.get(), from);
    }

    /**
     * Returns a stack as a block's update tag may hold it: every player near the block gets that
     * tag.
     *
     * @param stack the stack; it does not change
     * @return the stack itself when it has no hidden colours, else a copy without them
     */
    public static ItemStack withoutHidden(ItemStack stack) {
        return withoutHidden(stack, DataComponentInit.HIDDEN_COLOURS.get());
    }

    /** {@link #withoutHidden(ItemStack)} with the component type, which no unit test has bound. */
    static ItemStack withoutHidden(ItemStack stack, DataComponentType<HiddenColours> type) {
        if (!stack.has(type)) {
            return stack;
        }
        ItemStack shown = stack.copy();
        shown.remove(type);
        return shown;
    }

    /**
     * The compound {@code projectnublar} at the root of a Sequencer's save, where each saved key
     * goes that a build adds later (BD-39): the hidden colours of the Edit data, under {@code
     * hidden_colours}, those of the synthesis run, under {@code run_hidden_colours}, and an
     * unchanged copy of each key that this build does not know, so the data of a newer build stay.
     * Immutable.
     */
    public static final class SavedCompound {
        /** No hidden colour and no other key: a save without the compound. */
        public static final SavedCompound EMPTY = new SavedCompound(NONE, NONE, new CompoundTag());

        private static final String KEY = Constants.MODID;
        private static final String COLOURS_KEY = "hidden_colours";
        private static final String RUN_COLOURS_KEY = "run_hidden_colours";

        private final HiddenColours colours;
        private final HiddenColours runColours;

        /** The keys that this build does not know; never changed and never given out. */
        private final CompoundTag unknown;

        private SavedCompound(
                HiddenColours colours, HiddenColours runColours, CompoundTag unknown) {
            this.colours = Objects.requireNonNull(colours, "colours");
            this.runColours = Objects.requireNonNull(runColours, "runColours");
            this.unknown = unknown;
        }

        /** Returns the hidden colours of the Edit data. */
        public HiddenColours colours() {
            return colours;
        }

        /** Returns the hidden colours that Begin gave the synthesis run; none with no run. */
        public HiddenColours runColours() {
            return runColours;
        }

        /**
         * Returns this compound with other hidden colours of the Edit data.
         *
         * @param newColours the hidden colours
         */
        public SavedCompound with(HiddenColours newColours) {
            return new SavedCompound(newColours, runColours, unknown);
        }

        /**
         * Returns this compound with other hidden colours of the synthesis run.
         *
         * @param newRunColours the hidden colours; {@link HiddenColours#NONE} when the run ends
         */
        public SavedCompound withRun(HiddenColours newRunColours) {
            return new SavedCompound(colours, newRunColours, unknown);
        }

        /**
         * Reads the compound of a save.
         *
         * @param input the root of the save
         * @return the compound; {@link #EMPTY} for a save without it
         */
        public static SavedCompound load(ValueInput input) {
            CompoundTag saved = input.read(KEY, CompoundTag.CODEC).orElse(null);
            if (saved == null) {
                return EMPTY;
            }
            CompoundTag unknown = saved.copy();
            unknown.remove(COLOURS_KEY);
            unknown.remove(RUN_COLOURS_KEY);
            return new SavedCompound(
                    saved.read(COLOURS_KEY, CODEC).orElse(NONE),
                    saved.read(RUN_COLOURS_KEY, CODEC).orElse(NONE),
                    unknown);
        }

        /**
         * Writes the compound; nothing when it is empty.
         *
         * @param output the root of the save
         */
        public void save(ValueOutput output) {
            CompoundTag saved = unknown.copy();
            if (!colours.isEmpty()) {
                saved.store(COLOURS_KEY, CODEC, colours);
            }
            if (!runColours.isEmpty()) {
                saved.store(RUN_COLOURS_KEY, CODEC, runColours);
            }
            if (!saved.isEmpty()) {
                output.store(KEY, CompoundTag.CODEC, saved);
            }
        }
    }
}
