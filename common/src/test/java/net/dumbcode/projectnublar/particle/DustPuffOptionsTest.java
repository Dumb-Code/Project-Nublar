package net.dumbcode.projectnublar.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The command and packet forms of a dust puff, including its starting opacity. */
class DustPuffOptionsTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theCodecKeepsColourAlphaAndScale() {
        Codec<DustPuffOptions> codec = DustPuffOptions.CODEC.codec();
        JsonElement command =
                JsonParser.parseString(
                        """
                        {"color":[0.5,0.5,0.5,0.8],"scale":1.5}
                        """);
        assertEquals(
                new DustPuffOptions(0xCC7F_7F7F, 1.5F),
                codec.parse(JsonOps.INSTANCE, command).getOrThrow());

        DustPuffOptions puff = new DustPuffOptions(0x8040_2010, 2.25F);
        JsonElement encoded = codec.encodeStart(JsonOps.INSTANCE, puff).getOrThrow();
        assertEquals(puff, codec.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }

    @Test
    void aScaleOutsideItsRangeIsRefused() {
        Codec<DustPuffOptions> codec = DustPuffOptions.CODEC.codec();
        JsonObject input = new JsonObject();
        input.addProperty("color", 0xFF00_8040);
        for (float scale : new float[] {0.01F, 4.0F}) {
            input.addProperty("scale", scale);
            assertEquals(
                    new DustPuffOptions(0xFF00_8040, scale),
                    codec.parse(JsonOps.INSTANCE, input).getOrThrow());
        }
        for (float scale : new float[] {0.009F, 4.001F}) {
            input.addProperty("scale", scale);
            assertTrue(codec.parse(JsonOps.INSTANCE, input).isError());
            assertThrows(IllegalArgumentException.class, () -> new DustPuffOptions(0, scale));
        }
        assertThrows(IllegalArgumentException.class, () -> new DustPuffOptions(0, Float.NaN));
    }

    @Test
    void theStreamCodecKeepsBothValues() {
        DustPuffOptions puff = new DustPuffOptions(0xA123_4567, 1.75F);
        ByteBuf buffer = Unpooled.buffer();
        try {
            DustPuffOptions.STREAM_CODEC.encode(buffer, puff);
            assertEquals(8, buffer.readableBytes());
            assertEquals(0xA123_4567, buffer.getInt(0));
            assertEquals(1.75F, buffer.getFloat(4));
            assertEquals(puff, DustPuffOptions.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
