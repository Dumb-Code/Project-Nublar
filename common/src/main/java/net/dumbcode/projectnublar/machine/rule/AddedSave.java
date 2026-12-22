package net.dumbcode.projectnublar.machine.rule;

import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The extra fields at the root of a block entity save. The owner keeps the whole compound and
 * changes only its own keys so it can save fields from a newer build unchanged.
 */
public final class AddedSave {
    private static final String KEY = "projectnublar";

    private AddedSave() {}

    /** Returns a private copy for the caller, empty if the save has no compound. */
    public static CompoundTag load(ValueInput root) {
        Objects.requireNonNull(root, "root");
        return root.read(KEY, CompoundTag.CODEC).map(CompoundTag::copy).orElseGet(CompoundTag::new);
    }

    /** Writes a copy of the compound when it has at least one key. */
    public static void save(ValueOutput root, CompoundTag added) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(added, "added");
        if (!added.isEmpty()) {
            root.store(KEY, CompoundTag.CODEC, added.copy());
        }
    }
}
