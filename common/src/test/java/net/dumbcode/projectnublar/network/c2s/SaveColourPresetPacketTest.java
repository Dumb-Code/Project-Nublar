package net.dumbcode.projectnublar.network.c2s;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SaveColourPresetPacket}, "Save preset" in the colour control (F1.5 Task 11, D584): it
 * reads back exactly what it wrote, and the decode refuses more than {@link
 * DinoData#MAX_LAYER_COLOURS} colours before it reads one. The server's check of the preset is
 * {@code ColourPresetsTest}'s.
 */
class SaveColourPresetPacketTest {
    private static final int MENU_ID = 3;
    private static final int VIEW_VERSION = 12;
    private static final int REQUEST = 5;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void thePresetPacketRoundTrips() {
        SaveColourPresetPacket packet =
                new SaveColourPresetPacket(
                        MENU_ID,
                        EntityTypes.HORSE,
                        Map.of(
                                VariantLayer.ownSet("base"),
                                new LayerColour(0x6B4F2A, 90, 100, 70),
                                VariantLayer.ownSet("belly"),
                                LayerColour.of(0xE0D2B4)),
                        VIEW_VERSION,
                        REQUEST);
        RegistryFriendlyByteBuf buf = newBuffer();

        SaveColourPresetPacket.STREAM_CODEC.encode(buf, packet);

        assertEquals(packet, SaveColourPresetPacket.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes(), "the decoder must read every byte the encoder wrote");
    }

    /**
     * The bytes of 97 colours fail the decode; 96 decode. The constructor refuses 97 on the sending
     * side as well.
     */
    @Test
    void ninetySevenLayerColoursAreRefused() {
        int max = DinoData.MAX_LAYER_COLOURS;
        assertEquals(
                max, SaveColourPresetPacket.STREAM_CODEC.decode(wireBytes(max)).colours().size());

        RegistryFriendlyByteBuf tooMany = wireBytes(max + 1);
        assertThrows(
                DecoderException.class, () -> SaveColourPresetPacket.STREAM_CODEC.decode(tooMany));
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (int i = 0; i <= max; i++) {
            colours.put(VariantLayer.ownSet("layer" + i), LayerColour.of(0x336633));
        }
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new SaveColourPresetPacket(
                                MENU_ID, EntityTypes.HORSE, colours, VIEW_VERSION, REQUEST));
    }

    /** A layer that comes twice fails the decode, as it fails the load of a save (D811). */
    @Test
    void aLayerTwiceFailsToDecode() {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        EntityType.STREAM_CODEC.encode(buf, EntityTypes.HORSE);
        buf.writeVarInt(2);
        for (int colour : new int[] {0x336633, 0x663333}) {
            buf.writeUtf("sorna");
            buf.writeUtf("base");
            buf.writeVarInt(colour);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
        }

        assertThrows(DecoderException.class, () -> SaveColourPresetPacket.STREAM_CODEC.decode(buf));
    }

    /**
     * The wire format written by hand: the menu id, the shown dinosaur, the count, the colours,
     * then the view version and the request number.
     */
    private static RegistryFriendlyByteBuf wireBytes(int count) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        EntityType.STREAM_CODEC.encode(buf, EntityTypes.HORSE);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeUtf("");
            buf.writeUtf("layer" + i);
            buf.writeVarInt(0x336633);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
            buf.writeVarInt(100);
        }
        buf.writeVarInt(VIEW_VERSION);
        buf.writeVarInt(REQUEST);
        return buf;
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(
                        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
