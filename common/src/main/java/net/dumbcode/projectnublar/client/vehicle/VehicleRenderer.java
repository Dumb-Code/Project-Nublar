package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a vehicle: the model of its variation with the parts that are on. {@link #addRenderData}
 * reads all that a frame needs from the entity; every pass reads only that. A layer goes into
 * {@link #addLayers}, a bone change into {@link #adjustModelBonesForRender}.
 *
 * <p>Client render thread only.
 */
public final class VehicleRenderer extends GeoEntityRenderer<VehicleEntity, EntityRenderState> {
    private final VehicleKind kind;
    private final VehicleBones bones;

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
        withScale((float) kind.spec().scale());
        addLayers();
    }

    /** Adds what is drawn on top of the model, in this order. */
    private void addLayers() {
        withRenderLayer(new VehicleDyeLayer(this, kind));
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
        state.addGeckolibData(VehicleRenderKeys.DYE, vehicle.dye());
        state.addGeckolibData(VehicleRenderKeys.FLAGS, vehicle.flags());
        state.addGeckolibData(VehicleRenderKeys.GHOST_PART, GhostPart.shownOn(vehicle));

        WheelSpin wheels = VehicleClientState.of(vehicle).wheels;
        state.addGeckolibData(VehicleRenderKeys.WHEEL_SPIN, wheels.front(partialTick));
        state.addGeckolibData(VehicleRenderKeys.REAR_WHEEL_SPIN, wheels.rear(partialTick));
        state.addGeckolibData(VehicleRenderKeys.STEER, wheels.steer(partialTick));
        state.addGeckolibData(VehicleRenderKeys.LOCK, wheels.lock(partialTick));

        // GeckoLib lets a frozen entity tremble. Powder snow freezes a car, and nothing thaws it.
        state.addGeckolibData(DataTickets.IS_SHAKING, false);
    }

    /** Turns smoothly between two ticks; GeckoLib does that for living entities only. */
    @Override
    protected float calculateYRot(VehicleEntity vehicle, float yHeadRot, float partialTick) {
        return vehicle.getYRot(partialTick);
    }

    /**
     * Puts the entity's place on the model over the entity, and a body with no wheel on the ground.
     */
    @Override
    public void adjustRenderPose(RenderPassInfo<EntityRenderState> pass) {
        super.adjustRenderPose(pass);
        bones.place(pass);
    }

    /**
     * Hides the parts that are not on and turns the wheels. The ghost pass runs this too and then
     * decides itself what shows.
     */
    @Override
    public void adjustModelBonesForRender(
            RenderPassInfo<EntityRenderState> pass, BoneSnapshots snapshots) {
        bones.pose(pass, snapshots);
    }

    /**
     * The entity's own box is small and stands at the seats: with it, a truck would vanish while
     * the camera sees only its deck.
     */
    @Override
    protected AABB getBoundingBoxForCulling(VehicleEntity vehicle) {
        return VehicleBones.cullingBox(
                vehicle.spec(),
                vehicle.variation(),
                vehicle.getX(),
                vehicle.getY(),
                vehicle.getZ());
    }
}
