package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SkinData}: what a client of a dedicated server gets of each skin set of a species, and the
 * limits of the packet. A wrong list on the client gives an animal another look, size or speed than
 * the server has.
 */
class SkinDataTest {
    private static final Identifier REX = Constants.modLoc("tyrannosaurus_rex");
    private static final Identifier SORNA_MODEL = Constants.modLoc("rex_sorna");
    private static final SpeciesData.Eyeshine GREEN = new SpeciesData.Eyeshine(0xC8F03C, 0.43);

    /** Its numbers are no floats, so a packet that rounds one gives another set. */
    private static final SpeciesData.Variant SORNA =
            new SpeciesData.Variant(
                    "sorna",
                    "rex_sorna_skin",
                    List.of("hills", "caves"),
                    Optional.of(new SkinModel(SORNA_MODEL, 4.13, 6.7, 5.3)),
                    0.65,
                    new SkinProfile.Overrides(
                            new SkinProfile.GrowthValues(
                                    Optional.of(4.41), Optional.empty(), Optional.empty()),
                            new SkinProfile.MovementValues(
                                    Optional.of(2.13),
                                    Optional.of(6.37),
                                    Optional.empty(),
                                    Optional.of(9.1),
                                    Optional.of(14.3)),
                            SkinProfile.BodyValues.NONE));

    private static final SpeciesData.Variant JW =
            new SpeciesData.Variant("jw", "badlands", "rex_jw");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Each set has other values, and each biome group is in one of them. */
    @Test
    void theCodecRoundTripsSeventeenEntriesWithTheBaseSetFirst() {
        List<SkinData.Entry> sets = new ArrayList<>();
        for (int i = 0; i < 17; i++) {
            sets.add(entry(i));
        }
        SkinData written = new SkinData(sets, Optional.of(GREEN));
        ByteBuf buf = Unpooled.buffer();

        SkinData.STREAM_CODEC.encode(buf, written);
        SkinData read = SkinData.STREAM_CODEC.decode(buf);

        assertEquals(written, read);
        assertEquals(17, read.sets().size());
        assertEquals("", read.sets().getFirst().set().id());
        assertEquals("set_16", read.sets().getLast().set().id());
        assertEquals(Optional.of(GREEN), read.eyeshine());
        assertEquals(0, buf.readableBytes(), "the decode must read every byte that was written");
    }

    @Test
    void anEighteenthEntryFailsTheDecode() {
        assertEquals(17, SkinData.STREAM_CODEC.decode(wireOfSets(17)).sets().size());

        ByteBuf tooMany = wireOfSets(18);
        int sent = tooMany.readableBytes();
        assertThrows(DecoderException.class, () -> SkinData.STREAM_CODEC.decode(tooMany));
        assertEquals(sent - 1, tooMany.readableBytes(), "only the count is read");

        List<SkinData.Entry> sets = new ArrayList<>();
        for (int i = 0; i < 18; i++) {
            sets.add(entry(i));
        }
        assertThrows(IllegalArgumentException.class, () -> new SkinData(sets, Optional.empty()));
    }

    @Test
    void aListThatDoesNotStartWithTheBaseSetFailsTheDecode() {
        ByteBuf baseLast = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(baseLast, 2);
        writeSet(baseLast, "sorna", "rex_sorna");
        writeSet(baseLast, "", "");
        writeNoGait(baseLast).writeBoolean(false);
        assertThrows(DecoderException.class, () -> SkinData.STREAM_CODEC.decode(baseLast));

        ByteBuf noSet = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(noSet, 0);
        writeNoGait(noSet).writeBoolean(false);
        assertThrows(DecoderException.class, () -> SkinData.STREAM_CODEC.decode(noSet));
    }

    @Test
    void anIdOfThirtyThreeBytesFailsTheDecode() {
        String longest = "v".repeat(32);
        ByteBuf fits = Unpooled.buffer();
        writeSet(fits, longest, "");
        assertEquals(longest, SkinData.Entry.STREAM_CODEC.decode(fits).set().id());

        ByteBuf tooLong = Unpooled.buffer();
        writeSet(tooLong, "v".repeat(33), "");
        assertRefused(tooLong, "at most 32");
        assertThrows(
                EncoderException.class,
                () ->
                        SkinData.Entry.STREAM_CODEC.encode(
                                Unpooled.buffer(), named("v".repeat(33), "", Optional.empty())));
    }

    @Test
    void aTextureFolderOrAModelNameOverItsBoundFailsTheDecode() {
        ByteBuf longFolder = Unpooled.buffer();
        writeSet(longFolder, "sorna", "t".repeat(33));
        assertRefused(longFolder, "at most 32");

        ByteBuf longModel = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(longModel, "sorna");
        ByteBufCodecs.STRING_UTF8.encode(longModel, "rex_sorna");
        ByteBufCodecs.VAR_INT.encode(longModel, 0);
        longModel.writeBoolean(true);
        ByteBufCodecs.STRING_UTF8.encode(longModel, "projectnublar:" + "m".repeat(51));
        assertRefused(longModel, "at most 64");
    }

    @Test
    void aTenthBiomeGroupOrAnUnknownOneFailsTheDecode() {
        ByteBuf tenth = Unpooled.buffer();
        writeSet(tenth, "sorna", "rex_sorna", 0, 1, 2, 3, 4, 5, 6, 7, 8, 0);
        assertRefused(tenth, "max size of: 9");

        ByteBuf unknown = Unpooled.buffer();
        writeSet(unknown, "sorna", "rex_sorna", 9);
        assertRefused(unknown, "biome group id 9");
    }

    /** A client that takes such a folder fails in the frame that looks for its files. */
    @Test
    void aTextureFolderThatIsNoPathFailsTheDecode() {
        for (String folder : List.of("Bad Folder!", "rex sorna", "Sorna", "a:b")) {
            ByteBuf bad = Unpooled.buffer();
            writeSet(bad, "sorna", folder);
            assertRefused(bad, "texture_set");
        }
        for (String folder : List.of("", "rex_sorna", "rex/sorna-2.b")) {
            ByteBuf good = Unpooled.buffer();
            writeSet(good, "sorna", folder);
            assertEquals(folder, SkinData.Entry.STREAM_CODEC.decode(good).set().textureSet());
        }
    }

    @Test
    void anEyeshineOutsideItsRangeFailsTheDecode() {
        for (double pupil : new double[] {2, -0.01, 1.01, Double.NaN, Double.POSITIVE_INFINITY}) {
            ByteBuf bad = wireOfEyeshine(0xC8F03C, pupil);
            assertThrows(
                    DecoderException.class, () -> SkinData.STREAM_CODEC.decode(bad), "" + pupil);
        }
        for (int colour : new int[] {-1, 0x1000000, 0xFFC8F03C}) {
            ByteBuf bad = wireOfEyeshine(colour, 0.4);
            assertThrows(
                    DecoderException.class, () -> SkinData.STREAM_CODEC.decode(bad), "" + colour);
        }
        assertEquals(
                Optional.of(new SpeciesData.Eyeshine(0, 0)),
                SkinData.STREAM_CODEC.decode(wireOfEyeshine(0, 0)).eyeshine());
        assertEquals(
                Optional.of(new SpeciesData.Eyeshine(0xFFFFFF, 1)),
                SkinData.STREAM_CODEC.decode(wireOfEyeshine(0xFFFFFF, 1)).eyeshine());
    }

    /** Each number of a set in turn, the others good: the ranges of a species file. */
    @Test
    void aNumberOutsideTheRangeOfASpeciesFileFailsTheDecode() {
        double[] good = {4, 2, 6, 1.5, 8, 16, 1, 4.1, 6.7, 5.3};
        double[][] bad = {
            {0, -1, 0.009, 15.1},
            {-1, 0.4, 8.1},
            {-1, 0.4, 12.1},
            {0, -1, 6, 6.1},
            {0, -2, 1.9, 30.1},
            {0, -2, 1.9, 30.1},
            {0, -0.5, 0.09, 1.1},
            {0, -1, 0.009, 15.1},
            {0, -1, 64.1},
            {0, -1, 64.1},
        };
        assertEquals(
                new SkinSet(
                        "sorna",
                        "rex_sorna",
                        List.of(),
                        Optional.of(new SkinModel(SORNA_MODEL, 4.1, 6.7, 5.3)),
                        new SkinNumbers(4, 2, 6, 1.5, 8, 16, Optional.empty(), Map.of()),
                        1),
                SkinData.Entry.STREAM_CODEC.decode(wireOfNumbers(good)).set());
        for (int place = 0; place < good.length; place++) {
            for (double value : bad[place]) {
                assertNumberRefused(good, place, value);
            }
            assertNumberRefused(good, place, Double.NaN);
            assertNumberRefused(good, place, Double.POSITIVE_INFINITY);
            assertNumberRefused(good, place, Double.NEGATIVE_INFINITY);
        }
    }

    /**
     * The least and the largest value of each key, and a species that names no speed. It has no
     * size weights, which would lower the largest height of a set.
     */
    @Test
    void aSetAtTheLimitsOfASpeciesFileReachesTheClient() {
        SpeciesData.Variant least = variantOf("least", 0.01, 0.5, 0.5, 2, 0.1, 0.01, 0.001);
        SpeciesData.Variant largest = variantOf("largest", 15, 8, 12, 30, 1, 15, 64);
        SpeciesData plain = SpeciesData.FALLBACK;
        SpeciesData species = plain.withLook(plain.look().withVariants(List.of(least, largest)));
        for (SpeciesData.Variant variant : List.of(least, largest)) {
            assertEquals(List.of(), SpeciesValidation.variantBreaks("set", variant));
            assertEquals(List.of(), SpeciesValidation.overrideBreaks(plain, variant.overrides()));
        }

        List<SkinSet> client = SkinSets.of(sentToAClient(species));

        assertEquals(SkinSets.of(species), client);
        assertEquals(new SkinNumbers(0.01, 0.5, 0.5, 2, 2), client.get(1).numbers());
        assertEquals(new SkinNumbers(15, 8, 12, 30, 30), client.get(2).numbers());
        assertEquals(
                new SkinNumbers(1, 0, 0, 10, 10),
                SkinSets.of(sentToAClient(plain)).getFirst().numbers());
    }

    /** From the record of the server, through the join packet, to the list of the client. */
    @Test
    void theClientListEqualsTheServerList() {
        SpeciesData full = SpeciesDataCodecTest.full();
        SpeciesData species = full.withLook(full.look().withVariants(List.of(SORNA, JW)));

        SkinData sent = sentToAClient(species);
        List<SkinSet> client = SkinSets.of(sent);

        assertEquals(SkinSets.of(species), client);
        assertEquals(
                List.of(
                        new SkinSet(
                                "",
                                "",
                                List.of(
                                        BiomeGroup.DESERT,
                                        BiomeGroup.PLAINS,
                                        BiomeGroup.FOREST,
                                        BiomeGroup.TAIGA,
                                        BiomeGroup.SWAMP,
                                        BiomeGroup.RIVER),
                                Optional.empty(),
                                SpeciesDataCodecTest.numbersOfFull(4, 2, 6, 8, 16),
                                1),
                        new SkinSet(
                                "sorna",
                                "rex_sorna_skin",
                                List.of(BiomeGroup.HILLS, BiomeGroup.CAVES),
                                Optional.of(new SkinModel(SORNA_MODEL, 4.13, 6.7, 5.3)),
                                SpeciesDataCodecTest.numbersOfFull(4.41, 2.13, 6.37, 9.1, 14.3),
                                0.65),
                        new SkinSet(
                                "jw",
                                "rex_jw",
                                List.of(BiomeGroup.BADLANDS),
                                Optional.empty(),
                                SpeciesDataCodecTest.numbersOfFull(4, 2, 6, 8, 16),
                                1)),
                client);
        assertEquals(Optional.of(new SpeciesData.Eyeshine(0xC8F03C, 0.4)), sent.eyeshine());
        assertNotEquals(sent, sentToAClient(full), "other sets give other skin data");
    }

    /** An animal whose walk is its run has no slower pace: the amble is the walk. */
    @Test
    void anAmbleThatIsTheWalkReachesTheClient() {
        double[] numbers = {4, 6, 6, 6, 8, 16, 1, 4.1, 6.7, 5.3};

        SkinNumbers read =
                SkinData.Entry.STREAM_CODEC.decode(wireOfNumbers(numbers)).set().numbers();

        assertEquals(6, read.ambleSpeed());
    }

    /** The gaits are in the packet one time, and each set of the client has them. */
    @Test
    void theGaitsTravelOneTimeForAllSets() {
        SpeciesGait own = gait(0.5);
        SkinData none = new SkinData(withGaits(2, Optional.empty(), Map.of()), Optional.empty());
        SkinData two = new SkinData(withGaits(2, Optional.of(own), models(1)), Optional.empty());
        SkinData three = new SkinData(withGaits(3, Optional.of(own), models(1)), Optional.empty());

        assertEquals(two, SkinData.STREAM_CODEC.decode(encoded(two)));
        // On two legs: 5 doubles, 2 for the legs, and a byte for each of the 3 absent numbers.
        int gaitBytes = 7 * 8 + 3;
        int withName = 1 + "model_0".length() + gaitBytes;
        assertEquals(
                encoded(none).readableBytes() + gaitBytes + withName, encoded(two).readableBytes());
        SkinData threeWithNone =
                new SkinData(withGaits(3, Optional.empty(), Map.of()), Optional.empty());
        assertEquals(
                encoded(threeWithNone).readableBytes() + gaitBytes + withName,
                encoded(three).readableBytes());
    }

    @Test
    void twoSetsWithOtherGaitsAreRefused() {
        List<SkinData.Entry> ofTwo = new ArrayList<>(withGaits(1, Optional.empty(), Map.of()));
        ofTwo.add(withGaits(2, Optional.of(gait(0.5)), Map.of()).getLast());
        assertThrows(IllegalArgumentException.class, () -> new SkinData(ofTwo, Optional.empty()));

        ofTwo.set(1, withGaits(2, Optional.empty(), models(1)).getLast());
        assertThrows(IllegalArgumentException.class, () -> new SkinData(ofTwo, Optional.empty()));
    }

    @Test
    void aNinthModelOrALongNameFailsTheDecode() {
        List<SkinData.Entry> eight = withGaits(1, Optional.empty(), models(8));
        ByteBuf fits = encoded(new SkinData(eight, Optional.empty()));
        SkinData read = SkinData.STREAM_CODEC.decode(fits);
        assertEquals(8, read.sets().getFirst().set().numbers().gaitByModel().size());

        ByteBuf nine = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(nine, 1);
        writeSet(nine, "", "");
        nine.writeBoolean(false);
        ByteBufCodecs.VAR_INT.encode(nine, 9);
        DecoderException refused =
                assertThrows(DecoderException.class, () -> SkinData.STREAM_CODEC.decode(nine));
        assertTrue(refused.getMessage().contains("8"), refused.getMessage());

        ByteBuf longName = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(longName, 1);
        writeSet(longName, "", "");
        longName.writeBoolean(false);
        ByteBufCodecs.VAR_INT.encode(longName, 1);
        ByteBufCodecs.STRING_UTF8.encode(longName, "m".repeat(65));
        refused =
                assertThrows(DecoderException.class, () -> SkinData.STREAM_CODEC.decode(longName));
        assertTrue(refused.getMessage().contains("at most 64"), refused.getMessage());
    }

    /** The rules of a species file, asked on the client: legs with such numbers never step. */
    @Test
    void aGaitThatNoSpeciesFileMayHaveFailsTheDecode() {
        for (double cycle : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            Optional<SpeciesGait> bad = Optional.of(gait(cycle));
            SkinData own = new SkinData(withGaits(1, bad, Map.of()), Optional.empty());
            SkinData ofModel =
                    new SkinData(
                            withGaits(1, Optional.empty(), Map.of("rex", gait(cycle))),
                            Optional.empty());
            for (SkinData data : List.of(own, ofModel)) {
                DecoderException refused =
                        assertThrows(
                                DecoderException.class,
                                () -> SkinData.STREAM_CODEC.decode(encoded(data)));
                assertTrue(
                        refused.getMessage().contains("walk_cycle_blocks"), refused.getMessage());
            }
        }
    }

    /** The first {@code count} sets of {@link #entry}, each with these gaits. */
    private static List<SkinData.Entry> withGaits(
            int count, Optional<SpeciesGait> gait, Map<String, SpeciesGait> gaitByModel) {
        List<SkinData.Entry> sets = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            SkinSet set = entry(i).set();
            sets.add(
                    new SkinData.Entry(
                            new SkinSet(
                                    set.id(),
                                    set.textureSet(),
                                    set.biomeGroups(),
                                    set.model(),
                                    set.numbers().withGaits(gait, gaitByModel),
                                    set.maleColourStrength())));
        }
        return sets;
    }

    private static Map<String, SpeciesGait> models(int count) {
        Map<String, SpeciesGait> gaits = new HashMap<>();
        for (int i = 0; i < count; i++) {
            gaits.put("model_" + i, gait(1.5 + i));
        }
        return gaits;
    }

    /** A gait on two legs whose feet stay as they landed. */
    private static SpeciesGait gait(double walkCycle) {
        return new SpeciesGait(
                Optional.empty(),
                1.44,
                4.64,
                walkCycle,
                3.48,
                0.25,
                new SpeciesGait.LegShifts(0.013, -0.016, Optional.empty(), Optional.empty()));
    }

    private static ByteBuf encoded(SkinData data) {
        ByteBuf buf = Unpooled.buffer();
        SkinData.STREAM_CODEC.encode(buf, data);
        return buf;
    }

    @Test
    void aProjectionWithNoSetsHasTheBaseSetOnly() {
        SpeciesProjection sized =
                new SpeciesProjection(
                        REX,
                        4.5F,
                        "cretaceous",
                        List.of(),
                        Optional.empty(),
                        0xE8D8C0,
                        0.75,
                        45,
                        8F,
                        16F,
                        3_820F);

        assertEquals(baseOnly(new SkinNumbers(4.5, 0, 0, 8, 16)), sized.skins());
        // The turn rates of the fallback species: 10 degrees per tick.
        SkinData fallbackRates = baseOnly(new SkinNumbers(4.5, 0, 0, 10, 10));
        assertEquals(fallbackRates, new SpeciesProjection(REX, 4.5F, "cretaceous").skins());
        assertEquals(
                fallbackRates, new SpeciesProjection(REX, 4.5F, "cretaceous", List.of()).skins());

        ByteBuf buf = Unpooled.buffer();
        SpeciesProjection.STREAM_CODEC.encode(buf, sized);
        assertEquals(sized, SpeciesProjection.STREAM_CODEC.decode(buf));
    }

    /** The base set alone, with every biome group. */
    private static SkinData baseOnly(SkinNumbers numbers) {
        SkinSet base =
                new SkinSet(
                        "",
                        "",
                        List.of(
                                BiomeGroup.DESERT,
                                BiomeGroup.BADLANDS,
                                BiomeGroup.PLAINS,
                                BiomeGroup.FOREST,
                                BiomeGroup.TAIGA,
                                BiomeGroup.HILLS,
                                BiomeGroup.SWAMP,
                                BiomeGroup.RIVER,
                                BiomeGroup.CAVES),
                        Optional.empty(),
                        numbers,
                        1);
        return new SkinData(List.of(new SkinData.Entry(base)), Optional.empty());
    }

    /** The skin data that a client has after the join packet of a server with this one species. */
    private static SkinData sentToAClient(SpeciesData species) {
        var before = SpeciesRegistry.records();
        // The sync sends the breeding switch too, and the unit tests load no file to read it from.
        SpeciesRegistry.acceptSync(
                new SpeciesSyncPayload(true, new SpeciesSyncPayload.Chunk(1, 0, 1), List.of()));
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.PIG, species));
            RegistryFriendlyByteBuf buf =
                    new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
            SpeciesSyncPayload.STREAM_CODEC.encode(buf, SpeciesRegistry.syncPayloads().getFirst());
            return SpeciesSyncPayload.STREAM_CODEC.decode(buf).species().getFirst().skins();
        } finally {
            SpeciesRegistry.replace(before);
            SpeciesRegistry.clearProjections();
        }
    }

    /** The set at place {@code i}, the base set at 0: each number is another one in each set. */
    private static SkinData.Entry entry(int i) {
        return new SkinData.Entry(
                new SkinSet(
                        i == 0 ? "" : "set_" + i,
                        i == 0 ? "" : "folder_" + i,
                        i < 9 ? List.of(BiomeGroup.values()[i]) : List.of(),
                        i % 2 == 0
                                ? Optional.empty()
                                : Optional.of(
                                        new SkinModel(
                                                Constants.modLoc("model_" + i),
                                                2.1 + 0.8 * i,
                                                3.3 + i,
                                                4.7 + i)),
                        new SkinNumbers(
                                1.1 + 0.8 * i,
                                0.7 + 0.4 * i,
                                1.9 + 0.6 * i,
                                0.3 + 0.5 * i,
                                2.3 + 1.1 * i,
                                5.9 + 1.3 * i,
                                Optional.empty(),
                                Map.of()),
                        1 - i * 0.05));
    }

    private static SkinData.Entry named(String id, String textureSet, Optional<SkinModel> model) {
        return new SkinData.Entry(
                new SkinSet(id, textureSet, List.of(), model, new SkinNumbers(1, 0, 0, 2, 2), 1));
    }

    /** The wire form of {@code count} sets and no eyeshine, written by hand. */
    private static ByteBuf wireOfSets(int count) {
        ByteBuf buf = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(buf, count);
        writeSet(buf, "", "");
        for (int i = 1; i < count; i++) {
            writeSet(buf, "set_" + i, "folder");
        }
        return writeNoGait(buf).writeBoolean(false);
    }

    /** The wire form of the base set and an eyeshine, written by hand. */
    private static ByteBuf wireOfEyeshine(int colour, double pupil) {
        ByteBuf buf = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(buf, 1);
        writeSet(buf, "", "");
        return writeNoGait(buf).writeBoolean(true).writeInt(colour).writeDouble(pupil);
    }

    /** No gait of the species, and none of another model. */
    private static ByteBuf writeNoGait(ByteBuf buf) {
        buf.writeBoolean(false);
        ByteBufCodecs.VAR_INT.encode(buf, 0);
        return buf;
    }

    /**
     * The wire form of a set with a model, written by hand: the height, the walk, the run, the
     * amble, the two turn rates and the colour strength, then the height and the bounds of the
     * model.
     */
    private static ByteBuf wireOfNumbers(double... numbers) {
        ByteBuf buf = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(buf, "sorna");
        ByteBufCodecs.STRING_UTF8.encode(buf, "rex_sorna");
        ByteBufCodecs.VAR_INT.encode(buf, 0);
        buf.writeBoolean(true);
        ByteBufCodecs.STRING_UTF8.encode(buf, "projectnublar:rex_sorna");
        buf.writeDouble(numbers[7]).writeDouble(numbers[8]).writeDouble(numbers[9]);
        for (int i = 0; i < 7; i++) {
            buf.writeDouble(numbers[i]);
        }
        return buf;
    }

    private static void assertNumberRefused(double[] good, int place, double value) {
        double[] numbers = good.clone();
        numbers[place] = value;
        ByteBuf bad = wireOfNumbers(numbers);
        assertThrows(
                DecoderException.class,
                () -> SkinData.Entry.STREAM_CODEC.decode(bad),
                "number " + place + " as " + value);
    }

    private static SpeciesData.Variant variantOf(
            String id,
            double height,
            double walk,
            double run,
            double turnRate,
            double colourStrength,
            double modelHeight,
            double bounds) {
        return new SpeciesData.Variant(
                id,
                id,
                List.of(),
                Optional.of(new SkinModel(SORNA_MODEL, modelHeight, bounds, bounds)),
                colourStrength,
                new SkinProfile.Overrides(
                        new SkinProfile.GrowthValues(
                                Optional.of(height), Optional.empty(), Optional.empty()),
                        new SkinProfile.MovementValues(
                                Optional.of(walk),
                                Optional.of(run),
                                Optional.empty(),
                                Optional.of(turnRate),
                                Optional.of(turnRate)),
                        SkinProfile.BodyValues.NONE));
    }

    /** Writes a set with no model by hand. */
    private static void writeSet(ByteBuf buf, String id, String textureSet, int... groups) {
        ByteBufCodecs.STRING_UTF8.encode(buf, id);
        ByteBufCodecs.STRING_UTF8.encode(buf, textureSet);
        ByteBufCodecs.VAR_INT.encode(buf, groups.length);
        for (int group : groups) {
            ByteBufCodecs.VAR_INT.encode(buf, group);
        }
        buf.writeBoolean(false);
        buf.writeDouble(4).writeDouble(2).writeDouble(6).writeDouble(2);
        buf.writeDouble(8).writeDouble(16);
        buf.writeDouble(1);
    }

    private static void assertRefused(ByteBuf set, String reason) {
        DecoderException refused =
                assertThrows(DecoderException.class, () -> SkinData.Entry.STREAM_CODEC.decode(set));
        assertTrue(refused.getMessage().contains(reason), refused.getMessage());
    }
}
