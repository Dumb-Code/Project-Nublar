package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/** The horn and special lists and the left-column Phenotype editor (D811). Client thread. */
final class ChoiceList extends SelectableRows<ChoiceList.Choice> {
    private static final String KEY = GeneGrid.KEY;
    private static final String BASE = BaseSpecies.BASE_LAYER;

    /** The name of the Belly row, whatever the shown set calls its belly. */
    private static final String BELLY = "belly";

    private static final Identifier ON = Constants.modLoc("sequencer/edit/tick_box_on");
    private static final Identifier OFF = Constants.modLoc("sequencer/edit/tick_box_off");
    static final Component NO_SLOT = Component.translatable(KEY + "full");

    /** The widest tag of a Phenotype row. */
    private static final int TAG_ROOM = 38;

    /**
     * The widest tag of the Pigment row, and of a Belly row with no belly: what the name leaves
     * free, so "None" has its marks.
     */
    private static final int PIGMENT_TAG_ROOM = 42;

    private final Consumer<DinoData> change;
    private EditModel model;
    private LookChoice choice;

    ChoiceList(Consumer<DinoData> change) {
        super(Component.translatable(KEY + "choices"), () -> {});
        this.change = change;
        setLayout(new Layout(101, 80, 1, 93));
        this.visible = false;
    }

    /**
     * The special genes stay empty until F2.7 publishes them (decision 12). The server's check
     * reads the same lists ({@link EditRules#lookEntries}).
     */
    static List<String> entries(LookChoice choice, EditModel model) {
        return EditRules.lookEntries(choice, model.sources().base());
    }

    static boolean hasEntries(LookChoice choice, EditModel model) {
        return !entries(choice, model).isEmpty()
                && (choice != LookChoice.PHENOTYPE
                        || !PigmentPicks.entries(model).isEmpty()
                        || !model.sources().base().colourLayers().isEmpty()
                        || !model.sources().base().namedVariants().isEmpty()
                        || !model.sources()
                                .base()
                                .variants()
                                .equals(List.of(VariantLayer.OWN_SET)));
    }

    void show(EditModel model, LookChoice choice, List<String> entries, Font font) {
        this.model = model;
        this.choice = choice;
        LookChoices look = model.candidate().lookChoices();
        List<Choice> lines = new ArrayList<>();
        for (String id : entries) {
            boolean picked =
                    switch (choice) {
                        case HORN_SET -> look.hornSet().filter(id::equals).isPresent();
                        case HORN_COLOUR -> look.hornColour().filter(id::equals).isPresent();
                        case YELLOW_TIPS ->
                                look.yellowTips()
                                        .map(HornLook::tipsEntry)
                                        .filter(id::equals)
                                        .isPresent();
                        case SPECIAL_GENE -> look.specialGenes().contains(id);
                        case PHENOTYPE ->
                                throw new IllegalArgumentException("Use the Phenotype editor");
                    };
            var line =
                    new Choice(
                            new Caption(label(id), Component.empty()),
                            id,
                            picked,
                            !pick(model, choice, id).equals(model.candidate()));
            line.fit(font::width);
            lines.add(line);
        }
        showRows(lines);
    }

    @Override
    protected void clickRow(Choice line) {
        select(line);
        if (line.enabled()) {
            this.change.accept(pick(this.model, this.choice, line.id()));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (isActive() && event.isSelection() && selected() != null) {
            clickRow(selected());
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractRow(GuiGraphicsExtractor graphics, Font font, Choice line) {
        if (isLit(line)) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED, SequencerSprites.ROW_HOVER, 0, 0, 93, 15);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, line.checked() ? ON : OFF, 2, 5, 6, 6);
        graphics.text(
                font,
                line.caption().shown,
                11,
                4,
                line.enabled() ? -1 : SequencerWidgetLooks.NEXT_COLOUR,
                true);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(
                NarratedElementType.TITLE, selected() == null ? getMessage() : selected().name());
    }

    static DinoData pick(EditModel model, LookChoice choice, String id) {
        DinoData genome = model.candidate();
        if (!model.isLookOpen(choice)) {
            return genome;
        }
        LookChoices old = genome.lookChoices();
        Optional<String> set = old.hornSet();
        Optional<String> colour = old.hornColour();
        Optional<String> tips = old.yellowTips().map(HornLook::tipsEntry);
        List<String> specials = new ArrayList<>(old.specialGenes());
        switch (choice) {
            case PHENOTYPE -> {
                if (!model.sources().base().hasVariant(id)) {
                    return genome;
                }
                return withPicked(model, VariantPicks.whole(old.phenotype(), id));
            }
            case HORN_SET -> set = togglePick(set, id);
            case HORN_COLOUR -> colour = togglePick(colour, id);
            case YELLOW_TIPS -> tips = togglePick(tips, id);
            case SPECIAL_GENE -> {
                if (!specials.remove(id)) {
                    int limit =
                            EditRules.specialSlots(model.baseDnaPercent(), model.sources().gates());
                    if (specials.size() >= limit) {
                        return genome;
                    }
                    specials.add(id);
                }
            }
        }
        LookChoices picked =
                new LookChoices(
                        old.phenotype(), set, colour, tips.map(HornLook::isYellow), specials);
        DinoData next =
                EditRules.withoutLockedColours(genome.withLookChoices(picked), model.context());
        return withFreeSlot(model, next);
    }

    /**
     * The genome after a pick; the candidate as it is when the pick needs a slot and none is free.
     */
    static DinoData withFreeSlot(EditModel model, DinoData next) {
        DinoData genome = model.candidate();
        return next.editCount() > genome.editCount() && model.editSlotsFree() == 0 ? genome : next;
    }

    private static Optional<String> togglePick(Optional<String> current, String id) {
        return current.filter(id::equals).isPresent() ? Optional.empty() : Optional.of(id);
    }

    static DinoData phenotype(DinoData genome, Phenotype next) {
        return genome.withLookChoices(genome.lookChoices().withPhenotype(next));
    }

    /**
     * Returns the candidate with a look that the player picks in the Phenotype list. Another look
     * can move the donor swatches to other layers ({@link EditRules#donorSwatchLayers}). So while
     * the drive locks colours of the player's own, a swatch colour that has no place in the new
     * look goes, as with a donor that leaves the mix. Else the server would refuse the click.
     *
     * @param model the page's model
     * @param next the picked look
     * @return a new genome
     */
    static DinoData withPicked(EditModel model, Phenotype next) {
        return EditRules.withoutLockedColours(phenotype(model.candidate(), next), model.context());
    }

    static boolean layersOpen(EditModel model) {
        DinoData genome = model.candidate();
        return model.isLookOpen(LookChoice.PHENOTYPE)
                && genome.genderChoice() != GenderChoice.RANDOM
                && EditRules.firstUnhatched(genome, model.sources().base(), model.sources().drive())
                        .isEmpty();
    }

    /** The layers with a file for the model that the preview shows, the base of each set too. */
    private static List<VariantLayer> available(EditModel model) {
        DinoData genome = model.candidate();
        String modelSet = VariantPicks.shownVariant(genome, model.sources());
        return model.sources().base().availableLayers(modelSet, genome.genderChoice());
    }

    /**
     * Returns the belly and pattern layers that are on, from the bottom to the top: the layer
     * picks, else those of the shown variant as the artist stacked them.
     */
    static List<VariantLayer> order(EditModel model) {
        DinoData genome = model.candidate();
        Phenotype look = genome.lookChoices().phenotype();
        if (look.layers().isPresent()) {
            return look.layers().orElseThrow().order();
        }
        String variant = VariantPicks.shownVariant(genome, model.sources());
        return model.sources().base().wholeSetLayers(variant, genome.genderChoice());
    }

    private static DinoData withOrder(EditModel model, List<VariantLayer> order) {
        Phenotype old = model.candidate().lookChoices().phenotype();
        Map<String, String> fixed = old.layers().map(LayerPicks::fixedLayers).orElse(Map.of());
        return withLayers(model, new LayerPicks(fixed, order));
    }

    /**
     * Returns the candidate with these layer picks. They fit only the model of the shown variant,
     * so that variant is a pick from now on, also when the biome gave it.
     */
    private static DinoData withLayers(EditModel model, LayerPicks layers) {
        DinoData genome = model.candidate();
        Phenotype old = genome.lookChoices().phenotype();
        return withPicked(
                model,
                new Phenotype(
                        Optional.of(VariantPicks.shownVariant(genome, model.sources())),
                        old.namedVariant(),
                        Optional.of(layers),
                        old.namedVariantGenes(),
                        old.pigment()));
    }

    /**
     * Returns the candidate with a pattern layer turned on or off. Any number can be on together,
     * also two variants' layers with one name (D811). Only a part of the body, such as the crest of
     * another variant, takes the place of the one that is on ({@link LookRows#partOf}).
     */
    static DinoData toggle(EditModel model, VariantLayer key) {
        if (!layersOpen(model)
                || !available(model).contains(key)
                || BASE.equals(key.layer())
                || LookRows.isBelly(model.sources().base(), key)) {
            return model.candidate();
        }
        List<VariantLayer> order = order(model);
        List<VariantLayer> next = new ArrayList<>(order);
        if (!next.remove(key)) {
            next = LookRows.withPick(model.sources().base(), order, key);
        }
        return next.size() > LayerPicks.MAX_ORDER ? model.candidate() : withOrder(model, next);
    }

    static DinoData move(EditModel model, VariantLayer key, int destination) {
        List<VariantLayer> next = new ArrayList<>(order(model));
        if (!layersOpen(model)
                || destination < 0
                || destination >= next.size()
                || next.indexOf(key) == destination
                || !next.remove(key)) {
            return model.candidate();
        }
        next.add(destination, key);
        return withOrder(model, next);
    }

    /** Returns the belly of an order, or null when it has none. */
    private static @Nullable VariantLayer bellyOf(List<VariantLayer> order, EditModel model) {
        for (VariantLayer layer : order) {
            if (LookRows.isBelly(model.sources().base(), layer)) {
                return layer;
            }
        }
        return null;
    }

    /** Returns the bellies that fit the shown model, set by set. */
    private static List<VariantLayer> bellies(EditModel model) {
        return available(model).stream()
                .filter(layer -> LookRows.isBelly(model.sources().base(), layer))
                .toList();
    }

    /**
     * Returns the order that a click on the Belly row makes: with the next belly that fits the
     * shown model, at the place of the one that is on. A variant with no belly of its own has
     * "none" after the last one, and there the first belly goes to the bottom, on the base.
     */
    private static List<VariantLayer> withNextBelly(EditModel model) {
        List<VariantLayer> order = order(model);
        List<VariantLayer> bellies = bellies(model);
        VariantLayer worn = bellyOf(order, model);
        int entry = worn == null ? 0 : bellies.indexOf(worn) + 1;
        if (entry == bellies.size() && !bellies.isEmpty() && hasOwnBelly(model)) {
            entry = 0;
        }
        List<VariantLayer> next = new ArrayList<>(order);
        next.removeIf(layer -> LookRows.isBelly(model.sources().base(), layer));
        if (entry < bellies.size()) {
            next.add(worn == null ? 0 : order.indexOf(worn), bellies.get(entry));
        }
        return next;
    }

    /** Whether the whole animal of the shown variant has a belly. */
    private static boolean hasOwnBelly(EditModel model) {
        DinoData genome = model.candidate();
        String variant = VariantPicks.shownVariant(genome, model.sources());
        List<VariantLayer> whole =
                model.sources().base().wholeSetLayers(variant, genome.genderChoice());
        return bellyOf(whole, model) != null;
    }

    /** Returns the candidate after a click on the Belly row, else as it is. */
    private static DinoData cycleBelly(EditModel model) {
        List<VariantLayer> next = withNextBelly(model);
        return next.equals(order(model)) || next.size() > LayerPicks.MAX_ORDER
                ? model.candidate()
                : withOrder(model, next);
    }

    /** Returns the candidate with the layer of the next variant that has it, else as it is. */
    private static DinoData cycleLayer(EditModel model, VariantLayer key) {
        DinoData genome = model.candidate();
        VariantLayer next = nextLayer(model, key);
        if (next == null) {
            return genome;
        }
        Phenotype look = genome.lookChoices().phenotype();
        Map<String, String> fixed =
                new HashMap<>(look.layers().map(LayerPicks::fixedLayers).orElse(Map.of()));
        fixed.put(next.layer(), next.variant());
        return withLayers(model, new LayerPicks(fixed, order(model)));
    }

    /**
     * Returns the layer that a click on a Base or detail row goes to: that of the next variant that
     * the server allows for the shown model; null when no other variant has one.
     */
    private static @Nullable VariantLayer nextLayer(EditModel model, VariantLayer key) {
        BaseSpecies species = model.sources().base();
        DinoData genome = model.candidate();
        String worn = VariantPicks.shownVariant(genome, model.sources());
        List<String> variants = species.variants();
        boolean isBase = BASE.equals(key.layer());
        List<VariantLayer> available = isBase ? available(model) : List.of();
        int start = variants.indexOf(key.variant());
        for (int i = 1; i < variants.size(); i++) {
            var next = new VariantLayer(variants.get((start + i) % variants.size()), key.layer());
            boolean allowed =
                    isBase
                            ? available.contains(next)
                            : species.isDetailPick(worn, next, genome.genderChoice());
            if (allowed) {
                return next;
            }
        }
        return null;
    }

    private static Component label(String id) {
        return Component.translatableWithFallback(
                KEY + "id." + id,
                Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' '));
    }

    sealed interface Line extends ScrollingRows.Row {
        Caption caption();

        @Override
        default Component name() {
            return caption().name;
        }

        @Override
        default @Nullable Component cutText() {
            return caption().cut;
        }

        @Override
        default void fit(ToIntFunction<String> width) {
            caption().fit(width, 84, false);
        }

        /** Returns why a click on the row changes nothing, or null when the row does not say. */
        default @Nullable Component locked() {
            return null;
        }

        /** Returns true when the row draws in the dim colour. */
        default boolean greyed() {
            return false;
        }
    }

    /** Only the fitted text changes when the font changes. */
    private static final class Caption {
        private final Component name;
        private final Component tag;
        private Component shown;
        private Component shownTag;
        private @Nullable Component cut;

        private Caption(Component name, Component tag) {
            this.name = name;
            this.tag = tag;
        }

        private void fit(ToIntFunction<String> width, int room, boolean besideTag) {
            fit(width, room, besideTag, TAG_ROOM);
        }

        private void fit(ToIntFunction<String> width, int room, boolean besideTag, int tagRoom) {
            String nameText = this.name.getString();
            String tagText = this.tag.getString();
            String shortTag = TextFit.fit(tagText, tagRoom, width);
            int available = besideTag ? room - width.applyAsInt(shortTag) : room;
            String shortened = TextFit.fit(nameText, available, width);
            this.shown = Component.literal(shortened);
            this.shownTag = Component.literal(shortTag);
            this.cut =
                    !shortened.equals(nameText) || !shortTag.equals(tagText)
                            ? Component.translatable(KEY + "row", this.name, this.tag)
                            : null;
        }
    }

    record Choice(Caption caption, String id, boolean checked, boolean enabled) implements Line {
        @Override
        public @Nullable Component cutText() {
            return enabled ? Line.super.cutText() : NO_SLOT;
        }

        @Override
        public void fit(ToIntFunction<String> width) {
            caption.fit(width, 80, false);
        }
    }

    private record Heading(Caption caption) implements Line {}

    private record Alert(Caption caption) implements Line {}

    private sealed interface Action extends Line {
        VariantLayer key();

        boolean enabled();

        DinoData change(EditModel model);

        @Override
        default boolean greyed() {
            return !enabled();
        }

        @Override
        default void fit(ToIntFunction<String> width) {
            caption().fit(width, 78, true);
        }
    }

    /**
     * The Variant row. Its entries are the variants, then the named variants.
     *
     * @param next the place of the entry that a click goes to
     * @param missing why the shown named variant cannot be picked, or null
     */
    private record Variant(
            Caption caption,
            VariantLayer key,
            boolean enabled,
            int next,
            @Nullable Component missing)
            implements Action {
        @Override
        public DinoData change(EditModel model) {
            return pick(model, null);
        }

        /**
         * Returns the genome with the entry that a click goes to.
         *
         * @param stored the genome that the server will hold ({@link EditCandidate#storedGenome}),
         *     or null for none
         */
        DinoData pick(EditModel model, @Nullable DinoData stored) {
            NamedVariant named = namedAt(model, next);
            return named != null
                    ? VariantPicks.pickNamed(model, named, stored)
                    : ChoiceList.pick(
                            model,
                            LookChoice.PHENOTYPE,
                            model.sources().base().variants().get(next));
        }

        /** Returns the named variant at a place of the row, or null for a plain variant. */
        static @Nullable NamedVariant namedAt(EditModel model, int place) {
            BaseSpecies species = model.sources().base();
            int named = place - species.variants().size();
            return named < 0 ? null : species.namedVariants().get(named);
        }

        @Override
        public @Nullable Component locked() {
            return missing;
        }

        @Override
        public boolean greyed() {
            return missing != null || !enabled;
        }
    }

    /**
     * The Pigment row. Its entries are "none", then the conditions that the drive has unlocked.
     *
     * @param next the condition that a click goes to, or null for none
     * @param locked why a click changes nothing, or null when it does
     */
    private record Pigment(
            Caption caption,
            VariantLayer key,
            @Nullable PigmentCondition next,
            @Nullable Component locked)
            implements Action {
        @Override
        public boolean enabled() {
            return locked == null;
        }

        @Override
        public DinoData change(EditModel model) {
            return PigmentPicks.pick(model, next);
        }

        @Override
        public @Nullable Component cutText() {
            return locked != null ? locked : Action.super.cutText();
        }

        @Override
        public void fit(ToIntFunction<String> width) {
            caption.fit(width, 78, true, PIGMENT_TAG_ROOM);
        }
    }

    private record Fixed(Caption caption, VariantLayer key, boolean enabled) implements Action {
        @Override
        public DinoData change(EditModel model) {
            return cycleLayer(model, key);
        }
    }

    private sealed interface Moving extends Action {
        int place();

        ExactSpring slide();
    }

    /**
     * The Belly row: the belly that is on, else "None" at the place -1.
     *
     * @param key the belly; with none, a name that no layer has
     */
    private record Belly(
            Caption caption, VariantLayer key, boolean enabled, int place, ExactSpring slide)
            implements Moving {
        @Override
        public DinoData change(EditModel model) {
            return cycleBelly(model);
        }

        @Override
        public void fit(ToIntFunction<String> width) {
            caption.fit(width, 74, true, place < 0 ? PIGMENT_TAG_ROOM : TAG_ROOM);
        }
    }

    private record Pattern(
            Caption caption, VariantLayer key, boolean enabled, int place, ExactSpring slide)
            implements Moving {
        @Override
        public DinoData change(EditModel model) {
            return toggle(model, key);
        }

        @Override
        public void fit(ToIntFunction<String> width) {
            caption.fit(width, 34, false);
        }
    }

    /** D811's ten-pixel list shares the picker scroll bar, wheel and clipping. */
    static final class Layers extends ScrollingRows<Line> {
        private static final int PITCH = 10;
        private static final int HEIGHT = 137;
        private static final Identifier GRIP = Constants.modLoc("sequencer/edit/row_grip");
        private static final Identifier SHADOW = Constants.modLoc("sequencer/edit/row_lift_shadow");
        private static final Identifier DOT = Constants.modLoc("sequencer/edit/variant_dot");
        private static final int FIRST_VARIANT = 0xFFC9A27E;
        private static final int SECOND_VARIANT = 0xFF8FAE5E;

        private final Consumer<DinoData> change;
        private final Runnable release;

        /** The genome that a pick is checked against ({@link EditCandidate#storedGenome}). */
        private final Supplier<@Nullable DinoData> stored;

        private EditModel model;
        private ToIntFunction<String> width;
        private int dim;
        private int cursor;

        /**
         * The named variant that a click reached but that cannot be picked: the Variant row shows
         * it greyed while the candidate keeps its look, and the next click goes on from it; null
         * for none.
         */
        private @Nullable NamedVariant blocked;

        private int firstMoving;
        private int count;
        private @Nullable VariantLayer held;
        private double heldY;
        private double gripY;
        private boolean onGrip;
        private boolean layerPicks;

        /** A list with no stored genome: each pick of a named variant is a new pick. */
        Layers(Consumer<DinoData> change, Runnable release) {
            this(change, release, () -> null);
        }

        /**
         * Makes the list.
         *
         * @param change takes the candidate that a row makes
         * @param release ends the hold of the list
         * @param stored gives the genome that the server will hold, read at each pick: a named
         *     variant that it keeps is tested as the server tests it ({@link
         *     VariantPicks#blockedReason})
         */
        Layers(Consumer<DinoData> change, Runnable release, Supplier<@Nullable DinoData> stored) {
            super(
                    new Layout(94, HEIGHT, 1, 87),
                    new ListScroll(HEIGHT, PITCH, 0),
                    Component.translatable(KEY + "phenotype"));
            this.change = change;
            this.release = release;
            this.stored = stored;
            this.visible = false;
        }

        void close() {
            endDrag();
            this.held = null;
            this.blocked = null;
            this.visible = false;
            this.cursor = 0;
            scroll().reset();
            setRows(List.of());
        }

        /**
         * Shows the list of a model.
         *
         * @param model the page's model
         * @param width the width of a text in the font that draws the rows
         * @param dim the colour of dim text
         */
        void show(EditModel model, ToIntFunction<String> width, int dim) {
            this.model = model;
            this.width = width;
            this.dim = dim;
            this.layerPicks = layersOpen(model);
            DinoData genome = model.candidate();
            Phenotype look = genome.lookChoices().phenotype();
            boolean editable = model.isLookOpen(LookChoice.PHENOTYPE);
            String variant = VariantPicks.shownVariant(genome, model.sources());
            List<Line> lines = new ArrayList<>();
            Variant row = variantRow(look, variant, editable);
            lines.add(row);
            if (row.missing() != null) {
                lines.add(new Alert(new Caption(row.missing(), Component.empty())));
            } else if (editable) {
                addAlert(lines, genome);
            }
            lines.add(pigmentRow(look));
            lines.add(heading("layers"));
            Map<String, String> fixed = look.layers().map(LayerPicks::fixedLayers).orElse(Map.of());
            lines.add(fixed(BASE, fixed, variant));
            addPatterns(lines);
            addDetails(lines, genome, fixed, variant);
            follow(lines);
            fitRows(width);
            describe();
        }

        /**
         * Returns the Variant row: the pick of the candidate, or the named variant that a click
         * reached but that cannot be picked ({@link #blocked}). The named variants are entries only
         * while the gene is open.
         */
        private Variant variantRow(Phenotype look, String variant, boolean editable) {
            BaseSpecies species = this.model.sources().base();
            List<String> variants = species.variants();
            List<NamedVariant> named = editable ? species.namedVariants() : List.of();
            NamedVariant reached = this.blocked;
            Component missing =
                    reached != null && named.contains(reached)
                            ? VariantPicks.blockedReason(this.model, reached, this.stored.get())
                            : null;
            String pickedId = editable ? look.namedVariant().orElse(null) : null;
            if (missing == null) {
                this.blocked = null;
            } else {
                pickedId = reached.id();
            }
            int place = variants.indexOf(variant);
            for (int i = 0; i < named.size(); i++) {
                if (named.get(i).id().equals(pickedId)) {
                    place = variants.size() + i;
                }
            }
            int count = variants.size() + named.size();
            // A single entry cycles too while the row shows none of them, such as a variant that a
            // data reload took away.
            boolean cycles = count > 1 || place < 0;
            EntityType<?> base = this.model.candidate().getBaseDino();
            Component name =
                    pickedId == null
                            ? VariantNames.of(base, variant)
                            : VariantPicks.namedVariantName(base, pickedId);
            return new Variant(
                    new Caption(Component.translatable(KEY + "variant"), cycled(name, cycles)),
                    new VariantLayer(variant, "variant"),
                    editable && cycles,
                    (place + 1) % count,
                    missing);
        }

        /** Returns the Pigment row: the picked condition, else "None". */
        private Pigment pigmentRow(Phenotype look) {
            PigmentCondition picked = look.pigment().orElse(null);
            Component locked = PigmentPicks.locked(this.model, picked);
            Component name = PigmentPicks.name(picked);
            Component cycled = cycled(name, locked == null);
            // The cycle marks would leave a long name two letters.
            boolean fits = this.width.applyAsInt(cycled.getString()) <= PIGMENT_TAG_ROOM;
            return new Pigment(
                    new Caption(PigmentPicks.ROW, fits ? cycled : name),
                    VariantLayer.ownSet("pigment"),
                    PigmentPicks.next(this.model, picked),
                    locked);
        }

        private void addAlert(List<Line> lines, DinoData genome) {
            var missing =
                    EditRules.firstUnhatched(
                            genome, this.model.sources().base(), this.model.sources().drive());
            if (missing.isEmpty() && genome.genderChoice() != GenderChoice.RANDOM) {
                return;
            }
            Component text =
                    missing.isPresent()
                            ? Component.translatable(
                                    KEY + "hatch",
                                    VariantNames.toHatch(
                                            genome.getBaseDino(), missing.orElseThrow()))
                            : Component.translatable(KEY + "choose_gender");
            lines.add(new Alert(new Caption(text, Component.empty())));
        }

        /** The variant of a Base or detail row, with the cycle mark when it has a next. */
        private Component tag(VariantLayer key) {
            return cycled(variantName(key), nextLayer(this.model, key) != null);
        }

        private Component variantName(VariantLayer key) {
            return VariantNames.of(this.model.candidate().getBaseDino(), key.variant());
        }

        private static Component cycled(Component name, boolean cycles) {
            return cycles ? Component.translatable(KEY + "cycle", name) : name;
        }

        private static Line heading(String id) {
            return new Heading(new Caption(Component.translatable(KEY + id), Component.empty()));
        }

        private Line fixed(String layer, Map<String, String> fixed, String variant) {
            var key = new VariantLayer(fixed.getOrDefault(layer, variant), layer);
            return new Fixed(
                    new Caption(label(layer), tag(key)),
                    key,
                    this.layerPicks && nextLayer(this.model, key) != null);
        }

        /**
         * Adds the rows of the belly and the patterns: the layers that are on, from the bottom to
         * the top, then each pattern that is off. The Belly row stands for every belly, so one that
         * is off has no row. With none on, the row comes before the layers that are on.
         */
        private void addPatterns(List<Line> lines) {
            List<VariantLayer> order = order(this.model);
            VariantLayer worn = bellyOf(order, this.model);
            if (worn == null && !bellies(this.model).isEmpty()) {
                Component none = Component.translatable(KEY + "pigment.none");
                lines.add(belly(VariantLayer.ownSet("none"), none, -1));
            }
            this.firstMoving = lines.size();
            this.count = order.size();
            var keys = new LinkedHashSet<>(order);
            for (VariantLayer key : available(this.model)) {
                if (!BASE.equals(key.layer())
                        && !LookRows.isBelly(this.model.sources().base(), key)) {
                    keys.add(key);
                }
            }
            for (VariantLayer key : keys) {
                int place = order.indexOf(key);
                if (key.equals(worn)) {
                    lines.add(belly(key, variantName(key), place));
                    continue;
                }
                lines.add(
                        new Pattern(
                                new Caption(label(key.layer()), variantName(key)),
                                key,
                                this.layerPicks,
                                place,
                                new ExactSpring(ExactSpring.MARKER, 0)));
            }
        }

        private Belly belly(VariantLayer key, Component tag, int place) {
            boolean cycles = !withNextBelly(this.model).equals(order(this.model));
            return new Belly(
                    new Caption(label(BELLY), cycled(tag, cycles)),
                    key,
                    this.layerPicks,
                    place,
                    new ExactSpring(ExactSpring.MARKER, 0));
        }

        /**
         * Adds a row for each detail layer that the shown animal draws. The horns and the crest of
         * a Parasaurolophus have lists of their own.
         */
        private void addDetails(
                List<Line> lines, DinoData genome, Map<String, String> fixed, String variant) {
            Gender sex = genome.genderChoice() == GenderChoice.MALE ? Gender.MALE : Gender.FEMALE;
            boolean first = true;
            for (String name : this.model.sources().base().detailNames(variant, sex)) {
                if (name.startsWith("horn") || CrestLook.isRow(name)) {
                    continue;
                }
                if (first) {
                    lines.add(heading("details"));
                    first = false;
                }
                lines.add(fixed(name, fixed, variant));
            }
        }

        @Override
        protected @Nullable Line keyboardRow() {
            return this.cursor >= 0 && this.cursor < rows().size() ? rows().get(this.cursor) : null;
        }

        /** Keep the focused layer and its current screen position across the immediate reorder. */
        private void follow(List<Line> lines) {
            List<Line> before = rows();
            Line focused = keyboardRow();
            for (int i = 0; i < lines.size(); i++) {
                if (!(lines.get(i) instanceof Action next)) {
                    continue;
                }
                for (int j = 0; j < before.size(); j++) {
                    if (before.get(j) instanceof Action prior
                            && next.getClass() == prior.getClass()
                            && (next instanceof Belly || next.key().equals(prior.key()))) {
                        if (prior == focused) {
                            this.cursor = i;
                        }
                        if (prior instanceof Moving from
                                && next instanceof Moving to
                                && from.place() >= 0
                                && to.place() >= 0) {
                            to.slide().snap(from.slide().value() + (j - i) * PITCH);
                            to.slide().set(0);
                        }
                        break;
                    }
                }
            }
            setRows(lines);
            this.cursor = Math.min(this.cursor, lines.size() - 1);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            this.onGrip = event.x() < getX() + 7;
            this.heldY = event.y();
            super.onClick(event, doubleClick);
        }

        @Override
        protected void clickRow(Line line) {
            this.cursor = rows().indexOf(line);
            describe();
            if (this.onGrip
                    && line instanceof Moving moving
                    && moving.place() >= 0
                    && moving.enabled()) {
                this.held = moving.key();
                this.gripY = this.heldY - getY() - scroll().rowTop(this.cursor);
                return;
            }
            activate(line);
        }

        private void activate(Line line) {
            if (!(line instanceof Action action) || !action.enabled()) {
                return;
            }
            DinoData next;
            if (action instanceof Variant row) {
                next = row.pick(this.model, this.stored.get());
                this.blocked = Variant.namedAt(this.model, row.next());
            } else {
                next = action.change(this.model);
            }
            this.change.accept(next);
            if (action instanceof Variant) {
                // To or from a blocked entry the genome stays, so no new model shows the row again.
                show(this.model, this.width, this.dim);
            }
        }

        @Override
        protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
            if (this.held == null) {
                super.onDrag(event, dragX, dragY);
                return;
            }
            this.heldY = event.y();
            int row = scroll().rowAt(Math.clamp(this.heldY - getY(), 0.0, HEIGHT - 1.0));
            if (row >= 0 && this.count > 0) {
                int place = Math.clamp(row - this.firstMoving, 0, this.count - 1);
                if (this.cursor != this.firstMoving + place) {
                    this.change.accept(move(this.model, this.held, place));
                    scroll().reveal(this.firstMoving + place);
                }
            }
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            super.onRelease(event);
            this.held = null;
            this.release.run();
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!isActive() || rows().isEmpty()) {
                return false;
            }
            Line line = rows().get(this.cursor);
            if (event.isSelection()) {
                activate(line);
                this.release.run();
                return true;
            }
            if (event.isCycleFocus()) {
                return focusNext(event.hasShiftDown() ? -1 : 1);
            }
            if (!(event.isUp() || event.isDown())) {
                return false;
            }
            int delta = event.isDown() ? 1 : -1;
            if (!event.hasShiftDown()) {
                return focusNext(delta);
            }
            if (!(line instanceof Moving moving) || !moving.enabled() || moving.place() < 0) {
                return true;
            }
            int destination = moving.place() + delta;
            if (destination >= 0 && destination < this.count) {
                this.change.accept(move(this.model, moving.key(), destination));
                this.release.run();
                scroll().reveal(this.cursor);
                describe();
            }
            return true;
        }

        private boolean focusNext(int direction) {
            for (int i = this.cursor + direction; i >= 0 && i < rows().size(); i += direction) {
                Line line = rows().get(i);
                if (line instanceof Action) {
                    this.cursor = i;
                    scroll().reveal(i);
                    describe();
                    return true;
                }
            }
            return false;
        }

        private void describe() {
            Line line = rows().get(this.cursor);
            if (line instanceof Moving moving && moving.place() >= 0) {
                setMessage(
                        Component.translatable(
                                KEY + "place", line.name(), moving.place() + 1, this.count));
            } else {
                Component text =
                        Component.translatable(KEY + "row", line.name(), line.caption().tag);
                Component locked = line.locked();
                setMessage(locked != null ? CommonComponents.joinForNarration(text, locked) : text);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }

        @Override
        protected void extractRow(GuiGraphicsExtractor graphics, Font font, Line line) {
            if (line instanceof Moving moving && moving.place() >= 0) {
                moving.slide().step(stepSeconds());
                if (moving.key().equals(this.held)) {
                    graphics.blitSprite(
                            RenderPipelines.GUI_TEXTURED,
                            SequencerSprites.EDIT_CENTRE_FILL,
                            0,
                            PITCH - 1,
                            87,
                            1,
                            SequencerWidgetLooks.HIGHLIGHT);
                    return;
                }
                graphics.pose().translate(0, (float) moving.slide().value());
            }
            if (line == hovered() || (showsKeyboardFocus() && line == keyboardRow())) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED, SequencerSprites.ROW_HOVER, 0, 0, 87, PITCH);
            }
            drawLine(graphics, font, line);
        }

        @Override
        protected void extractWidgetRenderState(
                GuiGraphicsExtractor graphics, int x, int y, float tick) {
            super.extractWidgetRenderState(graphics, x, y, tick);
            if (this.held != null && this.cursor < rows().size()) {
                int top = Math.clamp((int) (this.heldY - this.gripY), getY(), getBottom() - PITCH);
                graphics.pose().pushMatrix();
                graphics.pose().translate(getX() + 3, top);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SHADOW, 2, 2, 90, PITCH);
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.EDIT_CHIP_BUTTON,
                        0,
                        0,
                        90,
                        PITCH);
                drawLine(
                        graphics,
                        net.minecraft.client.Minecraft.getInstance().font,
                        rows().get(this.cursor));
                graphics.pose().popMatrix();
            }
        }

        private void drawLine(GuiGraphicsExtractor graphics, Font font, Line line) {
            int textX = 2;
            int colour = this.dim;
            if (line instanceof Alert) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.CHIP_FRAME,
                        0,
                        0,
                        87,
                        PITCH,
                        SequencerWidgetLooks.CHIP_PLATE);
                colour = SequencerWidgetLooks.NEXT_COLOUR;
            } else if (line instanceof Action action) {
                colour = action.greyed() ? this.dim : -1;
                textX = drawMarks(graphics, action, colour);
                Component tag = action.caption().shownTag;
                graphics.text(
                        font,
                        tag,
                        87 - font.width(tag),
                        1,
                        action.greyed() ? this.dim : SequencerWidgetLooks.HIGHLIGHT,
                        true);
            }
            graphics.text(font, line.caption().shown, textX, 1, colour, true);
        }

        private int drawMarks(GuiGraphicsExtractor graphics, Action line, int colour) {
            boolean placed = line instanceof Moving moving && moving.place() >= 0;
            if (line instanceof Pigment || (line instanceof Belly && !placed)) {
                // The dot names a variant, and a condition or no belly is of none.
                return 7;
            }
            if (placed) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GRIP, 0, 2, 3, 5, this.dim);
            }
            String first = this.model.sources().base().variants().getFirst();
            int dot = line.key().variant().equals(first) ? FIRST_VARIANT : SECOND_VARIANT;
            int tint = line.greyed() ? this.dim : dot;
            if (line instanceof Pattern) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED, placed ? ON : OFF, 4, 1, 6, 6, colour);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, DOT, 46, 3, 4, 4, tint);
                return 11;
            }
            int textX = placed ? 11 : 7;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, DOT, textX - 5, 2, 4, 4, tint);
            return textX;
        }
    }
}
