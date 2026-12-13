package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The colour window of the Edit tab's Advanced view (F1.5 Task 20, picture C5 option B, D583, D584,
 * D811): a raised window over the gene grid side with the colour wheel, its brightness strip on a
 * backdrop in the picked colour, saturation, opacity and tint strength of the selected layer, the
 * layer list, the drive's presets with "Save preset", Natural, Random, Reset, the "Unapplied
 * changes" badge and Apply. It also draws the badge and Apply beside the preview while a try waits
 * and the window is closed, and the swap mark of the donor swatches.
 *
 * <p>A change of a tool is a colour try ({@link ColourTry}): it shows on the preview at once and
 * changes nothing on the server until Apply sends the candidate in the checked edit packet. The
 * page holds the try, so it outlives the window, a view change and a resize; closing the screen
 * drops it. The page builds a new control on each {@code init} and passes the same try. The rules
 * are in {@link ColourRules} and the two lists in {@link ColourRows}. Client thread only.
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
    private static final Component HIDDEN_NONE = Component.translatable(KEY + "hidden_none");
    private static final Component UNAPPLIED = Component.translatable(KEY + "unapplied");
    private static final Component SAVED = Component.translatable(KEY + "saved");
    private static final int BUTTON_HEIGHT = 11;
    private static final int PIPS_IN_VIEW = 5;
    private static final int PIP_STEP = 7;
    private static final float BACKDROP_ALPHA = 0.4F;

    /** The places inside the window, from its left top corner (picture C5 B at GUI scale 3). */
    private static final int WHEEL_X = 5;

    private static final int WHEEL_Y = 16;
    private static final int WHEEL_SIZE = 82;
    private static final int STRIP_X = 93;
    private static final int STRIP_WIDTH = 3;
    private static final int SLIDER_X = 4;
    private static final int SLIDER_WIDTH = 68;
    private static final int LABEL_Y = 100;
    private static final int SLIDER_PITCH = 13;
    private static final int SLIDER_DOWN = 7;
    private static final int VALUE_RIGHT = 100;
    private static final int HIDDEN_Y = 142;
    private static final int BUTTON_Y = 150;
    private static final int APPLY_Y = 161;
    private static final int RIGHT_X = 106;
    private static final int LAYERS_Y = 16;
    private static final int PRESETS_Y = 94;
    private static final int SAVE_Y = 128;

    /** The badge and Apply beside the preview, in page pixels (picture C1, one row up). */
    private static final ScreenRectangle OUTSIDE_BADGE = new ScreenRectangle(202, 97, 98, 11);

    private static final ScreenRectangle OUTSIDE_APPLY = new ScreenRectangle(302, 97, 36, 11);

    /** The swap mark in the middle of the effect panel, between its two columns. */
    private static final ScreenRectangle SWAP = new ScreenRectangle(218, 152, 10, 9);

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
    private final Component badgeText;
    private final ColourWheel wheel;
    private final BrightnessStrip strip;
    private final List<ShareSlider> sliders = new ArrayList<>(ColourRules.Setting.values().length);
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
    private final List<Component> values = new ArrayList<>(ColourRules.Setting.values().length);
    private @Nullable EditModel model;
    private @Nullable EditModel candidateModel;
    private Map<VariantLayer, LayerColour> colours = Map.of();
    private List<VariantLayer> keys = List.of();
    private @Nullable LayerColour toolColour;
    private boolean locked;
    private boolean swapUseful;
    private boolean shown;
    private boolean outsideShown;
    private int slide;

    /**
     * Makes the window and its widgets, closed, and adds the widgets to the screen.
     *
     * @param page the Edit page, which holds the candidate and the try
     * @param screen the Sequencer screen
     * @param state the page's colour try
     * @param left the left edge of the page
     * @param top the top edge of the page
     * @param contrast the player's contrast level
     */
    ColourControl(
            EditPage page,
            SequencerScreen screen,
            ColourTry state,
            int left,
            int top,
            ContrastLevel contrast) {
        this.page = page;
        this.state = Objects.requireNonNull(state, "state");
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
        this.badgeText =
                Component.literal(
                        TextFit.fit(
                                UNAPPLIED.getString(),
                                OUTSIDE_BADGE.width() - 6,
                                this.font::width));
        this.wheel = screen.addPageWidget(newWheel());
        this.strip = screen.addPageWidget(newStrip());
        for (ColourRules.Setting setting : ColourRules.Setting.values()) {
            this.sliders.add(screen.addPageWidget(newSlider(setting)));
            this.values.add(Component.empty());
        }
        this.layers = screen.addPageWidget(new ColourRows.LayerList(this::selectLayer));
        this.presets = screen.addPageWidget(new ColourRows.PresetList(this::loadPreset));
        this.natural = screen.addPageWidget(button("natural", 43, () -> press(Roll.NATURAL)));
        this.random = screen.addPageWidget(button("random", 43, () -> press(Roll.RANDOM)));
        this.reset = screen.addPageWidget(button("reset", 35, () -> press(Roll.RESET)));
        this.apply = screen.addPageWidget(button("apply", 36, page::applyColours));
        this.save = screen.addPageWidget(button("save", 68, this::savePreset));
        this.chips = List.of(this.natural, this.random, this.reset, this.save);
        this.outsideApply = screen.addPageWidget(button("apply", 36, page::applyColours));
        this.outsideApply.setPosition(left + OUTSIDE_APPLY.left(), top + OUTSIDE_APPLY.top());
        this.swap = screen.addPageWidget(new SwapButton(this.state::swap));
        this.swap.setRectangle(SWAP.width(), SWAP.height(), left + SWAP.left(), top + SWAP.top());
        this.swap.fit(SWAP.width() - 1, this.font);
        place(0);
        updateVisibility();
    }

    private ColourWheel newWheel() {
        ColourWheel.Texts texts =
                new ColourWheel.Texts(
                        Component.translatable(KEY + "wheel"),
                        Component.translatable(KEY + "hue"),
                        Component.translatable(KEY + "saturation"),
                        Component.translatable(KEY + "wheel_usage"));
        return new ColourWheel(
                SequencerWidgetLooks.COLOUR_WHEEL, texts, this::wheelChanged, () -> {});
    }

    private BrightnessStrip newStrip() {
        return new BrightnessStrip(
                SequencerWidgetLooks.BRIGHTNESS_STRIP,
                Component.translatable(KEY + "brightness"),
                this::stripChanged,
                () -> {});
    }

    private ShareSlider newSlider(ColourRules.Setting setting) {
        IntConsumer change = value -> percentChanged(setting, value);
        return new ShareSlider(
                SequencerWidgetLooks.shareSlider(this.contrast),
                setting.label(),
                change,
                ignored -> {});
    }

    private ChipButton button(String key, int width, Runnable press) {
        ChipButton button = new ChipButton(Component.translatable(KEY + key), 4, press);
        button.setRectangle(width, BUTTON_HEIGHT, 0, 0);
        button.fit(width - 8, this.font);
        return button;
    }

    /** Puts the widgets where the window is drawn at a slide offset. */
    private void place(int offset) {
        this.slide = offset;
        int x = this.window.left() + offset;
        int y = this.window.top();
        this.wheel.setRectangle(WHEEL_SIZE, WHEEL_SIZE, x + WHEEL_X, y + WHEEL_Y);
        this.strip.setRectangle(STRIP_WIDTH, WHEEL_SIZE, x + STRIP_X, y + WHEEL_Y);
        for (int i = 0; i < this.sliders.size(); i++) {
            int sliderY = y + LABEL_Y + i * SLIDER_PITCH + SLIDER_DOWN;
            this.sliders
                    .get(i)
                    .setRectangle(SLIDER_WIDTH, ShareSlider.HEIGHT, x + SLIDER_X, sliderY);
        }
        this.layers.setPosition(x + RIGHT_X, y + LAYERS_Y + 9);
        this.presets.setPosition(x + RIGHT_X, y + PRESETS_Y + 9);
        this.natural.setPosition(x + SLIDER_X, y + BUTTON_Y);
        this.random.setPosition(x + 51, y + BUTTON_Y);
        this.reset.setPosition(x + 98, y + BUTTON_Y);
        this.apply.setPosition(x + (this.state.isActive() ? 105 : SLIDER_X), y + APPLY_Y);
        this.save.setPosition(x + RIGHT_X, y + SAVE_Y);
    }

    // ---- Opening, following and input --------------------------------------------------------

    /** Returns true while the window is open. */
    boolean isOpen() {
        return this.panel.isOpen();
    }

    /**
     * Opens the window in this frame; it slides in.
     *
     * @param nowSeconds the frame time in seconds
     */
    void open(double nowSeconds) {
        this.panel.open(TITLE, SequencerWidgetLooks.ISOLATED, nowSeconds);
        this.toolColour = null;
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
     * Shows the badge and Apply beside the preview while a try waits, and the swap mark while the
     * effect panel shows a donor with two swatches.
     *
     * @param outside true while the preview has its whole room and the window is closed
     * @param effects true while the effect panel shows
     */
    void showOutside(boolean outside, boolean effects) {
        this.outsideShown = outside && this.state.isActive();
        this.outsideApply.visible = this.outsideShown;
        this.outsideApply.active = this.outsideShown;
        this.swap.visible = effects && this.swapUseful;
    }

    private void updateVisibility() {
        boolean open = this.shown && this.panel.isOpen();
        boolean tools = open && !this.locked;
        this.wheel.visible = open;
        this.wheel.active = tools;
        this.strip.visible = open;
        this.strip.active = tools;
        for (ShareSlider slider : this.sliders) {
            slider.visible = open;
            slider.active = tools;
        }
        this.layers.visible = open;
        this.presets.visible = open;
        this.presets.active = tools;
        this.natural.visible = open;
        this.natural.active = tools;
        this.random.visible = open;
        this.random.active = tools;
        this.reset.visible = open;
        this.reset.active = tools;
        this.apply.visible = open;
        this.apply.active = tools && this.state.isActive();
        this.save.visible = open;
    }

    /**
     * Shows a new model: the candidate with the try. A reference check in each frame; the work runs
     * only on a change.
     *
     * @param shown the model of the candidate with the try
     * @param candidate the model of the candidate without the try
     */
    void follow(EditModel shown, EditModel candidate) {
        if (shown == this.model && candidate == this.candidateModel) {
            return;
        }
        this.model = shown;
        this.candidateModel = candidate;
        this.colours = shown.candidate().layerColours();
        this.locked = ColourRules.isLocked(candidate);
        this.keys = ColourRules.layers(shown);
        VariantLayer selected = this.state.selected();
        if (selected == null || !this.keys.contains(selected)) {
            this.state.select(this.keys.isEmpty() ? null : this.keys.getFirst());
        }
        this.swapUseful = hasTwoSwatches(shown);
        showRows(shown);
        refreshTools();
        place(this.slide);
        updateVisibility();
    }

    private static boolean hasTwoSwatches(EditModel model) {
        for (EditModel.MixRow row : model.mixRows()) {
            List<Integer> swatches =
                    ColourRules.swatchColours(model.sources().table().of(row.animal()));
            if (!row.base() && swatches.size() == ColourRules.SWATCHES) {
                return true;
            }
        }
        return false;
    }

    private void showRows(EditModel shown) {
        int dim = this.contrast.dimText();
        List<ColourRows.LayerRow> rows = new ArrayList<>(this.keys.size());
        for (VariantLayer key : this.keys) {
            LayerColour colour = this.colours.getOrDefault(key, LayerColour.UNSET);
            int swatch = colour.isUnset() ? dim : ARGB.opaque(colour.rgb());
            boolean selected = key.equals(this.state.selected());
            rows.add(new ColourRows.LayerRow(key, ColourRules.layerName(key), swatch, selected));
        }
        this.layers.show(rows, this.font::width);
        var base = shown.candidate().getBaseDino();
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
        this.presets.show(presetRows);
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

    /** Sets the wheel, the strip and the sliders from the selected layer's colour. */
    private void refreshTools() {
        LayerColour colour = selectedColour();
        if (colour.equals(this.toolColour)) {
            return;
        }
        this.toolColour = colour;
        LayerColour shown = colour.isUnset() ? LayerColour.of(colour.rgb()) : colour;
        ColourRules.Hsv hsv = ColourRules.hsv(shown.rgb());
        this.wheel.setColour(hsv.hue(), hsv.saturation());
        this.wheel.setBrightness(hsv.value());
        this.strip.setBrightness(hsv.value());
        updateStripTint();
        int[] percents = {
            shown.saturationPercent(), shown.opacityPercent(), shown.tintStrengthPercent()
        };
        ColourSwatch fill =
                new ColourSwatch(
                        ARGB.opaque(shown.rgb()),
                        ARGB.opaque(shown.rgb()),
                        ARGB.opaque(shown.rgb()));
        for (int i = 0; i < this.sliders.size(); i++) {
            this.sliders.get(i).setValue(percents[i]);
            this.sliders.get(i).setColours(fill);
            this.values.set(i, Component.literal(percents[i] + "%"));
        }
    }

    private void updateStripTint() {
        this.strip.setTint(
                Mth.hsvToRgb((float) this.wheel.hue(), (float) this.wheel.saturation(), 1F));
    }

    private LayerColour selectedColour() {
        VariantLayer key = this.state.selected();
        return key == null ? LayerColour.UNSET : this.colours.getOrDefault(key, LayerColour.UNSET);
    }

    private void wheelChanged(double hue, double saturation) {
        updateStripTint();
        double brightness = this.strip.brightness();
        changeColour(ColourRules.pick(selectedColour(), hue, saturation, brightness));
    }

    private void stripChanged(double brightness) {
        this.wheel.setBrightness(brightness);
        double hue = this.wheel.hue();
        double saturation = this.wheel.saturation();
        changeColour(ColourRules.pick(selectedColour(), hue, saturation, brightness));
    }

    private void percentChanged(ColourRules.Setting setting, int percent) {
        this.values.set(setting.ordinal(), Component.literal(percent + "%"));
        changeColour(ColourRules.withPercent(selectedColour(), setting, percent));
    }

    /** Puts a colour from the tools on the selected layer, as a try. */
    private void changeColour(LayerColour colour) {
        VariantLayer key = this.state.selected();
        if (key == null || this.locked) {
            return;
        }
        this.toolColour = colour;
        this.page.changeColourTry(ColourRules.withLayer(this.colours, key, colour));
    }

    private void selectLayer(VariantLayer key) {
        this.state.select(key);
        this.toolColour = null;
        this.model = null;
    }

    private void loadPreset(int index) {
        EditModel shown = this.model;
        var base = shown == null ? null : shown.candidate().getBaseDino();
        if (base == null || this.locked) {
            return;
        }
        List<Map<VariantLayer, LayerColour>> saved = shown.sources().drive().colourPresets(base);
        if (index < saved.size()) {
            this.page.changeColourTry(saved.get(index));
        }
    }

    private void press(Roll roll) {
        var gameMode = Minecraft.getInstance().gameMode;
        if (gameMode != null) {
            gameMode.handleInventoryButtonClick(this.containerId, roll.button.getId());
        }
    }

    private void savePreset() {
        EditModel shown = this.model;
        if (shown != null) {
            Services.NETWORK.sendToServer(ColourRules.presetPacket(this.containerId, shown));
            this.page.showEvent(SAVED, SequencerSprites.MESSAGE_ACCENT);
        }
    }

    /**
     * Closes the window on a click outside it or on its close mark, and takes that click.
     *
     * @param event the click
     * @param nowSeconds the frame time in seconds
     * @return true when the click closed the window
     */
    boolean mouseClicked(MouseButtonEvent event, double nowSeconds) {
        if (!this.shown || !this.panel.isOpen()) {
            return false;
        }
        if (ColourRules.closesAt(this.panel, event.x(), event.y(), nowSeconds)) {
            this.page.closeGene();
            return true;
        }
        return false;
    }

    /**
     * Returns the hover text under the pointer: why the tools are locked, or a cut row name.
     *
     * @param x the mouse x in GUI pixels
     * @param y the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int x, int y) {
        if (!this.shown || !this.panel.isOpen()) {
            return null;
        }
        Component cut = this.layers.isMouseOver(x, y) ? this.layers.tooltip() : null;
        if (cut == null && this.presets.isMouseOver(x, y)) {
            cut = this.presets.tooltip();
        }
        if (cut != null) {
            return cut;
        }
        return this.locked && this.window.containsPoint(x, y) ? ColourRules.NO_SLOT : null;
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
        graphics.text(this.font, ColourRows.LAYERS_TITLE, x + RIGHT_X, y + LAYERS_Y, dim, true);
        graphics.text(this.font, ColourRows.PRESETS_TITLE, x + RIGHT_X, y + PRESETS_Y, dim, true);
        this.layers.prepareFrame(nowSeconds, stepSeconds, mouseX, mouseY, 1);
        this.layers.extractRenderState(graphics, mouseX, mouseY, 0);
        this.presets.prepareFrame(nowSeconds, stepSeconds, mouseX, mouseY, 1);
        this.presets.extractRenderState(graphics, mouseX, mouseY, 0);
        extractButtons(graphics, mouseX, mouseY, stepSeconds, keyboard);
    }

    private void extractPips(GuiGraphicsExtractor graphics, EditModel shown, int x, int y) {
        int count = Math.min(shown.editSlots(), PIPS_IN_VIEW);
        int pipX = x + 5 + this.titleWidth + 4;
        for (int i = 0; i < count; i++) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    GeneControl.filled(shown, i) ? USED_PIP : this.emptyPip,
                    pipX + i * PIP_STEP,
                    y + 6,
                    6,
                    5);
        }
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
        this.wheel.extractRenderState(graphics, mouseX, mouseY, 0);
        this.strip.extractRenderState(graphics, mouseX, mouseY, 0);
    }

    private void extractSliders(
            GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
        int colour = this.locked ? this.contrast.dimText() : -1;
        for (ColourRules.Setting setting : ColourRules.Setting.values()) {
            int i = setting.ordinal();
            int labelY = y + LABEL_Y + i * SLIDER_PITCH;
            graphics.text(this.font, setting.label(), x + SLIDER_X, labelY, colour, true);
            Component value = this.values.get(i);
            int valueX = x + VALUE_RIGHT - this.font.width(value);
            graphics.text(this.font, value, valueX, labelY, colour, true);
            this.sliders.get(i).extractRenderState(graphics, mouseX, mouseY, 0);
        }
        graphics.text(
                this.font, HIDDEN_NONE, x + SLIDER_X, y + HIDDEN_Y, this.contrast.dimText(), true);
    }

    private void extractButtons(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, double step, boolean keyboard) {
        int dim = this.contrast.dimText();
        for (ChipButton button : this.chips) {
            button.step(step, mouseX, mouseY, keyboard);
            button.extractChip(graphics, this.font, this.chip, button.active ? -1 : dim);
        }
        this.apply.step(step, mouseX, mouseY, keyboard);
        if (!this.state.isActive()) {
            this.apply.extractChip(graphics, this.font, this.chip, dim);
            return;
        }
        int badgeX = this.window.left() + this.slide + SLIDER_X;
        extractBadge(graphics, badgeX, this.apply.getY(), OUTSIDE_BADGE.width());
        this.apply.extractLit(graphics, this.font);
    }

    /**
     * Draws the badge and Apply beside the preview while a try waits and the window is closed.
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
        if (!this.outsideShown) {
            return;
        }
        extractBadge(
                graphics,
                this.pageLeft + OUTSIDE_BADGE.left(),
                this.pageTop + OUTSIDE_BADGE.top(),
                OUTSIDE_BADGE.width());
        this.outsideApply.step(stepSeconds, mouseX, mouseY, keyboard);
        this.outsideApply.extractLit(graphics, this.font);
    }

    /** Draws the amber "Unapplied changes" badge (the add row's look, D354: a word, not a hue). */
    private void extractBadge(GuiGraphicsExtractor graphics, int x, int y, int width) {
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
                this.font, this.badgeText, x + 3, y + 2, SequencerWidgetLooks.NEXT_COLOUR, true);
    }

    // ---- Parts ---------------------------------------------------------------------------------

    /** The three colour buttons and their menu buttons (F1.5 Task 11). */
    private enum Roll {
        NATURAL(SequencerMenu.MenuButton.COLOUR_NATURAL),
        RANDOM(SequencerMenu.MenuButton.COLOUR_RANDOM),
        RESET(SequencerMenu.MenuButton.COLOUR_RESET);

        private final SequencerMenu.MenuButton button;

        Roll(SequencerMenu.MenuButton button) {
            this.button = button;
        }
    }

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
}
