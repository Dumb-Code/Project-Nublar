package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import org.junit.jupiter.api.Test;

/**
 * The gait numbers of the species files against the real clip files of the nine models: a clip that
 * is made for a speed walks its way per cycle in its own length. Otherwise the feet slide at the
 * pace that shows this clip alone.
 */
class GaitNumbersTest {
    static final List<String> SPECIES =
            List.of(
                    "tyrannosaurus_rex",
                    "triceratops",
                    "brachiosaurus",
                    "gallimimus",
                    "velociraptor",
                    "dilophosaurus");

    private static final double TICKS_PER_SECOND = 20;

    /** The part by which a speed may differ from the way of its clip over its length. */
    private static final double TOLERANCE = 0.02;

    private static final double SIZE_TOLERANCE = 1e-6;

    @Test
    void eachClipSpeedIsTheWayOfACycleOverTheLengthOfTheClip() {
        Map<String, SpeciesGait> gaits = gaitsByModel();
        assertEquals(9, gaits.size(), "the models: " + gaits.keySet());

        gaits.forEach((model, gait) -> {
            assertSpeed(model, AnimationChoice.WALK, gait.walkCycleBlocks(), gait.walkClipSpeed());
            assertSpeed(model, AnimationChoice.RUN, gait.runCycleBlocks(), gait.runClipSpeed());
        });
    }

    @Test
    void eachModelOfItsOwnHasItsEntry() {
        Map<String, Set<String>> own =
                Map.of(
                        "tyrannosaurus_rex", Set.of("tyrannosaurus_rex_male"),
                        "brachiosaurus", Set.of("brachiosaurus_sorna"),
                        "velociraptor", Set.of("velociraptor_sorna"));
        for (String name : SPECIES) {
            SpeciesData species = species(name);
            Set<String> models = species.movement().options().gaitByModel().keySet();
            assertEquals(own.getOrDefault(name, Set.of()), models, name);
            for (SpeciesData.Variant set : species.look().variants()) {
                set.model()
                        .ifPresent(model ->
                                assertTrue(
                                        models.contains(model.files().getPath()),
                                        "no gait for " + model.files()));
            }
        }
    }

    /** Half as large as an adult Triceratops, whose model has a scale of 1.32, and then adult. */
    @Test
    void aYoungAnimalHasTheNumbersOfItsSizeAndNewOnesWhenItGrows() {
        TestBootstrap.ensure();
        SpeciesGait gait = gaitsByModel().get("triceratops");
        BareDinosaur animal = BareDinosaur.make();
        animal.model = Constants.modLoc("triceratops");
        animal.species = "triceratops";
        animal.skins = SkinSets.of(species("triceratops")).getFirst();
        animal.adultScale = 1.32F;
        animal.scale = 0.66F;
        GaitNumbers source = new GaitNumbers();

        GaitMix.Numbers young = source.of(animal);

        assertEquals(gait.walkClipSpeed() / 2, young.walkClipSpeed(), SIZE_TOLERANCE);
        assertEquals(gait.runClipSpeed() / 2, young.runClipSpeed(), SIZE_TOLERANCE);
        assertEquals(gait.walkCycleBlocks() / 2, young.walkCycle(), SIZE_TOLERANCE);
        assertEquals(gait.runCycleBlocks() / 2, young.runCycle(), SIZE_TOLERANCE);
        assertEquals(WalkLegs.of("triceratops").startPhase(), young.startPhase());
        assertSame(young, source.of(animal), "a new one with no growth");

        animal.scale = 1.32F;
        GaitMix.Numbers adult = source.of(animal);

        assertEquals(gait.walkClipSpeed(), adult.walkClipSpeed(), SIZE_TOLERANCE);
        assertEquals(gait.runCycleBlocks(), adult.runCycle(), SIZE_TOLERANCE);
        assertEquals(young.walkTicks(), adult.walkTicks(), "its clips keep their length");
    }

    private static void assertSpeed(
            String model, AnimationChoice choice, double cycleBlocks, double clipSpeed) {
        double ticks = exactTicks(model, choice);
        assertEquals(
                cycleBlocks * TICKS_PER_SECOND / ticks,
                clipSpeed,
                TOLERANCE * clipSpeed,
                model + ", " + choice);
    }

    /** The length of the first clip of {@code choice} that the file of the model has. */
    private static double exactTicks(String model, AnimationChoice choice) {
        for (int candidate = 0; candidate < choice.size(); candidate++) {
            double seconds =
                    DinoAnimationLengths.clipSeconds(
                            Constants.modLoc(model), choice.name(candidate));
            if (!Double.isNaN(seconds)) {
                return seconds * TICKS_PER_SECOND;
            }
        }
        throw new AssertionError(model + " has no clip for " + choice);
    }

    /** The gait of each model: that of the species for its own model, then those by model. */
    static Map<String, SpeciesGait> gaitsByModel() {
        Map<String, SpeciesGait> gaits = new HashMap<>();
        for (String name : SPECIES) {
            SpeciesData.Movement movement = species(name).movement();
            gaits.put(name, movement.gait().orElseThrow());
            gaits.putAll(movement.options().gaitByModel());
        }
        return gaits;
    }

    /** The shipped file of a species. */
    static SpeciesData species(String name) {
        String path = "/data/projectnublar/species/" + name + ".json";
        try (var stream = GaitNumbersTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the test class path");
            Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return SpeciesData.CODEC
                    .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .getOrThrow();
        } catch (IOException e) {
            throw new UncheckedIOException(path, e);
        }
    }
}
