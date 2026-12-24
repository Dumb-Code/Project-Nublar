package net.dumbcode.projectnublar.client.machine;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** A machine or generator hum that fades as work starts and stops. Client thread only. */
public final class WorkLoopSound extends AbstractTickableSoundInstance {
    private final WorkLoop loop;

    WorkLoopSound(WorkLoop loop) {
        super(loop.event(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.loop = loop;
        this.looping = true;
        this.volume = 0.0F;
        this.pitch = loop.targetPitch().getAsFloat();
        this.x = loop.pos().x;
        this.y = loop.pos().y;
        this.z = loop.pos().z;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (this.loop.owner().isRemoved()) {
            stop();
            return;
        }
        boolean working = this.loop.working().getAsBoolean();
        this.volume = LoopFade.step(this.volume, working);
        this.pitch = LoopPitch.step(this.pitch, this.loop.targetPitch().getAsFloat());
        if (!working && this.volume == 0.0F) {
            stop();
        }
    }

    /** Returns the last volume before the sound event and the Blocks setting scale it. */
    public float fade() {
        return this.volume;
    }

    /** Returns the pitch sent to the sound engine on the last tick. */
    public float shownPitch() {
        return this.pitch;
    }
}
