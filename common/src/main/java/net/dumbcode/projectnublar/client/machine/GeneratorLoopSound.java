package net.dumbcode.projectnublar.client.machine;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

/**
 * The run loop of one Basic Generator ({@code block.basic_generator.run}): it plays again and again
 * at the generator, in {@code SoundSource.BLOCKS}, while the generator's synced burning flag is on
 * ({@link GeneratorSounds#isLoopOn}). {@link #startUnlessPlaying} starts it after a sync; it stops
 * itself at its first tick after the flag turns off or the block entity is removed (its block
 * broken or its chunk unloaded). The machines' {@link MachineLoopSound} follows a machine's {@code
 * ACTIVE} flag, so the generator has its own. Client thread only.
 */
final class GeneratorLoopSound extends AbstractTickableSoundInstance {
    /** The offset from a block's corner to its centre, in blocks. */
    private static final double HALF_BLOCK = 0.5;

    /**
     * The last loop started for each generator. The keys are weak, so a block entity that its level
     * drops leaves the map. The values are weak too: a sound holds its block entity, and only the
     * sound engine keeps a sound that plays.
     */
    private static final Map<GeneratorBlockEntity, WeakReference<GeneratorLoopSound>> playingLoops =
            new WeakHashMap<>();

    private final GeneratorBlockEntity generator;

    /**
     * Makes the loop of a generator, at the centre of its block, with no start delay.
     *
     * @param generator the generator's block entity on the client
     */
    private GeneratorLoopSound(GeneratorBlockEntity generator) {
        super(
                SoundInit.BASIC_GENERATOR_RUN.get(),
                SoundSource.BLOCKS,
                SoundInstance.createUnseededRandom());
        this.generator = generator;
        this.looping = true;
        this.delay = 0;
        BlockPos pos = generator.getBlockPos();
        this.x = pos.getX() + HALF_BLOCK;
        this.y = pos.getY() + HALF_BLOCK;
        this.z = pos.getZ() + HALF_BLOCK;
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
        GeneratorLoopSound sound = new GeneratorLoopSound(generator);
        playingLoops.put(generator, new WeakReference<>(sound));
        sounds.play(sound);
    }

    /** Stops the sound when the generator no longer burns or its block entity is gone. */
    @Override
    public void tick() {
        if (this.generator.isRemoved() || !GeneratorSounds.isLoopOn(this.generator)) {
            stop();
        }
    }
}
