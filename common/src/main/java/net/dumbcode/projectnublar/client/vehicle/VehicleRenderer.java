package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a vehicle: the model of its variation with the parts that are on. {@link #addRenderData}
 * reads all that a frame needs from the entity; every pass reads only that. A layer goes into
 * {@link #addLayers}, a bone change into {@link #adjustModelBonesForRender}.
 *
 * <p>Client render thread only.
 */
public final class VehicleRenderer extends GeoEntityRenderer<VehicleEntity, EntityRenderState> {
    /** The round shadow that the game lays under each entity: its radius in blocks. */
    private static final float JEEP_SHADOW = 1.8F;

    /** The shadow stands at the seats, so it lies under the cab and not under the deck. */
    private static final float TRUCK_SHADOW = 2.2F;

    private final VehicleKind kind;
    private final VehicleBones bones;
    private final VehicleBodies bodies;

    /**
     * Makes the renderer of one kind of vehicle.
     *
     * @param context what the game gives to a renderer
     * @param kind the kind of vehicle that it draws
     */
    public VehicleRenderer(EntityRendererProvider.Context context, VehicleKind kind) {
        super(context, new VehicleGeoModel(kind));
        this.kind = kind;
        this.bones = VehicleBones.of(kind);
        this.bodies = new VehicleBodies(context.getResourceManager(), kind);
        withScale((float) kind.spec().scale());
        shadowRadius =
                switch (kind) {
                    case JEEP -> JEEP_SHADOW;
                    case TRUCK -> TRUCK_SHADOW;
                };
        addLayers(context);
    }

    /** Adds what is drawn on top of the model, in this order. */
    private void addLayers(EntityRendererProvider.Context context) {
        withRenderLayer(new VehicleDyeLayer(this, kind));
        withRenderLayer(new SpeedNeedleLayer(this, kind, context.getFont()));
        withRenderLayer(new LampLayer(this, kind));
        withRenderLayer(new BeamLayer(this, bones));
        withRenderLayer(
                new DriverHandsLayer(
                        this,
                        bones,
                        new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false),
                        new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true)));
        withRenderLayer(new WinchRopeLayer(this));
        withRenderLayer(new BackfireLayer(this, bones));
        withRenderLayer(new GhostPartLayer(this, bones));
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        state.addGeckolibData(VehicleRenderKeys.PARTS, vehicle.parts());
        state.addGeckolibData(VehicleRenderKeys.VARIATION, vehicle.variation());
        state.addGeckolibData(VehicleRenderKeys.PAINT, vehicle.paint());
        state.addGeckolibData(VehicleRenderKeys.FLAGS, vehicle.flags());
        state.addGeckolibData(VehicleRenderKeys.GHOST_PART, GhostPart.shownOn(vehicle));
        state.addGeckolibData(VehicleRenderKeys.GHOST_BLOCKED, GhostPart.isBlocked());

        VehicleClientState client = VehicleClientState.of(vehicle);
        state.addGeckolibData(VehicleRenderKeys.BODY_POSE, client.body.drawnPose(partialTick));
        state.addGeckolibData(VehicleRenderKeys.WHEEL_MODE, VehicleView.wheelModeIn(vehicle));
        client.wipers.addRenderData(state, partialTick);

        WheelSpin wheels = client.wheels;
        state.addGeckolibData(VehicleRenderKeys.WHEEL_SPIN, wheels.front(partialTick));
        state.addGeckolibData(VehicleRenderKeys.REAR_WHEEL_SPIN, wheels.rear(partialTick));
        state.addGeckolibData(VehicleRenderKeys.STEER, wheels.steer(partialTick));
        state.addGeckolibData(VehicleRenderKeys.LOCK, wheels.lock(partialTick));

        // GeckoLib lets a frozen entity tremble. Powder snow freezes a car, and nothing thaws it.
        state.addGeckolibData(DataTickets.IS_SHAKING, false);

        GroundLight.extract(vehicle, state, partialTick);
    }

    /** Lays the light of the lamps on the road, then draws the vehicle. */
    @Override
    public void submit(
            EntityRenderState state,
            PoseStack poses,
            SubmitNodeCollector renderTasks,
            CameraRenderState camera) {
        GroundLight.submit(state, poses, renderTasks, camera);
        super.submit(state, poses, renderTasks, camera);
    }

    /**
     * Draws the model once: the body, or a layer over it. GeckoLib's own way takes several times as
     * long for the same vertices.
     */
    @Override
    public void submitRenderTasks(
            RenderPassInfo<EntityRenderState> pass,
            OrderedSubmitNodeCollector tasks,
            @Nullable RenderType type) {
        if (type == null || pass.model().isMissingno()) {
            super.submitRenderTasks(pass, tasks, type);
            return;
        }
        bodies.of(type).submit(pass, tasks, type);
    }

    /** Turns smoothly between two ticks; GeckoLib does that for living entities only. */
    @Override
    protected float calculateYRot(VehicleEntity vehicle, float yHeadRot, float partialTick) {
        return vehicle.getYRot(partialTick);
    }

    /**
     * Puts the entity's place on the model over the entity, tilts the model with the ground or the
     * flight, and puts a body with no wheel on the ground.
     */
    @Override
    public void adjustRenderPose(RenderPassInfo<EntityRenderState> pass) {
        super.adjustRenderPose(pass);
        bones.place(pass);
    }

    /**
     * Hides the parts that are not on, turns the wheels, the wipers and the doors and moves the
     * body on its springs. The ghost pass runs this too and then decides itself what shows.
     */
    @Override
    public void adjustModelBonesForRender(
            RenderPassInfo<EntityRenderState> pass, BoneSnapshots snapshots) {
        bones.pose(pass, snapshots);
        WiperAndDoorBones.apply(kind, pass, snapshots);
    }

    /**
     * The entity's own box is small and stands at the seats: with it, a truck would vanish while
     * the camera sees only its deck, and the light that it throws on the road with it.
     */
    @Override
    protected AABB getBoundingBoxForCulling(VehicleEntity vehicle) {
        BodyMotion.Pose pose = VehicleClientState.of(vehicle).body.pose(1.0F);
        Vec3 place = vehicle.position();
        if (VehicleLashing.isLashed(vehicle)) {
            // The deck of a truck on a slope is drawn beside its solid one.
            place = place.add(RiderPose.seatShift(pose, 0.0, 0.0, 0.0, vehicle.getYRot()));
        }
        AABB box =
                VehicleBones.cullingBox(
                        vehicle.spec(),
                        vehicle.variation(),
                        place,
                        vehicle.getYRot(),
                        pose.groundPitch(),
                        LampLayer.lampsOf(vehicle));
        return WinchRopeLayer.cover(vehicle, box);
    }
}
