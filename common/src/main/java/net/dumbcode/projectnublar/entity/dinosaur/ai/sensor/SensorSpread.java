package net.dumbcode.projectnublar.entity.dinosaur.ai.sensor;

import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.Entity;

/**
 * Spreads the scans of a herd over the ticks of a scan period. SmartBrainLib makes every sensor due
 * on the first tick of its animal and once in each period after it, so animals that load together
 * would scan together for good.
 */
public final class SensorSpread {
    private SensorSpread() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the scan rate for a sensor. The first scan stays on the first tick, because a hungry
     * meat-eater must know its feeder before it decides to hunt. After it each animal has a tick of
     * its own in the period.
     *
     * @param periodTicks gives the ticks between two scans of one animal, 1 or more
     */
    public static <E extends Entity> ToIntFunction<E> every(IntSupplier periodTicks) {
        return entity ->
                ticksToNextScan(
                        entity.level().getGameTime(), entity.getId(), periodTicks.getAsInt());
    }

    /**
     * Returns the ticks from now to the next scan of an animal, 1 to {@code periodTicks}. That scan
     * comes one tick before the game time plus the id is a multiple of the period: at that multiple
     * a herd leader looks at what its scans have found, before its brain runs.
     */
    public static int ticksToNextScan(long gameTime, int entityId, int periodTicks) {
        return periodTicks - Math.floorMod(gameTime + entityId + 1, periodTicks);
    }
}
