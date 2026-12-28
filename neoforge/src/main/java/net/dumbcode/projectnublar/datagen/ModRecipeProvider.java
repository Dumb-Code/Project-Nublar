package net.dumbcode.projectnublar.datagen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;

import java.util.concurrent.CompletableFuture;

/** The mod's crafting and cooking recipes and their recipe book unlocks. */
public class ModRecipeProvider extends RecipeProvider {
    // Vanilla's numbers for beef.
    private static final float MEAT_EXPERIENCE = 0.35F;
    private static final int SMELTING_TICKS = 200;
    private static final int SMOKING_TICKS = 100;
    private static final int CAMPFIRE_TICKS = 600;

    protected ModRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    protected void buildRecipes() {
        this.shaped(RecipeCategory.MISC, ItemInit.FOSSIL_POUCH.get())
                .pattern(" X ")
                .pattern("HJH")
                .pattern("HHH")
                .define('X', Items.STRING)
                .define('H', Items.LEATHER)
                .define('J', Items.CHEST)
                .unlockedBy("has_leather", this.has(Items.LEATHER))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.SYRINGE.get())
                .pattern("I")
                .pattern("L")
                .pattern("N")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.addMachineUpgrades();
        this.addPowerBlocks();
        this.addProcessorItems();
        this.addSequencerRows();
        this.addMeats();
        this.addEggPrinterRows();
        this.addIncubatorParts();
        this.addIncubatorUpgrades();
        this.addVehicleParts();
        this.addTruckParts();
    }

    /** Cooks each raw meat as vanilla cooks beef: in a furnace, in a smoker and on a campfire. */
    private void addMeats() {
        for (ItemInit.Meat meat : ItemInit.MEATS) {
            Item raw = meat.raw().get();
            Item cooked = meat.cooked().get();
            Ingredient ingredient = Ingredient.of(raw);
            String cookedId = meat.cooked().getId().toString();
            SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD,
                            CookingBookCategory.FOOD, cooked, MEAT_EXPERIENCE, SMELTING_TICKS)
                    .unlockedBy(getHasName(raw), this.has(raw))
                    .save(this.output);
            SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked,
                            MEAT_EXPERIENCE, SMOKING_TICKS)
                    .unlockedBy(getHasName(raw), this.has(raw))
                    .save(this.output, cookedId + "_from_smoking");
            SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked,
                            MEAT_EXPERIENCE, CAMPFIRE_TICKS)
                    .unlockedBy(getHasName(raw), this.has(raw))
                    .save(this.output, cookedId + "_from_campfire_cooking");
        }
    }

    private void addMachineUpgrades() {
        this.shaped(RecipeCategory.MISC, ItemInit.IRON_TANK_UPGRADE.get())
                .pattern("ILI")
                .pattern("LBL")
                .pattern("ILI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('B', Items.BUCKET)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.GOLD_TANK_UPGRADE.get())
                .pattern("OLO")
                .pattern("LBL")
                .pattern("OLO")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('B', Items.BUCKET)
                .unlockedBy("has_gold_ingot", this.has(Tags.Items.INGOTS_GOLD))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.DIAMOND_TANK_UPGRADE.get())
                .pattern("ODO")
                .pattern("LBL")
                .pattern("ODO")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('D', Tags.Items.GEMS_DIAMOND)
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('B', Items.BUCKET)
                .unlockedBy("has_diamond", this.has(Tags.Items.GEMS_DIAMOND))
                .save(this.output);

        this.shapeless(RecipeCategory.MISC, ItemInit.NETHERITE_TANK_UPGRADE.get())
                .requires(ItemInit.DIAMOND_TANK_UPGRADE.get())
                .requires(Tags.Items.INGOTS_NETHERITE)
                .unlockedBy("has_diamond_tank_upgrade", this.has(ItemInit.DIAMOND_TANK_UPGRADE.get()))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.IRON_COMPUTER_CHIP.get())
                .pattern("RIR")
                .pattern("ICI")
                .pattern("RIR")
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.GOLD_COMPUTER_CHIP.get())
                .pattern("ROR")
                .pattern("OCO")
                .pattern("ROR")
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_gold_ingot", this.has(Tags.Items.INGOTS_GOLD))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.DIAMOND_COMPUTER_CHIP.get())
                .pattern("RDR")
                .pattern("OCO")
                .pattern("RDR")
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('D', Tags.Items.GEMS_DIAMOND)
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_diamond", this.has(Tags.Items.GEMS_DIAMOND))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.LEVELING_SENSOR.get())
                .pattern(" A ")
                .pattern("CRC")
                .pattern(" O ")
                .define('A', Tags.Items.GEMS_QUARTZ)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('O', Tags.Items.INGOTS_GOLD)
                .unlockedBy("has_quartz", this.has(Tags.Items.GEMS_QUARTZ))
                .save(this.output);
    }

    private void addPowerBlocks() {
        this.shaped(RecipeCategory.MISC, BlockInit.BASIC_GENERATOR.get())
                .pattern("III")
                .pattern("CFC")
                .pattern("IRI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('F', Items.FURNACE)
                .unlockedBy("has_furnace", this.has(Items.FURNACE))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, BlockInit.ADVANCED_GENERATOR.get())
                .pattern("OOO")
                .pattern("BXB")
                .pattern("III")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('B', BlockInit.BASIC_GENERATOR.get())
                .define('X', Tags.Items.STORAGE_BLOCKS_REDSTONE)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_basic_generator", this.has(BlockInit.BASIC_GENERATOR.get()))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, BlockInit.POWER_CONDUIT.get(), 16)
                .pattern("CCC")
                .pattern("RRR")
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_copper_ingot", this.has(Tags.Items.INGOTS_COPPER))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, BlockInit.GOLD_POWER_CONDUIT.get(), 8)
                .pattern("CCC")
                .pattern("CGC")
                .pattern("CCC")
                .define('C', BlockInit.POWER_CONDUIT.get())
                .define('G', Tags.Items.INGOTS_GOLD)
                .unlockedBy("has_power_cable", this.has(BlockInit.POWER_CONDUIT.get()))
                .save(this.output);
    }

    private void addProcessorItems() {
        var parts = BlockInit.PROCESSOR_MACHINE.partItems();
        this.shaped(RecipeCategory.MISC, parts.get(ProcessorMachine.BASE).get())
                .pattern("IBI")
                .pattern("UUU")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .define('U', Items.QUARTZ_SLAB)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, parts.get(ProcessorMachine.BODY).get())
                .pattern(" O ")
                .pattern("IGI")
                .pattern("IRI")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('G', Items.GRINDSTONE)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, parts.get(ProcessorMachine.LID).get())
                .pattern(" I ")
                .pattern("III")
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, parts.get(ProcessorMachine.TANKS).get())
                .pattern("LIL")
                .pattern("L L")
                .pattern("LIL")
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.IRON_FILTER.get())
                .pattern(" I ")
                .pattern("IXI")
                .pattern(" I ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('X', Items.IRON_BARS)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.GOLD_FILTER.get())
                .pattern(" O ")
                .pattern("OXO")
                .pattern(" O ")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('X', Items.IRON_BARS)
                .unlockedBy("has_gold_ingot", this.has(Tags.Items.INGOTS_GOLD))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.DIAMOND_FILTER.get())
                .pattern(" D ")
                .pattern("OXO")
                .pattern(" D ")
                .define('D', Tags.Items.GEMS_DIAMOND)
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('X', Items.IRON_BARS)
                .unlockedBy("has_diamond", this.has(Tags.Items.GEMS_DIAMOND))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.TEST_TUBE_ITEM.get(), 3)
                .pattern("L")
                .pattern("L")
                .pattern("L")
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .unlockedBy("has_glass", this.has(Tags.Items.GLASS_BLOCKS_COLORLESS))
                .save(this.output);
    }

    private void addSequencerRows() {
        MachineRegistration<?> sequencer = BlockInit.SEQUENCER;
        this.shaped(RecipeCategory.MISC, sequencer.partItems().get(SequencerMachine.BASE).get())
                .pattern("IRI")
                .pattern("CCC")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, sequencer.partItems().get(SequencerMachine.DOOR).get())
                .pattern("ITI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('T', Items.IRON_TRAPDOOR)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, sequencer.partItems().get(SequencerMachine.COMPUTER).get())
                .pattern(" O ")
                .pattern("RER")
                .pattern("III")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('E', Items.REPEATER)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, sequencer.partItems().get(SequencerMachine.MONITOR).get())
                .pattern("CCC")
                .pattern("CQC")
                .pattern("IRI")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('Q', Tags.Items.GLASS_PANES_COLORLESS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.HARD_DRIVE.get())
                .pattern("III")
                .pattern("RCR")
                .pattern("III")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.SSD.get())
                .pattern("ORO")
                .pattern("RAR")
                .pattern("ORO")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('A', Tags.Items.GEMS_QUARTZ)
                .unlockedBy("has_quartz", this.has(Tags.Items.GEMS_QUARTZ))
                .save(this.output);
    }

    private void addEggPrinterRows() {
        var parts = BlockInit.EGG_PRINTER.partItems();
        this.shaped(RecipeCategory.MISC, parts.get(EggPrinterMachine.BASE).get())
                .pattern("IXI")
                .pattern("UUU")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('X', Items.DROPPER)
                .define('U', Items.QUARTZ_SLAB)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, parts.get(EggPrinterMachine.NEEDLE).get())
                .pattern("O")
                .pattern("R")
                .pattern("I")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, parts.get(EggPrinterMachine.PLATFORM).get())
                .pattern("UUU")
                .pattern("IPI")
                .define('U', Items.QUARTZ_SLAB)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', Items.PISTON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, parts.get(EggPrinterMachine.BODY).get())
                .pattern("QQQ")
                .pattern("U U")
                .pattern("IRI")
                .define('Q', Tags.Items.GLASS_PANES_COLORLESS)
                .define('U', Items.QUARTZ_SLAB)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        var crackedEgg = ItemInit.CRACKED_ARTIFICIAL_EGG.get();
        this.shapeless(RecipeCategory.MISC, Items.BONE_MEAL, 3)
                .requires(crackedEgg)
                .unlockedBy("has_cracked_artificial_egg", this.has(crackedEgg))
                .save(this.output, ResourceKey.create(Registries.RECIPE,
                        Constants.modLoc("bone_meal_from_cracked_artificial_egg")));
    }

    private void addIncubatorParts() {
        this.shaped(RecipeCategory.MISC, incubatorPart("incubator_base"))
                .pattern("IFI")
                .pattern("UUU")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('F', Items.FURNACE)
                .define('U', Items.QUARTZ_SLAB)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, incubatorPart("incubator_nest"))
                .pattern("I I")
                .pattern("INI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, incubatorPart("incubator_lid"))
                .pattern("LAL")
                .pattern("I I")
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('A', TagInit.LIGHT_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, incubatorPart("incubator_arm_base"))
                .pattern(" C ")
                .pattern("IRI")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, incubatorPart("incubator_arm"))
                .pattern("I I")
                .pattern(" I ")
                .pattern("ROR")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('O', Tags.Items.INGOTS_GOLD)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);
    }

    private static Item incubatorPart(String id) {
        return BuiltInRegistries.ITEM.getValueOrThrow(
                ResourceKey.create(Registries.ITEM, Constants.modLoc(id)));
    }

    private void addIncubatorUpgrades() {
        this.shaped(RecipeCategory.MISC, ItemInit.WARM_BULB.get())
                .pattern(" L ")
                .pattern("IRI")
                .pattern(" I ")
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.WARMER_BULB.get())
                .pattern(" L ")
                .pattern("ORO")
                .pattern(" I ")
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.HOT_BULB.get())
                .pattern(" L ")
                .pattern("BRB")
                .pattern(" O ")
                .define('L', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('B', Items.BLAZE_POWDER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('O', Tags.Items.INGOTS_GOLD)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.SMALL_CONTAINER_UPGRADE.get())
                .pattern("IWI")
                .pattern("WXW")
                .pattern("IWI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('W', ItemTags.WOOL)
                .define('X', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, ItemInit.LARGE_CONTAINER_UPGRADE.get())
                .pattern("OWO")
                .pattern("WXW")
                .pattern("OWO")
                .define('O', Tags.Items.INGOTS_GOLD)
                .define('W', ItemTags.WOOL)
                .define('X', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);
    }

    /** The Wrench, the wheels and seats of every vehicle, and the Jeep's body and door. */
    private void addVehicleParts() {
        this.shaped(RecipeCategory.MISC, VehicleInit.WRENCH.get())
                .pattern(" I ")
                .pattern(" CI")
                .pattern("I  ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        // One craft gives the four wheels of a Jeep.
        this.shapeless(RecipeCategory.MISC, VehicleInit.WHEEL.get(), 4)
                .requires(Items.SLIME_BLOCK)
                .requires(Tags.Items.INGOTS_IRON)
                .unlockedBy("has_slime_block", this.has(Items.SLIME_BLOCK))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, VehicleInit.SEATS.get())
                .pattern("H H")
                .pattern("HHH")
                .define('H', Items.LEATHER)
                .unlockedBy("has_leather", this.has(Items.LEATHER))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, VehicleInit.JEEP_BODY.get())
                .pattern("IQI")
                .pattern("ITI")
                .pattern("I I")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('Q', Tags.Items.GLASS_PANES_COLORLESS)
                .define('T', Items.IRON_TRAPDOOR)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        // One craft gives one door, so a Jeep needs two of them. The grid is a start value.
        this.shaped(RecipeCategory.MISC, VehicleInit.JEEP_DOOR.get())
                .pattern("II")
                .pattern("IQ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('Q', Tags.Items.GLASS_PANES_COLORLESS)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);
    }

    /** The truck's chassis, cab, door and deck. The grids are start values (D1154). */
    private void addTruckParts() {
        this.shaped(RecipeCategory.MISC, VehicleInit.TRUCK_CHASSIS.get())
                .pattern("IBI")
                .pattern("TBT")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Tags.Items.STORAGE_BLOCKS_IRON)
                .define('T', Items.IRON_TRAPDOOR)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, VehicleInit.TRUCK_CAB.get())
                .pattern("III")
                .pattern("IQI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('Q', Tags.Items.GLASS_PANES_COLORLESS)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, VehicleInit.TRUCK_DOOR.get())
                .pattern("III")
                .pattern("IQ ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('Q', Tags.Items.GLASS_PANES_COLORLESS)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);

        this.shaped(RecipeCategory.MISC, VehicleInit.TRUCK_DECK.get())
                .pattern("III")
                .pattern(" J ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('J', Items.CHEST)
                .unlockedBy("has_iron_ingot", this.has(Tags.Items.INGOTS_IRON))
                .save(this.output);
    }

    /** The data provider that runs {@link ModRecipeProvider} once the registries are ready. */
    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
            super(output, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new ModRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Project Nublar recipes";
        }
    }
}
