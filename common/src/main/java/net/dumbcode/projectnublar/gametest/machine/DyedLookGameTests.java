package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.ray;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.tool;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;

/** The server selects the model after a dye, a wash, a load or a placement. */
public final class DyedLookGameTests {
    private static final BlockPos SEQUENCER = new BlockPos(6, 1, 6);
    private static final BlockPos PRINTER = new BlockPos(12, 1, 6);
    private static final BlockPos GENERATOR = new BlockPos(6, 1, 12);
    private static final MachineDye RED = new MachineDye(DyeColor.RED, null);
    private static final MachineDye BLUE_GLASS = new MachineDye(null, DyeColor.BLUE);

    private DyedLookGameTests() {}

    /** Body paint alone and glass colour alone each keep the renderer after power-up. */
    public static void aDyedSequencerAndEggPrinterKeepTheirRendererAtRest(GameTestHelper helper) {
        var sequencer = SequencerGameTests.placeAssembled(helper, SEQUENCER);
        var printer = EggPrinterFixtures.place(helper, PRINTER);
        var player = makeMenuPlayer(helper, PRINTER);
        dyeBody(helper, SEQUENCER);
        tool(
                helper,
                player,
                ray(helper, printer, player, 0.25, 0.75),
                Items.DYE.pick(DyeColor.BLUE),
                2,
                1);
        helper.startSequence()
                .thenExecuteAfter(
                        25,
                        () -> {
                            checkLook(helper, sequencer, RED, true);
                            checkLook(helper, printer, BLUE_GLASS, true);
                            tool(
                                    helper,
                                    player,
                                    ray(helper, printer, player, 0.25, 0.75),
                                    Items.WET_SPONGE,
                                    1,
                                    1);
                            dyeBody(helper, PRINTER);
                        })
                .thenExecuteAfter(10, () -> checkLook(helper, printer, RED, true))
                .thenSucceed();
    }

    /** Without either colour, both masters return to their static model. */
    public static void aMachineWithNoDyeGoesToItsIdleModel(GameTestHelper helper) {
        var sequencer = SequencerGameTests.placeAssembled(helper, SEQUENCER);
        var printer = EggPrinterFixtures.place(helper, PRINTER);
        helper.startSequence()
                .thenExecuteAfter(
                        25,
                        () -> {
                            checkLook(helper, sequencer, MachineDye.NONE, false);
                            checkLook(helper, printer, MachineDye.NONE, false);
                        })
                .thenSucceed();
    }

    /** Washing the last colour restores both idle models without consuming the sponge. */
    public static void aWetSpongeBringsTheIdleModelBack(GameTestHelper helper) {
        var sequencer = SequencerGameTests.placeAssembled(helper, SEQUENCER);
        var printer = EggPrinterFixtures.place(helper, PRINTER);
        helper.startSequence()
                .thenExecuteAfter(
                        25,
                        () -> {
                            checkLook(helper, sequencer, MachineDye.NONE, false);
                            checkLook(helper, printer, MachineDye.NONE, false);
                            dyeBody(helper, SEQUENCER);
                            dyeBody(helper, PRINTER);
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            checkLook(helper, sequencer, RED, true);
                            checkLook(helper, printer, RED, true);
                            wash(helper, SEQUENCER);
                            wash(helper, PRINTER);
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            checkLook(helper, sequencer, MachineDye.NONE, false);
                            checkLook(helper, printer, MachineDye.NONE, false);
                        })
                .thenSucceed();
    }

    private static void checkLook(
            GameTestHelper helper, MachineBlockEntity machine, MachineDye dye, boolean animated) {
        var state = machine.getBlockState();
        helper.assertTrue(machine.isAssembled() && !machine.isActive(), "expected idle machine");
        helper.assertValueEqual(machine.dye(), dye, "colours");
        helper.assertValueEqual(state.getValue(MachineBlock.ANIMATED), animated, "renderer");
        var states = state.getBlock().getStateDefinition().getPossibleStates();
        helper.assertValueEqual(states.size(), 496, "states");
    }

    private static void dyeBody(GameTestHelper helper, BlockPos pos) {
        var player = makeMenuPlayer(helper, pos);
        SequencerDyeGameTests.dye(helper, player, pos, DyeColor.RED, 1);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "unused red dye");
    }

    private static void wash(GameTestHelper helper, BlockPos pos) {
        ServerPlayer player = makeMenuPlayer(helper, pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WET_SPONGE));
        helper.assertTrue(use(helper, player, pos, Direction.NORTH).consumesAction(), "wash");
        assertStack(helper, player.getMainHandItem(), Items.WET_SPONGE, 1, "wet sponge");
    }

    /** The frame follows the colour, including a save restored over a plain state. */
    public static void aBasicGeneratorSetsAndClearsDyedWithItsDye(GameTestHelper helper) {
        var block = BlockInit.BASIC_GENERATOR.get();
        var states = block.getStateDefinition().getPossibleStates();
        helper.assertValueEqual(states.size(), 16, "states");
        helper.setBlock(GENERATOR, block);
        var generator = helper.getBlockEntity(GENERATOR, GeneratorBlockEntity.class);
        checkGenerator(helper, MachineDye.NONE, false);
        dyeBody(helper, GENERATOR);
        checkGenerator(helper, RED, true);
        var registries = helper.getLevel().registryAccess();
        var saved = generator.saveWithoutMetadata(registries);
        wash(helper, GENERATOR);
        checkGenerator(helper, MachineDye.NONE, false);
        try (var reporter =
                new ProblemReporter.ScopedCollector(generator.problemPath(), Constants.LOG)) {
            generator.loadWithComponents(TagValueInput.create(reporter, registries, saved));
        }
        helper.startSequence()
                .thenExecuteAfter(2, () -> checkGenerator(helper, RED, true))
                .thenSucceed();
    }

    /** A survival placement consumes the item and selects the painted frame immediately. */
    public static void aDyedBasicGeneratorItemPlacesADyedBlock(GameTestHelper helper) {
        var stack = new ItemStack(BlockInit.BASIC_GENERATOR.get());
        stack.set(DataComponentInit.BODY_DYE.get(), DyeColor.RED);
        DyedItemGameTests.useItem(
                helper, makeMenuPlayer(helper, GENERATOR), GENERATOR.below(), stack);
        checkGenerator(helper, RED, true);
        helper.succeed();
    }

    private static void checkGenerator(GameTestHelper helper, MachineDye dye, boolean dyed) {
        var generator = helper.getBlockEntity(GENERATOR, GeneratorBlockEntity.class);
        helper.assertValueEqual(generator.dye(), dye, "frame colour");
        var state = helper.getBlockState(GENERATOR);
        // Read by name: an import of the block package would close a package cycle.
        var model = state.getBlock().getStateDefinition().getProperty("dyed");
        helper.assertTrue(model != null, "no dyed state");
        helper.assertTrue(state.getValue(model).equals(dyed), "frame model");
    }
}
