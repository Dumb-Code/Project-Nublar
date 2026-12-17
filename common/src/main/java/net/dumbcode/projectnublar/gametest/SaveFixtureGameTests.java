package net.dumbcode.projectnublar.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Morph;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Golden saves that need the server's item, component and dinosaur registries. */
public final class SaveFixtureGameTests {
    private static final String PROPERTY = "projectnublar.saveFixtures";
    private static final String DNA = "projectnublar:dna_data";
    private static final String GENOME = "projectnublar:dino_data";
    private static final int VERSION = 1;

    private final GameTestHelper helper;
    private final Path folder;

    private SaveFixtureGameTests(GameTestHelper helper) {
        this.helper = helper;
        String directory = System.getProperty(PROPERTY);
        helper.assertTrue(
                directory != null && !directory.isBlank(),
                "Missing -D" + PROPERTY + "=<path to common/src/test/resources/saves>");
        folder = Path.of(directory, "v" + VERSION);
    }

    /** Loads both items and the adult, then hatches the overdue egg on its first tick. */
    public static void thePlacedEggFixtureGivesOneBabyWithItsGenomeAndItsPinnedUuidAndNoEgg(
            GameTestHelper helper) {
        var tests = new SaveFixtureGameTests(helper);
        tests.checkItem("dna_item", DNA);
        tests.checkItem("incubated_egg_item", GENOME);
        tests.checkAdult();
        var fixture = tests.read("placed_egg");
        var egg = tests.loadEgg(fixture);
        egg.tick();
        // The other arenas load the same pinned UUIDs in the same level.
        tests.onlyBaby(fixture.expected(), VERSION).discard();
        helper.succeed();
    }

    /** Keeps the intact egg, its deadline and its genome when the hatchling has no room. */
    public static void theBlockedPlacedEggFixtureKeepsItsEggAndGivesNoBaby(GameTestHelper helper) {
        var tests = new SaveFixtureGameTests(helper);
        var fixture = tests.read("placed_egg");
        var egg = tests.loadEgg(fixture);
        helper.setBlock(GenomeGameTests.ANIMAL_POS, Blocks.STONE);
        egg.tick();
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, "blocked hatch");
        tests.onlyEgg(egg);
        tests.checkEgg(egg, fixture.expected(), VERSION);
        egg.discard();
        helper.succeed();
    }

    /** Saves both candidates after hatching and restores every entity vanilla would keep. */
    public static void afterTheHatchASaveAndLoadOfEggAndBabyStillGivesOneBabyAndNoEgg(
            GameTestHelper helper) {
        var tests = new SaveFixtureGameTests(helper);
        var fixture = tests.read("placed_egg");
        var egg = tests.loadEgg(fixture);
        egg.tick();
        Dinosaur baby = tests.onlyBaby(fixture.expected(), VERSION);
        DinoData rolled = baby.getDinoData().copy();
        float health = baby.getMaxHealth();
        helper.assertValueEqual(baby.getHealth(), health, "hatchling health before its first tick");

        List<CompoundTag> saved = new ArrayList<>();
        for (Entity candidate : List.of(egg, baby)) {
            var output = tests.output();
            if (candidate.save(output)) {
                saved.add(output.buildResult());
            }
        }
        helper.assertValueEqual(saved.size(), 1, "entities saved after the hatch");
        baby.discard();
        helper.assertTrue(tests.animals().isEmpty(), "original baby still present");
        for (CompoundTag tag : saved) {
            tests.add(tests.load(tag, SaveVersion.CURRENT));
        }
        Dinosaur restored = tests.onlyBaby(fixture.expected(), SaveVersion.CURRENT);
        helper.assertValueEqual(restored.getDinoData(), rolled, "reloaded baby genome and rolls");
        helper.assertValueEqual(restored.getHealth(), health, "reloaded baby health");
        restored.discard();
        helper.succeed();
    }

    private Fixture read(String name) {
        Path source = folder.resolve(name + ".snbt");
        Path sidecar = folder.resolve(name + ".json");
        try {
            return new Fixture(
                    TagParser.parseCompoundFully(Files.readString(source)),
                    JsonParser.parseString(Files.readString(sidecar)).getAsJsonObject());
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot read " + source + " and " + sidecar, failure);
        } catch (CommandSyntaxException failure) {
            throw new IllegalArgumentException("Invalid golden save " + source, failure);
        }
    }

    private void checkItem(String name, String component) {
        var fixture = read(name);
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        checkComponentVersion(fixture.saved(), component, VERSION);
        ItemStack stack = ItemStack.CODEC.parse(ops, fixture.saved()).getOrThrow();
        checkStack(stack, fixture.expected(), component, VERSION);

        var saved = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow().asCompound().orElseThrow();
        checkComponentVersion(saved, component, SaveVersion.CURRENT);
        checkStack(
                ItemStack.CODEC.parse(ops, saved).getOrThrow(),
                fixture.expected(),
                component,
                SaveVersion.CURRENT);
    }

    private void checkComponentVersion(CompoundTag stack, String component, int version) {
        var data =
                stack.getCompound("components").orElseThrow().getCompound(component).orElseThrow();
        helper.assertValueEqual(data.getIntOr("version", -1), version, component + " version");
    }

    private void checkStack(ItemStack stack, JsonObject expected, String component, int version) {
        helper.assertValueEqual(
                BuiltInRegistries.ITEM.getKey(stack.getItem()),
                Identifier.parse(expected.get("id").getAsString()),
                "item id");
        helper.assertValueEqual(stack.getCount(), expected.get("count").getAsInt(), "item count");
        var data = expected.getAsJsonObject("components").getAsJsonObject(component);
        if (DNA.equals(component)) {
            DNAData sample = stack.get(DataComponentInit.DNA_DATA.get());
            helper.assertTrue(sample != null, "missing DNA sample");
            helper.assertValueEqual(sample.getVersion(), version, "DNA version");
            DNAData wanted = new DNAData();
            wanted.setEntityType(species(data.get("entityType").getAsString()));
            wanted.setDnaPercentage(data.get("dnaPercentage").getAsDouble());
            wanted.setSource(DnaSource.byName(data.get("source").getAsString()));
            helper.assertValueEqual(sample, wanted, "DNA sample");
        } else {
            checkGenome(stack.get(DataComponentInit.DINO_DATA.get()), data, version);
        }
    }

    private void checkAdult() {
        var fixture = read("adult_animal");
        Dinosaur adult = (Dinosaur) load(fixture.saved(), VERSION);
        var saved = checkAndSaveAdult(adult, fixture.expected(), VERSION);
        checkAndSaveAdult(
                (Dinosaur) load(saved, SaveVersion.CURRENT),
                fixture.expected(),
                SaveVersion.CURRENT);
    }

    private CompoundTag checkAndSaveAdult(Dinosaur adult, JsonObject expected, int version) {
        helper.assertValueEqual(
                adult.getType(), species(expected.get("id").getAsString()), "adult");
        helper.assertValueEqual(adult.getUUID(), uuid(expected, "UUID"), "adult UUID");
        helper.assertValueEqual(adult.getAge(), expected.get("Age").getAsInt(), "adult age");
        helper.assertTrue(!adult.isBaby(), "adult loaded as a baby");
        checkGenome(adult.getDinoData(), expected.getAsJsonObject("dino_data"), version);

        // Save before any server tick can replace the need schedules or sync flags from Age.
        var saved = save(adult);
        helper.assertValueEqual(
                saved.getIntOr("version", -1), SaveVersion.CURRENT, "adult version");
        helper.assertValueEqual(
                saved.getString("id").orElseThrow(),
                expected.get("id").getAsString(),
                "saved adult species");
        checkGenome(
                saved.read("dino_data", DinoData.CODEC).orElseThrow(),
                expected.getAsJsonObject("dino_data"),
                SaveVersion.CURRENT);
        helper.assertValueEqual(
                saved.read("UUID", UUIDUtil.CODEC).orElseThrow(),
                uuid(expected, "UUID"),
                "saved adult UUID");
        helper.assertTrue(
                IntTag.valueOf(expected.get("Age").getAsInt()).equals(saved.get("Age")),
                "saved adult age");
        helper.assertTrue(
                IntTag.valueOf(expected.get("day_count").getAsInt()).equals(saved.get("day_count")),
                "saved day_count");
        var schedule = Codec.LONG.listOf();
        for (String key : List.of("hunger_times", "thirst_times")) {
            var times = schedule.parse(JsonOps.INSTANCE, expected.get(key)).getOrThrow();
            var tag = schedule.encodeStart(NbtOps.INSTANCE, times).getOrThrow();
            helper.assertTrue(tag.equals(saved.get(key)), "saved " + key);
        }
        checkSyncedValues(adult, saved, expected);
        return saved;
    }

    private void checkSyncedValues(Dinosaur adult, CompoundTag saved, JsonObject expected) {
        var values = adult.getEntityData();
        checkFloat(saved, expected, "hunger_bar", values.get(Dinosaur.HUNGER));
        checkFloat(saved, expected, "thirst_bar", values.get(Dinosaur.THIRST));
        checkFloat(saved, expected, "stamina_bar", values.get(Dinosaur.STAMINA));
        checkFloat(saved, expected, "social_bar", values.get(Dinosaur.SOCIAL));
        checkFloat(saved, expected, "trust_threshold", values.get(Dinosaur.TAMING_SCORE));
        checkFloat(saved, expected, "dino_vision", values.get(Dinosaur.VISION));
        checkFloat(saved, expected, "dino_aggression", values.get(Dinosaur.AGGRESSION));
        checkFloat(saved, expected, "dino_fertility", values.get(Dinosaur.FERTILITY));
        checkFloat(saved, expected, "dino_domesticity", values.get(Dinosaur.DOMESTICITY));
        checkFloat(saved, expected, "dino_size", values.get(Dinosaur.SIZE));
        checkFloat(saved, expected, "dino_intelligence", values.get(Dinosaur.INTELLIGENCE));
        checkFloat(saved, expected, "dino_immunity", values.get(Dinosaur.IMMUNITY));
        checkFlag(saved, expected, "baby_age_boolean", values.get(Dinosaur.BABY_DATA_ID));
        checkFlag(saved, expected, "juvenile_age_boolean", values.get(Dinosaur.JUVENILE_DATA_ID));
        checkFlag(saved, expected, "sub_adult_age_boolean", values.get(Dinosaur.SUB_ADULT_DATA_ID));
        checkFlag(saved, expected, "adult_age_boolean", values.get(Dinosaur.ADULT_DATA_ID));
        checkFlag(saved, expected, "scale_mode", values.get(Dinosaur.SCALE_MODE));
    }

    private void checkFloat(CompoundTag saved, JsonObject expected, String key, float loaded) {
        float value = expected.get(key).getAsFloat();
        helper.assertValueEqual(loaded, value, "loaded " + key);
        helper.assertTrue(FloatTag.valueOf(value).equals(saved.get(key)), "saved " + key);
    }

    private void checkFlag(CompoundTag saved, JsonObject expected, String key, boolean loaded) {
        boolean value = expected.get(key).getAsBoolean();
        helper.assertValueEqual(loaded, value, "loaded " + key);
        helper.assertTrue(ByteTag.valueOf(value).equals(saved.get(key)), "saved " + key);
    }

    private PlacedEggEntity loadEgg(Fixture fixture) {
        var egg = (PlacedEggEntity) load(fixture.saved(), VERSION);
        checkEgg(egg, fixture.expected(), VERSION);
        CompoundTag saved = save(egg);
        helper.assertTrue(
                saved.contains("broken")
                        && saved.contains("start_game_time")
                        && saved.contains("hatch_game_time"),
                "egg lost its state or times");
        checkComponentVersion(saved.getCompound("egg").orElseThrow(), GENOME, SaveVersion.CURRENT);
        var restored = (PlacedEggEntity) load(saved, SaveVersion.CURRENT);
        checkEgg(restored, fixture.expected(), SaveVersion.CURRENT);
        // Exercise the first tick of the original save, even after a future migration.
        helper.assertTrue(
                egg.getHatchGameTime() < helper.getLevel().getGameTime(), "fixture is not overdue");
        egg.setPos(Vec3.atBottomCenterOf(helper.absolutePos(GenomeGameTests.ANIMAL_POS)));
        add(egg);
        onlyEgg(egg);
        return egg;
    }

    private void checkEgg(PlacedEggEntity egg, JsonObject expected, int version) {
        helper.assertValueEqual(egg.getUUID(), uuid(expected, "UUID"), "egg UUID");
        helper.assertValueEqual(
                egg.getStartGameTime(),
                expected.get("start_game_time").getAsLong(),
                "start game time");
        helper.assertValueEqual(
                egg.getHatchGameTime(),
                expected.get("hatch_game_time").getAsLong(),
                "hatch game time");
        helper.assertValueEqual(egg.isBroken(), expected.get("broken").getAsBoolean(), "broken");
        checkStack(egg.getEgg(), expected.getAsJsonObject("egg"), GENOME, version);
    }

    private void onlyEgg(PlacedEggEntity egg) {
        helper.assertValueEqual(
                helper.getEntities(EntityInit.PLACED_EGG.get()), List.of(egg), "one original egg");
        helper.assertTrue(animals().isEmpty(), "unexpected hatchling");
    }

    private Dinosaur onlyBaby(JsonObject expected, int version) {
        helper.assertTrue(helper.getEntities(EntityInit.PLACED_EGG.get()).isEmpty(), "egg left");
        var babies = animals();
        helper.assertValueEqual(babies.size(), 1, "dinosaurs in the arena");
        Dinosaur baby = babies.getFirst();
        helper.assertTrue(baby.isBaby() && baby.isDinoBaby(), "not a hatchling");
        helper.assertValueEqual(baby.getUUID(), uuid(expected, "babyUuid"), "pinned baby UUID");
        JsonObject genome =
                expected.getAsJsonObject("egg")
                        .getAsJsonObject("components")
                        .getAsJsonObject(GENOME);
        helper.assertValueEqual(
                baby.getType(), species(genome.get("baseDino").getAsString()), "hatched species");
        // Only the hatch roll may differ from the saved egg. The reload must keep the roll too.
        DinoData data = baby.getDinoData();
        helper.assertTrue(!data.variation().isEmpty(), "missing hatch roll");
        checkGenome(data.withVariation(CloneVariation.EMPTY), genome, version);
        return baby;
    }

    private List<Dinosaur> animals() {
        return helper.getLevel().getEntitiesOfClass(Dinosaur.class, helper.getBounds());
    }

    private TagValueOutput output() {
        return TagValueOutput.createWithContext(
                ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
    }

    private CompoundTag save(Entity entity) {
        var output = output();
        helper.assertTrue(entity.save(output), "could not save " + entity);
        return output.buildResult();
    }

    private Entity load(CompoundTag tag, int version) {
        var level = helper.getLevel();
        var input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag);
        helper.assertValueEqual(SaveVersion.read(input), version, "entity version");
        Entity loaded =
                EntityType.loadEntityRecursive(
                        input, level, EntitySpawnReason.LOAD, entity -> entity);
        helper.assertTrue(loaded != null, "could not load " + tag);
        return loaded;
    }

    private void add(Entity entity) {
        helper.assertTrue(helper.getLevel().addFreshEntity(entity), "refused " + entity.getUUID());
    }

    private void checkGenome(DinoData actual, JsonObject data, int version) {
        helper.assertTrue(actual != null, "missing genome");
        helper.assertValueEqual(actual.getVersion(), version, "genome version");
        DinoData expected = new DinoData();
        expected.setBaseDino(species(data.get("baseDino").getAsString()));
        expected.setBasePercentage(data.get("basePercentage").getAsDouble());
        if (data.has("entityPercentages")) {
            for (var value : data.getAsJsonObject("entityPercentages").asMap().values()) {
                var donor = value.getAsJsonObject();
                var type = species(donor.get("type").getAsString());
                expected.addEntity(
                        new DinoData.EntityInfo(type, null), donor.get("percentage").getAsDouble());
            }
        }
        JsonObject genes = data.getAsJsonObject("genes");
        expected.setGeneValue(GeneInit.SPEED.get(), genes.get("speed").getAsDouble());
        if (genes.has("aggression")) {
            expected.setGeneValue(GeneInit.AGGRESSION.get(), genes.get("aggression").getAsDouble());
        }
        if (genes.has("size")) {
            expected.setGeneValue(GeneInit.SIZE.get(), genes.get("size").getAsDouble());
        }
        helper.assertValueEqual(
                expected.getAdvancedGenes().size(), genes.size(), "golden gene count");
        if (data.has("incubationProgress")) {
            expected.setIncubationProgress(data.get("incubationProgress").getAsDouble());
            expected.setIncubationTimeLeft(data.get("incubationTimeLeft").getAsInt());
        }
        GenderChoice choice =
                GenderChoice.valueOf(
                        data.get("genderChoice").getAsString().toUpperCase(Locale.ROOT));
        expected =
                expected.withGenderChoice(choice, data.get("genderSure").getAsBoolean())
                        .withSourceDrive(uuid(data, "sourceDrive"))
                        .withLayerColours(colours(data))
                        .withLookChoices(
                                LookChoices.CODEC
                                        .parse(JsonOps.INSTANCE, data.get("look"))
                                        .getOrThrow());
        if (data.has("variation")) {
            expected = expected.withVariation(variation(data.getAsJsonObject("variation")));
        }
        // DinoData equality includes time left, which has no getter, and ignores the version.
        helper.assertValueEqual(actual, expected, "saved genome");
        checkShownColours(actual, expected, data);
    }

    private void checkShownColours(DinoData actual, DinoData expected, JsonObject data) {
        String model =
                data.getAsJsonObject("look")
                        .getAsJsonObject("phenotype")
                        .get("variant")
                        .getAsString();
        Map<VariantLayer, LayerColour> shown = new HashMap<>(expected.variation().layerColours());
        shown.putAll(expected.layerColours());
        for (var entry : shown.entrySet()) {
            if (entry.getKey().variant().equals(model)) {
                String layer = entry.getKey().layer();
                helper.assertValueEqual(
                        actual.colourOf(layer), entry.getValue(), model + "/" + layer);
            }
        }
    }

    private static CloneVariation variation(JsonObject data) {
        var stats = data.getAsJsonObject("statFactors");
        var random = data.getAsJsonObject("randomGenePercents");
        return new CloneVariation(
                Map.of(
                        GeneInit.SPEED.get(),
                        stats.get("speed").getAsDouble(),
                        GeneInit.STRENGTH.get(),
                        stats.get("strength").getAsDouble()),
                data.get("sizeFactor").getAsDouble(),
                Morph.valueOf(data.get("morph").getAsString().toUpperCase(Locale.ROOT)),
                Optional.of(
                        Gender.valueOf(data.get("gender").getAsString().toUpperCase(Locale.ROOT))),
                RiskBehaviour.valueOf(
                        data.get("riskBehaviour").getAsString().toUpperCase(Locale.ROOT)),
                Map.of(GeneInit.AGGRESSION.get(), random.get("aggression").getAsDouble()),
                colours(data));
    }

    private static Map<VariantLayer, LayerColour> colours(JsonObject data) {
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (var entry : data.getAsJsonArray("layerColours")) {
            JsonObject colour = entry.getAsJsonObject();
            String variant = colour.has("variant") ? colour.get("variant").getAsString() : "";
            var key = new VariantLayer(variant, colour.get("layer").getAsString());
            colours.put(
                    key,
                    new LayerColour(
                            colour.get("rgb").getAsInt(),
                            colour.get("saturation").getAsInt(),
                            colour.get("opacity").getAsInt(),
                            colour.get("tintStrength").getAsInt()));
        }
        return Map.copyOf(colours);
    }

    private static EntityType<?> species(String id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElseThrow();
    }

    private static UUID uuid(JsonObject data, String key) {
        return UUID.fromString(data.get(key).getAsString());
    }

    private record Fixture(CompoundTag saved, JsonObject expected) {}
}
