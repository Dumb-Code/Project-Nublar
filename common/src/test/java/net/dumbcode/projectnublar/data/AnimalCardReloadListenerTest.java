package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.ColourSet;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.Diet;
import net.dumbcode.projectnublar.network.s2c.AnimalCardSyncPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link AnimalCardReloadListener} (engineering backlog F1.4 "The card shows real species data"): a
 * card file gives its animal's diet under its file id, the id of the animal's entity type. A file
 * with another word, with no diet, or that is not a JSON object is left out with one log line that
 * names it. Each load replaces every loaded card at once. The sync gives a client the same cards in
 * a map of its own, and cuts a load above the most cards with one warning. The tests that publish
 * put back the loaded cards that were there before, and leave no synced card.
 *
 * <p>The optional {@code colours} key gives the card its three-colour set; a file of before the key
 * loads with no set, and a file whose {@code colours} is not three RGB numbers is left out.
 */
class AnimalCardReloadListenerTest {
    private static final Identifier COW = Identifier.fromNamespaceAndPath("minecraft", "cow");
    private static final Identifier WOLF = Identifier.fromNamespaceAndPath("minecraft", "wolf");
    private static final Identifier PIG = Identifier.fromNamespaceAndPath("minecraft", "pig");
    private static final AnimalCard HERBIVORE = new AnimalCard(Diet.HERBIVORE);
    private static final AnimalCard CARNIVORE = new AnimalCard(Diet.CARNIVORE);
    private static final AnimalCard OMNIVORE = new AnimalCard(Diet.OMNIVORE);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aCardWithColorsGivesOneLineWithTheFileAndTheWordAndKeepsItsDiet() {
        List<String> warnings = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        var files =
                Map.of(
                        COW,
                        json(
                                """
                                {"diet":"herbivore", "colors":[1,2,3], "colour":7, "_note":"ignored"}
                                """));
        var cards =
                AnimalCardReloadListener.readAll(
                        files, Map.of(COW, "farm"), errors::add, warnings::add);

        assertEquals(Map.of(COW, HERBIVORE), cards);
        assertEquals(List.of(), errors);
        assertEquals(
                List.of(
                        "Animal card file minecraft:cow (data pack farm)"
                                + " has unknown keys: colors, colour"),
                warnings);
    }

    @Test
    void aRightCardGivesNoLine() {
        List<String> log = new ArrayList<>();
        var files =
                Map.of(
                        COW,
                        json(
                                """
                                {"diet":"herbivore", "colours":[1,2,3], "_note":"ignored",
                                 "fabric:load_conditions":[], "neoforge:conditions":[]}
                                """));
        var cards =
                AnimalCardReloadListener.readAll(files, Map.of(COW, "farm"), log::add, log::add);

        assertEquals(Diet.HERBIVORE, cards.get(COW).diet());
        assertEquals(List.of(), log);
    }

    @Test
    void twoPacksHoldTheSameFileAndTheLineNamesThePackThatWins() {
        checkBrokenFile("{\"diet\":\"grass\"}");
    }

    @Test
    void aFileThatIsNotJsonIsNamedWithItsPack() {
        checkBrokenFile("{");
    }

    private static void checkBrokenFile(String broken) {
        var before = AnimalCard.loaded();
        try {
            WeightClassReloadTest.assertPackError(
                    "animal_card",
                    COW,
                    "{\"diet\":\"herbivore\"}",
                    broken,
                    (files, packs) ->
                            new AnimalCardReloadListener()
                                    .apply(files, packs, InactiveProfiler.INSTANCE));
            assertEquals(Map.of(), AnimalCard.loaded());
        } finally {
            AnimalCard.publishLoaded(before);
        }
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

        assertEquals(Map.of(COW, HERBIVORE, WOLF, CARNIVORE, PIG, OMNIVORE), cards);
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

        assertEquals(Map.of(COW, HERBIVORE), cards);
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
     * is gone, a changed card shows its new diet, and the map of the first load is not changed in
     * place.
     */
    @Test
    void aLoadReplacesEveryCardAtOnce() {
        Map<Identifier, AnimalCard> before = AnimalCard.loaded();
        AnimalCardReloadListener listener = new AnimalCardReloadListener();
        try {
            load(
                    listener,
                    Map.of(
                            COW,
                            json("{\"diet\": \"herbivore\"}"),
                            WOLF,
                            json("{\"diet\": \"carnivore\"}")));
            Map<Identifier, AnimalCard> first = AnimalCard.loaded();

            load(listener, Map.of(COW, json("{\"diet\": \"omnivore\"}")));

            assertEquals(Map.of(COW, OMNIVORE), AnimalCard.loaded());
            assertEquals(
                    Map.of(COW, HERBIVORE, WOLF, CARNIVORE),
                    first,
                    "the first load's map stays as it was");
        } finally {
            AnimalCard.publishLoaded(before);
        }
    }

    /**
     * The server's sync carries every card of its current load, and a client that takes it finds
     * each card by entity type. The synced cards live apart from the loaded ones: a later sync with
     * fewer cards, as an integrated server's host takes it, changes no loaded card.
     */
    @Test
    void theSyncCarriesEveryCardAndTheClientKeepsItsOwnCopy() {
        Map<Identifier, AnimalCard> before = AnimalCard.loaded();
        Map<Identifier, AnimalCard> loaded = Map.of(COW, HERBIVORE, WOLF, CARNIVORE);
        try {
            AnimalCard.publishLoaded(loaded);

            AnimalCardSyncPayload payload = AnimalCardReloadListener.syncPayload();
            AnimalCardReloadListener.acceptSyncPayload(payload);

            assertEquals(loaded, payload.cards());
            assertEquals(CARNIVORE, AnimalCard.of(EntityTypes.WOLF));
            assertEquals(HERBIVORE, AnimalCard.of(EntityTypes.COW));
            assertNull(AnimalCard.of(EntityTypes.PIG), "the load had no pig");

            AnimalCardReloadListener.acceptSyncPayload(
                    new AnimalCardSyncPayload(Map.of(COW, OMNIVORE)));

            assertEquals(OMNIVORE, AnimalCard.of(EntityTypes.COW));
            assertNull(AnimalCard.of(EntityTypes.WOLF), "the second sync had no wolf");
            assertEquals(loaded, AnimalCard.loaded(), "a sync changes no loaded card");
        } finally {
            AnimalCard.publishLoaded(before);
            AnimalCard.acceptSynced(Map.of());
        }
    }

    /**
     * A load with one card more than {@link AnimalCardSyncPayload#MAX_CARDS} sends the most cards,
     * each one of the load, and logs one warning that names both counts.
     */
    @Test
    void aLoadAboveTheMostCardsSendsTheMostWithOneWarning() {
        Map<Identifier, AnimalCard> before = AnimalCard.loaded();
        int max = AnimalCardSyncPayload.MAX_CARDS;
        Map<Identifier, AnimalCard> loaded = HashMap.newHashMap(max + 1);
        for (int i = 0; i <= max; i++) {
            loaded.put(file("animal_" + i), HERBIVORE);
        }
        List<String> log = new ArrayList<>();
        try {
            AnimalCard.publishLoaded(loaded);

            AnimalCardSyncPayload payload = AnimalCardReloadListener.syncPayload(log::add);

            assertEquals(max, payload.cards().size());
            for (Map.Entry<Identifier, AnimalCard> card : payload.cards().entrySet()) {
                assertEquals(loaded.get(card.getKey()), card.getValue(), card.getKey().toString());
            }
            assertEquals(1, log.size(), log.toString());
            assertTrue(log.getFirst().contains(max + " of " + (max + 1)), log.getFirst());
            assertEquals(max + 1, AnimalCard.loaded().size(), "the server keeps every card");
        } finally {
            AnimalCard.publishLoaded(before);
        }
    }

    @Test
    void aLoadAtTheMostCardsSendsEveryCardWithNoWarning() {
        Map<Identifier, AnimalCard> before = AnimalCard.loaded();
        int max = AnimalCardSyncPayload.MAX_CARDS;
        Map<Identifier, AnimalCard> loaded = HashMap.newHashMap(max);
        for (int i = 0; i < max; i++) {
            loaded.put(file("animal_" + i), CARNIVORE);
        }
        List<String> log = new ArrayList<>();
        try {
            AnimalCard.publishLoaded(loaded);

            AnimalCardSyncPayload payload = AnimalCardReloadListener.syncPayload(log::add);

            assertEquals(loaded, payload.cards());
            assertEquals(List.of(), log);
        } finally {
            AnimalCard.publishLoaded(before);
        }
    }

    /**
     * A file with three RGB numbers under {@code colours} gives a card with that set; a file of
     * before the key, a diet alone, gives a card with no set.
     */
    @Test
    void aCardWithNoColoursStillLoads() {
        List<String> log = new ArrayList<>();

        Map<Identifier, AnimalCard> cards =
                AnimalCardReloadListener.readAll(
                        Map.of(
                                COW,
                                json("{\"diet\": \"herbivore\"}"),
                                WOLF,
                                json(
                                        "{\"diet\": \"carnivore\","
                                                + " \"colours\": [15592941, 12103844, 8285786]}")),
                        log::add);

        assertEquals(HERBIVORE, cards.get(COW));
        assertEquals(Optional.empty(), cards.get(COW).colours());
        assertEquals(
                new AnimalCard(
                        Diet.CARNIVORE,
                        Optional.of(new ColourSet(0xED_ED_ED, 0xB8_B0_A4, 0x7E_6E_5A))),
                cards.get(WOLF));
        assertEquals(List.of(), log);
    }

    /**
     * Four colours, two, a number that is no RGB colour, a word and a null under {@code colours}
     * each leave the file out with one log line that names it; the good file of the same load still
     * loads.
     */
    @Test
    void fourColoursAreRefused() {
        Map<Identifier, JsonElement> files = new LinkedHashMap<>();
        files.put(file("four"), json("{\"diet\": \"herbivore\", \"colours\": [1, 2, 3, 4]}"));
        files.put(file("two"), json("{\"diet\": \"herbivore\", \"colours\": [1, 2]}"));
        files.put(
                file("too_large"),
                json("{\"diet\": \"herbivore\", \"colours\": [1, 2, 16777216]}"));
        files.put(file("word"), json("{\"diet\": \"herbivore\", \"colours\": \"red\"}"));
        files.put(file("null"), json("{\"diet\": \"herbivore\", \"colours\": null}"));
        files.put(COW, json("{\"diet\": \"herbivore\"}"));
        List<String> log = new ArrayList<>();

        Map<Identifier, AnimalCard> cards = AnimalCardReloadListener.readAll(files, log::add);

        assertEquals(Map.of(COW, HERBIVORE), cards);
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
