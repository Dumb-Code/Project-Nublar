package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The bones of one kind of vehicle: which of them show with which part, how low the body rests
 * without wheels, how the wheels and the steering wheel turn, and how the body and each wheel move
 * on the springs. No vehicle has an animation clip.
 *
 * <p>In GeckoLib's model space the nose points to −z, up is +y and the left side of the vehicle is
 * −x (the model file has it at +x). A turn above 0 goes against the clock for a viewer at the
 * positive end of its axis. So a wheel that rolls forward turns below 0 about x, and a steering to
 * the left is above 0 about y and about z.
 *
 * <p>Immutable.
 */
final class VehicleBones {
    static final String BODY = "body";
    static final String STEERING_WHEEL = "steering_wheel";
    private static final String BACKREST = "backrest_driver";

    /** The steering wheel turns by this angle from the middle to full lock. */
    static final double FULL_LOCK_DEGREES = 200.0;

    private static final float PIXELS_PER_BLOCK = 16.0F;

    /** The culling box reaches this far above the roof: a lifted nose carries the cab up. */
    private static final double CULLING_BLOCKS_ABOVE = 4.0;

    /**
     * How far the tail hangs below the nose on the steepest ground, 37 degrees, as a share of the
     * length. The entity stands at the height of its highest wheel, so the culling box reaches this
     * far below it.
     */
    private static final double CULLING_SHARE_BELOW = Math.sin(Math.toRadians(37.0));

    /** The soft light and the beam end this far ahead of the headlights. */
    private static final double LIGHT_BLOCKS_AHEAD = 36.0;

    /** The red shine ends this far behind the tail. */
    private static final double SHINE_BLOCKS_BEHIND = 6.0;

    /** The light reaches this far to each side, and this far above and below its road. */
    private static final double LIGHT_BLOCKS_ASIDE = 8.0;

    private static final double LIGHT_BLOCKS_UP = 9.0;

    private static final VehicleBones JEEP =
            new VehicleBones(
                    VehicleSpec.JEEP,
                    List.of(
                            "wheel_front_left",
                            "wheel_rear_left",
                            "wheel_front_right",
                            "wheel_rear_right"),
                    0.5F,
                    0.0F);

    private static final VehicleBones TRUCK =
            new VehicleBones(
                    VehicleSpec.TRUCK,
                    List.of(
                            "wheel_front_left",
                            "wheel_middle_left",
                            "wheel_rear_left",
                            "wheel_front_right",
                            "wheel_middle_right",
                            "wheel_rear_right"),
                    0.25F,
                    3.16F);

    private final VehicleSpec spec;

    /** Per part bit, the bones that show with the part. The body has none: it always shows. */
    private final List<List<String>> bonesOfPart;

    /** Every bone that shows with a part of its own, also when it hangs on another part. */
    private final Set<String> partBones;

    private final int allWheels;
    private final float bodyBottom;
    private final float placeForward;

    /**
     * Joins the bones of a model to the parts of its vehicle.
     *
     * @param spec the measures of the vehicle
     * @param wheels the wheel bones, in the order of {@link VehicleSpec#wheelForward}
     * @param bodyBottom the lowest point of the body, in blocks above the ground of its wheels
     * @param placeForward how far the entity's place lies ahead of the origin of the model file
     */
    private VehicleBones(
            VehicleSpec spec, List<String> wheels, float bodyBottom, float placeForward) {
        this.spec = spec;
        this.bodyBottom = bodyBottom;
        this.placeForward = placeForward;

        List<List<String>> byBit = new ArrayList<>();
        int wheelBits = 0;
        for (int bit = 0; bit < spec.partCount(); bit++) {
            byBit.add(List.of());
        }
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            byBit.set(spec.wheelBit(wheel), List.of(wheels.get(wheel)));
            wheelBits |= 1 << spec.wheelBit(wheel);
        }
        if (spec.cabBit() != VehicleSpec.NO_PART) {
            byBit.set(spec.cabBit(), List.of("cab"));
            byBit.set(spec.deckBit(), List.of("deck"));
        }
        byBit.set(spec.seatsBit(), List.of("seats", BACKREST));
        byBit.set(spec.doorBit(true), List.of("door_left"));
        byBit.set(spec.doorBit(false), List.of("door_right"));
        bonesOfPart = List.copyOf(byBit);
        partBones = byBit.stream().flatMap(List::stream).collect(Collectors.toUnmodifiableSet());
        allWheels = wheelBits;
    }

    /** Returns the bones of a kind of vehicle. */
    static VehicleBones of(VehicleKind kind) {
        return switch (kind) {
            case JEEP -> JEEP;
            case TRUCK -> TRUCK;
        };
    }

    /** Returns the measures of the vehicle. */
    VehicleSpec spec() {
        return spec;
    }

    /**
     * Moves the model so that the entity's place on it is over the entity, tilts it with the ground
     * or the flight, and lets a body with no wheel rest on the ground.
     *
     * @param pass the pass, already turned and scaled: its pose counts blocks of the model file
     */
    void place(RenderPassInfo<EntityRenderState> pass) {
        float scale = (float) spec.scale();
        int parts = pass.getGeckolibData(VehicleRenderKeys.PARTS);
        PoseStack poses = pass.poseStack();

        // The move of the pose counts blocks of the game.
        poses.scale(1.0F / scale, 1.0F / scale, 1.0F / scale);
        poses.mulPose(pass.getGeckolibData(VehicleRenderKeys.BODY_POSE).ground());
        poses.scale(scale, scale, scale);
        poses.translate(0.0F, -drop(parts) / scale, placeForward / scale);
    }

    /**
     * Returns a place on the vehicle as a point of the model file.
     *
     * @param forward blocks of the game ahead of the entity's place
     * @param left blocks to the left of it
     * @param up blocks above it
     * @param out takes the point, in blocks of the file: x to the right, y up, z to the rear
     * @return {@code out}
     */
    Vector3f inFile(double forward, double left, double up, Vector3f out) {
        double scale = spec.scale();
        return out.set(-left / scale, up / scale, (-forward - placeForward) / scale);
    }

    /**
     * Returns how much lower the model stands than on its wheels, in blocks: a body with no wheel
     * rests on the ground, and from the first wheel on it stands at driving height.
     *
     * @param parts the parts that are on, one bit per part
     */
    private float drop(int parts) {
        return (parts & allWheels) == 0 ? bodyBottom : 0.0F;
    }

    /**
     * Sets the bones of a pass: the parts that are not on hide, the wheels turn, and the body and
     * the wheels move on the springs.
     *
     * @param pass the pass; it holds the values of {@link VehicleRenderKeys}
     * @param bones its bones
     */
    void pose(RenderPassInfo<EntityRenderState> pass, BoneSnapshots bones) {
        showParts(bones, pass.getGeckolibData(VehicleRenderKeys.PARTS));
        if (pass.getGeckolibData(VehicleRenderKeys.WHEEL_MODE)) {
            // It stands between the driver's camera and his hands.
            BoneSnapshot backrest = bone(bones, BACKREST);
            if (backrest != null) {
                backrest.skipRender(true).skipChildrenRender(true);
            }
        }
        BodyMotion.Pose pose = pass.getGeckolibData(VehicleRenderKeys.BODY_POSE);
        moveBody(bones, pose);
        moveWheels(bones, pose);
        turnWheels(
                bones,
                pass.getGeckolibData(VehicleRenderKeys.WHEEL_SPIN),
                pass.getGeckolibData(VehicleRenderKeys.REAR_WHEEL_SPIN),
                pass.getGeckolibData(VehicleRenderKeys.STEER));
        turnSteeringWheel(bones, pass.getGeckolibData(VehicleRenderKeys.LOCK));
    }

    /**
     * Shows the parts that are on and hides the others, each with all that hangs on it: the cab
     * goes with its wipers and steering, and a door of the truck with its mirrors. What belongs to
     * no part always shows, as the body with the mirrors of a Jeep, and the spare wheel.
     *
     * @param bones the bones of this frame
     * @param parts the parts that are on, one bit per part
     */
    private void showParts(BoneSnapshots bones, int parts) {
        for (int bit = 0; bit < bonesOfPart.size(); bit++) {
            boolean hidden = (parts & (1 << bit)) == 0;
            List<String> names = bonesOfPart.get(bit);
            for (int i = 0; i < names.size(); i++) {
                BoneSnapshot bone = bone(bones, names.get(i));
                if (bone != null) {
                    bone.skipRender(hidden).skipChildrenRender(hidden);
                }
            }
        }
    }

    /**
     * Moves the body on its springs, with all that hangs on it. The wheels are no part of it.
     *
     * @param bones the bones of this frame
     * @param pose the pose of the vehicle
     */
    private void moveBody(BoneSnapshots bones, BodyMotion.Pose pose) {
        BoneSnapshot body = bone(bones, BODY);
        if (body == null) {
            return;
        }
        // The bone turns about the origin of the file, so it moves by the way of that point.
        // GeckoLib counts the way of a bone to the left, against its own model space.
        float pixels = PIXELS_PER_BLOCK / (float) spec.scale();
        Vector3f way = pose.springWay(-placeForward);
        Vector3f angles = pose.springAngles();
        body.setTranslation(-way.x * pixels, way.y * pixels, way.z * pixels)
                .setRotation(angles.x, angles.y, angles.z);
    }

    /** Moves each wheel to its own ground: straight up or down in the world, also on a slope. */
    private void moveWheels(BoneSnapshots bones, BodyMotion.Pose pose) {
        float pixels = PIXELS_PER_BLOCK / (float) spec.scale();
        Vector3f up = pose.worldUp();
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            BoneSnapshot bone = bone(bones, bonesOfPart.get(spec.wheelBit(wheel)).getFirst());
            if (bone != null) {
                float offset = (float) pose.wheel(wheel) * pixels;
                bone.setTranslation(-up.x * offset, up.y * offset, up.z * offset);
            }
        }
    }

    /**
     * Rolls every wheel, and turns the front ones to the side.
     *
     * @param bones the bones of this frame
     * @param spin how far the front wheels have rolled forward, in radians
     * @param rearSpin how far the rear wheels have rolled forward, in radians
     * @param steer the angle of the front wheels to the left, in radians
     */
    private void turnWheels(BoneSnapshots bones, float spin, float rearSpin, float steer) {
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            BoneSnapshot bone = bone(bones, bonesOfPart.get(spec.wheelBit(wheel)).getFirst());
            if (bone != null && spec.steers(wheel)) {
                bone.setRotX(-spin).setRotY(steer);
            } else if (bone != null) {
                bone.setRotX(-rearSpin);
            }
        }
    }

    /** The lock is −1 (full right) to +1 (full left). */
    private static void turnSteeringWheel(BoneSnapshots bones, float lock) {
        BoneSnapshot steeringWheel = bone(bones, STEERING_WHEEL);
        if (steeringWheel != null) {
            steeringWheel.setRotZ((float) Math.toRadians(lock * FULL_LOCK_DEGREES));
        }
    }

    /**
     * Hides the whole model but its ghost part, whatever was hidden before. A part that hangs on
     * the ghost part stays hidden too: the see-through cab has no doors. The ghost keeps its place
     * on the model, but a wheel stands on the ground, also under a body that rests low.
     *
     * @param pass the pass of the ghost; it holds the values of {@link VehicleRenderKeys}
     * @param bones its bones
     */
    void showGhostOnly(RenderPassInfo<EntityRenderState> pass, BoneSnapshots bones) {
        int part = pass.getGeckolibData(VehicleRenderKeys.GHOST_PART);
        List<String> names = bonesOfPart.get(part);
        for (GeoBone root : pass.model().topLevelBones()) {
            showOnly(bones, root, names, false);
        }

        if ((allWheels & (1 << part)) != 0) {
            BoneSnapshot wheel = bone(bones, names.getFirst());
            if (wheel != null) {
                float rise = drop(pass.getGeckolibData(VehicleRenderKeys.PARTS));
                float pixels = rise / (float) spec.scale() * PIXELS_PER_BLOCK;
                wheel.setTranslateY(wheel.getTranslateY() + pixels);
            }
        }
    }

    /** Each bone hides itself only, so that a shown child still draws under a hidden parent. */
    private void showOnly(
            BoneSnapshots bones, GeoBone bone, List<String> names, boolean parentShown) {
        boolean shown =
                names.contains(bone.name()) || (parentShown && !partBones.contains(bone.name()));
        bones.get(bone).skipRender(!shown).skipChildrenRender(false);
        for (GeoBone child : bone.children()) {
            showOnly(bones, child, names, shown);
        }
    }

    /** Returns a bone of this frame, or null when the model has none of that name. */
    private static @Nullable BoneSnapshot bone(BoneSnapshots bones, String name) {
        return bones.get(name).orElse(null);
    }

    /**
     * Returns a box that holds the model at every yaw, and at every pitch and roll that the ground
     * or a jump gives it.
     *
     * @param spec the measures of the vehicle
     * @param variation its variation, from 1
     * @param x the place of the vehicle
     * @param y the place of the vehicle
     * @param z the place of the vehicle
     */
    static AABB cullingBox(VehicleSpec spec, int variation, double x, double y, double z) {
        double reach = Math.hypot(Math.max(spec.nose(), -spec.tail()), spec.width() / 2.0);
        return new AABB(
                x - reach,
                y - spec.length() * CULLING_SHARE_BELOW,
                z - reach,
                x + reach,
                y + spec.height(variation) + CULLING_BLOCKS_ABOVE,
                z + reach);
    }

    /**
     * Returns a box that holds the model and the light that its lamps throw on the road, uphill and
     * downhill too. With the box of the model alone the light would vanish as soon as the vehicle
     * itself leaves the picture.
     *
     * @param spec the measures of the vehicle
     * @param variation its variation, from 1
     * @param place the place of the vehicle
     * @param yaw its yaw in degrees
     * @param pitch the pitch of the ground in radians; above 0 = nose up
     * @param lamps the lamps that are on, as {@link LampLayer#lampsOf} gives them
     */
    static AABB cullingBox(
            VehicleSpec spec, int variation, Vec3 place, float yaw, double pitch, int lamps) {
        AABB box = cullingBox(spec, variation, place.x, place.y, place.z);
        double slope = Math.tan(pitch);
        if ((lamps & LampLayer.LIGHTS) != 0) {
            double end = spec.headlight().forward() + LIGHT_BLOCKS_AHEAD;
            box = box.minmax(lightBox(place, yaw, slope, end));
        }
        if ((lamps & (LampLayer.LIGHTS | LampLayer.BRAKES)) != 0) {
            double end = spec.tail() - SHINE_BLOCKS_BEHIND;
            box = box.minmax(lightBox(place, yaw, slope, end));
        }
        return box;
    }

    /**
     * Returns a box around a light that lies on the road from the vehicle to an end.
     *
     * @param end the end, in blocks ahead of the vehicle's place; below 0 behind it
     */
    private static AABB lightBox(Vec3 place, float yaw, double slope, double end) {
        double x = VehicleSpec.offsetX(end, 0.0, yaw);
        double z = VehicleSpec.offsetZ(end, 0.0, yaw);
        // The road beyond a car that crosses a kerb is level: both roads are in the box.
        double y = slope * end;
        return new AABB(place, place.add(x, y, z))
                .inflate(LIGHT_BLOCKS_ASIDE, LIGHT_BLOCKS_UP, LIGHT_BLOCKS_ASIDE);
    }
}
