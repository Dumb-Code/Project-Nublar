package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link NublarSaveContainer}: the one compound of a dinosaur's save that holds the new keys of the
 * mod. A key that this version does not know survives a load and a save.
 */
class NublarSaveContainerTest {
    private static final String BIRTH_STAMP = "birth_stamp";
    private static final String FUTURE_KEY = "future_key";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aKnownKeyReadsBack() {
        NublarSaveContainer saved = new NublarSaveContainer();
        saved.put(BIRTH_STAMP, Codec.LONG, -270_000L);
        saved.put("height_in_use", Codec.DOUBLE, 0.96);

        NublarSaveContainer loaded = load(save(saved));

        assertEquals(Optional.of(-270_000L), loaded.get(BIRTH_STAMP, Codec.LONG));
        assertEquals(Optional.of(0.96), loaded.get("height_in_use", Codec.DOUBLE));
    }

    @Test
    void anUnknownKeyIsWrittenBackUnchanged() {
        CompoundTag compound = new CompoundTag();
        compound.putInt(FUTURE_KEY, 7);
        CompoundTag animal = new CompoundTag();
        animal.put(NublarSaveContainer.KEY, compound);

        NublarSaveContainer container = load(animal);
        container.put(BIRTH_STAMP, Codec.LONG, 5L);
        CompoundTag written = compoundOf(save(container));

        assertEquals(7, written.getIntOr(FUTURE_KEY, 0));
        assertEquals(5L, written.getLongOr(BIRTH_STAMP, 0));
    }

    @Test
    void aKeyWithNoValueIsLeftOut() {
        NublarSaveContainer container = new NublarSaveContainer();
        assertFalse(save(container).contains(NublarSaveContainer.KEY), "an empty compound");

        container.put(BIRTH_STAMP, Codec.LONG, 5L);
        container.put(BIRTH_STAMP, Codec.LONG, null);

        assertEquals(Optional.empty(), container.get(BIRTH_STAMP, Codec.LONG));
        assertFalse(save(container).contains(NublarSaveContainer.KEY), "a key with no value");
    }

    @Test
    void aKeyIsNeverWrittenTwice() {
        NublarSaveContainer container = new NublarSaveContainer();
        container.put(BIRTH_STAMP, Codec.LONG, 5L);
        container.put(BIRTH_STAMP, Codec.LONG, 9L);

        CompoundTag animal = save(container);

        assertEquals(1, animal.keySet().size(), "keys at the root: " + animal);
        assertTrue(animal.contains(NublarSaveContainer.KEY), "no compound: " + animal);
        assertEquals(1, compoundOf(animal).keySet().size(), "keys in the compound: " + animal);
        assertEquals(9L, compoundOf(animal).getLongOr(BIRTH_STAMP, 0));
    }

    /** A load takes the values of the save alone, also into an animal that had others. */
    @Test
    void aLoadReplacesEveryValue() {
        NublarSaveContainer container = new NublarSaveContainer();
        container.put(BIRTH_STAMP, Codec.LONG, 5L);

        container.read(
                TagValueInput.create(ProblemReporter.DISCARDING, registries(), new CompoundTag()));

        assertEquals(Optional.empty(), container.get(BIRTH_STAMP, Codec.LONG));
    }

    private static CompoundTag save(NublarSaveContainer container) {
        TagValueOutput output =
                TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries());
        container.write(output);
        return output.buildResult();
    }

    private static NublarSaveContainer load(CompoundTag animal) {
        NublarSaveContainer container = new NublarSaveContainer();
        container.read(TagValueInput.create(ProblemReporter.DISCARDING, registries(), animal));
        return container;
    }

    private static CompoundTag compoundOf(CompoundTag animal) {
        return animal.getCompoundOrEmpty(NublarSaveContainer.KEY);
    }

    private static HolderLookup.Provider registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}
