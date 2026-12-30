package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DonorTint;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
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

    /** Why Apply and Save preset are off: one of each waits for the server at a time. */
    static final Component WAITING = Component.translatable(ColourControl.KEY + "waiting");

    /** Why Save preset is off with no colour to save: the server refuses an empty preset. */
    static final Component EMPTY_PRESET =
            Component.translatable(refusalKey(EditVerdict.PRESET_EMPTY));

    private static final String BELLY = "belly";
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
     * Returns true when the key closes a gene control, including the colour window.
     *
     * @param closeKey true for Escape or the inventory key
     * @param picked the picked bar, or null
     */
    static boolean closesOnKey(boolean closeKey, GeneGridLayout.@Nullable Bar picked) {
        return closeKey && picked != null;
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
     * layers that are on, each once, never a detail layer ({@link #FIXED_LAYERS}), of the variant
     * that the animal draws ({@link #drawn}). While the gender choice is Random, the layers of both
     * sexes show.
     *
     * @param model the model of the candidate with the try
     * @return the layers; immutable
     */
    static List<VariantLayer> layers(EditModel model) {
        return EditRules.colourLayers(drawn(model.candidate(), model), model.sources().base());
    }

    /**
     * Returns the layers that the donor swatches of a genome of the page colour, the first swatch
     * the first one ({@link EditRules#donorSwatchLayers}): those of the variant that its animal
     * draws ({@link #drawn}), as the server's swatch rule reads them.
     *
     * @param genome a genome of the page, such as the candidate with the try
     * @param model the model of the page
     * @return the layers; immutable
     */
    static List<VariantLayer> swatchLayers(DinoData genome, EditModel model) {
        return EditRules.donorSwatchLayers(drawn(genome, model), model.sources().base());
    }

    /**
     * Returns a genome of the page with the variant that its animal draws: with no pick of the
     * player, at any share of DNA, the one that the biome of the drive's DNA gives, which the
     * preview shows and the clone gets ({@link NamedVariants#withBiomeVariant}, the server's one
     * rule). For its layers only: the candidate never holds a variant that only the biome gave.
     *
     * @param genome a genome of the page; not changed
     * @param model the model of the page, for the drive and the species' facts
     */
    static DinoData drawn(DinoData genome, EditModel model) {
        return NamedVariants.withBiomeVariant(genome, model.context());
    }

    /**
     * Returns a layer's name as the Phenotype list shows it ("Base", "Body stripes"), with the tag
     * of its variant for each layer of a variant with an id ("Stripes · Galtuul", D811). A pattern
     * of the base set has its tag too ("Stripes · Mongoliensis") when the species has more than one
     * variant.
     *
     * @param species the species of the genome, or null for none
     * @param key the layer
     */
    static Component layerName(@Nullable EntityType<?> species, VariantLayer key) {
        Component name = label(key.layer());
        boolean isTagged = !key.variant().isEmpty() || isPattern(key) && hasVariants(species);
        return isTagged
                ? Component.translatable(
                        ColourControl.KEY + "tagged", name, VariantNames.of(species, key.variant()))
                : name;
    }

    /** Whether a layer of the base set is a pattern: its belly has that name in each species. */
    private static boolean isPattern(VariantLayer key) {
        return !BaseSpecies.BASE_LAYER.equals(key.layer()) && !BELLY.equals(key.layer());
    }

    /** Whether the server sent more than one variant of a species. */
    private static boolean hasVariants(@Nullable EntityType<?> species) {
        SpeciesProjection projection = species == null ? null : SpeciesRegistry.projection(species);
        return projection != null && projection.skins().sets().size() > 1;
    }

    /** The name of a layer id: its lang key, else the id with a capital letter. */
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
     * Returns a layer colour with one of its percents changed. A layer with no colour has none to
     * change: the caller starts from the colour that it shows ({@link #startRgb}).
     *
     * @param old the layer's colour before
     * @param setting the percent that changes
     * @param percent its new value, 0 to 100
     */
    static LayerColour withPercent(LayerColour old, Setting setting, int percent) {
        return switch (setting) {
            case SATURATION ->
                    new LayerColour(
                            old.rgb(), percent, old.opacityPercent(), old.tintStrengthPercent());
            case OPACITY ->
                    new LayerColour(
                            old.rgb(), old.saturationPercent(), percent, old.tintStrengthPercent());
            case TINT_STRENGTH ->
                    new LayerColour(
                            old.rgb(), old.saturationPercent(), old.opacityPercent(), percent);
        };
    }

    /** Only a layer of one sex overrides the usual Random preview. */
    static @Nullable Gender layerGender(EditModel model, @Nullable VariantLayer key) {
        if (key == null || model.candidate().genderChoice() != GenderChoice.RANDOM) {
            return null;
        }
        BaseSpecies species = model.sources().base();
        boolean male = species.isColourLayer(key, GenderChoice.MALE);
        boolean female = species.isColourLayer(key, GenderChoice.FEMALE);
        if (male == female) {
            return null;
        }
        return male ? Gender.MALE : Gender.FEMALE;
    }

    /**
     * Returns the sex that the preview draws for a candidate, which Natural rolls the colours of.
     *
     * @param candidate the candidate genome; not changed
     * @param layerGender the sex of the selected layer ({@link #layerGender}), or null for none
     */
    static Gender shownSex(DinoData candidate, @Nullable Gender layerGender) {
        return layerGender == null ? PreviewSubject.shownGenome(candidate).gender() : layerGender;
    }

    /**
     * Returns the colour that a layer shows while the player has not coloured it, so the first move
     * of a tool starts from what the preview shows: the painted colour for the sex that the preview
     * shows, which the server sends with the species, drawn as the preview draws it with the tint
     * of the donors ({@link DonorTint#preview}, D878) on the variant that the animal draws ({@link
     * #drawn}): the maths of the bake ({@link LayerTint}) on that one texel, with the layer's
     * median. With no donor it is the painted colour.
     *
     * @param shown the model of the candidate that the window shows
     * @param key the layer, or null for none
     * @return the colour, {@code 0xRRGGBB}; white for no layer, no species or before the sync
     */
    static int startRgb(EditModel shown, @Nullable VariantLayer key) {
        return startRgb(shown, key, layerGender(shown, key));
    }

    static int startRgb(EditModel shown, @Nullable VariantLayer key, @Nullable Gender layerGender) {
        DinoData genome = drawn(shown.candidate(), shown);
        EntityType<?> base = genome.getBaseDino();
        SpeciesProjection species = base == null ? null : SpeciesRegistry.projection(base);
        if (key == null || species == null) {
            return LayerColour.MAX_RGB;
        }
        Gender sex = shownSex(genome, layerGender);
        int painted = species.paintedOf(key, sex);
        EditModel.Sources sources = shown.sources();
        LayerColour tint =
                DonorTint.preview(
                                genome,
                                sources.base(),
                                sources.table(),
                                sources.gates(),
                                NublarConfig.colours().gates())
                        .get(key);
        if (tint == null) {
            return painted;
        }
        // Each skin set has its own texture of a layer, with a median of its own.
        boolean basePass = BaseSpecies.BASE_LAYER.equals(key.layer());
        int packed = LayerTint.pack(tint, species.medianOf(key, sex), basePass);
        return LayerTint.apply(ARGB.opaque(painted), packed) & LayerColour.MAX_RGB;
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
     * Returns the colours of a donor's swatches: the first two of the colour set of its variant's
     * coat, else of its {@code base} coat, else of its first coat with a colour; none for an animal
     * with no gene data or no colour. The server's check takes the same two colours ({@link
     * EditRules#donorSwatchColours}).
     *
     * @param data the donor's gene data, or null
     * @param variant the donor's variant id, or null
     * @return the colours as {@code 0xRRGGBB}; immutable
     */
    static List<Integer> swatchColours(@Nullable GeneData data, @Nullable String variant) {
        return EditRules.donorSwatchColours(data, variant);
    }

    /**
     * Ends the swap of the donor swatches when no donor of the mix has two of them: the swap mark
     * hides then, so a swap that stayed would send the next swatch to the wrong layer unseen.
     *
     * @param colourTry the page's try, which holds the swap
     * @param model the model of the page
     * @return true when a donor has two swatches, so the swap mark may show
     */
    static boolean followSwap(ColourTry colourTry, EditModel model) {
        boolean useful = hasTwoSwatches(model);
        if (!useful && colourTry.isSwapped()) {
            colourTry.swap();
        }
        return useful;
    }

    private static boolean hasTwoSwatches(EditModel model) {
        for (EditModel.MixRow row : model.mixRows()) {
            List<Integer> swatches =
                    swatchColours(model.sources().table().of(row.animal()), row.variant());
            if (!row.base() && swatches.size() == SWATCHES) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the three colours of a donor for its row, its slider and its bar parts: those of its
     * variant's coat when the gene data gives that coat a colour, else its animal card's set, else
     * the set of its swatch colours ({@link #swatchColours}), else the dim colour three times.
     *
     * @param variant the donor's variant id, or null
     * @param data the donor's gene data, or null
     * @param card the donor's animal card, or null
     * @param dim the ARGB colour of a donor with no colours of its own
     * @return the colours, opaque
     */
    static ColourSwatch donorColours(
            @Nullable String variant, @Nullable GeneData data, @Nullable AnimalCard card, int dim) {
        AnimalCard.ColourSet set = card == null ? null : card.colours().orElse(null);
        if (variant != null && data != null) {
            List<Integer> coat =
                    data.colors().getOrDefault(AnimalVariants.coatKey(variant), List.of());
            if (!coat.isEmpty()) {
                set = AnimalCard.ColourSet.ofCoat(coat);
            }
        }
        if (set == null) {
            List<Integer> swatches = swatchColours(data, variant);
            set = swatches.isEmpty() ? null : AnimalCard.ColourSet.ofCoat(swatches);
        }
        return set == null
                ? new ColourSwatch(dim, dim, dim)
                : new ColourSwatch(
                        ARGB.opaque(set.first()),
                        ARGB.opaque(set.second()),
                        ARGB.opaque(set.third()));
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
     * Returns why the check refuses Apply or Save preset, or null when it passes: each verdict but
     * OK has its own text ({@link #refusalKey}); a full edit list shows the gene grid's text.
     *
     * @param verdict the check's verdict, the screen's or the server's
     */
    static @Nullable Component refusal(EditVerdict verdict) {
        return refusal(verdict, "");
    }

    /**
     * Returns why the server refuses a packet, or null when it accepts it: as {@link
     * #refusal(EditVerdict)}, but a linked follower edited alone names its lead, "Linked to Base".
     *
     * @param verdict the server's verdict
     * @param detail the detail of the server's answer: the lead's layer name, or ""
     */
    static @Nullable Component refusal(EditVerdict verdict, String detail) {
        if (verdict == EditVerdict.COLOUR_LINKED_FOLLOWER && !detail.isEmpty()) {
            return ColourNotes.linkedTo(null, VariantLayer.ownSet(detail));
        }
        if (verdict == EditVerdict.OK) {
            return null;
        }
        if (verdict == EditVerdict.TOO_MANY_EDITS) {
            return NO_SLOT;
        }
        return Component.translatable(refusalKey(verdict));
    }

    /**
     * Returns the message of an Apply that the server accepted, or null: the count of the edit
     * slots with the applied colours, "3 of 3 edits used", which takes the place of an older count.
     *
     * @param answer the try's answer to the Sequencer's genome ({@link ColourTry#follow})
     * @param candidate the page's candidate, which followed that genome
     */
    static @Nullable Component accepted(ColourTry.Answer answer, EditCandidate candidate) {
        boolean shows = answer == ColourTry.Answer.ACCEPTED && candidate.hasModel();
        return shows ? GeneGrid.usage(candidate.model()) : null;
    }

    /**
     * Returns what to show for the server's answer to a packet of this menu, or null (F1.5b Task
     * 16). An edit's answer goes to the try, which ends the wait of its own Apply ({@link
     * ColourTry#answered}); a refused edit always shows its reason, as the release that the server
     * refused went back to the stored genome (F3), and an accepted one shows nothing. A save's
     * answer goes to the preset save, which shows "Preset saved" or the reason only for its own
     * waiting save.
     *
     * @param answer the server's answer
     * @param presetAnswered takes a save's answer and returns what to show, or null
     * @param colourTry the page's try
     * @param server the Sequencer's genome as the client has it, or null when the block is gone
     */
    static @Nullable Component serverAnswer(
            EditAnswerPayload answer,
            Function<EditAnswerPayload, @Nullable Component> presetAnswered,
            ColourTry colourTry,
            @Nullable DinoData server) {
        if (answer.request() == EditAnswerPayload.Request.PRESET) {
            return presetAnswered.apply(answer);
        }
        colourTry.answered(answer.number(), answer.verdict(), server);
        return refusal(answer.verdict(), answer.detail());
    }

    /**
     * Returns the text key of a refusal: {@code refused.colour_locked} for {@link
     * EditVerdict#COLOUR_LOCKED}.
     *
     * @param verdict the check's verdict; not OK
     */
    static String refusalKey(EditVerdict verdict) {
        return ColourControl.KEY + "refused." + verdict.name().toLowerCase(Locale.ROOT);
    }

    /**
     * Returns true while an Apply or a save waits for the server: then Apply, Apply beside the
     * preview and Save preset are off, and neither sends. The one busy rule of the colour control.
     *
     * @param colourTry the page's try
     * @param presetSave the page's preset save
     */
    static boolean isBusy(ColourTry colourTry, PresetSave presetSave) {
        return colourTry.isAwaited() || presetSave.isWaiting();
    }

    /**
     * Apply, one at a time: sends the candidate with the try in the checked edit packet while
     * nothing waits ({@link #isBusy}), nor the page's candidate for the colours of the last Apply
     * ({@link EditCandidate#waitsForApply}), and the check passes it as a release runs it, with the
     * stored gender choice ({@link EditCandidate#verdictOf}). Only a packet that went out starts
     * the wait ({@link ColourTry#sent}), so Apply is off until the server answers that send. The
     * try ends with the saved genome after the server's {@code OK}; a refusal of the server keeps
     * it ({@link ColourTry#answered}).
     *
     * @param candidate the page's candidate
     * @param colourTry the page's try; the control that holds the candidate for the send
     * @param presetSave the page's preset save
     * @param tried the model of the candidate with the try
     * @return why the try was not sent: something waits, or the server is still to answer the same
     *     genome ({@link #WAITING}), or the screen's check refuses it; null when it was sent
     */
    static @Nullable Component apply(
            EditCandidate candidate, ColourTry colourTry, PresetSave presetSave, EditModel tried) {
        if (isBusy(colourTry, presetSave) || candidate.waitsForApply()) {
            return WAITING;
        }
        // The check as a release runs it, with the stored gender: an unchanged Male stays.
        Component refusal = refusal(candidate.verdictOf(tried));
        if (refusal != null) {
            return refusal;
        }
        DinoData wish = tried.candidate();
        candidate.change(colourTry, wish);
        if (!candidate.release(colourTry)) {
            // The genome the server will hold is this one already: its sync is still to come.
            return WAITING;
        }
        colourTry.sent(wish.layerColours());
        return null;
    }

    /**
     * Returns the colours of a saved preset to load as a try, or null when there is none to load:
     * no base, a locked window, no such preset or none of its layers in the window ({@link
     * #onLayers}).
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
        if (index < 0 || index >= saved.size()) {
            return null;
        }
        Map<VariantLayer, LayerColour> loaded = onLayers(saved.get(index), layers(shown));
        return loaded.isEmpty() ? null : loaded;
    }

    /**
     * Returns the colours of a preset on the layers that the window lists now. A preset can come
     * from another variant than the one that the animal draws: a colour whose layer is not listed
     * goes on the listed layer of the same name, such as the Sorna belly's on the Nublar belly. A
     * listed layer keeps its own colour of the preset; a colour with no such layer is left out.
     *
     * @param preset the saved colours; not changed
     * @param layers the layers of the window ({@link #layers})
     */
    private static Map<VariantLayer, LayerColour> onLayers(
            Map<VariantLayer, LayerColour> preset, List<VariantLayer> layers) {
        Map<VariantLayer, LayerColour> loaded = new LinkedHashMap<>(preset);
        loaded.keySet().retainAll(layers);
        List<VariantLayer> others = new ArrayList<>(preset.keySet());
        others.removeAll(layers);
        // Of two variants with the layer, always the same one gives its colour.
        others.sort(Comparator.comparing(VariantLayer::variant));
        for (VariantLayer other : others) {
            for (VariantLayer layer : layers) {
                if (layer.layer().equals(other.layer())) {
                    loaded.putIfAbsent(layer, preset.get(other));
                }
            }
        }
        return loaded;
    }

    /**
     * Returns the colours that "Save preset" saves: those of the layers that the window lists and
     * the preview shows ({@link #layers}). A colour of another variant's layer, as Random gives
     * each layer of the species, stays out: the player does not see it, and the server keeps only
     * the colours of the shown variant apart ({@code ApplyColours.resolvedPreset}).
     *
     * @param shown the model of the candidate with the try
     * @return a new map
     */
    static Map<VariantLayer, LayerColour> presetColours(EditModel shown) {
        Map<VariantLayer, LayerColour> colours =
                new LinkedHashMap<>(shown.candidate().layerColours());
        colours.keySet().retainAll(layers(shown));
        return colours;
    }

    /**
     * Returns the packet of "Save preset": the shown dinosaur with the colours of {@link
     * #presetColours}.
     *
     * @param containerId the menu id
     * @param base the dinosaur of {@code shown}
     * @param shown the model of the candidate with the try
     * @param viewVersion the version of the screen's view ({@link EditView})
     * @param request the number of the save
     */
    static SaveColourPresetPacket presetPacket(
            int containerId, EntityType<?> base, EditModel shown, int viewVersion, int request) {
        return new SaveColourPresetPacket(
                containerId, base, presetColours(shown), viewVersion, request);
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

    /** The three percents of a layer under the wheel, in the order of the window. */
    enum Setting {
        SATURATION("saturation"),
        OPACITY("opacity"),
        TINT_STRENGTH("tint");

        private static final Component ALWAYS_SOLID =
                Component.translatable(ColourControl.KEY + "opacity.base");

        private final Component label;
        private final Component tip;

        Setting(String key) {
            this.label = Component.translatable(ColourControl.KEY + key);
            this.tip = Component.translatable(ColourControl.KEY + key + ".tip");
        }

        /** Returns the name that the window shows over the slider. */
        Component label() {
            return this.label;
        }

        /**
         * Returns the hover text that says what the slider does, or on the base layer why its
         * opacity is locked.
         */
        Component tip(boolean onBase) {
            return onBase && this == OPACITY ? ALWAYS_SOLID : this.tip;
        }
    }
}
