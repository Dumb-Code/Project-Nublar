package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.GeneValues;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The effect panel of the Edit tab, under the preview in both views ({@code effects} of the
 * approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}): two columns of
 * effect rows, one row per number gene whose percent is not 0, the largest effect first. Each row
 * has the gene name, its value with a sign ("+50%") in green for a plus, red for a minus and white
 * for zero, and under them a bar with one part for each donor in that donor's colours; an edit's
 * part is purple and a trade-off's cost is a red part of the row that it lowers. While a
 * random-gene donor (the villager, D578) is in the mix, each gene that it rolls at hatch reads
 * "Random". No row names a fence (D580).
 *
 * <p>Six rows show, down the left column and then the right one; with more, the mouse wheel moves
 * the rows by one column (decision 22). The row of the gene that the Advanced view has picked has
 * the {@code effect_highlight} sprite. A value moves to a new number in about 0.15 s on the spring
 * of a value change, and a new row shows its value from the first frame; with reduced motion every
 * change shows at once. The page calls {@link #show} when its model changes, never per frame;
 * {@link #step} and the draw make no allocation but for a value text whose whole number changed.
 * Client thread only.
 */
final class EffectPanel extends AbstractWidget {
    /** The key of the panel's name for the screen reader: "Effects". */
    static final String TITLE_KEY = key("title");

    /** The key of the value of a gene that a random-gene donor rolls at hatch: "Random". */
    static final String RANDOM_KEY = key("random");

    /** The rows that show at once: three in each of the two columns. */
    static final int SHOWN_ROWS = 6;

    /** The rows of one column, and the rows that one wheel step moves. */
    static final int ROWS_PER_COLUMN = 3;

    /** The effect that fills a bar: the mock-up's {@code cw * |s| / 70}. */
    static final double FULL_BAR_PERCENT = 70.0;

    /** The colour of a value of zero: white. */
    static final int ZERO_COLOUR = 0xFFFFFFFF;

    /** The purple part of an edit (the mock-up's {@code GR._iso}). */
    static final ColourSwatch EDIT_COLOURS = new ColourSwatch(0xFFD0A8FF, 0xFFB07CFF, 0xFF7E4FE0);

    /** The red part of a trade-off's cost: the colour of a loss. */
    static final ColourSwatch COST_COLOURS =
            new ColourSwatch(
                    SequencerWidgetLooks.LOSS,
                    SequencerWidgetLooks.LOSS,
                    SequencerWidgetLooks.LOSS);

    /** The part of a value that a random-gene donor rolled at hatch: the dim text colour. */
    private static final ColourSwatch ROLLED_COLOURS =
            new ColourSwatch(0xFF8FB3D1, 0xFF8FB3D1, 0xFF8FB3D1);

    private static final Identifier TRACK = Constants.modLoc("sequencer/edit/effect_track");
    private static final Identifier FILL = Constants.modLoc("sequencer/edit/effect_fill");
    private static final Identifier HIGHLIGHT = Constants.modLoc("sequencer/edit/effect_highlight");

    private static final ExactSpring.Tuning VALUE_CHANGE = new ExactSpring.Tuning(900, 1);
    private static final ExactSpring.Tuning HIGHLIGHT_FADE = new ExactSpring.Tuning(700, 1);
    private static final String NAME_KEY = "gene." + Constants.MODID + ".";
    private static final double ZERO_BAND = 0.5;
    private static final int INSET_X = 6;
    private static final int INSET_Y = 3;
    private static final int SIDE_ROOM = 24;
    private static final int ROW_PITCH = 13;
    private static final int BAR_DOWN = 9;
    private static final int BAR_HEIGHT = 2;
    private static final int PART_GAP = 1;
    private static final int NAME_GAP = 3;
    private static final int TEXT_HEIGHT = 9;
    private static final int HIGHLIGHT_LEFT = 3;
    private static final int HIGHLIGHT_UP = 2;
    private static final int HIGHLIGHT_HEIGHT = 13;
    private static final float SHOWN_ALPHA = 0.01F;

    /** The largest effect first; equal effects keep the order of the gene registry. */
    private static final Comparator<Row> LARGEST_FIRST =
            Comparator.comparingDouble(row -> -Math.abs(row.percent()));

    private List<RowView> views = List.of();
    private @Nullable Genes.Gene picked;
    private int firstShown;
    private @Nullable Font font;
    private ContrastLevel contrast = ContrastLevel.STANDARD;
    private int columnWidth;
    private int columnPitch;

    /** False until the first frame after {@link #place}, which shows every value at rest. */
    private boolean stepped;

    /** Makes an empty panel of no size, hidden until the page places and shows it. */
    EffectPanel() {
        super(0, 0, 0, 0, Component.translatable(TITLE_KEY));
        this.visible = false;
    }

    private static String key(String name) {
        return "gui." + Constants.MODID + ".sequencer.edit.effect." + name;
    }

    /**
     * Returns the effect rows of a model: one row per number gene whose percent is not 0, and,
     * while a random-gene donor is in the mix, one row per number gene that it rolls at hatch
     * (every one that the base species can gain in). The largest effect comes first; equal effects
     * keep the order of the gene registry.
     *
     * @param model the page's model
     * @param randomGeneDonor true for an animal whose DNA rolls each number gene at hatch (D578)
     * @return the rows, an immutable list
     */
    static List<Row> rowsOf(EditModel model, Predicate<EntityType<?>> randomGeneDonor) {
        boolean random = hasRandomGeneDonor(model, randomGeneDonor);
        GeneValues values = model.geneValues();
        List<Row> rows = new ArrayList<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() != GeneKind.NUMBER) {
                continue;
            }
            double percent = values.percent(gene);
            boolean rolled = random && !model.gainsNothing(gene);
            if (percent != 0 || rolled) {
                rows.add(new Row(gene, percent, partsOf(values.parts(gene), model), rolled));
            }
        }
        rows.sort(LARGEST_FIRST);
        return List.copyOf(rows);
    }

    private static boolean hasRandomGeneDonor(
            EditModel model, Predicate<EntityType<?>> randomGeneDonor) {
        for (EditModel.MixRow row : model.mixRows()) {
            if (!row.base() && row.share() > 0 && randomGeneDonor.test(row.animal())) {
                return true;
            }
        }
        return false;
    }

    /** The bar parts of a gene's parts: a donor in its colours, an edit purple, a cost red. */
    private static List<BarPart> partsOf(List<GeneValues.Part> parts, EditModel model) {
        List<BarPart> bar = new ArrayList<>(parts.size());
        for (GeneValues.Part part : parts) {
            bar.add(
                    switch (part) {
                        case GeneValues.DonorPart donor ->
                                new BarPart(
                                        donor.donor(),
                                        coloursOf(donor.donor(), model),
                                        donor.percent());
                        case GeneValues.RandomPart rolled ->
                                new BarPart(
                                        GeneValues.RandomPart.class,
                                        ROLLED_COLOURS,
                                        rolled.percent());
                        case GeneValues.EditPart edit ->
                                new BarPart(
                                        GeneValues.EditPart.class, EDIT_COLOURS, edit.percent());
                        case GeneValues.TradeOffPart cost ->
                                new BarPart(cost.gain(), COST_COLOURS, cost.percent());
                    });
        }
        return bar;
    }

    /** The three colours of a donor of the mix, as its row and its mix part show them. */
    private static ColourSwatch coloursOf(EntityType<?> donor, EditModel model) {
        for (EditModel.MixRow row : model.mixRows()) {
            if (row.animal() == donor) {
                return row.colours();
            }
        }
        return ROLLED_COLOURS;
    }

    /**
     * Returns a value as the row shows it: a whole percent with its sign, "+50%", "-15%" or "0%".
     *
     * @param percent the percent delta
     */
    static String signedPercent(double percent) {
        long whole = Math.round(percent);
        return (whole > 0 ? "+" : "") + whole + "%";
    }

    /**
     * Returns the colour of a value: green for a plus, red for a minus, white for one that rounds
     * to zero (the mock-up's half a percent).
     *
     * @param percent the percent delta that the row shows
     */
    static int valueColour(double percent) {
        if (percent > ZERO_BAND) {
            return SequencerWidgetLooks.GAIN;
        }
        return percent < -ZERO_BAND ? SequencerWidgetLooks.LOSS : ZERO_COLOUR;
    }

    /**
     * Returns the value text of a row: "Random" for a gene that a random-gene donor rolls, else the
     * signed percent ("+50%").
     *
     * @param row the row
     */
    static Component valueText(Row row) {
        return valueText(row, row.percent());
    }

    private static Component valueText(Row row, double shownPercent) {
        return row.random()
                ? Component.translatable(RANDOM_KEY)
                : Component.literal(signedPercent(shownPercent));
    }

    /**
     * Returns the width of each part of a bar: {@value #FULL_BAR_PERCENT} % fills the bar, each
     * part after the first starts 1 px after the one before it, and a part stops at the bar's end,
     * so the parts never pass the bar. A part with no room left has the width 0.
     *
     * @param parts the bar's parts
     * @param barWidth the bar's width in GUI pixels
     * @return a new array with one width for each part
     */
    static int[] partWidths(List<BarPart> parts, int barWidth) {
        int[] widths = new int[parts.size()];
        int left = 0;
        for (int i = 0; i < widths.length; i++) {
            widths[i] = partWidth(parts.get(i).percent(), barWidth, left);
            left = nextLeft(left, widths[i]);
        }
        return widths;
    }

    /** The width of a part that starts {@code left} px into a bar, cut at the bar's end. */
    private static int partWidth(double percent, int barWidth, int left) {
        int wanted = (int) Math.round(barWidth * Math.abs(percent) / FULL_BAR_PERCENT);
        return Math.clamp(wanted, 0, Math.max(0, barWidth - left));
    }

    /** The start of the part after one of a width: 1 px of gap after a drawn part. */
    private static int nextLeft(int left, int width) {
        return width > 0 ? left + width + PART_GAP : left;
    }

    /**
     * Places the panel: the page's box of the effect panel. Call it when the page places its parts,
     * on open and on resize; the next frame shows every value at rest.
     *
     * @param box the panel's box in GUI pixels on the screen
     * @param font the screen's font
     * @param contrast the player's contrast level
     */
    void place(ScreenRectangle box, Font font, ContrastLevel contrast) {
        setRectangle(box.width(), box.height(), box.left(), box.top());
        this.font = font;
        this.contrast = contrast;
        this.columnWidth = (box.width() - SIDE_ROOM) / 2;
        this.columnPitch = box.width() / 2;
        this.stepped = false;
        for (RowView view : this.views) {
            view.fit(font, this.columnWidth);
        }
    }

    /**
     * Shows the rows of a new model. A gene's row that stays moves its value and its parts to the
     * new ones; a new row shows its value at once and its parts grow from 0. The panel stays at its
     * scroll place, or moves back when it is now scrolled past its end.
     *
     * @param rows the rows from {@link #rowsOf}
     */
    void show(List<Row> rows) {
        Map<Genes.Gene, RowView> before = new HashMap<>();
        for (RowView view : this.views) {
            before.put(view.row.gene(), view);
        }
        List<RowView> next = new ArrayList<>(rows.size());
        for (Row row : rows) {
            RowView view = before.get(row.gene());
            if (view == null) {
                view = new RowView(row);
            }
            view.show(row, row.gene().equals(this.picked));
            if (this.font != null) {
                view.fit(this.font, this.columnWidth);
            }
            next.add(view);
        }
        this.views = List.copyOf(next);
        this.firstShown = Math.clamp(this.firstShown, 0, lastFirstShown());
    }

    /**
     * Marks the row of the gene that the Advanced view has picked, and scrolls to it when it does
     * not show.
     *
     * @param gene the picked gene, or null for none
     */
    void setPicked(Genes.@Nullable Gene gene) {
        this.picked = gene;
        for (int i = 0; i < this.views.size(); i++) {
            RowView view = this.views.get(i);
            boolean marked = view.row.gene().equals(gene);
            view.highlight.set(marked ? 1 : 0);
            if (marked && (i < this.firstShown || i >= this.firstShown + SHOWN_ROWS)) {
                this.firstShown = Math.min(lastFirstShown(), i / ROWS_PER_COLUMN * ROWS_PER_COLUMN);
            }
        }
    }

    /**
     * Returns true when a gene's row has the highlight of the picked gene.
     *
     * @param gene the gene
     */
    boolean isMarked(Genes.Gene gene) {
        if (!gene.equals(this.picked)) {
            return false;
        }
        for (RowView view : this.views) {
            if (view.row.gene().equals(gene)) {
                return true;
            }
        }
        return false;
    }

    /** Returns the rows that show at this scroll place, an immutable list of at most six. */
    List<Row> shownRows() {
        int end = Math.min(this.views.size(), this.firstShown + SHOWN_ROWS);
        List<Row> shown = new ArrayList<>(SHOWN_ROWS);
        for (int i = this.firstShown; i < end; i++) {
            shown.add(this.views.get(i).row);
        }
        return List.copyOf(shown);
    }

    /**
     * Scrolls by the mouse wheel: one column of rows for each step.
     *
     * @param steps the wheel steps, above 0 for a scroll up
     */
    void scroll(double steps) {
        if (steps == 0) {
            return;
        }
        int move = steps > 0 ? -ROWS_PER_COLUMN : ROWS_PER_COLUMN;
        this.firstShown = Math.clamp(this.firstShown + move, 0, lastFirstShown());
    }

    /** The first row at the last scroll place: the end of the rows fills the right column. */
    private int lastFirstShown() {
        int beyond = this.views.size() - SHOWN_ROWS;
        if (beyond <= 0) {
            return 0;
        }
        return (beyond + ROWS_PER_COLUMN - 1) / ROWS_PER_COLUMN * ROWS_PER_COLUMN;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY) || this.views.size() <= SHOWN_ROWS) {
            return false;
        }
        scroll(scrollY);
        return true;
    }

    /** Takes no click: the panel only shows values, and a click passes to nothing. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return false;
    }

    /** Keeps the panel out of the Tab order: it has no control. */
    @Override
    public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return null;
    }

    /**
     * Moves the values, the parts and the highlight on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     */
    void step(double stepSeconds) {
        double seconds = this.stepped ? stepSeconds : Double.POSITIVE_INFINITY;
        this.stepped = true;
        for (int i = 0; i < this.views.size(); i++) {
            this.views.get(i).step(seconds);
        }
    }

    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.contrast.sprite(SequencerSprites.LIST_PANEL),
                getX(),
                getY(),
                getWidth(),
                getHeight());
        Font shownFont = this.font;
        if (shownFont == null) {
            return;
        }
        int end = Math.min(this.views.size(), this.firstShown + SHOWN_ROWS);
        for (int i = this.firstShown; i < end; i++) {
            int place = i - this.firstShown;
            int x = getX() + INSET_X + place / ROWS_PER_COLUMN * this.columnPitch;
            int y = getY() + INSET_Y + place % ROWS_PER_COLUMN * ROW_PITCH;
            extractRow(graphics, shownFont, this.views.get(i), x, y);
        }
    }

    private void extractRow(GuiGraphicsExtractor graphics, Font font, RowView view, int x, int y) {
        float highlight = (float) Math.clamp(view.highlight.value(), 0.0, 1.0);
        if (highlight > SHOWN_ALPHA) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    HIGHLIGHT,
                    x - HIGHLIGHT_LEFT,
                    y - HIGHLIGHT_UP,
                    this.columnWidth + 2 * HIGHLIGHT_LEFT,
                    HIGHLIGHT_HEIGHT,
                    ARGB.white(highlight));
        }
        graphics.text(font, view.name.shown(), x, y, ZERO_COLOUR, true);
        view.refreshValue(font);
        graphics.text(
                font,
                view.valueText,
                x + this.columnWidth - view.valueWidth,
                y,
                view.valueColour(),
                true);
        int barY = y + BAR_DOWN;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.contrast.sprite(TRACK),
                x,
                barY,
                this.columnWidth,
                BAR_HEIGHT);
        int left = 0;
        for (int j = 0; j < view.parts.length; j++) {
            int width = partWidth(view.parts[j].value(), this.columnWidth, left);
            view.row
                    .parts()
                    .get(j)
                    .colours()
                    .extractSlices(graphics, FILL, x + left, barY, width, BAR_HEIGHT);
            left = nextLeft(left, width);
        }
    }

    /**
     * Returns the whole name of a gene under the pointer whose row shows a cut one, else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        if (!this.visible) {
            return null;
        }
        int end = Math.min(this.views.size(), this.firstShown + SHOWN_ROWS);
        for (int i = this.firstShown; i < end; i++) {
            int place = i - this.firstShown;
            int x = getX() + INSET_X + place / ROWS_PER_COLUMN * this.columnPitch;
            int y = getY() + INSET_Y + place % ROWS_PER_COLUMN * ROW_PITCH;
            FittedText name = this.views.get(i).name;
            boolean over =
                    mouseX >= x
                            && mouseX < x + name.width()
                            && mouseY >= y
                            && mouseY < y + TEXT_HEIGHT;
            if (over && name.cut()) {
                return name.full();
            }
        }
        return null;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        if (this.views.isEmpty()) {
            return;
        }
        MutableComponent rows = Component.empty();
        for (int i = 0; i < this.views.size(); i++) {
            Row row = this.views.get(i).row;
            if (i > 0) {
                rows.append(CommonComponents.NARRATION_SEPARATOR);
            }
            rows.append(CommonComponents.joinForNarration(nameOf(row.gene()), valueText(row)));
        }
        output.add(NarratedElementType.HINT, rows);
    }

    /** Returns the name of a gene, such as "Herd size". */
    private static Component nameOf(Genes.Gene gene) {
        return Component.translatableWithFallback(
                NAME_KEY + gene.name(), ProjectNublar.checkReplace(gene.name()));
    }

    /**
     * One effect row.
     *
     * @param gene the number gene
     * @param percent the gene's percent delta: the sum of its parts
     * @param parts the bar's parts: the donors, the largest share first, then a rolled value, the
     *     edit and the trade-off costs
     * @param random true when a random-gene donor of the mix rolls the gene at hatch: the row reads
     *     "Random"
     */
    record Row(Genes.Gene gene, double percent, List<BarPart> parts, boolean random) {
        /**
         * Copies the parts.
         *
         * @throws NullPointerException if the gene or the parts are null
         */
        Row {
            Objects.requireNonNull(gene, "gene");
            parts = List.copyOf(parts);
        }
    }

    /**
     * One part of a row's bar.
     *
     * @param key what the part stands for (the donor, the edit or the gain of a cost), so its width
     *     moves on from the last model
     * @param colours the part's three colours
     * @param percent the part's percent delta; the bar shows its size
     */
    record BarPart(Object key, ColourSwatch colours, double percent) {
        /**
         * Checks the key and the colours.
         *
         * @throws NullPointerException if the key or the colours are null
         */
        BarPart {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(colours, "colours");
        }
    }

    /** A row with its moving value, its moving parts, its highlight and its fitted name. */
    private static final class RowView {
        private final ExactSpring value;
        private final ExactSpring highlight = new ExactSpring(HIGHLIGHT_FADE, 0);
        private final Map<Object, ExactSpring> partsByKey = new HashMap<>();
        private Row row;
        private ExactSpring[] parts = new ExactSpring[0];
        private FittedText name = FittedText.EMPTY;
        private Component valueText = Component.empty();
        private int valueWidth;
        private long shownWhole = Long.MIN_VALUE;

        RowView(Row row) {
            this.row = row;
            this.value = new ExactSpring(VALUE_CHANGE, row.percent());
        }

        /** Takes the row of a new model: the value and the parts move to it. */
        void show(Row next, boolean marked) {
            this.row = next;
            this.value.set(next.percent());
            this.highlight.set(marked ? 1 : 0);
            this.parts = new ExactSpring[next.parts().size()];
            for (int i = 0; i < this.parts.length; i++) {
                BarPart part = next.parts().get(i);
                ExactSpring width =
                        this.partsByKey.computeIfAbsent(
                                part.key(), key -> new ExactSpring(VALUE_CHANGE, 0));
                width.set(Math.abs(part.percent()));
                this.parts[i] = width;
            }
            this.shownWhole = Long.MIN_VALUE;
        }

        /** Fits the name beside the widest value text of the row's new value. */
        void fit(Font font, int columnWidth) {
            int widest = font.width(bold(valueText(this.row)));
            this.name =
                    FittedText.of(
                            nameOf(this.row.gene()), columnWidth - widest - NAME_GAP, font, false);
            this.shownWhole = Long.MIN_VALUE;
        }

        void step(double seconds) {
            this.value.step(seconds);
            this.highlight.step(seconds);
            for (ExactSpring part : this.parts) {
                part.step(seconds);
            }
        }

        /** Makes the value text again only when its whole number changed. */
        void refreshValue(Font font) {
            long whole = Math.round(this.value.value());
            if (whole != this.shownWhole) {
                this.shownWhole = whole;
                this.valueText = bold(valueText(this.row, this.value.value()));
                this.valueWidth = font.width(this.valueText);
            }
        }

        int valueColour() {
            return this.row.random() ? ZERO_COLOUR : EffectPanel.valueColour(this.value.value());
        }

        private static Component bold(Component text) {
            return text.copy().withStyle(ChatFormatting.BOLD);
        }
    }
}
