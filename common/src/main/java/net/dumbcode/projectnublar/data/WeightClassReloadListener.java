package net.dumbcode.projectnublar.data;

import com.google.common.base.Suppliers;
import com.google.gson.JsonParseException;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.WeightClassSheet;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

/**
 * Loads the weight classes (D758) from the one file {@code
 * data/projectnublar/body/weight_classes.json} on every data pack load and reload. The copy of the
 * top data pack replaces the whole file: the classes of two packs are not merged.
 *
 * <p>A file that is missing, is not valid JSON or fails {@link WeightClassSheet#CODEC} changes no
 * class: the last good sheet stays, or the mod's built-in sheet comes in when no load of this
 * server was good before ({@link #forget()}). The log gets one error line with the file and its
 * problems.
 *
 * <p>Both loaders run this listener before the species listener, which reads {@link #installed()}.
 * Vanilla reads the file on a worker thread and calls {@link #apply} on the thread that drives the
 * load. The static methods are safe from any thread.
 */
public final class WeightClassReloadListener
        extends SimplePreparableReloadListener<DataResult<WeightClassSheet>> {
    private static final Identifier FILE = Constants.modLoc("body/weight_classes.json");
    private static final Consumer<String> ERROR_LOG = message -> Constants.LOG.error("{}", message);
    private static final Supplier<WeightClassSheet> BUILT_IN =
            Suppliers.memoize(WeightClassReloadListener::readBuiltIn);

    /** The sheet in use; null before the first load and after {@link #forget()}. */
    private static volatile @Nullable WeightClassSheet installed;

    /** Creates the listener of the weight class file. */
    public WeightClassReloadListener() {}

    /**
     * Returns the sheet of the last good load; the built-in sheet when there was none.
     *
     * @throws IllegalStateException when there was no good load and the built-in file does not load
     */
    public static WeightClassSheet installed() {
        WeightClassSheet sheet = installed;
        return sheet != null ? sheet : builtIn();
    }

    /**
     * Returns the sheet of the file in the mod's jar, whatever the data packs hold. The file is
     * read once.
     *
     * @throws IllegalStateException when the file is missing or does not load
     */
    public static WeightClassSheet builtIn() {
        return BUILT_IN.get();
    }

    /**
     * Forgets the installed sheet, so that the next load is a first load: a world that opens with a
     * broken file gets the built-in sheet, not the sheet of the world before it. Called when the
     * server has stopped, never at server start, because the data loads before the server starts.
     */
    public static void forget() {
        installed = null;
    }

    /** Reads the file of the top data pack; an error holds the problems of the file. */
    @Override
    protected DataResult<WeightClassSheet> prepare(
            ResourceManager manager, ProfilerFiller profiler) {
        var resource = manager.getResource(FILE).orElse(null);
        if (resource == null) {
            return DataResult.error(() -> FILE + " is broken: no data pack has the file");
        }
        String name = PackNames.inPack(FILE, resource.sourcePackId());
        return read(resource::open).mapError(problem -> name + " is broken: " + problem);
    }

    /** Installs the loaded sheet, or what {@link #sheetAfter} gives for a file that is broken. */
    @Override
    protected void apply(
            DataResult<WeightClassSheet> loaded, ResourceManager manager, ProfilerFiller profiler) {
        installed = sheetAfter(loaded, installed, ERROR_LOG);
    }

    /**
     * Returns the sheet to use after a load: the loaded one, else {@code lastGood}, else the
     * built-in one. A failed load sends one line to {@code errorLog}. Package-private for {@code
     * WeightClassReloadTest}.
     *
     * @param loaded the sheet of the load, or the problems of its file
     * @param lastGood the sheet in use before the load; null at the first load
     * @param errorLog takes the line of a failed load
     * @throws IllegalStateException when the first load failed and the built-in file does not load
     */
    static WeightClassSheet sheetAfter(
            DataResult<WeightClassSheet> loaded,
            @Nullable WeightClassSheet lastGood,
            Consumer<String> errorLog) {
        if (loaded instanceof DataResult.Error<WeightClassSheet> error) {
            errorLog.accept(
                    "Weight class file "
                            + error.message()
                            + (lastGood != null
                                    ? "; the last good weight classes stay"
                                    : "; the mod's built-in weight classes are used"));
            return lastGood != null ? lastGood : builtIn();
        }
        WeightClassSheet sheet = loaded.getOrThrow();
        Constants.LOG.info("Loaded {} weight classes", sheet.classes().size());
        return sheet;
    }

    private static WeightClassSheet readBuiltIn() {
        String path = "/data/" + FILE.getNamespace() + "/" + FILE.getPath();
        InputStream stream = WeightClassReloadListener.class.getResourceAsStream(path);
        if (stream == null) {
            throw new IllegalStateException(
                    "The mod's built-in weight class file " + path + " is missing");
        }
        return read(() -> stream)
                .getOrThrow(message ->
                        new IllegalStateException(
                                "The mod's built-in weight class file "
                                        + path
                                        + " is broken: "
                                        + message));
    }

    private static DataResult<WeightClassSheet> read(IoSupplier<InputStream> file) {
        try (Reader reader = new InputStreamReader(file.get(), StandardCharsets.UTF_8)) {
            return WeightClassSheet.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader));
        } catch (IOException | IllegalArgumentException | JsonParseException e) {
            // The exceptions that vanilla's scan of a JSON folder takes as a broken file.
            return DataResult.error(() -> "it does not read as JSON: " + e);
        }
    }
}
