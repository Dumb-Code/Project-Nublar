package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.network.s2c.AnimalCardSyncPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link AnimalCardReloadListener} (engineering backlog F1.4 "The card shows real species data"): a
 * card file gives its animal's diet word under its file id, the id of the animal's entity type. A
 * file with another word, with no diet, or that is not a JSON object is left out with one log line
 * that names it. Each load replaces every card at once, and the sync gives a client the same cards.
 * The tests that publish put back the cards that were there before.
 */
class AnimalCardReloadListenerTest {
    private static final Identifier COW = Identifier.fromNamespaceAndPath("minecraft", "cow");
    private static final Identifier WOLF = Identifier.fromNamespaceAndPath("minecraft", "wolf");
    private static final Identifier PIG = Identifier.fromNamespaceAndPath("minecraft", "pig");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aGoodFileGivesItsDietUnderItsFileId() {
        List<String> log = new ArrayList<>();

        Map<Identifier, AnimalCard> cards =
                AnimalCardReloadListener.readAll(
                        Map.of(
                                COW,
                                json("{\"diet\": \"herbivore\"}"),
                                WOLF,
                                json("{\"diet\": \"carnivore\"}"),
                                PIG,
                                json("{\"diet\": \"omnivore\"}")),
                        log::add);

        assertEquals(
                Map.of(
                        COW,
                        new AnimalCard("herbivore"),
                        WOLF,
                        new AnimalCard("carnivore"),
                        PIG,
                        new AnimalCard("omnivore")),
                cards);
        assertEquals(List.of(), log);
    }

    /**
     * Another word (also the right word in another case), no {@code diet}, and a {@code diet} that
     * is not a string each leave the file out with one log line that names it. The good file of the
     * same load still loads.
     */
    @Test
    void aBadWordOrNoDietLeavesTheFileOutWithOneLogLine() {
        Map<Identifier, JsonElement> files = new LinkedHashMap<>();
        files.put(file("grass"), json("{\"diet\": \"grass\"}"));
        files.put(file("upper_case"), json("{\"diet\": \"Carnivore\"}"));
        files.put(file("no_diet"), json("{\"food\": \"carnivore\"}"));
        files.put(file("number"), json("{\"diet\": 3}"));
        files.put(file("list"), json("{\"diet\": [\"carnivore\"]}"));
        files.put(COW, json("{\"diet\": \"herbivore\"}"));
        List<String> log = new ArrayList<>();

        Map<Identifier, AnimalCard> cards = AnimalCardReloadListener.readAll(files, log::add);

        assertEquals(Map.of(COW, new AnimalCard("herbivore")), cards);
        assertEquals(5, log.size(), log.toString());
        int line = 0;
        for (Identifier fileId : files.keySet()) {
            if (fileId.equals(COW)) {
                continue;
            }
            assertTrue(
                    log.get(line).contains(fileId.toString()),
                    "the line names " + fileId + ": " + log.get(line));
            line++;
        }
    }

    @Test
    void aFileThatIsNotAnObjectIsLeftOutWithOneLogLine() {
        Map<Identifier, JsonElement> files = new LinkedHashMap<>();
        files.put(file("word"), new JsonPrimitive("herbivore"));
        files.put(file("array"), new JsonArray());
        List<String> log = new ArrayList<>();

        Map<Identifier, AnimalCard> cards = AnimalCardReloadListener.readAll(files, log::add);

        assertEquals(Map.of(), cards);
        assertEquals(2, log.size(), log.toString());
        assertTrue(log.get(0).contains(file("word").toString()), log.get(0));
        assertTrue(log.get(1).contains(file("array").toString()), log.get(1));
    }

    /**
     * A second load replaces the cards of the first as a whole: a card that only the first load had
     * is gone, a changed card shows its new word, and the map of the first load is not changed in
     * place.
     */
    @Test
    void aLoadReplacesEveryCardAtOnce() {
        Map<Identifier, AnimalCard> before = AnimalCard.all();
        AnimalCardReloadListener listener = new AnimalCardReloadListener();
        try {
            load(
                    listener,
                    Map.of(
                            COW,
                            json("{\"diet\": \"herbivore\"}"),
                            WOLF,
                            json("{\"diet\": \"carnivore\"}")));
            Map<Identifier, AnimalCard> first = AnimalCard.all();
            assertEquals(new AnimalCard("herbivore"), AnimalCard.of(EntityTypes.COW));
            assertEquals(new AnimalCard("carnivore"), AnimalCard.of(EntityTypes.WOLF));

            load(listener, Map.of(COW, json("{\"diet\": \"omnivore\"}")));

            assertEquals(new AnimalCard("omnivore"), AnimalCard.of(EntityTypes.COW));
            assertNull(AnimalCard.of(EntityTypes.WOLF), "only the first load had the wolf");
            assertNull(AnimalCard.of(EntityTypes.PIG), "no load had the pig");
            assertEquals(Map.of(COW, new AnimalCard("omnivore")), AnimalCard.all());
            assertEquals(
                    Map.of(COW, new AnimalCard("herbivore"), WOLF, new AnimalCard("carnivore")),
                    first,
                    "the first load's map stays as it was");
        } finally {
            AnimalCard.publish(before);
        }
    }

    /**
     * The server's sync carries every card of its current load, and a client that takes the sync
     * holds the same cards.
     */
    @Test
    void theSyncCarriesEveryCardAndTheClientTakesThem() {
        Map<Identifier, AnimalCard> before = AnimalCard.all();
        Map<Identifier, AnimalCard> loaded =
                Map.of(COW, new AnimalCard("herbivore"), WOLF, new AnimalCard("carnivore"));
        try {
            AnimalCard.publish(loaded);

            AnimalCardSyncPayload payload = AnimalCardReloadListener.syncPayload();
            AnimalCard.publish(Map.of());
            AnimalCardReloadListener.acceptSyncPayload(payload);

            assertEquals(loaded, payload.cards());
            assertEquals(loaded, AnimalCard.all());
            assertEquals(new AnimalCard("carnivore"), AnimalCard.of(EntityTypes.WOLF));
        } finally {
            AnimalCard.publish(before);
        }
    }

    private static void load(
            AnimalCardReloadListener listener, Map<Identifier, JsonElement> files) {
        listener.apply(files, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
    }

    private static Identifier file(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }
}
