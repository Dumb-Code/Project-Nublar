package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.CubeMeshes;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The cubes that each pass of a vehicle draws. The body has all faces. A dye mask and the glow of a
 * lamp have only the faces that their texture paints: the headlights of a Jeep are on 7 of its
 * 1,302 faces, and at night each vehicle has two or three such passes.
 *
 * <p>Client render thread only.
 */
final class VehicleBodies {
    private static final List<String> LAMPS =
            List.of("_lamps_head", "_lamps_tail", "_lamps_reverse");

    private final CubeMeshes whole = new CubeMeshes();

    /** The passes that draw some faces, by their render type. The game has one for each texture. */
    private final Map<RenderType, CubeMeshes> parts = new IdentityHashMap<>();

    /**
     * Reads the textures of a kind of vehicle.
     *
     * @param resources the loaded resource packs
     * @param kind the kind of vehicle
     */
    VehicleBodies(ResourceManager resources, VehicleKind kind) {
        for (VehiclePaint.Zone zone : VehiclePaint.Zone.values()) {
            read(resources, kind, VehicleGeoModel.maskEnding(zone), RenderTypes::entityCutout);
        }
        for (String ending : LAMPS) {
            read(resources, kind, ending, RenderTypes::eyes);
        }
    }

    private void read(
            ResourceManager resources,
            VehicleKind kind,
            String ending,
            Function<Identifier, RenderType> type) {
        for (Identifier file : VehicleGeoModel.textures(kind, ending)) {
            // No vehicle has a mask for each zone, and a truck has no reverse lamp.
            resources
                    .getResource(file)
                    .ifPresent(texture -> {
                        try (InputStream stream = texture.open();
                                NativeImage image = NativeImage.read(stream)) {
                            var texels =
                                    Occupancy.of(
                                            image.getPixels(), image.getWidth(), image.getHeight());
                            parts.put(type.apply(file), new CubeMeshes(texels));
                        } catch (IOException e) {
                            // Its pass draws all faces, as it looks the same.
                            Constants.LOG.error("Cannot read the vehicle texture {}", file, e);
                        }
                    });
        }
    }

    /**
     * Returns the cubes of a pass.
     *
     * @param type the render type of the pass
     */
    CubeMeshes of(RenderType type) {
        return parts.getOrDefault(type, whole);
    }
}
