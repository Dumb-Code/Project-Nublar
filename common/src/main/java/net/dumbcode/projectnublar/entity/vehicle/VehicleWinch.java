package net.dumbcode.projectnublar.entity.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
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
 * <p>A player takes the hook from the bumper with a click, walks with it and puts it on a block.
 * There it stays until somebody takes it off, or until nothing holds it any more ({@link #holds}).
 */
public final class VehicleWinch {
    /**
     * A click so far ahead of the vehicle's place is one on the bumper, in blocks: the front half
     * block of the nose. Its sides count, so a bumper that stands against a wall is in reach too.
     */
    public static final double BUMPER_FROM = 2.3;

    private static final String STOP_FIRST = "message.projectnublar.vehicle.winch.stop_first";
    private static final String HELD_BY = "message.projectnublar.vehicle.winch.held_by";
    private static final String ONE_HOOK = "message.projectnublar.vehicle.winch.one_hook";
    private static final String TOO_FAR = "message.projectnublar.vehicle.winch.too_far";
    private static final String BLOCK_GONE = "message.projectnublar.vehicle.winch.block_gone";
    private static final String CABLE_ENDED = "message.projectnublar.vehicle.winch.cable_ended";
    private static final String CAME_LOOSE = "message.projectnublar.vehicle.winch.came_loose";

    /** Whoever is no farther from the vehicle or from its hook reads that it came loose. */
    private static final double READS_WITHIN = 16.0;

    /**
     * A holder is at most so much farther from the place of the vehicle than the cable is long, in
     * blocks: the winch is 2.9 from that place, and both can move for a tick before the server
     * looks.
     */
    private static final double MORE_THAN_THE_CABLE = 8.0;

    /** As the game does it: his client can be a little ahead of the server, in blocks. */
    private static final double REACH_SLACK = 1.0;

    /** The middle of a block, seen from its corner. */
    private static final Vector3fc MIDDLE = new Vector3f(0.5F, 0.5F, 0.5F);

    /** A vehicle climbs a bank up to this height by itself, in blocks; the rest is rounding. */
    private static final double CLIMBS = VehicleSpec.STEP_HEIGHT + 1.0E-3;

    /**
     * The front wheels need so much of the bank before the thing that holds the hook, in blocks.
     */
    private static final double ROOM_ON_THE_BANK = 0.3;

    /**
     * So deep a bank is at least along the way of the car, in blocks: a Jeep has all its wheels on
     * it.
     */
    private static final int SHALLOWEST_BANK = 4;

    /** From the middle of a log to its side, in blocks. */
    private static final double HALF_BLOCK = 0.5;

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
     * Returns the player who carries the hook of a vehicle, or null when nobody does whom this side
     * knows.
     */
    private static @Nullable Player holder(VehicleEntity vehicle) {
        int id = vehicle.winchHolderId();
        return id != 0 && vehicle.level().getEntity(id) instanceof Player player ? player : null;
    }

    /**
     * Returns the vehicle whose hook a player carries, or null. Both sides may ask. It looks at the
     * vehicles around him, so it is for a click and not for each tick.
     */
    private static @Nullable VehicleEntity hookOf(Player player) {
        double around = range(VehicleKind.JEEP) + MORE_THAN_THE_CABLE;
        List<VehicleEntity> found =
                player.level()
                        .getEntitiesOfClass(
                                VehicleEntity.class,
                                player.getBoundingBox().inflate(around),
                                vehicle -> vehicle.winchHolderId() == player.getId());
        return found.isEmpty() ? null : found.getFirst();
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
     * Returns whether a clicked place is on the bumper of a vehicle with a winch, as the body lies
     * on the ground under its wheels.
     *
     * @param vehicle the vehicle
     * @param place the clicked place in the level
     */
    static boolean isOnTheBumper(VehicleEntity vehicle, Vec3 place) {
        if (vehicle.spec().winchPoint() == null || range(vehicle.kind()) <= 0.0) {
            return false;
        }
        double[] placeInBody = new double[DyeTarget.AXES];
        DyeTarget.intoBodyFrame(vehicle, place, Vec3.ZERO, placeInBody, new double[DyeTarget.AXES]);
        return placeInBody[0] >= BUMPER_FROM;
    }

    /**
     * Acts on a click with the main hand on the bumper of a finished vehicle, on both sides. An
     * empty hand takes the hook, and who carries it puts it back with whatever he holds. When he
     * cannot have it a text says why. The client only answers whether the click does something.
     *
     * @param vehicle the vehicle; the click is on its bumper ({@link #isOnTheBumper})
     * @param player the player who clicks
     * @return PASS when the click is not for the hook
     */
    static InteractionResult useBumper(VehicleEntity vehicle, Player player) {
        boolean isHolder = vehicle.winchHolderId() == player.getId();
        boolean canTake = player.getMainHandItem().isEmpty() && canCarry(player);
        if (isHooked(vehicle) || !(isHolder || canTake)) {
            return InteractionResult.PASS;
        }
        if (vehicle.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (isHolder) {
            bringBack(vehicle, null);
            return InteractionResult.SUCCESS;
        }
        Component refusal = whyNotTaken(vehicle, player);
        if (refusal == null) {
            vehicle.giveHook(player);
        } else {
            VehicleBuild.tell(player, refusal);
        }
        return InteractionResult.SUCCESS;
    }

    /** Returns why a player cannot have the hook of a vehicle, or null when he can. */
    private static @Nullable Component whyNotTaken(VehicleEntity vehicle, Player player) {
        Player holder = holder(vehicle);
        if (holder != null) {
            return Component.translatable(HELD_BY, holder.getDisplayName());
        }
        if (hookOf(player) != null) {
            return Component.translatable(ONE_HOOK);
        }
        return VehicleDrive.isStanding(vehicle) ? null : Component.translatable(STOP_FIRST);
    }

    /** Returns whether a player can have a hook in his hand: he is on his own feet and awake. */
    private static boolean canCarry(Player player) {
        return player.isAlive()
                && !player.isSpectator()
                && !player.isSleeping()
                && !player.isPassenger();
    }

    /**
     * Puts the hook that a player carries on the block that he clicks. Both sides ask it for each
     * click on a block, before the block or the item in his hand gets its turn. The server does the
     * work, and the client only answers whether the click is for the hook.
     *
     * @param player the player who clicks
     * @param hit the clicked block and place
     * @return whether he carries a hook; then the click ends here, also when the block does not
     *     take it
     */
    static boolean useOnBlock(Player player, BlockHitResult hit) {
        VehicleEntity vehicle = hookOf(player);
        if (vehicle == null) {
            return false;
        }
        if (player instanceof ServerPlayer holder) {
            attach(vehicle, holder, hit.getBlockPos(), hit.getLocation());
        }
        return true;
    }

    /**
     * Puts a carried hook on a block, or tells its holder why that does not work; then he keeps it.
     * No block in the way stops the cable. The place comes from a client that can be changed, so
     * every rule is tested here. Server side.
     *
     * @param jeep the vehicle with the winch
     * @param holder the player who clicks the block
     * @param block the block
     * @param point the clicked place in the level
     * @return whether the hook is on the block now
     */
    static boolean attach(VehicleEntity jeep, ServerPlayer holder, BlockPos block, Vec3 point) {
        Vec3 from = outlet(jeep);
        if (from == null
                || jeep.winchHolderId() != holder.getId()
                || !holder.isWithinBlockInteractionRange(block, REACH_SLACK)) {
            return false;
        }
        if (!canHold(jeep.level(), block)) {
            VehicleBuild.tell(holder, Component.translatable(BLOCK_GONE));
            return false;
        }
        double length = from.distanceTo(point);
        double range = range(jeep.kind());
        if (WinchRule.reach(length, range) == WinchRule.Reach.TOO_FAR) {
            // A range that is no whole number reads rounded down: the first number is the larger.
            VehicleBuild.tell(
                    holder,
                    Component.translatable(TOO_FAR, WinchRule.shownBlocks(length), (int) range));
            return false;
        }
        jeep.hookWinch(block, point.subtract(Vec3.atLowerCornerOf(block)).toVector3f());
        return true;
    }

    /**
     * Returns whether a block can hold a hook: any one that a player can point at. Air and water
     * have no outline. A block in a chunk that is not loaded holds nothing.
     */
    private static boolean canHold(Level level, BlockPos block) {
        return level.isLoaded(block)
                && !level.getBlockState(block).getShape(level, block).isEmpty();
    }

    /**
     * Puts the hook back on the bumper, wherever it is. Server side.
     *
     * @param jeep the vehicle with the winch
     * @param why what the holder reads, or for a hook that nobody carries everyone near it or near
     *     the vehicle; null = no text
     */
    static void bringBack(VehicleEntity jeep, @Nullable Component why) {
        if (why != null) {
            tell(jeep, why);
        }
        jeep.unhookWinch();
        jeep.setFlag(VehicleEntity.WINCH_PULL, false);
    }

    private static void tell(VehicleEntity jeep, Component why) {
        Player holder = holder(jeep);
        if (holder != null) {
            VehicleBuild.tell(holder, why);
            return;
        }
        Vec3 hook = hook(jeep);
        for (Player player : jeep.level().players()) {
            if (player.closerThan(jeep, READS_WITHIN)
                    || (hook != null && hook.closerThan(player.position(), READS_WITHIN))) {
                VehicleBuild.tell(player, why);
            }
        }
    }

    /**
     * Brings the hook back to a vehicle that goes away: it is taken apart, its chunk unloads, or it
     * is on its way through a portal. Server side.
     */
    static void comeLoose(VehicleEntity vehicle) {
        if (!isOnBumper(vehicle)) {
            bringBack(vehicle, Component.translatable(CAME_LOOSE));
        }
    }

    // ---- The key ----

    /**
     * Takes the hook off, or hooks the cable onto the nearest thing ahead that can hold it. With
     * nothing in reach it does nothing, and neither while a player carries the hook. Server side.
     *
     * @param vehicle a vehicle with a driver
     */
    static void useKey(VehicleEntity vehicle) {
        if (isHooked(vehicle)) {
            bringBack(vehicle, null);
            return;
        }
        LivingEntity driver = vehicle.getControllingPassenger();
        Vec3 from = outlet(vehicle);
        double range = range(vehicle.kind());
        if (driver == null
                || from == null
                || range <= 0.0
                || !vehicle.isComplete()
                || !isOnBumper(vehicle)) {
            return;
        }

        Search search = new Search(vehicle, from, range);
        search.lookAtBlocks();
        search.lookAtVehicles();
        Found found = search.best();
        if (found.block != null) {
            vehicle.hookWinch(found.block, MIDDLE);
        } else if (found.anchor != null) {
            vehicle.hookWinch(found.anchor, found.offset);
        }
    }

    /** The nearest place of one kind that can hold the hook. */
    private static final class Found {
        private double distance = Double.POSITIVE_INFINITY;
        private @Nullable BlockPos block;
        private @Nullable VehicleEntity anchor;
        private Vector3f offset = new Vector3f();

        private void take(BlockPos newBlock, double newDistance) {
            distance = newDistance;
            block = newBlock;
            anchor = null;
        }

        private void take(VehicleEntity newAnchor, Vector3f newOffset, double newDistance) {
            distance = newDistance;
            block = null;
            anchor = newAnchor;
            offset = newOffset;
        }
    }

    /**
     * Looks for the nearest place that can hold the hook: in the reach of the cable, ahead of the
     * car, and with no block in the way. From a hole it takes a place at the very edge only when
     * there is no better one: that one is itself in the way of a car that comes up to it. It reads
     * loaded chunks only.
     */
    private static final class Search {
        private final VehicleEntity vehicle;
        private final Level level;
        private final Vec3 from;
        private final double range;
        private final float yaw;

        /** The nearest place to which the car can come. */
        private final Found good = new Found();

        /** The nearest one that leaves the car no room on the bank. */
        private final Found atTheEdge = new Found();

        private Search(VehicleEntity vehicle, Vec3 from, double range) {
            this.vehicle = vehicle;
            this.level = vehicle.level();
            this.from = from;
            this.range = range;
            this.yaw = vehicle.getYRot();
        }

        private Found best() {
            return good.distance < Double.POSITIVE_INFINITY ? good : atTheEdge;
        }

        /**
         * Returns the kind of a place. A car needs room on the bank for its front wheels, and the
         * cable lifts it by so much and no more.
         *
         * @param hook the place in the world
         * @param inside how far the place is inside of what stands there, in blocks
         * @param bank the height of the bank on which that thing stands; negative infinity = the
         *     car is on no lower ground
         * @return the kind, or null when the hook would let go there at once
         */
        private @Nullable Found kindOf(Vec3 hook, double inside, double bank) {
            double wayX = from.x - hook.x;
            double wayZ = from.z - hook.z;
            double flat = Math.sqrt(wayX * wayX + wayZ * wayZ);
            double rise = bank - vehicle.getY();
            if (rise <= CLIMBS) {
                return flat > WinchRule.SHORTEST ? good : null;
            }
            VehicleSpec spec = vehicle.spec();
            double back = inside + spec.nose() - spec.wheelForward()[0] + ROOM_ON_THE_BANK;
            double share = flat > back ? back / flat : 1.0;
            boolean hasRoom =
                    rise <= WinchRule.MOST_RISE
                            && hasGround(level, hook.x + share * wayX, hook.z + share * wayZ, bank);
            return hasRoom ? good : atTheEdge;
        }

        /** Looks at every block column in the triangle that holds the reach of the cable. */
        private void lookAtBlocks() {
            double side = range / Math.cos(Math.toRadians(WinchRule.REACH_DEGREES));
            float left = yaw - (float) WinchRule.REACH_DEGREES;
            float right = yaw + (float) WinchRule.REACH_DEGREES;
            double leftX = VehicleSpec.offsetX(side, 0.0, left);
            double leftZ = VehicleSpec.offsetZ(side, 0.0, left);
            double rightX = VehicleSpec.offsetX(side, 0.0, right);
            double rightZ = VehicleSpec.offsetZ(side, 0.0, right);
            int lastX = Mth.floor(from.x + Math.max(0.0, Math.max(leftX, rightX)));
            int lastZ = Mth.floor(from.z + Math.max(0.0, Math.max(leftZ, rightZ)));
            int firstZ = Mth.floor(from.z + Math.min(0.0, Math.min(leftZ, rightZ)));
            for (int x = Mth.floor(from.x + Math.min(0.0, Math.min(leftX, rightX)));
                    x <= lastX;
                    x++) {
                for (int z = firstZ; z <= lastZ; z++) {
                    lookAtColumn(x, z);
                }
            }
        }

        private void lookAtColumn(int x, int z) {
            double east = x + 0.5 - from.x;
            double south = z + 0.5 - from.z;
            double forward = VehicleSpec.forwardOf(east, south, yaw);
            double left = VehicleSpec.leftOf(east, south, yaw);
            double squared = east * east + south * south;
            double up = Math.sqrt(Math.max(0.0, range * range - squared));
            BlockGetter chunk = null;
            for (int y = Mth.floor(from.y - up); y <= Mth.floor(from.y + up); y++) {
                double above = y + 0.5 - from.y;
                double distance = Math.sqrt(squared + above * above);
                if (distance >= good.distance
                        || !WinchRule.reaches(forward, left, distance, range)) {
                    continue;
                }
                if (chunk == null) {
                    chunk = VehicleTerrain.chunkAt(level, x, z);
                }
                if (chunk == null) {
                    return;
                }
                BlockPos cell = new BlockPos(x, y, z);
                if (!chunk.getBlockState(cell).is(VehicleInit.WINCH_ANCHOR)) {
                    continue;
                }
                Vec3 hook = Vec3.atCenterOf(cell);
                Found kind = kindOf(hook, HALF_BLOCK, bankUnder(vehicle, cell));
                if (kind != null && distance < kind.distance && isFreeTo(hook, cell)) {
                    kind.take(cell, distance);
                }
            }
        }

        private void lookAtVehicles() {
            AABB area = AABB.ofSize(from, 2.0 * range, 2.0 * range, 2.0 * range);
            for (VehicleSectionEntity section :
                    level.getEntitiesOfClass(VehicleSectionEntity.class, area)) {
                VehicleEntity other = section.parent();
                if (other == null || other == vehicle) {
                    continue;
                }
                Vector3f place = placeInViewOn(other, section.index());
                if (place == null) {
                    continue;
                }
                Vec3 hook = onVehicle(other, place);
                double distance = from.distanceTo(hook);
                Found kind = kindOf(nearSideOf(other), 0.0, other.getY());
                if (kind != null && distance < kind.distance) {
                    kind.take(other, place, distance);
                }
            }
        }

        /** Returns the place in the outline of another vehicle to which the car comes first. */
        private Vec3 nearSideOf(VehicleEntity other) {
            VehicleSpec spec = other.spec();
            double east = from.x - other.getX();
            double south = from.z - other.getZ();
            double halfWidth = spec.bodyWidth() / 2.0;
            double forward = VehicleSpec.forwardOf(east, south, other.getYRot());
            double left = VehicleSpec.leftOf(east, south, other.getYRot());
            return other.position()
                    .add(
                            RiderSeats.inWorld(
                                    Math.clamp(forward, spec.tail(), spec.nose()),
                                    Math.clamp(left, -halfWidth, halfWidth),
                                    0.0,
                                    other.getYRot()));
        }

        /**
         * Returns a place on a section of another vehicle to which the hook can fly, or null. At
         * the edge of a hole the nearest one is often hidden by the bank. Then the top of the
         * section counts, and at last its middle.
         */
        private @Nullable Vector3f placeInViewOn(VehicleEntity other, int section) {
            double east = from.x - other.getX();
            double south = from.z - other.getZ();
            VehicleSpec.Section box = other.spec().sections().get(section);
            Vector3f place =
                    placeOn(
                            other.spec(),
                            section,
                            VehicleSpec.forwardOf(east, south, other.getYRot()),
                            VehicleSpec.leftOf(east, south, other.getYRot()),
                            from.y - other.getY());
            if (isInView(other, place)) {
                return place;
            }
            place.z = (float) box.openTop();
            if (isInView(other, place)) {
                return place;
            }
            place.set(box.forward(), box.left(), (box.bottom() + box.openTop()) / 2.0);
            return isInView(other, place) ? place : null;
        }

        private boolean isInView(VehicleEntity other, Vector3f place) {
            Vec3 hook = onVehicle(other, place);
            Vec3 way = hook.subtract(from);
            return WinchRule.reaches(
                            VehicleSpec.forwardOf(way.x, way.z, yaw),
                            VehicleSpec.leftOf(way.x, way.z, yaw),
                            way.length(),
                            range)
                    && isFreeTo(hook, null);
        }

        private boolean isFreeTo(Vec3 place, @Nullable BlockPos target) {
            BlockHitResult hit =
                    level.clip(
                            new ClipContext(
                                    from,
                                    place,
                                    ClipContext.Block.COLLIDER,
                                    ClipContext.Fluid.NONE,
                                    vehicle));
            return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target);
        }
    }

    /**
     * Returns the place on a section of a vehicle that is nearest to a point. It is on the body and
     * not on the solid box, whose corners stand out of the model at a slant.
     *
     * @param spec the vehicle that takes the hook
     * @param section the index of the section
     * @param forward the point, in blocks ahead of that vehicle's place
     * @param left the point, in blocks to the left of it
     * @param up the point, in blocks above it
     * @return the place in the same frame
     */
    static Vector3f placeOn(VehicleSpec spec, int section, double forward, double left, double up) {
        VehicleSpec.Section box = spec.sections().get(section);
        double half = box.size() / 2.0;
        double halfWidth = spec.bodyWidth() / 2.0;
        return new Vector3f(
                (float) Math.clamp(forward, box.forward() - half, box.forward() + half),
                (float)
                        Math.clamp(
                                left,
                                Math.max(box.left() - half, -halfWidth),
                                Math.min(box.left() + half, halfWidth)),
                (float) Math.clamp(up, box.bottom(), box.openTop()));
    }

    // ---- The bank ----

    /**
     * Returns whether a vehicle stands in a hole or before a bank, and the thing that holds its
     * hook stands on top. Both sides ask it when the hook is near.
     *
     * @param vehicle the vehicle with the winch
     */
    static boolean isBelowTheBankOfItsHook(VehicleEntity vehicle) {
        BlockPos block = vehicle.winchBlock();
        VehicleEntity anchor = anchor(vehicle);
        double bank = Double.NEGATIVE_INFINITY;
        if (block != null) {
            bank = bankUnder(vehicle, block);
        } else if (anchor != null) {
            bank = anchor.getY();
        }
        return bank > vehicle.getY() + CLIMBS;
    }

    /**
     * Returns the height of the bank on which a trunk or a post stands, or negative infinity for
     * one on ground that the vehicle can drive on, and for one on a pillar or on a thin wall.
     */
    private static double bankUnder(VehicleEntity vehicle, BlockPos anchor) {
        Level level = vehicle.level();
        double top = groundUnder(level, anchor, vehicle.getY());
        if (top <= vehicle.getY() + CLIMBS) {
            return Double.NEGATIVE_INFINITY;
        }
        Vec3 middle = Vec3.atCenterOf(anchor);
        Vec3 way = middle.subtract(vehicle.position()).horizontal().normalize();
        int deep =
                1
                        + groundAlong(level, middle, way, top)
                        + groundAlong(level, middle, way.reverse(), top);
        return deep >= SHALLOWEST_BANK ? top : Double.NEGATIVE_INFINITY;
    }

    /** Returns how many blocks the bank goes on from a place, up to the depth that is enough. */
    private static int groundAlong(Level level, Vec3 from, Vec3 way, double bank) {
        int blocks = 0;
        Vec3 next = from.add(way);
        while (blocks < SHALLOWEST_BANK - 1 && hasGround(level, next.x, next.z, bank)) {
            blocks++;
            next = next.add(way);
        }
        return blocks;
    }

    /**
     * Returns the height of the ground on which a trunk or a post stands, or negative infinity when
     * that is not above a height.
     */
    private static double groundUnder(Level level, BlockPos anchor, double lowest) {
        BlockGetter chunk = VehicleTerrain.chunkAt(level, anchor.getX(), anchor.getZ());
        BlockPos.MutableBlockPos cell = anchor.mutable();
        for (int y = anchor.getY() - 1; chunk != null && y >= Mth.floor(lowest); y--) {
            cell.setY(y);
            double top = topOf(chunk, cell);
            if (top > 0.0 && !chunk.getBlockState(cell).is(VehicleInit.WINCH_ANCHOR)) {
                return y + top;
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    /** Returns whether a column has ground about as high as a bank, or is not loaded. */
    private static boolean hasGround(Level level, double x, double z, double bank) {
        BlockGetter chunk = VehicleTerrain.chunkAt(level, Mth.floor(x), Mth.floor(z));
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(bank + CLIMBS); chunk != null && y > bank - 2.0 * CLIMBS; y--) {
            cell.set(Mth.floor(x), y, Mth.floor(z));
            double top = topOf(chunk, cell);
            if (top > 0.0) {
                return y + top >= bank - CLIMBS;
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
     * client whether the cable pulls. Server side.
     */
    static void tick(VehicleEntity vehicle) {
        if (vehicle.winchHolderId() != 0) {
            carry(vehicle);
        } else if (isHooked(vehicle) && !holds(vehicle)) {
            comeLoose(vehicle);
        }
        vehicle.setFlag(VehicleEntity.WINCH_PULL, isHooked(vehicle) && vehicle.flag(CarModel.GAS));
    }

    /** At the end of the cable nothing holds the player back: the hook slips out of his hand. */
    private static void carry(VehicleEntity vehicle) {
        Player holder = holder(vehicle);
        if (holder == null || !canCarry(holder)) {
            bringBack(vehicle, null);
        } else if (WinchRule.reach(cableLength(vehicle), range(vehicle.kind()))
                == WinchRule.Reach.TOO_FAR) {
            bringBack(vehicle, Component.translatable(CABLE_ENDED));
        }
    }

    /**
     * Returns whether the block or the vehicle still holds the hook. Nothing else lets it go: not
     * the driver who gets out, and not the car that has come to its hook or has passed it.
     */
    private static boolean holds(VehicleEntity vehicle) {
        BlockPos block = vehicle.winchBlock();
        boolean isThere = block == null ? anchor(vehicle) != null : canHold(vehicle.level(), block);
        return isThere && !WinchRule.isTooLong(cableLength(vehicle), range(vehicle.kind()));
    }
}
