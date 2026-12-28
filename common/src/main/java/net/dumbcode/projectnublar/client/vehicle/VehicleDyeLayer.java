package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

/**
 * The paint of a vehicle: one more pass per dyed zone, with the grey mask of that zone in the
 * colour of the dye. The mask holds the shading of the painted pixels, so the artist's shading
 * stays. {@link VehiclePaint#has} tells which zones a model has.
 *
 * <p>The mask of the doors is a part of the mask of the body: with no dye of their own the doors
 * show the colour of the body.
 */
final class VehicleDyeLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    private static final int BODY_ORDER = 1;

    /**
     * The other zones share one order: no two of their masks have a pixel in common. The doors lie
     * on the body, so they come after it.
     */
    private static final int DETAILS_ORDER = 2;

    /** The colours of a vehicle with no dye. */
    private static final Integer NO_PAINT = 0;

    private static final Integer NO_PARTS = 0;

    private static final Integer WHITE = 0xFFFFFFFF;

    /** The colour of each dye, boxed once: the render state holds objects only. */
    private static final Map<DyeColor, Integer> COLOURS = colours();

    /**
     * The zones of this kind of vehicle, one list per variation: the first one is of variation 1.
     */
    private final List<List<Coat>> coats;

    VehicleDyeLayer(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer, VehicleKind kind) {
        super(renderer);
        coats =
                IntStream.rangeClosed(1, kind.spec().variationCount())
                        .mapToObj(variation -> coats(kind, variation))
                        .toList();
    }

    private static List<Coat> coats(VehicleKind kind, int variation) {
        return Arrays.stream(VehiclePaint.Zone.values())
                .filter(zone -> VehiclePaint.has(kind, variation, zone))
                .map(zone -> {
                    String ending = VehicleGeoModel.maskEnding(zone);
                    Identifier mask = VehicleGeoModel.textures(kind, ending).get(variation - 1);
                    return new Coat(
                            zone,
                            VehiclePaint.partsOf(kind, zone),
                            RenderTypes.entityCutout(mask),
                            zone == VehiclePaint.Zone.BODY ? BODY_ORDER : DETAILS_ORDER);
                })
                .toList();
    }

    /**
     * One zone of a model.
     *
     * @param zone the zone
     * @param parts the parts that show it; with all of them off a pass would draw nothing
     * @param mask the render type with its mask
     * @param order the order of its pass
     */
    private record Coat(VehiclePaint.Zone zone, int parts, RenderType mask, int order) {}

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
        int paint = pass.getOrDefaultGeckolibData(VehicleRenderKeys.PAINT, NO_PAINT);
        if (paint == 0 || !pass.willRender()) {
            return;
        }
        int parts = pass.getOrDefaultGeckolibData(VehicleRenderKeys.PARTS, NO_PARTS);
        for (Coat coat : VehicleGeoModel.ofVariation(coats, pass.renderState())) {
            DyeColor dye = VehiclePaint.colour(paint, coat.zone());
            if (dye != null && (parts & coat.parts()) != 0) {
                submitInColour(
                        renderer,
                        pass,
                        renderTasks.order(coat.order()),
                        coat.mask(),
                        COLOURS.get(dye));
            }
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
