package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.TyreMark;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The command and packet forms of the vehicle particles, and the values that both refuse. */
class VehicleParticleOptionsTest {
    private static ParticleType<VehicleParticleOptions> type;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        type = VehicleParticleOptions.newType();
    }

    @Test
    void aPuffKeepsItsValuesInACommandAndInAPacket() {
        JsonElement command =
                JsonParser.parseString(
                        """
                        {"color":[0.5,0.5,0.5,0.8],"size":2.5,"life":26}
                        """);
        VehicleParticleOptions puff = new VehicleParticleOptions(type, 0xCC7F_7F7F, 2.5F, 26);
        assertEquals(puff, parse(type.codec().codec(), command));
        assertEquals(puff, throughJson(type.codec().codec(), puff));
        assertPacketKeeps(puff);
    }

    @Test
    void aPuffFromAnExhaustKeepsItsSizeAtBirth() {
        JsonElement command =
                JsonParser.parseString(
                        """
                        {"color":[0.5,0.5,0.5,0.8],"size":0.5,"life":20,"birth":0.25}
                        """);
        VehicleParticleOptions puff =
                new VehicleParticleOptions(type, 0xCC7F_7F7F, 0.5F, 20, 0.25F);
        assertEquals(puff, parse(type.codec().codec(), command));
        assertEquals(puff, throughJson(type.codec().codec(), puff));
        assertPacketKeeps(puff);
    }

    @Test
    void aPuffWithNoSizeAtBirthInItsCommandIsBornWithItsFullSize() {
        assertEquals(1.0F, parse(type.codec().codec(), puffJson("0.5", "20")).birthShare());
        assertEquals(1.0F, new VehicleParticleOptions(type, -1, 0.5F, 20).birthShare());
    }

    @Test
    void aSizeAtBirthOutsideNothingToFullIsRefused() {
        for (float share : new float[] {0.0F, -0.1F, 1.01F, Float.NaN}) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new VehicleParticleOptions(type, -1, 0.5F, 20, share),
                    "share " + share);
        }
        for (String share : new String[] {"0.0", "-0.1", "1.01"}) {
            JsonElement command =
                    JsonParser.parseString(
                            "{\"color\":-1,\"size\":0.5,\"life\":20,\"birth\":" + share + "}");
            assertTrue(isRefused(type.codec().codec(), command), share);
        }
    }

    private static void assertPacketKeeps(VehicleParticleOptions puff) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            StreamCodec<ByteBuf, VehicleParticleOptions> codec = packetForm();
            codec.encode(buffer, puff);
            assertEquals(13, buffer.readableBytes());
            assertEquals(puff, codec.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test
    void aSizeOrALifeOutsideItsRangeIsRefused() {
        assertEquals(8.0F, parse(type.codec().codec(), puffJson("8.0", "200")).sizeBlocks());
        for (String size : new String[] {"0.0", "-1.0", "8.01", "1e40"}) {
            assertTrue(isRefused(type.codec().codec(), puffJson(size, "20")), size);
        }
        for (String life : new String[] {"0", "-5", "201"}) {
            assertTrue(isRefused(type.codec().codec(), puffJson("1.0", life)), life);
        }
        for (float size : new float[] {0.0F, 8.01F, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertPacketIsRefused(size, 20);
        }
        assertPacketIsRefused(1.0F, 0);
        assertPacketIsRefused(1.0F, 201);
    }

    private static void assertPacketIsRefused(float size, int life) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            buffer.writeInt(0xFFFF_FFFF);
            buffer.writeFloat(size);
            VarInt.write(buffer, life);
            buffer.writeFloat(1.0F);
            assertThrows(
                    IllegalArgumentException.class,
                    () -> packetForm().decode(buffer),
                    "size " + size + ", life " + life);
        } finally {
            buffer.release();
        }
    }

    @Test
    void aTyreMarkKeepsItsValuesInACommandAndInAPacket() {
        JsonElement command =
                JsonParser.parseString(
                        """
                        {"tread":"truck","yaw":-90.0,"print":[0.25,1.0]}
                        """);
        TyreMark mark = new TyreMark(Tread.TRUCK, -90.0F, 0.25F, 1.0F);
        assertEquals(mark, parse(TyreMark.CODEC.codec(), command));
        assertEquals(mark, throughJson(TyreMark.CODEC.codec(), mark));

        ByteBuf buffer = Unpooled.buffer();
        try {
            TyreMark.STREAM_CODEC.encode(buffer, mark);
            assertEquals(13, buffer.readableBytes());
            assertEquals(1, buffer.getByte(0));
            assertEquals(mark, TyreMark.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test
    void anUnknownTreadInAPacketIsTheJeeps() {
        for (int id : new int[] {-1, 2, 300}) {
            ByteBuf buffer = Unpooled.buffer();
            try {
                VarInt.write(buffer, id);
                assertEquals(Tread.JEEP, Tread.STREAM_CODEC.decode(buffer), "id " + id);
            } finally {
                buffer.release();
            }
        }
    }

    @Test
    void aTyreMarkWithNoPartOfThePrintOrNoRealYawIsRefused() {
        assertEquals(
                new TyreMark(Tread.JEEP, 0.0F, 0.0F, 1.0F),
                parse(TyreMark.CODEC.codec(), markJson("0.0", "[0.0,1.0]")));
        for (String print : new String[] {"[0.5,0.5]", "[0.6,0.4]", "[-0.1,0.5]", "[0.5,1.1]"}) {
            assertTrue(isRefused(TyreMark.CODEC.codec(), markJson("0.0", print)), print);
        }
        assertTrue(isRefused(TyreMark.CODEC.codec(), markJson("1e40", "[0.0,1.0]")));

        for (float[] mark :
                new float[][] {
                    {Float.NaN, 0.0F, 1.0F},
                    {Float.NEGATIVE_INFINITY, 0.0F, 1.0F},
                    {0.0F, 0.5F, 0.5F},
                    {0.0F, -0.1F, 0.5F},
                    {0.0F, 0.5F, 1.1F},
                    {0.0F, Float.NaN, 1.0F},
                    {0.0F, 0.0F, Float.NaN}
                }) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new TyreMark(Tread.JEEP, mark[0], mark[1], mark[2]));
        }
    }

    @SuppressWarnings("unchecked") // newType makes the packet form for a plain ByteBuf.
    private static StreamCodec<ByteBuf, VehicleParticleOptions> packetForm() {
        StreamCodec<?, VehicleParticleOptions> codec = type.streamCodec();
        return (StreamCodec<ByteBuf, VehicleParticleOptions>) codec;
    }

    private static JsonElement puffJson(String size, String life) {
        return JsonParser.parseString("{\"color\":-1,\"size\":" + size + ",\"life\":" + life + "}");
    }

    private static JsonElement markJson(String yaw, String print) {
        return JsonParser.parseString(
                "{\"tread\":\"jeep\",\"yaw\":" + yaw + ",\"print\":" + print + "}");
    }

    private static <T> T parse(Codec<T> codec, JsonElement json) {
        return codec.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    private static <T> T throughJson(Codec<T> codec, T value) {
        return parse(codec, codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow());
    }

    private static <T> boolean isRefused(Codec<T> codec, JsonElement json) {
        return codec.parse(JsonOps.INSTANCE, json).isError();
    }
}
