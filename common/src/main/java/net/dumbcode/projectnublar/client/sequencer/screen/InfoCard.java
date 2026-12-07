package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.TextFit;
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
 * <p>The card makes its texts when the row or the drive data changes, not in each frame. Client
 * thread only.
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

    /** The places from the left top corner of the panel, which is 142 x 108 px. */
    private static final int WIDTH = 142;

    private static final int HEIGHT = 108;
    private static final int MODEL_AREA_X = 3;
    private static final int MODEL_AREA_Y = 2;
    private static final int NAME_X = 5;
    private static final int NAME_Y = 4;
    private static final int NAME_HEIGHT = 11;
    private static final int NAME_ROOM = 4;
    private static final int NAME_TEXT_Y = 2;
    private static final int NAME_WIDTH = CardModel.AREA_WIDTH - 4 - 2 * NAME_ROOM;
    private static final int TEXT_X = 7;
    private static final int TEXT_WIDTH = 128;
    private static final int FACTS_Y = 71;
    private static final int DIVIDER_Y = 81;
    private static final int STAT_VALUE_Y = 85;
    private static final int STAT_LABEL_Y = 94;
    private static final int STAT_DIVIDER_HEIGHT = 16;
    private static final int HINT_Y = 51;

    private static final int SLIDE_PIXELS = 3;

    private final CardModel model;
    private int x;
    private int y;
    private Identifier panel = SequencerSprites.CARD_PANEL;
    private int dimColour = ContrastLevel.STANDARD.dimText();
    private int lineColour = ContrastLevel.STANDARD.line();
    private @Nullable SpeciesRow row;
    private @Nullable DriveData drive;
    private Easing.@Nullable Tween slide;
    private Component name = Component.empty();
    private int nameWidth;
    private boolean nameCut;
    private Component facts = Component.empty();
    private String shownFacts = "";
    private List<Stat> stats = List.of();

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
        String period = species == null ? MODERN : species.period();
        Component periodName =
                Component.translatableWithFallback(
                        PERIOD_KEY + period, ProjectNublar.checkReplace(period));
        if (card == null) {
            return periodName;
        }
        return Component.translatable(
                KEY + "facts",
                periodName,
                Component.translatable(DIET_KEY + card.diet().getSerializedName()));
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
     * @param contrast the player's contrast level
     */
    void place(int x, int y, ContrastLevel contrast) {
        this.x = x;
        this.y = y;
        this.panel = contrast.sprite(SequencerSprites.CARD_PANEL);
        this.dimColour = contrast.dimText();
        this.lineColour = contrast.line();
        // The font can be another one: the next frame cuts the texts again.
        this.drive = null;
    }

    /**
     * Shows a row of the species list from this frame on. Another animal slides up 3 px in 0.15 s;
     * a change of the drive data changes the texts in place. The same row and data do nothing.
     *
     * @param shown the row, or null for no animal
     * @param shownDrive the data of the drive in the slot
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     */
    void show(@Nullable SpeciesRow shown, DriveData shownDrive, Font font, double nowSeconds) {
        if (shown != this.row) {
            boolean first = this.row == null;
            this.row = shown;
            this.slide =
                    first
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
        String fullName = shown.name().getString();
        String fitted = TextFit.fit(fullName, NAME_WIDTH, text -> font.width(bold(text)));
        this.name = bold(fitted);
        this.nameWidth = font.width(this.name);
        this.nameCut = !fitted.equals(fullName);
        this.facts =
                facts(SpeciesRegistry.projection(shown.species()), AnimalCard.of(shown.species()));
        this.shownFacts = TextFit.fit(this.facts.getString(), TEXT_WIDTH, font::width);
        this.stats = stats(shownDrive, shown.species());
    }

    private static Component bold(String text) {
        return Component.literal(text).withStyle(ChatFormatting.BOLD);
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
     * @param artAlpha the alpha of the panels, 0 to 1; the text keeps its full alpha
     */
    void extract(GuiGraphicsExtractor graphics, Font font, double nowSeconds, float artAlpha) {
        extractPanel(graphics, artAlpha);
        if (this.row == null) {
            graphics.centeredText(
                    font, NONE_SELECTED, this.x + WIDTH / 2, this.y + HINT_Y, this.dimColour);
            return;
        }
        int areaX = this.x + MODEL_AREA_X;
        int areaY = this.y + MODEL_AREA_Y;
        graphics.fill(
                areaX,
                areaY,
                areaX + CardModel.AREA_WIDTH,
                areaY + CardModel.AREA_HEIGHT,
                ARGB.multiplyAlpha(MODEL_AREA_COLOUR, artAlpha));
        float slid = slideOffset(nowSeconds);
        this.model.extract(graphics, areaX, areaY, slid, nowSeconds, artAlpha);

        int line = ARGB.multiplyAlpha(this.lineColour, artAlpha);
        int textX = this.x + TEXT_X;
        graphics.fill(textX, this.y + DIVIDER_Y, textX + TEXT_WIDTH, this.y + DIVIDER_Y + 1, line);
        int middle = textX + TEXT_WIDTH / 2;
        int statTop = this.y + STAT_VALUE_Y;
        graphics.fill(middle, statTop, middle + 1, statTop + STAT_DIVIDER_HEIGHT, line);

        graphics.pose().pushMatrix();
        graphics.pose().translate(0, slid);
        extractTexts(graphics, font, artAlpha);
        graphics.pose().popMatrix();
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
        if (this.nameCut && isOverName(mouseX, mouseY)) {
            return this.row.name();
        }
        return isOverCutFacts(mouseX, mouseY) ? this.facts : null;
    }

    /**
     * Draws the panel and its corner brackets alone, for the fade to another view.
     *
     * @param graphics the graphics of the frame
     * @param artAlpha the alpha, 0 to 1
     */
    void extractPanel(GuiGraphicsExtractor graphics, float artAlpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, this.panel, this.x, this.y, WIDTH, HEIGHT, artAlpha);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CARD_BRACKET,
                this.x - 1,
                this.y - 1,
                WIDTH + 2,
                HEIGHT + 2,
                ARGB.multiplyAlpha(SequencerWidgetLooks.HIGHLIGHT, artAlpha));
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

    private void extractTexts(GuiGraphicsExtractor graphics, Font font, float artAlpha) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.CHIP_FRAME,
                this.x + NAME_X,
                this.y + NAME_Y,
                this.nameWidth + 2 * NAME_ROOM,
                NAME_HEIGHT,
                ARGB.multiplyAlpha(SequencerWidgetLooks.CHIP_PLATE, artAlpha));
        graphics.text(
                font,
                this.name,
                this.x + NAME_X + NAME_ROOM,
                this.y + NAME_Y + NAME_TEXT_Y,
                TEXT_COLOUR,
                true);
        graphics.text(
                font, this.shownFacts, this.x + TEXT_X, this.y + FACTS_Y, this.dimColour, true);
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

    private boolean isOverName(int mouseX, int mouseY) {
        int left = this.x + NAME_X;
        int top = this.y + NAME_Y;
        return mouseX >= left
                && mouseX < left + this.nameWidth + 2 * NAME_ROOM
                && mouseY >= top
                && mouseY < top + NAME_HEIGHT;
    }

    private boolean isOverCutFacts(int mouseX, int mouseY) {
        return this.shownFacts.endsWith(TextFit.ELLIPSIS)
                && mouseX >= this.x + TEXT_X
                && mouseX < this.x + TEXT_X + TEXT_WIDTH
                && mouseY >= this.y + FACTS_Y
                && mouseY < this.y + DIVIDER_Y;
    }

    /**
     * One value of the stats row.
     *
     * @param label the word under the value, such as "Hatched"
     * @param value the count, in bold
     * @param colour the ARGB colour of the count
     */
    record Stat(Component label, Component value, int colour) {}
}
