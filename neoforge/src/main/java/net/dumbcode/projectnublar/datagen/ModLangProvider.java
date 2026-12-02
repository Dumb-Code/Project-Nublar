package net.dumbcode.projectnublar.datagen;

import com.google.common.collect.ImmutableMap;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.machine.StatusDisplay;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.LanguageProvider;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The English names ({@code en_us.json}) of the mod's entities, blocks, items and screen texts. */
public class ModLangProvider extends LanguageProvider {
    protected static final Map<String, String> REPLACE_LIST = ImmutableMap.of(
            "tnt", "TNT",
            "sus", "",
            "incubator", "Incubator Base",
            "sequencer", "Sequencer Base"
    );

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
        add("item." + Constants.MODID + ".fossil", "%1$s %2$s %3$s Fossil");
        add("item.projectnublar.fossil_plain", "Fossil");
        add("tooltip.projectnublar.dna_yield", "DNA yield: %s%%");
        add("item." + Constants.MODID + ".incubated_egg", "Incubated %1$s Egg");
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
        add(ItemInit.FOSSIL_POUCH.get(), "Fossil Pouch");
        add(ItemInit.AMBER_ITEM.get(), "Amber");
        add("tooltip.projectnublar.unknown_species", "Unknown species");
        for (var entity : EntityInit.ENTITIES) {
            for (FossilBase base : FossilBase.values()) {
                FossilBlock ore = FossilBlocks.fossil(entity.getId(), base);
                if (ore != null) {
                    String prefix = base == FossilBase.STONE ? ""
                            : StringUtils.capitalize(base.getName()) + " ";
                    add(ore, prefix + checkReplace(entity) + " Fossil Ore");
                }
            }
        }
        add("dna_percentage." + Constants.MODID, "DNA Percentage: %1$s");
        add("tooltip.projectnublar.dna_percent", "%s%% DNA");
        add("dna_state.projectnublar.unidentified", "Unidentified");
        add("dna_state.projectnublar.identified", "Identified");
        add("dna_state.projectnublar.full", "Full");
        add("item.projectnublar.test_tube_unidentified", "Unidentified Test Tube");
        add("container." + Constants.MODID + ".processor", "Fossil Processor");
        add("container." + Constants.MODID + ".sequencer", "Sequencer");
        add("gui_tab." + Constants.MODID + ".sequence", "Sequence");
        add("gui_tab." + Constants.MODID + ".edit", "Edit");
        add("gui_tab." + Constants.MODID + ".synthesis", "Synthesis");
        add("item."+Constants.MODID+".test_tube2","%s Test Tube");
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
                ItemInit.ARTIFICIAL_EGG,
                ItemInit.CRACKED_ARTIFICIAL_EGG,
                ItemInit.UNINCUBATED_EGG,
                ItemInit.SMALL_CONTAINER_UPGRADE,
                ItemInit.LARGE_CONTAINER_UPGRADE,
                ItemInit.WARM_BULB,
                ItemInit.WARMER_BULB,
                ItemInit.HOT_BULB,
                ItemInit.IRON_PLANT_TANK,
                ItemInit.GOLD_PLANT_TANK,
                ItemInit.INCUBATOR_ARM_BASE,
                ItemInit.INCUBATOR_ARM,
                ItemInit.INCUBATOR_LID,
                ItemInit.INCUBATOR_NEST,
                ItemInit.SEQUENCER_COMPUTER,
                ItemInit.SEQUENCER_DOOR,
                ItemInit.SEQUENCER_SCREEN,
                ItemInit.WIRE_SPOOL
        ).forEach(this::itemLang);
        addMachineFramework();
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

    protected void entityLang(DeferredSupplier<EntityType<?>> entry) {
        addEntityType(entry, checkReplace(entry));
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

    /**
     * The shared machine framework's texts: the "add the part first" message, the names of the
     * GameTest-only test machine's blocks and part items, the netherite tank upgrade's name, the
     * seven machine issues, the machine screen texts (status bar, progress label), the hover box
     * texts, the status panel's task line with the test machine's task name, the status
     * display key with its category, the names of the test machine's creative pair and the
     * answers of the machine tester commands.
     */
    private void addMachineFramework() {
        add(MachineBlock.PART_FIRST_KEY, "Add the %s first");
        MachineRegistration<?> testMachine = TestMachineInit.MACHINE;
        addBlock(testMachine.block(), "Test Machine");
        addBlock(testMachine.partBlock(), "Test Machine Part");
        addItem(testMachine.partItems().get(TestMachine.BASE), "Test Machine Base");
        addItem(testMachine.partItems().get(TestMachine.TOP), "Test Machine Top");
        itemLang(ItemInit.NETHERITE_TANK_UPGRADE);
        add(MachineIssue.NO_POWER.translationKey(), "No power");
        add(MachineIssue.NO_INPUT.translationKey(), "No input");
        add(MachineIssue.OUTPUT_FULL.translationKey(), "Output full");
        add(MachineIssue.WRONG_FILTER.translationKey(), "Wrong filter");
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
        add(GeneratorBlockEntity.BURNING_KEY, "Burning");
        add(GeneratorBlockEntity.ENERGY_KEY, "Energy: %s FE");
        add(StatusDisplay.TASK_KEY, "%s %s %%");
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
    }
}
