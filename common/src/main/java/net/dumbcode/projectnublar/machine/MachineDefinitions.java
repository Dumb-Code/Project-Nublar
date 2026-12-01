package net.dumbcode.projectnublar.machine;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jetbrains.annotations.Nullable;

/**
 * Every framework machine that {@link MachineRegistration#register} registered, by machine name,
 * in registration order.
 * <p>
 * Written only while the mod builds its registries, on the mod loading thread, before a server or
 * client thread starts; read-only after that. So the map needs no lock.
 */
public final class MachineDefinitions {
    private static final Map<String, MachineRegistration<?>> byName = new LinkedHashMap<>();

    private MachineDefinitions() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the registration of one machine.
     *
     * @param name the machine's name, as in its definition
     * @return the registration, or null when no machine has that name
     */
    public static @Nullable MachineRegistration<?> get(String name) {
        return byName.get(name);
    }

    /** Returns every registered machine, in registration order, as an unmodifiable view. */
    public static Collection<MachineRegistration<?>> all() {
        return Collections.unmodifiableCollection(byName.values());
    }

    /**
     * Adds a registration; only {@link MachineRegistration#register} calls this.
     *
     * @throws IllegalStateException when a machine of the same name is already registered
     */
    static void add(MachineRegistration<?> registration) {
        Objects.requireNonNull(registration, "registration");
        String name = registration.definition().name();
        MachineRegistration<?> old = byName.putIfAbsent(name, registration);
        if (old != null) {
            throw new IllegalStateException("machine " + name + " is already registered");
        }
    }
}
