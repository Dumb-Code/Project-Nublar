package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * What a closed roof keeps from the riders under it: bites, punches and melee weapons from outside.
 * An arrow, an explosion, magic, fire and a fall still reach them.
 */
public final class CoverRule {
    private CoverRule() {
        throw new AssertionError("No instances");
    }

    /**
     * How a rider is about to be hurt.
     *
     * @param melee whether it is a kind of damage that a roof can stop, such as a bite or a punch
     * @param byCreature whether a creature touches him itself, not an arrow or a spell of it
     * @param fromInside whether that creature rides in the same vehicle
     */
    public record Attack(boolean melee, boolean byCreature, boolean fromInside) {}

    /**
     * Returns whether the vehicle stops an attack on one of its riders.
     *
     * @param closedRoof whether the riders sit behind a closed roof
     * @param attack the attack
     */
    public static boolean stops(boolean closedRoof, Attack attack) {
        return closedRoof && attack.melee() && attack.byCreature() && !attack.fromInside();
    }
}
