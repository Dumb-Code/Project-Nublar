package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The info card of the Sequence tab for one row of the species list: the turning animal ({@link
 * CardModel}) with its name in a chip, its time period and diet ("Cretaceous · Carnivore"), and the
 * eggs of the species that hatched and failed on this drive. The places, colours and the 3 px slide
 * of a new animal are those of {@code drawSeq} in the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. The two stats share the row of the mock-up's
 * three: the skins have no rule yet (lead decision L2).
 *
 * <p>In the narrow frame ({@code drawSeqN}) the card fills the width: the texts are right of a
 * larger animal, and the link back to the list has the room above it ({@link BackLink}). The whole
 * card slides in there, so a new animal has no slide of its own.
 *
 * <p>The card makes its texts when the row, the drive data or the species data changes, not in each
 * frame. Client thread only.
 */
final class InfoCard {
    private static final String KEY = "gui." + Constants.MODID + ".sequencer.card.";
    private static final String PERIOD_KEY = "period." + Constants.MODID + ".";
    private static final String DIET_KEY = "diet." + Constants.MODID + ".";

    /** The period of an animal with no species record: every vanilla animal. */
    private static final String MODERN = "modern";

    private static final Component NONE_SELECTED = Component.translatable(KEY + "none");
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** The red of a failure ({@code P.bad}). */
    private static final int FAILED_COLOUR = 0xFFE08080;

    /** The model area: rgba(25, 59, 89, 0.45). */
    private static final int MODEL_AREA_COLOUR = 0x73193B59;

    /** The height of the card in both frames. */
    private static final int HEIGHT = 108;

    private static final int NAME_HEIGHT = 11;
    private static final int NAME_ROOM = 4;
    private static final int NAME_TEXT_Y = 2;
    private static final int TEXT_HEIGHT = 9;

    /** The texts of the wide frame, from the left top corner of the panel. */
    private static final int TEXT_X = 7;

    private static final int TEXT_WIDTH = 128;
    private static final int FACTS_Y = 71;
    private static final int DIVIDER_Y = 81;
    private static final int STAT_VALUE_Y = 85;
    private static final int STAT_LABEL_Y = 94;
    private static final int STAT_DIVIDER_HEIGHT = 16;
    private static final int HINT_Y = 51;

    /** The texts of the narrow frame, right of the animal. */
    private static final int SIDE_X = 172;

    private static final int SIDE_WIDTH = 86;
    private static final int SIDE_PERIOD_Y = 21;
    private static final int SIDE_DIET_Y = 32;
    private static final int SIDE_DIVIDER_Y = 44;
    private static final int SIDE_STATS_Y = 50;
    private static final int SIDE_STAT_PITCH = 13;

    /** The words of the stats start here, or 4 px right of a longer number. */
    private static final int SIDE_LABEL_STEP = 24;

    private static final int SIDE_LABEL_GAP = 4;

    private static final int SLIDE_PIXELS = 3;

    private final CardModel model;
    private Places places = Places.WIDE;
    private int x;
    private int y;
    private Identifier panel = SequencerSprites.CARD_PANEL;
    private int dimColour = ContrastLevel.STANDARD.dimText();
    private int lineColour = ContrastLevel.STANDARD.line();
    private @Nullable SpeciesRow row;
    private @Nullable DriveData drive;
    private Easing.@Nullable Tween slide;
    private FittedText name = FittedText.EMPTY;
    private Component facts = Component.empty();

    /** The facts of the wide frame in one line. */
    private FittedText factsLine = FittedText.EMPTY;

    /** The facts of the narrow frame in two lines; the second one can be empty. */
    private FittedText periodLine = FittedText.EMPTY;

    private FittedText dietLine = FittedText.EMPTY;
    private List<Stat> stats = List.of();

    /** The words of the stats in the narrow frame, and where they start from the numbers. */
    private List<FittedText> sideLabels = List.of();

    private int sideLabelStep = SIDE_LABEL_STEP;

    /**
     * Makes a card with no animal.
     *
     * @param previews the preview animals of the screen
     */
    InfoCard(LegacyEntityPreview previews) {
        this.model = new CardModel(previews);
    }

    /**
     * Returns the time period and the diet of an animal.
     *
     * @param species the client's record of the species, or null for an animal with none, which is
     *     modern
     * @param card the card that the server sent for the animal, or null for none: no diet shows
     */
    static Component facts(@Nullable SpeciesProjection species, @Nullable AnimalCard card) {
        Component period = period(species);
        return card == null ? period : Component.translatable(KEY + "facts", period, diet(card));
    }

    /**
     * Returns the time period of an animal.
     *
     * @param species the client's record of the species, or null for an animal with none, which is
     *     modern
     */
    static Component period(@Nullable SpeciesProjection species) {
        String period = species == null ? MODERN : species.period();
        return Component.translatableWithFallback(
                PERIOD_KEY + period, ProjectNublar.checkReplace(period));
    }

    private static Component diet(@Nullable AnimalCard card) {
        return card == null
                ? Component.empty()
                : Component.translatable(DIET_KEY + card.diet().getSerializedName());
    }

    /**
     * Returns the stats row of a species on a drive: the eggs that hatched and the eggs that
     * failed.
     *
     * @param drive the drive's data
     * @param species the species
     */
    static List<Stat> stats(DriveData drive, EntityType<?> species) {
        return List.of(
                stat("hatched", drive.hatched(species), TEXT_COLOUR),
                stat("failed", drive.failed(species), FAILED_COLOUR));
    }

    private static Stat stat(String key, int count, int colour) {
        Component value = Component.literal(Integer.toString(count)).withStyle(ChatFormatting.BOLD);
        return new Stat(Component.translatable(KEY + key), value, colour);
    }

    /**
     * Places the card and takes the player's contrast level. Call it when the screen places its
     * parts, on open and on resize.
     *
     * @param x the left edge of the panel in GUI pixels
     * @param y the top edge of the panel in GUI pixels
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     */
    void place(int x, int y, boolean narrow, ContrastLevel contrast) {
        this.places = narrow ? Places.NARROW : Places.WIDE;
        this.model.setArea(this.places.modelArea);
        this.x = x;
        this.y = y;
        this.panel = contrast.sprite(SequencerSprites.CARD_PANEL);
        this.dimColour = contrast.dimText();
        this.lineColour = contrast.line();
        // The font can be another one.
        refresh();
    }

    /** Makes the texts again at the next frame, because the facts of the animals can be others. */
    void refresh() {
        this.drive = null;
    }

    /**
     * Shows a row of the species list from this frame on. Another animal slides up 3 px in 0.15 s
     * in the wide frame; a change of the drive data changes the texts in place. The same row and
     * data do nothing.
     *
     * @param shown the row, or null for no animal
     * @param shownDrive the data of the drive in the slot
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     */
    void show(@Nullable SpeciesRow shown, DriveData shownDrive, Font font, double nowSeconds) {
        if (shown != this.row) {
            boolean still = this.row == null || this.places == Places.NARROW;
            this.row = shown;
            this.slide =
                    still
                            ? null
                            : new Easing.Tween(
                                    nowSeconds,
                                    Easing.VALUE_CHANGE_SECONDS,
                                    Easing.EMPHASIZED_DECELERATE);
            this.model.show(shown, nowSeconds);
        } else if (shownDrive == this.drive) {
            return;
        }
        this.drive = shownDrive;
        if (shown != null) {
            updateTexts(shown, shownDrive, font);
        }
    }

    private void updateTexts(SpeciesRow shown, DriveData shownDrive, Font font) {
        int nameRoom = this.places.modelArea.width() - 2 * (this.places.nameStep + NAME_ROOM);
        this.name = FittedText.of(shown.name(), nameRoom, font, true);
        SpeciesProjection species = SpeciesRegistry.projection(shown.species());
        AnimalCard animalCard = AnimalCard.of(shown.species());
        this.facts = facts(species, animalCard);
        this.stats = stats(shownDrive, shown.species());
        if (this.places == Places.WIDE) {
            this.factsLine = FittedText.of(this.facts, TEXT_WIDTH, font, false);
            return;
        }
        this.periodLine = FittedText.of(period(species), SIDE_WIDTH, font, false);
        this.dietLine = FittedText.of(diet(animalCard), SIDE_WIDTH, font, false);
        this.sideLabelStep = SIDE_LABEL_STEP;
        for (Stat stat : this.stats) {
            this.sideLabelStep =
                    Math.max(this.sideLabelStep, font.width(stat.value()) + SIDE_LABEL_GAP);
        }
        List<FittedText> labels = new ArrayList<>(this.stats.size());
        for (Stat stat : this.stats) {
            labels.add(FittedText.of(stat.label(), SIDE_WIDTH - this.sideLabelStep, font, false));
        }
        this.sideLabels = labels;
    }

    /** Returns what the screen reader says about the animal; empty for none. */
    Component narration() {
        SpeciesRow shown = this.row;
        if (shown == null) {
            return Component.empty();
        }
        List<Component> parts = new ArrayList<>();
        parts.add(shown.name());
        parts.add(this.facts);
        for (Stat stat : this.stats) {
            parts.add(stat.label().copy().append(" ").append(stat.value()));
        }
        return CommonComponents.joinForNarration(parts.toArray(Component[]::new));
    }

    /**
     * Draws the card.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     * @param panelAlpha the alpha of the panel and its corner brackets, 0 to 1
     * @param artAlpha the alpha of the other art, 0 to 1; the text keeps its full alpha
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            double nowSeconds,
            float panelAlpha,
            float artAlpha) {
        int width = this.places.width;
        extractPanel(
                graphics,
                this.panel,
                this.x,
                this.y,
                width,
                SequencerWidgetLooks.HIGHLIGHT,
                panelAlpha);
        if (this.row == null) {
            graphics.centeredText(
                    font, NONE_SELECTED, this.x + width / 2, this.y + HINT_Y, this.dimColour);
            return;
        }
        int areaX = areaX();
        int areaY = areaY();
        graphics.fill(
                areaX,
                areaY,
                areaX + this.places.modelArea.width(),
                areaY + this.places.modelArea.height(),
                ARGB.multiplyAlpha(MODEL_AREA_COLOUR, artAlpha));
        float slid = slideOffset(nowSeconds);
        this.model.extract(graphics, areaX, areaY, slid, nowSeconds, artAlpha);
        int line = ARGB.multiplyAlpha(this.lineColour, artAlpha);
        if (this.places == Places.WIDE) {
            extractLines(graphics, line);
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(0, slid);
        extractName(graphics, font, artAlpha);
        if (this.places == Places.WIDE) {
            extractTexts(graphics, font);
        } else {
            extractSideTexts(graphics, font, line);
        }
        graphics.pose().popMatrix();
    }

    private int areaX() {
        return this.x + this.places.modelX;
    }

    private int areaY() {
        return this.y + this.places.modelY;
    }

    /** Draws the two lines of the wide frame, which do not slide with the texts. */
    private void extractLines(GuiGraphicsExtractor graphics, int line) {
        int textX = this.x + TEXT_X;
        graphics.fill(textX, this.y + DIVIDER_Y, textX + TEXT_WIDTH, this.y + DIVIDER_Y + 1, line);
        int middle = textX + TEXT_WIDTH / 2;
        int statTop = this.y + STAT_VALUE_Y;
        graphics.fill(middle, statTop, middle + 1, statTop + STAT_DIVIDER_HEIGHT, line);
    }

    /**
     * Returns the full name or the full facts when the pointer is on the one that the card cuts,
     * else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        if (this.row == null) {
            return null;
        }
        int nameX = areaX() + this.places.nameStep + NAME_ROOM;
        int nameY = areaY() + this.places.nameStep + NAME_TEXT_Y;
        if (isOverCut(this.name, nameX, nameY, mouseX, mouseY)) {
            return this.name.full();
        }
        if (this.places == Places.WIDE) {
            int factsY = this.y + FACTS_Y;
            return isOverCut(this.factsLine, this.x + TEXT_X, factsY, mouseX, mouseY)
                    ? this.facts
                    : null;
        }
        return sideTooltip(mouseX, mouseY);
    }

    private @Nullable Component sideTooltip(int mouseX, int mouseY) {
        int sideX = this.x + SIDE_X;
        if (isOverCut(this.periodLine, sideX, this.y + SIDE_PERIOD_Y, mouseX, mouseY)) {
            return this.periodLine.full();
        }
        if (isOverCut(this.dietLine, sideX, this.y + SIDE_DIET_Y, mouseX, mouseY)) {
            return this.dietLine.full();
        }
        int labelX = sideX + this.sideLabelStep;
        for (int i = 0; i < this.sideLabels.size(); i++) {
            int labelY = this.y + SIDE_STATS_Y + i * SIDE_STAT_PITCH;
            if (isOverCut(this.sideLabels.get(i), labelX, labelY, mouseX, mouseY)) {
                return this.sideLabels.get(i).full();
            }
        }
        return null;
    }

    private static boolean isOverCut(FittedText text, int x, int y, int mouseX, int mouseY) {
        return text.cut()
                && mouseX >= x
                && mouseX < x + text.width()
                && mouseY >= y
                && mouseY < y + TEXT_HEIGHT;
    }

    /**
     * Draws the panel of a card and its corner brackets, 1 px around it.
     *
     * @param graphics the graphics of the frame
     * @param panel the panel sprite of the contrast level
     * @param x the left edge of the panel
     * @param y the top edge of the panel
     * @param width the width of the panel
     * @param bracketColour the ARGB colour of the brackets
     * @param alpha the alpha of both, 0 to 1
     */
    static void extractPanel(
            GuiGraphicsExtractor graphics,
            Identifier panel,
            int x,
            int y,
            int width,
            int bracketColour,
            float alpha) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, panel, x, y, width, HEIGHT, alpha);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CARD_BRACKET,
                x - 1,
                y - 1,
                width + 2,
                HEIGHT + 2,
                ARGB.multiplyAlpha(bracketColour, alpha));
    }

    /** Returns how far below its place the animal and its texts are, in steps of half a pixel. */
    private float slideOffset(double nowSeconds) {
        Easing.Tween current = this.slide;
        if (current == null) {
            return 0;
        }
        if (current.isDone(nowSeconds)) {
            this.slide = null;
            return 0;
        }
        return Math.round((1 - current.progress(nowSeconds)) * SLIDE_PIXELS * 2) / 2F;
    }

    private void extractName(GuiGraphicsExtractor graphics, Font font, float artAlpha) {
        int nameX = areaX() + this.places.nameStep;
        int nameY = areaY() + this.places.nameStep;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CHIP_FRAME,
                nameX,
                nameY,
                this.name.width() + 2 * NAME_ROOM,
                NAME_HEIGHT,
                ARGB.multiplyAlpha(SequencerWidgetLooks.CHIP_PLATE, artAlpha));
        graphics.text(
                font, this.name.shown(), nameX + NAME_ROOM, nameY + NAME_TEXT_Y, TEXT_COLOUR, true);
    }

    /** Draws the facts and the stats of the wide frame, under the animal. */
    private void extractTexts(GuiGraphicsExtractor graphics, Font font) {
        graphics.text(
                font,
                this.factsLine.shown(),
                this.x + TEXT_X,
                this.y + FACTS_Y,
                this.dimColour,
                true);
        int column = TEXT_WIDTH / this.stats.size();
        int middle = this.x + TEXT_X + column / 2;
        for (int i = 0; i < this.stats.size(); i++) {
            Stat stat = this.stats.get(i);
            graphics.centeredText(font, stat.value(), middle, this.y + STAT_VALUE_Y, stat.colour());
            graphics.centeredText(
                    font, stat.label(), middle, this.y + STAT_LABEL_Y, this.dimColour);
            middle += column;
        }
    }

    /** Draws the facts, the line and the stats of the narrow frame, right of the animal. */
    private void extractSideTexts(GuiGraphicsExtractor graphics, Font font, int line) {
        int sideX = this.x + SIDE_X;
        int dim = this.dimColour;
        graphics.text(font, this.periodLine.shown(), sideX, this.y + SIDE_PERIOD_Y, dim, true);
        graphics.text(font, this.dietLine.shown(), sideX, this.y + SIDE_DIET_Y, dim, true);
        int lineY = this.y + SIDE_DIVIDER_Y;
        graphics.fill(sideX, lineY, sideX + SIDE_WIDTH, lineY + 1, line);
        int labelX = sideX + this.sideLabelStep;
        for (int i = 0; i < this.stats.size(); i++) {
            Stat stat = this.stats.get(i);
            int statY = this.y + SIDE_STATS_Y + i * SIDE_STAT_PITCH;
            graphics.text(font, stat.value(), sideX, statY, stat.colour(), true);
            graphics.text(font, this.sideLabels.get(i).shown(), labelX, statY, dim, true);
        }
    }

    /**
     * One value of the stats row.
     *
     * @param label the word under the value, such as "Hatched"
     * @param value the count, in bold
     * @param colour the ARGB colour of the count
     */
    record Stat(Component label, Component value, int colour) {}

    /** The places of the card in GUI pixels from the left top corner of its panel. */
    private enum Places {
        /** The wide frame: the places of {@code drawSeq}. */
        WIDE(142, CardModel.Area.WIDE, 3, 2, 2),
        /** The narrow frame: the places of {@code drawSeqN}. */
        NARROW(264, CardModel.Area.NARROW, 4, 17, 3);

        private final int width;
        private final CardModel.Area modelArea;
        private final int modelX;
        private final int modelY;

        /** The place of the name's chip from the left and from the top of the model area. */
        private final int nameStep;

        Places(int width, CardModel.Area modelArea, int modelX, int modelY, int nameStep) {
            this.width = width;
            this.modelArea = modelArea;
            this.modelX = modelX;
            this.modelY = modelY;
            this.nameStep = nameStep;
        }
    }
}
