package net.dumbcode.projectnublar.gametest.gene;

import dev.architectury.registry.registries.DeferredRegister;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Registers the GameTest functions of the gene data sync with a register of its own, as {@code
 * PowerTestInit} does for lab power and for the same reason: see the package note. A test
 * function's id is its method name in lower case, as in {@code GameTestInit}.
 */
public final class GeneTestInit {
    /** The test functions of the gene data sync, one per GameTest body. */
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Constants.MODID, Registries.TEST_FUNCTION);

    static {
        TEST_FUNCTIONS.register(
                "thesyncnameseverygeneoftheserver",
                () -> GeneDataGameTests::theSyncNamesEveryGeneOfTheServer);
        TEST_FUNCTIONS.register(
                "asyncneverreplacesthegenesofitsownserver",
                () -> GeneDataGameTests::aSyncNeverReplacesTheGenesOfItsOwnServer);
        // The stat rebuild with no gene data (F1.5 Task 6, fix round 1).
        TEST_FUNCTIONS.register(
                "anemptygenetablestillgivesthespeciesstatsandsize",
                () -> EmptyGeneTableGameTests::anEmptyGeneTableStillGivesTheSpeciesStatsAndSize);
    }

    private GeneTestInit() {
        throw new AssertionError("No instances");
    }

    /**
     * Hands the test functions to the loader's registry; the NeoForge and Fabric entry points call
     * it once, after {@code ProjectNublar.init()}.
     */
    public static void loadClass() {
        TEST_FUNCTIONS.register();
    }
}
