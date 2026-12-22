package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.DataResult;
import java.io.ByteArrayInputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.WeightClass;
import net.dumbcode.projectnublar.api.dinosaur.WeightClassSheet;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.filter.ThresholdFilter;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link WeightClassReloadListener} (engineering backlog F2.1 "Weight classes"): a good load
 * installs the sheet of the data pack in place of the whole old one. A failed load keeps the last
 * good sheet, and a failed first load, also the first one of the next world, gives the built-in
 * one, each with one error in the log. Each test puts back the sheet that was installed before it.
 */
class WeightClassReloadTest {
    private static final String FILE = "projectnublar:body/weight_classes.json";
    private static final String ONLY_LIGHT =
            """
            {"classes": {"light": {"adult_mass_kg": 200, "acceleration_ticks": 7,
                                   "wade_share": 0.6, "waterline": 0.4}}}
            """;
    private static final WeightClass PACK_LIGHT = new WeightClass(200, 7, 0.6, 0.4);
    private static final String BAD_WADE_SHARE =
            """
            {"classes": {"light": {"adult_mass_kg": 300, "acceleration_ticks": 7,
                                   "wade_share": 1.5, "waterline": 0.4}}}
            """;

    private final WeightClassReloadListener listener = new WeightClassReloadListener();
    private WeightClassSheet before;

    @BeforeEach
    void keepTheInstalledSheet() {
        before = WeightClassReloadListener.installed();
    }

    @AfterEach
    void putTheSheetBack() {
        listener.apply(
                DataResult.success(before),
                ResourceManager.Empty.INSTANCE,
                InactiveProfiler.INSTANCE);
    }

    @Test
    void aBrokenSheetKeepsTheLastGoodOneAndLogsOneError() {
        load(ONLY_LIGHT);
        WeightClassSheet good = WeightClassReloadListener.installed();

        List<String> errors = errorsOf(() -> load(BAD_WADE_SHARE));

        assertSame(good, WeightClassReloadListener.installed());
        assertEquals(Map.of("light", PACK_LIGHT), good.classes());
        assertEquals(1, errors.size(), errors::toString);
        assertTrue(errors.getFirst().contains(FILE), errors::toString);
        assertTrue(errors.getFirst().contains("classes.light: wade_share: "), errors::toString);
    }

    @Test
    void aFileThatIsNotJsonOrIsMissingKeepsTheLastGoodOne() {
        load(ONLY_LIGHT);
        WeightClassSheet good = WeightClassReloadListener.installed();

        assertEquals(1, errorsOf(() -> load("{\"classes\": ")).size());
        assertSame(good, WeightClassReloadListener.installed());
        assertEquals(1, errorsOf(() -> load(null)).size());
        assertSame(good, WeightClassReloadListener.installed());
    }

    @Test
    void aBrokenFirstLoadGivesTheBuiltInSheet() {
        DataResult<WeightClassSheet> broken = prepare(BAD_WADE_SHARE);
        List<String> errors = new ArrayList<>();

        WeightClassSheet sheet = WeightClassReloadListener.sheetAfter(broken, null, errors::add);

        assertEquals(Set.of("light", "medium", "heavy", "titanic"), sheet.classes().keySet());
        assertEquals(new WeightClass(2_400, 20, 0.55, 0.5), sheet.byName("heavy").orElseThrow());
        assertEquals(1, errors.size(), errors::toString);
        assertTrue(errors.getFirst().contains(FILE), errors::toString);
    }

    @Test
    void aNewWorldWithABrokenSheetGetsTheBuiltInOne() {
        load(ONLY_LIGHT);
        WeightClassSheet firstWorld = WeightClassReloadListener.installed();
        errorsOf(() -> load(BAD_WADE_SHARE));
        assertSame(firstWorld, WeightClassReloadListener.installed(), "a reload in one world");

        WeightClassReloadListener.forget();
        List<String> errors = errorsOf(() -> load(BAD_WADE_SHARE));

        WeightClassSheet nextWorld = WeightClassReloadListener.installed();
        assertEquals(Set.of("light", "medium", "heavy", "titanic"), nextWorld.classes().keySet());
        assertEquals(new WeightClass(150, 6, 0.55, 0.5), nextWorld.byName("light").orElseThrow());
        assertEquals(1, errors.size(), errors::toString);
        assertTrue(errors.getFirst().contains("built-in weight classes"), errors::toString);
    }

    @Test
    void aPackSheetWithOnlyLightHasNoHeavy() {
        load(ONLY_LIGHT);

        WeightClassSheet installed = WeightClassReloadListener.installed();
        assertEquals(Optional.empty(), installed.byName("heavy"));
        assertEquals(Optional.of(PACK_LIGHT), installed.byName("light"));
        assertTrue(WeightClassReloadListener.builtIn().byName("heavy").isPresent());
    }

    /** Runs one data pack load; the top data pack has {@code text} as its file, or no file. */
    private void load(@Nullable String text) {
        listener.apply(prepare(text), new OneFilePack(text), InactiveProfiler.INSTANCE);
    }

    private DataResult<WeightClassSheet> prepare(@Nullable String text) {
        return listener.prepare(new OneFilePack(text), InactiveProfiler.INSTANCE);
    }

    /** Returns the lines that the mod logs as errors while {@code action} runs. */
    private static List<String> errorsOf(Runnable action) {
        StringWriter output = new StringWriter();
        WriterAppender appender =
                WriterAppender.newBuilder()
                        .setName("weight-class-errors")
                        .setTarget(output)
                        .setFilter(
                                ThresholdFilter.createFilter(
                                        Level.ERROR, Filter.Result.ACCEPT, Filter.Result.DENY))
                        .build();
        Logger logger = (Logger) LogManager.getLogger(Constants.LOG.getName());
        appender.start();
        logger.addAppender(appender);
        try {
            action.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString().lines().toList();
    }

    /**
     * The data packs of a server that hold the weight class file at most.
     *
     * @param text the text of the file; null for no file
     */
    private record OneFilePack(@Nullable String text) implements ResourceManager {
        @Override
        public Optional<Resource> getResource(Identifier id) {
            if (text == null || !id.toString().equals(FILE)) {
                return Optional.empty();
            }
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            return Optional.of(new Resource(null, () -> new ByteArrayInputStream(bytes)));
        }

        @Override
        public Set<String> getNamespaces() {
            return Set.of(Constants.MODID);
        }

        @Override
        public List<Resource> getResourceStack(Identifier id) {
            return getResource(id).stream().toList();
        }

        @Override
        public Map<Identifier, Resource> listResources(
                String directory, Predicate<Identifier> filter) {
            return Map.of();
        }

        @Override
        public Map<Identifier, List<Resource>> listResourceStacks(
                String directory, Predicate<Identifier> filter) {
            return Map.of();
        }

        @Override
        public Stream<PackResources> listPacks() {
            return Stream.empty();
        }
    }
}
