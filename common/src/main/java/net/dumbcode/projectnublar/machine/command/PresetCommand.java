package net.dumbcode.projectnublar.machine.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariantPreview;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariantPreview.PresetGene;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.NamedVariantLog;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /projectnublar debug preset <variant id>}, for permission level 2 (F1.5b Task 26): for the
 * dinosaur that the operator watches ({@link DebugWatches}, D955), else the one that the operator
 * looks at, prints each gene that a named variant of its species sets. It shows the animal's value
 * now, the value in the species file, the value that the animal would get and, where the game has a
 * reader for it, the effect of that value. It only reads: no animal, genome or item changes. {@link
 * MachineCommand#register} adds it to the command tree.
 */
public final class PresetCommand {
    /**
     * The first line; its arguments are the species' name, the variant's id and the slider range.
     */
    public static final String HEADER_KEY = "commands.projectnublar.debug.preset.header";

    /**
     * The line of a gene; its arguments are the gene's name and its values now, written and
     * applied.
     */
    public static final String GENE_KEY = "commands.projectnublar.debug.preset.gene";

    /** {@link #GENE_KEY} with a fifth argument, the effect of the applied value. */
    public static final String GENE_EFFECT_KEY = "commands.projectnublar.debug.preset.gene_effect";

    /** The failure when the operator watches no dinosaur and looks at none in reach. */
    public static final String NO_ANIMAL_KEY = "commands.projectnublar.debug.preset.no_animal";

    /**
     * The failure for an id that the species does not have; its arguments are the species' name and
     * the id.
     */
    public static final String UNKNOWN_KEY = "commands.projectnublar.debug.preset.unknown";

    private static final String VARIANT_ARGUMENT = "variant";

    /** The value now is shown to a tenth of a percent: a rolled variation gives many decimals. */
    private static final double SHOWN_STEPS_PER_PERCENT = 10.0;

    private PresetCommand() {
        throw new AssertionError("No PresetCommand instances");
    }

    /** Returns the {@code debug} node with its {@code preset} subcommand. */
    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("debug")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(
                        Commands.literal("preset")
                                .then(
                                        Commands.argument(
                                                        VARIANT_ARGUMENT, StringArgumentType.word())
                                                .suggests(PresetCommand::suggestVariants)
                                                .executes(PresetCommand::show)));
    }

    private static int show(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer operator = source.getPlayerOrException();
        Dinosaur animal = watchedOrInSight(operator, MachineCommand.lookOf(operator));
        if (animal == null) {
            source.sendFailure(Component.translatable(NO_ANIMAL_KEY));
            return 0;
        }
        String id = StringArgumentType.getString(context, VARIANT_ARGUMENT);
        Component name = animal.getType().getDescription();
        NamedVariant variant = variantOf(animal, id);
        if (variant == null) {
            source.sendFailure(Component.translatable(UNKNOWN_KEY, name, id));
            return 0;
        }

        int sliderRange = NublarConfig.editing().gates().sliderRangeAtFull();
        source.sendSuccess(
                () -> Component.translatable(HEADER_KEY, name, id, String.valueOf(sliderRange)),
                false);
        List<PresetGene> genes = NamedVariantPreview.resolve(variant, sliderRange);
        for (PresetGene gene : genes) {
            source.sendSuccess(() -> line(animal, gene), false);
        }
        return genes.size();
    }

    private static Component line(Dinosaur animal, PresetGene gene) {
        double now = GenomeEffects.percentOf(animal.geneFactors().factor(gene.gene()));
        double shownNow = Math.round(now * SHOWN_STEPS_PER_PERCENT) / SHOWN_STEPS_PER_PERCENT;
        Component name = gene.gene().getTooltip();
        String nowText = NamedVariantPreview.percentText(shownNow);
        String written = NamedVariantPreview.percentText(gene.written());
        String applied = NamedVariantPreview.percentText(gene.applied());
        Optional<String> effect =
                NamedVariantLog.effectOf(
                        animal.getSpeciesData(), gene.gene().name(), gene.applied());
        return effect.isPresent()
                ? Component.translatable(
                        GENE_EFFECT_KEY, name, nowText, written, applied, effect.get())
                : Component.translatable(GENE_KEY, name, nowText, written, applied);
    }

    private static @Nullable NamedVariant variantOf(Dinosaur animal, String id) {
        for (NamedVariant variant : animal.getSpeciesData().look().namedVariants()) {
            if (variant.id().equals(id)) {
                return variant;
            }
        }
        return null;
    }

    /** Suggests the named variants of the dinosaur that {@code preset} would read. */
    private static CompletableFuture<Suggestions> suggestVariants(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        ServerPlayer player = context.getSource().getPlayer();
        Dinosaur animal =
                player == null ? null : watchedOrInSight(player, MachineCommand.lookOf(player));
        if (animal == null) {
            return builder.buildFuture();
        }
        return SharedSuggestionProvider.suggest(
                animal.getSpeciesData().look().namedVariants().stream().map(NamedVariant::id),
                builder);
    }

    /**
     * Returns the dinosaur of a debug command: the one that the player watches, else the one that
     * the player looks at; null for none.
     *
     * @param player the operator
     * @param look the player's look, which ends at a block or at the reach of the command
     */
    static @Nullable Dinosaur watchedOrInSight(ServerPlayer player, HitResult look) {
        Dinosaur watched = DebugWatches.watched(player);
        return watched != null ? watched : inSight(player, look);
    }

    /**
     * Returns the dinosaur that the player looks at; null for none. A look at a part of its body,
     * such as the neck, is a look at the animal. A block in front of the animal hides it.
     */
    private static @Nullable Dinosaur inSight(ServerPlayer player, HitResult look) {
        Entity seen =
                MachineCommand.entityInSight(player, look, entity -> dinosaurOf(entity) != null);
        return dinosaurOf(seen);
    }

    /** Returns the dinosaur that an entity is or belongs to; null for another entity. */
    private static @Nullable Dinosaur dinosaurOf(@Nullable Entity entity) {
        Entity owner = entity instanceof DinosaurPart part ? part.getParent() : entity;
        return owner instanceof Dinosaur animal ? animal : null;
    }
}
