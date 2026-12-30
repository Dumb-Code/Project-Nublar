package net.dumbcode.projectnublar.entity.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.rule.DeckCarry;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Who stands on a vehicle: on the truck's deck, on a hood or on a roof. Players, animals and
 * dinosaurs ride along; everybody else, and an item, stays behind when the vehicle drives off.
 *
 * <p>A player's own client moves him, so his client carries him along ({@link #carry}), and the
 * server only takes his word: it does not kick him for flying, does not stop him at the body of the
 * vehicle, and throws him off when the vehicle leans too far. He sees the vehicle some ticks late
 * and his moves need some more, so on the server he is always behind the vehicle. That is why the
 * server remembers where the vehicle was.
 *
 * <p>An animal moves on the server, so the server carries it, by the same rules ({@link
 * #carryAnimals}), and tells its place on the vehicle to whoever sees it. A client has the animal
 * itself some ticks late, too.
 */
public final class VehicleDeck {
    /** Feet this near to the top of the body stand on it, in blocks. */
    private static final double STANDS_WITHIN_BLOCKS = 0.1;

    /**
     * Somebody who rides along is looked for this deep in the body too, in blocks: on a slope it
     * rises into him between two ticks. The tops of one vehicle are further apart than that.
     */
    private static final double SUNK_BLOCKS = 0.5;

    /**
     * Up to this height above the vehicle a jump on it still belongs to it, in blocks. On a steep
     * way down the vehicle sinks away under a jump by 6 blocks.
     */
    private static final double JUMP_BLOCKS = 8.0;

    /** Vanilla pulls somebody who stands down by this in each tick, in blocks. */
    private static final double PULL_OF_ONE_TICK = -0.0784;

    /**
     * The boxes of the body are stored with rounded sizes. A player who is carried at the exact
     * height of the top could hit the rounded edge of the next box, so he goes a hair above it.
     */
    private static final double ABOVE_THE_EDGES = 1.0E-6;

    /** A player further off than this, in blocks, needs no exact look. */
    private static final double NEAR_BLOCKS = 48.0;

    /** For how long the server remembers the vehicle, and that somebody stood on it. */
    private static final int MEMORY_TICKS = 20;

    /** The ground under the wheels is read once in this many ticks, while somebody is on top. */
    private static final int TILT_CHECK_TICKS = 5;

    private static final double THROW_OFF_DEGREES = 30.0;

    /** A roll below this says nothing about the side to which somebody slides. */
    private static final double LEANS_FROM_DEGREES = 5.0;

    /** How fast the vehicle throws somebody to its side and up, in blocks per tick. */
    private static final double THROW_ASIDE = 0.45;

    private static final double THROW_UP = 0.3;

    /** For how long a vehicle does not hit somebody whom it threw off or who has got out. */
    private static final int IMMUNE_TICKS = 20;

    private static final double TICKS_PER_SECOND = 20.0;

    /** Vanilla's animals; a dinosaur is one of them. */
    private static final EntityTypeTest<Entity, Animal> ANIMALS =
            EntityTypeTest.forClass(Animal.class);

    /** A player's word for his place on the vehicle fits his moves within this, in blocks. */
    private static final double WORD_WITHIN_BLOCKS = 2.0;

    /** On a vehicle that stands both are the same place, but for a hair. */
    private static final double WORD_AT_REST_WITHIN_BLOCKS = 0.5;

    /**
     * For so long other clients draw him on the vehicle after the last word ({@code DeckPlace}).
     */
    private static final int SHOWN_TICKS = 40;

    /** Others see an animal move on the vehicle from this way on, in blocks: as for a player. */
    private static final double TELLS_FROM_BLOCKS = 0.02;

    /** While it stands still, its place is told once in this many ticks. */
    private static final int TELLS_AGAIN_TICKS = 20;

    /** So far his feet can be beside the outline while he still stands on it, in blocks. */
    private static final double BESIDE_OUTLINE_BLOCKS = 0.6;

    /**
     * Half the width of a player, and some room more: the vehicle has turned a little since his
     * client has told his place, so somebody at an edge can seem to stand beside it.
     */
    private static final double WORD_HALF_WIDTH = 0.6;

    private VehicleDeck() {
        throw new AssertionError("No instances");
    }

    // ---- Who is on top ----

    /**
     * Returns whether an entity stands on top of a vehicle, as nobody's rider. Its feet are on the
     * top of the body, as the body was before the move of this tick. The server also takes a place
     * where the vehicle was up to a second ago, because a player's client sees it late. But not for
     * somebody who falls there: he counts only when the vehicle is still under him, or when he has
     * stood on it a moment ago.
     *
     * @param entity the entity
     * @param vehicle the vehicle
     */
    public static boolean standsOn(Entity entity, VehicleEntity vehicle) {
        if (!canBeOnTop(entity, vehicle)) {
            return false;
        }
        if (vehicle.level().isClientSide()) {
            return VehicleClientHooks.isDrawnOn.test(entity, vehicle)
                    || heightBefore(entity, vehicle, STANDS_WITHIN_BLOCKS) <= STANDS_WITHIN_BLOCKS;
        }
        return isUnder(entity, vehicle, STANDS_WITHIN_BLOCKS, STANDS_WITHIN_BLOCKS)
                || ((entity.onGround() || ridesOnTop(vehicle, entity))
                        && vehicle.deck.wasUnder(
                                entity, vehicle, STANDS_WITHIN_BLOCKS, STANDS_WITHIN_BLOCKS));
    }

    /**
     * Returns whether somebody stands on a vehicle, or jumps on it after he has stood there a
     * moment ago. Server side.
     */
    static boolean isOnBoard(VehicleEntity vehicle, ServerPlayer player) {
        return standsOn(player, vehicle) || jumpsOn(vehicle, player);
    }

    private static boolean jumpsOn(VehicleEntity vehicle, ServerPlayer player) {
        return ridesOnTop(vehicle, player)
                && canBeOnTop(player, vehicle)
                && (isUnder(player, vehicle, SUNK_BLOCKS, JUMP_BLOCKS)
                        || vehicle.deck.wasUnder(player, vehicle, SUNK_BLOCKS, JUMP_BLOCKS));
    }

    private static boolean canBeOnTop(Entity entity, VehicleEntity vehicle) {
        return entity != vehicle
                && entity.getVehicle() != vehicle
                && !(entity instanceof VehicleSectionEntity)
                && Math.abs(entity.getX() - vehicle.getX()) <= NEAR_BLOCKS
                && Math.abs(entity.getZ() - vehicle.getZ()) <= NEAR_BLOCKS;
    }

    /**
     * Returns whether a vehicle does not hit an entity: somebody who stands or stood on it a moment
     * ago, whom it has just thrown off, or who has just got out.
     *
     * @param vehicle the vehicle, on the server
     * @param target the entity
     */
    public static boolean immune(VehicleEntity vehicle, Entity target) {
        Guest guest = vehicle.deck.guest(target.getId());
        long now = vehicle.level().getGameTime();
        return (guest != null && (guest.isSpared(now) || guest.stoodLately(now)))
                || standsOn(target, vehicle);
    }

    /**
     * Returns whether the server lets a player pass through the body of a vehicle, because he rides
     * along on top of it. His own client stops him at the body where he sees it.
     */
    static boolean ridesOnTop(VehicleEntity vehicle, Entity entity) {
        if (vehicle.deck.guests.isEmpty() || !(entity instanceof ServerPlayer)) {
            return false;
        }
        Guest guest = vehicle.deck.guest(entity.getId());
        return guest != null && guest.stoodLately(vehicle.level().getGameTime());
    }

    /**
     * As {@link #ridesOnTop}, and also for somebody who rides on the other one of two vehicles that
     * are fixed together ({@link VehicleLashing}): on the server both are ahead of him.
     */
    static boolean ridesOnTopOfEither(VehicleEntity vehicle, Entity entity) {
        if (!(entity instanceof ServerPlayer)) {
            return false;
        }
        VehicleEntity carrier = VehicleLashing.carrier(vehicle);
        VehicleEntity other = carrier == null ? VehicleLashing.load(vehicle) : carrier;
        return ridesOnTop(vehicle, entity) || (other != null && ridesOnTop(other, entity));
    }

    /** Keeps a vehicle from hitting somebody for a second: he gets out beside the rolling car. */
    static void spare(VehicleEntity vehicle, Entity entity) {
        vehicle.deck.spare(entity.getId(), vehicle.level().getGameTime());
    }

    /**
     * Returns whether the top of a vehicle is under an entity now.
     *
     * @param deepest how far the top can be above its feet
     * @param highest how far its feet can be above the top
     */
    private static boolean isUnder(
            Entity entity, VehicleEntity vehicle, double deepest, double highest) {
        return heightAbove(
                        entity,
                        vehicle,
                        vehicle.getX(),
                        vehicle.getY(),
                        vehicle.getZ(),
                        vehicle.getYRot(),
                        deepest)
                <= highest;
    }

    /** {@link #heightAbove} with the vehicle where it was before the move of this tick. */
    private static double heightBefore(Entity entity, VehicleEntity vehicle, double deepest) {
        return heightAbove(
                entity, vehicle, vehicle.xo, vehicle.yo, vehicle.zo, vehicle.yRotO, deepest);
    }

    /** {@link #heightAbove} with the vehicle at the start of a way. */
    private static double heightBefore(
            Entity entity, VehicleEntity vehicle, Way way, double deepest) {
        DeckCarry.Pose from = way.from();
        return heightAbove(
                entity,
                vehicle,
                from.x(),
                way.fromY(),
                from.z(),
                (float) from.yawDegrees(),
                deepest);
    }

    /**
     * Returns how high the feet of an entity are above the top of the body under them, with the
     * vehicle at some place; infinity when no part of the body is under them.
     *
     * @param deepest a top that is up to this far above his feet still counts as under them
     */
    private static double heightAbove(
            Entity entity,
            VehicleEntity vehicle,
            double x,
            double y,
            double z,
            float yawDegrees,
            double deepest) {
        return heightOverBody(
                vehicle,
                entity.getX() - x,
                entity.getY() - y,
                entity.getZ() - z,
                entity.getBbWidth() / 2.0,
                yawDegrees,
                deepest);
    }

    /**
     * Returns how high a place is above the top of the body under it; infinity when no part of the
     * body is under it.
     *
     * @param x blocks to the east of the vehicle's place
     * @param y blocks above it
     * @param z blocks to the south of it
     * @param half half the width of whoever stands there
     * @param deepest a top that is up to this far above the place still counts as under it
     */
    private static double heightOverBody(
            VehicleEntity vehicle,
            double x,
            double y,
            double z,
            double half,
            float yawDegrees,
            double deepest) {
        double yaw = Math.toRadians(yawDegrees);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        boolean closedRoof = vehicle.coversRiders();
        List<VehicleSpec.Section> sections = vehicle.spec().sections();
        double lowest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < sections.size(); i++) {
            VehicleSpec.Section section = sections.get(i);
            double reach = section.size() / 2.0 + half;
            double east = section.left() * cos - section.forward() * sin;
            double south = section.left() * sin + section.forward() * cos;
            double height = y - section.top(closedRoof);
            if (Math.abs(x - east) < reach
                    && Math.abs(z - south) < reach
                    && height >= -deepest
                    && height < lowest) {
                lowest = height;
            }
        }
        return lowest;
    }

    // ---- Riding along: the side that moves whoever stands there ----

    /**
     * What a vehicle did in one tick.
     *
     * @param from the flat place before it
     * @param fromY the height before it
     * @param to the flat place after it
     * @param climb the way upward, in blocks
     */
    private record Way(DeckCarry.Pose from, double fromY, DeckCarry.Pose to, double climb) {}

    /**
     * Carries a player along with what a vehicle did in this tick, when he stands on it or jumps on
     * it. Called after both have ticked, on the side that moves the player. He moves as on foot, so
     * a low gate stops him while the vehicle drives on.
     *
     * @param player the player
     * @param vehicle the vehicle, which has ticked already
     * @param wasOn whether this vehicle carried him in the tick before; only then a jump counts
     * @return whether he is on it, so that the next call for this vehicle says {@code wasOn}
     */
    public static boolean carry(Player player, VehicleEntity vehicle, boolean wasOn) {
        if (player.isSpectator()
                || player.getAbilities().flying
                || player.isPassenger()
                || !canBeOnTop(player, vehicle)) {
            return false;
        }
        Way way =
                new Way(
                        new DeckCarry.Pose(vehicle.xo, vehicle.zo, vehicle.yRotO),
                        vehicle.yo,
                        new DeckCarry.Pose(vehicle.getX(), vehicle.getZ(), vehicle.getYRot()),
                        vehicle.getY() - vehicle.yo);
        return carry(player, vehicle, way, wasOn);
    }

    /** Carries a player or an animal along with a way of a vehicle: the rules for both. */
    private static boolean carry(LivingEntity who, VehicleEntity vehicle, Way way, boolean wasOn) {
        double height = heightBefore(who, vehicle, way, wasOn ? SUNK_BLOCKS : STANDS_WITHIN_BLOCKS);
        if (height > JUMP_BLOCKS) {
            return false;
        }

        DeckCarry.Step step = DeckCarry.of(way.from(), way.to(), who.getX(), who.getZ());
        double climb = way.climb();
        Vec3 own = who.getDeltaMovement();
        // Whom the vehicle has thrown off, it does not catch again when it climbs after him.
        boolean ridesAlong = wasOn && !DeckCarry.fliesAlong(own.x, own.z, step);
        boolean stands =
                Math.abs(height) <= STANDS_WITHIN_BLOCKS
                        || (ridesAlong && comesUpTo(height, climb, own.y));
        if (!stands && !(ridesAlong && isInAJump(who))) {
            return false;
        }

        boolean lifts = stands && (climb != 0.0 || height < -ABOVE_THE_EDGES);
        if (step.x() != 0.0 || step.z() != 0.0 || lifts) {
            // Who stands comes onto the top as it is now: when the vehicle climbs before he moves,
            // he has sunk into it a little.
            double rise = stands ? climb - height + ABOVE_THE_EDGES : 0.0;
            // Not SELF: that would hold a sneaking player back at each edge that he comes near to.
            who.move(MoverType.SHULKER, new Vec3(step.x(), rise, step.z()));
            if (stands) {
                // Vanilla counts a move that ends so close above the top as one through the air.
                who.setOnGround(true);
            }
        }
        if (stands && own.y < PULL_OF_ONE_TICK) {
            // Else his fall would grow from tick to tick when he moves after the vehicle: there is
            // nothing under his feet then, because it has gone ahead or has risen into him.
            who.setDeltaMovement(own.x, PULL_OF_ONE_TICK, own.z);
        }
        turn(who, (float) Mth.wrapDegrees(way.to().yawDegrees() - way.from().yawDegrees()));
        return true;
    }

    /** Whether the top of the vehicle has come up to somebody who rides along, or past his feet. */
    private static boolean comesUpTo(double height, double climb, double ownRise) {
        return height < Math.max(climb, 0.0) + (ownRise <= 0.0 ? STANDS_WITHIN_BLOCKS : 0.0);
    }

    /** A bird or a bee that has taken off has no gravity: it flies, and the vehicle leaves it. */
    private static boolean isInAJump(LivingEntity who) {
        return !who.onGround()
                && !who.isNoGravity()
                && !who.isInWater()
                && !who.onClimbable()
                && !who.isFallFlying();
    }

    private static void turn(LivingEntity who, float degrees) {
        if (degrees == 0.0F) {
            return;
        }
        who.setYHeadRot(who.getYHeadRot() + degrees);
        who.setYBodyRot(who.yBodyRot + degrees);
        if (who instanceof Dinosaur dinosaur) {
            // It takes no other yaw than that of its own walk, and this turn is none.
            dinosaur.turnWithDeck(degrees);
        } else {
            who.setYRot(who.getYRot() + degrees);
        }
    }

    // ---- Riding along: the animals, on the server ----

    /**
     * Carries the animals and the dinosaurs on top along with what a vehicle did since the last
     * call. Server side, at the end of each tick of the vehicle: the moves of a driver's client
     * come between two ticks, and so they count too. A vehicle that did not move looks for nobody.
     *
     * <p>A vehicle that is fixed on its deck has its way from it, so that one comes first, in the
     * same tick. Whoever goes along with it does not go along with the deck below it too.
     *
     * @param vehicle the vehicle
     */
    static void carryAnimals(VehicleEntity vehicle) {
        VehicleEntity load = VehicleLashing.load(vehicle);
        if (load != null) {
            carryAnimals(load);
        }
        Way way = vehicle.deck.wayOfThisTick(vehicle);
        if (!(vehicle.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        if (way != null) {
            State state = vehicle.deck;
            List<Animal> near = state.animals;
            state.animalSearches++;
            level.getEntities(ANIMALS, overTheTops(vehicle, way), VehicleDeck::isCarried, near);
            for (int i = 0; i < near.size(); i++) {
                Animal animal = near.get(i);
                if (load == null || !load.deck.hasCarried(animal, now)) {
                    carryAnimal(vehicle, animal, way, now);
                }
            }
            near.clear();
        }
        tellOfAnimals(vehicle, level, way != null, now);
    }

    /** Nobody who rides something, and no animal that the client of its rider moves. */
    private static boolean isCarried(Animal animal) {
        return !animal.isPassenger() && animal.isLocalInstanceAuthoritative();
    }

    private static void carryAnimal(VehicleEntity vehicle, Animal animal, Way way, long now) {
        State state = vehicle.deck;
        Guest guest = state.guest(animal.getId());
        if (guest != null && guest.isSpared(now)) {
            // Just thrown off, or just got out.
            return;
        }
        boolean wasOn = guest != null && guest.stoodLately(now);
        if (isHeldByBlock(vehicle, animal, way)
                || (!wasOn && isHeldByAnother(vehicle, animal, way))
                || !carry(animal, vehicle, way, wasOn)) {
            return;
        }
        Guest rider = state.guestFor(animal.getId());
        rider.stoodAt = now;
        rider.isAnimal = true;
        // The way down of the vehicle is no fall of its own.
        animal.resetFallDistance();
        if (tilt(vehicle, now) > THROW_OFF_DEGREES) {
            state.spare(animal.getId(), now);
            animal.setDeltaMovement(throwOf(vehicle, animal));
            animal.setOnGround(false);
            animal.needsSync = true;
        }
    }

    /**
     * Returns whether a block holds an animal that stands on a vehicle, such as the edge of a dock,
     * because only the edge of the animal is over the vehicle. It counts also for one that has just
     * walked off the vehicle.
     */
    private static boolean isHeldByBlock(VehicleEntity vehicle, Animal animal, Way way) {
        if (heightBefore(animal, vehicle, way, STANDS_WITHIN_BLOCKS) > STANDS_WITHIN_BLOCKS) {
            // It does not stand on this one either.
            return false;
        }
        DeckCarry.Pose from = way.from();
        double middle =
                heightOverBody(
                        vehicle,
                        animal.getX() - from.x(),
                        animal.getY() - way.fromY(),
                        animal.getZ() - from.z(),
                        0.0,
                        (float) from.yawDegrees(),
                        STANDS_WITHIN_BLOCKS);
        return middle > STANDS_WITHIN_BLOCKS
                && !animal.level().noBlockCollision(animal, underTheFeetOf(animal));
    }

    private static AABB underTheFeetOf(Animal animal) {
        AABB box = animal.getBoundingBox();
        return box.expandTowards(0.0, -STANDS_WITHIN_BLOCKS, 0.0).setMaxY(box.minY);
    }

    /**
     * Returns whether an animal that does not ride along on a vehicle yet rides on another one that
     * is under it too: the first one keeps it.
     */
    private static boolean isHeldByAnother(VehicleEntity vehicle, Animal animal, Way way) {
        if (heightBefore(animal, vehicle, way, STANDS_WITHIN_BLOCKS) > STANDS_WITHIN_BLOCKS) {
            // It does not stand on this one either.
            return false;
        }
        for (VehicleSectionEntity section :
                animal.level()
                        .getEntitiesOfClass(VehicleSectionEntity.class, underTheFeetOf(animal))) {
            VehicleEntity other = section.parent();
            Guest guest = other == null ? null : other.deck.guest(animal.getId());
            if (other != vehicle && guest != null && guest.isTold) {
                return true;
            }
        }
        return false;
    }

    /**
     * Tells the place of each animal on a vehicle to whoever sees it: when the vehicle first takes
     * it along, when it walks there, once a second, and when it has left the vehicle. On a vehicle
     * that has stopped it stays told until it goes, so that nobody sees it move at the stop.
     */
    private static void tellOfAnimals(
            VehicleEntity vehicle, ServerLevel level, boolean hasMoved, long now) {
        List<Guest> guests = vehicle.deck.guests;
        for (int i = 0; i < guests.size(); i++) {
            Guest guest = guests.get(i);
            if (!guest.isAnimal) {
                continue;
            }
            if (!(level.getEntity(guest.id) instanceof Animal animal)) {
                guest.isTold = false;
                continue;
            }
            boolean rides =
                    hasMoved
                            ? guest.stoodAt == now
                            : guest.isTold && isCarried(animal) && standsOn(animal, vehicle);
            tell(vehicle, level, guest, animal, rides && !guest.isSpared(now), now);
        }
    }

    private static void tell(
            VehicleEntity vehicle,
            ServerLevel level,
            Guest guest,
            Animal animal,
            boolean rides,
            long now) {
        double east = animal.getX() - vehicle.getX();
        double south = animal.getZ() - vehicle.getZ();
        double forward = VehicleSpec.forwardOf(east, south, vehicle.getYRot());
        double left = VehicleSpec.leftOf(east, south, vehicle.getYRot());
        double up = animal.getY() - vehicle.getY();
        // It turns on the vehicle only while it walks there, so its yaw alone is no reason to tell.
        if (rides ? guest.isKnownAt(forward, left, up, now) : !guest.isTold) {
            return;
        }
        guest.isTold = rides;
        guest.toldAt = now;
        guest.toldForward = forward;
        guest.toldLeft = left;
        guest.toldUp = up;
        send(
                level,
                animal,
                new DeckRiderPayload(
                        guest.id,
                        vehicle.getId(),
                        rides,
                        (float) forward,
                        (float) left,
                        (float) up,
                        Mth.wrapDegrees(animal.getYRot() - vehicle.getYRot())));
    }

    private static void send(ServerLevel level, Entity rider, DeckRiderPayload word) {
        level.getChunkSource()
                .sendToTrackingPlayers(rider, new ClientboundCustomPayloadPacket(word));
    }

    /**
     * Puts the animals back on top that have sunk into a vehicle whose solid body has just come.
     * The body is never saved. So after a load of the world an animal that ticks before the vehicle
     * under it has no hold for that time, and it would fall through. Server side.
     *
     * @param vehicle the vehicle, with its body
     */
    static void raiseAnimals(VehicleEntity vehicle) {
        if (!(vehicle.level() instanceof ServerLevel level)) {
            return;
        }
        DeckCarry.Pose here = new DeckCarry.Pose(vehicle.getX(), vehicle.getZ(), vehicle.getYRot());
        AABB space =
                overTheTops(vehicle, new Way(here, vehicle.getY(), here, 0.0))
                        .expandTowards(0.0, -SUNK_BLOCKS, 0.0);
        List<Animal> near = vehicle.deck.animals;
        level.getEntities(ANIMALS, space, VehicleDeck::isCarried, near);
        for (int i = 0; i < near.size(); i++) {
            Animal animal = near.get(i);
            double height =
                    heightAbove(
                            animal,
                            vehicle,
                            vehicle.getX(),
                            vehicle.getY(),
                            vehicle.getZ(),
                            vehicle.getYRot(),
                            SUNK_BLOCKS);
            if (height < -ABOVE_THE_EDGES) {
                Vec3 own = animal.getDeltaMovement();
                animal.setPos(
                        animal.getX(), animal.getY() - height + ABOVE_THE_EDGES, animal.getZ());
                animal.setDeltaMovement(own.x, PULL_OF_ONE_TICK, own.z);
                animal.setOnGround(true);
                animal.resetFallDistance();
            }
        }
        near.clear();
    }

    /** Returns the space over the tops of a body before its move, as high as a jump goes there. */
    private static AABB overTheTops(VehicleEntity vehicle, Way way) {
        double yaw = Math.toRadians(way.from().yawDegrees());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        boolean closedRoof = vehicle.coversRiders();
        List<VehicleSpec.Section> sections = vehicle.spec().sections();
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < sections.size(); i++) {
            VehicleSpec.Section section = sections.get(i);
            double half = section.size() / 2.0;
            double east = section.left() * cos - section.forward() * sin;
            double south = section.left() * sin + section.forward() * cos;
            double top = section.top(closedRoof);
            minX = Math.min(minX, east - half);
            minY = Math.min(minY, top);
            minZ = Math.min(minZ, south - half);
            maxX = Math.max(maxX, east + half);
            maxY = Math.max(maxY, top);
            maxZ = Math.max(maxZ, south + half);
        }
        return new AABB(minX, minY, minZ, maxX, maxY + JUMP_BLOCKS, maxZ)
                .move(way.from().x(), way.fromY(), way.from().z());
    }

    /** Returns how often a vehicle has looked for animals on it since it is there. For a test. */
    public static int animalSearches(VehicleEntity vehicle) {
        return vehicle.deck.animalSearches;
    }

    // ---- Server ----

    /** Looks after the players on top. Server side, once per tick, before the vehicle moves. */
    static void tick(VehicleEntity vehicle, ServerLevel level) {
        State state = vehicle.deck;
        state.remember(vehicle);
        long now = level.getGameTime();
        boolean anybody = false;
        List<ServerPlayer> players = level.players();
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            if (player.isSpectator() || player.getAbilities().flying) {
                continue;
            }
            boolean stands = standsOn(player, vehicle);
            if (stands) {
                state.guestFor(player.getId()).stoodAt = now;
                player.connection.resetFlyingTicks();
                anybody = true;
            }
            if (stands || jumpsOn(vehicle, player)) {
                // Vanilla would add up the whole way down of the vehicle as his own fall, when his
                // client says that he is in the air: in a jump, or when he moves after the vehicle.
                player.resetFallDistance();
            }
        }
        if (anybody && tilt(vehicle, now) > THROW_OFF_DEGREES) {
            throwOff(vehicle, players, now);
        }
        passPlacesOn(vehicle, level, now);
        state.forgetOldGuests(now);
    }

    /**
     * Takes where a player's client has him on a vehicle. In the next tick of the vehicle the last
     * word is checked and goes on to whoever sees him; the words before it cost nothing.
     *
     * @param place the place, as it came from a client that can be changed
     * @param sender the player who sent it
     */
    public static void takePlace(DeckPlacePayload place, ServerPlayer sender) {
        if (sender.level().getEntity(place.vehicleId()) instanceof VehicleEntity vehicle) {
            vehicle.deck.guestFor(sender.getId()).word = place;
        }
    }

    /**
     * Whether a word can be true: he is on that vehicle, the place is on top of it and not inside,
     * and it is where his own moves have brought him. That he has left it counts only when others
     * see him on it.
     */
    private static boolean isTrue(
            DeckPlacePayload word,
            VehicleEntity vehicle,
            Guest guest,
            ServerPlayer player,
            long now) {
        if (!word.rides()) {
            return guest.isShown(now);
        }
        return isOnBoard(vehicle, player)
                && isOnTheOutline(vehicle.spec(), word)
                && vehicle.deck.wasAt(
                        vehicle,
                        new Vec3(word.forward(), word.up(), word.left()),
                        player.position());
    }

    /** Whether a place is over a vehicle, seen from above. No place with a NaN is. */
    private static boolean isOnTheOutline(VehicleSpec spec, DeckPlacePayload place) {
        return place.forward() >= spec.tail() - BESIDE_OUTLINE_BLOCKS
                && place.forward() <= spec.nose() + BESIDE_OUTLINE_BLOCKS
                && Math.abs(place.left()) <= spec.width() / 2.0 + BESIDE_OUTLINE_BLOCKS;
    }

    private static void passPlacesOn(VehicleEntity vehicle, ServerLevel level, long now) {
        List<Guest> guests = vehicle.deck.guests;
        for (int i = 0; i < guests.size(); i++) {
            Guest guest = guests.get(i);
            DeckPlacePayload word = guest.word;
            guest.word = null;
            if (word != null
                    && level.getEntity(guest.id) instanceof ServerPlayer player
                    && isTrue(word, vehicle, guest, player, now)) {
                guest.shownUntil = word.rides() ? now + SHOWN_TICKS : now;
                send(
                        level,
                        player,
                        new DeckRiderPayload(
                                guest.id,
                                vehicle.getId(),
                                word.rides(),
                                word.forward(),
                                word.left(),
                                word.up(),
                                0));
            }
        }
    }

    /**
     * Returns how far a vehicle leans, in degrees: the pitch of its flight, or the pitch or the
     * roll of the ground under its wheels, whichever is more.
     */
    private static double tilt(VehicleEntity vehicle, long now) {
        State state = vehicle.deck;
        if (!vehicle.onGround()) {
            state.roll = vehicle.roll();
            return Math.abs(vehicle.getXRot());
        }
        if (state.ground == null) {
            state.ground = new GroundPose(vehicle.spec().wheelCount());
        }
        if (now >= state.nextTiltCheck) {
            state.nextTiltCheck = now + TILT_CHECK_TICKS;
            VehicleTerrain.groundPose(vehicle, state.ground);
        }
        state.roll = state.ground.rollDegrees();
        return Math.max(Math.abs(state.ground.pitchDegrees()), Math.abs(state.roll));
    }

    /** Throws everybody off who stands on top now, but nobody twice within a second. */
    private static void throwOff(VehicleEntity vehicle, List<ServerPlayer> players, long now) {
        State state = vehicle.deck;
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            Guest guest = state.guest(player.getId());
            if (guest != null && guest.stoodAt == now && !guest.isSpared(now)) {
                state.spare(player.getId(), now);
                // At once, as Player.attack does. The mark hurtMarked sends it a tick later, and
                // the server's own fall of the player takes a quarter of the way up before that.
                player.connection.send(
                        new ClientboundSetEntityMotionPacket(
                                player.getId(), throwOf(vehicle, player)));
            }
        }
    }

    /** Returns the motion of the vehicle with a push to the lower side, else to his own side. */
    private static Vec3 throwOf(VehicleEntity vehicle, LivingEntity who) {
        float yaw = vehicle.getYRot();
        double ahead = VehicleDrive.speedHere(vehicle) / TICKS_PER_SECOND;
        double roll = vehicle.deck.roll;
        double side =
                Math.abs(roll) >= LEANS_FROM_DEGREES
                        ? roll
                        : VehicleSpec.leftOf(
                                who.getX() - vehicle.getX(), who.getZ() - vehicle.getZ(), yaw);
        double aside = side < 0.0 ? -THROW_ASIDE : THROW_ASIDE;
        return new Vec3(
                VehicleSpec.offsetX(ahead, aside, yaw),
                THROW_UP,
                VehicleSpec.offsetZ(ahead, aside, yaw));
    }

    /** Somebody who stood on a vehicle, was thrown off or got out, by his entity id. */
    private static final class Guest {
        private final int id;
        private long stoodAt = Long.MIN_VALUE;
        private long sparedUntil = Long.MIN_VALUE;

        /** Until then other clients draw him on the vehicle. */
        private long shownUntil = Long.MIN_VALUE;

        /** What his client has told about his place since the last tick; null = nothing. */
        private @Nullable DeckPlacePayload word;

        /** Whether it is an animal, whose place the server tells; see {@link #tellOfAnimals}. */
        private boolean isAnimal;

        /** Whether other clients draw the animal on the vehicle, and its place by the last word. */
        private boolean isTold;

        private long toldAt;
        private double toldForward;
        private double toldLeft;
        private double toldUp;

        private Guest(int id) {
            this.id = id;
        }

        /** Whether the last word about an animal is new enough and has it at this place. */
        private boolean isKnownAt(double forward, double left, double up, long now) {
            return isTold
                    && now - toldAt < TELLS_AGAIN_TICKS
                    && Math.abs(forward - toldForward) <= TELLS_FROM_BLOCKS
                    && Math.abs(left - toldLeft) <= TELLS_FROM_BLOCKS
                    && Math.abs(up - toldUp) <= TELLS_FROM_BLOCKS;
        }

        private boolean stoodLately(long now) {
            return stoodAt >= now - MEMORY_TICKS;
        }

        private boolean isSpared(long now) {
            return now < sparedUntil;
        }

        private boolean isShown(long now) {
            return now < shownUntil;
        }
    }

    /** What this class keeps for one vehicle, in the field {@code deck} of the vehicle. */
    static final class State {
        private final List<Guest> guests = new ArrayList<>();

        // The last places of the vehicle, the newest at `newest`. A parked one has one place only.
        private final double[] x = new double[MEMORY_TICKS];
        private final double[] y = new double[MEMORY_TICKS];
        private final double[] z = new double[MEMORY_TICKS];
        private final float[] yaw = new float[MEMORY_TICKS];
        private int newest;
        private int places;

        /** The ground under the wheels; null until somebody stands on top. */
        private @Nullable GroundPose ground;

        private long nextTiltCheck;

        /** The roll at the last look, in degrees; above 0 the vehicle leans to the left. */
        private double roll;

        /** Where the vehicle was at the last call of {@link #carryAnimals}; null = never. */
        private DeckCarry.@Nullable Pose carriedTo;

        private double carriedToY;

        /** Reused in each tick, and empty between two uses. */
        private final List<Animal> animals = new ArrayList<>();

        private int animalSearches;

        /** Takes the present place for the start of the next way: nobody was carried to it. */
        void startWayAt(VehicleEntity vehicle) {
            carriedTo = new DeckCarry.Pose(vehicle.getX(), vehicle.getZ(), vehicle.getYRot());
            carriedToY = vehicle.getY();
        }

        /** Returns the way since the last call, or null when the vehicle has not moved. */
        private @Nullable Way wayOfThisTick(VehicleEntity vehicle) {
            DeckCarry.Pose from = carriedTo;
            double fromY = carriedToY;
            if (from != null
                    && from.x() == vehicle.getX()
                    && fromY == vehicle.getY()
                    && from.z() == vehicle.getZ()
                    && from.yawDegrees() == vehicle.getYRot()) {
                return null;
            }
            startWayAt(vehicle);
            return from == null ? null : new Way(from, fromY, carriedTo, carriedToY - fromY);
        }

        /** Notes where the vehicle is. A place that is older than the memory falls out. */
        private void remember(VehicleEntity vehicle) {
            if (places > 0
                    && x[newest] == vehicle.getX()
                    && y[newest] == vehicle.getY()
                    && z[newest] == vehicle.getZ()
                    && yaw[newest] == vehicle.getYRot()) {
                places = Math.max(1, places - 1);
                return;
            }
            newest = (newest + 1) % MEMORY_TICKS;
            places = Math.min(places + 1, MEMORY_TICKS);
            x[newest] = vehicle.getX();
            y[newest] = vehicle.getY();
            z[newest] = vehicle.getZ();
            yaw[newest] = vehicle.getYRot();
        }

        /**
         * Returns whether the vehicle was under somebody at one of its last places.
         *
         * @param deepest how far its top can be above his feet
         * @param highest how far his feet can be above its top
         */
        private boolean wasUnder(
                Entity entity, VehicleEntity vehicle, double deepest, double highest) {
            for (int back = 0; back < places; back++) {
                int i = Math.floorMod(newest - back, MEMORY_TICKS);
                double then = heightAbove(entity, vehicle, x[i], y[i], z[i], yaw[i], deepest);
                if (then <= highest) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Returns whether a point on top of the vehicle was at one of its last places where
         * somebody is; the newest of them is its present place. His client has him on a vehicle
         * that it draws between two such places; one that has stood for a second is drawn where it
         * is.
         *
         * @param point blocks ahead of the vehicle's place (x), above it (y) and to the left (z)
         */
        private boolean wasAt(VehicleEntity vehicle, Vec3 point, Vec3 somebody) {
            double within = places == 1 ? WORD_AT_REST_WITHIN_BLOCKS : WORD_WITHIN_BLOCKS;
            for (int back = 0; back < places; back++) {
                int i = Math.floorMod(newest - back, MEMORY_TICKS);
                double pointX = VehicleSpec.offsetX(point.x, point.z, yaw[i]);
                double pointZ = VehicleSpec.offsetZ(point.x, point.z, yaw[i]);
                double east = x[i] + pointX - somebody.x;
                double up = y[i] + point.y - somebody.y;
                double south = z[i] + pointZ - somebody.z;
                if (east * east + up * up + south * south <= within * within
                        && isOnTop(vehicle, pointX, point.y, pointZ, yaw[i])) {
                    return true;
                }
            }
            return false;
        }

        /** In the deck the others would see him with his legs in the truck. */
        private static boolean isOnTop(
                VehicleEntity vehicle, double x, double y, double z, float yaw) {
            double height = heightOverBody(vehicle, x, y, z, WORD_HALF_WIDTH, yaw, SUNK_BLOCKS);
            return height <= JUMP_BLOCKS;
        }

        /** Returns whether an animal has gone along with the vehicle in this tick. */
        private boolean hasCarried(Animal animal, long now) {
            Guest guest = guest(animal.getId());
            return guest != null && guest.stoodAt == now;
        }

        private @Nullable Guest guest(int entityId) {
            for (int i = 0; i < guests.size(); i++) {
                if (guests.get(i).id == entityId) {
                    return guests.get(i);
                }
            }
            return null;
        }

        private Guest guestFor(int entityId) {
            Guest known = guest(entityId);
            if (known != null) {
                return known;
            }
            Guest guest = new Guest(entityId);
            guests.add(guest);
            return guest;
        }

        private void spare(int entityId, long now) {
            guestFor(entityId).sparedUntil = now + IMMUNE_TICKS;
        }

        private void forgetOldGuests(long now) {
            for (int i = guests.size() - 1; i >= 0; i--) {
                Guest guest = guests.get(i);
                if (!guest.stoodLately(now)
                        && !guest.isSpared(now)
                        && !guest.isShown(now)
                        && !guest.isTold) {
                    guests.remove(i);
                }
            }
        }
    }
}
