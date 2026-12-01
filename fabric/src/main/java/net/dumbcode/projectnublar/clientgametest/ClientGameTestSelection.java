package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.Constants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;

/**
 * Opt-in selection of Fabric client GameTest entrypoints by simple class name: the system
 * property {@code nublar.clientgametest.only}, which {@code -PclientGameTests} sets (the
 * {@code NUBLAR_TESTS} variable of {@code tools/client-gametest/run_client_gametest.cmd}).
 */
final class ClientGameTestSelection {
    private static final String PROPERTY = "nublar.clientgametest.only";
    private static final String ENTRYPOINT = "fabric-client-gametest";

    private ClientGameTestSelection() {
    }

    /**
     * Returns whether {@code testClass} runs: always when the property is blank or unset, else
     * when one of its comma-separated names is the simple name of {@code testClass}.
     *
     * @throws IllegalArgumentException when a non-blank name in the property is not the simple
     *                                  class name of one of this mod's client GameTest
     *                                  entrypoints; the run fails instead of passing with every
     *                                  test skipped
     */
    static boolean shouldRun(Class<?> testClass) {
        String selection = System.getProperty(PROPERTY, "");
        if (selection.isBlank()) {
            return true;
        }
        String name = testClass.getSimpleName();
        if (selectedNames(selection).contains(name)) {
            return true;
        }
        Constants.LOG.info("Skipping client GameTest {} ({}={})", name, PROPERTY, selection);
        return false;
    }

    /** Returns the non-blank names of {@code selection}, after a check that each is a test. */
    private static List<String> selectedNames(String selection) {
        Set<String> registered = registeredTestNames();
        List<String> names = new ArrayList<>();
        for (String entry : selection.split(",")) {
            String name = entry.strip();
            if (name.isEmpty()) {
                continue;
            }
            if (!registered.contains(name)) {
                throw new IllegalArgumentException("Unknown client GameTest '" + name + "' in "
                        + PROPERTY + "=" + selection + " (NUBLAR_TESTS, -PclientGameTests);"
                        + " the client GameTests are " + registered);
            }
            names.add(name);
        }
        return names;
    }

    /**
     * Returns the simple class names of this mod's {@code fabric-client-gametest} entrypoints in
     * {@code fabric.mod.json}, read from the loader without creating the tests.
     */
    private static Set<String> registeredTestNames() {
        Set<String> names = new TreeSet<>();
        for (EntrypointContainer<FabricClientGameTest> container : FabricLoader.getInstance()
                .getEntrypointContainers(ENTRYPOINT, FabricClientGameTest.class)) {
            if (Constants.MODID.equals(container.getProvider().getMetadata().getId())) {
                String definition = container.getDefinition();
                names.add(definition.substring(definition.lastIndexOf('.') + 1));
            }
        }
        return names;
    }
}
