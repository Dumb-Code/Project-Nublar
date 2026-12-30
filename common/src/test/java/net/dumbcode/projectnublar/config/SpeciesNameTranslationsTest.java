package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The species name option on the shipped English language file: the genus by default and the full
 * name with {@code names.full_species_names} on, for a fossil ore, a fossil item and an animal.
 *
 * <p>The fossil item's name is built here as {@code FossilItem.getName} builds it; the GameTest
 * {@code aFossilNamesQualitySpeciesAndPiece} checks that the item's name is that component.
 */
class SpeciesNameTranslationsTest {

    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";
    private static final String TYRANNOSAURUS = "entity.projectnublar.tyrannosaurus_rex";
    private static final String TYRANNOSAURUS_ORE =
            "block.projectnublar.stone_tyrannosaurus_rex_fossil";
    private static final String VELOCIRAPTOR_DEEPSLATE_ORE =
            "block.projectnublar.deepslate_velociraptor_fossil";
    private static final Map<String, String> FULL_NAMES =
            Map.of(
                    "tyrannosaurus_rex", "Tyrannosaurus Rex",
                    "brachiosaurus", "Brachiosaurus Altithorax",
                    "dilophosaurus", "Dilophosaurus Wetherilli",
                    "gallimimus", "Gallimimus Bullatus",
                    "parasaurolophus", "Parasaurolophus Walkeri",
                    "triceratops", "Triceratops Horridus",
                    "velociraptor", "Velociraptor Mongoliensis");

    private Language previousLanguage;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void keepLanguage() {
        previousLanguage = Language.getInstance();
    }

    @AfterEach
    void restoreLanguage() {
        Language.inject(previousLanguage);
        NublarConfig.CLIENT_SPEC.acceptConfig(null);
    }

    @Test
    void theDefaultShowsTheGenusOnAnOreAFossilAndAnAnimal() throws IOException {
        useLanguage(withClientOption(false));

        assertEquals("Tyrannosaurus Fossil Ore", text(TYRANNOSAURUS_ORE));
        assertEquals("Deepslate Velociraptor Fossil Ore", text(VELOCIRAPTOR_DEEPSLATE_ORE));
        assertEquals("Common Tyrannosaurus Skull Fossil", fossilName());
        assertEquals("Tyrannosaurus", text(TYRANNOSAURUS));
    }

    @Test
    void theFullOptionShowsTheFullNameOnAnOreAFossilAndAnAnimal() throws IOException {
        useLanguage(withClientOption(true));

        assertEquals("Tyrannosaurus Rex Fossil Ore", text(TYRANNOSAURUS_ORE));
        assertEquals(
                "Deepslate Velociraptor Mongoliensis Fossil Ore", text(VELOCIRAPTOR_DEEPSLATE_ORE));
        assertEquals("Common Tyrannosaurus Rex Skull Fossil", fossilName());
        assertEquals("Tyrannosaurus Rex", text(TYRANNOSAURUS));
    }

    @Test
    void beforeTheClientFileLoadsTheGenusShows() throws IOException {
        Map<String, String> translations = shippedTranslations();
        SpeciesNameTranslations.applyClientChoice(translations);
        useLanguage(translations);

        assertEquals("Tyrannosaurus", text(TYRANNOSAURUS));
    }

    @Test
    void eachSpeciesHasItsGenusAndItsFullName() throws IOException {
        Map<String, String> genus = shippedTranslations();
        Map<String, String> full = shippedTranslations();
        SpeciesNameTranslations.useFullNames(full);

        for (Map.Entry<String, String> species : FULL_NAMES.entrySet()) {
            String key = "entity.projectnublar." + species.getKey();
            String fullName = species.getValue();
            assertEquals(fullName.substring(0, fullName.indexOf(' ')), genus.get(key), key);
            assertEquals(fullName, full.get(key), key);
        }
    }

    /** The looks with a name of their own (D1241). */
    @Test
    void theLooksWithTheirOwnNameHaveTheGenusAndTheFullName() throws IOException {
        Map<String, String> genus = shippedTranslations();
        Map<String, String> full = shippedTranslations();
        SpeciesNameTranslations.useFullNames(full);
        Map<String, String> looks =
                Map.of(
                        "velociraptor.sorna", "Velociraptor Galtuul",
                        "brachiosaurus.sorna", "Brachiosaurus Brancai",
                        "triceratops.prorsus", "Triceratops Prorsus",
                        "parasaurolophus.tubicen", "Parasaurolophus Tubicen",
                        "parasaurolophus.cyrtocristatus", "Parasaurolophus Cyrtocristatus");

        looks.forEach((look, fullName) -> {
            String key = "entity.projectnublar." + look;
            assertEquals(fullName.substring(0, fullName.indexOf(' ')), genus.get(key), key);
            assertEquals(fullName, full.get(key), key);
        });
    }

    @Test
    void aTwinKeyOfAnotherModChangesNothing() {
        Map<String, String> translations =
                new HashMap<>(
                        Map.of(
                                "entity.othermod.wolf",
                                "Wolf",
                                "entity.othermod.wolf" + SpeciesNameTranslations.FULL_NAME_SUFFIX,
                                "Canis Lupus"));

        SpeciesNameTranslations.useFullNames(translations);

        assertEquals("Wolf", translations.get("entity.othermod.wolf"));
    }

    /** The shipped texts after the language load applies a client file with this option value. */
    private static Map<String, String> withClientOption(boolean fullSpeciesNames)
            throws IOException {
        CommentedConfig client = CommentedConfig.inMemory();
        NublarConfig.CLIENT_SPEC.correct(client);
        client.set("names.full_species_names", fullSpeciesNames);
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(client));
        Map<String, String> translations = shippedTranslations();
        SpeciesNameTranslations.applyClientChoice(translations);
        return translations;
    }

    private static Map<String, String> shippedTranslations() throws IOException {
        Map<String, String> translations = new HashMap<>();
        try (InputStream stream = SpeciesNameTranslationsTest.class.getResourceAsStream(EN_US)) {
            assertNotNull(stream, EN_US + " is missing from the test classpath");
            Language.loadFromJson(stream, translations::put);
        }
        return translations;
    }

    private static void useLanguage(Map<String, String> translations) {
        Language.inject(new MapLanguage(translations));
    }

    private static String text(String key) {
        return Component.translatable(key).getString();
    }

    private static String fossilName() {
        return Component.translatable(
                        "item.projectnublar.fossil",
                        Component.translatable("quality.projectnublar.common"),
                        Component.translatable(TYRANNOSAURUS),
                        Component.translatable("piece.projectnublar.tyrannosaurus_skull"))
                .getString();
    }

    /** A language that reads a fixed map of texts, as the client language does after it loads. */
    private static final class MapLanguage extends Language {
        private final Map<String, String> storage;

        private MapLanguage(Map<String, String> storage) {
            this.storage = Map.copyOf(storage);
        }

        @Override
        public String getOrDefault(String key, String defaultValue) {
            return storage.getOrDefault(key, defaultValue);
        }

        @Override
        public boolean has(String key) {
            return storage.containsKey(key);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText text) {
            throw new UnsupportedOperationException("The tests read plain strings only");
        }
    }
}
