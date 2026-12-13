package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The rules of the Edit tab's colour window ({@link ColourControl}, F1.5 Task 20) as pure
 * functions: which layers it lists, when it is locked, what a pick on the wheel, a slider or a
 * donor swatch makes, and why Apply cannot send a try. The screen and the unit tests call the same
 * functions.
 */
final class ColourRules {
    /** The detail layers, which the window never lists (backlog: "Fixed layers ... not listed"). */
    static final Set<String> FIXED_LAYERS = EditRules.FIXED_COLOUR_LAYERS;

    /** The donor swatches on a bar: the donor's first two gene-data colours. */
    static final int SWATCHES = 2;

    /** The hover text of a locked colour control: "No free edit slot". */
    static final Component NO_SLOT = Component.translatable(GeneGrid.KEY + "full");

    private static final int BYTE = 255;

    private ColourRules() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns true when a bar of the gene grid opens the colour window: the colour gene's bar.
     *
     * @param bar the bar
     */
    static boolean opensWindow(GeneGridLayout.Bar bar) {
        return bar.look() == null && bar.gene() != null && bar.gene().kind() == GeneKind.COLOUR;
    }

    /**
     * Returns true when a click at a point closes the open window: outside it or on its close mark.
     *
     * @param panel the window's panel
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     * @param nowSeconds the frame time in seconds
     */
    static boolean closesAt(RaisedPanel panel, double x, double y, double nowSeconds) {
        return !panel.contains(x, y, nowSeconds) || panel.isOnCloseMark(x, y, nowSeconds);
    }

    /**
     * Returns true when a key closes the open colour window, as it closes every gene control: Esc
     * while a bar of the grid is picked.
     *
     * @param event the key
     * @param picked the picked bar, or null
     */
    static boolean closesOnKey(KeyEvent event, GeneGridLayout.@Nullable Bar picked) {
        return event.isEscape() && picked != null;
    }

    /**
     * Returns true when the effect panel and the risk strip show: never while the window is open,
     * because the moved preview takes their place (picture C5 B).
     *
     * @param windowOpen true while the colour window is open
     */
    static boolean showsBottomParts(boolean windowOpen) {
        return !windowOpen;
    }

    /**
     * Returns the colour layers that the window lists, in the one order of the window and of the
     * donor swatches ({@link EditRules#colourLayers}, D811): Base, then Belly and the pattern
     * layers that are on, each once, never a detail layer ({@link #FIXED_LAYERS}). While the gender
     * choice is Random, the layers of both sexes show.
     *
     * @param model the model of the candidate with the try
     * @return the layers; immutable
     */
    static List<VariantLayer> layers(EditModel model) {
        return EditRules.colourLayers(model.candidate(), model.sources().base());
    }

    /**
     * Returns a layer's name as the Phenotype list shows it ("Base", "Body stripes"), with its
     * variant's tag for a layer of a named variant ("Stripes · Sorna", D811).
     *
     * @param key the layer
     */
    static Component layerName(VariantLayer key) {
        Component name = label(key.layer());
        return key.variant().isEmpty()
                ? name
                : Component.translatable(ColourControl.KEY + "tagged", name, label(key.variant()));
    }

    /** The name of a layer or variant id: its lang key, else the id with a capital letter. */
    private static Component label(String id) {
        return Component.translatableWithFallback(
                GeneGrid.KEY + "id." + id,
                Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('-', ' '));
    }

    /**
     * Returns true when the window's tools are locked: the colour gene needs a free edit slot
     * (D576) and the genome has no colour yet.
     *
     * @param candidate the model of the candidate without the try
     */
    static boolean isLocked(EditModel candidate) {
        return candidate.candidate().layerColours().isEmpty() && candidate.editSlotsFree() == 0;
    }

    /**
     * Returns a layer colour picked on the wheel: the hue and saturation of the wheel at the
     * strip's brightness, with the layer's saturation, opacity and tint strength. A layer with no
     * colour gets the plain colour.
     *
     * @param old the layer's colour before
     * @param hue the wheel's hue, 0 up to 1
     * @param saturation the wheel's saturation, 0 to 1
     * @param brightness the strip's brightness, 0 to 1
     */
    static LayerColour pick(LayerColour old, double hue, double saturation, double brightness) {
        int rgb = Mth.hsvToRgb((float) hue, (float) saturation, (float) brightness);
        rgb &= LayerColour.MAX_RGB;
        if (old.isUnset()) {
            return LayerColour.of(rgb);
        }
        return new LayerColour(
                rgb, old.saturationPercent(), old.opacityPercent(), old.tintStrengthPercent());
    }

    /**
     * Returns a layer colour with one of its percents changed. A layer with no colour starts from
     * plain white.
     *
     * @param old the layer's colour before
     * @param setting the percent that changes
     * @param percent its new value, 0 to 100
     */
    static LayerColour withPercent(LayerColour old, Setting setting, int percent) {
        LayerColour base = old.isUnset() ? LayerColour.of(old.rgb()) : old;
        return switch (setting) {
            case SATURATION ->
                    new LayerColour(
                            base.rgb(), percent, base.opacityPercent(), base.tintStrengthPercent());
            case OPACITY ->
                    new LayerColour(
                            base.rgb(),
                            base.saturationPercent(),
                            percent,
                            base.tintStrengthPercent());
            case TINT_STRENGTH ->
                    new LayerColour(
                            base.rgb(), base.saturationPercent(), base.opacityPercent(), percent);
        };
    }

    /**
     * Returns layer colours with one layer changed; an unset colour takes the layer out.
     *
     * @param colours the colours before; not changed
     * @param key the layer
     * @param colour its new colour
     * @return a new map
     */
    static Map<VariantLayer, LayerColour> withLayer(
            Map<VariantLayer, LayerColour> colours, VariantLayer key, LayerColour colour) {
        Map<VariantLayer, LayerColour> next = new LinkedHashMap<>(colours);
        if (colour.isUnset()) {
            next.remove(key);
        } else {
            next.put(key, colour);
        }
        return next;
    }

    /**
     * Returns the colours of a donor's swatches: the first two colours of its {@code base} coat,
     * else of its first coat with a colour; none for an animal with no gene data or no colour.
     *
     * @param data the donor's gene data, or null
     * @return the colours as {@code 0xRRGGBB}; immutable
     */
    static List<Integer> swatchColours(@Nullable GeneData data) {
        if (data == null) {
            return List.of();
        }
        List<Integer> coat = data.colors().getOrDefault(BaseSpecies.BASE_LAYER, List.of());
        if (coat.isEmpty()) {
            for (List<Integer> other : data.colors().values()) {
                if (!other.isEmpty()) {
                    coat = other;
                    break;
                }
            }
        }
        List<Integer> swatches = new ArrayList<>(SWATCHES);
        for (int i = 0; i < Math.min(SWATCHES, coat.size()); i++) {
            swatches.add(coat.get(i) & LayerColour.MAX_RGB);
        }
        return List.copyOf(swatches);
    }

    /**
     * Returns the colours after a click on a donor swatch: the plain colour on the first listed
     * layer, or on the second ({@link EditRules#donorSwatchLayers}).
     *
     * @param colours the colours before; not changed
     * @param targets the swatch layers, the first one first
     * @param rgb the swatch's colour
     * @param toFirst true for the first layer, false for the second
     * @return a new map
     */
    static Map<VariantLayer, LayerColour> swatchTry(
            Map<VariantLayer, LayerColour> colours,
            List<VariantLayer> targets,
            int rgb,
            boolean toFirst) {
        Map<VariantLayer, LayerColour> next = new LinkedHashMap<>(colours);
        LayerColour colour = LayerColour.of(rgb);
        if (toFirst) {
            if (!targets.isEmpty()) {
                next.put(targets.getFirst(), colour);
            }
            return next;
        }
        if (targets.size() > 1) {
            next.put(targets.get(1), colour);
        }
        return next;
    }

    /**
     * Returns why Apply cannot send a try, or null when the server's check passes it.
     *
     * @param verdict the check's verdict for the candidate with the try
     */
    static @Nullable Component refusal(EditVerdict verdict) {
        if (verdict == EditVerdict.OK) {
            return null;
        }
        if (verdict == EditVerdict.TOO_MANY_EDITS) {
            return NO_SLOT;
        }
        if (verdict == EditVerdict.COLOUR_LOCKED) {
            return Component.translatable(ColourControl.KEY + "refused.locked");
        }
        if (verdict == EditVerdict.COLOUR_LAYER_UNKNOWN) {
            return Component.translatable(ColourControl.KEY + "refused.layer");
        }
        return Component.translatable(ColourControl.KEY + "refused");
    }

    /**
     * Apply: sends the candidate with the try in the checked edit packet when the screen's check
     * passes it, and notes the sent colours ({@link ColourTry#sent}). The try stays until the
     * server's genome holds them; a refusal of the server keeps it too ({@link ColourTry#refused}).
     *
     * @param candidate the page's candidate
     * @param colourTry the page's try; the control that holds the candidate for the send
     * @param tried the model of the candidate with the try
     * @return why the screen's check refuses the try, or null when it was sent
     */
    static @Nullable Component apply(
            EditCandidate candidate, ColourTry colourTry, EditModel tried) {
        Component refusal = refusal(tried.verdict());
        if (refusal != null) {
            return refusal;
        }
        DinoData wish = tried.candidate();
        candidate.change(colourTry, wish);
        candidate.release(colourTry);
        // The release keeps a sent candidate and puts back any other.
        if (candidate.model().candidate().equals(wish)) {
            colourTry.sent(wish.layerColours());
        }
        return null;
    }

    /**
     * Returns the colours of a saved preset to load as a try, or null when there is none to load:
     * no base, a locked window or no such preset.
     *
     * @param shown the model of the candidate with the try
     * @param locked true while the window's tools are locked ({@link #isLocked})
     * @param index the preset's place on the drive, oldest first
     */
    static @Nullable Map<VariantLayer, LayerColour> preset(
            EditModel shown, boolean locked, int index) {
        var base = shown.candidate().getBaseDino();
        if (base == null || locked) {
            return null;
        }
        List<Map<VariantLayer, LayerColour>> saved = shown.sources().drive().colourPresets(base);
        return index >= 0 && index < saved.size() ? saved.get(index) : null;
    }

    /**
     * Returns the "Save preset" that waits for the drive: the drive, the species, the preset count
     * and the colours that the packet sends; null with no base.
     *
     * @param shown the model of the candidate with the try
     */
    static @Nullable PendingSave pendingSave(EditModel shown) {
        EntityType<?> base = shown.candidate().getBaseDino();
        if (base == null) {
            return null;
        }
        DriveData drive = shown.sources().drive();
        return new PendingSave(
                drive.id(),
                base,
                drive.colourPresets(base).size(),
                shown.candidate().layerColours());
    }

    /**
     * Returns the packet of "Save preset": the layer colours that the preview shows now.
     *
     * @param containerId the menu id
     * @param shown the model of the candidate with the try
     */
    static SaveColourPresetPacket presetPacket(int containerId, EditModel shown) {
        return new SaveColourPresetPacket(containerId, shown.candidate().layerColours());
    }

    /**
     * Returns the hue, saturation and brightness of a colour.
     *
     * @param rgb the colour, {@code 0xRRGGBB}
     */
    static Hsv hsv(int rgb) {
        double red = ARGB.red(rgb) / (double) BYTE;
        double green = ARGB.green(rgb) / (double) BYTE;
        double blue = ARGB.blue(rgb) / (double) BYTE;
        double max = Math.max(red, Math.max(green, blue));
        double spread = max - Math.min(red, Math.min(green, blue));
        double hue = 0;
        if (spread > 0) {
            if (max == red) {
                hue = (green - blue) / spread;
            } else if (max == green) {
                hue = (blue - red) / spread + 2;
            } else {
                hue = (red - green) / spread + 4;
            }
        }
        return new Hsv(Mth.positiveModulo(hue / 6, 1.0), max == 0 ? 0 : spread / max, max);
    }

    /**
     * A colour in hue, saturation and brightness, each 0 to 1.
     *
     * @param hue the hue, 0 (red) up to 1
     * @param saturation the saturation
     * @param value the brightness
     */
    record Hsv(double hue, double saturation, double value) {}

    /**
     * A "Save preset" that waits for the server: it is done once the same drive holds one more
     * preset of the species, the last one the sent colours.
     *
     * @param drive the id of the drive in the slot at the send
     * @param species the base species
     * @param countBefore the species' preset count at the send
     * @param colours the sent colours
     */
    record PendingSave(
            Optional<UUID> drive,
            EntityType<?> species,
            int countBefore,
            Map<VariantLayer, LayerColour> colours) {
        /** Copies the colours. */
        PendingSave {
            colours = Map.copyOf(colours);
        }

        /**
         * Returns true when a drive shows the save done.
         *
         * @param now the drive in the slot now
         * @param base the base species now, or null
         */
        boolean isDoneOn(DriveData now, @Nullable EntityType<?> base) {
            if (base != this.species || !now.id().equals(this.drive)) {
                return false;
            }
            List<Map<VariantLayer, LayerColour>> saved = now.colourPresets(base);
            return saved.size() > this.countBefore && saved.getLast().equals(this.colours);
        }
    }

    /** The three percents of a layer under the wheel, in the order of the window. */
    enum Setting {
        SATURATION("saturation"),
        OPACITY("opacity"),
        TINT_STRENGTH("tint");

        private final Component label;

        Setting(String key) {
            this.label = Component.translatable(ColourControl.KEY + key);
        }

        /** Returns the name that the window shows over the slider. */
        Component label() {
            return this.label;
        }
    }
}
