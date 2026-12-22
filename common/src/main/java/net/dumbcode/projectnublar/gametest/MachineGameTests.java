package net.dumbcode.projectnublar.gametest;

import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineUpgradeTabsAndToolsGameTests;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.menutypes.IncubatorMenu;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * GameTests for the machines: the machine chain from a fossil to an incubated egg, the energy that
 * reaches the Egg Printer and Incubator from a creative generator, and a check of the feature
 * switch on data load. The generator and loader lookup each reach the energy buffer through
 * a cell away from the master or core. On Fabric the test checks the
 * lookup only while {@code power.team_reborn_energy_bridge} is on. The Processor and the Sequencer
 * are machines of the framework: their own tests are in {@code ProcessorGameTests} and
 * {@code SequencerGameTests}, and the chain places them through {@code ProcessorFixtures.place}
 * and {@code SequencerGameTests.placeAssembled}. Every test uses the herd arena template
 * ({@code HerdGameTests.ARENA}) and {@code minecraft:default}, except {@code machinechainsmoke},
 * which runs in its own {@code projectnublar:machinechainsmoke} environment.
 * {@code GameTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test
 * instances. Run one test with {@code /test run projectnublar:<name>}, where the name is the
 * method name in lower case:
 * <ul>
 * <li>{@code machinechainsmoke}: a first stage runs the framework's test machine with turbo on;
 * then fossils go through the Processor, Sequencer, Egg Printer and Incubator to an incubated
 * egg.</li>
 * <li>{@code generatoronpartfillseachmachine} checks that generators connected to the far cells
 * of the Egg Printer and Incubator fill both buffers.</li>
 * <li>{@code loadconditionfollowsfeatureswitch}: a probe file whose feature switch does not exist
 * does not load, and one that names the breeding switch loads exactly when that switch is on.</li>
 * <li>Four Egg Printer tests cover chip swaps and repeated clicks with chips and leveling
 * sensors. Two Incubator tests cover shift-click transfers into and out of the machine.</li>
 * </ul>
 * {@code machinechainsmoke} logs its readings with the prefix {@code [machinetest]};
 * {@code generatoronpartfillseachmachine} puts its readings in its failure message.
 */
public final class MachineGameTests {

    /** First layer above the arena floor (see {@code HerdGameTests.FLOOR_Y}): template y=0 is relative y=0. */
    private static final int FLOOR_Y = 1;
    /**
     * Master cell of the chain test's Sequencer. Facing north, its cells extend west (columns),
     * south (depth) and up (rows).
     */
    private static final BlockPos CORE = new BlockPos(10, FLOOR_Y, 10);
    /** Core of the chain test's Processor (3 x 2 x 2), clear of the Sequencer at {@link #CORE}. */
    private static final BlockPos PROCESSOR_CORE = new BlockPos(5, FLOOR_Y, 4);
    /** Core of the chain test's Incubator (2 x 2 x 1), clear of the other two machines. */
    private static final BlockPos INCUBATOR_CORE = new BlockPos(17, FLOOR_Y, 4);
    /** Core of the chain test's Egg Printer (1 x 2 x 1), clear of the other machines. */
    private static final BlockPos PRINTER_CORE = new BlockPos(17, FLOOR_Y, 10);
    /** The platform name of Fabric ({@code IPlatformHelper.getPlatformName}). */
    private static final String FABRIC = "Fabric";
    /**
     * Fossils the chain needs for a full genome. A PRISTINE fossil yields 30 % DNA
     * ({@code NublarConfig} quality {@code pristine}, {@code dna_yield} 30). The diamond filter has
     * efficiency 1, scaled by its wear (0.75 x remaining durability + 0.25, rounded to 2 places), so the
     * tubes hold 0.30, 0.30, 0.30 and 0.29: 1.19, which the drive caps at 1. Three would give 0.90.
     */
    private static final int FOSSIL_COUNT = 4;
    /** The Sequencer screen's main DNA slider at its top, as a player sets it for one species. */
    private static final double FULL_GENOME_PERCENT = 100D;
    private static final int MATTER_STACK = 16;
    /** The Incubator's first egg slot (container slots 0 to 8 hold eggs, 9 holds plant matter). */
    private static final int EGG_SLOT = 0;
    /** A recipe with no load condition: it always loads. */
    private static final Identifier SYRINGE_RECIPE = Constants.modLoc("syringe");
    /** The recipe probe of {@link #loadConditionFollowsFeatureSwitch}; its switch never exists. */
    private static final Identifier FEATURE_OFF_PROBE_RECIPE =
            Constants.modLoc("gametest/feature_off_probe");
    /** The loot table probe of {@link #loadConditionFollowsFeatureSwitch}; it names breeding. */
    private static final Identifier FEATURE_ON_PROBE_LOOT_TABLE =
            Constants.modLoc("gametest/feature_on_probe");
    /**
     * The machines of {@link #generatorOnPartFillsEachMachine}, placed west to east. The
     * Processor's case is {@code ProcessorGameTests.aGeneratorOnAnyCellFillsTheProcessor}, the
     * Sequencer's {@code SequencerGameTests.aGeneratorOnAnyCellFillsTheSequencer}.
     */
    private static final List<Supplier<? extends Block>> MACHINES =
            List.of(EggPrinterFixtures::block, BlockInit.INCUBATOR);
    /** Core of the first machine of {@link #generatorOnPartFillsEachMachine}. */
    private static final BlockPos FIRST_MACHINE_CORE = new BlockPos(4, FLOOR_Y, 4);
    /** East step between two cores: 2 machine columns and a gap, so no generator touches two. */
    private static final int MACHINE_SPACING = 6;
    private static final int REPEAT_CLICKS = 10;

    private MachineGameTests() {
    }

    /**
     * A creative generator against one non-core block of each machine fills that machine's
     * energy. Only the core has the block entity that stores energy, so a generator, or a cable
     * from another mod, that touches any other block must reach the core through it.
     * <p>
     * Each generator touches the machine's far corner (top row, last column, last depth) from the
     * west, so the way to the core undoes all three offsets. Before the generators run, the test
     * also offers 1 FE at that face through the loader's energy lookup
     * ({@code IPlatformHelper.insertEnergy}, a simulation), the path a cable from another mod
     * takes: the machine must accept it, on Fabric only while
     * {@code power.team_reborn_energy_bridge} is on, as Fabric offers no energy to other mods with
     * the bridge off. The test passes when every machine accepted that offer and is full; a
     * failure lists every machine that did not.
     * <p>
     * <b>Time limit</b> 200 ticks, as the other machine tests: a creative generator pushes 256 FE
     * a tick, so each 1000 FE store is full after 4 ticks.
     */
    public static void generatorOnPartFillsEachMachine(GameTestHelper helper) {
        List<EnergyStorage> storages = new ArrayList<>();
        int[] lookupAccepted = new int[MACHINES.size()];
        boolean lookupBridged = !FABRIC.equals(Services.PLATFORM.getPlatformName())
                || NublarConfig.teamRebornEnergyBridge();
        for (int i = 0; i < MACHINES.size(); i++) {
            Block block = MACHINES.get(i).get();
            BlockPos core = FIRST_MACHINE_CORE.east(i * MACHINE_SPACING);
            BlockPos corner;
            if (block == EggPrinterFixtures.block()) {
                var printer = EggPrinterFixtures.place(helper, core);
                printer.getEnergyStorage().setEnergy(0);
                storages.add(printer.getEnergyStorage());
                corner = core.west();
            } else {
                storages.add(energyOf(helper, placeMachine(helper, block, core, BlockEntity.class)));
                corner = farCorner(block, core);
            }
            lookupAccepted[i] = Services.PLATFORM.insertEnergy(helper.getLevel(),
                    helper.absolutePos(corner), Direction.WEST, 1, true);
            helper.setBlock(corner.west(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
        }
        helper.succeedWhen(() -> {
            StringBuilder failures = new StringBuilder();
            for (int i = 0; i < storages.size(); i++) {
                EnergyStorage storage = storages.get(i);
                boolean lookupRefused = lookupBridged && lookupAccepted[i] != 1;
                if (lookupRefused || storage.getEnergy() != storage.getCapacity()) {
                    failures.append(MACHINES.get(i).get()).append(": the loader lookup accepted ")
                            .append(lookupAccepted[i]).append(" of 1 FE, the generator filled ")
                            .append(storage.getEnergy()).append(" of ")
                            .append(storage.getCapacity()).append(" FE; ");
                }
            }
            helper.assertTrue(failures.isEmpty(), "at a non-core block, " + failures);
        });
    }

    /**
     * The load condition {@code projectnublar:feature_enabled} follows the feature switch on this
     * loader. Both probe files carry the condition under both loaders' keys,
     * {@code neoforge:conditions} and {@code fabric:load_conditions}:
     * <ul>
     * <li>the recipe {@code projectnublar:gametest/feature_off_probe} names the switch
     * {@code gametest_never}, which does not exist, so it must not load;</li>
     * <li>the loot table {@code projectnublar:gametest/feature_on_probe} names {@code breeding},
     * so it must load exactly when {@link NublarFeatures#breeding()} is on in the test server
     * (the default of {@code features.breeding} is on). With the switch on, its load also shows
     * that the other loader's key does not stop a file from loading;</li>
     * <li>the unconditioned recipe {@code projectnublar:syringe} must load, so that the absent
     * probe means "skipped", not "no recipes".</li>
     * </ul>
     * One probe alone is not enough. When a loader cannot parse the condition, NeoForge drops the
     * file and Fabric loads it. A missing NeoForge condition type therefore fails the loot table
     * check, and a missing Fabric type fails the recipe check.
     * <p>
     * The probes are hand-written in the main resources, not datagen output: NeoForge's data
     * providers write only {@code neoforge:conditions} and cannot add the Fabric key. The recipe
     * turns a barrier into a barrier and the loot table has no pools, so neither gives a survival
     * player anything.
     * <p>
     * <b>Time limit</b> 20 ticks: the check runs when the test starts.
     */
    public static void loadConditionFollowsFeatureSwitch(GameTestHelper helper) {
        helper.succeedIf(() -> assertFeatureProbes(helper));
    }

    private static void assertFeatureProbes(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().recipeAccess();
        HolderLookup.RegistryLookup<LootTable> lootTables = helper.getLevel().getServer()
                .reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE);
        helper.assertTrue(recipes.byKey(recipeKey(SYRINGE_RECIPE)).isPresent(),
                "no " + SYRINGE_RECIPE + " recipe, so no recipe loaded");
        helper.assertTrue(recipes.byKey(recipeKey(FEATURE_OFF_PROBE_RECIPE)).isEmpty(),
                FEATURE_OFF_PROBE_RECIPE + " loaded, but its feature switch does not exist");
        boolean breeding = NublarFeatures.breeding();
        helper.assertTrue(
                lootTables.get(lootTableKey(FEATURE_ON_PROBE_LOOT_TABLE)).isPresent() == breeding,
                FEATURE_ON_PROBE_LOOT_TABLE + (breeding
                        ? " did not load, but breeding is on and should let it load"
                        : " loaded, but breeding is off and should keep it out"));
    }

    private static ResourceKey<Recipe<?>> recipeKey(Identifier id) {
        return ResourceKey.create(Registries.RECIPE, id);
    }

    private static ResourceKey<LootTable> lootTableKey(Identifier id) {
        return ResourceKey.create(Registries.LOOT_TABLE, id);
    }

    private static EnergyStorage energyOf(GameTestHelper helper, BlockEntity core) {
        if (!(core instanceof BalmEnergyStorageProvider provider)) {
            throw helper.assertionException(Component.literal(core + " stores no energy"));
        }
        return provider.getEnergyStorage();
    }

    /** The block of a north-facing machine farthest from its core (top row, last column, depth). */
    private static BlockPos farCorner(Block block, BlockPos core) {
        AABB footprint = ((MultiEntityBlock) block).getFootprint(core,
                block.defaultBlockState().setValue(MultiBlock.FACING, Direction.NORTH));
        return core.above((int) footprint.getYsize() - 1)
                .relative(Direction.WEST, (int) footprint.getXsize() - 1)
                .relative(Direction.SOUTH, (int) footprint.getZsize() - 1);
    }

    /**
     * Fossil to incubated egg (lead, ruling P185): the machine chain a player runs, driven by inserting
     * items wherever the code allows it. The test passes when the Incubator holds the incubated egg
     * that its own code makes.
     * <p>
     * <b>First stage</b> (F1.10):
     * {@code MachineUpgradeTabsAndToolsGameTests.frameworkChainStage} runs the framework's test
     * machine with turbo on. The Processor also uses turbo until its last fossil is processed
     * ({@link #fossilToEggChain}). The test's own environment in {@code ModGameTestProvider}
     * turns the shared turbo switch off at teardown, including on failure or timeout.
     * <ol>
     * <li>Processor: {@link #FOSSIL_COUNT} PRISTINE T. rex fossils (built as a mined fossil is), as many
     * empty test tubes, a diamond filter, the dev computer chip, and water filled through
     * {@code getFluidTank()} to the 2000 mB capacity. Each completed run takes 250 mB.</li>
     * <li>Sequencer: the dev SSD and the dev chip; each DNA tube the Processor makes moves into its DNA
     * input when that slot is empty, as a hopper would move it, until the drive holds 100 %. The
     * synthesis inputs are water, the three matters and a chicken Embryo Syringe.</li>
     * <li>Egg Printer: bone meal, the dev chip, a leveling sensor (with one, no egg cracks) and the
     * dinosaur-embryo syringe from the Sequencer's output slot.</li>
     * <li>Incubator: plant matter, the dev bulb, and the printed egg in egg slot 0.</li>
     * </ol>
     * Creative generators at the machine cores power the Processor, Sequencer and Egg Printer.
     * <p>
     * <b>Lead-approved shortcuts</b> (P185), where a player clicks in a screen:
     * <ul>
     * <li>The species choice in the Sequencer screen: the test calls {@code setDinoData} with the
     * sequenced species at 100 %, as {@code UpdateEditInfoPacket} does on the server.</li>
     * <li>The test calls {@code toggleSynth()} to start synthesis when the Sequencer is ready.
     * A player presses Begin, which sends {@code BasePickPayload}.</li>
     * </ul>
     * <b>Items</b> (P185, P186): the dev SSD sets the Sequencer's sequencing time and the
     * dev chip sets its synthesis time and the Egg Printer's print time. The Incubator uses the dev
     * bulb and the Processor uses a diamond filter.
     * <p>
     * <b>Time limit</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 1.5 x the sum of the
     * fossil-to-egg stage times, plus the framework stage:
     * <ul>
     * <li>Processor: 4 turbo runs x 20 paid ticks = 80;</li>
     * <li>sequencing: at most 4 runs x 10 ticks (dev SSD) = 40;</li>
     * <li>synthesis: 1 run x 10 ticks (dev chip) = 10;</li>
     * <li>printing: 1 egg x 10 ticks (dev chip) = 10; the bone meal goes in long before;</li>
     * <li>incubation: 0.01 per step, one step every 2 ticks (dev bulb); 100 steps reach 1 (the double
     * sum is 1.0000000000000007) and 1 more step makes the incubated egg: 101 x 2 = 202.</li>
     * </ul>
     * The fossil-to-egg stages take up to 342 work ticks. With the timing margin and about
     * 56 ticks for the framework stage, the budget is 1.5 x 342 + 56 = 569 ticks, within 600.
     */
    public static void machineChainSmoke(GameTestHelper helper) {
        MachineUpgradeTabsAndToolsGameTests.frameworkChainStage(helper,
                () -> fossilToEggChain(helper));
    }

    /**
     * The fossil-to-egg chain of {@link #machineChainSmoke}, after its first stage: it places the
     * Processor, the Sequencer, the Egg Printer and the Incubator, fills them, and succeeds when
     * the egg is incubated.
     */
    private static void fossilToEggChain(GameTestHelper helper) {
        ProcessorFixtures.turbo(true);
        ProcessorBlockEntity processor = ProcessorFixtures.place(helper, PROCESSOR_CORE);
        ProcessorFixtures.power(helper, PROCESSOR_CORE);
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, CORE);
        EggPrinterBlockEntity printer = EggPrinterFixtures.place(helper, PRINTER_CORE);
        IncubatorBlockEntity incubator = placeMachine(helper, BlockInit.INCUBATOR.get(), INCUBATOR_CORE,
                IncubatorBlockEntity.class);
        for (BlockPos core : List.of(CORE, PRINTER_CORE, INCUBATOR_CORE)) {
            helper.setBlock(core.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
        }
        DNAData fossilDna = pristineFossilDna();
        loadProcessor(processor, fossilDna);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, new ItemStack(ItemInit.DEV_SSD.get()));
        sequencer.setItem(SequencerMachine.SLOT_CHIP,
                new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        fillSynthInputs(sequencer);
        printer.setItem(EggPrinterMachine.SLOT_SENSOR, new ItemStack(ItemInit.LEVELING_SENSOR.get()));
        printer.setItem(EggPrinterMachine.SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        printer.setItem(EggPrinterMachine.SLOT_BONE_MEAL,
                new ItemStack(Items.BONE_MEAL, MATTER_STACK));
        incubator.setItem(IncubatorBlockEntity.SLOT_PLANT_MATTER,
                new ItemStack(Items.OAK_LEAVES, MATTER_STACK));
        incubator.setBulbStack(new ItemStack(ItemInit.DEV_BULB.get()));

        boolean[] processorFinished = {false};
        boolean[] synthesisStarted = {false};
        helper.onEachTick(() -> {
            if (!processorFinished[0]) {
                // The Processor consumes the last fossil in the same tick it makes the last tube.
                if (!processor.getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty()) {
                    return;
                }
                ProcessorFixtures.turbo(false);
                processorFinished[0] = true;
            }
            moveDnaTube(processor, sequencer);
            DriveData.Entry genome = fullGenome(sequencer, fossilDna.getStorageName());
            if (!synthesisStarted[0] && genome != null) {
                synthesisStarted[0] = startSynthesis(sequencer, genome);
            }
            moveResult(sequencer, SequencerMachine.SLOT_SYNTHESIS_OUTPUT,
                    printer, EggPrinterMachine.SLOT_SYRINGE);
            moveResult(printer, EggPrinterMachine.SLOT_EGG_OUTPUT, incubator, EGG_SLOT);
        });
        helper.succeedWhen(() -> helper.assertTrue(
                incubator.getItem(EGG_SLOT).is(ItemInit.INCUBATED_EGG.get()),
                "no incubated egg in the Incubator yet; "
                        + chainReadings(processor, sequencer, printer, incubator)));
    }

    /** Fossils for the Processor, with the DNA data a mined fossil gets ({@code FossilItemFunction}). */
    private static DNAData pristineFossilDna() {
        DNAData dna = new DNAData();
        dna.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        dna.setQuality(Quality.PRISTINE);
        dna.setFossilPiece(FossilPiece.TYRANNOSAURUS_SKULL);
        return dna;
    }

    private static void loadProcessor(ProcessorBlockEntity processor, DNAData fossilDna) {
        processor.setItem(ProcessorBlockEntity.SLOT_FILTER,
                new ItemStack(ItemInit.DIAMOND_FILTER.get()));
        processor.setItem(ProcessorBlockEntity.SLOT_CHIP_UPGRADE,
                new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        FluidTank tank = processor.getFluidTank();
        tank.fill(0, Fluids.WATER, tank.getCapacity(0), false);
        processor.setItem(ProcessorBlockEntity.SLOT_TEST_TUBE,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), FOSSIL_COUNT));
        ItemStack fossils = new ItemStack(ItemInit.FOSSIL_ITEM.get(), FOSSIL_COUNT);
        fossilDna.saveTo(fossils);
        processor.setItem(ProcessorBlockEntity.SLOT_INPUT, fossils);
    }

    /** Moves the first DNA tube stack from the Processor's output into the Sequencer's empty DNA input. */
    private static void moveDnaTube(ProcessorBlockEntity processor, SequencerBlockEntity sequencer) {
        if (!sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty()) {
            return;
        }
        int end = ProcessorBlockEntity.OUTPUT_SLOT_START + ProcessorBlockEntity.OUTPUT_SLOT_COUNT;
        for (int slot = ProcessorBlockEntity.OUTPUT_SLOT_START; slot < end; slot++) {
            ItemStack stack = processor.getItem(slot);
            if (stack.is(ItemInit.TEST_TUBE_ITEM.get())
                    && stack.has(DataComponentInit.DNA_DATA.get())) {
                ItemStack tubes = processor.removeItem(slot, stack.getCount());
                Constants.LOG.info("[machinetest] chain: {} moved to the sequencer, {}", tubes,
                        DNAData.fromStack(tubes).getFormattedDNA().getString());
                sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tubes);
                return;
            }
        }
    }

    /** The drive's entry of the sequenced species once it reaches 100 %; {@code null} before. */
    private static @Nullable DriveData.Entry fullGenome(SequencerBlockEntity sequencer,
                                                        String storageName) {
        DriveData drive = DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
        DriveData.Entry entry = drive.entry(storageName);
        boolean full = entry != null && entry.percentHundredths() >= DriveData.FULL_HUNDREDTHS;
        return full ? entry : null;
    }

    /**
     * The two lead-approved screen shortcuts, the species choice and Begin
     * ({@link #machineChainSmoke}). The first call makes the choice, and a later one presses Begin
     * when the Sequencer can start with it.
     *
     * @return true when the synthesis is on
     */
    private static boolean startSynthesis(SequencerBlockEntity sequencer, DriveData.Entry genome) {
        if (sequencer.getDinoData().getBaseDino() != genome.entityType()) {
            DinoData choice = new DinoData();
            choice.setBaseDino(genome.entityType());
            choice.addEntity(new DinoData.EntityInfo(genome.entityType(), genome.variant()),
                    FULL_GENOME_PERCENT);
            sequencer.setDinoData(choice);
            return false;
        }
        if (!sequencer.canSynth()) {
            return false;
        }
        sequencer.toggleSynth();
        Constants.LOG.info("[machinetest] chain: synthesis started, isSynthesizing={}",
                sequencer.isSynthesizing());
        return sequencer.isSynthesizing();
    }

    /**
     * Moves one item from a machine's result slot into the empty input slot of the next machine, as
     * a hopper does: only when the next machine takes it there.
     */
    private static void moveResult(Container from, int resultSlot, Container to, int inputSlot) {
        ItemStack result = from.getItem(resultSlot);
        if (result.isEmpty() || !to.getItem(inputSlot).isEmpty()
                || !to.canPlaceItem(inputSlot, result)) {
            return;
        }
        ItemStack moved = from.removeItem(resultSlot, 1);
        Constants.LOG.info("[machinetest] chain: {} moved to the next machine", moved);
        to.setItem(inputSlot, moved);
    }

    private static String chainReadings(ProcessorBlockEntity processor, SequencerBlockEntity sequencer,
                                        EggPrinterBlockEntity printer,
                                        IncubatorBlockEntity incubator) {
        return "processor input=" + processor.getItem(ProcessorBlockEntity.SLOT_INPUT)
                + " sequencer dnaInput=" + sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT)
                + " drive="
                + DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE)).ids()
                + " isSynthesizing=" + sequencer.isSynthesizing()
                + " synthesisOutput=" + sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)
                + " printerSyringe=" + printer.getItem(EggPrinterMachine.SLOT_SYRINGE)
                + " printerEgg=" + printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT)
                + " incubatorEggSlot=" + incubator.getItem(EGG_SLOT);
    }

    /**
     * Places every block of a multiblock machine facing north exactly as {@code MultiBlockItem.placeBlock}
     * does (same loop and offsets: up by rows, counter-clockwise of FACING by columns, opposite FACING by
     * depth), and returns the block entity of its core. The sizes come from the block's own footprint.
     */
    static <T extends BlockEntity> T placeMachine(GameTestHelper helper, Block block, BlockPos core,
                                                  Class<T> type) {
        if (!(block instanceof MultiEntityBlock machine)) {
            throw new IllegalArgumentException(block + " is not a multiblock machine");
        }
        Direction direction = Direction.NORTH;
        BlockState state = machine.defaultBlockState().setValue(MultiBlock.FACING, direction);
        AABB footprint = machine.getFootprint(core, state);
        for (int i = 0; i < (int) footprint.getYsize(); i++) {
            for (int j = 0; j < (int) footprint.getXsize(); j++) {
                for (int k = 0; k < (int) footprint.getZsize(); k++) {
                    BlockPos pos = core.relative(Direction.UP, i).relative(direction.getCounterClockWise(), j)
                            .relative(direction.getOpposite(), k);
                    helper.setBlock(pos, state.setValue(MultiBlock.DEPTH, k).setValue(MultiBlock.COLUMNS, j)
                            .setValue(MultiBlock.ROWS, i));
                }
            }
        }
        // The level look-up, not 26.2's getBlockEntity(pos, type): that one fails with its own message.
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(core));
        if (!type.isInstance(blockEntity)) {
            throw helper.assertionException(Component.literal("no " + type.getSimpleName()
                    + " at the core " + core + ", found " + blockEntity));
        }
        return type.cast(blockEntity);
    }

    private static void fillSynthInputs(SequencerBlockEntity sequencer) {
        sequencer.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        sequencer.setItem(SequencerMachine.SLOT_BONE_MATTER,
                new ItemStack(Items.BONE_MEAL, MATTER_STACK));
        sequencer.setItem(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, MATTER_STACK));
        sequencer.setItem(SequencerMachine.SLOT_PLANT_MATTER,
                new ItemStack(Items.OAK_LEAVES, MATTER_STACK));
        ItemStack embryo = new ItemStack(ItemInit.SYRINGE.get());
        embryo.set(DataComponentInit.EMBRYO.get(), true);
        embryo.set(DataComponentInit.EMBRYO_DONOR.get(), EntityTypes.CHICKEN);
        sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, embryo);
    }

    /** Checks that the printer keeps one chip and leaves the rest of the stack in hand. */
    public static void theEggPrinterTakesOneChipOfAStack(GameTestHelper helper) {
        var printer = EggPrinterFixtures.place(helper, CORE);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, CORE);
        Item iron = ItemInit.IRON_COMPUTER_CHIP.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(iron, 3));

        helper.useBlock(CORE, player);

        assertStack(helper, player.getMainHandItem(), iron, 2, "hand");
        assertStack(helper, printer.getItem(EggPrinterMachine.SLOT_CHIP), iron, 1, "printer");
        helper.succeed();
    }

    /** Checks that every repeat click opens the printer and leaves both spare chips alone. */
    public static void aSecondChipOfTheSameKindStaysInTheHand(GameTestHelper helper) {
        var printer = EggPrinterFixtures.place(helper, CORE);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, CORE);
        Item iron = ItemInit.IRON_COMPUTER_CHIP.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(iron, 3));
        helper.useBlock(CORE, player);

        repeatPrinterClicks(helper, player);

        assertStack(helper, player.getMainHandItem(), iron, 2, "hand");
        assertStack(helper, printer.getItem(EggPrinterMachine.SLOT_CHIP), iron, 1, "printer");
        helper.assertItemEntityNotPresent(iron);
        helper.succeed();
    }

    /** Checks that an off-hand gold chip replaces the iron chip and returns it to the inventory. */
    public static void anotherChipGivesTheOldOneBack(GameTestHelper helper) {
        var printer = EggPrinterFixtures.place(helper, CORE);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, CORE);
        Item iron = ItemInit.IRON_COMPUTER_CHIP.get();
        Item gold = ItemInit.GOLD_COMPUTER_CHIP.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(iron, 3));
        helper.useBlock(CORE, player);
        assertStack(helper, player.getMainHandItem(), iron, 2, "before swap");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(gold));

        BlockPos pos = printer.getBlockPos();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, true);
        printer.getBlockState().useItemOn(player.getOffhandItem(), helper.getLevel(), player,
                InteractionHand.OFF_HAND, hit);

        helper.assertItemEntityNotPresent(iron);
        helper.assertValueEqual(player.getInventory().countItem(iron), 3, "all iron chips");
        helper.assertTrue(player.getOffhandItem().isEmpty(), "gold chip still in the off hand");
        assertStack(helper, player.getMainHandItem(), iron, 3, "main hand");
        assertStack(helper, printer.getItem(EggPrinterMachine.SLOT_CHIP), gold, 1, "printer");
        helper.succeed();
    }

    /** Checks that the first sensor goes in and the spare opens the printer on every click. */
    public static void aSecondLevelingSensorStaysInTheHand(GameTestHelper helper) {
        var printer = EggPrinterFixtures.place(helper, CORE);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, CORE);
        Item sensor = ItemInit.LEVELING_SENSOR.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sensor, 2));
        helper.useBlock(CORE, player);
        assertStack(helper, player.getMainHandItem(), sensor, 1, "hand after installation");

        repeatPrinterClicks(helper, player);

        assertStack(helper, player.getMainHandItem(), sensor, 1, "hand");
        assertStack(helper, printer.getItem(EggPrinterMachine.SLOT_SENSOR), sensor, 1, "printer");
        helper.assertItemEntityNotPresent(sensor);
        helper.succeed();
    }

    private static void repeatPrinterClicks(GameTestHelper helper, ServerPlayer player) {
        for (int click = 1; click <= REPEAT_CLICKS; click++) {
            helper.useBlock(CORE, player);
            helper.assertTrue(player.containerMenu instanceof EggPrinterMenu,
                    "repeat click " + click + " left the printer closed");
            player.closeContainer();
        }
    }

    /** Checks that shift-click sends plant matter to its input and leaves eggs for a bed click. */
    public static void shiftClickMovesPlantMatterIntoTheIncubator(GameTestHelper helper) {
        var incubator = placeMachine(helper, BlockInit.INCUBATOR.get(), INCUBATOR_CORE,
                IncubatorBlockEntity.class);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var menu = incubator.createMenu(0, inventory, player);
        helper.assertTrue(menu != null, "the Incubator opened no menu");
        int hotbar = menu.findSlot(inventory, 0).orElseThrow();
        inventory.setItem(0, new ItemStack(Items.OAK_LEAVES, MATTER_STACK));

        menu.clicked(hotbar, 0, ContainerInput.QUICK_MOVE, player);

        helper.assertTrue(inventory.getItem(0).isEmpty(), "plant matter left in the hotbar");
        assertStack(helper, incubator.getItem(IncubatorBlockEntity.SLOT_PLANT_MATTER),
                Items.OAK_LEAVES, MATTER_STACK, "plant matter slot");
        Item egg = ItemInit.UNINCUBATED_EGG.get();
        inventory.setItem(0, new ItemStack(egg));
        menu.clicked(hotbar, 0, ContainerInput.QUICK_MOVE, player);
        assertStack(helper, inventory.getItem(0), egg, 1, "hotbar");
        helper.succeed();
    }

    /** Checks that shift-click returns both stacks and hides the empty egg slot. */
    public static void shiftClickTakesAStackOutOfTheIncubator(GameTestHelper helper) {
        var incubator = placeMachine(helper, BlockInit.INCUBATOR.get(), INCUBATOR_CORE,
                IncubatorBlockEntity.class);
        int eggMenuSlot = EGG_SLOT + 1; // The plant-matter slot precedes the eggs in the menu.
        incubator.updateSlot(eggMenuSlot, IncubatorMenu.BED_OFFSET, IncubatorMenu.BED_OFFSET);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var menu = incubator.createMenu(0, inventory, player);
        helper.assertTrue(menu != null, "the Incubator opened no menu");
        int plant = IncubatorBlockEntity.SLOT_PLANT_MATTER;
        incubator.setItem(plant, new ItemStack(Items.OAK_LEAVES, MATTER_STACK));
        Item egg = ItemInit.UNINCUBATED_EGG.get();
        incubator.setItem(EGG_SLOT, new ItemStack(egg));

        menu.clicked(menu.findSlot(incubator, plant).orElseThrow(), 0,
                ContainerInput.QUICK_MOVE, player);
        menu.clicked(eggMenuSlot, 0, ContainerInput.QUICK_MOVE, player);

        helper.assertTrue(incubator.isEmpty(), "the Incubator still holds a stack");
        helper.assertValueEqual(inventory.countItem(Items.OAK_LEAVES), MATTER_STACK,
                "plant matter in the inventory");
        helper.assertValueEqual(inventory.countItem(egg), 1, "eggs in the inventory");
        var hidden = IncubatorBlockEntity.Slot.EMPTY;
        helper.assertValueEqual(incubator.getX(EGG_SLOT), hidden.x(), "stored egg slot x");
        helper.assertValueEqual(incubator.getY(EGG_SLOT), hidden.y(), "stored egg slot y");
        helper.assertValueEqual(menu.getSlot(eggMenuSlot).x, hidden.x(), "menu egg slot x");
        helper.assertValueEqual(menu.getSlot(eggMenuSlot).y, hidden.y(), "menu egg slot y");
        helper.succeed();
    }

    private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count,
                                    String location) {
        helper.assertTrue(stack.is(item) && stack.getCount() == count,
                location + " holds " + stack + ", expected " + count + " " + item);
    }
}
