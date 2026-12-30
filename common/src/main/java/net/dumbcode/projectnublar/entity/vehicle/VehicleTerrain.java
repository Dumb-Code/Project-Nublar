package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.EdgeSlide;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGround;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGrounds;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Reads the ground under a vehicle: what it is made of, how it slopes, how far down it is and how
 * deep the water on it is. It reads loaded chunks only and changes nothing in the world. Both sides
 * use it, each on its own thread.
 */
public final class VehicleTerrain {
    /** In water deeper than this a vehicle is slower, in blocks. */
    private static final double SHALLOW_WATER = 0.25;

    /** In water as deep as this a vehicle sinks and crawls, in blocks. */
    private static final double DEEP_WATER = 1.0;

    /**
     * In water as deep as this the engine stalls, in blocks above the vehicle's place. It lies
     * between two blocks of water and three: two are 1.89 on a flat floor and 2.01 on mud, and
     * three are 2.39 when the lowest one is in a slab.
     */
    public static final double STALL_WATER = 2.1;

    /** The depth is measured up to so many blocks of water; deeper water changes nothing. */
    private static final int MOST_WATER_BLOCKS = 4;

    /** A cover as thin as a carpet does not count: the ground is what lies under it, in blocks. */
    public static final double THIN_COVER = 0.125;

    /** A car that slides off an edge looks for its ground at most this far below, in blocks. */
    private static final double MOST_SLIDE_DOWN = 4.0;

    /**
     * A car whose body is carried farther than this from its middle, in blocks, on all four sides
     * lies firmly. On a pillar one block wide it does not.
     */
    private static final double CARRIED_FROM = 0.51;

    /** The place of a vehicle can be this far above or below its ground, in blocks. */
    private static final double ROUNDING = 1.0E-3;

    private VehicleTerrain() {
        throw new AssertionError("No instances");
    }

    // ---- What the ground is made of ----

    /**
     * Writes how the ground under the rear point and the water change the speed, the grip and the
     * brake.
     *
     * @param vehicle the vehicle
     * @param out takes the three factors
     */
    public static void ground(VehicleEntity vehicle, GroundKind.Factors out) {
        VehicleHandling handling = vehicle.kind().handling();
        VehicleHandling.GroundTable table = handling.ground();
        GroundKind kind = kind(vehicle);
        VehicleHandling.Surface surface = kind.on(table);
        double water = vehicle.getFluidHeight(FluidTags.WATER);
        double speed = surface.speed();
        if (isStalled(vehicle)) {
            speed = 0.0;
        } else if (water >= DEEP_WATER) {
            speed = table.deepWaterSpeed() / handling.engine().topSpeed();
        } else if (water >= SHALLOW_WATER) {
            speed *= table.wadeSpeedShare();
        }
        out.set(speed, surface.grip(), kind == GroundKind.ICE ? surface.grip() : 1.0);
    }

    /** Returns whether the water at a vehicle is so deep that it sinks slowly and crawls. */
    static boolean isInDeepWater(VehicleEntity vehicle) {
        return vehicle.getFluidHeight(FluidTags.WATER) >= DEEP_WATER;
    }

    /**
     * Measures the water at a vehicle and keeps the depth until the next tick. In the tick in which
     * the engine stalls the riders read why. Both sides call it once per tick of the vehicle,
     * before it drives.
     *
     * @param vehicle the vehicle
     */
    static void tickWater(VehicleEntity vehicle) {
        boolean wasStalled = isStalled(vehicle);
        double water = vehicle.getFluidHeight(FluidTags.WATER);
        vehicle.terrain.waterDepth = water < DEEP_WATER ? water : depthAtThePlace(vehicle);
        if (!wasStalled && isStalled(vehicle)) {
            VehicleRiders.engineStalled(vehicle);
        }
    }

    /**
     * Returns how high the water stands above the place of a vehicle, in blocks. Vanilla looks no
     * higher than the box of the entity, and at the blocks beside it too.
     */
    private static double depthAtThePlace(VehicleEntity vehicle) {
        double place = vehicle.getY();
        int x = Mth.floor(vehicle.getX());
        int z = Mth.floor(vehicle.getZ());
        BlockGetter chunk = chunkAt(vehicle.level(), x, z);
        if (chunk == null) {
            return 0.0;
        }

        BlockPos.MutableBlockPos cell = vehicle.terrain.cell;
        int lowest = Mth.floor(place + ROUNDING);
        if (!chunk.getFluidState(cell.set(x, lowest, z)).is(FluidTags.WATER)) {
            // Mud and a dry slab fill only a part of the cell in which the vehicle stands.
            lowest++;
        }
        double surface = place;
        for (int y = lowest; y < lowest + MOST_WATER_BLOCKS; y++) {
            FluidState fluid = chunk.getFluidState(cell.set(x, y, z));
            if (!fluid.is(FluidTags.WATER)) {
                break;
            }
            surface = y + fluid.getOwnHeight();
        }
        return Math.max(0.0, surface - place);
    }

    /**
     * Returns how high the water stood above the place of a vehicle in this tick, in blocks. It
     * reads no block, so everybody may ask, also in each frame. Water deeper than {@link
     * #STALL_WATER} can be deeper than this says.
     *
     * @param vehicle the vehicle
     */
    public static double waterDepth(VehicleEntity vehicle) {
        return vehicle.terrain.waterDepth;
    }

    /**
     * Returns whether deep water has stopped the engine of a vehicle, with a driver or with none.
     * Only a cable moves it then. It runs again by itself in water less than three blocks deep.
     *
     * @param vehicle the vehicle
     */
    public static boolean isStalled(VehicleEntity vehicle) {
        return waterDepth(vehicle) >= STALL_WATER;
    }

    /**
     * Returns the kind of the block on which the rear point of a vehicle stands. A thin layer of
     * snow counts, a carpet does not. Where no ground is near, over a cliff or in the air, it is
     * still the kind that the vehicle had last.
     *
     * @param vehicle the vehicle
     */
    public static GroundKind kind(VehicleEntity vehicle) {
        GroundKind found = kindUnderRearPoint(vehicle);
        if (found != null) {
            vehicle.terrain.lastKind = found;
        }
        return vehicle.terrain.lastKind;
    }

    private static @Nullable GroundKind kindUnderRearPoint(VehicleEntity vehicle) {
        VehicleSpec spec = vehicle.spec();
        float yaw = vehicle.getYRot();
        int x = Mth.floor(vehicle.getX() + VehicleSpec.offsetX(spec.rearPoint(), 0.0, yaw));
        int z = Mth.floor(vehicle.getZ() + VehicleSpec.offsetZ(spec.rearPoint(), 0.0, yaw));
        BlockGetter chunk = chunkAt(vehicle.level(), x, z);
        if (chunk == null) {
            return null;
        }

        BlockPos.MutableBlockPos cell = vehicle.terrain.cell;
        int lowest = Mth.floor(vehicle.getY() - reach(spec));
        for (int y = Mth.floor(vehicle.getY() + ROUNDING); y >= lowest; y--) {
            BlockState state = chunk.getBlockState(cell.set(x, y, z));
            if (state.isAir()) {
                continue;
            }
            GroundKind tagged = GroundKind.tagged(state);
            if (tagged != null) {
                return tagged;
            }
            // Plants and water hold no car, and a carpet only covers the ground.
            VoxelShape shape = state.getCollisionShape(chunk, cell);
            if (shape.max(Direction.Axis.Y) > THIN_COVER) {
                return GroundKind.GRASS;
            }
        }
        return null;
    }

    // ---- How the ground lies ----

    /**
     * Sets a pose on the ground under the wheels. Steps of up to one block are smooth slopes, and
     * beside a drop the car leans by at most one block ({@link WheelGround}). Where nothing holds a
     * wheel the pose keeps the tilt that it has, and the height above the <b>vehicle's place</b>.
     * That place can climb a stair or fall from it in the same tick, and the pose goes with it then
     * by up to a block. A reader that draws the car must smooth the height.
     *
     * <p>This is the ground for the picture and the seats. The car itself drives on that of {@link
     * #poseOfTheCar}, which is less deep ({@link WheelGrounds}).
     *
     * @param vehicle the vehicle; it stands
     * @param out the pose of this vehicle, made for its number of wheels
     */
    public static void groundPose(VehicleEntity vehicle, GroundPose out) {
        solve(vehicle, wheels(vehicle).drawn(), out);
    }

    /**
     * Sets the pose of the last read of {@link #groundPose}, and reads the ground only when the
     * vehicle has moved since. This is for a look at the vehicle, in each frame and tick. When the
     * ground of a parked vehicle changes, a wheel goes to it at once after a tick with no read, and
     * in small steps when there is a read in each tick. The picture reads it once in 20 ticks, so
     * with a read by each look it would find a wheel halfway and keep it there for a second.
     *
     * @param vehicle the vehicle
     * @param out the pose of this vehicle, made for its number of wheels
     */
    static void lastGroundPose(VehicleEntity vehicle, GroundPose out) {
        WheelGrounds last = vehicle.terrain.wheels(vehicle.spec());
        boolean isRead =
                last.driven()
                        .isAt(vehicle.getX(), vehicle.getY(), vehicle.getZ(), vehicle.getYRot());
        solve(vehicle, (isRead ? last : wheels(vehicle)).drawn(), out);
    }

    private static void solve(VehicleEntity vehicle, WheelGround wheels, GroundPose out) {
        VehicleSpec spec = vehicle.spec();
        GroundPose.solve(
                out,
                wheels,
                spec.wheelForward(),
                spec.wheelLeft(),
                spec.baseline(),
                spec.track(),
                BodySprings.Setting.STRONG.travel(vehicle.kind() == VehicleKind.TRUCK));
    }

    /** Reads the ground under the wheels. The answer holds until the next question. */
    private static WheelGrounds wheels(VehicleEntity vehicle) {
        State state = vehicle.terrain;
        WheelGrounds wheels = state.wheels(vehicle.spec());
        double x = vehicle.getX();
        double y = vehicle.getY();
        double z = vehicle.getZ();
        int ticks = vehicle.tickCount - state.lastTick;
        if (ticks == 0 && wheels.driven().isAt(x, y, z, vehicle.getYRot())) {
            // The wheels go on once per tick, however many ask.
            return wheels;
        }
        if (ticks > 1 || VehicleDrive.isInTheAir(vehicle)) {
            wheels.forget();
        }
        state.lastTick = vehicle.tickCount;
        state.lookAt(vehicle, wheels.reach());
        wheels.read(state, x, y, z, vehicle.getYRot());
        state.lookAway();
        return wheels;
    }

    /**
     * Returns how the car that this side runs lies on the ground now. The object is reused, and it
     * keeps the last tilt where no wheel has ground.
     */
    static GroundPose poseOfTheCar(VehicleEntity vehicle) {
        GroundPose pose = vehicle.terrain.pose(vehicle.spec());
        solve(vehicle, wheels(vehicle).driven(), pose);
        return pose;
    }

    /** Returns the ground that the car drives on, as it was read last on this side. */
    static WheelGround lastWheels(VehicleEntity vehicle) {
        return vehicle.terrain.wheels(vehicle.spec()).driven();
    }

    /** Returns what {@link #groundPose} has read last for this vehicle on this side. */
    static WheelGround lastDrawnWheels(VehicleEntity vehicle) {
        return vehicle.terrain.wheels(vehicle.spec()).drawn();
    }

    /**
     * Returns the height of the ground under the two wheels of an axle above the place of a
     * vehicle, in blocks: that of the lower one. It is NaN when a wheel has none in reach.
     *
     * @param vehicle the vehicle
     * @param axle the index of the axle; 0 = the front one
     */
    static double groundUnderAxle(VehicleEntity vehicle, int axle) {
        VehicleSpec spec = vehicle.spec();
        double forward = spec.wheelForward()[axle];
        double left = spec.track() / 2.0;
        State state = vehicle.terrain;
        state.lookAt(vehicle, reach(spec));
        double top =
                Math.min(
                        state.topUnder(vehicle, forward, left),
                        state.topUnder(vehicle, forward, -left));
        state.lookAway();
        return top - vehicle.getY();
    }

    /** Returns whether a wheel of a car in the air is on the ground: its nose or a side is low. */
    static boolean touchesGround(VehicleEntity vehicle, CarState car) {
        State state = vehicle.terrain;
        state.lookAt(vehicle, reach(vehicle.spec()));
        boolean touches =
                state.wheels(vehicle.spec())
                        .driven()
                        .touches(
                                state,
                                vehicle.getX(),
                                vehicle.getY(),
                                vehicle.getZ(),
                                vehicle.getYRot(),
                                car.airPitch,
                                car.airRoll);
        state.lookAway();
        return touches;
    }

    /**
     * Returns the way down from a vehicle to what it would stand on, or NaN when that is deeper
     * than a limit or not loaded. The vehicle does not move.
     *
     * @param vehicle the vehicle
     * @param most the deepest way that counts, in blocks
     */
    static double wayDown(VehicleEntity vehicle, double most) {
        VehicleMover.Surroundings around = VehicleMover.surroundings();
        double x = vehicle.getX();
        double y = vehicle.getY();
        double z = vehicle.getZ();
        around.setBoxes(vehicle, vehicle.getYRot(), vehicle.getYRot());
        around.startRegion();
        around.cover(around.after, x, z);
        double reach = most + CarSpace.GROUND_REACH;
        AABB region = around.region(y - reach, y);
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return Double.NaN;
        }
        around.collectStoppers(vehicle, region);
        around.space.at(x, y, z);
        around.space.move(around.after, 0.0, -reach, 0.0, 0.0, vehicle.terrain.way);
        double down = y - around.space.y();
        return vehicle.terrain.way.cutY && down <= most + ROUNDING ? down : Double.NaN;
    }

    /**
     * Lets a car that has no wheel on the ground, and lies on an edge with its body only, slide on
     * toward its free side by one tick ({@link EdgeSlide}). A car whose cable pulls it does not
     * slide: the cable holds it.
     *
     * @param vehicle the vehicle
     * @param car the state of the car; its slide changes
     * @return whether it slides; false also when no side is free
     */
    static boolean slidesOff(VehicleEntity vehicle, CarState car) {
        if (car.winch.isPulling() || !hangsOnAnEdge(vehicle)) {
            return false;
        }
        VehicleMover.Surroundings around = VehicleMover.surroundings();
        double x = vehicle.getX();
        double y = vehicle.getY();
        double z = vehicle.getZ();
        double under = lastWheels(vehicle).highestUnderWheels();
        double down =
                under > y - MOST_SLIDE_DOWN
                        ? y - under - VehicleSpec.STEP_HEIGHT
                        : MOST_SLIDE_DOWN - VehicleSpec.STEP_HEIGHT;
        around.setBoxes(vehicle, vehicle.getYRot(), vehicle.getYRot());
        around.startRegion();
        around.cover(around.after, x - EdgeSlide.MOST_WAY, z - EdgeSlide.MOST_WAY);
        around.cover(around.after, x + EdgeSlide.MOST_WAY, z + EdgeSlide.MOST_WAY);
        AABB region = around.region(y - down, y + around.highest());
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return false;
        }
        around.collectStoppers(vehicle, region);
        around.space.at(x, y, z);
        return EdgeSlide.push(car, around.space, around.after, vehicle.getYRot(), down);
    }

    /**
     * Returns whether a vehicle that stands has no wheel on the ground and lies on an edge with its
     * body only, so that it slides off. On a bridge with gaps it lies firmly, and on the deck of a
     * truck or on a big animal it is carried. An unfinished vehicle stays where it is built.
     *
     * @param vehicle the vehicle
     */
    static boolean hangsOnAnEdge(VehicleEntity vehicle) {
        return vehicle.isComplete() && wheels(vehicle).driven().isHanging() && !isCarried(vehicle);
    }

    /**
     * Returns whether a vehicle was over a side edge when its ground was read last on this side. A
     * car of another player is drawn a little late and a little too low, so nobody can ask {@link
     * #hangsOnAnEdge} about its box.
     *
     * @param vehicle the vehicle
     * @param withEveryWheel whether every wheel must have lost its ground
     */
    public static boolean wasOverASide(VehicleEntity vehicle, boolean withEveryWheel) {
        WheelGround wheels = lastWheels(vehicle);
        return wheels.isOverASide() && (!withEveryWheel || wheels.isHanging());
    }

    private static boolean isCarried(VehicleEntity vehicle) {
        VehicleMover.Surroundings around = VehicleMover.surroundings();
        double x = vehicle.getX();
        double y = vehicle.getY();
        double z = vehicle.getZ();
        around.setBoxes(vehicle, vehicle.getYRot(), vehicle.getYRot());
        around.startRegion();
        around.cover(around.after, x, z);
        AABB region = around.region(y - CarSpace.GROUND_REACH, y + CarSpace.EDGE_FALL);
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return true;
        }
        around.space.at(x, y, z);
        if (around.space.isCarriedAround(around.after, CARRIED_FROM)) {
            return true;
        }
        around.space.clear();
        around.collectStoppers(vehicle, region);
        return around.space.isAtEdge(around.after);
    }

    /** Returns how far below its place a vehicle looks for ground to drive on, in blocks. */
    private static double reach(VehicleSpec spec) {
        return spec.length() / 2.0;
    }

    static @Nullable BlockGetter chunkAt(Level level, int x, int z) {
        return level.getChunkForCollisions(
                SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    }

    /**
     * What this class keeps for one vehicle, in the field {@code terrain} of the vehicle. It is
     * also the world of block columns that {@link WheelGround} reads.
     */
    static final class State implements WheelGround.Columns {
        /** The places of the four samples in a column whose top is not one flat face. */
        private static final double NEAR = 0.25;

        private static final double FAR = 0.75;

        private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        private final CarSpace.Way way = new CarSpace.Way();

        /** What {@link VehicleFoliage} looks through; the field stands here to save one more. */
        final VehicleFoliage.Way leaves = new VehicleFoliage.Way();

        /** The kind of ground on which the rear point stood last. */
        private GroundKind lastKind = GroundKind.GRASS;

        /** How high the water stood above the vehicle's place in this tick, in blocks. */
        private double waterDepth;

        /**
         * Whether the mover or the guard has met a lily pad near the vehicle. {@link
         * VehicleFoliage} then looks which of them it goes through.
         */
        boolean isAtCover;

        private @Nullable WheelGrounds wheels;

        /** The tick of the vehicle in which its wheels were read last. */
        private int lastTick;

        /** How the car that this side runs stood last. */
        private @Nullable GroundPose pose;

        // Only set while a question runs.
        private @Nullable Level level;
        private @Nullable BlockGetter chunk;
        private int chunkX;
        private int chunkZ;
        private double lowest;
        private double highest;

        private WheelGrounds wheels(VehicleSpec spec) {
            if (wheels == null) {
                wheels =
                        new WheelGrounds(
                                spec.nose(),
                                spec.tail(),
                                spec.wheelForward(),
                                spec.wheelLeft(),
                                reach(spec));
            }
            return wheels;
        }

        private GroundPose pose(VehicleSpec spec) {
            if (pose == null) {
                pose = new GroundPose(spec.wheelCount());
            }
            return pose;
        }

        private void lookAt(VehicleEntity vehicle, double reach) {
            level = vehicle.level();
            chunk = null;
            chunkX = Integer.MIN_VALUE;
            lowest = vehicle.getY() - reach;
            // Another player's car is drawn a little late, so it can still be below its ledge.
            highest = vehicle.getY() + VehicleSpec.STEP_HEIGHT + ROUNDING;
        }

        private double topUnder(VehicleEntity vehicle, double forward, double left) {
            float yaw = vehicle.getYRot();
            return top(
                    Mth.floor(vehicle.getX() + VehicleSpec.offsetX(forward, left, yaw)),
                    Mth.floor(vehicle.getZ() + VehicleSpec.offsetZ(forward, left, yaw)));
        }

        /** Holds no level between two ticks. */
        private void lookAway() {
            level = null;
            chunk = null;
        }

        /**
         * Returns the mean height of the ground in a column. What reaches higher than a ledge that
         * the vehicle climbs is a wall: it gives a height above that.
         */
        @Override
        public double top(int x, int z) {
            int newChunkX = SectionPos.blockToSectionCoord(x);
            int newChunkZ = SectionPos.blockToSectionCoord(z);
            if (newChunkX != chunkX || newChunkZ != chunkZ) {
                chunkX = newChunkX;
                chunkZ = newChunkZ;
                chunk = level.getChunkForCollisions(newChunkX, newChunkZ);
            }
            if (chunk == null) {
                return Double.NaN;
            }

            for (int y = Mth.floor(highest); y >= Mth.floor(lowest); y--) {
                BlockState state = chunk.getBlockState(cell.set(x, y, z));
                if (state.isAir()) {
                    continue;
                }
                VoxelShape shape = state.getCollisionShape(chunk, cell);
                if (shape.isEmpty()) {
                    continue;
                }
                if (state.is(TagInit.THIN_WATER_COVER)) {
                    // A vehicle goes through a lily pad.
                    continue;
                }
                double top = y + meanTop(shape);
                return top >= lowest ? top : Double.NaN;
            }
            return Double.NaN;
        }

        /** Returns the mean of the four samples; a sample with no shape counts as the bottom. */
        private static double meanTop(VoxelShape shape) {
            double highest = shape.max(Direction.Axis.Y);
            double sum =
                    topAt(shape, NEAR, NEAR)
                            + topAt(shape, NEAR, FAR)
                            + topAt(shape, FAR, NEAR)
                            + topAt(shape, FAR, FAR);
            return sum == 4.0 * highest ? highest : sum / 4.0;
        }

        private static double topAt(VoxelShape shape, double x, double z) {
            return Math.max(0.0, shape.max(Direction.Axis.Y, z, x));
        }
    }
}
