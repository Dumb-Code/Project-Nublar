package net.dumbcode.projectnublar.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.architectury.registry.registries.RegistrySupplier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.junit.jupiter.api.Test;

/** The brain memory types of the dinosaurs that {@link MemoryModuleTypeInit} registers. */
class MemoryRegistryTest {
    /** The seven gates of the activity ladder, and 26 types of the 1.20.1 code that code reads. */
    @Test
    void theRegistryHoldsThirtyThreeTypes() {
        List<Identifier> ids = registeredIds();

        assertEquals(33, ids.size(), ids.toString());
    }

    @Test
    void everyRegisteredIdIsUnique() {
        List<Identifier> repeated = registeredIds();
        new HashSet<>(repeated).forEach(repeated::remove);

        assertEquals(List.of(), repeated, "ids that two memory types share");
    }

    /** One id per registration, in the order of the class; an id used twice is there twice. */
    private static List<Identifier> registeredIds() {
        List<Identifier> ids = new ArrayList<>();
        for (RegistrySupplier<MemoryModuleType<?>> memory : MemoryModuleTypeInit.MEMORIES) {
            ids.add(memory.getId());
        }
        return ids;
    }
}
