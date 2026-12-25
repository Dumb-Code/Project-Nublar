package net.dumbcode.projectnublar;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.LabSpeedGameTests;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfigs;
import net.neoforged.fml.event.config.ModConfigEvent;

/** Delivers reloads through the NeoForge mod event bus with the loaded file. */
final class NeoForgeConfigReloadGameTest {
    private NeoForgeConfigReloadGameTest() {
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
        ModList.get()
                .getModContainerById(Constants.MODID)
                .orElseThrow()
                .acceptEvent(new ModConfigEvent.Reloading(config));
    }
}
