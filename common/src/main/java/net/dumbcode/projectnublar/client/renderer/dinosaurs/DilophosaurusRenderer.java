package net.dumbcode.projectnublar.client.renderer.dinosaurs;

import com.geckolib.model.GeoModel;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Dilophosaurus renderer; the adult-scale offset now lives on the entity ({@code adultScaleOffset}). */
public class DilophosaurusRenderer extends DinosaurRenderer {
    /** 0.6 times the width of the body with its legs, 0.92 blocks. */
    private static final float SHADOW_RADIUS = 0.55F;

    /** The Dilophosaurus renderer, drawing {@code model}. */
    public DilophosaurusRenderer(EntityRendererProvider.Context renderManager, GeoModel<Dinosaur> model) {
        super(renderManager, model, SHADOW_RADIUS);
    }
}
