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
     * The seven Nublar species use the F2.0 diet table.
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
        cards(
                Diet.HERBIVORE,
                EntityInit.BRACHIOSAURUS.get(),
                EntityInit.PARASAUROLOPHUS.get(),
                EntityInit.TRICERATOPS.get());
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
                set(EntityTypes.TURTLE, 0x4E_9E_40, 0x8F_A8_4A, 0xC9_BC_86),
                set(EntityTypes.WOLF, 0xED_ED_ED, 0xB8_B0_A4, 0x7E_6E_5A),
                set(EntityTypes.PIG, 0xFB_C6_CA, 0xF2_A0_A6, 0xD9_70_7C),
                set(EntityTypes.COW, 0x5E_3B_24, 0x9A_6A_48, 0xEA_E4_DA),
                set(EntityTypes.HORSE, 0xE0_9A_58, 0xB0_70_3A, 0x5A_34_18),
                set(EntityTypes.PANDA, 0xF4_F4_F4, 0x9A_9A_9A, 0x2A_2A_2A),
                set(EntityTypes.CHICKEN, 0xFF_FF_FF, 0xE8_E2_D6, 0xD8_4A_3A),
                set(EntityTypes.SHEEP, 0xF2_EF_E8, 0xD9_D3_C7, 0xB5_AA_9A),
                set(EntityTypes.FROG, 0x8F_D4_5A, 0x5E_9E_3A, 0xD9_C2_7A),
                set(EntityTypes.PARROT, 0xE2_3B_2E, 0x3B_7B_E2, 0xF2_D2_3A),
                // By rule from the gene-data colours.
                set(EntityTypes.ARMADILLO, 0x82_48_48, 0xB6_7B_76, 0x47_27_27),
                set(EntityTypes.AXOLOTL, 0xAF_B2_FF, 0x68_74_EC, 0x60_61_8C),
                set(EntityTypes.BAT, 0x1C_19_12, 0x15_12_0D, 0x0F_0D_09),
                set(EntityTypes.BEE, 0xE6_C1_5E, 0x5A_30_23, 0x7E_6A_33),
                set(EntityTypes.CAMEL, 0xCB_93_37, 0xF5_BA_5D, 0x6F_50_1E),
                set(EntityTypes.CAT, 0x16_15_24, 0x10_0F_1B, 0x0C_0B_13),
                set(EntityTypes.CAVE_SPIDER, 0x15_38_33, 0x0F_2A_26, 0x0B_1E_1C),
                set(EntityTypes.COD, 0xAF_98_78, 0x77_5B_49, 0x60_53_42),
                set(EntityTypes.DOLPHIN, 0x73_73_7D, 0x56_56_5D, 0x3F_3F_44),
                set(EntityTypes.DONKEY, 0x8A_76_66, 0x67_58_4C, 0x4B_40_38),
                set(EntityTypes.FOX, 0xB2_B2_B2, 0xE3_7C_21, 0x61_61_61),
                set(EntityTypes.GLOW_SQUID, 0x09_56_56, 0x32_A1_A1, 0x04_2F_2F),
                set(EntityTypes.GOAT, 0xFA_FA_FA, 0xDB_D5_C2, 0x89_89_89),
                set(EntityTypes.HOGLIN, 0x8B_60_46, 0x68_48_34, 0x4C_34_26),
                set(EntityTypes.LLAMA, 0xB2_B2_B2, 0x85_85_85, 0x61_61_61),
                set(EntityTypes.MOOSHROOM, 0xB6_87_67, 0xB0_B0_B0, 0x64_4A_38),
                set(EntityTypes.MULE, 0x50_2C_1A, 0x3C_21_13, 0x2C_18_0E),
                set(EntityTypes.NAUTILUS, 0xED_63_4C, 0xE1_D7_CD, 0x82_36_29),
                set(EntityTypes.OCELOT, 0xFD_D9_76, 0x8C_53_29, 0x8B_77_40),
                set(EntityTypes.POLAR_BEAR, 0xB2_B2_B2, 0x85_85_85, 0x61_61_61),
                set(EntityTypes.PUFFERFISH, 0xC2_B0_91, 0xE3_97_0B, 0x6A_60_4F),
                set(EntityTypes.RABBIT, 0x13_13_13, 0x0E_0E_0E, 0x0A_0A_0A),
                set(EntityTypes.SALMON, 0xA8_3A_38, 0x4C_6E_52, 0x5C_1F_1E),
                set(EntityTypes.SNIFFER, 0x50_08_08, 0x2C_73_4D, 0x2C_04_04),
                set(EntityTypes.SPIDER, 0x4E_44_3C, 0x3A_33_2D, 0x2A_25_21),
                set(EntityTypes.SQUID, 0x13_27_37, 0x53_6B_7F, 0x0A_15_1E),
                set(EntityTypes.TROPICAL_FISH, 0x1E_1B_1B, 0x16_14_14, 0x10_0E_0E),
                set(EntityTypes.VILLAGER, 0xBE_88_6C, 0x71_54_4D, 0x68_4A_3B));
    }

    private static Map.Entry<EntityType<?>, ColourSet> set(
            EntityType<?> animal, int first, int second, int third) {
        return Map.entry(animal, new ColourSet(first, second, third));
    }
}
