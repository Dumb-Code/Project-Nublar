package net.dumbcode.projectnublar.entity.vehicle;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.rule.CoverRule;
import net.dumbcode.projectnublar.entity.vehicle.rule.ExitSide;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The riders of a vehicle: where they get out, how they leave the game and come back, what a closed
 * roof keeps from them, falls, what they pick up and how far away their outside view is. Server
 * side.
 */
public final class VehicleRiders {
    /** A rider reaches items up to this far from his seat, in blocks, measured flat. */
    private static final double PICK_UP_BLOCKS = 1.5;

    /** A player who joins looks for his seat for this long. */
    private static final int LOOKS_FOR_SEAT_TICKS = 40;

    /** He finds it in a vehicle that is no further off than this, in blocks. */
    private static final double SEAT_BLOCKS = 8.0;

    /** How deep below a vehicle on a slope the ground can be on which a rider is set down. */
    private static final double SET_DOWN_BLOCKS = 6.0;

    /** A player on top of a moving vehicle is behind it on the server, by up to this way. */
    private static final double ON_TOP_SEARCH_BLOCKS = 48.0;

    private static final int DRIVER_SEAT = 0;

    private static final Identifier VIEW = Constants.modLoc("vehicle_view");

    private static final String STALLED = "message.projectnublar.vehicle.stalled";

    /** The same for a vehicle with no winch of its own. */
    private static final String STALLED_NO_WINCH = STALLED + ".no_winch";

    private VehicleRiders() {
        throw new AssertionError("No instances");
    }

    /**
     * Looks after the riders, the players on the deck, the players who come back to the game and
     * the dot of the parked vehicle. Server side, once per tick, before the vehicle moves.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        if (!(vehicle.level() instanceof ServerLevel level)) {
            return;
        }
        List<Entity> riders = vehicle.getPassengers();
        for (int i = 0; i < riders.size(); i++) {
            setOutsideView(vehicle, riders.get(i));
        }
        if (!vehicle.savedSeats.isEmpty()) {
            List<ServerPlayer> players = level.players();
            for (int i = 0; i < players.size(); i++) {
                seatAgain(vehicle, players.get(i));
            }
        }
        VehicleDeck.tick(vehicle, level);
        vehicle.riders.dot.tick(vehicle, level);
    }

    // ---- Getting in and out ----

    /** Called on the server when somebody has got into a vehicle, in whatever way. */
    static void gotIn(VehicleEntity vehicle, Entity rider) {
        // The vehicle is not parked any more; whoever gets out last has its next dot.
        vehicle.dotOwner = null;
        setOutsideView(vehicle, rider);
    }

    /**
     * Called on the server when somebody has got out, before he has a place to stand on.
     *
     * @param seat the seat that he had; -1 for a rider whose seat has another rider already
     */
    static void gotOut(VehicleEntity vehicle, Entity rider, int seat) {
        State state = vehicle.riders;
        if (seat != SavedSeats.NONE) {
            state.lastSeat = seat;
        }
        if (rider instanceof LivingEntity living) {
            AttributeInstance distance = living.getAttribute(Attributes.CAMERA_DISTANCE);
            if (distance != null) {
                distance.removeModifier(VIEW);
            }
        }
        VehicleDeck.spare(vehicle, rider);
        boolean byHimself = rider.isAlive() && !vehicle.isRemoved() && !state.leavesTheGame;
        if (byHimself && rider instanceof Player) {
            vehicle.dotOwner = rider.getUUID();
        }
    }

    /**
     * Returns where a rider stands after he got out: beside his seat, clear of the vehicle, else on
     * the next side that has room. Vanilla asks when he has left his seat already.
     *
     * @param vehicle the vehicle that he leaves
     * @param rider the rider
     */
    public static Vec3 exitPlace(VehicleEntity vehicle, LivingEntity rider) {
        if (vehicle.travelling) {
            // He sits in the vehicle again on the other side of the portal.
            return rider.position();
        }
        List<VehicleSpec.Point> seats = vehicle.spec().seats();
        VehicleSpec.Point seat = seats.get(vehicle.riders.lastSeat);
        return placeBeside(vehicle, rider, seat.forward(), seat.left());
    }

    /**
     * Puts a rider who gets out beside the vehicle, also where it stands in a portal. Vanilla asks
     * no vehicle in a portal for a place and leaves him where he sat. On a trip through the portal
     * nobody gets out, so vanilla does all of that itself.
     *
     * @param left the entity that he has left
     * @param rider the rider, on the server
     * @return whether he has his place now
     */
    public static boolean standBeside(Entity left, LivingEntity rider) {
        if (!(left instanceof VehicleEntity vehicle)
                || vehicle.isRemoved()
                || vehicle.travelling
                || rider.isRemoved()) {
            return false;
        }
        Vec3 place = exitPlace(vehicle, rider);
        rider.dismountTo(place.x, place.y, place.z);
        return true;
    }

    /**
     * Returns a free place level with a point on the vehicle, on the side of that point. A side
     * with nothing to stand on, or with lava, is taken only when no other one is left.
     */
    private static Vec3 placeBeside(
            VehicleEntity vehicle, LivingEntity who, double forward, double left) {
        ExitSide.Body body = bodyOf(vehicle.spec());
        AABB box = who.getLocalBoundsForPose(Pose.STANDING);
        double half = box.getXsize() / 2.0;
        ExitSide side = ExitSide.TOP;
        if (vehicle.onGround()) {
            side =
                    ExitSide.choose(
                            left,
                            candidate -> {
                                Vec3 at = place(vehicle, candidate, forward, body, half);
                                return hasRoom(vehicle, who, box, candidate, at)
                                        && hasFooting(who, box.move(at));
                            });
        }
        if (side == ExitSide.TOP) {
            side =
                    ExitSide.choose(
                            left,
                            candidate -> {
                                Vec3 at = place(vehicle, candidate, forward, body, half);
                                return hasRoom(vehicle, who, box, candidate, at);
                            });
        }
        if (side != ExitSide.TOP) {
            Vec3 place = place(vehicle, side, forward, body, half);
            return vehicle.onGround() ? setDown(who, box, place) : place;
        }

        // Vanilla's place on top, but never inside the closed roof. Under a low ceiling he stays
        // where he sat: with his head in the ceiling he would choke.
        double top =
                Math.max(
                        vehicle.getBoundingBox().maxY,
                        vehicle.getY() + vehicle.spec().topAt(0.0, vehicle.coversRiders()));
        Vec3 place = new Vec3(vehicle.getX(), top, vehicle.getZ());
        return DismountHelper.canDismountTo(who.level(), who, box.move(place))
                ? place
                : who.position();
    }

    private static Vec3 place(
            VehicleEntity vehicle,
            ExitSide side,
            double seatForward,
            ExitSide.Body body,
            double half) {
        float yaw = vehicle.getYRot();
        double forward = side.forward(seatForward, body, half, yaw);
        double left = side.left(body, half, yaw);
        return new Vec3(
                vehicle.getX() + VehicleSpec.offsetX(forward, left, yaw),
                vehicle.getY(),
                vehicle.getZ() + VehicleSpec.offsetZ(forward, left, yaw));
    }

    /** Whether he can stand at a place beside the vehicle, with no block on the way to it. */
    private static boolean hasRoom(
            VehicleEntity vehicle, LivingEntity who, AABB standing, ExitSide side, Vec3 place) {
        AABB box = standing.move(place);
        return DismountHelper.canDismountTo(who.level(), who, box)
                && who.level().noCollision(who, box)
                && isWayFree(vehicle, who, box, side, place);
    }

    /**
     * Whether no block stands between the side of the body and a place beside it: a pane, a closed
     * door or a fence is thinner than that gap. What he can step over does not count.
     */
    private static boolean isWayFree(
            VehicleEntity vehicle, LivingEntity who, AABB box, ExitSide side, Vec3 place) {
        VehicleSpec spec = vehicle.spec();
        float yaw = vehicle.getYRot();
        double x = place.x - vehicle.getX();
        double z = place.z - vehicle.getZ();
        double outOfTheBody =
                switch (side) {
                    case LEFT -> VehicleSpec.leftOf(x, z, yaw) - spec.bodyWidth() / 2.0;
                    case RIGHT -> -VehicleSpec.leftOf(x, z, yaw) - spec.bodyWidth() / 2.0;
                    case TAIL -> spec.tail() - VehicleSpec.forwardOf(x, z, yaw);
                    case NOSE -> VehicleSpec.forwardOf(x, z, yaw) - spec.nose();
                    case TOP -> 0.0;
                };
        double ahead = side == ExitSide.TAIL ? 1.0 : side == ExitSide.NOSE ? -1.0 : 0.0;
        double left = side == ExitSide.RIGHT ? 1.0 : side == ExitSide.LEFT ? -1.0 : 0.0;
        double backX = VehicleSpec.offsetX(ahead, left, yaw);
        double backZ = VehicleSpec.offsetZ(ahead, left, yaw);
        // Until he touches the body. At a slant his box reaches further than half its width.
        double back = outOfTheBody - box.getXsize() / 2.0 * (Math.abs(backX) + Math.abs(backZ));
        AABB overSteps = box.setMinY(Math.min(box.minY + who.maxUpStep(), box.maxY));
        for (double way = back; way > 0.0; way -= box.getXsize()) {
            AABB onTheWay = overSteps.move(backX * way, 0.0, backZ * way);
            if (!who.level().noBlockCollision(who, onTheWay)) {
                return false;
            }
        }
        return true;
    }

    /** Whether there is ground or water not far below a place, and no lava above it. */
    private static boolean hasFooting(LivingEntity who, AABB box) {
        double depth = depthOfGround(who, box);
        AABB downToTheGround = box.expandTowards(0.0, -depth, 0.0);
        Level level = who.level();
        return !holds(level, downToTheGround, FluidTags.LAVA)
                && (depth < SET_DOWN_BLOCKS || holds(level, downToTheGround, FluidTags.WATER));
    }

    /** Returns how far a box is above the ground; {@link #SET_DOWN_BLOCKS} when that is deeper. */
    private static double depthOfGround(LivingEntity who, AABB box) {
        Vec3 down = new Vec3(0.0, -SET_DOWN_BLOCKS, 0.0);
        Level level = who.level();
        return -Entity.collideBoundingBox(
                        who,
                        down,
                        box,
                        level,
                        level.getEntityCollisions(who, box.expandTowards(down)))
                .y;
    }

    private static boolean holds(Level level, AABB box, TagKey<Fluid> fluid) {
        return BlockPos.betweenClosedStream(box)
                .anyMatch(pos -> level.getFluidState(pos).is(fluid));
    }

    /**
     * Lowers a place to the ground: a vehicle on a slope hangs over it with one end. Where the
     * ground is too deep, or under water or lava, he falls or swims by himself.
     */
    private static Vec3 setDown(LivingEntity who, AABB standing, Vec3 place) {
        AABB box = standing.move(place);
        double depth = depthOfGround(who, box);
        boolean dry = !who.level().containsAnyLiquid(box.expandTowards(0.0, -depth, 0.0));
        return depth < SET_DOWN_BLOCKS && dry ? place.subtract(0.0, depth, 0.0) : place;
    }

    private static ExitSide.Body bodyOf(VehicleSpec spec) {
        double foremost = Double.NEGATIVE_INFINITY;
        double rearmost = Double.POSITIVE_INFINITY;
        double outermost = 0.0;
        double largest = 0.0;
        for (VehicleSpec.Section section : spec.sections()) {
            foremost = Math.max(foremost, section.forward());
            rearmost = Math.min(rearmost, section.forward());
            outermost = Math.max(outermost, Math.abs(section.left()));
            largest = Math.max(largest, section.size());
        }
        return new ExitSide.Body(
                spec.nose(),
                spec.tail(),
                spec.width() / 2.0,
                foremost,
                rearmost,
                outermost,
                largest / 2.0);
    }

    // ---- Leaving the game and coming back ----

    /**
     * Puts a player who leaves the game beside the vehicle that he rides or stands on, before he is
     * saved. The vehicle stays in the park, and a rider keeps his saved seat in it.
     */
    static void leave(ServerPlayer player) {
        if (player.getVehicle() instanceof VehicleEntity vehicle) {
            leaveSeat(player, vehicle);
            return;
        }
        VehicleEntity below = vehicleUnder(player);
        if (below != null) {
            Vec3 place = besideWhereHeIs(below, player);
            player.snapTo(place.x, place.y, place.z);
            player.resetFallDistance();
        }
    }

    private static Vec3 besideWhereHeIs(VehicleEntity vehicle, ServerPlayer player) {
        double x = player.getX() - vehicle.getX();
        double z = player.getZ() - vehicle.getZ();
        float yaw = vehicle.getYRot();
        return placeBeside(
                vehicle, player, VehicleSpec.forwardOf(x, z, yaw), VehicleSpec.leftOf(x, z, yaw));
    }

    private static void leaveSeat(ServerPlayer player, VehicleEntity vehicle) {
        int seat = vehicle.seatOf(player);
        vehicle.riders.leavesTheGame = true;
        try {
            player.stopRiding();
        } finally {
            vehicle.riders.leavesTheGame = false;
        }
        if (seat == DRIVER_SEAT) {
            // Else it rolls on for up to 130 blocks, and he does not find it when he comes back.
            VehicleDrive.corrected(vehicle);
        }
        if (seat != SavedSeats.NONE && player.isAlive()) {
            // Getting out has just taken him off the list.
            VehicleSeats.saveSeat(vehicle, player.getUUID(), seat);
        }
    }

    private static @Nullable VehicleEntity vehicleUnder(ServerPlayer player) {
        for (VehicleEntity vehicle : vehiclesNear(player, ON_TOP_SEARCH_BLOCKS)) {
            if (VehicleDeck.isOnBoard(vehicle, player)) {
                return vehicle;
            }
        }
        return null;
    }

    private static List<VehicleEntity> vehiclesNear(ServerPlayer player, double blocks) {
        return player.level()
                .getEntitiesOfClass(
                        VehicleEntity.class,
                        player.getBoundingBox().inflate(blocks),
                        Entity::isAlive);
    }

    /**
     * Gives a player who joins the game his seat back at once, when its vehicle is there already.
     * Else the vehicle finds him in its own tick ({@link #seatAgain}).
     */
    static void comeBack(ServerPlayer player) {
        // The way from the place of the longest vehicle to its tail comes on top.
        for (VehicleEntity vehicle :
                vehiclesNear(player, SEAT_BLOCKS + VehicleSpec.TRUCK.length())) {
            seatAgain(vehicle, player);
            if (player.isPassenger()) {
                return;
            }
        }
    }

    /**
     * Seats a player who has a saved seat in a vehicle and has just joined the game beside it. When
     * somebody else sits there, or when he has joined elsewhere, he loses that seat for good.
     */
    private static void seatAgain(VehicleEntity vehicle, ServerPlayer player) {
        UUID uuid = player.getUUID();
        int seat = vehicle.savedSeats.seatOf(uuid);
        if (seat == SavedSeats.NONE || player.getVehicle() == vehicle) {
            return;
        }
        boolean justJoined = player.tickCount <= LOOKS_FOR_SEAT_TICKS;
        if (justJoined && !isBeside(vehicle, player)) {
            return;
        }
        if (justJoined && canSitDown(vehicle, seat, player)) {
            vehicle.setRider(seat, player);
        }
        if (player.getVehicle() == vehicle) {
            return;
        }
        vehicle.savedSeats.forget(uuid);
        if (justJoined && VehicleContacts.isInBody(vehicle, player)) {
            // The server went down while he sat here, so vanilla has saved him inside the vehicle.
            Vec3 place = besideWhereHeIs(vehicle, player);
            player.teleportTo(place.x, place.y, place.z);
        }
    }

    private static boolean canSitDown(VehicleEntity vehicle, int seat, ServerPlayer player) {
        return player.isAlive()
                && !player.isSpectator()
                && !player.isPassenger()
                && vehicle.riderId(seat) == VehicleEntity.NO_RIDER;
    }

    /** Whether a player is near to the outline of a vehicle, whose place is not in its middle. */
    private static boolean isBeside(VehicleEntity vehicle, ServerPlayer player) {
        VehicleSpec spec = vehicle.spec();
        float yaw = vehicle.getYRot();
        double x = player.getX() - vehicle.getX();
        double z = player.getZ() - vehicle.getZ();
        double forward = VehicleSpec.forwardOf(x, z, yaw);
        double left = VehicleSpec.leftOf(x, z, yaw);
        double half = spec.width() / 2.0;
        double ahead = forward - Math.clamp(forward, spec.tail(), spec.nose());
        double aside = left - Math.clamp(left, -half, half);
        double up = player.getY() - vehicle.getY();
        return ahead * ahead + aside * aside + up * up <= SEAT_BLOCKS * SEAT_BLOCKS;
    }

    // ---- Deep water ----

    /**
     * Tells the riders that deep water has stopped the engine, and what gets the vehicle out. On
     * the client it does nothing.
     *
     * @param vehicle the vehicle whose engine stalls in this tick
     */
    static void engineStalled(VehicleEntity vehicle) {
        String text = vehicle.spec().winchPoint() == null ? STALLED_NO_WINCH : STALLED;
        for (Entity rider : vehicle.getPassengers()) {
            if (rider instanceof Player player) {
                VehicleBuild.tell(player, Component.translatable(text));
            }
        }
    }

    // ---- Harm ----

    /**
     * Hurts the riders when a vehicle has come down from high up: a share of the damage that
     * vanilla gives for the same fall on foot. The vehicle takes nothing.
     *
     * @param vehicle the vehicle, which stands again
     * @param blocks how far it fell
     */
    public static void fell(VehicleEntity vehicle, double blocks) {
        VehicleHandling.Air air = vehicle.kind().handling().air();
        if (blocks <= air.fallSafeBlocks()) {
            return;
        }
        float share = (float) air.fallDamageShare();
        DamageSource fall = vehicle.damageSources().fall();
        for (Entity rider : vehicle.getPassengers()) {
            rider.causeFallDamage(blocks, share, fall);
        }
    }

    /**
     * Returns whether damage may reach a creature. A closed roof stops bites, punches and melee
     * weapons from outside, with a dull thud.
     */
    static boolean allowDamage(LivingEntity victim, DamageSource source) {
        if (!(victim.getVehicle() instanceof VehicleEntity vehicle)
                || !(victim.level() instanceof ServerLevel)) {
            return true;
        }
        Entity attacker = source.getDirectEntity();
        CoverRule.Attack attack =
                new CoverRule.Attack(
                        source.is(VehicleInit.STOPPED_BY_ROOF),
                        attacker instanceof LivingEntity,
                        attacker != null && attacker.getVehicle() == vehicle);
        if (!CoverRule.stops(vehicle.coversRiders(), attack)) {
            return true;
        }
        VehicleNoise.thud(vehicle);
        return false;
    }

    // ---- Items and view ----

    /**
     * Returns whether a player may pick up an item; a rider reaches only what lies at his seat, not
     * what the nose or the tail of his vehicle passes over.
     *
     * @param player the player who touches the item
     * @param item the item
     */
    public static boolean mayPickUp(Player player, ItemEntity item) {
        if (!(player.getVehicle() instanceof VehicleEntity vehicle)) {
            return true;
        }
        Vec3 seat = VehicleSeats.seatPoint(vehicle, player);
        double x = item.getX() - vehicle.getX() - seat.x;
        double z = item.getZ() - vehicle.getZ() - seat.z;
        return x * x + z * z <= PICK_UP_BLOCKS * PICK_UP_BLOCKS;
    }

    /**
     * Moves the outside view of a rider so far away that he sees the whole vehicle. Called in each
     * tick, so a changed config reaches him while he sits; a dead rider has his own view again.
     */
    private static void setOutsideView(VehicleEntity vehicle, Entity rider) {
        if (!(rider instanceof LivingEntity living)) {
            return;
        }
        AttributeInstance distance = living.getAttribute(Attributes.CAMERA_DISTANCE);
        if (distance == null) {
            return;
        }
        if (living.isDeadOrDying()) {
            distance.removeModifier(VIEW);
            return;
        }
        double wanted = vehicle.kind().handling().extras().cameraDistance();
        double added = wanted - distance.getBaseValue();
        AttributeModifier present = distance.getModifier(VIEW);
        if (present == null || present.amount() != added) {
            distance.addOrUpdateTransientModifier(
                    new AttributeModifier(VIEW, added, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** What this class keeps for one vehicle, in the field {@code riders} of the vehicle. */
    static final class State {
        /** The dot on the locator bar of the player who got out last. */
        final VehicleDot dot = new VehicleDot();

        /** The seat of the rider who gets out: vanilla asks for his exit when he has left it. */
        int lastSeat;

        /** True while a rider gets out because he leaves the game. */
        private boolean leavesTheGame;
    }
}
