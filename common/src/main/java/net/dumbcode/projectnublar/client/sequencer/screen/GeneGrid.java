package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.sequencer.screen.GeneGridLayout.Bar;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The chromosome bars of drawEA. A pick opens a control and never edits the genome. Client thread.
 */
final class GeneGrid extends AbstractWidget {
    static final String KEY = "gui." + Constants.MODID + ".sequencer.edit.advanced.";
    static final Identifier HOVER = Constants.modLoc("sequencer/edit/gene_bar_hover");

    /**
     * The DNA percent that opens the Phenotype gene and the crest list ({@link EditRules#isOpen}).
     */
    static final int PHENOTYPE_DNA = 100;

    private static final Identifier LOCKED = Constants.modLoc("sequencer/edit/gene_bar");
    private static final Identifier OPEN = Constants.modLoc("sequencer/edit/gene_bar_open");
    private static final Identifier SELECTED = Constants.modLoc("sequencer/edit/gene_bar_selected");
    private static final Identifier STRIP = Constants.modLoc("sequencer/edit/group_strip");
    private static final Identifier DOT = Constants.modLoc("sequencer/edit/variant_dot");
    private static final List<Bar> BARS = GeneGridLayout.BARS;
    private static final Component TITLE =
            Component.translatable("gui.projectnublar.sequencer.list.genes");
    private static final Component KEY_TEXT = Component.translatable(KEY + "legend");

    private final Consumer<Bar> open;
    private final Component[] tips = new Component[BARS.size()];
    private final boolean[] unlocked = new boolean[BARS.size()];
    private @Nullable Bar picked;
    private @Nullable EditModel model;
    private int cursor;
    private int left;
    private int top;
    private int dim;
    private FittedText title = FittedText.EMPTY;
    private FittedText legend = FittedText.EMPTY;

    GeneGrid(Consumer<Bar> open) {
        super(0, 0, 90, 150, TITLE);
        this.open = open;
        this.visible = false;
    }

    void place(int left, int top, Font font, ContrastLevel contrast) {
        this.left = left;
        this.top = top;
        this.dim = contrast.dimText();
        setPosition(left + 9, top + 26);
        this.title = FittedText.of(TITLE, 86, font, false);
        this.legend = FittedText.of(KEY_TEXT, 80, font, false);
    }

    /**
     * Returns the count of the edit slots in use, "2 of 3 edits used".
     *
     * @param model the shown model
     */
    static Component usage(EditModel model) {
        return Component.translatable(KEY + "used", model.editsUsed(), model.editSlots());
    }

    /** Returns the name of a bar for the species of a model. */
    static Component name(Bar bar, EditModel model) {
        return isCrest(bar, model) ? Component.translatable(KEY + "crest") : name(bar);
    }

    static Component name(Bar bar) {
        if (bar.gene() != null) {
            return Component.translatable("gene." + Constants.MODID + "." + bar.gene().name());
        }
        return Component.translatable(KEY + bar.look().name().toLowerCase(Locale.ROOT));
    }

    /** Whether the bar of the horn set offers the crests of the species instead. */
    private static boolean isCrest(Bar bar, EditModel model) {
        return bar.look() == LookChoice.HORN_SET && model.sources().base().hasCrests();
    }

    /** Returns the full name of a gene for its tooltip, such as "Stomach capacity" for Stomach. */
    static Component fullName(Genes.Gene gene) {
        return Component.translatable("gene." + Constants.MODID + "." + gene.name() + ".full");
    }

    /**
     * Returns why the bar of a gene that the picked named variant sets is locked (D800), "Set by
     * Blue"; null for any other bar.
     */
    private static @Nullable Component setBy(Bar bar, EditModel model) {
        if (bar.gene() == null || !model.namedVariantGenes().containsKey(bar.gene())) {
            return null;
        }
        DinoData genome = model.candidate();
        String id = genome.lookChoices().phenotype().namedVariant().orElseThrow();
        return Component.translatable(
                KEY + "named_variant.set_by",
                VariantPicks.namedVariantName(genome.getBaseDino(), id));
    }

    /** Returns the tooltip of a bar that opens: the full name of a gene, or the name of a look. */
    private static Component openTip(Bar bar, EditModel model) {
        return bar.gene() != null ? fullName(bar.gene()) : name(bar, model);
    }

    /**
     * Returns true when a bar opens its control, by the rules of the server's check alone: a gene
     * by the model's open genes, a look list by {@link EditRules#isOpen}. The horn lists open at a
     * DNA share of their own, which can be below the edit threshold.
     */
    static boolean editable(Bar bar, EditModel model) {
        return bar.gene() != null
                ? model.isGeneOpen(bar.gene()) && !model.namedVariantGenes().containsKey(bar.gene())
                : bar.look() != null && model.isLookOpen(bar.look());
    }

    static Component reason(Bar bar, EditModel model) {
        var gates = model.sources().gates();
        Genes.Gene gene = bar.gene();
        Component setBy = setBy(bar, model);
        if (setBy != null) {
            return setBy;
        }
        if (isCrest(bar, model)) {
            return needs(name(bar, model), PHENOTYPE_DNA);
        }
        if (bar.look() == LookChoice.HORN_SET
                || bar.look() == LookChoice.HORN_COLOUR
                || bar.look() == LookChoice.YELLOW_TIPS) {
            return needs(name(bar, model), gates.hornListThreshold());
        }
        if (!EditRules.canEdit(model.baseDnaPercent(), gates)) {
            return needs(name(bar, model), gates.editThreshold());
        }
        if (gene != null
                && gene.attackOrDefense()
                && !EditRules.canEditAttackDefense(model.baseDnaPercent(), gates)) {
            return needs(name(bar, model), gates.attackDefenseThreshold());
        }
        if (bar.look() == LookChoice.PHENOTYPE) {
            return needs(name(bar, model), PHENOTYPE_DNA);
        }
        if (gene != null && model.gainsNothing(gene)) {
            return Component.translatable(KEY + "no_jump", name(bar, model));
        }
        return Component.translatable(KEY + "locked", name(bar, model));
    }

    /** Returns the text of a control that opens at more DNA, "Horn set · needs 75% DNA". */
    static Component needs(Component name, int percent) {
        return Component.translatable(KEY + "needs", name, percent);
    }

    void show(EditModel model) {
        this.model = model;
        for (Bar bar : BARS) {
            int index = bar.index();
            boolean listed =
                    bar.gene() != null
                            || (bar.look() != null && ChoiceList.hasEntries(bar.look(), model));
            this.unlocked[index] = listed && editable(bar, model);
            this.tips[index] =
                    !listed
                            ? null
                            : this.unlocked[index] ? openTip(bar, model) : reason(bar, model);
        }
        announce();
    }

    void pick(Bar bar) {
        if (!canOpen(bar)) {
            return;
        }
        this.cursor = bar.index();
        this.open.accept(bar);
        // Closing the previous control clears its pick, so publish the new one afterwards.
        this.picked = bar;
        announce();
    }

    void closePrevious(Bar next, Runnable closeGene) {
        if (this.picked != null && this.picked != next) {
            closeGene.run();
        }
    }

    boolean canOpen(Bar bar) {
        // D811 keeps Variant readable between the edit gate and the whole-set gate.
        return this.unlocked[bar.index()]
                || (bar.look() == LookChoice.PHENOTYPE
                        && this.tips[bar.index()] != null
                        && this.model != null
                        && EditRules.canEdit(
                                this.model.baseDnaPercent(), this.model.sources().gates()));
    }

    void clearPick() {
        this.picked = null;
    }

    @Nullable
    Bar picked() {
        return this.picked;
    }

    Identifier sprite(Bar bar) {
        if (this.picked == bar) {
            return SELECTED;
        }
        return this.unlocked[bar.index()] ? OPEN : LOCKED;
    }

    private @Nullable Bar at(double mouseX, double mouseY) {
        double x = mouseX - this.left - 11;
        double y = mouseY - this.top - 38;
        if (x < 0 || y < 0 || x >= 84 || y >= 120 || x % 21 >= 20) {
            return null;
        }
        int index = (int) y / 6 * GeneGridLayout.COLUMNS + (int) x / 21;
        return this.tips[index] == null ? null : BARS.get(index);
    }

    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        if (!this.visible || !isMouseOver(mouseX, mouseY)) {
            return null;
        }
        Bar hovered = at(mouseX, mouseY);
        if (hovered != null) {
            return this.tips[hovered.index()];
        }
        if (this.legend.cut() && mouseY >= this.top + 165) {
            return this.legend.full();
        }
        return this.title.cut() && mouseY < this.top + 38 ? this.title.full() : null;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        Bar bar = at(event.x(), event.y());
        if (bar != null) {
            pick(bar);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive()) {
            return false;
        }
        if (event.isSelection()) {
            pick(BARS.get(this.cursor));
            return true;
        }
        int step =
                event.isLeft()
                        ? -1
                        : event.isRight()
                                ? 1
                                : event.isUp()
                                        ? -GeneGridLayout.COLUMNS
                                        : event.isDown() ? GeneGridLayout.COLUMNS : 0;
        if (step != 0) {
            for (int i = this.cursor + step; i >= 0 && i < BARS.size(); i += step) {
                if (this.tips[i] != null) {
                    this.cursor = i;
                    announce();
                    return true;
                }
            }
        }
        return false;
    }

    private void announce() {
        Component tip = this.tips[this.cursor];
        setMessage(tip == null ? TITLE : tip);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    void extract(
            GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY, boolean keyboard) {
        if (!this.visible) {
            return;
        }
        Bar hover = keyboard && isFocused() ? BARS.get(this.cursor) : at(mouseX, mouseY);
        graphics.text(font, this.title.shown(), this.left + 12, this.top + 28, this.dim, true);
        for (int i = 0; i < BARS.size(); i++) {
            Bar bar = BARS.get(i);
            drawBar(graphics, bar, bar == hover);
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                DOT,
                this.left + 12,
                this.top + 166,
                5,
                5,
                SequencerWidgetLooks.ISOLATED);
        graphics.text(font, this.legend.shown(), this.left + 20, this.top + 165, this.dim, true);
    }

    private void drawBar(GuiGraphicsExtractor graphics, Bar bar, boolean hover) {
        int x = this.left + bar.x();
        int y = this.top + bar.y();
        if (bar.index() % GeneGridLayout.BAND == 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, STRIP, x - 3, y, 1, 21, bar.colour());
        }
        Identifier sprite = sprite(bar);
        if (sprite == OPEN) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x - 2, y - 2, 22, 7);
        } else if (sprite == SELECTED) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x - 1, y - 1, 20, 5);
        } else {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    sprite,
                    x,
                    y,
                    18,
                    3,
                    ARGB.multiplyAlpha(bar.colour(), 0.32F));
        }
        if (hover && sprite != SELECTED) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOVER, x - 1, y - 1, 20, 5);
        }
    }

    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // The page draws the grid with the frame's font and input mode.
    }
}
