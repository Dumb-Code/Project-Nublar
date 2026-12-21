package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
import net.minecraft.client.Minecraft;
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
 * part is purple. A trade-off's cost is red, and so is every loss, whichever donor or edit causes
 * it (D888). While a random-gene donor (the villager, D578) is in the mix, each gene that it rolls
 * at hatch reads "Random". No row names a fence (D580).
 *
 * <p>Six rows show, down the left column and then the right one; with more, the mouse wheel moves
 * the rows by one column (decision 22). The row of the gene that the Advanced view has picked has
 * the {@code effect_highlight} sprite. A row shows its new value in the frame of the change, and
 * each bar part moves to its new width in about 0.15 s on the spring of a value change (D303: a
 * click shows its result in the same frame, motion only decorates); with reduced motion every part
 * shows its width at once. The page calls {@link #show} when its model changes, never per frame;
 * the texts, their widths and the sprites are made there and in {@link #place}, so {@link #step}
 * and the draw make no allocation.
 *
 * <p>Each donor's gain on a bar ends in two small swatches, the donor's first two gene-data colours
 * (F1.5 Task 20). A loss has none, unless its donor has no gain on any bar: else that donor could
 * not give its colours. A click on one hands its colour and its place to the page, which puts it on
 * a colour layer as a try. Client thread only.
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

    /** The red of a trade-off's cost and of every part below 0: the colour of a loss. */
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

    /** A donor swatch on its bar: 4 x 4 px, 1 px apart, at the end of the donor's part. */
    static final int SWATCH_SIZE = 4;

    /** The left edge of swatches that do not fit on their bar: they hide. */
    static final int NO_ROOM = Integer.MIN_VALUE;

    private static final int SWATCH_GAP = 1;

    /** The room between the swatches of two donors on the same bar. */
    private static final int DONOR_GAP = 2;

    /** The largest effect first; equal effects keep the order of the gene registry. */
    private static final Comparator<Row> LARGEST_FIRST =
            Comparator.comparingDouble(row -> -Math.abs(row.percent()));

    private final SwatchClick onSwatch;
    private Map<EntityType<?>, List<Integer>> swatches = Map.of();
    private List<RowView> views = List.of();

    /** The keys of the bar parts above 0: each donor in it has its swatches on its gains only. */
    private Set<Object> gaining = Set.of();

    private @Nullable Genes.Gene picked;
    private int firstShown;
    private @Nullable Font font;
    private Identifier panelSprite = SequencerSprites.LIST_PANEL;
    private Identifier trackSprite = TRACK;
    private int columnWidth;
    private int columnPitch;

    /** False until the first frame after {@link #place}, which shows every value at rest. */
    private boolean stepped;

    /** Makes an empty panel of no size whose swatches do nothing, hidden until it shows. */
    EffectPanel() {
        this((rgb, swatch) -> {});
    }

    /**
     * Makes an empty panel of no size, hidden until the page places and shows it.
     *
     * @param onSwatch takes a click on a donor swatch
     */
    EffectPanel(SwatchClick onSwatch) {
        super(0, 0, 0, 0, Component.translatable(TITLE_KEY));
        this.onSwatch = Objects.requireNonNull(onSwatch, "onSwatch");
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

    /**
     * The bar parts of a gene's parts: a donor in its colours, an edit and a named variant's gene
     * purple, every loss red.
     */
    private static List<BarPart> partsOf(List<GeneValues.Part> parts, EditModel model) {
        List<BarPart> bar = new ArrayList<>(parts.size());
        for (GeneValues.Part part : parts) {
            BarPart shown =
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
                        case GeneValues.NamedVariantPart named ->
                                new BarPart(
                                        GeneValues.EditPart.class, EDIT_COLOURS, named.percent());
                        case GeneValues.TradeOffPart cost ->
                                new BarPart(cost.gain(), COST_COLOURS, cost.percent());
                    };
            boolean loss = part.percent() < 0;
            bar.add(loss ? new BarPart(shown.key(), COST_COLOURS, shown.percent()) : shown);
        }
        return List.copyOf(bar);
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
     * Returns the swatch colours of each donor of a model's mix ({@link
     * ColourRules#swatchColours}).
     *
     * @param model the page's model
     * @return the colours by donor; immutable
     */
    static Map<EntityType<?>, List<Integer>> swatchesOf(EditModel model) {
        Map<EntityType<?>, List<Integer>> swatches = new HashMap<>();
        for (EditModel.MixRow row : model.mixRows()) {
            if (!row.base()) {
                swatches.put(
                        row.animal(),
                        ColourRules.swatchColours(
                                model.sources().table().of(row.animal()), row.variant()));
            }
        }
        return Map.copyOf(swatches);
    }

    /**
     * Returns the left edge of a donor's swatches on its bar: at the end of its part, or from the
     * part's start when the part is narrower than they are, but never over the swatches of the
     * donor before, and never so far right that the swatches of the donors after lose their room.
     * So each donor's swatches have their own place to draw and to click, also on a part of 1 px.
     * {@link #NO_ROOM} when the bar is too short for all of them; the bar then shows none.
     *
     * @param partLeft the left edge of the part
     * @param partWidth the width of the part
     * @param count how many swatches the donor has, 1 or more
     * @param previousEnd the right edge of the swatches before on the bar, or the bar's left edge
     *     less the gap between donors
     * @param barRight the right edge of the bar
     * @param roomAfter the room that the swatches of the donors after need ({@link #swatchRoom})
     */
    static int swatchesLeft(
            int partLeft, int partWidth, int count, int previousEnd, int barRight, int roomAfter) {
        int room = swatchesWidth(count);
        int earliest = previousEnd + DONOR_GAP;
        int left = Math.max(partLeft + Math.max(0, partWidth - room), earliest);
        left = Math.min(left, barRight - roomAfter - room);
        return left >= earliest ? left : NO_ROOM;
    }

    /** Returns the width of a donor's swatches side by side. */
    static int swatchesWidth(int count) {
        return count * SWATCH_SIZE + (count - 1) * SWATCH_GAP;
    }

    /**
     * Returns the room that a donor's swatches take on a bar with the gap before them: the sum of
     * it over the donors after one is that donor's {@code roomAfter} ({@link #swatchesLeft}).
     *
     * @param count how many swatches the donor has, 1 or more
     */
    static int swatchRoom(int count) {
        return DONOR_GAP + swatchesWidth(count);
    }

    /** Returns the room that all swatches of a row's bar take ({@link #swatchRoom}). */
    private int swatchRoomOf(RowView view) {
        int room = 0;
        for (int j = 0; j < view.parts.length; j++) {
            int count = swatchColoursOf(view.row.parts().get(j)).size();
            if (view.widths[j] > 0 && count > 0) {
                room += swatchRoom(count);
            }
        }
        return room;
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
     * Returns the colour of a value, from the same whole percent as its text ({@link
     * #signedPercent}): green for a plus, red for a minus, white for one that rounds to zero.
     *
     * @param percent the percent delta that the row shows
     */
    static int valueColour(double percent) {
        long whole = Math.round(percent);
        if (whole > 0) {
            return SequencerWidgetLooks.GAIN;
        }
        return whole < 0 ? SequencerWidgetLooks.LOSS : ZERO_COLOUR;
    }

    /**
     * Returns the value text of a row: "Random" for a gene that a random-gene donor rolls, else the
     * signed percent ("+50%").
     *
     * @param row the row
     */
    static Component valueText(Row row) {
        return row.random()
                ? Component.translatable(RANDOM_KEY)
                : Component.literal(signedPercent(row.percent()));
    }

    /**
     * Returns the width of each part of a bar ({@link #layOutParts}).
     *
     * @param parts the bar's parts
     * @param barWidth the bar's width in GUI pixels
     * @return a new array with one width for each part
     */
    static int[] partWidths(List<BarPart> parts, int barWidth) {
        double[] sizes = new double[parts.size()];
        for (int i = 0; i < sizes.length; i++) {
            sizes[i] = parts.get(i).percent();
        }
        int[] widths = new int[sizes.length];
        layOutParts(sizes, barWidth, widths);
        return widths;
    }

    /**
     * Sets the width of each part of a bar: {@value #FULL_BAR_PERCENT} % fills the bar, and each
     * part after a drawn one starts 1 px after it. When the parts ask for more than the bar, they
     * share it in proportion to their sizes, so they never pass the bar. Every part that is not 0
     * keeps at least 1 px while the bar has room for it, so no donor, edit or cost vanishes. Makes
     * no allocation.
     *
     * @param percents each part's percent delta; its sign does not count
     * @param barWidth the bar's width in GUI pixels
     * @param widths where the widths go, as long as {@code percents}
     */
    private static void layOutParts(double[] percents, int barWidth, int[] widths) {
        int shown = 0;
        double asked = 0;
        for (double percent : percents) {
            if (percent != 0) {
                shown++;
                asked += barWidth * Math.abs(percent) / FULL_BAR_PERCENT;
            }
        }
        int room = Math.max(0, barWidth - Math.max(0, shown - 1) * PART_GAP);
        double scale = asked > room ? room / asked : 1;
        double sum = 0;
        int edge = 0;
        for (int i = 0; i < percents.length; i++) {
            widths[i] = 0;
            if (percents[i] == 0) {
                continue;
            }
            shown--;
            sum += barWidth * Math.abs(percents[i]) / FULL_BAR_PERCENT * scale;
            int end = Math.min(room - shown, Math.max(edge + 1, (int) Math.round(sum)));
            widths[i] = Math.max(0, end - edge);
            edge = Math.max(edge, end);
        }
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
        this.panelSprite = contrast.sprite(SequencerSprites.LIST_PANEL);
        this.trackSprite = contrast.sprite(TRACK);
        this.columnWidth = (box.width() - SIDE_ROOM) / 2;
        this.columnPitch = box.width() / 2;
        this.stepped = false;
        for (RowView view : this.views) {
            view.fit(font, this.columnWidth);
        }
    }

    /**
     * Shows the donor swatches of a new model ({@link #swatchesOf}).
     *
     * @param colours the swatch colours by donor
     */
    void showSwatches(Map<EntityType<?>, List<Integer>> colours) {
        this.swatches = Map.copyOf(colours);
    }

    /**
     * Shows the rows of a new model. Each row shows its new value at once; a gene's row that stays
     * moves its parts to their new widths, and a new row's parts grow from 0. The panel stays at
     * its scroll place, or moves back when it is now scrolled past its end.
     *
     * @param rows the rows from {@link #rowsOf}
     */
    void show(List<Row> rows) {
        Map<Genes.Gene, RowView> before = new HashMap<>();
        for (RowView view : this.views) {
            before.put(view.row.gene(), view);
        }
        List<RowView> next = new ArrayList<>(rows.size());
        Set<Object> gains = new HashSet<>();
        for (Row row : rows) {
            for (BarPart part : row.parts()) {
                if (part.percent() > 0) {
                    gains.add(part.key());
                }
            }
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
        this.gaining = Set.copyOf(gains);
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
     * Returns the opacity of the picked gene's highlight that a gene's row draws at this frame: 1
     * for the picked gene's row at rest, 0 for every other row and for a gene with no row.
     *
     * @param gene the gene
     */
    float highlightOf(Genes.Gene gene) {
        for (RowView view : this.views) {
            if (view.row.gene().equals(gene)) {
                return highlightOf(view);
            }
        }
        return 0;
    }

    /** The opacity of a row's highlight at this frame, which the draw uses. */
    private static float highlightOf(RowView view) {
        return (float) Math.clamp(view.highlight.value(), 0.0, 1.0);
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

    /** Takes a click on a donor swatch; any other click passes to nothing. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.visible || !isMouseOver(event.x(), event.y())) {
            return false;
        }
        int end = Math.min(this.views.size(), this.firstShown + SHOWN_ROWS);
        for (int i = this.firstShown; i < end; i++) {
            int place = i - this.firstShown;
            int x = getX() + INSET_X + place / ROWS_PER_COLUMN * this.columnPitch;
            int y = getY() + INSET_Y + place % ROWS_PER_COLUMN * ROW_PITCH;
            if (clickSwatch(this.views.get(i), x, y + BAR_DOWN, event)) {
                playButtonClickSound(Minecraft.getInstance().getSoundManager());
                return true;
            }
        }
        return false;
    }

    /** Hands the colour of the swatch under a click on a row's bar to the page. */
    private boolean clickSwatch(RowView view, int x, int barY, MouseButtonEvent event) {
        if (event.y() < barY - 1 || event.y() >= barY - 1 + SWATCH_SIZE) {
            return false;
        }
        view.layOut(this.columnWidth);
        int left = 0;
        int previousEnd = x - DONOR_GAP;
        int roomAfter = swatchRoomOf(view);
        for (int j = 0; j < view.parts.length; j++) {
            int width = view.widths[j];
            List<Integer> colours = swatchColoursOf(view.row.parts().get(j));
            if (width > 0 && !colours.isEmpty()) {
                int count = colours.size();
                roomAfter -= swatchRoom(count);
                int start =
                        swatchesLeft(
                                x + left,
                                width,
                                count,
                                previousEnd,
                                x + this.columnWidth,
                                roomAfter);
                if (start == NO_ROOM) {
                    return false;
                }
                int swatch = (int) Math.floor((event.x() - start) / (SWATCH_SIZE + SWATCH_GAP));
                double inSwatch = event.x() - start - swatch * (SWATCH_SIZE + SWATCH_GAP);
                if (swatch >= 0 && swatch < count && inSwatch < SWATCH_SIZE) {
                    this.onSwatch.click(colours.get(swatch), swatch);
                    return true;
                }
                previousEnd = start + swatchesWidth(count);
            }
            if (width > 0) {
                left += width + PART_GAP;
            }
        }
        return false;
    }

    /**
     * Returns the swatch colours of a bar part, for the draw, the click and their room: a donor's
     * on its gains, or on its losses when it has no gain on any bar; else none.
     */
    List<Integer> swatchColoursOf(BarPart part) {
        boolean shows = part.percent() > 0 || !this.gaining.contains(part.key());
        return shows && part.key() instanceof EntityType<?> donor
                ? this.swatches.getOrDefault(donor, List.of())
                : List.of();
    }

    /** Keeps the panel out of the Tab order: it has no control. */
    @Override
    public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return null;
    }

    /**
     * Moves the bar parts and the highlight on by one frame.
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
                this.panelSprite,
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
        float highlight = highlightOf(view);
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
        graphics.text(
                font,
                view.valueText,
                x + this.columnWidth - view.valueWidth,
                y,
                view.valueColour,
                true);
        int barY = y + BAR_DOWN;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.trackSprite,
                x,
                barY,
                this.columnWidth,
                BAR_HEIGHT);
        view.layOut(this.columnWidth);
        int left = 0;
        for (int j = 0; j < view.parts.length; j++) {
            int width = view.widths[j];
            BarPart part = view.row.parts().get(j);
            part.colours().extractGradient(graphics, FILL, x + left, barY, width, BAR_HEIGHT);
            if (width > 0) {
                left += width + PART_GAP;
            }
        }
        extractSwatches(graphics, view, x, barY);
    }

    /** Draws each donor's swatches over its bar, after all parts, at their own places. */
    private void extractSwatches(GuiGraphicsExtractor graphics, RowView view, int x, int barY) {
        int left = 0;
        int previousEnd = x - DONOR_GAP;
        int roomAfter = swatchRoomOf(view);
        for (int j = 0; j < view.parts.length; j++) {
            int width = view.widths[j];
            List<Integer> colours = swatchColoursOf(view.row.parts().get(j));
            if (width > 0 && !colours.isEmpty()) {
                int count = colours.size();
                roomAfter -= swatchRoom(count);
                int start =
                        swatchesLeft(
                                x + left,
                                width,
                                count,
                                previousEnd,
                                x + this.columnWidth,
                                roomAfter);
                if (start == NO_ROOM) {
                    return;
                }
                for (int k = 0; k < count; k++) {
                    graphics.blitSprite(
                            RenderPipelines.GUI_TEXTURED,
                            SequencerWidgetLooks.SWATCH_BAND,
                            start + k * (SWATCH_SIZE + SWATCH_GAP),
                            barY - 1,
                            SWATCH_SIZE,
                            SWATCH_SIZE,
                            ARGB.opaque(colours.get(k)));
                }
                previousEnd = start + swatchesWidth(count);
            }
            if (width > 0) {
                left += width + PART_GAP;
            }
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

    /** What the page does with a click on a donor swatch. */
    @FunctionalInterface
    interface SwatchClick {
        /**
         * Takes a click on a donor swatch.
         *
         * @param rgb the swatch's colour, {@code 0xRRGGBB}
         * @param swatch 0 for the donor's first swatch, 1 for its second
         */
        void click(int rgb, int swatch);
    }

    /** A row with its value text, its moving parts, its highlight and its fitted name. */
    private static final class RowView {
        private final ExactSpring highlight = new ExactSpring(HIGHLIGHT_FADE, 0);
        private final Map<Object, ExactSpring> partsByKey = new HashMap<>();
        private Row row;
        private ExactSpring[] parts = new ExactSpring[0];

        /** The parts' sizes and widths of this frame, reused from frame to frame. */
        private double[] sizes = new double[0];

        private int[] widths = new int[0];
        private FittedText name = FittedText.EMPTY;
        private Component valueText = Component.empty();
        private int valueWidth;
        private int valueColour = ZERO_COLOUR;

        RowView(Row row) {
            this.row = row;
        }

        /** Takes the row of a new model: its value at once, its parts move to it. */
        void show(Row next, boolean marked) {
            this.row = next;
            this.valueText = valueText(next).copy().withStyle(ChatFormatting.BOLD);
            this.valueColour = next.random() ? ZERO_COLOUR : valueColour(next.percent());
            this.highlight.set(marked ? 1 : 0);
            int count = next.parts().size();
            this.parts = new ExactSpring[count];
            this.sizes = new double[count];
            this.widths = new int[count];
            for (int i = 0; i < count; i++) {
                BarPart part = next.parts().get(i);
                ExactSpring width =
                        this.partsByKey.computeIfAbsent(
                                part.key(), key -> new ExactSpring(VALUE_CHANGE, 0));
                width.set(Math.abs(part.percent()));
                this.parts[i] = width;
            }
        }

        /** Measures the value and fits the name beside it. */
        void fit(Font font, int columnWidth) {
            this.valueWidth = font.width(this.valueText);
            this.name =
                    FittedText.of(
                            nameOf(this.row.gene()),
                            columnWidth - this.valueWidth - NAME_GAP,
                            font,
                            false);
        }

        void step(double seconds) {
            this.highlight.step(seconds);
            for (ExactSpring part : this.parts) {
                part.step(seconds);
            }
        }

        /** Sets the parts' widths of this frame from their springs. */
        void layOut(int barWidth) {
            for (int i = 0; i < this.parts.length; i++) {
                this.sizes[i] = this.parts[i].value();
            }
            layOutParts(this.sizes, barWidth, this.widths);
        }
    }
}
