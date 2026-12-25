package net.dumbcode.projectnublar.entity.dinosaur;

/**
 * Sets the charge of a dinosaur for a test (F2.2). No behaviour starts a charge yet, so {@link
 * Dinosaur#isCharging} is false in play. The package that brings the charge replaces this class.
 */
public final class ChargeFlag {
    private ChargeFlag() {
        throw new AssertionError("No ChargeFlag instances");
    }

    /**
     * Server, in a test: sets whether an animal charges. It is not saved.
     *
     * @param animal the animal
     * @param charging whether it charges from now on
     */
    public static void setForTest(Dinosaur animal, boolean charging) {
        animal.setCharging(charging);
    }
}
