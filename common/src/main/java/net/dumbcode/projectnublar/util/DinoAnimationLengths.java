package net.dumbcode.projectnublar.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Animation lengths for the server's timed animations (fix P10): one-shots (call, sentry, startled) and the
 * flinch state, a death and a get-up. The client takes the lengths of its idles and leg cycles from the file that it
 * has loaded ({@code ModelClips}), and from here while there is none.
 * <p>
 * Common code only, no GeckoLib and no client class: the server must not touch the client's resource cache
 * ({@code GeckoLibResources} belongs to the client's resource reload). It reads the animation file of the model that
 * the animal draws ({@code Dinosaur.drawnModel}) from the mod's own classpath, once per model, and keeps each
 * animation's {@code animation_length} in seconds. The file is
 * {@code assets/<namespace>/geckolib/animations/entity/<path>.animation.json}, the rule
 * {@code DinoAnimationAvailability} uses. A resource pack that replaces the file on a client is not seen.
 * When the file cannot be read, every answer is {@link AnimationChoice#LENGTH_UNKNOWN} and callers use their
 * fallback lengths.
 * <p>
 * Thread-safe (a lock); called rarely: when a one-shot or a get-up starts, when a flinch or a death
 * is counted, and when an operator asks for a clip by its name.
 */
public final class DinoAnimationLengths {
    /** Model to (animation name to seconds, NaN without a length); an empty map when the file is unreadable. */
    private static final Map<Identifier, Map<String, Double>> SECONDS = new HashMap<>();

    private DinoAnimationLengths() {}

    /**
     * The length in ticks of the first candidate of {@code choice} the file of {@code model} has
     * ({@link AnimationChoice#lengthTicks}), {@link AnimationChoice#LENGTH_NOT_DEFINED} when it has none, or
     * {@link AnimationChoice#LENGTH_UNKNOWN} when the file cannot be read.
     */
    public static int lengthTicks(Identifier model, AnimationChoice choice) {
        Map<String, Double> seconds = secondsOf(model);
        return seconds.isEmpty() ? AnimationChoice.LENGTH_UNKNOWN : choice.lengthTicks(seconds);
    }

    /**
     * The length in ticks of one candidate of {@code choice} ({@link AnimationChoice#lengthTicks(Map, int)}), or
     * {@link AnimationChoice#LENGTH_UNKNOWN} when the file cannot be read.
     */
    public static int lengthTicks(Identifier model, AnimationChoice choice, int candidate) {
        Map<String, Double> seconds = secondsOf(model);
        return seconds.isEmpty() ? AnimationChoice.LENGTH_UNKNOWN : choice.lengthTicks(seconds, candidate);
    }

    /**
     * Returns the names of all clips in the file of {@code model}, also of those that no
     * {@link AnimationChoice} has.
     *
     * @return an unmodifiable view, in no order; empty when the file cannot be read
     */
    public static Set<String> clipNames(Identifier model) {
        return Collections.unmodifiableSet(secondsOf(model).keySet());
    }

    /**
     * Returns the length of one clip of the file of {@code model}, in seconds.
     *
     * @return NaN for a clip with no {@code animation_length}, and when the file has no clip of
     *     this name
     */
    public static double clipSeconds(Identifier model, String clip) {
        return secondsOf(model).getOrDefault(clip, Double.NaN);
    }

    private static Map<String, Double> secondsOf(Identifier model) {
        synchronized (SECONDS) {
            return SECONDS.computeIfAbsent(model, DinoAnimationLengths::read);
        }
    }

    private static Map<String, Double> read(Identifier model) {
        String path = "/assets/" + model.getNamespace() + "/geckolib/animations/entity/" + model.getPath()
                + ".animation.json";
        Map<String, Double> seconds = new HashMap<>();
        try (InputStream stream = DinoAnimationLengths.class.getResourceAsStream(path)) {
            if (stream == null) {
                Constants.LOG.warn("No animation file {} on the classpath; {} uses fallback animation lengths",
                        path, model);
                return seconds;
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject animations = GsonHelper.parse(reader).getAsJsonObject("animations");
                for (Map.Entry<String, JsonElement> entry : animations.entrySet()) {
                    JsonElement length = entry.getValue().getAsJsonObject().get("animation_length");
                    seconds.put(entry.getKey(), length != null && length.isJsonPrimitive() ? length.getAsDouble() : Double.NaN);
                }
            }
        } catch (Exception e) {
            Constants.LOG.warn("Could not read animation lengths from {}; {} uses fallback animation lengths",
                    path, model, e);
            seconds.clear();
        }
        return seconds;
    }
}
