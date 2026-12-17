package net.dumbcode.projectnublar.network.c2s;

import static net.dumbcode.projectnublar.network.c2s.UpdateIncubatorSlotPacket.EGG_AREA_END_X;
import static net.dumbcode.projectnublar.network.c2s.UpdateIncubatorSlotPacket.EGG_AREA_END_Y;
import static net.dumbcode.projectnublar.network.c2s.UpdateIncubatorSlotPacket.EGG_AREA_START;
import static net.dumbcode.projectnublar.network.c2s.UpdateIncubatorSlotPacket.FIRST_EGG_MENU_INDEX;
import static net.dumbcode.projectnublar.network.c2s.UpdateIncubatorSlotPacket.LAST_EGG_MENU_INDEX;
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
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.menutypes.IncubatorMenu;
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
 * checked at decode) and the egg bed {@code IncubatorScreen} draws
 * ({@link IncubatorMenu#BED_OFFSET}, {@link IncubatorMenu#BED_WIDTH},
 * {@link IncubatorMenu#BED_HEIGHT}). The edit packet's other values are the edit check's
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
    void slotIndexOutOfRangeIsRejected() {
        // Menu slot 0 is the plant-matter input, so the egg slots start at 1.
        assertFalse(UpdateIncubatorSlotPacket.isValid(FIRST_EGG_MENU_INDEX - 1, EGG_AREA_START, EGG_AREA_START));
        assertFalse(UpdateIncubatorSlotPacket.isValid(LAST_EGG_MENU_INDEX + 1, EGG_AREA_START, EGG_AREA_START));
    }

    @Test
    void slotPositionOutsideScreenIsRejected() {
        assertFalse(UpdateIncubatorSlotPacket.isValid(FIRST_EGG_MENU_INDEX, EGG_AREA_START - 1, EGG_AREA_START));
        assertFalse(UpdateIncubatorSlotPacket.isValid(FIRST_EGG_MENU_INDEX, EGG_AREA_END_X, EGG_AREA_START));
        assertFalse(UpdateIncubatorSlotPacket.isValid(FIRST_EGG_MENU_INDEX, EGG_AREA_START, EGG_AREA_START - 1));
        assertFalse(UpdateIncubatorSlotPacket.isValid(FIRST_EGG_MENU_INDEX, EGG_AREA_START, EGG_AREA_END_Y));
    }

    @Test
    void slotInRangeIsAccepted() {
        assertEquals(1, FIRST_EGG_MENU_INDEX);
        assertEquals(IncubatorBlockEntity.EGG_SLOT_COUNT, LAST_EGG_MENU_INDEX);
        assertTrue(UpdateIncubatorSlotPacket.isValid(FIRST_EGG_MENU_INDEX, EGG_AREA_START, EGG_AREA_START));
        assertTrue(UpdateIncubatorSlotPacket.isValid(LAST_EGG_MENU_INDEX, EGG_AREA_END_X - 1, EGG_AREA_END_Y - 1));
        // The screen parks a taken-out egg slot at the empty slot's position.
        assertTrue(UpdateIncubatorSlotPacket.isValid(FIRST_EGG_MENU_INDEX,
                IncubatorBlockEntity.Slot.EMPTY.x(), IncubatorBlockEntity.Slot.EMPTY.y()));
    }
}
