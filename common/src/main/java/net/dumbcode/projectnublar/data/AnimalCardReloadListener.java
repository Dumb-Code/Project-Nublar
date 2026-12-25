package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.dumbcode.projectnublar.network.s2c.AnimalCardSyncPayload;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

/**
 * Loads the animal card files, {@code data/<namespace>/animal_card/<entity path>.json} (engineering
 * backlog F1.4 "The card shows real species data"), into {@link AnimalCard#loaded()} on every data
 * pack load and reload. A card's id is its file id, which is the id of the animal's entity type:
 * {@code data/minecraft/animal_card/cow.json} is the card of {@code minecraft:cow}.
 *
 * <p>A file is a JSON object with {@code diet}, the lowercase name of an {@link AnimalCard.Diet},
 * and the optional {@code colours}, a list of three RGB numbers ({@link AnimalCard.ColourSet}); a
 * file with no {@code colours} gives a card with none. A file that is not a JSON object, whose
 * {@code diet} is missing or another word, or whose {@code colours} is not three RGB numbers, is
 * left out with one error line that names it; the other files load. Each load replaces every card
 * at once. Unknown keys give one warning per card and do not change its other values.
 *
 * <p>The listener also builds the server's sync of the cards ({@link #syncPayload()}) and gives a
 * client the cards that the server sent ({@link #acceptSyncPayload}). Vanilla scans the files on a
 * worker thread and calls {@link #apply} on the thread that drives the load; {@link
 * AnimalCard#publishLoaded} is safe from any thread.
 */
public final class AnimalCardReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    /** The data pack folder of the card files. */
    private static final FileToIdConverter FILES = FileToIdConverter.json("animal_card");

    private static final String DIET_KEY = "diet";
    private static final String COLOURS_KEY = "colours";
    private static final String DIET_NAMES = dietNames();
    private static final Consumer<String> ERROR_LOG = message -> Constants.LOG.error("{}", message);
    private static final Consumer<String> WARN_LOG = message -> Constants.LOG.warn("{}", message);

    /** Creates the listener of the {@code animal_card} folder. */
    public AnimalCardReloadListener() {
        super(ExtraCodecs.JSON, FILES);
    }

    /** Reads every file, publishes the cards and logs one summary line. */
    @Override
    protected void apply(
            Map<Identifier, JsonElement> files,
            ResourceManager resourceManager,
            ProfilerFiller profiler) {
        var listed = PackNames.list(files, resourceManager, FILES);
        Map<Identifier, AnimalCard> cards =
                readAll(listed.json(), listed.packs(), ERROR_LOG, WARN_LOG);
        AnimalCard.publishLoaded(cards);
        Constants.LOG.info(
                "Loaded {} animal cards from {} animal card files",
                cards.size(),
                listed.json().size());
    }

    /**
     * Reads the card of each file, as the class Javadoc says, and sends one line for each file left
     * out to {@code errorLog}. Package-private for {@code AnimalCardReloadListenerTest}.
     *
     * @param files the parsed files, by file id
     * @param errorLog takes one line for each file left out
     * @return the cards by file id: an immutable map
     */
    static Map<Identifier, AnimalCard> readAll(
            Map<Identifier, JsonElement> files, Consumer<String> errorLog) {
        return readAll(files, Map.of(), errorLog, WARN_LOG);
    }

    static Map<Identifier, AnimalCard> readAll(
            Map<Identifier, JsonElement> files,
            Map<Identifier, String> packs,
            Consumer<String> errorLog,
            Consumer<String> warnLog) {
        Map<Identifier, AnimalCard> cards = HashMap.newHashMap(files.size());
        for (Map.Entry<Identifier, JsonElement> file : files.entrySet()) {
            AnimalCard card =
                    read(
                            PackNames.describe(file.getKey(), packs),
                            file.getValue(),
                            errorLog,
                            warnLog);
            if (card != null) {
                cards.put(file.getKey(), card);
            }
        }
        return Map.copyOf(cards);
    }

    /** The card of one file, or null after one line to {@code errorLog}. */
    private static @Nullable AnimalCard read(
            String fileId, JsonElement file, Consumer<String> errorLog, Consumer<String> warnLog) {
        if (!file.isJsonObject()) {
            errorLog.accept("Animal card file " + fileId + " left out: it is not a JSON object");
            return null;
        }
        JsonObject root = file.getAsJsonObject();
        warnUnknownKeys(fileId, root, warnLog);
        JsonElement dietJson = root.get(DIET_KEY);
        if (dietJson == null) {
            errorLog.accept("Animal card file " + fileId + " left out: it has no \"diet\"");
            return null;
        }
        AnimalCard.Diet diet =
                AnimalCard.Diet.CODEC.parse(JsonOps.INSTANCE, dietJson).result().orElse(null);
        if (diet == null) {
            errorLog.accept(
                    "Animal card file "
                            + fileId
                            + " left out: its \"diet\" "
                            + dietJson
                            + " is not "
                            + DIET_NAMES);
            return null;
        }
        JsonElement coloursJson = root.get(COLOURS_KEY);
        if (coloursJson == null) {
            return new AnimalCard(diet);
        }
        AnimalCard.ColourSet colours =
                AnimalCard.ColourSet.CODEC
                        .parse(JsonOps.INSTANCE, coloursJson)
                        .result()
                        .orElse(null);
        if (colours == null) {
            errorLog.accept(
                    "Animal card file "
                            + fileId
                            + " left out: its \"colours\" "
                            + coloursJson
                            + " is not three RGB numbers from 0 to "
                            + AnimalCard.ColourSet.MAX_RGB);
            return null;
        }
        return new AnimalCard(diet, Optional.of(colours));
    }

    private static void warnUnknownKeys(String fileId, JsonObject root, Consumer<String> warnLog) {
        StringJoiner unknown = new StringJoiner(", ");
        for (String key : root.keySet()) {
            if (!key.equals(DIET_KEY)
                    && !key.equals(COLOURS_KEY)
                    && !key.startsWith("_")
                    && !SpeciesValidation.LOAD_CONDITION_KEYS.contains(key)) {
                unknown.add(key.isEmpty() ? "\"\"" : key);
            }
        }
        if (unknown.length() > 0) {
            warnLog.accept("Animal card file " + fileId + " has unknown keys: " + unknown);
        }
    }

    private static String dietNames() {
        AnimalCard.Diet[] diets = AnimalCard.Diet.values();
        StringBuilder names = new StringBuilder(diets[0].getSerializedName());
        for (int i = 1; i < diets.length; i++) {
            names.append(i == diets.length - 1 ? " or " : ", ");
            names.append(diets[i].getSerializedName());
        }
        return names.toString();
    }

    /**
     * Returns the payload that gives a client every card of the current load. Server side: the
     * loaders call it when a player joins and after {@code /reload}. A load with more than {@link
     * AnimalCardSyncPayload#MAX_CARDS} cards sends that many and logs one warning.
     *
     * @return a new payload
     */
    public static AnimalCardSyncPayload syncPayload() {
        return syncPayload(WARN_LOG);
    }

    /**
     * Returns the payload as {@link #syncPayload()} does, and sends the one line of a cut load to
     * {@code warnLog} instead of the server log. Package-private for {@code
     * AnimalCardReloadListenerTest}.
     */
    static AnimalCardSyncPayload syncPayload(Consumer<String> warnLog) {
        Map<Identifier, AnimalCard> cards = AnimalCard.loaded();
        if (cards.size() <= AnimalCardSyncPayload.MAX_CARDS) {
            return new AnimalCardSyncPayload(cards);
        }
        warnLog.accept(
                "The animal card sync sends "
                        + AnimalCardSyncPayload.MAX_CARDS
                        + " of "
                        + cards.size()
                        + " cards; clients get no card for the rest");
        Map<Identifier, AnimalCard> first = HashMap.newHashMap(AnimalCardSyncPayload.MAX_CARDS);
        for (Map.Entry<Identifier, AnimalCard> card : cards.entrySet()) {
            if (first.size() == AnimalCardSyncPayload.MAX_CARDS) {
                break;
            }
            first.put(card.getKey(), card.getValue());
        }
        return new AnimalCardSyncPayload(first);
    }

    /**
     * Gives this client the cards that the server sent ({@link AnimalCard#acceptSynced}). Client
     * side: the sync handler calls it on the client thread. The loaded cards of an integrated
     * server do not change. It lives here, not in {@code NublarPayloads}, because the {@code
     * network} package must not depend on {@code api.dinosaur}, which closes a package cycle.
     *
     * @param payload the server's sync
     */
    public static void acceptSyncPayload(AnimalCardSyncPayload payload) {
        AnimalCard.acceptSynced(payload.cards());
    }
}
