package net.dumbcode.projectnublar.entity.vehicle;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.HookAim;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Where the hook of a winch is: on the bumper of its vehicle, in the hand of a player, on a block
 * or on another vehicle. The server decides it; {@link WinchRule} says how the cable moves the car.
 *
 * <p>A player takes the hook from the bumper with a click, walks with it and puts it on a block or
 * on another vehicle. There it stays until somebody takes it off, or until nothing holds it any
 * more ({@link #holds}). With the hook on a block the gas of the driver reels the vehicle in, and
 * so does the motor of the winch, which a click on the bumper starts and stops. A vehicle that
 * holds the hook is not reeled in: it is dragged when the other one drives off ({@link
 * #isDragged}).
 */
public final class VehicleWinch {
    /**
     * A click so far ahead of the vehicle's place is one on the bumper, in blocks: the front half
     * block of the nose. Its sides count, so a bumper that stands against a wall is in reach too.
     */
    public static final double BUMPER_FROM = 2.3;

    private static final String STOP_FIRST = "message.projectnublar.vehicle.winch.stop_first";
    private static final String HELD_BY = "message.projectnublar.vehicle.winch.held_by";
    private static final String ON_ANOTHER_CABLE =
            "message.projectnublar.vehicle.winch.on_another_cable";
    private static final String NO_REEL = "message.projectnublar.vehicle.winch.no_reel";
    private static final String TOO_FAR = "message.projectnublar.vehicle.winch.too_far";
    private static final String BLOCK_GONE = "message.projectnublar.vehicle.winch.block_gone";
    private static final String CABLE_ENDED = "message.projectnublar.vehicle.winch.cable_ended";
    private static final String CAME_LOOSE = "message.projectnublar.vehicle.winch.came_loose";
    private static final String TIED_DOWN = "message.projectnublar.vehicle.winch.tied_down";

    /** Whoever is no farther from the vehicle or from its hook reads that it came loose. */
    private static final double READS_WITHIN = 16.0;

    /** As the game does it: his client can be a little ahead of the server, in blocks. */
    private static final double REACH_SLACK = 1.0;

    /** A hook on a vehicle is so far above the ground under it, in blocks. */
    private static final float HEIGHT_ON_A_VEHICLE = 0.8F;

    /** A vehicle climbs a bank up to this height by itself, in blocks; the rest is rounding. */
    private static final double CLIMBS = VehicleSpec.STEP_HEIGHT + 1.0E-3;

    /** Used for a vehicle in a client's level only, so on the client thread only. */
    private static final VehicleAim CLIENT_AIM = new VehicleAim();

    /**
     * So deep a bank is at least along the way of the car, in blocks: a Jeep has all its wheels on
     * it.
     */
    private static final int SHALLOWEST_BANK = 4;

    /**
     * The entity ids of the vehicles whose hook is off the bumper, by their level. A click asks for
     * its hook here, so it looks at a few vehicles and searches no space. Server and client have
     * levels of their own; each id is checked against its vehicle.
     */
    private static final Map<Level, IntList> OFF_THE_BUMPER =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** What a click with the main hand on a vehicle does with a hook. */
    private enum Click {
        /** The click is for something else. */
        NOTHING,
        PUT_BACK,
        PUT_ON,
        TAKE_OFF,
        /** An empty hand on the bumper: see {@link #useBumper}. */
        USE_BUMPER
    }

    private VehicleWinch() {
        throw new AssertionError("No instances");
    }

    // ---- Where the cable is ----

    /**
     * Returns whether the hook of a vehicle holds on to a block or to another vehicle. A hook in a
     * hand does not. Both sides know it.
     */
    public static boolean isHooked(VehicleEntity vehicle) {
        return vehicle.winchEntityId() != 0 || vehicle.winchBlock() != null;
    }

    /**
     * Returns whether the hook of a vehicle is on its bumper: nobody carries it, and it holds on to
     * nothing. Both sides know it.
     */
    public static boolean isOnBumper(VehicleEntity vehicle) {
        return !isHooked(vehicle) && vehicle.winchHolderId() == 0;
    }

    /**
     * Returns where the hook of a vehicle is in the world, or null when it holds on to nothing that
     * this side knows. On a block it is the place that was clicked. Both sides may ask.
     *
     * @param vehicle the vehicle with the winch
     */
    public static @Nullable Vec3 hook(VehicleEntity vehicle) {
        BlockPos block = vehicle.winchBlock();
        if (block != null) {
            Vector3fc offset = vehicle.winchOffset();
            // As doubles: a sum of floats is off by up to a block far from the middle of the world.
            return new Vec3(
                    (double) block.getX() + offset.x(),
                    (double) block.getY() + offset.y(),
                    (double) block.getZ() + offset.z());
        }
        VehicleEntity anchor = anchor(vehicle);
        return anchor == null ? null : onVehicle(anchor, vehicle.winchOffset());
    }

    /**
     * Returns the vehicle that holds the hook, or null.
     *
     * @param vehicle the vehicle with the winch
     */
    public static @Nullable VehicleEntity anchor(VehicleEntity vehicle) {
        int id = vehicle.winchEntityId();
        return id != 0
                        && vehicle.level().getEntity(id) instanceof VehicleEntity anchor
                        && !anchor.isRemoved()
                ? anchor
                : null;
    }

    /**
     * Returns the vehicle whose hook is on another one, or null. Both sides may ask in each tick.
     *
     * @param vehicle the vehicle that holds the hook
     */
    public static @Nullable VehicleEntity puller(VehicleEntity vehicle) {
        int id = vehicle.towedById();
        return id != 0
                        && vehicle.level().getEntity(id) instanceof VehicleEntity puller
                        && !puller.isRemoved()
                        && puller.winchEntityId() == vehicle.getId()
                ? puller
                : null;
    }

    /**
     * Returns whether the cable of another vehicle drags this one or holds it up ({@link
     * WinchRule#drags}). The side that asks measures it between the two places that it knows.
     *
     * @param vehicle the vehicle that holds the hook
     */
    public static boolean isDragged(VehicleEntity vehicle) {
        return isDragged(vehicle, VehicleDrive.hangs(vehicle));
    }

    /**
     * As {@link #isDragged(VehicleEntity)}, for the side that runs the vehicle.
     *
     * @param vehicle the vehicle that holds the hook
     * @param hangs whether it hangs on the cable already
     */
    static boolean isDragged(VehicleEntity vehicle, boolean hangs) {
        VehicleEntity puller = puller(vehicle);
        return puller != null && WinchRule.drags(beyondRange(puller), hangs);
    }

    /** Returns whether a vehicle has a cable to a block or to another vehicle, at either end. */
    static boolean isOnACable(VehicleEntity vehicle) {
        return isHooked(vehicle) || vehicle.towedById() != 0;
    }

    /**
     * Returns the height that the vehicle with the hook on it has when its hooked end is as high as
     * the winch of the one that drags it, in the coordinates of the world.
     *
     * @param puller the vehicle that drags
     */
    static double heightAtTheOutlet(VehicleEntity puller) {
        VehicleSpec.Point winch = puller.spec().winchPoint();
        // Two numbers of the same kind: else a drag on flat ground would seem to go up by a hair.
        return winch == null
                ? puller.getY()
                : puller.getY() + (double) ((float) winch.up() - puller.winchOffset().z());
    }

    /** Returns how much longer than its range the cable of a vehicle is, in blocks; any sign. */
    static double beyondRange(VehicleEntity vehicle) {
        return cableLength(vehicle) - range(vehicle.kind());
    }

    /**
     * Returns whether a vehicle that holds a hook would tear the cable with a move. An honest one
     * does not get there: its own cable stops it before that.
     *
     * @param vehicle the vehicle that holds the hook
     * @param place the place to which it wants to go
     * @param yaw the yaw that it wants to have there
     */
    static boolean tearsTheCable(VehicleEntity vehicle, Vec3 place, float yaw) {
        VehicleEntity puller = puller(vehicle);
        if (puller == null) {
            return false;
        }
        Vec3 cable = wayAlongTheCable(vehicle, place.x, place.y, place.z, yaw);
        double length = cable == null ? 0.0 : cable.length();
        return WinchRule.isTooLong(length, range(puller.kind()), false)
                && length > cableLength(puller);
    }

    /**
     * Returns the player who carries the hook of a vehicle, or null when nobody does whom this side
     * knows.
     */
    private static @Nullable Player holder(VehicleEntity vehicle) {
        int id = vehicle.winchHolderId();
        return id != 0 && vehicle.level().getEntity(id) instanceof Player player ? player : null;
    }

    /**
     * Notes whether the hook of a vehicle is off the bumper. Both sides call it for each change of
     * the synced values that say so.
     */
    static void noteHook(VehicleEntity vehicle) {
        IntList ids = OFF_THE_BUMPER.computeIfAbsent(vehicle.level(), _ -> new IntArrayList());
        ids.rem(vehicle.getId());
        if (!isOnBumper(vehicle)) {
            ids.add(vehicle.getId());
        }
    }

    /**
     * Returns the vehicle whose hook a player carries, or null. Both sides may ask; the screen does
     * so in each frame, so it makes no object.
     */
    private static @Nullable VehicleEntity hookOf(Player player) {
        IntList ids = OFF_THE_BUMPER.get(player.level());
        for (int i = 0; ids != null && i < ids.size(); i++) {
            if (player.level().getEntity(ids.getInt(i)) instanceof VehicleEntity jeep
                    && jeep.winchHolderId() == player.getId()) {
                return jeep;
            }
        }
        return null;
    }

    /** Returns a vehicle of a level whose hook is off the bumper and fits, or null. */
    private static @Nullable VehicleEntity findHook(Level level, Predicate<VehicleEntity> fits) {
        IntList ids = OFF_THE_BUMPER.get(level);
        for (int i = 0; ids != null && i < ids.size(); i++) {
            if (level.getEntity(ids.getInt(i)) instanceof VehicleEntity jeep && fits.test(jeep)) {
                return jeep;
            }
        }
        return null;
    }

    /** Returns the longest cable of a kind of vehicle, in blocks; 0 = it has no winch. */
    private static double range(VehicleKind kind) {
        return kind.handling().extras().winchRange();
    }

    /**
     * Returns the length of the cable, in blocks: from the outlet to the hook, or to the eyes of
     * who carries it. It is NaN while the hook is on the bumper. Both sides may ask in each tick
     * and in each frame: it makes no object.
     *
     * @param vehicle the vehicle with the winch
     */
    public static double cableLength(VehicleEntity vehicle) {
        Vector3fc offset = vehicle.winchOffset();
        BlockPos block = vehicle.winchBlock();
        if (block != null) {
            return fromOutlet(
                    vehicle,
                    (double) block.getX() + offset.x(),
                    (double) block.getY() + offset.y(),
                    (double) block.getZ() + offset.z());
        }
        VehicleEntity anchor = anchor(vehicle);
        if (anchor != null) {
            float yaw = anchor.getYRot();
            return fromOutlet(
                    vehicle,
                    anchor.getX() + VehicleSpec.offsetX(offset.x(), offset.y(), yaw),
                    anchor.getY() + offset.z(),
                    anchor.getZ() + VehicleSpec.offsetZ(offset.x(), offset.y(), yaw));
        }
        Player holder = holder(vehicle);
        return holder == null
                ? Double.NaN
                : fromOutlet(vehicle, holder.getX(), holder.getEyeY(), holder.getZ());
    }

    private static double fromOutlet(VehicleEntity vehicle, double x, double y, double z) {
        VehicleSpec.Point winch = vehicle.spec().winchPoint();
        if (winch == null) {
            return Double.NaN;
        }
        float yaw = vehicle.getYRot();
        double wayX = x - vehicle.getX() - VehicleSpec.offsetX(winch.forward(), winch.left(), yaw);
        double wayY = y - vehicle.getY() - winch.up();
        double wayZ = z - vehicle.getZ() - VehicleSpec.offsetZ(winch.forward(), winch.left(), yaw);
        return Math.sqrt(wayX * wayX + wayY * wayY + wayZ * wayZ);
    }

    /**
     * Returns the way from the winch of a vehicle to its hook on a block, or null when no block
     * holds the hook. Both sides may ask.
     */
    static @Nullable Vec3 wayToBlock(VehicleEntity vehicle) {
        return vehicle.winchBlock() == null ? null : wayToHook(vehicle);
    }

    /**
     * Returns the way from the winch of a vehicle to its hook, or null when nothing holds the hook.
     */
    static @Nullable Vec3 wayToHook(VehicleEntity vehicle) {
        return wayToHook(
                vehicle, vehicle.getX(), vehicle.getY(), vehicle.getZ(), vehicle.getYRot());
    }

    /**
     * Returns the way from the end of the cable that is on a vehicle to the other end: from its
     * winch to its hook, or from the hook on it to the winch of the one that drags it. Null when it
     * has no cable.
     */
    static @Nullable Vec3 wayAlongTheCable(VehicleEntity vehicle) {
        return wayAlongTheCable(
                vehicle, vehicle.getX(), vehicle.getY(), vehicle.getZ(), vehicle.getYRot());
    }

    /** The same way, if the vehicle stood at a place. */
    private static @Nullable Vec3 wayAlongTheCable(
            VehicleEntity vehicle, double x, double y, double z, float yaw) {
        VehicleEntity puller = puller(vehicle);
        if (puller == null) {
            return wayToHook(vehicle, x, y, z, yaw);
        }
        Vec3 outlet = outlet(puller);
        Vector3fc hook = puller.winchOffset();
        return outlet == null
                ? null
                : new Vec3(
                        outlet.x - x - VehicleSpec.offsetX(hook.x(), hook.y(), yaw),
                        outlet.y - y - hook.z(),
                        outlet.z - z - VehicleSpec.offsetZ(hook.x(), hook.y(), yaw));
    }

    /**
     * Returns the way back toward the other end of the cable, over the ground, from a place beyond
     * the longest one; null for every other place, and for a vehicle with no cable. One that is
     * beyond the end already gets no farther. A vehicle with the hook of another one on it is held
     * at the range; the one that drags gets some blocks farther ({@link WinchRule#heldAt}).
     *
     * @param vehicle the vehicle, still at its old place
     * @param x the place to which it wants to go
     * @param y the place to which it wants to go
     * @param z the place to which it wants to go
     * @param yaw the yaw that it wants to have there
     */
    static @Nullable Vec3 wayBack(VehicleEntity vehicle, double x, double y, double z, float yaw) {
        Vec3 before = isOnACable(vehicle) ? wayAlongTheCable(vehicle) : null;
        Vec3 after = before == null ? null : wayAlongTheCable(vehicle, x, y, z, yaw);
        if (after == null) {
            return null;
        }
        double flat = after.horizontalDistance();
        VehicleEntity puller = puller(vehicle);
        double end =
                puller == null
                        ? WinchRule.heldAt(range(vehicle.kind()), vehicle.winchBlock() != null)
                        : range(puller.kind());
        double back = WinchRule.beyondTheEnd(before.horizontalDistance(), flat, after.y, end);
        return back == 0.0 ? null : new Vec3(after.x / flat * back, 0.0, after.z / flat * back);
    }

    /**
     * Returns the way from the winch of a vehicle to its hook, if the vehicle stood at a place, or
     * null when nothing holds the hook.
     */
    private static @Nullable Vec3 wayToHook(
            VehicleEntity vehicle, double x, double y, double z, float yaw) {
        Vec3 hook = hook(vehicle);
        VehicleSpec.Point winch = vehicle.spec().winchPoint();
        return hook == null || winch == null
                ? null
                : new Vec3(
                        hook.x - x - VehicleSpec.offsetX(winch.forward(), winch.left(), yaw),
                        hook.y - y - winch.up(),
                        hook.z - z - VehicleSpec.offsetZ(winch.forward(), winch.left(), yaw));
    }

    /** Returns the height of the hook of a vehicle; a block must hold it. */
    static double hookHeight(VehicleEntity vehicle) {
        return vehicle.winchBlock().getY() + (double) vehicle.winchOffset().y();
    }

    /**
     * Returns whether something reels a vehicle in: its hook is on a block, and its driver holds
     * the gas or the motor of the winch is on. Both sides know it.
     *
     * @param vehicle the vehicle with the winch
     */
    public static boolean reels(VehicleEntity vehicle) {
        return vehicle.winchBlock() != null
                && (vehicle.flag(CarModel.GAS) || vehicle.flag(VehicleEntity.WINCH_MOTOR));
    }

    /** Returns where the cable comes out of a vehicle, or null for one that has no winch. */
    public static @Nullable Vec3 outlet(VehicleEntity vehicle) {
        VehicleSpec.Point winch = vehicle.spec().winchPoint();
        return winch == null
                ? null
                : vehicle.position()
                        .add(
                                RiderSeats.inWorld(
                                        winch.forward(),
                                        winch.left(),
                                        winch.up(),
                                        vehicle.getYRot()));
    }

    private static Vec3 onVehicle(VehicleEntity anchor, Vector3fc offset) {
        return anchor.position()
                .add(RiderSeats.inWorld(offset.x(), offset.y(), offset.z(), anchor.getYRot()));
    }

    // ---- The hook in a hand ----

    /**
     * Acts on a click with the main hand on a vehicle when it is for a hook, on both sides. Who
     * carries a hook puts it on that vehicle, or back on the bumper of his own Jeep, with whatever
     * he holds. An empty hand takes a hook off the end on which it is, or uses the bumper of a
     * finished vehicle ({@link #useBumper}). When that does not work a text says why. With sneak an
     * empty hand is for the goods and the radio.
     *
     * @param vehicle the vehicle
     * @param player the player who clicks
     * @param place the clicked place in the level
     * @return whether the click was for a hook; then it does nothing else
     */
    static boolean useOnVehicle(VehicleEntity vehicle, Player player, Vec3 place) {
        double forward = forwardInBody(vehicle, place);
        Click click = clickOn(vehicle, player, forward);
        if (click == Click.NOTHING) {
            return false;
        }
        if (!vehicle.level().isClientSide()) {
            switch (click) {
                case PUT_BACK -> bringBack(vehicle);
                case PUT_ON -> attach(hookOf(player), player, vehicle, forward);
                case TAKE_OFF -> bringBack(hookAt(vehicle, forward));
                default -> useBumper(vehicle, player);
            }
        }
        return endsThePress(player);
    }

    /**
     * Returns whether a click with the main hand on a vehicle is for a hook, so that it does
     * nothing else: no part goes on with it. It changes nothing, and both sides may ask.
     *
     * @param vehicle the vehicle
     * @param player the player who aims at it
     * @param place the aimed place in the level
     */
    public static boolean isForHook(VehicleEntity vehicle, Player player, Vec3 place) {
        return clickOn(vehicle, player, forwardInBody(vehicle, place)) != Click.NOTHING;
    }

    /** Returns what a click so far ahead on a vehicle does with a hook. */
    private static Click clickOn(VehicleEntity vehicle, Player player, double forward) {
        VehicleEntity carried = hookOf(player);
        if (carried != null) {
            return carried == vehicle && isOnTheBumper(vehicle, forward)
                    ? Click.PUT_BACK
                    : Click.PUT_ON;
        }
        if (!player.getMainHandItem().isEmpty() || player.isSecondaryUseActive()) {
            return Click.NOTHING;
        }
        if (hookAt(vehicle, forward) != null) {
            return Click.TAKE_OFF;
        }
        return vehicle.isComplete() && isOnTheBumper(vehicle, forward) && canCarry(player)
                ? Click.USE_BUMPER
                : Click.NOTHING;
    }

    /** One press of the use key does one thing: held down, the game would click again and again. */
    private static boolean endsThePress(Player player) {
        if (player.level().isClientSide()) {
            VehicleClientHooks.endUsePress.run();
        }
        return true;
    }

    /**
     * Returns how far an aimed place is ahead of a vehicle's place, along the body as it lies. The
     * client asks in each frame, so it takes its last read of the ground. The server measures anew.
     */
    private static double forwardInBody(VehicleEntity vehicle, Vec3 place) {
        if (vehicle.level().isClientSide()) {
            return CLIENT_AIM.forwardInBody(vehicle, place);
        }
        double[] placeInBody = new double[DyeTarget.AXES];
        DyeTarget.intoBodyFrame(vehicle, place, Vec3.ZERO, placeInBody, new double[DyeTarget.AXES]);
        return placeInBody[0];
    }

    /** Returns whether a place so far ahead is on the bumper of a vehicle with a winch. */
    private static boolean isOnTheBumper(VehicleEntity vehicle, double forward) {
        return forward >= BUMPER_FROM
                && vehicle.spec().winchPoint() != null
                && range(vehicle.kind()) > 0.0;
    }

    /**
     * Returns the vehicle whose hook is on that end of another one at which a place is, or null.
     */
    private static @Nullable VehicleEntity hookAt(VehicleEntity vehicle, double forward) {
        return findHook(
                vehicle.level(),
                jeep ->
                        jeep.winchEntityId() == vehicle.getId()
                                && WinchRule.isAtEnd(forward, jeep.winchOffset().x()));
    }

    /**
     * Gives the hook to a player, or tells him why he cannot have it. While a block holds the hook
     * it starts or stops the motor. Server side.
     */
    private static void useBumper(VehicleEntity vehicle, Player player) {
        Player holder = holder(vehicle);
        if (VehicleLashing.isLashed(vehicle)) {
            VehicleBuild.tell(player, Component.translatable(TIED_DOWN));
        } else if (vehicle.winchBlock() != null) {
            vehicle.setFlag(VehicleEntity.WINCH_MOTOR, !vehicle.flag(VehicleEntity.WINCH_MOTOR));
        } else if (isHooked(vehicle)) {
            VehicleBuild.tell(player, Component.translatable(NO_REEL));
        } else if (holder != null) {
            VehicleBuild.tell(player, Component.translatable(HELD_BY, holder.getDisplayName()));
        } else if (vehicle.towedById() != 0) {
            // With its own hook out it would be the middle of a chain.
            VehicleBuild.tell(player, Component.translatable(ON_ANOTHER_CABLE));
        } else if (!VehicleDrive.isStanding(vehicle)) {
            VehicleBuild.tell(player, Component.translatable(STOP_FIRST));
        } else {
            vehicle.giveHook(player);
        }
    }

    /** Returns whether a player can have a hook in his hand: he is on his own feet and awake. */
    private static boolean canCarry(Player player) {
        return player.isAlive()
                && !player.isSpectator()
                && !player.isSleeping()
                && !player.isPassenger();
    }

    /**
     * Acts on a click on a block when it is for a hook: who carries one puts it there, and an empty
     * hand takes off one that is on the block. Both sides ask it for each click on a block, before
     * the block or the item in his hand gets its turn. The server does the work, and the client
     * only answers whether the click is for a hook.
     *
     * @param player the player who clicks
     * @param hit the clicked block and place
     * @return whether it is; then the click ends here, also when the block does not take the hook
     */
    static boolean useOnBlock(Player player, BlockHitResult hit) {
        boolean isServer = !player.level().isClientSide();
        BlockPos block = hit.getBlockPos();
        VehicleEntity carried = hookOf(player);
        if (carried != null) {
            if (isServer) {
                attach(carried, player, block, hit.getLocation());
            }
            return endsThePress(player);
        }
        if (!player.getMainHandItem().isEmpty() || player.isSpectator()) {
            return false;
        }
        VehicleEntity hooked = findHook(player.level(), jeep -> block.equals(jeep.winchBlock()));
        if (hooked == null) {
            return false;
        }
        if (isServer) {
            bringBack(hooked);
        }
        return endsThePress(player);
    }

    /**
     * Puts a carried hook on a block, or tells its holder why that does not work; then he keeps it.
     * No block in the way stops the cable. The place comes from a client that can be changed, so
     * every rule is tested here. Server side.
     */
    private static void attach(VehicleEntity jeep, Player holder, BlockPos block, Vec3 point) {
        if (!holder.isWithinBlockInteractionRange(block, REACH_SLACK)) {
            return;
        }
        if (!canHold(jeep.level(), block)) {
            VehicleBuild.tell(holder, Component.translatable(BLOCK_GONE));
        } else if (isInReach(jeep, holder, point)) {
            jeep.hookWinch(block, point.subtract(Vec3.atLowerCornerOf(block)).toVector3f());
        }
    }

    /**
     * Puts a carried hook on the end of a vehicle that is nearer to the clicked place, or tells its
     * holder why that does not work; then he keeps it. Server side.
     */
    private static void attach(
            VehicleEntity jeep, Player holder, VehicleEntity anchor, double forward) {
        if (VehicleLashing.isLashed(anchor)) {
            VehicleBuild.tell(holder, Component.translatable(TIED_DOWN));
            return;
        }
        if (!takesHook(anchor, jeep)) {
            VehicleBuild.tell(holder, Component.translatable(ON_ANOTHER_CABLE));
            return;
        }
        Vector3fc offset = nearerEnd(anchor, forward);
        if (isInReach(jeep, holder, onVehicle(anchor, offset))) {
            jeep.hookWinch(anchor, offset);
        }
    }

    /**
     * Returns whether a vehicle takes the hook of a Jeep. A cable joins two vehicles, never more:
     * it takes none while its own hook is off its bumper, or while another one tows it. One that is
     * fixed on a deck takes none either ({@link VehicleLashing}): the caller asks for that first.
     */
    private static boolean takesHook(VehicleEntity anchor, VehicleEntity jeep) {
        return anchor != jeep && isOnBumper(anchor) && anchor.towedById() == 0;
    }

    /**
     * Returns where a hook goes on a vehicle: to the end that is nearer to a place, in its frame.
     */
    private static Vector3fc nearerEnd(VehicleEntity anchor, double forward) {
        VehicleSpec spec = anchor.spec();
        boolean isAtNose = forward > (spec.nose() + spec.tail()) / 2.0;
        double end = isAtNose ? spec.nose() : spec.tail();
        return new Vector3f((float) end, 0.0F, HEIGHT_ON_A_VEHICLE);
    }

    /** Returns whether the cable is long enough for a place; else the holder reads both lengths. */
    private static boolean isInReach(VehicleEntity jeep, Player holder, Vec3 point) {
        double length = fromOutlet(jeep, point.x, point.y, point.z);
        double range = range(jeep.kind());
        if (WinchRule.reach(length, range) == WinchRule.Reach.OK) {
            return true;
        }
        // A range that is no whole number reads rounded down: the first number is the larger.
        VehicleBuild.tell(
                holder,
                Component.translatable(TOO_FAR, WinchRule.shownBlocks(length), (int) range));
        return false;
    }

    /**
     * Returns what a click with a carried hook does at the place under the crosshair, by the rules
     * of {@link #useOnVehicle} and {@link #useOnBlock}; null = the player carries none. The screen
     * shows it.
     *
     * @param player the player
     * @param hit what is under his crosshair
     */
    public static @Nullable HookAim aimed(Player player, HitResult hit) {
        VehicleEntity jeep = hookOf(player);
        if (jeep == null) {
            return null;
        }
        double range = range(jeep.kind());
        Vec3 place = hit.getLocation();
        if (hit.getType() == HitResult.Type.BLOCK) {
            double length = fromOutlet(jeep, place.x, place.y, place.z);
            return HookAim.of(HookAim.Target.BLOCK, length, range);
        }
        Entity entity = hit instanceof EntityHitResult found ? found.getEntity() : null;
        if (entity instanceof VehicleSectionEntity section) {
            entity = section.parent();
        }
        if (!(entity instanceof VehicleEntity vehicle)) {
            return HookAim.of(HookAim.Target.NOTHING, cableLength(jeep), range);
        }

        double forward = forwardInBody(vehicle, place);
        if (clickOn(vehicle, player, forward) == Click.PUT_BACK) {
            return HookAim.of(HookAim.Target.BUMPER, cableLength(jeep), range);
        }
        if (VehicleLashing.isLashed(vehicle)) {
            return HookAim.of(HookAim.Target.VEHICLE_TIED_DOWN, cableLength(jeep), range);
        }
        if (!takesHook(vehicle, jeep)) {
            return HookAim.of(HookAim.Target.VEHICLE_ON_A_CABLE, cableLength(jeep), range);
        }
        // The hook goes to the end of the vehicle, so the cable is measured to there.
        Vec3 end = onVehicle(vehicle, nearerEnd(vehicle, forward));
        return HookAim.of(HookAim.Target.VEHICLE, fromOutlet(jeep, end.x, end.y, end.z), range);
    }

    /**
     * Returns whether a block can hold a hook: any one but air and a fluid with nothing in it. The
     * base of a piston has no outline while its arm comes back, and it still holds the hook. A
     * block in a chunk that is not loaded holds nothing.
     */
    private static boolean canHold(Level level, BlockPos block) {
        if (!level.isLoaded(block)) {
            return false;
        }
        BlockState state = level.getBlockState(block);
        return !state.isAir()
                && (state.getFluidState().isEmpty() || !state.getShape(level, block).isEmpty());
    }

    /** Puts the hook back on the bumper, wherever it is. Server side. */
    private static void bringBack(VehicleEntity jeep) {
        jeep.unhookWinch();
        jeep.setFlag(VehicleEntity.WINCH_PULL, false);
        jeep.setFlag(VehicleEntity.WINCH_MOTOR, false);
    }

    /**
     * Brings back a hook that nothing holds any more. Its holder reads it, or for a hook in no hand
     * everyone near the vehicle or near the hook. Everyone near the hook hears it.
     *
     * @param jeep the vehicle with the winch
     * @param hook where the hook was; null = not known, then the sound comes from the vehicle
     */
    private static void comeLoose(VehicleEntity jeep, @Nullable Vec3 hook) {
        Vec3 place = hook == null ? jeep.position() : hook;
        jeep.level()
                .playSound(
                        null,
                        place.x,
                        place.y,
                        place.z,
                        VehicleInit.WINCH_HOOK_LOOSE.get(),
                        SoundSource.NEUTRAL,
                        1.0F,
                        1.0F);
        Component text = Component.translatable(CAME_LOOSE);
        Player holder = holder(jeep);
        if (holder != null) {
            VehicleBuild.tell(holder, text);
        } else {
            for (Player player : jeep.level().players()) {
                if (player.closerThan(jeep, READS_WITHIN)
                        || (hook != null && hook.closerThan(player.position(), READS_WITHIN))) {
                    VehicleBuild.tell(player, text);
                }
            }
        }
        bringBack(jeep);
    }

    /**
     * Brings back the hook of a vehicle that goes away, and every hook that is on that vehicle: it
     * is taken apart, its chunk unloads, or it is on its way through a portal. Server side.
     */
    static void goesAway(VehicleEntity vehicle) {
        if (!isOnBumper(vehicle)) {
            comeLoose(vehicle, hook(vehicle));
        }
        for (VehicleEntity jeep = hookedTo(vehicle); jeep != null; jeep = hookedTo(vehicle)) {
            comeLoose(jeep, onVehicle(vehicle, jeep.winchOffset()));
        }
    }

    /** Returns a vehicle whose hook is on another one, or null. */
    private static @Nullable VehicleEntity hookedTo(VehicleEntity vehicle) {
        return findHook(vehicle.level(), jeep -> jeep.winchEntityId() == vehicle.getId());
    }

    /** Takes the hook off what holds it, for the key of the driver. Server side. */
    static void useKey(VehicleEntity vehicle) {
        if (isHooked(vehicle)) {
            bringBack(vehicle);
        }
    }

    // ---- The bank ----

    /**
     * Returns whether a vehicle stands in a hole or before a bank on which its hook is: on the bank
     * itself, or on a trunk or a post that stands there. It is none when the vehicle can drive up
     * to it. A pillar, a thin wall, a bridge and a roof are none: a vehicle that comes up to them
     * would hang there. Both sides ask it when the hook is near.
     *
     * @param vehicle the vehicle with the winch
     */
    static boolean isBelowTheBankOfItsHook(VehicleEntity vehicle) {
        BlockPos hooked = vehicle.winchBlock();
        if (hooked == null) {
            return false;
        }
        Level level = vehicle.level();
        BlockGetter chunk = VehicleTerrain.chunkAt(level, hooked.getX(), hooked.getZ());
        double drivable = vehicle.getY() + CLIMBS;
        BlockPos.MutableBlockPos cell = hooked.mutable();
        // From the hooked block down: a trunk is too thin, but it stands on the bank.
        for (int y = hooked.getY(); chunk != null && y >= Mth.floor(vehicle.getY()); y--) {
            cell.setY(y);
            double top = topOf(chunk, cell);
            if (top > 0.0 && y + top <= drivable) {
                return false;
            }
            if (top > 0.0 && isDeep(vehicle, hooked, y + top, drivable)) {
                return isFullBelow(chunk, cell, Mth.floor(vehicle.getY()));
            }
        }
        return false;
    }

    /** Returns whether a bank has ground under it, down to a height. The cell is changed. */
    private static boolean isFullBelow(BlockGetter chunk, BlockPos.MutableBlockPos cell, int y) {
        while (cell.getY() > y) {
            cell.move(Direction.DOWN);
            if (topOf(chunk, cell) == 0.0) {
                return false;
            }
        }
        return true;
    }

    /** Returns whether the ground at a hook goes on so far that a vehicle can stand on it. */
    private static boolean isDeep(
            VehicleEntity vehicle, BlockPos hooked, double bank, double drivable) {
        Vec3 middle = Vec3.atCenterOf(hooked);
        Vec3 way = middle.subtract(vehicle.position()).horizontal().normalize();
        Level level = vehicle.level();
        int deep =
                1
                        + groundAlong(level, middle, way, bank, drivable)
                        + groundAlong(level, middle, way.reverse(), bank, drivable);
        return deep >= SHALLOWEST_BANK;
    }

    /** Returns how many blocks the bank goes on from a place, up to the depth that is enough. */
    private static int groundAlong(Level level, Vec3 from, Vec3 way, double bank, double drivable) {
        int blocks = 0;
        Vec3 next = from.add(way);
        while (blocks < SHALLOWEST_BANK - 1 && hasGround(level, next.x, next.z, bank, drivable)) {
            blocks++;
            next = next.add(way);
        }
        return blocks;
    }

    /**
     * Returns whether a column has ground about as high as a bank, or is not loaded. Leaves are no
     * ground: around a trunk on flat ground they would look like a bank.
     *
     * @param drivable up to this height the vehicle can drive, so such ground is no bank
     */
    private static boolean hasGround(
            Level level, double x, double z, double bank, double drivable) {
        BlockGetter chunk = VehicleTerrain.chunkAt(level, Mth.floor(x), Mth.floor(z));
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(bank + CLIMBS); chunk != null && y > bank - 2.0 * CLIMBS; y--) {
            cell.set(Mth.floor(x), y, Mth.floor(z));
            double top = topOf(chunk, cell);
            if (top > 0.0 && !chunk.getBlockState(cell).is(BlockTags.LEAVES)) {
                return y + top > drivable && Math.abs(y + top - bank) <= CLIMBS;
            }
        }
        return chunk == null;
    }

    /** Returns how high a block fills its cell, in blocks; 0 for one that holds nothing up. */
    private static double topOf(BlockGetter chunk, BlockPos cell) {
        VoxelShape shape = chunk.getBlockState(cell).getCollisionShape(chunk, cell);
        return shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
    }

    // ---- Each tick ----

    /**
     * Looks after a hook that is off the bumper: in a hand it follows its holder as far as the
     * cable goes, and on a block or on a vehicle it stays while that holds it. It also tells every
     * client whether the cable pulls, and stops the motor when the vehicle has come to its hook.
     * Server side.
     */
    static void tick(VehicleEntity vehicle) {
        if (vehicle.winchHolderId() != 0) {
            carry(vehicle);
        } else if (isHooked(vehicle) && !holds(vehicle)) {
            comeLoose(vehicle, hook(vehicle));
        }
        boolean reels = reels(vehicle);
        if (reels && hasArrived(vehicle)) {
            reels = false;
            vehicle.setFlag(VehicleEntity.WINCH_MOTOR, false);
        }
        vehicle.setFlag(VehicleEntity.WINCH_PULL, reels);
    }

    /**
     * Returns whether a vehicle has come to its hook, as {@link WinchRule#pulls} decides it. The
     * server has no such state of a car that a client drives, so it measures.
     */
    private static boolean hasArrived(VehicleEntity vehicle) {
        Vec3 way = wayToBlock(vehicle);
        return way != null
                && way.horizontalDistance() <= WinchRule.SHORTEST
                && !VehicleDrive.isInTheAir(vehicle)
                && !isBelowTheBankOfItsHook(vehicle);
    }

    /** At the end of the cable nothing holds the player back: the hook slips out of his hand. */
    private static void carry(VehicleEntity vehicle) {
        Player holder = holder(vehicle);
        if (holder == null || !canCarry(holder)) {
            bringBack(vehicle);
        } else if (WinchRule.reach(cableLength(vehicle), range(vehicle.kind()))
                == WinchRule.Reach.TOO_FAR) {
            VehicleBuild.tell(holder, Component.translatable(CABLE_ENDED));
            bringBack(vehicle);
        }
    }

    /**
     * Returns whether the block or the vehicle still holds the hook. Nothing else lets it go: not
     * the driver who gets out, and not the car that has come to its hook or has passed it.
     */
    private static boolean holds(VehicleEntity vehicle) {
        BlockPos block = vehicle.winchBlock();
        boolean isThere = block == null ? anchor(vehicle) != null : canHold(vehicle.level(), block);
        return isThere
                && !WinchRule.isTooLong(cableLength(vehicle), range(vehicle.kind()), block != null);
    }
}
