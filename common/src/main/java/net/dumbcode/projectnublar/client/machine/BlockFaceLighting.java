package net.dumbcode.projectnublar.client.machine;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * Lights a machine's GeckoLib model the way the game lights the machine's idle block model when
 * that model has {@code "ambientocclusion": false} (the flat block lighter), so a machine keeps
 * one brightness when its look moves between the block model and {@link MachineRenderer}. It sits
 * between GeckoLib and the frame's buffer and changes three values of each vertex, from the
 * vertex's normal:
 * <ul>
 * <li>The colour is multiplied by the face shade of the level's {@link CardinalLighting} (in the
 *     Overworld 1.0 up, 0.8 north and south, 0.6 east and west, 0.5 down), which the block lighter
 *     bakes into a block model's vertex colour. A sloped face gets the shade that the loader's
 *     block lighter gives it: the shade of its nearest face, or a blend ({@link #shade}). A part
 *     on its way round always gets the blend. A glass reflection keeps its own colour.
 *     </li>
 * <li>The light comes from the cell that the block lighter asks: the cell next to the master on
 *     that side for a straight face at or past the master cell's edge, the master cell for every
 *     other face. A neighbour that gives no light has a fallback (see {@link #sample}).</li>
 * <li>The normal is the direction of the level's first diffuse light ({@code Lighting}'s
 *     {@code DIFFUSE_LIGHT_0}, the same in the Nether), so the entity shader's own directional
 *     light gives 1.0 and adds nothing. In the Nether it gives about 0.995 after the normal is
 *     packed into bytes. A shader pack that lights by the vertex normal sees every face of a
 *     drawn machine facing that light.</li>
 * </ul>
 * GeckoLib writes each cube vertex in one {@link #addVertex(float, float, float, int, float,
 * float, int, int, float, float, float)} call; a vertex written field by field passes through
 * unchanged.
 * <p>
 * One instance per machine: {@link #sample} reads its lights at most once per game tick, as
 * lights change only with ticks, and {@link #wrap} hands it the frame's buffer and the place of
 * the master cell. Client render thread only.
 */
final class BlockFaceLighting implements VertexConsumer {
    /** The length of the diffuse light's direction (0.2, 1.0, -0.7) before it is made unit. */
    private static final float LIGHT_LENGTH = (float) Math.sqrt(0.2 * 0.2 + 1.0 + 0.7 * 0.7);
    /** The x part of the normal that every vertex gets: the level's first diffuse light. */
    private static final float LIGHT_X = 0.2F / LIGHT_LENGTH;
    /** The y part of the normal that every vertex gets. */
    private static final float LIGHT_Y = 1.0F / LIGHT_LENGTH;
    /** The z part of the normal that every vertex gets. */
    private static final float LIGHT_Z = -0.7F / LIGHT_LENGTH;
    private static final Direction[] DIRECTIONS = Direction.values();
    /**
     * How close to the master cell's edge, in blocks, a face counts as on it. The block lighter
     * takes 0.0001; a vertex here is relative to the camera, so it also has the rounding of a far
     * machine.
     */
    private static final float EDGE_TOLERANCE = 1.0E-3F;
    /** The least share of a normal's squared length along one axis for a straight face. */
    private static final float STRAIGHT_SHARE = 0.9999F;
    /** How far the parts of a unit normal may differ, by rounding, in a tie between two faces. */
    private static final float TIE_TOLERANCE = 1.0E-5F;

    /** The packed light of each face direction, by {@link Direction#get3DDataValue}. */
    private final int[] faceLight = new int[DIRECTIONS.length];
    /** The packed light of the master cell. */
    private int masterLight;
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
    private CardinalLighting lighting = CardinalLighting.DEFAULT;
    private final BooleanSupplier slopeRule;
    /** The answer of {@link #slopeRule} at the last {@link #sample}. */
    private boolean blendsSlopes;
    /** The game tick of the last {@link #sample}; none before the first. */
    private long sampledTick = Long.MIN_VALUE;
    /** The frame buffer that {@link #wrap} gave last; null before the first frame. */
    private @Nullable VertexConsumer buffer;
    /** The master cell's lowest corner in the space of the frame's vertices. */
    private float cornerX;
    private float cornerY;
    private float cornerZ;
    private double frameTick;
    private boolean glint;
    private @Nullable GeoBone turnRoot;
    private @Nullable Turn turn;
    private @Nullable Turn activeTurn;
    /** Whether the vertices belong to a part that the pass leaves out. */
    private boolean muted;
    private final Matrix4f toRest = new Matrix4f();
    private final Vector3f restPoint = new Vector3f();
    private final Vector3f restNormal = new Vector3f();

    /**
     * Makes the lighting of one machine.
     *
     * @param slopeRule whether the loader's block lighter blends the shade of a sloped face
     *                  ({@code IPlatformHelper.blendsSlopedFaceShade}); each new {@link #sample}
     *                  asks it, since a player can change it while the game runs
     */
    BlockFaceLighting(BooleanSupplier slopeRule) {
        this.slopeRule = slopeRule;
    }

    /**
     * Samples the master cell and the six neighbours once per tick with the master's state, like
     * the flat block lighter. Vanilla can cull a face against a solid block. A machine face can
     * extend beyond that block, so a zero sample would black out the exposed part too.
     *
     * <p>Only zero samples inherit the highest sky and block light across the six neighbours.
     * This keeps an exposed side as bright as open sky without flattening shaded faces. If all
     * six are dark, use the master's light as vanilla does for a block entity. A machine in
     * complete darkness stays dark.
     *
     * @param level       the client level
     * @param master      the master cell
     * @param masterState the master's block state
     * @param gameTime    the level's game time including the partial tick for moving faces
     */
    void sample(BlockAndTintGetter level, BlockPos master, BlockState masterState,
            double gameTime) {
        this.frameTick = gameTime;
        if ((long) gameTime == this.sampledTick) {
            return;
        }
        this.sampledTick = (long) gameTime;
        this.masterLight = LightCoordsUtil.getLightCoords(
                LightCoordsUtil.BrightnessGetter.DEFAULT, level, masterState, master);
        int brightest = 0;
        for (Direction direction : DIRECTIONS) {
            this.probe.setWithOffset(master, direction);
            int light = LightCoordsUtil.getLightCoords(
                    LightCoordsUtil.BrightnessGetter.DEFAULT, level, masterState, this.probe);
            this.faceLight[direction.get3DDataValue()] = light;
            brightest = LightCoordsUtil.max(brightest, light);
        }
        if (brightest == 0) {
            brightest = this.masterLight;
        }
        for (int i = 0; i < this.faceLight.length; i++) {
            if (this.faceLight[i] == 0) {
                this.faceLight[i] = brightest;
            }
        }
        this.lighting = level.cardinalLighting();
        this.blendsSlopes = this.slopeRule.getAsBoolean();
    }

    /**
     * Returns this lighting, which writes into {@code buffer} until the next call.
     *
     * @param buffer     the frame's buffer
     * @param masterPose the pose of the master cell before the model is turned: it only moves, so
     *                   its translation is the cell's lowest corner; not kept
     * @return this
     */
    VertexConsumer wrap(VertexConsumer buffer, Matrix4fc masterPose) {
        return wrap(buffer, masterPose, false);
    }

    VertexConsumer wrap(VertexConsumer buffer, Matrix4fc masterPose, boolean glint) {
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.glint = glint;
        this.cornerX = masterPose.m30();
        this.cornerY = masterPose.m31();
        this.cornerZ = masterPose.m32();
        this.activeTurn = null;
        return this;
    }

    /** Selects the moving branch for the next model passes. Null restores the ordinary draw. */
    void keepLightWhileTurned(@Nullable GeoBone root) {
        this.turnRoot = root;
    }

    void render(RenderPassInfo<?> pass, int colour) {
        if (this.turnRoot == null) {
            pass.model().render(pass, this, pass.packedLight(), pass.packedOverlay(), colour);
            return;
        }
        renderTurning(pass, null, DyePasses.WHOLE_MODEL, colour);
    }

    /**
     * Draws the bones of some parts alone, with the light and the shade that they have in the
     * whole model.
     *
     * @param pass   the render pass of the posed model
     * @param bones  the part of each bone of that model
     * @param parts  the parts to draw, one bit per part index
     * @param colour the colour that the texture is multiplied by, in ARGB
     */
    void render(RenderPassInfo<?> pass, PartBones bones, int parts, int colour) {
        if (this.turnRoot != null) {
            renderTurning(pass, bones, parts, colour);
            return;
        }
        for (GeoBone bone : pass.model().topLevelBones()) {
            bones.renderBranch(pass, bone, this, parts, colour);
        }
    }

    private void renderTurning(RenderPassInfo<?> pass, @Nullable PartBones bones, int parts,
            int colour) {
        GeoBone root = Objects.requireNonNull(this.turnRoot);
        if (this.turn == null || this.turn.root != root) {
            this.turn = new Turn(root);
        }
        this.turn.begin(pass.poseStack(), this.frameTick);
        for (GeoBone bone : pass.model().topLevelBones()) {
            renderBone(pass, bone, this.turn, false, bones, parts, colour);
        }
    }

    // GeckoLib has a listener at a pivot but none on leaving a bone. Bracket the branch
    // here and let GeckoLib draw unrelated branches, hidden cubes and locators as usual.
    // Without part bones the pass draws every part.
    private void renderBone(RenderPassInfo<?> pass, GeoBone bone, Turn motion, boolean moving,
            @Nullable PartBones bones, int parts, int colour) {
        int light = pass.packedLight();
        int overlay = pass.packedOverlay();
        moving = moving || bone == motion.root;
        if (!moving && !motion.below(bone)) {
            if (bones == null) {
                bone.positionAndRender(pass, this, light, overlay, colour);
            } else {
                bones.renderBranch(pass, bone, this, parts, colour);
            }
            return;
        }
        boolean drawn = bones == null || bones.isIn(bone, parts);
        PoseStack stack = pass.poseStack();
        stack.pushPose();
        try {
            RenderUtil.prepMatrixForBoneAndUpdateListeners(stack, bone, pass);
            if (moving) {
                motion.mapToRest(bone, stack.last().pose(), this.toRest);
                this.activeTurn = motion;
                // The turn counts the faces, so a part that is left out must still pass by.
                this.muted = !drawn;
            }
            if (moving || drawn) {
                bone.render(pass, stack, this, light, overlay, colour);
            }
            this.activeTurn = null;
            this.muted = false;
            if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
                for (GeoBone child : bone.children()) {
                    renderBone(pass, child, motion, moving, bones, parts, colour);
                }
            }
        } finally {
            this.activeTurn = null;
            this.muted = false;
            stack.popPose();
        }
    }

    /** The model's moving branch. Each layer visits the same cuboid faces in the same order. */
    private static final class Turn {
        /** Start value. Limit the visible shade change to 0.05 per game tick. */
        private static final float MAX_SHADE_STEP = 0.05F;
        // Leave room for rounding to an eight-bit vertex colour.
        private static final float STEP = MAX_SHADE_STEP - 1 / 255F;
        private static final int FACES_PER_CUBE = 6;
        private static final int VERTICES_PER_FACE = 4;
        private final GeoBone root;
        private final Matrix4f base = new Matrix4f();
        private final Matrix4f inverse = new Matrix4f();
        private final float[] shades;
        private int vertex;
        private double lastTick = Double.NEGATIVE_INFINITY;
        private float step;

        Turn(GeoBone root) {
            this.root = root;
            this.shades = new float[countCubes(root) * FACES_PER_CUBE];
        }

        private static int countCubes(GeoBone bone) {
            int count = bone instanceof CuboidGeoBone cuboid ? cuboid.cubes.length : 0;
            for (GeoBone child : bone.children()) {
                count += countCubes(child);
            }
            return count;
        }

        boolean below(GeoBone bone) {
            for (GeoBone parent = this.root.parent(); parent != null; parent = parent.parent()) {
                if (parent == bone) {
                    return true;
                }
            }
            return false;
        }

        void begin(PoseStack stack, double tick) {
            this.base.set(stack.last().pose());
            // A missing part emitted no faces. Its first visible frame has no prior shade.
            this.step = this.vertex == 0 || tick < this.lastTick
                    ? 1 : (float) (STEP * (tick - this.lastTick));
            this.vertex = 0;
            this.lastTick = tick;
        }

        // Rest * inverse(pose) removes the whole chain of turns, including the parent's
        // motion. A cube's own slope and the facing of the machine stay in the result.
        void mapToRest(GeoBone bone, Matrix4f pose, Matrix4f result) {
            result.set(this.base);
            restPose(bone, result);
            result.mul(pose.invert(this.inverse));
        }

        private static void restPose(GeoBone bone, Matrix4f result) {
            if (bone.parent() != null) {
                restPose(bone.parent(), result);
            }
            if (bone.baseRotX() != 0 || bone.baseRotY() != 0 || bone.baseRotZ() != 0) {
                float x = bone.pivotX() / 16;
                float y = bone.pivotY() / 16;
                float z = bone.pivotZ() / 16;
                result.translate(x, y, z).rotateZYX(bone.baseRotZ(), bone.baseRotY(),
                        bone.baseRotX()).translate(-x, -y, -z);
            }
        }

        float shade(float target) {
            int face = this.vertex / VERTICES_PER_FACE;
            if (this.vertex++ % VERTICES_PER_FACE == 0) {
                float last = this.shades[face];
                this.shades[face] = Math.clamp(target, last - this.step, last + this.step);
            }
            return this.shades[face];
        }
    }

    /**
     * Returns the buffer that {@link #wrap} gave.
     *
     * @throws IllegalStateException before the first {@link #wrap}
     */
    private VertexConsumer buffer() {
        VertexConsumer wrapped = this.buffer;
        if (wrapped == null) {
            throw new IllegalStateException("a machine vertex came before any frame buffer");
        }
        return wrapped;
    }

    /**
     * Returns the shade that the loader's block lighter gives a face of the idle block model with
     * this normal, in the level and by the slope rule of the last {@link #sample}.
     *
     * @param x the normal's x part; the normal is of unit length
     * @param y the normal's y part
     * @param z the normal's z part
     * @return the shade, from the lowest to the highest face shade
     */
    float shade(float x, float y, float z) {
        return this.blendsSlopes ? blendedShade(this.lighting, x, y, z)
                : this.lighting.byFace(nearestFace(x, y, z));
    }

    /**
     * Returns the shade of a normal's face for a normal along an axis, else a blend of the shades
     * of the faces it leans to, weighted by the squares of its parts. A zero normal gets the up
     * shade, as a block face with no shade does.
     *
     * @param lighting the level's face shades
     * @param x        the normal's x part; the normal need not be unit length
     * @param y        the normal's y part
     * @param z        the normal's z part
     * @return the shade, from the lowest to the highest face shade
     */
    static float blendedShade(CardinalLighting lighting, float x, float y, float z) {
        float xx = x * x;
        float yy = y * y;
        float zz = z * z;
        float sum = xx + yy + zz;
        if (sum == 0.0F) {
            return lighting.up();
        }
        float shade = xx * (x > 0.0F ? lighting.east() : lighting.west())
                + yy * (y > 0.0F ? lighting.up() : lighting.down())
                + zz * (z > 0.0F ? lighting.south() : lighting.north());
        return shade / sum;
    }

    /**
     * Gives a vertex the normal of every machine vertex, under which the entity shader's own
     * directional light adds nothing. The vertex colour must hold the face shade already.
     *
     * @param vertex the vertex that still needs its normal
     */
    static void evenNormal(VertexConsumer vertex) {
        vertex.setNormal(LIGHT_X, LIGHT_Y, LIGHT_Z);
    }

    /**
     * Returns the face that a normal of unit length points to most; a tie goes to up or down
     * first, then to east or west.
     *
     * @param x the normal's x part
     * @param y the normal's y part
     * @param z the normal's z part
     * @return the face direction
     */
    static Direction nearestFace(float x, float y, float z) {
        float absX = Math.abs(x);
        float absY = Math.abs(y);
        float absZ = Math.abs(z);
        if (absY + TIE_TOLERANCE >= Math.max(absX, absZ)) {
            return y >= 0.0F ? Direction.UP : Direction.DOWN;
        }
        if (absX >= absZ) {
            return x >= 0.0F ? Direction.EAST : Direction.WEST;
        }
        return z >= 0.0F ? Direction.SOUTH : Direction.NORTH;
    }

    /**
     * Returns the light of the cell that the block lighter asks for a face
     * ({@code BlockModelLighter.prepareQuadFlat}): the neighbour on the face's side for a straight
     * face at or past the master cell's edge, else the master cell. A moving face uses its
     * position and normal at rest.
     */
    private int light(float x, float y, float z, float normalX, float normalY, float normalZ) {
        Direction face = nearestFace(normalX, normalY, normalZ);
        Direction.Axis axis = face.getAxis();
        double along = axis.choose(normalX, normalY, normalZ);
        double lengthSqr = normalX * normalX + normalY * normalY + normalZ * normalZ;
        if (along * along < STRAIGHT_SHARE * lengthSqr) {
            return this.masterLight;
        }
        double place = axis.choose(x - this.cornerX, y - this.cornerY, z - this.cornerZ);
        boolean onEdge = face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? place > 1.0F - EDGE_TOLERANCE : place < EDGE_TOLERANCE;
        return onEdge ? this.faceLight[face.get3DDataValue()] : this.masterLight;
    }

    /** Writes the vertex with its face's shade, its face's light and the light's normal. */
    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay,
            int light, float normalX, float normalY, float normalZ) {
        float shade;
        int packed;
        if (this.activeTurn != null) {
            shade = this.activeTurn.shade(blendedShade(this.lighting, normalX, normalY, normalZ));
            if (this.muted) {
                return;
            }
            Vector3f point = this.toRest.transformPosition(x, y, z, this.restPoint);
            Vector3f normal = this.toRest.transformDirection(normalX, normalY, normalZ,
                    this.restNormal);
            packed = light(point.x, point.y, point.z, normal.x, normal.y, normal.z);
        } else {
            shade = shade(normalX, normalY, normalZ);
            packed = light(x, y, z, normalX, normalY, normalZ);
        }
        // A reflection lies over the glass and the egg behind it. Shading the reflection
        // like the side of the housing can leave a dark stripe across a white egg.
        int shaded = this.glint ? color : ARGB.scaleRGB(color, shade);
        buffer().addVertex(x, y, z, shaded, u, v, overlay,
                packed, LIGHT_X, LIGHT_Y, LIGHT_Z);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        buffer().addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        buffer().setColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer setColor(int color) {
        buffer().setColor(color);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        buffer().setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        buffer().setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        buffer().setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        buffer().setNormal(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        buffer().setLineWidth(width);
        return this;
    }
}
