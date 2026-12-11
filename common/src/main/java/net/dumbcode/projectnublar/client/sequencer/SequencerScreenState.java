package net.dumbcode.projectnublar.client.sequencer;

import net.dumbcode.projectnublar.client.machine.ScreenState;

/**
 * The screen motion and screen-controlled door pose of one Sequencer. Client render thread only.
 */
public final class SequencerScreenState extends ScreenState {
    /** Extracted door angle in degrees, shared by all layers of this frame. */
    float doorAngle;

    SequencerScreenState() {}

    /** Returns the extracted door angle in degrees, zero when the door is shut. */
    public float doorAngle() {
        return this.doorAngle;
    }
}
