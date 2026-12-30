package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerMenu.ColourButton;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.dumbcode.projectnublar.network.c2s.ColourButtonPayload;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The colour window of the Edit tab's Advanced view (F1.5 Task 20, picture C5 option B, D583, D584,
 * D811): a raised window over the gene grid side with the colour wheel, its brightness strip on a
 * backdrop in the picked colour, saturation, opacity and tint strength of the selected layer, the
 * layer list, the drive's presets with "Save preset", Natural, Random, Reset, the "Unapplied
 * changes" badge and Apply. It also draws the badge and Apply in the preview's room while a try
 * waits and the window is closed, and the swap mark of the donor swatches.
 *
 * <p>A change of a tool is a colour try ({@link ColourTry}): it shows on the preview at once and
 * changes nothing on the server until Apply sends the candidate in the checked edit packet. The
 * page holds the try, so it outlives the window, a view change and a resize; closing the screen
 * drops it. The page builds a new control on each {@code init} and passes the same try. The rules
 * are in {@link ColourRules}, the tools in {@link ColourTools}, the two lists in {@link ColourRows}
 * and the row of the server's view in {@link ColourNotes}. Each text fits its room and shows whole
 * under the pointer when cut (D353), and each slider says there what it does. The base layer is
 * always solid, so its opacity is locked (D920). Client thread only.
 */
final class ColourControl {
    /** The prefix of the window's lang keys. */
    static final String KEY = "gui." + Constants.MODID + ".sequencer.edit.colour.";

    private static final Identifier FRAME = Constants.modLoc("sequencer/edit/colour_frame");
    private static final Identifier BADGE_FILL = Constants.modLoc("sequencer/edit/row_add");
    private static final Identifier BADGE_EDGE = Constants.modLoc("sequencer/edit/row_add_edge");
    private static final Identifier USED_PIP = Constants.modLoc("sequencer/edit/edit_pip_filled");
    private static final Identifier EMPTY_PIP = Constants.modLoc("sequencer/edit/edit_pip");
    private static final Component TITLE = Component.translatable(KEY + "title");
    private static final Component UNAPPLIED = Component.translatable(KEY + "unapplied");
    private static final Component WIDEST_VALUE = Component.literal("100%");
    private static final int BUTTON_HEIGHT = 11;
    private static final int PIPS_IN_VIEW = 5;
    private static final int PIP_STEP = 7;

    /** The marks and "+3" after the title, where the pointer shows the edits in use. */
    private static final int PIPS_ROOM = 4 + PIPS_IN_VIEW * PIP_STEP + 12;

    private static final float BACKDROP_ALPHA = 0.4F;

    /** The badge's text starts 3 px in and keeps 2 px to its right edge. */
    private static final int BADGE_TEXT_X = 3;

    private static final int BADGE_PAD = 5;

    /** The places inside the window, from its left top corner (picture C5 B at GUI scale 3). */
    private static final int WHEEL_X = 5;

    private static final int WHEEL_Y = 16;
    private static final int WHEEL_SIZE = 82;
    private static final int STRIP_X = 93;
    private static final int STRIP_WIDTH = 3;
    private static final int SLIDER_X = 4;
    private static final int LABEL_Y = 101;
    private static final int VALUE_RIGHT = 100;
    private static final int BUTTON_Y = 150;
    private static final int APPLY_Y = 161;
    private static final int RIGHT_X = 106;
    private static final int RIGHT_WIDTH = 88;
    private static final int LAYERS_Y = 16;
    private static final int PRESETS_Y = 94;
    private static final int SAVE_Y = 128;
    private static final int TITLE_X = 5;
    private static final int TEXT_HEIGHT = 9;

    /** The badge in the window: from the left edge up to Apply, which moves right of it. */
    private static final int WINDOW_BADGE_WIDTH = 99;

    private static final int LIT_APPLY_X = 105;

    /** Apply and the badge in the preview's room: right, one row above the hint and Inspect. */
    private static final int OUTSIDE_INSET = 3;

    private static final int OUTSIDE_UP = 28;
    private static final int OUTSIDE_GAP = 2;
    private static final int APPLY_WIDTH = 36;

    private final EditPage page;
    private final ColourTry state;
    private final Font font;
    private final ContrastLevel contrast;
    private final RaisedPanel panel;
    private final ScreenRectangle window;
    private final int pageLeft;
    private final int pageTop;
    private final int titleWidth;
    private final int containerId;
    private final Identifier chip;
    private final Identifier frame;
    private final Identifier emptyPip;
    private final LayerTools layerTools;
    private final ColourTools tools;
    private final FittedText layersTitle;
    private final FittedText presetsTitle;
    private final ColourNotes notes;
    private final FittedText windowBadge;
    private final ColourRows.LayerList layers;
    private final ColourRows.PresetList presets;
    private final ChipButton natural;
    private final ChipButton random;
    private final ChipButton reset;
    private final ChipButton apply;
    private final ChipButton save;
    private final ChipButton outsideApply;
    private final ChipButton swap;
    private final List<ChipButton> chips;
    private @Nullable EditModel model;
    private @Nullable EditModel candidateModel;

    /** The server's last view when the window took it ({@link #follow}), of any dinosaur. */
    private @Nullable EditViewPayload latestView;

    private Map<VariantLayer, LayerColour> colours = Map.of();
    private List<VariantLayer> keys = List.of();
    private boolean locked;
    private boolean swapUseful;
    private boolean shown;
    private int slide;

    /** The preview's room that the badge and Apply sit in, page-relative; null while hidden. */
    private @Nullable ScreenRectangle outsideRoom;

    private ScreenRectangle outsideBadge = new ScreenRectangle(0, 0, 0, 0);
    private FittedText outsideText = FittedText.EMPTY;

    /** The edit slots past the five marks, "+3"; empty with five or fewer. */
    private Component morePips = Component.empty();

    private Component usage = Component.empty();

    /** "Save preset", one at a time: the page's, so a resize keeps its wait. */
    private final PresetSave presetSave;

    /** True while the buttons show that an Apply or a save waits ({@link ColourRules#isBusy}). */
    private boolean busyShown;

    /**
     * Makes the window and its widgets, closed, and adds the widgets to the screen. Apply beside
     * the preview and the swap mark start hidden.
     *
     * @param page the Edit page, which holds the candidate and the try
     * @param screen the Sequencer screen
     * @param state the page's colour try
     * @param left the left edge of the page
     * @param top the top edge of the page
     * @param contrast the player's contrast level
     * @param layout the frame's preview and effect panel positions
     */
    ColourControl(
            EditPage page,
            SequencerScreen screen,
            ColourTry state,
            int left,
            int top,
            ContrastLevel contrast,
            EditLayout layout) {
        this.page = page;
        this.state = Objects.requireNonNull(state, "state");
        this.presetSave = page.presetSave();
        this.font = screen.getFont();
        this.contrast = contrast;
        this.pageLeft = left;
        this.pageTop = top;
        this.containerId = screen.getMenu().containerId;
        ScreenRectangle box = EditLayout.colourWindow();
        this.window =
                new ScreenRectangle(left + box.left(), top + box.top(), box.width(), box.height());
        this.panel = new RaisedPanel(SequencerWidgetLooks.raisedPanel(contrast));
        this.panel.place(this.window);
        this.titleWidth = this.font.width(TITLE.copy().withStyle(ChatFormatting.BOLD));
        this.chip = contrast.sprite(SequencerSprites.EDIT_CHIP_BUTTON);
        this.frame = contrast.sprite(FRAME);
        this.emptyPip = contrast.sprite(EMPTY_PIP);
        // A slider's name ends left of its value ("100%") and of the handle at 100 %.
        int valueRoom = VALUE_RIGHT - SLIDER_X - this.font.width(WIDEST_VALUE) - 3;
        int nameRoom = Math.min(valueRoom, ColourTools.NAME_ROOM);
        this.layerTools = new LayerTools(contrast, this.font, nameRoom, this::changeColour);
        this.tools = this.layerTools.widgets;
        this.layersTitle = FittedText.of(ColourRows.LAYERS_TITLE, RIGHT_WIDTH, this.font, false);
        this.presetsTitle = FittedText.of(ColourRows.PRESETS_TITLE, RIGHT_WIDTH, this.font, false);
        this.notes = new ColourNotes(this.font, contrast.dimText());
        this.windowBadge = fitBadge(WINDOW_BADGE_WIDTH);
        screen.addPageWidget(this.tools.wheel());
        screen.addPageWidget(this.tools.strip());
        for (int i = 0; i < ColourTools.SETTINGS.size(); i++) {
            screen.addPageWidget(this.tools.slider(i));
        }
        this.layers =
                screen.addPageWidget(
                        new ColourRows.LayerList(contrast.dimText(), this::selectLayer));
        this.presets = screen.addPageWidget(new ColourRows.PresetList(this::loadPreset));
        this.natural =
                screen.addPageWidget(button("natural", 43, () -> press(ColourButton.NATURAL)));
        this.random = screen.addPageWidget(button("random", 43, () -> press(ColourButton.RANDOM)));
        this.reset = screen.addPageWidget(button("reset", 35, () -> press(ColourButton.RESET)));
        this.apply = screen.addPageWidget(button("apply", APPLY_WIDTH, page::applyColours));
        this.save = screen.addPageWidget(button("save", 68, this::savePreset));
        this.chips = List.of(this.natural, this.random, this.reset, this.save);
        this.outsideApply = screen.addPageWidget(button("apply", APPLY_WIDTH, page::applyColours));
        ScreenRectangle mark = layout.swap;
        this.swap = screen.addPageWidget(new SwapButton(this.state::swap));
        this.swap.setRectangle(mark.width(), mark.height(), left + mark.left(), top + mark.top());
        this.swap.fit(mark.width() - 1, this.font);
        place(0);
        updateVisibility();
        hideOutside();
    }

    /** Makes a chip button whose label starts 3 px in and keeps 2 px to the edge, as in C5 B. */
    private ChipButton button(String key, int width, Runnable press) {
        ChipButton button = new ChipButton(Component.translatable(KEY + key), 3, press);
        button.setRectangle(width, BUTTON_HEIGHT, 0, 0);
        button.fit(width - BADGE_PAD, this.font);
        return button;
    }

    /** Fits the badge's text to a badge at most {@code maxWidth} wide. */
    private FittedText fitBadge(int maxWidth) {
        return FittedText.of(UNAPPLIED, maxWidth - BADGE_PAD, this.font, false);
    }

    /** Puts the widgets where the window is drawn at a slide offset. */
    private void place(int offset) {
        this.slide = offset;
        int x = this.window.left() + offset;
        int y = this.window.top();
        this.tools.place(x + WHEEL_X, y + WHEEL_Y, x + STRIP_X, x + SLIDER_X, y + LABEL_Y);
        this.layers.setPosition(x + RIGHT_X, y + LAYERS_Y + TEXT_HEIGHT);
        this.presets.setPosition(x + RIGHT_X, y + PRESETS_Y + TEXT_HEIGHT);
        this.natural.setPosition(x + SLIDER_X, y + BUTTON_Y);
        this.random.setPosition(x + 51, y + BUTTON_Y);
        this.reset.setPosition(x + 98, y + BUTTON_Y);
        this.apply.setPosition(x + (this.state.isActive() ? LIT_APPLY_X : SLIDER_X), y + APPLY_Y);
        this.save.setPosition(x + RIGHT_X, y + SAVE_Y);
    }

    // ---- Opening, following and input --------------------------------------------------------

    /** Returns true while the window is open. */
    boolean isOpen() {
        return this.panel.isOpen();
    }

    /** The sex required by the selected layer, only while the window is open. */
    @Nullable
    Gender previewGender() {
        return this.layerTools.previewGender(isOpen());
    }

    /**
     * Opens the window in this frame; it slides in.
     *
     * @param nowSeconds the frame time in seconds
     */
    void open(double nowSeconds) {
        this.panel.open(TITLE, SequencerWidgetLooks.ISOLATED, nowSeconds);
        this.tools.reselect();
        this.model = null;
        updateVisibility();
    }

    /** Closes the window at once; the try stays with the page. */
    void close() {
        this.panel.close();
        this.layers.endDrag();
        this.presets.endDrag();
        updateVisibility();
    }

    /**
     * Shows or hides the window's widgets with the Advanced view.
     *
     * @param shown true while the Advanced view shows and no Inspect view covers it
     */
    void setShown(boolean shown) {
        if (shown != this.shown) {
            this.shown = shown;
            updateVisibility();
        }
    }

    /**
     * Shows the badge and Apply in the preview's room while a try waits, and the swap mark while
     * the effect panel shows a donor with two swatches. A new room places them again, and the badge
     * fits its text to the room.
     *
     * @param room the preview's room in page pixels: the wide box, the box beside a panel or the
     *     Inspect view; null while the window is open or the page hides
     * @param effects true while the effect panel shows
     */
    void showOutside(@Nullable ScreenRectangle room, boolean effects) {
        if (room != null && !room.equals(this.outsideRoom)) {
            this.outsideText = fitBadge(outsideBadgeWidth(room));
            this.outsideBadge =
                    placeOutside(
                            room,
                            this.pageLeft,
                            this.pageTop,
                            this.outsideApply,
                            this.outsideText.width());
        }
        this.outsideRoom = room;
        boolean outside = room != null && this.state.isActive();
        this.outsideApply.visible = outside;
        this.outsideApply.active = outside && !isBusy();
        this.swap.visible = effects && this.swapUseful;
    }

    /** Hides Apply beside the preview and the swap mark: they take no click on another page. */
    void hideOutside() {
        this.outsideRoom = null;
        this.outsideApply.visible = false;
        this.outsideApply.active = false;
        this.swap.visible = false;
    }

    private static int outsideBadgeWidth(ScreenRectangle room) {
        return room.width() - 2 * OUTSIDE_INSET - APPLY_WIDTH - OUTSIDE_GAP;
    }

    /** Places Apply and returns the badge beside it, both in screen pixels. */
    static ScreenRectangle placeOutside(
            ScreenRectangle room, int pageLeft, int pageTop, ChipButton apply, int textWidth) {
        int applyX = pageLeft + room.right() - OUTSIDE_INSET - APPLY_WIDTH;
        int y = pageTop + room.bottom() - OUTSIDE_UP;
        apply.setRectangle(APPLY_WIDTH, BUTTON_HEIGHT, applyX, y);
        int width = Math.min(outsideBadgeWidth(room), textWidth + BADGE_PAD);
        return new ScreenRectangle(applyX - OUTSIDE_GAP - width, y, width, BUTTON_HEIGHT);
    }

    private void updateVisibility() {
        boolean open = this.shown && this.panel.isOpen();
        boolean usable = open && !this.locked;
        this.tools.show(open, open && this.notes.lock() == null);
        this.layers.visible = open;
        this.presets.visible = open;
        this.presets.active = usable;
        for (int i = 0; i < this.chips.size(); i++) {
            ChipButton button = this.chips.get(i);
            button.visible = open;
            button.active = usable;
        }
        this.busyShown = isBusy();
        this.save.active = open && !this.busyShown && !this.colours.isEmpty();
        this.apply.visible = open;
        this.apply.active = usable && this.state.isActive() && !this.busyShown;
    }

    /** Returns true while an Apply or a save waits for the server ({@link ColourRules#isBusy}). */
    private boolean isBusy() {
        return ColourRules.isBusy(this.state, this.presetSave);
    }

    /**
     * Shows a new model, the candidate with the try, and the server's last view. A reference check
     * in each frame; the work runs only on a change.
     *
     * @param shown the model of the candidate with the try
     * @param candidate the model of the candidate without the try
     */
    void follow(EditModel shown, EditModel candidate) {
        if (isBusy() != this.busyShown) {
            updateVisibility();
        }
        EditViewPayload latest = EditView.current();
        if (shown == this.model && candidate == this.candidateModel && latest == this.latestView) {
            return;
        }
        this.latestView = latest;
        this.model = shown;
        this.candidateModel = candidate;
        this.colours = shown.candidate().layerColours();
        this.locked = ColourRules.isLocked(candidate);
        this.keys = ColourRules.layers(shown);
        VariantLayer selected = this.state.selected();
        if (selected == null || !this.keys.contains(selected)) {
            this.state.select(this.keys.isEmpty() ? null : this.keys.getFirst());
        }
        this.swapUseful = ColourRules.followSwap(this.state, shown);
        int extra = shown.editSlots() - PIPS_IN_VIEW;
        this.morePips = extra > 0 ? Component.literal("+" + extra) : Component.empty();
        this.usage = GeneGrid.usage(shown);
        VariantLayer layer = this.state.selected();
        // The notes are of the shown dinosaur alone: the server's view can be of another one.
        this.notes.follow(
                this.page.candidate().viewOf(candidate),
                shown.candidate().getBaseDino(),
                layer,
                this.locked);
        showRows(shown);
        this.layerTools.follow(shown, layer, selectedColour(), this.notes.lock());
        place(this.slide);
        updateVisibility();
    }

    private void showRows(EditModel shown) {
        var base = shown.candidate().getBaseDino();
        this.layers.show(
                base, this.keys, this.colours, this.state.selected(), this.notes, this.font::width);
        List<Map<VariantLayer, LayerColour>> saved =
                base == null ? List.of() : shown.sources().drive().colourPresets(base);
        List<ColourRows.PresetRow> presetRows = new ArrayList<>(saved.size());
        for (int i = 0; i < saved.size(); i++) {
            Map<VariantLayer, LayerColour> preset = saved.get(i);
            presetRows.add(
                    new ColourRows.PresetRow(
                            i,
                            Component.translatable(KEY + "preset", i + 1),
                            presetSwatch(preset),
                            preset.equals(this.colours)));
        }
        this.presets.show(presetRows, this.font::width);
    }

    /** The three colours of a preset's swatch: its first three layers in the window's order. */
    private ColourSwatch presetSwatch(Map<VariantLayer, LayerColour> preset) {
        int[] bands = {this.contrast.dimText(), this.contrast.dimText(), this.contrast.dimText()};
        int band = 0;
        for (VariantLayer key : this.keys) {
            LayerColour colour = preset.get(key);
            if (colour != null && band < bands.length) {
                bands[band++] = ARGB.opaque(colour.rgb());
            }
        }
        return new ColourSwatch(bands[0], bands[1], bands[2]);
    }

    private LayerColour selectedColour() {
        VariantLayer key = this.state.selected();
        return key == null ? LayerColour.UNSET : this.colours.getOrDefault(key, LayerColour.UNSET);
    }

    /** Puts a colour from the tools on the selected layer, as a try. */
    private void changeColour(LayerColour colour) {
        VariantLayer key = this.state.selected();
        if (key == null || this.notes.lock() != null) {
            return;
        }
        this.page.changeColourTry(ColourRules.withLayer(this.colours, key, colour));
    }

    private void selectLayer(VariantLayer key) {
        this.state.select(key);
        this.tools.reselect();
        // The next frame shows the whole window again.
        this.candidateModel = null;
        // A click on the wheel can come before it, so the tools take the new layer now.
        this.notes.follow(
                this.notes.view(), this.model.candidate().getBaseDino(), key, this.locked);
        EditModel shown = this.model;
        if (shown != null) {
            this.layerTools.follow(shown, key, selectedColour(), this.notes.lock());
        }
        updateVisibility();
    }

    private void loadPreset(int index) {
        EditModel shown = this.model;
        Map<VariantLayer, LayerColour> preset =
                shown == null ? null : ColourRules.preset(shown, this.locked, index);
        if (preset != null) {
            this.page.changeColourTry(preset);
        }
    }

    /**
     * Asks the server for a colour try of the shown dinosaur, of the sex that the preview draws;
     * with no dinosaur there is nothing to ask.
     */
    private void press(ColourButton button) {
        DinoData shown = this.model == null ? null : this.model.candidate();
        EntityType<?> base = shown == null ? null : shown.getBaseDino();
        if (base != null) {
            Gender sex = ColourRules.shownSex(shown, previewGender());
            Services.NETWORK.sendToServer(
                    new ColourButtonPayload(this.containerId, button, base, sex));
        }
    }

    /**
     * Sends "Save preset" while nothing waits ({@link ColourRules#isBusy}) and the try has a colour
     * ({@link PresetSave#isEmpty}); "Preset saved" or the reason shows at the server's answer to
     * this save ({@link #presetAnswered}).
     */
    private void savePreset() {
        EditModel shown = this.model;
        SaveColourPresetPacket packet =
                shown == null || isBusy() ? null : this.presetSave.start(this.containerId, shown);
        if (packet != null) {
            Services.NETWORK.sendToServer(packet);
            updateVisibility();
        }
    }

    /**
     * Takes the server's answer to a save: the answer to the waiting save ends its wait.
     *
     * @return "Preset saved" or the reason, for the page to show; null for another save's answer
     */
    @Nullable
    Component presetAnswered(EditAnswerPayload answer) {
        Component shown = this.presetSave.answered(answer.number(), answer.verdict());
        if (shown != null) {
            updateVisibility();
        }
        return shown;
    }

    /**
     * Takes a click on Apply beside the preview before an open picker or gene control can take it
     * as a click outside itself and close.
     *
     * @param event the click
     * @return true when Apply took the click
     */
    boolean clickOutsideApply(MouseButtonEvent event) {
        if (!this.outsideApply.visible || !this.outsideApply.isMouseOver(event.x(), event.y())) {
            return false;
        }
        return this.outsideApply.mouseClicked(event, false);
    }

    /**
     * Closes the window on a click outside it or on its close mark, and takes that click. The close
     * mark plays the vanilla click.
     *
     * @param event the click
     * @param nowSeconds the frame time in seconds
     * @return true when the click closed the window
     */
    boolean mouseClicked(MouseButtonEvent event, double nowSeconds) {
        if (!this.shown
                || !this.panel.isOpen()
                || !ColourRules.closesAt(this.panel, event.x(), event.y(), nowSeconds)) {
            return false;
        }
        if (this.panel.isOnCloseMark(event.x(), event.y(), nowSeconds)) {
            AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
        }
        this.page.closeGene();
        return true;
    }

    /**
     * Returns the hover text under the pointer: the whole of a cut text, what a slider does, the
     * edit slots in use, or why the tools are locked.
     *
     * @param x the mouse x in GUI pixels
     * @param y the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int x, int y) {
        if (this.outsideApply.visible) {
            if (this.outsideBadge.containsPoint(x, y)) {
                return cutText(this.outsideText);
            }
            if (isOver(this.outsideApply, x, y)) {
                return isBusy() ? ColourRules.WAITING : cutText(this.outsideApply.text());
            }
        }
        if (!this.shown || !this.panel.isOpen()) {
            return null;
        }
        Component text = windowTooltip(x, y);
        if (text != null) {
            return text;
        }
        return this.window.containsPoint(x, y) ? this.notes.lockTooltip(this.tools, x, y) : null;
    }

    private @Nullable Component windowTooltip(int x, int y) {
        int left = this.window.left() + this.slide;
        int top = this.window.top();
        int pipsLeft = left + TITLE_X + this.titleWidth;
        boolean onPips = x >= pipsLeft && x < pipsLeft + PIPS_ROOM;
        if (onPips && y >= top + 2 && y < top + 13) {
            return this.usage;
        }
        if (this.layers.isMouseOver(x, y)) {
            return this.layers.tooltip();
        }
        if (this.presets.isMouseOver(x, y)) {
            return this.presets.tooltip();
        }
        if (isBusy() && (isOver(this.save, x, y) || isOver(this.apply, x, y))) {
            return ColourRules.WAITING;
        }
        if (this.colours.isEmpty() && isOver(this.save, x, y)) {
            return ColourRules.EMPTY_PRESET;
        }
        for (int i = 0; i < this.chips.size(); i++) {
            if (this.chips.get(i).isMouseOver(x, y)) {
                return cutText(this.chips.get(i).text());
            }
        }
        if (this.apply.isMouseOver(x, y)) {
            return cutText(this.apply.text());
        }
        if (this.state.isActive()
                && x >= left + SLIDER_X
                && x < left + SLIDER_X + this.windowBadge.width() + BADGE_PAD
                && y >= this.apply.getY()
                && y < this.apply.getY() + BUTTON_HEIGHT) {
            return cutText(this.windowBadge);
        }
        return textTooltip(x - left, y - top);
    }

    /** The whole of a cut heading or note, or a slider's text, at a place in the window. */
    private @Nullable Component textTooltip(int x, int y) {
        if (y >= LAYERS_Y && y < LAYERS_Y + TEXT_HEIGHT && x >= RIGHT_X) {
            return cutText(this.layersTitle);
        }
        if (y >= PRESETS_Y && y < PRESETS_Y + TEXT_HEIGHT && x >= RIGHT_X) {
            return cutText(this.presetsTitle);
        }
        Component slider =
                x < SLIDER_X || x >= VALUE_RIGHT ? null : this.layerTools.tooltip(y - LABEL_Y);
        return slider != null ? slider : this.notes.tooltip(x, y);
    }

    /**
     * Returns true when the pointer is on a shown widget, also an inactive one: {@link
     * AbstractWidget#isMouseOver} is false for an inactive widget, so the hover text of an Apply or
     * a Save preset that waits needs the drawn box.
     */
    private static boolean isOver(AbstractWidget widget, int x, int y) {
        return widget.visible && widget.getRectangle().containsPoint(x, y);
    }

    private static @Nullable Component cutText(FittedText text) {
        return text.cut() ? text.full() : null;
    }

    // ---- Drawing --------------------------------------------------------------------------------

    /**
     * Draws the open window: the panel, the edit-slot marks, the wheel, the sliders, the lists and
     * the buttons.
     *
     * @param graphics the graphics of the frame
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param nowSeconds the frame time in seconds
     * @param stepSeconds the time since the last frame in seconds
     * @param keyboard true after a key press
     */
    void extract(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            double nowSeconds,
            double stepSeconds,
            boolean keyboard) {
        EditModel shown = this.model;
        if (!this.shown || !this.panel.isOpen() || shown == null) {
            return;
        }
        int offset = this.panel.slideOffset(nowSeconds);
        if (offset != this.slide) {
            place(offset);
        }
        this.panel.extract(graphics, this.font, nowSeconds);
        int x = this.window.left() + offset;
        int y = this.window.top();
        extractPips(graphics, shown, x, y);
        extractWheel(graphics, x, y, mouseX, mouseY);
        extractSliders(graphics, x, y, mouseX, mouseY);
        int dim = this.contrast.dimText();
        graphics.text(this.font, this.layersTitle.shown(), x + RIGHT_X, y + LAYERS_Y, dim, true);
        graphics.text(this.font, this.presetsTitle.shown(), x + RIGHT_X, y + PRESETS_Y, dim, true);
        this.layers.prepareFrame(nowSeconds, stepSeconds, mouseX, mouseY, 1);
        this.layers.extractRenderState(graphics, mouseX, mouseY, 0);
        this.presets.prepareFrame(nowSeconds, stepSeconds, mouseX, mouseY, 1);
        this.presets.extractRenderState(graphics, mouseX, mouseY, 0);
        extractButtons(graphics, mouseX, mouseY, stepSeconds, keyboard);
    }

    /** Draws up to five edit-slot marks after the title, then "+3" for more slots. */
    private void extractPips(GuiGraphicsExtractor graphics, EditModel shown, int x, int y) {
        int count = Math.min(shown.editSlots(), PIPS_IN_VIEW);
        int pipX = x + TITLE_X + this.titleWidth + 4;
        for (int i = 0; i < count; i++) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    GeneControl.filled(shown, i) ? USED_PIP : this.emptyPip,
                    pipX + i * PIP_STEP,
                    y + 6,
                    6,
                    5);
        }
        graphics.text(
                this.font,
                this.morePips,
                pipX + count * PIP_STEP,
                y + 5,
                this.contrast.dimText(),
                true);
    }

    private void extractWheel(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
        int backdrop = ARGB.multiplyAlpha(ARGB.opaque(selectedColour().rgb()), BACKDROP_ALPHA);
        int size = WHEEL_SIZE + 2;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerWidgetLooks.SWATCH_BAND,
                x + WHEEL_X - 1,
                y + WHEEL_Y - 1,
                size,
                size,
                backdrop);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.frame,
                x + WHEEL_X - 1,
                y + WHEEL_Y - 1,
                size,
                size);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.frame,
                x + STRIP_X - 1,
                y + WHEEL_Y - 1,
                STRIP_WIDTH + 2,
                size);
        this.tools.wheel().extractRenderState(graphics, mouseX, mouseY, 0);
        this.tools.strip().extractRenderState(graphics, mouseX, mouseY, 0);
    }

    /** Draws each name and value above its track and the notes below the last track. */
    private void extractSliders(
            GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
        int count = ColourTools.SETTINGS.size();
        for (int i = 0; i < count; i++) {
            this.tools.slider(i).extractRenderState(graphics, mouseX, mouseY, 0);
        }
        for (int i = 0; i < count; i++) {
            int colour = this.tools.slider(i).isActive() ? -1 : this.contrast.dimText();
            int labelY = y + LABEL_Y + i * ColourTools.SLIDER_PITCH;
            Component label = this.layerTools.names.get(i).shown();
            graphics.text(this.font, label, x + SLIDER_X, labelY, colour, true);
            Component value = this.tools.value(i);
            int valueX = x + VALUE_RIGHT - this.font.width(value);
            graphics.text(this.font, value, valueX, labelY, colour, true);
        }
        this.notes.extract(graphics, x, y);
    }

    private void extractButtons(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, double step, boolean keyboard) {
        int dim = this.contrast.dimText();
        for (int i = 0; i < this.chips.size(); i++) {
            ChipButton button = this.chips.get(i);
            button.step(step, mouseX, mouseY, keyboard);
            button.extractChip(graphics, this.font, this.chip, button.active ? -1 : dim);
        }
        this.apply.step(step, mouseX, mouseY, keyboard);
        if (!this.state.isActive()) {
            this.apply.extractChip(graphics, this.font, this.chip, dim);
            return;
        }
        int badgeX = this.window.left() + this.slide + SLIDER_X;
        int width = this.windowBadge.width() + BADGE_PAD;
        extractBadge(graphics, this.windowBadge, badgeX, this.apply.getY(), width);
        extractApply(graphics, this.apply);
    }

    /** Draws Apply lit, or dim while an Apply waits for the server. */
    private void extractApply(GuiGraphicsExtractor graphics, ChipButton button) {
        if (button.active) {
            button.extractLit(graphics, this.font);
        } else {
            button.extractChip(graphics, this.font, this.chip, this.contrast.dimText());
        }
    }

    /**
     * Draws the swap mark, and the badge and Apply in the preview's room while a try waits and the
     * window is closed.
     *
     * @param graphics the graphics of the frame
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param stepSeconds the time since the last frame in seconds
     * @param keyboard true after a key press
     */
    void extractOutside(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            double stepSeconds,
            boolean keyboard) {
        if (this.swap.visible) {
            this.swap.step(stepSeconds, mouseX, mouseY, keyboard);
            int colour =
                    this.state.isSwapped()
                            ? SequencerWidgetLooks.HIGHLIGHT
                            : this.contrast.dimText();
            this.swap.extractLabel(graphics, this.font, colour);
        }
        if (!this.outsideApply.visible) {
            return;
        }
        ScreenRectangle badge = this.outsideBadge;
        extractBadge(graphics, this.outsideText, badge.left(), badge.top(), badge.width());
        this.outsideApply.step(stepSeconds, mouseX, mouseY, keyboard);
        extractApply(graphics, this.outsideApply);
    }

    /** Draws the amber "Unapplied changes" badge (the add row's look, D354: a word, not a hue). */
    private void extractBadge(
            GuiGraphicsExtractor graphics, FittedText text, int x, int y, int width) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                BADGE_FILL,
                x,
                y,
                width,
                BUTTON_HEIGHT,
                SequencerWidgetLooks.CHIP_PLATE);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                BADGE_EDGE,
                x,
                y,
                width,
                BUTTON_HEIGHT,
                SequencerWidgetLooks.NEXT_COLOUR);
        graphics.text(
                this.font,
                text.shown(),
                x + BADGE_TEXT_X,
                y + 2,
                SequencerWidgetLooks.NEXT_COLOUR,
                true);
    }

    // ---- Parts ---------------------------------------------------------------------------------

    /** A button in the cut-corner chip that plays the vanilla click, as each colour button does. */
    static class ChipButton extends TextButton {
        ChipButton(Component message, int textX, Runnable press) {
            super(message, textX, BUTTON_HEIGHT, press);
        }

        /** Draws the chip and the label. */
        final void extractChip(
                GuiGraphicsExtractor graphics, Font font, Identifier chip, int colour) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED, chip, getX(), getY(), getWidth(), getHeight());
            extractLabel(graphics, font, colour);
        }

        /** Draws the lit Apply: the add row's look in the screen's cyan. */
        final void extractLit(GuiGraphicsExtractor graphics, Font font) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    BADGE_FILL,
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight(),
                    SequencerWidgetLooks.CHIP_PLATE);
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    BADGE_EDGE,
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight(),
                    SequencerWidgetLooks.HIGHLIGHT);
            extractLabel(graphics, font, SequencerWidgetLooks.HIGHLIGHT);
        }

        @Override
        public void playDownSound(SoundManager soundManager) {
            playButtonClickSound(soundManager);
        }
    }

    /** The swap mark of the donor swatches: "⇄", read by the screen reader by its full name. */
    private static final class SwapButton extends ChipButton {
        SwapButton(Runnable press) {
            super(Component.translatable(KEY + "swap"), 1, press);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, Component.translatable(KEY + "swap.narration"));
        }
    }

    /**
     * The tools on the selected layer, with the sliders' names and hover texts. Nothing is under
     * the base layer, so it is always solid (D920): its opacity slider is locked at 100 %, and its
     * colour keeps the opacity that it has. Needs no screen, so the unit tests drive it.
     */
    static final class LayerTools {
        final ColourTools widgets;
        final List<FittedText> names;
        private final Consumer<LayerColour> onChange;

        /** Made only on a change: the tooltip splits each new text into its lines. */
        private List<Component> tips;

        private LayerColour stored = LayerColour.UNSET;
        private @Nullable Gender layerGender;
        private boolean onBase;
        private @Nullable Component lock;

        LayerTools(
                ContrastLevel contrast, Font font, int nameRoom, Consumer<LayerColour> onChange) {
            this.widgets = new ColourTools(contrast, this::change);
            this.names =
                    ColourTools.SETTINGS.stream()
                            .map(setting -> FittedText.of(setting.label(), nameRoom, font, false))
                            .toList();
            this.onChange = onChange;
            this.tips = makeTips();
        }

        /** Only a layer selection or a new model has to check the sexes of the layer. */
        void follow(
                EditModel shown,
                @Nullable VariantLayer layer,
                LayerColour colour,
                @Nullable Component lock) {
            this.layerGender = ColourRules.layerGender(shown, layer);
            follow(layer, colour, ColourRules.startRgb(shown, layer, this.layerGender), lock);
        }

        @Nullable
        Gender previewGender(boolean open) {
            return open ? this.layerGender : null;
        }

        /** Shows the colour of the selected layer; {@code lock} says why it is locked, or null. */
        void follow(
                @Nullable VariantLayer layer,
                LayerColour colour,
                int startRgb,
                @Nullable Component lock) {
            boolean base = layer != null && BaseSpecies.BASE_LAYER.equals(layer.layer());
            if (base != this.onBase || !Objects.equals(lock, this.lock)) {
                this.onBase = base;
                this.lock = lock;
                this.tips = makeTips();
                int opacity = ColourTools.SETTINGS.indexOf(ColourRules.Setting.OPACITY);
                this.widgets.slider(opacity).setMovable(!base);
            }
            this.stored = colour;
            this.widgets.follow(withBaseOpacity(colour, LayerColour.MAX_PERCENT), startRgb);
        }

        private void change(LayerColour colour) {
            this.onChange.accept(withBaseOpacity(colour, this.stored.opacityPercent()));
        }

        /** Changes nothing on another layer or on a base with no colour of its own yet. */
        private LayerColour withBaseOpacity(LayerColour colour, int percent) {
            return this.onBase && !this.stored.isUnset()
                    ? ColourRules.withPercent(colour, ColourRules.Setting.OPACITY, percent)
                    : colour;
        }

        /** The name and track share a tooltip, including the grab margin on the name. */
        @Nullable
        Component tooltip(int y) {
            boolean onSliders = y >= 0 && y < this.tips.size() * ColourTools.SLIDER_PITCH;
            return onSliders ? this.tips.get(y / ColourTools.SLIDER_PITCH) : null;
        }

        /** The whole of a cut name, what the slider does, and why it is locked. */
        private List<Component> makeTips() {
            List<Component> made = new ArrayList<>(this.names.size());
            for (int i = 0; i < this.names.size(); i++) {
                Component tip = ColourTools.SETTINGS.get(i).tip(this.onBase);
                FittedText name = this.names.get(i);
                if (name.cut()) {
                    tip = CommonComponents.joinLines(name.full(), tip);
                }
                made.add(this.lock == null ? tip : CommonComponents.joinLines(tip, this.lock));
            }
            return List.copyOf(made);
        }
    }
}
