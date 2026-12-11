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
 * With a shader pack in use, Iris draws only the pipelines it knows; a mod hands it one through
 * {@code IrisApi.assignPipeline(RenderPipeline, IrisProgram)}. Iris is no dependency of any kind
 * (lead rule), so this is the one renderer class that uses reflection ({@code
 * docs/java-best-practices.md}: reflection only when it cannot be avoided, kept in one class, its
 * result called through an interface: here a {@link BooleanSupplier}). It looks up the API by name
 * once, on the first frame that draws a dinosaur, and hands Iris both recolour pipelines. Any
 * failed step logs one warning, and {@link #mode()} then answers {@link RecolourMode#VANILLA}
 * whenever Iris is loaded, so no layer is ever drawn by a pipeline that Iris refuses.
 *
 * <p>Iris counts as loaded when its main class or its API class is on the class path: a loader puts
 * a mod's classes there only when it loads the mod. The loader helper {@code
 * Services.PLATFORM.isModLoaded} would close a package cycle ({@code client.renderer} to {@code
 * platform}), which {@code ArchitectureTest} forbids. Either class counts, so a renamed API alone
 * still gives {@link RecolourMode#VANILLA}, not invisible layers.
 *
 * <p>Unverified until someone runs a shader pack: Iris is not on the test class path, and no Iris
 * build for 26.2 was at hand. {@code IrisApi}, {@code getInstance} and {@code isShaderPackInUse}
 * match the Iris 1.7 jar for 1.20.1; {@code assignPipeline}, {@code IrisProgram} and its value
 * names are from Iris's later public API and are not checked against a jar.
 *
 * <p>Render thread only.
 */
final class IrisHook {
    private static final String MAIN_CLASS = "net.irisshaders.iris.Iris";
    private static final String API_CLASS = "net.irisshaders.iris.api.v0.IrisApi";
    private static final String PROGRAM_CLASS = "net.irisshaders.iris.api.v0.IrisProgram";

    /** The Iris programs that may draw the base pass, best first: an entity one, else textured. */
    static final List<String> CUTOUT_PROGRAMS = List.of("ENTITIES", "ENTITIES_CUTOUT", "TEXTURED");

    /** The Iris programs that may draw a colour layer, best first. */
    static final List<String> TRANSLUCENT_PROGRAMS =
            List.of("ENTITIES_TRANSLUCENT", "ENTITIES", "TEXTURED");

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
    static RecolourMode mode() {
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

    /** Returns whether the class is on the class path, without running its static set-up. */
    private static boolean isPresent(String className) {
        try {
            Class.forName(className, false, IrisHook.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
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
            return new IrisHook(true, () -> invokeCheck(inUse, instance));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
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
            throw new IllegalStateException(PROGRAM_CLASS + " is not an enum");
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
