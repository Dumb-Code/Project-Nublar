package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The two lists of the Edit tab's colour window ({@link ColourControl}, F1.5 Task 20): the layer
 * list and the preset list, with 11 px rows that scroll by the mouse wheel and their bar. Client
 * thread only.
 */
final class ColourRows {
    /** What the screen reader calls the layer list: "Layers". */
    static final Component LAYERS_TITLE = Component.translatable(ColourControl.KEY + "layers");

    /** What the screen reader calls the preset list: "Presets". */
    static final Component PRESETS_TITLE = Component.translatable(ColourControl.KEY + "presets");

    private ColourRows() {
        throw new AssertionError("no instances");
    }

    /**
     * A row of the layer list: a layer, its swatch and its name, cut to the row (D353). The row of
     * a linked follower is greyed and names its lead under the pointer and for the screen reader;
     * it can still be selected, so the window shows its hidden colour.
     */
    static final class LayerRow implements ScrollingRows.Row {
        private static final int NAME_WIDTH = 66;
        private final VariantLayer key;
        private final Component name;
        private final ColourSwatch swatch;
        private final boolean selected;
        private final @Nullable Component linked;
        private Component shown;
        private @Nullable Component cut;

        /**
         * Makes a row.
         *
         * @param key the layer
         * @param name its name, with a variant tag
         * @param swatch the ARGB colour of its swatch
         * @param selected true for the selected layer
         * @param linked "Linked to Base" for a linked follower, or null
         */
        LayerRow(
                VariantLayer key,
                Component name,
                int swatch,
                boolean selected,
                @Nullable Component linked) {
            this.key = key;
            this.name = name;
            this.swatch = new ColourSwatch(swatch, swatch, swatch);
            this.selected = selected;
            this.linked = linked;
            this.shown = name;
            this.cut = linked;
        }

        VariantLayer key() {
            return this.key;
        }

        boolean selected() {
            return this.selected;
        }

        /** Returns true for a linked follower, whose name draws in the dim text colour. */
        boolean greyed() {
            return this.linked != null;
        }

        /** Returns what the screen reader says of the row: its name, and the lead of a follower. */
        Component narration() {
            return this.linked == null
                    ? this.name
                    : CommonComponents.joinForNarration(this.name, this.linked);
        }

        @Override
        public Component name() {
            return this.name;
        }

        /** Returns the whole of a cut name, then a follower's lead, or null for neither. */
        @Override
        public @Nullable Component cutText() {
            return this.cut;
        }

        @Override
        public void fit(ToIntFunction<String> textWidth) {
            String full = this.name.getString();
            String fitted = TextFit.fit(full, NAME_WIDTH, textWidth);
            this.shown = Component.literal(fitted);
            this.cut = this.linked;
            if (!fitted.equals(full)) {
                this.cut =
                        this.linked == null
                                ? this.name
                                : CommonComponents.joinLines(this.name, this.linked);
            }
        }
    }

    /** A row of the preset list: "Preset 1" and the colours of its first three layers. */
    static final class PresetRow implements ScrollingRows.Row {
        private static final int NAME_WIDTH = 55;
        private final int index;
        private final Component name;
        private final ColourSwatch swatch;
        private final boolean chosen;
        private Component shown;
        private @Nullable Component cut;

        /**
         * Makes a row.
         *
         * @param index the preset's place on the drive, oldest first
         * @param name "Preset 1", "Preset 2" and so on
         * @param swatch the colours of its first three layers
         * @param chosen true when the preview shows this preset
         */
        PresetRow(int index, Component name, ColourSwatch swatch, boolean chosen) {
            this.index = index;
            this.name = name;
            this.swatch = swatch;
            this.chosen = chosen;
            this.shown = name;
        }

        int index() {
            return this.index;
        }

        boolean chosen() {
            return this.chosen;
        }

        @Override
        public Component name() {
            return this.name;
        }

        @Override
        public @Nullable Component cutText() {
            return this.cut;
        }

        @Override
        public void fit(ToIntFunction<String> textWidth) {
            String full = this.name.getString();
            String fitted = TextFit.fit(full, NAME_WIDTH, textWidth);
            this.shown = Component.literal(fitted);
            this.cut = fitted.equals(full) ? null : this.name;
        }
    }

    /** The layer list: 11 px rows that scroll; a click or the up and down keys select a layer. */
    static final class LayerList extends ScrollingRows<LayerRow> {
        static final int PITCH = 11;
        static final int HEIGHT = 66;
        private static final int ROW_WIDTH = 81;
        private final int dim;
        private final Consumer<VariantLayer> onSelect;

        /** What the screen reader says after the selected layer: {@link ColourNotes#narration}. */
        private Component notes = Component.empty();

        /**
         * Makes an empty list.
         *
         * @param dim the ARGB colour of a greyed name and of the swatch of a layer with no colour
         * @param onSelect takes the layer of a clicked row
         */
        LayerList(int dim, Consumer<VariantLayer> onSelect) {
            super(
                    new Layout(ROW_WIDTH + 7, HEIGHT, 0, ROW_WIDTH),
                    new ListScroll(HEIGHT, PITCH, 0),
                    LAYERS_TITLE);
            this.dim = dim;
            this.onSelect = onSelect;
            this.visible = false;
        }

        /**
         * Shows the layers of the window.
         *
         * @param species the species of the genome, or null for none
         * @param layers the layers in the order of the window
         * @param colours the colours that the preview shows
         * @param selected the selected layer, or null
         * @param notes the notes of the server's view on the selected layer
         * @param width the width of a text in the font that draws the rows
         */
        void show(
                @Nullable EntityType<?> species,
                List<VariantLayer> layers,
                Map<VariantLayer, LayerColour> colours,
                @Nullable VariantLayer selected,
                ColourNotes notes,
                ToIntFunction<String> width) {
            List<LayerRow> rows = new ArrayList<>(layers.size());
            for (VariantLayer layer : layers) {
                LayerColour colour = colours.getOrDefault(layer, LayerColour.UNSET);
                rows.add(
                        new LayerRow(
                                layer,
                                ColourRules.layerName(species, layer),
                                colour.isUnset() ? this.dim : ARGB.opaque(colour.rgb()),
                                layer.equals(selected),
                                ColourNotes.linkedLine(notes.view(), species, layer)));
            }
            this.notes = notes.narration();
            setRows(rows);
            fitRows(width);
        }

        @Override
        protected void clickRow(LayerRow row) {
            playButtonClickSound(Minecraft.getInstance().getSoundManager());
            this.onSelect.accept(row.key());
        }

        @Override
        protected @Nullable LayerRow keyboardRow() {
            for (int i = 0; i < rows().size(); i++) {
                LayerRow row = rows().get(i);
                if (row.selected()) {
                    return row;
                }
            }
            return null;
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!isActive() || !(event.isUp() || event.isDown())) {
                return false;
            }
            LayerRow selected = keyboardRow();
            int current = selected == null ? 0 : rows().indexOf(selected);
            int next = current + (event.isDown() ? 1 : -1);
            if (next < 0 || next >= rows().size()) {
                return false;
            }
            scroll().reveal(next);
            this.onSelect.accept(rows().get(next).key());
            return true;
        }

        @Override
        protected void extractRow(GuiGraphicsExtractor graphics, Font font, LayerRow row) {
            if (row.selected()) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.ROW_SELECTED,
                        0,
                        0,
                        ROW_WIDTH,
                        PITCH);
            } else if (row == hovered()) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.ROW_HOVER,
                        0,
                        0,
                        ROW_WIDTH,
                        PITCH);
            }
            row.swatch.extract(graphics, SequencerWidgetLooks.SWATCH_BAND, 3, 2, 1);
            graphics.text(font, row.shown, 12, 2, row.greyed() ? this.dim : -1, true);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
            LayerRow row = keyboardRow();
            if (row != null) {
                output.add(
                        NarratedElementType.HINT,
                        CommonComponents.joinForNarration(row.narration(), this.notes));
            }
        }
    }

    /** The preset list: two 11 px rows in view, it scrolls; a click loads a preset as a try. */
    static final class PresetList extends ScrollingRows<PresetRow> {
        static final int HEIGHT = 22;
        private static final int ROW_WIDTH = 81;
        private final IntConsumer onLoad;

        PresetList(IntConsumer onLoad) {
            super(
                    new Layout(ROW_WIDTH + 7, HEIGHT, 0, ROW_WIDTH),
                    new ListScroll(HEIGHT, LayerList.PITCH, 0),
                    PRESETS_TITLE);
            this.onLoad = onLoad;
            this.visible = false;
        }

        void show(List<PresetRow> rows, ToIntFunction<String> width) {
            setRows(rows);
            fitRows(width);
        }

        @Override
        protected void clickRow(PresetRow row) {
            playButtonClickSound(Minecraft.getInstance().getSoundManager());
            this.onLoad.accept(row.index());
        }

        @Override
        protected void extractRow(GuiGraphicsExtractor graphics, Font font, PresetRow row) {
            if (row.chosen()) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.ROW_SELECTED,
                        0,
                        0,
                        ROW_WIDTH,
                        LayerList.PITCH);
            } else if (row == hovered()) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.ROW_HOVER,
                        0,
                        0,
                        ROW_WIDTH,
                        LayerList.PITCH);
            }
            extractBand(graphics, row.swatch.top(), 3);
            extractBand(graphics, row.swatch.middle(), 9);
            extractBand(graphics, row.swatch.bottom(), 15);
            graphics.text(font, row.shown, 24, 2, -1, true);
        }

        /** Draws one 6 x 6 colour of a preset's swatch. */
        private static void extractBand(GuiGraphicsExtractor graphics, int colour, int x) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerWidgetLooks.SWATCH_BAND,
                    x,
                    2,
                    ColourSwatch.SIZE,
                    ColourSwatch.SIZE,
                    colour);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }
    }
}
