package net.dumbcode.projectnublar.clientgametest;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Calls into other mods and into protected members of the game, by name. The jars of the other mods
 * are there only in some runs, so no class here may name one of theirs. Each failure says which
 * name the mod lacks.
 */
final class OtherModsApi {
    private OtherModsApi() {
        throw new AssertionError("No instances");
    }

    /** Calls a static method of a class. */
    static Object callStatic(String type, String method, Object... arguments) {
        return invoke(find(type(type), method, arguments), null, arguments);
    }

    /** Calls a method of an object, also one that its class hides. */
    static Object call(Object target, String method, Object... arguments) {
        return invoke(find(target.getClass(), method, arguments), target, arguments);
    }

    /** Reads a static field of a class. */
    static Object readStatic(String type, String field) {
        return get(field(type(type), field), null);
    }

    /** Reads a field of an object, also one that its class hides. */
    static Object read(Object target, String field) {
        return get(field(target.getClass(), field), target);
    }

    /** Returns true when the object is of the class with this name. */
    static boolean isA(Object target, String type) {
        return type(type).isInstance(target);
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName(name, true, OtherModsApi.class.getClassLoader());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("The mod has no class " + name, exception);
        }
    }

    private static Method find(Class<?> owner, String name, Object... arguments) {
        for (Class<?> type : family(owner)) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getName().equals(name)
                        && !method.isBridge()
                        && takes(method.getParameterTypes(), arguments)) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new IllegalStateException(
                owner.getName() + " has no " + name + " for " + arguments.length + " values");
    }

    private static boolean takes(Class<?>[] parameters, Object... arguments) {
        if (parameters.length != arguments.length) {
            return false;
        }
        for (int i = 0; i < parameters.length; i++) {
            // A primitive parameter has a box of another class; the call itself checks that one.
            if (arguments[i] != null
                    && !parameters[i].isPrimitive()
                    && !parameters[i].isInstance(arguments[i])) {
                return false;
            }
        }
        return true;
    }

    private static Field field(Class<?> owner, String name) {
        for (Class<?> type : family(owner)) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }
        throw new IllegalStateException(owner.getName() + " has no field " + name);
    }

    /** Returns the class, the classes over it and all their interfaces, the nearest first. */
    private static List<Class<?>> family(Class<?> owner) {
        List<Class<?>> found = new ArrayList<>();
        for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
            found.add(type);
        }
        for (int i = 0; i < found.size(); i++) {
            for (Class<?> parent : found.get(i).getInterfaces()) {
                if (!found.contains(parent)) {
                    found.add(parent);
                }
            }
        }
        return found;
    }

    private static Object invoke(Method method, Object target, Object... arguments) {
        try {
            return method.invoke(target, arguments);
        } catch (InvocationTargetException exception) {
            throw new IllegalStateException(method + " failed", exception.getCause());
        } catch (IllegalAccessException | IllegalArgumentException exception) {
            throw new IllegalStateException("Cannot call " + method, exception);
        }
    }

    private static Object get(Field field, Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read " + field, exception);
        }
    }
}
