package net.dumbcode.projectnublar.entity.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.DeckCarry;
import net.dumbcode.projectnublar.entity.vehicle.rule.Footprint;
import net.dumbcode.projectnublar.entity.vehicle.rule.LashRule;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A vehicle that is fixed on the deck of another one: a parked Jeep on the truck. The one below is
 * the <b>carrier</b>, the one on top is its <b>load</b>.
 *
 * <p>A finished vehicle that stands still on the deck of a finished, standing carrier is lashed to
 * it after a moment. From then on only the carrier moves it: no car model runs for it, no key and
 * no move of its driver reaches it, nothing pushes it and no cable holds it. The gas or the brake
 * of its driver frees it, and it is set down where it is when its carrier is gone.
 *
 * <p>Its place is held in the frame of the carrier and is worked out from the pose of the carrier
 * alone, on both sides. So it can be set as often as anybody asks, and it never drifts.
 *
 * <p>The server decides who is lashed; {@link LashRule} has the numbers. Game thread only.
 */
public final class VehicleLashing {
    /** {@link VehicleEntity#carriedById} of a load whose carrier is not in the level yet. */
    private static final int WAITS = -1;

    /** How deep under a vehicle the search for a deck goes, and how far to each side, in blocks. */
    private static final double SEARCH = 0.1;

    private static final EntityTypeTest<Entity, VehicleSectionEntity> SECTIONS =
            EntityTypeTest.forClass(VehicleSectionEntity.class);

    private VehicleLashing() {
        throw new AssertionError("No instances");
    }

    // ---- Who carries whom ----

    /** Returns whether a vehicle is fixed on another one. Both sides know it. */
    public static boolean isLashed(VehicleEntity vehicle) {
        return vehicle.carriedById() != 0;
    }

    /**
     * Returns the vehicle on which another one is fixed, or null when it is on none, or on one that
     * this side does not know. Both sides may ask in each tick.
     *
     * @param load the vehicle on top
     */
    public static @Nullable VehicleEntity carrier(VehicleEntity load) {
        int id = load.carriedById();
        return id > 0
                        && load.level().getEntity(id) instanceof VehicleEntity carrier
                        && !carrier.isRemoved()
                ? carrier
                : null;
    }

    /**
     * Returns the vehicle that is fixed on another one, or null. Both sides may ask in each tick.
     *
     * @param carrier the vehicle below
     */
    public static @Nullable VehicleEntity load(VehicleEntity carrier) {
        State state = carrier.lashing;
        if (state.loadId == 0) {
            return null;
        }
        if (carrier.level().getEntity(state.loadId) instanceof VehicleEntity load
                && !load.isRemoved()
                && load.carriedById() == carrier.getId()) {
            return load;
        }
        state.loadId = 0;
        return null;
    }

    /**
     * Returns where a vehicle stands on the one that carries it; it counts only while {@link
     * #isLashed} says so. The object stays the same until the place changes.
     *
     * @param load the vehicle on top
     */
    public static LashRule.Place placeOf(VehicleEntity load) {
        return load.lashing.place;
    }

    // ---- Lashing and setting free ----

    /**
     * Lashes a vehicle that has stood still on a deck for long enough. Server side, once per tick.
     * It looks for a deck once after each stop, and again only while it stands on one that cannot
     * take it yet: a parked vehicle on the ground costs one comparison. While its driver gives gas,
     * for example against the cab, he wants to drive and it is not lashed.
     *
     * @param vehicle the vehicle
     */
    static void tick(VehicleEntity vehicle) {
        if (isLashed(vehicle) || vehicle.spec().deckBit() != VehicleSpec.NO_PART) {
            return;
        }
        State state = vehicle.lashing;
        if (!vehicle.onGround() || !vehicle.position().equals(state.restsAt)) {
            state.restsAt = vehicle.position();
            state.restTicks = 0;
            return;
        }
        if (state.restTicks >= LashRule.REST_TICKS) {
            return;
        }
        state.restTicks++;
        if (state.restTicks < LashRule.REST_TICKS) {
            return;
        }
        VehicleEntity carrier = carrierUnder(vehicle);
        if (carrier == null) {
            return;
        }
        if (isFree(vehicle)
                && !vehicle.flag(CarModel.GAS)
                && isFree(carrier)
                && load(carrier) == null) {
            lash(vehicle, carrier);
        } else {
            state.restTicks = 0;
        }
    }

    /** Returns the vehicle on whose deck another one stands with all its wheels, or null. */
    private static @Nullable VehicleEntity carrierUnder(VehicleEntity vehicle) {
        double x = vehicle.getX();
        double y = vehicle.getY();
        double z = vehicle.getZ();
        AABB under =
                new AABB(x - SEARCH, y - SEARCH, z - SEARCH, x + SEARCH, y + SEARCH, z + SEARCH);
        VehicleSpec spec = vehicle.spec();
        List<VehicleSectionEntity> found = vehicle.lashing.sections;
        vehicle.level().getEntities(SECTIONS, under, section -> true, found);
        VehicleEntity carrier = null;
        for (int i = 0; i < found.size() && carrier == null; i++) {
            VehicleEntity below = found.get(i).parent();
            if (below != null
                    && below != vehicle
                    && below.hasPart(below.spec().deckBit())
                    && LashRule.isOnDeck(
                            placeOn(below, vehicle),
                            spec.wheelForward(),
                            spec.wheelLeft(),
                            deckOf(below.spec()))) {
                carrier = below;
            }
        }
        found.clear();
        return carrier;
    }

    private static LashRule.Place placeOn(VehicleEntity carrier, VehicleEntity load) {
        return LashRule.Place.of(
                new DeckCarry.Pose(carrier.getX(), carrier.getZ(), carrier.getYRot()),
                carrier.getY(),
                new DeckCarry.Pose(load.getX(), load.getZ(), load.getYRot()),
                load.getY());
    }

    /**
     * Returns the deck of a kind of vehicle that has one: the flat sections behind its cab. The top
     * of the cab changes with its roof, that of the deck does not.
     */
    private static LashRule.Deck deckOf(VehicleSpec spec) {
        double front = Double.POSITIVE_INFINITY;
        double rear = Double.POSITIVE_INFINITY;
        double side = 0.0;
        double top = 0.0;
        for (VehicleSpec.Section section : spec.sections()) {
            double half = section.size() / 2.0;
            if (section.openTop() == section.closedTop()) {
                rear = Math.min(rear, section.forward() - half);
                side = Math.max(side, Math.abs(section.left()) + half);
                top = section.openTop();
            } else {
                front = Math.min(front, section.forward() - half);
            }
        }
        return new LashRule.Deck(front, rear, side, top);
    }

    /**
     * Returns whether a vehicle can be lashed, or can take a load: it is finished, it stands, and
     * no cable is on it. The hook of its own winch must be on the bumper.
     */
    private static boolean isFree(VehicleEntity vehicle) {
        return vehicle.isComplete()
                && vehicle.onGround()
                && VehicleDrive.isStanding(vehicle)
                && VehicleWinch.isOnBumper(vehicle)
                && vehicle.towedById() == 0;
    }

    private static void lash(VehicleEntity load, VehicleEntity carrier) {
        State state = load.lashing;
        state.carrier = carrier.getUUID();
        state.waitedTicks = 0;
        carrier.lashing.loadId = load.getId();
        load.setCarriedAt(placeOn(carrier, load));
        load.setCarriedBy(carrier.getId());
        // What its driver's client has told last holds for a car that drives.
        load.setDriverBits(0);
        load.setRoll(0.0F);
        load.setXRot(0.0F);
        put(load, carrier);
    }

    /**
     * Sets a load free. It stands where it is and runs from the next tick on, from rest. Nothing
     * happens to a vehicle that is not lashed. Server side.
     *
     * @param load the vehicle on top
     */
    static void free(VehicleEntity load) {
        if (!isLashed(load)) {
            return;
        }
        State state = load.lashing;
        state.carrier = null;
        state.waitedTicks = 0;
        state.restTicks = LashRule.REST_TICKS - LashRule.REST_TICKS_AFTER_RELEASE;
        state.restsAt = load.position();
        load.setCarriedBy(0);
    }

    /**
     * Sets the load of a vehicle down that goes away for good or into a portal. Server side.
     *
     * @param carrier the vehicle below; it can be removed already
     */
    static void setDown(VehicleEntity carrier) {
        VehicleEntity load = load(carrier);
        if (load != null) {
            free(load);
        }
    }

    // ---- Riding along ----

    /**
     * Keeps a load at its place on its carrier. Called in its own tick, in place of its car model,
     * on both sides. The carrier has ticked before it or ticks after it, so {@link #placeLoad} sets
     * the same place; what the load does here is only for its own tick.
     *
     * <p>A load whose carrier this side does not know stays where it is. On a client it follows the
     * packets of the server then. The server looks for the carrier, which can come from the disk
     * after the load, and sets the load down when it does not come.
     *
     * @param load the vehicle on top
     */
    static void ride(VehicleEntity load) {
        VehicleEntity carrier = carrier(load);
        if (carrier == null && load.level() instanceof ServerLevel level) {
            carrier = findCarrier(load, level);
        }
        if (carrier != null) {
            carrier.lashing.loadId = load.getId();
            // A client that lets the load go again must not draw it to a place from before.
            load.getInterpolation().cancel();
            put(load, carrier);
        } else if (load.level().isClientSide()) {
            load.getInterpolation().interpolate();
        }
        // After that: its riders have their own tick right after this one.
        load.lashing.tickedAt = load.level().getGameTime();
    }

    /** Looks for the saved carrier of a load. It can have another entity id after each load. */
    private static @Nullable VehicleEntity findCarrier(VehicleEntity load, ServerLevel level) {
        State state = load.lashing;
        if (state.carrier != null
                && level.getEntity(state.carrier) instanceof VehicleEntity found
                && !found.isRemoved()
                && found.hasPart(found.spec().deckBit())
                && (load(found) == null || load(found) == load)) {
            state.waitedTicks = 0;
            load.setCarriedBy(found.getId());
            return found;
        }
        load.setCarriedBy(WAITS);
        if (isCarrierDue(load, level)) {
            state.waitedTicks++;
            if (state.waitedTicks >= LashRule.WAIT_TICKS) {
                free(load);
            }
        }
        return null;
    }

    /**
     * Returns whether the entities of the chunk in which the carrier must be have come from the
     * disk. Until then it cannot be there, however long that takes.
     */
    private static boolean isCarrierDue(VehicleEntity load, ServerLevel level) {
        LashRule.Place place = load.lashing.place;
        double yaw = load.getYRot() - place.yaw();
        double x = load.getX() - place.x(0.0, yaw);
        double z = load.getZ() - place.z(0.0, yaw);
        return level.areEntitiesLoaded(
                ChunkPos.pack(
                        SectionPos.blockToSectionCoord(Mth.floor(x)),
                        SectionPos.blockToSectionCoord(Mth.floor(z))));
    }

    /**
     * Takes the load of a vehicle along to where the vehicle is now. {@link
     * VehicleEntity#placeSections} calls it for each move, so the load is never a tick behind. A
     * vehicle with no load does nothing.
     *
     * @param carrier the vehicle below
     */
    static void placeLoad(VehicleEntity carrier) {
        VehicleEntity load = load(carrier);
        if (load != null) {
            put(load, carrier);
        }
    }

    /**
     * Sets a load to its place on the carrier, and its old place to where that was one tick ago: so
     * it is drawn on its way between the two, whichever of them ticks first.
     */
    private static void put(VehicleEntity load, VehicleEntity carrier) {
        LashRule.Place place = load.lashing.place;
        double x = place.x(carrier.getX(), carrier.getYRot());
        double y = carrier.getY() + place.up();
        double z = place.z(carrier.getZ(), carrier.getYRot());
        float yaw = Mth.wrapDegrees(carrier.getYRot() + place.yaw());
        if (load.getX() != x
                || load.getY() != y
                || load.getZ() != z
                || load.getYRot() != yaw
                || !load.onGround()) {
            load.setPos(x, y, z);
            load.setYRot(yaw);
            load.setOnGround(true);
            load.placeSections();
            takeRidersAlong(load);
        }
        load.setOldPosAndRot(
                new Vec3(
                        place.x(carrier.xo, carrier.yRotO),
                        carrier.yo + place.up(),
                        place.z(carrier.zo, carrier.yRotO)),
                Mth.wrapDegrees(carrier.yRotO + place.yaw()),
                0.0F);
    }

    /**
     * Returns where the body of the carrier has a point of its load: on a slope the seats of the
     * load go with the deck. Server side; a client asks the drawn body.
     *
     * @param load the vehicle on top
     * @param carrier the vehicle below
     * @param forward the point, in blocks ahead of the place of the load
     * @param left the point, in blocks to the left of it
     * @param up the point, in blocks above it
     * @return the point as seen from the place of the load, along the axes of the world
     */
    static Vec3 bodyPoint(
            VehicleEntity load, VehicleEntity carrier, double forward, double left, double up) {
        LashRule.Place place = load.lashing.place;
        return carrier.riderSeats
                .point(
                        carrier,
                        place.forward() + VehicleSpec.offsetZ(forward, left, place.yaw()),
                        place.left() + VehicleSpec.offsetX(forward, left, place.yaw()),
                        place.up() + up)
                .add(carrier.position())
                .subtract(load.position());
    }

    /**
     * Seats the riders of a load that has moved after their own tick. Riders whose tick is still to
     * come take their place then, and a client draws their way from the old one. In that tick their
     * view turns with the load too, so here it stays as it is.
     */
    private static void takeRidersAlong(VehicleEntity load) {
        if (load.lashing.tickedAt != load.level().getGameTime()) {
            return;
        }
        List<Entity> riders = load.getPassengers();
        for (int i = 0; i < riders.size(); i++) {
            Entity rider = riders.get(i);
            float yaw = rider.getYRot();
            float headYaw = rider.getYHeadRot();
            load.positionRider(rider);
            rider.setYRot(yaw);
            rider.setYHeadRot(headYaw);
        }
    }

    /**
     * What the world meets of a vehicle with a load on its deck. Lengths are blocks from the place
     * of the vehicle below.
     *
     * @param empty its outline with no load
     * @param place where the load stands on it
     * @param top the top of the load
     * @param outline its outline with the load: under the load it is as high as {@code top}
     * @param front the front end of the part that is so high, ahead of the place
     * @param rear the rear end of that part, ahead of the place too; mostly below 0
     */
    record Loaded(
            CarSpace.Outline empty,
            LashRule.Place place,
            double top,
            CarSpace.Outline outline,
            double front,
            double rear) {
        private static Loaded of(CarSpace.Outline empty, VehicleEntity load, double top) {
            VehicleSpec spec = load.spec();
            LashRule.Place place = load.lashing.place;
            double sin = Math.sin(Math.toRadians(place.yaw()));
            double cos = Math.cos(Math.toRadians(place.yaw()));
            double middle = place.forward() + cos * (spec.nose() + spec.tail()) / 2.0;
            // A box counts that the load covers with a part only.
            double reach =
                    (Math.abs(cos) * spec.length() + Math.abs(sin) * spec.bodyWidth()) / 2.0
                            + Footprint.BOX_SIZE;
            CarSpace.Outline own = VehicleMover.outline(load.kind(), load.coversRiders());
            return new Loaded(
                    empty,
                    place,
                    top,
                    empty.withLoad(own, place, top),
                    middle + reach,
                    middle - reach);
        }
    }

    /**
     * Returns what the world meets of a vehicle that carries another one, or null when it carries
     * none. The load counts with its whole height, also the roll bar and the heads in an open Jeep.
     * Both sides may ask at any time: it is worked out anew only when something has changed.
     *
     * @param carrier the vehicle below
     */
    static @Nullable Loaded loaded(VehicleEntity carrier) {
        VehicleEntity load = load(carrier);
        if (load == null) {
            return null;
        }
        State state = carrier.lashing;
        CarSpace.Outline empty = VehicleMover.outline(carrier.kind(), carrier.coversRiders());
        double top = load.lashing.place.up() + load.spec().height(load.variation());
        Loaded last = state.loaded;
        if (last == null
                || last.empty != empty
                || last.top != top
                || !last.place.equals(load.lashing.place)) {
            state.loaded = Loaded.of(empty, load, top);
        }
        return state.loaded;
    }

    // ---- The save file ----

    /** Returns the vehicle on which a vehicle is fixed, for the save file, or null. */
    static @Nullable UUID savedCarrier(VehicleEntity vehicle) {
        return vehicle.lashing.carrier;
    }

    /** Returns its place on that vehicle, for the save file, or null. */
    static LashRule.@Nullable Place savedPlace(VehicleEntity vehicle) {
        return vehicle.lashing.carrier == null ? null : vehicle.lashing.place;
    }

    /**
     * Takes the values of a save file. The load waits for its carrier then.
     *
     * @param vehicle the vehicle
     * @param carrier the vehicle on which it is fixed; null = it is on none
     * @param place its place there; null = the save file has none that can be read
     */
    static void restore(
            VehicleEntity vehicle, @Nullable UUID carrier, LashRule.@Nullable Place place) {
        boolean isLoad = carrier != null && place != null;
        State state = vehicle.lashing;
        state.carrier = isLoad ? carrier : null;
        state.waitedTicks = 0;
        if (isLoad) {
            vehicle.setCarriedAt(place);
        }
        vehicle.setCarriedBy(isLoad ? WAITS : 0);
    }

    /** What this class keeps for one vehicle, in the field {@code lashing} of the vehicle. */
    static final class State {
        // For a load.

        /** Where it stands on its carrier: the synced values, read once for each change. */
        LashRule.Place place = LashRule.Place.NONE;

        /** The carrier. Only the server knows it, also while the carrier is not there. */
        private @Nullable UUID carrier;

        /** The ticks for which it has waited for its carrier. */
        private int waitedTicks;

        /** The game time of its own last tick. */
        private long tickedAt = Long.MIN_VALUE;

        // For a carrier.

        /** The entity id of its load, or 0. The load itself says whether that is still true. */
        private int loadId;

        /** The last answer of {@link #loaded}. */
        private @Nullable Loaded loaded;

        // For a vehicle that is not lashed.

        /** Where it stood in the last tick, and for how many ticks it has stood there. */
        private @Nullable Vec3 restsAt;

        private int restTicks;

        /** Reused in each search, and empty between two. */
        private final List<VehicleSectionEntity> sections = new ArrayList<>();
    }
}
