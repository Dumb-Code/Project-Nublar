package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** Framework placement, power and synchronization helpers shared by Processor tests. */
public final class ProcessorFixtures {
    private ProcessorFixtures() {
        throw new AssertionError("No instances");
    }

    /** Uses the assembled creative item on the floor below the requested master. */
    public static ProcessorBlockEntity place(GameTestHelper helper, BlockPos master) {
        return placeWithItem(helper, master, BlockInit.PROCESSOR_MACHINE.assembledItem().get());
    }

    /** Uses the max-upgraded creative item on the floor below the requested master. */
    public static ProcessorBlockEntity placeMaxUpgraded(GameTestHelper helper, BlockPos master) {
        return placeWithItem(helper, master, BlockInit.PROCESSOR_MACHINE.maxUpgradedItem().get());
    }

    private static ProcessorBlockEntity placeWithItem(
            GameTestHelper helper, BlockPos master, Item item) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setYRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        MachineFrameworkGameTests.use(helper, player, master.below(), Direction.UP);
        return helper.getBlockEntity(master, ProcessorBlockEntity.class);
    }

    /** Places a north-facing assembled fixture directly in the client test's server world. */
    public static ProcessorBlockEntity place(ServerLevel level, BlockPos master) {
        var registration = BlockInit.PROCESSOR_MACHINE;
        var definition = registration.definition();
        var state =
                registration
                        .block()
                        .get()
                        .defaultBlockState()
                        .setValue(MachineBlock.FACING, Direction.NORTH)
                        .setValue(MachineBlock.PARTS, definition.fullPartsMask());
        level.setBlockAndUpdate(master, state);
        var part =
                registration
                        .partBlock()
                        .get()
                        .defaultBlockState()
                        .setValue(MachinePartBlock.FACING, Direction.NORTH);
        for (int i = 1; i < definition.cellCount(); i++) {
            var offset = definition.cellOffset(i);
            level.setBlockAndUpdate(
                    master.offset(-offset.getX(), offset.getY(), offset.getZ()),
                    part.setValue(MachinePartBlock.CELL, i));
        }
        return (ProcessorBlockEntity) level.getBlockEntity(master);
    }

    /** Builds the first parts in order through a survival player's item use. */
    public static ProcessorBlockEntity placeParts(
            GameTestHelper helper, BlockPos master, int count) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < count; i++) {
            usePart(helper, master, player, i);
        }
        return helper.getBlockEntity(master, ProcessorBlockEntity.class);
    }

    /** Uses a single part, leaving the resulting stack in the player's hand. */
    public static void usePart(GameTestHelper helper, BlockPos master, Player player, int part) {
        player.setYRot(0);
        player.setItemInHand(
                InteractionHand.MAIN_HAND,
                new ItemStack(BlockInit.PROCESSOR_MACHINE.partItems().get(part).get()));
        MachineFrameworkGameTests.use(
                helper,
                player,
                part == ProcessorMachine.BASE ? master.below() : master,
                Direction.UP);
    }

    /** Places a Creative Generator against the east side of the master. */
    public static void power(GameTestHelper helper, BlockPos master) {
        MachineFrameworkGameTests.placeCreativeGenerator(helper, master);
    }

    /** Selects turbo speed for a scripted Processor stage. */
    public static void turbo(boolean on) {
        MachineTurbo.set(on);
    }

    /** Advances one turbo run while the calling test holds a temporary config value. */
    public static void runTurboCycle(ServerLevel level, ProcessorBlockEntity machine) {
        for (int tick = 0; tick < MachineTurbo.RUN_TIME_TICKS; tick++) {
            AllowedTick.allow(machine, level);
            MachineBlockEntity.serverTick(
                    level, machine.getBlockPos(), machine.getBlockState(), machine);
        }
    }

    /** Checks the registered sound used by each server edge and the client work loop. */
    public static void checkSoundEvents(GameTestHelper helper, ProcessorBlockEntity machine) {
        var sounds = machine.definition().sounds();
        checkSound(helper, sounds.start(), "start");
        checkSound(helper, sounds.loop(), "run");
        checkSound(helper, sounds.finished(), "finished");
        checkSound(helper, sounds.powerDown(), "power_down");
    }

    private static void checkSound(
            GameTestHelper helper, @Nullable Supplier<SoundEvent> event, String kind) {
        helper.assertTrue(event != null, "missing Processor sound: " + kind);
        helper.assertValueEqual(
                event.get().location().toString(), "projectnublar:block.processor." + kind, kind);
    }

    /** Returns the placed parts mask. */
    public static int parts(ProcessorBlockEntity machine) {
        return machine.partsMask();
    }

    /** Returns paid ticks of progress for the current extraction. */
    public static int progress(ProcessorBlockEntity machine) {
        return machine.tasks().getFirst().progressTicks();
    }

    /** Returns whether the no filter issue is set. */
    public static boolean wrongFilter(ProcessorBlockEntity machine) {
        return (machine.issueMask() & (1 << MachineIssue.NO_FILTER.bit())) != 0;
    }

    /** Returns whether the no input issue is set. */
    public static boolean noInput(ProcessorBlockEntity machine) {
        return (machine.issueMask() & (1 << MachineIssue.NO_INPUT.bit())) != 0;
    }

    /** Returns whether the no power issue is set. */
    public static boolean noPower(ProcessorBlockEntity machine) {
        return (machine.issueMask() & (1 << MachineIssue.NO_POWER.bit())) != 0;
    }

    /** Returns whether the output grid cannot hold the possible results. */
    public static boolean outputFull(ProcessorBlockEntity machine) {
        return (machine.issueMask() & (1 << MachineIssue.OUTPUT_FULL.bit())) != 0;
    }

    /** Returns whether the master's renderer is enabled. */
    public static boolean animated(ProcessorBlockEntity machine) {
        return machine.getBlockState().getValue(MachineBlock.ANIMATED);
    }

    /** Checks every rendered field against a fresh master loaded from its update tag. */
    public static void roundTrip(GameTestHelper helper, ProcessorBlockEntity machine) {
        var fresh = new ProcessorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                helper,
                machine,
                fresh,
                List.of(
                        MachineBlockEntity::isActive,
                        MachineBlockEntity::isPowered,
                        MachineBlockEntity::isDark,
                        MachineBlockEntity::issueMask,
                        m -> m.tier(0),
                        m -> m.tier(1),
                        m -> m.clock(0)));
    }

    /** Checks the dye against a client copy loaded from the machine's update tag. */
    public static void dyeRoundTrip(
            GameTestHelper helper, ProcessorBlockEntity machine, ProcessorBlockEntity client) {
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                helper, machine, client, List.of(MachineBlockEntity::dye));
    }

    /** Returns the test positions of the machine's cells. */
    public static List<BlockPos> cells(ProcessorBlockEntity machine, BlockPos master) {
        var definition = machine.definition();
        return IntStream.range(0, definition.cellCount())
                .mapToObj(definition::cellOffset)
                .map(cell -> master.offset(-cell.getX(), cell.getY(), cell.getZ()))
                .toList();
    }

    /** Moves a generator along the exposed faces and checks a fresh charge at every cell. */
    public static void checkGeneratorAtEachCell(GameTestHelper helper, BlockPos master) {
        var machine = place(helper, master);
        var sequence = helper.startSequence();
        var definition = machine.definition();
        for (int i = 0; i < definition.cellCount(); i++) {
            var offset = definition.cellOffset(i);
            BlockPos cell = master.offset(-offset.getX(), offset.getY(), offset.getZ());
            BlockPos generator = offset.getX() == 0 ? cell.east() : cell.west();
            sequence.thenExecute(
                            () -> {
                                machine.getEnergyStorage().setEnergy(0);
                                helper.setBlock(
                                        generator,
                                        BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
                            })
                    .thenWaitUntil(() ->
                            helper.assertTrue(
                                    machine.getEnergyStorage().getEnergy() > 0,
                                    "generator at "
                                            + generator
                                            + " did not charge through "
                                            + cell))
                    .thenExecute(() -> helper.setBlock(generator, Blocks.AIR));
        }
        sequence.thenSucceed();
    }
}
