package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Which vehicles lay a red shine on the road behind them: the nearest ones with their rear lamps
 * on. In a park with fifty cars the others would only cost time, for a few pixels each.
 *
 * <p>Pure: it reads no world. Client thread only.
 */
final class ShineRank {
    /** So many vehicles have a shine at most. */
    private static final int MOST = 8;

    /** Beyond this way from the player no vehicle has one, in blocks. */
    private static final double FARTHEST = 64.0;

    private final List<LightCells.Car> cars = new ArrayList<>();

    /**
     * Notes a vehicle whose rear lamps are on, once per tick, and answers for it. {@link #endTick}
     * comes after the last vehicle of the tick.
     *
     * @param id its entity id
     * @param lamp its left headlight
     * @param distance the way to the player, or to the one whose eyes he looks through, in blocks
     * @return whether it lays a shine on the road
     */
    boolean note(int id, VehicleSpec.Point lamp, double distance) {
        if (distance > FARTHEST) {
            return false;
        }
        LightCells.Car car = find(id);
        if (car == null) {
            // Who brakes has his shine at once and not a tick later.
            car = new LightCells.Car(id, lamp);
            car.distance = distance;
            cars.add(car);
            LightCells.rank(cars, MOST);
        }
        car.distance = distance;
        car.seen = true;
        return car.ranked;
    }

    private LightCells.@Nullable Car find(int id) {
        for (int i = 0; i < cars.size(); i++) {
            if (cars.get(i).id == id) {
                return cars.get(i);
            }
        }
        return null;
    }

    /**
     * Ends a tick: ranks the vehicles that were noted in it for the next one, and forgets the
     * others. So a vehicle that is gone, whose lamps are dark or that was in the world before this
     * one holds no place.
     */
    void endTick() {
        cars.removeIf(car -> !car.seen);
        LightCells.rank(cars, MOST);
        for (int i = 0; i < cars.size(); i++) {
            cars.get(i).seen = false;
        }
    }
}
