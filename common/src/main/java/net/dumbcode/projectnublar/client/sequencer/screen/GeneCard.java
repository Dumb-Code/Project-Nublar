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
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 *
 * <p>The card makes its texts when the gene or the drive data changes, not in each frame. Client
 * thread only.
 */
final class GeneCard {
    private static final String KEY = "gui." + Constants.MODID + ".sequencer.gene.";
    private static final Component LOCKED = Component.translatable(KEY + "locked");
    private static final Component ISOLATED = Component.translatable(KEY + "isolated");
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** The places from the left top corner of the panel, which is 142 x 108 px. */
    private static final int WIDTH = 142;

    private static final int HEIGHT = 108;
    private static final int TEXT_X = 7;
    private static final int TEXT_WIDTH = 128;
    private static final int TEXT_RIGHT = TEXT_X + TEXT_WIDTH;
    private static final int TEXT_HEIGHT = 9;
    private static final int NAME_Y = 6;
    private static final int NAME_GAP = 4;
    private static final int HINT_Y = 19;
    private static final int UPPER_LINE_Y = 30;
    private static final int LOWER_LINE_Y = 68;
    private static final int NEXT_Y = 74;
    private static final int LINK_X = 4;
    private static final int LINK_Y = 71;
    private static final int LINK_WIDTH = 134;

    /** The badge at the right of the name; it has 4 px of room, and a lock when it is locked. */
    private static final int BADGE_Y = 4;

    private static final int BADGE_HEIGHT = 11;
    private static final int BADGE_ROOM = 4;
    private static final int BADGE_TEXT_WIDTH = 60;
    private static final int LOCK_SIZE = 5;
    private static final int LOCK_Y = 7;
    private static final int LOCK_STEP = 7;

    private final DonorList animals = new DonorList();
    private final TextButton editLink;

    /** How purple the card is: 0 for a locked gene, 1 for an isolated one. */
    private final ExactSpring isolation = new ExactSpring(SequencerWidgetLooks.COLOUR_CHANGE, 0);

    private final ExactSpring badgeWidth = new ExactSpring(ExactSpring.MARKER, 0);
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
                new TextButton(Component.translatable(KEY + "edit"), TEXT_X - LINK_X, openEditTab);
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
     * @param contrast the player's contrast level
     * @param font the screen's font
     */
    void place(int x, int y, ContrastLevel contrast, Font font) {
        this.x = x;
        this.y = y;
        this.panel = contrast.sprite(SequencerSprites.CARD_PANEL);
        this.lockedBadge = contrast.sprite(SequencerSprites.BADGE_LOCKED);
        this.dimColour = contrast.dimText();
        this.lineColour = contrast.line();
        this.animals.place(x + TEXT_X, y + UPPER_LINE_Y + 1, contrast);
        this.editLink.setRectangle(LINK_WIDTH, TextButton.HEIGHT, x + LINK_X, y + LINK_Y);
        this.editLink.fit(TEXT_WIDTH, font);
        // The font can be another one: the next frame cuts the texts again.
        this.progress = null;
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
        int width = this.badge.width() + 2 * BADGE_ROOM + (this.isolated ? 0 : LOCK_STEP);
        this.name = FittedText.of(gene.name(), TEXT_WIDTH - width - NAME_GAP, font, true);
        this.hint = FittedText.of(hintOf(gene), TEXT_WIDTH, font, false);
        this.next = FittedText.of(nextStepOf(gene), TEXT_WIDTH, font, false);
        this.animals.show(gene, font::width);
        this.badgeWidth.set(width);
        this.isolation.set(this.isolated ? 1 : 0);
        if (!this.shown) {
            this.shown = true;
            this.badgeWidth.snap(width);
            this.isolation.snap(this.isolated ? 1 : 0);
        }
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
        int textX = this.x + TEXT_X;
        graphics.text(
                font,
                this.name.shown(),
                textX,
                this.y + NAME_Y,
                SequencerWidgetLooks.mix(purple, TEXT_COLOUR, SequencerWidgetLooks.ISOLATED),
                true);
        extractBadge(graphics, font, purple, artAlpha);
        graphics.text(font, this.hint.shown(), textX, this.y + HINT_Y, this.dimColour, true);
        if (gene.needs().isEmpty()) {
            return;
        }
        int line = ARGB.multiplyAlpha(this.lineColour, artAlpha);
        int lineRight = textX + TEXT_WIDTH;
        graphics.fill(textX, this.y + UPPER_LINE_Y, lineRight, this.y + UPPER_LINE_Y + 1, line);
        graphics.fill(textX, this.y + LOWER_LINE_Y, lineRight, this.y + LOWER_LINE_Y + 1, line);
        if (this.isolated) {
            this.editLink.extractLabel(graphics, font, SequencerWidgetLooks.ISOLATED);
        } else {
            graphics.text(
                    font,
                    this.next.shown(),
                    textX,
                    this.y + NEXT_Y,
                    SequencerWidgetLooks.NEXT_COLOUR,
                    true);
        }
    }

    private void extractPanel(GuiGraphicsExtractor graphics, float purple, float alpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, this.panel, this.x, this.y, WIDTH, HEIGHT, alpha);
        int bracket =
                SequencerWidgetLooks.mix(
                        purple, SequencerWidgetLooks.HIGHLIGHT, SequencerWidgetLooks.ISOLATED);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CARD_BRACKET,
                this.x - 1,
                this.y - 1,
                WIDTH + 2,
                HEIGHT + 2,
                ARGB.multiplyAlpha(bracket, alpha));
    }

    /** Draws the badge, whose width and colours move to a new state; its text changes at once. */
    private void extractBadge(
            GuiGraphicsExtractor graphics, Font font, float purple, float artAlpha) {
        int width = (int) Math.round(this.badgeWidth.value());
        int left = this.x + TEXT_RIGHT - width;
        int top = this.y + BADGE_Y;
        extractBadgeFrame(graphics, this.lockedBadge, left, width, artAlpha);
        if (purple > 0) {
            extractBadgeFrame(
                    graphics,
                    SequencerSprites.BADGE_ISOLATED,
                    left,
                    width,
                    artAlpha * Math.min(1, purple));
        }
        int textX = left + BADGE_ROOM;
        if (!this.isolated) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ICON_LOCK,
                    textX,
                    this.y + LOCK_Y,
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

    private void extractBadgeFrame(
            GuiGraphicsExtractor graphics, Identifier sprite, int left, int width, float alpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                sprite,
                left,
                this.y + BADGE_Y,
                width,
                BADGE_HEIGHT,
                alpha);
    }

    /**
     * Returns the whole text of the cut one under the pointer, else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        if (this.progress == null) {
            return null;
        }
        if (isOverCut(this.name, TEXT_X, NAME_Y, mouseX, mouseY)) {
            return this.name.full();
        }
        int badgeTextX = TEXT_RIGHT - BADGE_ROOM - this.badge.width();
        if (isOverCut(this.badge, badgeTextX, NAME_Y, mouseX, mouseY)) {
            return this.badge.full();
        }
        if (isOverCut(this.hint, TEXT_X, HINT_Y, mouseX, mouseY)) {
            return this.hint.full();
        }
        FittedText last = this.isolated ? this.editLink.text() : this.next;
        if (isOverCut(last, TEXT_X, NEXT_Y, mouseX, mouseY)) {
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
}
