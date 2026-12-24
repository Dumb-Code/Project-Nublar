package net.dumbcode.projectnublar.clientgametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordingFile;
import org.jetbrains.annotations.Nullable;

/**
 * The objects that the drawing of dinosaurs makes and throws away in each frame, read from a
 * recording of the JDK's Flight Recorder. The recorder takes one sample for each allocation buffer
 * that a thread fills, half a megabyte or more, so an object of 16 bytes that each animal makes in
 * each frame shows up only when the animals are drawn some hundred thousand times. Something of a
 * random size must be allocated between two drawings: else the buffer ends at the same object each
 * time, and the others never show.
 *
 * <p>A sample belongs to the method of the mod that is nearest to the allocation. What GeckoLib
 * makes inside its own methods is left out (D343).
 *
 * @param samples all allocation samples of the recording
 * @param drawing those with the dinosaur renderer among their callers
 * @param faults the forbidden objects of the render path, with the number of samples of each
 * @param allowed the objects that {@link #ALLOWED} names, with the number of samples of each
 * @param elsewhere forbidden objects that the render path makes through the mod's other packages
 * @param poseList how often the list in the pose stack of the game grew: once in a frame it must,
 *     for the game makes a new stack for all animals of a frame
 */
record RenderGarbage(
        int samples,
        int drawing,
        Map<String, Integer> faults,
        Map<String, Integer> allowed,
        Map<String, Integer> elsewhere,
        int poseList) {
    private static final String POSE_STACK = "com.mojang.blaze3d.vertex.PoseStack";
    private static final String SAMPLE = "jdk.ObjectAllocationSample";
    private static final String MOD = "net.dumbcode.projectnublar.";
    private static final String TESTS = MOD + "clientgametest.";
    private static final String RENDERER = MOD + "client.renderer.DinosaurRenderer";

    /** The renderer with the bake, the masks and the detail rules, and the models. */
    private static final List<String> RENDER_PATH =
            List.of(MOD + "client.renderer.", MOD + "client.model.");

    /** The animal: its methods count when the render path called them. */
    private static final String ANIMAL = MOD + "entity.dinosaur.";

    /** Each object that may be made per animal and frame, and why. */
    private static final Map<String, String> ALLOWED =
            Map.of(
                    "AABB in " + ANIMAL + "CullingMemory.around",
                    "the one box that vanilla's getBoundingBoxForCulling must return");

    private static final Set<String> BOXES =
            Set.of(
                    "java.lang.Boolean",
                    "java.lang.Byte",
                    "java.lang.Character",
                    "java.lang.Short",
                    "java.lang.Integer",
                    "java.lang.Long",
                    "java.lang.Float",
                    "java.lang.Double");

    /** Makes a recording of the allocation samples alone, each that the machine can give. */
    static Recording newRecording() {
        Recording recording = new Recording();
        recording.setName("nublar-render-garbage");
        recording.enable(SAMPLE).with("throttle", "off").withStackTrace();
        return recording;
    }

    /** Reads a finished recording. */
    static RenderGarbage of(Path file) {
        int samples = 0;
        int drawing = 0;
        int poseList = 0;
        Map<String, Integer> faults = new TreeMap<>();
        Map<String, Integer> allowed = new TreeMap<>();
        Map<String, Integer> elsewhere = new TreeMap<>();
        try (RecordingFile recording = new RecordingFile(file)) {
            while (recording.hasMoreEvents()) {
                RecordedEvent event = recording.readEvent();
                if (!event.getEventType().getName().equals(SAMPLE)
                        || event.getStackTrace() == null) {
                    continue;
                }
                samples++;
                List<RecordedFrame> stack = event.getStackTrace().getFrames();
                drawing += stack.stream().anyMatch(frame -> isIn(frame, RENDERER)) ? 1 : 0;
                String kind = kindOf(event.getClass("objectClass").getName());
                RecordedFrame owner = kind == null ? null : ownerOf(stack);
                if (owner == null) {
                    continue;
                }
                if (stack.subList(0, stack.indexOf(owner)).stream()
                        .anyMatch(frame -> isIn(frame, POSE_STACK))) {
                    poseList++;
                    continue;
                }
                String what = kind + " in " + nameOf(owner);
                if (ALLOWED.containsKey(what)) {
                    allowed.merge(what, 1, Integer::sum);
                } else if (isRenderPath(owner) || isIn(owner, ANIMAL)) {
                    faults.merge(what, 1, Integer::sum);
                } else {
                    elsewhere.merge(what, 1, Integer::sum);
                }
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
        return new RenderGarbage(samples, drawing, faults, allowed, elsewhere, poseList);
    }

    /** The kind of a forbidden object, or null for one that a frame may make. */
    private static @Nullable String kindOf(String type) {
        String simple = type.substring(type.lastIndexOf('.') + 1);
        if (type.startsWith("[") || type.endsWith("[]")) {
            return "array " + type;
        }
        if (BOXES.contains(type)) {
            return "boxed " + simple;
        }
        if (type.startsWith("java.util.stream.")) {
            return "Stream";
        }
        if (type.startsWith("java.util.Optional")) {
            return simple;
        }
        if (type.contains("$$Lambda")) {
            return "lambda";
        }
        boolean isShape =
                type.equals("net.minecraft.world.phys.AABB")
                        || type.equals("net.minecraft.world.entity.EntityDimensions");
        return isShape ? simple : null;
    }

    /**
     * Returns the method of the mod that is nearest to the allocation, when the render path is
     * among its callers or is that method itself. Null for an object of GeckoLib or of a test.
     */
    private static @Nullable RecordedFrame ownerOf(List<RecordedFrame> stack) {
        for (int i = 0; i < stack.size(); i++) {
            RecordedFrame frame = stack.get(i);
            if (isGeckoLib(frame) || isIn(frame, TESTS)) {
                return null;
            }
            if (isIn(frame, MOD)) {
                boolean isDrawn =
                        stack.subList(i, stack.size()).stream()
                                .anyMatch(RenderGarbage::isRenderPath);
                return isDrawn ? frame : null;
            }
        }
        return null;
    }

    /** GeckoLib also puts methods with its name into the render states of the game. */
    private static boolean isGeckoLib(RecordedFrame frame) {
        return isIn(frame, "com.geckolib.")
                || frame.getMethod().getName().toLowerCase(Locale.ROOT).contains("geckolib");
    }

    private static boolean isRenderPath(RecordedFrame frame) {
        return RENDER_PATH.stream().anyMatch(path -> isIn(frame, path));
    }

    private static boolean isIn(RecordedFrame frame, String start) {
        return frame.getMethod().getType().getName().startsWith(start);
    }

    private static String nameOf(RecordedFrame frame) {
        return frame.getMethod().getType().getName() + "." + frame.getMethod().getName();
    }

    /** Returns the objects that may be made, each with its reason. */
    static Map<String, String> reasons() {
        return ALLOWED;
    }
}
