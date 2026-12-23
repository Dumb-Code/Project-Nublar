package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.registry.ItemInit;

/** The incubation of the egg at one place of the bed. The egg stays on the bed to the end. */
final class IncubateTask extends MachineTask {
    /** The run time with the dev bulb, which testers use: 10 seconds. */
    private static final int DEV_BULB_RUN_TICKS = 200;

    private static final int NOT_RESCALED = -1;

    private final IncubatorBlockEntity incubator;
    private final int place;

    /** The progress that the egg last incubated to, and the run time that it counted against. */
    private int ownTicks;

    private int ownRunTicks;

    /** The progress that the last changed run time gave; any other progress is the egg's own. */
    private int rescaledTicks = NOT_RESCALED;

    /**
     * Makes the task of one egg place.
     *
     * @param place the egg place, from 0
     */
    IncubateTask(IncubatorBlockEntity incubator, int place) {
        super("task.projectnublar.incubator.egg_" + (place + 1));
        this.incubator = incubator;
        this.place = place;
    }

    @Override
    protected int baseRunTimeTicks() {
        return runTicks(0);
    }

    @Override
    protected int runTimeTicks() {
        if (incubator.getItem(IncubatorMachine.SLOT_BULB).is(ItemInit.DEV_BULB.get())) {
            return DEV_BULB_RUN_TICKS;
        }
        return runTicks(incubator.lampTier());
    }

    private static int runTicks(int lampTier) {
        return IncubatorRules.runTicks(
                NublarConfig.incubationMinutes(), NublarConfig.incubationBulbScale(lampTier));
    }

    @Override
    protected boolean canRun() {
        return incubator.canIncubate(place);
    }

    @Override
    protected void finish() {
        if (!incubator.finishEgg(place)) {
            endWithoutResult();
        }
    }

    /** Sets the ticks of the run that a new egg has behind it. */
    void setProgress(int ticks) {
        startAt(ticks);
        rescaledTicks = NOT_RESCALED;
    }

    /** Sets the progress back to 0 for a place whose egg is gone. */
    void clearProgress() {
        restart();
        rescaledTicks = NOT_RESCALED;
    }

    /**
     * Keeps the egg's share of the run when the run time changes. It counts from the progress that
     * the egg last incubated to, not from a rescaled one, so the roundings of several changes add
     * up to nothing.
     */
    void keepShare(int oldRunTicks, int newRunTicks) {
        int progress = progressTicks();
        if (progress != rescaledTicks) {
            // The egg is new or has incubated since the last change.
            ownTicks = progress;
            ownRunTicks = oldRunTicks;
        }
        rescaledTicks = IncubatorRules.rescaled(ownTicks, ownRunTicks, newRunTicks);
        if (rescaledTicks != progress) {
            startAt(rescaledTicks);
        }
    }
}
