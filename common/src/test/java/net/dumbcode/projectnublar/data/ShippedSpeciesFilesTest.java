package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.ActivityWindow;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.LeafRule;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SleepWindow;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WeightClass;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The seven shipped species files, {@code data/projectnublar/species/<species>.json} (engineering
 * backlog M0.B00 "Filling the files"): each decodes with no unknown key and no rule break, holds
 * the working stats and the body values of backlog F2.1, names the source of every block, and keeps
 * the sleep windows of the backlog F2.0 table. No text of a file is over a byte bound of the
 * species sync, and a file with one over it takes the built-in file. The sleep cases are those of
 * {@code SleepWindowsTest}, read through {@link SpeciesData}.
 */
class ShippedSpeciesFilesTest {
    private static final String FOLDER = "/data/projectnublar/species/";
    private static final String BASIS_KEY = "_basis";
    private static final double DELTA = 1e-9;
    private static final List<String> CARNIVORES =
            List.of("tyrannosaurus_rex", "velociraptor", "dilophosaurus");
    private static final List<String> HERBIVORES =
            List.of("gallimimus", "triceratops", "brachiosaurus", "parasaurolophus");
    private static final List<String> SPECIES = List.of("tyrannosaurus_rex", "velociraptor",
            "dilophosaurus", "gallimimus", "triceratops", "brachiosaurus", "parasaurolophus");

    /**
     * The M0.B00 table rows that this test pins: the stats of section 11.16 and the T. rex card
     * (L2), and the group caps (L3).
     */
    private static final List<WorkingStats> WORKING_STATS = List.of(
            new WorkingStats("tyrannosaurus_rex", 155, 203, 2),
            new WorkingStats("velociraptor", 35, 149, 6),
            new WorkingStats("dilophosaurus", 40, 135, 3),
            new WorkingStats("gallimimus", 40, 203, 12),
            new WorkingStats("triceratops", 140, 162, 6),
            new WorkingStats("brachiosaurus", 300, 244, 5),
            new WorkingStats("parasaurolophus", 100, 180, 10));

    /** Backlog M0.B00 table: the windows of a herbivore that the nocturnal gene shifts. */
    private static final Map<String, List<SleepWindow>> SHIFTED_WINDOWS = Map.of(
            "gallimimus", List.of(new SleepWindow(17_000, 21_000), new SleepWindow(3500, 5000)),
            "triceratops", List.of(new SleepWindow(18_000, 22_000), new SleepWindow(5000, 7000)),
            "brachiosaurus",
            List.of(new SleepWindow(19_000, 22_000), new SleepWindow(9000, 10_000)),
            "parasaurolophus", List.of(new SleepWindow(17_500, 21_500), new SleepWindow(4000, 6000)));
    /** The decode error of a window that ends before it starts ({@link SleepWindow#CODEC}). */
    private static final String BACKWARDS_WINDOW_ERROR = "A sleep window must start before it ends";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static JsonObject file(String species) throws IOException {
        InputStream stream = ShippedSpeciesFilesTest.class.getResourceAsStream(
                FOLDER + species + ".json");
        assertNotNull(stream, species + " species file is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }

    /** Decodes {@code json}; a result with an error fails even when it has a partial value. */
    private static SpeciesData decode(String species, JsonObject json) {
        DataResult<SpeciesData> result = SpeciesData.CODEC.parse(JsonOps.INSTANCE, json);
        assertTrue(result.error().isEmpty(), () -> species + " does not decode: "
                + result.error().orElseThrow().message());
        return result.getOrThrow();
    }

    private static SpeciesData species(String species) throws IOException {
        return decode(species, file(species));
    }

    /** Backlog F2.1 "Weight classes" (D758), and the {@code weight_class} of each file. */
    @Test
    void everyShippedSpeciesNamesAClassOfTheShippedSheet() throws IOException {
        Map<String, String> classes = Map.of(
                "tyrannosaurus_rex", "heavy",
                "velociraptor", "light",
                "dilophosaurus", "medium",
                "gallimimus", "light",
                "triceratops", "heavy",
                "brachiosaurus", "titanic",
                "parasaurolophus", "heavy");
        for (String name : SPECIES) {
            String weightClass = species(name).body().orElseThrow().weightClass();
            assertEquals(classes.get(name), weightClass, name);
            assertTrue(WeightClassReloadListener.builtIn().byName(weightClass).isPresent(),
                    name + ": no class " + weightClass);
        }
    }

    /** Each species is tuned from its own model (D742), so no file takes the class value. */
    @Test
    void eachFileWritesItsOwnWaterlineInRange() throws IOException {
        for (String name : SPECIES) {
            JsonObject body = file(name).getAsJsonObject("body");
            assertTrue(body.has("waterline"), name + " has no body.waterline");
            double waterline = body.get("waterline").getAsDouble();
            assertTrue(waterline >= 0.2 && waterline <= 0.9, name + ": " + waterline);
        }
    }

    /**
     * Two species float higher than half their height. The numbers are measured on the model of an adult in its main
     * idle and swim clips, in blocks above the feet.
     */
    @Test
    void theTriceratopsBreathesAndTheBrachiosaurusShowsTheTopOfItsBack() throws IOException {
        double lowestNostril = 1.449;
        double triceratops = surfaceAboveFeet("triceratops");
        assertTrue(triceratops < lowestNostril - 0.05 && triceratops > lowestNostril - 0.15,
                "The water is " + triceratops + " blocks above the feet, the nostrils " + lowestNostril);

        double lowestBack = 5.532;
        double brachiosaurus = surfaceAboveFeet("brachiosaurus");
        assertTrue(brachiosaurus < lowestBack - 0.05 && brachiosaurus > lowestBack - 0.2,
                "The water is " + brachiosaurus + " blocks above the feet, the back " + lowestBack);
    }

    /**
     * About the upper third of the trunk of a two-legged swimmer is dry, and its nostrils are well above the water.
     * The heights of the hips are measured in the main idle clip, the lowest nostril in that and in the swim clip.
     */
    @Test
    void theFourTwoLeggedSpeciesShowTheUpperThirdOfTheTrunk() throws IOException {
        assertFloatsLow("tyrannosaurus_rex", 1.91, 3.52, 3.33);
        assertFloatsLow("velociraptor", 0.87, 1.48, 1.39);
        assertFloatsLow("dilophosaurus", 1.29, 2.42, 2.50);
        assertFloatsLow("gallimimus", 1.65, 2.38, 2.75);
    }

    /** Its head hangs low in the main idle, so it floats only as deep as its mouth allows. */
    @Test
    void theParasaurolophusKeepsItsMouthOutOfTheWater() throws IOException {
        double lowestMouth = 2.83;
        double surface = surfaceAboveFeet("parasaurolophus");
        assertTrue(surface < lowestMouth - 0.05 && surface > lowestMouth - 0.15,
                "The water is " + surface + " blocks above the feet, the mouth " + lowestMouth);
    }

    /**
     * Only a swimmer climbs out over a bank. An animal of the largest size that hatches, of the larger sex and at the
     * top of the size roll, still swims in a steep pond whose bank is too high for its step.
     */
    @Test
    void aLargeAdultSwimsInAPondThatItCannotWalkOutOf() throws IOException {
        assertSwimsAtLargestSize("tyrannosaurus_rex", 3);
        assertSwimsAtLargestSize("triceratops", 2);
        assertSwimsAtLargestSize("parasaurolophus", 2);
        assertSwimsAtLargestSize("dilophosaurus", 2);
        assertSwimsAtLargestSize("gallimimus", 2);
    }

    private static void assertSwimsAtLargestSize(String name, int pondBlocks) throws IOException {
        SpeciesData data = species(name);
        double largerSex = data.growth().genderSizeWeights()
                .map(weights -> Math.max(weights.male(), weights.female()))
                .orElse(1.0);
        double variation = data.growth().sizeVariationPercent().orElse(EditGates.DEFAULTS.variationPercent()) / 100;
        double height = (1 + variation) * largerSex * data.growth().baseHeightBlocks();
        SpeciesData.Body body = data.body().orElseThrow();
        WeightClass weightClass = WeightClassReloadListener.builtIn().byName(body.weightClass()).orElseThrow();
        double entry = BodyProfile.of(weightClass, body).swimEntryDepth(height);
        double depth = pondBlocks - 1.0 / 9.0;
        WaterMotion.Column pond = new WaterMotion.Column(
                depth, false, WaterMotion.Surface.OPEN, depth, Double.NaN, pondBlocks);
        assertEquals(WaterMotion.Mode.SWIM, WaterMotion.classify(pond, entry),
                name + " wades up to " + entry + " in a pond " + depth + " deep");
    }

    private static void assertFloatsLow(String name, double hipsBottom, double hipsTop, double nostril)
            throws IOException {
        double surface = surfaceAboveFeet(name);
        double dryShare = (hipsTop - surface) / (hipsTop - hipsBottom);
        assertTrue(dryShare > 0.25 && dryShare < 0.4, name + " shows " + dryShare + " of its hips");
        assertTrue(nostril - surface > 0.1, name + " has its nostrils " + (nostril - surface) + " above the water");
    }

    /** The height of the water at an adult that floats, in blocks above its feet. */
    private static double surfaceAboveFeet(String name) throws IOException {
        JsonObject file = file(name);
        return file.getAsJsonObject("body").get("waterline").getAsDouble()
                * file.getAsJsonObject("growth").get("base_height_blocks").getAsDouble();
    }

    @Test
    void theAdultMassesAreTheDecidedOnes() throws IOException {
        Map<String, Double> masses = Map.of(
                "tyrannosaurus_rex", 3820.0,
                "velociraptor", 425.0,
                "dilophosaurus", 400.0,
                "gallimimus", 600.0,
                "triceratops", 6940.0,
                "brachiosaurus", 56_400.0,
                "parasaurolophus", 3000.0);
        for (String name : SPECIES) {
            assertEquals(masses.get(name),
                    species(name).body().orElseThrow().adultMassKg().orElseThrow(), DELTA, name);
        }
    }

    /** The lead's decision D965; every adult keeps 10 degrees per tick. */
    @Test
    void theHatchlingTurnRatesAreTheDecidedOnes() throws IOException {
        Map<String, Integer> rates = Map.of(
                "tyrannosaurus_rex", 15,
                "velociraptor", 20,
                "dilophosaurus", 18,
                "gallimimus", 20,
                "triceratops", 15,
                "brachiosaurus", 12,
                "parasaurolophus", 17);
        for (String name : SPECIES) {
            SpeciesData.Movement movement = species(name).movement();
            assertEquals(rates.get(name), movement.hatchlingTurnRateDegPerTick(), DELTA, name);
            assertEquals(10, movement.turnRateDegPerTick(), DELTA, name);
        }
    }

    /** D960 and D969, with the run speeds of 2026-12-22, in blocks per second. */
    @Test
    void theWalkAndRunSpeedsAreTheDecidedOnes() throws IOException {
        Map<String, Double> walks = Map.of(
                "tyrannosaurus_rex", 2.2,
                "velociraptor", 2.2,
                "dilophosaurus", 2.3,
                "gallimimus", 2.8,
                "triceratops", 1.4,
                "brachiosaurus", 1.3,
                "parasaurolophus", 1.8);
        Map<String, Double> runs = Map.of(
                "tyrannosaurus_rex", 6.5,
                "velociraptor", 7.5,
                "dilophosaurus", 6.3,
                "gallimimus", 8.6,
                "triceratops", 4.0,
                "brachiosaurus", 2.9,
                "parasaurolophus", 6.0);
        for (String name : SPECIES) {
            SpeciesData.Movement movement = species(name).movement();
            assertEquals(walks.get(name), movement.walkSpeed().orElseThrow(), DELTA, name);
            assertEquals(runs.get(name), movement.runSpeed().orElseThrow(), DELTA, name);
        }
    }

    /** The tables "The body" and "Decisions" of the F2.2 plan (D1100, D1103, D1111 to D1114). */
    @Test
    void eachBuiltInFileHoldsTheValuesOfThePlanTables() throws IOException {
        LeafRule pass = new LeafRule(LeafRule.Mode.PASS, 0);
        LeafRule breakAtThreeQuarters = new LeafRule(LeafRule.Mode.BREAK, 0.75);
        assertTravels("tyrannosaurus_rex",
                new BodySpine(4.09, 2.01, 1.02, 6.71, 0.78,
                        new BodySpine.TrunkBox(1.25, 1.51, 1.80, 3.81),
                        new BodySpine.TrunkBox(-0.26, 1.51, 1.80, 3.81)),
                5, breakAtThreeQuarters);
        assertTravels("velociraptor",
                new BodySpine(1.51, 0.71, 0.43, 3.10, 0.335,
                        new BodySpine.TrunkBox(0.43, 0.57, 0.67, 1.53),
                        new BodySpine.TrunkBox(-0.15, 0.57, 0.67, 1.53)),
                2, pass);
        assertTravels("dilophosaurus",
                new BodySpine(3.24, 1.72, 0.42, 4.13, 0.47,
                        new BodySpine.TrunkBox(1.18, 1.07, 1.22, 2.43),
                        new BodySpine.TrunkBox(0.12, 1.07, 1.22, 2.43)),
                2.5, pass);
        assertTravels("gallimimus",
                new BodySpine(2.20, 1.23, 0.40, 2.95, 0.40,
                        new BodySpine.TrunkBox(0.82, 0.81, 1.32, 2.39),
                        new BodySpine.TrunkBox(0.01, 0.81, 1.32, 2.39)),
                2.5, pass);
        assertTravels("triceratops",
                new BodySpine(3.46, 2.00, 1.35, 3.88, 0.725,
                        new BodySpine.TrunkBox(1.17, 1.67, 0.90, 2.81),
                        new BodySpine.TrunkBox(-0.51, 1.67, 0.90, 2.81)),
                4, breakAtThreeQuarters);
        assertTravels("brachiosaurus",
                new BodySpine(4.93, 2.95, 2.79, 7.81, 1.185,
                        new BodySpine.TrunkBox(1.52, 2.87, 1.54, 5.96),
                        new BodySpine.TrunkBox(-1.35, 2.87, 1.54, 5.96)),
                6, new LeafRule(LeafRule.Mode.BREAK, 0.5));
        assertTravels("parasaurolophus",
                new BodySpine(4.25, 2.73, 0.81, 5.82, 0.815,
                        new BodySpine.TrunkBox(1.85, 1.77, 1.49, 3.77),
                        new BodySpine.TrunkBox(0.07, 1.77, 1.49, 3.77)),
                3.5, pass);

        assertBands("gallimimus", 24, 12, 12);
        assertBands("triceratops", 6, 6, 12);
        assertBands("brachiosaurus", 5, 5, 16);
        assertBands("parasaurolophus", 20, 10, 12);
        for (String hunter : CARNIVORES) {
            assertEquals(Optional.empty(), species(hunter).group().bandLimit(), hunter);
        }
        assertEquals(HERBIVORES, speciesWith(data -> data.group().roamsFreely()));
        assertEquals(List.of("tyrannosaurus_rex", "triceratops", "brachiosaurus"),
                speciesWith(data -> data.movement().breaksLogsOnCharge()));
        for (String name : SPECIES) {
            assertEquals(name.equals("brachiosaurus") ? Optional.of(2.5) : Optional.empty(),
                    species(name).movement().adultStepHeightBlocks(), name);
            assertEquals(Optional.empty(), species(name).group().pitchOpenBlocks(), name);
            assertEquals(Optional.empty(), species(name).group().pitchTightBlocks(), name);
        }
    }

    private static void assertTravels(String name, BodySpine spine, double turnRadius,
                                      LeafRule leaves) throws IOException {
        SpeciesData data = species(name);
        assertEquals(spine, data.body().orElseThrow().spine().orElseThrow(), name);
        assertEquals(turnRadius, data.movement().turnRadiusBlocks(), DELTA, name);
        assertEquals(leaves, data.movement().leaves(), name);
        assertEquals(200, data.movement().pathNodeCap(), name);
        // A value that is the default too: the file still writes it.
        JsonObject movement = file(name).getAsJsonObject("movement");
        assertTrue(movement.has("path_node_cap") && movement.has("leaves"), name);
    }

    private static void assertBands(String name, int limit, int size, double gap)
            throws IOException {
        SpeciesData.Group group = species(name).group();
        assertEquals(Optional.of(limit), group.bandLimit(), name);
        assertEquals(size, group.bandSize(), name);
        assertEquals(gap, group.bandGapBlocks(), DELTA, name);
        JsonObject file = file(name).getAsJsonObject("group");
        assertTrue(file.has("band_size") && file.has("band_gap_blocks"), name);
    }

    /**
     * The table "The numbers, and where they live" of the F2.2 plan: the motion that the lead
     * approved on 2026-12-27, with the second model of the Brachiosaurus and the Parasaurolophus,
     * which were measured in the same way on 2026-12-30. Each line: the pace (amble, seconds of a
     * half turn, speed up, brake), the heights and the gait of the model.
     */
    @Test
    void eachFileHoldsTheNumbersOfTheApprovedMotion() throws IOException {
        assertMotion("tyrannosaurus_rex", new SpeciesData.Pace(2.25, 4, 2.9, 4.1),
                new SpeciesData.Heights(4, Optional.of(3.0)),
                new SpeciesGait(Optional.of(1.5), 2.81, 6.64, 4.70, 8.30, 0.505,
                        biped(0.013, -0.010), Optional.of(5.95), Optional.empty()));
        assertMotion("triceratops", new SpeciesData.Pace(0.67, 6, 1.8, 2.5),
                new SpeciesData.Heights(4, Optional.empty()),
                new SpeciesGait(Optional.empty(), 0.84, 3.89, 2.51, 3.56, 0.010,
                        new SpeciesGait.LegShifts(-0.034, 0.084, Optional.of(-0.180),
                                Optional.of(0.140)), Optional.empty(),
                        Optional.empty()));
        assertMotion("brachiosaurus", new SpeciesData.Pace(0.73, 9.5, 0.9, 1.2),
                new SpeciesData.Heights(13, Optional.empty()),
                new SpeciesGait(Optional.empty(), 1.17, 2.30, 4.83, 5.74, 0.250,
                        new SpeciesGait.LegShifts(-0.228, -0.222, Optional.of(0.228),
                                Optional.of(0.223)), Optional.empty(), Optional.empty()));
        assertMotion("gallimimus", new SpeciesData.Pace(1.15, 2.5, 12.9, 18.1),
                new SpeciesData.Heights(4, Optional.empty()),
                new SpeciesGait(Optional.of(1.0), 1.44, 7.59, 2.70, 6.01, 0.050,
                        biped(0.013, -0.016), Optional.empty(), Optional.empty()));
        assertMotion("velociraptor", new SpeciesData.Pace(1.15, 1.4, 11.2, 15.7),
                new SpeciesData.Heights(2, Optional.empty()),
                new SpeciesGait(Optional.of(0.7), 1.44, 4.64, 1.92, 3.48, 0.000,
                        biped(0.003, 0.002), Optional.empty(), Optional.empty()));
        assertMotion("dilophosaurus", new SpeciesData.Pace(1.96, 2.7, 7.1, 9.9),
                new SpeciesData.Heights(3, Optional.empty()),
                new SpeciesGait(Optional.of(0.8), 2.45, 5.04, 3.27, 5.04, 0.565,
                        biped(0.002, 0.002), Optional.empty(), Optional.empty()));
        assertMotion("parasaurolophus", new SpeciesData.Pace(2.0, 5, 2.7, 3.8),
                new SpeciesData.Heights(4, Optional.empty()),
                new SpeciesGait(Optional.of(3.0), 2.50, 8.59, 4.15, 10.73, 0.000,
                        biped(-0.002, -0.003), Optional.empty(),
                        Optional.of(new SpeciesGait.UprightWalk(3.86, 6.40))));

        assertEquals(List.of("velociraptor", "dilophosaurus", "gallimimus"),
                speciesWith(data -> data.movement().jumpsWithGene()));
    }

    private static void assertMotion(String name, SpeciesData.Pace pace,
                                     SpeciesData.Heights heights, SpeciesGait gait)
            throws IOException {
        SpeciesData.Movement movement = species(name).movement();
        assertEquals(Optional.of(pace), movement.pace(), name);
        assertEquals(Optional.of(heights), movement.heights(), name);
        assertEquals(Optional.of(gait), movement.gait(), name);
        // Another model has its own way per cycle, but the shifts and the time of the species.
        // The model of the Sorna Brachiosaurus keeps the shifts of the first model.
        for (SpeciesGait own : movement.options().gaitByModel().values()) {
            boolean isFirst = name.equals("brachiosaurus");
            assertEquals(gait.feetSettleSeconds(), own.feetSettleSeconds(), name);
            assertEquals(isFirst ? 0.960 : gait.runShift(), own.runShift(), DELTA, name);
            assertEquals(
                    isFirst
                            ? new SpeciesGait.LegShifts(0.000, 0.036, Optional.of(0.007),
                                    Optional.of(-0.039))
                            : gait.legShifts(),
                    own.legShifts(), name);
        }
    }

    private static SpeciesGait.LegShifts biped(double left, double right) {
        return new SpeciesGait.LegShifts(left, right, Optional.empty(), Optional.empty());
    }

    /** The load takes the built-in file, whose health is 35. */
    @Test
    void aBandLimitBelowTheBandSizeRefusesTheFile() throws IOException {
        JsonObject file = velociraptorOfAPack();
        file.getAsJsonObject("group").addProperty("band_limit", 6);
        file.getAsJsonObject("group").addProperty("band_size", 6);
        assertEquals(99, loadedHealth(file, "group.band_size"), DELTA, "a size at the limit");

        file.getAsJsonObject("group").addProperty("band_limit", 5);
        assertEquals(35, loadedHealth(file, "group.band_size"), DELTA, "a limit below the size");
    }

    @Test
    void aPackFileWithNoneOfTheNewKeysLoadsWithTheDefaults() throws IOException {
        JsonObject file = velociraptorOfAPack();
        removeTravelKeys(file);
        for (String key : List.of("pace", "gait", "gait_by_model")) {
            file.getAsJsonObject("movement").remove(key);
        }
        List<String> errors = new ArrayList<>();

        SpeciesData data = loaded(file, errors);

        assertEquals(List.of(), errors);
        assertEquals(99, data.stats().maxHealth(), DELTA, "the file of the pack");
        assertEquals(Optional.empty(), data.body().orElseThrow().spine());
        assertEquals(0, data.movement().turnRadiusBlocks(), DELTA);
        assertEquals(Optional.empty(), data.movement().adultStepHeightBlocks());
        assertEquals(200, data.movement().pathNodeCap());
        assertEquals(new LeafRule(LeafRule.Mode.PASS, 0), data.movement().leaves());
        assertFalse(data.movement().breaksLogsOnCharge());
        assertEquals(Optional.empty(), data.movement().pace());
        assertEquals(Optional.empty(), data.movement().heights());
        assertEquals(Optional.empty(), data.movement().gait());
        assertEquals(2.2, data.movement().ambleSpeed(), DELTA, "its walk");
        assertTrue(data.movement().jumpsWithGene(), "as two_block_jump");
        assertEquals(Optional.empty(), data.group().bandLimit());
        assertEquals(12, data.group().bandGapBlocks(), DELTA);
        assertTrue(data.group().roamsFreely());
        assertEquals(Optional.empty(), data.group().pitchOpenBlocks());
        assertEquals(Optional.empty(), data.group().pitchTightBlocks());
    }

    /**
     * Only the server reads these keys of F2.2, so a client gets the same bytes with them. The
     * pace and the gaits are not among them: a client gets those.
     */
    @Test
    void theProjectionBytesAreUnchanged() throws IOException {
        for (String name : SPECIES) {
            JsonObject before = file(name);
            removeTravelKeys(before);
            SpeciesData without = decode(name, before);
            assertNotEquals(species(name), without, name + " has no key of F2.2");

            assertEquals(syncBytes(without), syncBytes(species(name)), name);
        }
    }

    /** Takes the keys of F2.2 out of a species file that only the server reads. */
    private static void removeTravelKeys(JsonObject file) {
        file.getAsJsonObject("body").remove("spine");
        for (String key : List.of("turn_radius_blocks", "adult_step_height_blocks",
                "path_node_cap", "leaves", "breaks_logs_on_charge",
                "heights", "jumps_with_gene")) {
            file.getAsJsonObject("movement").remove(key);
        }
        for (String key : List.of("band_limit", "band_size", "band_gap_blocks", "roams_freely",
                "pitch_open_blocks", "pitch_tight_blocks")) {
            file.getAsJsonObject("group").remove(key);
        }
    }

    /**
     * What a server with this one species sends for it, in hex. The cow type stands for the
     * species. The payload is made again with one chunk header: each load has its own generation.
     */
    private static String syncBytes(SpeciesData data) {
        Map<EntityType<?>, SpeciesData> before = SpeciesRegistry.records();
        // The sync sends the breeding switch too, and the unit tests load no file to read it from.
        SpeciesRegistry.acceptSync(
                new SpeciesSyncPayload(true, new SpeciesSyncPayload.Chunk(1, 0, 1), List.of()));
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, data));
            SpeciesSyncPayload sent = SpeciesRegistry.syncPayloads().getFirst();
            assertEquals(1, sent.species().size());
            RegistryFriendlyByteBuf buf =
                    new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
            SpeciesSyncPayload.STREAM_CODEC.encode(buf, new SpeciesSyncPayload(
                    true, new SpeciesSyncPayload.Chunk(1, 0, 1), sent.species()));
            return ByteBufUtil.hexDump(buf);
        } finally {
            SpeciesRegistry.replace(before);
            SpeciesRegistry.clearProjections();
        }
    }

    /** The colours that the lead picked. */
    @Test
    void everySpeciesNamesItsEyeshineColour() throws IOException {
        Map<String, Integer> colours = Map.of(
                "tyrannosaurus_rex", 0xC8F03C,
                "velociraptor", 0xFFB93C,
                "dilophosaurus", 0xD9D93A,
                "gallimimus", 0x96D7FF,
                "triceratops", 0xFF5A1E,
                "brachiosaurus", 0x96FFAA,
                "parasaurolophus", 0xE4F06A);
        for (String name : SPECIES) {
            SpeciesData.Eyeshine eyeshine = species(name).eyeshine().orElseThrow();
            assertEquals(colours.get(name), eyeshine.colour(), name);
            assertEquals(0.55, eyeshine.pupil(), DELTA, name);
        }
    }

    /** A file with no {@code look.variants} key: its animals have the base set, in every biome. */
    @Test
    void aFileWithNoVariantsLoadsAsBefore() throws IOException {
        JsonObject file = velociraptorOfAPack();
        file.getAsJsonObject("look").remove("variants");

        SpeciesData loaded = loaded(file, new ArrayList<>());

        assertEquals(99, loaded.stats().maxHealth(), DELTA);
        SpeciesData decoded = decode("velociraptor", file);
        assertEquals(decoded.withBodyProfile(new BodyProfile(425, 6, 0.55, 0.61)), loaded);
        List<SkinSet> sets = SkinSets.of(loaded);
        assertEquals(1, sets.size());
        assertEquals("", sets.getFirst().id());
        assertEquals(9, sets.getFirst().biomeGroups().size());
        SpeciesData.Movement movement = loaded.movement();
        assertEquals(new SkinNumbers(2.1, 2.2, 7.5, 1.15, 10, 20, movement.gait(),
                movement.options().gaitByModel()), sets.getFirst().numbers());
    }

    /** The male of the JPTG Dilophosaurus is paler than the female; no other set names a strength. */
    @Test
    void onlyTheMaleOfTheJptgDilophosaurusHasWeakerColours() throws IOException {
        for (String name : SPECIES) {
            for (SkinSet set : SkinSets.of(species(name))) {
                double expected = set.id().equals("jptg") ? 0.65 : 1;
                assertEquals(expected, set.maleColourStrength(), DELTA, name + " " + set.id());
            }
        }
        assertEquals("jptg", SkinSets.of(species("dilophosaurus")).getLast().id());
    }

    /** D964: the view distance of every species is 160 blocks. */
    @Test
    void everySpeciesIsTrackedFromTenChunks() throws IOException {
        for (String name : SPECIES) {
            assertEquals(10, species(name).behaviour().trackingRangeChunks(), name);
        }
    }

    @Test
    void onlyTheVelociraptorAndTheGallimimusJump() throws IOException {
        assertEquals(List.of("velociraptor", "gallimimus"),
                speciesWith(data -> data.movement().twoBlockJump()));
    }

    @Test
    void onlyTheTwoThatFleeHaveCorneredDefence() throws IOException {
        assertEquals(List.of("gallimimus", "parasaurolophus"),
                speciesWith(data -> data.behaviour().senses().corneredDefence()));
    }

    /** The shipped species that pass {@code test}, in the order of {@link #SPECIES}. */
    private static List<String> speciesWith(Predicate<SpeciesData> test) throws IOException {
        List<String> found = new ArrayList<>();
        for (String name : SPECIES) {
            if (test.test(species(name))) {
                found.add(name);
            }
        }
        return found;
    }

    /** Asleep from {@code start} to the tick before {@code end}; awake just before and at end. */
    private static void assertSleeps(String species, SpeciesData data, int start, int end) {
        String who = species + " ";
        assertFalse(data.inSleepWindow(start - 1), who + "awake at " + (start - 1));
        assertTrue(data.inSleepWindow(start), who + "asleep at " + start);
        assertTrue(data.inSleepWindow(end - 1), who + "asleep at " + (end - 1));
        assertFalse(data.inSleepWindow(end), who + "awake at " + end);
    }

    @Test
    void everyShippedFileParsesWithNoUnknownKeyAndNoRuleBreak() throws IOException {
        for (String species : SPECIES) {
            JsonObject json = file(species);
            assertEquals(List.of(), SpeciesValidation.unknownKeys(json), species);
            SpeciesData data = decode(species, json);
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(data), species);
            assertEquals(Constants.modLoc(species), data.entityType(),
                    species + ": the file name is the registered entity path");
        }
    }

    @Test
    void everySpeciesHasItsFossilSetAndAmberWeight() throws IOException {
        for (String name : SPECIES) {
            SpeciesData.Fossil fossil = species(name).fossil();
            assertEquals(Constants.modLoc(name).toString(), fossil.fossilSet().orElseThrow(), name);
            assertEquals(0.05, fossil.amberWeight().orElseThrow(), DELTA, name);
        }
    }

    @Test
    void statsMatchTheWorkingValues() throws IOException {
        for (WorkingStats expected : WORKING_STATS) {
            SpeciesData data = species(expected.species());
            assertEquals(expected.maxHealth(), data.stats().maxHealth(), DELTA,
                    expected.species() + " max_health");
            assertEquals(expected.energy(), data.stats().energy(), DELTA,
                    expected.species() + " energy");
            assertEquals(expected.groupSizeMax(), data.group().groupSizeMax(),
                    expected.species() + " group_size_max");
        }
    }

    /** {@code object} has a {@code _basis} note that is a non-empty string. */
    private static void assertBasis(JsonObject object, String where) {
        JsonElement basis = object.get(BASIS_KEY);
        assertNotNull(basis, where + " is missing");
        assertTrue(basis.isJsonPrimitive() && basis.getAsJsonPrimitive().isString(),
                where + " is not a string");
        assertFalse(basis.getAsString().isBlank(), where + " is empty");
    }

    @Test
    void everyBlockNamesItsBasis() throws IOException {
        for (String species : SPECIES) {
            JsonObject json = file(species);
            // The root note names the source of entity_type and clade.
            assertBasis(json, species + " root " + BASIS_KEY);
            int blocks = 0;
            for (String block : SpeciesData.BLOCK_CODECS.keySet()) {
                if (json.has(block)) {
                    blocks++;
                    assertBasis(json.getAsJsonObject(block),
                            species + " " + block + "." + BASIS_KEY);
                }
            }
            assertTrue(blocks > 0, species + " has no block");
        }
    }

    @Test
    void theSleepWindowsMatchTheBacklogTable() throws IOException {
        SpeciesData rex = species("tyrannosaurus_rex");
        assertSleeps("tyrannosaurus_rex", rex, 16_000, 21_000);
        assertSleeps("tyrannosaurus_rex", rex, 7000, 9000);
        SpeciesData raptor = species("velociraptor");
        assertSleeps("velociraptor", raptor, 20_000, 23_000);
        assertSleeps("velociraptor", raptor, 6000, 8500);
        SpeciesData dilophosaurus = species("dilophosaurus");
        assertSleeps("dilophosaurus", dilophosaurus, 2000, 5000);
        assertSleeps("dilophosaurus", dilophosaurus, 8000, 10_000);
        for (String carnivore : CARNIVORES) {
            SpeciesData.Behaviour behaviour = species(carnivore).behaviour();
            assertEquals(ActivityWindow.CATHEMERAL, behaviour.activityWindow(), carnivore);
            assertEquals(2, behaviour.sleepWindows().size(),
                    carnivore + ": two windows, no others");
            assertEquals(List.of(), behaviour.shiftedSleepWindows(), carnivore);
        }
        for (String herbivore : HERBIVORES) {
            SpeciesData data = species(herbivore);
            assertEquals(ActivityWindow.DIURNAL, data.behaviour().activityWindow(), herbivore);
            assertEquals(List.of(), data.behaviour().sleepWindows(),
                    herbivore + ": a diurnal species has no sleep_windows of its own");
            // The window ends at 24,000, which is 0 of the next day: awake at dawn.
            assertSleeps(herbivore, data, 16_000, SleepWindow.DAY_TICKS);
            assertFalse(data.inSleepWindow(12_500L), herbivore + " is still awake after sunset");
            assertEquals(SHIFTED_WINDOWS.get(herbivore), data.behaviour().shiftedSleepWindows(),
                    herbivore + " shifted_sleep_windows");
        }
        // 26.2 "/time set day" moves the clock to 1,000: every species is awake.
        for (String species : SPECIES) {
            assertFalse(species(species).inSleepWindow(1000L), species + " awake at 1,000");
        }
        // At 17,000 the T. rex sleeps; the Velociraptor's night sleep starts only at 20,000.
        assertTrue(rex.inSleepWindow(17_000L));
        assertFalse(raptor.inSleepWindow(17_000L));
        assertTrue(rex.inSleepWindow(10L * SleepWindow.DAY_TICKS + 17_000L), "on any day");
    }

    @Test
    void aSleepWindowThatEndsBeforeItStartsFailsTheDecode() throws IOException {
        JsonObject backwards = file("tyrannosaurus_rex");
        JsonArray windows = JsonParser.parseString("[{\"start\": 21000, \"end\": 16000}]")
                .getAsJsonArray();
        backwards.getAsJsonObject("behaviour").add("sleep_windows", windows);
        DataResult<SpeciesData> result = SpeciesData.CODEC.parse(JsonOps.INSTANCE, backwards);
        assertTrue(result.error().isPresent(), "a window that ends before it starts");
        String message = result.error().orElseThrow().message();
        assertTrue(message.contains(BACKWARDS_WINDOW_ERROR),
                "the error names the sleep window rule: " + message);
    }

    /** The bounds of the species sync (F2.1A), in UTF-8 bytes. */
    @Test
    void noShippedFileIsOverAByteBound() throws IOException {
        for (String name : SPECIES) {
            SpeciesData data = species(name);
            assertBytes(64, data.entityType().toString(), name + " entity_type");
            assertBytes(32, data.fossil().period(), name + " fossil.period");
            assertBytes(64, data.look().eggModel().orElseThrow().toString(),
                    name + " look.egg_model");
            for (SpeciesData.Variant variant : data.look().variants()) {
                assertBytes(32, variant.id(), name + " look.variants id");
            }
            assertFalse(data.look().palettes().isEmpty(), name + " has no palettes");
            for (Palette.Layer entry : data.look().palettes()) {
                assertBytes(32, entry.key().variant(), name + " look.palettes variant");
                assertBytes(64, entry.key().layer(), name + " look.palettes layer");
            }
        }
    }

    private static void assertBytes(int most, String text, String where) {
        int bytes = text.getBytes(StandardCharsets.UTF_8).length;
        assertTrue(bytes <= most, where + " has " + bytes + " bytes: " + text);
    }

    @Test
    void aPaletteEntryWithAVariantOf33BytesThatIsInNoVariantListTakesTheBuiltInFile()
            throws IOException {
        assertEquals(99, healthWithPaletteVariant("v".repeat(32)), DELTA, "32 bytes load");
        assertEquals(35, healthWithPaletteVariant("v".repeat(33)), DELTA, "33 bytes");
    }

    private static double healthWithPaletteVariant(String variant) throws IOException {
        JsonObject file = velociraptorOfAPack();
        JsonArray palettes = file.getAsJsonObject("look").getAsJsonArray("palettes");
        JsonObject entry = palettes.get(0).getAsJsonObject().deepCopy();
        entry.addProperty("variant", variant);
        palettes.add(entry);
        return loadedHealth(file, "look.palettes[" + (palettes.size() - 1) + "].variant");
    }

    /** The shipped Velociraptor file with a health of 99; the built-in one has 35. */
    private static JsonObject velociraptorOfAPack() throws IOException {
        JsonObject file = file("velociraptor");
        file.getAsJsonObject("stats").addProperty("max_health", 99);
        return file;
    }

    /**
     * The health of the record that loads for a Velociraptor file. When the file is broken, its one
     * line names {@code field}.
     */
    private static double loadedHealth(JsonObject file, String field) {
        List<String> errors = new ArrayList<>();
        SpeciesData loaded = loaded(file, errors);
        if (!errors.isEmpty()) {
            assertEquals(1, errors.size(), errors.toString());
            assertTrue(errors.getFirst().contains("field=" + field), errors.toString());
        }
        return loaded.stats().maxHealth();
    }

    /**
     * The record that loads for a Velociraptor file, with the error lines in {@code errors}. The
     * cow type stands for the Velociraptor, which the unit tests do not have.
     */
    private static SpeciesData loaded(JsonObject file, List<String> errors) {
        Identifier velociraptor = Constants.modLoc("velociraptor");
        SpeciesData loaded = SpeciesReloadListener.decodeAll(Map.of(velociraptor, file),
                SpeciesReloadListener::builtInFile,
                id -> id.equals(velociraptor) ? Optional.of(EntityTypes.COW) : Optional.empty(),
                errors::add).get(EntityTypes.COW);
        assertNotNull(loaded, errors.toString());
        return loaded;
    }

    /** One species' pinned values of the M0.B00 table. */
    private record WorkingStats(String species, double maxHealth, double energy,
                                int groupSizeMax) {
    }
}
