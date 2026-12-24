package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * The paint of a vehicle: one more pass per dyed zone, with the grey mask of that zone in the
 * colour of the dye. The mask holds the shading of the painted pixels, so the artist's shading
 * stays. A Jeep has four zones: the body, the stripes, the number and the seats. A truck has two:
 * its camouflage and the seats.
 */
final class VehicleDyeLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    private static final int BODY_ORDER = 1;

    /** The other zones share one order: no two of their masks have a pixel in common. */
    private static final int DETAILS_ORDER = 2;

    /** The colours of a vehicle with no dye. */
    private static final Integer NO_PAINT = 0;

    private static final Integer NO_PARTS = 0;

    private static final Integer WHITE = 0xFFFFFFFF;

    /** The colour of each dye, boxed once: the render state holds objects only. */
    private static final Map<DyeColor, Integer> COLOURS = colours();

    /** The render types of the masks, one per variation. */
    private final List<RenderType> body;

    /** As {@link #body}; empty for a vehicle that has no stripes. */
    private final List<RenderType> stripes;

    /** As {@link #body}; empty for a vehicle that has no number. */
    private final List<RenderType> number;

    /** As {@link #body}. */
    private final List<RenderType> seats;

    /** The seats in the parts of a vehicle ({@link VehicleRenderKeys#PARTS}). */
    private final int seatsPart;

    VehicleDyeLayer(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer, VehicleKind kind) {
        super(renderer);
        body = masks(kind, "_dye_body");
        boolean jeep = kind == VehicleKind.JEEP;
        stripes = jeep ? masks(kind, "_dye_stripes") : List.of();
        number = jeep ? masks(kind, "_dye_number") : List.of();
        seats = masks(kind, "_dye_seats");
        seatsPart = 1 << kind.spec().seatsBit();
    }

    private static List<RenderType> masks(VehicleKind kind, String ending) {
        return VehicleGeoModel.textures(kind, ending).stream()
                .map(RenderTypes::entityCutout)
                .toList();
    }

    private static Map<DyeColor, Integer> colours() {
        Map<DyeColor, Integer> colours = new EnumMap<>(DyeColor.class);
        for (DyeColor dye : DyeColor.values()) {
            colours.put(dye, MachineDyeTint.bodyTint(dye, false, 1.0F));
        }
        return colours;
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector renderTasks) {
        MachineDye dye = pass.getGeckolibData(VehicleRenderKeys.DYE);
        if (!pass.willRender() || dye == null) {
            return;
        }
        paint(pass, renderTasks, BODY_ORDER, body, dye.body());
        paint(pass, renderTasks, DETAILS_ORDER, stripes, dye.glass());

        int paint = pass.getOrDefaultGeckolibData(VehicleRenderKeys.PAINT, NO_PAINT);
        paint(
                pass,
                renderTasks,
                DETAILS_ORDER,
                number,
                VehiclePaint.colour(paint, VehiclePaint.Zone.NUMBER));
        // The colour stays while the seats are off, but a pass would draw nothing then.
        int parts = pass.getOrDefaultGeckolibData(VehicleRenderKeys.PARTS, NO_PARTS);
        if ((parts & seatsPart) != 0) {
            paint(
                    pass,
                    renderTasks,
                    DETAILS_ORDER,
                    seats,
                    VehiclePaint.colour(paint, VehiclePaint.Zone.SEATS));
        }
    }

    /** Draws one zone in its dye: nothing with no dye, or when this kind has no such zone. */
    private void paint(
            RenderPassInfo<EntityRenderState> pass,
            SubmitNodeCollector renderTasks,
            int order,
            List<RenderType> masks,
            @Nullable DyeColor dye) {
        if (dye != null && !masks.isEmpty()) {
            RenderType mask = VehicleGeoModel.ofVariation(masks, pass.renderState());
            submitInColour(renderer, pass, renderTasks.order(order), mask, COLOURS.get(dye));
        }
    }

    /**
     * Draws a posed model once more, for a layer. GeckoLib takes the colour of a pass from the
     * render state at this call, so the colour goes in and out again here.
     *
     * @param renderer the renderer of the vehicle
     * @param pass the pass whose model and bones are drawn
     * @param tasks the collector, at the order of the layer
     * @param type the render type with the layer's texture
     * @param colour the colour that the texture is multiplied by, in ARGB
     */
    static void submitInColour(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer,
            RenderPassInfo<EntityRenderState> pass,
            OrderedSubmitNodeCollector tasks,
            RenderType type,
            Integer colour) {
        EntityRenderState state = pass.renderState();
        Integer before = state.getOrDefaultGeckolibData(DataTickets.RENDER_COLOR, WHITE);
        state.addGeckolibData(DataTickets.RENDER_COLOR, colour);
        renderer.submitRenderTasks(pass, tasks, type);
        state.addGeckolibData(DataTickets.RENDER_COLOR, before);
    }
}
