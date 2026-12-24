package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.WeightClass;
import net.dumbcode.projectnublar.api.dinosaur.WeightClassSheet;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.InactiveProfiler;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.filter.ThresholdFilter;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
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

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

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
        assertTrue(errors.getFirst().contains(FILE + " (data pack upper)"), errors::toString);
        assertTrue(errors.getFirst().contains("classes.light: wade_share: "), errors::toString);
    }

    @Test
    void aFileThatIsNotJsonOrIsMissingKeepsTheLastGoodOne() {
        load(ONLY_LIGHT);
        WeightClassSheet good = WeightClassReloadListener.installed();

        List<String> errors = errorsOf(() -> load("{\"classes\": "));
        assertEquals(1, errors.size(), errors::toString);
        assertTrue(errors.getFirst().contains(FILE + " (data pack upper)"), errors::toString);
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
        assertTrue(errors.getFirst().contains(FILE + " (data pack upper)"), errors::toString);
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
        listener.apply(prepare(text), ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
    }

    private DataResult<WeightClassSheet> prepare(@Nullable String text) {
        if (text == null) {
            return listener.prepare(ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
        }
        try (var packs = twoPacks(Identifier.parse(FILE), ONLY_LIGHT, text)) {
            return listener.prepare(packs, InactiveProfiler.INSTANCE);
        }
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

    /** Runs the folder scan and checks the one mod error, apart from vanilla's JSON errors. */
    static void assertPackError(
            String folder,
            Identifier id,
            String good,
            String broken,
            BiConsumer<Map<Identifier, JsonElement>, ResourceManager> apply) {
        FileToIdConverter files = FileToIdConverter.json(folder);
        try (var packs = twoPacks(files.idToFile(id), good, good)) {
            var parsed = scan(packs, files);
            assertEquals(Set.of(id), parsed.keySet());
            assertEquals(List.of(), errorsOf(() -> apply.accept(parsed, packs)));
        }
        try (var packs = twoPacks(files.idToFile(id), good, broken)) {
            var parsed = scan(packs, files);
            List<String> errors = errorsOf(() -> apply.accept(parsed, packs));
            assertEquals(1, errors.size(), errors::toString);
            assertTrue(errors.getFirst().contains(id + " (data pack upper)"), errors::toString);
        }
    }

    private static Map<Identifier, JsonElement> scan(
            ResourceManager packs, FileToIdConverter files) {
        Map<Identifier, JsonElement> parsed = new HashMap<>();
        SimpleJsonResourceReloadListener.scanDirectory(
                packs, files, JsonOps.INSTANCE, ExtraCodecs.JSON, parsed);
        return parsed;
    }

    private static MultiPackResourceManager twoPacks(Identifier file, String lower, String upper) {
        return new MultiPackResourceManager(
                PackType.SERVER_DATA,
                List.of(
                        new OneFilePack("lower", file, lower),
                        new OneFilePack("upper", file, upper)));
    }

    /** One file in memory. Minecraft chooses the winner when two packs have the same file. */
    private static final class OneFilePack extends AbstractPackResources {
        private final Identifier file;
        private final byte[] bytes;

        OneFilePack(String name, Identifier file, String text) {
            super(
                    new PackLocationInfo(
                            name, Component.literal(name), PackSource.DEFAULT, Optional.empty()));
            this.file = file;
            bytes = text.getBytes(StandardCharsets.UTF_8);
        }

        @Override
        public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
            return null;
        }

        @Override
        public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier id) {
            return file.equals(id) ? () -> new ByteArrayInputStream(bytes) : null;
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return Set.of(file.getNamespace());
        }

        @Override
        public void listResources(
                PackType type, String namespace, String directory, ResourceOutput output) {
            if (file.getNamespace().equals(namespace)
                    && file.getPath().startsWith(directory + "/")) {
                output.accept(file, () -> new ByteArrayInputStream(bytes));
            }
        }

        @Override
        public void close() {}
    }
}
