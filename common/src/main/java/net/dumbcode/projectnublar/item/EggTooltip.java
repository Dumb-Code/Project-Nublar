package net.dumbcode.projectnublar.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.ScientificNames;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Names and translated details of egg stacks, read from the current genome and species sync. */
public final class EggTooltip {
    private static final String EGG = "tooltip.projectnublar.egg.";
    private static final String GENDER = "gui.projectnublar.sequencer.edit.gender.";
    private static final int PERCENT = 100;

    /** Start value at 320 × 240. Leaves room for the name, advanced details and wrapped text. */
    private static final int MAX_DETAIL_LINES = 16;

    private static final int GENDER_AND_CHANCE_LINES = 2;
    private static final HexFormat RGB = HexFormat.of().withUpperCase();
    // Only the screen thread has a live clock. The integrated server shares this class.
    private static final ThreadLocal<Function<ItemStack, List<Component>>> incubator =
            new ThreadLocal<>();
    private static final Comparator<Map.Entry<String, Double>> EDIT_ORDER =
            Comparator.<Map.Entry<String, Double>>comparingDouble(edit -> Math.abs(edit.getValue()))
                    .reversed();
    private static final Comparator<VariantLayer> SAVED_ORDER =
            Comparator.comparing(VariantLayer::variant).thenComparing(VariantLayer::layer);
    private static final Comparator<Map.Entry<DinoData.EntityInfo, Double>> DONOR_ORDER =
            Map.Entry.<DinoData.EntityInfo, Double>comparingByValue()
                    .reversed()
                    .thenComparing(entry -> EntityType.getKey(entry.getKey().type()).toString());

    private EggTooltip() {
        throw new AssertionError();
    }

    /** The stage determines which chance still matters to the player. */
    public enum EggKind {
        UNINCUBATED,
        INCUBATED
    }

    /**
     * Returns the species egg name, or the bare name for a model or invalid stack.
     *
     * @throws NullPointerException if either argument is null
     */
    public static Component name(ItemStack stack, String descriptionId) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(descriptionId, "descriptionId");
        return genomeName(EggHatch.validGenome(stack).orElse(null), descriptionId);
    }

    static Component genomeName(@Nullable DinoData genome, String descriptionId) {
        return genome == null
                ? Component.translatable("item.projectnublar.egg.bare")
                : Component.translatable(descriptionId, ScientificNames.of(genome));
    }

    /**
     * Supplies live egg lines on this thread until the Incubator closes.
     *
     * @param lines returns the screen's cached lines, or an empty list for a stack outside the bed
     * @throws NullPointerException if the lookup is null
     */
    public static void openIncubator(Function<ItemStack, List<Component>> lines) {
        incubator.set(Objects.requireNonNull(lines, "lines"));
    }

    /** Releases the screen and its clock when the Incubator closes. */
    public static void closeIncubator() {
        incubator.remove();
    }

    /**
     * Appends live details for an egg on the bed and saved details for other eggs.
     *
     * @throws NullPointerException if an argument is null
     */
    public static void append(ItemStack stack, Consumer<Component> tooltips, EggKind kind) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(tooltips, "tooltips");
        Objects.requireNonNull(kind, "kind");
        if (kind == EggKind.UNINCUBATED) {
            var screen = incubator.get();
            if (screen != null) {
                List<Component> lines = screen.apply(stack);
                if (!lines.isEmpty()) {
                    lines.forEach(tooltips);
                    return;
                }
            }
        }
        DinoData genome = EggHatch.validGenome(stack).orElse(null);
        double hatchChance = Double.NaN;
        if (genome != null && kind == EggKind.INCUBATED) {
            var projection = Dinosaur.speciesProjection(genome.getBaseDino());
            if (projection != null) {
                hatchChance = projection.labHatchSuccess();
            }
        }
        appendGenome(genome, tooltips, kind, hatchChance, EggHatch.isSure(stack), 0);
    }

    /**
     * Appends the whole tooltip of an egg that incubates, in the order of the Incubator screen: the
     * species, the percent, the time left, then how to see the genome or the genome itself. An egg
     * with no valid genome shows its own name in place of the species.
     *
     * @param percent the whole percent of the incubation that is done
     * @param ticksLeft the ticks that are left; a value below 0 shows as 0
     * @param withGenome true while the player asks for the DNA breakdown
     * @throws NullPointerException if {@code stack} or {@code tooltips} is null
     */
    public static void appendIncubating(
            ItemStack stack,
            int percent,
            int ticksLeft,
            boolean withGenome,
            Consumer<Component> tooltips) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(tooltips, "tooltips");
        DinoData genome = EggHatch.validGenome(stack).orElse(null);
        appendIncubatingGenome(
                genome,
                stack.getStyledHoverName(),
                EggHatch.isSure(stack),
                percent,
                ticksLeft,
                withGenome,
                tooltips);
    }

    /** As the public method, with the genome, the name and the luck of the stack. */
    static void appendIncubatingGenome(
            @Nullable DinoData genome,
            Component eggName,
            boolean sure,
            int percent,
            int ticksLeft,
            boolean withGenome,
            Consumer<Component> tooltips) {
        tooltips.accept(genome == null ? eggName : ScientificNames.of(genome));
        int progressLines =
                appendProgress((double) percent / PERCENT, Math.max(0, ticksLeft), tooltips);
        if (withGenome && genome != null) {
            var values = genome.eggValues();
            appendGenderAndChance(genome, values, tooltips, EggKind.UNINCUBATED, Double.NaN, sure);
            int room = MAX_DETAIL_LINES - 1 - progressLines - GENDER_AND_CHANCE_LINES;
            appendGenomeLines(genome, values, tooltips, room);
        } else {
            tooltips.accept(Component.translatable(EGG + "dna_prompt"));
        }
    }

    /** The embryo syringe has already shown its full DNA line. */
    static void appendGenome(
            @Nullable DinoData genome,
            Consumer<Component> tooltips,
            EggKind kind,
            double hatchChance) {
        appendGenome(genome, tooltips, kind, hatchChance, false, 1);
    }

    static void appendGenome(
            @Nullable DinoData genome,
            Consumer<Component> tooltips,
            EggKind kind,
            double hatchChance,
            boolean sure,
            int precedingLines) {
        if (genome == null) {
            return;
        }
        int room = MAX_DETAIL_LINES - precedingLines - GENDER_AND_CHANCE_LINES;
        if (kind == EggKind.UNINCUBATED) {
            tooltips.accept(ScientificNames.of(genome));
            room--;
        }
        var values = genome.eggValues();
        appendGenderAndChance(genome, values, tooltips, kind, hatchChance, sure);
        room -= appendProgress(genome.getIncubationProgress(), values.timeLeftTicks(), tooltips);
        appendGenomeLines(genome, values, tooltips, room);
    }

    private static void appendGenderAndChance(
            DinoData genome,
            DinoData.EggValues values,
            Consumer<Component> tooltips,
            EggKind kind,
            double hatchChance,
            boolean sure) {
        var gender = Component.translatable(GENDER + values.gender().getSerializedName());
        boolean uncertain = genome.genderChoice() != GenderChoice.RANDOM && !genome.genderSure();
        tooltips.accept(uncertain ? Component.translatable(EGG + "may_be_random", gender) : gender);
        if (sure) {
            tooltips.accept(Component.translatable(EGG + "sure_hatch"));
        } else if (kind == EggKind.UNINCUBATED) {
            tooltips.accept(
                    Component.translatable(
                            EGG + "incubation_failure",
                            Math.round(values.failureChance() * PERCENT)));
        } else {
            // Before the first species sync, zero would claim that the egg cannot hatch.
            tooltips.accept(
                    Component.translatable(
                            EGG + "hatch_chance",
                            Double.isFinite(hatchChance)
                                    ? Math.round(hatchChance * PERCENT)
                                    : "?"));
        }
    }

    /** The entries to show in each list, excluding the count lines. */
    record Shown(int edits, int colours, int donors) {}

    /**
     * Shares the lines in display order. Each list needs room for its first entry and, if longer,
     * one more line. The last line of a list holds either its last entry or its count.
     *
     * @throws IllegalArgumentException if the first entries and their counts cannot fit
     */
    static Shown share(int room, int edits, int colours, int donors) {
        int editLines = Math.min(2, edits);
        int colourLines = Math.min(2, colours);
        int donorLines = Math.min(2, donors);
        int left = room - editLines - colourLines - donorLines;
        if (left < 0) {
            throw new IllegalArgumentException("Too few lines for the genome: " + room);
        }
        while (left > 0 && (editLines < edits || colourLines < colours || donorLines < donors)) {
            if (editLines < edits) {
                editLines++;
                left--;
            }
            if (left > 0 && colourLines < colours) {
                colourLines++;
                left--;
            }
            if (left > 0 && donorLines < donors) {
                donorLines++;
                left--;
            }
        }
        return new Shown(
                editLines < edits ? editLines - 1 : edits,
                colourLines < colours ? colourLines - 1 : colours,
                donorLines < donors ? donorLines - 1 : donors);
    }

    private static void appendGenomeLines(
            DinoData genome, DinoData.EggValues values, Consumer<Component> tooltips, int room) {
        var effects = values.effects();
        var colours = genome.layerColours();
        var donors = sortedDonors(genome);
        if (effects.isEmpty() && colours.isEmpty() && donors.isEmpty()) {
            return;
        }
        Shown shown = share(room, effects.size(), colours.size(), donors.size());
        if (!effects.isEmpty()) {
            var edits = new ArrayList<>(effects.entrySet());
            edits.sort(EDIT_ORDER);
            for (int i = 0; i < shown.edits(); i++) {
                var edit = edits.get(i);
                var gene = Component.translatable("gene.projectnublar." + edit.getKey());
                tooltips.accept(
                        Component.translatable(EGG + "edit", gene, Math.round(edit.getValue())));
            }
            appendMore(edits.size() - shown.edits(), tooltips);
        }
        if (!colours.isEmpty()) {
            var layers = sortedLayers(genome);
            for (int i = 0; i < shown.colours(); i++) {
                var layer = layers.get(i);
                String hex = RGB.toHexDigits(colours.get(layer).rgb(), 6);
                String id = layer.layer();
                var name =
                        Component.translatableWithFallback(
                                "gui.projectnublar.sequencer.edit.advanced.id." + id,
                                Character.toUpperCase(id.charAt(0))
                                        + id.substring(1).replace('-', ' '));
                tooltips.accept(Component.translatable(EGG + "colour", name, hex));
            }
            appendMore(colours.size() - shown.colours(), tooltips);
        }
        for (int i = 0; i < shown.donors(); i++) {
            var donor = donors.get(i);
            var name = donor.getKey().type().getDescription();
            tooltips.accept(
                    Component.translatable(EGG + "donor", name, Math.round(donor.getValue())));
        }
        appendMore(donors.size() - shown.donors(), tooltips);
    }

    private static void appendMore(int hidden, Consumer<Component> tooltips) {
        if (hidden > 0) {
            tooltips.accept(Component.translatable(EGG + "more", hidden));
        }
    }

    private static List<VariantLayer> sortedLayers(DinoData genome) {
        var type = genome.getBaseDino();
        return sortedLayers(genome, BaseSpecies.of(type, Dinosaur.speciesProjection(type)));
    }

    /** Uses the Sequencer order, then the save order for colours outside the current palette. */
    static List<VariantLayer> sortedLayers(DinoData genome, BaseSpecies species) {
        var layers = new ArrayList<>(genome.layerColours().keySet());
        if (layers.size() > 1) {
            var order = EditRules.colourLayers(genome, species);
            layers.sort(
                    Comparator.comparingInt(
                                    (VariantLayer layer) -> {
                                        int index = order.indexOf(layer);
                                        return index < 0 ? order.size() : index;
                                    })
                            .thenComparing(SAVED_ORDER));
        }
        return layers;
    }

    private static List<Map.Entry<DinoData.EntityInfo, Double>> sortedDonors(DinoData genome) {
        var shares = genome.getEntityPercentages();
        if (shares.isEmpty()) {
            return List.of();
        }
        var donors = new ArrayList<Map.Entry<DinoData.EntityInfo, Double>>(shares.size());
        for (var entry : shares.entrySet()) {
            var type = entry.getKey().type();
            double share = entry.getValue();
            // The old editor also put the base in the donor map.
            if (type != null
                    && type != genome.getBaseDino()
                    && share >= 0
                    && Double.isFinite(share)) {
                donors.add(entry);
            }
        }
        donors.sort(DONOR_ORDER);
        return donors;
    }

    /** Appends the available progress and time lines and returns how many were added. */
    private static int appendProgress(
            double progress, int timeLeftTicks, Consumer<Component> tooltips) {
        if (progress < 0 || !Double.isFinite(progress)) {
            return 0;
        }
        tooltips.accept(Component.translatable(EGG + "progress", Math.round(progress * PERCENT)));
        if (timeLeftTicks >= 0) {
            String time =
                    StringUtil.formatTickDuration(timeLeftTicks, SharedConstants.TICKS_PER_SECOND);
            tooltips.accept(Component.translatable(EGG + "time_left", time));
            return 2;
        }
        return 1;
    }
}
