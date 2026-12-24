package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import net.dumbcode.projectnublar.entity.vehicle.RiderSeats;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a player is drawn on the seat of a vehicle: he moves and tilts with its body, and keeps his
 * outer arm and leg inside the door. The mixins of both loaders call this class while the game
 * draws a player. The values travel in the render state, as GeckoLib's data tickets.
 *
 * <p>Client render thread only.
 */
public final class RiderPose {
    /** The turn of the vehicle's body. Each frame has an object of its own. */
    private static final DataTicket<Quaternionf> TURN =
            DataTicket.create("projectnublar_rider_turn", Quaternionf.class);

    /** The height of the seat above the feet of the drawn player, in blocks of his model. */
    private static final DataTicket<Float> SEAT_HEIGHT =
            DataTicket.create("projectnublar_rider_seat_height", Float.class);

    /**
     * The seat of a rider with free hands, in blocks to the left of the middle of the vehicle. His
     * outer side follows from it, never from the hand he writes with.
     */
    private static final DataTicket<Double> SEAT_LEFT =
            DataTicket.create("projectnublar_rider_seat_left", Double.class);

    /** A player is one block wide with his arms: nearer to the middle he touches his neighbour. */
    private static final double HALF_WIDTH = 0.5;

    /** The outer arm rolls in by this. */
    private static final float ARM_IN = (float) Math.toRadians(26.0);

    /**
     * The outer arm sits this much closer to the body, in pixels: the roll lifts its shoulder out,
     * which else shows through the canvas of the soft top.
     */
    private static final float OUTER_ARM_CLOSER = 1.4F;

    /** The inner arm sits this much closer to the body, in pixels, so that two sleeves pass. */
    private static final float INNER_ARM_CLOSER = 0.5F;

    /** The outer leg stands out by this and not by vanilla's 18 degrees. */
    private static final float LEG_OUT = (float) Math.toRadians(8.0);

    /** The same on a shared bench, where the post of the roll bar stands before the knee. */
    private static final float BENCH_LEG_OUT = (float) Math.toRadians(2.0);

    /** A head turns at most this far to a side, as that of a player in a boat. */
    private static final float MAX_HEAD_TURN = 105.0F;

    /** From this angle on the head swings round to the other shoulder. */
    private static final float SHOULDER_CHANGE = 150.0F;

    private RiderPose() {
        throw new AssertionError("No instances");
    }

    /**
     * Writes what the picture of a rider needs into his render state. Called for each player when
     * the rest of his state is filled. One who sits on no seat can still ride on a deck, which is
     * for {@link DeckPlaces}.
     *
     * @param avatar the player
     * @param state his render state
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static void extract(Avatar avatar, AvatarRenderState state, float partialTick) {
        if (!(avatar.getVehicle() instanceof VehicleEntity vehicle)) {
            DeckPlaces.draw(avatar, state, partialTick);
            return;
        }
        int seat = RiderSeats.seatOf(vehicle, avatar);
        VehicleSpec.Point place = vehicle.spec().seats().get(seat);
        double up = vehicle.spec().seatUp(seat, vehicle.variation());
        BodyMotion.Pose pose = VehicleClientState.of(vehicle).body.pose(partialTick);
        float yaw = vehicle.getYRot(partialTick);

        state.passengerOffset =
                whatIsLeft(
                        new Vec3(
                                Mth.lerp(partialTick, vehicle.xOld, vehicle.getX()),
                                Mth.lerp(partialTick, vehicle.yOld, vehicle.getY()),
                                Mth.lerp(partialTick, vehicle.zOld, vehicle.getZ())),
                        placeOf(pose, place.forward(), place.left(), up, yaw),
                        avatar.getVehicleAttachmentPoint(vehicle),
                        new Vec3(state.x, state.y, state.z));
        state.yRot = headTurn(state.yRot);
        write(
                state,
                pose,
                (float) avatar.getVehicleAttachmentPoint(vehicle).y / avatar.getScale(),
                place.left(),
                handsAreFree(avatar));
    }

    /**
     * Writes what {@link #tilt} and {@link #poseLimbs} read.
     *
     * @param state the render state of the rider
     * @param pose the pose of his vehicle
     * @param seatHeight his seat above his feet, in blocks of his model
     * @param left his seat, in blocks to the left of the middle of the vehicle
     * @param handsAreFree whether his arms go inside the door; else they stay as the game has them
     */
    static void write(
            AvatarRenderState state,
            BodyMotion.Pose pose,
            float seatHeight,
            double left,
            boolean handsAreFree) {
        state.addGeckolibData(TURN, pose.turnOfBody(new Quaternionf()));
        state.addGeckolibData(SEAT_HEIGHT, seatHeight);
        if (handsAreFree) {
            state.addGeckolibData(SEAT_LEFT, left);
        }
    }

    /**
     * Returns where the drawn body has a point at the end of this tick; the riders of this client
     * sit there. The shake of the engine is left out, so that nobody's aim trembles.
     *
     * @param vehicle the vehicle
     * @param forward blocks ahead of its place, on level ground
     * @param left blocks to the left of it
     * @param up blocks above it
     * @return the point as seen from the vehicle's place, along the axes of the world
     */
    public static Vec3 bodyPoint(VehicleEntity vehicle, double forward, double left, double up) {
        BodyMotion.Pose pose = VehicleClientState.of(vehicle).body.seatPose();
        return placeOf(pose, forward, left, up, vehicle.getYRot());
    }

    /**
     * Returns where the body of the vehicle has a point, as seen from the vehicle's place along the
     * axes of the world.
     *
     * @param pose the pose of the vehicle
     * @param forward the point, in blocks ahead of the vehicle's place on level ground
     * @param left the point, in blocks to the left of it
     * @param up the point, in blocks above it
     * @param yawDegrees the yaw of the vehicle
     */
    static Vec3 placeOf(
            BodyMotion.Pose pose, double forward, double left, double up, float yawDegrees) {
        Vector3f moved = pose.moveWithBody(forward, left, up, new Vector3f());
        return new Vec3(
                VehicleSpec.offsetX(-moved.z, -moved.x, yawDegrees),
                moved.y,
                VehicleSpec.offsetZ(-moved.z, -moved.x, yawDegrees));
    }

    /**
     * Returns how far the body of the vehicle carries a point away from its place on level ground,
     * along the axes of the world. The parameters are those of {@link #placeOf}.
     */
    static Vec3 seatShift(
            BodyMotion.Pose pose, double forward, double left, double up, float yawDegrees) {
        return placeOf(pose, forward, left, up, yawDegrees)
                .subtract(
                        VehicleSpec.offsetX(forward, left, yawDegrees),
                        up,
                        VehicleSpec.offsetZ(forward, left, yawDegrees));
    }

    /**
     * Returns what is left between the entity of a rider and his picture. The entity moves with the
     * seat once per tick and hangs straight below its eyes; the picture sits on the cushion.
     *
     * @param vehicle the drawn place of the vehicle
     * @param cushion his cushion, as seen from there
     * @param attachment the point of his body that sits on the cushion, as seen from his feet
     * @param rider the place at which the game draws him
     */
    static Vec3 whatIsLeft(Vec3 vehicle, Vec3 cushion, Vec3 attachment, Vec3 rider) {
        return vehicle.add(cushion).subtract(attachment).subtract(rider);
    }

    /**
     * Returns whether a picture is that of a rider on a seat. He has no round shadow of his own:
     * that of the vehicle stands for both. A player on the deck of a truck keeps his.
     */
    public static boolean sitsInVehicle(EntityRenderState state) {
        return state instanceof AvatarRenderState && state.getGeckolibData(TURN) != null;
    }

    /**
     * Puts the figure of the player in his inventory upright into its frame, as if his vehicle
     * stood on level ground. The screen draws it with the same state as the world does.
     *
     * @param state the state of the figure; only a rider's changes
     */
    public static void leaveSlope(EntityRenderState state) {
        if (sitsInVehicle(state)) {
            state.passengerOffset = null;
            state.addGeckolibData(TURN, new Quaternionf());
        }
    }

    /** Returns whether a player uses no item and holds none that takes both hands. */
    static boolean handsAreFree(LivingEntity player) {
        return handsAreFree(
                player.isUsingItem(), player.getMainHandItem(), player.getOffhandItem());
    }

    /**
     * Returns whether the hands of a player are free for the wheel or the door. A map takes both
     * hands as the game shows it: in the main hand, with nothing in the other. A loaded crossbow
     * takes both in each hand.
     *
     * @param usesItem whether he uses an item now, as he draws a bow or eats
     * @param mainHand the item in his main hand
     * @param offHand the item in his other hand
     */
    static boolean handsAreFree(boolean usesItem, ItemStack mainHand, ItemStack offHand) {
        boolean readsMap = mainHand.has(DataComponents.MAP_ID) && offHand.isEmpty();
        return !usesItem && !readsMap && !isLoadedCrossbow(mainHand) && !isLoadedCrossbow(offHand);
    }

    private static boolean isLoadedCrossbow(ItemStack item) {
        return item.is(Items.CROSSBOW) && CrossbowItem.isCharged(item);
    }

    /**
     * Returns how far the head of a rider is drawn to the side. His view has no limit, but his neck
     * has: up to 105 degrees the head goes with the view, then it stays there. While the view goes
     * past straight back, from 150 degrees on one side to 150 on the other, the head swings round
     * by the front to the other shoulder. So no angle of the view makes it jump.
     *
     * @param view the view, in degrees to the right of the body
     */
    static float headTurn(float view) {
        float turn = Mth.wrapDegrees(view);
        float size = Math.abs(turn);
        float limited = Math.min(size, MAX_HEAD_TURN);
        if (size > SHOULDER_CHANGE) {
            limited *= (180.0F - size) / (180.0F - SHOULDER_CHANGE);
        }
        return Math.copySign(limited, turn);
    }

    /**
     * Tilts a rider with the body of his vehicle, about the top of his seat. Called when the game
     * has turned the pose of a living entity to the front of its body.
     *
     * @param state the render state of any living entity; only a rider's changes something
     * @param poses the pose: x to the right of the entity, y up and z to its rear
     */
    public static void tilt(LivingEntityRenderState state, PoseStack poses) {
        if (!(state instanceof AvatarRenderState)) {
            return;
        }
        Quaternionf turn = state.getGeckolibData(TURN);
        if (turn != null) {
            float seat = state.getOrDefaultGeckolibData(SEAT_HEIGHT, 0.0F);
            poses.translate(0.0F, seat, 0.0F);
            poses.mulPose(turn);
            poses.translate(0.0F, -seat, 0.0F);
        }
    }

    /**
     * Puts the outer arm and leg of a rider inside the door, and on a shared bench keeps his inner
     * arm off his neighbour. Called when the game has posed the model, and for his armour too.
     *
     * @param model the posed model
     * @param state the render state of the one who wears it; only a rider's changes something
     */
    public static void poseLimbs(HumanoidModel<?> model, EntityRenderState state) {
        if (!(state instanceof AvatarRenderState)) {
            return;
        }
        Double seat = state.getGeckolibData(SEAT_LEFT);
        if (seat == null) {
            return;
        }
        boolean left = seat > 0.0;
        boolean sharesBench = Math.abs(seat) < HALF_WIDTH;

        // The left arm of the model stands at +x and hangs along +y: a roll above 0 takes its hand
        // to −x, to the middle. The left leg turns out below 0. The right side is the mirror.
        ModelPart arm = left ? model.leftArm : model.rightArm;
        hangStill(arm, left, state.ageInTicks, OUTER_ARM_CLOSER);
        arm.zRot += left ? ARM_IN : -ARM_IN;

        ModelPart leg = left ? model.leftLeg : model.rightLeg;
        float legOut = sharesBench ? BENCH_LEG_OUT : LEG_OUT;
        leg.yRot = left ? -legOut : legOut;

        if (sharesBench) {
            ModelPart inner = left ? model.rightArm : model.leftArm;
            hangStill(inner, !left, state.ageInTicks, INNER_ARM_CLOSER);
        }
    }

    /**
     * Moves an arm closer to the body and takes back the swing that the breath gives it, which
     * takes the hand out by up to 5.7 degrees. For the inner arm a fixed roll would not do: its
     * shoulder then goes out instead.
     */
    private static void hangStill(ModelPart arm, boolean left, float ageInTicks, float closer) {
        AnimationUtils.bobModelPart(arm, ageInTicks, left ? 1.0F : -1.0F);
        arm.x += left ? -closer : closer;
    }
}
