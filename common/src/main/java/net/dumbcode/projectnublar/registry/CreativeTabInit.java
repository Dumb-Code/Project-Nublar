package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.item.FossilItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * Registers the mod's creative tabs.
 */
public class CreativeTabInit {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Constants.MODID, Registries.CREATIVE_MODE_TAB);

    public static final DeferredSupplier<CreativeModeTab> FOSSIL_ORES_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_fossil_ores",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".fossil_ores"))
                            .icon(() -> new ItemStack(FossilBlocks.fossil(
                                    EntityInit.TYRANNOSAURUS_REX.getId(), FossilBase.STONE)))
                            .displayItems((itemDisplayParameters, output) -> {
                                FossilBlocks.fossilOres().forEach(output::accept);
                                FossilBlocks.amberOres().forEach(output::accept);
                            })
                            .build());

    public static final DeferredSupplier<CreativeModeTab> FOSSIL_ITEMS_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_fossil_items",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup.projectnublar.fossil_items"))
                            .icon(() -> FossilItem.create(EntityInit.TYRANNOSAURUS_REX.getId(),
                                    FossilPiece.TYRANNOSAURUS_SKULL, Quality.COMMON, null))
                            .displayItems((parameters, output) -> addFossilItems(output))
                            .build());

    private static void addFossilItems(CreativeModeTab.Output output) {
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilPiece piece : SpeciesPieces.of(species)) {
                for (Quality quality : Quality.values()) {
                    output.accept(FossilItem.create(species, piece, quality, null));
                }
            }
        }
        output.accept(ItemInit.AMBER_ITEM.get());
    }

    public static final DeferredSupplier<CreativeModeTab> MACHINES_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_machines",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".machines"))
                            .icon(() -> new ItemStack(
                                    BlockInit.PROCESSOR_MACHINE.assembledItem().get()))
                            .displayItems((itemDisplayParameters, output) -> {
                                output.accept(BlockInit.PROCESSOR_MACHINE.assembledItem().get());
                                output.accept(BlockInit.PROCESSOR_MACHINE.maxUpgradedItem().get());
                                for (var part : BlockInit.PROCESSOR_MACHINE.partItems()) {
                                    output.accept(part.get());
                                }
                                // The Sequencer's four parts, in build order, then its
                                // creative pair.
                                BlockInit.SEQUENCER.partItems()
                                        .forEach(part -> output.accept(part.get()));
                                output.accept(BlockInit.SEQUENCER.assembledItem().get());
                                output.accept(BlockInit.SEQUENCER.maxUpgradedItem().get());
                                output.accept(BlockInit.EGG_PRINTER.get());
                                output.accept(BlockInit.INCUBATOR.get());
                                output.accept(ItemInit.INCUBATOR_ARM.get());
                                output.accept(ItemInit.INCUBATOR_ARM_BASE.get());
                                output.accept(ItemInit.INCUBATOR_LID.get());
                                output.accept(ItemInit.INCUBATOR_NEST.get());
                                output.accept(BlockInit.BASIC_GENERATOR.get());
                                output.accept(BlockInit.CARNIVORE_FEEDER_ONE.get());
                                output.accept(BlockInit.CREATIVE_GENERATOR.get());
                                output.accept(BlockInit.POWER_CONDUIT.get());
                                output.accept(BlockInit.GOLD_POWER_CONDUIT.get());
                            })
                            .build());

    public static final DeferredSupplier<CreativeModeTab> MISC_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_misc",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".misc"))
                            .icon(() -> new ItemStack(ItemInit.IRON_FILTER.get()))
                            .displayItems((itemDisplayParameters, output) -> {
                                output.accept(ItemInit.FOSSIL_POUCH.get());
                                output.accept(ItemInit.IRON_FILTER.get());
                                output.accept(ItemInit.GOLD_FILTER.get());
                                output.accept(ItemInit.DIAMOND_FILTER.get());
                                output.accept(ItemInit.IRON_TANK_UPGRADE.get());
                                output.accept(ItemInit.GOLD_TANK_UPGRADE.get());
                                output.accept(ItemInit.DIAMOND_TANK_UPGRADE.get());
                                output.accept(ItemInit.NETHERITE_TANK_UPGRADE.get());
                                output.accept(ItemInit.IRON_COMPUTER_CHIP.get());
                                output.accept(ItemInit.GOLD_COMPUTER_CHIP.get());
                                output.accept(ItemInit.DIAMOND_COMPUTER_CHIP.get());
                                output.accept(ItemInit.HARD_DRIVE.get());
                                output.accept(ItemInit.SSD.get());
                                output.accept(ItemInit.SMALL_CONTAINER_UPGRADE.get());
                                output.accept(ItemInit.LARGE_CONTAINER_UPGRADE.get());
                                output.accept(ItemInit.WARM_BULB.get());
                                output.accept(ItemInit.WARMER_BULB.get());
                                output.accept(ItemInit.HOT_BULB.get());
                                output.accept(ItemInit.IRON_PLANT_TANK.get());
                                output.accept(ItemInit.GOLD_PLANT_TANK.get());
                                output.accept(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
                                output.accept(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
                                output.accept(ItemInit.WIRE_SPOOL.get());
                            })
                            .build());

    public static final DeferredSupplier<CreativeModeTab> DNA_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_dna",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".dna"))
                            .icon(() -> new ItemStack(ItemInit.TEST_TUBE_ITEM.get()))
                            .displayItems((itemDisplayParameters, output) -> {
                                output.accept(ItemInit.TEST_TUBE_ITEM.get());
                                EntityInit.ENTITIES.forEach(type -> {
                                    ItemStack stack = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
                                    DNAData dnaData = new DNAData();
                                    dnaData.setEntityType(type.get());
                                    dnaData.setDnaPercentage(0.5);
                                    dnaData.saveTo(stack);
                                    output.accept(stack);
                                });
                            })
                            .build());

    public static final DeferredSupplier<CreativeModeTab> SYRINGE_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_syringe",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".syringe"))
                            .icon(() -> new ItemStack(ItemInit.SYRINGE.get()))
                            .displayItems((itemDisplayParameters, output) ->
                                    addSyringesForAllEntities(itemDisplayParameters.holders(), output))
                            .build());

    public static final DeferredSupplier<CreativeModeTab> EGG_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_egg",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".egg"))
                            .icon(() -> new ItemStack(ItemInit.ARTIFICIAL_EGG.get()))
                            .displayItems((itemDisplayParameters, output) -> {
                                output.accept(ItemInit.ARTIFICIAL_EGG.get());

                                output.accept(createDinoEggs(EntityInit.TYRANNOSAURUS_REX.get(), 1.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.TYRANNOSAURUS_REX.get(), 2.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.DILOPHOSAURUS.get(), 1.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.DILOPHOSAURUS.get(), 2.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.VELOCIRAPTOR.get(), 1.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.VELOCIRAPTOR.get(), 2.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.TRICERATOPS.get(), 1.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.TRICERATOPS.get(), 2.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.BRACHIOSAURUS.get(), 1.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.BRACHIOSAURUS.get(), 2.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.GALLIMIMUS.get(), 1.0D, 100D).get(0));
                                output.accept(createDinoEggs(EntityInit.GALLIMIMUS.get(), 2.0D, 100D).get(0));

                                output.accept(ItemInit.DEV_STICK.get());
                            })
                            .build());

    /**
     * Adds the empty syringe, one embryo syringe per tagged donor, then the DNA syringes.
     * Parrots and cats have one DNA syringe per variant.
     */
    private static void addSyringesForAllEntities(HolderLookup.Provider registries, CreativeModeTab.Output output) {
        output.accept(ItemInit.SYRINGE.get());
        for (var donor : registries.getOrThrow(TagInit.EMBRYO_ENTITY)) {
            output.accept(createEmbryoSyringe(donor.value()));
        }
        for (Identifier entry : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (entry.getPath().contains("parrot")) {
                for (Parrot.Variant variant : Parrot.Variant.values()) {
                    output.accept(createSyringe(entry, variant.getSerializedName(), 1.0));
                }
            } else if (entry.getPath().contains("cat")) {
                registries.lookupOrThrow(Registries.CAT_VARIANT).listElementIds().forEach(
                        catVariant -> output.accept(createSyringe(entry, catVariant.identifier().toString(), 0.5)));
            } else {
                // Living entity types are the ones with default attributes; this needs no level,
                // so the dedicated server can load this class.
                if (DefaultAttributes.hasSupplier(BuiltInRegistries.ENTITY_TYPE.getValue(entry))) {
                    output.accept(createSyringe(entry, null, 0.5));
                }
            }
        }
    }

    private static ItemStack createEmbryoSyringe(EntityType<?> donor) {
        ItemStack stack = new ItemStack(ItemInit.SYRINGE.get());
        stack.set(DataComponentInit.EMBRYO.get(), true);
        stack.set(DataComponentInit.EMBRYO_DONOR.get(), donor);
        return stack;
    }

    private static ItemStack createSyringe(
            Identifier entityId, String variant, double dnaPercentage) {
        ItemStack stack = new ItemStack(ItemInit.SYRINGE.get());
        DNAData dnaData = new DNAData();
        dnaData.setEntityType(BuiltInRegistries.ENTITY_TYPE.getValue(entityId));
        if (variant != null) {
            dnaData.setVariant(variant);
        }
        dnaData.setDnaPercentage(dnaPercentage);
        dnaData.saveTo(stack);
        return stack;
    }

    /**
     * Builds an incubated and an unincubated egg stack for the given species, gender value, and
     * base DNA percentage.
     */
    public static List<ItemStack> createDinoEggs(
            EntityType<? extends Dinosaur> dinosaur, Double gender, Double basePercentage) {
        ItemStack incubatedEgg = new ItemStack(ItemInit.INCUBATED_EGG.get());
        ItemStack unincubatedEgg = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        DinoData dnaData = new DinoData();
        List<ItemStack> dinoEggs = new ArrayList<>();

        dnaData.setBaseDino(dinosaur);
        dnaData.setGeneValue(GeneInit.GENDER.get(), gender);
        dnaData.setBasePercentage(basePercentage);
        dnaData.saveTo(incubatedEgg);

        // TODO(BUG): 1.20.1 saved the unincubated egg from a DinoData copy that kept only the genes,
        // the entity percentages and the base percentage, so a creative unincubated egg carries no
        // species (it reads as a pig). Kept as on 1.20.1 (ruling P132).
        DinoData unincubatedData = new DinoData();
        unincubatedData.setGeneValue(GeneInit.GENDER.get(), gender);
        unincubatedData.setBasePercentage(basePercentage);
        unincubatedData.saveTo(unincubatedEgg);

        dinoEggs.add(incubatedEgg);
        dinoEggs.add(unincubatedEgg);

        return dinoEggs;
    }

    public static void loadClass() {
        CREATIVE_MODE_TABS.register();
    }
}
