package net.dumbcode.projectnublar;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * What the entry point of each loader does when a server stops. The tests read the source: no
 * GameTest can look at a server that has stopped.
 */
class LoaderStopTest {
    private static final Path FABRIC =
            Path.of("fabric/src/main/java/net/dumbcode/projectnublar/ProjectNublarFabric.java");
    private static final Path NEOFORGE =
            Path.of(
                    "neoforge/src/main/java/net/dumbcode/projectnublar/event/NeoForgeGameEvents.java");

    /** Before the last save, so that no drop of a broken leaf is lost. */
    @Test
    void theWorkQueuesRunToTheirEndBeforeTheLastSave() throws IOException {
        assertHas(FABRIC, "SERVER_STOPPING\\.register\\(\\s*LevelWork::finishAll\\)");
        assertHas(
                NEOFORGE,
                "@SubscribeEvent\\s+public static void \\w+\\(ServerStoppingEvent event\\) \\{"
                        + "[^}]*LevelWork\\.finishAll\\(event\\.getServer\\(\\)\\)");
    }

    @Test
    void theDebugSwitchesDoNotGoOnInTheNextWorld() throws IOException {
        assertHas(
                FABRIC,
                "SERVER_STOPPED\\.register\\(\\s*server -> DebugFlags\\.forgetServer\\(\\)\\)");
        assertHas(
                NEOFORGE,
                "@SubscribeEvent\\s+public static void \\w+\\(ServerStoppedEvent event\\) \\{"
                        + "[^}]*DebugFlags\\.forgetServer\\(\\)");
    }

    private static void assertHas(Path file, String call) throws IOException {
        String source = Files.readString(RepositoryFiles.resolve(file));
        assertTrue(Pattern.compile(call).matcher(source).find(), file + " has no " + call);
    }
}
