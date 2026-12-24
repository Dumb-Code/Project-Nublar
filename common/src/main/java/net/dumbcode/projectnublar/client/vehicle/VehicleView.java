package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.RiderSeats;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.SharedConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.WindChargeItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What a rider sees: the driver's view with the hands on the wheel, the view from outside that
 * follows the whole vehicle, the look back, and how a boost and speed open the view. The mixins of
 * both loaders ask this class while the game sets its camera.
 *
 * <p>There is one camera, so there is one state. It holds no entity. Client thread only.
 */
public final class VehicleView {
    private static final VehicleView VIEW = new VehicleView();

    /** A boost of this share of the top speed opens the view by {@link #BOOST_DEGREES}. */
    private static final double FULL_BOOST = 0.25;

    private static final double BOOST_DEGREES = 11.0;

    /** Top speed opens the outside view by this much more. */
    private static final double SPEED_DEGREES = 6.0;

    /**
     * The boost bit goes off for one tick when a new boost replaces a running one, and late packets
     * can make that longer. For so many ticks a passenger's view stays open without the bit.
     */
    private static final int BOOST_GAP_TICKS = 3;

    /** The part of the rest by which the view opens and closes in each tick. */
    private static final double OPENING_SHARE = 0.22;

    /** The part of the rest by which the outside view turns after the car in each tick. */
    private static final double CHASE_SHARE = 0.16;

    /** The view turns back to the road when the mouse has rested for this many ticks. */
    private static final int REST_TICKS = 16;

    /** The part of the rest by which it turns back in each tick. */
    private static final float RECENTRE_SHARE = 0.26F;

    /** The view turns back only while the car is faster than this, in blocks per second. */
    private static final double RECENTRE_SPEED = 1.0;

    /** A turn of the view that is larger than this, in degrees, came from the mouse. */
    private static final float MOUSE_TURN = 0.005F;

    /** The driver's camera takes this part of the body's tilt. */
    private static final double TILT_SHARE = 1.0 / 3.0;

    private static final double MAX_ROLL = Math.toRadians(2.0);

    private static final double SHAKE_BLOCKS = 0.1;

    /** A shake that has this many seconds left is at its full size. */
    private static final double SHAKE_SECONDS = 0.24;

    /** How fast the shake goes up and down, in radians per second. */
    private static final double SHAKE_RATE = 135.0;

    /** The look back sees this many degrees down, from this far behind the tail. */
    private static final float LOOK_BACK_DOWN = 8.0F;

    private static final double LOOK_BACK_BEHIND = 0.2;

    /** The look back stays this far off a wall. */
    private static final double WALL_GAP = 0.1;

    private static final double SECONDS_PER_TICK = 1.0 / SharedConstants.TICKS_PER_SECOND;

    /** How the camera sits in a vehicle. */
    enum Mode {
        /** The game's own camera, untouched: a passenger, or a driver with busy hands. */
        VANILLA,
        /** The driver's view over the steering wheel. */
        WHEEL,
        /** The view from outside, also the mirrored one. */
        OUTSIDE;

        /**
         * Returns whether the camera goes up with the body of the car, so that it can come into a
         * ceiling. The search for one reads blocks in each frame, and no other view needs it.
         */
        boolean needsCeiling() {
            return this == WHEEL;
        }
    }

    /** What a frame knows of the vehicle under the camera. One object is reused. */
    static final class Ride {
        VehicleKind kind = VehicleKind.JEEP;
        int variation = 1;
        BodyMotion.@Nullable Pose pose;

        /** The drawn place and yaw of the vehicle. */
        double x;

        double y;
        double z;
        float yaw;

        /** The view of the rider, and his eye above the cushion of his seat. */
        float viewYaw;

        float viewPitch;
        double eyeUp;

        /**
         * Under a ceiling, how high the camera may be above the vehicle's place. Only a view with
         * {@link Mode#needsCeiling} sets and reads it.
         */
        double highest = Double.POSITIVE_INFINITY;

        /** The part of the running tick, 0 to 1. */
        float partialTick;
    }

    private final Ride ride = new Ride();
    private final Vector3f point = new Vector3f();
    private final Quaternionf tilt = new Quaternionf();

    /** The entity id of the vehicle under the camera; 0 = none. */
    private int vehicleId;

    /** The entity id of its driver; 0 = nobody. */
    private int driverId;

    /** How far the outside view hangs behind the turn of the car, in degrees of yaw. */
    private double lag;

    private double oldLag;

    /** The yaw of the nose against the way of the car in a drift, in degrees. */
    private double slide;

    private double oldSlide;

    /** The pitch by which the view went back to the road in the last tick, in degrees. */
    private float pitchStep;

    /** By how many degrees the view is open now, at full "FOV Effects". */
    private double opening;

    /** The ticks that the car has been behind a leader. */
    private int slipstreamTicks;

    /** For so many ticks more a slipstream pulls the vehicle, also after it has left it. */
    private int pullTicks;

    /** The ticks that the last boost bit still counts; 0 = no boost. */
    private int boostTicks;

    /** The view after the last tick, and how long the mouse has let it rest. */
    private float seenYaw;

    private float seenPitch;
    private int restTicks;

    /** The seconds that are left of a shake, now and one tick ago. */
    private double shake;

    private double oldShake;

    // What the camera gets.
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;

    VehicleView() {}

    // ---- What the rest of the mod asks ----

    /**
     * Returns whether the local player looks over the steering wheel with his hands on it: he
     * drives, sees through his own eyes, has free hands and does not look back. In every other case
     * the game's own hands, camera and aim are used.
     */
    public static boolean wheelMode() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        return player != null
                && player == minecraft.getCameraEntity()
                && player.getVehicle() instanceof VehicleEntity vehicle
                && wheelMode(
                        vehicle.seatOf(player),
                        minecraft.options.getCameraType(),
                        VehicleConfig.looks().driverHands(),
                        handsStayOnWheel(
                                player.isUsingItem(),
                                player.getMainHandItem(),
                                player.getOffhandItem()),
                        VehicleKeys.LOOK_BACK.isDown());
    }

    /**
     * Returns whether the hands of a driver can stay on the wheel. An item that flies off at the
     * click goes where the player looks, and in a drift the camera over the wheel looks up to 38
     * degrees aside of that. So with a snowball in a hand he has the game's own view, as with a
     * drawn bow, and hits what is in his crosshair.
     *
     * @param usesItem whether he uses an item now
     * @param mainHand the item in his main hand
     * @param offHand the item in his other hand
     */
    static boolean handsStayOnWheel(boolean usesItem, ItemStack mainHand, ItemStack offHand) {
        return RiderPose.handsAreFree(usesItem, mainHand, offHand)
                && !fliesAtTheClick(mainHand.getItem())
                && !fliesAtTheClick(offHand.getItem());
    }

    /** The game has no common type for these. Arrows and rockets are not thrown by hand. */
    private static boolean fliesAtTheClick(Item item) {
        return item instanceof SnowballItem
                || item instanceof EggItem
                || item instanceof EnderpearlItem
                || item instanceof ExperienceBottleItem
                || item instanceof ThrowablePotionItem
                || item instanceof WindChargeItem
                || item instanceof FishingRodItem;
    }

    /**
     * As {@link #wheelMode()}, from its parts.
     *
     * @param seat the seat of the local player; 0 is the driver's
     * @param camera the view that he has chosen
     * @param handsWanted the setting "driver_hands"
     * @param handsFree whether his hands can stay on the wheel ({@link #handsStayOnWheel})
     * @param looksBack whether the key for the look back is held
     */
    static boolean wheelMode(
            int seat,
            CameraType camera,
            boolean handsWanted,
            boolean handsFree,
            boolean looksBack) {
        return seat == 0 && camera.isFirstPerson() && handsWanted && handsFree && !looksBack;
    }

    /** Returns whether the local player is in {@link #wheelMode()} at the wheel of this vehicle. */
    static boolean wheelModeIn(VehicleEntity vehicle) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() == vehicle && wheelMode();
    }

    /**
     * Returns whether the game leaves out the empty hand of the local player: it is on the steering
     * wheel, or he looks back from a vehicle. With an item in use he sees his own hands as always.
     */
    public static boolean hidesEmptyHand() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null
                && player.getVehicle() instanceof VehicleEntity
                && hidesEmptyHand(
                        wheelMode(), VehicleKeys.LOOK_BACK.isDown(), player.isUsingItem());
    }

    /** As {@link #hidesEmptyHand()}, from its parts. */
    static boolean hidesEmptyHand(boolean wheelMode, boolean looksBack, boolean usesItem) {
        return wheelMode || looksBack && !usesItem;
    }

    /**
     * Shakes the view of the local rider, as at a landing. It fades out by itself. Nothing happens
     * for a player on foot, or with the setting "view_shake" off.
     *
     * @param seconds the length of the shake
     */
    public static void shake(float seconds) {
        VIEW.startShake(seconds);
    }

    /** Runs at the end of each client tick, when every vehicle and rider has moved. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        VIEW.tick(minecraft.isPaused(), minecraft.getCameraEntity());
    }

    /** In a pause the client goes on ticking, but nothing moves: the view stands still too. */
    void tick(boolean paused, @Nullable Entity viewer) {
        if (paused) {
            return;
        }
        if (viewer != null && viewer.getVehicle() instanceof VehicleEntity vehicle) {
            follow(vehicle, viewer);
        } else {
            reset(0);
        }
    }

    // ---- What the camera mixin asks, in this order ----

    /**
     * Returns the view of a rider of a vehicle, with the place and the aim that the camera takes,
     * or null when the camera stays as the game has set it. The object is reused.
     *
     * @param viewer the entity through whose eyes the camera looks
     * @param partialTick the part of the running tick, 0 to 1
     * @param yaw the yaw of the camera now: the view of the rider, and what another mod has added
     * @param pitch its pitch
     */
    public static @Nullable VehicleView of(
            @Nullable Entity viewer, float partialTick, float yaw, float pitch) {
        if (viewer == null || !(viewer.getVehicle() instanceof VehicleEntity vehicle)) {
            return null;
        }
        Mode mode = modeOf(viewer);
        if (mode == Mode.VANILLA) {
            return null;
        }
        VIEW.look(vehicle, viewer, partialTick);
        if (mode.needsCeiling()) {
            VIEW.ride.highest = RiderSeats.highestForEyes(vehicle, viewer.getX(), viewer.getZ());
        }
        VIEW.ride.viewYaw = yaw;
        VIEW.ride.viewPitch = pitch;
        return VIEW.place(mode) ? VIEW : null;
    }

    /**
     * Returns the look back of a rider while its key is held, else null; as {@link #of}.
     *
     * @param viewer the entity through whose eyes the camera looks
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static @Nullable VehicleView lookBack(@Nullable Entity viewer, float partialTick) {
        if (!VehicleKeys.LOOK_BACK.isDown()
                || viewer == null
                || !(viewer.getVehicle() instanceof VehicleEntity vehicle)) {
            return null;
        }
        VIEW.look(vehicle, viewer, partialTick);
        VIEW.putOverTheCar(VIEW.ride.kind.spec().rearPoint());
        Vec3 overTheAxle = new Vec3(VIEW.x, VIEW.y, VIEW.z);
        VIEW.lookBack();
        VIEW.stayOutOfWalls(overTheAxle, viewer);
        return VIEW;
    }

    /**
     * Tilts the camera a little with the body of the car, for the driver at the wheel.
     *
     * @param viewer the entity through whose eyes the camera looks
     * @param rotation the rotation of the camera; it changes
     * @param forwards where the camera looks; it changes, as the next two do
     * @param up the upper side of the camera
     * @param left the left side of the camera
     */
    public static void tilt(
            @Nullable Entity viewer,
            Quaternionf rotation,
            Vector3f forwards,
            Vector3f up,
            Vector3f left) {
        if (viewer != null
                && viewer.getVehicle() instanceof VehicleEntity
                && VehicleConfig.looks().driverViewTilt()
                && VIEW.findTilt(modeOf(viewer))) {
            rotation.premul(VIEW.tilt);
            VIEW.tilt.transform(forwards);
            VIEW.tilt.transform(up);
            VIEW.tilt.transform(left);
        }
    }

    /**
     * Returns how far the shake moves the camera up now, in blocks.
     *
     * @param viewer the entity through whose eyes the camera looks
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static double shakeUp(@Nullable Entity viewer, float partialTick) {
        return viewer != null
                        && viewer.getVehicle() instanceof VehicleEntity
                        && VehicleConfig.looks().viewShake()
                ? VIEW.shakeUp(partialTick)
                : 0.0;
    }

    /** Returns the place of the camera. */
    public double x() {
        return x;
    }

    /** Returns the height of the camera. */
    public double y() {
        return y;
    }

    /** Returns the third number of the place of the camera. */
    public double z() {
        return z;
    }

    /** Returns the yaw of the camera in degrees. */
    public float yaw() {
        return yaw;
    }

    /** Returns the pitch of the camera in degrees; above 0 it looks down. */
    public float pitch() {
        return pitch;
    }

    // ---- What the mixin of the player asks ----

    /**
     * Opens the view of a rider with a boost and with speed.
     *
     * @param player the player whose view it is
     * @param vanilla what the game makes of the field of view: 1 = as in the options
     * @param effects the option "FOV Effects", 0 to 1
     */
    public static float fieldOfView(AbstractClientPlayer player, float vanilla, float effects) {
        return player.getVehicle() instanceof VehicleEntity
                ? fieldOfView(
                        vanilla, VIEW.opening, effects, Minecraft.getInstance().options.fov().get())
                : vanilla;
    }

    /**
     * Adds degrees to the game's own result, so its zoom for a bow or its speed effect stays.
     *
     * @param vanilla the factor of the game on the option
     * @param degrees the degrees to add at full effects
     * @param effects the option "FOV Effects", 0 to 1
     * @param option the option "FOV", in degrees
     */
    static float fieldOfView(float vanilla, double degrees, double effects, int option) {
        return (float) (vanilla + degrees * effects / option);
    }

    // ---- Each tick ----

    private void reset(int vehicle) {
        vehicleId = vehicle;
        driverId = 0;
        lag = 0.0;
        oldLag = 0.0;
        slide = 0.0;
        oldSlide = 0.0;
        pitchStep = 0.0F;
        opening = 0.0;
        slipstreamTicks = 0;
        pullTicks = 0;
        boostTicks = 0;
        restTicks = 0;
        shake = 0.0;
        oldShake = 0.0;
    }

    private void follow(VehicleEntity vehicle, Entity viewer) {
        if (vehicleId != vehicle.getId()) {
            reset(vehicle.getId());
            seenYaw = viewer.getYRot();
            seenPitch = viewer.getXRot();
        }
        CarState car = vehicle.car();
        boolean drives = vehicle.isLocalInstanceAuthoritative();
        float turn = VehicleDrive.turnOfThisTick(vehicle);
        chase(turn);
        double owedTurn = drives ? VehicleDrive.owedTurn(vehicle) : 0.0;
        slideTo(drives ? slideOf(car.slip, owedTurn) : 0.0);
        fadeShake();

        VehicleHandling handling = vehicle.kind().handling();
        watchDriver(vehicle.riderId(0));
        watchBoost(vehicle.flags(), handling.slipstream());
        boolean slipstreamView = VehicleConfig.looks().slipstreamView();
        double boost =
                drives ? boostFelt(car, slipstreamView) : boostSeen(slipstreamView, handling);
        double speed =
                drives
                        ? car.speed
                        : WheelSpin.wayForward(vehicle) * SharedConstants.TICKS_PER_SECOND;
        boolean outside = !Minecraft.getInstance().options.getCameraType().isFirstPerson();
        open(
                VehicleConfig.looks().fovChange()
                        ? wantedOpening(boost, speed / handling.engine().topSpeed(), outside)
                        : 0.0);

        if (viewer == Minecraft.getInstance().player) {
            boolean mayTurn = VehicleConfig.looks().viewRecentre() && wheelMode();
            double nose = Math.toRadians(VehicleClientState.of(vehicle).body.pitchDegrees());
            float ahead = (float) (-Math.toDegrees(car.heading) - owedTurn);
            float down = restingPitch(vehicle.kind(), nose, VehicleConfig.looks().driverViewTilt());
            watchMouse(viewer.getYRot(), viewer.getXRot(), turn);
            if (recentre(mayTurn, speed, viewer.getYRot(), viewer.getXRot(), ahead, down)) {
                viewer.setYRot(yaw);
                viewer.setYHeadRot(yaw);
                viewer.setXRot(pitch);
            }
            seenYaw = viewer.getYRot();
            seenPitch = viewer.getXRot();
        }
    }

    /**
     * Turns the outside view after the car: it keeps a part of the turn as its lag.
     *
     * @param turn the turn of the rider's view with the car in this tick, in degrees of yaw
     */
    void chase(double turn) {
        oldLag = lag;
        lag = (lag - turn) * (1.0 - CHASE_SHARE);
    }

    /**
     * Returns the yaw of the nose against the view that the riders turn with the car, in degrees. A
     * slide that ends in a dead stop is over at once, and the riders turn after the nose for some
     * ticks more; until then the rest of their turn stands in for the slide.
     *
     * @param slip the slide in radians; above 0 the nose points to the left of the way
     * @param owedTurn the turn that the riders have not made yet, in degrees of yaw
     */
    static double slideOf(double slip, double owedTurn) {
        return owedTurn - Math.toDegrees(slip);
    }

    /** Takes the result of {@link #slideOf} for this tick. */
    void slideTo(double degrees) {
        oldSlide = slide;
        slide = degrees;
    }

    /** A new shake does not cut a longer one. */
    void startShake(double seconds) {
        shake = Math.max(shake, seconds);
        oldShake = shake;
    }

    /** Takes one tick off the shake. */
    void fadeShake() {
        oldShake = shake;
        shake = Math.max(0.0, shake - SECONDS_PER_TICK);
    }

    /**
     * Returns the boost that opens the view of the driver. While no fired boost runs, the share in
     * the car state is the pull of a slipstream.
     *
     * @param slipstreamView the setting "slipstream_view"; off = only a fired boost counts, one
     *     after a drift or a burnout
     */
    static double boostFelt(CarState car, boolean slipstreamView) {
        return slipstreamView || car.boostTicks > 0 ? car.boostShare : 0.0;
    }

    /**
     * Ends the pull of a slipstream with its driver. Who leaves the wheel, in whatever way, takes
     * it along: the car rolls on without it, or stops at once when he has left the game. A new
     * driver has to follow the leader for some time first. Call it before {@link #watchBoost}.
     *
     * @param driver the entity id of the driver now; 0 = nobody
     */
    void watchDriver(int driver) {
        if (driver != driverId) {
            driverId = driver;
            slipstreamTicks = 0;
            pullTicks = 0;
        }
    }

    /**
     * Takes what the driver tells about boosts. Call it in each tick, also for the driver, because
     * he can change to another seat.
     *
     * @param flags the bits of the vehicle
     */
    void watchBoost(int flags, VehicleHandling.Slipstream slipstream) {
        slipstreamTicks = (flags & CarModel.SLIPSTREAM) != 0 ? slipstreamTicks + 1 : 0;
        pullTicks =
                slipstreamTicks >= slipstream.slipstreamTicks()
                        ? 1 + slipstream.slipstreamKeepTicks()
                        : Math.max(0, pullTicks - 1);
        boostTicks =
                (flags & CarModel.BOOST) != 0 ? 1 + BOOST_GAP_TICKS : Math.max(0, boostTicks - 1);
    }

    /**
     * Returns the boost that opens the view of a passenger. His client knows only what the driver
     * tells ({@link #watchBoost}): that a fired boost runs, and that the car is behind a leader,
     * whose slipstream pulls a little later.
     *
     * @param slipstreamView the setting "slipstream_view"; off = only a fired boost counts
     */
    double boostSeen(boolean slipstreamView, VehicleHandling handling) {
        if (boostTicks > 0) {
            return handling.drift().driftBoost();
        }
        return slipstreamView && pullTicks > 0 ? handling.slipstream().slipstreamBoost() : 0.0;
    }

    /**
     * Returns the degrees by which the view goes open.
     *
     * @param boost the boost now, as a share of the top speed
     * @param speedShare the speed as a share of the top speed; below 0 in reverse
     * @param outside whether the view is one from outside
     */
    static double wantedOpening(double boost, double speedShare, boolean outside) {
        double byBoost = BOOST_DEGREES * Math.clamp(boost / FULL_BOOST, 0.0, 1.0);
        double bySpeed = SPEED_DEGREES * Math.min(1.0, Math.abs(speedShare));
        return outside ? byBoost + bySpeed : byBoost;
    }

    /** Opens or closes the view by one tick, toward the given degrees. */
    void open(double degrees) {
        opening += (degrees - opening) * OPENING_SHARE;
    }

    /** Returns by how many degrees the view is open now, at full "FOV Effects". */
    double opening() {
        return opening;
    }

    /**
     * Returns the pitch of a driver who looks at the road: a little down, so that he sees his
     * hands, and up or down with the nose of the car.
     *
     * @param nose the drawn pitch of the car in radians; above 0 = nose up
     * @param tilts the setting "driver_view_tilt": the camera takes its part of that pitch by
     *     itself. Off = the pitch of the car does not move the view at all
     */
    static float restingPitch(VehicleKind kind, double nose, boolean tilts) {
        double down = kind == VehicleKind.TRUCK ? 8.4 : 5.7;
        return tilts ? (float) (down - Math.toDegrees(nose) * (1.0 - TILT_SHARE)) : (float) down;
    }

    /**
     * Counts the ticks since the mouse has last turned the view. What the car turned is no turn of
     * the mouse.
     */
    void watchMouse(float viewYaw, float viewPitch, float turnOfCar) {
        float byHand = Mth.wrapDegrees(viewYaw - seenYaw - turnOfCar);
        boolean moved =
                Math.abs(byHand) > MOUSE_TURN || Math.abs(viewPitch - seenPitch) > MOUSE_TURN;
        restTicks = moved ? 0 : restTicks + 1;
        seenYaw = viewYaw;
        seenPitch = viewPitch;
    }

    /**
     * Turns the driver's view back to the road, one step per tick.
     *
     * @param mayTurn whether he is in wheel mode and the setting "view_recentre" is on
     * @param speed the speed of his car in blocks per second
     * @param viewYaw his view now
     * @param viewPitch his view now
     * @param ahead the yaw of the way of the car
     * @param down the pitch of a driver who looks at the road
     * @return whether his view changes to {@link #yaw()} and {@link #pitch()}
     */
    boolean recentre(
            boolean mayTurn,
            double speed,
            float viewYaw,
            float viewPitch,
            float ahead,
            float down) {
        pitchStep = 0.0F;
        if (!mayTurn || Math.abs(speed) <= RECENTRE_SPEED || restTicks < REST_TICKS) {
            return false;
        }
        pitchStep = (down - viewPitch) * RECENTRE_SHARE;
        yaw = viewYaw + Mth.wrapDegrees(ahead - viewYaw) * RECENTRE_SHARE;
        pitch = viewPitch + pitchStep;
        return true;
    }

    // ---- Each frame ----

    private static Mode modeOf(@Nullable Entity viewer) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.options.getCameraType().isFirstPerson()) {
            return Mode.OUTSIDE;
        }
        return viewer == minecraft.player && wheelMode() ? Mode.WHEEL : Mode.VANILLA;
    }

    /** Reads the vehicle of the viewer for this frame, but no block. */
    private void look(VehicleEntity vehicle, Entity viewer, float partialTick) {
        ride.kind = vehicle.kind();
        ride.variation = vehicle.variation();
        ride.pose = VehicleClientState.of(vehicle).body.pose(partialTick);
        ride.x = Mth.lerp(partialTick, vehicle.xo, vehicle.getX());
        ride.y = Mth.lerp(partialTick, vehicle.yo, vehicle.getY());
        ride.z = Mth.lerp(partialTick, vehicle.zo, vehicle.getZ());
        ride.yaw = vehicle.getYRot(partialTick);
        ride.eyeUp = viewer.getEyeHeight() - viewer.getVehicleAttachmentPoint(vehicle).y;
        ride.partialTick = partialTick;
    }

    /** Returns what the next frame reads; for a test, which has no entity. */
    Ride ride() {
        return ride;
    }

    /**
     * Finds the place and the aim of the camera from {@link #ride()}.
     *
     * @return false when the game's own camera stays
     */
    boolean place(Mode mode) {
        if (mode == Mode.VANILLA) {
            return false;
        }
        VehicleSpec spec = ride.kind.spec();
        pitch = ride.viewPitch;
        if (mode == Mode.OUTSIDE) {
            VehicleSpec.Point target = spec.viewTarget();
            yaw = (float) (ride.viewYaw + Mth.lerp(ride.partialTick, oldLag, lag));
            putAt(target.forward(), target.left(), ride.pose.height() + target.up());
            return true;
        }

        boolean truck = ride.kind == VehicleKind.TRUCK;
        VehicleSpec.Point seat = spec.seats().getFirst();
        double eye = spec.seatUp(0, ride.variation) + ride.eyeUp;
        ride.pose.moveWithBody(
                seat.forward() - (truck ? 0.5 : 0.6),
                seat.left(),
                eye + (truck ? 0.31 : 0.19),
                point);
        yaw = (float) (ride.viewYaw + Mth.lerp(ride.partialTick, oldSlide, slide));
        // The game blends the yaw of a rider between two ticks, but not his pitch.
        pitch = ride.viewPitch - (1.0F - ride.partialTick) * pitchStep;
        // A wall can stand right at the side of the car.
        double side = RiderSeats.sideForEyes(spec);
        putAt(-point.z, Math.clamp(-point.x, -side, side), Math.min(point.y, ride.highest));
        return true;
    }

    /** Finds the place and the aim of the look back from {@link #ride()}. */
    void lookBack() {
        putOverTheCar(ride.kind.spec().tail() - LOOK_BACK_BEHIND);
        yaw = ride.yaw + 180.0F;
        pitch = LOOK_BACK_DOWN;
    }

    /** Puts the camera at the height of the look back, somewhere along the car. */
    private void putOverTheCar(double forward) {
        double up = ride.kind == VehicleKind.TRUCK ? 2.35 : 2.2;
        ride.pose.moveWithGround(forward, 0.0, up, point);
        putAt(-point.z, -point.x, point.y);
    }

    private void putAt(double forward, double left, double up) {
        x = ride.x + VehicleSpec.offsetX(forward, left, ride.yaw);
        y = ride.y + up;
        z = ride.z + VehicleSpec.offsetZ(forward, left, ride.yaw);
    }

    /** With the tail at a wall the look back would see through it: it stops before the wall. */
    private void stayOutOfWalls(Vec3 from, Entity viewer) {
        Vec3 way = new Vec3(x, y, z).subtract(from);
        double length = way.length();
        Vec3 end = from.add(way.scale(1.0 + WALL_GAP / length));
        HitResult hit =
                viewer.level()
                        .clip(
                                new ClipContext(
                                        from,
                                        end,
                                        ClipContext.Block.VISUAL,
                                        ClipContext.Fluid.NONE,
                                        viewer));
        if (hit.getType() != HitResult.Type.MISS) {
            double free = Math.max(0.0, hit.getLocation().distanceTo(from) - WALL_GAP);
            x = from.x + way.x * free / length;
            y = from.y + way.y * free / length;
            z = from.z + way.z * free / length;
        }
    }

    /**
     * Works out the turn of the camera with the body, in the world: a third of the pitch and of the
     * roll, at most 2 degrees of roll.
     *
     * @return false when the camera does not tilt
     */
    boolean findTilt(Mode mode) {
        if (mode != Mode.WHEEL || ride.pose == null) {
            return false;
        }
        double nose = ride.pose.viewPitch() * TILT_SHARE;
        double roll = Math.clamp(ride.pose.bodyRoll() * TILT_SHARE, -MAX_ROLL, MAX_ROLL);
        // The tilt is one about the axes of the car, not of the camera, which can look aside.
        float front = (float) Math.toRadians(180.0 - ride.yaw);
        tilt.rotationY(front).rotateX((float) nose).rotateZ((float) roll).rotateY(-front);
        return true;
    }

    /** Returns the turn that {@link #findTilt} found. */
    Quaternionf tilt() {
        return tilt;
    }

    /** Returns how far the shake moves the camera up at a part of the running tick, in blocks. */
    double shakeUp(float partialTick) {
        double left = Mth.lerp(partialTick, oldShake, shake);
        return SHAKE_BLOCKS * Math.min(1.0, left / SHAKE_SECONDS) * Math.sin(left * SHAKE_RATE);
    }
}
