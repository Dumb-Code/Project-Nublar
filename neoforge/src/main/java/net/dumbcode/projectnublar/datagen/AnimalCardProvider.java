package net.dumbcode.projectnublar.datagen;

import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.Diet;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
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

    /** Writes the vanilla gene donors and the six species from the F2.0 diet table. */
    @Override
    protected void gather() {
        cards(
                "minecraft",
                Diet.CARNIVORE,
                "axolotl",
                "bat",
                "cat",
                "cave_spider",
                "cod",
                "dolphin",
                "glow_squid",
                "ocelot",
                "polar_bear",
                "salmon",
                "spider",
                "squid",
                "wolf");
        cards(
                "minecraft",
                Diet.HERBIVORE,
                "bee",
                "cow",
                "donkey",
                "goat",
                "hoglin",
                "horse",
                "llama",
                "mooshroom",
                "mule",
                "panda",
                "parrot",
                "rabbit",
                "sheep",
                "turtle");
        cards(
                "minecraft",
                Diet.OMNIVORE,
                "allay",
                "chicken",
                "fox",
                "pig",
                "pufferfish",
                "tropical_fish");

        cards(
                Constants.MODID,
                Diet.CARNIVORE,
                "dilophosaurus",
                "tyrannosaurus_rex",
                "velociraptor");
        cards(Constants.MODID, Diet.HERBIVORE, "brachiosaurus", "triceratops");
        cards(Constants.MODID, Diet.OMNIVORE, "gallimimus");
    }

    private void cards(String namespace, Diet diet, String... animals) {
        for (String animal : animals) {
            unconditional(Identifier.fromNamespaceAndPath(namespace, animal), diet);
        }
    }
}
