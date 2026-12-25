package net.dumbcode.projectnublar.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Syringe names and tooltip lines in English and with translated donor names. */
class SyringeTextTest {
    private static Language original;
    private static Language english;

    @BeforeAll
    static void useEnglish() throws IOException {
        TestBootstrap.ensure();
        original = Language.getInstance();
        Map<String, String> translations = new HashMap<>();
        try (InputStream stream =
                SyringeTextTest.class.getResourceAsStream(
                        "/assets/projectnublar/lang/en_us.json")) {
            assertNotNull(stream);
            Language.loadFromJson(stream, translations::put);
        }
        useTranslations(translations);
        english = Language.getInstance();
    }

    private static void useTranslations(Map<String, String> translations) {
        Language previous = Language.getInstance();
        Language.inject(
                new Language() {
                    @Override
                    public String getOrDefault(String key, String fallback) {
                        return translations.getOrDefault(key, previous.getOrDefault(key, fallback));
                    }

                    @Override
                    public boolean has(String key) {
                        return translations.containsKey(key) || previous.has(key);
                    }

                    @Override
                    public boolean isDefaultRightToLeft() {
                        return false;
                    }

                    @Override
                    public FormattedCharSequence getVisualOrder(FormattedText text) {
                        return previous.getVisualOrder(text);
                    }
                });
    }

    @AfterEach
    void restoreEnglish() {
        Language.inject(english);
    }

    @AfterAll
    static void restoreLanguage() {
        Language.inject(original);
    }

    private static DNAData sample(EntityType<?> type, String variant) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setVariant(variant);
        sample.setDnaPercentage(0.64);
        return sample;
    }

    private static List<String> text(DNAData sample) {
        List<String> lines = new ArrayList<>();
        lines.add(SyringeItem.sampleName().getString());
        SyringeItem.appendSampleTooltip(sample, line -> lines.add(line.getString()));
        return lines;
    }

    @Test
    void embryoWithADonorNamesTheAnimal() {
        assertEquals(
                "Embryo Syringe (Turtle)",
                Component.translatable(
                                "item.projectnublar.syringe.embryo_of",
                                EntityTypes.TURTLE.getDescription())
                        .getString());
    }

    @Test
    void embryoWithoutADonorHasThePlainName() {
        assertEquals(
                "Embryo Syringe",
                Component.translatable("item.projectnublar.syringe.embryo").getString());
    }

    @Test
    void withKatzeAndPapageiTheSamplesOfATabbyCatAndARedParrotNameTheCoatAsTheirSyringesDo() {
        useTranslations(
                Map.of(
                        "entity.minecraft.cat", "Katze",
                        "entity.minecraft.parrot", "Papagei",
                        "tooltip.projectnublar.syringe.cat.minecraft.tabby", "Getigerte Katze",
                        "tooltip.projectnublar.syringe.parrot.minecraft.red_blue",
                                "Roter Papagei"));

        assertSampleLabel(sample(EntityTypes.CAT, "minecraft:tabby"), "Getigerte Katze");
        assertSampleLabel(sample(EntityTypes.PARROT, "red_blue"), "Roter Papagei");
    }

    @Test
    void anAnimalWhoseNameOnlyHoldsTheLettersCatGetsNoCoat() {
        useTranslations(Map.of("entity.minecraft.cow", "Cattle"));
        assertSampleLabel(sample(EntityTypes.COW, null), "Cattle");
    }

    private static void assertSampleLabel(DNAData sample, String expected) {
        List<String> lines = new ArrayList<>();
        FossilItem.appendSampleTooltip(sample, line -> lines.add(line.getString()));
        assertEquals(List.of(expected), lines);
        assertEquals("64% " + expected + " DNA", text(sample).getLast());
    }

    @Test
    void aRedParrotNamesItsColourAndPercentOnce() {
        assertEquals(
                List.of("DNA Filled Syringe", "64% Red Parrot DNA"),
                text(sample(EntityTypes.PARROT, "red_blue")));
    }

    @Test
    void aCowNamesItsSpeciesEvenAtZeroPercent() {
        DNAData cow = sample(EntityTypes.COW, null);
        cow.setDnaPercentage(0);
        assertEquals(List.of("DNA Filled Syringe", "0% Cow DNA"), text(cow));
    }

    @Test
    void aTropicalFishNamesItsPatternAndBaseColours() {
        CompoundTag tag = new CompoundTag();
        tag.putString("entityType", "minecraft:tropical_fish");
        tag.putDouble("dnaPercentage", 0.64);
        tag.putString("fishPatternColor", "orange");
        tag.putString("fishBaseColor", "white");
        DNAData fish = DNAData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(
                List.of(
                        "DNA Filled Syringe",
                        "64% Tropical Fish DNA",
                        "Fish colours: Orange, White"),
                text(fish));
        tag.putString("fishPatternColor", "black");
        fish = DNAData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals("Fish colours: Black, White", text(fish).getLast());
    }

    @Test
    void everyVanillaParrotAndCatVariantHasAnEnglishDonorLabel() {
        var parrots =
                Map.of(
                        "red_blue",
                        "Red",
                        "blue",
                        "Blue",
                        "green",
                        "Green",
                        "yellow_blue",
                        "Yellow",
                        "gray",
                        "Gray");
        parrots.forEach((id, label) ->
                assertEquals(
                        "64% " + label + " Parrot DNA",
                        text(sample(EntityTypes.PARROT, id)).getLast()));
        var cats =
                List.of(
                        "Tabby",
                        "Black",
                        "Red",
                        "Siamese",
                        "British Shorthair",
                        "Calico",
                        "Persian",
                        "Ragdoll",
                        "White",
                        "Jellie",
                        "All Black");
        for (String breed : cats) {
            String id = "minecraft:" + breed.toLowerCase(Locale.ROOT).replace(' ', '_');
            assertEquals("64% " + breed + " Cat DNA", text(sample(EntityTypes.CAT, id)).getLast());
        }
    }

    /** A variant with no line of its own would show the name of the species, or of its coat. */
    @Test
    void everyVariantOfEveryAnimalHasItsOwnEnglishName() {
        HolderLookup.Provider registries = VanillaRegistries.createLookup();
        int animals = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            List<String> variants = AnimalVariants.all(type, registries);
            if (variants.isEmpty()) {
                continue;
            }
            animals++;
            Set<String> names = new HashSet<>(text(sample(type, null)));
            for (String variant : variants) {
                String name = text(sample(type, variant)).getLast();
                assertTrue(names.add(name), type + " " + variant + " shows only: " + name);
            }
        }
        assertEquals(13, animals, "animals with variants");
        assertEquals(
                "64% Spotted Wolf DNA",
                text(sample(EntityTypes.WOLF, "minecraft:spotted")).getLast());
        assertEquals(
                "64% Chestnut Horse with White Dots DNA",
                text(sample(EntityTypes.HORSE, "chestnut.white_dots")).getLast());
    }
}
