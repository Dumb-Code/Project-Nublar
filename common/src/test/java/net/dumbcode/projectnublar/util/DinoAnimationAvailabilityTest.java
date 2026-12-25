package net.dumbcode.projectnublar.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.geckolib.animation.object.LoopType;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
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

    /** Before the first resource load nothing is missing, and nothing is logged. */
    @Test
    void withNoLoadedFileEachCandidateCounts() {
        List<String> lines =
                linesOf(() ->
                        assertAvailable(new int[] {0, 1}, MODEL, AnimationChoice.EAT, Map.of()));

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
        return Animation.create(
                name, 1, LoopType.LOOP, new BoneAnimation[0], Animation.KeyframeMarkers.EMPTY);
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
