package net.dumbcode.projectnublar.client.machine;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Work loops for the current level, one per block entity. Client thread only. */
public final class WorkLoops {
    /** Start value for the number of client ticks between checks for lost sounds. */
    private static final int CHECK_INTERVAL_TICKS = 10;

    private static final List<Entry> entries = new ArrayList<>();
    private static WeakReference<ClientLevel> level = new WeakReference<>(null);
    private static int ticksUntilCheck = CHECK_INTERVAL_TICKS;

    private WorkLoops() {
        throw new AssertionError("No WorkLoops instances");
    }

    static void track(@Nullable WorkLoop loop) {
        if (loop == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        selectLevel(minecraft);
        if (minecraft.level == null || loop.owner().getLevel() != minecraft.level) {
            return;
        }
        int index = indexOf(loop.owner());
        if (index < 0) {
            index = entries.size();
            entries.add(new Entry(loop));
        }
        if (!minecraft.isPaused()) {
            check(minecraft, index);
        }
    }

    /** Restarts missing loops after a sound reload and drops owners that left the level. */
    public static void clientTick(Minecraft minecraft) {
        selectLevel(minecraft);
        if (entries.isEmpty() || minecraft.isPaused()) {
            return;
        }
        ticksUntilCheck--;
        if (ticksUntilCheck > 0) {
            return;
        }
        ticksUntilCheck = CHECK_INTERVAL_TICKS;
        for (int index = entries.size() - 1; index >= 0; index--) {
            check(minecraft, index);
        }
    }

    /** Returns the owner's active loop, including a loop that still fades, or null. */
    public static @Nullable WorkLoopSound playing(BlockEntity owner) {
        int index = indexOf(owner);
        if (index < 0) {
            return null;
        }
        return entries.get(index).activeSound(Minecraft.getInstance().getSoundManager());
    }

    private static int indexOf(BlockEntity owner) {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).loop.owner() == owner) {
                return index;
            }
        }
        return -1;
    }

    private static void selectLevel(Minecraft minecraft) {
        // A sync can arrive before the first client tick in the new level.
        if (level.refersTo(minecraft.level)) {
            return;
        }
        for (int index = 0; index < entries.size(); index++) {
            WorkLoopSound sound = entries.get(index).sound;
            if (sound != null) {
                minecraft.getSoundManager().stop(sound);
            }
        }
        entries.clear();
        level = new WeakReference<>(minecraft.level);
        ticksUntilCheck = CHECK_INTERVAL_TICKS;
    }

    private static void check(Minecraft minecraft, int index) {
        Entry entry = entries.get(index);
        BlockEntity owner = entry.loop.owner();
        SoundManager sounds = minecraft.getSoundManager();
        WorkLoopSound active = entry.activeSound(sounds);
        Action action =
                decide(
                        entry.loop.working().getAsBoolean(),
                        active != null,
                        owner.isRemoved(),
                        owner.getLevel() == minecraft.level);
        switch (action) {
            case START -> {
                entry.sound = new WorkLoopSound(entry.loop);
                sounds.play(entry.sound);
            }
            case DROP -> {
                if (active != null) {
                    sounds.stop(active);
                }
                entries.remove(index);
            }
            case KEEP -> {}
        }
    }

    static Action decide(boolean working, boolean active, boolean removed, boolean sameLevel) {
        if (removed || !sameLevel) {
            return Action.DROP;
        }
        if (active) {
            return Action.KEEP;
        }
        return working ? Action.START : Action.DROP;
    }

    enum Action {
        START,
        KEEP,
        DROP
    }

    private static final class Entry {
        private final WorkLoop loop;
        private @Nullable WorkLoopSound sound;

        private Entry(WorkLoop loop) {
            this.loop = loop;
        }

        private @Nullable WorkLoopSound activeSound(SoundManager sounds) {
            // Vanilla can keep a stopped channel for a few more ticks.
            return sound != null && !sound.isStopped() && sounds.isActive(sound) ? sound : null;
        }
    }
}
