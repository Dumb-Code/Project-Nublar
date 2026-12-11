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
     * Returns whether {@code testClass} runs. An unset or empty property runs every test.
     * Otherwise, the test runs when the selection includes its simple class name.
     *
     * @throws IllegalArgumentException when a non-empty selection has no names or names a test
     *                                  outside this mod's client GameTest entrypoints
     */
    static boolean shouldRun(Class<?> testClass) {
        String selection = System.getProperty(PROPERTY, "");
        if (selection.isEmpty()) {
            return true;
        }
        String name = testClass.getSimpleName();
        if (selectedNames(selection).contains(name)) {
            return true;
        }
        Constants.LOG.info("Skipping client GameTest {} ({}={})", name, PROPERTY, selection);
        return false;
    }

    /**
     * Returns whether an opt-in test runs: only when the selection names it, so a run of every
     * client GameTest (an unset or empty property) skips it.
     *
     * @throws IllegalArgumentException as {@link #shouldRun} does
     */
    static boolean shouldRunOptIn(Class<?> testClass) {
        String selection = System.getProperty(PROPERTY, "");
        String name = testClass.getSimpleName();
        if (!selection.isEmpty() && selectedNames(selection).contains(name)) {
            return true;
        }
        Constants.LOG.info("Skipping opt-in client GameTest {}: {} does not name it", name,
                PROPERTY);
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
        if (names.isEmpty()) {
            throw new IllegalArgumentException("No client GameTest names in " + PROPERTY + "="
                    + selection + " (NUBLAR_TESTS, -PclientGameTests). The client GameTests are "
                    + registered);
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
