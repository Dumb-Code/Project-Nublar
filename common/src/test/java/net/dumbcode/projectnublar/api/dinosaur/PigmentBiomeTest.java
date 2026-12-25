package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The biomes that favour a pigment condition: which fossils remember their biome, what the drive
 * keeps of it, and the pull that its DNA gives.
 */
class PigmentBiomeTest {
    private static final double TOLERANCE = 1e-9;

    private static final Identifier LUSH_CAVES = biome("lush_caves");
    private static final Identifier DARK_FOREST = biome("dark_forest");
    private static final Identifier BADLANDS = biome("badlands");
    private static final Identifier ERODED_BADLANDS = biome("eroded_badlands");

    /** The class of each biome of these tests, as the tags of the game give it. */
    private static final Map<Identifier, PigmentClass> CLASSES =
            Map.of(
                    LUSH_CAVES, PigmentClass.SHIFTS,
                    DARK_FOREST, PigmentClass.DARK,
                    BADLANDS, PigmentClass.RED,
                    ERODED_BADLANDS, PigmentClass.RED);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static Identifier biome(String name) {
        return Identifier.withDefaultNamespace(name);
    }

    /** A skull mined in a biome, from an ore block of the biome's own group. */
    private static DNAData fossil(Identifier biome, BiomeGroup group) {
        return fossil(biome, group, group);
    }

    private static DNAData fossil(
            Identifier biome, @Nullable BiomeGroup groupOfBiome, BiomeGroup ofBlock) {
        DNAData data = sample(1, ofBlock, null);
        data.setFossilPiece(FossilPiece.TYRANNOSAURUS_SKULL);
        data.setQuality(Quality.COMMON);
        data.setBiome(PigmentBiomes.stored(biome, CLASSES.get(biome), groupOfBiome, ofBlock));
        return data;
    }

    private static DNAData sample(double fraction, BiomeGroup group, @Nullable Identifier biome) {
        DNAData data = new DNAData();
        data.setEntityType(EntityTypes.HORSE);
        data.setDnaPercentage(fraction);
        data.setBiomeGroup(group);
        data.setBiome(biome);
        return data;
    }

    private static PigmentPull pull(DriveData drive) {
        return PigmentPull.of(drive, EntityTypes.HORSE, CLASSES::get);
    }

    private static void assertPull(
            double white, double dark, double red, double pale, double shifts, PigmentPull pull) {
        assertEquals(white, pull.white(), TOLERANCE, "white");
        assertEquals(dark, pull.dark(), TOLERANCE, "dark");
        assertEquals(red, pull.red(), TOLERANCE, "red");
        assertEquals(pale, pull.pale(), TOLERANCE, "pale");
        assertEquals(shifts, pull.shifts(), TOLERANCE, "shifts");
    }

    // The fossil

    /** Both caves are of one group, but only the lush ones favour yellow and blue. */
    @Test
    void aLushCavesFossilStoresItsBiomeAndAPlainsFossilDoesNot() {
        assertEquals(LUSH_CAVES, fossil(LUSH_CAVES, BiomeGroup.CAVES).getBiome());
        assertNull(fossil(biome("plains"), BiomeGroup.PLAINS).getBiome());
        assertNull(fossil(biome("dripstone_caves"), BiomeGroup.CAVES).getBiome());

        DriveData lush = DriveData.EMPTY.withSample(sample(0.4, BiomeGroup.CAVES, LUSH_CAVES));
        assertPull(0, 0, 0, 0, 1, pull(lush));
        DriveData dripstone = DriveData.EMPTY.withSample(sample(0.4, BiomeGroup.CAVES, null));
        assertPull(0, 0, 0, 0, 0, pull(dripstone));
        assertPull(0, 0, 0, 0, 0.5, pull(lush.withSample(sample(0.4, BiomeGroup.CAVES, null))));
    }

    @Test
    void aDarkForestFossilCountsForDarkAndAForestFossilTooByItsGroup() {
        assertEquals(DARK_FOREST, fossil(DARK_FOREST, BiomeGroup.FOREST).getBiome());
        assertNull(fossil(biome("forest"), BiomeGroup.FOREST).getBiome());

        DriveData dark = DriveData.EMPTY.withSample(sample(0.3, BiomeGroup.FOREST, DARK_FOREST));
        assertPull(0, 1, 0, 0, 0, pull(dark));
        DriveData forest = DriveData.EMPTY.withSample(sample(0.3, BiomeGroup.FOREST, null));
        assertPull(0, 1, 0, 0, 0, pull(forest));
        assertPull(0, 1, 0, 0, 0, pull(dark.withSample(sample(0.3, BiomeGroup.FOREST, null))));
    }

    @Test
    void twoFossilsOfOneBadlandsBiomeStackAndOfTwoBadlandsBiomesDoNot() {
        DNAData first = fossil(ERODED_BADLANDS, BiomeGroup.BADLANDS);
        DNAData second = fossil(ERODED_BADLANDS, BiomeGroup.BADLANDS);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, fossil(BADLANDS, BiomeGroup.BADLANDS));
    }

    /** Silk Touch moves an ore; where it is placed again tells nothing about its fossil. */
    @Test
    void aMovedOreStoresItsGroupOnly() {
        DNAData moved = fossil(LUSH_CAVES, BiomeGroup.CAVES, BiomeGroup.PLAINS);

        assertNull(moved.getBiome());
        assertEquals(fossil(biome("plains"), BiomeGroup.PLAINS), moved, "it stacks as before");
        assertNull(
                PigmentBiomes.stored(
                        biome("snowy_plains"), PigmentClass.WHITE, null, BiomeGroup.TAIGA),
                "a biome of no fossil group");
    }

    @Test
    void twoPlainsFossilsStillStack() {
        assertEquals(
                fossil(biome("plains"), BiomeGroup.PLAINS),
                fossil(biome("sunflower_plains"), BiomeGroup.PLAINS));
    }

    /**
     * "Caves" alone, "Caves: Lush Caves", the id for a biome with no name, and "Desert" once for
     * the vanilla desert of the desert group. The desert of a mod can have another name.
     */
    @Test
    void theOriginLineNamesTheGroupAndARememberedBiome() {
        Component caves = Component.translatable("biome_group.projectnublar.caves");

        assertEquals(caves, PigmentBiomes.originLine(BiomeGroup.CAVES, null));
        assertEquals(
                Component.translatable(
                        "tooltip.projectnublar.group_and_biome",
                        caves,
                        Component.translatableWithFallback(
                                "biome.minecraft.lush_caves", "minecraft:lush_caves")),
                PigmentBiomes.originLine(BiomeGroup.CAVES, LUSH_CAVES));
        assertEquals(
                Component.translatable(
                        "tooltip.projectnublar.group_and_biome",
                        caves,
                        Component.translatableWithFallback(
                                "biome.more_caves.wet_cave", "more_caves:wet_cave")),
                PigmentBiomes.originLine(
                        BiomeGroup.CAVES, Identifier.parse("more_caves:wet_cave")));

        assertEquals(
                Component.translatable("biome_group.projectnublar.desert"),
                PigmentBiomes.originLine(BiomeGroup.DESERT, biome("desert")));
        assertEquals(
                Component.translatable(
                        "tooltip.projectnublar.group_and_biome",
                        Component.translatable("biome_group.projectnublar.desert"),
                        Component.translatableWithFallback(
                                "biome.some_mod.desert", "some_mod:desert")),
                PigmentBiomes.originLine(BiomeGroup.DESERT, Identifier.parse("some_mod:desert")));
        Component badlands = Component.translatable("biome_group.projectnublar.badlands");
        assertEquals(badlands, PigmentBiomes.originLine(BiomeGroup.BADLANDS, BADLANDS));
        assertEquals(
                Component.translatable(
                        "tooltip.projectnublar.group_and_biome",
                        badlands,
                        Component.translatableWithFallback(
                                "biome.minecraft.eroded_badlands", "minecraft:eroded_badlands")),
                PigmentBiomes.originLine(BiomeGroup.BADLANDS, ERODED_BADLANDS));
    }

    // The drive

    @Test
    void theDriveKeepsAtMostSixteenBiomes() {
        DriveData drive = DriveData.EMPTY;
        for (int i = 1; i <= 17; i++) {
            drive = drive.withSample(sample(0.04, BiomeGroup.BADLANDS, biome("mesa_" + i)));
        }

        Map<Identifier, Double> share = drive.pigmentBiomeShare(EntityTypes.HORSE);
        assertEquals(16, share.size());
        assertEquals(1 / 17.0, share.get(biome("mesa_16")), TOLERANCE);
        assertFalse(share.containsKey(biome("mesa_17")));
        assertEquals(Map.of(BiomeGroup.BADLANDS, 1.0), drive.biomeShare(EntityTypes.HORSE));
        // The 17th biome counts by its group; the others by their own class.
        assertPull(
                0,
                0,
                1 / 17.0,
                0,
                16 / 17.0,
                PigmentPull.of(drive, EntityTypes.HORSE, biome -> PigmentClass.SHIFTS));

        DriveData more = drive.withSample(sample(0.04, BiomeGroup.BADLANDS, biome("mesa_1")));
        assertEquals(
                2 / 18.0,
                more.pigmentBiomeShare(EntityTypes.HORSE).get(biome("mesa_1")),
                TOLERANCE);
    }

    @Test
    void aBadlandsDriveHasAFullRedPull() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(0.2, BiomeGroup.BADLANDS, BADLANDS))
                        .withSample(sample(0.3, BiomeGroup.BADLANDS, ERODED_BADLANDS))
                        .withSample(sample(0.1, BiomeGroup.BADLANDS, null));

        assertPull(0, 0, 1, 0, 0, pull(drive));
        assertEquals(Map.of(BiomeGroup.BADLANDS, 1.0), drive.biomeShare(EntityTypes.HORSE));
        assertEquals(1 / 3.0, drive.pigmentBiomeShare(EntityTypes.HORSE).get(BADLANDS), TOLERANCE);
        assertEquals(
                0.5, drive.pigmentBiomeShare(EntityTypes.HORSE).get(ERODED_BADLANDS), TOLERANCE);
    }

    /** A data pack can put a biome of the taiga group into the tag of the red biomes. */
    @Test
    void aStoredBiomeCountsForItsTagAndNotForItsGroup() {
        Identifier redTaiga = biome("red_taiga");
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(0.3, BiomeGroup.TAIGA, redTaiga))
                        .withSample(sample(0.1, BiomeGroup.TAIGA, null));

        assertPull(
                0.25,
                0,
                0.75,
                0,
                0,
                PigmentPull.of(drive, EntityTypes.HORSE, biome -> PigmentClass.RED));
    }

    /** The mod or the data pack of the biome is gone: its DNA is not lost for the pull. */
    @Test
    void aStoredBiomeWithNoClassAnyMoreCountsByItsGroup() {
        DriveData drive =
                DriveData.EMPTY.withSample(sample(0.3, BiomeGroup.DESERT, biome("gone_dunes")));

        assertPull(0, 0, 0, 1, 0, PigmentPull.of(drive, EntityTypes.HORSE, biome -> null));
    }

    @Test
    void theDriveCodecRoundTripsTheBiomesAndTheUnlockedConditions() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(0.25, BiomeGroup.CAVES, LUSH_CAVES))
                        .withSample(sample(0.75, BiomeGroup.FOREST, DARK_FOREST))
                        .withUnlockedPigment(EntityTypes.COW, PigmentCondition.ALBINO);
        for (PigmentCondition condition : PigmentCondition.values()) {
            if (condition != PigmentCondition.NORMAL) {
                drive = drive.withUnlockedPigment(EntityTypes.HORSE, condition);
            }
        }

        DriveData loaded =
                DriveData.CODEC
                        .parse(
                                NbtOps.INSTANCE,
                                DriveData.CODEC.encodeStart(NbtOps.INSTANCE, drive).getOrThrow())
                        .getOrThrow();
        RegistryFriendlyByteBuf buffer =
                RegistryFriendlyByteBuf.decorator(
                                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                        .apply(new FriendlyByteBuf(Unpooled.buffer()));
        DriveData.STREAM_CODEC.encode(buffer, drive);
        DriveData synced = DriveData.STREAM_CODEC.decode(buffer);

        assertEquals(0, buffer.readableBytes(), "every byte is read");
        for (DriveData copy : new DriveData[] {loaded, synced}) {
            assertEquals(drive, copy);
            assertEquals(
                    Map.of(LUSH_CAVES, 0.25, DARK_FOREST, 0.75),
                    copy.pigmentBiomeShare(EntityTypes.HORSE));
            assertEquals(
                    Map.of(BiomeGroup.CAVES, 0.25, BiomeGroup.FOREST, 0.75),
                    copy.biomeShare(EntityTypes.HORSE));
            assertEquals(14, copy.unlockedPigment(EntityTypes.HORSE).size());
            assertEquals(Set.of(PigmentCondition.ALBINO), copy.unlockedPigment(EntityTypes.COW));
        }
    }

    /** A data pack changed the groups between two fossils of one biome. */
    @Test
    void aBiomeThatCameWithAnotherGroupBeforeCountsByItsGroup() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(0.3, BiomeGroup.FOREST, DARK_FOREST))
                        .withSample(sample(0.1, BiomeGroup.TAIGA, DARK_FOREST));

        assertEquals(Map.of(DARK_FOREST, 0.75), drive.pigmentBiomeShare(EntityTypes.HORSE));
        assertEquals(
                Map.of(BiomeGroup.FOREST, 0.75, BiomeGroup.TAIGA, 0.25),
                drive.biomeShare(EntityTypes.HORSE));
        assertPull(0.25, 0.75, 0, 0, 0, pull(drive));
    }

    /** A hatch, a failed egg and "Save preset" change only their own part of the drive. */
    @Test
    void eachOtherChangeKeepsTheBiomesAndTheConditions() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(0.4, BiomeGroup.CAVES, LUSH_CAVES))
                        .withUnlockedPigment(EntityTypes.HORSE, PigmentCondition.CYAN);
        Map<VariantLayer, LayerColour> preset =
                Map.of(VariantLayer.ownSet("base"), LayerColour.of(0x2E5A1C));

        for (DriveData changed :
                List.of(
                        drive.withHatch(EntityTypes.HORSE),
                        drive.withFailedEgg(EntityTypes.HORSE),
                        drive.withColourPreset(EntityTypes.HORSE, preset))) {
            assertEquals(Map.of(LUSH_CAVES, 1.0), changed.pigmentBiomeShare(EntityTypes.HORSE));
            assertEquals(Set.of(PigmentCondition.CYAN), changed.unlockedPigment(EntityTypes.HORSE));
        }
    }

    @Test
    void aNormalCopyIsNoConditionToUnlock() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        DriveData.EMPTY.withUnlockedPigment(
                                EntityTypes.HORSE, PigmentCondition.NORMAL));
        assertEquals(Set.of(), DriveData.EMPTY.unlockedPigment(EntityTypes.HORSE));

        ListTag unlocked = new ListTag();
        unlocked.add(StringTag.valueOf("normal"));
        CompoundTag horse = new CompoundTag();
        horse.putString("id", "minecraft:horse");
        horse.put("unlocked_pigment", unlocked);
        ListTag species = new ListTag();
        species.add(horse);
        CompoundTag saved = new CompoundTag();
        saved.put("species", species);
        String error =
                DriveData.CODEC.parse(NbtOps.INSTANCE, saved).error().orElseThrow().message();
        assertTrue(error.contains("normal is no condition to unlock"), error);
    }

    @Test
    void theConditionsThatWaitJoinTheDriveWithTheEggCounts() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(0.5, BiomeGroup.CAVES, LUSH_CAVES))
                        .withHatch(EntityTypes.HORSE)
                        .withUnlockedPigment(EntityTypes.HORSE, PigmentCondition.CYAN);
        DriveData waiting =
                DriveData.EMPTY
                        .withHatch(EntityTypes.HORSE)
                        .withUnlockedPigment(EntityTypes.HORSE, PigmentCondition.CYAN)
                        .withUnlockedPigment(EntityTypes.HORSE, PigmentCondition.PIEBALD)
                        .withFailedEgg(EntityTypes.COW)
                        .withUnlockedPigment(EntityTypes.COW, PigmentCondition.ALBINO);

        DriveData joined = drive.withEggCountsOf(waiting);

        assertEquals(2, joined.hatched(EntityTypes.HORSE));
        assertEquals(
                Set.of(PigmentCondition.CYAN, PigmentCondition.PIEBALD),
                joined.unlockedPigment(EntityTypes.HORSE));
        assertEquals(1, joined.failed(EntityTypes.COW));
        assertEquals(Set.of(PigmentCondition.ALBINO), joined.unlockedPigment(EntityTypes.COW));
        assertEquals(Map.of(LUSH_CAVES, 1.0), joined.pigmentBiomeShare(EntityTypes.HORSE));
    }

    /** The drive counts as before: by its groups. */
    @Test
    void anOldDriveLoadsWithNoBiomeShares() {
        CompoundTag biomes = new CompoundTag();
        biomes.putInt("badlands", 3_000);
        biomes.putInt("caves", 1_000);
        CompoundTag horse = new CompoundTag();
        horse.putString("id", "minecraft:horse");
        horse.put("biomes", biomes);
        horse.putInt("hatched", 2);
        ListTag species = new ListTag();
        species.add(horse);
        CompoundTag old = new CompoundTag();
        old.putInt(SaveVersion.KEY, SaveVersion.CURRENT);
        old.put("species", species);

        DriveData drive = DriveData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();

        assertEquals(Map.of(), drive.pigmentBiomeShare(EntityTypes.HORSE));
        assertEquals(Set.of(), drive.unlockedPigment(EntityTypes.HORSE));
        assertEquals(2, drive.hatched(EntityTypes.HORSE));
        assertEquals(
                Map.of(BiomeGroup.BADLANDS, 0.75, BiomeGroup.CAVES, 0.25),
                drive.biomeShare(EntityTypes.HORSE));
        assertPull(0, 0, 0.75, 0, 0, pull(drive));
        CompoundTag saved =
                (CompoundTag) DriveData.CODEC.encodeStart(NbtOps.INSTANCE, drive).getOrThrow();
        assertEquals(old, saved, "it saves as before, with no new key");

        DriveData grown = drive.withSample(sample(0.4, BiomeGroup.CAVES, LUSH_CAVES));
        assertPull(0, 0, 0.375, 0, 0.5, pull(grown));
        assertTrue(grown.biomeShare(EntityTypes.HORSE).containsKey(BiomeGroup.CAVES));
    }
}
