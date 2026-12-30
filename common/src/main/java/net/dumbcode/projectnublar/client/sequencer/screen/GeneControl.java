package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.sequencer.screen.GeneGridLayout.Bar;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.CentredSlider;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.CycleChip;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The picked gene's panel and the controls it owns. The page sends only on release. Client thread.
 */
final class GeneControl {
    private static final String KEY = GeneGrid.KEY;
    private static final Identifier VALUE = Constants.modLoc("sequencer/edit/value_box");
    private static final Identifier DRAGGING =
            Constants.modLoc("sequencer/edit/value_box_dragging");
    private static final Identifier EMPTY = Constants.modLoc("sequencer/edit/edit_pip");
    private static final Identifier USED = Constants.modLoc("sequencer/edit/edit_pip_filled");
    private static final Component EDITS = Component.translatable(KEY + "edits");
    private static final Component FROM = Component.translatable(KEY + "from");
    private static final Component NO_SLOT = Component.translatable(KEY + "full");

    /** The button that makes an unsure Male or Female sure (D906). */
    static final Component MAKE_SURE = Component.translatable(KEY + "make_sure");

    private static final List<GenderChoice> CYCLE =
            List.of(GenderChoice.MALE, GenderChoice.FEMALE, GenderChoice.RANDOM);
    private static final int CHIP_ROOM = 74;
    static final int PANEL_HEIGHT = 70;

    /** The rows of the sex panel under its chip, from the top of the panel. */
    static final int SEX_LINE_TOP = 36;

    static final int SEX_LOCK_TOP = 46;

    /** The button takes the row of the lock reason: they never show together. */
    static final int MAKE_SURE_TOP = 45;

    static final int MAKE_SURE_WIDTH = 99;

    private static final int SEX_LINE_WIDTH = 89;
    private static final int NUMBER_LOCK_TOP = 58;
    private static final int PIP_STEP = 7;
    private static final int PIPS_IN_VIEW = 5;
    private static final int PIP_RIGHT = 96;

    /** The insets of the title and the close mark in {@link RaisedPanel}. */
    private static final int TITLE_LEFT = 5;

    private static final int CLOSE_RIGHT = 11;

    private final EditPage page;
    private final RaisedPanel panel;
    private final Font font;
    private final ContrastLevel contrast;
    private final CentredSlider slider;
    private final CycleChip gender;
    private final CycleChip makeSure;
    private final TextButton reset;
    private final TextButton resetGender;
    private final TextButton back;
    private final ChoiceList choices;
    private final ChoiceList.Layers layers;
    private final Identifier chip;
    private final Identifier valueBox;
    private final Identifier emptyPip;
    private final ScreenRectangle box;
    private final Strip pips = new Strip(EDITS);
    private final Donors donors = new Donors();
    private final FittedText edits;
    private final FittedText from;
    private @Nullable Bar picked;
    private EditModel model;
    private boolean pressed;
    private boolean pending;
    private boolean dragging;
    private boolean shown;
    private int slide;
    private Header header = new Header(FittedText.EMPTY);
    private FittedText hint = FittedText.EMPTY;
    private Component value = Component.empty();
    private Component usage = Component.empty();
    private @Nullable FittedText lock;
    private @Nullable Component genderTooltip;
    private boolean canMakeSure;

    /** True while the sex panel keeps the row of the lock reason and the "Make sure" button. */
    private boolean sexRow;

    GeneControl(
            EditPage page, SequencerScreen screen, ScreenRectangle box, ContrastLevel contrast) {
        this.page = page;
        this.box = box;
        this.font = screen.getFont();
        this.contrast = contrast;
        this.panel = new RaisedPanel(SequencerWidgetLooks.raisedPanel(contrast));
        this.chip = contrast.sprite(SequencerSprites.EDIT_CHIP_BUTTON);
        this.valueBox = contrast.sprite(VALUE);
        this.emptyPip = contrast.sprite(EMPTY);
        this.edits = FittedText.of(EDITS, 26, this.font, false);
        this.from = FittedText.of(FROM, 25, this.font, false);
        this.slider =
                screen.addPageWidget(
                        new CentredSlider(
                                SequencerWidgetLooks.centredSlider(contrast),
                                Component.translatable(KEY + "adjust"),
                                this::adjust,
                                ignored -> release()));
        this.gender =
                screen.addPageWidget(
                        new CycleChip(
                                SequencerWidgetLooks.cycleChip(contrast),
                                genderEntries(),
                                this::chooseGender));
        this.makeSure =
                screen.addPageWidget(
                        new CycleChip(
                                SequencerWidgetLooks.cycleChip(contrast),
                                List.of(new CycleChip.Entry(MAKE_SURE, -1, null)),
                                ignored -> change(sure(this.model))));
        this.reset = screen.addPageWidget(button("reset", 37, () -> adjust(0)));
        this.resetGender =
                screen.addPageWidget(
                        button(
                                "reset_gene",
                                66,
                                () -> chooseGender(CYCLE.indexOf(GenderChoice.RANDOM))));
        this.back = screen.addPageWidget(button("back", 90, page::closeGene));
        this.choices = screen.addPageWidget(new ChoiceList(this::change));
        this.layers =
                screen.addPageWidget(
                        new ChoiceList.Layers(
                                this::change, this::release, page.candidate()::storedGenome));
        screen.addPageWidget(this.pips);
        screen.addPageWidget(this.donors);
        place(0);
        setShown(false);
    }

    /** Phenotype replaces the grid, independently of the right-hand panel's position. */
    void placePhenotype(ScreenRectangle backBox, ScreenRectangle listBox) {
        this.back.setPosition(backBox.left(), backBox.top());
        this.layers.setPosition(listBox.left(), listBox.top());
    }

    private TextButton button(String key, int width, Runnable press) {
        TextButton button = new TextButton(Component.translatable(KEY + key), 2, press);
        button.setWidth(width);
        button.fit(width - 4, this.font);
        return button;
    }

    private List<CycleChip.Entry> genderEntries() {
        List<CycleChip.Entry> entries = new ArrayList<>();
        for (GenderChoice choice : CYCLE) {
            Component name =
                    Component.translatable(RiskStrip.GENDER_KEY + choice.getSerializedName());
            Component text = Component.translatable(KEY + "cycle", name);
            entries.add(
                    new CycleChip.Entry(
                            FittedText.of(text, 65, this.font, false).shown(), -1, null));
        }
        return List.copyOf(entries);
    }

    private void place(int slide) {
        this.slide = slide;
        int x = this.box.left() + slide;
        int y = this.box.top();
        this.slider.setRectangle(100, CentredSlider.HEIGHT, x + 5, y + 46);
        this.gender.setRectangle(74, CycleChip.HEIGHT, x + 5, y + 18);
        this.reset.setPosition(x + 68, y + 30);
        this.makeSure.setRectangle(MAKE_SURE_WIDTH, CycleChip.HEIGHT, x + 5, y + MAKE_SURE_TOP);
        this.resetGender.setPosition(x + 5, y + resetGenderTop(this.sexRow));
        this.donors.setRectangle(CHIP_ROOM, 11, x + 31, y + 15);
        this.choices.setPosition(x + 4, y + 16);
        this.pips.setPosition(x + this.header.pipStart(), y + 2);
    }

    /**
     * Returns the top of the sex panel's Reset button from the top of the panel: below the row of
     * the lock reason and the "Make sure" button while it is in use, and always clear of the
     * panel's bottom edge.
     */
    static int resetGenderTop(boolean belowRow) {
        return belowRow ? 56 : 51;
    }

    static boolean filled(EditModel model, int pip) {
        return pip < model.editsUsed();
    }

    /**
     * Returns how far the slider of a number gene moves: 0 while it is locked, also for a gene that
     * the candidate's named variant sets (D800).
     */
    static int range(EditModel model, Genes.Gene gene) {
        if (!model.isGeneOpen(gene)
                || model.namedVariantGenes().containsKey(gene)
                || (model.editSlotsFree() == 0
                        && model.candidate().getAdvancedGenes().getOrDefault(gene, 0D) == 0)) {
            return 0;
        }
        return EditRules.sliderRangePercent(model.baseDnaPercent(), model.sources().gates());
    }

    static DinoData number(DinoData genome, Genes.Gene gene, int value) {
        // The genome API and the server treat zero as no override. Never create one on a pick.
        if (genome.getAdvancedGenes().getOrDefault(gene, 0D) == value) {
            return genome;
        }
        DinoData changed = genome.copy();
        changed.setGeneValue(gene, value);
        return changed;
    }

    static List<GenderChoice> genders(EditModel model) {
        boolean costsSlot =
                EditRules.canBeSure(
                        GenderChoice.MALE, model.baseDnaPercent(), model.sources().gates());
        return costsSlot && model.editSlotsFree() == 0 && !model.isGenderSure()
                ? List.of(GenderChoice.RANDOM)
                : CYCLE;
    }

    /**
     * Returns the genome with a clicked choice: Male or Female is sure when the drive allows it.
     * Another sex can have other layers, so the layer picks change with it ({@link #picksFor}). It
     * can have other swatch layers too, so a donor swatch colour with no place there goes while the
     * drive locks colours of the player's own ({@link EditRules#withoutLockedColours}).
     */
    static DinoData gender(EditModel model, GenderChoice choice) {
        DinoData genome = model.candidate();
        if (!genders(model).contains(choice) || choice == genome.genderChoice()) {
            return genome;
        }
        DinoData next = clicked(model, choice);
        Phenotype look = next.lookChoices().phenotype();
        LayerPicks picks = look.layers().orElse(null);
        if (picks != null) {
            next = ChoiceList.phenotype(next, look.withLayers(picksFor(model, picks, choice)));
        }
        return EditRules.withoutLockedColours(next, model.context());
    }

    /**
     * Returns the layer picks that an animal of the choice can have too. With a pattern that the
     * sex does not have, and with Random, all of them go. A detail colour that the sex does not
     * have goes alone.
     */
    private static @Nullable LayerPicks picksFor(
            EditModel model, LayerPicks picks, GenderChoice choice) {
        BaseSpecies species = model.sources().base();
        if (choice == GenderChoice.RANDOM
                || picks.order().stream()
                        .anyMatch(layer -> !species.isColourLayer(layer, choice))) {
            return null;
        }
        String worn = VariantPicks.shownVariant(model.candidate(), model.sources());
        Map<String, String> fixed = new HashMap<>(picks.fixedLayers());
        fixed.entrySet()
                .removeIf(pick -> {
                    var layer = new VariantLayer(pick.getValue(), pick.getKey());
                    return !BaseSpecies.BASE_LAYER.equals(pick.getKey())
                            && !species.isDetailPick(worn, layer, choice);
                });
        return new LayerPicks(fixed, picks.order());
    }

    /** Returns the genome with its own Male or Female made sure by the player's click (D906). */
    static DinoData sure(EditModel model) {
        return clicked(model, model.candidate().genderChoice());
    }

    /**
     * Returns true while a click can make the unsure pick sure: enough DNA and a free edit slot.
     */
    static boolean canMakeSure(EditModel model) {
        return !model.isGenderSure() && sure(model).genderSure();
    }

    private static DinoData clicked(EditModel model, GenderChoice choice) {
        EditModel.Sources sources = model.sources();
        return EditRules.withoutLostSure(
                model.candidate().withGenderChoice(choice, true), sources.drive(), sources.gates());
    }

    /** Returns what the pick gives: sure, the chance of a random sex, or empty for Random. */
    static Component genderHint(EditModel model) {
        if (model.isGenderSure()) {
            return Component.translatable(
                    KEY + "sure", model.sources().gates().genderSureThreshold());
        }
        return isRandom(model)
                ? Component.empty()
                : randomChance("chance", model.sources().gates());
    }

    /** Returns the {@link #genderHint} as the panel shows it: an unsure pick has a short text. */
    static Component sexLine(EditModel model) {
        return isRandom(model) || model.isGenderSure()
                ? genderHint(model)
                : unsureText(model.sources().gates());
    }

    /** Returns the short text of an unsure pick, "30% random", also for the Synthesis tab. */
    static Component unsureText(EditGates gates) {
        return randomChance("unsure", gates);
    }

    /**
     * Returns the {@link #genderHint}, with the lock reason on a line of its own when locked; null
     * when there is neither.
     */
    static @Nullable Component genderTooltip(EditModel model) {
        boolean locked = isGenderLocked(model);
        if (isRandom(model)) {
            return locked ? NO_SLOT : null;
        }
        Component hint = genderHint(model);
        return locked ? CommonComponents.joinLines(hint, NO_SLOT) : hint;
    }

    private static boolean isRandom(EditModel model) {
        return model.candidate().genderChoice() == GenderChoice.RANDOM;
    }

    private static Component randomChance(String key, EditGates gates) {
        return Component.translatable(
                KEY + key, (int) Math.round(100 * gates.genderRandomChance()));
    }

    private static boolean isGenderLocked(EditModel model) {
        return genders(model).size() == 1;
    }

    private void adjust(int percent) {
        Genes.Gene gene = this.picked == null ? null : this.picked.gene();
        // The named variant sets the gene (D800): its slider and its Reset change nothing.
        if (gene != null && !this.model.namedVariantGenes().containsKey(gene)) {
            change(number(this.page.candidate().startOf(this), gene, percent));
        }
    }

    private void chooseGender(int index) {
        change(gender(this.model, CYCLE.get(index)));
    }

    private void change(DinoData next) {
        if (this.model.candidate().equals(next)) {
            return;
        }
        this.pending = true;
        this.page.changeCandidate(this, next);
        this.page.followModel();
        if (!this.pressed) {
            // Keyboard activation completes one step, just as CentredSlider does.
            release();
        }
    }

    private void release() {
        if (!this.pending) {
            return;
        }
        this.pending = false;
        this.page.releaseControl(this);
        if (this.model.verdict() == EditVerdict.OK && !this.layers.visible) {
            this.page.showEvent(this.usage, SequencerSprites.MESSAGE_ACCENT);
        }
        this.page.followModel();
    }

    boolean isPanelOpen() {
        return this.panel.isOpen();
    }

    boolean isPhenotype() {
        return this.picked != null && this.picked.look() == LookChoice.PHENOTYPE;
    }

    void close() {
        this.panel.close();
        this.layers.close();
        this.picked = null;
        this.pressed = false;
        this.pending = false;
        this.dragging = false;
        setShown(false);
    }

    void open(Bar bar, EditModel model, double now) {
        this.picked = bar;
        this.pips.first = 0;
        this.donors.first = 0;
        if (bar.look() == null && bar.gene().kind() == GeneKind.COLOUR) {
            // Task 20 supplies its own colour window over the grid.
            return;
        }
        if (bar.look() != LookChoice.PHENOTYPE) {
            int height = bar.look() == null ? PANEL_HEIGHT : this.box.height();
            this.panel.place(
                    new ScreenRectangle(this.box.left(), this.box.top(), this.box.width(), height));
        }
        show(model, now);
        setShown(true);
    }

    void show(EditModel model, double now) {
        this.model = model;
        Bar bar = this.picked;
        if (bar == null) {
            return;
        }
        if (isPhenotype()) {
            this.layers.show(model, this.font::width, this.contrast.dimText());
            return;
        }
        if (bar.gene() != null && bar.gene().kind() == GeneKind.COLOUR) {
            return;
        }
        this.usage = GeneGrid.usage(model);
        this.header =
                fitHeader(
                        bar,
                        GeneGrid.name(bar, model),
                        this.box.width(),
                        model.editSlots(),
                        this.edits.width(),
                        this.font);
        this.pips.setRectangle(
                this.header.pipCount() * PIP_STEP,
                10,
                this.box.left() + this.slide + this.header.pipStart(),
                this.box.top() + 2);
        this.pips.setMessage(this.usage);
        this.pips.limit(this.header.scrollLimit());
        this.panel.open(this.header.title().shown(), SequencerWidgetLooks.ISOLATED, now);
        this.lock = null;
        this.canMakeSure = false;
        this.sexRow = false;
        if (bar.look() != null) {
            this.choices.show(model, bar.look(), ChoiceList.entries(bar.look(), model), this.font);
        } else if (bar.gene().kind() == GeneKind.NUMBER) {
            showNumber(bar.gene());
        } else {
            this.gender.setIndex(CYCLE.indexOf(model.candidate().genderChoice()));
            if (isGenderLocked(model)) {
                this.lock = fitLock(NO_SLOT, this.box.width(), this.font);
            }
            this.hint = fitSexLine(model, this.font);
            this.genderTooltip = genderTooltip(model);
            this.canMakeSure = canMakeSure(model);
            // A sure pick keeps the row, so a second click on the button that went hits no Reset.
            this.sexRow = this.lock != null || this.canMakeSure || model.isGenderSure();
            // The row moves Reset.
            place(this.slide);
        }
    }

    private void showNumber(Genes.Gene gene) {
        int percent =
                (int) Math.round(this.model.candidate().getAdvancedGenes().getOrDefault(gene, 0D));
        int range = range(this.model, gene);
        this.slider.setRange(range);
        this.slider.setValue(percent);
        this.value = Component.literal((percent > 0 ? "+" : "") + percent + "%");
        this.slider.setMessage(
                Component.translatable(KEY + "row", this.header.title().full(), this.value));
        if (range == 0) {
            boolean noSlot =
                    this.model.isGeneOpen(gene)
                            && !this.model.namedVariantGenes().containsKey(gene);
            Component reason = noSlot ? NO_SLOT : GeneGrid.reason(this.picked, this.model);
            this.lock = fitLock(reason, this.box.width(), this.font);
        }
        this.donors.show(gene);
    }

    /** The horn lists give the title the whole row up to the close mark. */
    static Header fitHeader(
            Bar bar, Component name, int panelWidth, int slots, int editsWidth, Font font) {
        if (bar.look() == LookChoice.HORN_SET
                || bar.look() == LookChoice.HORN_COLOUR
                || bar.look() == LookChoice.YELLOW_TIPS) {
            int room = panelWidth - TITLE_LEFT - CLOSE_RIGHT;
            return new Header(FittedText.of(name, room, font, true));
        }
        int count = Math.min(slots, PIPS_IN_VIEW);
        int start = PIP_RIGHT - count * PIP_STEP;
        FittedText title = FittedText.of(name, start - editsWidth - 9, font, true);
        return new Header(title, start, count, slots - count, true);
    }

    /** The title row and the part of the edit strip that can take input. */
    record Header(
            FittedText title, int pipStart, int pipCount, int scrollLimit, boolean showsEdits) {
        private Header(FittedText title) {
            this(title, 0, 0, 0, false);
        }

        @Nullable
        Component tooltip(int x, Component usage) {
            if (x < TITLE_LEFT + 1 + this.title.width()) {
                return this.title.full();
            }
            return this.showsEdits ? usage : null;
        }
    }

    static FittedText fitSexLine(EditModel model, Font font) {
        return FittedText.of(sexLine(model), SEX_LINE_WIDTH, font, false);
    }

    static FittedText fitLock(Component reason, int panelWidth, Font font) {
        // The alert icon and its gap take 14 px. Keep the panel's 5 px right inset.
        return FittedText.of(reason, panelWidth - 14 - 5, font, false);
    }

    void setShown(boolean shown) {
        this.shown = shown;
        boolean panelShown = shown && this.panel.isOpen();
        Genes.Gene gene = this.picked == null ? null : this.picked.gene();
        boolean number = panelShown && gene != null && gene.kind() == GeneKind.NUMBER;
        this.slider.visible = number;
        this.reset.visible = number;
        this.donors.visible = number;
        this.pips.visible = panelShown && this.header.scrollLimit() > 0;
        this.gender.visible = panelShown && gene != null && gene.kind() == GeneKind.GENDER;
        this.gender.active = this.lock == null;
        this.makeSure.visible = this.gender.visible && this.canMakeSure;
        this.resetGender.visible = this.gender.visible;
        this.choices.visible = panelShown && this.picked.look() != null;
        this.layers.visible = shown && isPhenotype();
        this.back.visible = this.layers.visible;
    }

    boolean mouseClicked(MouseButtonEvent event, double now) {
        if (!this.shown || this.picked == null) {
            return false;
        }
        if (this.panel.isOpen()
                && (!this.panel.contains(event.x(), event.y(), now)
                        || this.panel.isOnCloseMark(event.x(), event.y(), now))) {
            this.page.closeGene();
            return true;
        }
        if (event.button() == 0) {
            this.pressed = true;
            this.dragging =
                    this.slider.isMouseOver(event.x(), event.y()) && !this.slider.isLocked();
        }
        return false;
    }

    void mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && this.pressed) {
            this.pressed = false;
            this.dragging = false;
            release();
        }
    }

    @Nullable
    Component tooltip(int x, int y) {
        if (this.layers.visible) {
            return this.layers.tooltip();
        }
        if (!this.shown || !this.panel.isOpen()) {
            return null;
        }
        int localY = y - this.box.top();
        if (localY >= 0 && localY < 14 && x >= this.box.left() + this.slide) {
            return this.header.tooltip(x - this.box.left() - this.slide, this.usage);
        }
        if (this.donors.isMouseOver(x, y)) {
            return this.donors.all;
        }
        int left = this.box.left() + this.slide;
        if (this.gender.visible
                && localY >= 14
                && localY < resetGenderTop(this.sexRow)
                && x >= left
                && x < left + this.box.width()) {
            return this.genderTooltip;
        }
        if (this.lock != null && this.slider.isMouseOver(x, y)) {
            return this.lock.full();
        }
        return this.choices.visible ? this.choices.tooltip() : null;
    }

    void extract(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            double now,
            double step,
            boolean keyboard) {
        if (!this.shown) {
            return;
        }
        if (this.layers.visible) {
            this.back.step(step, mouseX, mouseY, keyboard);
            this.back.extractLabel(graphics, this.font, SequencerWidgetLooks.HIGHLIGHT);
            this.layers.prepareFrame(now, step, mouseX, mouseY, 1);
            this.layers.extractRenderState(graphics, mouseX, mouseY, 0);
            return;
        }
        if (!this.panel.isOpen()) {
            return;
        }
        int offset = this.panel.slideOffset(now);
        if (offset != this.slide) {
            place(offset);
        }
        this.panel.extract(graphics, this.font, now);
        int x = this.box.left() + offset;
        int y = this.box.top();
        if (this.header.showsEdits()) {
            drawPips(graphics, x, y);
        }
        if (this.slider.visible) {
            this.slider.step(step);
            this.reset.step(step, mouseX, mouseY, keyboard);
            drawNumber(graphics, x, y);
        } else if (this.gender.visible) {
            this.resetGender.step(step, mouseX, mouseY, keyboard);
            this.gender.extract(graphics, this.font, mouseX, mouseY);
            this.makeSure.extract(graphics, this.font, mouseX, mouseY);
            this.resetGender.extractLabel(graphics, this.font, SequencerWidgetLooks.HIGHLIGHT);
            drawSexLine(graphics, x, y + SEX_LINE_TOP);
            drawLock(graphics, x, y + SEX_LOCK_TOP);
        } else {
            this.choices.prepareFrame(now, step, mouseX, mouseY, 1);
            this.choices.extractRenderState(graphics, mouseX, mouseY, 0);
        }
    }

    private void drawSexLine(GuiGraphicsExtractor graphics, int x, int y) {
        boolean sure = this.model.isGenderSure();
        if (sure) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.CHIP_TICK,
                    x + 5,
                    y,
                    7,
                    7,
                    SequencerWidgetLooks.GAIN);
        }
        int textX = sure ? x + 15 : x + 5;
        graphics.text(this.font, this.hint.shown(), textX, y, this.contrast.dimText(), true);
    }

    /** Draws why the control is locked, after the alert icon; nothing while it is not locked. */
    private void drawLock(GuiGraphicsExtractor graphics, int x, int y) {
        if (this.lock == null) {
            return;
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CHIP_ALERT,
                x + 5,
                y,
                7,
                7,
                SequencerWidgetLooks.NEXT_COLOUR);
        graphics.text(this.font, this.lock.shown(), x + 14, y, this.contrast.dimText(), true);
    }

    private void drawPips(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.text(
                this.font,
                this.edits.shown(),
                x + this.header.pipStart() - this.edits.width() - 2,
                y + 4,
                this.contrast.dimText(),
                true);
        for (int i = 0; i < this.header.pipCount(); i++) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    filled(this.model, this.pips.first + i) ? USED : this.emptyPip,
                    x + this.header.pipStart() + i * PIP_STEP,
                    y + 5,
                    6,
                    5);
        }
    }

    private void drawNumber(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.text(this.font, this.from.shown(), x + 5, y + 17, this.contrast.dimText(), true);
        this.donors.draw(graphics);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.dragging ? DRAGGING : this.valueBox,
                x + 5,
                y + 30,
                34,
                13);
        int colour =
                this.slider.value() > 0
                        ? SequencerWidgetLooks.GAIN
                        : this.slider.value() < 0 ? SequencerWidgetLooks.LOSS : -1;
        graphics.text(
                this.font,
                this.value,
                x + 22 - this.font.width(this.value) / 2,
                y + 33,
                colour,
                true);
        this.reset.extractLabel(graphics, this.font, SequencerWidgetLooks.HIGHLIGHT);
        this.slider.extract(graphics, this.font);
        if (this.slider.isLocked()) {
            drawLock(graphics, x, y + NUMBER_LOCK_TOP);
        }
    }

    /** Scroll long chip and edit-slot rows one place at a time, with full counts on hover. */
    private static class Strip extends TextButton {
        int first;
        private int last;

        Strip(Component name) {
            super(name, 0, () -> {});
        }

        final void limit(int last) {
            this.last = Math.max(0, last);
            this.first = Math.min(this.first, this.last);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.first = this.first == this.last ? 0 : this.first + 1;
        }

        @Override
        public boolean mouseScrolled(double x, double y, double dx, double dy) {
            if (this.last == 0 || !isActive()) {
                return false;
            }
            this.first = Math.clamp(this.first + (dy < 0 ? 1 : -1), 0, this.last);
            return true;
        }
    }

    /** A long From line scrolls one donor at a time, with the whole list on hover. */
    private final class Donors extends Strip {
        private final List<Chip> chips = new ArrayList<>();
        private Component all = Component.empty();

        private Donors() {
            super(FROM);
        }

        private void show(Genes.Gene gene) {
            this.chips.clear();
            var names = Component.empty();
            for (EntityType<?> donor : model.sources().table().donors(gene)) {
                Component name = donor.getDescription();
                if (!this.chips.isEmpty()) {
                    names.append(", ");
                }
                names.append(name);
                this.chips.add(
                        new Chip(
                                FittedText.of(name, CHIP_ROOM - 12, font, false),
                                model.sources()
                                        .colours()
                                        .apply(new DinoData.EntityInfo(donor, null))));
            }
            this.all = names;
            setMessage(Component.translatable(KEY + "row", FROM, names));
            limit(this.chips.size() - 1);
        }

        private void draw(GuiGraphicsExtractor graphics) {
            int x = getX();
            for (int i = this.first; i < this.chips.size(); i++) {
                Chip donor = this.chips.get(i);
                int width = donor.name().width() + 12;
                if (x + width > getRight()) {
                    break;
                }
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, chip, x, getY(), width, 11);
                donor.swatch()
                        .extract(graphics, SequencerWidgetLooks.SWATCH_BAND, x + 2, getY() + 2, 1);
                graphics.text(font, donor.name().shown(), x + 9, getY() + 2, -1, true);
                x += width + 2;
            }
        }
    }

    private record Chip(FittedText name, ColourSwatch swatch) {}
}
