package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.WiperStroke;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.joml.Vector2f;
import org.joml.Vector2fc;

/**
 * Where the wipers and the doors of one vehicle are. The wipers run while rain or snow falls on a
 * vehicle with a driver; under a roof they rest. A door swings open when somebody gets in or out on
 * its side. The mirrors of the truck hang on its doors and go with them; those of a Jeep are on the
 * body and stay.
 *
 * <p>Client thread only.
 */
public final class WiperAndDoorBones {
    /** The windscreens lean back by these angles. A wiper turns about the normal of its glass. */
    private static final double JEEP_GLASS = Math.toRadians(27.0);

    private static final double TRUCK_GLASS = Math.toRadians(20.5);

    /** Both blades of the Jeep sweep to the left, as the driver sees them. */
    private static final double JEEP_SWEEP_DEGREES = 104.0;

    /** An arm of the truck hangs from the top of its pane and sweeps to its own side. */
    private static final double TRUCK_SWEEP_DEGREES = 64.0;

    /**
     * The sign of a turn that takes the lower end of a hanging arm, or the free edge of a door, to
     * the left.
     */
    private static final int LEFT_SIDE = -1;

    private static final int RIGHT_SIDE = 1;

    private final WiperStroke stroke = new WiperStroke();
    private final Door left = new Door();
    private final Door right = new Door();
    private final BlockPos.MutableBlockPos roof = new BlockPos.MutableBlockPos();

    /** What a frame draws: x the left door, y the right one, in degrees. It is reused. */
    private final Vector2f doors = new Vector2f();

    /**
     * Runs at the end of each client tick of the vehicle.
     *
     * @param vehicle the vehicle
     */
    void tick(VehicleEntity vehicle) {
        tick(vehicle.isEngineOn() ? weatherOn(vehicle) : WiperStroke.Weather.NONE);
    }

    /**
     * Moves the wipers and the doors by one tick.
     *
     * @param weather what the wipers have to do; {@code NONE} also with no driver
     */
    void tick(WiperStroke.Weather weather) {
        stroke.tick(weather);
        left.tick();
        right.tick();
    }

    /**
     * Takes a door or a landing event of the vehicle.
     *
     * @param vehicle the vehicle
     * @param id {@link VehicleEntity#EVENT_LANDING} or one of the three beside it
     */
    void event(VehicleEntity vehicle, byte id) {
        if (id == VehicleEntity.EVENT_DOOR_LEFT) {
            left.open();
        } else if (id == VehicleEntity.EVENT_DOOR_RIGHT) {
            right.open();
        }
    }

    /** Asks the level what falls on the top of the vehicle: nothing under a roof or in a desert. */
    private WiperStroke.Weather weatherOn(VehicleEntity vehicle) {
        Level level = vehicle.level();
        double top = vehicle.getY() + vehicle.spec().height(vehicle.variation());
        roof.set(vehicle.getX(), top, vehicle.getZ());
        return weather(level.precipitationAt(roof), level.isThundering());
    }

    /**
     * Returns what the wipers have to do.
     *
     * @param falls what falls on the roof
     * @param thunder whether it is a thunderstorm; snow is slow in one too
     */
    static WiperStroke.Weather weather(Biome.Precipitation falls, boolean thunder) {
        return switch (falls) {
            case NONE -> WiperStroke.Weather.NONE;
            case SNOW -> WiperStroke.Weather.SNOW;
            case RAIN -> thunder ? WiperStroke.Weather.THUNDERSTORM : WiperStroke.Weather.RAIN;
        };
    }

    /**
     * Writes what a frame shows. The renderer calls it once per frame and vehicle.
     *
     * @param state the render state of the vehicle
     * @param partialTick the part of the running tick, 0 to 1
     */
    void addRenderData(EntityRenderState state, float partialTick) {
        state.addGeckolibData(VehicleRenderKeys.WIPER, (float) stroke.stroke(partialTick));
        state.addGeckolibData(
                VehicleRenderKeys.DOORS,
                doors.set(left.degrees(partialTick), right.degrees(partialTick)));
    }

    /**
     * Turns the wipers and the doors of a model. A wiper at rest and a closed door stay as they are
     * in the model file.
     *
     * @param kind the kind of vehicle
     * @param pass the pass; it holds what {@link #addRenderData} wrote
     * @param bones its bones
     */
    static void apply(
            VehicleKind kind, RenderPassInfo<EntityRenderState> pass, BoneSnapshots bones) {
        double stroke = pass.getGeckolibData(VehicleRenderKeys.WIPER);
        switch (kind) {
            case JEEP -> {
                double angle = WiperStroke.angle(stroke, JEEP_SWEEP_DEGREES);
                turnOnGlass(bones, "wiper_left", JEEP_GLASS, angle);
                turnOnGlass(bones, "wiper_right", JEEP_GLASS, angle);
            }
            case TRUCK -> {
                turnArm(bones, "wiper_left", "wiper_blade_left", LEFT_SIDE, stroke);
                turnArm(bones, "wiper_right", "wiper_blade_right", RIGHT_SIDE, stroke);
            }
        }

        Vector2fc doors = pass.getGeckolibData(VehicleRenderKeys.DOORS);
        swing(bones, "door_left", LEFT_SIDE * doors.x());
        swing(bones, "door_right", RIGHT_SIDE * doors.y());
    }

    /** The arm swings to its own side, and the blade tips the same way on the arm's lower end. */
    private static void turnArm(
            BoneSnapshots bones, String arm, String blade, int side, double stroke) {
        double sweep = WiperStroke.angle(stroke, side * TRUCK_SWEEP_DEGREES);
        turnOnGlass(bones, arm, TRUCK_GLASS, sweep);
        turnOnGlass(bones, blade, TRUCK_GLASS, side * WiperStroke.bladeTip(stroke));
    }

    /**
     * Turns a bone about the normal of the windscreen, so it stays at the same distance from the
     * glass. That normal is no axis of the model, and GeckoLib turns a bone about x, then y, then
     * z. So the one turn is written as those three: they are read off its matrix.
     *
     * @param lean how far the glass leans back, in radians
     * @param degrees the turn; above 0 it goes against the clock for the driver
     */
    private static void turnOnGlass(BoneSnapshots bones, String name, double lean, double degrees) {
        if (degrees == 0.0) {
            return;
        }
        BoneSnapshot bone = bones.get(name).orElse(null);
        if (bone == null) {
            return;
        }
        double sin = Math.sin(Math.toRadians(degrees));
        double cos = Math.cos(Math.toRadians(degrees));
        // The normal that points to the driver: to the rear, and down by the lean.
        double down = Math.sin(lean);
        double back = Math.cos(lean);
        bone.setRotation(
                (float) Math.atan2(-down * back * (1.0 - cos), cos + back * back * (1.0 - cos)),
                (float) -Math.asin(down * sin),
                (float) Math.atan2(back * sin, cos));
    }

    /** Turns a door about its hinge, which stands upright at its front edge. */
    private static void swing(BoneSnapshots bones, String name, float degrees) {
        if (degrees != 0.0F) {
            BoneSnapshot door = bones.get(name).orElse(null);
            if (door != null) {
                door.setRotY((float) Math.toRadians(degrees));
            }
        }
    }

    /** One door: it opens, stays open for a moment and closes. */
    private static final class Door {
        private static final int SWING_TICKS = 4;

        /** The door is shut 25 ticks after its event: the closing sound of the truck comes then. */
        private static final int OPEN_TICKS = 17;

        private static final float OPEN_DEGREES = 70.0F;

        /** How far it is open, in ticks of its swing, now and one tick ago. */
        private int place;

        private int oldPlace;

        /** The ticks for which it still opens or stays open. */
        private int ticksLeft;

        /** Opens the door from where it is now, or keeps an open one open anew. */
        private void open() {
            ticksLeft = SWING_TICKS - place + OPEN_TICKS;
        }

        private void tick() {
            oldPlace = place;
            if (ticksLeft > 0) {
                ticksLeft--;
                place = Math.min(place + 1, SWING_TICKS);
            } else {
                place = Math.max(place - 1, 0);
            }
        }

        /** The swing starts and ends softly. */
        private float degrees(float partialTick) {
            double share = Mth.lerp(partialTick, (double) oldPlace, place) / SWING_TICKS;
            return (float) (OPEN_DEGREES * Mth.smoothstep(share));
        }
    }
}
