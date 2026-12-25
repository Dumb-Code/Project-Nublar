package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.Risk;
import net.dumbcode.projectnublar.api.dinosaur.TradeOffPairs;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.EditingConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The risk strip of the Edit tab, under the effect panel in both views ({@code risk} of the
 * approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}): "Hatch risk" with a
 * short bar from green through amber to red and its percent, and "Odd behavior" with its percent,
 * from {@link GenomeRisk}. The hover text gives the stat trade-off strength, and the smaller one
 * that an intelligence gain costs Composure ({@link TradeOffPairs}). It shows chances only: no text
 * names a behaviour. The {@link SummaryLine} puts the hatch risk and the gender choice on the
 * Synthesis tab (decision 19).
 *
 * <p>A percent shows its new number in the frame of the change (D303); each bar's fill moves to its
 * new width in about 0.15 s on the spring of a value change, and with reduced motion at once. The
 * page calls {@link #show} when its model changes, never per frame; the texts, the hover text and
 * the sprites are made there and in {@link #place}, so {@link #step} and the draw make no
 * allocation. Client thread only.
 */
final class RiskStrip extends AbstractWidget {
    /** The key of the "Hatch risk" label. */
    static final String HATCH_KEY = key("hatch");

    /** The key of the "Odd behavior" label. */
    static final String ODD_KEY = key("odd");

    /** The key of the hover text: "Stat trade-offs: 20% of each gain, 10% for Composure". */
    static final String TRADE_OFF_KEY = key("trade_off");

    /** The key of the strip for the screen reader: "Hatch risk 13%, odd behavior 3%". */
    static final String NARRATION_KEY = key("narration");

    /** The key of the Synthesis tab's line: "Risk 14% · Male". */
    static final String SUMMARY_KEY = key("summary");

    /** The key of the first of the Synthesis tab's two lines for an unsure pick: "Risk 14%". */
    static final String SUMMARY_RISK_KEY = key("summary_risk");

    /** The start of the key of a gender choice's name: "…gender.male" is "Male". */
    static final String GENDER_KEY = "gui." + Constants.MODID + ".sequencer.edit.gender.";

    /** The chance that fills a bar: the mock-up's {@code 28 * v / 30}. */
    static final double FULL_BAR_PERCENT = 30.0;

    private static final Identifier TRACK = Constants.modLoc("sequencer/edit/risk_track");
    private static final Identifier FILL = Constants.modLoc("sequencer/edit/risk_fill");

    /** The white strip that the odd behaviour bar tints green. */
    private static final Identifier ODD_FILL = Constants.modLoc("sequencer/edit/effect_fill");

    private static final ExactSpring.Tuning VALUE_CHANGE = new ExactSpring.Tuning(900, 1);
    private static final double PERCENT = 100.0;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    // The places of the mock-up from the strip's left top corner (105, 186). A long odd behaviour
    // percent moves left, with its bar.
    private static final int HATCH_LABEL_X = 3;
    private static final int TEXT_Y = 1;
    private static final int HATCH_BAR_X = 56;
    private static final int BAR_Y = 3;
    private static final int HATCH_BAR_WIDTH = 28;
    private static final int BAR_HEIGHT = 3;
    private static final int HATCH_PERCENT_X = 88;
    private static final int ODD_LABEL_X = 113;
    private static final int ODD_BAR_X = 187;
    private static final int ODD_BAR_WIDTH = 10;
    private static final int ODD_PERCENT_X = 200;

    /** The least room between the odd behaviour bar and its percent. */
    private static final int ODD_BAR_GAP = 2;

    private static final int LABEL_GAP = 1;

    private final ExactSpring hatch = new ExactSpring(VALUE_CHANGE, 0);
    private final ExactSpring odd = new ExactSpring(VALUE_CHANGE, 0);
    private Risk risk = new Risk(0, 0, 0);
    private FittedText hatchLabel = FittedText.EMPTY;
    private FittedText oddLabel = FittedText.EMPTY;
    private Component hatchText = percentText(0);
    private Component oddText = percentText(0);
    private Component tradeOff = tradeOffText(this.risk, RiskCoefficients.DEFAULTS);
    private @Nullable Font font;
    private int oddPercentX = ODD_PERCENT_X;
    private Identifier trackSprite = TRACK;
    private int dimText = ContrastLevel.STANDARD.dimText();

    /** False until the first frame after {@link #place}, which shows the chances at rest. */
    private boolean stepped;

    /** Makes an empty strip of no size, hidden until the page places and shows it. */
    RiskStrip() {
        super(0, 0, 0, 0, Component.translatable(HATCH_KEY));
        this.visible = false;
    }

    private static String key(String name) {
        return "gui." + Constants.MODID + ".sequencer.edit.risk." + name;
    }

    /**
     * Returns the width of a bar's fill for a chance: the bar is full at {@value #FULL_BAR_PERCENT}
     * % and above.
     *
     * @param chance the chance, 0 to 1
     * @param barWidth the bar's width in GUI pixels
     */
    static int fillWidth(double chance, int barWidth) {
        int wanted = (int) Math.round(barWidth * chance * PERCENT / FULL_BAR_PERCENT);
        return Math.clamp(wanted, 0, barWidth);
    }

    /**
     * Returns a chance as a whole percent text, "13%".
     *
     * @param chance the chance, 0 to 1
     */
    static Component percentText(double chance) {
        return Component.literal(wholePercent(chance) + "%");
    }

    /**
     * Returns the place of the odd behaviour percent: the mock-up's, or as far left of it as the
     * percent needs to end inside the strip.
     *
     * @param stripWidth the strip's width in GUI pixels
     * @param percentWidth the width of the percent's text
     */
    static int oddPercentX(int stripWidth, int percentWidth) {
        return Math.min(ODD_PERCENT_X, stripWidth - percentWidth);
    }

    /**
     * Returns the place of the odd behaviour bar: the mock-up's, or left of a percent that would
     * cover it.
     *
     * @param percentX the place of the percent ({@link #oddPercentX})
     */
    static int oddBarX(int percentX) {
        return Math.min(ODD_BAR_X, percentX - ODD_BAR_GAP - ODD_BAR_WIDTH);
    }

    private static int wholePercent(double chance) {
        return (int) Math.round(chance * PERCENT);
    }

    /**
     * Returns the hover text of the strip: "Stat trade-offs: 20% of each gain, 10% for Composure".
     * The first percent is the trade-off strength; the second is the strength times the weight of
     * the intelligence-to-Composure trade-off ({@link TradeOffPairs.Weight#INTELLIGENCE_STRESS}),
     * from the same risk numbers that the gene values use.
     *
     * @param risk the genome's risk
     * @param coefficients the risk numbers of the model ({@code EditModel.Sources#risk})
     */
    static Component tradeOffText(Risk risk, RiskCoefficients coefficients) {
        double strength = risk.tradeOffStrength();
        double composure = strength * TradeOffPairs.Weight.INTELLIGENCE_STRESS.factor(coefficients);
        return Component.translatable(
                TRADE_OFF_KEY, wholePercent(strength), wholePercent(composure));
    }

    /**
     * Returns what the screen reader says of the strip: "Hatch risk 13%, odd behavior 3%".
     *
     * @param risk the genome's risk
     */
    static Component narration(Risk risk) {
        return Component.translatable(
                NARRATION_KEY,
                wholePercent(risk.failureChance()),
                wholePercent(risk.abnormalChance()));
    }

    /**
     * Returns the Synthesis tab's lines: the hatch risk and the gender choice, "Risk 14% · Male". A
     * Male or Female that is not sure says so with the words of the gene control, on a line of its
     * own: "Risk 14%" and "Male, 30% random" (D906).
     *
     * @param risk the genome's risk
     * @param genome the genome that synthesis prints
     * @param gates the editing values
     * @return one line or two; immutable
     */
    static List<Component> summary(Risk risk, DinoData genome, EditGates gates) {
        GenderChoice choice = genome.genderChoice();
        int percent = wholePercent(risk.failureChance());
        MutableComponent gender = Component.translatable(GENDER_KEY + choice.getSerializedName());
        if (choice == GenderChoice.RANDOM || genome.genderSure()) {
            return List.of(Component.translatable(SUMMARY_KEY, percent, gender));
        }
        return List.of(
                Component.translatable(SUMMARY_RISK_KEY, percent),
                gender.append(", ").append(GeneControl.unsureText(gates)));
    }

    /**
     * Places the strip: the page's box of the risk strip. Call it when the page places its parts,
     * on open and on resize; the next frame shows the chances at rest.
     *
     * @param box the strip's box in GUI pixels on the screen
     * @param font the screen's font
     * @param contrast the player's contrast level
     */
    void place(ScreenRectangle box, Font font, ContrastLevel contrast) {
        setRectangle(box.width(), box.height(), box.left(), box.top());
        this.font = font;
        this.trackSprite = contrast.sprite(TRACK);
        this.dimText = contrast.dimText();
        this.hatchLabel =
                FittedText.of(
                        Component.translatable(HATCH_KEY),
                        HATCH_BAR_X - HATCH_LABEL_X - LABEL_GAP,
                        font,
                        false);
        // The label keeps its text while the percent changes, so it leaves the room of 100 %.
        int leftmostBar = oddBarX(oddPercentX(box.width(), font.width(percentText(1))));
        this.oddLabel =
                FittedText.of(
                        Component.translatable(ODD_KEY),
                        leftmostBar - ODD_LABEL_X - LABEL_GAP,
                        font,
                        false);
        placeOddPercent(font);
        this.stepped = false;
    }

    private void placeOddPercent(Font shownFont) {
        this.oddPercentX = oddPercentX(getWidth(), shownFont.width(this.oddText));
    }

    /**
     * Shows the risk of a new model: the percents and the hover text at once, the bars' fills move
     * to it.
     *
     * @param next the genome's risk
     * @param coefficients the risk numbers of the model, for the hover text
     */
    void show(Risk next, RiskCoefficients coefficients) {
        this.risk = next;
        this.hatch.set(next.failureChance());
        this.odd.set(next.abnormalChance());
        this.hatchText = percentText(next.failureChance());
        this.oddText = percentText(next.abnormalChance());
        if (this.font != null) {
            placeOddPercent(this.font);
        }
        this.tradeOff = tradeOffText(next, coefficients);
        setMessage(narration(next));
    }

    /** Returns the hatch risk percent that the strip shows at this frame. */
    Component hatchText() {
        return this.hatchText;
    }

    /** Returns the odd behaviour percent that the strip shows at this frame. */
    Component oddText() {
        return this.oddText;
    }

    /**
     * Moves the bars' fills on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     */
    void step(double stepSeconds) {
        double seconds = this.stepped ? stepSeconds : Double.POSITIVE_INFINITY;
        this.stepped = true;
        this.hatch.step(seconds);
        this.odd.step(seconds);
    }

    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Font shownFont = this.font;
        if (shownFont == null) {
            return;
        }
        int x = getX();
        int y = getY();
        int dim = this.dimText;
        graphics.text(shownFont, this.hatchLabel.shown(), x + HATCH_LABEL_X, y + TEXT_Y, dim, true);
        extractBar(graphics, x + HATCH_BAR_X, y + BAR_Y, HATCH_BAR_WIDTH);
        int hatchFill = fillWidth(this.hatch.value(), HATCH_BAR_WIDTH);
        if (hatchFill > 0) {
            // The fill is a cut of the one green-to-red strip, so its end colour tells the size.
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    FILL,
                    HATCH_BAR_WIDTH,
                    BAR_HEIGHT,
                    0,
                    0,
                    x + HATCH_BAR_X,
                    y + BAR_Y,
                    hatchFill,
                    BAR_HEIGHT);
        }
        graphics.text(
                shownFont,
                this.hatchText,
                x + HATCH_PERCENT_X,
                y + TEXT_Y,
                SequencerWidgetLooks.NEXT_COLOUR,
                true);
        graphics.text(shownFont, this.oddLabel.shown(), x + ODD_LABEL_X, y + TEXT_Y, dim, true);
        int oddBarX = x + oddBarX(this.oddPercentX);
        extractBar(graphics, oddBarX, y + BAR_Y, ODD_BAR_WIDTH);
        int oddFill = fillWidth(this.odd.value(), ODD_BAR_WIDTH);
        if (oddFill > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    ODD_FILL,
                    oddBarX,
                    y + BAR_Y,
                    oddFill,
                    BAR_HEIGHT,
                    SequencerWidgetLooks.GAIN);
        }
        graphics.text(shownFont, this.oddText, x + this.oddPercentX, y + TEXT_Y, TEXT_COLOUR, true);
    }

    private void extractBar(GuiGraphicsExtractor graphics, int x, int y, int width) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, this.trackSprite, x, y, width, BAR_HEIGHT);
    }

    /**
     * Returns the hover text of the strip under the pointer: the whole text of a cut label, else
     * the stat trade-off strength; null off the strip.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        boolean over =
                this.visible
                        && mouseX >= getX()
                        && mouseX < getRight()
                        && mouseY >= getY()
                        && mouseY < getBottom();
        if (!over) {
            return null;
        }
        int x = mouseX - getX();
        if (this.hatchLabel.cut() && x >= HATCH_LABEL_X && x < HATCH_BAR_X) {
            return this.hatchLabel.full();
        }
        if (this.oddLabel.cut() && x >= ODD_LABEL_X && x < ODD_BAR_X) {
            return this.oddLabel.full();
        }
        return this.tradeOff;
    }

    /** Takes no click: the strip only shows chances. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return false;
    }

    /** Keeps the strip out of the Tab order: it has no control. */
    @Override
    public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return null;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        output.add(NarratedElementType.HINT, this.tradeOff);
    }

    /**
     * The line of the Synthesis tab at its top right: the hatch risk and the gender choice of the
     * genome that Begin prints ({@link #genomeOfBegin}), "Risk 14% · Male" (decision 19), in two
     * lines while the choice is not sure ({@link #summary}). It fits between the Begin button and
     * the page's right edge (D353) and works the genome out again only when the stored genome, the
     * drive, the server's view or the picked dinosaur changes ({@link #hasNewSources}). Client
     * thread only.
     */
    static final class SummaryLine {
        /** The right end of the line from the page's left edge: the mock-up's x 343. */
        private static final int RIGHT = 343;

        /** The top of the line from the page's top edge: the mock-up's y 22. */
        private static final int TOP = 22;

        /** The top of the first of two lines: they end above the bone matter slot at y 36. */
        private static final int TWO_LINES_TOP = 20;

        /** The step to the second line: a line of letters and a 1 px gap. */
        private static final int LINE_STEP = 8;

        /**
         * The room of the line: from 4 px right of the Begin button (x 125 to 225 of the page) to
         * its right end.
         */
        static final int MAX_WIDTH = RIGHT - 229;

        private @Nullable DinoData shownGenome;
        private @Nullable DriveData shownDrive;

        /** A reload of the editing values or of the gene data gives a new view. */
        private @Nullable EditViewPayload shownView;

        private @Nullable EntityType<?> shownPick;
        private final List<FittedText> lines = new ArrayList<>(2);

        /**
         * Draws the line of the Sequencer that a menu shows; nothing while its block is gone, or
         * while Begin has no dinosaur to print.
         *
         * @param graphics the graphics of the frame
         * @param font the screen's font
         * @param menu the Sequencer's menu
         * @param picked the dinosaur that the screen sends with Begin, or null for none
         * @param left the left edge of the page
         * @param top the top edge of the page
         */
        void extract(
                GuiGraphicsExtractor graphics,
                Font font,
                SequencerMenu menu,
                @Nullable EntityType<?> picked,
                int left,
                int top) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null
                    || !(level.getBlockEntity(menu.pos())
                            instanceof SequencerBlockEntity sequencer)) {
                return;
            }
            DinoData stored = sequencer.getDinoData();
            DriveData drive = EditModel.Sources.driveIn(menu.storageSlot.getItem());
            if (hasNewSources(stored, drive, picked)) {
                makeLines(stored, drive, picked, font);
            }
            int y = top + (this.lines.size() > 1 ? TWO_LINES_TOP : TOP);
            for (FittedText line : this.lines) {
                graphics.text(
                        font,
                        line.shown(),
                        left + RIGHT - line.width(),
                        y,
                        MotionSettings.contrast().dimText(),
                        true);
                y += LINE_STEP;
            }
        }

        /**
         * Notes what the line follows from, and returns true when it is not what the line shows. In
         * most frames they are the same objects. A sync gives new objects that can be equal, such
         * as after a dye on the Sequencer.
         *
         * @param stored the Sequencer's stored Edit data
         * @param drive the drive in the slot
         * @param picked the dinosaur that the screen sends with Begin, or null for none
         */
        boolean hasNewSources(DinoData stored, DriveData drive, @Nullable EntityType<?> picked) {
            EditViewPayload view = EditView.current();
            if (stored == this.shownGenome
                    && drive == this.shownDrive
                    && view == this.shownView
                    && picked == this.shownPick) {
                return false;
            }
            boolean isNew =
                    !stored.equals(this.shownGenome)
                            || !drive.equals(this.shownDrive)
                            || !Objects.equals(view, this.shownView)
                            || picked != this.shownPick;
            this.shownGenome = stored;
            this.shownDrive = drive;
            this.shownView = view;
            this.shownPick = picked;
            return isNew;
        }

        private void makeLines(
                DinoData stored, DriveData drive, @Nullable EntityType<?> picked, Font font) {
            this.lines.clear();
            DinoData genome =
                    genomeOfBegin(
                            stored, picked, base -> EditContext.of(drive, factsOf(base, stored)));
            if (genome == null) {
                return;
            }
            EditingConfig editing = NublarConfig.editing();
            Risk risk = GenomeRisk.evaluate(genome, editing.risk());
            for (Component line : summary(risk, genome, editing.gates())) {
                this.lines.add(FittedText.of(line, MAX_WIDTH, font, false));
            }
        }

        /**
         * Returns the facts of a base species, with the variants of the Edit tab's view when the
         * view is of that species: it is of the Sequencer's stored genome (F1.5b Task 25).
         */
        private static BaseSpecies factsOf(@Nullable EntityType<?> base, DinoData stored) {
            boolean ofBase = base != null && base == stored.getBaseDino();
            return EditPage.baseSpecies(base, ofBase ? EditView.current() : null, BaseSpecies::of);
        }

        /**
         * Returns the genome that Begin prints from the stored Edit data, by the server's rules:
         * the one of {@link EditRules#genomeToPrint}, or, when the run takes the drive's own
         * dinosaur and not the base of the Edit data ({@link DefaultBase#forEdits}), a clean genome
         * of it.
         *
         * @param stored the Sequencer's stored Edit data
         * @param picked the dinosaur that the screen sends with Begin, or null for none
         * @param contextOf gives the context of the drive in the slot for a base species, or for
         *     null
         * @return the genome, which can be {@code stored} itself, so the caller must not change it;
         *     null when there is no base and the drive has no DNA of one, or too little to clone it
         */
        static @Nullable DinoData genomeOfBegin(
                DinoData stored,
                @Nullable EntityType<?> picked,
                Function<@Nullable EntityType<?>, EditContext> contextOf) {
            EditContext context = contextOf.apply(stored.getBaseDino());
            EntityType<?> base =
                    DefaultBase.forEdits(
                            stored,
                            context.drive(),
                            type -> contextOf.apply(type).base().dinosaur(),
                            context.gates(),
                            picked);
            if (context.base().dinosaur() && base == stored.getBaseDino()) {
                return EditRules.genomeToPrint(stored, context);
            }
            // Begin asks for DNA of the base also with a clone threshold of 0.
            if (base == null || context.drive().speciesHundredths(base) <= 0) {
                return null;
            }
            DinoData clean = DefaultBase.cleanGenome(base);
            // The check refuses a base below the clone threshold, as the server does at Begin.
            return EditRules.check(clean, contextOf.apply(base)) == EditVerdict.OK ? clean : null;
        }
    }
}
