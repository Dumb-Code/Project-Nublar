package net.dumbcode.projectnublar.client.machine;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;

/**
 * Hooks the machine framework's client side into the common block entity. Each loader's client
 * set-up calls {@link #register} once. After each sync of a machine on the client, it starts the
 * machine's loop sound ({@link MachineLoopSound}) when the synced {@code ACTIVE} flag is on, the
 * definition has a loop sound and no loop sound of that machine plays; the sound stops itself.
 * It also hands each linked-machine tab list from the server to the open machine menu that it
 * names ({@code MachineMenu.setClientTabsListener}).
 * <p>
 * Client thread only.
 */
public final class MachineClientHooks {
    /**
     * The last loop sound started for each machine. The keys are weak, so a block entity that its
     * level drops leaves the map. The values are weak too: a sound holds its block entity, and
     * only the sound engine keeps a sound that plays.
     */
    private static final Map<MachineBlockEntity, WeakReference<MachineLoopSound>> playingLoops =
            new WeakHashMap<>();

    private MachineClientHooks() {
        throw new AssertionError("No instances");
    }

    /**
     * Sets the client sync listener of every machine, the client tab listener of every machine
     * menu, the Basic Generator's loop starter ({@link GeneratorLoopSound}) and the source of the
     * machine screens' motion and contrast settings ({@link ConfigScreenSettings}). Call it once,
     * on the client thread.
     */
    public static void register() {
        MachineBlockEntity.setClientSyncListener(MachineClientHooks::afterSync);
        MachineMenu.setClientTabsListener(MachineClientHooks::acceptTabs);
        GeneratorSounds.setClientLoopStarter(GeneratorLoopSound::startUnlessPlaying);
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

    /**
     * Starts the machine's loop sound when it works, has a loop sound and has none playing. A
     * sync while the machine works (a run that ends, an issue or a tier that changes) finds the
     * sound playing and starts no second one.
     */
    private static void afterSync(MachineBlockEntity machine) {
        Supplier<SoundEvent> loop = machine.definition().sounds().loop();
        if (loop == null || !machine.isActive()) {
            return;
        }
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        WeakReference<MachineLoopSound> last = playingLoops.get(machine);
        MachineLoopSound playing = last == null ? null : last.get();
        if (playing != null && !playing.isStopped() && sounds.isActive(playing)) {
            return;
        }
        MachineLoopSound sound = new MachineLoopSound(machine, loop.get());
        playingLoops.put(machine, new WeakReference<>(sound));
        sounds.play(sound);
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
