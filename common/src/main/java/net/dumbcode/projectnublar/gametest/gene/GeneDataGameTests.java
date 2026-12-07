package net.dumbcode.projectnublar.gametest.gene;

import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.data.GeneDataReloadListener;
import net.dumbcode.projectnublar.network.s2c.GeneDataSyncPayload;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;

/**
 * The gene data sync on a running server (engineering backlog F1.4 "Isolated view", on a dedicated
 * server), with the gene and entity registries of the loader, which a unit test does not have.
 */
public final class GeneDataGameTests {

    private GeneDataGameTests() {}

    /**
     * Checks that the server holds the shipped gene data, and that its payload, after the codec of
     * the wire, has every animal and names each gene so that a client finds it in the registry.
     */
    public static void theSyncNamesEveryGeneOfTheServer(GameTestHelper helper) {
        Map<EntityType<?>, GeneData> loaded = GeneTable.loaded().animals();
        helper.assertFalse(loaded.isEmpty(), "The server holds no gene data");
        // NeoForge prefers its own overload with a connection type, which common code cannot call.
        @SuppressWarnings("deprecation")
        RegistryFriendlyByteBuf buf =
                RegistryFriendlyByteBuf.decorator(helper.getLevel().registryAccess())
                        .apply(Unpooled.buffer());

        GeneDataSyncPayload.STREAM_CODEC.encode(buf, GeneDataReloadListener.syncPayload());
        GeneDataSyncPayload received = GeneDataSyncPayload.STREAM_CODEC.decode(buf);

        Map<EntityType<?>, GeneData> read = new HashMap<>();
        received.animals()
                .forEach((type, animal) -> {
                    Map<Genes.Gene, Double> genes = new HashMap<>();
                    animal.genes().forEach((name, value) -> genes.put(Genes.byName(name), value));
                    read.put(type, new GeneData(genes, animal.colours()));
                });
        helper.assertValueEqual(read, loaded, "the gene data that a client reads");
        helper.succeed();
    }

    /**
     * Checks that a payload does nothing in the game that runs the server: in single player the
     * client gets the sync too, and the server reads the same static table.
     */
    public static void aSyncNeverReplacesTheGenesOfItsOwnServer(GameTestHelper helper) {
        GeneTable before = GeneTable.current();
        try {
            GeneDataReloadListener.acceptSyncPayload(new GeneDataSyncPayload(Map.of()));

            helper.assertTrue(
                    GeneTable.current() == before, "The server's gene table is another one");
        } finally {
            GeneTable.clearSynced();
        }
        helper.succeed();
    }
}
