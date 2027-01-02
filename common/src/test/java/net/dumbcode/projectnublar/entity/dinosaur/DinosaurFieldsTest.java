// Data table: no file length reminder.
package net.dumbcode.projectnublar.entity.dinosaur;

import static java.util.function.Predicate.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.gametest.RoundTripCases;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * No value of a dinosaur gets lost at a restart (audit 538): each value that an animal keeps, in
 * its own fields, in its synced values and in the objects that it owns, has one row here. The test
 * finds the classes itself, from the registered species. The row says under which key the value is
 * saved, or why it is not. A new field with no row fails this test.
 *
 * <p>A new value gets {@code saved} with its key, and the key gets its case in {@link
 * RoundTripCases}; or {@code notSaved} with the real reason: what a player sees after a load.
 */
class DinosaurFieldsTest {
    private static final String MOD_PACKAGE = "net.dumbcode.projectnublar.";
    private static final String NEXT_TICK = "the server sets it again in each tick";
    private static final String OF_THE_LOAD = "it only takes a loaded value to the first tick";
    private static final String BEHAVIOUR_FLAG =
            "the behaviour that shows it sets it, and no behaviour runs through a load";
    private static final String NO_WRITER = "no code sets it: it is always the default";
    private static final String NO_USE = "no code uses the field";
    private static final String FAILED_GOAL =
            "after a load the animal tries food, water or prey that it could not get to once more,"
                    + " and finds out again";
    private static final String FOUND_FOOD =
            "a hungry animal searches again within 2 seconds after a load";
    private static final String NEED_BAND =
            "the load works it out from the bars and the lines of the species file and the config";
    private static final String CLOSE_PREY =
            "after a load a hungry sleeper looks for prey near by at the next scan, within 20 ticks";
    private static final String TEST_COUNT = "a count for tests";
    private static final String CLIENT_ONLY = "a client makes it again for what it draws";

    /** The values that a save holds. */
    private static final List<Row> SAVED =
            List.of(
                    // The synced values of the animal.
                    saved("Dinosaur.DINO_DATA", "dino_data"),
                    saved("Dinosaur.DINO_FAMILY_UUID", "family_uuid"),
                    saved("Dinosaur.DINO_MATE", "mate_uuid"),
                    saved("Dinosaur.BABY_DATA_ID", "baby_age_boolean"),
                    saved("Dinosaur.JUVENILE_DATA_ID", "juvenile_age_boolean"),
                    saved("Dinosaur.SUB_ADULT_DATA_ID", "sub_adult_age_boolean"),
                    saved("Dinosaur.ADULT_DATA_ID", "adult_age_boolean"),
                    saved("Dinosaur.SCALE_MODE", "scale_mode"),
                    saved("Dinosaur.IS_SWIMMING_STATE", "projectnublar.swimming"),
                    saved("Dinosaur.BIRTH_STAMP", "projectnublar.birth_stamp"),
                    saved("Dinosaur.FROZEN_AGE", "projectnublar.frozen_age"),
                    // The load works it out from the two.
                    saved(
                            "Dinosaur.SIZE_RATIO",
                            "projectnublar.height_in_use",
                            "projectnublar.base_height"),
                    // The fields of the animal.
                    saved("Dinosaur.diedCooked", "projectnublar.died_cooked"),
                    saved("Dinosaur.hiddenColours", "hidden_colours"),
                    saved("Dinosaur.cachedDayTime", "day_count"),
                    saved("Dinosaur.hungerSchedule", "hunger_times"),
                    saved("Dinosaur.thirstSchedule", "thirst_times"),
                    saved("Dinosaur.drawnSleepOffset", "sleep_offset"),
                    // Saved by the key itself: the key is there once the mode is fixed.
                    saved("Dinosaur.scaleModeFixed", "scale_mode"),
                    // The growth.
                    saved("GrowthPass.State.birth", "projectnublar.birth_stamp"),
                    saved("GrowthPass.State.heightInUse", "projectnublar.height_in_use"),
                    saved("GrowthPass.State.baseHeight", "projectnublar.base_height"),
                    saved("GrowthPass.State.growthTicks", "projectnublar.growth_ticks"),
                    saved("GrowthPass.State.held", "projectnublar.held"),
                    // The genome.
                    saved("DinoData.basePercentage", "dino_data"),
                    saved("DinoData.incubationProgress", "dino_data"),
                    saved("DinoData.incubationTimeLeft", "dino_data"),
                    saved("DinoData.baseDino", "dino_data"),
                    saved("DinoData.entityPercentages", "dino_data"),
                    saved("DinoData.advancedGenes", "dino_data"),
                    saved("DinoData.editFields", "dino_data"),
                    // The needs.
                    // Each bar with the maximum of the time of the save.
                    saved("NeedState.hunger", "hunger_bar", "hunger_max"),
                    saved("NeedState.thirst", "thirst_bar", "thirst_max"),
                    saved("NeedState.stamina", "stamina_bar"),
                    saved("NeedState.social", "social_bar"),
                    saved("NeedState.aggression", "dino_aggression"),
                    saved("NeedState.fertility", "dino_fertility"),
                    saved("NeedState.domesticity", "dino_domesticity"),
                    saved("NeedState.size", "dino_size"),
                    saved("NeedState.intelligence", "dino_intelligence"),
                    saved("NeedState.vision", "dino_vision"),
                    saved("NeedState.immunity", "dino_immunity"),
                    saved("NeedState.tamingScore", "trust_threshold"),
                    // The water.
                    saved("SwimTravel.State.tired", "WaterTired"),
                    // The compound itself, here by the keys that no field holds.
                    saved(
                            "NublarSaveContainer.data",
                            "projectnublar.death_game_time",
                            "projectnublar.hatch_pos",
                            "projectnublar.raised_by"));

    /** The values that a restart drops, each with the reason. */
    private static final List<Row> NOT_SAVED =
            List.of(
                    // The goals that it could not get to, and the plants at its feet.
                    notSaved("FailedGoals.feeders", FAILED_GOAL),
                    notSaved("FailedGoals.items", FAILED_GOAL),
                    notSaved("FailedGoals.plants", FAILED_GOAL),
                    notSaved("FailedGoals.prey", FAILED_GOAL),
                    notSaved("FailedGoals.waters", FAILED_GOAL),
                    notSaved(
                            "StandingGraze.isDue",
                            "a bite that waits for its look is lost, and the next one is due within"
                                    + " 30 seconds"),
                    // The carcass and the plant that it found, and when it searches again.
                    notSaved("FoodFinds.animal", "the animal itself"),
                    notSaved("FoodFinds.nextCarcassTime", FOUND_FOOD),
                    notSaved("FoodFinds.hasSearchedCarcass", FOUND_FOOD),
                    notSaved("FoodFinds.carcass", FOUND_FOOD),
                    notSaved("FoodFinds.deadPrey", FOUND_FOOD),
                    notSaved("FoodFinds.avoided", FAILED_GOAL),
                    notSaved("FoodFinds.avoidEndTime", FAILED_GOAL),
                    notSaved("FoodFinds.nextPlantTime", FOUND_FOOD),
                    notSaved("FoodFinds.plant", FOUND_FOOD),
                    notSaved("FoodFinds.isOnItsWay", FOUND_FOOD),
                    notSaved(
                            "FoodFinds.emptyScans",
                            "after a load a hungry animal looks for its first choice of plant"
                                    + " again, for a few looks"),
                    // Which rungs are due.
                    notSaved("LadderGates.animal", "the animal itself"),
                    notSaved("LadderGates.isMarked", NEXT_TICK),
                    notSaved("LadderGates.reloads", NEXT_TICK),
                    notSaved("LadderGates.nearbyScanTime", CLOSE_PREY),
                    notSaved("LadderGates.closePrey", CLOSE_PREY),
                    notSaved("LadderGates.hasWishForClosePrey", CLOSE_PREY),
                    notSaved("LadderGates.subjects", "they are for one pick of the brain"),
                    // Whether its diet holds meat.
                    notSaved(
                            "CarcassEntity.MeatDiet.checkedDiet",
                            "the loaded diet that the answer is from; with none the first question"
                                    + " after a load reads the diet"),
                    notSaved(
                            "CarcassEntity.MeatDiet.hasMeat",
                            "the first question after a load works it out from the loaded diet"),
                    // The synced values of the animal.
                    notSaved("Dinosaur.SHOULD_TICK_STAMINA", NEXT_TICK),
                    notSaved(
                            "Dinosaur.ONE_SHOT", "a one-shot clip that a load cuts does not go on"),
                    notSaved("Dinosaur.IS_EATING_STATE", BEHAVIOUR_FLAG),
                    notSaved("Dinosaur.IS_DRINKING_STATE", BEHAVIOUR_FLAG),
                    notSaved("Dinosaur.IS_NESTING_STATE", NO_WRITER),
                    notSaved("Dinosaur.IS_ROARING_STATE", BEHAVIOUR_FLAG),
                    notSaved("Dinosaur.IS_SPEAKING_STATE", NO_WRITER),
                    notSaved("Dinosaur.IS_SITTING_STATE", BEHAVIOUR_FLAG),
                    notSaved(
                            "Dinosaur.IS_RESTING_STATE",
                            "an animal under 40 % stamina or in its sleep window lies down again;"
                                    + " any other stands up at the load, though it would have rested"
                                    + " until its stamina was full, and a hunter can hunt then"),
                    notSaved("Dinosaur.IS_RISING_STATE", BEHAVIOUR_FLAG),
                    notSaved("Dinosaur.IS_ATTACKING_STATE", BEHAVIOUR_FLAG),
                    notSaved(
                            "Dinosaur.IS_FLINCHING_STATE",
                            "a flinch that a load cuts does not go on"),
                    notSaved("Dinosaur.IS_DEAD_STATE", NO_WRITER),
                    notSaved("Dinosaur.LOOKING_LEFT_STATE", NO_WRITER),
                    notSaved("Dinosaur.LOOKING_RIGHT_STATE", NO_WRITER),
                    notSaved("Dinosaur.URGENT_NEED", NEXT_TICK),
                    notSaved(
                            "Dinosaur.ACTIVITY",
                            "after a load the brain begins idle, which is the default, and the"
                                    + " server sets it when the brain picks another rung"),
                    notSaved("Dinosaur.REVERSING", "a walk backward ends at a load"),
                    notSaved(
                            "Dinosaur.ACTION_VARIANT",
                            "a meal and a drink end at a load, and the next one picks its own clip"),
                    notSaved("Dinosaur.STEP_STATE", "a walk ends at a load"),
                    notSaved("Dinosaur.NEED_BANDS", NEED_BAND),
                    // The objects of the animal that are not saved as a whole.
                    notSaved("Dinosaur.animator", CLIENT_ONLY),
                    notSaved("Dinosaur.cache", "GeckoLib's: " + CLIENT_ONLY),
                    notSaved(
                            "Dinosaur.youngGuard",
                            "a jump away from its young: after a load the young takes an adult that"
                                    + " it sees, and the animal strolls again"),
                    notSaved(
                            "Dinosaur.linger",
                            "after a load the animal starts a new pause of 30 seconds at most, and"
                                    + " it need not stay where it drank or ate"),
                    notSaved(
                            "Dinosaur.ledger",
                            "who wrote the walk, the look and the poses of now: no behaviour runs"
                                    + " through a load"),
                    notSaved(
                            "Dinosaur.activity",
                            "after a load the brain begins idle, and it picks its rung at the end of"
                                    + " its first tick"),
                    notSaved(
                            "Dinosaur.lastChange",
                            "the Debug Stick names no change until the animal changes its mind again"),
                    notSaved(
                            "Dinosaur.shownTuningLines",
                            "the Debug Stick begins with the first effect of the genes again"),
                    notSaved(
                            "Dinosaur.spinWatch",
                            "in a development run only: a new window of 100 ticks begins"),
                    notSaved("Dinosaur.hungerBand", NEED_BAND),
                    notSaved("Dinosaur.thirstBand", NEED_BAND),
                    notSaved("Dinosaur.staminaBand", NEED_BAND),
                    notSaved(
                            "Dinosaur.oneShots",
                            "a one-shot clip and the waits between two of them start anew after a"
                                    + " load"),
                    notSaved(
                            "Dinosaur.footSteps",
                            "a walk ends at a load, and the next one begins at the start phase"),
                    notSaved(
                            "Dinosaur.swimEdge",
                            "a client's listeners; the first data of the animal sets its value"),
                    notSaved(
                            "Dinosaur.reverseEdge",
                            "a client's listeners; the first data of the animal sets its value"),
                    notSaved("Dinosaur.cullingMemory", CLIENT_ONLY),
                    notSaved("Dinosaur.drawnSkin", CLIENT_ONLY),
                    notSaved("Dinosaur.drawnHandScale", CLIENT_ONLY),
                    notSaved("Dinosaur.drawnReach", CLIENT_ONLY),
                    notSaved("Dinosaur.geneFactors", "the load works it out from the genome"),
                    notSaved("Dinosaur.tuning", "the first read works it out from the genome"),
                    notSaved(
                            "Dinosaur.ownSleep",
                            "the first read works the sleep windows out from the species file, the"
                                    + " genome and the age"),
                    notSaved(
                            "Dinosaur.effectStamp",
                            "what the last stat rebuild read; the first growth pass rebuilds"),
                    notSaved("Dinosaur.head", "no code makes the head part yet"),
                    notSaved("Dinosaur.subEntities", "the list of the parts, which are not saved"),
                    notSaved(
                            "Dinosaur.bodyParts",
                            "the parts that fill the body box; the first tick after a load makes"
                                    + " them again"),
                    // The fields of the animal.
                    notSaved("Dinosaur.bodyBox", "the box of the species at the size ratio"),
                    notSaved("Dinosaur.bodyBoxRatio", "the size ratio that the box is made for"),
                    notSaved("Dinosaur.bodySpine", "the reaches and the trunk of the species file"),
                    notSaved("Dinosaur.bodySpineSource", "the species record that they are from"),
                    notSaved(
                            "Dinosaur.bodyHits",
                            "the arrows and clouds at the body now; an arrow that is in the body at"
                                    + " a save can hurt it once more"),
                    notSaved("Dinosaur.charging", "no animal charges in play yet: a test sets it"),
                    notSaved(
                            "Dinosaur.blockFilter",
                            "what blocks are for the body, from the species file and the growth"),
                    notSaved(
                            "Dinosaur.sweptBody",
                            "it holds the tests of the way that is planned now, and a load plans"
                                    + " again"),
                    notSaved(
                            "Dinosaur.bodyBreaks",
                            "it counts inside one tick; the leaves and drops that still wait run at"
                                    + " the stop of the server"),
                    notSaved("Dinosaur.speciesData", "the cached record of the species file"),
                    notSaved(
                            "Dinosaur.speciesDataGeneration",
                            "the number of the data load that the cached record is from"),
                    notSaved(
                            "Dinosaur.skin",
                            "the cached skin set: the load finds it again from the id in the genome"
                                    + " and the species file"),
                    notSaved(
                            "Dinosaur.huntTarget",
                            "a hunt ends at a load; a hungry hunter picks its prey again"),
                    notSaved(
                            "Dinosaur.alone",
                            "a young animal with a saved hatch place counts as alone until its"
                                    + " first look for an adult"),
                    notSaved("Dinosaur.displayTintStep", CLIENT_ONLY),
                    notSaved("Dinosaur.healthKeepers", "it is 0 outside of a call"),
                    notSaved(
                            "Dinosaur.nextRegenGameTime",
                            "the first heal after a load comes one interval later (D922)"),
                    notSaved("Dinosaur.healthFromSave", OF_THE_LOAD),
                    notSaved("Dinosaur.savedHealth", OF_THE_LOAD),
                    notSaved("Dinosaur.savedMax", OF_THE_LOAD),
                    notSaved("Dinosaur.hungerFromSave", OF_THE_LOAD),
                    notSaved("Dinosaur.thirstFromSave", OF_THE_LOAD),
                    notSaved("Dinosaur.staminaFromSave", OF_THE_LOAD),
                    notSaved("Dinosaur.freshSpawn", "only the first tick of a new animal reads it"),
                    notSaved(
                            "Dinosaur.startingNeedsSet",
                            "only the first tick of a new animal reads it"),
                    notSaved("Dinosaur.eggClimbEnd", "a loaded hatchling has no opening to finish"),
                    notSaved("Dinosaur.eggCrawlWay", "a loaded hatchling has no opening to finish"),
                    notSaved("Dinosaur.lyingEgg", "a loaded hatchling has no opening to finish"),
                    notSaved(
                            "Dinosaur.staminaDrainTick",
                            "it counts the ticks to the next stamina drain: at most one second"),
                    notSaved(
                            "Dinosaur.restTicks",
                            "it counts the ticks to the next stamina point of a rest: at most one"
                                    + " second"),
                    notSaved("Dinosaur.lastEatTime", NO_USE),
                    notSaved("Dinosaur.lastDrinkTime", NO_USE),
                    notSaved("Dinosaur.socialDrainTick", "no code counts it up: it is always 0"),
                    notSaved(
                            "Dinosaur.breedingCoolDown",
                            "no behaviour gives an animal a mate today, so nothing waits for it;"
                                    + " F2.5, groups and breeding, builds its own cooldown and"
                                    + " saves it"),
                    notSaved("Dinosaur.flinchAnimLength", "the constructor sets it"),
                    notSaved(
                            "Dinosaur.flinchAnimTicks", "a flinch that a load cuts does not go on"),
                    notSaved("Dinosaur.isTeleporting", "it is true only inside one call"),
                    notSaved("Dinosaur.isNewDay", "it is true only inside one tick"),
                    notSaved("Dinosaur.random", "a source of random numbers"),
                    // The genome.
                    notSaved(
                            "DinoData.version",
                            "the version of the save that the genome came from; a save writes the"
                                    + " version of today"),
                    notSaved("DinoData.finalGenes", "computed from the genes"),
                    notSaved("DinoData.modelColours", "computed from the edit fields"),
                    notSaved("DinoData.rolledGender", "computed from the edit fields"),
                    // The growth.
                    notSaved("GrowthPass.State.changes", "the constructor makes it"),
                    notSaved(
                            "GrowthPass.State.nextSearchTime",
                            "a held animal looks for a free place at once after a load"),
                    notSaved("GrowthPass.State.refreshDue", "the first pass sets every stat"),
                    notSaved(
                            "GrowthPass.State.stampFromRule",
                            "with it true the save has no birth stamp, and the load uses the rule"
                                    + " again"),
                    notSaved(
                            "GrowthPass.State.massRuleLoads",
                            "a count of this run of the server; the load writes it"),
                    notSaved("GrowthPass.State.adultHeight", "computed from the species and genes"),
                    notSaved("GrowthPass.State.adultHeightProfile", "what adultHeight is from"),
                    notSaved("GrowthPass.State.adultHeightFactors", "what adultHeight is from"),
                    notSaved(
                            "GrowthPass.State.vitiligoWatch",
                            "it remembers its last answer, which follows from the id and the age:"
                                    + " the first pass after a load gets the same one"),
                    notSaved("GrowthPass.State.placeTests", TEST_COUNT),
                    notSaved("GrowthPass.State.placeSearches", TEST_COUNT),
                    // The water.
                    notSaved(
                            "Dinosaur.seeksBank",
                            "a tired swimmer looks for a bank again after a load"),
                    notSaved(
                            "SwimTravel.State.floating",
                            "the start of a swim, also the first after a load, sets it from the"
                                    + " motion of the body, which vanilla saves"),
                    notSaved("SwimTravel.State.mode", "the first tick finds it from the water"),
                    notSaved("SwimTravel.State.column", "the first tick in water looks for it"),
                    notSaved(
                            "SwimTravel.State.probedFeet",
                            "with none the first tick in water looks at once"),
                    notSaved(
                            "SwimTravel.State.searchedCells",
                            "with none the first tick in water looks for covers"),
                    notSaved("SwimTravel.State.stepLimit", "each move sets it for itself"),
                    notSaved(
                            "SwimTravel.State.swimFactor",
                            "the reason to swim faster is not saved: the pace is calm until the"
                                    + " animal has one again"),
                    notSaved(
                            "SwimTravel.State.topSwimFactor",
                            "it belongs to one sprint, and a sprint ends at a load"));

    /** The objects whose fields have rows of their own, beside the genome, which has a key. */
    private static final Set<String> OWNED =
            Set.of(
                    "Dinosaur.growth",
                    "Dinosaur.needs",
                    "Dinosaur.water",
                    "Dinosaur.failedGoals",
                    "Dinosaur.standingGraze",
                    "Dinosaur.foodFinds",
                    "Dinosaur.ladderGates",
                    "Dinosaur.meatDiet",
                    "Dinosaur.saveContainer");

    /** The mod's objects that a field of vanilla holds, so no scan meets them. */
    private static final Map<String, String> HELD_BY_VANILLA =
            Map.of(
                    "Mob.moveControl",
                    "DinoMoveControl: a move, a climb or a jump ends at a load, and the behaviours"
                            + " ask for a new one",
                    "Mob.navigation",
                    "FenceAwareNavigation: a path ends at a load, and the behaviours ask for a new"
                            + " one",
                    "LivingEntity.brain",
                    "no memory is saved. The first tick makes an animal hungry under 75 % hunger,"
                            + " thirsty under 75 % thirst and tired under 40 % stamina. One that"
                            + " was still eating between 75 % and 90 % hunger is no longer hungry"
                            + " after a load, and one that was still drinking over 75 % thirst no"
                            + " longer thirsty: each stops until it is under 75 %. The sensors and"
                            + " behaviours find the rest again");

    private static final Map<String, Class<?>> VANILLA_OWNERS =
            Map.of("Mob", Mob.class, "LivingEntity", LivingEntity.class);

    /** Reading the fields loads {@link Dinosaur}, whose superclasses need vanilla's registries. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A value of the list, with its keys or with its reason. */
    private record Row(String field, List<String> keyPaths, String reason) {}

    private static Row saved(String field, String... keyPaths) {
        return new Row(field, List.of(keyPaths), "");
    }

    private static Row notSaved(String field, String reason) {
        return new Row(field, List.of(), reason);
    }

    @Test
    void everyFieldIsSavedOrHasAReason() {
        Set<String> missing = new TreeSet<>(scannedFields().keySet());
        missing.removeAll(listedFields());
        assertEquals(
                Set.of(), missing, "no row says how a restart treats these; see the class Javadoc");
        for (Row row : SAVED) {
            assertFalse(row.keyPaths().isEmpty(), row.field() + " is saved under no key");
        }
        for (Row row : NOT_SAVED) {
            assertFalse(row.reason().isBlank(), row.field() + " has no reason");
        }
    }

    @Test
    void noRowNamesAFieldThatIsGone() throws NoSuchFieldException {
        Set<String> gone = new TreeSet<>(listedFields());
        gone.removeAll(scannedFields().keySet());
        assertEquals(Set.of(), gone);
        for (String field : HELD_BY_VANILLA.keySet()) {
            String[] parts = field.split("\\.");
            VANILLA_OWNERS.get(parts[0]).getDeclaredField(parts[1]);
        }
    }

    @Test
    void noFieldIsInBothLists() {
        Set<String> seen = new HashSet<>();
        for (String field : listedFields()) {
            assertTrue(seen.add(field), field + " has two rows");
        }
    }

    @Test
    void everySavedRowNamesAKeyPathOfRoundTripCases() {
        Set<String> tested = RoundTripCases.keyPaths();
        Set<String> named = new TreeSet<>();
        for (Row row : SAVED) {
            for (String path : row.keyPaths()) {
                assertTrue(tested.contains(path), row.field() + ": no round trip of " + path);
                named.add(path);
            }
        }
        assertEquals(new TreeSet<>(tested), named, "the keys that are tested and that rows name");
    }

    /**
     * A new object of the mod with values in it cannot hide behind the field that holds it: either
     * its own fields have rows, or one row says why it is not saved as a whole.
     */
    @Test
    void everyOwnedObjectIsListed() {
        Set<String> listed = new HashSet<>(listedFields());
        for (Map.Entry<String, Field> entry : scannedFields().entrySet()) {
            if (!objectsOfTheMod(entry.getValue().getGenericType()).isEmpty()) {
                assertTrue(
                        listed.contains(entry.getKey()),
                        entry.getKey()
                                + " holds an object of the mod: list it in OWNED and give its"
                                + " fields rows, or say why it is not saved as a whole");
            }
        }
        for (String owned : OWNED) {
            Field field = scannedFields().get(owned);
            assertFalse(objectsOfTheMod(field.getGenericType()).isEmpty(), owned + " is no object");
        }
    }

    /** Each species of the registry is scanned, and each has a species file. */
    @Test
    void theScanStartsAtEverySpecies() throws IOException {
        Path folder =
                RepositoryFiles.resolve(
                        Path.of("common/src/main/resources/data/projectnublar/species"));
        try (Stream<Path> files = Files.list(folder)) {
            Set<String> species =
                    files.map(file -> file.getFileName().toString().replace(".json", ""))
                            .collect(Collectors.toCollection(TreeSet::new));
            assertEquals(species, new TreeSet<>(speciesClasses().keySet()));
        }
    }

    /**
     * A value of the genome that its codec forgets passes the round trip, when its equals forgets
     * it too. So this looks at each field. Genes need the gene registry: the GameTest compares
     * them.
     */
    @Test
    void everySavedValueOfTheGenomeComesBack() throws IllegalAccessException {
        DinoData saved = RoundTripCases.genome();
        DinoData fresh = new DinoData();
        DinoData loaded =
                DinoData.CODEC
                        .encodeStart(NbtOps.INSTANCE, saved)
                        .flatMap(tag -> DinoData.CODEC.parse(NbtOps.INSTANCE, tag))
                        .getOrThrow();
        Map<String, Field> fields = scannedFields();
        for (Row row : SAVED) {
            if (!row.field().startsWith("DinoData.")
                    || row.field().equals("DinoData.advancedGenes")) {
                continue;
            }
            Field field = fields.get(row.field());
            field.setAccessible(true);
            assertNotEquals(field.get(fresh), field.get(saved), row.field() + " has no sample");
            assertEquals(field.get(saved), field.get(loaded), row.field());
        }
    }

    // The scan.

    /**
     * The class of each registered species, by the name of its field in {@link EntityInit} in lower
     * case. The declared types give them: a unit test has no registry of the mod.
     */
    private static Map<String, Class<?>> speciesClasses() {
        Map<String, Class<?>> species = new TreeMap<>();
        for (Field field : EntityInit.class.getDeclaredFields()) {
            for (Class<?> type : classesIn(field.getGenericType())) {
                if (Dinosaur.class.isAssignableFrom(type)) {
                    species.put(field.getName().toLowerCase(Locale.ROOT), type);
                }
            }
        }
        return species;
    }

    /**
     * Each class whose fields need rows: the species with all their superclasses in the mod, and
     * every object of the mod that one of these fields holds and that has no "not saved" row.
     */
    private static Set<Class<?>> scannedClasses() {
        Set<String> notSaved = NOT_SAVED.stream().map(Row::field).collect(Collectors.toSet());
        Set<Class<?>> scanned = new LinkedHashSet<>();
        Deque<Class<?>> waiting = new ArrayDeque<>(speciesClasses().values());
        while (!waiting.isEmpty()) {
            Class<?> type = waiting.pop();
            if (!isOfTheMod(type) || !scanned.add(type)) {
                continue;
            }
            if (type.getSuperclass() != null) {
                waiting.push(type.getSuperclass());
            }
            for (Field field : valuesOf(type)) {
                if (!notSaved.contains(nameOf(field))) {
                    waiting.addAll(objectsOfTheMod(field.getGenericType()));
                }
            }
        }
        return scanned;
    }

    /** The classes of the mod in a type, also in its arguments; no enum and no record. */
    private static List<Class<?>> objectsOfTheMod(Type type) {
        return classesIn(type).stream()
                .filter(held -> isOfTheMod(held) && !held.isEnum() && !held.isRecord())
                .toList();
    }

    /** Every class that a declared type names: {@code List<A[]>} gives List and A. */
    private static List<Class<?>> classesIn(Type type) {
        return switch (type) {
            case Class<?> named when named.isArray() -> classesIn(named.getComponentType());
            case Class<?> named -> List.of(named);
            case GenericArrayType array -> classesIn(array.getGenericComponentType());
            case ParameterizedType generic ->
                    Stream.concat(
                                    Stream.of(generic.getRawType()),
                                    Arrays.stream(generic.getActualTypeArguments()))
                            .flatMap(part -> classesIn(part).stream())
                            .toList();
            case WildcardType wildcard ->
                    Arrays.stream(wildcard.getUpperBounds())
                            .flatMap(bound -> classesIn(bound).stream())
                            .toList();
            default -> List.of();
        };
    }

    private static boolean isOfTheMod(Class<?> type) {
        return type.getName().startsWith(MOD_PACKAGE);
    }

    private static List<String> listedFields() {
        List<String> fields = new ArrayList<>(OWNED);
        Stream.of(SAVED, NOT_SAVED).flatMap(List::stream).map(Row::field).forEach(fields::add);
        return fields;
    }

    /** Each value that the classes keep, by the name of its class and its own name. */
    private static Map<String, Field> scannedFields() {
        return scannedClasses().stream()
                .flatMap(type -> valuesOf(type).stream())
                .collect(Collectors.toMap(DinosaurFieldsTest::nameOf, Function.identity()));
    }

    private static List<Field> valuesOf(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .filter(not(Field::isSynthetic))
                .filter(DinosaurFieldsTest::isValue)
                .toList();
    }

    private static boolean isValue(Field field) {
        return !Modifier.isStatic(field.getModifiers())
                || field.getType() == EntityDataAccessor.class;
    }

    private static String nameOf(Field field) {
        String owner = field.getDeclaringClass().getName();
        return owner.substring(owner.lastIndexOf('.') + 1).replace('$', '.')
                + "."
                + field.getName();
    }
}
