package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.minecraft.resources.Identifier;

/** The model and the texture of a vehicle: each variation has its own pair of files. */
final class VehicleGeoModel extends GeoModel<VehicleEntity> {
    private static final String FOLDER = "entity/vehicle/";

    private final List<Identifier> models;
    private final List<Identifier> textures;

    VehicleGeoModel(VehicleKind kind) {
        models = models(kind);
        textures = textures(kind, "");
    }

    /** Returns the file names of a kind, one per variation. */
    private static List<String> names(VehicleKind kind) {
        return switch (kind) {
            case JEEP -> List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open");
            case TRUCK -> List.of("truck_fmtv");
        };
    }

    /** Returns the model files of a kind, one per variation: the first one is of variation 1. */
    static List<Identifier> models(VehicleKind kind) {
        return names(kind).stream().map(name -> Constants.modLoc(FOLDER + name)).toList();
    }

    /**
     * Returns the textures of a kind, one per variation: the first one belongs to variation 1. A
     * mask of the texture has the same name with an ending.
     *
     * @param kind the kind of vehicle
     * @param ending the ending of the mask, as {@code _dye_body}; empty for the texture itself
     */
    static List<Identifier> textures(VehicleKind kind, String ending) {
        return names(kind).stream()
                .map(name -> Constants.modLoc("textures/" + FOLDER + name + ending + ".png"))
                .toList();
    }

    /**
     * Returns the ending of the masks of a zone: the pixels of the texture that take its dye.
     *
     * @param zone the zone
     */
    static String maskEnding(VehiclePaint.Zone zone) {
        return "_dye_" + zone.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return ofVariation(models, renderState);
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return ofVariation(textures, renderState);
    }

    /**
     * Returns the entry of a list that belongs to the variation of this frame.
     *
     * @param byVariation one entry per variation, the first one for variation 1
     * @param renderState the frame
     */
    static <T> T ofVariation(List<T> byVariation, GeoRenderState renderState) {
        return byVariation.get(renderState.getGeckolibData(VehicleRenderKeys.VARIATION) - 1);
    }

    /** GeckoLib asks for an id. No vehicle has a clip or a controller, so nothing loads it. */
    @Override
    public Identifier getAnimationResource(VehicleEntity vehicle) {
        return models.getFirst();
    }
}
