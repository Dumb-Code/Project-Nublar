package net.dumbcode.projectnublar.client.renderer.dinosaurs;

import com.geckolib.model.GeoModel;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Brachiosaurus renderer; the adult-scale offset now lives on the entity ({@code adultScaleOffset}). */
public class BrachiosaurusRenderer extends DinosaurRenderer {
    /** 0.6 times the width of the body with its legs, 2.37 blocks. */
    private static final float SHADOW_RADIUS = 1.4F;

    /** The Brachiosaurus renderer, drawing {@code model}. */
    public BrachiosaurusRenderer(EntityRendererProvider.Context renderManager, GeoModel<Dinosaur> model) {
        super(renderManager, model, SHADOW_RADIUS);
    }
}
