package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * The render types of the dinosaur layer recolour (F1.5 Task 8c, D587): vanilla's {@code
 * entity_cutout} and {@code entity_translucent}, with the shader {@code
 * projectnublar:core/dino_recolour} in place of {@code core/entity}. The shader reads the vertex
 * colour as a packed recolour ({@code LayerRecolour}), so these types draw only a layer that has a
 * rolled or player colour.
 *
 * <p>While a shader pack is in use, Iris draws both pipelines with the pack's own entity programs
 * ({@link IrisHook}), which multiply the texture by the vertex colour. The mask types then draw the
 * layer's grey mask ({@link RecolourMaskTexture}) in place of its texture, with the tint of {@code
 * RecolourMask}.
 *
 * <p>As GeckoLib 5.5.6's own emissive layer does ({@code AutoGlowingGeoLayer.EmissiveRenderType}):
 * a pipeline made once, and one render type per texture, kept. {@code RenderType.create} is opened
 * by the access transformer and access widener. The pipelines are not in vanilla's static list:
 * each back end compiles a pipeline the first time it draws one, and again after a resource reload.
 */
final class RecolourRenderTypes {
    private static final float ALPHA_CUTOUT = 0.1F;
    private static final Identifier SHADER = Constants.modLoc("core/dino_recolour");

    /** The base pass: as vanilla's {@code entity_cutout}. */
    static final RenderPipeline CUTOUT_PIPELINE = pipeline("pipeline/dino_recolour_cutout").build();

    /** A colour layer: as vanilla's {@code entity_translucent}. */
    static final RenderPipeline TRANSLUCENT_PIPELINE =
            pipeline("pipeline/dino_recolour_translucent")
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .build();

    private static final Function<Identifier, RenderType> CUTOUT =
            Util.memoize(texture ->
                    RenderType.create(
                            "projectnublar_dino_recolour_cutout",
                            setup(CUTOUT_PIPELINE, texture).createRenderSetup()));

    private static final Function<Identifier, RenderType> TRANSLUCENT =
            Util.memoize(texture ->
                    RenderType.create(
                            "projectnublar_dino_recolour_translucent",
                            setup(TRANSLUCENT_PIPELINE, texture)
                                    .sortOnUpload()
                                    .createRenderSetup()));

    /** The grey mask of each layer texture, registered the first time a pack draws it. */
    private static final Function<Identifier, Identifier> MASKS =
            Util.memoize(RecolourMaskTexture::register);

    private static final Function<Identifier, RenderType> CUTOUT_MASK =
            Util.memoize(texture -> CUTOUT.apply(MASKS.apply(texture)));

    private static final Function<Identifier, RenderType> TRANSLUCENT_MASK =
            Util.memoize(texture -> TRANSLUCENT.apply(MASKS.apply(texture)));

    private RecolourRenderTypes() {
        throw new AssertionError("No instances");
    }

    /** Returns the recolour render type of the base pass for {@code texture}. */
    static RenderType cutout(Identifier texture) {
        return CUTOUT.apply(texture);
    }

    /** Returns the recolour render type of a colour layer for {@code texture}. */
    static RenderType translucent(Identifier texture) {
        return TRANSLUCENT.apply(texture);
    }

    /**
     * Returns the base pass's render type while a shader pack draws: the grey mask of {@code
     * texture}. The first call for a texture loads its mask; render thread only.
     */
    static RenderType cutoutMask(Identifier texture) {
        return CUTOUT_MASK.apply(texture);
    }

    /**
     * Returns a colour layer's render type while a shader pack draws: the grey mask of {@code
     * texture}. The first call for a texture loads its mask; render thread only.
     */
    static RenderType translucentMask(Identifier texture) {
        return TRANSLUCENT_MASK.apply(texture);
    }

    /** Vanilla's entity snippet and the cutout defines, in vanilla's bind group order. */
    private static RenderPipeline.Builder pipeline(String location) {
        return RenderPipeline.builder()
                .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.LIGHTING)
                .withLocation(Constants.modLoc(location))
                .withVertexShader(SHADER)
                .withFragmentShader(SHADER)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withShaderDefine("ALPHA_CUTOUT", ALPHA_CUTOUT)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withCull(false);
    }

    /** Vanilla's entity render setup: the texture, the lightmap, the hurt overlay, the outline. */
    private static RenderSetup.RenderSetupBuilder setup(
            RenderPipeline pipeline, Identifier texture) {
        return RenderSetup.builder(pipeline)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .useOverlay()
                .affectsCrumbling()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
    }
}
