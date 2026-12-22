package net.dumbcode.projectnublar.client.machine;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * The run loop of one generator. It plays again and again at the generator, in {@code
 * SoundSource.BLOCKS}, while the generator's synced burning flag is on ({@link
 * GeneratorSounds#isLoopOn}). {@link #startUnlessPlaying} starts it after a sync; it stops itself
 * at its first tick after the flag turns off or the block entity is removed (its block broken or
 * its chunk unloaded). The machines' {@link MachineLoopSound} follows a machine's {@code ACTIVE}
 * flag, so the generator has its own. Client thread only.
 */
final class GeneratorLoopSound extends AbstractTickableSoundInstance {
    /**
     * The last loop started for each generator. The keys are weak, so a block entity that its level
     * drops leaves the map. The values are weak too: a sound holds its block entity, and only the
     * sound engine keeps a sound that plays.
     */
    private static final Map<GeneratorBlockEntity, WeakReference<GeneratorLoopSound>> playingLoops =
            new WeakHashMap<>();

    private final GeneratorBlockEntity generator;

    /** Starts at the same point as the server's edge sounds, with no delay. */
    private GeneratorLoopSound(GeneratorBlockEntity generator, SoundEvent event, Vec3 pos) {
        super(event, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.generator = generator;
        this.looping = true;
        this.delay = 0;
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
    }

    /**
     * Starts the generator's loop unless one plays. {@code MachineClientHooks.register} sets it as
     * the client loop starter ({@link GeneratorSounds#setClientLoopStarter}), which runs after each
     * sync of a burning generator; a sync while it burns finds the loop playing and starts no
     * second one.
     */
    static void startUnlessPlaying(GeneratorBlockEntity generator) {
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        WeakReference<GeneratorLoopSound> last = playingLoops.get(generator);
        GeneratorLoopSound playing = last == null ? null : last.get();
        if (playing != null && !playing.isStopped() && sounds.isActive(playing)) {
            return;
        }
        SoundEvent event =
                BuiltInRegistries.SOUND_EVENT.getValue(GeneratorSounds.runEvent(generator));
        if (event == null) {
            return;
        }
        GeneratorLoopSound sound =
                new GeneratorLoopSound(generator, event, GeneratorSounds.loopPos(generator));
        playingLoops.put(generator, new WeakReference<>(sound));
        sounds.play(sound);
    }

    /** Keeps the loop ticking while muted so raising the block volume needs no new sync. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    /** Stops the sound when the generator no longer burns or its block entity is gone. */
    @Override
    public void tick() {
        if (this.generator.isRemoved() || !GeneratorSounds.isLoopOn(this.generator)) {
            stop();
        }
    }
}
