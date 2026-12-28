package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.item.RemainsItem;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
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
                                output.accept(BlockInit.EGG_PRINTER.assembledItem().get());
                                output.accept(BlockInit.EGG_PRINTER.maxUpgradedItem().get());
                                for (var part : BlockInit.EGG_PRINTER.partItems()) {
                                    output.accept(part.get());
                                }
                                output.accept(BlockInit.INCUBATOR.assembledItem().get());
                                output.accept(BlockInit.INCUBATOR.maxUpgradedItem().get());
                                for (var part : BlockInit.INCUBATOR.partItems()) {
                                    output.accept(part.get());
                                }
                                output.accept(BlockInit.BASIC_GENERATOR.get());
                                output.accept(BlockInit.ADVANCED_GENERATOR.get());
                                for (var part : ItemInit.ADVANCED_GENERATOR_PARTS) {
                                    output.accept(part.get());
                                }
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
                                output.accept(ItemInit.LEVELING_SENSOR.get());
                                output.accept(ItemInit.HARD_DRIVE.get());
                                output.accept(ItemInit.SSD.get());
                                output.accept(ItemInit.SMALL_CONTAINER_UPGRADE.get());
                                output.accept(ItemInit.LARGE_CONTAINER_UPGRADE.get());
                                output.accept(ItemInit.WARM_BULB.get());
                                output.accept(ItemInit.WARMER_BULB.get());
                                output.accept(ItemInit.HOT_BULB.get());
                                output.accept(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
                                output.accept(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
                                output.accept(ItemInit.WIRE_SPOOL.get());
                                addFreshBones(output);
                                addMeats(output);
                            })
                            .build());

    /** Adds one fresh bone of each piece of each species. */
    private static void addFreshBones(CreativeModeTab.Output output) {
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilPiece piece : SpeciesPieces.of(species)) {
                output.accept(RemainsItem.freshBone(species, piece));
            }
        }
    }

    /** Adds the raw and then the cooked meat of each species. */
    private static void addMeats(CreativeModeTab.Output output) {
        for (ItemInit.Meat meat : ItemInit.MEATS) {
            output.accept(meat.raw().get());
            output.accept(meat.cooked().get());
        }
    }

    public static final DeferredSupplier<CreativeModeTab> DNA_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_dna",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".dna"))
                            .icon(() -> new ItemStack(ItemInit.TEST_TUBE_ITEM.get()))
                            .displayItems((itemDisplayParameters, output) -> {
                                output.accept(ItemInit.TEST_TUBE_ITEM.get());
                                for (var type : EntityInit.dinosaurTypes()) {
                                    ItemStack stack = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
                                    DNAData dnaData = new DNAData();
                                    dnaData.setEntityType(type);
                                    dnaData.setDnaPercentage(0.5);
                                    dnaData.saveTo(stack);
                                    output.accept(stack);
                                }
                                addAllVariantTubes(itemDisplayParameters.holders(), output);
                            })
                            .build());

    /** Adds one full tube of every variant per animal with variants and for the tropical fish. */
    private static void addAllVariantTubes(
            HolderLookup.Provider registries, CreativeModeTab.Output output) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!hasDnaItem(type)) {
                continue;
            }
            List<String> variants =
                    type == EntityTypes.TROPICAL_FISH
                            ? DriveData.GENE_COLOURS.stream().map(DyeColor::getName).toList()
                            : AnimalVariants.all(type, registries);
            if (!variants.isEmpty()) {
                ItemStack stack = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
                DNAData sample = new DNAData();
                sample.setEntityType(type);
                sample.setDnaPercentage(1.0);
                sample.setAllVariants(variants);
                sample.saveTo(stack);
                output.accept(stack);
            }
        }
    }

    public static final DeferredSupplier<CreativeModeTab> SYRINGE_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_syringe",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".syringe"))
                            .icon(() -> new ItemStack(ItemInit.SYRINGE.get()))
                            .displayItems((itemDisplayParameters, output) ->
                                    addSyringes(itemDisplayParameters.holders(), output))
                            .build());

    public static final DeferredSupplier<CreativeModeTab> EGG_TAB =
            CREATIVE_MODE_TABS.register(Constants.MODID + "_egg",
                    () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                            .title(Component.translatable("itemGroup." + Constants.MODID + ".egg"))
                            .icon(() -> new ItemStack(ItemInit.UNINCUBATED_EGG.get()))
                            .displayItems((itemDisplayParameters, output) -> {
                                output.accept(ItemInit.CRACKED_ARTIFICIAL_EGG.get());

                                for (var type : EntityInit.dinosaurTypes()) {
                                    output.accept(unprinted(IncubatorMachine.unincubatedEgg(type)));
                                    output.accept(creativeEgg(type, GenderChoice.MALE));
                                    output.accept(creativeEgg(type, GenderChoice.FEMALE));
                                }
                                for (ItemInit.SpawnEgg egg : ItemInit.SPAWN_EGGS) {
                                    output.accept(egg.item().get());
                                }

                                output.accept(ItemInit.DEV_STICK.get());
                            })
                            .build());

    /**
     * Adds the empty syringe, one embryo syringe per tagged donor, one dinosaur-embryo syringe with
     * a clean genome per species, then the DNA syringes.
     * An animal with variants has one DNA syringe per variant. A horse has one per coat: one per
     * coat and marking would flood the tab.
     */
    private static void addSyringes(
            HolderLookup.Provider registries, CreativeModeTab.Output output) {
        output.accept(ItemInit.SYRINGE.get());
        for (var donor : registries.getOrThrow(TagInit.EMBRYO_ENTITY)) {
            output.accept(createEmbryoSyringe(donor.value()));
        }
        for (EntityType<?> type : EntityInit.dinosaurTypes()) {
            output.accept(SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(type)));
        }
        for (Identifier entry : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(entry);
            if (!hasDnaItem(type)) {
                continue;
            }
            List<String> variants = AnimalVariants.all(type, registries);
            if (type == EntityTypes.HORSE) {
                variants = variants.stream().map(AnimalVariants::coatKey).distinct().toList();
            }
            double dnaPercentage = type == EntityTypes.CAT ? 0.5 : 1.0;
            for (String variant : variants) {
                output.accept(createSyringe(entry, variant, dnaPercentage));
            }
            if (variants.isEmpty()) {
                output.accept(createSyringe(entry, null, 0.5));
            }
        }
    }

    /**
     * Returns true for an entity that has DNA items in the tabs: a dinosaur of the mod, or an
     * entity that gives DNA in the game, which is one with a row in the gene table. The trader
     * llama has none, also when a data pack gives it a row: its samples are llama samples.
     */
    private static boolean hasDnaItem(EntityType<?> type) {
        return type != EntityTypes.TRADER_LLAMA
                && (DefaultBase.isDinosaur(type) || GeneTable.current().of(type) != null);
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

    private static ItemStack creativeEgg(EntityType<?> type, GenderChoice choice) {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(type).withGenderChoice(choice, true).saveTo(stack);
        return unprinted(stack);
    }

    /**
     * Marks an egg of the tab as one that no printer made, and returns the same stack: luck never
     * kills it, and its shell has no QR code.
     */
    private static ItemStack unprinted(ItemStack egg) {
        egg.set(DataComponentInit.SURE_HATCH.get(), true);
        egg.set(DataComponentInit.PLAIN_SHELL.get(), true);
        return egg;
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

        dnaData.setBaseDino(dinosaur);
        dnaData.setGeneValue(GeneInit.GENDER.get(), gender);
        dnaData.setBasePercentage(basePercentage);
        dnaData.saveTo(incubatedEgg);
        dnaData.saveTo(unincubatedEgg);
        return List.of(incubatedEgg, unincubatedEgg);
    }

    public static void loadClass() {
        CREATIVE_MODE_TABS.register();
    }
}
