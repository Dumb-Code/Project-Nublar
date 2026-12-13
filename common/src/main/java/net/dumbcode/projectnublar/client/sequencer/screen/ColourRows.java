package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.ToIntFunction;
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
import net.minecraft.network.chat.Component;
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

    /** A row of the layer list: a layer, its swatch and its name, cut to the row (D353). */
    static final class LayerRow implements ScrollingRows.Row {
        private static final int NAME_WIDTH = 66;
        private final VariantLayer key;
        private final Component name;
        private final ColourSwatch swatch;
        private final boolean selected;
        private Component shown;
        private @Nullable Component cut;

        /**
         * Makes a row.
         *
         * @param key the layer
         * @param name its name, with a variant tag
         * @param swatch the ARGB colour of its swatch
         * @param selected true for the selected layer
         */
        LayerRow(VariantLayer key, Component name, int swatch, boolean selected) {
            this.key = key;
            this.name = name;
            this.swatch = new ColourSwatch(swatch, swatch, swatch);
            this.selected = selected;
            this.shown = name;
        }

        VariantLayer key() {
            return this.key;
        }

        boolean selected() {
            return this.selected;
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
        private final Consumer<VariantLayer> onSelect;

        LayerList(Consumer<VariantLayer> onSelect) {
            super(
                    new Layout(ROW_WIDTH + 7, HEIGHT, 0, ROW_WIDTH),
                    new ListScroll(HEIGHT, PITCH, 0),
                    LAYERS_TITLE);
            this.onSelect = onSelect;
            this.visible = false;
        }

        void show(List<LayerRow> rows, ToIntFunction<String> width) {
            setRows(rows);
            fitRows(width);
        }

        @Override
        protected void clickRow(LayerRow row) {
            playButtonClickSound(Minecraft.getInstance().getSoundManager());
            this.onSelect.accept(row.key());
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!isActive() || !(event.isUp() || event.isDown())) {
                return false;
            }
            int current = 0;
            for (int i = 0; i < rows().size(); i++) {
                if (rows().get(i).selected()) {
                    current = i;
                }
            }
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
            graphics.text(font, row.shown, 12, 2, -1, true);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
            for (LayerRow row : rows()) {
                if (row.selected()) {
                    output.add(NarratedElementType.HINT, row.name());
                }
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
