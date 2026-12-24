package net.dumbcode.projectnublar.entity.dinosaur;

import com.mojang.serialization.Codec;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The compound {@code projectnublar} at the root of a dinosaur's save, which holds every new saved
 * key of the animal (F2.1). It keeps the compound as it was read, so a key that this version does
 * not know (from a newer version or another mod) goes back into the next save unchanged.
 *
 * <p>Each key is written one time: the container is a map, and the save writes it whole.
 * Game-thread only.
 */
public final class NublarSaveContainer {
    /** The name of the compound at the root of the animal's save. */
    public static final String KEY = "projectnublar";

    private CompoundTag data = new CompoundTag();

    /** Makes a container with no key. */
    public NublarSaveContainer() {}

    /**
     * Replaces every key with those of a save; a save with no compound leaves no key.
     *
     * @param input the root of the animal's save
     */
    public void read(ValueInput input) {
        // The copy keeps a later put out of the data that the caller loads from.
        this.data = input.read(KEY, CompoundTag.CODEC).orElseGet(CompoundTag::new).copy();
    }

    /**
     * Writes the compound with every key, known or not. With no key it writes nothing.
     *
     * @param output the root of the animal's save
     */
    public void write(ValueOutput output) {
        if (!this.data.isEmpty()) {
            output.store(KEY, CompoundTag.CODEC, this.data.copy());
        }
    }

    /**
     * Returns the value of a key.
     *
     * @param key the name of the key in the compound
     * @param codec the codec of the value
     * @param <V> the type of the value
     * @return the value; empty for a missing key and for one that the codec cannot read
     */
    public <V> Optional<V> get(String key, Codec<V> codec) {
        Tag tag = this.data.get(key);
        return tag == null ? Optional.empty() : codec.parse(NbtOps.INSTANCE, tag).result();
    }

    /**
     * Sets the value of a key, in place of the one before.
     *
     * @param key the name of the key in the compound
     * @param codec the codec of the value
     * @param value the value; null takes the key out
     * @param <V> the type of the value
     * @throws IllegalStateException if the codec cannot write the value
     */
    public <V> void put(String key, Codec<V> codec, @Nullable V value) {
        Objects.requireNonNull(key, "key");
        if (value == null) {
            this.data.remove(key);
        } else {
            this.data.put(key, codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow());
        }
    }
}
