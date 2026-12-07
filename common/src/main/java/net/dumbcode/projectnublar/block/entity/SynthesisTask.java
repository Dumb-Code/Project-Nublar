package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.machine.MachineTask;

/**
 * The Sequencer's synthesis job (task 1 of {@link SequencerMachine}), with the rules of the
 * Sequencer before the framework: it runs while synthesis is switched on and an empty test tube and
 * enough water, bone matter, sugar and plant matter are there. One run takes the chip's synthesis
 * time and ends with a test tube of the Edit tab's data in the output slot ({@link
 * SequencerBlockEntity#finishSynthesis}). Its draw is the chip's synthesis draw, which the
 * Sequencer adds to its power draw while this task runs. Game-thread only.
 */
final class SynthesisTask extends MachineTask {
    /** The synthesis time with no chip, the base tier: 10 minutes. */
    static final int BASE_RUN_TIME_TICKS = 10 * 20 * 60;

    private final SequencerBlockEntity sequencer;

    /**
     * Makes the task of one Sequencer.
     *
     * @param sequencer the Sequencer whose levels and slots the task reads
     */
    SynthesisTask(SequencerBlockEntity sequencer) {
        super(SequencerMachine.SYNTHESIS_TASK_KEY);
        this.sequencer = sequencer;
    }

    /** Returns the synthesis time with no chip. */
    @Override
    protected int baseRunTimeTicks() {
        return BASE_RUN_TIME_TICKS;
    }

    /** Returns the chip's synthesis time, at least 1 tick. */
    @Override
    protected int runTimeTicks() {
        return this.sequencer.synthesisRunTicks();
    }

    /** Returns true while synthesis is switched on and its inputs are there. */
    @Override
    protected boolean canRun() {
        return this.sequencer.isSynthesizing() && this.sequencer.hasSynthesisInputs();
    }

    /** Ends one run; the Sequencer checks its inputs again first. */
    @Override
    protected void finish() {
        this.sequencer.finishSynthesis();
    }

    /** Sets the progress of the current run back to 0, as Begin with an input missing does. */
    void restartRun() {
        restart();
    }
}
