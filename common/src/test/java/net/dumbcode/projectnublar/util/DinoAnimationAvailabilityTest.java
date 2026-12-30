package net.dumbcode.projectnublar.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.geckolib.animation.object.LoopType;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** An animal is only asked to play a clip that the file of its model has. */
class DinoAnimationAvailabilityTest {
    private static final Identifier MODEL = Constants.modLoc("clip_test_model");
    private static final Identifier FILE = Constants.modLoc("entity/clip_test_model");
    private static final Identifier OTHER = Constants.modLoc("clip_test_other");
    private static final Identifier OTHER_FILE = Constants.modLoc("entity/clip_test_other");

    @BeforeEach
    @AfterEach
    void forgetTheNotices() {
        RenderNotices.clear();
    }

    /**
     * This model has the second eat clip and no roar. One line in the log names the choice and the
     * file, however often the animal is drawn. After a resource reload it comes one time more.
     */
    @Test
    void aClipThatTheModelFileLacksIsNeverAskedForAndLogsOnce() {
        Map<Identifier, BakedAnimations> loaded =
                Map.of(FILE, clips("move.walk", "eat2"), OTHER_FILE, clips("roar"));

        List<String> lines =
                linesOf(() -> {
                    for (int frame = 0; frame < 100; frame++) {
                        assertAvailable(new int[] {1}, MODEL, AnimationChoice.EAT, loaded);
                        assertAvailable(new int[] {}, MODEL, AnimationChoice.ROAR, loaded);
                        // The file of the model answers, not one of the species or of another.
                        assertAvailable(new int[] {0}, OTHER, AnimationChoice.ROAR, loaded);
                    }
                });
        assertEquals(List.of("Missing clip: ROAR in projectnublar:entity/clip_test_model"), lines);

        Map<Identifier, BakedAnimations> reloaded = Map.of(FILE, clips("eat1", "eat2"));
        List<String> after =
                linesOf(() -> {
                    RenderNotices.clear();
                    for (int frame = 0; frame < 100; frame++) {
                        assertAvailable(new int[] {0, 1}, MODEL, AnimationChoice.EAT, reloaded);
                        assertAvailable(new int[] {}, MODEL, AnimationChoice.ROAR, reloaded);
                    }
                });
        assertEquals(List.of("Missing clip: ROAR in projectnublar:entity/clip_test_model"), after);
    }

    /** The walk from its end is one object for all animals of a model until a resource reload. */
    @Test
    void theBackStepIsMadeOncePerLoadedFile() {
        Map<Identifier, BakedAnimations> loaded =
                Map.of(FILE, clips("move.walk"), OTHER_FILE, clips("run"));

        Animation back = backStep(MODEL, loaded);
        assertNotNull(back);
        assertEquals("move.walk.back", back.name());
        assertSame(back, backStep(MODEL, loaded));
        assertNull(backStep(OTHER, loaded), "a file with no walk");
        assertNull(DinoAnimationAvailability.madeClip(MODEL, "move.walk", loaded::get));

        Animation next = backStep(MODEL, Map.of(FILE, clips("move.walk")));
        assertNotNull(next);
        assertNotSame(back, next, "after a resource reload");
    }

    private static @Nullable Animation backStep(
            Identifier model, Map<Identifier, BakedAnimations> loaded) {
        return DinoAnimationAvailability.madeClip(model, "move.walk.back", loaded::get);
    }

    /** Before the first resource load nothing is missing, and nothing is logged. */
    @Test
    void withNoLoadedFileEachCandidateCounts() {
        List<String> lines =
                linesOf(() ->
                        assertAvailable(new int[] {0, 1, 2}, MODEL, AnimationChoice.EAT, Map.of()));

        assertEquals(List.of(), lines);
    }

    private static void assertAvailable(
            int[] expected,
            Identifier model,
            AnimationChoice choice,
            Map<Identifier, BakedAnimations> loaded) {
        Function<Identifier, BakedAnimations> files = loaded::get;
        assertArrayEquals(
                expected, DinoAnimationAvailability.available(model, choice, files), choice.name());
    }

    /** A loaded animation file with these clips. */
    private static BakedAnimations clips(String... names) {
        Map<String, Animation> animations =
                Stream.of(names)
                        .collect(
                                Collectors.toMap(
                                        Function.identity(), DinoAnimationAvailabilityTest::clip));
        return new BakedAnimations(animations);
    }

    private static Animation clip(String name) {
        BoneAnimation bone =
                new BoneAnimation(
                        "hips", KeyframeStack.EMPTY, KeyframeStack.EMPTY, KeyframeStack.EMPTY);
        return Animation.create(
                name,
                1,
                LoopType.LOOP,
                new BoneAnimation[] {bone},
                Animation.KeyframeMarkers.EMPTY);
    }

    /** They have a name and no bone: with them a resting Triceratops stood up. */
    @Test
    void theThreeEmptyClipsOfTheTriceratopsAreMissing() throws IOException {
        BakedAnimations file = load("triceratops");
        for (String name : List.of("misc.idle", "restidle", "getup")) {
            assertNotNull(file.getAnimation(name), "the control: the file names " + name);
        }

        assertEquals(List.of(), namesIn(file, AnimationChoice.REST));
        assertEquals(List.of(), namesIn(file, AnimationChoice.GET_UP));
        assertEquals(List.of("rest"), namesIn(file, AnimationChoice.SIT));
        assertEquals(
                List.of("sniffair", "sniffground", "lookleft", "lookright", "headshake"),
                namesIn(file, AnimationChoice.IDLE));
    }

    /** Formulas with no length move the bones too. */
    @Test
    void theThreeFormulaClipsOfTheGallimimusArePresent() throws IOException {
        BakedAnimations file = load("gallimimus");

        assertEquals(List.of("rest"), namesIn(file, AnimationChoice.SIT));
        assertEquals(List.of("restidle"), namesIn(file, AnimationChoice.REST));
        assertEquals("misc.idle", namesIn(file, AnimationChoice.IDLE).getFirst());
    }

    @Test
    void theDilophosaurusHasNoClipForTheRest() throws IOException {
        BakedAnimations file = load("dilophosaurus");

        assertEquals(List.of("rest"), namesIn(file, AnimationChoice.SIT));
        assertEquals(List.of(), namesIn(file, AnimationChoice.REST));
        assertEquals("misc.idle", namesIn(file, AnimationChoice.IDLE).getFirst());
        assertNotNull(file.getAnimation("sleep"));
    }

    private static List<String> namesIn(BakedAnimations file, AnimationChoice choice) {
        return Arrays.stream(DinoAnimationAvailability.inFile(file, choice))
                .mapToObj(choice::name)
                .toList();
    }

    /** Loads the animation file of a model of the mod, as GeckoLib does. */
    private static BakedAnimations load(String model) throws IOException {
        String path =
                "/assets/projectnublar/geckolib/animations/entity/" + model + ".animation.json";
        InputStream stream = DinoAnimationAvailabilityTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return new GeckoLibGsonLoader()
                    .bakeGeckoLibAnimationsFile(
                            Constants.modLoc("entity/" + model),
                            GsonHelper.parse(reader),
                            MathParser.createWithDeduplication());
        }
    }

    private static List<String> linesOf(Runnable task) {
        StringWriter output = new StringWriter();
        WriterAppender appender =
                WriterAppender.newBuilder().setName("clip-test").setTarget(output).build();
        Logger logger = (Logger) LogManager.getLogger("Project Nublar");
        appender.start();
        logger.addAppender(appender);
        try {
            task.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString().lines().toList();
    }
}
