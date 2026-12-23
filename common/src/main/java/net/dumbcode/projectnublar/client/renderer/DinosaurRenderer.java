package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.client.renderer.layer.LayerVertexColours;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.CullingMemory;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.entity.dinosaur.animation.IdleSway;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * Shared renderer for all dinosaur species, on GeckoLib 5 render states ({@link LivingEntityRenderState}: GeckoLib
 * creates it for every {@code LivingEntity}). Everything a frame needs is read from the animal in
 * {@link #addRenderData} into data tickets; the passes read only the tickets.
 *
 * <p>Size. The renderer scales the model by {@link Dinosaur#handScale()} in both size modes.
 * GeckoLib's {@code GeoEntityRenderer.scaleModelForRender} also multiplies by
 * {@code LivingEntityRenderState.scale}, which is {@code entity.getScale()} (the {@code SCALE}
 * attribute). With {@link Dinosaur#SCALE_MODE} true the hand scale holds only what the attribute
 * does not; with it false the attribute is 1 and the hand scale is the whole
 * {@link Dinosaur#scaleFactor()}. So nothing is scaled twice. GeckoLib 5 stores
 * {@code getAgeScale()} in {@code LivingEntityRenderState.ageScale} but no GeckoLib 5 render step
 * reads it, and this renderer does not extend vanilla's {@code LivingEntityRenderer}, so a baby's
 * model is not halved: growth is in the size ratio itself.
 *
 * <p>The shadow is vanilla's: a radius per species, times the size of the animal ({@link #getShadowRadius}).
 *
 * <p>Colour layers are {@link DinoColourLayer}s, built once per gender with the first animal of that gender. The
 * head look of GeckoLib 4 ({@code turnsHead}) was off for every species, so no bone pass turns the head.
 */
public class DinosaurRenderer extends GeoEntityRenderer<Dinosaur, LivingEntityRenderState> {
    /**
     * The animal is male (gender gene 2.0, as {@link Dinosaur#isMale()}); the base texture of every species and the
     * Brachiosaurus crests read it.
     */
    public static final DataTicket<Boolean> MALE = DataTicket.create("projectnublar_dinosaur_male", Boolean.class);
    /** The animal is dead: its death clip lays the body beside its position, where the shadow would be. */
    private static final DataTicket<Boolean> DEAD = DataTicket.create("projectnublar_dinosaur_dead", Boolean.class);
    /** Per colour layer, by its position in {@link Dinosaur#getLayers()}: its ARGB colour. */
    static final DataTicket<int[]> LAYER_COLOURS = DataTicket.create("projectnublar_dinosaur_layer_colours", int[].class);
    /** Per colour layer, by its position in {@link Dinosaur#getLayers()}: {@link DinoLayer#isVisibleFor}. */
    static final DataTicket<boolean[]> LAYER_VISIBLE = DataTicket.create("projectnublar_dinosaur_layer_visible", boolean[].class);
    /**
     * The vertex colours of the base pass at index 0 and of each colour layer at its position in
     * {@link Dinosaur#getLayers()} plus 1 ({@link Dinosaur#layerVertexColours}).
     */
    static final DataTicket<LayerVertexColours> RECOLOURS =
            DataTicket.create("projectnublar_dinosaur_recolours", LayerVertexColours.class);
    /** How the coloured layers draw this frame ({@link IrisHook#mode()}). */
    static final DataTicket<RecolourMode> RECOLOUR_MODE =
            DataTicket.create("projectnublar_dinosaur_recolour_mode", RecolourMode.class);
    /** The base pass draws with the recolour render type: {@link #addRenderData} gave it a recolour. */
    private static final DataTicket<Boolean> BASE_RECOLOURED =
            DataTicket.create("projectnublar_dinosaur_base_recoloured", Boolean.class);
    private static final DataTicket<Float> HAND_SCALE =
            DataTicket.create("projectnublar_dinosaur_hand_scale", Float.class);
    private static final DataTicket<Matrix4f> EGG_CLIMB =
            DataTicket.create("projectnublar_dinosaur_egg_climb", Matrix4f.class);
    /**
     * The colour of a pass that has no layer colour, for the display animal of a carcass that has darkened: white
     * times {@link CarcassEntity#brightness}. No data for every other animal.
     */
    private static final DataTicket<Integer> DARK_WHITE =
            DataTicket.create("projectnublar_dinosaur_dark_white", Integer.class);
    /** The value of {@link #DARK_WHITE} for each tint step, 0 to 3, boxed once. */
    private static final List<Integer> DARK_WHITES = List.of(darkWhite(0), darkWhite(1), darkWhite(2), darkWhite(3));
    private static final DataTicket<Boolean> GROUP_LEADER = DataTicket.create("projectnublar_dinosaur_group_leader", Boolean.class);

    private static final Identifier LEADER_CROWN = Identifier.fromNamespaceAndPath(Constants.MODID,"textures/misc/leader_crown.png");
    private static final float CROWN_SIZE = 0.6F;
    private static final float CROWN_GAP = 0.5F;
    /** The culling box is the model's bind-pose bounds plus 25 %, for poses that reach further. */
    private static final float CULLING_MARGIN = 1.25F;
    /**
     * The first bone of each gender's crest chain in the Brachiosaurus model ({@code crestMale1-4},
     * {@code crestFemale1, 2, 4, 5}); no other species model has gender bones.
     */
    private static final String MALE_CREST = "crestMale1";
    private static final String FEMALE_CREST = "crestFemale1";

    /** The red, green and blue of white. */
    private static final int WHITE_RGB = 0xFFFFFF;
    private static final int OPAQUE_ALPHA = 0xFF;

    /** The one colour of {@link #drawSolidBlack}, boxed once. */
    private static final Integer SOLID_BLACK = 0xFF000000;

    /** The colour layers of each gender are built (once, with the first animal of that gender). */
    private boolean maleLayersBuilt;
    private boolean femaleLayersBuilt;

    /**
     * A renderer for one species, drawing {@code model}.
     *
     * @param adultShadowRadius the radius of the shadow of an adult of the species' base height, in blocks
     */
    public DinosaurRenderer(EntityRendererProvider.Context context, GeoModel<Dinosaur> model, float adultShadowRadius) {
        super(context, model);
        this.shadowRadius = adultShadowRadius;
    }

    /**
     * Vanilla's product of the two scales ({@code LivingEntityRenderer}, {@code MobRenderer}). It is the size ratio in
     * both size modes ({@link Dinosaur#getAgeScale()}). A hatchling in its opening egg has no shadow, as the egg has
     * none. A dead animal and its carcass have none ({@link #DEAD}).
     */
    @Override
    protected float getShadowRadius(LivingEntityRenderState state) {
        if (state.getGeckolibData(EGG_CLIMB) != null || state.getGeckolibData(DEAD) != null) {
            return 0;
        }
        return super.getShadowRadius(state) * state.scale * state.ageScale;
    }

    @Override
    public void addRenderData(Dinosaur animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        boolean male = animatable.isMale();
        buildLayers(animatable, male);
        renderState.addGeckolibData(MALE, male);
        if (animatable.isDeadOrDying()) {
            renderState.addGeckolibData(DEAD, true);
        }
        renderState.addGeckolibData(HAND_SCALE, animatable.handScale());
        Matrix4f climb = animatable.eggClimbPose(partialTick);
        if (climb != null) {
            renderState.addGeckolibData(EGG_CLIMB, climb);
        }
        renderState.addGeckolibData(GROUP_LEADER, animatable.isGroupLeader());
        int tintStep = animatable.displayTintStep();
        if (tintStep > 0) {
            renderState.addGeckolibData(DARK_WHITE, DARK_WHITES.get(tintStep));
        }

        List<DinoLayer> layers = animatable.getLayers();
        int[] colours = new int[layers.size()];
        boolean[] visible = new boolean[layers.size()];
        for (int i = 0; i < colours.length; i++) {
            DinoLayer layer = layers.get(i);
            colours[i] = animatable.layerColor(i + 1, layer);
            visible[i] = layer.isVisibleFor(animatable);
        }
        renderState.addGeckolibData(LAYER_COLOURS, colours);
        renderState.addGeckolibData(LAYER_VISIBLE, visible);
        RecolourMode mode = IrisHook.mode();
        LayerVertexColours recolours = animatable.layerVertexColours(layers);
        renderState.addGeckolibData(RECOLOURS, recolours);
        renderState.addGeckolibData(RECOLOUR_MODE, mode);
        // An invisible animal draws as GeckoLib draws it, with vanilla's translucent or outline type.
        Integer baseRecolour = animatable.isInvisible() ? null : mode.vertexColour(recolours, 0);
        renderState.addGeckolibData(BASE_RECOLOURED, baseRecolour != null);
        if (baseRecolour != null) {
            // GeckoLib stored getRenderColor before this method; the recolour, boxed once per
            // change of the colours, replaces it.
            renderState.addGeckolibData(DataTickets.RENDER_COLOR, baseRecolour);
        }

        // TODO(BUG): writes the {@code DINOSAUR_HEAD_POS} synched entity data from the client
        // render thread.
        getGeoModel().getBakedModel(getGeoModel().getModelResource(renderState)).getBone("head").ifPresent(head -> {
            Vec3 worldpos = animatable.position().add(head.pivotX(), head.pivotY(), head.pivotZ());
            animatable.getEntityData().set(Dinosaur.DINOSAUR_HEAD_POS, worldpos.toVector3f());
        });
    }

    /**
     * Makes a render state that this renderer extracted draw the whole animal solid black, with no
     * texture colour and no colour layer: the Sequencer Edit tab's preview of an animal with too
     * little DNA (F1.5 Task 17). Three values of the state, and no shader pass (D309): the base
     * pass's vertex colour is black, so every texel is black and the outline stays the model's;
     * the base pass draws with GeckoLib's render type, not the recolour one, which reads the vertex
     * colour as a recolour; and no colour layer draws. Call it after the state is extracted and
     * before it is drawn. Allocates nothing.
     *
     * @param state the extracted render state of a dinosaur
     */
    public static void drawSolidBlack(LivingEntityRenderState state) {
        state.addGeckolibData(DataTickets.RENDER_COLOR, SOLID_BLACK);
        state.addGeckolibData(BASE_RECOLOURED, Boolean.FALSE);
        boolean[] visible = state.getGeckolibData(LAYER_VISIBLE);
        if (visible != null) {
            // The array is new in each extraction: only this frame's state sees the change.
            Arrays.fill(visible, false);
        }
    }

    /**
     * Adds a colour layer per {@link DinoLayer} of {@code animal}'s gender the first time that gender is seen.
     * {@link DinoLayer#getRenderRequirement()} is read here, once, with this first animal of that gender.
     */
    private void buildLayers(Dinosaur animal, boolean male) {
        if (male ? maleLayersBuilt : femaleLayersBuilt) {
            return;
        }
        List<DinoLayer> layers = animal.getLayers();
        int[] drawRanks = DinoLayer.drawOrder(layers);
        for (int i = 0; i < layers.size(); i++) {
            DinoLayer layer = layers.get(i);
            if (layer.getRenderRequirement().apply(animal)) {
                withRenderLayer(new DinoColourLayer(this, male, i, drawRanks[i], layer,
                        layer.getTextureLocation(animal)));
            }
        }
        if (male) {
            maleLayersBuilt = true;
        } else {
            femaleLayersBuilt = true;
        }
    }

    /**
     * The box vanilla tests against the view (after inflating it by 0.5): the hitbox, grown to hold the drawn model.
     * The hitbox alone sits at the feet, so a Brachiosaurus vanished while the camera saw only its head or tail. The
     * model's bind-pose bounds ({@link Dinosaur#modelBounds()}) are scaled by the render scale
     * ({@link Dinosaur#scaleFactor()}, in both size modes) and by {@link #CULLING_MARGIN}. Turning culling off instead
     * would draw every dinosaur behind the camera too, which costs too much on player hardware. This runs for every
     * dinosaur every frame, so the model box is built straight from the two numbers.
     *
     * <p>Sodium does not test a box above 204,800 cubic blocks against the visible sections, so the
     * animal would lose its occlusion culling. A box that is not finite is replaced by vanilla or
     * passes always. For both, {@link CullingMemory#choose} gives the box of the tick before, and
     * after that the hitbox. The log names each such species once per species sync.
     */
    @Override
    protected AABB getBoundingBoxForCulling(Dinosaur entity) {
        return cullingBox(entity, entity, super.getBoundingBoxForCulling(entity));
    }

    /**
     * The culling box of an entity that draws as a dinosaur (see {@link #getBoundingBoxForCulling}). The margin also
     * holds the last frame of every {@code dead} clip: a lying body reaches at most a tenth further than a standing
     * one.
     *
     * @param animal  the animal that is drawn
     * @param body    the entity in the world: the animal itself, or the carcass that draws it
     * @param vanilla the box that vanilla uses for {@code body}
     */
    static AABB cullingBox(Dinosaur animal, Entity body, AABB vanilla) {
        EntityDimensions bounds = animal.modelBounds();
        float scale = animal.scaleFactor() * CULLING_MARGIN;
        double half = bounds.width() * scale / 2;
        double top = bounds.height() * scale;
        AABB model = new AABB(body.getX() - half, body.getY(), body.getZ() - half,
                body.getX() + half, body.getY() + top, body.getZ() + half);
        AABB wanted = vanilla.minmax(model);
        AABB box = animal.cullingMemory().choose(wanted, vanilla, body.tickCount);
        if (box != wanted) {
            reportBrokenBox(animal, body, wanted);
        }
        return box;
    }

    private static void reportBrokenBox(Dinosaur animal, Entity body, AABB box) {
        Identifier species = EntityType.getKey(animal.getType());
        if (CullingMemory.firstReport(species)) {
            Constants.LOG.warn("Culling box of {} (entity {}) is not finite or too large: {}."
                    + " Its last good box or its hitbox is used.", species, body.getId(), box);
        }
    }

    /**
     * Gives the display animal of a carcass its look at a tint step: every colour of it is darker, and its layer
     * colours have less saturation. The layer colours change in the genome ({@link CarcassEntity#displayGenome}),
     * where both recolour paths and {@link Dinosaur#layerColor} read them; {@link #submitRenderTasks} darkens the
     * passes that have none. Call it when the step changes, not in each frame.
     *
     * @param display the display animal
     * @param carcass its carcass
     * @param step    the tint step, 0 (fresh) to 3
     */
    static void setTint(Dinosaur display, CarcassEntity carcass, int step) {
        display.setDisplayTintStep(step);
        display.setDinoData(carcass.displayGenome(step));
    }

    private static int darkWhite(int tintStep) {
        return ARGB.gray(CarcassEntity.brightness(tintStep));
    }

    /**
     * Every pass of the model goes through here. A white pass has no layer colour, so on a darkened carcass it draws
     * in the dark white of its tint step. The other passes have their darker colour already ({@link #setTint}): from
     * step 1 none of them is white, and a packed recolour never is.
     */
    @Override
    public void submitRenderTasks(RenderPassInfo<LivingEntityRenderState> renderPassInfo,
            OrderedSubmitNodeCollector renderTasks, @Nullable RenderType renderType) {
        LivingEntityRenderState state = renderPassInfo.renderState();
        Integer darkWhite = state.getGeckolibData(DARK_WHITE);
        Integer colour = darkWhite == null ? null : state.getGeckolibData(DataTickets.RENDER_COLOR);
        if (colour == null || (colour & WHITE_RGB) != WHITE_RGB) {
            super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
            return;
        }
        if (ARGB.alpha(colour) == OPAQUE_ALPHA) {
            state.addGeckolibData(DataTickets.RENDER_COLOR, darkWhite);
        } else {
            // An invisible animal is faint: the alpha of the pass stays. Only this case makes a new value.
            state.addGeckolibData(DataTickets.RENDER_COLOR, ARGB.color(ARGB.alpha(colour), darkWhite));
        }
        super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
        state.addGeckolibData(DataTickets.RENDER_COLOR, colour);
    }

    /**
     * No roll: the {@code dead} clip lays the animal down itself. GeckoLib's default tips the body
     * by 90 degrees.
     */
    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0;
    }

    /**
     * Scales by {@link Dinosaur#handScale()} on top of GeckoLib's own entity scale (see the class
     * note).
     */
    @Override
    public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, float widthScale, float heightScale) {
        // Both size modes must leave the climb's block offsets alone.
        Matrix4f climb = renderPassInfo.getGeckolibData(EGG_CLIMB);
        if (climb != null) {
            renderPassInfo.poseStack().mulPose(climb);
        }
        float factor = renderPassInfo.getGeckolibData(HAND_SCALE);
        super.scaleModelForRender(renderPassInfo, widthScale * factor, heightScale * factor);
    }

    /**
     * Shows only the animal's own gender's crest: the Brachiosaurus model carries both, and without this every
     * Brachiosaurus drew the two on top of each other (on 1.20.1 too).
     *
     * <p>Then adds the always-on breathing sway ({@link IdleSway}, fix P12a) to the bones the species' model has, after
     * GeckoLib applied the keyframed animations, so the sway shows under every animation. A dead animal does not
     * sway. The time is the one Molang's {@code query.life_time} uses for this animal (GeckoLib 5
     * {@code AnimationProcessor.extractControllerStates}: {@code getAnimatableAge()} minus the manager's
     * {@code getFirstRenderTick()}, in ticks), so the sway runs in step with the file's {@code misc.idle}. GeckoLib
     * turns a Bedrock rotation into model space by negating x and y, so the angles are negated to match
     * {@code misc.idle}. The snapshots are new for every render pass, so adding to them does not build up.
     */
    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        boolean male = renderPassInfo.getGeckolibData(MALE);
        setHidden(snapshots, MALE_CREST, !male);
        setHidden(snapshots, FEMALE_CREST, male);
        if (renderPassInfo.getGeckolibData(DataTickets.IS_DEAD_OR_DYING)) {
            return;
        }
        LivingEntityRenderState state = renderPassInfo.renderState();
        AnimatableManager<?> manager = state.getGeckolibData(DataTickets.ANIMATABLE_MANAGER);
        double seconds = (state.getAnimatableAge() - manager.getFirstRenderTick()) / AnimationChoice.TICKS_PER_SECOND;
        for (int i = 0; i < IdleSway.BONE_COUNT; i++) {
            int bone = i;
            snapshots.ifPresent(IdleSway.bone(bone), snapshot -> {
                snapshot.setRotX(snapshot.getRotX() - (float) Math.toRadians(IdleSway.pitchDegrees(bone, seconds)));
                snapshot.setRotY(snapshot.getRotY() - (float) Math.toRadians(IdleSway.yawDegrees(bone, seconds)));
            });
        }
    }

    /** Hides or shows a bone and its children, as GeckoLib 4's {@code GeoBone.setHidden} did. */
    private static void setHidden(BoneSnapshots snapshots, String bone, boolean hidden) {
        snapshots.ifPresent(bone, snapshot -> snapshot.skipRender(hidden).skipChildrenRender(hidden));
    }

    @Override
    public void submit(LivingEntityRenderState renderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(renderState, poseStack, submitNodeCollector, camera);
        if (renderState.getGeckolibData(GROUP_LEADER)) {
            submitLeaderCrown(renderState, poseStack, submitNodeCollector, camera);
        }
    }

    /** A crown facing the camera just above the hitbox, at full brightness so it reads at night too. */
    private static void submitLeaderCrown(LivingEntityRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, renderState.boundingBoxHeight + CROWN_GAP + CROWN_SIZE / 2F, 0.0F);
        poseStack.mulPose(camera.orientation);
        // On 26.2 the camera rotation turns the quad's front to the viewer with +x to the right, as vanilla's XP orb
        // uses it, so no flip: the 1.20.1 x flip now shows the back, which the text render type culls.
        poseStack.scale(CROWN_SIZE, CROWN_SIZE, CROWN_SIZE);
        collector.submitCustomGeometry(poseStack, RenderTypes.text(LEADER_CROWN), (pose, consumer) -> {
            crownVertex(consumer, pose, -0.5F, -0.5F, 0F, 1F);
            crownVertex(consumer, pose, 0.5F, -0.5F, 1F, 1F);
            crownVertex(consumer, pose, 0.5F, 0.5F, 1F, 0F);
            crownVertex(consumer, pose, -0.5F, 0.5F, 0F, 0F);
        });
        poseStack.popPose();
    }

    private static void crownVertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0F).setColor(255, 255, 255, 255).setUv(u, v).setLight(LightCoordsUtil.FULL_BRIGHT);
    }

    /**
     * The base pass colour: the animal's layer 0 colour, as on 1.20.1, with GeckoLib's alpha
     * ({@link LayerVertexColours#baseColour}): a screen shows the alpha of the base pass. When the
     * base pass draws recoloured (F1.5 Task 8c), {@link #addRenderData} replaces it with the packed
     * recolour.
     */
    @Override
    public int getRenderColor(Dinosaur animatable, Void relatedObject, float partialTick) {
        int geckoLibColour = super.getRenderColor(animatable, relatedObject, partialTick);
        return LayerVertexColours.baseColour(animatable.layerColor(0, null), geckoLibColour);
    }

    /**
     * The base pass draws with the recolour render type when {@link #addRenderData} gave it a recolour (its grey
     * mask while a shader pack draws, {@link RecolourMode#PACK_TINT}); else as GeckoLib draws it.
     */
    @Override
    public @Nullable RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        if (renderState.getOrDefaultGeckolibData(BASE_RECOLOURED, false)) {
            return renderState.getGeckolibData(RECOLOUR_MODE) == RecolourMode.PACK_TINT
                    ? RecolourRenderTypes.cutoutMask(texture)
                    : RecolourRenderTypes.cutout(texture);
        }
        return super.getRenderType(renderState, texture);
    }

    @Override
    public float getMotionAnimThreshold(Dinosaur animatable) {
        return 0.005f;
    }
}
