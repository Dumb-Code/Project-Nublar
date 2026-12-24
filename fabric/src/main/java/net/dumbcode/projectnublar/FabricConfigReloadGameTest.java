package net.dumbcode.projectnublar;

import fuzs.forgeconfigapiport.fabric.api.v5.ModConfigEvents;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.LabSpeedGameTests;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.config.ModConfigs;

/** Delivers reloads through Forge Config API Port with the loaded file. */
final class FabricConfigReloadGameTest {
    private FabricConfigReloadGameTest() {
        throw new AssertionError("No instances");
    }

    static void aProcessorThatWaitsFor250MbStartsWhenTheNeedGoesDownTo200(GameTestHelper helper) {
        LabSpeedGameTests.processorReload(helper, () -> reload(NublarConfig.SERVER_FILE));
    }

    static void aPrinterThatWaitsForBoneMealStartsWhenTheCommonFileLowersTheNeed(
            GameTestHelper helper) {
        LabSpeedGameTests.printerReload(helper, () -> reload(NublarConfig.COMMON_FILE));
    }

    static void aReloadWithNoChangeStartsNothingAndCostsOneCheck(GameTestHelper helper) {
        LabSpeedGameTests.unchangedReload(helper, () -> reload(NublarConfig.COMMON_FILE));
    }

    private static void reload(String file) {
        var config = ModConfigs.getFileMap().get(file);
        ModConfigEvents.reloading(Constants.MODID).invoker().onModConfigReloading(config);
    }
}
