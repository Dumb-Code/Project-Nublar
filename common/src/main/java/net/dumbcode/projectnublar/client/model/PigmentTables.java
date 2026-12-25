package net.dumbcode.projectnublar.client.model;

import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.StrictJsonParser;
import org.jetbrains.annotations.Nullable;

/**
 * The colours of the pigment looks of every species, such as the white and the red eyes of an
 * albino: the files {@code pigment/<species>.json} of the loaded resource packs. An animal of a
 * species with no table draws no pigment look.
 *
 * <p>{@link SkinReload} reads the files when the resource packs load. {@link #of} only reads the
 * answer, so a frame looks for no file. Safe on every thread.
 */
public final class PigmentTables {
    private static final FileToIdConverter FILES = FileToIdConverter.json("pigment");

    /** The table of each species that has one, by the species id. */
    private static volatile Map<Identifier, PigmentTable> tables = Map.of();

    private PigmentTables() {
        throw new AssertionError("No PigmentTables instances");
    }

    /**
     * Returns the pigment table of a species.
     *
     * @param species the species' entity type id
     * @return the table, or null when the resource packs have none that can be read
     */
    public static @Nullable PigmentTable of(Identifier species) {
        return tables.get(species);
    }

    /**
     * Reads the tables of some resource packs and changes nothing here. A file that cannot be read
     * gives no table, and the log says why. Any thread.
     *
     * @param packs the resource packs
     * @return the tables, by the species id
     */
    static Map<Identifier, PigmentTable> read(ResourceManager packs) {
        Map<Identifier, PigmentTable> read = new HashMap<>();
        FILES.listMatchingResources(packs)
                .forEach((file, resource) -> {
                    PigmentTable table = read(file, resource);
                    if (table != null) {
                        read.put(FILES.fileToId(file), table);
                    }
                });
        return read;
    }

    private static @Nullable PigmentTable read(Identifier file, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            // Not the partial result: half a table would draw half a look.
            return PigmentTable.CODEC
                    .parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader))
                    .ifError(error -> report(file, error.message()))
                    .result()
                    .orElse(null);
        } catch (IllegalArgumentException | IOException | JsonParseException e) {
            report(file, e.toString());
            return null;
        }
    }

    private static void report(Identifier file, String fault) {
        RenderNotices.once(RenderNotices.Reason.MISSING_PIGMENT_TABLE, file + ": " + fault);
    }

    /** Puts the tables of the loaded resource packs in place of those before. */
    static void install(Map<Identifier, PigmentTable> read) {
        tables = Map.copyOf(read);
    }
}
