package net.dumbcode.projectnublar.client.machine;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;

/**
 * Hooks the machine framework's client side into the common block entity. Each loader's client
 * set-up calls {@link #register} once. After each sync of a machine on the client, it starts the
 * machine's loop sound ({@link MachineLoopSound}) when the synced {@code ACTIVE} flag is on, the
 * definition has a loop sound and no loop sound of that machine plays; the sound stops itself.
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

    /** Sets the client sync listener of every machine. Call it once, on the client thread. */
    public static void register() {
        MachineBlockEntity.setClientSyncListener(MachineClientHooks::afterSync);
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
}
