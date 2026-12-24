package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dumbcode.projectnublar.client.renderer.IrisHook;
import net.dumbcode.projectnublar.client.renderer.RecolourMode;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.LightPool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.jetbrains.annotations.Nullable;

/**
 * The light that the lamps of one vehicle lay on the ground: the soft warm light ahead of the
 * headlights and the red shine behind the rear lamps. It is a picture ({@link LightPicture}) on the
 * tops of the blocks, laid as the game lays the shadow of an animal.
 *
 * <p>Each client tick finds the block tops that the light can reach and how much of it each one
 * gets. Those tops stay where they are in the world. Each frame moves only the picture over them,
 * with the drawn place of the vehicle, so nothing steps from block to block and nothing lags.
 *
 * <p>Client thread only.
 */
public final class GroundLight {
    /** The light of the vehicle that a frame draws. A vehicle whose lamps are off has none. */
    private static final DataTicket<GroundLight> LIGHT =
            DataTicket.create("projectnublar_vehicle_ground_light", GroundLight.class);

    /** How far the road goes to the colour of the headlights, 0 to 1. */
    private static final double ROAD_ALPHA = 0.30;

    /** The same for the red shine, with the lights on and while the driver brakes. */
    private static final double SHINE_ALPHA = 0.10;

    private static final double BRAKING_SHINE_ALPHA = 0.22;

    /**
     * With a shader pack both lights, and the beam in the air, have this share of their strength. A
     * pack takes them for glowing things and makes them brighter, and the road would vanish under
     * them. The value is worked out for BSL 10.1.9: there the light on the ground is then as strong
     * against the night road as in the plain game. It holds for every pack.
     */
    private static final double PACK_SHARE = 0.27;

    private static final int MOST_ROAD_QUADS = 640;
    private static final int MOST_SHINE_QUADS = 96;

    /** The sides of the squares of block columns that hold the two lights; powers of two. */
    private static final int ROAD_GRID = 64;

    private static final int SHINE_GRID = 32;

    /** The picture lies under everything else that is see-through, as glass, slime and shadows. */
    private static final int UNDER_ALL = -1;

    /** Which vehicles of this client have a red shine. */
    private static final ShineRank SHINES = new ShineRank();

    private final Tick now = new Tick();
    private final LevelGround level = new LevelGround();
    private final Placement drawn = new Placement();
    private final TailHalo halo = new TailHalo();

    /**
     * The two lights, made when the lamps first need them. They are large, so the vehicle keeps
     * them while its lamps are dark: a driver brakes all the time. {@link #road()} and {@link
     * #shine()} say whether there is light now.
     */
    private @Nullable LitGround road;

    private @Nullable LitGround shine;
    private VehicleKind kind = VehicleKind.JEEP;
    private boolean started;

    /** What a shader pack leaves of the strength in this frame; 1 in the plain game. */
    private double packShare = 1.0;

    /** How much of the two lights the vehicle has: only the nearest vehicles have them. */
    private final Fade roadFade = new Fade();

    private final Fade shineFade = new Fade();

    /** The rear lamps, now and one tick ago: 0 = off, 1 = lights on, 2 = the driver brakes. */
    private double red;

    private double oldRed;

    /** What one tick of a vehicle says about its lamps and its place. One object is reused. */
    static final class Tick {
        /** Spreads the looks of parked vehicles at their ground over the ticks. */
        int count;

        /** Whether the lights are on, and whether the driver brakes. */
        boolean lights;

        boolean braking;

        /** Whether the soft light is on for this player and this vehicle gets one. */
        boolean softLight;

        /** Whether the rear lamps glow for this player, and whether this vehicle gets a shine. */
        boolean tailGlow;

        boolean redShine;

        /** The place of the vehicle at the end of the tick. */
        double x;

        double y;
        double z;
        float yaw;

        /** The place from which the frames of this tick start. */
        double oldX;

        double oldY;
        double oldZ;
        float oldYaw;

        /** How the model stands on the ground at the end of the tick. */
        BodyMotion.@Nullable Pose pose;

        boolean moves() {
            return x != oldX || y != oldY || z != oldZ || yaw != oldYaw;
        }
    }

    /**
     * The share that a vehicle has of a light. It comes and goes within 5 ticks: a car that passes
     * another one in the count of the nearest cars then does not flash.
     */
    private static final class Fade {
        private double share;
        private double oldShare;

        /**
         * Moves the share on by one tick.
         *
         * @param on whether the lamps are on; a switch puts the light out at once
         * @param wanted whether the vehicle is one of those that get the light
         * @param known whether the light had a tick before this one; else it starts as it is
         */
        private void step(boolean on, boolean wanted, boolean known) {
            double goal = on && wanted ? 1.0 : 0.0;
            oldShare = on && known ? share : goal;
            share = LitGround.ease(oldShare, goal);
        }

        private boolean isDark() {
            return share == 0.0 && oldShare == 0.0;
        }

        private double at(float partialTick) {
            return Mth.lerp(partialTick, oldShare, share);
        }
    }

    /** The world, as the light sees it. */
    interface Ground {
        /**
         * Returns what holds the blocks of a column, or null when they are not loaded.
         *
         * @param x the block column
         * @param z the block column
         */
        @Nullable
        BlockGetter blocks(int x, int z);

        /**
         * Returns the light of the sky in a cell as it is at this hour: 15 at noon, 4 at night.
         *
         * @param cell the cell
         */
        int skyLight(BlockPos cell);
    }

    /** The client's level. It is only held while a tick reads it. */
    private static final class LevelGround implements Ground {
        private @Nullable Level level;
        private @Nullable BlockGetter chunk;
        private int chunkX;
        private int chunkZ;

        private void lookAt(@Nullable Level newLevel) {
            level = newLevel;
            chunk = null;
            chunkX = Integer.MIN_VALUE;
        }

        @Override
        public @Nullable BlockGetter blocks(int x, int z) {
            int newChunkX = SectionPos.blockToSectionCoord(x);
            int newChunkZ = SectionPos.blockToSectionCoord(z);
            if (newChunkX != chunkX || newChunkZ != chunkZ) {
                chunkX = newChunkX;
                chunkZ = newChunkZ;
                chunk = level.getChunkForCollisions(newChunkX, newChunkZ);
            }
            return chunk;
        }

        @Override
        public int skyLight(BlockPos cell) {
            return level.getBrightness(LightLayer.SKY, cell) - level.getSkyDarken();
        }
    }

    /** Where a vehicle stands and looks. It turns places of the world into its own frame. */
    static final class Placement {
        double x;
        double y;
        double z;
        private double sin;
        private double cos;
        float partialTick;

        void set(double newX, double newY, double newZ, float yawDegrees) {
            double yaw = Math.toRadians(yawDegrees);
            x = newX;
            y = newY;
            z = newZ;
            sin = Math.sin(yaw);
            cos = Math.cos(yaw);
        }

        /** As {@link VehicleSpec#forwardOf}, with the sine and cosine at hand. */
        double forwardOf(double worldX, double worldZ) {
            return (worldZ - z) * cos - (worldX - x) * sin;
        }

        double leftOf(double worldX, double worldZ) {
            return (worldX - x) * cos + (worldZ - z) * sin;
        }

        double worldX(double forward, double left) {
            return x + left * cos - forward * sin;
        }

        double worldZ(double forward, double left) {
            return z + left * sin + forward * cos;
        }
    }

    /** Runs at the end of each client tick, after every vehicle has had its own. */
    static void clientTick() {
        // In a paused game no vehicle ticks, and the picture stays as it is.
        if (!Minecraft.getInstance().isPaused()) {
            SHINES.endTick();
        }
    }

    /**
     * Runs as the last part of each client tick of the vehicle.
     *
     * @param vehicle the vehicle; its {@link BodyMotion} has had this tick
     */
    void tick(VehicleEntity vehicle) {
        read(vehicle);
        level.lookAt(vehicle.level());
        step(vehicle.kind(), now, level);
        level.lookAt(null);
    }

    private void read(VehicleEntity vehicle) {
        now.lights = vehicle.flag(VehicleEntity.LIGHTS);
        now.braking =
                vehicle.isLocalInstanceAuthoritative()
                        ? vehicle.car().braking
                        : vehicle.flag(CarModel.BRAKING);
        if (!now.lights && !now.braking) {
            return;
        }
        VehicleConfig.Looks looks = VehicleConfig.looks();
        now.softLight = now.lights && looks.headlightSoftLight() && HeadlightField.ranked(vehicle);
        now.tailGlow = looks.tailLightGlow();
        // As in HeadlightField.seen: a spectator can look through the eyes of another player.
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        now.redShine =
                now.tailGlow
                        && viewer != null
                        && SHINES.note(
                                vehicle.getId(),
                                vehicle.spec().headlight(),
                                viewer.distanceTo(vehicle));
        now.count = vehicle.tickCount + vehicle.getId();
        now.x = vehicle.getX();
        now.y = vehicle.getY();
        now.z = vehicle.getZ();
        now.yaw = vehicle.getYRot();
        now.oldX = vehicle.xOld;
        now.oldY = vehicle.yOld;
        now.oldZ = vehicle.zOld;
        now.oldYaw = vehicle.yRotO;
        now.pose = VehicleClientState.of(vehicle).body.pose(1.0F);
    }

    /**
     * Moves the light on by one tick.
     *
     * @param vehicleKind the kind of the vehicle, always the same one
     * @param tick what the vehicle did in this tick
     * @param ground the world
     */
    void step(VehicleKind vehicleKind, Tick tick, Ground ground) {
        kind = vehicleKind;
        boolean roadWasDark = roadFade.isDark();
        roadFade.step(tick.lights, tick.softLight, started);
        if (!roadFade.isDark()) {
            if (road == null) {
                VehicleSpec.Point lamp = vehicleKind.spec().headlight();
                road =
                        new LitGround(
                                LightPool.headlight(lamp.left()),
                                lamp,
                                1.0,
                                ROAD_GRID,
                                MOST_ROAD_QUADS);
            } else if (roadWasDark) {
                road.forget();
            }
            road.step(tick, ground, 1.0);
        }

        double wantedRed = tick.braking ? 2.0 : 1.0;
        boolean glows = tick.tailGlow && (tick.lights || tick.braking);
        boolean shineWasDark = shineFade.isDark();
        // Who brakes with his lights off has the whole shine at once.
        shineFade.step(glows, tick.redShine, red > 0.0);
        if (glows) {
            oldRed = started ? red : wantedRed;
            red = wantedRed;
        } else {
            oldRed = 0.0;
            red = 0.0;
        }
        if (!shineFade.isDark()) {
            if (shine == null) {
                VehicleSpec.Point lamp = outerTailLamp(vehicleKind.spec());
                shine =
                        new LitGround(
                                LightPool.tail(lamp.left()),
                                lamp,
                                -1.0,
                                SHINE_GRID,
                                MOST_SHINE_QUADS);
            } else if (shineWasDark) {
                shine.forget();
            }
            shine.step(tick, ground, LightPool.tailLength(red - 1.0));
        }
        started = true;
    }

    /** Returns the outer rear lamp on the left side of a vehicle. */
    static VehicleSpec.Point outerTailLamp(VehicleSpec spec) {
        VehicleSpec.Point outer = spec.tailLamps().getFirst();
        for (VehicleSpec.Point lamp : spec.tailLamps()) {
            if (lamp.left() > outer.left()) {
                outer = lamp;
            }
        }
        return outer;
    }

    // ---- The frame ----

    /**
     * Notes for a frame where the vehicle is drawn. Called when the place in the render state is
     * set.
     *
     * @param vehicle the vehicle
     * @param state its render state
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static void extract(VehicleEntity vehicle, EntityRenderState state, float partialTick) {
        VehicleClientState client = VehicleClientState.of(vehicle);
        GroundLight light = client.ground;
        if (light.road() == null && !light.hasHalos()) {
            return;
        }
        float yaw = vehicle.getYRot(partialTick);
        light.place(state.x, state.y, state.z, yaw, partialTick);
        if (light.hasHalos()) {
            light.halo.extract(vehicle.spec(), client.body.pose(partialTick), yaw, light.redNow());
        }
        state.addGeckolibData(LIGHT, light);
    }

    /** Sets the drawn place of the vehicle for the frame. */
    void place(double x, double y, double z, float yawDegrees, float partialTick) {
        drawn.set(x, y, z, yawDegrees);
        drawn.partialTick = partialTick;
    }

    /**
     * Hands the light of a vehicle on to the game. Called before its model.
     *
     * @param state the render state of the vehicle
     * @param poses the pose: the drawn place of the vehicle, with the axes of the world
     * @param tasks takes what is drawn
     * @param camera the camera
     */
    public static void submit(
            EntityRenderState state,
            PoseStack poses,
            SubmitNodeCollector tasks,
            CameraRenderState camera) {
        GroundLight light = state.getGeckolibData(LIGHT);
        if (light == null) {
            return;
        }
        light.dimForPack(isPackInUse());
        if (light.road() != null) {
            tasks.order(UNDER_ALL)
                    .submitCustomGeometry(
                            poses, LightPicture.headlight(light.kind), light.drawRoad);
        }
        if (light.shine() != null) {
            tasks.order(UNDER_ALL)
                    .submitCustomGeometry(poses, LightPicture.tail(light.kind), light.drawShine);
        }
        if (light.hasHalos()) {
            light.halo.submit(
                    poses,
                    tasks,
                    camera.pos.x - state.x,
                    camera.pos.y - state.y,
                    camera.pos.z - state.z,
                    camera.orientation);
        }
    }

    /**
     * Returns whether a shader pack draws this frame. Ask it in each frame, for a player can switch
     * his pack on and off while he plays.
     */
    static boolean isPackInUse() {
        return IrisHook.mode() == RecolourMode.PACK_TINT;
    }

    /**
     * Returns the share of its strength that a light of the lamps keeps.
     *
     * @param packInUse whether a shader pack draws this frame
     */
    static double packShare(boolean packInUse) {
        return packInUse ? PACK_SHARE : 1.0;
    }

    /**
     * Sets how strong the two lights are drawn in this frame.
     *
     * @param packInUse whether a shader pack draws it
     */
    void dimForPack(boolean packInUse) {
        packShare = packShare(packInUse);
    }

    private final SubmitNodeCollector.CustomGeometryRenderer drawRoad = this::drawRoad;
    private final SubmitNodeCollector.CustomGeometryRenderer drawShine = this::drawShine;

    /**
     * Writes the quads of the headlights as the last frame has them; a client test reads them so.
     *
     * @param pose the drawn place of the vehicle, with the axes of the world
     * @param buffer takes the corners
     */
    public void drawRoad(PoseStack.Pose pose, VertexConsumer buffer) {
        LitGround lit = road();
        if (lit != null) {
            lit.draw(
                    pose.pose(),
                    buffer,
                    drawn,
                    ROAD_ALPHA * packShare * roadFade.at(drawn.partialTick));
        }
    }

    /**
     * Writes the quads of the red shine as the last frame has them.
     *
     * @param pose the drawn place of the vehicle, with the axes of the world
     * @param buffer takes the corners
     */
    public void drawShine(PoseStack.Pose pose, VertexConsumer buffer) {
        LitGround lit = shine();
        if (lit != null) {
            lit.draw(
                    pose.pose(),
                    buffer,
                    drawn,
                    shineAlpha(redNow()) * packShare * shineFade.at(drawn.partialTick));
        }
    }

    private double redNow() {
        return Mth.lerp(drawn.partialTick, oldRed, red);
    }

    private static double shineAlpha(double red) {
        return byLamp(red, SHINE_ALPHA, BRAKING_SHINE_ALPHA);
    }

    /**
     * Returns the strength of something that the rear lamps make.
     *
     * @param red the rear lamps: 0 = off, 1 = lights on, 2 = the driver brakes
     * @param lit its strength with the lights on
     * @param braking its strength while the driver brakes
     */
    static double byLamp(double red, double lit, double braking) {
        return red <= 1.0 ? red * lit : Mth.lerp(red - 1.0, lit, braking);
    }

    /** Returns the light of the headlights on the ground, or null while there is none. */
    @Nullable
    LitGround road() {
        return roadFade.isDark() ? null : road;
    }

    /** Returns whether the rear lamps glow. A far car has its halos also with no shine. */
    boolean hasHalos() {
        return red > 0.0;
    }

    /** Returns the red shine, or null while there is none. */
    @Nullable
    LitGround shine() {
        return shineFade.isDark() ? null : shine;
    }
}
