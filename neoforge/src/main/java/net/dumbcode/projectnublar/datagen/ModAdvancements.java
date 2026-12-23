package net.dumbcode.projectnublar.datagen;

import dev.architectury.registry.registries.DeferredSupplier;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.entity.dinosaur.RaisedToAdult;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.data.advancements.AdvancementSubProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

/**
 * The advancements of the mod that are not recipe unlocks: "Raised to adult", one for each dinosaur
 * species.
 *
 * <p>Their one criterion is vanilla's {@code minecraft:impossible}, which only code or a command
 * gives: {@link RaisedToAdult} gives it. They stand in vanilla's Husbandry tab. A later package may
 * give them another parent: vanilla saves the progress of a player under the advancement's id.
 */
public final class ModAdvancements implements AdvancementSubProvider {
    /** The title of every "Raised to adult"; its one argument is the name of the species. */
    static final String RAISED_TITLE_KEY = "advancements.projectnublar.raised_to_adult.title";

    /** The description of every "Raised to adult", with the same argument. */
    static final String RAISED_DESCRIPTION_KEY =
            "advancements.projectnublar.raised_to_adult.description";

    private static final String HUSBANDRY = "minecraft:husbandry/root";

    private ModAdvancements() {}

    /**
     * Returns the provider that writes the files of these advancements.
     *
     * @param output the pack destination
     * @param registries the registry lookup for datagen
     */
    public static AdvancementProvider provider(
            PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        return new AdvancementProvider(output, registries, List.of(new ModAdvancements()));
    }

    @Override
    public void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> output) {
        AdvancementHolder husbandry = AdvancementSubProvider.createPlaceholder(HUSBANDRY);
        for (DeferredSupplier<? extends EntityType<?>> species : EntityInit.DINOSAURS) {
            output.accept(raisedToAdult(husbandry, species.get()));
        }
    }

    private static AdvancementHolder raisedToAdult(
            AdvancementHolder parent, EntityType<?> species) {
        // The client looks the name up, so it follows the player's choice of short or full names.
        Component name = species.getDescription();
        return Advancement.Builder.advancement()
                .parent(parent)
                .display(
                        FossilBlocks.fossil(EntityType.getKey(species), FossilBase.STONE),
                        Component.translatable(RAISED_TITLE_KEY, name),
                        Component.translatable(RAISED_DESCRIPTION_KEY, name),
                        null,
                        AdvancementType.TASK,
                        true,
                        true,
                        false)
                .addCriterion(
                        RaisedToAdult.CRITERION,
                        CriteriaTriggers.IMPOSSIBLE.createCriterion(
                                new ImpossibleTrigger.TriggerInstance()))
                .build(RaisedToAdult.advancementId(species));
    }
}
