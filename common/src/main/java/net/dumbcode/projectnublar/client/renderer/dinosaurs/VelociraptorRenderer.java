package net.dumbcode.projectnublar.client.renderer.dinosaurs;

import com.geckolib.model.GeoModel;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Velociraptor renderer; the adult-scale offset now lives on the entity ({@code adultScaleOffset}). */
public class VelociraptorRenderer extends DinosaurRenderer {
    /** 0.6 times the width of the body with its legs, 0.67 blocks. */
    private static final float SHADOW_RADIUS = 0.4F;

    /** The Velociraptor renderer, drawing {@code model}. */
    public VelociraptorRenderer(EntityRendererProvider.Context renderManager, GeoModel<Dinosaur> model) {
        super(renderManager, model, SHADOW_RADIUS);
    }
}
