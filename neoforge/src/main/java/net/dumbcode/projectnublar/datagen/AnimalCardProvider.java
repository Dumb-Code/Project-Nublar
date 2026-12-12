package net.dumbcode.projectnublar.datagen;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.ColourSet;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.Diet;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.neoforge.common.data.JsonCodecProvider;

/**
 * Generates Sequencer animal cards keyed by the entity type id in each namespace: each animal's
 * diet, and the donors' three-colour sets of the Edit tab.
 */
public final class AnimalCardProvider extends JsonCodecProvider<AnimalCard> {
    private final Map<EntityType<?>, ColourSet> colourSets = colourSets();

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
                AnimalCard.CODEC,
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
            unconditional(
                    EntityType.getKey(animal),
                    new AnimalCard(diet, Optional.ofNullable(this.colourSets.get(animal))));
        }
    }

    /**
     * The three colours of each donor that has them (F1.5 decision 15). The ten animals of the
     * approved mock-up keep the sets of its {@code GR} table as they are. Each other animal's set
     * is made by rule from its gene-data colours: the first colour; the second colour, or the first
     * one 25 % darker when it has one colour only; the first one 45 % darker. Its first colour is
     * the first base colour, else the first colour of its first coat, as the Isolated view's swatch
     * reads it. An animal with no gene-data colour and every dinosaur get none.
     */
    private static Map<EntityType<?>, ColourSet> colourSets() {
        return Map.ofEntries(
                // The approved mock-up's GR table.
                set(EntityTypes.TURTLE, 0x4E9E40, 0x8FA84A, 0xC9BC86),
                set(EntityTypes.WOLF, 0xEDEDED, 0xB8B0A4, 0x7E6E5A),
                set(EntityTypes.PIG, 0xFBC6CA, 0xF2A0A6, 0xD9707C),
                set(EntityTypes.COW, 0x5E3B24, 0x9A6A48, 0xEAE4DA),
                set(EntityTypes.HORSE, 0xE09A58, 0xB0703A, 0x5A3418),
                set(EntityTypes.PANDA, 0xF4F4F4, 0x9A9A9A, 0x2A2A2A),
                set(EntityTypes.CHICKEN, 0xFFFFFF, 0xE8E2D6, 0xD84A3A),
                set(EntityTypes.SHEEP, 0xF2EFE8, 0xD9D3C7, 0xB5AA9A),
                set(EntityTypes.FROG, 0x8FD45A, 0x5E9E3A, 0xD9C27A),
                set(EntityTypes.PARROT, 0xE23B2E, 0x3B7BE2, 0xF2D23A),
                // By rule from the gene-data colours.
                set(EntityTypes.BAT, 0x1C1912, 0x15120D, 0x0F0D09),
                set(EntityTypes.BEE, 0xE6C15E, 0x5A3023, 0x7E6A33),
                set(EntityTypes.CAVE_SPIDER, 0x153833, 0x0F2A26, 0x0B1E1C),
                set(EntityTypes.COD, 0xAF9878, 0x775B49, 0x605342),
                set(EntityTypes.DOLPHIN, 0x73737D, 0x56565D, 0x3F3F44),
                set(EntityTypes.DONKEY, 0x8A7666, 0x67584C, 0x4B4038),
                set(EntityTypes.FOX, 0xB2B2B2, 0xE37C21, 0x616161),
                set(EntityTypes.HOGLIN, 0x8B6046, 0x684834, 0x4C3426),
                set(EntityTypes.LLAMA, 0xB2B2B2, 0x858585, 0x616161),
                set(EntityTypes.MOOSHROOM, 0xB68767, 0xB0B0B0, 0x644A38),
                set(EntityTypes.MULE, 0x502C1A, 0x3C2113, 0x2C180E),
                set(EntityTypes.OCELOT, 0xFDD976, 0x8C5329, 0x8B7740),
                set(EntityTypes.POLAR_BEAR, 0xB2B2B2, 0x858585, 0x616161),
                set(EntityTypes.PUFFERFISH, 0xC2B091, 0xE3970B, 0x6A604F),
                set(EntityTypes.RABBIT, 0x131313, 0x0E0E0E, 0x0A0A0A),
                set(EntityTypes.SALMON, 0xA83A38, 0x4C6E52, 0x5C1F1E),
                set(EntityTypes.SPIDER, 0x4E443C, 0x3A332D, 0x2A2521),
                set(EntityTypes.SQUID, 0x132737, 0x536B7F, 0x0A151E),
                set(EntityTypes.TROPICAL_FISH, 0x1E1B1B, 0x161414, 0x100E0E));
    }

    private static Map.Entry<EntityType<?>, ColourSet> set(
            EntityType<?> animal, int first, int second, int third) {
        return Map.entry(animal, new ColourSet(first, second, third));
    }
}
