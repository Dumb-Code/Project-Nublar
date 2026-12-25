package net.dumbcode.projectnublar.client;

import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Every dinosaur animation file loads in GeckoLib 5 with all of its clips, and has no runaway rotation key.
 * GeckoLib 5 drops the whole file when one key has the wrong shape (the Triceratops {@code relative_to} object), and
 * drops a clip when one Molang value does not parse (the Brachiosaurus {@code getup}). In game this is silent apart
 * from a log line: the animal stands in its base pose or skips the clip. A rotation key of millions of degrees (an
 * exported {@code e-7} that lost its minus sign) loads, but turns the bone to a random angle every frame. The test
 * runs GeckoLib's own JSON loader, so it fails where the game would drop something.
 */
class DinosaurAnimationFilesTest {

    private static final String FOLDER = "/assets/projectnublar/geckolib/animations/entity";
    private static final String MODEL_FOLDER = "/assets/projectnublar/geckolib/models/entity/";
    /** Two full turns. A larger rotation key is an export defect, not an intended spin. */
    private static final double MAX_ROTATION_DEGREES = 720;
    private static final String MALE_SUFFIX = "_male.animation.json";
    private static final String SUFFIX = ".animation.json";
    private static final double SAME_HEIGHT = 1.0E-6;
    private static final Set<String> IDLE_CLIPS = IntStream.range(0, AnimationChoice.IDLE.size())
            .mapToObj(AnimationChoice.IDLE::name).collect(Collectors.toUnmodifiableSet());

    @Test
    void everyClipLoadsInGeckoLib5() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : animationFiles()) {
            JsonObject json = read(file);
            String name = file.getFileName().toString();
            BakedAnimations baked;
            try {
                baked = new GeckoLibGsonLoader().bakeGeckoLibAnimationsFile(
                        Identifier.fromNamespaceAndPath("projectnublar", "entity/" + name), json,
                        MathParser.createWithDeduplication());
            } catch (RuntimeException e) {
                // GeckoLib wraps a file it cannot read in a RuntimeException (its CompoundException).
                problems.add(name + ": the whole file is dropped: " + e);
                continue;
            }
            for (String clip : json.getAsJsonObject("animations").keySet()) {
                if (baked.getAnimation(clip) == null) {
                    problems.add(name + ": clip '" + clip + "' is dropped (see the GeckoLib error above)");
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    /**
     * A male animation file ({@code <species>_male}) has the clips of its species file, with the same lengths: a male
     * and a female take the same time to eat, rest or die. The clips of a standing animal may differ, because the
     * client times each one from the file of the model that it draws.
     */
    @Test
    void maleFilesHaveTheSpeciesClipsAndLengths() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : animationFiles()) {
            String name = file.getFileName().toString();
            if (!name.endsWith(MALE_SUFFIX)) {
                continue;
            }
            Path speciesFile = file.resolveSibling(name.replace(MALE_SUFFIX, ".animation.json"));
            JsonObject male = read(file).getAsJsonObject("animations");
            JsonObject species = read(speciesFile).getAsJsonObject("animations");
            if (!male.keySet().equals(species.keySet())) {
                problems.add(name + ": clips differ from " + speciesFile.getFileName());
                continue;
            }
            for (String clip : species.keySet()) {
                if (IDLE_CLIPS.contains(clip)) {
                    continue;
                }
                JsonElement maleLength = male.getAsJsonObject(clip).get("animation_length");
                JsonElement speciesLength = species.getAsJsonObject(clip).get("animation_length");
                if (!Objects.equals(maleLength, speciesLength)) {
                    problems.add(name + " " + clip + ": length " + maleLength + ", species file " + speciesLength);
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    @Test
    void noRotationKeyIsOverTwoTurns() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : animationFiles()) {
            JsonObject clips = read(file).getAsJsonObject("animations");
            for (Map.Entry<String, JsonElement> clip : clips.entrySet()) {
                JsonObject bones = clip.getValue().getAsJsonObject().getAsJsonObject("bones");
                if (bones == null) {
                    continue;
                }
                for (Map.Entry<String, JsonElement> bone : bones.entrySet()) {
                    JsonElement rotation = bone.getValue().getAsJsonObject().get("rotation");
                    String where = file.getFileName() + " " + clip.getKey() + " " + bone.getKey() + " rotation";
                    if (rotation != null) {
                        findLargeNumbers(rotation, where, problems);
                    }
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    /**
     * The game puts a swimmer at its waterline. A swim clip that holds the whole model lower or higher all the time
     * puts it there a second time: the Dilophosaurus swam 2.1 blocks under water.
     */
    @Test
    void noSwimClipHoldsTheWholeModelAtAnotherHeight() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : animationFiles()) {
            double height = heldHeight(read(file), "swim", rootBone(file));
            if (Math.abs(height) > SAME_HEIGHT) {
                problems.add(file.getFileName() + ": the model is always at least " + height + " units off");
            }
        }
        assertEquals(List.of(), problems);
    }

    /**
     * Both genders stand and lie at the same height in every clip: the male Tyrannosaurus rested 1.5 blocks in the
     * ground, because its {@code restidle} put the model lower a second time.
     */
    @Test
    void maleClipsHoldTheWholeModelAtTheHeightOfTheSpeciesClips() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : animationFiles()) {
            String name = file.getFileName().toString();
            if (!name.endsWith(MALE_SUFFIX)) {
                continue;
            }
            Path speciesFile = file.resolveSibling(name.replace(MALE_SUFFIX, SUFFIX));
            JsonObject male = read(file);
            JsonObject species = read(speciesFile);
            for (String clip : male.getAsJsonObject("animations").keySet()) {
                double height = heldHeight(male, clip, rootBone(file));
                double speciesHeight = heldHeight(species, clip, rootBone(speciesFile));
                if (Math.abs(height - speciesHeight) > SAME_HEIGHT) {
                    problems.add(name + " " + clip + ": height " + height + ", species file " + speciesHeight);
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    /** The bone of the model of an animation file that has no parent and so moves the whole model. */
    private static String rootBone(Path animationFile) throws IOException {
        String model = animationFile.getFileName().toString().replace(SUFFIX, ".geo.json");
        URL url = DinosaurAnimationFilesTest.class.getResource(MODEL_FOLDER + model);
        assertNotNull(url, model + " is not on the test class path");
        JsonObject geometry;
        try {
            geometry = read(Path.of(url.toURI())).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        List<String> roots = new ArrayList<>();
        for (JsonElement bone : geometry.getAsJsonArray("bones")) {
            if (!bone.getAsJsonObject().has("parent")) {
                roots.add(bone.getAsJsonObject().get("name").getAsString());
            }
        }
        assertEquals(1, roots.size(), model + " has the root bones " + roots);
        return roots.getFirst();
    }

    /**
     * The height that a bone keeps in every key of a clip: the smallest one when all are on the same side of 0, else 0.
     * A height that Molang works out is not constant and counts as 0.
     */
    private static double heldHeight(JsonObject file, String clip, String bone) {
        JsonObject animation = file.getAsJsonObject("animations").getAsJsonObject(clip);
        JsonObject bones = animation == null ? null : animation.getAsJsonObject("bones");
        if (bones == null || !bones.has(bone) || !bones.getAsJsonObject(bone).has("position")) {
            return 0;
        }
        List<Double> heights = new ArrayList<>();
        findHeights(bones.getAsJsonObject(bone).get("position"), heights);
        double lowest = heights.stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double highest = heights.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        return lowest > 0 ? lowest : Math.min(highest, 0);
    }

    /** Adds the height of every vector under {@code element} (any key shape: vector, time map, pre and post). */
    private static void findHeights(JsonElement element, List<Double> heights) {
        if (element.isJsonArray()) {
            JsonElement height = element.getAsJsonArray().get(1);
            heights.add(height.getAsJsonPrimitive().isNumber() ? height.getAsDouble() : 0);
        } else if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> child : element.getAsJsonObject().entrySet()) {
                findHeights(child.getValue(), heights);
            }
        } else {
            // One number or one Molang text for all three axes.
            heights.add(element.getAsJsonPrimitive().isNumber() ? element.getAsDouble() : 0);
        }
    }

    /** Adds every number under {@code element} (any key shape: vector, time map, pre and post) over the limit. */
    private static void findLargeNumbers(JsonElement element, String where, List<String> problems) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> findLargeNumbers(child, where, problems));
        } else if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> child : element.getAsJsonObject().entrySet()) {
                findLargeNumbers(child.getValue(), where + " " + child.getKey(), problems);
            }
        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()
                && Math.abs(element.getAsDouble()) > MAX_ROTATION_DEGREES) {
            problems.add(where + ": " + element.getAsString());
        }
    }

    private static List<Path> animationFiles() throws IOException {
        URL folder = DinosaurAnimationFilesTest.class.getResource(FOLDER);
        assertNotNull(folder, FOLDER + " is not on the test class path");
        List<Path> files;
        try (Stream<Path> list = Files.list(Path.of(folder.toURI()))) {
            files = list.filter(path -> path.toString().endsWith(".animation.json")).sorted().toList();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        assertFalse(files.isEmpty(), "no animation file in " + FOLDER);
        return files;
    }

    /** Reads the file the way GeckoLib's loader does ({@code GsonHelper.parse}). */
    private static JsonObject read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }
}
