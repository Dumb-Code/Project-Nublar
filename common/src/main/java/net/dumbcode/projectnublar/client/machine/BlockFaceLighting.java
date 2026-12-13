package net.dumbcode.projectnublar.client.machine;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Lights a machine's GeckoLib model the way the game lights the machine's idle block model when
 * that model has {@code "ambientocclusion": false} (the flat block lighter), so a machine keeps
 * one brightness when its look moves between the block model and {@link MachineRenderer}. It sits
 * between GeckoLib and the frame's buffer and changes three values of each vertex, from the
 * vertex's normal:
 * <ul>
 * <li>The colour is multiplied by the face shade of the level's {@link CardinalLighting} (in the
 *     Overworld 1.0 up, 0.8 north and south, 0.6 east and west, 0.5 down), which the block lighter
 *     bakes into a block model's vertex colour. A normal between faces gets a blend weighted by
 *     the squares of its parts, so a turning bone changes its shade smoothly ({@link #shade}).</li>
 * <li>The light comes from the cell next to the master on that side, with a fallback for
 *     neighbours that give no light (see {@link #sample}).</li>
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
 * lights change only with ticks, and {@link #wrap} hands it the frame's buffer. Client render
 * thread only.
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

    /** The packed light of each face direction, by {@link Direction#get3DDataValue}. */
    private final int[] faceLight = new int[DIRECTIONS.length];
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
    private CardinalLighting lighting = CardinalLighting.DEFAULT;
    /** The game tick of the last {@link #sample}; none before the first. */
    private long sampledTick = Long.MIN_VALUE;
    /** The frame buffer that {@link #wrap} gave last; null before the first frame. */
    private @Nullable VertexConsumer buffer;

    /**
     * Samples the six neighbours once per tick with the master's state, like the flat block
     * lighter. Vanilla can cull a face against a solid block. A machine face can extend beyond
     * that block, so a zero sample would black out the exposed part too.
     *
     * <p>Only zero samples inherit the highest sky and block light across the six neighbours.
     * This keeps an exposed side as bright as open sky without flattening shaded faces. If all
     * six are dark, use the master's light as vanilla does for a block entity. A machine in
     * complete darkness stays dark.
     *
     * @param level       the client level
     * @param master      the master cell
     * @param masterState the master's block state
     * @param gameTime    the level's game time
     */
    void sample(BlockAndTintGetter level, BlockPos master, BlockState masterState,
            long gameTime) {
        if (gameTime == this.sampledTick) {
            return;
        }
        this.sampledTick = gameTime;
        int brightest = 0;
        for (Direction direction : DIRECTIONS) {
            this.probe.setWithOffset(master, direction);
            int light = LightCoordsUtil.getLightCoords(
                    LightCoordsUtil.BrightnessGetter.DEFAULT, level, masterState, this.probe);
            this.faceLight[direction.get3DDataValue()] = light;
            brightest = LightCoordsUtil.max(brightest, light);
        }
        if (brightest == 0) {
            brightest = LightCoordsUtil.getLightCoords(
                    LightCoordsUtil.BrightnessGetter.DEFAULT, level, masterState, master);
        }
        for (int i = 0; i < this.faceLight.length; i++) {
            if (this.faceLight[i] == 0) {
                this.faceLight[i] = brightest;
            }
        }
        this.lighting = level.cardinalLighting();
    }

    /**
     * Returns this lighting, which writes into {@code buffer} until the next call.
     *
     * @param buffer the frame's buffer
     * @return this
     */
    VertexConsumer wrap(VertexConsumer buffer) {
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        return this;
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
     * Returns the face shade of a normal: the shade of its face for a normal along an axis, else
     * a blend of the shades of the faces it leans to, weighted by the squares of its parts. A
     * zero normal gets the up shade, as a block face with no shade does.
     *
     * @param lighting the level's face shades
     * @param x        the normal's x part; the normal need not be unit length
     * @param y        the normal's y part
     * @param z        the normal's z part
     * @return the shade, from the lowest to the highest face shade
     */
    static float shade(CardinalLighting lighting, float x, float y, float z) {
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
     * Returns the face that a normal points to most; a tie goes to up or down first, then to
     * east or west.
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
        if (absY >= absX && absY >= absZ) {
            return y >= 0.0F ? Direction.UP : Direction.DOWN;
        }
        if (absX >= absZ) {
            return x >= 0.0F ? Direction.EAST : Direction.WEST;
        }
        return z >= 0.0F ? Direction.SOUTH : Direction.NORTH;
    }

    /** Writes the vertex with its face's shade, its face's light and the light's normal. */
    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay,
            int light, float normalX, float normalY, float normalZ) {
        int shaded = ARGB.scaleRGB(color, shade(this.lighting, normalX, normalY, normalZ));
        int faceLightCoords =
                this.faceLight[nearestFace(normalX, normalY, normalZ).get3DDataValue()];
        buffer().addVertex(x, y, z, shaded, u, v, overlay, faceLightCoords, LIGHT_X, LIGHT_Y,
                LIGHT_Z);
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
