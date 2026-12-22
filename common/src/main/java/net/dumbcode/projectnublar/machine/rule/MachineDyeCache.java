package net.dumbcode.projectnublar.machine.rule;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;

/**
 * The thread-safe colours of loaded machines by master position. The client thread writes each sync
 * here so a section build thread can tint the idle model without reading a block entity. Only
 * machines with a colour have an entry.
 */
public final class MachineDyeCache {
    private static final MachineDyeCache client = new MachineDyeCache();

    private final Map<BlockPos, MachineDye> dyes = new ConcurrentHashMap<>();

    /** Makes an empty cache. The game shares the cache from {@link #client()}. */
    public MachineDyeCache() {}

    /** Returns the cache shared by the client's machines and block tints. */
    public static MachineDyeCache client() {
        return client;
    }

    /** Returns the colours at a master position, or {@link MachineDye#NONE} for no entry. */
    public MachineDye dye(BlockPos pos) {
        return dyes.getOrDefault(Objects.requireNonNull(pos, "pos"), MachineDye.NONE);
    }

    /**
     * Sets the colours at a master position or removes the entry when both colours are clear.
     * Returns true only when the colours changed and the section needs a new build.
     */
    public boolean put(BlockPos pos, MachineDye dye) {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(dye, "dye");
        if (dye.isNone()) {
            return dyes.remove(pos) != null;
        }
        return !dye.equals(dyes.put(pos.immutable(), dye));
    }

    /** Forgets a machine when its block breaks or its chunk unloads. */
    public void remove(BlockPos pos) {
        dyes.remove(Objects.requireNonNull(pos, "pos"));
    }

    /** Forgets all machines when the client leaves a world or server. */
    public void clear() {
        dyes.clear();
    }

    /** Returns the number of entries for tests. */
    int size() {
        return dyes.size();
    }
}
