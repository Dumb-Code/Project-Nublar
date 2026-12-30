package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.bake.SkinHoles;
import net.dumbcode.projectnublar.client.renderer.detail.CarriedAnimals;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderCounts;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.CullingMemory;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.dinosaur.RenderKeys;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.entity.dinosaur.animation.RestartableAnimationController;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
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
 * <p>Each animal draws in one pass with one texture: its layers, laid in its colours into one finished skin
 * ({@link SkinLooks}). So the vertex colour never holds a layer colour. Over it come the few bones with closed
 * eyelids ({@link DinoEyelidLayer}) and with shining eyes or glow marks ({@link DinoGlowLayer}), and the outline of the
 * Glowing effect. The head look of GeckoLib 4 ({@code turnsHead}) was off for every species, so no bone pass turns the
 * head.
 *
 * <p>A far animal takes a new pose only in some of the frames, and does not sway ({@link FarPose}).
 *
 * <p>The bones are posed on other threads, after {@link #submit} ({@link PosedBody}). So all code that poses bones
 * ({@link CodeBones#pose}) reads the data tickets and what the animal remembers of its pose, and nothing else: no
 * entity, no level, no field that the render thread changes. GeckoLib's own listeners for the place of a bone hear
 * nothing.
 */
public class DinosaurRenderer extends GeoEntityRenderer<Dinosaur, LivingEntityRenderState> {
    /** The animal is male (gender gene 2.0, as {@link Dinosaur#isMale()}); the Brachiosaurus crests read it. */
    public static final DataTicket<Boolean> MALE = DataTicket.create("projectnublar_dinosaur_male", Boolean.class);
    /** The name of the model that the texture of the animal is painted for ({@link SkinLooks#modelOf}). */
    public static final DataTicket<Identifier> MODEL =
            DataTicket.create("projectnublar_dinosaur_model", Identifier.class);
    /** The one texture of the animal in this frame: its finished skin, or what stands in for it. */
    public static final DataTicket<Identifier> TEXTURE =
            DataTicket.create("projectnublar_dinosaur_texture", Identifier.class);
    /** The animal is dead: its death clip lays the body beside its position, where the shadow would be. */
    private static final DataTicket<Boolean> DEAD = DataTicket.create("projectnublar_dinosaur_dead", Boolean.class);
    private static final DataTicket<Float> HAND_SCALE =
            DataTicket.create("projectnublar_dinosaur_hand_scale", Float.class);
    private static final DataTicket<Matrix4f> EGG_CLIMB =
            DataTicket.create("projectnublar_dinosaur_egg_climb", Matrix4f.class);
    private static final DataTicket<Boolean> GROUP_LEADER = DataTicket.create("projectnublar_dinosaur_group_leader", Boolean.class);
    /** The height of the whole body, in blocks: the movement box of a tall animal ends below its back. */
    private static final DataTicket<Float> BODY_HEIGHT =
            DataTicket.create("projectnublar_dinosaur_body_height", Float.class);

    /** How far the drawn body can reach from the position of the animal, in blocks. */
    private static final DataTicket<Float> REACH = DataTicket.create("projectnublar_dinosaur_reach", Float.class);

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

    /** The one colour of {@link #drawSolidBlack}, boxed once. */
    private static final Integer SOLID_BLACK = 0xFF000000;

    /**
     * The bones that this renderer needs, for each model that an animal of the species drew. The game makes new
     * renderers at a resource reload, so no old model stays here.
     */
    private final Map<BakedGeoModel, CodeBones> bonesByModel = new Reference2ObjectOpenHashMap<>();

    /** Submits the body of an animal, and its outline while it glows. */
    private final Outline outline = new Outline(this::submitBody);

    /** The cubes of the bones that this renderer drew, as {@link CubeMesh} holds them. */
    private final CubeMeshes meshes = new CubeMeshes();

    /** The animal that is submitted now. */
    private final PosedBody.Submitted submitted = new PosedBody.Submitted();

    /** Poses an animal from its clips, or as in its last pose while it is far away. */
    private final FarPose farPose = new FarPose(super::applyAnimationControllers);

    /**
     * A renderer for one species, drawing {@code model}.
     *
     * @param adultShadowRadius the radius of the shadow of an adult of the species' base height, in blocks
     */
    public DinosaurRenderer(EntityRendererProvider.Context context, GeoModel<Dinosaur> model, float adultShadowRadius) {
        super(context, model);
        this.shadowRadius = adultShadowRadius;
        withRenderLayer(new DinoEyelidLayer(this));
        withRenderLayer(new DinoGlowLayer(this));
    }

    /** A tall animal is as bright as its brightest part ({@link TallLight}), not as the one block at its eyes. */
    @Override
    protected int getSkyLightLevel(Dinosaur animal, BlockPos pos) {
        return TallLight.skyLight(animal);
    }

    @Override
    protected int getBlockLightLevel(Dinosaur animal, BlockPos pos) {
        // Vanilla draws a burning animal at full block light.
        return animal.isOnFire() ? super.getBlockLightLevel(animal, pos) : TallLight.blockLight(animal);
    }

    /**
     * The crosshair rests on a part of the body, not on the animal, where the body reaches out of the movement box
     * ({@link DinosaurPart}). The name of the animal shows then too.
     */
    @Override
    public boolean shouldShowName(Dinosaur animal, double distanceToCameraSq) {
        Entity aimedAt = this.entityRenderDispatcher.crosshairPickEntity;
        if (!(aimedAt instanceof DinosaurPart part) || part.getParent() != animal) {
            return super.shouldShowName(animal, distanceToCameraSq);
        }
        this.entityRenderDispatcher.crosshairPickEntity = animal;
        try {
            return super.shouldShowName(animal, distanceToCameraSq);
        } finally {
            this.entityRenderDispatcher.crosshairPickEntity = aimedAt;
        }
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
        // GeckoLib takes the state of the clips after this method, so new clips start in this frame.
        animatable.restartClipsIfModelChanged();
        renderState.addGeckolibData(MODEL, SkinLooks.modelOf(animatable));
        renderState.addGeckolibData(TEXTURE, DebugFlags.skipDinoColourLayers
                ? SkinLooks.baseFileOf(animatable)
                : SkinLooks.skinOf(animatable, FrameCount.now()));
        renderState.addGeckolibData(MALE, animatable.isMale());
        if (animatable.isDeadOrDying()) {
            renderState.addGeckolibData(DEAD, true);
        }
        renderState.addGeckolibData(HAND_SCALE, animatable.drawnHandScale());
        Matrix4f climb = animatable.eggClimbPose(partialTick);
        if (climb != null) {
            renderState.addGeckolibData(EGG_CLIMB, climb);
        }
        boolean leads = animatable.isGroupLeader();
        renderState.addGeckolibData(GROUP_LEADER, leads);
        if (leads) {
            renderState.addGeckolibData(BODY_HEIGHT, animatable.drawnBodyHeight());
        }
        renderState.addGeckolibData(REACH, animatable.drawnReach(
                reach(animatable.modelBounds(), animatable.scaleFactor() * CULLING_MARGIN)));
        addMaskedPasses(animatable, renderState);
        addPose(animatable, renderState);
        CarriedAnimals.draw(animatable, renderState, partialTick);
    }

    /**
     * Decides whether the animal takes a new pose in this frame, and tells its clips when it comes back into view. Its
     * size is the body box of its species at its size ratio in both size modes, never the live box.
     */
    private void addPose(Dinosaur animal, LivingEntityRenderState state) {
        DrawnSkin drawn = animal.drawnSkin();
        FarPose.decide(drawn, animal.getId(), Math.sqrt(state.distanceToCameraSq),
                this.entityRenderDispatcher.camera.getFov(),
                FarPose.largestSide(animal.adultBodyBox(), BodyMass.sizeRatio(animal)),
                state.ageInTicks, FrameCount.now());
        state.addGeckolibData(FarPose.DRAWN, drawn);
        if (drawn.view() == DrawnSkin.View.BACK) {
            state.addGeckolibData(RestartableAnimationController.BACK_IN_VIEW, true);
        }
    }

    /**
     * Notes what the animal draws over its skin in this frame: its glow marks, its eyes when they shine, and its closed
     * eyelids at rest. The eyelids of an animal that shows a pigment condition are in its skin.
     */
    private static void addMaskedPasses(Dinosaur animal, LivingEntityRenderState state) {
        GlowMasks.Pass marks = GlowMasks.glowMarks(animal);
        if (marks != null) {
            state.addGeckolibData(DinoGlowLayer.GLOW_MARKS, marks);
        }
        GlowMasks.Pass eyes = GlowMasks.eyeshine(animal);
        if (eyes != null && DinoGlowLayer.eyesShine(animal.getId(), animal.isResting(), animal.isDeadOrDying(),
                TallLight.atHead(animal))) {
            state.addGeckolibData(DinoGlowLayer.EYESHINE, eyes);
        }
        if (animal.isResting() && !animal.showsPigmentCondition()) {
            GlowMasks.Pass lids = GlowMasks.eyelids(animal);
            if (lids != null) {
                state.addGeckolibData(DinoEyelidLayer.EYELIDS, lids);
            }
        }
    }

    /**
     * Makes a render state that this renderer extracted draw the whole animal solid black: the Sequencer Edit tab's
     * preview of an animal with too little DNA (F1.5 Task 17). The vertex colour is black, so every texel is black and
     * the outline stays the model's; no shader pass is needed (D309). Call it after the state is extracted and before
     * it is drawn. Allocates nothing.
     *
     * @param state the extracted render state of a dinosaur
     */
    public static void drawSolidBlack(LivingEntityRenderState state) {
        state.addGeckolibData(DataTickets.RENDER_COLOR, SOLID_BLACK);
    }

    /**
     * The box vanilla tests against the view (after inflating it by 0.5): the hitbox, grown to hold the drawn model.
     * The hitbox alone sits at the feet, so a Brachiosaurus vanished while the camera saw only its head or tail. The
     * model's bind-pose bounds ({@link Dinosaur#modelBounds()}) are scaled by the render scale
     * ({@link Dinosaur#scaleFactor()}, in both size modes) and by {@link #CULLING_MARGIN}. Turning culling off instead
     * would draw every dinosaur behind the camera too, which costs too much on player hardware. This runs for every
     * dinosaur every frame, so the one box that it makes is built straight from the numbers.
     *
     * <p>Sodium does not test a box above 204,800 cubic blocks against the visible sections, so the
     * animal would lose its occlusion culling. A box that is not finite is replaced by vanilla or
     * passes always. For both, {@link CullingMemory#choose} gives the box of the tick before, and
     * after that the hitbox. The log names each such species once per resource reload.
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
     * @param vanilla the box that vanilla uses for {@code body}; the model stands in its middle, also while a vehicle
     *                carries the animal and the box is where the animal is drawn
     */
    static AABB cullingBox(Dinosaur animal, Entity body, AABB vanilla) {
        EntityDimensions bounds = animal.modelBounds();
        float scale = animal.scaleFactor() * CULLING_MARGIN;
        double half = bounds.width() * scale / 2;
        double top = bounds.height() * scale;
        AABB wanted = CullingMemory.around(vanilla, (vanilla.minX + vanilla.maxX) / 2, vanilla.minY,
                (vanilla.minZ + vanilla.maxZ) / 2, half, top);
        AABB box = animal.cullingMemory().choose(wanted, vanilla, body.tickCount);
        if (box != wanted) {
            // The path is a text that exists, so a repeated notice makes no garbage.
            RenderNotices.once(RenderNotices.Reason.CULLING_FALLBACK, EntityType.getKey(animal.getType()).getPath());
        }
        return box;
    }

    /**
     * Gives the display animal of a carcass its look at a tint step. The skin of the animal follows the step
     * ({@link SkinLooks}), and its layer colours change in the genome ({@link CarcassEntity#displayGenome}). Call it
     * when the step changes, not in each frame.
     *
     * @param display the display animal
     * @param carcass its carcass
     * @param step    the tint step, 0 (fresh) to 3
     */
    static void setTint(Dinosaur display, CarcassEntity carcass, int step) {
        display.setDisplayTintStep(step);
        display.setDinoData(carcass.displayGenome(step));
    }

    /** Draws the body, and once more its outline while the Glowing effect shows ({@link Outline}). */
    @Override
    public void submitRenderTasks(RenderPassInfo<LivingEntityRenderState> renderPassInfo,
            OrderedSubmitNodeCollector renderTasks, @Nullable RenderType renderType) {
        this.outline.submitWithBody(renderPassInfo, renderTasks, renderType);
    }

    /** The cubes of the bones that this renderer drew. The layers over the body must draw the same ones. */
    CubeMeshes meshes() {
        return this.meshes;
    }

    /** The animal that is submitted now, with its bones in place; null when GeckoLib must pose it. */
    @Nullable PosedBody posedBody() {
        return this.submitted.body();
    }

    /** Draws the body once, with {@link CubeMesh} in place of GeckoLib's own slower way. */
    private void submitBody(RenderPassInfo<LivingEntityRenderState> pass, OrderedSubmitNodeCollector tasks,
            @Nullable RenderType type) {
        if (type == null || pass.model().isMissingno()) {
            super.submitRenderTasks(pass, tasks, type);
            return;
        }
        CodeBones bones = bonesOf(pass.model());
        PosedBody body = this.submitted.body();
        if (body == null && bones.drawn() != null) {
            body = PosedBody.of(bones.drawn(), pass, bones, pass.getGeckolibData(FarPose.DRAWN),
                    pass.packedLight(), pass.packedOverlay(), pass.renderColor());
            this.submitted.use(body);
            BitSet solid = solidSides(pass, bones.drawn());
            if (solid != null) {
                body.hideSides(solid);
            }
        }
        MaskedPass.submit(pass, tasks, type, this.meshes, body, null,
                pass.packedLight(), pass.packedOverlay(), pass.renderColor());
    }

    /** The sides of the body that nobody sees while they point away from the camera, or null to draw every side. */
    private static @Nullable BitSet solidSides(RenderPassInfo<LivingEntityRenderState> pass, DrawnBones bones) {
        LivingEntityRenderState state = pass.renderState();
        // An invisible animal that a team mate sees is faint: its far sides show through.
        if (DebugFlags.drawHiddenSides || state.isInvisible
                || RenderSystem.getProjectionType() != ProjectionType.PERSPECTIVE
                || !PosedBody.isSeenFromOutside(pass.poseStack().last().pose(), state.distanceToCameraSq,
                        pass.getGeckolibData(REACH))) {
            return null;
        }
        SkinHoles holes = SkinBaker.get().holesOf(pass.getGeckolibData(TEXTURE));
        return holes == null ? null : holes.solidSidesOf(bones);
    }

    /** From the position of an animal to the farthest corner of the box round its model, in blocks. */
    private static float reach(EntityDimensions bounds, float scale) {
        float half = bounds.width() / 2;
        return Mth.sqrt(2 * half * half + bounds.height() * bounds.height()) * scale;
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

    /** From the clips, or as in the last pose of a far animal ({@link FarPose#pose}). */
    @Override
    public void applyAnimationControllers(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        this.farPose.pose(renderPassInfo, bonesOf(renderPassInfo.model()).all(), snapshots);
    }

    /**
     * Shows only the animal's own gender's crest: the Brachiosaurus model carries both, and without this every
     * Brachiosaurus drew the two on top of each other (on 1.20.1 too).
     *
     * <p>Then adds the always-on breathing sway ({@link ThroatBones#sway}, fix P12a) to the bones the species' model
     * has, after GeckoLib applied the keyframed animations, so the sway shows under every animation. A dead animal does
     * not sway, and a far one does not either. The time is the one Molang's {@code query.life_time} uses for this animal
     * (GeckoLib 5 {@code AnimationProcessor.extractControllerStates}: {@code getAnimatableAge()} minus the manager's
     * {@code getFirstRenderTick()}, in ticks), so the sway runs in step with the file's {@code misc.idle}. The
     * snapshots are new for every render pass, so adding to them does not build up.
     */
    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        adjust(renderPassInfo, bonesOf(renderPassInfo.model()), snapshots);
    }

    private static void adjust(RenderPassInfo<LivingEntityRenderState> renderPassInfo, CodeBones bones,
            BoneSnapshots snapshots) {
        boolean male = renderPassInfo.getGeckolibData(MALE);
        setHidden(snapshots, bones.maleCrest(), !male);
        setHidden(snapshots, bones.femaleCrest(), male);
        float strength = renderPassInfo.getGeckolibData(FarPose.DRAWN).swayStrength();
        if (strength == 0 || renderPassInfo.getGeckolibData(DataTickets.IS_DEAD_OR_DYING)) {
            return;
        }
        LivingEntityRenderState state = renderPassInfo.renderState();
        AnimatableManager<?> manager = state.getGeckolibData(DataTickets.ANIMATABLE_MANAGER);
        // getAnimatableAge gives the same number, but makes an object for it in each frame.
        double seconds = (state.ageInTicks - manager.getFirstRenderTick()) / AnimationChoice.TICKS_PER_SECOND;
        bones.throats().sway(snapshots, seconds, strength);
    }

    private CodeBones bonesOf(BakedGeoModel model) {
        CodeBones bones = this.bonesByModel.get(model);
        if (bones == null) {
            bones = CodeBones.of(model, this.meshes, this.farPose);
            this.bonesByModel.put(model, bones);
        }
        return bones;
    }

    /** Hides or shows a bone and its children, as GeckoLib 4's {@code GeoBone.setHidden} did. */
    private static void setHidden(BoneSnapshots snapshots, @Nullable GeoBone bone, boolean hidden) {
        if (bone != null) {
            snapshots.get(bone).skipRender(hidden).skipChildrenRender(hidden);
        }
    }

    /**
     * The bones of one model, looked up once, because each animal needs them in each frame. It poses them too, for
     * every animal of the model.
     *
     * @param drawn       the bones with their cubes, or null when the model has a bone with no plain cubes
     * @param all         every bone, in the order of the stored poses
     * @param maleCrest   the first bone of the male crest, or null
     * @param femaleCrest the first bone of the female crest, or null
     * @param throats     the bones that code turns
     * @param farPose     poses them from the clips of an animal
     */
    private record CodeBones(@Nullable DrawnBones drawn, List<GeoBone> all, @Nullable GeoBone maleCrest,
            @Nullable GeoBone femaleCrest, ThroatBones throats, FarPose farPose) implements PosedBody.Poser {
        private static CodeBones of(BakedGeoModel model, CubeMeshes meshes, FarPose farPose) {
            Map<String, GeoBone> bones = model.boneLookup().get();
            return new CodeBones(DrawnBones.ofAnimal(model, meshes), List.copyOf(bones.values()), bones.get(MALE_CREST),
                    bones.get(FEMALE_CREST), ThroatBones.of(model), farPose);
        }

        /** Poses the bones of an animal: its clips, and then what code adds. Any thread: see the renderer. */
        @Override
        public void pose(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
            this.farPose.pose(pass, this.all, snapshots);
            adjust(pass, this, snapshots);
        }
    }

    @Override
    public void submit(LivingEntityRenderState renderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        RenderCounts.count(FrameCount.now(), renderState.getGeckolibData(FarPose.DRAWN), RenderKeys.renderCounts());
        PosedBody around = this.submitted.begin();
        try {
            super.submit(renderState, poseStack, submitNodeCollector, camera);
        } finally {
            // The layers and the outline are done with the render state now.
            this.submitted.end(around);
        }
        // A crown would show where an animal is that this player cannot see.
        if (renderState.getGeckolibData(GROUP_LEADER) && !renderState.isInvisibleToPlayer) {
            submitLeaderCrown(renderState, poseStack, submitNodeCollector, camera);
        }
    }

    /** A crown facing the camera just above the body, at full brightness so it reads at night too. */
    private static void submitLeaderCrown(LivingEntityRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, renderState.getGeckolibData(BODY_HEIGHT) + CROWN_GAP + CROWN_SIZE / 2F, 0.0F);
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

    @Override
    public float getMotionAnimThreshold(Dinosaur animatable) {
        return 0.005f;
    }
}
