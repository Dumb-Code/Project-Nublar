package net.dumbcode.projectnublar.client.machine;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.ModelProperties;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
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
 * true, including at rest when the plain model cannot show the dye. Otherwise the block model
 * draws the shell. When {@code ANIMATED} turns false, the renderer keeps drawing the shell
 * for {@link #HANDOVER_TICKS} game ticks while another thread rebuilds the section. When it
 * turns true, the renderer starts at once. The old mesh can still show the same solid and
 * cutout faces. Only the renderer draws translucent contents, even at rest.
 * Within {@code NublarConfig.machineRendererViewDistance()} blocks of the camera the model moves
 * ({@link #addPoseData}, {@link #poseBones}). Farther away the bones rest. A machine with
 * {@link #keepsDistantContents} still samples its screen and contents.
 * The texture follows the dark state at any distance.
 * <p>
 * <b>Face lighting.</b> Each face gets the level's block face shade (in the Overworld 1.0 up,
 * 0.8 north and south, 0.6 east and west, 0.5 down). The entity shader's own directional light
 * is turned off. Each machine's idle block model sets {@code "ambientocclusion": false} and
 * keeps {@code "shade": true} for the same flat shading. {@link BlockFaceLighting} follows
 * vanilla here too: an inset face takes the master cell's light and a boundary face the adjacent
 * cell's, so a machine keeps its brightness when the renderer takes over. It falls back to
 * available light when a solid block would black out the exposed part of the model.
 * <p>
 * <b>Status panel.</b> Each machine that has all its parts and stands within
 * {@code status_display.range} blocks of the camera shows its {@link StatusDisplay} above it
 * while {@code status_display.enabled} is on, whether or not it is {@code ANIMATED}. An
 * unfinished machine shows none. A machine that shows only the panel skips the GeckoLib work
 * ({@link #extractRenderState}).
 * <p>
 * <b>Mining.</b> Cracks cover the posed model when a player mines any cell. On an idle machine,
 * vanilla covers the master. Mining a part cell adds only the cracks in the rest pose.
 * <p>
 * <b>What it draws.</b> The look's GeckoLib model, turned to the machine's facing, with the bones
 * of every part that is not placed hidden ({@code hiddenBones}) and the bones that
 * {@link #addHiddenBones} adds for upgrade looks. The hidden set of each machine is built again
 * only when the master's block state or a synced upgrade tier changes; the renderer keeps the
 * last state and tiers beside the set. The texture is the look's dark texture, when it has one,
 * while the machine is unfinished, dark or without power, as the idle block model's unlit
 * look. Otherwise the machine shows its painted texture
 * ({@link #showsDarkTexture}). No machine clip exists: a subclass moves bones in code from synced
 * values such as {@code MachineBlockEntity.progressFraction}, through {@link #addPoseData} and
 * {@link #poseBones}.
 * <p>
 * <b>Glow.</b> An assembled machine with visible lamp light draws one mask from
 * {@link #glowMask}, even during a power fade. The mask replaces the normal glow when the
 * lights change shade. It draws at full brightness and gives no block light (D355). The mask's
 * pixels keep the face shades of the model, as the idle block model's glow faces keep theirs
 * ({@code "light_emission": 15}); the idle block model shows them while the master's
 * {@code MachineBlock.POWERED} is true. The brightness of each frame comes from
 * {@link #glowBrightness}: 1 by default, a steady glow; a machine package overrides it to make
 * its glow pulse. A renderer that supplies {@link #lightsOffTexture} shows unlit lamps under
 * the mask. On a power edge the dark housing overlays that texture before the tint, and the
 * housing, tint and glow use the powered share of the same {@link ScreenState}.
 * <p>
 * <b>Tint.</b> A renderer made with a tint mask (the parts that take a colour, as light greys;
 * every other pixel transparent), such as the Sequencer's dye mask, draws the model once more with
 * the mask, after the model and before the glow, in the model's own cutout render type and through
 * the same face lighting, with the vertex colour of {@link #tintColour}; the base gives none, and
 * {@link #NO_TINT} draws nothing more. A machine whose painted parts have more than one dye draws
 * the mask once for each dye ({@link DyePasses}), each time with only the bones of the parts that
 * have it ({@link PartBones}). During a housing fade the tint uses the translucent phase so it
 * stays on top.
 * <p>
 * <b>Ghost.</b> {@link #submitPartGhost} draws the parts that a click would place, see-through,
 * on the model of a machine that stands in no level. The bones of the parts that stand already
 * draw nothing there, and keep their turns for the bones below them.
 * <p>
 * <b>Render box.</b> One box over the whole machine, from the geo model's visible bounds
 * ({@link MachineRenderBounds}, D413), joined with the status panel's box while the status
 * display is in range. {@link #shouldRenderOffScreen} is true, so the game asks for a draw
 * for each machine each frame wherever it stands, and the {@code ANIMATED} check keeps an idle
 * machine free unless it shows contents, a status panel or cracks. A machine is drawn
 * only while its box is in the camera's view: on NeoForge, {@link #getRenderBoundingBox}
 * overrides {@code IBlockEntityRendererExtension.getRenderBoundingBox} and the game tests the
 * box; Fabric has no box test, so {@link #shouldRender} tests it too, as vanilla tests an
 * entity's box against the view (F1.4b Task 15).
 * <p>
 * <b>Hooks.</b> At each frame that draws the model, the game calls {@link #addRenderData}, which
 * also takes the frame's face lights and selects the textures and colours, and then
 * {@link #adjustModelBonesForRender}, which hides the bones; {@link #submitRenderTasks} draws the
 * model through the face lighting. {@link #applyRenderLayers} draws the other passes.
 * Models with moving parts or distant contents get {@link #addPoseData} after
 * {@code addRenderData}. Within the view distance, {@code adjustModelBonesForRender} calls
 * {@link #poseBones} after it hides the bones. A rebuild of the hidden set calls
 * {@link #addHiddenBones}.
 * <p>
 * Client render thread only.
 *
 * @param <T> the machine's master block entity class
 */
public abstract class MachineRenderer<T extends MachineBlockEntity>
        extends GeoBlockRenderer<T, BlockEntityRenderState> implements PartGhostRenderer<T> {
    /** The bones to hide in this frame: the machine's cached hidden set. */
    private static final DataTicket<String[]> HIDDEN_BONES =
            DataTicket.create("projectnublar_machine_hidden_bones", String[].class);
    /** The texture of this frame: the look's texture or its dark texture. */
    private static final DataTicket<Identifier> TEXTURE =
            DataTicket.create("projectnublar_machine_texture", Identifier.class);
    /** True for the full model, false for cracks alone, absent without a model pass. */
    private static final DataTicket<Boolean> DRAW_MODEL =
            DataTicket.create("projectnublar_machine_draw_model", Boolean.class);
    /**
     * True to move the bones. False keeps the screen and contents on a still model.
     * A frame without this ticket skips both hooks.
     */
    protected static final DataTicket<Boolean> POSED =
            DataTicket.create("projectnublar_machine_posed", Boolean.class);
    /** The view for the model passes, including a frame that draws only cracks. */
    private static final DataTicket<MachineView> LIT_VIEW =
            DataTicket.create("projectnublar_machine_lit_view", MachineView.class);
    /** The cached view, stepped only for full models. */
    protected static final DataTicket<ScreenState> SCREEN_STATE =
            DataTicket.create("projectnublar_machine_screen_state", ScreenState.class);
    /** Contents to draw without a posed model, also in a frame with only cracks or a panel. */
    private static final DataTicket<RestDraw> REST_DRAW =
            DataTicket.create("projectnublar_machine_rest_draw", RestDraw.class);
    /** The machine's status panel, in a frame that shows it. */
    private static final DataTicket<StatusDisplay> STATUS =
            DataTicket.create("projectnublar_machine_status", StatusDisplay.class);
    /** The look of a frame that draws only a ghost. */
    private static final DataTicket<Ghost> GHOST =
            DataTicket.create("projectnublar_machine_ghost", Ghost.class);
    /** The brightness of a steady glow, the default of {@link #glowBrightness}: the full mask. */
    protected static final float STEADY_GLOW = 1.0F;
    /** The glow colour that draws no glow pass ({@link #glowColour}). */
    static final int NO_GLOW = 0;
    /** The tint colour that draws no tint pass, the default of {@link #tintColour}. */
    protected static final int NO_TINT = 0;
    /** The vertex colour that the glow pass multiplies the mask by: white, with no alpha. */
    private static final int GLOW_RGB = 0xFFFFFF;
    /** The overlay keeps the colours of its own texture. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The housing fade covers the base model at order 0. */
    static final int HOUSING_ORDER = 1;
    static final int TINT_ORDER = 2;
    static final int SHADE_ORDER = 3;
    static final int GLOW_ORDER = 4;
    /** Screen pictures use up to five orders, starting here. */
    protected static final int SCREEN_ORDER = 5;
    /** See-through geometry inside the machine, after the closing line at {@code SCREEN_ORDER + 4}. */
    protected static final int INSIDE_ORDER = SCREEN_ORDER + 5;
    /** Glass draws over the inside of the machine. */
    protected static final int GLASS_ORDER = INSIDE_ORDER + 1;
    /** The glints draw over the dyed glass. */
    protected static final int GLINT_ORDER = GLASS_ORDER + 1;
    private static final int CRACK_ORDER = GLINT_ORDER + 1;
    /** Over every pass of the machine that stands. */
    private static final int GHOST_ORDER = CRACK_ORDER + 1;
    /** No bone to hide. */
    private static final String[] NO_BONES = new String[0];
    /**
     * Start value in game ticks. Keep drawing the shell while the section mesh rebuilds
     * after {@code ANIMATED} turns false.
     */
    private static final int HANDOVER_TICKS = 10;
    /** The share of its distance to the camera at which the model draws: vanilla's own step. */
    private static final float IN_FRONT_SCALE = 1 - 1 / 4096F;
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
    /** Each light shade uses a translucent overlay. */
    private final Map<Identifier, RenderType> shadeTypes = new HashMap<>();
    /** Glass needs a separate pipeline that leaves the depth buffer unchanged. */
    private final Map<Identifier, RenderType> glassTypes = new HashMap<>();
    /** A glow mask uses the emissive pipeline even if another pass uses the same file. */
    private final Map<Identifier, RenderType> glowTypes = new HashMap<>();
    /** The tint pass's render type, made once from the tint mask; null for a renderer with none. */
    private final @Nullable RenderType tintRenderType;
    /** The translucent housing overlay, or null when the look has no dark texture. */
    private final @Nullable RenderType darkFadeRenderType;
    /** The translucent tint drawn over a fading housing, or null when there is no tint mask. */
    private final @Nullable RenderType fadingTintRenderType;
    /** The font of the status panels' text. */
    private final Font font;
    /**
     * What this renderer keeps for each machine between frames. The keys are weak, so a block
     * entity that its level drops leaves the map; block entities compare by identity.
     */
    private final Map<T, MachineView> views = new WeakHashMap<>();
    /** All masters of this renderer share one definition and its turned cell offsets. */
    private @Nullable MiningCracks cracks;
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
        // The model's own render type (GeckoLib's default), so the mask lies on the same faces.
        this.tintRenderType = tintMask == null ? null : RenderTypes.entityCutout(tintMask);
        this.fadingTintRenderType =
                tintMask == null ? null : RenderTypes.entityTranslucent(tintMask);
        Identifier dark = look.darkTexture();
        this.darkFadeRenderType = dark == null ? null : RenderTypes.entityTranslucent(dark);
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
     * Returns the part that a bone belongs to: the part whose bone it is or stands below, or the
     * base for a bone above every part.
     *
     * @param parts the machine's parts, in part order
     * @param bone  a bone of the machine's model
     * @return the part index
     */
    static int partOf(List<MachinePart> parts, GeoBone bone) {
        for (GeoBone node = bone; node != null; node = node.parent()) {
            for (int part = 0; part < parts.size(); part++) {
                if (parts.get(part).bone().equals(node.name())) {
                    return part;
                }
            }
        }
        return 0;
    }

    /**
     * Adds the bones that the machine's upgrades hide, such as the tanks of a tier that is not
     * installed. The renderer calls it only when it builds the hidden set again, that is when the
     * master's block state or a synced upgrade tier ({@code machine.tier(i)}) changes, so what it
     * adds must depend on those alone. The set already holds the bones of the parts that are not
     * placed. The base adds nothing.
     *
     * @param machine   the machine
     * @param partsMask the placed parts, one bit per part index
     * @param hidden    the bones to hide; add to it
     */
    protected void addHiddenBones(T machine, int partsMask, Set<String> hidden) {
    }

    /**
     * Returns the names of the bones that show while some bones are hidden with all their children.
     *
     * @param model  the baked model
     * @param hidden the names of the hidden bones
     */
    static List<String> shownBones(BakedGeoModel model, Set<String> hidden) {
        List<String> shown = new ArrayList<>();
        for (GeoBone bone : model.topLevelBones()) {
            addShownBones(bone, hidden, shown);
        }
        return List.copyOf(shown);
    }

    private static void addShownBones(GeoBone bone, Set<String> hidden, List<String> shown) {
        if (hidden.contains(bone.name())) {
            return;
        }
        shown.add(bone.name());
        for (GeoBone child : bone.children()) {
            addShownBones(child, hidden, shown);
        }
    }

    /**
     * Stores in the render state what {@link #poseBones} needs from the machine in this frame,
     * such as the share of a run that is done
     * ({@code machine.progressFraction(task, gameTime, partialTick)}). The renderer calls it for
     * a moving model and for a still model with {@link #keepsDistantContents}. The base
     * stores nothing.
     *
     * @param machine     the machine
     * @param renderState the render state of this frame
     * @param partialTick the part of the next tick that has passed, 0 to 1
     */
    protected void addPoseData(T machine, BlockEntityRenderState renderState, float partialTick) {
    }

    /** Returns true to sample and draw contents and screens even on a distant model. */
    protected boolean keepsDistantContents() {
        return false;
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
     * Keeps the resting light of this bone and its children through all their turns.
     *
     * @param pass the render pass that {@link #poseBones} got
     * @param bone the snapshot of the turned bone, with its turn set
     */
    protected static void keepLightWhileTurned(RenderPassInfo<BlockEntityRenderState> pass,
            BoneSnapshot bone) {
        keepLightWhileTurned(pass, bone.getBone());
    }

    /** Keeps a branch lit even when the arm is at rest and has no snapshot. */
    protected static void keepLightWhileTurned(RenderPassInfo<BlockEntityRenderState> pass,
            GeoBone bone) {
        MachineView view = pass.getGeckolibData(LIT_VIEW);
        if (view != null) {
            view.lighting.keepLightWhileTurned(bone);
        }
    }

    /**
     * Returns how bright the glow mask shows in this frame: 1 shows the whole mask, a lower value
     * fades it over the texture, 0 or less shows none. The renderer calls it for each frame that
     * draws the model of a machine that glows ({@link #glows}). A pulse reads synced values and
     * the display clock, as {@link #addPoseData} does. It runs on each frame, so it makes no
     * objects. The base returns {@link #STEADY_GLOW} for a steady glow.
     *
     * @param machine     the machine
     * @param partialTick the part of the next tick that has passed, 0 to 1
     * @return the brightness, 0 to 1; a value outside is clamped
     */
    protected float glowBrightness(T machine, float partialTick) {
        return STEADY_GLOW;
    }

    /**
     * Returns the base texture to show under the glow mask.
     *
     * @return the texture with unlit lamps, or null to keep the look's painted texture
     */
    protected @Nullable Identifier lightsOffTexture() {
        return null;
    }

    /**
     * Creates the screen state on the first model draw for this machine view. The base creates
     * one when {@link #lightsOffTexture} supplies a texture.
     *
     * @return the state to reuse across frames, or null for a machine without screen motion
     */
    protected @Nullable ScreenState createScreenState() {
        return lightsOffTexture() == null ? null : new ScreenState();
    }

    /**
     * Returns the mask brightness for a machine with screens. The base delegates to
     * {@link #glowBrightness(MachineBlockEntity, float)}.
     *
     * @param machine     the machine
     * @param partialTick the part of the next tick that has passed, 0 to 1
     * @param screens     the machine's screen state after this frame's step
     * @return the brightness before the power fade, from 0 to 1
     */
    protected float glowBrightness(T machine, float partialTick, ScreenState screens) {
        return glowBrightness(machine, partialTick);
    }

    /**
     * Submits screen pictures starting at {@link #SCREEN_ORDER} for a model with contents.
     * A {@link ScreenLayer.Picture} takes the face shade of its glass, as the glow mask under it
     * does, so a screen keeps its colours when the block model and the renderer take turns. The
     * base draws no pictures.
     *
     * @param pass    this frame's render pass
     * @param tasks   the collector for the screen geometry after the glow
     * @param screens the machine's screen state after this frame's step
     */
    protected void submitScreenLayer(RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks, ScreenState screens) {
    }

    /**
     * Submits items inside the machine after any screen pictures. Models with contents call
     * this hook even without screens. Items use the plain collector and the game's draw order. A
     * see-through item draws over the glass colour. See-through geometry that belongs behind the
     * glass goes to {@link #INSIDE_ORDER}.
     * Read only the data from the pass. The base submits nothing.
     */
    protected void submitInside(RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks) {
    }

    /** A cached draw for contents that also show without a moving model. */
    @FunctionalInterface
    protected interface RestDraw {
        /** Submits contents at the master corner with the facing and light of this frame. */
        void submit(ScreenState screens, Direction facing, PoseStack poses,
                SubmitNodeCollector tasks, int light);
    }

    /**
     * Returns a cached draw for a machine with contents at rest, or null for none.
     * A machine with a draw must supply a view from {@link #createScreenState}. The draw
     * needs no screen step, model extraction or bone pose.
     * The posed model uses {@link #submitInside} instead.
     */
    protected @Nullable RestDraw restDraw(T machine) {
        return null;
    }

    /**
     * Returns the vertex colour of a tint pass in this frame, ARGB: the tint mask is drawn over
     * the parts with this dye, so its RGB colours the mask's greys. {@link #NO_TINT} draws no
     * pass. The renderer calls it for each dye on the machine in each frame that draws the model,
     * when it was made with a tint mask; it runs on each frame, so it makes no objects. The base
     * returns {@link #NO_TINT}.
     *
     * @param dye         the dye of the parts that the pass draws
     * @param darkTexture true for the dark tint, false for the lit tint. During a fade the
     *                    renderer requests both colours and blends them with the housing light.
     * @return the colour, or {@link #NO_TINT}
     */
    protected int tintColour(DyeColor dye, boolean darkTexture) {
        return NO_TINT;
    }

    /**
     * Returns the glass mask file, or null for no glass. Use opaque pixels on both faces of
     * each pane. The game draws only the front side of each face.
     */
    protected @Nullable Identifier glassMask() {
        return null;
    }

    /** Returns the glass colour in ARGB. Its alpha sets the opacity. {@link #NO_TINT} skips it. */
    protected int glassColour(T machine) {
        return NO_TINT;
    }

    /**
     * Returns the file of the machine's own glass, or null, the default, for a machine whose
     * undyed glass draws nothing here. The file holds only the see-through pixels of the model's
     * texture; clear them in the texture itself, whose cutout pass draws them solid. It draws in
     * its own colours and opacity, in the glass pass, while the glass has no dye
     * ({@link #glassColour} is {@link #NO_TINT} or there is no {@link #glassMask}).
     */
    protected @Nullable Identifier seeThroughTexture() {
        return null;
    }

    /**
     * Returns the file of the glints on dyed glass, or null, the default, for none. It draws over
     * the glass mask in {@link #glintColour}, and never on undyed glass, whose own file
     * ({@link #seeThroughTexture}) has them.
     */
    protected @Nullable Identifier glintTexture() {
        return null;
    }

    /**
     * Returns the colour of the glints in ARGB. Its alpha sets the opacity. {@link #NO_TINT}, the
     * default, skips them. The renderer asks only for dyed glass with a {@link #glintTexture}.
     */
    protected int glintColour(T machine) {
        return NO_TINT;
    }

    /**
     * Returns a constant, immutable list of light overlays for this body dye. The list is empty
     * by default. Use the dark files only when {@code darkTexture} is true.
     */
    protected List<Identifier> shadeOverlays(T machine, boolean darkTexture) {
        return List.of();
    }

    /**
     * Returns the complete glow mask for this machine, or null for no glow. A shade replaces
     * the look's mask so each lamp has one glow.
     */
    protected @Nullable Identifier glowMask(T machine) {
        return this.look.glowMask();
    }

    static boolean drawsGlass(@Nullable Identifier mask, int colour) {
        return mask != null && colour != NO_TINT;
    }

    /** Selects the file of the glass pass: the mask of dyed glass, else the machine's own glass. */
    static @Nullable Identifier glassPass(@Nullable Identifier mask, int glassColour,
            @Nullable Identifier seeThrough) {
        return drawsGlass(mask, glassColour) ? mask : seeThrough;
    }

    /** Selects the glints of dyed glass; undyed glass has them in its own file. */
    static @Nullable Identifier glintPass(@Nullable Identifier mask, int glassColour,
            @Nullable Identifier glints) {
        return drawsGlass(mask, glassColour) ? glints : null;
    }

    /** Returns the dye of dyed glass; the machine's own glass keeps the colours of its file. */
    static int glassPassColour(@Nullable Identifier mask, int glassColour) {
        return drawsGlass(mask, glassColour) ? glassColour : WHITE;
    }

    /** Below full light the dark overlay lies under the fading glow, so a shaded light fades too. */
    static boolean usesDarkOverlays(float light) {
        return light < 1;
    }

    /** Selects one mask for both the lights-off base and the glow over it. */
    static @Nullable Identifier glowPass(@Nullable Identifier mask, boolean assembled,
            float light) {
        return glows(mask != null, assembled, light) ? mask : null;
    }

    /**
     * Returns true when the machine has a mask, all its parts and some visible lamp light.
     *
     * @param hasMask   whether the renderer supplies a glow mask
     * @param assembled whether the machine has all its parts
     * @param light     the powered share of the housing and lamp light
     * @return true when the glow pass draws
     */
    static boolean glows(boolean hasMask, boolean assembled, float light) {
        return hasMask && assembled && light > 0;
    }

    static boolean showsScreens(boolean assembled, @Nullable ScreenState screens) {
        return assembled && screens != null;
    }

    /**
     * Returns true for an unfinished machine and for a dark or unpowered finished machine.
     *
     * @param assembled whether the machine has all its parts
     * @param powered   the machine's powered flag ({@code MachineBlockEntity.isPowered()})
     * @param dark      the machine's dark flag ({@code MachineBlockEntity.isDark()})
     * @return true for the dark texture
     */
    static boolean showsDarkTexture(boolean assembled, boolean powered, boolean dark) {
        return !assembled || dark || !powered;
    }

    /**
     * Returns the powered share of the housing, dye and lamps. An assembled machine with
     * screens follows the fade unless it reports both power and darkness, when darkness wins.
     * Other machines follow {@link #showsDarkTexture}.
     *
     * @param assembled whether the machine has all its parts
     * @param powered   the machine's powered flag
     * @param dark      the machine's dark flag
     * @param screens   the stepped screen state, or null for a machine without screen motion
     * @return the powered share, from 0 for dark to 1 for fully lit
     */
    static float housingLight(boolean assembled, boolean powered, boolean dark,
            @Nullable ScreenState screens) {
        if (screens != null && assembled && !(powered && dark)) {
            return screens.housingLight();
        }
        return showsDarkTexture(assembled, powered, dark) ? 0 : 1;
    }

    /**
     * Chooses the model texture beneath the frame's layers. A fully dark housing uses the dark
     * texture when available. A glowing machine uses unlit lamps under the mask when supplied.
     *
     * @param look      the machine's model and textures
     * @param lightsOff the texture with unlit lamps, or null for the painted look
     * @param glow      the selected glow mask, or null when the lamps do not glow
     * @param light     the powered share from {@link #housingLight}
     * @return the selected texture, falling back to the look's painted texture
     */
    static Identifier baseTexture(MachineLook look, @Nullable Identifier lightsOff,
            @Nullable Identifier glow, float light) {
        if (light == 0 && look.darkTexture() != null) {
            return look.darkTexture();
        }
        return lightsOff != null && glow != null ? lightsOff : look.texture();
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
     * Takes only the view and hidden bones for cracks on an idle machine. For the full model,
     * steps the machine's screen state when present, using the frame time and the age of the
     * last power flip. Stores the hidden bones, texture, face lights and layer colours for this
     * frame. While {@code ANIMATED} is true it also moves the end of the handover to
     * {@link #HANDOVER_TICKS} ticks from now.
     *
     * @implSpec Calls {@link #createScreenState} once per view. Each full model frame requests
     * {@link #glowMask}, {@link #lightsOffTexture}, {@link #shadeOverlays}, {@link #glassMask},
     * {@link #seeThroughTexture} and {@link #glintTexture}. It requests {@link #glowBrightness}
     * for a glow, {@link #tintColour} for each dye on a tint mask, {@link #glassColour} for a glass
     * mask and {@link #glintColour} for the glints of dyed glass.
     */
    @Override
    public final void addRenderData(T machine, @Nullable Void relatedObject,
            BlockEntityRenderState renderState, float partialTick) {
        MachineView view = view(machine);
        renderState.addGeckolibData(HIDDEN_BONES, view.hiddenBones);
        if (Boolean.FALSE.equals(renderState.getGeckolibData(DRAW_MODEL))) {
            renderState.addGeckolibData(LIT_VIEW, view);
            return;
        }
        boolean dark = machine.isDark();
        boolean assembled = machine.isAssembled();
        boolean powered = machine.isPowered();
        Level level = machine.getLevel();
        double now = level == null ? partialTick : ClientClock.now(level, partialTick);
        long gameTime = (long) now;
        ScreenState screens = screens(view);
        view.showScreens = showsScreens(assembled, screens);
        if (screens != null) {
            double frameSeconds = now / ScreenTimes.TICKS_PER_SECOND;
            screens.step(frameSeconds, machine.isActive(), powered,
                    ScreenState.flipAgeTicks(machine.powerFlipGameTime(), gameTime,
                            ClientClock.part(now)));
            renderState.addGeckolibData(SCREEN_STATE, screens);
        }
        float light = housingLight(assembled, powered, dark, screens);
        view.glowMask = glowPass(glowMask(machine), assembled, light);
        renderState.addGeckolibData(TEXTURE, baseTexture(this.look, lightsOffTexture(),
                view.glowMask, light));
        selectLayers(machine, view, light, partialTick);
        if (level == null) {
            return;
        }
        if (isAnimated(machine)) {
            view.handoverEnd = handoverEnd(gameTime);
        }
        if (level instanceof BlockAndTintGetter blocks) {
            view.light(renderState, blocks, machine.getBlockPos(), machine.getBlockState(), now);
        }
    }

    private @Nullable ScreenState screens(MachineView view) {
        if (!view.checkedScreens) {
            view.screens = createScreenState();
            view.checkedScreens = true;
        }
        return view.screens;
    }

    private void selectLayers(T machine, MachineView view, float light, float partialTick) {
        view.darkOverlay = light > 0 && light < 1 ? glowColour(1 - light) : 0;
        if (this.tintRenderType != null) {
            view.dyes.select(machine.dye(), machine.partsMask() & view.painted);
            for (int i = 0; i < view.dyes.count(); i++) {
                DyeColor dye = view.dyes.colour(i);
                view.tints[i] = light > 0 && light < 1
                        ? ARGB.srgbLerp(light, tintColour(dye, true), tintColour(dye, false))
                        : tintColour(dye, light == 0);
            }
        }
        view.shades = shadeOverlays(machine, usesDarkOverlays(light));
        view.glow = NO_GLOW;
        if (view.glowMask != null) {
            ScreenState screens = view.screens;
            float brightness = screens == null ? glowBrightness(machine, partialTick)
                    : glowBrightness(machine, partialTick, screens);
            view.glow = glowColour(light * brightness);
        }
        Identifier mask = glassMask();
        int glassColour = mask == null ? NO_TINT : glassColour(machine);
        view.glassTexture = glassPass(mask, glassColour, seeThroughTexture());
        view.glass = glassPassColour(mask, glassColour);
        view.glintTexture = glintPass(mask, glassColour, glintTexture());
        view.glint = view.glintTexture == null ? NO_TINT : glintColour(machine);
    }

    /**
     * Returns the face lighting that the model of this frame is drawn with.
     *
     * @param pass the render pass of a frame with a client level
     */
    static BlockFaceLighting faceLighting(RenderPassInfo<?> pass) {
        return Objects.requireNonNull(pass.getGeckolibData(LIT_VIEW), "no lit view").lighting;
    }

    /**
     * Draws the model through the machine's {@link BlockFaceLighting}. A frame with no face
     * lighting (no client level) or a missing model uses GeckoLib's default lighting.
     */
    @Override
    public final void submitRenderTasks(RenderPassInfo<BlockEntityRenderState> pass,
            OrderedSubmitNodeCollector tasks, @Nullable RenderType renderType) {
        if (Boolean.FALSE.equals(pass.getGeckolibData(DRAW_MODEL))
                || pass.getGeckolibData(GHOST) != null) {
            return;
        }
        MachineView view = pass.getGeckolibData(LIT_VIEW);
        if (renderType == null || view == null || pass.model().isMissingno()) {
            super.submitRenderTasks(pass, tasks, renderType);
            return;
        }
        view.submitLit(pass, tasks, renderType, pass.renderColor());
    }

    /**
     * Draws the housing fade, tint, light shades and one glow with the model's face lighting.
     * Glass draws after the screen pictures: dyed glass as its mask with the glints over it, other
     * glass as the machine's own see-through texture. It writes no depth so translucent items that
     * draw later stay visible through the pane. Cracks draw last, or alone on the idle model.
     *
     * @implSpec On a moving model or a still model with contents, calls
     * {@link #submitScreenLayer} if the screens show, then {@link #submitInside} with the
     * plain collector.
     */
    @Override
    public final void applyRenderLayers(RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks) {
        Ghost ghost = pass.getGeckolibData(GHOST);
        if (ghost != null) {
            submitGhostPasses(pass, tasks, ghost);
            return;
        }
        boolean fullModel = !Boolean.FALSE.equals(pass.getGeckolibData(DRAW_MODEL));
        if (fullModel) {
            super.applyRenderLayers(pass, tasks);
        }
        MachineView view = pass.getGeckolibData(LIT_VIEW);
        if (view == null || !pass.willRender() || pass.model().isMissingno()) {
            return;
        }
        if (fullModel) {
            submitModelLayers(pass, tasks, view);
        }
        RenderType stage = pass.getGeckolibData(MiningCracks.STAGE);
        if (stage != null) {
            // GeckoLib saved the master pose in submit, before it turned the model.
            view.submitLit(pass, tasks.order(CRACK_ORDER), stage, WHITE,
                    pass.getPreRenderMatrixPose());
        }
    }

    private void submitModelLayers(RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks, MachineView view) {
        RenderType tintType = this.tintRenderType;
        if (view.darkOverlay != 0 && this.darkFadeRenderType != null) {
            view.submitLit(pass, tasks.order(HOUSING_ORDER), this.darkFadeRenderType,
                    view.darkOverlay);
            // Vanilla finishes all cutout geometry before translucent geometry, across orders.
            tintType = this.fadingTintRenderType;
        }
        if (tintType != null) {
            for (int i = 0; i < view.dyes.count(); i++) {
                if (view.tints[i] != NO_TINT) {
                    view.submitParts(pass, tasks.order(TINT_ORDER), tintType, view.tints[i],
                            view.dyes.parts(i));
                }
            }
        }
        for (int i = 0; i < view.shades.size(); i++) {
            RenderType shade = this.shadeTypes.computeIfAbsent(view.shades.get(i),
                    RenderTypes::entityTranslucent);
            view.submitLit(pass, tasks.order(SHADE_ORDER), shade, WHITE);
        }
        if (view.glow != NO_GLOW && view.glowMask != null) {
            RenderType glowType = this.glowTypes.computeIfAbsent(view.glowMask,
                    RenderTypes::entityTranslucentEmissive);
            view.submitLit(pass, tasks.order(GLOW_ORDER), glowType, view.glow);
        }
        if (pass.getGeckolibData(POSED) != null) {
            if (view.showScreens) {
                submitScreenLayer(pass, tasks, view.screens);
            }
            submitInside(pass, tasks);
        }
        if (drawsGlass(view.glassTexture, view.glass)) {
            RenderType glass = this.glassTypes.computeIfAbsent(view.glassTexture,
                    RenderTypes::bannerPattern);
            view.submitLit(pass, tasks.order(GLASS_ORDER), glass, view.glass);
        }
        if (drawsGlass(view.glintTexture, view.glint)) {
            RenderType glints = this.glassTypes.computeIfAbsent(view.glintTexture,
                    RenderTypes::bannerPattern);
            view.submitLit(pass, tasks.order(GLINT_ORDER), glints, view.glint, null, true);
        }
    }

    /**
     * Hides the bones of this frame's hidden set with their children, then, for a machine within
     * the view distance, calls {@link #poseBones}.
     */
    @Override
    public final void adjustModelBonesForRender(RenderPassInfo<BlockEntityRenderState> pass,
            BoneSnapshots snapshots) {
        MachineView view = pass.getGeckolibData(LIT_VIEW);
        if (view != null) {
            view.lighting.keepLightWhileTurned(null);
        }
        for (String bone : pass.getOrDefaultGeckolibData(HIDDEN_BONES, NO_BONES)) {
            // GeckoLib's own lookup returns an Optional; a bone the model lacks has no snapshot.
            BoneSnapshot snapshot = snapshots.get(bone).orElse(null);
            if (snapshot != null) {
                snapshot.skipRender(true).skipChildrenRender(true);
            }
        }
        if (Boolean.TRUE.equals(pass.getGeckolibData(POSED))) {
            poseBones(pass, snapshots);
        }
        if (view != null && view.standingBones != null) {
            for (String bone : view.standingBones) {
                BoneSnapshot snapshot = snapshots.get(bone).orElse(null);
                if (snapshot != null) {
                    snapshot.skipRender(true);
                }
            }
        }
    }

    /**
     * Draws only the parts, in the pose of rest: no contents, no screen and no panel. The build
     * keeps its bones from its first frame, so give a new one when other parts stand.
     */
    @Override
    public final void submitPartGhost(T build, Ghost ghost, PoseStack poses,
            SubmitNodeCollector tasks, CameraRenderState camera) {
        BlockEntityRenderState renderState = createRenderState();
        super.extractRenderState(build, renderState, 0, camera.pos, null);
        renderState.addGeckolibData(POSED, Boolean.TRUE);
        addPoseData(build, renderState, 0);
        renderState.addGeckolibData(GHOST, ghost);
        MachineView view = view(build);
        if (view.standingBones == null) {
            view.standingBones = standingBones(build, ghost.standing());
        }
        int added = build.partsMask() & ~ghost.standing();
        if ((added & 1 << build.definition().glassPart()) == 0) {
            view.glassTexture = null;
        }
        super.submit(renderState, poses, tasks, camera);
    }

    private List<String> standingBones(T build, int standing) {
        if (standing == 0) {
            return List.of();
        }
        Set<String> hidden = hiddenBones(build.definition().parts(), standing);
        addHiddenBones(build, standing, hidden);
        return shownBones(GeckoLibResources.getBakedModels().getModel(this.look.model()), hidden);
    }

    private void submitGhostPasses(RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks, Ghost ghost) {
        MachineView view = pass.getGeckolibData(LIT_VIEW);
        if (view == null || !pass.willRender() || pass.model().isMissingno()) {
            return;
        }
        // An unfinished machine is dark, so its missing part is dark too.
        Identifier texture = baseTexture(this.look, null, null, 0);
        view.submitLit(pass, tasks.order(GHOST_ORDER),
                RenderTypes.entityTranslucent(ghost.tint().apply(texture)), ghost.colour());
        if (view.glassTexture != null) {
            view.submitLit(pass, tasks.order(GHOST_ORDER + 1),
                    RenderTypes.entityTranslucent(ghost.tint().apply(view.glassTexture)),
                    ghost.colour());
        }
    }

    /**
     * Returns true when the machine needs its model, contents, panel or cracks and its render
     * box is in the camera's view.
     */
    @Override
    public final boolean shouldRender(T machine, Vec3 cameraPosition) {
        return (drawsModel(machine)
                || needsIdleDraw(showsStatus(machine,
                        machine.getBlockPos().distToCenterSqr(cameraPosition)),
                        restDraw(machine) != null)
                || crackStage(machine) >= 0)
                && isInView(getRenderBoundingBox(machine));
    }

    static boolean needsIdleDraw(boolean panel, boolean contents) {
        return panel || contents;
    }

    private int crackStage(T machine) {
        if (!(machine.getLevel() instanceof ClientLevel level)
                || level.destructionProgress().isEmpty()) {
            return -1;
        }
        if (this.cracks == null) {
            this.cracks = MiningCracks.forMachine(machine.definition());
        }
        // The block model already has the master's cracks during the handover too.
        return this.cracks.stage(level.destructionProgress(), machine.getBlockPos(),
                machine.getBlockState().getValue(MachineBlock.FACING),
                isAnimated(machine) ? MiningCracks.Model.GECKOLIB : MiningCracks.Model.BLOCK);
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
     * Takes model and crack data. Only nearby models move. The status panel updates independently.
     */
    @Override
    public final void extractRenderState(T machine, BlockEntityRenderState renderState,
            float partialTick, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        double distanceSqr = machine.getBlockPos().distToCenterSqr(cameraPosition);
        boolean fullModel = drawsModel(machine);
        int stage = crackStage(machine);
        if (fullModel || stage >= 0) {
            renderState.addGeckolibData(DRAW_MODEL, fullModel ? Boolean.TRUE : Boolean.FALSE);
            super.extractRenderState(machine, renderState, partialTick, cameraPosition,
                    breakProgress);
            if (stage >= 0) {
                renderState.addGeckolibData(MiningCracks.STAGE,
                        ModelBakery.DESTROY_TYPES.get(stage));
            }
        } else {
            BlockEntityRenderState.extractBase(machine, renderState, breakProgress);
        }
        RestDraw draw = restDraw(machine);
        InsidePass inside = contentsPass(fullModel, distanceSqr, getViewDistance(), draw != null);
        switch (inside) {
            case MODEL, STILL_MODEL -> {
                renderState.addGeckolibData(POSED,
                        inside == InsidePass.MODEL ? Boolean.TRUE : Boolean.FALSE);
                addPoseData(machine, renderState, partialTick);
            }
            case REST -> {
                renderState.addGeckolibData(REST_DRAW, draw);
                renderState.addGeckolibData(DIRECTION_FACING,
                        machine.getBlockState().getValue(MachineBlock.FACING));
                renderState.addGeckolibData(SCREEN_STATE,
                        Objects.requireNonNull(screens(view(machine))));
            }
            case NONE -> {}
        }
        if (showsStatus(machine, distanceSqr)) {
            MachineView view = view(machine);
            StatusDisplay status = view.status;
            if (status.update(machine,
                    ClientClock.ticks(Objects.requireNonNull(machine.getLevel()), partialTick))) {
                status.buildBounds(machine.getBlockPos(), view.box);
            }
            renderState.addGeckolibData(STATUS, status);
        }
    }

    /** Draws the requested passes and independent resting contents before the status panel. */
    @Override
    public final void submit(BlockEntityRenderState renderState, PoseStack poseStack,
            SubmitNodeCollector collector, CameraRenderState camera) {
        if (renderState.hasGeckolibData(DRAW_MODEL)) {
            poseStack.pushPose();
            inFrontOfBlockModel(poseStack);
            super.submit(renderState, poseStack, collector, camera);
            poseStack.popPose();
        }
        RestDraw draw = renderState.getGeckolibData(REST_DRAW);
        if (draw != null) {
            draw.submit(renderState.getGeckolibData(SCREEN_STATE),
                    renderState.getGeckolibData(DIRECTION_FACING), poseStack, collector,
                    renderState.lightCoords);
        }
        StatusDisplay status = renderState.getGeckolibData(STATUS);
        if (status != null) {
            status.submit(poseStack, collector, camera, renderState.blockPos,
                    Math.sqrt(renderState.blockPos.distToCenterSqr(camera.pos)),
                    NublarConfig.statusDisplayRange());
        }
    }

    /**
     * Moves the model a hair toward the camera, as vanilla's {@code VIEW_OFFSET_Z_LAYERING} does.
     * The block model still stands in the same planes until the section is built again; without
     * this, the two show through each other as stripes. Each point stays on its line of sight, so
     * the picture does not change.
     */
    static void inFrontOfBlockModel(PoseStack poseStack) {
        // The camera is at the origin of the pose.
        poseStack.last().pose().scaleLocal(IN_FRONT_SCALE);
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
        return view != null && level != null
                && inHandover(ClientClock.ticks(level, 0), view.handoverEnd);
    }

    static long handoverEnd(long lastAnimatedTick) {
        return lastAnimatedTick + HANDOVER_TICKS;
    }

    static boolean inHandover(long tick, long end) {
        return tick <= end;
    }

    /** Returns true while the master's block state has {@code ANIMATED} true. */
    private static boolean isAnimated(MachineBlockEntity machine) {
        return machine.getBlockState().getValueOrElse(MachineBlock.ANIMATED, Boolean.FALSE);
    }

    /** The posed model and the independent draw must never submit the same contents. */
    enum InsidePass {
        MODEL, STILL_MODEL, REST, NONE
    }

    final InsidePass contentsPass(boolean fullModel, double distanceSqr, int viewDistance,
            boolean hasRestDraw) {
        InsidePass pass = insidePass(fullModel, distanceSqr, viewDistance, hasRestDraw);
        return fullModel && pass == InsidePass.NONE && keepsDistantContents()
                ? InsidePass.STILL_MODEL : pass;
    }

    static InsidePass insidePass(boolean fullModel, double distanceSqr, int viewDistance,
            boolean hasRestDraw) {
        if (fullModel && distanceSqr < (double) viewDistance * viewDistance) {
            return InsidePass.MODEL;
        }
        return hasRestDraw ? InsidePass.REST : InsidePass.NONE;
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
     * Returns the model box with room for the panel only when it can show. NeoForge calls
     * this before {@link #shouldRender}. Both loaders use the same camera as the panel draw.
     *
     * @param machine the machine
     * @return the box in world coordinates
     */
    public AABB getRenderBoundingBox(T machine) {
        MachineView view = view(machine);
        if (view.box == EVERYWHERE) {
            return view.box;
        }
        var camera = Minecraft.getInstance().gameRenderer.gameRenderState()
                .levelRenderState.cameraRenderState;
        return view.status.bounds(machine.getBlockPos(), camera, NublarConfig.statusDisplayRange(),
                NublarConfig.statusDisplayEnabled(), machine.isAssembled());
    }

    /** Returns the machine's view, built again first when its block state or a tier changed. */
    private MachineView view(T machine) {
        MachineView view = this.views.get(machine);
        if (view == null) {
            view = new MachineView(machine.definition(), this.font,
                    Services.PLATFORM::blendsSlopedFaceShade);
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
        addHiddenBones(machine, state.getValue(MachineBlock.PARTS), hidden);
        view.hiddenBones = hidden.toArray(NO_BONES);
        Direction facing = state.getValue(MachineBlock.FACING);
        view.box = renderBox(machine.getBlockPos(), facing);
        view.status.place(machine.definition(), facing);
        view.status.buildBounds(machine.getBlockPos(), view.box);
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
        AABB model = MachineRenderBounds.box(master, facing, width, height, (float) offset.x,
                (float) offset.y, (float) offset.z);
        return includeMovingParts(model, master, facing);
    }

    /** Extends the model box for parts that can move outside the model's visible bounds. */
    protected AABB includeMovingParts(AABB model, BlockPos master, Direction facing) {
        return model;
    }

    /**
     * What a renderer keeps for one machine between frames: the last block state and synced
     * tiers, the hidden bones and render box built from them, the machine's status panel, its
     * face lighting, its tint and glow colours and the end of its handover.
     */
    static final class MachineView {
        private final int[] tiers;
        private final StatusDisplay status;
        private final BlockFaceLighting lighting;
        /** Screen motion reused across frames, or null for a machine without screens. */
        private @Nullable ScreenState screens;
        /** True once a draw has asked for screen state, even if it got none. */
        private boolean checkedScreens;
        /** Whether this frame draws pictures over the painted glass. */
        private boolean showScreens;
        private final List<MachinePart> parts;
        /** The parts that take a dye, one bit per part index. */
        private final int painted;
        private final DyePasses dyes = new DyePasses();
        /** The colour of each dye pass of this frame, or {@link #NO_TINT} to skip the pass. */
        private final int[] tints = new int[MachineDefinition.MAX_PARTS];
        /** The bones of each part, sorted when the first pass draws some parts alone. */
        private @Nullable PartBones partBones;
        /** The subclass supplies constant lists so a frame needs no copy. */
        private List<Identifier> shades = List.of();
        private @Nullable Identifier glowMask;
        /** This frame's glass file, or null to skip the glass pass, with its colour. */
        private @Nullable Identifier glassTexture;
        private int glass;
        /** This frame's glints over dyed glass, or null to skip them, with their colour. */
        private @Nullable Identifier glintTexture;
        private int glint;
        /** This frame's mask colour, or {@link #NO_GLOW} to skip the glow pass. */
        private int glow;
        /** White with the dark housing's share as alpha, or zero to skip the overlay. */
        private int darkOverlay;
        /** First reusable geometry callback, or null while all callbacks are in use. */
        private @Nullable LitGeometry available;
        /** The last game tick at which the model draws after {@code ANIMATED} turned false. */
        private long handoverEnd = NO_HANDOVER;
        private @Nullable BlockState state;
        private String[] hiddenBones = NO_BONES;
        /** For a ghost, the bones that stand already and draw nothing; null for a real machine. */
        private @Nullable List<String> standingBones;
        private AABB box = EVERYWHERE;

        MachineView(MachineDefinition definition, Font font, BooleanSupplier slopeRule) {
            this.tiers = new int[definition.upgrades().size()];
            this.status = new StatusDisplay(font, definition.taskCount());
            this.lighting = new BlockFaceLighting(slopeRule);
            this.parts = definition.parts();
            this.painted = definition.paintedMask();
        }

        /** Returns the part of each bone of the model, sorted again after a resource reload. */
        PartBones partBones(BakedGeoModel model) {
            if (this.partBones == null || !this.partBones.isOf(model)) {
                this.partBones = new PartBones(model, bone -> partOf(this.parts, bone));
            }
            return this.partBones;
        }

        /** Samples the face lighting and hands this view to the frame's model and pictures. */
        void light(GeoRenderState frame, BlockAndTintGetter level, BlockPos master,
                BlockState masterState, double gameTime) {
            this.lighting.sample(level, master, masterState, gameTime);
            frame.addGeckolibData(LIT_VIEW, this);
        }

        /** Borrows one callback until vanilla draws this particular posed pass. */
        void submitLit(RenderPassInfo<BlockEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks, RenderType type, int colour) {
            submitLit(pass, tasks, type, colour, null);
        }

        void submitLit(RenderPassInfo<BlockEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks, RenderType type, int colour,
                PoseStack.@Nullable Pose masterPose) {
            submitLit(pass, tasks, type, colour, masterPose, false);
        }

        void submitLit(RenderPassInfo<BlockEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks, RenderType type, int colour,
                PoseStack.@Nullable Pose masterPose, boolean glint) {
            LitGeometry draw = borrow(pass, colour);
            draw.masterPose = masterPose;
            draw.glint = glint;
            tasks.submitCustomGeometry(pass.poseStack(), type, draw);
        }

        /** Draws only the bones of these parts, or all for {@link DyePasses#WHOLE_MODEL}. */
        void submitParts(RenderPassInfo<BlockEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks, RenderType type, int colour, int parts) {
            LitGeometry draw = borrow(pass, colour);
            draw.parts = parts;
            tasks.submitCustomGeometry(pass.poseStack(), type, draw);
        }

        private LitGeometry borrow(RenderPassInfo<BlockEntityRenderState> pass, int colour) {
            LitGeometry draw = this.available;
            if (draw == null) {
                draw = new LitGeometry(this);
            } else {
                this.available = draw.next;
                draw.next = null;
            }
            draw.pass = pass;
            draw.colour = colour;
            draw.parts = DyePasses.WHOLE_MODEL;
            draw.masterPose = null;
            draw.glint = false;
            return draw;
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

    /** One deferred draw per outstanding layer. An idle callback retains no frame or buffer. */
    private static final class LitGeometry implements SubmitNodeCollector.CustomGeometryRenderer,
            Runnable {
        private final MachineView view;
        private @Nullable LitGeometry next;
        private @Nullable RenderPassInfo<BlockEntityRenderState> pass;
        private PoseStack.@Nullable Pose masterPose;
        private @Nullable VertexConsumer vertices;
        private int colour;
        private int parts;
        private boolean glint;

        LitGeometry(MachineView view) {
            this.view = view;
        }

        @Override
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            RenderPassInfo<BlockEntityRenderState> frame = Objects.requireNonNull(this.pass);
            PoseStack stack = frame.poseStack();
            stack.pushPose();
            try {
                stack.last().set(pose);
                this.vertices = this.masterPose == null
                        ? this.view.lighting.wrap(buffer, frame.getPreRenderMatrixState(),
                                this.glint)
                        : MiningCracks.decal(buffer, this.masterPose);
                frame.renderPosed(this);
            } finally {
                stack.popPose();
                this.pass = null;
                this.masterPose = null;
                this.vertices = null;
                this.next = this.view.available;
                this.view.available = this;
            }
        }

        @Override
        public void run() {
            RenderPassInfo<BlockEntityRenderState> frame = Objects.requireNonNull(this.pass);
            VertexConsumer target = Objects.requireNonNull(this.vertices);
            if (this.parts == DyePasses.WHOLE_MODEL) {
                PosedDraw.renderModel(frame, target, this.colour);
            } else {
                this.view.partBones(frame.model())
                        .render(frame, target, this.parts, this.colour);
            }
        }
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
