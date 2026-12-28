package net.dumbcode.projectnublar.gametest;

import com.google.gson.JsonArray;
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
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Golden saves that need the server's item, component and dinosaur registries. */
public final class SaveFixtureGameTests {
    private static final String PROPERTY = "projectnublar.saveFixtures";
    private static final String DNA = "projectnublar:dna_data";
    private static final String GENOME = "projectnublar:dino_data";
    private static final String ADDED = "projectnublar";
    private static final int VERSION = 1;

    /** The egg places of the saved Incubator. */
    private static final int TURNING_EGG = 1;

    private static final int TURNED_EGG = 4;
    private static final int DEAD_EGG = 7;

    /** The ticks from the start of the saved turn to the save. */
    private static final int TICKS_INTO_TURN = 110;

    /** The master of the placed Incubator, in the test's own positions. */
    private static final BlockPos INCUBATOR = new BlockPos(5, 1, 5);

    /** The hunger and the thirst maximum of the saved adult now. */
    private static final double GALLIMIMUS_HUNGER = 40;

    private static final double GALLIMIMUS_THIRST = 35;

    /** Heights on the housing and on the glass of an Incubator, in blocks above its floor. */
    private static final double PEDESTAL_Y = 0.5;

    private static final double DOME_Y = 1.4;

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

    /**
     * Loads a finished Incubator with three eggs, 110 ticks into the turn of the first one. The arm
     * follows the game time, so the test first moves the saved start of the turn to its own level.
     */
    public static void theIncubatorMidTurnFixtureLoadsWithItsSlotsItsTurnTimeAndItsAngle(
            GameTestHelper helper) {
        var tests = new SaveFixtureGameTests(helper);
        var fixture = tests.read("incubator_mid_turn");
        CompoundTag saved = fixture.saved();
        long now = helper.getLevel().getGameTime();
        saved.getCompound(ADDED)
                .orElseThrow()
                .getCompound("arm")
                .orElseThrow()
                .putLong("start_game_time", now - TICKS_INTO_TURN);
        var placed = IncubatorFixtures.place(helper, INCUBATOR);
        var incubator = tests.loadIncubator(saved, placed);
        helper.assertTrue(incubator.isAssembled(), "the loaded Incubator is not finished");

        JsonObject added = fixture.expected().getAsJsonObject(ADDED);
        tests.checkIncubatorSlots(incubator, fixture.expected().getAsJsonArray("Items"));
        tests.checkBed(incubator, added.getAsJsonArray("eggs"));
        helper.assertValueEqual(incubator.plantMatter(), 73, "plant matter");
        helper.assertValueEqual(incubator.lampTier(), 1, "bulb tier");
        helper.assertValueEqual(
                incubator.tier(IncubatorMachine.CONTAINER_UPGRADE), 1, "container tier");
        helper.assertValueEqual(
                incubator.dye(), new MachineDye(DyeColor.ORANGE, DyeColor.LIGHT_BLUE), "dyes");
        helper.assertTrue(incubator.lid().up(), "the lid is down in a turn");
        tests.checkTurn(incubator.armEvent(), added.getAsJsonObject("arm"), now);
        // F1.14 Task 12: the share of the next unit goes on in thousandths under a new key.
        CompoundTag savedAdded = saved.getCompoundOrEmpty(ADDED);
        helper.assertValueEqual(savedAdded.getIntOr("drain", -1), 740, "old drain key");
        savedAdded.remove("drain");
        savedAdded.putInt("drain_milli", 740_000);
        tests.checkSavedAgain(incubator, saved);
        tests.checkEachKeyIsWritten(placed, incubator, saved);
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

    private void checkItemAndCount(ItemStack stack, JsonObject expected) {
        helper.assertValueEqual(
                BuiltInRegistries.ITEM.getKey(stack.getItem()),
                Identifier.parse(expected.get("id").getAsString()),
                "item id");
        helper.assertValueEqual(stack.getCount(), expected.get("count").getAsInt(), "item count");
    }

    private void checkStack(ItemStack stack, JsonObject expected, String component, int version) {
        checkItemAndCount(stack, expected);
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
        checkNeedsAndFlags(adult, saved, expected);
        return saved;
    }

    private void checkNeedsAndFlags(Dinosaur adult, CompoundTag saved, JsonObject expected) {
        var needs = adult.needs();
        checkBar(saved, expected, "hunger_bar", needs.getHunger(), GALLIMIMUS_HUNGER);
        checkBar(saved, expected, "thirst_bar", needs.getThirst(), GALLIMIMUS_THIRST);
        checkFloat(saved, expected, "stamina_bar", needs.getStamina());
        checkFloat(saved, expected, "social_bar", needs.getSocial());
        checkFloat(saved, expected, "trust_threshold", needs.getTamingScore());
        checkFloat(saved, expected, "dino_vision", needs.getVision());
        checkFloat(saved, expected, "dino_aggression", needs.getAggression());
        checkFloat(saved, expected, "dino_fertility", needs.getFertility());
        checkFloat(saved, expected, "dino_domesticity", needs.getDomesticity());
        checkFloat(saved, expected, "dino_size", needs.getSize());
        checkFloat(saved, expected, "dino_intelligence", needs.getIntelligence());
        checkFloat(saved, expected, "dino_immunity", needs.getImmunity());
        var values = adult.getEntityData();
        checkFlag(saved, expected, "baby_age_boolean", values.get(Dinosaur.BABY_DATA_ID));
        checkFlag(saved, expected, "juvenile_age_boolean", values.get(Dinosaur.JUVENILE_DATA_ID));
        checkFlag(saved, expected, "sub_adult_age_boolean", values.get(Dinosaur.SUB_ADULT_DATA_ID));
        checkFlag(saved, expected, "adult_age_boolean", values.get(Dinosaur.ADULT_DATA_ID));
        checkFlag(saved, expected, "scale_mode", values.get(Dinosaur.SCALE_MODE));
    }

    /** The old save has a bar of 100: the animal keeps its share of it, also in its next save. */
    private void checkBar(
            CompoundTag saved, JsonObject expected, String key, float loaded, double maximum) {
        double value = expected.get(key).getAsDouble() / 100 * maximum;
        GenomeGameTests.assertNear(helper, loaded, value, "loaded " + key);
        helper.assertTrue(FloatTag.valueOf(loaded).equals(saved.get(key)), "saved " + key);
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
        DinoData unrolled =
                data.withVariation(CloneVariation.EMPTY).withPigment(PigmentGenes.NORMAL);
        checkGenome(unrolled, genome, version);
        // The saved egg is older than the pigment genes. It rolls them, and every other value, as
        // each lab egg with its id and its genome does.
        DinoData rolled =
                EggHatch.roll(
                                unrolled,
                                SpeciesRegistry.get(baby.getType()),
                                uuid(expected, "UUID"),
                                EggOrigin.LAB)
                        .rolled();
        helper.assertValueEqual(data.pigment(), rolled.pigment(), "rolled pigment genes");
        helper.assertValueEqual(data.variation(), rolled.variation(), "rolled values");
        return baby;
    }

    /**
     * Makes the Incubator from the id of the save and the block of a finished one, as a chunk that
     * loads does. The parts are in the block, not in the save.
     */
    private IncubatorBlockEntity loadIncubator(CompoundTag saved, IncubatorBlockEntity finished) {
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        finished.getBlockPos(),
                        finished.getBlockState(),
                        saved,
                        helper.getLevel().registryAccess());
        if (loaded instanceof IncubatorBlockEntity incubator) {
            return incubator;
        }
        throw helper.assertionException(Component.literal("no Incubator but " + loaded));
    }

    private void checkIncubatorSlots(IncubatorBlockEntity incubator, JsonArray items) {
        for (var item : items) {
            JsonObject expected = item.getAsJsonObject();
            ItemStack stack = incubator.getItem(expected.get("Slot").getAsInt());
            if (expected.has("components")) {
                checkStack(stack, expected, GENOME, VERSION);
            } else {
                checkItemAndCount(stack, expected);
            }
        }
        int filled = 0;
        for (int slot = 0; slot < incubator.getContainerSize(); slot++) {
            if (!incubator.getItem(slot).isEmpty()) {
                filled++;
            }
        }
        helper.assertValueEqual(filled, items.size(), "slots with an item");
    }

    private void checkBed(IncubatorBlockEntity incubator, JsonArray eggs) {
        var kinds =
                Map.of(
                        TURNING_EGG,
                        EggKind.INCUBATING,
                        TURNED_EGG,
                        EggKind.INCUBATING,
                        DEAD_EGG,
                        EggKind.DEAD);
        for (int place = 0; place < IncubatorRules.EGG_PLACES; place++) {
            helper.assertValueEqual(
                    incubator.eggKind(place),
                    kinds.getOrDefault(place, EggKind.NONE),
                    "kind of egg place " + place);
        }
        for (var entry : eggs) {
            JsonObject egg = entry.getAsJsonObject();
            int place = egg.get("slot").getAsInt();
            helper.assertValueEqual(
                    incubator.eggSpot(place),
                    spot(egg.getAsJsonObject("spot")),
                    "spot of egg place " + place);
            helper.assertValueEqual(
                    incubator.eggSpecies(place),
                    species(egg.get("species").getAsString()),
                    "species of egg place " + place);
        }
        helper.assertValueEqual(incubator.eggSpin(TURNED_EGG), 180F, "spin of the turned egg");
    }

    private void checkTurn(ArmEvent turn, JsonObject arm, long now) {
        var expected =
                new ArmEvent(
                        ArmEvent.Kind.TURN,
                        TURNING_EGG,
                        now - TICKS_INTO_TURN,
                        1,
                        hand(arm.getAsJsonObject("from")),
                        hand(arm.getAsJsonObject("to")),
                        arm.get("grip_degrees").getAsFloat(),
                        arm.get("spin_at_start").getAsFloat(),
                        arm.get("turned_mask").getAsInt());
        helper.assertValueEqual(turn, expected, "turn of the arm");

        var frame = new ArmFrame();
        ArmTimeline.pose(turn, now, 0, frame);
        // 90 degrees on the way down, then 15 of the 50 ticks of the half turn with the egg.
        checkAngle(frame.roll, 144, "roll of the claw");
        checkAngle(ArmTimeline.eggSpin(turn, now, 0), 54, "spin of the turning egg");
    }

    private void checkAngle(float degrees, float expected, String name) {
        helper.assertTrue(
                Math.abs(degrees - expected) < 0.01F, name + ": " + degrees + ", not " + expected);
    }

    private CompoundTag save(IncubatorBlockEntity incubator) {
        var output = output();
        incubator.saveWithId(output);
        return output.buildResult();
    }

    private void checkSavedAgain(IncubatorBlockEntity incubator, CompoundTag saved) {
        CompoundTag again = save(incubator);
        int turnWait =
                again.getCompoundOrEmpty(ADDED)
                        .getListOrEmpty("eggs")
                        .compoundStream()
                        .filter(egg -> egg.getIntOr("slot", -1) == TURNED_EGG)
                        .findFirst()
                        .orElseThrow()
                        .getIntOr("turn_wait", -1);
        helper.assertValueEqual(turnWait, 2400, "turn wait of the turned egg");
        // Every key and value of the first tag is in the second one. The order of a list is free.
        helper.assertTrue(
                NbtUtils.compareNbt(saved, again, true),
                "the save changed from " + saved + " to " + again);
    }

    /**
     * Checks that a new Incubator with the same contents writes each key of the save. The loaded
     * one cannot show this: it writes back each key that it loaded, also one that the game itself
     * does not write any more.
     */
    private void checkEachKeyIsWritten(
            IncubatorBlockEntity placed, IncubatorBlockEntity loaded, CompoundTag saved) {
        // Only a click on the bed gives an egg its spot. This one goes in the empty place 0.
        IncubatorFixtures.putEgg(
                helper,
                placed,
                loaded.getItem(TURNING_EGG),
                IncubatorFixtures.MID_PX,
                IncubatorFixtures.MID_PY);
        for (int slot = 1; slot < placed.getContainerSize(); slot++) {
            placed.setItem(slot, loaded.getItem(slot).copy());
        }
        dye(placed, DyeColor.ORANGE, PEDESTAL_Y);
        dye(placed, DyeColor.LIGHT_BLUE, DOME_Y);

        Set<String> missing = new TreeSet<>();
        addKeys("", saved, missing);
        Set<String> written = new TreeSet<>();
        addKeys("", save(placed), written);
        missing.removeAll(written);
        helper.assertTrue(
                missing.isEmpty(), "keys that a new Incubator does not write: " + missing);
    }

    /** Uses a dye on the middle of the north-facing Incubator, at a height above its floor. */
    private void dye(IncubatorBlockEntity incubator, DyeColor colour, double height) {
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, INCUBATOR);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pick(colour)));
        BlockPos master = incubator.getBlockPos();
        Vec3 point = Vec3.atLowerCornerOf(master).add(-0.5, height, 0.5);
        helper.useBlock(
                INCUBATOR, player, new BlockHitResult(point, Direction.NORTH, master, false));
    }

    /** Adds the path of each key in a tag. The entries of a list share one path. */
    private static void addKeys(String path, Tag tag, Set<String> keys) {
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.keySet()) {
                String child = path + "/" + key;
                keys.add(child);
                addKeys(child, compound.get(key), keys);
            }
        } else if (tag instanceof ListTag list) {
            for (Tag entry : list) {
                addKeys(path, entry, keys);
            }
        }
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

    private static EggSpot spot(JsonObject data) {
        return new EggSpot(
                data.get("x").getAsFloat(),
                data.get("z").getAsFloat(),
                data.get("dir_x").getAsFloat(),
                data.get("dir_y").getAsFloat(),
                data.get("dir_z").getAsFloat(),
                data.get("shape").getAsInt());
    }

    private static HandPose hand(JsonObject data) {
        return new HandPose(
                data.get("x").getAsFloat(),
                data.get("y").getAsFloat(),
                data.get("z").getAsFloat(),
                data.get("dir_x").getAsFloat(),
                data.get("dir_y").getAsFloat(),
                data.get("dir_z").getAsFloat(),
                data.get("roll").getAsFloat(),
                data.get("claw").getAsFloat());
    }

    private static EntityType<?> species(String id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElseThrow();
    }

    private static UUID uuid(JsonObject data, String key) {
        return UUID.fromString(data.get(key).getAsString());
    }

    private record Fixture(CompoundTag saved, JsonObject expected) {}
}
