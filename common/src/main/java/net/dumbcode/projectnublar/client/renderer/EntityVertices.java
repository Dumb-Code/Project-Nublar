package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.nio.ByteOrder;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryUtil;

/**
 * Writes many vertices of the entity format into a buffer of the game as one block of memory. The
 * bytes are those of {@link BufferBuilder#addVertex(float, float, float, int, float, float, int,
 * int, float, float, float)}, without its checks and its growth of the buffer for each vertex.
 *
 * <p>Only a {@link BufferBuilder} with vanilla's own entity format has such a block ({@link
 * #canWrite}). Iris gives the buffers of a shader pack a longer format, and another mod can wrap
 * them: then the caller adds each vertex by itself.
 */
final class EntityVertices {
    /** The size of a vertex: position, colour, texture, overlay, light, normal, one byte unused. */
    static final int BYTES = 36;

    /** The most vertices that {@link BufferBuilder} takes. */
    private static final int MOST_VERTICES = 16_777_215;

    private static final boolean IS_LITTLE_ENDIAN =
            ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;

    private EntityVertices() {}

    /**
     * Tells if a buffer takes a block.
     *
     * @param consumer the buffer that the game gave for a draw
     * @param count how many vertices come
     */
    static boolean canWrite(VertexConsumer consumer, int count) {
        return IS_LITTLE_ENDIAN
                && consumer instanceof BufferBuilder buffer
                && buffer.entityFormat
                && buffer.vertexSize == BYTES
                // The game writes each vertex of a line twice.
                && buffer.primitiveTopology == PrimitiveTopology.QUADS
                && count > 0
                && buffer.vertices <= MOST_VERTICES - count;
    }

    /**
     * Makes room for vertices. The caller must write all of them, with {@link #put}, before
     * anything else goes into the buffer.
     *
     * @return the address of the first one; each has {@link #BYTES}
     */
    static long begin(BufferBuilder buffer, int count) {
        buffer.ensureBuilding();
        buffer.endLastVertex();
        long first = buffer.buffer.reserve(count * BYTES);
        buffer.vertices += count;
        buffer.vertexPointer = first + (long) (count - 1) * BYTES;
        return first;
    }

    /**
     * Writes one vertex.
     *
     * @param at its address
     * @param abgr its colour ({@link ARGB#toABGR})
     * @param normal its normal ({@link #packNormal})
     */
    static void put(
            long at,
            float x,
            float y,
            float z,
            int abgr,
            float u,
            float v,
            int overlay,
            int light,
            int normal) {
        MemoryUtil.memPutFloat(at, x);
        MemoryUtil.memPutFloat(at + 4, y);
        MemoryUtil.memPutFloat(at + 8, z);
        MemoryUtil.memPutInt(at + 12, abgr);
        MemoryUtil.memPutFloat(at + 16, u);
        MemoryUtil.memPutFloat(at + 20, v);
        MemoryUtil.memPutInt(at + 24, overlay);
        MemoryUtil.memPutInt(at + 28, light);
        MemoryUtil.memPutInt(at + 32, normal);
    }

    /** Packs a normal into the three bytes of a vertex, and 0 for the unused one. */
    static int packNormal(float x, float y, float z) {
        return packed(x) | packed(y) << 8 | packed(z) << 16;
    }

    private static int packed(float part) {
        return (int) (Mth.clamp(part, -1, 1) * 127) & 0xFF;
    }
}
