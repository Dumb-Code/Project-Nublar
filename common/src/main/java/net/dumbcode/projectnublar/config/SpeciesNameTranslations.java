package net.dumbcode.projectnublar.config;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;

/**
 * The client's choice between the genus and the full species name, applied to the language when it
 * loads.
 *
 * <p>The language file holds both forms of each species name. A name key, such as {@code
 * entity.projectnublar.tyrannosaurus_rex}, holds the genus ("Tyrannosaurus"). Its twin key, the
 * same key with {@link #FULL_NAME_SUFFIX} at the end, holds the full name ("Tyrannosaurus Rex").
 * With {@code names.full_species_names} on, each twin's text replaces the text of its name key.
 * Every text made from a name key then shows the full name: animal names, fossil and fossil ore
 * names, tooltips, and the translatable components that a server sends. A server needs no setting,
 * because it sends the key and each client looks the key up in its own language.
 *
 * <p>Game-thread-only: the client loads its language on the client thread.
 */
public final class SpeciesNameTranslations {

    /** The end of a twin key: the key that holds the full species name of a name key. */
    public static final String FULL_NAME_SUFFIX = ".full_name";

    /** Only this mod's keys take a twin's text, so a key of another mod with the suffix stays. */
    private static final String MOD_KEY_PART = "." + Constants.MODID + ".";

    private SpeciesNameTranslations() {
        throw new AssertionError("No instances");
    }

    /**
     * Applies the client option {@code names.full_species_names} to a language that loads. With the
     * option on, the full names replace the genus. With the option off, or before the client file
     * loads, the map does not change.
     *
     * @param translations the language's texts by key, before the game freezes them; changed in
     *     place
     * @throws NullPointerException if {@code translations} is null
     */
    public static void applyClientChoice(Map<String, String> translations) {
        Objects.requireNonNull(translations, "translations");
        if (NublarConfig.fullSpeciesNames()) {
            useFullNames(translations);
        }
    }

    /** Gives each of this mod's keys that has a twin key the twin's text, the full name. */
    static void useFullNames(Map<String, String> translations) {
        Map<String, String> fullNames = new HashMap<>();
        for (Map.Entry<String, String> entry : translations.entrySet()) {
            String key = entry.getKey();
            if (key.endsWith(FULL_NAME_SUFFIX) && key.contains(MOD_KEY_PART)) {
                String nameKey = key.substring(0, key.length() - FULL_NAME_SUFFIX.length());
                fullNames.put(nameKey, entry.getValue());
            }
        }
        translations.putAll(fullNames);
    }
}
