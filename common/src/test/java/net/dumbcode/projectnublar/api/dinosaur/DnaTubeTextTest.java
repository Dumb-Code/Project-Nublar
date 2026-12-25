package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The DNA tube's name and tooltip, and the SSD's name, in the shipped English language. */
class DnaTubeTextTest {
    private static Language original;

    @BeforeAll
    static void useEnglish() throws IOException {
        TestBootstrap.ensure();
        original = Language.getInstance();
        Map<String, String> translations = new HashMap<>();
        try (InputStream stream =
                DnaTubeTextTest.class.getResourceAsStream(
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

    @Test
    void theTooltipOfAnIdentifiedTubeHasNoSpeciesAndNoStateLine() {
        DNAData pig = new DNAData();
        pig.setEntityType(EntityTypes.PIG);
        pig.setDnaPercentage(0.5);

        assertEquals("Pig DNA", pig.getTubeName().getString());
        assertEquals(List.of("50% DNA"), tooltipOf(pig));
    }

    @Test
    void anUnidentifiedTubeShowsItsPercentOnly() {
        DNAData amber = parse(savedParrot());
        amber.setState(DnaState.UNIDENTIFIED);

        assertEquals("Unidentified DNA", amber.getTubeName().getString());
        assertEquals(List.of("34.5% DNA"), tooltipOf(amber));
    }

    /** Two tubes that do not stack because of their biome look different, also from amber. */
    @Test
    void onlyATubeThatRemembersItsBiomeShowsWhereItIsFrom() {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityTypes.PIG);
        sample.setDnaPercentage(0.5);
        sample.setBiomeGroup(BiomeGroup.CAVES);
        assertEquals(List.of("50% DNA"), tooltipOf(sample));

        sample.setBiome(Identifier.withDefaultNamespace("lush_caves"));
        assertEquals(List.of("50% DNA", "Caves: Lush Caves"), tooltipOf(sample));
        sample.setState(DnaState.UNIDENTIFIED);
        assertEquals(List.of("50% DNA", "Caves: Lush Caves"), tooltipOf(sample));
        sample.setBiome(Identifier.parse("more_caves:wet_cave"));
        assertEquals(List.of("50% DNA", "Caves: more_caves:wet_cave"), tooltipOf(sample));
    }

    @Test
    void theTooltipKeepsPercentQualityVariantAndFishColours() {
        CompoundTag tag = savedParrot();
        tag.putString("fishPatternColor", "orange");
        tag.putString("fishBaseColor", "white");
        DNAData sample = parse(tag);

        assertEquals(List.of("34.5% DNA", "Red", "Fish colours: Orange, White"), tooltipOf(sample));
        // The percent of a sample with a quality comes from the config, so only its own line
        // counts.
        sample.setQuality(Quality.PRISTINE);
        assertEquals(
                List.of("Pristine", "Red", "Fish colours: Orange, White"),
                tooltipOf(sample).subList(1, 4));
    }

    /** The syringe says "Tabby Cat"; the tube is "Cat DNA" already, so its line is "Tabby". */
    @Test
    void theTubeNamesEveryVariantWithoutItsAnimal() {
        HolderLookup.Provider registries = VanillaRegistries.createLookup();
        int animals = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            List<String> variants = AnimalVariants.all(type, registries);
            animals += variants.isEmpty() ? 0 : 1;
            String animal = " " + type.getDescription().getString();
            for (String variant : variants) {
                DNAData sample = variantSample(type, variant);
                String full = sample.getDonorLabel().getString();
                assertTrue(full.contains(animal), full);
                assertEquals(List.of(full.replace(animal, "")), tooltipOf(sample));
            }
        }
        assertEquals(13, animals, "animals with variants");
        assertEquals(
                List.of("Spotted"),
                tooltipOf(variantSample(EntityTypes.WOLF, "minecraft:spotted")));
        assertEquals(
                List.of("Chestnut with White Dots"),
                tooltipOf(variantSample(EntityTypes.HORSE, "chestnut.white_dots")));
    }

    /** The words of an id can equal its line, so this reads the keys too. */
    @Test
    void everyVariantHasItsOwnShortLine() {
        HolderLookup.Provider registries = VanillaRegistries.createLookup();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            for (String variant : AnimalVariants.all(type, registries)) {
                Identifier coat =
                        Identifier.parse(variant).withPath(AnimalVariants.coatKey(variant));
                String animal = EntityType.getKey(type).getPath();
                String key = coat.toLanguageKey("tooltip.projectnublar.syringe." + animal);
                assertTrue(Language.getInstance().has(key), key);
                assertTrue(Language.getInstance().has(key + ".short"), key + ".short");
            }
        }
    }

    /** A row of the animal picker's coat list: a marking gives no colour, so it has no name. */
    @Test
    void aCoatIsNamedAloneAndWithoutAMarking() {
        assertEquals("Rusty", coatLabel(EntityTypes.WOLF, "minecraft:rusty"));
        assertEquals("Dark Brown", coatLabel(EntityTypes.HORSE, "dark_brown.white_dots"));
        assertEquals("Golden Retriever", coatLabel(EntityTypes.WOLF, "more_dogs:golden_retriever"));
        assertEquals("Wolf", coatLabel(EntityTypes.WOLF, null));
        assertEquals(
                "5 coats",
                Component.translatable("gui.projectnublar.sequencer.edit.picker.coats", 5)
                        .getString());
    }

    private static String coatLabel(EntityType<?> type, String variant) {
        return variantSample(type, variant).getCoatLabel().getString();
    }

    @Test
    void aVariantOfADataPackShowsTheWordsOfItsId() {
        assertEquals(
                List.of("Golden Retriever"),
                tooltipOf(variantSample(EntityTypes.WOLF, "more_dogs:golden_retriever")));
    }

    @Test
    void twoVariantsOfADataPackHaveDifferentRowNames() {
        assertEquals(
                "Golden Retriever Wolf",
                variantSample(EntityTypes.WOLF, "more_dogs:golden_retriever")
                        .getDonorLabel()
                        .getString());
    }

    @Test
    void aFullTubeKeepsItsStateLine() {
        DNAData full = new DNAData();
        full.setEntityType(EntityTypes.PIG);
        full.setDnaPercentage(1);
        full.setState(DnaState.FULL);

        assertEquals(List.of("100% DNA", "Full"), tooltipOf(full));
    }

    @Test
    void aTubeSavedBy0033KeepsItsDataAndGetsTheNewName() {
        DNAData loaded = parse(savedParrot());

        assertEquals(EntityTypes.PARROT, loaded.getEntityType());
        assertEquals(0.345, loaded.getDnaPercentage(), 1.0e-9);
        assertEquals("red_blue", loaded.getVariant());
        assertEquals(DnaSource.FOSSIL, loaded.getSource());
        assertEquals(DnaState.IDENTIFIED, loaded.getState());
        assertEquals(DyeColor.BLACK, loaded.gettFish1());
        assertEquals("Parrot DNA", loaded.getTubeName().getString());
    }

    @Test
    void theSsdItemNameIsInCapitals() {
        assertEquals("SSD", Component.translatable("item.projectnublar.ssd").getString());
    }

    /** A sample with the keys that 0.0.33 wrote. */
    private static CompoundTag savedParrot() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", 1);
        tag.putString("entityType", "minecraft:parrot");
        tag.putDouble("dnaPercentage", 0.345);
        tag.putString("variant", "red_blue");
        tag.putString("source", "fossil");
        tag.putString("state", "identified");
        return tag;
    }

    private static DNAData variantSample(EntityType<?> type, String variant) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setVariant(variant);
        return sample;
    }

    private static DNAData parse(CompoundTag tag) {
        return DNAData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    private static List<String> tooltipOf(DNAData sample) {
        List<String> lines = new ArrayList<>();
        sample.createTooltip(line -> lines.add(line.getString()));
        return List.copyOf(lines);
    }
}
