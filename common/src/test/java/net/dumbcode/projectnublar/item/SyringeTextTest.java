package net.dumbcode.projectnublar.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Syringe names and complete tooltip lines in the shipped English language. */
class SyringeTextTest {
    private static Language original;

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
        Language.inject(
                new Language() {
                    @Override
                    public String getOrDefault(String key, String fallback) {
                        return translations.getOrDefault(key, original.getOrDefault(key, fallback));
                    }

                    @Override
                    public boolean has(String key) {
                        return translations.containsKey(key) || original.has(key);
                    }

                    @Override
                    public boolean isDefaultRightToLeft() {
                        return false;
                    }

                    @Override
                    public FormattedCharSequence getVisualOrder(FormattedText text) {
                        return original.getVisualOrder(text);
                    }
                });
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

    private static List<String> text(DNAData sample, boolean donor) {
        List<String> lines = new ArrayList<>();
        lines.add(SyringeItem.sampleName(donor).getString());
        SyringeItem.appendSampleTooltip(sample, donor, line -> lines.add(line.getString()));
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
    void aRedParrotNamesItsColourAndPercentOnce() {
        assertEquals(
                List.of("DNA Filled Syringe", "Contains 64% Red Parrot DNA"),
                text(sample(EntityTypes.PARROT, "red_blue"), true));
    }

    @Test
    void aCowNamesItsSpeciesEvenAtZeroPercent() {
        DNAData cow = sample(EntityTypes.COW, null);
        cow.setDnaPercentage(0);
        assertEquals(List.of("DNA Filled Syringe", "Contains 0% Cow DNA"), text(cow, true));
    }

    @Test
    void anAllayExplainsWhyThereIsNoUsableDna() {
        assertEquals(
                List.of("Filled Syringe", "No usable DNA", "Allay is not a donor"),
                text(sample(EntityTypes.ALLAY, null), false));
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
                        "Contains 64% Tropical Fish DNA",
                        "Fish colours: Orange, White"),
                text(fish, true));
        tag.putString("fishPatternColor", "black");
        fish = DNAData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals("Fish colours: Black, White", text(fish, true).getLast());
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
                        "Contains 64% " + label + " Parrot DNA",
                        text(sample(EntityTypes.PARROT, id), true).getLast()));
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
            assertEquals(
                    "Contains 64% " + breed + " Cat DNA",
                    text(sample(EntityTypes.CAT, id), true).getLast());
        }
    }
}
