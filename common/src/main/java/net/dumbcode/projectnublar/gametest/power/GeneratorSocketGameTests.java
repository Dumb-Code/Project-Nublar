package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.CORE;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.LEFT;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.RIGHT;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.socketNeighbour;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.isLoaded;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerNetworkGameTests.networkOf;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;

/** Socket connections, energy delivery and line loss on the server. */
public final class GeneratorSocketGameTests {
    private GeneratorSocketGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks each outside face with a cable in place before the generator arrives. */
    public static void aCableGetsAnArmAtTheTwoSocketsAndAtNoOtherOfThe40Places(
            GameTestHelper helper) {
        BlockPos core = CORE.above();
        var player = makeMenuPlayer(helper, core);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Set<BlockPos> cables = new HashSet<>();
            AdvancedGeneratorCells.forEachOutsideNeighbour(
                    core,
                    facing,
                    (pos, face) -> {
                        cables.add(pos);
                        helper.setBlock(pos, BlockInit.POWER_CONDUIT.get());
                    });
            helper.assertValueEqual(cables.size(), 40, "outside places");
            var placed = AdvancedGeneratorFixtures.place(helper, player, core, facing);
            BlockPos left = core.relative(facing).relative(facing.getCounterClockWise());
            BlockPos right = core.relative(facing).relative(facing.getClockWise(), 2);
            helper.assertTrue(cables.contains(left) && cables.contains(right), "missing socket");
            AdvancedGeneratorCells.forEachOutsideNeighbour(
                    core,
                    facing,
                    (pos, face) ->
                            checkArm(helper, pos, face, pos.equals(left) || pos.equals(right)));
            helper.getLevel().removeBlock(placed.core().getBlockPos(), false);
            for (BlockPos cable : cables) {
                helper.setBlock(cable, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    private static void checkArm(
            GameTestHelper helper, BlockPos pos, Direction face, boolean expected) {
        var state = helper.getBlockState(pos);
        helper.assertValueEqual(
                state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(face)),
                expected,
                "arm at " + pos + " toward " + face);
        helper.assertFalse(
                state.getValue(ConduitBlock.GENERATOR_BY_DIRECTION.get(face)),
                "extended arm at " + pos);
    }

    /** The machine receives power at the socket. Its upper cell touches only the housing. */
    public static void aMachineAtASocketGetsPower(GameTestHelper helper) {
        AdvancedGeneratorFixtures.place(helper).running(0);
        var machine = PowerNetworkGameTests.placeAssembledTestMachine(helper, LEFT);
        machine.getEnergyStorage().setEnergy(0);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            var network = networkAt(helper, CORE);
                            helper.assertTrue(
                                    network.hasEndpoint(machine.getBlockPos()), "no contact");
                            helper.assertValueEqual(
                                    network.lineLossOf(machine.getBlockPos()), 0, "loss");
                            helper.assertTrue(
                                    machine.getEnergyStorage().getEnergy() > 0, "empty machine");
                        })
                .thenSucceed();
    }

    /** A second machine beside the core cannot join an already live network. */
    public static void aMachineOnAFaceWithNoSocketGetsNoPower(GameTestHelper helper) {
        AdvancedGeneratorFixtures.place(helper).running(0);
        var working = PowerNetworkGameTests.placeAssembledTestMachine(helper, LEFT);
        working.getEnergyStorage().setEnergy(0);
        PowerNetwork[] before = new PowerNetwork[1];
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    working.getEnergyStorage().getEnergy() > 0, "socket dark");
                            before[0] = networkAt(helper, CORE);
                            var other =
                                    PowerNetworkGameTests.placeAssembledTestMachine(
                                            helper, CORE.west());
                            other.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            var network = networkAt(helper, CORE);
                            helper.assertTrue(network == before[0], "housing caused a rebuild");
                            helper.assertValueEqual(network.endpointCount(), 1, "housing contact");
                            var pos = helper.absolutePos(CORE.west());
                            helper.assertFalse(network.hasEndpoint(pos), "core fed the machine");
                            var other =
                                    helper.getBlockEntity(
                                            CORE.west(), TestMachineBlockEntity.class);
                            helper.assertValueEqual(
                                    other.getEnergyStorage().getEnergy(), 0, "housing FE");
                        })
                .thenSucceed();
    }

    /** A load beside the housing pays for three cables, then loses power if the first goes. */
    public static void aCableRoundTheHousingFeedsOnlyThroughTheSocket(GameTestHelper helper) {
        AdvancedGeneratorFixtures.place(helper).running(0);
        helper.setBlock(RIGHT, BlockInit.POWER_CONDUIT.get());
        BlockPos oldPort = CORE.east(2);
        helper.setBlock(oldPort, BlockInit.POWER_CONDUIT.get());
        helper.setBlock(oldPort.south(), BlockInit.POWER_CONDUIT.get());
        var load = placeConsumer(helper, CORE.east().south());
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            var network = networkAt(helper, CORE);
                            helper.assertValueEqual(
                                    network.lineLossOf(load.getBlockPos()), 75, "loss");
                            helper.assertTrue(load.receivedFe() > 0, "no feed");
                            helper.setBlock(RIGHT, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(load.isPowered(), "housing still feeds the load");
                            helper.assertValueEqual(
                                    networkAt(helper, CORE).endpointCount(), 0, "loads");
                            helper.assertValueEqual(
                                    networkAt(helper, oldPort).sourceCount(),
                                    0,
                                    "source beside housing");
                        })
                .thenSucceed();
    }

    /** Aligned sockets join. Move one generator a row and only the housings touch. */
    public static void twoGeneratorsSideBySideAreTwoNetworks(GameTestHelper helper) {
        AdvancedGeneratorFixtures.place(helper);
        var other = AdvancedGeneratorFixtures.beside(helper);
        BlockPos shifted = CORE.east(2).south();
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    networkAt(helper, CORE).sourceCount(), 2, "sockets");
                            helper.getLevel().removeBlock(other.core().getBlockPos(), false);
                            AdvancedGeneratorFixtures.place(
                                    helper, other.player(), shifted, Direction.NORTH);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            var first = networkAt(helper, CORE);
                            var second = networkAt(helper, shifted);
                            helper.assertTrue(first != second, "joined through housing");
                            helper.assertValueEqual(first.conductorCount(), 16, "first generator");
                            helper.assertValueEqual(
                                    second.conductorCount(), 16, "second generator");
                        })
                .thenSucceed();
    }

    /** All sixteen cells first join on the pass immediately after the console click. */
    public static void anUnfinishedGeneratorIsOnNoNetworkAndItsLastPartJoinsIt(
            GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.unfinished(helper);
        var load = placeConsumer(helper, LEFT);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            for (int i = 0; i < 16; i++) {
                                BlockPos pos =
                                        AdvancedGeneratorCells.cellPos(CORE, Direction.NORTH, i);
                                helper.assertTrue(
                                        networkOf(helper, pos) == null, "joined cell " + i);
                            }
                            helper.assertValueEqual(load.receivedFe(), 0L, "early feed");
                            placed.finishAssembly();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            var network = networkAt(helper, CORE);
                            helper.assertValueEqual(
                                    network.conductorCount(), 16, "assembled cells");
                            helper.assertValueEqual(network.sourceCount(), 1, "sources");
                            helper.assertTrue(load.receivedFe() > 0, "missing first feed");
                        })
                .thenSucceed();
    }

    /** A cable already there must see the last click without a second placement. */
    public static void aCableThatStoodAtASocketGetsItsArmAndPowerWithTheLastPart(
            GameTestHelper helper) {
        helper.setBlock(LEFT, BlockInit.POWER_CONDUIT.get());
        var load = placeConsumer(helper, LEFT.west());
        var placed = AdvancedGeneratorFixtures.unfinished(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            checkArm(helper, LEFT, Direction.EAST, false);
                            var line = networkAt(helper, LEFT);
                            helper.assertValueEqual(
                                    line.conductorCount(), 1, "unfinished conductor");
                            helper.assertValueEqual(line.endpointCount(), 1, "unfinished endpoint");
                            helper.assertValueEqual(load.receivedFe(), 0L, "early feed");
                            placed.finishAssembly();
                            checkArm(helper, LEFT, Direction.EAST, true);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            var line = networkAt(helper, LEFT);
                            helper.assertTrue(line == networkAt(helper, CORE), "socket not joined");
                            helper.assertTrue(load.receivedFe() > 0, "missing first feed");
                            helper.assertValueEqual(
                                    line.lineLossOf(load.getBlockPos()), 25, "loss");
                        })
                .thenSucceed();
    }

    /** A Basic Generator still feeds six loads, including one below and one above. */
    public static void aBasicGeneratorFeedsOnAllSides(GameTestHelper helper) {
        BlockPos pos = CORE.above();
        var basic = PowerFlowFixtures.placeGenerator(helper, pos);
        basic.buffer().setEnergy(200);
        List<TestConsumerBlockEntity> loads = new ArrayList<>();
        for (Direction side : Direction.values()) {
            loads.add(placeConsumer(helper, pos.relative(side)));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    networkAt(helper, pos).endpointCount(), 6, "sides");
                            for (var load : loads) {
                                helper.assertTrue(
                                        load.receivedFe() > 0, "no FE at " + load.getBlockPos());
                            }
                        })
                .thenSucceed();
    }

    /** A new branch and a separate line join the largest network without a fresh flood. */
    public static void anAppendedCableAMergedNetworkAndAReloadedNetworkHaveTheLossOfTheirRealWay(
            GameTestHelper helper) {
        var run = new RemoteLine(helper, 18);
        var start = run.socket;
        var near = start.south().east();
        var far = start.south(4);
        var sequence =
                run.prepare()
                        .thenExecute(() -> {
                            run.cable(start);
                            run.cable(start.south(3));
                            run.consumer(near);
                            run.consumer(far);
                        })
                        .thenExecuteAfter(
                                1,
                                () -> {
                                    run.original = run.network();
                                    helper.assertValueEqual(
                                            run.original.conductorCount(), 17, "initial line");
                                    helper.assertTrue(
                                            run.at(start.south(3)) != run.original,
                                            "already joined");
                                    run.cable(start.south());
                                })
                        .thenExecuteAfter(
                                1,
                                () -> {
                                    helper.assertTrue(
                                            run.network() == run.original,
                                            "append replaced the line");
                                    run.checkLoss(near, 50);
                                    helper.assertFalse(
                                            run.original.hasEndpoint(far), "premature merge");
                                    run.cable(start.south(2));
                                })
                        .thenExecuteAfter(
                                1,
                                () -> {
                                    helper.assertTrue(
                                            run.network() == run.original,
                                            "merge replaced the line");
                                    run.checkBranch(near, far);
                                });
        run.reload(sequence, () -> run.checkBranch(near, far));
    }

    /** A new flood after the whole chunk leaves keeps the socket and ignores the housing. */
    public static void theNetworkIsTheSameAfterAReloadOfTheChunk(GameTestHelper helper) {
        var run = new RemoteLine(helper, 19);
        BlockPos other = run.core.west();
        BlockPos load = run.socket.east();
        Runnable check =
                () -> {
                    var network = run.network();
                    helper.assertTrue(run.at(run.socket) == network, "socket lost");
                    helper.assertValueEqual(network.conductorCount(), 17, "source line");
                    helper.assertValueEqual(run.at(other).sourceCount(), 0, "housing joined");
                    run.checkLoss(load, 25);
                };
        var sequence =
                run.prepare()
                        .thenExecute(() -> {
                            run.cable(run.socket);
                            run.cable(other);
                            run.consumer(load);
                        })
                        .thenExecuteAfter(1, check);
        run.reload(sequence, check);
    }

    // Each line fits in a single remote chunk. Wait for the old core to leave memory.
    private static final class RemoteLine {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final ChunkPos chunk;
        private final BlockPos core;
        private final BlockPos socket;
        private final List<BlockPos> blocks = new ArrayList<>();
        private AdvancedGeneratorFixtures placed;
        private PowerNetwork original;

        private RemoteLine(GameTestHelper helper, int region) {
            this.helper = helper;
            level = helper.getLevel();
            chunk = GridMemoryFixtures.regionChunk(helper, region);
            core = chunk.getBlockAt(6, helper.absolutePos(CORE).getY() + 5, 6);
            socket = socketNeighbour(core, Direction.NORTH, 3);
        }

        private void force(boolean forced) {
            level.setChunkForced(chunk.x(), chunk.z(), forced);
        }

        private void ready() {
            helper.assertTrue(
                    isLoaded(level, chunk)
                            && level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                    "chunk not ready");
        }

        private GameTestSequence prepare() {
            force(true);
            return helper.startSequence()
                    .thenWaitUntil(chunkWait(helper, this::ready))
                    .thenExecute(() -> {
                        placed = AdvancedGeneratorFixtures.placeInRun(helper, core);
                        placed.running(0);
                    });
        }

        private void cable(BlockPos pos) {
            blocks.add(pos);
            level.setBlockAndUpdate(
                    pos,
                    Block.updateFromNeighbourShapes(
                            BlockInit.POWER_CONDUIT.get().defaultBlockState(), level, pos));
        }

        private void consumer(BlockPos pos) {
            blocks.add(pos);
            level.setBlockAndUpdate(pos, PowerTestInit.CONSUMER.get().defaultBlockState());
        }

        private PowerNetwork at(BlockPos pos) {
            var line = PowerNetworkManager.get(level).networkOf(pos);
            helper.assertTrue(line != null, "no line at " + pos);
            return line;
        }

        private PowerNetwork network() {
            return at(core);
        }

        private void checkLoss(BlockPos load, int expected) {
            var network = network();
            helper.assertTrue(network.hasEndpoint(load), "missing contact at " + load);
            helper.assertValueEqual(network.lineLossOf(load), expected, "loss at " + load);
            var consumer =
                    GridMemoryFixtures.blockEntityAt(helper, load, TestConsumerBlockEntity.class);
            helper.assertTrue(consumer.receivedFe() > 0, "no feed at " + load);
        }

        private void checkBranch(BlockPos near, BlockPos far) {
            helper.assertValueEqual(network().conductorCount(), 20, "merged line");
            checkLoss(near, 50);
            checkLoss(far, 100);
        }

        private void reload(GameTestSequence sequence, Runnable check) {
            sequence.thenExecute(() -> force(false))
                    .thenWaitUntil(
                            chunkWait(
                                    helper,
                                    () ->
                                            helper.assertTrue(
                                                    placed.core().isRemoved()
                                                            && !isLoaded(level, chunk)
                                                            && PowerNetworkManager.get(level)
                                                                            .networkOf(core)
                                                                    == null,
                                                    "waiting for the old network to leave")))
                    .thenExecute(() -> force(true))
                    .thenWaitUntil(chunkWait(helper, this::ready))
                    .thenExecuteAfter(
                            2,
                            () -> {
                                try {
                                    check.run();
                                } finally {
                                    level.removeBlock(core, false);
                                    for (var pos : blocks) {
                                        level.removeBlock(pos, false);
                                    }
                                    force(false);
                                }
                            })
                    .thenSucceed();
        }
    }
}
