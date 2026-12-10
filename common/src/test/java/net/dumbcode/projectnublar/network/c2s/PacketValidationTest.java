package net.dumbcode.projectnublar.network.c2s;

import static net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket.MAX_GENE_VALUE;
import static net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket.MAX_PERCENTAGE;
import static net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket.MIN_GENE_VALUE;
import static net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket.MIN_PERCENTAGE;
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
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.menutypes.IncubatorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The server must refuse client packets whose values the game's own screens cannot produce,
 * and must accept every value they can produce (a refusal there would be a gameplay change).
 * Each test puts a value one step outside a bound and one step inside it.
 *
 * <p>The bounds come from the screens: the DNA sliders of {@code SequencerScreen} (0 to 100),
 * the gene sliders of {@code CommonClientClass} (-100 to 100), the layer percents of
 * {@link LayerColour} (0 to 100, checked at decode) and the egg bed {@code IncubatorScreen}
 * draws ({@link IncubatorMenu#BED_OFFSET}, {@link IncubatorMenu#BED_WIDTH},
 * {@link IncubatorMenu#BED_HEIGHT}).
 */
class PacketValidationTest {
    private static final Genes.Gene GENE =
            new Genes.Gene("aggression", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);
    /** The base layer of the animal's own set. */
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    /** Set after the bootstrap: reading {@code EntityTypes.PIG} before it fails. */
    private static DinoData.EntityInfo pig;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        pig = new DinoData.EntityInfo(EntityTypes.PIG, null);
    }

    @Test
    void editInfoWithPercentageAbove100IsRejected() {
        DinoData entity = new DinoData();
        entity.addEntity(pig, MAX_PERCENTAGE + 1);
        assertFalse(UpdateEditInfoPacket.isValid(entity));

        DinoData base = new DinoData();
        base.setBasePercentage(MAX_PERCENTAGE + 1);
        assertFalse(UpdateEditInfoPacket.isValid(base));
    }

    @Test
    void editInfoWithNegativePercentageIsRejected() {
        DinoData entity = new DinoData();
        entity.addEntity(pig, MIN_PERCENTAGE - 1);
        assertFalse(UpdateEditInfoPacket.isValid(entity));

        DinoData base = new DinoData();
        base.setBasePercentage(MIN_PERCENTAGE - 1);
        assertFalse(UpdateEditInfoPacket.isValid(base));
    }

    /** The gene sliders go from -100 to 100, so a negative gene is valid down to -100. */
    @Test
    void editInfoWithGeneOutsideSliderRangeIsRejected() {
        DinoData below = new DinoData();
        below.setGeneValue(GENE, MIN_GENE_VALUE - 1);
        assertFalse(UpdateEditInfoPacket.isValid(below));

        DinoData above = new DinoData();
        above.setGeneValue(GENE, MAX_GENE_VALUE + 1);
        assertFalse(UpdateEditInfoPacket.isValid(above));
    }

    /** An unknown gene name decodes to a null gene, which would crash the sequencer's save. */
    @Test
    void editInfoWithUnknownGeneIsRejected() {
        DinoData data = new DinoData();
        data.setGeneValue(null, 0);
        assertFalse(UpdateEditInfoPacket.isValid(data));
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
        return buf;
    }

    /** An incubated egg casts its base species to {@code Dinosaur}; a cow there would throw on the server. */
    @Test
    void editInfoWithNonDinosaurBaseIsRejected() {
        DinoData data = new DinoData();
        data.setBaseDino(EntityTypes.COW);
        assertFalse(UpdateEditInfoPacket.isValid(data));

        assertFalse(UpdateEditInfoPacket.isDinosaurId(Identifier.fromNamespaceAndPath("minecraft", "cow")));
        // The mod's hitbox helper entity is registered by the mod but is not a dinosaur.
        assertFalse(UpdateEditInfoPacket.isDinosaurId(Identifier.fromNamespaceAndPath("projectnublar", "dinosaur_part_entity")));
    }

    /**
     * The mod's entity types are not in the registry during a unit test, so the dinosaur case is
     * checked on the id. A DinoData with no base yet is what the screen sends first.
     */
    @Test
    void editInfoWithDinosaurOrNoBaseIsAccepted() {
        assertTrue(UpdateEditInfoPacket.isDinosaurId(Identifier.fromNamespaceAndPath("projectnublar", "tyrannosaurus_rex")));
        assertTrue(UpdateEditInfoPacket.isDinosaurId(Identifier.fromNamespaceAndPath("projectnublar", "gallimimus")));
        assertTrue(UpdateEditInfoPacket.isValid(new DinoData()));
    }

    @Test
    void editInfoInRangeIsAccepted() {
        assertTrue(UpdateEditInfoPacket.isValid(new DinoData()), "a fresh DinoData is what the screen starts from");

        DinoData data = new DinoData();
        data.addEntity(pig, MAX_PERCENTAGE);
        data.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), MIN_PERCENTAGE);
        data.setBasePercentage(MAX_PERCENTAGE);
        data.setGeneValue(GENE, MIN_GENE_VALUE);
        data.setGeneValue(new Genes.Gene("speed", GeneGroup.CORE, GeneKind.NUMBER), MAX_GENE_VALUE);
        data.setLayerColours(Map.of(
                BASE, LayerColour.of(0x123456),
                new VariantLayer("sorna", "stripes"), new LayerColour(0x654321, 50, 50, 50)));
        assertTrue(UpdateEditInfoPacket.isValid(data));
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
