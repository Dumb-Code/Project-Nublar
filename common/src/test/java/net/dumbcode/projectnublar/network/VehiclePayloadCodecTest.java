package net.dumbcode.projectnublar.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The three vehicle payloads read back what they wrote, and no value passes its bounds. */
class VehiclePayloadCodecTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theDriversStateRoundTrips() {
        VehicleStatePayload state = new VehicleStatePayload(70_000, 0x4_7FFF, -31.5F, (byte) 2);
        VehicleStatePayload read = roundTrip(VehicleStatePayload.STREAM_CODEC, state);
        assertEquals(state, read);
        assertEquals(70_000, read.vehicleId());
        assertEquals(0x4_7FFF, read.bits());
        assertEquals(-31.5F, read.roll());
        assertEquals(2, read.landing());
    }

    @Test
    void anActionRoundTrips() {
        for (byte action = 0; action <= 6; action++) {
            VehicleActionPayload press = new VehicleActionPayload(12, action);
            assertEquals(press, roundTrip(VehicleActionPayload.STREAM_CODEC, press));
        }
        List<Byte> actions =
                List.of(
                        VehicleActionPayload.SEAT,
                        VehicleActionPayload.LIGHTS,
                        VehicleActionPayload.ROOF,
                        VehicleActionPayload.WINCH,
                        VehicleActionPayload.HORN,
                        VehicleActionPayload.HORN_OFF,
                        VehicleActionPayload.UNLASH);
        assertEquals(
                List.of((byte) 0, (byte) 1, (byte) 2, (byte) 3, (byte) 4, (byte) 5, (byte) 6),
                actions);
    }

    @Test
    void aCorrectionRoundTrips() {
        VehicleCorrectionPayload correction =
                new VehicleCorrectionPayload(12, -29_999_000.123, -63.5, 1.0E-7, 179.5F, -45.0F);
        assertEquals(correction, roundTrip(VehicleCorrectionPayload.STREAM_CODEC, correction));
    }

    /** What a changed client writes by hand: the server reads bounded values and no error. */
    @Test
    void aForgedStateIsBroughtInsideItsBounds() {
        VehicleStatePayload read = readForged(-1, 90.0F, 7);
        assertEquals(0x4_7FFF, read.bits(), "only the driver's sixteen bits");
        assertEquals(32.0F, read.roll());
        assertEquals(0, read.landing(), "an unknown landing is none");

        assertEquals(-32.0F, readForged(0, Float.NEGATIVE_INFINITY, 1).roll());
        assertEquals(0.0F, readForged(0, Float.NaN, 1).roll());
        assertEquals(1, readForged(0, 0.0F, 1).landing());
        assertEquals(0, readForged(0x3_8000, 0.0F, 0).bits(), "the lights are the server's own");
    }

    private static VehicleStatePayload readForged(int bits, float roll, int landing) {
        RegistryFriendlyByteBuf buffer = newBuffer();
        buffer.writeVarInt(12);
        buffer.writeVarInt(bits);
        buffer.writeFloat(roll);
        buffer.writeByte(landing);
        return VehicleStatePayload.STREAM_CODEC.decode(buffer);
    }

    private static <T> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T payload) {
        RegistryFriendlyByteBuf buffer = newBuffer();
        codec.encode(buffer, payload);
        T read = codec.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "the decoder must read every byte");
        return read;
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
    }
}
