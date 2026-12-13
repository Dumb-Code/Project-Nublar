package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.network.s2c.GeneDataSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link GeneDataReloadListener}: a load replaces the whole gene table, and a bad file is left out
 * with one log line. The sync of the shipped data gives a client the same animals with the same
 * values and the coats in the same order. A unit test has no gene registry, so the files of the
 * load tests hold colours only, and the sync tests read the shipped files and find the genes by
 * name themselves; {@code GeneDataGameTests} uses the registry.
 */
class GeneDataReloadListenerTest {
    private static final Identifier COW = Identifier.fromNamespaceAndPath("minecraft", "cow");
    private static final Identifier WOLF = Identifier.fromNamespaceAndPath("minecraft", "wolf");
    private static final String BROWN = "{\"genes\": {}, \"colors\": {\"base\": [6175524]}}";

    /** The 33 animals of F1.4 take 2,253 bytes; the limit of a payload is 1 MiB. */
    private static final int MOST_SHIPPED_BYTES = 8_192;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aLoadReplacesEveryAnimalAtOnce() {
        Map<EntityType<?>, GeneData> before = GeneTable.loaded().animals();
        GeneDataReloadListener listener = new GeneDataReloadListener();
        GeneData brown = new GeneData(Map.of(), Map.of("base", List.of(6_175_524)));
        try {
            load(listener, Map.of(COW, json(BROWN), WOLF, json(BROWN)));
            assertEquals(
                    Map.of(EntityTypes.COW, brown, EntityTypes.WOLF, brown),
                    GeneTable.loaded().animals());

            load(listener, Map.of(COW, json("{\"genes\": {}, \"colors\": {}}")));

            assertEquals(
                    Map.of(EntityTypes.COW, new GeneData(Map.of(), Map.of())),
                    GeneTable.loaded().animals());
        } finally {
            GeneTable.publishLoaded(before);
        }
    }

    /**
     * A file with no colours, one that is not an object and one with more colours than the sync
     * takes are left out, each with one log line that names it. A file for an animal that this game
     * does not have is left out with no line. The good file of the same load still loads.
     */
    @Test
    void aBadFileIsLeftOutWithOneLogLine() {
        JsonArray colours = new JsonArray();
        for (int i = 0; i <= GeneDataSyncPayload.MAX_PARTS; i++) {
            colours.add(i);
        }
        JsonObject tooMany = json(BROWN).getAsJsonObject();
        tooMany.getAsJsonObject("colors").add("base", colours);
        Map<Identifier, JsonElement> files = new LinkedHashMap<>();
        files.put(Identifier.withDefaultNamespace("pig"), json("{\"genes\": {}}"));
        files.put(Identifier.withDefaultNamespace("cat"), json("[]"));
        files.put(Identifier.withDefaultNamespace("bat"), tooMany);
        files.put(Identifier.fromNamespaceAndPath("other_mod", "moa"), json("[]"));
        files.put(COW, json(BROWN));
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, GeneData> animals = GeneDataReloadListener.readAll(files, log::add);

        assertEquals(
                Map.of(EntityTypes.COW, new GeneData(Map.of(), Map.of("base", List.of(6_175_524)))),
                animals);
        assertEquals(3, log.size(), log.toString());
        assertTrue(log.get(0).contains("minecraft:pig"), log.get(0));
        assertTrue(log.get(1).contains("minecraft:cat"), log.get(1));
        assertTrue(log.get(2).contains("minecraft:bat"), log.get(2));
    }

    @Test
    void theShippedDataReachesAClientUnchanged() throws IOException, URISyntaxException {
        Map<EntityType<?>, GeneData> shipped = shippedAnimals();
        List<String> log = new ArrayList<>();
        RegistryFriendlyByteBuf buf =
                RegistryFriendlyByteBuf.decorator(
                                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                        .apply(Unpooled.buffer());

        GeneDataSyncPayload.STREAM_CODEC.encode(
                buf,
                GeneDataReloadListener.syncPayload(
                        shipped, GeneDataSyncPayload.MAX_ANIMALS, log::add));
        int bytes = buf.readableBytes();
        Map<EntityType<?>, GeneData> received =
                GeneDataReloadListener.animalsOf(
                        GeneDataSyncPayload.STREAM_CODEC.decode(buf),
                        GeneDataReloadListenerTest::gene,
                        log::add);

        assertFalse(shipped.isEmpty(), "the mod ships gene data");
        assertEquals(shipped, received);
        for (Map.Entry<EntityType<?>, GeneData> animal : shipped.entrySet()) {
            assertEquals(
                    List.copyOf(animal.getValue().colors().keySet()),
                    List.copyOf(received.get(animal.getKey()).colors().keySet()),
                    "the order of the coats of " + animal.getKey());
        }
        assertEquals(List.of(), log);
        assertTrue(bytes < MOST_SHIPPED_BYTES, "the shipped data takes " + bytes + " bytes");
    }

    @Test
    void aGeneThatTheClientDoesNotHaveIsLeftOutWithOneWarning() {
        GeneDataSyncPayload payload =
                new GeneDataSyncPayload(
                        Map.of(
                                EntityTypes.COW,
                                new GeneDataSyncPayload.Animal(
                                        Map.of("jump", 1.5, "flight", 2.0), Map.of())));
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, GeneData> animals =
                GeneDataReloadListener.animalsOf(
                        payload, name -> name.equals("jump") ? gene(name) : null, log::add);

        assertEquals(
                Map.of(EntityTypes.COW, new GeneData(Map.of(gene("jump"), 1.5), Map.of())),
                animals);
        assertEquals(1, log.size(), log.toString());
        assertTrue(log.getFirst().contains("flight"), log.getFirst());
    }

    /** A load with more animals than a payload takes sends the most, with one warning. */
    @Test
    void aLoadAboveTheMostAnimalsSendsTheMostWithOneWarning() {
        GeneData plain = new GeneData(Map.of(), Map.of());
        Map<EntityType<?>, GeneData> animals =
                Map.of(EntityTypes.COW, plain, EntityTypes.PIG, plain, EntityTypes.CAT, plain);
        List<String> log = new ArrayList<>();

        assertEquals(3, GeneDataReloadListener.syncPayload(animals, 3, log::add).animals().size());
        assertEquals(List.of(), log);

        assertEquals(2, GeneDataReloadListener.syncPayload(animals, 2, log::add).animals().size());
        assertEquals(1, log.size(), log.toString());
        assertTrue(log.getFirst().contains("2 of 3"), log.getFirst());
    }

    private static void load(GeneDataReloadListener listener, Map<Identifier, JsonElement> files) {
        listener.apply(files, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
    }

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    /** A gene that is in no registry; equal genes are equal by name, so its group is any. */
    private static Genes.@Nullable Gene gene(String name) {
        return new Genes.Gene(name, GeneGroup.CORE, GeneKind.NUMBER);
    }

    /** Reads every shipped gene data file, with genes that are in no registry. */
    private static Map<EntityType<?>, GeneData> shippedAnimals()
            throws IOException, URISyntaxException {
        URL folder = GeneDataReloadListenerTest.class.getResource("/data/minecraft/gene_data");
        assertNotNull(folder, "Missing vanilla gene data");
        Map<EntityType<?>, GeneData> animals = new HashMap<>();
        try (var files = Files.newDirectoryStream(Path.of(folder.toURI()), "*.json")) {
            for (Path file : files) {
                String name = file.getFileName().toString();
                Identifier id =
                        Identifier.withDefaultNamespace(
                                name.substring(0, name.length() - ".json".length()));
                animals.put(
                        BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElseThrow(),
                        geneData(json(Files.readString(file)).getAsJsonObject()));
            }
        }
        return animals;
    }

    private static GeneData geneData(JsonObject file) {
        Map<Genes.Gene, Double> genes = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> gene : file.getAsJsonObject("genes").entrySet()) {
            genes.put(
                    gene(Identifier.parse(gene.getKey()).getPath()), gene.getValue().getAsDouble());
        }
        Map<String, List<Integer>> coats = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> coat : file.getAsJsonObject("colors").entrySet()) {
            coats.put(
                    coat.getKey(),
                    coat.getValue().getAsJsonArray().asList().stream()
                            .map(JsonElement::getAsInt)
                            .toList());
        }
        return new GeneData(genes, coats);
    }
}
