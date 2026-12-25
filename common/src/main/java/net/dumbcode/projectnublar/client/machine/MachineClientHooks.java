package net.dumbcode.projectnublar.client.machine;

import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Client hooks for placement, machine sounds, menu tabs and screen settings. After a sync, the hooks
 * pass each working machine and generator to {@link WorkLoops}. They also send linked-machine
 * tabs to the open menu that the server names.
 *
 * <p>Client thread only.
 */
public final class MachineClientHooks {
    private MachineClientHooks() {
        throw new AssertionError("No instances");
    }

    /**
     * Registers the machine and generator listeners and the source of the screens' motion
     * and contrast settings ({@link ConfigScreenSettings}). Each loader calls this once on
     * the client thread.
     */
    public static void register() {
        MachineBlockEntity.setClientSyncListener(MachineClientHooks::afterSync);
        MachineMenu.setClientTabsListener(MachineClientHooks::acceptTabs);
        MachinePartItem.setClientBlockedListener(PlacementBoxes::showBlocked);
        GeneratorSounds.setClientLoopStarter(generator -> WorkLoops.track(WorkLoop.of(generator)));
        MotionSettings.setSource(new ConfigScreenSettings());
    }

    /**
     * Gives the tabs to the player's open menu when it is the machine menu that the payload
     * names; a payload for a menu that has closed since is dropped.
     */
    private static void acceptTabs(MachineTabsPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof MachineMenu menu
                && menu.containerId == payload.containerId()) {
            menu.acceptTabs(payload.tabs());
        }
    }

    private static void afterSync(MachineBlockEntity machine) {
        WorkLoops.track(WorkLoop.of(machine));
    }

    /**
     * The screen settings of the client file ({@code screen.reduced_motion} and
     * {@code screen.contrast}). Each call reads the file's cached value, so a reload of the file
     * reaches the next frame. While the file is not loaded, the key defaults apply.
     */
    private static final class ConfigScreenSettings implements MotionSettings.Source {
        @Override
        public boolean reducedMotion() {
            return NublarConfig.CLIENT_SPEC.isLoaded() && NublarConfig.screenReducedMotion();
        }

        @Override
        public ContrastLevel contrast() {
            return NublarConfig.CLIENT_SPEC.isLoaded()
                    ? ContrastLevel.fromConfigName(NublarConfig.screenContrast())
                    : ContrastLevel.STANDARD;
        }
    }
}
