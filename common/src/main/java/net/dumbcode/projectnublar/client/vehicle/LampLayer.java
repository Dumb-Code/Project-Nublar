package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The glow of the lamps of a vehicle, bright also in full darkness: the headlights, the red rear
 * lamps, brighter while the driver brakes, and the white lamps in reverse. Each is one more pass of
 * the model with the part of its texture that glows. A lamp that is off has no pass.
 */
final class LampLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    /** The headlights are on, and with them the rear lamps. */
    static final int LIGHTS = 1;

    /** The driver brakes. */
    static final int BRAKES = 2;

    /** The vehicle rolls backward. */
    static final int REVERSE = 4;

    /** The lamps that are on. */
    static final DataTicket<Integer> LAMPS =
            DataTicket.create("projectnublar_vehicle_lamps", Integer.class);

    /** After the paint and the ghost of a part. */
    private static final int LAMP_ORDER = 4;

    private static final Integer ALL_OFF = 0;

    private static final Integer FULL = ARGB.white(1.0F);

    /** The rear lamps while the lights are on and the driver does not brake. */
    private static final Integer WEAK = ARGB.white(0.52F);

    /** The render types of the glowing parts of the texture, one per variation. */
    private final List<RenderType> head;

    private final List<RenderType> tail;

    /** Empty for a vehicle that has no reverse lamp. */
    private final List<RenderType> reverse;

    LampLayer(GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer, VehicleKind kind) {
        super(renderer);
        head = glow(kind, "_lamps_head");
        tail = glow(kind, "_lamps_tail");
        reverse = kind == VehicleKind.JEEP ? glow(kind, "_lamps_reverse") : List.of();
    }

    private static List<RenderType> glow(VehicleKind kind, String ending) {
        return VehicleGeoModel.textures(kind, ending).stream().map(RenderTypes::eyes).toList();
    }

    /**
     * Returns which lamps of a vehicle are on: {@link #LIGHTS}, {@link #BRAKES} and {@link
     * #REVERSE}. The local driver's own brake and reverse lamps follow his car with no way to the
     * server and back.
     *
     * @param vehicle the vehicle
     */
    static int lampsOf(VehicleEntity vehicle) {
        boolean own = vehicle.isLocalInstanceAuthoritative();
        boolean brakes = own ? vehicle.car().braking : vehicle.flag(CarModel.BRAKING);
        boolean backward = own ? vehicle.car().speed < 0.0 : vehicle.flag(CarModel.REVERSE);
        return (vehicle.flag(VehicleEntity.LIGHTS) ? LIGHTS : 0)
                | (brakes ? BRAKES : 0)
                | (backward ? REVERSE : 0);
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        state.addGeckolibData(LAMPS, lampsOf(vehicle));
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector renderTasks) {
        int lamps = pass.getOrDefaultGeckolibData(LAMPS, ALL_OFF);
        if (lamps == 0 || !pass.willRender()) {
            return;
        }
        boolean lights = (lamps & LIGHTS) != 0;
        boolean brakes = (lamps & BRAKES) != 0;
        if (lights) {
            glow(pass, renderTasks, head, FULL);
        }
        if (lights || brakes) {
            glow(pass, renderTasks, tail, brakes ? FULL : WEAK);
        }
        if ((lamps & REVERSE) != 0 && !reverse.isEmpty()) {
            glow(pass, renderTasks, reverse, FULL);
        }
    }

    private void glow(
            RenderPassInfo<EntityRenderState> pass,
            SubmitNodeCollector renderTasks,
            List<RenderType> types,
            Integer strength) {
        VehicleDyeLayer.submitInColour(
                renderer,
                pass,
                renderTasks.order(LAMP_ORDER),
                VehicleGeoModel.ofVariation(types, pass.renderState()),
                strength);
    }
}
