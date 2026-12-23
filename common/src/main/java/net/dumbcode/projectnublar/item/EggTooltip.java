package net.dumbcode.projectnublar.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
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
    private static final HexFormat RGB = HexFormat.of().withUpperCase();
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
                : Component.translatable(descriptionId, genome.getBaseDino().getDescription());
    }

    /**
     * Appends the details of a valid dinosaur egg. The component already holds the parsed genome.
     *
     * @throws NullPointerException if an argument is null
     */
    public static void append(ItemStack stack, Consumer<Component> tooltips, EggKind kind) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(tooltips, "tooltips");
        Objects.requireNonNull(kind, "kind");
        DinoData genome = EggHatch.validGenome(stack).orElse(null);
        double hatchChance = Double.NaN;
        if (genome != null && kind == EggKind.INCUBATED) {
            var projection = Dinosaur.speciesProjection(genome.getBaseDino());
            if (projection != null) {
                hatchChance = projection.labHatchSuccess();
            }
        }
        appendGenome(genome, tooltips, kind, hatchChance);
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
                genome, stack.getStyledHoverName(), percent, ticksLeft, withGenome, tooltips);
    }

    /** As the public method, with the genome and the name of the stack. */
    static void appendIncubatingGenome(
            @Nullable DinoData genome,
            Component eggName,
            int percent,
            int ticksLeft,
            boolean withGenome,
            Consumer<Component> tooltips) {
        tooltips.accept(genome == null ? eggName : genome.getBaseDino().getDescription());
        appendProgress((double) percent / PERCENT, Math.max(0, ticksLeft), tooltips);
        if (withGenome && genome != null) {
            appendGenomeLines(
                    genome, genome.eggValues(), tooltips, EggKind.UNINCUBATED, Double.NaN);
        } else {
            tooltips.accept(Component.translatable(EGG + "dna_prompt"));
        }
    }

    static void appendGenome(
            @Nullable DinoData genome,
            Consumer<Component> tooltips,
            EggKind kind,
            double hatchChance) {
        if (genome == null) {
            return;
        }
        if (kind == EggKind.UNINCUBATED) {
            tooltips.accept(genome.getBaseDino().getDescription());
        }
        var values = genome.eggValues();
        appendGenomeLines(genome, values, tooltips, kind, hatchChance);
        appendProgress(genome.getIncubationProgress(), values.timeLeftTicks(), tooltips);
    }

    /** Appends the genome from the donors to the chance, without the species. */
    private static void appendGenomeLines(
            DinoData genome,
            DinoData.EggValues values,
            Consumer<Component> tooltips,
            EggKind kind,
            double hatchChance) {
        appendDonors(genome, tooltips);

        for (var edit : values.effects().entrySet()) {
            var gene = Component.translatable("gene.projectnublar." + edit.getKey());
            tooltips.accept(
                    Component.translatable(EGG + "edit", gene, Math.round(edit.getValue())));
        }
        for (var layer : genome.layerColours().entrySet()) {
            String hex = RGB.toHexDigits(layer.getValue().rgb(), 6);
            String id = layer.getKey().layer();
            var name =
                    Component.translatableWithFallback(
                            "gui.projectnublar.sequencer.edit.advanced.id." + id,
                            Character.toUpperCase(id.charAt(0))
                                    + id.substring(1).replace('-', ' '));
            tooltips.accept(Component.translatable(EGG + "colour", name, hex));
        }

        var gender = Component.translatable(GENDER + values.gender().getSerializedName());
        boolean uncertain = genome.genderChoice() != GenderChoice.RANDOM && !genome.genderSure();
        tooltips.accept(uncertain ? Component.translatable(EGG + "may_be_random", gender) : gender);
        if (kind == EggKind.UNINCUBATED) {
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

    private static void appendDonors(DinoData genome, Consumer<Component> tooltips) {
        var shares = genome.getEntityPercentages();
        if (shares.isEmpty()) {
            return;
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
        for (var donor : donors) {
            var name = donor.getKey().type().getDescription();
            tooltips.accept(
                    Component.translatable(EGG + "donor", name, Math.round(donor.getValue())));
        }
    }

    private static void appendProgress(
            double progress, int timeLeftTicks, Consumer<Component> tooltips) {
        if (progress < 0 || !Double.isFinite(progress)) {
            return;
        }
        tooltips.accept(Component.translatable(EGG + "progress", Math.round(progress * PERCENT)));
        if (timeLeftTicks >= 0) {
            String time =
                    StringUtil.formatTickDuration(timeLeftTicks, SharedConstants.TICKS_PER_SECOND);
            tooltips.accept(Component.translatable(EGG + "time_left", time));
        }
    }
}
