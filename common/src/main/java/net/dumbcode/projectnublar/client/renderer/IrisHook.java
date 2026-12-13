package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.Constants;
import org.jetbrains.annotations.Nullable;

/**
 * Iris's own hook for the recolour pipelines (lead decision, F1.5 Task 8c, "try Iris's own hook").
 * With a shader pack in use, Iris draws a mod's pipeline with a pack program only when the mod
 * hands it one through {@code IrisApi.assignPipeline(RenderPipeline, IrisProgram)} (and {@code
 * assignPipelineShadow} for the shadow pass); an unassigned pipeline draws with its own shader,
 * outside the pack's light and shadows. Iris is no dependency of any kind (lead rule), so this is
 * the one renderer class that uses reflection ({@code docs/java-best-practices.md}: reflection only
 * when it cannot be avoided, kept in one class, its result called through an interface: here a
 * {@link BooleanSupplier}). It looks up the API by name once, on the first frame that draws a
 * dinosaur, and hands Iris both recolour pipelines, once (Iris refuses a second hand-over of the
 * same pipeline). With a pack in use, {@link #mode()} is {@link RecolourMode#PACK_TINT}. Any failed
 * step logs one warning, and {@link #mode()} then answers {@link RecolourMode#VANILLA} whenever
 * Iris is loaded: a last resort only.
 *
 * <p>Iris counts as loaded when its main class or its API class is on the class path: a loader puts
 * a mod's classes there only when it loads the mod. The loader helper {@code
 * Services.PLATFORM.isModLoaded} would close a package cycle ({@code client.renderer} to {@code
 * platform}), which {@code ArchitectureTest} forbids. Either class counts, so a renamed API alone
 * still gives {@link RecolourMode#VANILLA}, not invisible layers.
 *
 * <p>The names are checked against Iris 1.11.4 for 26.2 (its class files): {@code
 * IrisApi.getInstance}, {@code isShaderPackInUse}, {@code assignPipeline(RenderPipeline,
 * IrisProgram)}, {@code assignPipelineShadow(RenderPipeline, IrisShadowProgram)}, the program
 * {@code ENTITIES} (Iris matches it to its entity cutout program for the cutout pipeline) and
 * {@code ENTITIES_TRANSLUCENT}, and the shadow program {@code SHADOW_ENTITIES}. The client GameTest
 * {@code DinosaurRecolourIrisClientGameTest} runs them with Iris and a pack when {@code
 * NUBLAR_IRIS_DIR} is set; Iris is not on the unit test class path.
 *
 * <p>Render thread only.
 */
public final class IrisHook {
    private static final String MAIN_CLASS = "net.irisshaders.iris.Iris";
    private static final String API_CLASS = "net.irisshaders.iris.api.v0.IrisApi";
    private static final String PROGRAM_CLASS = "net.irisshaders.iris.api.v0.IrisProgram";
    private static final String SHADOW_PROGRAM_CLASS =
            "net.irisshaders.iris.api.v0.IrisShadowProgram";

    /** The Iris programs that may draw the base pass, best first: an entity one, else textured. */
    static final List<String> CUTOUT_PROGRAMS = List.of("ENTITIES", "ENTITIES_CUTOUT", "TEXTURED");

    /** The Iris programs that may draw a colour layer, best first. */
    static final List<String> TRANSLUCENT_PROGRAMS =
            List.of("ENTITIES_TRANSLUCENT", "ENTITIES", "TEXTURED");

    /** The Iris shadow programs that may draw both pipelines in the shadow pass, best first. */
    static final List<String> SHADOW_PROGRAMS = List.of("SHADOW_ENTITIES", "SHADOW");

    private static final Object[] NO_ARGUMENTS = {};

    /** Null until the first frame; then the result of the one look-up. */
    private static @Nullable IrisHook hook;

    private final boolean irisLoaded;

    /** Iris's {@code isShaderPackInUse}, or null when Iris is not loaded or a step failed. */
    private @Nullable BooleanSupplier packInUse;

    private IrisHook(boolean irisLoaded, @Nullable BooleanSupplier packInUse) {
        this.irisLoaded = irisLoaded;
        this.packInUse = packInUse;
    }

    /**
     * Returns how the coloured layers draw this frame. The first call checks whether Iris is loaded
     * and, if it is, looks Iris up and hands it the recolour pipelines. No allocation after that
     * call.
     *
     * @return the mode
     */
    public static RecolourMode mode() {
        IrisHook current = hook;
        if (current == null) {
            current =
                    isPresent(MAIN_CLASS) || isPresent(API_CLASS)
                            ? lookUp()
                            : new IrisHook(false, null);
            hook = current;
        }
        return current.currentMode();
    }

    private RecolourMode currentMode() {
        BooleanSupplier check = packInUse;
        boolean packInUseNow = false;
        if (check != null) {
            try {
                packInUseNow = check.getAsBoolean();
            } catch (IllegalStateException e) {
                Constants.LOG.warn(
                        "Iris's isShaderPackInUse failed; dinosaur colours draw as "
                                + "before the recolour from now on",
                        e);
                packInUse = null;
            }
        }
        return RecolourMode.choose(irisLoaded, packInUse != null, packInUseNow);
    }

    /**
     * Returns whether the class is on the class path, without running its static set-up. A class
     * that is there but does not link counts as there: Iris is loaded, so the hook then fails and
     * gives {@link RecolourMode#VANILLA}.
     */
    private static boolean isPresent(String className) {
        try {
            Class.forName(className, false, IrisHook.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException _) {
            // The normal case without Iris: its class is not on the class path.
            return false;
        } catch (LinkageError e) {
            // The one fail-soft boundary of an optional mod's classes: a broken Iris class must
            // not crash the render thread, and the hook then falls back.
            Constants.LOG.warn("Iris's class {} is there but does not link", className, e);
            return true;
        }
    }

    /** Looks up Iris's API and hands it both pipelines; a hook with no check on any failure. */
    private static IrisHook lookUp() {
        try {
            Class<?> api = Class.forName(API_CLASS);
            Object instance = api.getMethod("getInstance").invoke(null);
            Method inUse = api.getMethod("isShaderPackInUse");
            Class<?> programs = Class.forName(PROGRAM_CLASS);
            Method assign = api.getMethod("assignPipeline", RenderPipeline.class, programs);
            assign.invoke(
                    instance,
                    RecolourRenderTypes.CUTOUT_PIPELINE,
                    program(programs, CUTOUT_PROGRAMS));
            assign.invoke(
                    instance,
                    RecolourRenderTypes.TRANSLUCENT_PIPELINE,
                    program(programs, TRANSLUCENT_PROGRAMS));
            Class<?> shadowPrograms = Class.forName(SHADOW_PROGRAM_CLASS);
            Method assignShadow =
                    api.getMethod("assignPipelineShadow", RenderPipeline.class, shadowPrograms);
            Object shadowProgram = program(shadowPrograms, SHADOW_PROGRAMS);
            assignShadow.invoke(instance, RecolourRenderTypes.CUTOUT_PIPELINE, shadowProgram);
            assignShadow.invoke(instance, RecolourRenderTypes.TRANSLUCENT_PIPELINE, shadowProgram);
            return new IrisHook(true, () -> invokeCheck(inUse, instance));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // The fail-soft boundary of the optional mod Iris: a renamed or broken Iris API (a
            // LinkageError included) must not crash the render thread; the colours then draw as
            // before the recolour.
            Constants.LOG.warn(
                    "Iris is loaded, but its pipeline hook failed; dinosaur colours "
                            + "draw as before the recolour",
                    e);
            return new IrisHook(true, null);
        }
    }

    private static boolean invokeCheck(Method inUse, Object instance) {
        try {
            return (Boolean) inUse.invoke(instance, NO_ARGUMENTS);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("IrisApi.isShaderPackInUse failed", e);
        }
    }

    /** Returns the first program of {@code wanted} that Iris has. */
    private static Object program(Class<?> programs, List<String> wanted) {
        Object[] constants = programs.getEnumConstants();
        if (constants == null) {
            throw new IllegalStateException(programs.getName() + " is not an enum");
        }
        String[] names = new String[constants.length];
        for (int i = 0; i < constants.length; i++) {
            names[i] = ((Enum<?>) constants[i]).name();
        }
        int index = firstWanted(names, wanted);
        if (index < 0) {
            throw new IllegalStateException("Iris has none of the programs " + wanted);
        }
        return constants[index];
    }

    /**
     * Returns the index in {@code names} of the first name of {@code wanted} that it holds, or -1.
     *
     * @param names the names of Iris's programs
     * @param wanted the wanted names, best first
     * @return the index, or -1 when none is there
     */
    static int firstWanted(String[] names, List<String> wanted) {
        for (String name : wanted) {
            for (int i = 0; i < names.length; i++) {
                if (names[i].equals(name)) {
                    return i;
                }
            }
        }
        return -1;
    }
}
