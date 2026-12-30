package net.dumbcode.projectnublar.entity.vehicle;

import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.api.ParkVehicle;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.HitRule;
import net.dumbcode.projectnublar.entity.vehicle.rule.HitSweep;
import net.dumbcode.projectnublar.entity.vehicle.rule.MoveGuard;
import net.dumbcode.projectnublar.entity.vehicle.rule.PushClass;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What happens where a vehicle touches others: who is solid to whom, bumps between vehicles,
 * animals and vehicles that push a parked one, and hits.
 *
 * <p>{@link #solidFor} and {@link #stopsAt} answer on both sides, because each client moves its own
 * player and its own car. Everything else runs on the server. Game thread only.
 */
public final class VehicleContacts {
    /** How near a moving body must come to a creature to meet it, in blocks. */
    private static final double MEETS_WITHIN = 0.3;

    /**
     * The corners of a part of the body, turned with the vehicle, stand out of the section by no
     * more than this, in blocks: the largest one is 2.4 wide.
     */
    private static final double CORNERS_OUT = 0.5;

    /** A contact ends when the two are apart for this many ticks. */
    private static final int APART_TICKS = 5;

    /**
     * For so many ticks a vehicle still hits with the speed that it had: a wall animal can have
     * stopped it in this very move. The driver's packets can come late by as much, and the server's
     * guard still takes them ({@link VehicleMoveCheck#lastSpeed}).
     */
    private static final int SPEED_LASTS_TICKS = 10;

    /** Two bodies this close touch, when one pushes the other, in blocks. */
    private static final double TOUCHES_WITHIN = 0.1;

    /**
     * A push of one vehicle that has begun goes on until the two are this many times further apart,
     * so up to 0.8 block. The driver sees the pushed vehicle some ticks late and follows it that
     * much later; without this it would stop and go. This is enough for 100 ms each way.
     */
    private static final int PUSHES_ON_STEPS = 8;

    /** No vehicle pushes: 0 is no entity id. */
    private static final int NOBODY = 0;

    /**
     * How far a heavy animal pushes ahead of its box, in blocks: with its head. In a herd it has no
     * other way: its herd's rules stop it up to 1.1 blocks before anything solid.
     */
    private static final double HEAD_REACH = 1.2;

    /** Animals push a parked vehicle once in this many ticks. */
    private static final int ANIMAL_PUSH_TICKS = 2;

    /** The cosine of 60 degrees: an animal that looks further aside does not push. */
    private static final double FACES_FROM = 0.5;

    /** An animal that moves by more than this in a tick walks, in blocks. */
    private static final double WALKS_FROM = 0.01;

    /**
     * No vehicle that drives against another one is further from its sections than this, in blocks:
     * the way from the place of the Jeep to a front corner, and what the outlines of both stand out
     * at a slant.
     */
    private static final double LONGEST_NOSE = 3.8;

    /** An entity in a body by less than this only touches it, in blocks. */
    private static final double INSIDE_FROM = 1.0E-5;

    private static final double TICKS_PER_SECOND = 20.0;

    private static final EntityTypeTest<Entity, LivingEntity> CREATURES =
            EntityTypeTest.forClass(LivingEntity.class);

    private static final EntityTypeTest<Entity, VehicleEntity> VEHICLES =
            EntityTypeTest.forClass(VehicleEntity.class);

    private VehicleContacts() {
        throw new AssertionError("No instances");
    }

    // ---- Who is solid to whom ----

    /**
     * Returns whether an entity stops a driven vehicle as a wall does: the body of another vehicle,
     * and a living animal that is too heavy to be pushed. The riders never stop their own vehicle,
     * and neither does an animal on its deck: the truck could not climb with it. Nor does a vehicle
     * that is fixed on its deck ({@link VehicleLashing}), with whoever is in it and on it.
     *
     * @param vehicle the vehicle that moves
     * @param other the entity in its way
     */
    public static boolean stopsAt(VehicleEntity vehicle, Entity other) {
        if (other instanceof VehicleSectionEntity section) {
            VehicleEntity parent = section.parent();
            return parent != null && parent != vehicle && VehicleLashing.carrier(parent) != vehicle;
        }
        return other instanceof LivingEntity creature
                && creature.isAlive()
                && isWall(creature)
                && !goesAlong(vehicle, creature);
    }

    /** Whether a creature is in or on a vehicle, or in or on the one that is fixed on its deck. */
    private static boolean goesAlong(VehicleEntity vehicle, LivingEntity creature) {
        if (vehicle.isPassengerOfSameVehicle(creature) || VehicleDeck.standsOn(creature, vehicle)) {
            return true;
        }
        VehicleEntity load = VehicleLashing.load(vehicle);
        return load != null
                && (load.isPassengerOfSameVehicle(creature)
                        || VehicleDeck.standsOn(creature, load));
    }

    /**
     * Returns whether a section of a vehicle is solid to an entity. It is, but for the vehicle, its
     * other sections and its riders, and for these two:
     *
     * <ul>
     *   <li>Whoever is in the body already gets out in every direction: the vehicle was placed over
     *       him, its roof has closed on him, or it has run over him. Nobody gets in this way: the
     *       body stops him before that.
     *   <li>An animal like a grown Brachiosaurus, which takes the body for a ledge and would climb
     *       onto it. It walks on and pushes the vehicle ahead of it.
     * </ul>
     *
     * <p>A section under his feet stays solid also to who is in another one: a floor holds nobody
     * back. A corner of the cab comes into a player on the deck when the truck reverses in a turn,
     * and he must not fall through the deck then.
     *
     * @param section the section
     * @param asker the entity that moves against it
     */
    public static boolean solidFor(VehicleSectionEntity section, Entity asker) {
        VehicleEntity vehicle = section.parent();
        if (vehicle == null || belongsTo(vehicle, asker)) {
            return false;
        }
        return asker.getY() >= section.getBoundingBox().maxY - INSIDE_FROM
                || isOutside(vehicle, asker);
    }

    private static boolean belongsTo(VehicleEntity vehicle, Entity asker) {
        return vehicle.isPassengerOfSameVehicle(asker)
                || (asker instanceof VehicleSectionEntity other && other.parent() == vehicle);
    }

    /** Whether the body stops an entity: it is in no section yet and does not climb onto it. */
    private static boolean isOutside(VehicleEntity vehicle, Entity asker) {
        return !isInBody(vehicle, asker)
                && !(asker instanceof LivingEntity creature && climbs(creature, vehicle));
    }

    /** Returns whether somebody stands in a section of a vehicle, not only beside or on it. */
    static boolean isInBody(VehicleEntity vehicle, Entity entity) {
        AABB box = entity.getBoundingBox();
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            VehicleSectionEntity section = vehicle.section(index);
            if (section != null && isInside(box, section.getBoundingBox())) {
                return true;
            }
        }
        return false;
    }

    /** The small number keeps whoever only leans on the body, or stands on it, outside of it. */
    private static boolean isInside(AABB box, AABB body) {
        return box.minX + INSIDE_FROM < body.maxX
                && box.maxX - INSIDE_FROM > body.minX
                && box.minY + INSIDE_FROM < body.maxY
                && box.maxY - INSIDE_FROM > body.minY
                && box.minZ + INSIDE_FROM < body.maxZ
                && box.maxZ - INSIDE_FROM > body.minZ;
    }

    /** Whether a heavy animal that stands beside a vehicle would step onto its lowest part. */
    private static boolean climbs(LivingEntity creature, VehicleEntity vehicle) {
        if (!isWall(creature)) {
            return false;
        }
        double top = Double.POSITIVE_INFINITY;
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            VehicleSectionEntity section = vehicle.section(index);
            if (section != null) {
                top = Math.min(top, section.getBoundingBox().maxY);
            }
        }
        double rise = top - creature.getY();
        return rise > INSIDE_FROM && rise <= creature.maxUpStep();
    }

    /** Returns whether a creature is so heavy that it is a wall for vehicles. */
    static boolean isWall(LivingEntity creature) {
        return resistance(creature) >= NublarConfig.vehicles().pushFullResistance();
    }

    private static double resistance(LivingEntity creature) {
        return creature.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
    }

    // ---- What moves a parked vehicle ----

    /**
     * Lets animals and driven vehicles push a parked one, and ends the contacts that are over.
     * Nobody pushes one that deep water has stalled or that is fixed on another vehicle. Server
     * side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        endContacts(vehicle);
        if (isFixed(vehicle)) {
            vehicle.contacts.pusher = NOBODY;
            return;
        }

        VehicleHandling.Hits hits = vehicle.kind().handling().hits();
        pushByVehicle(vehicle, hits);
        if ((vehicle.tickCount + vehicle.getId()) % ANIMAL_PUSH_TICKS == 0) {
            pushByAnimal(vehicle, hits);
        }
    }

    /** Returns {@link ParkVehicle#isFixed}. */
    static boolean isFixed(VehicleEntity vehicle) {
        return vehicle.isVehicle() || isHeld(vehicle);
    }

    private static boolean isHeld(VehicleEntity vehicle) {
        return VehicleTerrain.isStalled(vehicle) || VehicleLashing.isLashed(vehicle);
    }

    /**
     * Shoves a vehicle that has no driver, as far as a wall lets it. A driven one does not move,
     * and one that deep water has stalled or that is fixed on another vehicle does not either.
     *
     * @param vehicle the vehicle, on the server
     * @param push the way of the shove, in blocks
     */
    public static void jolt(VehicleEntity vehicle, Vec3 push) {
        if (vehicle.level().isClientSide() || vehicle.driver() != null || isHeld(vehicle)) {
            return;
        }
        VehicleMover.Result result = vehicle.contacts.pushed;
        float yaw = vehicle.getYRot();
        Vec3 to = vehicle.position().add(push);
        // Its cable holds it against a push too.
        Vec3 back = VehicleWinch.wayBack(vehicle, to.x, to.y, to.z, yaw);
        VehicleMover.move(vehicle, back == null ? push : push.add(back), yaw, result);
        vehicle.car().standing = result.stands;
    }

    /** Pushes a parked vehicle along a yaw. It takes along who stands in its way, unhurt. */
    private static void joltAlong(VehicleEntity vehicle, float yaw, double way) {
        Vec3 from = vehicle.position();
        jolt(
                vehicle,
                new Vec3(
                        VehicleSpec.offsetX(way, 0.0, yaw),
                        0.0,
                        VehicleSpec.offsetZ(way, 0.0, yaw)));
        if (vehicle.level() instanceof ServerLevel level && !vehicle.position().equals(from)) {
            meetAll(vehicle, level, from, vehicle.getYRot(), false, 0.0);
        }
    }

    /**
     * Moves a parked vehicle ahead of one that drives against it with its gas held. The first touch
     * starts the push, and then the same one goes on with it over a small gap.
     */
    private static void pushByVehicle(VehicleEntity parked, VehicleHandling.Hits hits) {
        State state = parked.contacts;
        int before = state.pusher;
        state.pusher = NOBODY;
        if (hits.pushSpeed() <= 0.0) {
            return;
        }
        List<VehicleEntity> near = state.vehicles;
        AABB area = bodyOf(parked, LONGEST_NOSE);
        parked.level().getEntities(VEHICLES, area, VehicleContacts::isOnTheGas, near);
        VehicleEntity pusher = null;
        for (int i = 0; i < near.size(); i++) {
            VehicleEntity driven = near.get(i);
            boolean goesOn = driven.getId() == before;
            if ((goesOn || pusher == null)
                    && drivesAgainst(driven, parked, goesOn ? PUSHES_ON_STEPS : 1)) {
                pusher = driven;
            }
        }
        near.clear();
        if (pusher != null) {
            state.pusher = pusher.getId();
            joltAlong(parked, pusher.getYRot(), hits.pushSpeed() / TICKS_PER_SECOND);
        }
    }

    /** A driver who brakes stops the push at once. In a burnout his wheels only spin. */
    private static boolean isOnTheGas(VehicleEntity vehicle) {
        return vehicle.isEngineOn()
                && vehicle.flag(CarModel.GAS)
                && !vehicle.flag(CarModel.BRAKING | CarModel.BURNOUT);
    }

    /**
     * Whether a parked vehicle is what holds a driven one. It asks as the mover does: a little
     * further along its nose the outline of the driven one would meet that of the parked one. So
     * two vehicles that stand or slide side by side do not push.
     *
     * @param steps how many times {@link #TOUCHES_WITHIN} the two may be apart
     */
    private static boolean drivesAgainst(VehicleEntity driven, VehicleEntity parked, int steps) {
        float yaw = driven.getYRot();
        VehicleMover.Surroundings around = VehicleMover.surroundings();
        around.setBoxes(driven, yaw, yaw);
        CarSpace space = around.space;
        space.clear();
        around.addVehicle(parked);
        space.at(driven.getX(), driven.getY(), driven.getZ());
        if (!space.isFree(around.after, MoveGuard.MARGIN)) {
            return false;
        }
        double way = TOUCHES_WITHIN + MoveGuard.MARGIN;
        double wayX = VehicleSpec.offsetX(way, 0.0, yaw);
        double wayZ = VehicleSpec.offsetZ(way, 0.0, yaw);
        for (int step = 0; step < steps; step++) {
            double gap = step * TOUCHES_WITHIN;
            space.at(
                    driven.getX() + VehicleSpec.offsetX(gap, 0.0, yaw),
                    driven.getY(),
                    driven.getZ() + VehicleSpec.offsetZ(gap, 0.0, yaw));
            if (!space.isWayFree(around.after, wayX, 0.0, wayZ, MoveGuard.MARGIN)) {
                return true;
            }
        }
        return false;
    }

    /** Moves a parked vehicle along the nose of the strongest animal that walks against it. */
    private static void pushByAnimal(VehicleEntity parked, VehicleHandling.Hits hits) {
        List<LivingEntity> near = parked.contacts.creatures;
        AABB area = bodyOf(parked, HEAD_REACH);
        parked.level().getEntities(CREATURES, area, EntitySelector.LIVING_ENTITY_STILL_ALIVE, near);
        if (near.isEmpty()) {
            return;
        }

        PushClass.Limits limits = limits();
        double speed = 0.0;
        float yaw = 0.0F;
        for (int i = 0; i < near.size(); i++) {
            LivingEntity animal = near.get(i);
            PushClass strength = classOf(animal, parked, limits);
            double own = strength.speed(hits);
            double reach = strength == PushClass.HEAVY ? HEAD_REACH : TOUCHES_WITHIN;
            if (own > speed
                    && walks(animal)
                    && !VehicleDeck.standsOn(animal, parked)
                    && facesWhatItReaches(animal, parked, reach)) {
                speed = own;
                yaw = animal.getYRot();
            }
        }
        near.clear();
        if (speed > 0.0) {
            joltAlong(parked, yaw, speed * ANIMAL_PUSH_TICKS / TICKS_PER_SECOND);
        }
    }

    /** Returns {@link ParkVehicle#givesWayTo}, by the same numbers as the push itself. */
    static boolean givesWayTo(VehicleEntity vehicle, LivingEntity animal) {
        return !isFixed(vehicle)
                && classOf(animal, vehicle, limits()) == PushClass.HEAVY
                && PushClass.HEAVY.speed(vehicle.kind().handling().hits()) > 0.0;
    }

    private static PushClass.Limits limits() {
        return new PushClass.Limits(
                NublarConfig.vehicles().pushFullResistance(),
                NublarConfig.vehicles().pushNudgeMinWidth());
    }

    private static PushClass classOf(
            LivingEntity animal, VehicleEntity parked, PushClass.Limits limits) {
        return PushClass.of(
                resistance(animal),
                bodyWidth(animal),
                animal.is(VehicleInit.MOVES_PARKED_TRUCK),
                parked.kind() == VehicleKind.TRUCK,
                limits);
    }

    /** The box that a dinosaur walks with is narrower than its body. */
    private static float bodyWidth(LivingEntity animal) {
        return animal instanceof Dinosaur dinosaur
                ? dinosaur.bodyBox().width()
                : animal.getBbWidth();
    }

    /**
     * An animal that the vehicle holds still walks: it is on a path. A dinosaur whose path leads
     * round the vehicles walks against none.
     */
    private static boolean walks(LivingEntity animal) {
        if (animal instanceof Dinosaur dinosaur && dinosaur.goesRoundVehicles()) {
            return false;
        }
        return (animal instanceof Mob mob && mob.getNavigation().isInProgress())
                // The motion of a dinosaur holds only what pushed it.
                || (animal instanceof Dinosaur dinosaur && dinosaur.ownMoveControl().isWalking())
                || animal.getDeltaMovement().horizontalDistanceSqr() > WALKS_FROM * WALKS_FROM;
    }

    /**
     * Whether an animal looks at the part of the body that it reaches. The part nearest to its
     * middle counts, so an animal that walks along the side of a truck does not push. Whoever
     * stands on the body or in it does not push either, and no head goes through a fence.
     */
    private static boolean facesWhatItReaches(
            LivingEntity animal, VehicleEntity parked, double reach) {
        AABB box = animal.getBoundingBox();
        AABB reached = null;
        double nearest = Double.POSITIVE_INFINITY;
        double toX = 0.0;
        double toZ = 0.0;
        for (int index = 0; index < parked.spec().sections().size(); index++) {
            VehicleSectionEntity section = parked.section(index);
            if (section == null || !touches(box, section.getBoundingBox(), reach)) {
                continue;
            }
            AABB body = section.getBoundingBox();
            double x = Math.clamp(animal.getX(), body.minX, body.maxX) - animal.getX();
            double z = Math.clamp(animal.getZ(), body.minZ, body.maxZ) - animal.getZ();
            if (x * x + z * z < nearest) {
                reached = body;
                nearest = x * x + z * z;
                toX = x;
                toZ = z;
            }
        }
        if (reached == null || nearest == 0.0) {
            return false;
        }
        double ahead = VehicleSpec.forwardOf(toX, toZ, animal.getYRot());
        return ahead >= FACES_FROM * Math.sqrt(nearest)
                && (touches(box, reached, TOUCHES_WITHIN)
                        || animal.level().noBlockCollision(animal, between(box, reached)));
    }

    /** Returns the space between two boxes that stand side by side, at the height of both. */
    private static AABB between(AABB box, AABB body) {
        // Where the two are apart, the first value is the larger one. AABB sorts them.
        return new AABB(
                Math.max(box.minX, body.minX),
                Math.max(box.minY, body.minY),
                Math.max(box.minZ, body.minZ),
                Math.min(box.maxX, body.maxX),
                Math.min(box.maxY, body.maxY),
                Math.min(box.maxZ, body.maxZ));
    }

    /** Whether two boxes stand side by side, at most a small way apart. */
    private static boolean touches(AABB box, AABB body, double within) {
        return box.minY < body.maxY
                && box.maxY > body.minY
                && box.minX < body.maxX + within
                && box.maxX > body.minX - within
                && box.minZ < body.maxZ + within
                && box.maxZ > body.minZ - within;
    }

    /** Returns the space of the whole body, with some room to its sides. */
    private static AABB bodyOf(VehicleEntity vehicle, double around) {
        double minX = vehicle.getX();
        double minY = vehicle.getY();
        double minZ = vehicle.getZ();
        double maxX = minX;
        double maxY = minY;
        double maxZ = minZ;
        for (int index = 0; index < vehicle.spec().sections().size(); index++) {
            VehicleSectionEntity section = vehicle.section(index);
            if (section != null) {
                AABB box = section.getBoundingBox();
                minX = Math.min(minX, box.minX);
                minZ = Math.min(minZ, box.minZ);
                maxX = Math.max(maxX, box.maxX);
                maxY = Math.max(maxY, box.maxY);
                maxZ = Math.max(maxZ, box.maxZ);
            }
        }
        return new AABB(minX - around, minY, minZ - around, maxX + around, maxY, maxZ + around);
    }

    // ---- Hits ----

    /**
     * Hits and pushes the creatures that the body of a vehicle met on its way. Server side, once
     * per committed move, so late packets that come together are as many moves.
     *
     * <p>A slow vehicle takes a creature along and moves it out of the lane, with no damage. From
     * {@code hurt_speed} on it hurts once per contact and shoves once; then the vehicle passes over
     * the creature, which can walk out of the body at any time ({@link #solidFor}). Whoever stood
     * on top and drops down when it drives away from under him is not hit.
     *
     * @param vehicle the vehicle at its new place
     * @param from the place before the move
     * @param fromYaw the yaw before the move
     * @param speed the signed speed of the rear point, in blocks per second
     */
    public static void moved(VehicleEntity vehicle, Vec3 from, float fromYaw, double speed) {
        if (!(vehicle.level() instanceof ServerLevel level)) {
            return;
        }
        double fastest = vehicle.contacts.takeSpeed(speed, level.getGameTime());
        if (fastest == 0.0) {
            // A driven car at rest sends its place in each tick too, and one that only falls
            // hurts nobody.
            return;
        }
        VehicleHandling handling = vehicle.kind().handling();
        double topSpeed = handling.engine().topSpeed();
        meetAll(
                vehicle,
                level,
                from,
                fromYaw,
                HitRule.hurts(fastest, topSpeed, handling.hits()),
                HitRule.damage(fastest, topSpeed, handling.hits()));
    }

    /**
     * Finds all whom a move has met. A fast vehicle meets who is within 0.3 block of its body on
     * any side. A slow one takes along only who is ahead of it: whoever stands beside it or behind
     * it stays where he is.
     */
    private static void meetAll(
            VehicleEntity vehicle,
            ServerLevel level,
            Vec3 from,
            float fromYaw,
            boolean hurts,
            double damage) {
        State state = vehicle.contacts;
        List<LivingEntity> near = state.creatures;
        AABB area = state.startWay(vehicle, from, fromYaw, hurts);
        level.getEntities(CREATURES, area, VehicleContacts::canBeMet, near);
        VehicleEntity load = VehicleLashing.load(vehicle);
        for (int i = 0; i < near.size(); i++) {
            LivingEntity target = near.get(i);
            int section = state.firstSectionThatMeets(vehicle, target.getBoundingBox());
            // The cab of a truck is a little higher than the hood of the Jeep behind it.
            if (isSafeOn(vehicle, target, section)
                    || (load != null && isSafeOn(load, target, section))) {
                // This contact has begun without a hit. So the tail of a truck does not hit who
                // has got out beside it either, when that time is over. Nor does it hit who stood
                // on top and drops down behind it when it drives away from under him.
                state.touchedAt.put(target.getId(), level.getGameTime());
            } else if (section >= 0) {
                Vec3 step = new Vec3(-state.backX[section], 0.0, -state.backZ[section]);
                meet(vehicle, level, target, step, hurts, damage);
            }
        }
        near.clear();
    }

    /**
     * Whether a move spares somebody, because he is or was on top of a vehicle: of the one that
     * moves, or of the one that is fixed on its deck.
     *
     * @param section the section that met him, or -1
     */
    private static boolean isSafeOn(VehicleEntity vehicle, LivingEntity target, int section) {
        return section < 0
                ? VehicleDeck.standsOn(target, vehicle)
                : VehicleDeck.immune(vehicle, target);
    }

    /** Riders are safe from their own vehicle and from the bump of another one. */
    private static boolean canBeMet(LivingEntity creature) {
        return creature.isAlive()
                && !creature.isSpectator()
                && !(creature.getVehicle() instanceof VehicleEntity);
    }

    /**
     * One creature that a move has met. Who may not be hurt is not thrown either: a player in
     * creative mode or of the driver's own team, and every player while PvP is off.
     *
     * @param step the way of the part of the body that met it; the tail of a truck swings out
     * @param hurts whether the vehicle is fast enough for a hit
     */
    private static void meet(
            VehicleEntity vehicle,
            ServerLevel level,
            LivingEntity target,
            Vec3 step,
            boolean hurts,
            double damage) {
        boolean isKnown = vehicle.contacts.isHit(target);
        if (isKnown || hurts) {
            vehicle.contacts.touchedAt.put(target.getId(), level.getGameTime());
        }
        if (isKnown && hurts) {
            return;
        }

        double share =
                HitRule.shove(resistance(target), NublarConfig.vehicles().pushFullResistance());
        // Asked before the hit: nobody dead can be pushed.
        boolean moves =
                share > 0.0 && step.horizontalDistanceSqr() > 0.0 && isPushable(vehicle, target);
        if (hurts && !hurt(vehicle, level, target, damage)) {
            return;
        }
        if (moves) {
            Vec3 aside = hurts ? Vec3.ZERO : wayOutOfTheLane(vehicle, target);
            shove(target, step.x * share + aside.x, step.z * share + aside.z);
        }
    }

    /**
     * Hurts a creature, if the game allows it. With a driver vanilla asks for PvP and for his team.
     * With nobody at the wheel it cannot, so this does: or a driver could get out just before the
     * hit.
     *
     * @param damage the damage in half hearts; the config can set it to 0
     * @return whether the game allows the hit
     */
    private static boolean hurt(
            VehicleEntity vehicle, ServerLevel level, LivingEntity target, double damage) {
        if (target instanceof Player && vehicle.driver() == null && !level.isPvpAllowed()) {
            return false;
        }
        DamageSource source = damageOf(vehicle, level);
        return damage > 0.0
                ? target.hurtServer(level, source, (float) damage)
                : mayBeHurt(level, target, source);
    }

    /**
     * Asks what vanilla asks before it hurts somebody. With a damage of 0 vanilla itself says that
     * no player was hurt, whether he may be or not.
     */
    private static boolean mayBeHurt(ServerLevel level, LivingEntity target, DamageSource source) {
        if (target.isInvulnerableTo(level, source)) {
            return false;
        }
        return !(target instanceof Player player)
                || (!player.getAbilities().invulnerable
                        && (!(source.getEntity() instanceof Player driver)
                                || player.canHarmPlayer(driver)));
    }

    /**
     * Vanilla's own rules for a crowd, with the teams of the driver and of the creature. As an
     * explosion does, a vehicle leaves a flying creative player alone.
     */
    private static boolean isPushable(VehicleEntity vehicle, LivingEntity target) {
        if (target.isPassenger()
                || (target instanceof Player player
                        && player.isCreative()
                        && player.getAbilities().flying)) {
            return false;
        }
        Player driver = vehicle.driver();
        return EntitySelector.pushableBy(driver == null ? vehicle : driver).test(target);
    }

    /** Returns the push away from the middle line of a vehicle, to the side where a target is. */
    private static Vec3 wayOutOfTheLane(VehicleEntity vehicle, LivingEntity target) {
        float yaw = vehicle.getYRot();
        double left =
                VehicleSpec.leftOf(
                        target.getX() - vehicle.getX(), target.getZ() - vehicle.getZ(), yaw);
        double push = left < 0.0 ? -HitRule.SIDE_PUSH : HitRule.SIDE_PUSH;
        return new Vec3(
                VehicleSpec.offsetX(0.0, push, yaw), 0.0, VehicleSpec.offsetZ(0.0, push, yaw));
    }

    /**
     * Gives a creature a flat speed for its next tick, in blocks per tick. It is set and not added,
     * so a creature that is met in each tick keeps pace with the vehicle and does not run ahead.
     */
    private static void shove(LivingEntity target, double x, double z) {
        Vec3 speed = new Vec3(x, target.getDeltaMovement().y, z);
        if (target instanceof ServerPlayer player) {
            // A player moves on his own client, so that client must hear of it: at once, as in
            // Player.attack. The mark hurtMarked sends it a tick later, and the server's own
            // friction takes almost half of it before that. The hit has set the mark.
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), speed));
            player.hurtMarked = false;
        } else {
            target.setDeltaMovement(speed);
            target.needsSync = true;
        }
    }

    /** With no driver nobody is behind the hit, so nobody gets the kill. */
    private static DamageSource damageOf(VehicleEntity vehicle, ServerLevel level) {
        return new DamageSource(
                level.registryAccess()
                        .lookupOrThrow(Registries.DAMAGE_TYPE)
                        .getOrThrow(VehicleInit.VEHICLE_HIT),
                vehicle,
                vehicle.driver());
    }

    /** Forgets who is apart from the body since some ticks. A car at rest makes no moves. */
    private static void endContacts(VehicleEntity vehicle) {
        Int2LongOpenHashMap touchedAt = vehicle.contacts.touchedAt;
        if (touchedAt.isEmpty()) {
            return;
        }
        long now = vehicle.level().getGameTime();
        ObjectIterator<Int2LongMap.Entry> contacts = touchedAt.int2LongEntrySet().fastIterator();
        while (contacts.hasNext()) {
            Int2LongMap.Entry contact = contacts.next();
            Entity target = vehicle.level().getEntity(contact.getIntKey());
            if (target == null || !target.isAlive()) {
                contacts.remove();
            } else if (vehicle.contacts.isBeside(vehicle, target.getBoundingBox())) {
                contact.setValue(now);
            } else if (now - contact.getLongValue() >= APART_TICKS) {
                contacts.remove();
            }
        }
    }

    /** What this class keeps for one vehicle, in the field {@code contacts} of the vehicle. */
    static final class State {
        /**
         * Whom the vehicle touches in a contact that goes on, and when it last did. It has hit him
         * already, or it does not hit him in this contact.
         */
        private final Int2LongOpenHashMap touchedAt = new Int2LongOpenHashMap();

        // Reused in each tick, and empty between two uses.
        private final List<LivingEntity> creatures = new ArrayList<>();
        private final List<VehicleEntity> vehicles = new ArrayList<>();
        private final VehicleMover.Result pushed = new VehicleMover.Result();
        private final HitSweep sweep = new HitSweep();

        /** The entity id of the vehicle that pushes this one, or {@link #NOBODY}. */
        private int pusher = NOBODY;

        /** The way of each section in the last move, back to where it came from, in blocks. */
        private double[] backX = new double[0];

        private double[] backZ = new double[0];
        private double backY;

        private double lastSpeed;
        private long lastMove;

        /** Returns whether a contact with somebody goes on, so that no hit comes any more. */
        private boolean isHit(LivingEntity target) {
            return touchedAt.containsKey(target.getId());
        }

        /**
         * Takes the speed of a move.
         *
         * <p>A driver's client sends one move per tick. When his packets come late, the first of
         * them has the way of one tick, but its speed is measured over the whole gap. So that move
         * counts with the speed of its own tick, and at most with that of the move before.
         *
         * @param speed the measured speed, in blocks per second
         * @param now the game time
         * @return the larger of it and the speed of the move before, which was just now
         */
        double takeSpeed(double speed, long now) {
            long gap = now - lastMove;
            double before = gap <= SPEED_LASTS_TICKS ? lastSpeed : 0.0;
            double measured = Math.abs(speed);
            lastSpeed = Math.max(measured, Math.min(measured * gap, before));
            lastMove = now;
            return Math.max(lastSpeed, before);
        }

        /**
         * Works out the way of each section from the old pose of the vehicle to the new one.
         *
         * @param hurts whether the vehicle is fast: then it also meets who is beside its way
         * @return the space in which it can have met somebody
         */
        private AABB startWay(VehicleEntity vehicle, Vec3 from, float fromYaw, boolean hurts) {
            List<VehicleSpec.Section> shapes = vehicle.spec().sections();
            if (backX.length < shapes.size()) {
                backX = new double[shapes.size()];
                backZ = new double[shapes.size()];
            }
            backY = from.y - vehicle.getY();
            double yaw = Math.toRadians(fromYaw);
            double sin = Math.sin(yaw);
            double cos = Math.cos(yaw);
            double most = 0.0;
            for (int index = 0; index < shapes.size(); index++) {
                VehicleSectionEntity section = vehicle.section(index);
                if (section != null) {
                    VehicleSpec.Section shape = shapes.get(index);
                    double left = shape.left();
                    double forward = shape.forward();
                    backX[index] = from.x + left * cos - forward * sin - section.getX();
                    backZ[index] = from.z + left * sin + forward * cos - section.getZ();
                    most = Math.max(most, Math.abs(backX[index]));
                    most = Math.max(most, Math.abs(backZ[index]));
                }
            }
            // Whoever only leans on a slow vehicle does not go along when it drives away.
            sweep.start(
                    vehicle.getYRot(),
                    hurts ? MEETS_WITHIN : -INSIDE_FROM,
                    hurts ? 0.0 : MEETS_WITHIN);
            AABB body = bodyOf(vehicle, CORNERS_OUT + MEETS_WITHIN + most);
            // Up to the feet of whoever stands on the highest top, too.
            return new AABB(
                    body.minX,
                    body.minY + Math.min(backY, 0.0),
                    body.minZ,
                    body.maxX,
                    body.maxY + TOUCHES_WITHIN,
                    body.maxZ);
        }

        /**
         * Returns the first section that met a box on its way, or -1. The box may also be a little
         * below a section, but not above it: whoever stands on the hood is not hit, also when the
         * vehicle climbs a ledge in this move.
         */
        private int firstSectionThatMeets(VehicleEntity vehicle, AABB target) {
            double down = Math.min(backY, 0.0);
            for (int index = 0; index < vehicle.spec().sections().size(); index++) {
                VehicleSectionEntity section = vehicle.section(index);
                if (section == null) {
                    continue;
                }
                AABB body = section.getBoundingBox();
                if (target.minY < body.maxY + down
                        && target.maxY > body.minY + down - MEETS_WITHIN
                        && meets(section, backX[index], backZ[index], target)) {
                    return index;
                }
            }
            return -1;
        }

        /** Whether a box is so near to the body that a contact with it goes on. */
        private boolean isBeside(VehicleEntity vehicle, AABB target) {
            sweep.start(vehicle.getYRot(), MEETS_WITHIN, 0.0);
            for (int index = 0; index < vehicle.spec().sections().size(); index++) {
                VehicleSectionEntity section = vehicle.section(index);
                if (section != null
                        && target.minY < section.getBoundingBox().maxY
                        && target.maxY > section.getBoundingBox().minY
                        && meets(section, 0.0, 0.0, target)) {
                    return true;
                }
            }
            return false;
        }

        private boolean meets(
                VehicleSectionEntity section, double wayBackX, double wayBackZ, AABB target) {
            sweep.part(section.getBbWidth(), wayBackX, wayBackZ);
            return sweep.meets(
                    (target.minX + target.maxX) / 2.0 - section.getX(),
                    (target.minZ + target.maxZ) / 2.0 - section.getZ(),
                    target.getXsize());
        }
    }
}
