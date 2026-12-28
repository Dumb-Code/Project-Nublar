package net.dumbcode.projectnublar.gametest.machine;

import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.minecraft.world.level.Level;

/**
 * The leave for a tick that a test runs by itself. A generator or a lab machine does only the ticks
 * that its line allowed, and the line gives its leave at the start of a level tick, before any test
 * runs. So a fixture that calls a tick method calls {@link #allow} first.
 */
public final class AllowedTick {
    private AllowedTick() {
        throw new AssertionError("No instances");
    }

    /**
     * Allows the member's tick of the level's game time, as the manager does for a member with no
     * record: the time that the member owes before it is given up. It does nothing while the levels
     * give no verdicts.
     *
     * @param member the generator or the machine whose tick the caller runs next
     * @param level its level
     */
    public static void allow(AwayMember member, Level level) {
        if (!PowerHooks.awaitsVerdict(level)) {
            return;
        }
        long gameTime = level.getGameTime();
        if (member.awayClock() < gameTime - 1) {
            member.skipAway(gameTime - 1);
        }
        member.allowTick(gameTime);
    }
}
