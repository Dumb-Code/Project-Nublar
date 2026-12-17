package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The card of the selected gene in the Isolated view: its name and its state ("Locked" or
 * "Isolated"), the animals that it needs ({@link DonorList}) and the next step. The next step is
 * the animal nearest to 100 %, or for an isolated gene a line that opens the Edit tab. The places,
 * colours and springs are those of {@code drawIso} in the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. In the narrow frame ({@code drawIsoN}) the
 * card fills the width, and the link back to the list has the room above the name ({@link
 * BackLink}).
 *
 * <p>The card makes its texts when the gene or the drive data changes, not in each frame. Client
 * thread only.
 */
final class GeneCard {
    private static final String KEY = "gui." + Constants.MODID + ".sequencer.gene.";
    private static final Component LOCKED = Component.translatable(KEY + "locked");
    private static final Component ISOLATED = Component.translatable(KEY + "isolated");
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private static final int TEXT_HEIGHT = 9;
    private static final int NAME_GAP = 4;

    /** The places from the top of the name. */
    private static final int HINT_STEP = 13;

    private static final int UPPER_LINE_STEP = 24;

    /** The places from the lower line. */
    private static final int NEXT_STEP = 6;

    private static final int LINK_STEP = 3;

    /** The room of the link's click box left of its text. */
    private static final int LINK_ROOM = 3;

    /** The badge at the right of the name; it has 4 px of room, and a lock when it is locked. */
    private static final int BADGE_STEP = -2;

    private static final int BADGE_HEIGHT = 11;
    private static final int BADGE_ROOM = 4;
    private static final int BADGE_TEXT_WIDTH = 60;
    private static final int LOCK_SIZE = 5;
    private static final int LOCK_STEP_Y = 1;
    private static final int LOCK_STEP = 7;

    private final DonorList animals = new DonorList();
    private final TextButton editLink;

    /** How purple the card is: 0 for a locked gene, 1 for an isolated one. */
    private final ExactSpring isolation = new ExactSpring(SequencerWidgetLooks.COLOUR_CHANGE, 0);

    private final ExactSpring badgeWidth = new ExactSpring(ExactSpring.MARKER, 0);
    private Places places = Places.WIDE;
    private int x;
    private int y;
    private Identifier panel = SequencerSprites.CARD_PANEL;
    private Identifier lockedBadge = SequencerSprites.BADGE_LOCKED;
    private int dimColour = ContrastLevel.STANDARD.dimText();
    private int lineColour = ContrastLevel.STANDARD.line();
    private @Nullable GeneProgress progress;

    /** False until the first gene shows, which has no motion. */
    private boolean shown;

    private boolean isolated;
    private FittedText name = FittedText.EMPTY;

    /** The name again, for its tooltip: the same object each frame, so it is wrapped once. */
    private FittedText nameTip = FittedText.EMPTY;

    private FittedText badge = FittedText.EMPTY;
    private FittedText hint = FittedText.EMPTY;
    private FittedText next = FittedText.EMPTY;

    /**
     * Makes a card with no gene.
     *
     * @param openEditTab opens the Edit tab
     */
    GeneCard(Runnable openEditTab) {
        this.editLink =
                new TextButton(Component.translatable(KEY + "edit"), LINK_ROOM, openEditTab);
    }

    /** Returns the list of the animals, a widget of the screen. */
    DonorList animals() {
        return this.animals;
    }

    /** Returns the line that opens the Edit tab, a widget of the screen. */
    TextButton editLink() {
        return this.editLink;
    }

    /**
     * Places the card and takes the player's contrast level. Call it when the screen places its
     * parts, on open and on resize.
     *
     * @param x the left edge of the panel in GUI pixels
     * @param y the top edge of the panel in GUI pixels
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     * @param font the screen's font
     */
    void place(int x, int y, boolean narrow, ContrastLevel contrast, Font font) {
        this.places = narrow ? Places.NARROW : Places.WIDE;
        this.x = x;
        this.y = y;
        this.panel = contrast.sprite(SequencerSprites.CARD_PANEL);
        this.lockedBadge = contrast.sprite(SequencerSprites.BADGE_LOCKED);
        this.dimColour = contrast.dimText();
        this.lineColour = contrast.line();
        int textX = x + this.places.textX;
        this.animals.place(textX, upperLineY() + 1, narrow, contrast);
        this.editLink.setRectangle(
                this.places.linkWidth,
                TextButton.HEIGHT,
                textX - LINK_ROOM,
                y + this.places.lowerLineY + LINK_STEP);
        this.editLink.fit(this.places.textWidth, font);
        // The font can be another one: the next frame cuts the texts again.
        this.progress = null;
    }

    private int upperLineY() {
        return this.y + this.places.nameY + UPPER_LINE_STEP;
    }

    /** Makes the next gene show with no motion, because the card was not on the screen. */
    void startAgain() {
        this.progress = null;
        this.shown = false;
    }

    /**
     * Shows a gene from this frame on. The same gene and data do nothing.
     *
     * @param gene what the drive has of the gene, or null for none
     * @param font the screen's font
     */
    void show(@Nullable GeneProgress gene, Font font) {
        if (gene == null || gene == this.progress) {
            return;
        }
        this.progress = gene;
        this.isolated = gene.isIsolated();
        this.badge =
                FittedText.of(this.isolated ? ISOLATED : LOCKED, BADGE_TEXT_WIDTH, font, false);
        int textWidth = this.places.textWidth;
        int width = this.badge.width() + 2 * BADGE_ROOM + (this.isolated ? 0 : LOCK_STEP);
        this.name = FittedText.of(gene.name(), textWidth - width - NAME_GAP, font, true);
        this.nameTip = withFullName(this.name, GeneGrid.fullName(gene.gene()));
        this.hint = FittedText.of(hintOf(gene), textWidth, font, false);
        this.next = FittedText.of(nextStepOf(gene), textWidth, font, false);
        this.animals.show(gene, font::width);
        this.badgeWidth.set(width);
        this.isolation.set(this.isolated ? 1 : 0);
        if (!this.shown) {
            this.shown = true;
            this.badgeWidth.snap(width);
            this.isolation.snap(this.isolated ? 1 : 0);
        }
    }

    /**
     * Returns the name with its full name to show in the tooltip. It counts as cut when the full
     * name differs from the shown one, so a short name has a tooltip too.
     *
     * @param name the name as the card shows it
     * @param fullName the full name of the gene
     */
    static FittedText withFullName(FittedText name, Component fullName) {
        boolean saysMore = !fullName.getString().equals(name.shown().getString());
        return new FittedText(fullName, name.shown(), name.width(), saysMore);
    }

    private static Component hintOf(GeneProgress gene) {
        if (gene.needsFishColours()) {
            return Component.translatable(KEY + "colours");
        }
        return Component.translatable(KEY + (gene.needs().isEmpty() ? "no_animal" : "animals"));
    }

    /** Returns the next step of a gene that is not isolated; empty when there is none. */
    private static Component nextStepOf(GeneProgress gene) {
        GeneProgress.Need need = gene.next();
        if (need == null) {
            return Component.empty();
        }
        return Component.translatable(
                KEY + (gene.needsFishColours() ? "next_colour" : "next"), need.name());
    }

    /** Returns true while the line that opens the Edit tab belongs on the card. */
    boolean showsEditLink() {
        return this.progress != null && this.isolated;
    }

    /**
     * Draws the card with its animals.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param stepSeconds the time since the last frame in seconds
     * @param panelAlpha the alpha of the panel, 0 to 1
     * @param artAlpha the alpha of the other art, 0 to 1; the text keeps its full alpha
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            double stepSeconds,
            float panelAlpha,
            float artAlpha) {
        this.isolation.step(stepSeconds);
        this.badgeWidth.step(stepSeconds);
        float purple = (float) this.isolation.value();
        extractPanel(graphics, purple, panelAlpha);
        GeneProgress gene = this.progress;
        if (gene == null) {
            return;
        }
        int textX = this.x + this.places.textX;
        int nameY = this.y + this.places.nameY;
        graphics.text(
                font,
                this.name.shown(),
                textX,
                nameY,
                SequencerWidgetLooks.mix(purple, TEXT_COLOUR, SequencerWidgetLooks.ISOLATED),
                true);
        extractBadge(graphics, font, purple, artAlpha);
        graphics.text(font, this.hint.shown(), textX, nameY + HINT_STEP, this.dimColour, true);
        if (gene.needs().isEmpty()) {
            return;
        }
        int line = ARGB.multiplyAlpha(this.lineColour, artAlpha);
        int lineRight = textX + this.places.textWidth;
        int lowerLineY = this.y + this.places.lowerLineY;
        graphics.fill(textX, upperLineY(), lineRight, upperLineY() + 1, line);
        graphics.fill(textX, lowerLineY, lineRight, lowerLineY + 1, line);
        if (this.isolated) {
            this.editLink.extractLabel(graphics, font, SequencerWidgetLooks.ISOLATED);
        } else {
            graphics.text(
                    font,
                    this.next.shown(),
                    textX,
                    lowerLineY + NEXT_STEP,
                    SequencerWidgetLooks.NEXT_COLOUR,
                    true);
        }
    }

    private void extractPanel(GuiGraphicsExtractor graphics, float purple, float alpha) {
        int bracket =
                SequencerWidgetLooks.mix(
                        purple, SequencerWidgetLooks.HIGHLIGHT, SequencerWidgetLooks.ISOLATED);
        InfoCard.extractPanel(
                graphics, this.panel, this.x, this.y, this.places.width, bracket, alpha);
    }

    /** Draws the badge, whose width and colours move to a new state; its text changes at once. */
    private void extractBadge(
            GuiGraphicsExtractor graphics, Font font, float purple, float artAlpha) {
        int width = (int) Math.round(this.badgeWidth.value());
        int left = this.x + this.places.textRight() - width;
        int top = this.y + this.places.nameY + BADGE_STEP;
        extractBadgeFrame(graphics, this.lockedBadge, left, top, width, artAlpha);
        if (purple > 0) {
            extractBadgeFrame(
                    graphics,
                    SequencerSprites.BADGE_ISOLATED,
                    left,
                    top,
                    width,
                    artAlpha * Math.min(1, purple));
        }
        int textX = left + BADGE_ROOM;
        if (!this.isolated) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ICON_LOCK,
                    textX,
                    this.y + this.places.nameY + LOCK_STEP_Y,
                    LOCK_SIZE,
                    LOCK_SIZE,
                    ARGB.multiplyAlpha(this.dimColour, artAlpha));
            textX += LOCK_STEP;
        }
        graphics.text(
                font,
                this.badge.shown(),
                textX,
                top + 2,
                this.isolated ? TEXT_COLOUR : this.dimColour,
                true);
    }

    private static void extractBadgeFrame(
            GuiGraphicsExtractor graphics,
            Identifier sprite,
            int left,
            int top,
            int width,
            float alpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, sprite, left, top, width, BADGE_HEIGHT, alpha);
    }

    /**
     * Returns the whole text of the cut one under the pointer, for the name the full name of the
     * gene ({@link #withFullName}), else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        if (this.progress == null) {
            return null;
        }
        int textX = this.places.textX;
        int nameY = this.places.nameY;
        if (isOverCut(this.nameTip, textX, nameY, mouseX, mouseY)) {
            return this.nameTip.full();
        }
        int badgeTextX = this.places.textRight() - BADGE_ROOM - this.badge.width();
        if (isOverCut(this.badge, badgeTextX, nameY, mouseX, mouseY)) {
            return this.badge.full();
        }
        if (isOverCut(this.hint, textX, nameY + HINT_STEP, mouseX, mouseY)) {
            return this.hint.full();
        }
        FittedText last = this.isolated ? this.editLink.text() : this.next;
        if (isOverCut(last, textX, this.places.lowerLineY + NEXT_STEP, mouseX, mouseY)) {
            return last.full();
        }
        return this.animals.tooltip();
    }

    private boolean isOverCut(FittedText text, int textX, int textY, int mouseX, int mouseY) {
        return text.cut()
                && mouseX >= this.x + textX
                && mouseX < this.x + textX + text.width()
                && mouseY >= this.y + textY
                && mouseY < this.y + textY + TEXT_HEIGHT;
    }

    /** Returns what the screen reader says about the gene; empty for none. */
    Component narration() {
        if (this.progress == null) {
            return Component.empty();
        }
        List<Component> parts = new ArrayList<>();
        parts.add(this.name.full());
        parts.add(this.badge.full());
        parts.add(this.hint.full());
        if (!this.progress.needs().isEmpty()) {
            parts.add(this.animals.narration());
            parts.add(this.isolated ? this.editLink.getMessage() : this.next.full());
        }
        return CommonComponents.joinForNarration(parts.toArray(Component[]::new));
    }

    /** The places of the card in GUI pixels from the left top corner of its panel. */
    private enum Places {
        /** The wide frame: the places of {@code drawIso}. */
        WIDE(142, 7, 128, 6, 68, 134),
        /** The narrow frame: the places of {@code drawIsoN}. */
        NARROW(264, 6, 252, 19, 80, 140);

        private final int width;
        private final int textX;
        private final int textWidth;
        private final int nameY;
        private final int lowerLineY;
        private final int linkWidth;

        Places(int width, int textX, int textWidth, int nameY, int lowerLineY, int linkWidth) {
            this.width = width;
            this.textX = textX;
            this.textWidth = textWidth;
            this.nameY = nameY;
            this.lowerLineY = lowerLineY;
            this.linkWidth = linkWidth;
        }

        private int textRight() {
            return this.textX + this.textWidth;
        }
    }
}
