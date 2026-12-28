package net.dumbcode.projectnublar.gametest.power;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.ServerLevelData;

/**
 * The GameTest environment of the tests of the time away ({@code projectnublar:away_replay}). Its
 * setup switches the verdicts and the replay on in every level ({@link
 * PowerNetworkManager#setAwayReplayForTests}); its teardown switches them off again when the batch
 * ends, whether its tests passed, failed, timed out or were stopped, and puts the replay budget
 * back.
 *
 * <p>In such a batch a Processor gives no by-product, so no roll decides which slots a run fills.
 */
public final class AwayReplayTestEnvironment implements TestEnvironmentDefinition<List<Object>> {
    /** The codec of the type; the environment has no settings. */
    static final MapCodec<AwayReplayTestEnvironment> CODEC =
            MapCodec.unit(AwayReplayTestEnvironment::new);

    /**
     * The age of the world in the tests, more than the longest trip: a test moves clocks back, and
     * no clock lies before the start of a world.
     */
    private static final long WORLD_AGE_TICKS = 1_000_000;

    /** The budget of a level tick, so that no test hangs on the measured one of play. */
    private static final int BUDGET_MEMBER_TICKS = 2_000;

    private static final List<ServerConfigTestEnvironment> NO_BYPRODUCTS =
            List.of(
                    noByproduct("sand"),
                    noByproduct("gravel"),
                    noByproduct("iron_nugget"),
                    noByproduct("gold_nugget"),
                    noByproduct("diamond"));

    private static ServerConfigTestEnvironment noByproduct(String item) {
        return new ServerConfigTestEnvironment("processor.byproduct_weight." + item, "0");
    }

    /** Returns the weights of the by-products that were set when the batch started. */
    @Override
    public List<Object> setup(ServerLevel level) {
        List<Object> weightsAtStart = new ArrayList<>();
        for (ServerConfigTestEnvironment weight : NO_BYPRODUCTS) {
            weightsAtStart.add(weight.setup(level));
        }
        makeWorldOld(level.getServer());
        for (ServerLevel each : level.getServer().getAllLevels()) {
            if (each != level) {
                letForcedChunksGo(each);
            }
            PowerNetworkManager manager = PowerNetworkManager.get(each);
            // A lab that an earlier test left must not owe time in this one.
            manager.forgetLinesForTests();
            manager.setReplayBudgetForTests(BUDGET_MEMBER_TICKS);
            manager.setAwayReplayForTests(true);
        }
        return weightsAtStart;
    }

    /**
     * Lets the chunks go that an earlier batch, or an earlier run in the same world folder, left
     * loaded. The runner itself does so after each batch, but only in the level of the tests.
     */
    private static void letForcedChunksGo(ServerLevel level) {
        for (long chunk : level.getForceLoadedChunks().toLongArray()) {
            level.setChunkForced(ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false);
        }
    }

    private static void makeWorldOld(MinecraftServer server) {
        ServerLevelData time = server.getWorldData().overworldData();
        time.setGameTime(Math.max(time.getGameTime(), WORLD_AGE_TICKS));
    }

    @Override
    public void teardown(ServerLevel level, List<Object> weightsAtStart) {
        for (ServerLevel each : level.getServer().getAllLevels()) {
            PowerNetworkManager manager = PowerNetworkManager.get(each);
            manager.setAwayReplayForTests(false);
            manager.setReplayBudgetForTests(PowerNetworkManager.REPLAY_MEMBER_TICKS_PER_LEVEL_TICK);
        }
        for (int i = 0; i < NO_BYPRODUCTS.size(); i++) {
            NO_BYPRODUCTS.get(i).teardown(level, weightsAtStart.get(i));
        }
    }

    @Override
    public MapCodec<AwayReplayTestEnvironment> codec() {
        return CODEC;
    }
}
