package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A sample of every variant of its species: its saved form, and what it adds to a drive. */
class AllVariantSampleTest {
    private static final String KEY = "all_variants";
    private static final String PALE = "minecraft:pale";
    private static final String SPOTTED = "minecraft:spotted";
    private static final String PALE_ENTRY = "minecraft:wolf_minecraft:pale";
    private static final String SPOTTED_ENTRY = "minecraft:wolf_minecraft:spotted";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theListSurvivesAStackSaveAndRead() {
        DNAData wolves = listSample(EntityTypes.WOLF, 1, PALE, SPOTTED);

        // A stack holds the stored copy and is saved through the codec.
        DNAData loaded = parse(encode(wolves.storedCopy()));

        assertEquals(List.of(PALE, SPOTTED), loaded.getAllVariants());
        assertEquals(wolves, loaded);
        assertEquals(wolves.hashCode(), loaded.hashCode());
        assertEquals(wolves, loaded.copy());
    }

    @Test
    void twoSamplesWithDifferentListsAreNotEqual() {
        DNAData wolves = listSample(EntityTypes.WOLF, 1, PALE, SPOTTED);

        assertNotEquals(wolves, listSample(EntityTypes.WOLF, 1, PALE));
        assertNotEquals(wolves, listSample(EntityTypes.WOLF, 1));
        assertEquals(wolves, listSample(EntityTypes.WOLF, 1, PALE, SPOTTED));
    }

    @Test
    void aNormalSampleWritesNoList() {
        DNAData wolf = listSample(EntityTypes.WOLF, 1);
        wolf.setVariant(PALE);

        CompoundTag saved = encode(wolf);

        assertFalse(saved.contains(KEY));
        assertEquals(List.of(), parse(saved).getAllVariants());
    }

    @Test
    void aListSampleFillsEveryListedVariant() {
        DNAData wolves = listSample(EntityTypes.WOLF, 0.4, PALE, SPOTTED);
        wolves.setBiomeGroup(BiomeGroup.FOREST);

        DriveData drive = DriveData.EMPTY.withSample(wolves);

        assertEquals(Set.of(PALE_ENTRY, SPOTTED_ENTRY), drive.ids());
        assertEquals(new DriveData.Entry(EntityTypes.WOLF, PALE, 4_000), drive.entry(PALE_ENTRY));
        assertEquals(
                new DriveData.Entry(EntityTypes.WOLF, SPOTTED, 4_000), drive.entry(SPOTTED_ENTRY));
        assertEquals(Set.of(BiomeGroup.FOREST), drive.biomeShare(EntityTypes.WOLF).keySet());
    }

    @Test
    void aListSampleIsFullOnlyWhenEveryVariantIsFull() {
        DNAData wolves = listSample(EntityTypes.WOLF, 1, PALE, SPOTTED);
        DNAData pale = listSample(EntityTypes.WOLF, 1);
        pale.setVariant(PALE);

        DriveData onlyPale = DriveData.EMPTY.withSample(pale);

        assertTrue(onlyPale.hasAllOf(pale));
        assertFalse(onlyPale.hasAllOf(wolves));
        assertTrue(onlyPale.withSample(wolves).hasAllOf(wolves));
    }

    @Test
    void aListSampleIsNotFullWhileEveryVariantIsPartlyFilled() {
        DriveData drive =
                DriveData.EMPTY.withSample(listSample(EntityTypes.WOLF, 0.4, PALE, SPOTTED));

        assertFalse(drive.hasAllOf(listSample(EntityTypes.WOLF, 1, PALE, SPOTTED)));
    }

    @Test
    void anOversizedListIsRefused() {
        List<String> tooMany = Collections.nCopies(DNAData.MAX_VARIANTS + 1, PALE);
        List<String> tooLong = List.of("a".repeat(DNAData.MAX_VARIANT_LENGTH + 1));
        for (List<String> bad : List.of(tooMany, tooLong)) {
            CompoundTag saved = encode(listSample(EntityTypes.WOLF, 1, PALE));
            ListTag list = new ListTag();
            bad.forEach(id -> list.add(StringTag.valueOf(id)));
            saved.put(KEY, list);

            assertTrue(DNAData.CODEC.parse(NbtOps.INSTANCE, saved).isError());
            DNAData sample = new DNAData();
            assertThrows(IllegalArgumentException.class, () -> sample.setAllVariants(bad));
            assertEquals(List.of(), sample.getAllVariants());
        }
    }

    @Test
    void aFishListGivesOneEntryAndEveryColourButBlack() {
        DNAData fish = listSample(EntityTypes.TROPICAL_FISH, 1, "orange", "black", "white");

        DriveData drive = DriveData.EMPTY.withSample(fish);

        assertEquals(Set.of("minecraft:tropical_fish"), drive.ids());
        assertEquals(Set.of(DyeColor.ORANGE, DyeColor.WHITE), drive.fishColours());
        assertTrue(drive.hasAllOf(fish));
        assertFalse(drive.hasAllOf(listSample(EntityTypes.TROPICAL_FISH, 1, "orange", "lime")));
    }

    @Test
    void theTooltipHasOneLineForEveryVariant() {
        List<Component> lines = new ArrayList<>();

        listSample(EntityTypes.WOLF, 1, PALE, SPOTTED).createTooltip(lines::add);

        assertEquals(
                List.of(
                        Component.translatable("tooltip.projectnublar.dna_percent", "100"),
                        Component.translatable("tooltip.projectnublar.dna.all_variants")),
                lines);
    }

    private static DNAData listSample(EntityType<?> type, double fraction, String... variants) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        sample.setAllVariants(List.of(variants));
        return sample;
    }

    private static CompoundTag encode(DNAData data) {
        return (CompoundTag) DNAData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
    }

    private static DNAData parse(CompoundTag tag) {
        return DNAData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }
}
