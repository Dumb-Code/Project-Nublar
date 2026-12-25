package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.SortedSet;
import java.util.TreeSet;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.MiningCracks.Model;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.BlockDestructionProgress;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MiningCracksTest {
    private static final BlockPos MASTER = new BlockPos(10, 64, -20);
    private final MiningCracks sequencer = MiningCracks.forMachine(SequencerMachine.DEFINITION);
    private final Long2ObjectMap<SortedSet<BlockDestructionProgress>> progress =
            new Long2ObjectOpenHashMap<>();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theHighestStageOfTheCellsWins() {
        mine(MASTER, 3);
        mine(new BlockPos(9, 65, -19), 7, 2);
        mine(new BlockPos(10, 65, -20), 4);
        mine(new BlockPos(11, 64, -20), 9);

        assertEquals(7, sequencer.stage(progress, MASTER, Direction.NORTH, Model.GECKOLIB));
        assertEquals(9, sequencer.stage(progress, MASTER, Direction.SOUTH, Model.GECKOLIB));

        MiningCracks generator = MiningCracks.forGenerator();
        mine(new BlockPos(7, 65, -21), 8);
        assertEquals(8, generator.stage(progress, MASTER, Direction.WEST, Model.GECKOLIB));
    }

    @Test
    void noMinedCellGivesMinus1() {
        mine(new BlockPos(10, 64, -21), 9);
        mine(MASTER, 0);
        assertEquals(0, sequencer.stage(progress, MASTER, Direction.NORTH, Model.GECKOLIB));

        progress.remove(MASTER.asLong());
        assertEquals(-1, sequencer.stage(progress, MASTER, Direction.NORTH, Model.GECKOLIB));
    }

    @Test
    void anEmptyProgressMapIsAnsweredAtOnce() {
        var empty =
                new Long2ObjectOpenHashMap<SortedSet<BlockDestructionProgress>>() {
                    @Override
                    public SortedSet<BlockDestructionProgress> get(long position) {
                        throw new AssertionError("Checked a cell when nobody was mining");
                    }
                };
        assertEquals(-1, sequencer.stage(empty, MASTER, Direction.NORTH, Model.GECKOLIB));
        assertEquals(-1, sequencer.stage(empty, MASTER, Direction.NORTH, Model.BLOCK));
    }

    @Test
    void onlyTheMasterCellOfAnIdleMachineLeavesTheDrawToVanilla() {
        mine(MASTER, 6);
        assertEquals(6, sequencer.stage(progress, MASTER, Direction.NORTH, Model.GECKOLIB));
        assertEquals(-1, sequencer.stage(progress, MASTER, Direction.NORTH, Model.BLOCK));

        mine(new BlockPos(9, 64, -20), 0);
        assertEquals(6, sequencer.stage(progress, MASTER, Direction.NORTH, Model.BLOCK));
        progress.remove(MASTER.asLong());
        assertEquals(0, sequencer.stage(progress, MASTER, Direction.NORTH, Model.BLOCK));
    }

    private void mine(BlockPos cell, int... stages) {
        SortedSet<BlockDestructionProgress> players = new TreeSet<>();
        for (int stage : stages) {
            var player = new BlockDestructionProgress(players.size(), cell);
            player.setProgress(stage);
            players.add(player);
        }
        progress.put(cell.asLong(), players);
    }
}
