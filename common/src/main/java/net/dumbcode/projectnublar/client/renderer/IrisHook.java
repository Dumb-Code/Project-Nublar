package net.dumbcode.projectnublar.client.renderer;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.Constants;
import org.jetbrains.annotations.Nullable;

/**
 * Tells whether the mod Iris draws the world with a shader pack now. A dinosaur draws its finished
 * skin with vanilla's own render types, so a pack lights it as any other animal, and the mod hands
 * no pipeline to Iris.
 *
 * <p>Iris is no dependency of any kind, so this is the one renderer class that uses reflection
 * ({@code docs/java-best-practices.md}: only when it cannot be avoided, kept in one class, its
 * result called through an interface: here a {@link BooleanSupplier}). It looks the API up by name
 * once, at the first question. When a step of that fails, the log gets one warning and the answer
 * is no from then on.
 *
 * <p>Iris counts as loaded when its main class or its API class is on the class path: a loader puts
 * a mod's classes there only when it loads the mod. The loader helper {@code
 * Services.PLATFORM.isModLoaded} would close a package cycle ({@code client.renderer} to {@code
 * platform}), which {@code ArchitectureTest} forbids. Either class counts, so the log also names a
 * renamed API.
 *
 * <p>The names are checked against Iris 1.11.4 for 26.2 (its class files): {@code
 * IrisApi.getInstance} and {@code isShaderPackInUse}. The client GameTest {@code
 * DinosaurRecolourIrisClientGameTest} runs them with Iris and a pack when {@code NUBLAR_IRIS_DIR}
 * is set; Iris is not on the unit test class path.
 *
 * <p>Render thread only.
 */
public final class IrisHook {
    private static final String MAIN_CLASS = "net.irisshaders.iris.Iris";
    private static final String API_CLASS = "net.irisshaders.iris.api.v0.IrisApi";

    private static final Object[] NO_ARGUMENTS = {};

    /** The answer with no Iris, and after a step failed. */
    private static final BooleanSupplier NO_PACK = () -> false;

    /** Null until the first question; then Iris's own answer, or {@link #NO_PACK}. */
    private static @Nullable BooleanSupplier packInUse;

    private IrisHook() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether Iris draws with a shader pack now. The first call looks Iris up; a later one
     * makes no object.
     *
     * @return false with no Iris, with no pack in use, and when Iris cannot be asked
     */
    public static boolean isShaderPackInUse() {
        BooleanSupplier check = packInUse;
        if (check == null) {
            check = isPresent(MAIN_CLASS) || isPresent(API_CLASS) ? lookUp() : NO_PACK;
            packInUse = check;
        }
        try {
            return check.getAsBoolean();
        } catch (IllegalStateException e) {
            Constants.LOG.warn(
                    "Iris's isShaderPackInUse failed; it counts as no shader pack from now on", e);
            packInUse = NO_PACK;
            return false;
        }
    }

    /**
     * Returns whether the class is on the class path, without running its static set-up. A class
     * that is there but does not link counts as there: Iris is loaded, so the look-up then fails
     * and the log names it.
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
            // not crash the render thread.
            Constants.LOG.warn("Iris's class {} is there but does not link", className, e);
            return true;
        }
    }

    /** Looks up the question in Iris's API; {@link #NO_PACK} on any failure. */
    private static BooleanSupplier lookUp() {
        try {
            Class<?> api = Class.forName(API_CLASS);
            Object instance = api.getMethod("getInstance").invoke(null);
            Method inUse = api.getMethod("isShaderPackInUse");
            return () -> invokeCheck(inUse, instance);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // The fail-soft boundary of the optional mod Iris: a renamed or broken Iris API (a
            // LinkageError included) must not crash the render thread.
            Constants.LOG.warn(
                    "Iris is loaded, but its API cannot be asked; it counts as no shader pack", e);
            return NO_PACK;
        }
    }

    private static boolean invokeCheck(Method inUse, Object instance) {
        try {
            return (Boolean) inUse.invoke(instance, NO_ARGUMENTS);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("IrisApi.isShaderPackInUse failed", e);
        }
    }
}
