package net.dumbcode.projectnublar.datagen;

import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.Diet;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.neoforge.common.data.JsonCodecProvider;

/** Generates Sequencer animal cards keyed by the entity type id in each namespace. */
public final class AnimalCardProvider extends JsonCodecProvider<Diet> {
    /**
     * Creates the provider for the shared data pack.
     *
     * @param output the pack destination
     * @param registries the registry lookup for datagen
     */
    public AnimalCardProvider(
            PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(
                output,
                PackOutput.Target.DATA_PACK,
                "animal_card",
                Diet.CODEC.fieldOf("diet").codec(),
                registries,
                Constants.MODID);
    }

    /**
     * Writes vanilla donors' real-world diets, with game-specific choices for fictional animals.
     * The six Nublar species use the F2.0 diet table.
     */
    @Override
    protected void gather() {
        cards(
                Diet.CARNIVORE,
                EntityTypes.AXOLOTL,
                EntityTypes.BAT,
                EntityTypes.CAT,
                EntityTypes.CAVE_SPIDER,
                EntityTypes.COD,
                EntityTypes.DOLPHIN,
                EntityTypes.GLOW_SQUID,
                EntityTypes.OCELOT,
                EntityTypes.POLAR_BEAR,
                EntityTypes.SALMON,
                EntityTypes.SPIDER,
                EntityTypes.SQUID,
                EntityTypes.WOLF);
        cards(
                Diet.HERBIVORE,
                EntityTypes.BEE,
                EntityTypes.COW,
                EntityTypes.DONKEY,
                EntityTypes.GOAT,
                EntityTypes.HOGLIN,
                EntityTypes.HORSE,
                EntityTypes.LLAMA,
                EntityTypes.MOOSHROOM,
                EntityTypes.MULE,
                EntityTypes.PANDA,
                EntityTypes.PARROT,
                EntityTypes.RABBIT,
                EntityTypes.SHEEP,
                EntityTypes.TURTLE);
        cards(
                Diet.OMNIVORE,
                EntityTypes.ALLAY,
                EntityTypes.CHICKEN,
                EntityTypes.FOX,
                EntityTypes.PIG,
                EntityTypes.PUFFERFISH,
                EntityTypes.TROPICAL_FISH);
        // The donors of F1.5 Task 3, by the same rule; the armadillo eats insects.
        cards(Diet.CARNIVORE, EntityTypes.ARMADILLO, EntityTypes.FROG, EntityTypes.NAUTILUS);
        cards(Diet.HERBIVORE, EntityTypes.CAMEL, EntityTypes.SNIFFER);
        cards(Diet.OMNIVORE, EntityTypes.VILLAGER);

        cards(
                Diet.CARNIVORE,
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.VELOCIRAPTOR.get());
        cards(Diet.HERBIVORE, EntityInit.BRACHIOSAURUS.get(), EntityInit.TRICERATOPS.get());
        cards(Diet.OMNIVORE, EntityInit.GALLIMIMUS.get());
    }

    private void cards(Diet diet, EntityType<?>... animals) {
        for (EntityType<?> animal : animals) {
            unconditional(EntityType.getKey(animal), diet);
        }
    }
}
