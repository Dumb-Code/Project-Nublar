package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.CommonClientClass;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/** The horn and special lists and the left-column Phenotype editor (D811). Client thread. */
final class ChoiceList extends SelectableRows<ChoiceList.Line> {
    private static final String KEY = GeneGrid.KEY;
    private static final String BASE = BaseSpecies.BASE_LAYER;
    private static final String BELLY = "belly";
    private static final Identifier ON = Constants.modLoc("sequencer/edit/tick_box_on");
    private static final Identifier OFF = Constants.modLoc("sequencer/edit/tick_box_off");
    private static final Component NO_SLOT = Component.translatable(KEY + "full");
    private final Consumer<DinoData> change;
    private EditModel model;
    private LookChoice choice;

    ChoiceList(Consumer<DinoData> change) {
        super(Component.translatable(KEY + "choices"), () -> {});
        this.change = change;
        setLayout(new Layout(101, 80, 1, 93));
        this.visible = false;
    }

    /** The production lists stay empty until F2.2 and F2.7 publish their choices (decision 12). */
    static List<String> entries(LookChoice choice, EditModel model) {
        return switch (choice) {
            case PHENOTYPE -> model.sources().base().variants();
            case HORN_SET, HORN_COLOUR, SPECIAL_GENE -> List.of();
        };
    }

    static boolean hasEntries(LookChoice choice, EditModel model) {
        return !entries(choice, model).isEmpty()
                && (choice != LookChoice.PHENOTYPE
                        || !model.sources().base().colourLayers().isEmpty()
                        || !model.sources()
                                .base()
                                .variants()
                                .equals(List.of(VariantLayer.OWN_SET)));
    }

    void show(EditModel model, LookChoice choice, List<String> entries, Font font) {
        this.model = model;
        this.choice = choice;
        LookChoices look = model.candidate().lookChoices();
        List<Line> lines = new ArrayList<>();
        for (String id : entries) {
            boolean picked =
                    switch (choice) {
                        case HORN_SET -> look.hornSet().filter(id::equals).isPresent();
                        case HORN_COLOUR -> look.hornColour().filter(id::equals).isPresent();
                        case SPECIAL_GENE -> look.specialGenes().contains(id);
                        case PHENOTYPE ->
                                throw new IllegalArgumentException("Use the Phenotype editor");
                    };
            Line line =
                    new Line(Kind.CHOICE, VariantLayer.ownSet(id), label(id), Component.empty());
            line.checked = picked;
            line.enabled = !pick(model, choice, id).equals(model.candidate());
            line.fit(font::width);
            lines.add(line);
        }
        showRows(lines);
    }

    @Override
    protected void clickRow(Line line) {
        select(line);
        if (line.enabled) {
            this.change.accept(pick(this.model, this.choice, line.key.layer()));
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
    protected void extractRow(GuiGraphicsExtractor graphics, Font font, Line line) {
        if (isLit(line)) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED, SequencerSprites.ROW_HOVER, 0, 0, 93, 15);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, line.checked ? ON : OFF, 2, 5, 6, 6);
        graphics.text(
                font,
                line.shown,
                11,
                4,
                line.enabled ? -1 : SequencerWidgetLooks.NEXT_COLOUR,
                true);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(
                NarratedElementType.TITLE, selected() == null ? getMessage() : selected().name());
    }

    static DinoData pick(EditModel model, LookChoice choice, String id) {
        DinoData genome = model.candidate();
        if (!model.isLookOpen(choice)
                || !EditRules.canEdit(model.baseDnaPercent(), model.sources().gates())) {
            return genome;
        }
        LookChoices old = genome.lookChoices();
        Optional<String> set = old.hornSet();
        Optional<String> colour = old.hornColour();
        List<String> specials = new ArrayList<>(old.specialGenes());
        switch (choice) {
            case PHENOTYPE -> {
                if (!model.sources().base().hasVariant(id)) {
                    return genome;
                }
                Optional<String> variant = id.isEmpty() ? Optional.empty() : Optional.of(id);
                return phenotype(
                        genome, new Phenotype(variant, Optional.empty(), Optional.empty()));
            }
            case HORN_SET -> set = togglePick(set, id);
            case HORN_COLOUR -> colour = togglePick(colour, id);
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
        DinoData next =
                genome.withLookChoices(new LookChoices(old.phenotype(), set, colour, specials));
        return next.editCount() > genome.editCount() && model.editSlotsFree() == 0 ? genome : next;
    }

    private static Optional<String> togglePick(Optional<String> current, String id) {
        return current.filter(id::equals).isPresent() ? Optional.empty() : Optional.of(id);
    }

    static DinoData phenotype(DinoData genome, Phenotype next) {
        LookChoices old = genome.lookChoices();
        return genome.withLookChoices(
                new LookChoices(next, old.hornSet(), old.hornColour(), old.specialGenes()));
    }

    static boolean layersOpen(EditModel model) {
        DinoData genome = model.candidate();
        return model.isLookOpen(LookChoice.PHENOTYPE)
                && genome.genderChoice() != GenderChoice.RANDOM
                && EditRules.firstUnhatched(genome, model.sources().base(), model.sources().drive())
                        .isEmpty();
    }

    private static List<VariantLayer> available(EditModel model) {
        BaseSpecies species = model.sources().base();
        GenderChoice gender = model.candidate().genderChoice();
        var keys = new LinkedHashSet<VariantLayer>();
        for (String variant : species.variants()) {
            for (BaseSpecies.ColourLayer layer : species.colourLayers()) {
                VariantLayer key = layer.key();
                if (variant.equals(key.variant())
                        && !BASE.equals(key.layer())
                        && species.isColourLayer(key, gender)) {
                    keys.add(key);
                }
            }
        }
        return List.copyOf(keys);
    }

    /** Belly starts below the patterns. An explicit order contains only the switched-on rows. */
    static List<VariantLayer> order(EditModel model) {
        Phenotype look = model.candidate().lookChoices().phenotype();
        if (look.layers().isPresent()) {
            return look.layers().orElseThrow().order();
        }
        List<VariantLayer> result = new ArrayList<>();
        for (VariantLayer key : available(model)) {
            if (key.variant().equals(look.modelVariant())) {
                if (BELLY.equals(key.layer())) {
                    result.addFirst(key);
                } else {
                    result.add(key);
                }
            }
        }
        return List.copyOf(result);
    }

    private static DinoData withOrder(EditModel model, List<VariantLayer> order) {
        DinoData genome = model.candidate();
        Phenotype old = genome.lookChoices().phenotype();
        Map<String, String> fixed = old.layers().map(LayerPicks::fixedLayers).orElse(Map.of());
        return withLayers(genome, new LayerPicks(fixed, order));
    }

    private static DinoData withLayers(DinoData genome, LayerPicks layers) {
        Phenotype old = genome.lookChoices().phenotype();
        return phenotype(
                genome, new Phenotype(old.variant(), old.namedVariant(), Optional.of(layers)));
    }

    static DinoData toggle(EditModel model, VariantLayer key) {
        if (!layersOpen(model) || !available(model).contains(key) || BELLY.equals(key.layer())) {
            return model.candidate();
        }
        List<VariantLayer> next = new ArrayList<>(order(model));
        if (!next.remove(key)) {
            if (next.size() == LayerPicks.MAX_ORDER) {
                return model.candidate();
            }
            next.add(key);
        }
        return withOrder(model, next);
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

    private static DinoData cycleLayer(EditModel model, VariantLayer key) {
        DinoData genome = model.candidate();
        List<String> variants = model.sources().base().variants();
        boolean belly = BELLY.equals(key.layer());
        int start = variants.indexOf(key.variant());
        for (int i = 1; i < variants.size(); i++) {
            String id = variants.get((start + i) % variants.size());
            if (belly) {
                VariantLayer replacement = new VariantLayer(id, BELLY);
                if (!model.sources().base().isColourLayer(replacement, genome.genderChoice())) {
                    continue;
                }
                List<VariantLayer> next = new ArrayList<>(order(model));
                next.set(next.indexOf(key), replacement);
                return withOrder(model, next);
            }
            Phenotype look = genome.lookChoices().phenotype();
            Map<String, String> fixed =
                    new HashMap<>(look.layers().map(LayerPicks::fixedLayers).orElse(Map.of()));
            fixed.put(key.layer(), id);
            return withLayers(genome, new LayerPicks(fixed, order(model)));
        }
        return genome;
    }

    private static Component label(String id) {
        if (id.isEmpty()) {
            return Component.translatable(KEY + "own");
        }
        return Component.translatableWithFallback(
                KEY + "id." + id,
                Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' '));
    }

    private enum Kind {
        CHOICE,
        VARIANT,
        HEADER,
        FIXED,
        BELLY,
        PATTERN,
        ALERT
    }

    static final class Line implements ScrollingRows.Row {
        private final Kind kind;
        private final VariantLayer key;
        private final Component name;
        private final Component tag;
        private final ExactSpring slide = new ExactSpring(ExactSpring.MARKER, 0);
        private Component shown;
        private Component shownTag;
        private @Nullable Component cut;
        private boolean checked;
        private boolean enabled;
        private int place = -1;

        private Line(Kind kind, VariantLayer key, Component name, Component tag) {
            this.kind = kind;
            this.key = key;
            this.name = name;
            this.tag = tag;
        }

        @Override
        public Component name() {
            return this.name;
        }

        @Override
        public @Nullable Component cutText() {
            return this.enabled || this.kind != Kind.CHOICE ? this.cut : NO_SLOT;
        }

        @Override
        public void fit(ToIntFunction<String> width) {
            String nameText = this.name.getString();
            String tagText = this.tag.getString();
            String shortTag = TextFit.fit(tagText, 38, width);
            int tagWidth = width.applyAsInt(shortTag);
            int room =
                    switch (this.kind) {
                        case PATTERN -> 34;
                        case BELLY -> 74 - tagWidth;
                        case VARIANT, FIXED -> 78 - tagWidth;
                        case CHOICE -> 80;
                        case ALERT, HEADER -> 84;
                    };
            String shortened = TextFit.fit(nameText, room, width);
            this.shown = Component.literal(shortened);
            this.shownTag = Component.literal(shortTag);
            this.cut =
                    !shortened.equals(nameText) || !shortTag.equals(tagText)
                            ? Component.translatable(KEY + "row", this.name, this.tag)
                            : null;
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
        private EditModel model;
        private int dim;
        private int cursor;
        private int firstMoving;
        private int count;
        private @Nullable VariantLayer held;
        private double heldY;
        private double gripY;
        private boolean onGrip;
        private boolean layerPicks;

        Layers(Consumer<DinoData> change, Runnable release) {
            super(
                    new Layout(94, HEIGHT, 1, 87),
                    new ListScroll(HEIGHT, PITCH, 0),
                    Component.translatable(KEY + "phenotype"));
            this.change = change;
            this.release = release;
            this.visible = false;
        }

        void close() {
            endDrag();
            this.held = null;
            this.visible = false;
            this.cursor = 0;
            scroll().reset();
            setRows(List.of());
        }

        void show(
                EditModel model,
                ToIntFunction<String> width,
                int dim,
                List<SpeciesData.Variant> variants) {
            this.model = model;
            this.dim = dim;
            this.layerPicks = layersOpen(model);
            DinoData genome = model.candidate();
            Phenotype look = genome.lookChoices().phenotype();
            boolean editable = model.isLookOpen(LookChoice.PHENOTYPE);
            String variant =
                    editable
                            ? look.modelVariant()
                            : EditRules.biomeVariant(
                                            variants,
                                            model.sources()
                                                    .drive()
                                                    .biomeShare(genome.getBaseDino()))
                                    .orElse(VariantLayer.OWN_SET);
            List<Line> lines = new ArrayList<>();
            var header =
                    new Line(
                            Kind.VARIANT,
                            new VariantLayer(variant, "variant"),
                            Component.translatable(KEY + "variant"),
                            tag(look.namedVariant().orElse(variant)));
            header.enabled = editable && model.sources().base().variants().size() > 1;
            lines.add(header);
            if (editable) {
                addAlert(lines, genome);
            }
            lines.add(heading("layers"));
            Map<String, String> fixed = look.layers().map(LayerPicks::fixedLayers).orElse(Map.of());
            lines.add(fixed(BASE, fixed, variant));
            this.firstMoving = lines.size();
            addPatterns(lines);
            addDetails(lines, genome, fixed, variant);
            follow(lines);
            fitRows(width);
            describe();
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
                                    missing.orElseThrow().isEmpty()
                                            ? genome.getBaseDino().getDescription()
                                            : label(missing.orElseThrow()))
                            : Component.translatable(KEY + "choose_gender");
            lines.add(new Line(Kind.ALERT, VariantLayer.ownSet("alert"), text, Component.empty()));
        }

        private Component tag(String variant) {
            Component name = label(variant);
            return this.model.sources().base().variants().size() > 1
                    ? Component.translatable(KEY + "cycle", name)
                    : name;
        }

        private static Line heading(String id) {
            return new Line(
                    Kind.HEADER,
                    VariantLayer.ownSet(id),
                    Component.translatable(KEY + id),
                    Component.empty());
        }

        private Line fixed(String layer, Map<String, String> fixed, String variant) {
            String id = fixed.getOrDefault(layer, variant);
            Line line = new Line(Kind.FIXED, new VariantLayer(id, layer), label(layer), tag(id));
            line.enabled = this.layerPicks && this.model.sources().base().variants().size() > 1;
            return line;
        }

        private void addPatterns(List<Line> lines) {
            List<VariantLayer> order = order(this.model);
            this.count = order.size();
            var keys = new LinkedHashSet<>(order);
            for (VariantLayer key : available(this.model)) {
                if (!BELLY.equals(key.layer())) {
                    keys.add(key);
                }
            }
            for (VariantLayer key : keys) {
                boolean belly = BELLY.equals(key.layer());
                Line line =
                        new Line(
                                belly ? Kind.BELLY : Kind.PATTERN,
                                key,
                                label(key.layer()),
                                belly ? tag(key.variant()) : label(key.variant()));
                line.place = order.indexOf(key);
                line.checked = line.place >= 0;
                line.enabled = this.layerPicks;
                lines.add(line);
            }
        }

        private void addDetails(
                List<Line> lines, DinoData genome, Map<String, String> fixed, String variant) {
            boolean male = genome.genderChoice() == GenderChoice.MALE;
            boolean first = true;
            for (DinoLayer layer : CommonClientClass.getDinoLayers(genome.getBaseDino(), male)) {
                String name = layer.getLayerName();
                if (layer.getBasicLayer() != -1 || name.startsWith("horn")) {
                    continue;
                }
                if (first) {
                    lines.add(heading("details"));
                    first = false;
                }
                lines.add(fixed(name, fixed, variant));
            }
        }

        /** Keep the focused layer and its current screen position across the immediate reorder. */
        private void follow(List<Line> lines) {
            List<Line> before = rows();
            Line focused = this.cursor < before.size() ? before.get(this.cursor) : null;
            for (int i = 0; i < lines.size(); i++) {
                Line next = lines.get(i);
                for (int j = 0; j < before.size(); j++) {
                    Line prior = before.get(j);
                    if (next.kind == prior.kind && next.key.equals(prior.key)) {
                        if (prior == focused) {
                            this.cursor = i;
                        }
                        if (prior.place >= 0 && next.place >= 0) {
                            next.slide.snap(prior.slide.value() + (j - i) * PITCH);
                            next.slide.set(0);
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
            if (this.onGrip && line.place >= 0 && line.enabled) {
                this.held = line.key;
                this.gripY = this.heldY - getY() - scroll().rowTop(this.cursor);
                return;
            }
            activate(line);
        }

        private void activate(Line line) {
            if (!line.enabled) {
                return;
            }
            switch (line.kind) {
                case VARIANT -> {
                    List<String> variants = this.model.sources().base().variants();
                    int next = (variants.indexOf(line.key.variant()) + 1) % variants.size();
                    this.change.accept(pick(this.model, LookChoice.PHENOTYPE, variants.get(next)));
                }
                case FIXED, BELLY -> this.change.accept(cycleLayer(this.model, line.key));
                case PATTERN -> this.change.accept(toggle(this.model, line.key));
                case HEADER, ALERT, CHOICE -> {
                    // No action on a heading.
                }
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
            int destination = line.place + delta;
            if (line.enabled && line.place >= 0 && destination >= 0 && destination < this.count) {
                this.change.accept(move(this.model, line.key, destination));
                this.release.run();
                scroll().reveal(this.cursor);
                describe();
            }
            return true;
        }

        private boolean focusNext(int direction) {
            for (int i = this.cursor + direction; i >= 0 && i < rows().size(); i += direction) {
                Line line = rows().get(i);
                if (line.kind != Kind.HEADER && line.kind != Kind.ALERT) {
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
            setMessage(
                    line.place < 0
                            ? Component.translatable(KEY + "row", line.name, line.tag)
                            : Component.translatable(
                                    KEY + "place", line.name, line.place + 1, this.count));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }

        @Override
        protected void extractRow(GuiGraphicsExtractor graphics, Font font, Line line) {
            line.slide.step(stepSeconds());
            if (line.key.equals(this.held) && line.place >= 0) {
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
            graphics.pose().translate(0, (float) line.slide.value());
            if (line == hovered() || (showsKeyboardFocus() && line == rows().get(this.cursor))) {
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
            int textX = 7;
            int colour = line.enabled ? -1 : this.dim;
            if (line.kind == Kind.HEADER) {
                textX = 2;
            } else if (line.kind == Kind.ALERT) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.CHIP_FRAME,
                        0,
                        0,
                        87,
                        PITCH,
                        SequencerWidgetLooks.CHIP_PLATE);
                colour = SequencerWidgetLooks.NEXT_COLOUR;
                textX = 2;
            } else {
                if (line.place >= 0) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GRIP, 0, 2, 3, 5, this.dim);
                    textX = 11;
                }
                int dot =
                        line.key.variant().equals(this.model.sources().base().variants().getFirst())
                                ? FIRST_VARIANT
                                : SECOND_VARIANT;
                if (line.kind == Kind.PATTERN) {
                    graphics.blitSprite(
                            RenderPipelines.GUI_TEXTURED,
                            line.checked ? ON : OFF,
                            4,
                            1,
                            6,
                            6,
                            colour);
                    textX = 11;
                    graphics.blitSprite(
                            RenderPipelines.GUI_TEXTURED,
                            DOT,
                            46,
                            3,
                            4,
                            4,
                            line.enabled ? dot : this.dim);
                } else {
                    graphics.blitSprite(
                            RenderPipelines.GUI_TEXTURED,
                            DOT,
                            textX - 5,
                            2,
                            4,
                            4,
                            line.enabled ? dot : this.dim);
                }
                graphics.text(
                        font,
                        line.shownTag,
                        87 - font.width(line.shownTag),
                        1,
                        line.enabled ? SequencerWidgetLooks.HIGHLIGHT : this.dim,
                        true);
            }
            graphics.text(font, line.shown, textX, 1, colour, true);
        }
    }
}
