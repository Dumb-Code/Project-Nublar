package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Counts the client ticks in a row that the player looks at one hover box target. The hover box
 * shows once the count reaches {@link #SHOW_AFTER_TICKS}. The caller passes the target's own
 * position: for a machine, its master cell, whatever cell the player looks at.
 * <p>
 * Client thread only.
 */
public final class HoverLook {
    /** The ticks of looking at one target before its hover box shows (backlog "Hover box"). */
    public static final int SHOW_AFTER_TICKS = 5;

    private @Nullable BlockPos target;
    private int ticks;

    /**
     * Counts one client tick of looking.
     *
     * @param lookedAt the target that the player looks at this tick; null for none
     * @return the ticks in a row on this target, this one included: 1 for a new target, 0 when
     *         the player looks at nothing
     */
    public int tick(@Nullable BlockPos lookedAt) {
        if (lookedAt == null) {
            this.target = null;
            this.ticks = 0;
        } else if (Objects.equals(lookedAt, this.target)) {
            if (this.ticks < Integer.MAX_VALUE) {
                this.ticks++;
            }
        } else {
            this.target = lookedAt.immutable();
            this.ticks = 1;
        }
        return this.ticks;
    }
}
