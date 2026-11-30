package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SpeciesReloadListener#decodeAll} and {@link SpeciesRegistry} (engineering backlog M0.B00
 * "Species data" and "Validation"): a broken species file is left out with one log line that
 * names it, the other files load, and a type with no record gets {@link SpeciesData#FALLBACK}.
 * The unit tests have only vanilla entity types, so the files name vanilla ones.
 */
class SpeciesReloadTest {
    private static final Identifier COW_FILE = Constants.modLoc("cow");
    private static final Identifier SHEEP_FILE = Constants.modLoc("sheep");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A species file that passes every check: the fallback record, for {@code entityType}. */
    private static JsonObject speciesFile(String entityType) {
        JsonObject json = SpeciesData.CODEC.encodeStart(JsonOps.INSTANCE, SpeciesData.FALLBACK)
                .getOrThrow().getAsJsonObject();
        json.addProperty("entity_type", entityType);
        return json;
    }

    /** {@code files} decoded against the vanilla entity registry; each line goes to {@code log}. */
    private static Map<EntityType<?>, SpeciesData> decode(Map<Identifier, JsonElement> files,
                                                          List<String> log) {
        return SpeciesReloadListener.decodeAll(files, BuiltInRegistries.ENTITY_TYPE::getOptional,
                log::add);
    }

    /** The one line of {@code log}, after a check that it starts with the left-out prefix. */
    private static String onlyLeftOutLine(List<String> log, Identifier fileId) {
        assertEquals(1, log.size(), "one line per broken file: " + log);
        String line = log.getFirst();
        assertTrue(line.startsWith("Species file " + fileId + " left out: "), line);
        return line;
    }

    @Test
    void aBrokenFileIsLeftOutAndNamed() {
        JsonObject sheep = speciesFile("minecraft:sheep");
        sheep.getAsJsonObject("group").addProperty("group_size_min", 7);
        sheep.getAsJsonObject("group").addProperty("group_size_max", 3);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(
                Map.of(COW_FILE, speciesFile("minecraft:cow"), SHEEP_FILE, sheep), log);

        assertEquals(Set.of(EntityTypes.COW), loaded.keySet(), "the good file still loads");
        assertEquals(Identifier.withDefaultNamespace("cow"),
                loaded.get(EntityTypes.COW).entityType());
        String line = onlyLeftOutLine(log, SHEEP_FILE);
        assertTrue(line.contains(
                "field=group.group_size_min value=7 rule=at most group.group_size_max (3)"), line);
    }

    /** A typo in an optional key: the codec skips the key, so only the key check catches it. */
    @Test
    void aKeyTypoLeavesTheFileOut() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.getAsJsonObject("stats").addProperty("health_regen_ticks_per_halfheart", 15);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(Map.of(COW_FILE, cow), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("stats.health_regen_ticks_per_halfheart"), line);
    }

    @Test
    void anUnknownEntityTypeLeavesTheFileOut() {
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(
                Map.of(COW_FILE, speciesFile("minecraft:not_an_entity")), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("minecraft:not_an_entity"), line);
    }

    /**
     * A fraction for a biome percent fails the decode but leaves a partial record (the map
     * without that biome). The partial record must not load.
     */
    @Test
    void aDecodeErrorLeavesTheFileOutEvenWithAPartialValue() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.getAsJsonObject("fossil").getAsJsonObject("biomes").addProperty("desert", 45.5);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(Map.of(COW_FILE, cow), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("45.5"), line);
    }

    /** The codec's own message names the value only; the line puts the block's name before it. */
    @Test
    void aNumberAsAStringNamesItsBlock() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.getAsJsonObject("stats").addProperty("max_health", "35");
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(Map.of(COW_FILE, cow), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("stats: Not a number: \"35\""), line);
    }

    /** A key at the root, outside every block, is named by the key itself. */
    @Test
    void aBadRootKeyNamesTheKey() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.addProperty("clade", 5);
        List<String> log = new ArrayList<>();

        decode(Map.of(COW_FILE, cow), log);

        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("clade: Not a string: 5"), line);
    }

    /**
     * Two files for one type: the first by sorted file id loads, the later one is left out and
     * its line names both files. The map is built in the reverse of sorted order.
     */
    @Test
    void aSecondFileForOneTypeIsLeftOut() {
        Identifier first = Constants.modLoc("a_cow");
        Identifier second = Constants.modLoc("b_cow");
        JsonObject firstFile = speciesFile("minecraft:cow");
        firstFile.addProperty("clade", "first");
        JsonObject secondFile = speciesFile("minecraft:cow");
        secondFile.addProperty("clade", "second");
        Map<Identifier, JsonElement> files = new LinkedHashMap<>();
        files.put(second, secondFile);
        files.put(first, firstFile);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(files, log);

        assertEquals(Set.of(EntityTypes.COW), loaded.keySet());
        assertEquals(Optional.of("first"), loaded.get(EntityTypes.COW).clade());
        String line = onlyLeftOutLine(log, second);
        assertTrue(line.contains(first.toString()), line);
    }

    @Test
    void aMissingSpeciesGetsTheFallbackAndOneLogLine() {
        SpeciesData sheep = SpeciesData.CODEC.parse(JsonOps.INSTANCE,
                speciesFile("minecraft:sheep")).getOrThrow();
        SpeciesRegistry.replace(Map.of(EntityTypes.SHEEP, sheep));
        List<String> log = new ArrayList<>();

        assertSame(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.COW, log::add));
        assertSame(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.COW, log::add));
        assertEquals(1, log.size(), "one line per missing type per load: " + log);
        assertTrue(log.getFirst().contains("minecraft:cow"), log.getFirst());

        assertEquals(sheep, SpeciesRegistry.get(EntityTypes.SHEEP, log::add));
        assertNotEquals(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.SHEEP, log::add));
        assertEquals(1, log.size(), "a loaded type logs nothing: " + log);

        SpeciesRegistry.replace(Map.of());
        assertSame(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.COW, log::add));
        assertEquals(2, log.size(), "a new load logs the missing type once again: " + log);
    }

    /**
     * Before the first load (generation 0) a type has no record and nothing is logged: a client
     * connected to a dedicated server never loads the server's data.
     */
    @Test
    void nothingIsLoggedBeforeTheFirstLoad() {
        List<String> log = new ArrayList<>();
        SpeciesRegistry.Snapshot beforeFirstLoad = new SpeciesRegistry.Snapshot(Map.of(), 0);

        assertSame(SpeciesData.FALLBACK, beforeFirstLoad.get(EntityTypes.COW, log::add));
        assertEquals(List.of(), log);

        SpeciesRegistry.Snapshot firstLoad = new SpeciesRegistry.Snapshot(Map.of(), 1);
        assertSame(SpeciesData.FALLBACK, firstLoad.get(EntityTypes.COW, log::add));
        assertEquals(1, log.size(), "after a load a missing type logs once: " + log);
    }

    @Test
    void replaceRaisesTheGeneration() {
        int before = SpeciesRegistry.generation();
        SpeciesRegistry.replace(Map.of());
        assertEquals(before + 1, SpeciesRegistry.generation());
        SpeciesRegistry.replace(Map.of());
        assertEquals(before + 2, SpeciesRegistry.generation());
    }

    /** A change to the caller's map after {@code replace} does not reach the registry. */
    @Test
    void replaceKeepsItsOwnCopy() {
        Map<EntityType<?>, SpeciesData> loaded = new HashMap<>();
        SpeciesRegistry.replace(loaded);
        loaded.put(EntityTypes.COW, SpeciesData.FALLBACK);
        List<String> log = new ArrayList<>();

        SpeciesRegistry.get(EntityTypes.COW, log::add);

        assertEquals(1, log.size(), "the cow is still missing: " + log);
    }
}
