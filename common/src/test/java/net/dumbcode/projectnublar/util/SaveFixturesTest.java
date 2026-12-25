package net.dumbcode.projectnublar.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Fixed inventory. SaveFixtureGameTests loads the mod species and components on both servers. */
class SaveFixturesTest {
    private static final int VERSION = 1;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theInventoryCoversTheCurrentSaveVersion() {
        assertEquals(SaveVersion.CURRENT, VERSION, "Add fixtures for the new version and keep v1");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "dna_item",
                "adult_animal",
                "incubated_egg_item",
                "placed_egg",
                "incubator_mid_turn"
            })
    void everyVersionOneSaveMatchesItsSidecar(String name)
            throws IOException, CommandSyntaxException {
        String path = "/saves/v1/" + name;
        CompoundTag saved = TagParser.parseCompoundFully(read(path + ".snbt"));
        JsonObject expected = JsonParser.parseString(read(path + ".json")).getAsJsonObject();
        // Through the text: a float has its short form there, as in the sidecar.
        String text = NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, saved).toString();
        JsonObject actual = JsonParser.parseString(text).getAsJsonObject();

        switch (name) {
            case "dna_item" -> {
                CompoundTag dna = component(saved, "projectnublar:dna_data");
                checkVersion(dna);
                assertEquals(0.375, dna.getDouble("dnaPercentage").orElseThrow(), 1e-12);
                assertEquals(
                        "projectnublar:velociraptor", dna.getString("entityType").orElseThrow());
            }
            case "adult_animal" -> {
                checkVersion(saved);
                checkAdultFields(saved, expected, actual);
                checkGenome(
                        saved.getCompound("dino_data").orElseThrow(),
                        actual.getAsJsonObject("dino_data"));
            }
            case "incubated_egg_item" -> {
                CompoundTag genome = checkEggItem(saved, actual);
                assertEquals(0.98, genome.getDouble("incubationProgress").orElseThrow(), 1e-12);
            }
            case "placed_egg" -> {
                checkVersion(saved);
                var eggId = saved.read("UUID", UUIDUtil.CODEC).orElseThrow();
                actual.addProperty("UUID", eggId.toString());
                actual.addProperty("babyUuid", EggHatch.babyId(eggId).toString());
                actual.addProperty("broken", saved.getBoolean("broken").orElseThrow());
                checkEggItem(saved.getCompound("egg").orElseThrow(), actual.getAsJsonObject("egg"));
            }
            case "incubator_mid_turn" -> {
                checkVersion(saved);
                assertNotNull(expected.remove("note"), "The sidecar says what the GameTest moves");
                checkIncubatorFields(saved, actual);
            }
            default -> throw new AssertionError("No fixture check for " + name);
        }
        assertEquals(expected, actual, path);
    }

    private static void checkIncubatorFields(CompoundTag saved, JsonObject actual) {
        for (String key : List.of("working", "no_power", "powered")) {
            actual.addProperty(key, saved.getBoolean(key).orElseThrow());
        }
        var items = saved.getListOrEmpty("Items");
        for (int i = 0; i < items.size(); i++) {
            CompoundTag stack = items.getCompoundOrEmpty(i);
            if (stack.contains("components")) {
                checkEggItem(stack, actual.getAsJsonArray("Items").get(i).getAsJsonObject());
            }
        }

        CompoundTag added = saved.getCompound("projectnublar").orElseThrow();
        for (String key :
                List.of(
                        "plant_matter",
                        "run_ticks",
                        "eggs",
                        "arm",
                        "dye_color",
                        "glass_dye_color")) {
            assertTrue(added.contains(key), key);
        }
        actual.getAsJsonObject("projectnublar")
                .addProperty("lid_up", added.getBoolean("lid_up").orElseThrow());
        roundTrip(added, "arm", ArmEvent.CODEC);
        var eggs = added.getListOrEmpty("eggs");
        assertEquals(3, eggs.size(), "eggs on the bed");
        for (int i = 0; i < eggs.size(); i++) {
            roundTrip(eggs.getCompoundOrEmpty(i), "spot", EggSpot.CODEC);
        }
    }

    private static void checkAdultFields(
            CompoundTag saved, JsonObject expected, JsonObject actual) {
        // The whole-object comparison below the switch checks values. JSON loses NBT types.
        assertInstanceOf(IntArrayTag.class, saved.get("UUID"));
        actual.addProperty("UUID", saved.read("UUID", UUIDUtil.CODEC).orElseThrow().toString());
        assertInstanceOf(IntTag.class, saved.get("Age"));
        assertInstanceOf(IntTag.class, saved.get("day_count"));
        for (String key :
                List.of(
                        "hunger_bar",
                        "thirst_bar",
                        "stamina_bar",
                        "social_bar",
                        "trust_threshold",
                        "dino_vision",
                        "dino_aggression",
                        "dino_fertility",
                        "dino_domesticity",
                        "dino_size",
                        "dino_intelligence",
                        "dino_immunity")) {
            assertInstanceOf(FloatTag.class, saved.get(key), key);
        }
        for (String key : List.of("hunger_times", "thirst_times")) {
            var times = assertInstanceOf(ListTag.class, saved.get(key), key);
            assertTrue(!times.isEmpty(), key);
            for (var time : times) {
                assertInstanceOf(LongTag.class, time, key);
            }
        }
        for (String key :
                List.of(
                        "baby_age_boolean",
                        "juvenile_age_boolean",
                        "sub_adult_age_boolean",
                        "adult_age_boolean",
                        "scale_mode")) {
            assertEquals(ByteTag.valueOf(expected.get(key).getAsBoolean()), saved.get(key), key);
            actual.addProperty(key, saved.getBoolean(key).orElseThrow());
        }
    }

    private static String read(String path) throws IOException {
        try (var stream = SaveFixturesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "Missing golden save resource " + path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void checkVersion(CompoundTag saved) {
        var input = TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, saved);
        assertEquals(VERSION, SaveVersion.read(input));
    }

    private static CompoundTag component(CompoundTag stack, String id) {
        return stack.getCompound("components").orElseThrow().getCompound(id).orElseThrow();
    }

    private static CompoundTag checkEggItem(CompoundTag stack, JsonObject actual) {
        String id = "projectnublar:dino_data";
        CompoundTag genome = component(stack, id);
        checkGenome(genome, actual.getAsJsonObject("components").getAsJsonObject(id));
        return genome;
    }

    private static void checkGenome(CompoundTag genome, JsonObject actual) {
        checkVersion(genome);
        // NbtOps exposes booleans as bytes and UUIDs as four ints. Keep the sidecar readable.
        actual.addProperty("genderSure", genome.getBoolean("genderSure").orElseThrow());
        actual.addProperty(
                "sourceDrive", genome.read("sourceDrive", UUIDUtil.CODEC).orElseThrow().toString());
        assertTrue(genome.getString("baseDino").orElseThrow().startsWith("projectnublar:"));
        roundTrip(genome, "look", LookChoices.CODEC);
        if (genome.contains("variation")) {
            checkVariation(genome);
        }
    }

    /** An old save can have a colour morph. The game reads past it and does not write it again. */
    private static void checkVariation(CompoundTag genome) {
        CompoundTag saved = genome.getCompound("variation").orElseThrow();
        CompoundTag current = saved.copy();
        current.remove("morph");
        assertEquals(
                CloneVariation.CODEC.parse(NbtOps.INSTANCE, current).getOrThrow(),
                CloneVariation.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
        CompoundTag rewritten = new CompoundTag();
        rewritten.put("variation", current);
        roundTrip(rewritten, "variation", CloneVariation.CODEC);
    }

    private static <T> void roundTrip(CompoundTag genome, String key, Codec<T> codec) {
        var original = genome.getCompound(key).orElseThrow();
        T loaded = codec.parse(NbtOps.INSTANCE, original).getOrThrow();
        var written = codec.encodeStart(NbtOps.INSTANCE, loaded).getOrThrow();
        assertEquals(original, written, key);
        assertEquals(loaded, codec.parse(NbtOps.INSTANCE, written).getOrThrow(), key);
    }
}
