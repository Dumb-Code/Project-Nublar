package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The texts of the info card in the shipped English: time period, diet and clone stats. */
class InfoCardTextTest {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";
    private static final AnimalCard CARNIVORE = new AnimalCard(AnimalCard.Diet.CARNIVORE);
    private static final AnimalCard HERBIVORE = new AnimalCard(AnimalCard.Diet.HERBIVORE);

    private Language previousLanguage;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void useShippedEnglish() throws IOException {
        previousLanguage = Language.getInstance();
        Map<String, String> texts = new HashMap<>();
        try (InputStream stream = InfoCardTextTest.class.getResourceAsStream(EN_US)) {
            assertNotNull(stream, EN_US + " is missing from the test classpath");
            Language.loadFromJson(stream, texts::put);
        }
        Language.inject(new ShippedLanguage(Map.copyOf(texts)));
    }

    @AfterEach
    void restoreLanguage() {
        Language.inject(previousLanguage);
    }

    private static SpeciesProjection species(String period) {
        return new SpeciesProjection(Constants.modLoc("tyrannosaurus_rex"), 4F, period);
    }

    @Test
    void aDinosaurShowsItsPeriodAndItsDiet() {
        assertEquals(
                "Cretaceous · Carnivore",
                InfoCard.facts(species("cretaceous"), CARNIVORE).getString());
    }

    @Test
    void aVanillaAnimalIsModern() {
        assertEquals("Modern · Herbivore", InfoCard.facts(null, HERBIVORE).getString());
    }

    @Test
    void anAnimalWithNoCardShowsItsPeriodAlone() {
        assertEquals("Modern", InfoCard.facts(null, null).getString());
        assertEquals("Jurassic", InfoCard.facts(species("jurassic"), null).getString());
    }

    @Test
    void aPeriodWithNoTextShowsItsName() {
        assertEquals("Late Triassic", InfoCard.facts(species("late_triassic"), null).getString());
    }

    @Test
    void theStatsRowCountsTheEggsOfTheSpeciesOnThisDrive() {
        DriveData drive =
                DriveData.EMPTY
                        .withHatch(EntityTypes.COW)
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withHatch(EntityTypes.PIG);

        List<InfoCard.Stat> cow = InfoCard.stats(drive, EntityTypes.COW);

        assertEquals(
                List.of("2 Hatched", "1 Failed"),
                cow.stream()
                        .map(stat -> stat.value().getString() + " " + stat.label().getString())
                        .toList());
        assertEquals(0xFFFFFFFF, cow.get(0).colour());
        assertEquals(0xFFE08080, cow.get(1).colour(), "a failure is red");
        assertEquals(
                "0", InfoCard.stats(DriveData.EMPTY, EntityTypes.COW).get(1).value().getString());
    }

    /** A language that reads the shipped texts. */
    private static final class ShippedLanguage extends Language {
        private final Map<String, String> texts;

        private ShippedLanguage(Map<String, String> texts) {
            this.texts = texts;
        }

        @Override
        public String getOrDefault(String key, String defaultValue) {
            return texts.getOrDefault(key, defaultValue);
        }

        @Override
        public boolean has(String key) {
            return texts.containsKey(key);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText text) {
            return sink -> true;
        }
    }
}
