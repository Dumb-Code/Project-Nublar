package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.Constants;

/** Opt-in selection of Fabric client GameTest entrypoints by simple class name. */
final class ClientGameTestSelection {
    private static final String PROPERTY = "nublar.clientgametest.only";

    private ClientGameTestSelection() {
    }

    static boolean shouldRun(Class<?> testClass) {
        String selection = System.getProperty(PROPERTY, "");
        if (selection.isBlank()) {
            return true;
        }
        String name = testClass.getSimpleName();
        for (String selected : selection.split(",")) {
            if (name.equals(selected.strip())) {
                return true;
            }
        }
        Constants.LOG.info("Skipping client GameTest {} ({}={})", name, PROPERTY, selection);
        return false;
    }
}
