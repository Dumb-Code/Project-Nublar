package net.dumbcode.projectnublar.network.c2s;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The server must refuse client packets whose values the game's own screens cannot produce,
 * and must accept every value they can produce (a refusal there would be a gameplay change).
 * Each test puts a value one step outside a bound and one step inside it.
 *
 * <p>The bounds come from the screens: the layer percents of {@link LayerColour} (0 to 100,
 * checked at decode) and the places of an egg on the Incubator's bed, whose marker lies under no
 * control of the screen. The edit packet's other values are the edit check's
 * ({@code EditRulesCheckTest}, F1.5 Task 10).
 */
class PacketValidationTest {
    /** The base layer of the animal's own set. */
    private static final VariantLayer BASE = VariantLayer.ownSet("base");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * A layer percent is 0 to 100 ({@link LayerColour}): a packet with one above it fails to
     * decode, so it never reaches the handler.
     */
    @Test
    void editInfoWithALayerPercentAbove100FailsToDecode() {
        RegistryFriendlyByteBuf above = editPacketWithLayerOpacity(101);
        assertThrows(DecoderException.class, () -> UpdateEditInfoPacket.STREAM_CODEC.decode(above));

        UpdateEditInfoPacket packet =
                UpdateEditInfoPacket.STREAM_CODEC.decode(editPacketWithLayerOpacity(100));
        assertEquals(Map.of(BASE, LayerColour.of(0xFF0000)), packet.info().layerColours());
    }

    /**
     * The bytes of an edit packet whose one layer colour has the opacity {@code percent}, written
     * by hand.
     */
    private static RegistryFriendlyByteBuf editPacketWithLayerOpacity(int percent) {
        DinoData data = new DinoData().withLayerColours(Map.of(BASE, LayerColour.of(0xFF0000)));
        CompoundTag tag =
                (CompoundTag) DinoData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        ListTag layers = tag.getListOrEmpty("layerColours");
        layers.getCompoundOrEmpty(0).putInt("opacity", percent);
        tag.put("layerColours", layers);
        RegistryFriendlyByteBuf buf = RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
        buf.writeNbt(tag);
        BlockPos.STREAM_CODEC.encode(buf, BlockPos.ZERO);
        // The view version and the request number (F1.5b Task 16).
        buf.writeVarInt(0);
        buf.writeVarInt(1);
        return buf;
    }

    @Test
    void aPlacedEggIsInsideTheBedPane() {
        assertTrue(PlaceIncubatorEggPacket.isValid(8, 30));
        assertTrue(PlaceIncubatorEggPacket.isValid(149, 90));
        assertFalse(PlaceIncubatorEggPacket.isValid(7, 30));
        assertFalse(PlaceIncubatorEggPacket.isValid(150, 90));
        assertFalse(PlaceIncubatorEggPacket.isValid(8, 29));
        assertFalse(PlaceIncubatorEggPacket.isValid(149, 91));
    }

    @Test
    void aMovedEggIsInsideTheBedPane() {
        assertTrue(MoveIncubatorEggPacket.isValid(0, 8, 30));
        assertTrue(MoveIncubatorEggPacket.isValid(0, 149, 90));
        assertFalse(MoveIncubatorEggPacket.isValid(0, 7, 30));
        assertFalse(MoveIncubatorEggPacket.isValid(0, 150, 90));
        assertFalse(MoveIncubatorEggPacket.isValid(0, 8, 29));
        assertFalse(MoveIncubatorEggPacket.isValid(0, 149, 91));
    }

    @Test
    void aMovedEggIsInOneOfTheNinePlaces() {
        assertTrue(MoveIncubatorEggPacket.isValid(0, 58, 60));
        assertTrue(MoveIncubatorEggPacket.isValid(8, 58, 60));
        assertFalse(MoveIncubatorEggPacket.isValid(-1, 58, 60));
        // Slot 9 is the plant matter.
        assertFalse(MoveIncubatorEggPacket.isValid(9, 58, 60));
    }
}
