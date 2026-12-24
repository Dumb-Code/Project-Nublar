package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_START;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_CHIP_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_WATER;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesSelector;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.AmberItem;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Processor assembly, extraction, menu, power and persistence tests for both loaders. */
public final class ProcessorGameTests {
    private static final BlockPos MASTER = new BlockPos(4, 1, 4);
    private static final String ADDED = "projectnublar";
    private static final String DYE_KEY = "dye_color";

    private ProcessorGameTests() {
        throw new AssertionError("No instances");
    }

    /** Builds the four parts in survival and checks each assembly mask. */
    public static void thePartsGoOnInOrder(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int part = 0; part < 4; part++) {
            ProcessorFixtures.usePart(helper, MASTER, player, part);
            var machine = helper.getBlockEntity(MASTER, ProcessorBlockEntity.class);
            helper.assertValueEqual(
                    ProcessorFixtures.parts(machine), (1 << (part + 1)) - 1, "parts mask");
            helper.assertTrue(machine.isAssembled() == (part == 3), "assembled after part " + part);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "placed part consumed");
        }
        helper.succeed();
    }

    /** Keeps the lid in hand when the body is missing. */
    public static void aPartOutOfOrderIsRefused(GameTestHelper helper) {
        var machine = ProcessorFixtures.placeParts(helper, MASTER, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ProcessorFixtures.usePart(helper, MASTER, player, 2);
        helper.assertValueEqual(ProcessorFixtures.parts(machine), 1, "parts after lid");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "lid in hand");
        helper.succeed();
    }

    /** Checks every cost and the single output of a completed run. */
    public static void aRunMakesOneTube(GameTestHelper helper) {
        var machine = ready(helper);
        afterRun(
                helper,
                machine,
                () -> {
                    helper.assertValueEqual(
                            machine.countItem(ItemInit.TEST_TUBE_ITEM.get()), 1, "total tubes");
                    helper.assertTrue(machine.getItem(SLOT_INPUT).isEmpty(), "fossil consumed");
                    helper.assertTrue(
                            machine.getItem(SLOT_TEST_TUBE).isEmpty(), "empty tube consumed");
                    helper.assertValueEqual(machine.waterMb(), 0, "water left");
                    helper.assertValueEqual(
                            machine.getItem(SLOT_FILTER).getDamageValue(), 1, "filter damage");
                });
    }

    /** Keeps a desert fossil's origin and species on its tube. */
    public static void theTubeKeepsTheFossilsBiomeGroupAndSource(GameTestHelper helper) {
        var machine = ready(helper);
        afterRun(
                helper,
                machine,
                () -> {
                    DNAData dna = result(machine);
                    helper.assertTrue(
                            dna.getBiomeGroup() == BiomeGroup.DESERT
                                    && dna.getSource() == DnaSource.FOSSIL
                                    && dna.getEntityType() == EntityInit.TYRANNOSAURUS_REX.get()
                                    && dna.getQuality() == null,
                            "tube lost its origin or kept fossil quality");
                });
    }

    /** Extracts an unidentified sample from the nearest species to Carboniferous taiga amber. */
    public static void theProcessorProcessesAmber(GameTestHelper helper) {
        var machine = ready(helper);
        machine.setItem(SLOT_INPUT, AmberItem.create(DepthBand.CARBONIFEROUS, BiomeGroup.TAIGA));
        afterRun(
                helper,
                machine,
                () -> {
                    DNAData sample = result(machine);
                    helper.assertValueEqual(
                            machine.countItem(ItemInit.TEST_TUBE_ITEM.get()), 1, "tubes");
                    helper.assertTrue(machine.getItem(SLOT_INPUT).isEmpty(), "amber consumed");
                    helper.assertValueEqual(sample.getState(), DnaState.UNIDENTIFIED, "state");
                    helper.assertValueEqual(sample.getSource(), DnaSource.AMBER, "source");
                    helper.assertValueEqual(
                            sample.getBiomeGroup(), BiomeGroup.TAIGA, "biome group");
                    var expectedSpecies =
                            SpeciesSelector.rollAmber(
                                    DepthBand.CARBONIFEROUS,
                                    BiomeGroup.TAIGA,
                                    0,
                                    FossilTable.current());
                    helper.assertValueEqual(
                            BuiltInRegistries.ENTITY_TYPE.getKey(sample.getEntityType()),
                            expectedSpecies,
                            "hidden species for this origin");
                    helper.assertTrue(sample.getVariant() == null, "amber has no variant");
                    // The raw yield lies from 0 up to the maximum. The tube holds it rounded
                    // (processor.rounding) and never below 1 %, so it is above 0.
                    double max =
                            NublarConfig.processorRounding()
                                    .apply(
                                            NublarConfig.amberMaxYieldPercent()
                                                    / 100
                                                    * (1 + NublarConfig.processorFilterBoost(1)));
                    helper.assertTrue(
                            sample.getDnaPercentage() > 0 && sample.getDnaPercentage() <= max,
                            "yield with a fresh iron filter");
                });
    }

    /** Checks every tooltip line and the display name on a machine-produced amber tube. */
    public static void anAmberTubeHidesItsSpecies(GameTestHelper helper) {
        var machine = ready(helper);
        machine.setItem(SLOT_INPUT, AmberItem.create(DepthBand.CRETACEOUS, BiomeGroup.DESERT));
        afterRun(
                helper,
                machine,
                () -> {
                    ItemStack tube = machine.getItem(OUTPUT_SLOT_START);
                    var name = Component.translatable("item.projectnublar.test_tube_unidentified");
                    var lines =
                            tube.getTooltipLines(
                                    Item.TooltipContext.of(helper.getLevel()),
                                    null,
                                    TooltipFlag.NORMAL);
                    helper.assertTrue(tube.getHoverName().equals(name), "unidentified tube name");
                    helper.assertTrue(
                            lines.size() == 2
                                    && lines.getFirst().getString().equals(name.getString())
                                    && lines.get(1).equals(result(machine).getFormattedDNA()),
                            "unexpected amber tooltip " + lines);
                });
    }

    /** Extracts a species from the loaded table without giving creative amber an origin. */
    public static void amberWithNoOriginStillGivesATube(GameTestHelper helper) {
        var machine = ready(helper);
        machine.setItem(SLOT_INPUT, new ItemStack(ItemInit.AMBER_ITEM.get()));
        afterRun(
                helper,
                machine,
                () -> {
                    DNAData sample = result(machine);
                    helper.assertValueEqual(sample.getState(), DnaState.UNIDENTIFIED, "state");
                    helper.assertValueEqual(sample.getSource(), DnaSource.AMBER, "source");
                    helper.assertTrue(
                            sample.getBiomeGroup() == null, "creative amber has no biome");
                    var species = BuiltInRegistries.ENTITY_TYPE.getKey(sample.getEntityType());
                    helper.assertTrue(
                            FossilTable.current().species().stream()
                                    .anyMatch(entry -> entry.species().equals(species)),
                            "hidden species in table");
                });
    }

    /** Checks both equal species shares and every unfiltered yield from origin-less amber. */
    public static void originlessAmberRollsBothSpeciesAndYield(GameTestHelper helper) {
        var previous = FossilTable.current();
        helper.assertTrue(previous.species().size() >= 2, "fixture needs two fossil species");
        var pair = previous.species().subList(0, 2);
        var first = pair.getFirst().species();
        var second = pair.getLast().species();
        var amber = new ItemStack(ItemInit.AMBER_ITEM.get());
        var random = RandomSource.create(0);
        var twin = RandomSource.create(0);
        int firstCount = 0;
        int rolls = 1_000;
        double maximum = 80;
        try {
            FossilTable.publish(
                    new FossilTable(pair, previous.bands(), previous.maxPeriodRarity()));
            for (int i = 0; i < rolls; i++) {
                DNAData sample = AmberItem.rollSample(amber, random, maximum);
                helper.assertTrue(sample != null, "two-species table must supply a sample");
                var species = BuiltInRegistries.ENTITY_TYPE.getKey(sample.getEntityType());
                if (first.equals(species)) {
                    firstCount++;
                } else {
                    helper.assertValueEqual(species, second, "other species from the fixture");
                }
                // Keep the twin at the yield draw after the independent species draw.
                twin.nextInt(pair.size());
                double expectedYield = AmberItem.rollYieldFraction(twin, maximum);
                helper.assertValueEqual(
                        sample.getDnaPercentage(), expectedYield, "yield on roll " + i);
            }
            helper.assertTrue(
                    Math.abs(firstCount - rolls / 2) <= 50,
                    "expected a 45–55% share for each species, first species count " + firstCount);
        } finally {
            FossilTable.publish(previous);
        }
        helper.succeed();
    }

    /** Accepts amber even while the fossil table is empty and waits for a species to roll. */
    public static void theInputSlotTakesAmber(GameTestHelper helper) {
        var machine = ready(helper);
        var amber = new ItemStack(ItemInit.AMBER_ITEM.get());
        var table = FossilTable.current();
        try {
            FossilTable.publish(FossilTable.EMPTY);
            helper.assertTrue(machine.canPlaceItem(SLOT_INPUT, amber), "input slot accepts amber");
            machine.setItem(SLOT_INPUT, amber);
            ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
            helper.assertTrue(ProcessorFixtures.noInput(machine), "empty table raises NO_INPUT");
            helper.assertValueEqual(ProcessorFixtures.progress(machine), 0, "idle progress");
            helper.assertTrue(
                    machine.getItem(SLOT_INPUT).is(ItemInit.AMBER_ITEM.get()), "amber kept");
        } finally {
            FossilTable.publish(table);
        }
        helper.succeed();
    }

    /** Refuses a tube carrying any sample component. */
    public static void theTubeSlotTakesOnlyAPlainTestTube(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        helper.assertTrue(machine.canPlaceItem(SLOT_TEST_TUBE, tube), "plain tube");
        new DNAData().saveTo(tube);
        helper.assertFalse(machine.canPlaceItem(SLOT_TEST_TUBE, tube), "DNA tube");
        tube.remove(DataComponentInit.DNA_DATA.get());
        tube.set(DataComponentInit.DINO_DATA.get(), new DinoData());
        helper.assertFalse(machine.canPlaceItem(SLOT_TEST_TUBE, tube), "dinosaur tube");
        tube.remove(DataComponentInit.DINO_DATA.get());
        tube.set(DataComponentInit.EMBRYO.get(), false);
        helper.assertFalse(machine.canPlaceItem(SLOT_TEST_TUBE, tube), "embryo component present");
        helper.succeed();
    }

    /** Checks the pristine fossil yield with an unused iron filter, after the config rounding. */
    public static void aPristineBoneOnANewIronFilterGives35Percent(GameTestHelper helper) {
        var machine = ready(helper);
        machine.setItem(SLOT_INPUT, fossil(FossilPiece.NECK));
        afterRun(
                helper,
                machine,
                () ->
                        helper.assertTrue(
                                Math.abs(result(machine).getDnaPercentage() - rounded(0.345))
                                        <= 1e-9,
                                "tube yield"));
    }

    /**
     * Checks the special-piece bonus for a pristine skull on a fresh iron filter, after the config
     * rounding.
     */
    public static void aPristineSkullGives52Percent(GameTestHelper helper) {
        var machine = ready(helper);
        machine.setItem(SLOT_INPUT, fossil(FossilPiece.TYRANNOSAURUS_SKULL));
        afterRun(
                helper,
                machine,
                () ->
                        helper.assertTrue(
                                Math.abs(result(machine).getDnaPercentage() - rounded(0.5175))
                                        <= 1e-9,
                                "tube yield"));
    }

    /**
     * D545: two pristine skulls run on one new iron filter. Both tubes hold a whole percent and
     * stack in the first grid slot.
     */
    public static void twoRunsOfOneFossilKindGiveWholePercentsThatStack(GameTestHelper helper) {
        int runs = 2;
        var machine = readyForRuns(helper, FossilPiece.TYRANNOSAURUS_SKULL, runs);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(
                    machine.getItem(OUTPUT_SLOT_START).getCount(), runs, "tubes in one stack");
            double percent = result(machine).getDnaPercentage() * 100;
            helper.assertTrue(
                    Math.abs(percent - Math.rint(percent)) <= 1e-9,
                    "whole percent, not " + percent);
        });
    }

    /**
     * D556: two pristine neck bones run on one new iron filter. Wear does not lower the boost, so
     * both tubes hold the same percent (34.5 % before the rounding, 35 % in whole percents) and
     * stack in the first grid slot. The filter still counts both runs. Before D556 the second tube
     * held 34 % and took a slot of its own.
     */
    public static void twoPristineNeckBonesOnANewIronFilterStack(GameTestHelper helper) {
        int runs = 2;
        var machine = readyForRuns(helper, FossilPiece.NECK, runs);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(
                    machine.getItem(OUTPUT_SLOT_START).getCount(), runs, "tubes in one stack");
            double yield = result(machine).getDnaPercentage();
            helper.assertTrue(Math.abs(yield - rounded(0.345)) <= 1e-9, "tube yield " + yield);
            helper.assertValueEqual(
                    machine.getItem(SLOT_FILTER).getDamageValue(), runs, "filter wear");
        });
    }

    /** Replaces a stack's old maximum with its tier's configured durability. */
    public static void theFilterTakesItsDurabilityFromTheConfig(GameTestHelper helper) {
        var filters = List.of(ItemInit.IRON_FILTER, ItemInit.GOLD_FILTER, ItemInit.DIAMOND_FILTER);
        var tiers = List.of("iron", "gold", "diamond");
        for (int i = 0; i < filters.size(); i++) {
            var machine = ready(helper, MASTER.east(4 * i), 250);
            ItemStack filter = new ItemStack(filters.get(i).get());
            String path = "processor.filter_durability." + tiers.get(i);
            ModConfigSpec.IntValue config = NublarConfig.SERVER_SPEC.getValues().get(path);
            int previous = config.getAsInt();
            int configured = filter.getMaxDamage() - 1;
            try {
                config.set(configured);
                machine.setItem(SLOT_FILTER, filter);
                ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
                ItemStack worn = machine.getItem(SLOT_FILTER);
                helper.assertValueEqual(worn.getDamageValue(), 1, "filter wear");
                helper.assertValueEqual(worn.getMaxDamage(), configured, path);
            } finally {
                config.set(previous);
            }
        }
        helper.succeed();
    }

    /** Breaks the iron filter on its last use and raises its fault. */
    public static void theLastRunOfAFilterBreaksIt(GameTestHelper helper) {
        var machine = ready(helper);
        machine.getItem(SLOT_FILTER).setDamageValue(149);
        machine.setChanged();
        afterRun(
                helper,
                machine,
                () -> {
                    helper.assertTrue(
                            machine.getItem(SLOT_FILTER).isEmpty(), "worn filter remains");
                    helper.assertTrue(
                            ProcessorFixtures.wrongFilter(machine), "missing filter fault");
                });
    }

    /**
     * Uses a filter worn beyond its configured limit for one last run, with its full boost (D556).
     */
    public static void aFilterOverItsConfigDurabilityBreaksAfterOneRun(GameTestHelper helper) {
        var machine = ready(helper);
        var filter = machine.getItem(SLOT_FILTER);
        int limit = NublarConfig.processorFilterDurability(1);
        filter.set(DataComponents.MAX_DAMAGE, limit + 2);
        filter.setDamageValue(limit + 1);
        machine.setChanged();
        afterRun(
                helper,
                machine,
                () -> {
                    helper.assertTrue(
                            Math.abs(result(machine).getDnaPercentage() - rounded(0.345)) <= 1e-9,
                            "worn yield");
                    helper.assertTrue(
                            machine.getItem(SLOT_FILTER).isEmpty(), "worn filter remains");
                    helper.assertTrue(
                            ProcessorFixtures.wrongFilter(machine), "missing filter fault");
                });
    }

    /** Keeps the dev filter intact and applies the full diamond boost, before the rounding. */
    public static void theDevFilterNeverWears(GameTestHelper helper) {
        var machine = ready(helper);
        machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.DEV_FILTER.get()));
        afterRun(
                helper,
                machine,
                () -> {
                    var filter = machine.getItem(SLOT_FILTER);
                    helper.assertTrue(
                            filter.is(ItemInit.DEV_FILTER.get()) && !filter.isDamageableItem(),
                            "dev filter");
                    helper.assertTrue(
                            Math.abs(result(machine).getDnaPercentage() - rounded(0.375)) <= 1e-9,
                            "dev yield");
                });
    }

    /** Checks the full run time at each chip tier before progress. */
    public static void eachChipTierSetsTheRunTime(GameTestHelper helper) {
        var machine = ready(helper);
        int[] times = {4800, 3600, 2400, 1200};
        for (int i = 0; i < times.length; i++) {
            machine.setItem(SLOT_CHIP_UPGRADE, chip(i));
            helper.assertValueEqual(machine.ticksLeft(), times[i], "run time at tier " + i);
        }
        helper.succeed();
    }

    /** Eight ticks of 32 leave six of the eight diamond ticks set by the test environment. */
    public static void aProcessorAt25PercentWithADiamondChipEndsAfter75PercentOfTheDiamondTime(
            GameTestHelper helper) {
        ModConfigSpec.IntValue base =
                NublarConfig.SERVER_SPEC.getValues().get("processor.base_run_time_ticks");
        int previous = base.getAsInt();
        try {
            base.set(32);
            var machine = ready(helper);
            payForExtraction(helper, machine, 8 * 20);
            helper.assertValueEqual(ProcessorFixtures.progress(machine), 8, "base ticks");
            machine.setItem(SLOT_CHIP_UPGRADE, chip(3));
            helper.assertValueEqual(machine.ticksLeft(), 6, "diamond ticks left");
            payForExtraction(helper, machine, 5 * 92);
            helper.assertValueEqual(machine.ticksLeft(), 1, "one paid tick left");
            helper.assertTrue(machine.getItem(OUTPUT_SLOT_START).isEmpty(), "early tube");
            payForExtraction(helper, machine, 92);
            helper.assertValueEqual(machine.getItem(OUTPUT_SLOT_START).getCount(), 1, "tube");
            helper.assertTrue(machine.getItem(SLOT_INPUT).isEmpty(), "unused fossil");
        } finally {
            base.set(previous);
        }
        helper.succeed();
    }

    // The fixture runs 20 server ticks with turbo off. Only the ticks with power can advance.
    private static void payForExtraction(
            GameTestHelper helper, ProcessorBlockEntity machine, int energy) {
        machine.getEnergyStorage().setEnergy(energy);
        ProcessorFixtures.runTurboCycle(helper.getLevel(), machine);
        helper.assertValueEqual(machine.getEnergyStorage().getEnergy(), 0, "unspent FE");
    }

    /** Two base ticks, two diamond ticks and three base ticks give thirteen base ticks. */
    public static void aHundredChipSwapsAndASaveGiveNoMoreProgressThanTheTicksThatPassed(
            GameTestHelper helper) {
        ProcessorBlockEntity[] machine = {ready(helper)};
        machine[0].getEnergyStorage().setEnergy(1000);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(ProcessorFixtures.progress(machine[0]), 2, "base"))
                .thenExecute(() -> {
                    swapChips(machine[0], 0, 49);
                    helper.assertValueEqual(ProcessorFixtures.progress(machine[0]), 1, "half tick");
                    var save = machine[0].saveWithFullMetadata(helper.getLevel().registryAccess());
                    machine[0] = reloadProcessor(helper, machine[0], save);
                    helper.getLevel().setBlockEntity(machine[0]);
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            swapChips(machine[0], 49, 100);
                            helper.assertValueEqual(
                                    ProcessorFixtures.progress(machine[0]), 10, "base");
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertValueEqual(
                                    ProcessorFixtures.progress(machine[0]), 13, "work");
                            helper.assertValueEqual(
                                    machine[0].getEnergyStorage().getEnergy(),
                                    1000 - 5 * 20 - 2 * 92,
                                    "FE after seven paid ticks");
                        })
                .thenSucceed();
    }

    private static void swapChips(ProcessorBlockEntity machine, int from, int to) {
        for (int swap = from; swap < to; swap++) {
            machine.setItem(SLOT_CHIP_UPGRADE, chip(swap % 2 == 0 ? 3 : 0));
        }
    }

    /** Checks all five capacities and preserves excess water after a downgrade. */
    public static void eachTankTierSetsTheCapacity(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        int[] capacities = {2000, 3000, 4000, 8000, 12_000};
        var tanks =
                List.of(
                        ItemInit.IRON_TANK_UPGRADE,
                        ItemInit.GOLD_TANK_UPGRADE,
                        ItemInit.DIAMOND_TANK_UPGRADE,
                        ItemInit.NETHERITE_TANK_UPGRADE);
        for (int tier = 0; tier < capacities.length; tier++) {
            if (tier > 0) {
                machine.setItem(SLOT_TANK_UPGRADE, new ItemStack(tanks.get(tier - 1).get()));
            }
            helper.assertValueEqual(machine.tankMb(), capacities[tier], "tank capacity");
        }
        var tank = machine.getFluidTank();
        tank.setFluid(0, Fluids.LAVA, 1000);
        helper.assertTrue(
                tank.isEmpty(0) && tank.getFluid(0) == Fluids.EMPTY,
                "non-water fluid stored through the tank setter");
        tank.fill(0, Fluids.WATER, 12_000, false);
        machine.removeItem(SLOT_TANK_UPGRADE, 1);
        helper.assertValueEqual(
                tank.fill(0, Fluids.WATER, 1000, false), 0, "overfull tank accepts water");
        helper.assertValueEqual(machine.waterMb(), 12_000, "stored water after downgrade");
        helper.succeed();
    }

    /** Checks that the tank slot accepts the Netherite Tank Upgrade. */
    public static void theTankSlotTakesANetheriteTank(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        helper.assertTrue(
                machine.canPlaceItem(
                        SLOT_TANK_UPGRADE, new ItemStack(ItemInit.NETHERITE_TANK_UPGRADE.get())),
                "netherite tank refused");
        helper.succeed();
    }

    /** Swaps the Diamond Tank for one held Netherite Tank and returns the old tank in survival. */
    public static void aRightClickInstallsANetheriteTank(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.setItem(SLOT_TANK_UPGRADE, new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item netherite = ItemInit.NETHERITE_TANK_UPGRADE.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(netherite, 2));

        helper.useBlock(MASTER, player);

        ItemStack installed = machine.getItem(SLOT_TANK_UPGRADE);
        helper.assertTrue(installed.is(netherite), "netherite tank not installed");
        helper.assertValueEqual(installed.getCount(), 1, "installed tanks");
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        helper.assertTrue(held.is(netherite), "wrong item left in hand");
        helper.assertValueEqual(held.getCount(), 1, "tanks left in hand");
        helper.assertValueEqual(
                player.getInventory().countItem(ItemInit.DIAMOND_TANK_UPGRADE.get()),
                1,
                "diamond tanks returned");
        helper.assertValueEqual(machine.tankMb(), 12_000, "upgraded capacity");
        helper.succeed();
    }

    /** Checks the tank item installed by the max-upgraded creative Processor. */
    public static void theMaxUpgradedProcessorHoldsANetheriteTank(GameTestHelper helper) {
        var machine = ProcessorFixtures.placeMaxUpgraded(helper, MASTER);
        helper.assertTrue(
                machine.getItem(SLOT_TANK_UPGRADE).is(ItemInit.NETHERITE_TANK_UPGRADE.get()),
                "missing netherite tank");
        helper.succeed();
    }

    /** Checks the same tiers and effects through both upgrade paths. */
    public static void anUpgradeInItsSlotEqualsARightClick(GameTestHelper helper) {
        var slots = ready(helper);
        var clicks = ready(helper, MASTER.east(4), 250);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int slot : List.of(SLOT_TANK_UPGRADE, SLOT_CHIP_UPGRADE)) {
            ItemStack upgrade =
                    slot == SLOT_TANK_UPGRADE
                            ? new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get())
                            : chip(1);
            slots.setItem(slot, upgrade.copy());
            player.setItemInHand(InteractionHand.MAIN_HAND, upgrade);
            helper.assertTrue(
                    clicks.installUpgrade(player, InteractionHand.MAIN_HAND), "install failed");
        }
        helper.assertValueEqual(slots.tier(0), clicks.tier(0), "tank tier");
        helper.assertValueEqual(slots.tier(1), clicks.tier(1), "chip tier");
        helper.assertValueEqual(slots.tankMb(), clicks.tankMb(), "capacity");
        helper.assertValueEqual(slots.ticksLeft(), clicks.ticksLeft(), "run time");
        helper.succeed();
    }

    /** Checks payment at exactly one run of water and one mB short. */
    public static void waterNeverGoesBelowZero(GameTestHelper helper) {
        var paid = ready(helper);
        var shortTank = ready(helper, MASTER.east(4), 249);
        int energy = shortTank.getEnergyStorage().getEnergy();
        afterRun(
                helper,
                paid,
                () -> {
                    helper.assertValueEqual(paid.waterMb(), 0, "water at run end");
                    helper.assertValueEqual(shortTank.waterMb(), 249, "short tank changed");
                    helper.assertValueEqual(
                            ProcessorFixtures.progress(shortTank), 0, "unpaid progress");
                    helper.assertValueEqual(
                            shortTank.getEnergyStorage().getEnergy(), energy, "idle energy");
                    helper.assertTrue(ProcessorFixtures.noInput(shortTank), "missing water fault");
                });
    }

    /** Checks idle energy and measures consecutive working ticks at each chip tier. */
    public static void theProcessorDrawsPowerOnlyWhileItRuns(GameTestHelper helper) {
        int[] draws = {20, 28, 44, 92};
        var machines = new ProcessorBlockEntity[draws.length];
        int[] energy = new int[draws.length];
        for (int i = 0; i < draws.length; i++) {
            machines[i] = ProcessorFixtures.place(helper, MASTER.east(4 * i));
            machines[i].setItem(SLOT_CHIP_UPGRADE, chip(i));
            energy[i] = machines[i].getEnergyStorage().getEnergy();
        }
        var sequence =
                helper.startSequence()
                        .thenIdle(2)
                        .thenExecute(() -> {
                            for (int i = 0; i < draws.length; i++) {
                                helper.assertValueEqual(
                                        machines[i].getEnergyStorage().getEnergy(),
                                        energy[i],
                                        "idle energy");
                                load(machines[i], 250);
                            }
                        });
        for (int tick = 0; tick < 3; tick++) {
            sequence.thenIdle(1)
                    .thenExecute(() -> {
                        for (int i = 0; i < draws.length; i++) {
                            helper.assertValueEqual(
                                    machines[i].powerDraw(), draws[i], "rated draw");
                            helper.assertValueEqual(
                                    energy[i] - machines[i].getEnergyStorage().getEnergy(),
                                    draws[i],
                                    "paid tick");
                            energy[i] = machines[i].getEnergyStorage().getEnergy();
                        }
                    });
        }
        sequence.thenSucceed();
    }

    /** Checks the synced look while idle, then after a working Processor loses power. */
    public static void aPoweredProcessorIsNotDarkAndAnUnpoweredOneIs(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(machine.isPowered(), "waiting for charge"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            !machine.isActive() && !machine.isDark(), "charged idle look");
                    ProcessorFixtures.roundTrip(helper, machine);
                    load(machine, NublarConfig.processorWaterPerRunMb());
                })
                .thenWaitUntil(() -> helper.assertTrue(machine.isActive(), "waiting for work"))
                .thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> helper.assertTrue(machine.isDark(), "waiting for power fault"))
                .thenExecute(() -> {
                    helper.assertTrue(!machine.isPowered() && !machine.isActive(), "stalled look");
                    ProcessorFixtures.roundTrip(helper, machine);
                })
                .thenSucceed();
    }

    /** Counts the server sound edges across consecutive turbo runs and a power outage. */
    public static void eachProcessorStatePlaysItsOwnSoundEvent(GameTestHelper helper) {
        int inputs = 3;
        var machine = ready(helper, MASTER, inputs * NublarConfig.processorWaterPerRunMb());
        machine.setItem(SLOT_INPUT, machine.getItem(SLOT_INPUT).copyWithCount(inputs));
        machine.setItem(SLOT_TEST_TUBE, machine.getItem(SLOT_TEST_TUBE).copyWithCount(inputs));
        ProcessorFixtures.checkSoundEvents(helper, machine);
        var sequence =
                helper.startSequence()
                        .thenWaitUntil(() -> helper.assertTrue(machine.isActive(), "work started"))
                        .thenExecute(() -> assertSounds(helper, machine, 1, 0, 0))
                        .thenIdle(1)
                        .thenExecute(() -> assertSounds(helper, machine, 1, 0, 0));
        for (int run = 1; run < inputs; run++) {
            int completed = run;
            sequence.thenWaitUntil(() ->
                            helper.assertValueEqual(
                                    machine.getItem(SLOT_TEST_TUBE).getCount(),
                                    inputs - completed,
                                    "tubes remaining"))
                    .thenExecute(() -> assertSounds(helper, machine, 1, completed, 0));
        }
        sequence.thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> helper.assertTrue(machine.isDark(), "power lost"))
                .thenExecute(() -> assertSounds(helper, machine, 1, inputs - 1, 1))
                .thenIdle(1)
                .thenExecute(() -> {
                    helper.assertTrue(!machine.isActive(), "work loop stopped");
                    assertSounds(helper, machine, 1, inputs - 1, 1);
                })
                .thenSucceed();
    }

    private static void assertSounds(
            GameTestHelper helper,
            ProcessorBlockEntity machine,
            int starts,
            int finishes,
            int powerDowns) {
        helper.assertValueEqual(machine.startSounds(), starts, "start events");
        helper.assertValueEqual(machine.finishedSounds(), finishes, "finished events");
        helper.assertValueEqual(machine.powerDownSounds(), powerDowns, "power-down events");
    }

    /** Holds partial progress throughout an outage and resumes on power. */
    public static void noPowerPausesTheRunAndKeepsItsProgress(GameTestHelper helper) {
        var machine = ready(helper);
        int[] progress = {0};
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    progress[0] = ProcessorFixtures.progress(machine);
                    helper.assertTrue(progress[0] > 0, "run never started");
                    machine.getEnergyStorage().setEnergy(0);
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(ProcessorFixtures.noPower(machine), "power fault"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            ProcessorFixtures.progress(machine), progress[0], "paused progress");
                    machine.getEnergyStorage().setEnergy(1000);
                })
                .thenIdle(1)
                .thenExecute(() ->
                        helper.assertValueEqual(
                                ProcessorFixtures.progress(machine),
                                progress[0] + 1,
                                "resumed progress"))
                .thenSucceed();
    }

    /** Raises the filter fault with the other inputs present. */
    public static void noFilterRaisesWrongFilter(GameTestHelper helper) {
        var machine = ready(helper);
        machine.removeItem(SLOT_FILTER, 1);
        helper.succeedWhen(() ->
                helper.assertTrue(ProcessorFixtures.wrongFilter(machine), "missing filter fault"));
    }

    /** Clears the synced clock and menu bar when the player takes every fossil halfway through. */
    public static void emptyingTheFossilSlotClearsTheProgress(GameTestHelper helper) {
        var machine = readyForRuns(helper, FossilPiece.NECK, 2);
        int halfway = machine.ticksLeft() / 2;
        var menu = machine.menuData();
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                ProcessorFixtures.progress(machine), halfway, "run"))
                .thenExecute(() -> {
                    helper.assertTrue(machine.clock(0).running(), "clock never started");
                    helper.assertTrue(menu.get(ProcessorMenu.DATA_FIRST_TASK) > 0, "empty bar");
                    machine.removeItem(SLOT_INPUT, machine.getItem(SLOT_INPUT).getCount());
                    helper.assertValueEqual(ProcessorFixtures.progress(machine), 0, "progress");
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    var clock = machine.clock(0);
                    helper.assertFalse(clock.running(), "clock still running");
                    helper.assertValueEqual(clock.ticksAtEdge(), 0, "stopped clock");
                    ProcessorFixtures.roundTrip(helper, machine);
                    helper.assertValueEqual(menu.get(ProcessorMenu.DATA_FIRST_TASK), 0, "menu bar");
                    machine.setItem(SLOT_INPUT, fossil(FossilPiece.NECK));
                    helper.assertValueEqual(ProcessorFixtures.progress(machine), 0, "new run");
                })
                .thenIdle(1)
                .thenExecute(() ->
                        helper.assertValueEqual(
                                ProcessorFixtures.progress(machine), 1, "first tick"))
                .thenSucceed();
    }

    /** Keeps the run when only the number of fossils changes. */
    public static void takingOneFossilOfAStackKeepsTheProgress(GameTestHelper helper) {
        var machine = readyForRuns(helper, FossilPiece.NECK, 2);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    int progress = ProcessorFixtures.progress(machine);
                    helper.assertTrue(progress > 0, "run never started");
                    machine.removeItem(SLOT_INPUT, 1);
                    helper.assertValueEqual(machine.getItem(SLOT_INPUT).getCount(), 1, "fossils");
                    helper.assertValueEqual(ProcessorFixtures.progress(machine), progress, "run");
                })
                .thenSucceed();
    }

    /** Starts a fresh run for another piece of the same species, even without an empty slot. */
    public static void anotherFossilClearsTheProgress(GameTestHelper helper) {
        var machine = ready(helper);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(ProcessorFixtures.progress(machine) > 0, "run never started");
                    machine.setItem(SLOT_INPUT, fossil(FossilPiece.TYRANNOSAURUS_SKULL));
                    helper.assertValueEqual(ProcessorFixtures.progress(machine), 0, "swapped run");
                })
                .thenSucceed();
    }

    /** Leaves an idle Processor clear of input faults, with or without a filter. */
    public static void anEmptyFossilSlotRaisesNoInputIssue(GameTestHelper helper) {
        var machine = ready(helper);
        machine.removeItem(SLOT_INPUT, 1);
        var unfiltered = ready(helper, MASTER.east(4), NublarConfig.processorWaterPerRunMb());
        unfiltered.removeItem(SLOT_INPUT, 1);
        unfiltered.removeItem(SLOT_FILTER, 1);
        helper.succeedWhen(() -> {
            helper.assertTrue(ProcessorFixtures.wrongFilter(unfiltered), "missing filter");
            helper.assertFalse(ProcessorFixtures.noInput(unfiltered), "no waiting fossil");
            helper.assertValueEqual(machine.issueMask(), 0, "idle issues");
        });
    }

    /** Raises the input fault only when a fossil waits for water or a tube. */
    public static void aMissingWaterOrTubeRaisesNoInput(GameTestHelper helper) {
        var water = ready(helper, MASTER, 0);
        var fossil = ready(helper, MASTER.east(4), 250);
        fossil.removeItem(SLOT_INPUT, 1);
        var tube = ready(helper, MASTER.east(8), 250);
        tube.removeItem(SLOT_TEST_TUBE, 1);
        helper.succeedWhen(() -> {
            helper.assertTrue(ProcessorFixtures.noInput(water), "missing water");
            helper.assertFalse(ProcessorFixtures.noInput(fossil), "no waiting fossil");
            helper.assertTrue(ProcessorFixtures.noInput(tube), "missing tube");
        });
    }

    /** Transfers one full bucket to the tank. */
    public static void aWaterBucketFillsTheTankAndComesBackEmpty(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.setItem(SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(machine.waterMb(), 1000, "water from bucket");
            helper.assertTrue(machine.getItem(SLOT_WATER).is(Items.BUCKET), "empty bucket");
        });
    }

    /** Waits until completing the run makes room for a whole bucket. */
    public static void aBucketThatDoesNotFitWaits(GameTestHelper helper) {
        var machine = ready(helper, MASTER, 1250);
        machine.setItem(SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(machine.getItem(SLOT_WATER).is(Items.WATER_BUCKET), "bucket taken early");
        afterRun(
                helper,
                machine,
                () -> {
                    helper.assertValueEqual(machine.waterMb(), 2000, "bucket after run end");
                    helper.assertTrue(
                            machine.getItem(SLOT_WATER).is(Items.BUCKET), "empty bucket after run");
                });
    }

    /** Checks all four machine-specific menu data values during a run. */
    public static void theMenuSyncsWaterAndTime(GameTestHelper helper) {
        var machine = ready(helper);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        Services.PLATFORM.openMenu(player, machine, machine.getBlockPos());
        var menu = (ProcessorMenu) player.containerMenu;
        var client =
                new ProcessorMenu(
                        menu.containerId,
                        helper.makeMockPlayer(GameType.SURVIVAL).getInventory(),
                        machine.getBlockPos());
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    menu.broadcastChanges();
                    var connection =
                            (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
                    for (var packet : connection.sent()) {
                        if (packet instanceof ClientboundContainerSetDataPacket data
                                && data.getContainerId() == menu.containerId) {
                            var wire = new FriendlyByteBuf(Unpooled.buffer());
                            try {
                                ClientboundContainerSetDataPacket.STREAM_CODEC.encode(wire, data);
                                var read =
                                        ClientboundContainerSetDataPacket.STREAM_CODEC.decode(wire);
                                client.setData(read.getId(), read.getValue());
                            } finally {
                                wire.release();
                            }
                        }
                    }
                    helper.assertTrue(machine.ticksLeft() < 4800, "run has progressed");
                    for (var copy : List.of(menu, client)) {
                        helper.assertValueEqual(copy.waterMb(), 250, "water");
                        helper.assertValueEqual(copy.tankMb(), 2000, "capacity");
                        helper.assertValueEqual(copy.waterPerRunMb(), 250, "water per run");
                        helper.assertValueEqual(copy.ticksLeft(), machine.ticksLeft(), "time left");
                    }
                })
                .thenSucceed();
    }

    /** Uses one dye on each cell and keeps the second dye when the colour is the same. */
    public static void aDyeColoursAProcessorAndOpensNoScreen(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        List<BlockPos> cells = ProcessorFixtures.cells(machine, MASTER);
        for (int i = 0; i < cells.size(); i++) {
            BlockPos cell = cells.get(i);
            DyeColor colour = i % 2 == 0 ? DyeColor.RED : DyeColor.BLUE;
            dyeProcessor(helper, machine, player, cell, colour);

            helper.useBlock(cell, player);
            helper.assertTrue(machine.dye().body() == colour, "colour changed at " + cell);
            assertHandAndMenu(helper, player, Items.DYE.pick(colour), 1);
        }
        helper.succeed();
    }

    /** Keeps the root tank, nested body colour and unknown fields through a chunk save. */
    public static void theProcessorKeepsItsColourAndItsWaterAcrossAReload(GameTestHelper helper) {
        var machine = ready(helper, MASTER, 750);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        dyeProcessor(helper, machine, player, MASTER.above(), DyeColor.BLUE);
        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = machine.saveWithFullMetadata(registries);
        helper.assertTrue(saved.contains("tank"), "missing root tank");
        helper.assertTrue(!saved.contains(DYE_KEY), "body colour at the root");
        CompoundTag added = saved.getCompoundOrEmpty(ADDED);
        helper.assertValueEqual(added.getStringOr(DYE_KEY, ""), "blue", "saved colour");
        added.putString("future_field", "keep");

        var copy = reloadProcessor(helper, machine, saved);
        helper.assertTrue(copy.dye().body() == DyeColor.BLUE, "lost blue dye on reload");
        helper.assertValueEqual(copy.waterMb(), 750, "water after reload");
        CompoundTag again = copy.saveWithFullMetadata(registries).getCompoundOrEmpty(ADDED);
        helper.assertValueEqual(again.getStringOr("future_field", ""), "keep", "unknown field");
        helper.succeed();
    }

    /** Loads a save with the original tank and no extra compound. */
    public static void aProcessorSavedBeforeTheDyeLoadsWithItsWaterAndNoColour(
            GameTestHelper helper) {
        var machine = ready(helper, MASTER, 500);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        dyeProcessor(helper, machine, player, MASTER, DyeColor.RED);
        CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(saved.contains("tank"), "missing original tank");
        saved.remove(ADDED);

        var copy = reloadProcessor(helper, machine, saved);
        helper.assertTrue(copy.dye().isNone(), "an old save gave the Processor a colour");
        helper.assertValueEqual(copy.waterMb(), 500, "water from the old save");
        helper.succeed();
    }

    /** Clears the colour on the machine and in its save and keeps the wet sponge. */
    public static void aWetSpongeClearsTheProcessor(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        dyeProcessor(helper, machine, player, MASTER, DyeColor.RED);
        var registries = helper.getLevel().registryAccess();
        CompoundTag before = machine.saveWithFullMetadata(registries);
        helper.assertTrue(before.getCompoundOrEmpty(ADDED).contains(DYE_KEY), "no saved dye");
        var client = new ProcessorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        ProcessorFixtures.dyeRoundTrip(helper, machine, client);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WET_SPONGE));
        helper.useBlock(MASTER.above(), player);
        assertHandAndMenu(helper, player, Items.WET_SPONGE, 1);
        helper.assertTrue(machine.dye().isNone(), "the sponge left a colour");
        CompoundTag after = machine.saveWithFullMetadata(registries);
        helper.assertTrue(!after.getCompoundOrEmpty(ADDED).contains(DYE_KEY), "saved dye remains");
        ProcessorFixtures.dyeRoundTrip(helper, machine, client);
        helper.succeed();
    }

    /** Uses a dye on a complete machine, then keeps the remaining dye on a bare base. */
    public static void anUnfinishedProcessorTakesNoDye(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        dyeProcessor(helper, machine, player, MASTER, DyeColor.RED);
        BlockPos second = MASTER.offset(4, 0, 0);
        var base = ProcessorFixtures.placeParts(helper, second, 1);

        helper.useBlock(second, player);
        helper.assertTrue(base.dye().isNone(), "the unfinished Processor took a colour");
        helper.assertValueEqual(ProcessorFixtures.parts(base), 1, "parts after the dye");
        assertHandAndMenu(helper, player, Items.DYE.pick(DyeColor.RED), 1);
        helper.succeed();
    }

    private static void dyeProcessor(
            GameTestHelper helper,
            ProcessorBlockEntity machine,
            Player player,
            BlockPos cell,
            DyeColor colour) {
        Item dye = Items.DYE.pick(colour);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(dye, 2));
        helper.useBlock(cell, player);
        helper.assertTrue(machine.dye().body() == colour, "expected " + colour + " at " + cell);
        assertHandAndMenu(helper, player, dye, 1);
    }

    private static void assertHandAndMenu(
            GameTestHelper helper, Player player, Item item, int count) {
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(held.getItem() == item, "wrong item in hand after use of " + item);
        helper.assertValueEqual(held.getCount(), count, "items left in hand");
        helper.assertTrue(
                player.containerMenu == player.inventoryMenu, "opened a menu with " + item);
    }

    private static ProcessorBlockEntity reloadProcessor(
            GameTestHelper helper, ProcessorBlockEntity machine, CompoundTag saved) {
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        machine.getBlockPos(),
                        machine.getBlockState(),
                        saved,
                        helper.getLevel().registryAccess());
        if (!(loaded instanceof ProcessorBlockEntity copy)) {
            throw helper.assertionException(Component.literal("Processor loaded as " + loaded));
        }
        return copy;
    }

    /** Restores water and progress, holds the run for a tube and clears it for a lost fossil. */
    public static void theTankAndTheProgressSurviveSaveAndLoad(GameTestHelper helper) {
        var machine = ready(helper);
        int[] saved = new int[1];
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    var registries = helper.getLevel().registryAccess();
                    var copy =
                            (ProcessorBlockEntity)
                                    BlockEntity.loadStatic(
                                            machine.getBlockPos(),
                                            machine.getBlockState(),
                                            machine.saveWithFullMetadata(registries),
                                            registries);
                    helper.assertTrue(
                            copy != null
                                    && copy.waterMb() == 250
                                    && copy.ticksLeft() < 4800
                                    && copy.ticksLeft() == machine.ticksLeft(),
                            "loaded water and progress");
                    saved[0] = ProcessorFixtures.progress(machine);
                    helper.getLevel().setBlockEntity(copy);
                    copy.removeItem(SLOT_TEST_TUBE, 1);
                    helper.assertValueEqual(ProcessorFixtures.progress(copy), saved[0], "no tube");
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    var loaded = helper.getBlockEntity(MASTER, ProcessorBlockEntity.class);
                    helper.assertValueEqual(
                            ProcessorFixtures.progress(loaded), saved[0], "paused progress");
                    loaded.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    var loaded = helper.getBlockEntity(MASTER, ProcessorBlockEntity.class);
                    helper.assertValueEqual(
                            ProcessorFixtures.progress(loaded), saved[0] + 1, "resumed progress");
                    loaded.removeItem(SLOT_INPUT, 1);
                    helper.assertValueEqual(ProcessorFixtures.progress(loaded), 0, "no fossil");
                })
                .thenSucceed();
    }

    /** Checks the rendered state of a working upgraded Processor. */
    public static void theProcessorUpdateTagRoundTrips(GameTestHelper helper) {
        var machine = ready(helper);
        machine.setItem(SLOT_TANK_UPGRADE, new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get()));
        machine.setItem(SLOT_CHIP_UPGRADE, chip(1));
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> ProcessorFixtures.roundTrip(helper, machine))
                .thenSucceed();
    }

    /** Keeps the renderer and sends no updates over one hundred settled idle ticks. */
    public static void anIdleProcessorStaysOnItsRendererAndSendsNothing(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        int[] syncs = {0};
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> syncs[0] = machine.syncsSent())
                .thenIdle(100)
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.syncsSent(), syncs[0], "idle updates");
                    helper.assertTrue(ProcessorFixtures.animated(machine), "idle renderer");
                })
                .thenSucceed();
    }

    /** Feeds the master through each of its twelve cells. */
    public static void aGeneratorOnAnyCellFillsTheProcessor(GameTestHelper helper) {
        ProcessorFixtures.checkGeneratorAtEachCell(helper, MASTER);
    }

    private static ItemStack chip(int tier) {
        return tier == 0
                ? ItemStack.EMPTY
                : new ItemStack(
                        List.of(
                                        ItemInit.IRON_COMPUTER_CHIP,
                                        ItemInit.GOLD_COMPUTER_CHIP,
                                        ItemInit.DIAMOND_COMPUTER_CHIP)
                                .get(tier - 1)
                                .get());
    }

    private static ProcessorBlockEntity ready(GameTestHelper helper) {
        return ready(helper, MASTER, 250);
    }

    private static ProcessorBlockEntity ready(GameTestHelper helper, BlockPos pos, int water) {
        var machine = ProcessorFixtures.place(helper, pos);
        load(machine, water);
        return machine;
    }

    /** Loads a new iron filter and enough fossils, tubes and water for that many runs. */
    private static ProcessorBlockEntity readyForRuns(
            GameTestHelper helper, FossilPiece piece, int runs) {
        var machine = ready(helper, MASTER, runs * NublarConfig.processorWaterPerRunMb());
        machine.setItem(SLOT_INPUT, fossil(piece).copyWithCount(runs));
        machine.setItem(SLOT_TEST_TUBE, machine.getItem(SLOT_TEST_TUBE).copyWithCount(runs));
        return machine;
    }

    private static void load(ProcessorBlockEntity machine, int water) {
        machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
        machine.setItem(SLOT_INPUT, fossil(FossilPiece.NECK));
        machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        machine.getFluidTank().fill(0, Fluids.WATER, water, false);
    }

    private static ItemStack fossil(FossilPiece piece) {
        return FossilItem.create(
                EntityInit.TYRANNOSAURUS_REX.getId(), piece, Quality.PRISTINE, BiomeGroup.DESERT);
    }

    /** Returns an exact yield as the Processor stores it: rounded by {@code processor.rounding}. */
    private static double rounded(double yield) {
        return NublarConfig.processorRounding().apply(yield);
    }

    private static DNAData result(ProcessorBlockEntity machine) {
        return DNAData.fromStack(machine.getItem(OUTPUT_SLOT_START));
    }

    private static void afterRun(
            GameTestHelper helper, ProcessorBlockEntity machine, Runnable check) {
        helper.succeedWhen(() -> {
            helper.assertTrue(
                    machine.getItem(OUTPUT_SLOT_START).has(DataComponentInit.DNA_DATA.get()),
                    "waiting for DNA tube");
            check.run();
        });
    }
}
