package net.dumbcode.projectnublar.network.s2c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.ColourTrialResult;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link ColourTrialPayload}, the colour try that the server sends at a press of a colour button
 * (F1.5 Task 11): it reads back exactly what it wrote, and the decode refuses more than {@link
 * DinoData#MAX_LAYER_COLOURS} colours, a value out of range and an unknown result.
 */
class ColourTrialPayloadTest {
    private static final int MENU_ID = 7;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theTrialPayloadRoundTrips() {
        ColourTrialPayload trial =
                new ColourTrialPayload(
                        MENU_ID,
                        ColourTrialResult.NATURAL,
                        Map.of(
                                VariantLayer.ownSet("base"),
                                new LayerColour(0x4A6B2F, 80, 100, 65),
                                new VariantLayer("sorna", "body-stripes"),
                                LayerColour.of(0xD9C7A0)));
        ColourTrialPayload locked =
                new ColourTrialPayload(MENU_ID, ColourTrialResult.LOCKED, Map.of());

        assertEquals(trial, roundTrip(trial));
        assertEquals(locked, roundTrip(locked));
    }

    /**
     * The bytes of 97 colours fail the decode before a colour is read; 96 decode. The constructor
     * refuses 97 on the sending side as well.
     */
    @Test
    void ninetySevenLayerColoursAreRefused() {
        int max = DinoData.MAX_LAYER_COLOURS;
        assertEquals(96, max);
        assertEquals(max, ColourTrialPayload.STREAM_CODEC.decode(wireBytes(max)).colours().size());

        RegistryFriendlyByteBuf tooMany = wireBytes(max + 1);
        assertThrows(DecoderException.class, () -> ColourTrialPayload.STREAM_CODEC.decode(tooMany));
        assertThrows(
                IllegalArgumentException.class,
                () -> new ColourTrialPayload(MENU_ID, ColourTrialResult.RANDOM, colours(max + 1)));
    }

    @Test
    void aLayerPercentAboveOneHundredFailsToDecode() {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        buf.writeVarInt(ColourTrialResult.RANDOM.id());
        buf.writeVarInt(1);
        buf.writeUtf("");
        buf.writeUtf("base");
        buf.writeVarInt(0x336633);
        buf.writeVarInt(100);
        buf.writeVarInt(101);
        buf.writeVarInt(100);

        assertThrows(DecoderException.class, () -> ColourTrialPayload.STREAM_CODEC.decode(buf));
    }

    /** A layer that comes twice fails the decode, as it fails the load of a save (D811). */
    @Test
    void aLayerTwiceFailsToDecode() {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        buf.writeVarInt(ColourTrialResult.RANDOM.id());
        buf.writeVarInt(2);
        for (int colour : new int[] {0x336633, 0x663333}) {
            buf.writeUtf("sorna");
            buf.writeUtf("base");
            buf.writeVarInt(colour);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
        }

        assertThrows(DecoderException.class, () -> ColourTrialPayload.STREAM_CODEC.decode(buf));
    }

    @Test
    void anUnknownResultFailsToDecode() {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        buf.writeVarInt(ColourTrialResult.values().length);
        buf.writeVarInt(0);

        assertThrows(DecoderException.class, () -> ColourTrialPayload.STREAM_CODEC.decode(buf));
    }

    private static ColourTrialPayload roundTrip(ColourTrialPayload trial) {
        RegistryFriendlyByteBuf buf = newBuffer();
        ColourTrialPayload.STREAM_CODEC.encode(buf, trial);
        ColourTrialPayload read = ColourTrialPayload.STREAM_CODEC.decode(buf);
        assertEquals(0, buf.readableBytes(), "the decoder must read every byte the encoder wrote");
        return read;
    }

    /** The wire format written by hand: the menu id, the result, the count, then the colours. */
    private static RegistryFriendlyByteBuf wireBytes(int count) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        buf.writeVarInt(ColourTrialResult.RANDOM.id());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeUtf("");
            buf.writeUtf("layer" + i);
            buf.writeVarInt(0x336633);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
        }
        return buf;
    }

    private static Map<VariantLayer, LayerColour> colours(int count) {
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (int i = 0; i < count; i++) {
            colours.put(VariantLayer.ownSet("layer" + i), LayerColour.of(0x336633));
        }
        return colours;
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
