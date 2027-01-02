package net.dumbcode.projectnublar.datagen;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.google.common.collect.ImmutableMap;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.machine.StatusDisplay;
import net.dumbcode.projectnublar.client.screen.GeneratorScreen;
import net.dumbcode.projectnublar.client.screen.AdvancedGeneratorScreen;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.SpeciesNameTranslations;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecord;
import net.dumbcode.projectnublar.entity.dinosaur.RungChange;
import net.dumbcode.projectnublar.entity.dinosaur.TuningLine;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.item.DebugStick;
import net.dumbcode.projectnublar.item.DinosaurSpawnEggItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.command.DebugPoseCommand;
import net.dumbcode.projectnublar.machine.command.DebugRouteCommand;
import net.dumbcode.projectnublar.machine.command.DebugSpawnCommand;
import net.dumbcode.projectnublar.machine.command.DebugWatchCommand;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.machine.command.PresetCommand;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.SequencerSounds;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.LanguageProvider;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The English names ({@code en_us.json}) of the mod's entities, blocks, items and screen texts. */
public class ModLangProvider extends LanguageProvider {
    protected static final Map<String, String> REPLACE_LIST = ImmutableMap.of(
            "tnt", "TNT",
            "ssd", "SSD",
            "sus", ""
    );

    /**
     * The full species name of each dinosaur, by entity id path. Each name key holds the genus,
     * the first word, and its twin key holds the full name; the client option picks one
     * ({@link SpeciesNameTranslations}).
     */
    private static final Map<String, String> FULL_SPECIES_NAMES = Map.of(
            "tyrannosaurus_rex", "Tyrannosaurus Rex",
            "brachiosaurus", "Brachiosaurus Altithorax",
            "dilophosaurus", "Dilophosaurus Wetherilli",
            "gallimimus", "Gallimimus Bullatus",
            "parasaurolophus", "Parasaurolophus Walkeri",
            "triceratops", "Triceratops Horridus",
            "velociraptor", "Velociraptor Mongoliensis");

    /** The words of a config key that a player sees in another form. */
    private static final Map<String, String> CONFIG_WORDS = Map.ofEntries(
            Map.entry("ai", "AI"),
            Map.entry("behaviour", "behavior"),
            Map.entry("conduit", "cable"),
            Map.entry("dna", "DNA"),
            Map.entry("fe", "FE"),
            Map.entry("fov", "FOV"),
            Map.entry("mb", "mB"),
            Map.entry("my", "(million years)"),
            Map.entry("recentre", "recenter"),
            Map.entry("ssd", "SSD"),
            Map.entry("tyre", "tire"),
            Map.entry("x", "X"),
            Map.entry("xp", "XP"),
            Map.entry("y", "Y"));

    public ModLangProvider(PackOutput gen) {
        super(gen, Constants.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
//        ItemInit.ITEMS.getEntries().forEach(this::itemLang);
        EntityInit.ENTITIES.forEach(this::entityLang);
        BlockInit.BLOCKS.forEach(this::blockLang);
        add("itemGroup." + Constants.MODID +".fossil_items", "Project Nublar: Fossil Items");
        add("itemGroup." + Constants.MODID +".fossil_ores", "Project Nublar: Fossil Ores");
        add("itemGroup." + Constants.MODID +".machines", "Project Nublar: Machines");
        add("itemGroup." + Constants.MODID +".misc", "Project Nublar: Misc");
        add("itemGroup." + Constants.MODID +".dna", "Project Nublar: DNA");
        add("itemGroup." + Constants.MODID +".egg", "Project Nublar: Eggs");
        add("itemGroup." + Constants.MODID +".syringe", "Project Nublar: Syringes");
        add("item." + Constants.MODID + ".fossil", "%1$s %2$s %3$s Fossil");
        add("item.projectnublar.fossil_plain", "Fossil");
        add("item.projectnublar.fresh_bone", "Fresh %1$s %2$s");
        add("item.projectnublar.fresh_bone_plain", "Fresh Bone");
        add("tooltip.projectnublar.dna_yield", "DNA yield: %s%%");
        add("item." + Constants.MODID + ".incubated_egg", "%1$s Egg");
        add("item.projectnublar.egg.bare", "Egg");
        add("message.projectnublar.egg.no_room", "The egg has no room to hatch");
        add("tooltip.projectnublar.egg.incubation_failure", "Incubation failure: %s%%");
        add("tooltip.projectnublar.egg.hatch_chance", "Hatch chance: %s%%");
        add("tooltip.projectnublar.egg.sure_hatch", "Sure to hatch");
        add("tooltip.projectnublar.egg.may_be_random", "%s (may be random)");
        add("tooltip.projectnublar.egg.donor", "Donor: %1$s (%2$s%%)");
        add("tooltip.projectnublar.egg.edit", "%1$s: %2$s%%");
        add("tooltip.projectnublar.egg.colour", "%1$s: #%2$s");
        add("tooltip.projectnublar.egg.progress", "Incubation progress: %s%%");
        add("tooltip.projectnublar.egg.time_left", "Time left: %s");
        add(ModAdvancements.RAISED_TITLE_KEY, "%s, raised to adult");
        add(ModAdvancements.RAISED_DESCRIPTION_KEY, "Raise a %s from an egg that you placed");
        add("tooltip.projectnublar.egg.dna_prompt", "Press shift for DNA breakdown");
        add("quality." + Constants.MODID + ".fragmented", "Fragmented");
        add("quality." + Constants.MODID + ".poor", "Poor");
        add("quality." + Constants.MODID + ".common", "Common");
        add("quality." + Constants.MODID + ".pristine", "Pristine");
        for (FossilPiece piece : FossilPiece.values()) {
            add("piece." + Constants.MODID + "." + piece.getSerializedName(), checkReplace(piece));
        }
        add("item.projectnublar.fossil_ore", "%1$s %2$s %3$s Fossil Ore");
        for (BiomeGroup group : BiomeGroup.values()) {
            String name = group.getSerializedName();
            add("biome_group." + Constants.MODID + "." + name, StringUtils.capitalize(name));
        }
        add("projectnublar.fences.length.notenough",
                "Not enough cable. Need a total of %s cable. (You have %s)");
        add("attributes.projectnublar.dinosaur_hunger", "Hunger");
        add("attributes.projectnublar.dinosaur_social", "Social");
        add("attributes.projectnublar.dinosaur_thirst", "Thirst");
        add("attributes.projectnublar.dinosaur_stamina", "Stamina");
        add("attributes.projectnublar.dinosaur_aggression", "Aggression");
        add("attributes.projectnublar.dinosaur_intelligence", "Intelligence");
        add("attributes.projectnublar.dinosaur_fertility", "Fertility");
        add("attributes.projectnublar.dinosaur_vision", "Vision");
        add("attributes.projectnublar.dinosaur_immunity", "Immunity");
        add("item.projectnublar.dev_computer_chip", "Dev Computer Chip");
        add("item.projectnublar.dev_bulb", "Dev Bulb");
        add("item.projectnublar.dev_filter", "Dev Filter");
        add("item.projectnublar.dev_ssd", "Dev SSD");
        add("tooltip.projectnublar.egg.more", "and %s more…");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.percent", " · %s%%");
        add(AdvancedGeneratorDisplay.OVERLOAD_TRIP_KEY, "Overload: trips in %s s");
        add(AdvancedGeneratorDisplay.TRIP_KEY, "Trip: %s s");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.OVERLOAD_ID), "Generator overload warning");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.TRIP_ID), "Breaker trips");
        for (PigmentCondition condition : PigmentCondition.values()) {
            if (condition != PigmentCondition.NORMAL) {
                String name = condition.getSerializedName();
                add("pigment_condition." + Constants.MODID + "." + name, StringUtils.capitalize(name));
            }
        }
        add("tooltip.projectnublar.group_and_biome", "%1$s: %2$s");
        addConfigNames();
        add(ItemInit.FOSSIL_POUCH.get(), "Fossil Pouch");
        add(ItemInit.AMBER_ITEM.get(), "Amber");
        add("tooltip.projectnublar.unknown_species", "Unknown species");
        for (var entity : EntityInit.ENTITIES) {
            for (FossilBase base : FossilBase.values()) {
                FossilBlock ore = FossilBlocks.fossil(entity.getId(), base);
                if (ore != null) {
                    String prefix = base == FossilBase.STONE ? ""
                            : StringUtils.capitalize(base.getName()) + " ";
                    addSpeciesName(ore.getDescriptionId(), fullSpeciesName(entity.getId()),
                            name -> prefix + name + " Fossil Ore");
                }
            }
        }
        for (ItemInit.Meat meat : ItemInit.MEATS) {
            String species = fullSpeciesName(meat.species());
            addSpeciesName(meat.raw().get().getDescriptionId(), species,
                    name -> "Raw " + name + " Meat");
            addSpeciesName(meat.cooked().get().getDescriptionId(), species,
                    name -> "Cooked " + name + " Meat");
        }
        add("dna_percentage." + Constants.MODID, "DNA Percentage: %1$s");
        add("tooltip.projectnublar.dna_percent", "%s%% DNA");
        add("tooltip.projectnublar.dna.all_variants", "Every variant");
        add("dna_state.projectnublar.unidentified", "Unidentified");
        add("dna_state.projectnublar.full", "Full");
        add("item.projectnublar.test_tube_unidentified", "Unidentified DNA");
        var processor = BlockInit.PROCESSOR_MACHINE;
        addItem(processor.partItems().get(ProcessorMachine.BASE), "Fossil Processor Base");
        addItem(processor.partItems().get(ProcessorMachine.BODY), "Fossil Processor Body");
        addItem(processor.partItems().get(ProcessorMachine.LID), "Fossil Processor Lid");
        addItem(processor.partItems().get(ProcessorMachine.TANKS), "Fossil Processor Tanks");
        addItem(processor.assembledItem(), "Fossil Processor (Assembled)");
        addItem(processor.maxUpgradedItem(), "Fossil Processor (Max Upgraded)");
        add("task.projectnublar.processor.extract", "Extracting DNA");
        var printer = BlockInit.EGG_PRINTER;
        addItem(printer.partItems().get(EggPrinterMachine.BASE), "Egg Printer Base");
        addItem(printer.partItems().get(EggPrinterMachine.NEEDLE), "Egg Printer Needle");
        addItem(printer.partItems().get(EggPrinterMachine.PLATFORM), "Egg Printer Platform");
        addItem(printer.partItems().get(EggPrinterMachine.BODY), "Egg Printer Body");
        addItem(printer.assembledItem(), "Egg Printer (Assembled)");
        addItem(printer.maxUpgradedItem(), "Egg Printer (Max Upgraded)");
        add("task.projectnublar.egg_printer.print", "Print egg");
        var incubator = BlockInit.INCUBATOR;
        addItem(incubator.partItems().get(IncubatorMachine.BASE), "Incubator Base");
        addItem(incubator.partItems().get(IncubatorMachine.NEST), "Incubator Nest");
        addItem(incubator.partItems().get(IncubatorMachine.LID), "Incubator Lid");
        addItem(incubator.partItems().get(IncubatorMachine.ARM_BASE), "Incubator Arm Base");
        addItem(incubator.partItems().get(IncubatorMachine.ARM), "Incubator Arm");
        addItem(incubator.assembledItem(), "Incubator (Assembled)");
        addItem(incubator.maxUpgradedItem(), "Incubator (Max Upgraded)");
        addItem(ItemInit.SMALL_CONTAINER_UPGRADE, "Small Container");
        addItem(ItemInit.LARGE_CONTAINER_UPGRADE, "Large Container");
        addItem(ItemInit.ADVANCED_GENERATOR_CHASSIS, "Advanced Generator Chassis");
        addItem(ItemInit.ADVANCED_GENERATOR_HOUSING, "Advanced Generator Housing");
        addItem(ItemInit.ADVANCED_GENERATOR_POWER_RACK, "Advanced Generator Power Rack");
        addItem(ItemInit.ADVANCED_GENERATOR_BREAKER_UNIT, "Advanced Generator Breaker Unit");
        addItem(ItemInit.ADVANCED_GENERATOR_CONTROL_CONSOLE, "Advanced Generator Control Console");
        add("tooltip.projectnublar.warm_bulb",
                "Incubator bulb: eggs are ready in 25 minutes. Light 11");
        add("tooltip.projectnublar.warmer_bulb",
                "Incubator bulb: eggs are ready in 20 minutes. Light 13");
        add("tooltip.projectnublar.hot_bulb",
                "Incubator bulb: eggs are ready in 15 minutes. Light 15");
        add("tooltip.projectnublar.small_container_upgrade",
                "Incubator container: holds 150 plant matter");
        add("tooltip.projectnublar.large_container_upgrade",
                "Incubator container: holds 200 plant matter");
        for (int egg = 1; egg <= 9; egg++) {
            add("task.projectnublar.incubator.egg_" + egg, "Egg " + egg);
        }
        add("gui.projectnublar.incubator.chip.empty", "Empty bed");
        add("gui.projectnublar.incubator.chip.add_egg", "Add an egg");
        add("gui.projectnublar.incubator.chip.incubating", "Incubating");
        add("gui.projectnublar.incubator.chip.done", "Egg ready");
        add("gui.projectnublar.incubator.chip.egg_died", "Egg died");
        add("gui.projectnublar.incubator.chip.place_egg", "Place egg");
        add("gui.projectnublar.incubator.chip.bed_full", "Bed full");
        add("gui.projectnublar.incubator.chip.no_room", "No room here");
        add("gui.projectnublar.incubator.chip.already_incubated", "Already incubated");
        add("gui.projectnublar.incubator.chip.dead_egg", "Dead egg");
        add("gui.projectnublar.incubator.chip.unknown_egg", "Unknown egg");
        add("gui.projectnublar.incubator.message.plant_matter", "+%s plant matter");
        add("gui.projectnublar.incubator.message.egg_ready", "Egg ready");
        add("gui.projectnublar.incubator.tooltip.bulb.empty",
                "Bulb: a bulb makes the eggs ready sooner");
        add("gui.projectnublar.incubator.tooltip.bulb.installed", "Incubation time: %s min");
        add("gui.projectnublar.incubator.tooltip.container.empty",
                "Container: a container holds more plant matter");
        add("gui.projectnublar.incubator.tooltip.container.installed", "Plant matter: up to %s");
        add("gui.projectnublar.egg_printer.chip.idle", "Idle");
        add("gui.projectnublar.egg_printer.chip.add_syringe", "Add syringe");
        add("gui.projectnublar.egg_printer.chip.add_bone_meal", "Add bone meal");
        add("gui.projectnublar.egg_printer.chip.printing", "Printing");
        add("gui.projectnublar.egg_printer.chip.done", "Done");
        add("gui.projectnublar.egg_printer.chip.failed", "Print failed");
        add("gui.projectnublar.egg_printer.message.egg_ready", "Egg ready");
        add("gui.projectnublar.egg_printer.time", "%sm %ss (%s%%)");
        add("gui.projectnublar.egg_printer.tooltip.chip.empty",
                "Computer Chip: a chip makes a print faster");
        add("gui.projectnublar.egg_printer.tooltip.chip.installed", "Print time: %s min");
        add("gui.projectnublar.egg_printer.tooltip.sensor.empty",
                "Leveling Sensor: with it no print breaks");
        add("gui.projectnublar.egg_printer.tooltip.sensor.installed", "No print breaks");
        add("gui.projectnublar.processor.water", "%smB / %smB");
        add("gui.projectnublar.processor.chip.filter", "Insert a filter");
        add("gui.projectnublar.processor.chip.water", "Add water");
        add("gui.projectnublar.processor.chip.test_tube", "Insert a test tube");
        add("gui.projectnublar.processor.chip.fossil", "Insert a fossil");
        add("gui.projectnublar.processor.chip.processing", "Processing · %sm %ss");
        add("gui.projectnublar.processor.chip.done", "Done");
        add("gui.projectnublar.processor.label.filter", "Filter");
        add("gui.projectnublar.processor.label.water", "Water");
        add("gui.projectnublar.processor.label.test_tube", "Test tube");
        add("gui.projectnublar.processor.label.fossil", "Fossil");
        add("gui.projectnublar.processor.message.water", "+%s mB water");
        add("gui.projectnublar.processor.message.tube", "Tube ready: %s %s%%");
        add("gui.projectnublar.processor.message.tube_short", "Ready: %s %s%%");
        add("gui.projectnublar.processor.tooltip.tank.empty", "Tank slot\nMore water");
        add("gui.projectnublar.processor.tooltip.chip.empty", "Chip slot\nFaster runs");
        add("gui.projectnublar.processor.tooltip.tank.installed", "%1$s\n%2$s buckets of water");
        add("gui.projectnublar.processor.tooltip.chip.installed", "%1$s\n%2$s min per run");
        add("container." + Constants.MODID + ".sequencer", "Sequencer");
        add("diet.projectnublar.carnivore", "Carnivore");
        add("diet.projectnublar.herbivore", "Herbivore");
        add("diet.projectnublar.omnivore", "Omnivore");
        add("period.projectnublar.modern", "Modern");
        add("period.projectnublar.cretaceous", "Cretaceous");
        add("period.projectnublar.jurassic", "Jurassic");
        add("gui_tab." + Constants.MODID + ".sequence", "Sequence");
        add("gui_tab." + Constants.MODID + ".edit", "Edit");
        add("gui_tab." + Constants.MODID + ".synthesis", "Synthesis");
        String sequencerGui = "gui." + Constants.MODID + ".sequencer.";
        add(sequencerGui + "popup.drive", "Insert Hard Drive");
        add(sequencerGui + "popup.sample", "Insert Genetic Material");
        add(sequencerGui + "popup.leftover", "Collect Leftover Item");
        add(sequencerGui + "slot.drive", "Drive");
        add(sequencerGui + "slot.sample", "DNA in");
        add(sequencerGui + "slot.leftover", "Leftover");
        add(sequencerGui + "chip.drive", "Insert a drive");
        add(sequencerGui + "chip.sample", "Insert a sample");
        add(sequencerGui + "chip.full", "Already at 100%%");
        add(sequencerGui + "chip.leftover", "Collect leftover");
        add(sequencerGui + "chip.sequencing", "Sequencing %s%%");
        add(sequencerGui + "chip.done", "Done");
        add(sequencerGui + "chip.isolated", "%s of %s isolated");
        add(sequencerGui + "message.dna", "+%s%% %s DNA");
        add(sequencerGui + "message.isolated", "%s isolated");
        add(sequencerGui + "message.isolated_genes", "%s genes isolated");
        add(sequencerGui + "list", "Species on the drive");
        add(sequencerGui + "list.no_drive", "Insert a storage drive");
        add(sequencerGui + "list.genes", "Genes");
        add(sequencerGui + "list.animals", "Animals that the gene needs");
        add(sequencerGui + "gene.locked", "Locked");
        add(sequencerGui + "gene.isolated", "Isolated");
        add(sequencerGui + "gene.animals", "Every animal at 100%%");
        add(sequencerGui + "gene.colours", "Every color but black");
        add(sequencerGui + "gene.no_animal", "No animal gives this gene");
        add(sequencerGui + "gene.next", "Next: %s to 100%%");
        add(sequencerGui + "gene.next_colour", "Next: %s fish");
        add(sequencerGui + "gene.edit", "Edit it in the Edit tab \u2192");
        addGenes();
        add(sequencerGui + "card.none", "No dinosaur selected");
        add(sequencerGui + "card.facts", "%s · %s");
        add(sequencerGui + "card.hatched", "Hatched");
        add(sequencerGui + "card.failed", "Failed");
        add(sequencerGui + "card.variants", "Variants");
        add(sequencerGui + "helix.seconds", "%ss (%s%%)");
        add(sequencerGui + "helix.minutes", "%sm %ss (%s%%)");
        String synthesisGui = sequencerGui + "synthesis.";
        add(synthesisGui + "chip.water", "Add water");
        add(synthesisGui + "chip.sugar", "Add sugar");
        add(synthesisGui + "chip.bone_matter", "Add bone matter");
        add(synthesisGui + "chip.plant_matter", "Add plant matter");
        add(synthesisGui + "chip.embryo", "Insert a bird embryo");
        add(synthesisGui + "chip.ready", "Ready");
        add(synthesisGui + "chip.synthesizing", "Synthesizing %s%%");
        add(synthesisGui + "begin", "Begin");
        add(synthesisGui + "cancel", "Cancel");
        add(synthesisGui + "begin.off", "Begin is off: %s");
        add(synthesisGui + "tank.water", "Water");
        add(synthesisGui + "tank.sugar", "Sugar");
        add(synthesisGui + "tank.bone_matter", "Bone Matter");
        add(synthesisGui + "tank.plant_matter", "Plant Matter");
        add(synthesisGui + "amount.percent", "%s%%");
        add(synthesisGui + "amount.count", "%s/%s");
        add(synthesisGui + "upgrades", "Upgrades");
        add(synthesisGui + "time.minutes", "%sm %ss");
        add(synthesisGui + "time.seconds", "%ss");
        add(synthesisGui + "message.ready", "Embryo syringe ready");
        add(synthesisGui + "popup.water", "Insert Water");
        add(synthesisGui + "popup.sugar", "Insert Sugar");
        add(synthesisGui + "popup.bone_matter", "Insert Bone Matter");
        add(synthesisGui + "popup.plant_matter", "Insert Plant Matter");
        add(synthesisGui + "popup.embryo", "Insert Syringe");
        add(synthesisGui + "popup.result", "Collect Syringe");
        add(synthesisGui + "popup.chip", "Insert Chip");
        add(synthesisGui + "popup.tank", "Insert Tank");
        add(sequencerGui + "back.species", "Species");
        add(sequencerGui + "back.species.narration", "Back to the species list");
        add(sequencerGui + "back.genes", "Genes");
        add(sequencerGui + "back.genes.narration", "Back to the gene list");
        add("item."+Constants.MODID+".test_tube2","%s DNA");
        add("button."+Constants.MODID+".regular","Regular");
        add("button."+Constants.MODID+".isolated","Isolated");
        Stream.of(
                ItemInit.TEST_TUBE_ITEM,
                ItemInit.IRON_FILTER,
                ItemInit.IRON_COMPUTER_CHIP,
                ItemInit.IRON_TANK_UPGRADE,
                ItemInit.GOLD_FILTER,
                ItemInit.GOLD_COMPUTER_CHIP,
                ItemInit.GOLD_TANK_UPGRADE,
                ItemInit.DIAMOND_FILTER,
                ItemInit.DIAMOND_COMPUTER_CHIP,
                ItemInit.DIAMOND_TANK_UPGRADE,
                ItemInit.HARD_DRIVE,
                ItemInit.SSD,
                ItemInit.SYRINGE,
                ItemInit.LEVELING_SENSOR,
                ItemInit.CRACKED_ARTIFICIAL_EGG,
                ItemInit.UNINCUBATED_EGG,
                ItemInit.WARM_BULB,
                ItemInit.WARMER_BULB,
                ItemInit.HOT_BULB,
                ItemInit.WIRE_SPOOL
        ).forEach(this::itemLang);
        addSpawnEggs();
        addScientificNames();
        addMachineFramework();
        addPartNames();
        addDebugTools();
        addCarriedPigment();
        addSequencer();
        addBlock(PowerTestInit.CONSUMER, "Test Consumer");
        addSyringe();
        addVehicles();
        addVehicleKeys();
        addVehicleSubtitles();
        addParasaurolophusSubtitles();
    }

    /** The spawn eggs, by the name of the species and of the look where it has one. */
    private void addSpawnEggs() {
        add(DinosaurSpawnEggItem.SEXES_KEY, "Use: female. Sneak and use: male.");
        addSpawnEgg(EntityInit.TYRANNOSAURUS_REX, SkinSets.BASE, "%s Spawn Egg");
        addNamedSpawnEgg(EntityInit.VELOCIRAPTOR, SkinSets.BASE, "Velociraptor Mongoliensis");
        addNamedSpawnEgg(EntityInit.VELOCIRAPTOR, "sorna", "Velociraptor Galtuul");
        addSpawnEgg(EntityInit.DILOPHOSAURUS, SkinSets.BASE, "%s JP Spawn Egg");
        addSpawnEgg(EntityInit.DILOPHOSAURUS, "jptg", "%s JPTG Spawn Egg");
        addNamedSpawnEgg(EntityInit.TRICERATOPS, SkinSets.BASE, "Triceratops Nublar");
        addNamedSpawnEgg(EntityInit.TRICERATOPS, "sorna", "Triceratops Sorna");
        addNamedSpawnEgg(EntityInit.BRACHIOSAURUS, SkinSets.BASE, "Brachiosaurus Altithorax");
        addNamedSpawnEgg(EntityInit.BRACHIOSAURUS, "sorna", "Brachiosaurus Brancai");
        addSpawnEgg(EntityInit.GALLIMIMUS, SkinSets.BASE, "%s JP Spawn Egg");
        addSpawnEgg(EntityInit.GALLIMIMUS, "jw", "%s JW Spawn Egg");
        addNamedSpawnEgg(EntityInit.PARASAUROLOPHUS, SkinSets.BASE, "Parasaurolophus JP");
        addNamedSpawnEgg(EntityInit.PARASAUROLOPHUS, "tlw", "Parasaurolophus TLW");
        addNamedSpawnEgg(EntityInit.PARASAUROLOPHUS, "jp3", "Parasaurolophus JP3");
        addNamedSpawnEgg(EntityInit.PARASAUROLOPHUS, "jw", "Parasaurolophus JW");
    }

    /**
     * A spawn egg with one name for both choices of the client option. The horns of a Triceratops
     * and the crest of a Parasaurolophus are random, so their eggs cannot name them.
     */
    private void addNamedSpawnEgg(DeferredSupplier<? extends EntityType<?>> species,
            String lookSet, String name) {
        Item egg = ItemInit.spawnEggOf(species.get(), lookSet).orElseThrow();
        add(egg.getDescriptionId(), name + " Spawn Egg");
    }

    /**
     * The names that some looks have of their own (D1241): on the Edit tab, and of an animal with
     * the look.
     */
    private void addScientificNames() {
        add("phenotype.projectnublar.velociraptor.base", "Mongoliensis");
        add("phenotype.projectnublar.velociraptor.sorna", "Galtuul");
        add("phenotype.projectnublar.brachiosaurus.base", "Altithorax");
        add("phenotype.projectnublar.brachiosaurus.sorna", "Brancai");
        // The other base sets have the name of their set.
        add("phenotype.projectnublar.dilophosaurus.base", "JP");
        add("phenotype.projectnublar.gallimimus.base", "JP");
        add("phenotype.projectnublar.parasaurolophus.base", "JP");
        add("phenotype.projectnublar.triceratops.base", "Nublar");
        addSpeciesName(EntityInit.VELOCIRAPTOR.get().getDescriptionId() + ".sorna",
                "Velociraptor Galtuul", UnaryOperator.identity());
        addSpeciesName(EntityInit.BRACHIOSAURUS.get().getDescriptionId() + ".sorna",
                "Brachiosaurus Brancai", UnaryOperator.identity());
        addSpeciesName(EntityInit.TRICERATOPS.get().getDescriptionId() + ".prorsus",
                "Triceratops Prorsus", UnaryOperator.identity());
        addSpeciesName(EntityInit.PARASAUROLOPHUS.get().getDescriptionId() + ".tubicen",
                "Parasaurolophus Tubicen", UnaryOperator.identity());
        addSpeciesName(EntityInit.PARASAUROLOPHUS.get().getDescriptionId() + ".cyrtocristatus",
                "Parasaurolophus Cyrtocristatus", UnaryOperator.identity());
    }

    private void addSpawnEgg(DeferredSupplier<? extends EntityType<?>> species, String lookSet,
            String text) {
        Item egg = ItemInit.spawnEggOf(species.get(), lookSet).orElseThrow();
        addSpeciesName(egg.getDescriptionId(), fullSpeciesName(species.getId()),
                name -> text.formatted(name));
    }

    /**
     * The vehicles, their items and tab, the messages of building and boarding, and the death
     * messages of a vehicle's hit.
     */
    private void addVehicles() {
        add("itemGroup.projectnublar.vehicles", "Project Nublar: Vehicles");
        addEntityType(VehicleInit.JEEP, "Jeep");
        addEntityType(VehicleInit.TRUCK, "FMTV Truck");
        addEntityType(VehicleInit.SECTION, "Vehicle");
        addItem(VehicleInit.JEEP_ROLL_BAR, "Jeep (Roll Bar)");
        addItem(VehicleInit.JEEP_SOFT_TOP, "Jeep (Soft Top)");
        addItem(VehicleInit.JEEP_OPEN, "Jeep (Open)");
        addItem(VehicleInit.FMTV_TRUCK, "FMTV Truck");
        addItem(VehicleInit.WHEEL, "Vehicle Wheel");
        addItem(VehicleInit.SEATS, "Vehicle Seats");
        addItem(VehicleInit.JEEP_BODY, "Jeep Body");
        addItem(VehicleInit.JEEP_DOOR, "Jeep Door");
        addItem(VehicleInit.TRUCK_CHASSIS, "FMTV Truck Chassis");
        addItem(VehicleInit.TRUCK_CAB, "FMTV Truck Cab");
        addItem(VehicleInit.TRUCK_DOOR, "FMTV Truck Door");
        addItem(VehicleInit.TRUCK_DECK, "FMTV Truck Deck");
        addItem(VehicleInit.WRENCH, "Wrench");

        add("message.projectnublar.vehicle.no_room", "Not enough room for the vehicle");
        add("message.projectnublar.vehicle.part_first", "Add the %s first");
        add("message.projectnublar.vehicle.no_place", "There is no free place for this part");
        add("message.projectnublar.vehicle.wrong_door", "This door does not fit");
        add("message.projectnublar.vehicle.not_empty", "Everyone must get out first");
        add("message.projectnublar.vehicle.stalled", "Engine stalled: too deep. Use the winch.");
        add(
                "message.projectnublar.vehicle.stalled.no_winch",
                "Engine stalled: too deep. Tow it out with a Jeep.");
        add("message.projectnublar.vehicle.load_first", "Take the Jeep off first");
        String winch = "message.projectnublar.vehicle.winch.";
        add(winch + "stop_first", "Stop the Jeep first");
        add(winch + "held_by", "%s holds the hook");
        add(winch + "on_another_cable", "That vehicle is on another cable");
        add(winch + "no_reel", "The winch does not reel a vehicle in. Drive off to drag it");
        add(winch + "too_far", "Too far: %s of %s blocks");
        add(winch + "block_gone", "That block is gone");
        add(winch + "cable_ended", "The cable ended. The hook is back on the Jeep");
        add(winch + "came_loose", "The hook came loose");
        add(winch + "tied_down", "That vehicle is tied down");

        // The second name is the driver, or the vehicle when it rolls with no driver.
        String runOver = "%1$s was run over by %2$s";
        add("death.attack.projectnublar.vehicle_hit", runOver);
        // Vanilla asks for this one when the driver holds an item with a name of its own.
        add("death.attack.projectnublar.vehicle_hit.item", runOver);
        add("death.attack.projectnublar.vehicle_hit.player",
                "%1$s was run over by a vehicle while fighting %2$s");
    }

    /** The heading and the eleven keys of the vehicles in the Controls screen. */
    private void addVehicleKeys() {
        add("key.category.projectnublar.vehicles", "Project Nublar: Vehicles");
        String key = "key.projectnublar.vehicle.";
        add(key + "gas", "Gas");
        add(key + "brake", "Brake and Reverse");
        add(key + "left", "Steer Left");
        add(key + "right", "Steer Right");
        add(key + "handbrake", "Handbrake");
        add(key + "horn", "Horn");
        add(key + "seat", "Change Seat");
        add(key + "look_back", "Look Back");
        add(key + "lights", "Lights");
        add(key + "winch", "Winch");
        add(key + "roof", "Soft Top");
        // The last line of the key list of a parked vehicle, beside vanilla's own sneak key.
        add("gui.projectnublar.vehicle.get_out", "Get Out");
        // While the hook of the winch is on a block, these two stand in the place of "Winch".
        add("gui.projectnublar.vehicle.winch_pull", "Winch pull");
        add("gui.projectnublar.vehicle.winch_off", "Winch off");
        add("gui.projectnublar.vehicle.winch_tow", "Drive off to tow");
        // The messages of the dashboard; the second form is for a cable of 10 blocks and more.
        add("gui.projectnublar.vehicle.stalled", "Engine stalled");
        add("gui.projectnublar.vehicle.cable", "Winch: %s of %s blocks");
        add("gui.projectnublar.vehicle.cable_long", "Winch: %s/%s blocks");
        // The same two in a narrow window.
        add("gui.projectnublar.vehicle.stalled_short", "Stalled");
        add("gui.projectnublar.vehicle.cable_short", "%s/%s b");
        // Under the crosshair of who carries the hook of a winch; the last three start with a key.
        String hook = "gui.projectnublar.vehicle.hook.";
        add(hook + "length", "Hook: %s of %s blocks");
        add(hook + "attach", "%s attach");
        add(hook + "hook_vehicle", "%s hook this vehicle");
        add(hook + "put_back", "%s put the hook back");
    }

    private void addParasaurolophusSubtitles() {
        String subtitle = "subtitles.projectnublar.entity.parasaurolophus.";
        add(subtitle + "ambient", "Parasaurolophus breathes");
        add(subtitle + "vocals.broadcast", "Parasaurolophus calls the herd");
        add(subtitle + "hurt", "Parasaurolophus hurts");
        add(subtitle + "death", "Parasaurolophus dies");
    }

    /** One subtitle for each of the 33 vehicle sounds. */
    private void addVehicleSubtitles() {
        String subtitle = "subtitles.projectnublar.vehicle.";
        add(subtitle + "jeep_engine.idle", "Jeep idles");
        add(subtitle + "jeep_engine.driving", "Jeep drives");
        add(subtitle + "truck_engine.idle", "Truck idles");
        add(subtitle + "truck_engine.driving", "Truck drives");
        add(subtitle + "jeep_starts_and_stops.start", "Jeep starts");
        add(subtitle + "jeep_starts_and_stops.stop", "Jeep stops");
        add(subtitle + "truck_starts_and_stops.start", "Truck starts");
        add(subtitle + "truck_starts_and_stops.stop", "Truck stops");
        add(subtitle + "jeep_horn.play", "Jeep honks");
        add(subtitle + "truck_horn.play", "Truck honks");
        add(subtitle + "jeep_door.open", "Jeep door opens");
        add(subtitle + "jeep_door.close", "Jeep door closes");
        add(subtitle + "truck_door.open", "Truck door opens");
        add(subtitle + "truck_door.close", "Truck door closes");
        add(subtitle + "crash.slow_bump", "Vehicle bumps");
        add(subtitle + "crash.hard_crash", "Vehicle crashes");
        add(subtitle + "drift_on_road.drift", "Tires squeal");
        add(subtitle + "drift_and_drive_on_dirt.dirt", "Tires crunch");
        add(subtitle + "boost.play", "Vehicle boosts");
        add(subtitle + "slipstream.wind", "Wind rushes past");
        add(subtitle + "landing.play", "Vehicle lands");
        add(subtitle + "building_the_car.body", "Vehicle part fitted");
        add(subtitle + "building_the_car.wheel", "Wheel fitted");
        add(subtitle + "building_the_car.seat", "Seats fitted");
        add(subtitle + "winch.winch", "Winch pulls");
        add(subtitle + "winch.hook_loose", "Winch hook comes loose");
        add(subtitle + "drift_charge.small", "Drift charges");
        add(subtitle + "drift_charge.full", "Drift fully charged");
        // F1.15 V16a: the held horn, the three loose grounds and the deep fall.
        add(subtitle + "jeep_horn.loop", "Jeep honks");
        add(subtitle + "truck_horn.loop", "Truck honks");
        add(subtitle + "drift_and_drive_on_grass.grass", "Tires roll on grass");
        add(subtitle + "drift_and_drive_on_sand.sand", "Tires roll on sand");
        add(subtitle + "drift_and_drive_on_mud.mud", "Tires roll through mud");
        add(subtitle + "landing.heavy", "Vehicle lands hard");
    }

    private void addSyringe() {
        add("item.projectnublar.syringe.dna", "DNA Filled Syringe");
        add("tooltip.projectnublar.syringe.contains", "%s%% %s DNA");
        add("tooltip.projectnublar.tropical", "Fish colours: %s, %s");

        String parrot = "tooltip.projectnublar.syringe.parrot.minecraft.";
        addVariant(parrot + "red_blue", "Red", "Parrot");
        addVariant(parrot + "blue", "Blue", "Parrot");
        addVariant(parrot + "green", "Green", "Parrot");
        addVariant(parrot + "yellow_blue", "Yellow", "Parrot");
        addVariant(parrot + "gray", "Gray", "Parrot");

        String cat = "tooltip.projectnublar.syringe.cat.minecraft.";
        addVariant(cat + "tabby", "Tabby", "Cat");
        addVariant(cat + "black", "Black", "Cat");
        addVariant(cat + "red", "Red", "Cat");
        addVariant(cat + "siamese", "Siamese", "Cat");
        addVariant(cat + "british_shorthair", "British Shorthair", "Cat");
        addVariant(cat + "calico", "Calico", "Cat");
        addVariant(cat + "persian", "Persian", "Cat");
        addVariant(cat + "ragdoll", "Ragdoll", "Cat");
        addVariant(cat + "white", "White", "Cat");
        addVariant(cat + "jellie", "Jellie", "Cat");
        addVariant(cat + "all_black", "All Black", "Cat");
        addSyringeAnimals();
        add("item.projectnublar.syringe.embryo_of", "Embryo Syringe (%s)");
        add("item.projectnublar.syringe.embryo", "Embryo Syringe");
        add("item.projectnublar.syringe.dino_embryo", "%s Embryo Syringe");
    }

    /**
     * Names a variant with its animal, and alone for the tooltip of a tube: the tube's own name has
     * the animal (D890).
     */
    private void addVariant(String key, String look, String animal) {
        add(key, look + " " + animal);
        add(key + DNAData.SHORT_LABEL_SUFFIX, look);
    }

    /** Names each variant that {@code AnimalVariants} reads, beside the parrot's and the cat's. */
    private void addSyringeAnimals() {
        String wolf = "tooltip.projectnublar.syringe.wolf.minecraft.";
        addVariant(wolf + "pale", "Pale", "Wolf");
        addVariant(wolf + "spotted", "Spotted", "Wolf");
        addVariant(wolf + "snowy", "Snowy", "Wolf");
        addVariant(wolf + "black", "Black", "Wolf");
        addVariant(wolf + "ashen", "Ashen", "Wolf");
        addVariant(wolf + "rusty", "Rusty", "Wolf");
        addVariant(wolf + "woods", "Woods", "Wolf");
        addVariant(wolf + "chestnut", "Chestnut", "Wolf");
        addVariant(wolf + "striped", "Striped", "Wolf");

        String cow = "tooltip.projectnublar.syringe.cow.minecraft.";
        addVariant(cow + "temperate", "Temperate", "Cow");
        addVariant(cow + "warm", "Warm", "Cow");
        addVariant(cow + "cold", "Cold", "Cow");

        String pig = "tooltip.projectnublar.syringe.pig.minecraft.";
        addVariant(pig + "temperate", "Temperate", "Pig");
        addVariant(pig + "warm", "Warm", "Pig");
        addVariant(pig + "cold", "Cold", "Pig");

        String chicken = "tooltip.projectnublar.syringe.chicken.minecraft.";
        addVariant(chicken + "temperate", "Temperate", "Chicken");
        addVariant(chicken + "warm", "Warm", "Chicken");
        addVariant(chicken + "cold", "Cold", "Chicken");

        String frog = "tooltip.projectnublar.syringe.frog.minecraft.";
        addVariant(frog + "temperate", "Temperate", "Frog");
        addVariant(frog + "warm", "Warm", "Frog");
        addVariant(frog + "cold", "Cold", "Frog");

        String axolotl = "tooltip.projectnublar.syringe.axolotl.minecraft.";
        addVariant(axolotl + "lucy", "Lucy", "Axolotl");
        addVariant(axolotl + "wild", "Wild", "Axolotl");
        addVariant(axolotl + "gold", "Gold", "Axolotl");
        addVariant(axolotl + "cyan", "Cyan", "Axolotl");
        addVariant(axolotl + "blue", "Blue", "Axolotl");

        String rabbit = "tooltip.projectnublar.syringe.rabbit.minecraft.";
        addVariant(rabbit + "brown", "Brown", "Rabbit");
        addVariant(rabbit + "white", "White", "Rabbit");
        addVariant(rabbit + "black", "Black", "Rabbit");
        addVariant(rabbit + "white_splotched", "White Splotched", "Rabbit");
        addVariant(rabbit + "gold", "Gold", "Rabbit");
        addVariant(rabbit + "salt", "Salt", "Rabbit");
        addVariant(rabbit + "evil", "Evil", "Rabbit");

        String mooshroom = "tooltip.projectnublar.syringe.mooshroom.minecraft.";
        addVariant(mooshroom + "red", "Red", "Mooshroom");
        addVariant(mooshroom + "brown", "Brown", "Mooshroom");

        String sheep = "tooltip.projectnublar.syringe.sheep.minecraft.";
        addVariant(sheep + "white", "White", "Sheep");
        addVariant(sheep + "pink", "Pink", "Sheep");
        addVariant(sheep + "gray", "Gray", "Sheep");
        addVariant(sheep + "light_gray", "Light Gray", "Sheep");
        addVariant(sheep + "brown", "Brown", "Sheep");
        addVariant(sheep + "black", "Black", "Sheep");

        String horse = "tooltip.projectnublar.syringe.horse.minecraft.";
        addVariant(horse + "white", "White", "Horse");
        addVariant(horse + "creamy", "Creamy", "Horse");
        addVariant(horse + "chestnut", "Chestnut", "Horse");
        addVariant(horse + "brown", "Brown", "Horse");
        addVariant(horse + "black", "Black", "Horse");
        addVariant(horse + "gray", "Gray", "Horse");
        addVariant(horse + "dark_brown", "Dark Brown", "Horse");

        String llama = "tooltip.projectnublar.syringe.llama.minecraft.";
        addVariant(llama + "creamy", "Creamy", "Llama");
        addVariant(llama + "white", "White", "Llama");
        addVariant(llama + "brown", "Brown", "Llama");
        addVariant(llama + "gray", "Gray", "Llama");

        // The argument is the coat's own line: "Chestnut Horse", or "Chestnut" on a tube.
        String marking = "tooltip.projectnublar.syringe.horse.marking.minecraft.";
        add(marking + "white", "%s with White Markings");
        add(marking + "white_field", "%s with a White Field");
        add(marking + "white_dots", "%s with White Dots");
        add(marking + "black_dots", "%s with Black Dots");
    }

    /**
     * Names the item, except a block item that uses its block's name (the block entry covers it).
     * A block item with its own {@code item.} key is named, as a 1.20.1 {@code ItemNameBlockItem} was.
     */
    protected void itemLang(DeferredSupplier<Item> entry) {
        if (!(entry.get() instanceof BlockItem) || entry.get().getDescriptionId().startsWith("item.")) {
            addItem(entry, checkReplace(entry));
        }
    }

    protected void blockLang(DeferredSupplier<Block> entry) {
        if (entry.get() == BlockInit.EGG_PRINTER.block().get()
                || entry.get() == BlockInit.EGG_PRINTER.partBlock().get()) {
            addBlock(entry, "Egg Printer");
            return;
        }
        if (entry.get() == BlockInit.INCUBATOR.block().get()
                || entry.get() == BlockInit.INCUBATOR.partBlock().get()) {
            addBlock(entry, "Incubator");
            return;
        }
        if (entry.get() == BlockInit.PROCESSOR_MACHINE.block().get()
                || entry.get() == BlockInit.PROCESSOR_MACHINE.partBlock().get()) {
            addBlock(entry, "Fossil Processor");
            return;
        }
        if (entry.get() == BlockInit.SEQUENCER.partBlock().get()) {
            addBlock(entry, "Sequencer");
            return;
        }
        if (entry.get() == FossilBlocks.amber(FossilBase.STONE)) {
            addBlock(entry, "Amber Ore");
            return;
        }
        if (entry.get() instanceof FossilBlock) {
            // The ore names are generated with the entity translations.
            return;
        }
        addBlock(entry, checkReplace(entry));
    }

    /** Names dinosaur species, placed eggs and loose shells. */
    /**
     * Names every section and setting of the three config files for the config screen, from the
     * last part of its key: {@code hatch_seconds} is "Hatch seconds". The screen looks a name up
     * by that part alone, so equal parts share one name. The key's comment is its tooltip.
     */
    private void addConfigNames() {
        Set<String> names = new TreeSet<>();
        collectConfigNames(NublarConfig.COMMON_SPEC.getSpec(), names);
        collectConfigNames(NublarConfig.SERVER_SPEC.getSpec(), names);
        collectConfigNames(NublarConfig.CLIENT_SPEC.getSpec(), names);
        names.forEach(name -> add(Constants.MODID + ".configuration." + name, configName(name)));
    }

    private static void collectConfigNames(UnmodifiableConfig section, Set<String> names) {
        section.valueMap().forEach((name, entry) -> {
            names.add(name);
            if (entry instanceof UnmodifiableConfig subsection) {
                collectConfigNames(subsection, names);
            }
        });
    }

    private static String configName(String name) {
        return StringUtils.capitalize(Arrays.stream(name.split("_"))
                .map(word -> CONFIG_WORDS.getOrDefault(word, word))
                .collect(Collectors.joining(" ")));
    }

    protected void entityLang(DeferredSupplier<EntityType<?>> entry) {
        if (entry.getId().equals(EntityInit.PLACED_EGG.getId())) {
            addEntityType(entry, "Egg");
            return;
        }
        if (entry.getId().equals(EntityInit.EGG_SHELL.getId())) {
            addEntityType(entry, "Egg Shell");
            return;
        }
        if (entry.getId().equals(EntityInit.DINOSAUR_PART.getId())) {
            addEntityType(entry, "Dinosaur");
            return;
        }
        String fullName = FULL_SPECIES_NAMES.get(entry.getId().getPath());
        if (fullName == null) {
            addEntityType(entry, checkReplace(entry));
        } else {
            addSpeciesName(entry.get().getDescriptionId(), fullName, UnaryOperator.identity());
        }
    }

    /**
     * Adds a text that holds a species name: with the genus under {@code key}, and with the full
     * name under its twin key.
     */
    private void addSpeciesName(String key, String fullName, UnaryOperator<String> text) {
        int space = fullName.indexOf(' ');
        String genus = space < 0 ? fullName : fullName.substring(0, space);
        add(key, text.apply(genus));
        add(key + SpeciesNameTranslations.FULL_NAME_SUFFIX, text.apply(fullName));
    }

    private static String fullSpeciesName(Identifier species) {
        String fullName = FULL_SPECIES_NAMES.get(species.getPath());
        if (fullName == null) {
            throw new IllegalStateException("No full species name for " + species);
        }
        return fullName;
    }

    protected String checkReplace(DeferredSupplier<?> DeferredSupplier) {
        return Arrays.stream(DeferredSupplier.getId().getPath().split("_"))
                .map(this::checkReplace)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" "))
                .trim();
    }

    /** The piece's display name, split and capitalised like a registry id. */
    protected String checkReplace(FossilPiece piece) {
        return Arrays.stream(piece.displayName().split("_"))
                .map(this::checkReplace)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" "))
                .trim();
    }

    protected String checkReplace(String string) {
        return REPLACE_LIST.containsKey(string) ? REPLACE_LIST.get(string) : StringUtils.capitalize(string);
    }

    /** The line that names the pigment conditions that an animal carries. */
    private void addCarriedPigment() {
        add(PigmentGenes.CARRIES_KEY, "Carries: %s");
        for (PigmentCondition condition : PigmentCondition.values()) {
            add(PigmentGenes.carriedNameKey(condition), carriedName(condition));
        }
    }

    private static String carriedName(PigmentCondition condition) {
        return switch (condition) {
            case NORMAL -> "nothing";
            case ALBINO -> "albinism";
            case AMELANISTIC -> "amelanism";
            case INO -> "ino";
            case HYPOMELANISTIC -> "hypomelanism";
            case ISABELLINE -> "isabellinism";
            case MELANISTIC -> "melanism";
            case AXANTHIC -> "axanthism";
            case XANTHIC -> "xanthism";
            case CYAN -> "cyanism";
            case ANERYTHRISTIC -> "anerythrism";
            case ERYTHRISTIC -> "erythrism";
            case LEUCISTIC -> "leucism";
            case PIEBALD -> "piebaldism";
            case ABUNDANT -> "abundism";
        };
    }

    /** The status line of the Debug Stick and the answers of the {@code debug} commands. */
    private void addDebugTools() {
        add(DebugStick.STATUS_KEY, "%s · %s");
        add(DebugStick.NEED_KEY, "%s (%s)");
        add(DinoActivity.UNKNOWN_KEY, "unknown (%s)");
        for (UrgentNeed need : UrgentNeed.values()) {
            add(need.translationKey(), wordsOf(need));
        }
        for (DinoActivity activity : DinoActivity.values()) {
            add(activity.translationKey(), wordsOf(activity).toUpperCase(Locale.ROOT));
        }
        for (NeedBands.Band band : NeedBands.Band.values()) {
            add(DebugStick.bandKey(band), wordsOf(band));
        }
        addDebugStickChange();
        addDebugStickLines();
        addRouteCommandAnswers();
        add(DebugSpawnCommand.SUCCESS_KEY, "Spawned an adult %s");
        add(DebugSpawnCommand.NO_ROOM_KEY,
                "No room here. This animal needs %s blocks of height and %s of width.");
        add(DebugSpawnCommand.UNREADABLE_KEY, "Cannot read %s in the genome: %s");
        add(DebugSpawnCommand.TOO_MANY_KEY, "%s in the genome has %s entries. The limit is %s.");
        add(DebugSpawnCommand.UNKNOWN_GENE_KEY, "%s in the genome is not a gene");
        add(DebugSpawnCommand.OUT_OF_RANGE_KEY,
                "%s in the genome is %s. The limits are %s and %s.");
        add(DebugSpawnCommand.WRONG_PIGMENT_GENE_KEY,
                "Pigment condition %s belongs to the gene %s");
        add(DebugSpawnCommand.OTHER_SPECIES_KEY, "%s in the genome is not the %s");
        add(DebugSpawnCommand.INCUBATING_KEY,
                "The genome cannot have %s. The animal is not in an egg.");
        add(DebugWatchCommand.WATCH_KEY, "You watch %s");
        add(DebugWatchCommand.CLEAR_KEY, "You watch no animal now");
        add(DebugWatchCommand.NONE_KEY, "You do not watch an animal");
        add(DebugWatchCommand.NOT_DINOSAUR_KEY, "%s is not a dinosaur");
        add(DebugWatchCommand.OTHER_DIMENSION_KEY, "%s is in another dimension");
        add(DebugPoseCommand.NO_WATCH_KEY,
                "You do not watch an animal. Run /projectnublar debug watch first.");
        add(DebugPoseCommand.UNKNOWN_KEY, "%s has no clip %s. It has: %s");
        add(DebugPoseCommand.TICKS_KEY, "The ticks are %s. The limits are 1 and %s.");
        add(DebugPoseCommand.NO_LENGTH_KEY, "The clip %s has no length. Add the ticks.");
    }

    /** The line of the Debug Stick on the last change of the activity, and those on the genes. */
    private void addDebugStickChange() {
        add(DebugStick.CHANGE_KEY, "%s → %s: %s, %s s ago");
        add(DebugStick.NO_CHANGE_KEY, "No change of activity yet");
        add(DebugStick.SUBJECT_KEY, "%s (%s)");
        add(RungChange.Subject.ENTITY_KEY, "%s #%s");
        add(RungChange.Subject.BLOCK_KEY, "%s at %s");
        for (DinoActivity rung : DinoActivity.values()) {
            String words = wordsOf(rung);
            switch (rung) {
                // Neither has a gate: the one always runs, and the other when no gate is open.
                case CORE, IDLE -> { }
                case FIGHT -> {
                    add(DebugStick.causeKey(rung, true), "attack target");
                    add(DebugStick.causeKey(rung, false), "no attack target");
                }
                case AVOID, HUNT, FEED, REST, HERD_TRAVEL, BREED, SOCIAL -> {
                    add(DebugStick.causeKey(rung, true), words + " due");
                    add(DebugStick.causeKey(rung, false), words + " over");
                }
            }
        }
        add(TuningLine.LINE_KEY, "%s %s · %s · base %s");
        add(TuningLine.GENE_KEY, "%s %s %%");
        for (TuningLine line : TuningLine.values()) {
            add(line.translationKey(), wordsOf(line));
        }
    }

    /** The lines of the Debug Stick on path and ground (F2.2). */
    private void addDebugStickLines() {
        add(DebugStick.PATH_KEY, "Path: %s/%s nodes, reaches target: %s, navigation done: %s,"
                + " ends at %s (asked %s, %s from it)");
        add(DebugStick.CUT_CORNER_KEY, "Cut corner at %s, %s ticks ago");
        add(DebugStick.NO_CUT_CORNER_KEY, "No cut corner");
        add(DebugStick.ROOM_KEY, "Room: %s, floor %s of %s cells, v%s, %s ticks old");
        add(DebugStick.ROOM_STALE_KEY,
                "Room: %s, floor %s of %s cells, v%s, %s ticks old, changed since then");
        add(DebugStick.NO_ROOM_KEY, "Room: not measured yet");
        for (RoomRecord.Result result : RoomRecord.Result.values()) {
            add(DebugStick.roomKey(result), switch (result) {
                case COMPLETE -> "enclosed";
                case OPEN -> "cap reached, open not proven";
                case UNKNOWN -> "unavailable column";
            });
        }
    }

    /** The answers of {@code /projectnublar debug route} (F2.2). */
    private void addRouteCommandAnswers() {
        add(DebugRouteCommand.PIN_KEY, "Pinned %s for %s");
        add(DebugRouteCommand.CLEAR_KEY, "The pin of %s is gone");
        add(DebugRouteCommand.REACHES_KEY, "The route comes to the place: %s nodes, ends at %s");
        add(DebugRouteCommand.ENDS_KEY,
                "The route does not come to the place: %s nodes, ends at %s");
        add(DebugRouteCommand.EXIT_REACHED_KEY,
                "The search looked at %s nodes of %s at most and found the place");
        add(DebugRouteCommand.EXIT_LIMIT_KEY,
                "The search stopped at its limit: it looked at %s nodes of %s at most");
        add(DebugRouteCommand.EXIT_NO_MORE_KEY,
                "The search looked at %s nodes of %s at most and there are no more");
        add(DebugRouteCommand.SAME_KEY, "Same route as the last time");
        add(DebugRouteCommand.DIFFERS_KEY, "Differs from the last route from node %s on");
        add(DebugRouteCommand.DIFFERS_LATER_KEY,
                "The first %s nodes match, differs later (%s nodes, was %s)");
        add(DebugRouteCommand.NO_PATH_KEY, "%s can plan no path now");
        add(DebugRouteCommand.BUDGET_KEY,
                "The path budget is full in this tick. Run the command again.");
        add(DebugRouteCommand.NO_PIN_KEY, "%s has no pin");
        add(DebugRouteCommand.NO_ANIMAL_KEY, "Look at a dinosaur at most %s blocks away");
    }

    /** The name of a constant in lower case, with a space between its words. */
    private static String wordsOf(Enum<?> constant) {
        return constant.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    /** The names of the genes and of their groups, which the Sequencer's gene views show. */
    private void addGenes() {
        String gene = "gene." + Constants.MODID + ".";
        add(gene + "aggression", "Aggression");
        add(gene + "defense", "Defense");
        add(gene + "eat_rate", "Appetite");
        add(gene + "health", "Health");
        add(gene + "health_regen", "Regen");
        add(gene + "heat_resistance", "Heat");
        add(gene + "social", "Social");
        add(gene + "immunity", "Immunity");
        add(gene + "intelligence", "Intelligence");
        add(gene + "jump", "Jump");
        add(gene + "nocturnal", "Nocturnal");
        add(gene + "fertility", "Fertility");
        add(gene + "size", "Size");
        add(gene + "speed", "Speed");
        add(gene + "stomach_capacity", "Stomach");
        add(gene + "strength", "Strength");
        add(gene + "tamability", "Tamability");
        add(gene + "underwater_capacity", "Breath");
        add(gene + "color", "Color");
        add(gene + "gender", "Gender");
        add(gene + "thirst", "Thirst");
        add(gene + "energy", "Energy");
        add(gene + "gestation_time", "Gestation");
        add(gene + "stress_tolerance", "Composure");
        add(gene + "agility", "Agility");
        addFullGeneNames(gene);
        add(GeneGroup.CORE.translationKey(), "Core stats");
        add(GeneGroup.NEEDS.translationKey(), "Needs");
        add(GeneGroup.BEHAVIOUR.translationKey(), "Behavior");
        add(GeneGroup.BREEDING_SURVIVAL.translationKey(), "Breeding and survival");
        add(GeneGroup.LOOK.translationKey(), "Look");
    }

    /** The full name of each gene, which the tooltip of its short name shows. */
    private void addFullGeneNames(String gene) {
        String full = ".full";
        add(gene + "aggression" + full, "Aggression");
        add(gene + "defense" + full, "Defense");
        add(gene + "eat_rate" + full, "Eat rate");
        add(gene + "health" + full, "Health");
        add(gene + "health_regen" + full, "Health regen");
        add(gene + "heat_resistance" + full, "Heat resistance");
        add(gene + "social" + full, "Group size");
        add(gene + "immunity" + full, "Immunity");
        add(gene + "intelligence" + full, "Intelligence");
        add(gene + "jump" + full, "Jump");
        add(gene + "nocturnal" + full, "Nocturnal");
        add(gene + "fertility" + full, "Breeding chance and eggs per clutch");
        add(gene + "size" + full, "Size");
        add(gene + "speed" + full, "Speed");
        add(gene + "stomach_capacity" + full, "Stomach capacity");
        add(gene + "strength" + full, "Strength");
        add(gene + "tamability" + full, "Tamability");
        add(gene + "underwater_capacity" + full, "Underwater capacity");
        add(gene + "color" + full, "Color");
        add(gene + "gender" + full, "Gender");
        add(gene + "thirst" + full, "Thirst");
        add(gene + "energy" + full, "Energy");
        add(gene + "gestation_time" + full, "Gestation time");
        add(gene + "stress_tolerance" + full, "Stress tolerance");
        add(gene + "agility" + full, "Agility");
    }

    /**
     * The Sequencer's framework texts: its four part items, its creative pair and its two task
     * names. Its master and part blocks are named with the other blocks
     * ({@code Sequencer}, {@code Sequencer Part}).
     */
    private void addSequencer() {
        MachineRegistration<?> sequencer = BlockInit.SEQUENCER;
        addItem(sequencer.partItems().get(SequencerMachine.BASE), "Sequencer Base");
        addItem(sequencer.partItems().get(SequencerMachine.DOOR), "Sequencer Door");
        addItem(sequencer.partItems().get(SequencerMachine.COMPUTER), "Sequencer Computer");
        addItem(sequencer.partItems().get(SequencerMachine.MONITOR), "Sequencer Monitor");
        addItem(sequencer.assembledItem(), "Sequencer (Assembled)");
        addItem(sequencer.maxUpgradedItem(), "Sequencer (Max Upgraded)");
        add(SequencerMachine.SEQUENCE_TASK_KEY, "Sequence");
        add(SequencerMachine.SYNTHESIS_TASK_KEY, "Synthesis");
    }

    /** What to add next to an unfinished build, with the short name of each part: "Nest". */
    private void addPartNames() {
        add(MachineBlock.PART_FIRST_KEY, "Add the %s first");
        add(MachineBlock.TWO_PARTS_KEY, "Add the %s or %s");
        add(MachineBlock.THREE_PARTS_KEY, "Add the %s, %s or %s");
        for (MachineRegistration<?> machine : List.of(BlockInit.PROCESSOR_MACHINE,
                BlockInit.SEQUENCER, BlockInit.EGG_PRINTER, BlockInit.INCUBATOR,
                TestMachineInit.MACHINE)) {
            String machineName = machine.definition().name() + "_";
            machine.partItems().forEach(item -> addPartName(item.get(), machineName));
        }
        ItemInit.ADVANCED_GENERATOR_PARTS.forEach(
                item -> addPartName(item.get(), "advanced_generator_"));
    }

    private void addPartName(Item item, String machineName) {
        String key = item.getDescriptionId();
        String part = key.substring(key.indexOf(machineName) + machineName.length());
        add(key + MachineBlock.SHORT_NAME_SUFFIX, Arrays.stream(part.split("_"))
                .map(StringUtils::capitalize).collect(Collectors.joining(" ")));
    }

    /**
     * The shared machine framework's texts: the names of the GameTest-only test machine's blocks
     * and part items, the netherite tank upgrade's name, the
     * seven machine issues, the machine screen texts (status bar, progress label), the hover box
     * texts, the status panel's task line with the test machine's task name, the status
     * display key with its category, the names of the test machine's creative pair and the
     * answers of the machine tester commands.
     */
    private void addMachineFramework() {
        MachineRegistration<?> testMachine = TestMachineInit.MACHINE;
        addBlock(testMachine.block(), "Test Machine");
        addBlock(testMachine.partBlock(), "Test Machine");
        addItem(testMachine.partItems().get(TestMachine.BASE), "Test Machine Base");
        addItem(testMachine.partItems().get(TestMachine.TOP), "Test Machine Top");
        itemLang(ItemInit.NETHERITE_TANK_UPGRADE);
        add(MachineIssue.NO_POWER.translationKey(), "No power");
        add(MachineIssue.NO_INPUT.translationKey(), "No input");
        add(MachineIssue.OUTPUT_FULL.translationKey(), "Output full");
        add(MachineIssue.NO_FILTER.translationKey(), "No filter");
        add(MachineIssue.NO_PLANT_MATTER.translationKey(), "No plant matter");
        add(MachineIssue.NO_EGG.translationKey(), "No egg");
        add(MachineIssue.SPECIES_MISSING.translationKey(), "Species missing");
        add(StatusBarWidget.ENERGY_KEY, "Energy: %s %%");
        add(StatusBarWidget.RUNNING_KEY, "Running");
        add(StatusBarWidget.NOT_RUNNING_KEY, "Not running");
        add(MachineScreen.WORKING_KEY, "Working %s %%");
        add(TabBarWidget.TOO_FAR_KEY, "Too far");
        add(MachineBlockEntity.IDLE_KEY, "Idle");
        add(MachineBlockEntity.UPGRADE_TIER_KEY, "%s: tier %s");
        add(UpgradeKind.CHIP.translationKey(), "Chip");
        add(UpgradeKind.TANK.translationKey(), "Tank");
        add(UpgradeKind.LEVELING_SENSOR.translationKey(), "Leveling Sensor");
        add(UpgradeKind.BULB.translationKey(), "Bulb");
        add(UpgradeKind.CONTAINER.translationKey(), "Container");
        add(GeneratorBlockEntity.BURNING_KEY, "Burning");
        add(GeneratorBlockEntity.ENERGY_KEY, "Energy: %s FE");
        add(StatusDisplay.TASK_KEY, "%s %s %%");
        add(StatusDisplay.TASK_FAILED_KEY, "%s died");
        add(TestMachineBlockEntity.TASK_NAME_KEY, "Make stone");
        add(MachineKeys.TOGGLE_STATUS_DISPLAY_NAME, "Toggle status display");
        add(MachineKeys.CATEGORY_NAME, "Project Nublar");
        addItem(testMachine.assembledItem(), "Test Machine (Assembled)");
        addItem(testMachine.maxUpgradedItem(), "Test Machine (Max Upgraded)");
        add(MachineCommand.TURBO_ON_KEY, "Machine turbo is on: every job takes %s ticks");
        add(MachineCommand.TURBO_OFF_KEY, "Machine turbo is off");
        add(MachineCommand.RIG_KEY, "Rigged the %s at %s, %s, %s");
        add(MachineCommand.RIG_NONE_KEY, "No %s within %s blocks");
        add(MachineCommand.KIT_KEY, "Gave %s machine test items");
        add(MachineCommand.UNKNOWN_KEY, "No machine is named %s");
        add(MachineCommand.FINISH_DONE_KEY, "Runs finished: %s");
        add(MachineCommand.FINISH_NOTHING_KEY, "Nothing to finish here now");
        add(MachineCommand.FINISH_NO_MACHINE_KEY, "Look at a machine or an egg in reach");
        add(MachineCommand.DRIVE_KEY, "Gave a Hard Drive with every edit open for the %s");
        add(MachineCommand.UNKNOWN_DINOSAUR_KEY, "No dinosaur is named %s");
        add(PresetCommand.HEADER_KEY, "%s as %s, slider range ±%s %%:");
        add(PresetCommand.GENE_KEY, "%s: now %s %%, written %s %%, applied %s %%");
        add(PresetCommand.GENE_EFFECT_KEY, "%s: now %s %%, written %s %%, applied %s %% (%s)");
        add(PresetCommand.NO_ANIMAL_KEY, "Look at a dinosaur in reach");
        add(PresetCommand.UNKNOWN_KEY, "The %s has no named variant %s");
        add(GeneratorBlockEntity.OVERLOAD_KEY, "Overload");
        add(GeneratorBlockEntity.OFF_KEY, "Off");
        add(GeneratorBlockEntity.LOAD_KEY, "Load: %s / %s FE/t");
        add(GeneratorBlockEntity.FUEL_KEY, "Fuel: %s");
        add(GeneratorBlockEntity.LINE_LOSS_KEY, "Line loss %s %%");
        add(AdvancedGeneratorDisplay.STARTING_KEY, "Starting");
        add(AdvancedGeneratorDisplay.NO_FUEL_KEY, "No fuel");
        add(AdvancedGeneratorDisplay.WORKING_KEY, "Working");
        add(AdvancedGeneratorDisplay.TRIPPED_KEY, "Tripped");
        add(GeneratorScreen.STORED_KEY, "Stored");
        add(GeneratorScreen.DRAINING_KEY, "Draining");
        add(GeneratorScreen.ENERGY_READOUT_KEY, "%s / %s FE");
        add(GeneratorScreen.ON_KEY, "On");
        add(GeneratorScreen.SWITCH_OFF_HINT_KEY, "Switched on. Click to switch the generator off.");
        add(GeneratorScreen.SWITCH_ON_HINT_KEY, "Switched off. Click to switch the generator on.");
        add(GeneratorScreen.SWITCH_STARTING_HINT_KEY, "Starting. Wait for the engine.");
        add(AdvancedGeneratorScreen.LOAD_READOUT_KEY, "Load: %s / %s");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.IGNITE_ID), "Generator ignites");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.RUN_ID), "Generator runs");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.FUEL_OUT_ID), "Generator runs out of fuel");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.ADVANCED.ignite()), "Advanced Generator starts");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.ADVANCED.run()), "Advanced Generator runs");
        add(GeneratorSounds.subtitleKey(GeneratorSounds.ADVANCED.fuelOut()), "Advanced Generator stops");
        add("subtitles.projectnublar.block.processor.start", "Fossil Processor starts");
        add("subtitles.projectnublar.block.processor.run", "Fossil Processor runs");
        add("subtitles.projectnublar.block.processor.finished", "Fossil Processor finishes");
        add("subtitles.projectnublar.block.processor.power_down", "Fossil Processor powers down");
        add("subtitles.projectnublar.block.egg_printer.start", "Egg Printer starts");
        add("subtitles.projectnublar.block.egg_printer.print", "Egg Printer prints");
        add("subtitles.projectnublar.block.egg_printer.finished", "Egg Printer finishes");
        add("subtitles.projectnublar.block.egg_printer.egg_break", "Egg breaks");
        add("subtitles.projectnublar.block.egg_printer.lid_open", "Egg Printer lid opens");
        add("subtitles.projectnublar.block.egg_printer.lid_close", "Egg Printer lid closes");
        add("subtitles.projectnublar.block.egg_printer.power_down", "Egg Printer powers down");
        add("subtitles.projectnublar.block.incubator.start", "Incubator starts");
        add("subtitles.projectnublar.block.incubator.hum", "Incubator hums");
        add("subtitles.projectnublar.block.incubator.egg_placed", "Egg placed");
        add("subtitles.projectnublar.block.incubator.egg_done", "Egg is ready");
        add("subtitles.projectnublar.block.incubator.egg_dies", "Egg dies");
        add("subtitles.projectnublar.block.incubator.arm_swing", "Incubator arm swings");
        add("subtitles.projectnublar.block.incubator.arm_reach", "Incubator arm reaches");
        add("subtitles.projectnublar.block.incubator.arm_grip", "Incubator claw moves");
        add("subtitles.projectnublar.block.incubator.arm_turn", "Incubator arm turns egg");
        add("subtitles.projectnublar.block.incubator.lid_open", "Incubator lid opens");
        add("subtitles.projectnublar.block.incubator.lid_close", "Incubator lid closes");
        add("subtitles.projectnublar.block.incubator.power_down", "Incubator powers down");
        add(SequencerSounds.subtitleKey(SequencerSounds.START_ID), "Sequencer starts");
        add(SequencerSounds.subtitleKey(SequencerSounds.WORKING_ID), "Sequencer works");
        add(SequencerSounds.subtitleKey(SequencerSounds.FINISHED_ID), "Sequencer finishes");
        add(SequencerSounds.subtitleKey(SequencerSounds.SYNTHESIS_FINISHED_ID),
                "Sequencer finishes synthesis");
        add(SequencerSounds.subtitleKey(SequencerSounds.POWER_DOWN_ID), "Sequencer powers down");
        add(SequencerSounds.subtitleKey(SequencerSounds.DOOR_OPEN_ID), "Sequencer door opens");
        add(SequencerSounds.subtitleKey(SequencerSounds.DOOR_CLOSE_ID), "Sequencer door closes");
        add("gui." + Constants.MODID + ".sequencer.edit.view.basic", "Basic");
        add("gui." + Constants.MODID + ".sequencer.edit.view.advanced", "Advanced");
        add("gui." + Constants.MODID + ".sequencer.edit.base", "Base");
        add("gui." + Constants.MODID + ".sequencer.edit.add_donor", "Add donor (%s)");
        add("gui." + Constants.MODID + ".sequencer.edit.remove", "Remove %s");
        add("gui." + Constants.MODID + ".sequencer.edit.pick_one", "Pick one \u2192");
        add("gui." + Constants.MODID + ".sequencer.edit.pick_base", "Pick a base");
        add("gui." + Constants.MODID + ".sequencer.edit.locked", "Locked");
        add("gui." + Constants.MODID + ".sequencer.edit.opens_at", "%s%% DNA");
        add("gui." + Constants.MODID + ".sequencer.edit.mix", "DNA mix");
        add("gui." + Constants.MODID + ".sequencer.edit.share.base", "Base share");
        add("gui." + Constants.MODID + ".sequencer.edit.share.donor", "Donor %s share");
        add("gui." + Constants.MODID + ".sequencer.edit.picker.donor", "Pick a donor");
        add("gui." + Constants.MODID + ".sequencer.edit.picker.swap", "Swap %s");
        add("gui." + Constants.MODID + ".sequencer.edit.picker.in_mix", "In mix");
        add("gui." + Constants.MODID + ".sequencer.edit.picker.coats", "%s coats");
        add("gui." + Constants.MODID + ".sequencer.edit.picker.needs_dna", "Needs %s%% DNA");
        add("gui." + Constants.MODID + ".sequencer.edit.picker.list", "Animals");
        add("gui." + Constants.MODID + ".sequencer.edit.event.added", "%s added as a donor");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.chip", "%s · %s%% DNA");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.inspect_chip", "%s · Inspect");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.zoom", "Zoom %sx");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.hint",
                "Wheel: zoom · Drag: turn · Right: pan");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.inspect_hint",
                "Wheel: zoom · Drag: turn · Double-click: reset");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.inspect", "Inspect");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.back", "Back");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.back.narration",
                "Close the Inspect view");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.pause", "Pause the turn");
        add("gui." + Constants.MODID + ".sequencer.edit.preview.play", "Turn the animal");
        add("gui." + Constants.MODID + ".sequencer.edit.effect.title", "Effects");
        add("gui." + Constants.MODID + ".sequencer.edit.effect.random", "Random");
        add("gui." + Constants.MODID + ".sequencer.edit.risk.hatch", "Hatch risk");
        add("gui." + Constants.MODID + ".sequencer.edit.risk.odd", "Odd behavior");
        add("gui." + Constants.MODID + ".sequencer.edit.risk.trade_off",
                "Stat trade-offs: %s%% of each gain, %s%% for Composure");
        add("gui." + Constants.MODID + ".sequencer.edit.risk.narration",
                "Hatch risk %s%%, odd behavior %s%%");
        add("gui." + Constants.MODID + ".sequencer.edit.risk.summary", "Risk %s%% · %s");
        add("gui." + Constants.MODID + ".sequencer.edit.risk.summary_risk", "Risk %s%%");
        add("gui." + Constants.MODID + ".sequencer.edit.gender.male", "Male");
        add("gui." + Constants.MODID + ".sequencer.edit.gender.female", "Female");
        add("gui." + Constants.MODID + ".sequencer.edit.gender.random", "Random");
        String advanced = "gui." + Constants.MODID + ".sequencer.edit.advanced.";
        add(advanced + "legend", "Purple: editable");
        add(advanced + "locked", "%s · locked");
        add(advanced + "needs", "%s · needs %s%% DNA");
        add(advanced + "no_jump", "%s · no jump for this species");
        add(advanced + "phenotype", "Phenotype");
        add(advanced + "horn_set", "Horn set");
        add(advanced + "crest", "Crest");
        add(advanced + "horn_colour", "Horn color");
        add(advanced + "yellow_tips", "Yellow tips");
        add(advanced + "special_gene", "Special gene");
        add(advanced + "edits", "Edits");
        add(advanced + "from", "From");
        add(advanced + "adjust", "Gene edit");
        add(advanced + "full", "No free edit slot");
        add(advanced + "used", "%s of %s edits used");
        add(advanced + "reset", "Reset");
        add(advanced + "reset_gene", "Reset Gene");
        add(advanced + "cycle", "‹ %s ›");
        add(advanced + "sure", "Sure at %s%% DNA");
        add(advanced + "chance", "%s%% chance of a random result");
        add(advanced + "unsure", "%s%% random");
        add(advanced + "make_sure", "Make sure (1 slot)");
        add(advanced + "back", "‹ Phenotype");
        add(advanced + "variant", "Variant");
        add(advanced + "pigment", "Pigment");
        add(advanced + "pigment.none", "None");
        add(advanced + "pigment.hatch", "Hatch an animal that shows a condition");
        add(advanced + "layers", "Layers");
        add(advanced + "details", "Detail color");
        add(advanced + "choices", "Choices");
        add(advanced + "choose_gender", "Pick a gender");
        add(advanced + "hatch", "Hatch a %s");
        add(advanced + "place", "%s, place %s of %s");
        add(advanced + "row", "%s %s");
        add(advanced + "own", "Default");
        add(advanced + "named_variant.isolate_first", "Isolate first: %s");
        add(advanced + "named_variant.set_by", "Set by %s");
        add(advanced + "id.base", "Base");
        add(advanced + "id.belly", "Belly");
        add(advanced + "id.stripes", "Stripes");
        add(advanced + "id.head", "Head");
        add(advanced + "id.blue", "Blue");
        add(advanced + "id.horn1", "Prorsus 1");
        add(advanced + "id.jw", "JW");
        add(advanced + "id.jptg", "JPTG");
        add(advanced + "id.horn2", "Horridus 1");
        add(advanced + "id.horn3", "Prorsus 2");
        add(advanced + "id.horn4", "Horridus 2");
        add(advanced + "id.walkeri", "Walkeri");
        add(advanced + "id.tubicen", "Tubicen");
        add(advanced + "id.cyrtocristatus", "Cyrtocristatus");
        add(advanced + "id.jp3", "JP3");
        add(advanced + "id.tlw", "TLW");
        add(advanced + "id.brown", "Brown");
        add(advanced + "id.grey", "Gray");
        add(advanced + "id.black", "Black");
        add(advanced + "id.on", "On");
        add(advanced + "id.off", "Off");
        String colour = "gui." + Constants.MODID + ".sequencer.edit.colour.";
        add(colour + "title", "Color");
        add(colour + "layers", "Layers");
        add(colour + "presets", "Presets");
        add(colour + "saturation", "Saturation");
        add(colour + "opacity", "Opacity");
        add(colour + "tint", "Tint");
        add(colour + "saturation.tip", "How colorful the layer is. 0% is gray");
        add(colour + "opacity.tip", "How solid the layer is over the layers under it");
        add(colour + "opacity.base", "The base layer is always solid");
        add(colour + "tint.tip",
                "How much of the color goes on the layer. 0% keeps the painted look");
        add(colour + "hidden.none", "Hidden: none");
        add(colour + "hidden.colour", "Hidden");
        add(colour + "linked_to", "Linked to %s");
        add(colour + "too_close", "Too close: %s and %s");
        add(colour + "natural", "Natural");
        add(colour + "random", "Random");
        add(colour + "reset", "Reset");
        add(colour + "apply", "Apply");
        add(colour + "unapplied", "Unapplied changes");
        add(colour + "save", "Save preset");
        add(colour + "saved", "Preset saved");
        add(colour + "preset", "Preset %s");
        add(colour + "tagged", "%s · %s");
        add(colour + "wheel", "Color wheel");
        add(colour + "hue", "Hue");
        add(colour + "wheel_usage", "Click or drag on the wheel to pick a color");
        add(colour + "brightness", "Brightness");
        add(colour + "swap", "\u21C4");
        add(colour + "swap.narration", "Swap the layers of the donor swatches");
        add(colour + "locked", "The color gene is locked");
        add(colour + "waiting", "Waiting for the server");
        // A reason for each refusal of the edit check but a full edit list (F1.5 Task 20).
        add(colour + "refused.not_a_number", "A value is not a number");
        add(colour + "refused.share_not_whole", "A share is not a whole percent");
        add(colour + "refused.base_not_dinosaur", "The base animal is not a dinosaur");
        add(colour + "refused.rolled_value", "The edit holds a value that only the hatch rolls");
        add(colour + "refused.incubating", "The edit holds incubation progress");
        add(colour + "refused.no_drive", "There is no drive in the slot");
        add(colour + "refused.base_below_clone_threshold",
                "The drive has too little DNA of the base animal");
        add(colour + "refused.shares_not_one_hundred", "The shares do not add up to 100%");
        add(colour + "refused.base_below_min_share",
                "The dinosaur's share of the mix is too small");
        add(colour + "refused.too_many_donors",
                "There are more donors than the drive's donor slots");
        add(colour + "refused.donor_above_max_share", "A donor has more than the largest share");
        add(colour + "refused.donor_not_on_drive", "A donor is not on the drive");
        add(colour + "refused.donor_without_gene_data", "A donor has no gene data");
        add(colour + "refused.donor_listed_twice", "A donor is in the mix two times");
        add(colour + "refused.gene_not_editable", "A value is for a gene that you cannot edit");
        add(colour + "refused.edit_below_threshold", "The drive has too little DNA for an edit");
        add(colour + "refused.no_jump_for_species", "This animal cannot jump");
        add(colour + "refused.gene_not_isolated", "The drive has not isolated an edited gene");
        add(colour + "refused.edit_out_of_range", "An edit is out of the drive's range");
        add(colour + "refused.attack_defense_below_threshold",
                "The drive has too little DNA for an attack or defense edit");
        add(colour + "refused.too_many_special_genes",
                "There are more special genes than open special slots");
        add(colour + "refused.special_gene_twice", "A special gene is in the edit two times");
        add(colour + "refused.look_closed", "A look choice is not open yet");
        add(colour + "refused.phenotype_unknown_variant", "A variant is not one of this animal's");
        add(colour + "refused.named_variant_unknown", "This animal does not have this variant");
        add(colour + "refused.named_variant_gene_not_isolated",
                "The drive has not isolated a gene of this variant");
        add(colour + "refused.gene_set_by_variant", "The picked variant sets an edited gene");
        add(colour + "refused.phenotype_gender_random", "Layer picks need a gender, not Random");
        add(colour + "refused.phenotype_not_hatched", "Layer picks need a hatch of each variant");
        add(colour + "refused.phenotype_layer_invalid",
                "A layer pick is not valid for this animal");
        add(colour + "refused.gender_sure_below_threshold",
                "The drive has too little DNA for a sure gender");
        add(colour + "refused.colour_locked",
                "Only donor swatch colors while the color gene is locked");
        add(colour + "refused.colour_linked_follower", "This layer is linked to another layer");
        add(colour + "refused.colour_layer_unknown",
                "A color is on a layer that this animal does not have");
        add(colour + "refused.preset_empty", "A preset needs at least one colored layer");
        add(colour + "refused.stale_view", "Data changed, check again");
        add("gui." + Constants.MODID + ".sequencer.edit.no_dinosaur", "Sequence a dinosaur");
    }
}
