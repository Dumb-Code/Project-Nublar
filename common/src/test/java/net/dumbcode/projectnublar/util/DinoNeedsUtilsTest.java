package net.dumbcode.projectnublar.util;

import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TestChunks;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.LoadedLine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hunger lines, the size of the bars, their steps, the cost of an empty bar and the diet test.
 * The lead's lines (2026-10-27): an animal wants food below 75 % hunger and stops eating above
 * 90 %, here on a 100-point bar.
 */
class DinoNeedsUtilsTest {

    private static final float MAX_HUNGER = 100F;
    /** The hunger and the thirst maximum of the seven species, each once (lead, 2026-10-12). */
    private static final List<Float> SPECIES_MAXIMA =
            List.of(80F, 27F, 40F, 67F, 160F, 70F, 23F, 35F, 58F, 140F, 56F, 48F);
    private static final List<String> SPECIES = List.of("tyrannosaurus_rex", "velociraptor",
            "dilophosaurus", "gallimimus", "triceratops", "brachiosaurus", "parasaurolophus");
    private static final double STEP_TOLERANCE = 1.0E-6;
    private static final String BEEF = "item.minecraft.beef";
    private static final String WHEAT = "item.minecraft.wheat";

    @Test
    void anAnimalWithoutADietEatsNothing() {
        // A reload can take a live animal's diet away (a removed diet file, or the fallback
        // record): Eat must stop, not throw in the brain tick.
        assertFalse(DinoNeedsUtils.inDiet(null, BEEF));
    }

    @Test
    void anAnimalEatsOnlyTheFoodOfItsDiet() {
        DinoDietData carnivore = new DinoDietData("projectnublar:velociraptor", Map.of(BEEF, 5.0D), List.of());
        assertTrue(DinoNeedsUtils.inDiet(carnivore, BEEF));
        assertFalse(DinoNeedsUtils.inDiet(carnivore, WHEAT));
    }

    @Test
    void anAnimalWantsFoodBelowTheLowLine() {
        assertTrue(DinoNeedsUtils.wantsFood(false, 74.9F, MAX_HUNGER), "74.9 % sets the flag");
        assertFalse(DinoNeedsUtils.wantsFood(false, 75F, MAX_HUNGER), "75 % is not below the line");
    }

    @Test
    void anEaterGoesOnEatingUpToTheHighLine() {
        // Between the lines the flag keeps its state: an eater that started below 75 % eats the food in reach.
        assertTrue(DinoNeedsUtils.wantsFood(true, 80F, MAX_HUNGER));
        assertTrue(DinoNeedsUtils.wantsFood(true, 90F, MAX_HUNGER), "90 % keeps the flag");
        assertFalse(DinoNeedsUtils.wantsFood(true, 90.1F, MAX_HUNGER), "90.1 % clears it");
    }

    @Test
    void aFedAnimalDoesNotWantFoodAgainBeforeTheLowLine() {
        // Without the two lines, the first hunger tick after a meal (90.1 -> 87.2) would send it back to food at once.
        assertFalse(DinoNeedsUtils.wantsFood(false, 87.2F, MAX_HUNGER));
        assertFalse(DinoNeedsUtils.wantsFood(false, 97F, MAX_HUNGER), "a full animal never wants food");
    }

    @Test
    void aBarKeepsItsShareOfANewMaximum() {
        float first = DinoNeedsUtils.keepShare(50F, 100F, 27F);
        assertEquals(13.5F, first, "50 of 100 for a Velociraptor");
        float second = DinoNeedsUtils.keepShare(first, 27F, 27F);
        assertEquals(13.5F, second, "the same maximum");
        assertEquals(13.5F, DinoNeedsUtils.keepShare(second, 27F, 27F), "once more");
        assertEquals(80F, DinoNeedsUtils.keepShare(50F, 100F, 160F), "a Brachiosaurus");
        assertEquals(0F, DinoNeedsUtils.keepShare(0F, 100F, 27F), "an empty bar");
    }

    @Test
    void aBarWithTheSameMaximumKeepsItsExactNumber() {
        for (float maximum : SPECIES_MAXIMA) {
            float bar = maximum / 7F;
            assertEquals(bar, DinoNeedsUtils.keepShare(bar, maximum, maximum));
        }
    }

    @Test
    void aBarNeverComesOutOfItsNewMaximum() {
        assertEquals(27F, DinoNeedsUtils.keepShare(250F, 100F, 27F));
        assertEquals(27F, DinoNeedsUtils.keepShare(50F, 27F, 27F));
        assertEquals(0F, DinoNeedsUtils.keepShare(-5F, 100F, 27F));
        assertEquals(27F, DinoNeedsUtils.keepShare(0F, 0F, 27F), "it had no bar, so it is full");
        assertEquals(27F, DinoNeedsUtils.keepShare(5F, Float.NaN, 27F), "a broken save");
        assertEquals(0F, DinoNeedsUtils.keepShare(5F, 100F, 0F), "a species with no bar");
    }

    @Test
    void oneStepTakesATenthOfTheHungerBarAndAFifthOfTheThirstBar() throws IOException {
        assertSteps("velociraptor", 2.7, 4.6);
        assertSteps("tyrannosaurus_rex", 8, 14);
        assertSteps("brachiosaurus", 16, 28);
    }

    private static void assertSteps(String name, double hunger, double thirst) throws IOException {
        SpeciesData species = species(name);
        assertEquals(hunger, hungerStep(species), STEP_TOLERANCE, "the hunger step of " + name);
        assertEquals(thirst, thirstStep(species), STEP_TOLERANCE, "the thirst step of " + name);
    }

    /** 5 steps a day: food lasts 2 days, and water 1. */
    @Test
    void tenHungerStepsAndFiveThirstStepsEndAtExactlyZero() throws IOException {
        for (String name : SPECIES) {
            SpeciesData species = species(name);
            assertEquals(0F, afterSteps((float) species.stats().hunger(), hungerStep(species), 10),
                    "the hunger of " + name);
            assertEquals(0F, afterSteps((float) species.stats().thirst(), thirstStep(species), 5),
                    "the thirst of " + name);
        }
    }

    private static double hungerStep(SpeciesData species) {
        SpeciesData.CarriedOver needs = species.carriedOver();
        return DinoNeedsUtils.needStep(
                (float) species.stats().hunger(), needs.hungerDrainDays(), needs.eatRatePerDay());
    }

    private static double thirstStep(SpeciesData species) {
        SpeciesData.CarriedOver needs = species.carriedOver();
        return DinoNeedsUtils.needStep(
                (float) species.stats().thirst(), needs.thirstDrainDays(), needs.drinkRatePerDay());
    }

    /** What is left of a full bar after this many steps. */
    private static float afterSteps(float maximum, double step, int steps) {
        float bar = maximum;
        for (int i = 1; i <= steps; i++) {
            assertTrue(bar > 0F, "empty before step " + i + " of " + steps);
            bar = DinoNeedsUtils.changedBar(bar, -step, maximum);
        }
        return bar;
    }

    private static SpeciesData species(String name) throws IOException {
        InputStream stream = DinoNeedsUtilsTest.class.getResourceAsStream(
                "/data/projectnublar/species/" + name + ".json");
        assertNotNull(stream, name + " species file is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return SpeciesData.CODEC.parse(JsonOps.INSTANCE, GsonHelper.parse(reader)).getOrThrow();
        }
    }

    /** Vanilla drops the second of two equal hits in one tick, so the two needs hurt in one hit. */
    @Test
    void theHungerHitComesTogetherWithEachSecondThirstHit() {
        for (long clock = 0; clock < 240; clock++) {
            int thirst = clock % 40 == 0 ? 1 : 0;
            int hunger = clock % 80 == 0 ? 1 : 0;
            assertEquals(thirst, DinoNeedsUtils.emptyBarDamage(clock, false, true), "at " + clock);
            assertEquals(hunger, DinoNeedsUtils.emptyBarDamage(clock, true, false), "at " + clock);
            assertEquals(thirst + hunger, DinoNeedsUtils.emptyBarDamage(clock, true, true),
                    "both at " + clock);
            assertEquals(0, DinoNeedsUtils.emptyBarDamage(clock, false, false), "fed at " + clock);
        }
    }

    @Test
    void aBarUnderAThousandthOfItsMaximumIsEmpty() {
        assertEquals(0F, DinoNeedsUtils.changedBar(1F, -0.93, 80F), "0.07 of 80");
        assertEquals(0.09F, DinoNeedsUtils.changedBar(1F, -0.91, 80F), 1.0E-6F, "0.09 of 80");
        assertEquals(0F, DinoNeedsUtils.changedBar(1F, -5, 80F), "never below 0");
    }

    /** The rule of a sip and of a bite: {@code sip}, {@code graze} and {@code feedAmount}. */
    @Test
    void aSipAndABiteStopAtTheMaximum() {
        assertEquals(20F, DinoNeedsUtils.changedBar(15F, 5, 23F));
        assertEquals(23F, DinoNeedsUtils.changedBar(20F, 5, 23F));
        assertEquals(23F, DinoNeedsUtils.changedBar(23F, 5, 23F));
        assertEquals(23F, DinoNeedsUtils.changedBar(0F, 100, 23F));
    }

    @Test
    void aFenceLineReadsEachBlockThatItGoesThrough() {
        // 5.9 blocks. In 5 steps of the same length the block at 3 has no place on the line.
        assertEquals(
                List.of(
                        new BlockPos(0, 64, 0),
                        new BlockPos(1, 64, 0),
                        new BlockPos(2, 64, 0),
                        new BlockPos(3, 64, 0),
                        new BlockPos(4, 64, 0),
                        new BlockPos(5, 64, 0),
                        new BlockPos(6, 64, 0)),
                blocksOnLine(new Vec3(0.5, 64, 0.5), new Vec3(6.4, 64, 0.5)));
    }

    @Test
    void aFenceLineBelowZeroReadsTheBlocksThatItCrosses() {
        assertEquals(
                List.of(
                        new BlockPos(-4, -60, -1),
                        new BlockPos(-3, -60, -1),
                        new BlockPos(-2, -60, -1),
                        new BlockPos(-1, -60, -1)),
                blocksOnLine(new Vec3(-3.5, -60, -0.5), new Vec3(-0.5, -60, -0.5)));
    }

    @Test
    void aSlantedFenceLineBelowZeroReadsEachBlockThatItGoesThrough() {
        assertEquals(
                List.of(
                        new BlockPos(-1, -60, -1),
                        new BlockPos(-2, -60, -1),
                        new BlockPos(-2, -60, -2),
                        new BlockPos(-3, -60, -2),
                        new BlockPos(-4, -60, -2),
                        new BlockPos(-4, -60, -3),
                        new BlockPos(-5, -60, -3),
                        new BlockPos(-6, -60, -3),
                        new BlockPos(-6, -60, -4),
                        new BlockPos(-7, -60, -4)),
                blocksOnLine(new Vec3(-0.5, -60, -0.5), new Vec3(-6.5, -60, -3.3)));
    }

    @Test
    void aFenceLineShorterThanABlockReadsTheBlocksAtItsTwoEnds() {
        assertEquals(
                List.of(new BlockPos(10, 64, 10), new BlockPos(11, 64, 10)),
                blocksOnLine(new Vec3(10.8, 64, 10.5), new Vec3(11.3, 64, 10.5)));
        // Nothing is between two bodies in one place.
        Vec3 place = new Vec3(10.8, 64, 10.5);
        assertTrue(isLineFree(place, place, pos -> true));
    }

    @Test
    void oneFenceOnTheLineIsEnough() {
        Vec3 hunter = new Vec3(0.5, 64, 0.5);
        Vec3 prey = new Vec3(6.4, 64, 0.5);
        assertFalse(isLineFree(hunter, prey, new BlockPos(3, 64, 0)::equals));
        assertTrue(isLineFree(hunter, prey, new BlockPos(3, 64, 1)::equals));
    }

    /**
     * The blocks that the fence test asks about, in this order, when none of them is a fence. Each
     * is in the list once: vanilla can ask about the first one twice.
     */
    private static List<BlockPos> blocksOnLine(Vec3 from, Vec3 to) {
        Set<BlockPos> blocks = new LinkedHashSet<>();
        boolean isFree = isLineFree(from, to, pos -> {
            blocks.add(pos.immutable());
            return false;
        });
        assertTrue(isFree, "no block is a fence");
        return List.copyOf(blocks);
    }

    /** Whether the line of the fence test is free, over land that is loaded. */
    private static boolean isLineFree(Vec3 from, Vec3 to, Predicate<BlockPos> isFence) {
        TestBootstrap.ensure();
        LoadedLevel level = BareDinosaur.withoutConstructor(LoadedLevel.class);
        return LoadedLine.isFree(level, from, to, (blocks, pos) -> isFence.test(pos));
    }

    /** Each chunk is there. No test reads a block here. */
    private static final class LoadedLevel extends ServerLevel {
        private LoadedLevel() {
            super(null, null, null, null, null, null, false, 0, null, false);
        }

        @Override
        public ServerChunkCache getChunkSource() {
            return TestChunks.ALL;
        }
    }
}
