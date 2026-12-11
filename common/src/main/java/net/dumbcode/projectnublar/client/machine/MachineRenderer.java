package net.dumbcode.projectnublar.client.machine;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.ModelProperties;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The base of every framework machine's block entity renderer. A machine package extends it once,
 * gives it its {@link MachineLook} and registers it for its master's block entity type.
 * <p>
 * <b>When it draws.</b> The model while the master's block state has {@link MachineBlock#ANIMATED}
 * true: while the machine is unfinished, while it works, while it is dark and for a short time
 * after. Otherwise the block model draws the machine like any block. When {@code ANIMATED} turns
 * false, the model draws on for {@link #HANDOVER_TICKS} more game ticks, because the chunk
 * rebuild that brings the block model back runs later on another thread; without the overlap the
 * machine would vanish for a frame or two. When {@code ANIMATED} turns true, the model draws at
 * once while the old chunk mesh still holds the block model until its rebuild, so the two
 * overlap and nothing vanishes. The two looks match (below), so an overlap shows nothing.
 * Within {@code NublarConfig.machineRendererViewDistance()} blocks of the camera the model moves
 * ({@link #addPoseData}, {@link #poseBones}); farther away it draws in its rest pose, with no pose
 * data and no bone moves, so a far machine stays in view and costs little. The texture follows
 * the dark state at any distance.
 * <p>
 * <b>One brightness.</b> The model is lit as the game lights the machine's idle block model,
 * through {@link BlockFaceLighting}: each face gets the level's block face shade (in the
 * Overworld 1.0 up, 0.8 north and south, 0.6 east and west, 0.5 down) and the light of the cell
 * next to the master cell on its side, and the entity shader's own directional light is turned
 * off. A renderer cannot give ambient occlusion, so every machine package's idle block model sets
 * {@code "ambientocclusion": false} and keeps the default {@code "shade": true} on its faces; the
 * game then lights it flat, with the same shades and lights. A face of the block model that lies
 * inside the master cell (not on or past its sides) takes the master cell's own light in the
 * block model but its side's light here; that differs only next to a light source.
 * <p>
 * <b>Status panel.</b> Each machine that has all its parts and stands within
 * {@code status_display.range} blocks of the camera shows its {@link StatusDisplay} above it
 * while {@code status_display.enabled} is on, whether or not it is {@code ANIMATED}. An
 * unfinished machine shows none. A machine that shows neither the model nor the panel stops the
 * renderer at its first check ({@link #shouldRender}); one that shows only the panel skips the
 * GeckoLib work ({@link #extractRenderState}).
 * <p>
 * <b>What it draws.</b> The look's GeckoLib model, turned to the machine's facing, with the bones
 * of every part that is not placed hidden ({@code hiddenBones}) and the bones that
 * {@link #addHiddenBones} adds for upgrade looks. The hidden set of each machine is built again
 * only when the master's block state or a synced upgrade tier changes; the renderer keeps the
 * last state and tiers beside the set. The texture is the look's dark texture, when it has one,
 * while the machine is dark ({@code MachineBlockEntity.isDark()}) or has all its parts and no
 * power ({@code isPowered()} false), as the idle block model's unlit look; else its texture
 * ({@link #showsDarkTexture}). No machine clip exists: a subclass moves bones in code from synced
 * values such as {@code MachineBlockEntity.progressFraction}, through {@link #addPoseData} and
 * {@link #poseBones}.
 * <p>
 * <b>Glow.</b> While the machine has all its parts, has power and is not dark, and its look has a
 * glow mask ({@link MachineLook#glowMask}; the rule is {@link #glows}), the renderer draws the
 * model a second time with the mask, after the model, the vanilla emissive way: full brightness
 * whatever the light, no light given to the world, no shader and no bloom (D355). The mask's
 * pixels keep the face shades of the model, as the idle block model's glow faces keep theirs
 * ({@code "light_emission": 15}); the idle block model shows them while the master's
 * {@code MachineBlock.POWERED} is true. The brightness of each frame comes from
 * {@link #glowBrightness}: 1 by default, a steady glow; a machine package overrides it to make
 * its glow pulse. It fades the mask over the texture ({@link #glowColour}); at 0 nothing more
 * draws. A look with no mask draws nothing more.
 * <p>
 * <b>Tint.</b> A renderer made with a tint mask (the parts that take a colour, as light greys;
 * every other pixel transparent), such as the Sequencer's dye mask, draws the model once more with
 * the mask, after the model and before the glow, in the model's own cutout render type and through
 * the same face lighting, with the vertex colour of {@link #tintColour}; the base gives none, and
 * {@link #NO_TINT} draws nothing more. The idle block model shows the same colour through its
 * block tint.
 * <p>
 * <b>Render box.</b> One box over the whole machine, from the geo model's visible bounds
 * ({@link MachineRenderBounds}, D413), joined with the status panel's box while the status
 * display is on. {@link #shouldRenderOffScreen} is true, so the game asks {@link #shouldRender}
 * for each machine each frame wherever it stands, and the {@code ANIMATED} check keeps an idle
 * machine free (T12, ruling D-j) unless it shows its status panel. A machine that draws is drawn
 * only while its box is in the camera's view: on NeoForge, {@link #getRenderBoundingBox}
 * overrides {@code IBlockEntityRendererExtension.getRenderBoundingBox} and the game tests the
 * box; Fabric has no box test, so {@link #shouldRender} tests it too, as vanilla tests an
 * entity's box against the view (F1.4b Task 15).
 * <p>
 * <b>Hooks.</b> At each frame that draws the model, the game calls {@link #addRenderData}, which
 * also takes the frame's face lights, calls {@link #tintColour} for a renderer with a tint mask
 * and {@link #glowBrightness} for a machine that glows, and then
 * {@link #adjustModelBonesForRender}, which hides the bones; {@link #submitRenderTasks} draws the
 * model through the face lighting, and {@link #applyRenderLayers} draws the tint and the glow.
 * Within the view distance the renderer also calls
 * {@link #addPoseData} after {@code addRenderData}, and {@code adjustModelBonesForRender} calls
 * {@link #poseBones} after it hides the bones. A rebuild of the hidden set calls
 * {@link #addHiddenBones}.
 * <p>
 * Client render thread only.
 *
 * @param <T> the machine's master block entity class
 */
public abstract class MachineRenderer<T extends MachineBlockEntity>
        extends GeoBlockRenderer<T, BlockEntityRenderState> {
    /** The bones to hide in this frame: the machine's cached hidden set. */
    private static final DataTicket<String[]> HIDDEN_BONES =
            DataTicket.create("projectnublar_machine_hidden_bones", String[].class);
    /** The texture of this frame: the look's texture or its dark texture. */
    private static final DataTicket<Identifier> TEXTURE =
            DataTicket.create("projectnublar_machine_texture", Identifier.class);
    /** Set in a frame that draws the model; a frame without it draws only the status panel. */
    private static final DataTicket<Boolean> DRAW_MODEL =
            DataTicket.create("projectnublar_machine_draw_model", Boolean.class);
    /**
     * Set in a frame whose machine is within the view distance, so its bones move; a frame
     * without it draws the model in its rest pose.
     */
    private static final DataTicket<Boolean> POSED =
            DataTicket.create("projectnublar_machine_posed", Boolean.class);
    /** The machine's face lighting, set for this frame, in a frame that draws the model. */
    private static final DataTicket<BlockFaceLighting> FACE_LIGHTING =
            DataTicket.create("projectnublar_machine_face_lighting", BlockFaceLighting.class);
    /** The machine's status panel, in a frame that shows it. */
    private static final DataTicket<StatusDisplay> STATUS =
            DataTicket.create("projectnublar_machine_status", StatusDisplay.class);
    /** The machine's glow colour, set for this frame, in a frame that draws the glow. */
    private static final DataTicket<Glow> GLOW =
            DataTicket.create("projectnublar_machine_glow", Glow.class);
    /** The machine's tint colour, set for this frame, in a frame that draws the tint. */
    private static final DataTicket<Tint> TINT =
            DataTicket.create("projectnublar_machine_tint", Tint.class);
    /** The brightness of a steady glow, the default of {@link #glowBrightness}: the full mask. */
    protected static final float STEADY_GLOW = 1.0F;
    /** The glow colour that draws no glow pass ({@link #glowColour}). */
    static final int NO_GLOW = 0;
    /** The tint colour that draws no tint pass, the default of {@link #tintColour}. */
    protected static final int NO_TINT = 0;
    /** The vertex colour that the glow pass multiplies the mask by: white, with no alpha. */
    private static final int GLOW_RGB = 0xFFFFFF;
    /**
     * The draw order of the tint pass: after the model (order 0), so the mask lies over the
     * texture that it colours.
     */
    private static final int TINT_ORDER = 1;
    /**
     * The draw order of the glow pass: after the model and the tint, so the mask lies over the
     * texture that it lights.
     */
    private static final int GLOW_ORDER = 2;
    /** No bone to hide. */
    private static final String[] NO_BONES = new String[0];
    /**
     * The game ticks that the model draws on after {@code ANIMATED} turns false, while the chunk
     * rebuild brings the block model back.
     */
    private static final int HANDOVER_TICKS = 2;
    /** The handover end of a machine that has not drawn its model since it loaded. */
    private static final long NO_HANDOVER = Long.MIN_VALUE;
    /**
     * The box of a model with no visible bounds: the game draws the machine whatever the camera
     * faces. NeoForge reads a box with six infinite sides as its own {@code AABB.INFINITE}.
     */
    private static final AABB EVERYWHERE = new AABB(Double.NEGATIVE_INFINITY,
            Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY,
            Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    private final MachineLook look;
    /** The glow pass's render type, made once from the look's mask; null for a look with none. */
    private final @Nullable RenderType glowRenderType;
    /** The tint pass's render type, made once from the tint mask; null for a renderer with none. */
    private final @Nullable RenderType tintRenderType;
    /** The font of the status panels' text. */
    private final Font font;
    /**
     * What this renderer keeps for each machine between frames. The keys are weak, so a block
     * entity that its level drops leaves the map; block entities compare by identity.
     */
    private final Map<T, MachineView> views = new WeakHashMap<>();
    /** True once the missing visible bounds of the model have been logged. */
    private boolean warnedNoBounds;

    /**
     * Makes the renderer of one machine type.
     *
     * @param context the renderer context that the game gives
     * @param look    the machine's model and textures
     */
    protected MachineRenderer(BlockEntityRendererProvider.Context context, MachineLook look) {
        this(context, look, null);
    }

    /**
     * Makes the renderer of one machine type whose model takes a colour on some parts: a tint
     * mask, drawn over the model with the colour of {@link #tintColour} in each frame.
     *
     * @param context  the renderer context that the game gives
     * @param look     the machine's model and textures
     * @param tintMask the tint mask file, such as
     *                 {@code projectnublar:textures/block/sequencer_dye_mask.png}: the parts that
     *                 take the colour as greys, every other pixel transparent, the size of the
     *                 texture; null for none
     */
    protected MachineRenderer(BlockEntityRendererProvider.Context context, MachineLook look,
            @Nullable Identifier tintMask) {
        super(context, new LookModel<>(look));
        this.look = look;
        Identifier mask = look.glowMask();
        this.glowRenderType = mask == null ? null : RenderTypes.entityTranslucentEmissive(mask);
        // The model's own render type (GeckoLib's default), so the mask lies on the same faces.
        this.tintRenderType = tintMask == null ? null : RenderTypes.entityCutout(tintMask);
        this.font = context.font();
    }

    /**
     * Returns the bones of the parts that are not placed: the bone of each part of the list whose
     * bit is not set in the mask. Bits for parts that the list does not have are ignored.
     *
     * @param parts     the machine's parts, in part order
     * @param partsMask the placed parts, one bit per part index
     * @return a new set, which the caller may change
     */
    static Set<String> hiddenBones(List<MachinePart> parts, int partsMask) {
        Set<String> hidden = new HashSet<>();
        for (int part = 0; part < parts.size(); part++) {
            if ((partsMask & (1 << part)) == 0) {
                hidden.add(parts.get(part).bone());
            }
        }
        return hidden;
    }

    /**
     * Adds the bones that the machine's upgrades hide, such as the tanks of a tier that is not
     * installed. The renderer calls it only when it builds the hidden set again, that is when the
     * master's block state or a synced upgrade tier ({@code machine.tier(i)}) changes, so what it
     * adds must depend on those alone. The set already holds the bones of the parts that are not
     * placed. The base adds nothing.
     *
     * @param machine the machine
     * @param hidden  the bones to hide; add to it
     */
    protected void addHiddenBones(T machine, Set<String> hidden) {
    }

    /**
     * Stores in the render state what {@link #poseBones} needs from the machine in this frame,
     * such as the share of a run that is done
     * ({@code machine.progressFraction(task, gameTime, partialTick)}). The renderer calls it for
     * each frame that draws the machine within the view distance; a farther machine draws in its
     * rest pose. The base stores nothing.
     *
     * @param machine     the machine
     * @param renderState the render state of this frame
     * @param partialTick the part of the next tick that has passed, 0 to 1
     */
    protected void addPoseData(T machine, BlockEntityRenderState renderState, float partialTick) {
    }

    /**
     * Moves bones in code for this frame, after the bones that the machine does not show are
     * hidden. It reads what {@link #addPoseData} stored ({@code pass.getGeckolibData}). The
     * renderer calls it only for a machine within the view distance. The base moves nothing.
     *
     * @param pass      this frame's render pass
     * @param snapshots the bones' snapshots of this frame
     */
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
    }

    /**
     * Returns how bright the glow mask shows in this frame: 1 shows the whole mask, a lower value
     * fades it over the texture, 0 or less shows none. The renderer calls it for each frame that
     * draws the model of a machine that glows ({@link #glows}). A pulse reads synced values and
     * the level's game time, as {@link #addPoseData} does, so every client shows the same glow;
     * it runs on each frame, so it makes no objects. The base returns {@link #STEADY_GLOW}: a
     * steady glow.
     *
     * @param machine     the machine
     * @param partialTick the part of the next tick that has passed, 0 to 1
     * @return the brightness, 0 to 1; a value outside is clamped
     */
    protected float glowBrightness(T machine, float partialTick) {
        return STEADY_GLOW;
    }

    /**
     * Returns the vertex colour of the tint pass in this frame, ARGB: the tint mask is drawn over
     * the model with it, so its RGB colours the mask's greys. {@link #NO_TINT} draws no pass. The
     * renderer calls it for each frame that draws the model, when it was made with a tint mask;
     * it runs on each frame, so it makes no objects. The base returns {@link #NO_TINT}.
     *
     * @param machine     the machine
     * @param darkTexture whether the model shows the look's dark texture in this frame
     *                    ({@link #showsDarkTexture})
     * @return the colour, or {@link #NO_TINT}
     */
    protected int tintColour(T machine, boolean darkTexture) {
        return NO_TINT;
    }

    /**
     * Returns true when a machine's model shows its glow mask: its look has one, and the machine
     * has all its parts, has power and is not dark. It is the lit look of the idle block model;
     * without power the machine shows neither.
     *
     * @param hasMask   whether the look has a glow mask
     * @param assembled whether the machine has all its parts
     * @param powered   the machine's powered flag ({@code MachineBlockEntity.isPowered()})
     * @param dark      the machine's dark flag ({@code MachineBlockEntity.isDark()})
     * @return true when the glow pass draws
     */
    static boolean glows(boolean hasMask, boolean assembled, boolean powered, boolean dark) {
        return hasMask && assembled && powered && !dark;
    }

    /**
     * Returns true when a machine's model shows the look's dark texture: while it is dark, and
     * while it has all its parts and no power, as the idle block model's unlit look does. An
     * unfinished machine keeps its texture.
     *
     * @param assembled whether the machine has all its parts
     * @param powered   the machine's powered flag ({@code MachineBlockEntity.isPowered()})
     * @param dark      the machine's dark flag ({@code MachineBlockEntity.isDark()})
     * @return true for the dark texture
     */
    static boolean showsDarkTexture(boolean assembled, boolean powered, boolean dark) {
        return dark || (assembled && !powered);
    }

    /**
     * Returns the vertex colour of the glow pass at a brightness: white, with the brightness,
     * clamped to 0 to 1, as its alpha, so the emissive mask fades over the texture below it.
     * Returns {@link #NO_GLOW}, which draws no pass, when the alpha would be 0, for NaN too.
     *
     * @param brightness the glow's brightness ({@link #glowBrightness})
     * @return the colour, or {@link #NO_GLOW}
     */
    static int glowColour(float brightness) {
        // Written as "not above 0" so that NaN draws nothing too.
        if (!(brightness > 0.0F)) {
            return NO_GLOW;
        }
        int alpha = ARGB.as8BitChannel(Math.min(brightness, STEADY_GLOW));
        return alpha == 0 ? NO_GLOW : ARGB.color(alpha, GLOW_RGB);
    }

    /**
     * Stores the machine's hidden bones, texture and face lights for this frame, its tint colour
     * when it has one, and its glow colour when it glows. While {@code ANIMATED} is true it also
     * moves the end of the handover to {@link #HANDOVER_TICKS} ticks from now.
     */
    @Override
    public final void addRenderData(T machine, @Nullable Void relatedObject,
            BlockEntityRenderState renderState, float partialTick) {
        MachineView view = view(machine);
        renderState.addGeckolibData(HIDDEN_BONES, view.hiddenBones);
        boolean dark = machine.isDark();
        boolean assembled = machine.isAssembled();
        boolean powered = machine.isPowered();
        boolean darkTexture = showsDarkTexture(assembled, powered, dark);
        renderState.addGeckolibData(TEXTURE, texture(darkTexture));
        if (this.tintRenderType != null) {
            int tint = tintColour(machine, darkTexture);
            if (tint != NO_TINT) {
                view.tint.colour = tint;
                renderState.addGeckolibData(TINT, view.tint);
            }
        }
        if (glows(this.glowRenderType != null, assembled, powered, dark)) {
            int colour = glowColour(glowBrightness(machine, partialTick));
            if (colour != NO_GLOW) {
                view.glow.colour = colour;
                renderState.addGeckolibData(GLOW, view.glow);
            }
        }
        Level level = machine.getLevel();
        if (level == null) {
            return;
        }
        long gameTime = level.getGameTime();
        if (isAnimated(machine)) {
            view.handoverEnd = gameTime + HANDOVER_TICKS;
        }
        if (level instanceof BlockAndTintGetter blocks) {
            view.lighting.sample(blocks, machine.getBlockPos(), machine.getBlockState(),
                    gameTime);
            renderState.addGeckolibData(FACE_LIGHTING, view.lighting);
        }
    }

    /**
     * Draws the model as GeckoLib does, through the machine's {@link BlockFaceLighting}, so each
     * face has the shade and the light of the idle block model's face. A frame with no face
     * lighting (no client level) or a missing model draws as GeckoLib does.
     */
    @Override
    public final void submitRenderTasks(RenderPassInfo<BlockEntityRenderState> pass,
            OrderedSubmitNodeCollector tasks, @Nullable RenderType renderType) {
        BlockFaceLighting lighting = pass.getGeckolibData(FACE_LIGHTING);
        if (renderType == null || lighting == null || pass.model().isMissingno()) {
            super.submitRenderTasks(pass, tasks, renderType);
            return;
        }
        submitLit(pass, tasks, renderType, lighting, pass.renderColor());
    }

    /**
     * Draws GeckoLib's render layers (a machine renderer adds none), then, in a frame that took a
     * tint colour ({@link #addRenderData}), the model again with the tint mask in the model's
     * cutout render type, and in a frame that took a glow colour, the model again with the look's
     * glow mask in the vanilla emissive render type; each through the same face lighting, the
     * tint after the model and the glow after the tint.
     */
    @Override
    public final void applyRenderLayers(RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks) {
        super.applyRenderLayers(pass, tasks);
        BlockFaceLighting lighting = pass.getGeckolibData(FACE_LIGHTING);
        if (lighting == null || !pass.willRender() || pass.model().isMissingno()) {
            return;
        }
        Tint tint = pass.getGeckolibData(TINT);
        RenderType tintType = this.tintRenderType;
        if (tint != null && tintType != null) {
            submitLit(pass, tasks.order(TINT_ORDER), tintType, lighting, tint.colour);
        }
        Glow glow = pass.getGeckolibData(GLOW);
        RenderType glowType = this.glowRenderType;
        if (glow != null && glowType != null) {
            submitLit(pass, tasks.order(GLOW_ORDER), glowType, lighting, glow.colour);
        }
    }

    /**
     * Submits the model as GeckoLib draws it, through the machine's face lighting, in one render
     * type and with one vertex colour. The colour is read now, not when the geometry is drawn.
     */
    private static void submitLit(RenderPassInfo<BlockEntityRenderState> pass,
            OrderedSubmitNodeCollector tasks, RenderType renderType, BlockFaceLighting lighting,
            int colour) {
        int packedLight = pass.packedLight();
        int packedOverlay = pass.packedOverlay();
        tasks.submitCustomGeometry(pass.poseStack(), renderType, (pose, buffer) -> {
            PoseStack poseStack = pass.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            VertexConsumer lit = lighting.wrap(buffer);
            pass.renderPosed(() -> pass.model().render(pass, lit, packedLight, packedOverlay,
                    colour));
            poseStack.popPose();
        });
    }

    /**
     * Hides the bones of this frame's hidden set with their children, then, for a machine within
     * the view distance, calls {@link #poseBones}.
     */
    @Override
    public final void adjustModelBonesForRender(RenderPassInfo<BlockEntityRenderState> pass,
            BoneSnapshots snapshots) {
        for (String bone : pass.getOrDefaultGeckolibData(HIDDEN_BONES, NO_BONES)) {
            // GeckoLib's own lookup returns an Optional; a bone the model lacks has no snapshot.
            BoneSnapshot snapshot = snapshots.get(bone).orElse(null);
            if (snapshot != null) {
                snapshot.skipRender(true).skipChildrenRender(true);
            }
        }
        if (pass.getGeckolibData(POSED) != null) {
            poseBones(pass, snapshots);
        }
    }

    /**
     * Returns true while the machine draws its model ({@link #drawsModel}) or shows its status
     * panel ({@link StatusDisplay#visible}, measured from the master cell's centre), and its
     * render box ({@link #getRenderBoundingBox}) is in the camera's view.
     */
    @Override
    public final boolean shouldRender(T machine, Vec3 cameraPosition) {
        return (drawsModel(machine)
                || showsStatus(machine, machine.getBlockPos().distToCenterSqr(cameraPosition)))
                && isInView(getRenderBoundingBox(machine));
    }

    /**
     * Returns true when a render box is in the camera's view. Fabric draws a renderer whose
     * {@link #shouldRenderOffScreen} is true whatever the camera faces; NeoForge tests the box
     * before it asks {@link #shouldRender}, so there this test repeats it. The box with no
     * bounds is always in view, as NeoForge reads it, since vanilla's test is not reliable for
     * infinite sides.
     */
    private static boolean isInView(AABB box) {
        return box == EVERYWHERE
                || Minecraft.getInstance().gameRenderer.mainCamera().getCullFrustum()
                        .isVisible(box);
    }

    /**
     * Takes what this frame draws: the GeckoLib render data when the machine draws its model,
     * with its pose data ({@link #addPoseData}) only within the view distance, else only the
     * block's base data; and the status panel, updated, when it shows.
     */
    @Override
    public final void extractRenderState(T machine, BlockEntityRenderState renderState,
            float partialTick, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        double distanceSqr = machine.getBlockPos().distToCenterSqr(cameraPosition);
        if (drawsModel(machine)) {
            super.extractRenderState(machine, renderState, partialTick, cameraPosition,
                    breakProgress);
            renderState.addGeckolibData(DRAW_MODEL, Boolean.TRUE);
            if (isWithinViewDistance(distanceSqr)) {
                renderState.addGeckolibData(POSED, Boolean.TRUE);
                addPoseData(machine, renderState, partialTick);
            }
        } else {
            BlockEntityRenderState.extractBase(machine, renderState, breakProgress);
        }
        if (showsStatus(machine, distanceSqr)) {
            MachineView view = view(machine);
            StatusDisplay status = view.status;
            if (status.update(machine,
                    Objects.requireNonNull(machine.getLevel()).getGameTime())) {
                view.joinPanelBox(machine.getBlockPos());
            }
            renderState.addGeckolibData(STATUS, status);
        }
    }

    /** Draws the model when this frame took its data, then the status panel when it shows. */
    @Override
    public final void submit(BlockEntityRenderState renderState, PoseStack poseStack,
            SubmitNodeCollector collector, CameraRenderState camera) {
        if (renderState.hasGeckolibData(DRAW_MODEL)) {
            super.submit(renderState, poseStack, collector, camera);
        }
        StatusDisplay status = renderState.getGeckolibData(STATUS);
        if (status != null) {
            status.submit(poseStack, collector, camera);
        }
    }

    /**
     * Returns true while the master's block state has {@code ANIMATED} true, and for
     * {@link #HANDOVER_TICKS} game ticks after it turned false, at any distance; the block model
     * draws the machine at all other times.
     */
    private boolean drawsModel(T machine) {
        if (isAnimated(machine)) {
            return true;
        }
        MachineView view = this.views.get(machine);
        Level level = machine.getLevel();
        return view != null && level != null && level.getGameTime() <= view.handoverEnd;
    }

    /** Returns true while the master's block state has {@code ANIMATED} true. */
    private static boolean isAnimated(MachineBlockEntity machine) {
        return machine.getBlockState().getValueOrElse(MachineBlock.ANIMATED, Boolean.FALSE);
    }

    /**
     * Returns true when a machine this far from the camera (the master cell's centre) is within
     * {@link #getViewDistance()} blocks, so its model moves.
     */
    private boolean isWithinViewDistance(double distanceSqr) {
        double viewDistance = getViewDistance();
        return distanceSqr < viewDistance * viewDistance;
    }

    /**
     * Returns true when the machine, this far from the camera, shows its status panel: only a
     * machine with all its parts does.
     */
    private static boolean showsStatus(MachineBlockEntity machine, double distanceSqr) {
        return StatusDisplay.visible(distanceSqr, NublarConfig.statusDisplayRange(),
                NublarConfig.statusDisplayEnabled(), machine.isAssembled());
    }

    /**
     * Returns {@code machines.renderer_view_distance} of the client file, 48 blocks by default:
     * the distance within which a machine's model moves. Past it the model draws in its rest
     * pose.
     */
    @Override
    public final int getViewDistance() {
        return NublarConfig.machineRendererViewDistance();
    }

    /**
     * Returns true: the game asks {@link #shouldRender} for each machine each frame, not only for
     * machines whose master's chunk section is in view, because a machine reaches past its master
     * cell (T12, ruling D-j). {@link #shouldRender} tests the render box against the view.
     */
    @Override
    public final boolean shouldRenderOffScreen() {
        return true;
    }

    /**
     * Returns the machine's render box ({@link MachineRenderBounds}), built again only when the
     * master's block state changes; while {@code status_display.enabled} is on, the box joined
     * with the status panel's box ({@link StatusDisplay#bounds}), built again also when the
     * panel's size changes. NeoForge calls it each frame to test the box against the view; there
     * it overrides {@code IBlockEntityRendererExtension.getRenderBoundingBox}. Fabric's game never
     * calls it; {@link #shouldRender} calls it on both loaders. A model with no visible bounds
     * gives a box that is always in view, and one warning in the log.
     *
     * @param machine the machine
     * @return the box in world coordinates
     */
    public AABB getRenderBoundingBox(T machine) {
        MachineView view = view(machine);
        return NublarConfig.statusDisplayEnabled() ? view.boxWithPanel : view.box;
    }

    /** Returns the texture of a machine that shows the dark texture or not. */
    private Identifier texture(boolean dark) {
        Identifier darkTexture = this.look.darkTexture();
        return dark && darkTexture != null ? darkTexture : this.look.texture();
    }

    /** Returns the machine's view, built again first when its block state or a tier changed. */
    private MachineView view(T machine) {
        MachineView view = this.views.get(machine);
        if (view == null) {
            view = new MachineView(machine.definition(), this.font);
            this.views.put(machine, view);
        }
        BlockState state = machine.getBlockState();
        boolean tiersChanged = view.takeTiers(machine);
        if (tiersChanged || state != view.state) {
            rebuild(view, machine, state);
        }
        return view;
    }

    private void rebuild(MachineView view, T machine, BlockState state) {
        Set<String> hidden = hiddenBones(machine.definition().parts(),
                state.getValue(MachineBlock.PARTS));
        addHiddenBones(machine, hidden);
        view.hiddenBones = hidden.toArray(NO_BONES);
        Direction facing = state.getValue(MachineBlock.FACING);
        view.box = renderBox(machine.getBlockPos(), facing);
        view.status.place(machine.definition(), facing);
        view.joinPanelBox(machine.getBlockPos());
        view.state = state;
    }

    /** Returns the render box from the loaded geo model's visible bounds. */
    private AABB renderBox(BlockPos master, Direction facing) {
        ModelProperties properties =
                GeckoLibResources.getBakedModels().getModel(this.look.model()).properties();
        Float width = properties.visibleBoundsWidth();
        Float height = properties.visibleBoundsHeight();
        Vec3 offset = properties.visibleBoundsOffset();
        // Written as "not at least 0" so that NaN fails too.
        if (width == null || height == null || offset == null
                || !(width >= 0.0F && height >= 0.0F)) {
            if (!this.warnedNoBounds) {
                this.warnedNoBounds = true;
                Constants.LOG.warn("Machine model {} has no valid visible_bounds_width,"
                        + " visible_bounds_height and visible_bounds_offset; its machines draw"
                        + " whatever the camera faces", this.look.model());
            }
            return EVERYWHERE;
        }
        return MachineRenderBounds.box(master, facing, width, height, (float) offset.x,
                (float) offset.y, (float) offset.z);
    }

    /**
     * What a renderer keeps for one machine between frames: the last block state and synced
     * tiers, the hidden bones and render box built from them, the machine's status panel, its
     * face lighting, its tint and glow colours and the end of its handover.
     */
    private static final class MachineView {
        private final int[] tiers;
        private final StatusDisplay status;
        private final BlockFaceLighting lighting = new BlockFaceLighting();
        /** Set again in each frame that draws the tint, so a frame makes no object for it. */
        private final Tint tint = new Tint();
        /** Set again in each frame that draws the glow, so a frame makes no object for it. */
        private final Glow glow = new Glow();
        /** The last game tick at which the model draws after {@code ANIMATED} turned false. */
        private long handoverEnd = NO_HANDOVER;
        private @Nullable BlockState state;
        private String[] hiddenBones = NO_BONES;
        private AABB box = EVERYWHERE;
        /** {@link #box} joined with the status panel's box. */
        private AABB boxWithPanel = EVERYWHERE;

        MachineView(MachineDefinition definition, Font font) {
            this.tiers = new int[definition.upgrades().size()];
            this.status = new StatusDisplay(font, definition.taskCount());
        }

        /** Builds {@link #boxWithPanel} again from the box and the panel's place and size. */
        void joinPanelBox(BlockPos master) {
            this.boxWithPanel = this.box == EVERYWHERE ? EVERYWHERE
                    : this.box.minmax(this.status.bounds(master));
        }

        /** Takes the machine's synced tiers; returns true when one differs from the last. */
        boolean takeTiers(MachineBlockEntity machine) {
            boolean changed = false;
            for (int i = 0; i < this.tiers.length; i++) {
                int tier = machine.tier(i);
                if (tier != this.tiers[i]) {
                    this.tiers[i] = tier;
                    changed = true;
                }
            }
            return changed;
        }
    }

    /** One machine's glow colour in the frame being drawn ({@link #glowColour}). */
    private static final class Glow {
        private int colour = NO_GLOW;
    }

    /** One machine's tint colour in the frame being drawn ({@link #tintColour}). */
    private static final class Tint {
        private int colour = NO_TINT;
    }

    /**
     * The GeckoLib model of a {@link MachineLook}: its model file, and the texture that
     * {@link MachineRenderer#addRenderData} chose for the frame.
     */
    private static final class LookModel<M extends MachineBlockEntity> extends GeoModel<M> {
        private final MachineLook look;

        LookModel(MachineLook look) {
            this.look = Objects.requireNonNull(look, "look");
        }

        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            return this.look.model();
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            return renderState.getOrDefaultGeckolibData(TEXTURE, this.look.texture());
        }

        /**
         * Returns the model's id, as GeckoLib's defaulted models do. No machine clip exists and a
         * machine registers no animation controller, so GeckoLib never reads this file.
         */
        @Override
        public Identifier getAnimationResource(M machine) {
            return this.look.model();
        }
    }
}
