package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.feline.CatVariants;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@link DriveData#CODEC} (the save) and {@link DriveData#STREAM_CODEC} (the sync). */
class DriveDataCodecTest {
    /**
     * The smallest vanilla packet limit that an item stack can meet (decision 20): in 26.2, {@code
     * ServerboundCustomPayloadPacket.MAX_PAYLOAD_SIZE}, the cap on a mod payload that a client
     * sends to the server. Every other limit an item stack meets is larger: the clientbound custom
     * payload (1,048,576 bytes) and the packet frame (2,097,152 bytes compressed).
     */
    private static final int PACKET_LIMIT_BYTES = 32_767;

    /** The clientbound custom payload limit of 26.2, the next above {@link #PACKET_LIMIT_BYTES}. */
    private static final int CLIENTBOUND_PAYLOAD_LIMIT_BYTES = 1_048_576;

    /** The backlog's size target of a drive with 100 species: "about 2.4 KB". */
    private static final int ONE_HUNDRED_SPECIES_LIMIT_BYTES = 2_400;

    /** An animal of a mod that is not in the game any more. */
    private static final String GONE_ID = "gone_mod:beast";

    private static final int THOUSAND = 1_000;
    private static final int COUNTER_DIGITS = 4;

    /** A look variant of a species (D811), as a species file's {@code look.variants} names it. */
    private static final String SORNA = "sorna";

    /** The twelve colour layers of the Gallimimus, the species with the most of them. */
    private static final List<String> GALLIMIMUS_LAYERS =
            List.of(
                    "base",
                    "speckle",
                    "green",
                    "belly",
                    "tail",
                    "pattern",
                    "body-stripes",
                    "body-darkness",
                    "peach",
                    "tail-darkness",
                    "brown",
                    "tail-stripes");

    private static final int ONE_HUNDRED = 100;

    private static final UUID DRIVE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static DNAData sample(
            EntityType<?> type,
            @Nullable String variant,
            double fraction,
            @Nullable BiomeGroup group) {
        DNAData data = new DNAData();
        data.setEntityType(type);
        data.setVariant(variant);
        data.setDnaPercentage(fraction);
        data.setBiomeGroup(group);
        return data;
    }

    /**
     * A drive with every kind of value: variants, biome shares, egg counts, hatches of look
     * variants and fish colours.
     */
    private static DriveData everyKindOfValue() {
        return DriveData.EMPTY
                .withSample(sample(EntityTypes.COW, null, 0.25, BiomeGroup.PLAINS))
                .withSample(sample(EntityTypes.COW, null, 0.1, BiomeGroup.DESERT))
                .withSample(sample(EntityTypes.PARROT, "red_blue", 0.5, null))
                .withSample(sample(EntityTypes.CAT, "minecraft:tabby", 0.3, null))
                .withHatch(EntityTypes.COW)
                .withHatch(EntityTypes.COW)
                .withFailedEgg(EntityTypes.COW)
                .withHatch(EntityTypes.COW, SORNA)
                .withHatch(EntityTypes.COW, SORNA)
                .withHatch(EntityTypes.PIG)
                .withFishColour(DyeColor.RED)
                .withFishColour(DyeColor.LIME);
    }

    private static CompoundTag save(DriveData drive) {
        return (CompoundTag) DriveData.CODEC.encodeStart(NbtOps.INSTANCE, drive).getOrThrow();
    }

    private static DriveData load(CompoundTag tag) {
        return DriveData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    private static RegistryFriendlyByteBuf buffer() {
        return RegistryFriendlyByteBuf.decorator(
                        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }

    /**
     * Sends {@code drive} through {@link DriveData#STREAM_CODEC}, checks the copy and returns the
     * byte count.
     */
    private static int syncedBytes(DriveData drive) {
        RegistryFriendlyByteBuf buf = buffer();
        DriveData.STREAM_CODEC.encode(buf, drive);
        int bytes = buf.readableBytes();
        assertEquals(drive, DriveData.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes(), "the decoder must read every byte the encoder wrote");
        return bytes;
    }

    /** Returns what a client reads of {@code drive} through {@link DriveData#STREAM_CODEC}. */
    private static DriveData syncedCopy(DriveData drive) {
        RegistryFriendlyByteBuf buf = buffer();
        DriveData.STREAM_CODEC.encode(buf, drive);
        return DriveData.STREAM_CODEC.decode(buf);
    }

    @Test
    void theSaveRoundTrips() {
        CompoundTag tag = save(everyKindOfValue());

        assertEquals(everyKindOfValue(), load(tag));
        assertEquals(Set.of(SaveVersion.KEY, "species", "fish_colours"), tag.keySet());
        assertEquals(SaveVersion.CURRENT, tag.getIntOr(SaveVersion.KEY, -1));
    }

    @Test
    void theStreamRoundTrips() {
        syncedBytes(everyKindOfValue());
    }

    /**
     * The drive codec reads the {@code entries} map of DNA samples that the M0.P2 port wrote
     * (decision 4).
     */
    @Test
    void anOldEntriesSaveReadsAsEntries() {
        DNAData cow = sample(EntityTypes.COW, null, 0.25, null);
        DNAData cat = sample(EntityTypes.CAT, "minecraft:tabby", 0.5, null);
        CompoundTag entries = new CompoundTag();
        entries.put(
                cow.getStorageName(), DNAData.CODEC.encodeStart(NbtOps.INSTANCE, cow).getOrThrow());
        entries.put(
                cat.getStorageName(), DNAData.CODEC.encodeStart(NbtOps.INSTANCE, cat).getOrThrow());
        CompoundTag old = new CompoundTag();
        old.putInt(SaveVersion.KEY, SaveVersion.CURRENT);
        old.put("entries", entries);

        DriveData drive = load(old);

        assertEquals(Set.of(cow.getStorageName(), cat.getStorageName()), drive.ids());
        assertEquals(2_500, drive.percentHundredths(cow.getStorageName()));
        assertEquals(5_000, drive.percentHundredths(cat.getStorageName()));
        assertEquals(DriveData.EMPTY.withSample(cow).withSample(cat), drive);
        assertEquals(
                Set.of(SaveVersion.KEY, "species"),
                save(drive).keySet(),
                "the save writes the new keys only");
    }

    @Test
    void anUnknownSpeciesIsLeftOutAndTheRestStays() {
        CompoundTag tag = save(everyKindOfValue());
        ListTag species = tag.getListOrEmpty("species");
        CompoundTag gone = species.getCompoundOrEmpty(0).copy();
        gone.putString("id", GONE_ID);
        species.add(1, gone);

        assertEquals(everyKindOfValue(), load(tag));
    }

    /**
     * {@link DNAData#CODEC} alone reads an unknown id as a pig: the drive must not gain pig DNA.
     */
    @Test
    void anUnknownSpeciesInAnOldSaveIsLeftOutAndTheRestStays() {
        DNAData cow = sample(EntityTypes.COW, null, 0.25, null);
        CompoundTag entries = new CompoundTag();
        entries.put(
                cow.getStorageName(), DNAData.CODEC.encodeStart(NbtOps.INSTANCE, cow).getOrThrow());
        CompoundTag gone =
                (CompoundTag) DNAData.CODEC.encodeStart(NbtOps.INSTANCE, cow).getOrThrow();
        gone.putString("entityType", GONE_ID);
        entries.put(GONE_ID, gone);
        CompoundTag old = new CompoundTag();
        old.put("entries", entries);

        assertEquals(DriveData.EMPTY.withSample(cow), load(old));
    }

    @Test
    void aSyncedListLongerThanItsDataIsRefusedBeforeItIsRead() {
        RegistryFriendlyByteBuf tooManySpecies = buffer();
        tooManySpecies.writeVarInt(Integer.MAX_VALUE);
        tooManySpecies.writeVarInt(0);
        assertThrows(DecoderException.class, () -> DriveData.STREAM_CODEC.decode(tooManySpecies));

        RegistryFriendlyByteBuf tooManyVariants = buffer();
        tooManyVariants.writeVarInt(1);
        EntityType.STREAM_CODEC.encode(tooManyVariants, EntityTypes.COW);
        tooManyVariants.writeVarInt(Integer.MAX_VALUE);
        tooManyVariants.writeVarInt(0);
        assertThrows(DecoderException.class, () -> DriveData.STREAM_CODEC.decode(tooManyVariants));
    }

    /**
     * A preset count larger than the bytes that are left fails the decode before a preset is read,
     * as the other lists of the drive do; the count itself has no cap (D584).
     */
    @Test
    void aSyncedPresetCountLongerThanItsDataIsRefusedBeforeItIsRead() {
        RegistryFriendlyByteBuf tooManyPresets = buffer();
        tooManyPresets.writeVarInt(1);
        EntityType.STREAM_CODEC.encode(tooManyPresets, EntityTypes.COW);
        // No entries, no biome DNA, no hatched or failed egg, no look hatches.
        for (int field = 0; field < 5; field++) {
            tooManyPresets.writeVarInt(0);
        }
        tooManyPresets.writeVarInt(Integer.MAX_VALUE);
        tooManyPresets.writeVarInt(0);

        assertThrows(DecoderException.class, () -> DriveData.STREAM_CODEC.decode(tooManyPresets));
    }

    @Test
    void oneHundredSpeciesSyncUnderTwoPointFourKilobytes() {
        BiomeGroup[] groups = BiomeGroup.values();
        DriveData drive = DriveData.EMPTY;
        int count = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (count == 100) {
                break;
            }
            drive = drive.withSample(sample(type, null, 0.37, groups[count % groups.length]));
            count++;
        }

        assertEquals(100, drive.ids().size());
        int bytes = syncedBytes(drive);
        assertTrue(
                bytes < ONE_HUNDRED_SPECIES_LIMIT_BYTES, "100 species sync in " + bytes + " bytes");
    }

    /**
     * 1,000 entries whose ids all have the length of the longest real id, a cat of the British
     * Shorthair variant, each at 100 % (the widest percent), with a biome share in every group, egg
     * counts and all 15 fish colours.
     */
    @Test
    void oneThousandEntriesRoundTripUnderThePacketLimit() {
        DriveData drive = oneThousandEntries();

        int bytes = syncedBytes(drive);
        assertTrue(bytes < PACKET_LIMIT_BYTES, "1,000 entries sync in " + bytes + " bytes");
        assertEquals(drive, load(save(drive)));
    }

    /**
     * The drive of {@link #oneThousandEntriesRoundTripUnderThePacketLimit} with its id and a hatch
     * of a look variant whose id has the longest length a variant id may have.
     */
    @Test
    void oneThousandEntriesWithAnIdStayUnderThePacketLimit() {
        String longestLook = "v".repeat(VariantLayer.MAX_ID_LENGTH);
        DriveData drive =
                oneThousandEntries().withId(DRIVE).withHatch(EntityTypes.CAT, longestLook);

        int bytes = syncedBytes(drive);
        assertTrue(
                bytes < PACKET_LIMIT_BYTES, "1,000 entries and an id sync in " + bytes + " bytes");
        assertEquals(drive, load(save(drive)));
        assertEquals(Optional.of(DRIVE), load(save(drive)).id());
    }

    /** The id goes into the save under its own key and through the sync. */
    @Test
    void theDriveIdRoundTripsInTheSaveAndTheStream() {
        DriveData drive = everyKindOfValue().withId(DRIVE);
        CompoundTag tag = save(drive);

        DriveData loaded = load(tag);

        assertEquals(drive, loaded);
        assertEquals(Optional.of(DRIVE), loaded.id());
        assertEquals(Set.of(SaveVersion.KEY, "species", "fish_colours", "drive_id"), tag.keySet());
        syncedBytes(drive);
        assertEquals(Optional.of(DRIVE), syncedCopy(drive).id());
        assertEquals(2, loaded.hatched(EntityTypes.COW, SORNA));
    }

    /**
     * A drive saved before F1.5 has no id and no look-variant counts: it loads with its egg counts,
     * and it equals the same drive made today with no id.
     */
    @Test
    void anOldDriveSaveHasNoIdAndLoads() {
        CompoundTag cow = new CompoundTag();
        cow.putString("id", "minecraft:cow");
        cow.putInt("hatched", 2);
        cow.putInt("failed", 1);
        ListTag species = new ListTag();
        species.add(cow);
        CompoundTag old = new CompoundTag();
        old.putInt(SaveVersion.KEY, SaveVersion.CURRENT);
        old.put("species", species);

        DriveData drive = load(old);

        assertEquals(Optional.empty(), drive.id());
        assertEquals(2, drive.hatched(EntityTypes.COW));
        assertEquals(1, drive.failed(EntityTypes.COW));
        assertEquals(3, drive.cloneCount(EntityTypes.COW));
        assertEquals(0, drive.hatched(EntityTypes.COW, VariantLayer.OWN_SET));
        assertEquals(drive, load(save(drive)));
    }

    /** A drive with every kind of value and 1,000 entries; see the test that names it. */
    private static DriveData oneThousandEntries() {
        String longestVariant = CatVariants.BRITISH_SHORTHAIR.identifier().toString();
        String longestId = DNAData.createStorageKey(EntityTypes.CAT, longestVariant);
        String variantStem = longestVariant.substring(0, longestVariant.length() - COUNTER_DIGITS);
        BiomeGroup[] groups = BiomeGroup.values();
        DriveData drive = DriveData.EMPTY;
        for (int i = 0; i < THOUSAND; i++) {
            String variant =
                    variantStem + String.format(Locale.ROOT, "%0" + COUNTER_DIGITS + "d", i);
            drive =
                    drive.withSample(
                            sample(EntityTypes.CAT, variant, 1.0, groups[i % groups.length]));
        }
        for (DyeColor colour : DyeColor.values()) {
            drive = drive.withFishColour(colour);
        }
        drive = drive.withHatch(EntityTypes.CAT).withFailedEgg(EntityTypes.CAT);

        assertEquals(THOUSAND, drive.ids().size());
        for (String id : drive.ids()) {
            assertEquals(longestId.length(), id.length(), id);
        }
        return drive;
    }

    @Test
    void anEmptyDriveIsTheEmptyValue() {
        assertEquals(DriveData.EMPTY, load(new CompoundTag()));
        assertEquals(DriveData.EMPTY, load(save(DriveData.EMPTY)));
        assertEquals(Set.of(SaveVersion.KEY), save(DriveData.EMPTY).keySet());
        syncedBytes(DriveData.EMPTY);
        assertTrue(DriveData.EMPTY.ids().isEmpty());
        assertTrue(DriveData.EMPTY.biomeShare(EntityTypes.COW).isEmpty());
    }

    /**
     * A colour preset of each of the twelve Gallimimus layers, whose colour and percents differ by
     * {@code seed}.
     */
    private static Map<VariantLayer, LayerColour> gallimimusPreset(int seed) {
        Map<VariantLayer, LayerColour> preset = new HashMap<>();
        for (int i = 0; i < GALLIMIMUS_LAYERS.size(); i++) {
            int shade = (seed * 31 + i * 7) % LayerColour.MAX_PERCENT;
            preset.put(
                    VariantLayer.ownSet(GALLIMIMUS_LAYERS.get(i)),
                    new LayerColour(0x10_00_00 * (i + 1) + seed, shade, 100 - shade, shade));
        }
        return preset;
    }

    /** The presets of a species go into its record of the save and through the sync, in order. */
    @Test
    void theDrivePresetsRoundTripInTheSaveAndTheStream() {
        Map<VariantLayer, LayerColour> first = gallimimusPreset(1);
        Map<VariantLayer, LayerColour> second =
                Map.of(new VariantLayer(SORNA, "base"), LayerColour.of(0x2E5A1C));
        DriveData drive =
                everyKindOfValue()
                        .withColourPreset(EntityTypes.COW, first)
                        .withColourPreset(EntityTypes.COW, second)
                        .withColourPreset(EntityTypes.SHEEP, first);
        CompoundTag tag = save(drive);

        DriveData loaded = load(tag);

        assertEquals(drive, loaded);
        assertEquals(List.of(first, second), loaded.colourPresets(EntityTypes.COW));
        assertEquals(List.of(first), loaded.colourPresets(EntityTypes.SHEEP));
        assertEquals(List.of(), loaded.colourPresets(EntityTypes.PIG));
        assertEquals(Set.of(SaveVersion.KEY, "species", "fish_colours"), tag.keySet());
        syncedBytes(drive);
        assertEquals(List.of(first, second), syncedCopy(drive).colourPresets(EntityTypes.COW));
    }

    /** A drive saved before F1.5 has no presets: it loads, and a save writes no preset key. */
    @Test
    void anOldDriveSaveHasNoPresetsAndLoads() {
        CompoundTag cow = new CompoundTag();
        cow.putString("id", "minecraft:cow");
        cow.putInt("hatched", 1);
        ListTag species = new ListTag();
        species.add(cow);
        CompoundTag old = new CompoundTag();
        old.putInt(SaveVersion.KEY, SaveVersion.CURRENT);
        old.put("species", species);

        DriveData drive = load(old);

        assertEquals(List.of(), drive.colourPresets(EntityTypes.COW));
        assertEquals(1, drive.hatched(EntityTypes.COW));
        assertEquals(drive, load(save(drive)));
        CompoundTag savedCow = save(drive).getListOrEmpty("species").getCompoundOrEmpty(0);
        assertTrue(
                !savedCow.contains("colour_presets"), "a drive with no preset saves no preset key");
    }

    /**
     * 100 presets of the twelve Gallimimus layers (D584: no cap on the count). On a drive of every
     * kind of value they sync under {@link #PACKET_LIMIT_BYTES}. The 1,000 entries of {@link
     * #oneThousandEntriesRoundTripUnderThePacketLimit} take about 31 KB of that limit alone, so
     * with them the presets stay under {@link #CLIENTBOUND_PAYLOAD_LIMIT_BYTES}, the limit of the
     * route that brings a drive to a client.
     */
    @Test
    void oneThousandEntriesAndOneHundredPresetsStayUnderThePacketLimit() {
        DriveData presets = everyKindOfValue();
        DriveData drive = oneThousandEntries();
        for (int i = 0; i < ONE_HUNDRED; i++) {
            presets = presets.withColourPreset(EntityTypes.CAT, gallimimusPreset(i));
            drive = drive.withColourPreset(EntityTypes.CAT, gallimimusPreset(i));
        }

        int presetBytes = syncedBytes(presets);
        assertTrue(
                presetBytes < PACKET_LIMIT_BYTES, "100 presets sync in " + presetBytes + " bytes");
        int bytes = syncedBytes(drive);
        assertTrue(
                bytes < CLIENTBOUND_PAYLOAD_LIMIT_BYTES,
                "1,000 entries and 100 presets sync in " + bytes + " bytes");
        assertEquals(drive, load(save(drive)));
        assertEquals(ONE_HUNDRED, load(save(drive)).colourPresets(EntityTypes.CAT).size());
    }
}
