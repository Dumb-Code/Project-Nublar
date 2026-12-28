package net.dumbcode.projectnublar.entity.vehicle;

import com.geckolib.animatable.client.GeoRenderProvider;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;

/**
 * What the vehicles ask the game client. {@code VehicleClientInit} sets the fields when the client
 * starts, so this package names no client class. On a dedicated server they keep the answers here,
 * which do nothing.
 *
 * <p>Set once at the start, then used on the client thread only.
 */
public final class VehicleClientHooks {
    /** The driving keys that the local player holds now, as the bits of {@code CarInput}. */
    public static IntSupplier localHeld = () -> 0;

    /** Whether the local player rides this vehicle. */
    public static Predicate<VehicleEntity> localRides = vehicle -> false;

    /** Runs at the end of each tick of a vehicle on the client: its looks and sounds. */
    public static Consumer<VehicleEntity> tick = vehicle -> {};

    /** Takes a door or a landing event of a vehicle ({@link VehicleEntity#EVENT_LANDING}). */
    public static BiConsumer<VehicleEntity, Byte> entityEvent = (vehicle, id) -> {};

    /** Where the drawn body of a vehicle has a point now; the riders on a client sit there. */
    public static RiderSeats.Body body = RiderSeats.Body.LEVEL;

    /** Whether this client draws an entity on top of a vehicle, which carries it along. */
    public static BiPredicate<Entity, VehicleEntity> isDrawnOn = (entity, vehicle) -> false;

    /** Ends the press of the use key: the game clicks no more until the player presses it again. */
    public static Runnable endUsePress = () -> {};

    /** Gives the renderer of the icon of a finished vehicle. */
    public static Function<VehicleBodyItem, GeoRenderProvider> icon =
            item -> GeoRenderProvider.DEFAULT;

    private VehicleClientHooks() {
        throw new AssertionError("No instances");
    }
}
