package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.incubator.rule.ArmEvent;

/** The arm of one Incubator on the server. It turns no egg yet: it stands at rest. */
final class IncubatorArm {
    private ArmEvent event = ArmEvent.AT_REST;

    /**
     * Ends a turn of this place at once. The Incubator calls it before it clears what the place
     * holds.
     *
     * @param place the egg place that lost or changed its stack, or whose egg moved
     * @param gameTime the game tick of the change
     */
    void placeChanged(int place, long gameTime) {
        if (event.kind() == ArmEvent.Kind.TURN && event.place() == place) {
            event = ArmEvent.AT_REST;
        }
    }
}
