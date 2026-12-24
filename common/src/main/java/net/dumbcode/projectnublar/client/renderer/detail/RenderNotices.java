package net.dumbcode.projectnublar.client.renderer.detail;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

/**
 * Log lines about drawing, each written once. A broken file is met in every frame by every animal
 * that uses it, and one line is enough until the next resource reload.
 *
 * <p>Thread-safe: layer files are read off the render thread.
 */
public final class RenderNotices {
    private static final Logger LOG = LoggerFactory.getLogger("Project Nublar");

    /** The assets that the log names already, by reason. It has a set for every reason. */
    private static final Map<Reason, Set<String>> reported = new EnumMap<>(Reason.class);

    static {
        for (Reason reason : Reason.values()) {
            reported.put(reason, ConcurrentHashMap.newKeySet());
        }
    }

    private RenderNotices() {
        throw new AssertionError();
    }

    /**
     * Logs a notice, once per reason and asset until the next {@link #clear}.
     *
     * @param reason what is wrong
     * @param asset the file, bone, clip or other thing that it is wrong with. In a render path,
     *     pass a text that exists already: a repeated notice then makes no garbage
     */
    public static void once(Reason reason, String asset) {
        if (reported.get(reason).add(asset)) {
            LOG.atLevel(reason.level).log("{}: {}", reason.text, asset);
        }
    }

    /** Forgets every notice, so each can log again. Call it at a resource reload. */
    public static void clear() {
        reported.values().forEach(Set::clear);
    }

    /** What a notice is about. */
    public enum Reason {
        /** A model lacks a bone that the mod asks for. */
        MISSING_BONE("Missing bone"),
        /** An animation file lacks a clip that the mod asks for. */
        MISSING_CLIP("Missing clip"),
        /** A clip has a sound, particle or custom keyframe event that the mod does not know. */
        BAD_KEYFRAME_NAME("Unknown keyframe event name"),
        /** A mask file cannot be used. */
        BAD_MASK("Bad mask"),
        /** A layer file has another size than the base of its skin. */
        LAYER_SIZE("Skin layer of another size than its base"),
        /** A culling box is broken, so the animal uses another one. */
        CULLING_FALLBACK("Broken culling box, another box is used"),
        /** The skin cache cannot grow more for animals that need a skin of their own. */
        BAKE_CEILING("The skin cache is at its ceiling"),
        /** The places for skins with no colours are taken. */
        UNCOLOURED_SLOTS("All places for skins with no colours are taken"),
        /** A skin set of a species cannot be used. An error: its animals wear another set. */
        BROKEN_SKIN_SET("Broken skin set", Level.ERROR),
        /** A species has no pigment table. */
        MISSING_PIGMENT_TABLE("Missing pigment table"),
        /** A skin set has no file of a layer for the model that the animal draws. */
        MISSING_LAYER("Missing skin layer for the drawn model");

        private final String text;
        private final Level level;

        Reason(String text) {
            this(text, Level.WARN);
        }

        Reason(String text, Level level) {
            this.text = text;
            this.level = level;
        }
    }
}
