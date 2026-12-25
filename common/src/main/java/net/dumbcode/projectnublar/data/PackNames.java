package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** The winning data pack of each file in a reload. */
final class PackNames {
    private PackNames() {
        throw new AssertionError("No instances");
    }

    static Map<Identifier, String> of(ResourceManager manager, FileToIdConverter files) {
        Map<Identifier, String> names = new HashMap<>();
        files.listMatchingResources(manager)
                .forEach((path, resource) ->
                        names.put(files.fileToId(path), resource.sourcePackId()));
        return Map.copyOf(names);
    }

    /** Reopens only files missing from the scan. A load condition can keep a valid file out. */
    static Files list(
            Map<Identifier, JsonElement> scanned,
            ResourceManager manager,
            FileToIdConverter files) {
        Map<Identifier, String> packs = of(manager, files);
        var json =
                SpeciesReloadListener.withUnreadableFiles(
                        scanned,
                        packs.keySet(),
                        id ->
                                manager.getResource(files.idToFile(id))
                                        .map(SpeciesReloadListener::wasSkippedByLoadConditions)
                                        .orElse(false));
        return new Files(json, packs);
    }

    /** A file read directly from the mod jar has no pack in the listing. */
    static String describe(Identifier id, Map<Identifier, String> packs) {
        String pack = packs.get(id);
        return pack == null ? id.toString() : inPack(id, pack);
    }

    static String inPack(Identifier id, String pack) {
        return id + " (data pack " + pack + ")";
    }

    /** Keeps the file ids and their sources together, including for a later species check. */
    record Files(Map<Identifier, JsonElement> json, Map<Identifier, String> packs) {
        Files {
            json = Map.copyOf(json);
            packs = Map.copyOf(packs);
        }
    }
}
