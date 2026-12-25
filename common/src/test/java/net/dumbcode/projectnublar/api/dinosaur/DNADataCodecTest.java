package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@link DNAData#CODEC} must save and load what 1.20.1's {@code saveToNBT}/{@code loadFromNBT} did (ruling P127). */
class DNADataCodecTest {
    private static final Identifier LUSH_CAVES = Identifier.withDefaultNamespace("lush_caves");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Every saved field set to a value other than its default. */
    private static DNAData full() {
        DNAData data = new DNAData();
        data.setEntityType(EntityTypes.COW);
        data.setDnaPercentage(0.75);
        data.setVariant("minecraft:temperate");
        data.setFossilPiece(FossilPiece.TYRANNOSAURUS_SKULL);
        data.setQuality(Quality.PRISTINE);
        data.setEmbryo(true);
        return data;
    }

    private static CompoundTag encode(DNAData data) {
        return (CompoundTag) DNAData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
    }

    private static DNAData parse(CompoundTag tag) {
        return DNAData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    private static CompoundTag fishTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("entityType", "minecraft:tropical_fish");
        tag.putString("fishPatternColor", "orange");
        tag.putString("fishBaseColor", "white");
        return tag;
    }

    @Test
    void theFishColoursRoundTrip() {
        DNAData sample = parse(fishTag());
        assertEquals(DyeColor.ORANGE, sample.gettFish1());
        assertEquals(DyeColor.WHITE, sample.gettFish2());
        CompoundTag saved = encode(sample);
        assertEquals("orange", saved.getStringOr("fishPatternColor", ""));
        assertEquals("white", saved.getStringOr("fishBaseColor", ""));
        assertEquals(sample, parse(saved));
    }

    @Test
    void aSaveWithoutFishKeysReadsBlack() {
        DNAData sample = parse(encode(full()));
        assertEquals(DyeColor.BLACK, sample.gettFish1());
        assertEquals(DyeColor.BLACK, sample.gettFish2());
    }

    @Test
    void blackFishColoursWriteNoKey() {
        for (String blackKey : List.of("fishPatternColor", "fishBaseColor")) {
            CompoundTag tag = fishTag();
            tag.putString(blackKey, "black");
            CompoundTag saved = encode(parse(tag));
            assertFalse(saved.contains(blackKey));
            String other = blackKey.equals("fishPatternColor")
                    ? "fishBaseColor" : "fishPatternColor";
            assertEquals(tag.getStringOr(other, ""), saved.getStringOr(other, ""));
        }
    }

    @Test
    void theNewFieldsRoundTrip() {
        DNAData data = full();
        data.setBiomeGroup(BiomeGroup.RIVER);
        data.setBiome(LUSH_CAVES);
        data.setSource(DnaSource.AMBER);
        data.setState(DnaState.UNIDENTIFIED);
        CompoundTag tag = encode(data);
        assertEquals("river", tag.getStringOr("biomeGroup", ""));
        assertEquals("minecraft:lush_caves", tag.getStringOr("biome", ""));
        assertEquals("amber", tag.getStringOr("source", ""));
        assertEquals("unidentified", tag.getStringOr("state", ""));
        DNAData decoded = parse(tag);
        assertEquals(BiomeGroup.RIVER, decoded.getBiomeGroup());
        assertEquals(LUSH_CAVES, decoded.getBiome());
        assertEquals(DnaSource.AMBER, decoded.getSource());
        assertEquals(DnaState.UNIDENTIFIED, decoded.getState());
        assertEquals(data, decoded.copy());
        assertEquals(data.hashCode(), decoded.copy().hashCode());
    }

    @Test
    void aSaveWithoutTheNewKeysReadsAsIdentified() {
        CompoundTag old = new CompoundTag();
        old.putInt("version", 1);
        old.putString("entityType", "minecraft:cow");
        old.putDouble("dnaPercentage", 0.345);
        old.putString("fossilPiece", "removed_piece");
        DNAData sample = parse(old);
        assertEquals(EntityTypes.COW, sample.getEntityType());
        assertEquals(0.345, sample.getDnaPercentage(), 1e-9);
        assertNull(sample.getFossilPiece());
        assertNull(sample.getBiomeGroup());
        assertNull(sample.getBiome());
        assertNull(sample.getSource());
        assertEquals(DnaState.IDENTIFIED, sample.getState());
    }

    @Test
    void anUnknownStateNameReadsAsIdentified() {
        CompoundTag tag = encode(full());
        tag.putString("state", "unknown_state");
        tag.putString("source", "unknown_source");
        tag.putString("biomeGroup", "unknown_group");
        DNAData sample = parse(tag);
        assertEquals(DnaState.IDENTIFIED, sample.getState());
        assertNull(sample.getSource());
        assertNull(sample.getBiomeGroup());
    }

    @Test
    void nonFiniteDnaDisplaysAsZero() {
        assertEquals("0", DNAData.percentText(Double.NaN));
        assertEquals("0", DNAData.percentText(Double.POSITIVE_INFINITY));
        assertEquals("0", DNAData.percentText(Double.NEGATIVE_INFINITY));
    }

    @Test
    void percentText() {
        assertEquals("34.5", DNAData.percentText(0.345));
        assertEquals("51.75", DNAData.percentText(0.5175));
        assertEquals("30", DNAData.percentText(0.3));
        assertEquals("5", DNAData.percentText(0.05));
        assertEquals("7.5", DNAData.percentText(0.075));
        assertEquals("12.35", DNAData.percentText(0.123456));
    }

    @Test
    void combiningSamplesKeepsTheFirstOriginAndState() {
        DNAData first = new DNAData();
        first.setEntityType(EntityTypes.COW);
        first.setBiomeGroup(BiomeGroup.RIVER);
        first.setBiome(LUSH_CAVES);
        first.setSource(DnaSource.AMBER);
        first.setState(DnaState.UNIDENTIFIED);
        DNAData second = new DNAData();
        second.setEntityType(EntityTypes.COW);
        second.setSource(DnaSource.SYRINGE);
        DNAData combined = DNAData.combineDNA(first, second);
        assertEquals(BiomeGroup.RIVER, combined.getBiomeGroup());
        assertEquals(LUSH_CAVES, combined.getBiome());
        assertEquals(DnaSource.AMBER, combined.getSource());
        assertEquals(DnaState.UNIDENTIFIED, combined.getState());
    }

    @Test
    void roundTripThroughNbtKeepsEveryField() {
        DNAData decoded = parse(encode(full()));
        assertEquals(full(), decoded);
        assertEquals(EntityTypes.COW, decoded.getEntityType());
        assertEquals("minecraft:temperate", decoded.getVariant());
        assertEquals(FossilPiece.TYRANNOSAURUS_SKULL, decoded.getFossilPiece());
        assertEquals(Quality.PRISTINE, decoded.getQuality());
    }

    @Test
    void encodedCompoundHasVersionAtRoot() {
        assertEquals(SaveVersion.CURRENT, encode(full()).getIntOr(SaveVersion.KEY, -1));
    }

    @Test
    void missingVersionDecodesAsZero() {
        CompoundTag tag = encode(full());
        tag.remove(SaveVersion.KEY);
        DNAData decoded = parse(tag);
        assertEquals(0, decoded.getVersion());
        assertEquals(full(), decoded, "equals ignores the version");
    }

    @Test
    void equalsSeesEverySavedField() {
        DNAData changed = full();
        changed.setEntityType(EntityTypes.PIG);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setDnaPercentage(0.5);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setVariant(null);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setFossilPiece(FossilPiece.TAIL);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setQuality(Quality.POOR);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setEmbryo(false);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setBiomeGroup(BiomeGroup.CAVES);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setBiome(LUSH_CAVES);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setSource(DnaSource.FOSSIL);
        assertNotEquals(full(), changed);
        changed = full();
        changed.setState(DnaState.FULL);
        assertNotEquals(full(), changed);
        DNAData fish = parse(fishTag());
        for (String field : List.of("fishPatternColor", "fishBaseColor")) {
            CompoundTag tag = fishTag();
            tag.remove(field);
            DNAData other = parse(tag);
            assertNotEquals(fish, other);
            assertNotEquals(fish.hashCode(), other.hashCode());
        }
        assertEquals(full().hashCode(), full().hashCode());
    }

    @Test
    void streamCodecRoundTrip() {
        RegistryFriendlyByteBuf buf = RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
        DNAData.STREAM_CODEC.encode(buf, full());
        DNAData fish = parse(fishTag());
        DNAData.STREAM_CODEC.encode(buf, fish);
        assertEquals(full(), DNAData.STREAM_CODEC.decode(buf));
        assertEquals(fish, DNAData.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes(), "the decoder must consume every byte the encoder wrote");
    }

    /** A stack without the component reads like loadFromNBT of an empty compound: a pig sample (P131). */
    @Test
    void emptyCompoundDecodesAsPigSample() {
        DNAData decoded = parse(new CompoundTag());
        assertEquals(EntityTypes.PIG, decoded.getEntityType());
        assertNull(decoded.getVariant());
        assertNull(decoded.getFossilPiece());
        assertNull(decoded.getQuality());
        assertFalse(decoded.isEmbryo());
    }

    /** As saveToNBT: a null entity type writes the entity registry's default key (P131). */
    @Test
    void nullEntityTypeEncodesAsPig() {
        assertEquals("minecraft:pig", encode(new DNAData()).getStringOr("entityType", ""));
    }

    /** As loadFromNBT: a missing or unknown entity id reads as the entity registry's default (pig). */
    @Test
    void missingOrUnknownEntityTypeDecodesAsPig() {
        CompoundTag missing = encode(full());
        missing.remove("entityType");
        assertEquals(EntityTypes.PIG, parse(missing).getEntityType());
        CompoundTag unknown = encode(full());
        unknown.putString("entityType", "projectnublar:no_such_entity");
        assertEquals(EntityTypes.PIG, parse(unknown).getEntityType());
    }

    /** copy() keeps every saved field and the version (P120). */
    @Test
    void copyKeepsEverySavedFieldAndTheVersion() {
        CompoundTag tag = encode(full());
        tag.remove(SaveVersion.KEY);
        DNAData original = parse(tag);
        DNAData copy = original.copy();
        DNAData fish = parse(fishTag());
        assertEquals(DyeColor.ORANGE, fish.copy().gettFish1());
        assertEquals(DyeColor.WHITE, fish.copy().gettFish2());
        assertEquals(fish, fish.copy());
        assertEquals(original, copy, "equals compares every saved field");
        assertEquals(0, copy.getVersion());
        assertEquals(Quality.PRISTINE, copy.getQuality());
        assertEquals(FossilPiece.TYRANNOSAURUS_SKULL, copy.getFossilPiece());
        copy.setDnaPercentage(0.1);
        assertEquals(full(), original, "the copy is a separate object");
    }

    /** The saved key names are the 1.20.1 saveToNBT names; nothing else ties them once the NBT methods are gone. */
    @Test
    void encodedKeyNamesAreThe1201Names() {
        assertEquals(Set.of("version", "entityType", "dnaPercentage", "variant", "fossilPiece", "quality", "isEmbryo"),
                encode(full()).keySet());
    }

    /**
     * saveTo stores a null entity type as pig, so the stored sample equals what the 1.20.1 NBT save
     * and load gave (P133).
     */
    @Test
    void storedCopyStoresANullEntityTypeAsPig() {
        DNAData data = new DNAData();
        data.setDnaPercentage(0.5);
        DNAData stored = data.storedCopy();
        assertEquals(EntityTypes.PIG, stored.getEntityType());
        assertEquals(parse(encode(data)), stored);
        assertNull(data.getEntityType(), "the sample saveTo is called on does not change");
    }
}
