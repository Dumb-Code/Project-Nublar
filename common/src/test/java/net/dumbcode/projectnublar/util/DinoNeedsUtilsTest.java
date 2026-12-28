package net.dumbcode.projectnublar.util;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hunger lines, the size of the bars, the days-without-water count and the diet test. The
 * lead's lines (2026-10-27): an animal wants food below 75 % hunger and stops eating above 90 %,
 * here on a 100-point bar.
 */
class DinoNeedsUtilsTest {

    private static final float MAX_HUNGER = 100F;
    /** The hunger and the thirst maximum of the six species, each once (lead, 2026-10-12). */
    private static final List<Float> SPECIES_MAXIMA =
            List.of(80F, 27F, 40F, 67F, 160F, 70F, 23F, 35F, 58F, 140F);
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
        DinoDietData carnivore = new DinoDietData("projectnublar:velociraptor", Map.of(BEEF, 5.0D));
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
    void aDrinkStartsTheDaysWithoutWaterAgain() {
        assertEquals(0, DinoNeedsUtils.daysWithoutWater(2, true));
        assertEquals(0, DinoNeedsUtils.daysWithoutWater(null, true));
        assertEquals(1, DinoNeedsUtils.daysWithoutWater(0, false), "the rollover after a drink counts one day");
        assertEquals(1, DinoNeedsUtils.daysWithoutWater(null, false), "the first rollover counts one day");
        assertEquals(3, DinoNeedsUtils.daysWithoutWater(2, false));
    }

    @Test
    void anAnimalThatDrinksEveryDayLivesPastItsThirdDay() {
        int maxDaysWithoutWater = 3; // every species' max_days_without_water
        Integer days = null;
        for (int day = 1; day <= 10; day++) {
            days = DinoNeedsUtils.daysWithoutWater(days, false);
            assertTrue(days < maxDaysWithoutWater, "day " + day + ": below the limit at the rollover");
            days = DinoNeedsUtils.daysWithoutWater(days, true);
        }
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
    void theStepsOfAWholeBarEndAtExactlyZero() {
        for (float maximum : SPECIES_MAXIMA) {
            assertEquals(0F, afterSteps(maximum, 10), "ten steps of a tenth of " + maximum);
            assertEquals(0F, afterSteps(maximum, 5), "five steps of a fifth of " + maximum);
        }
    }

    /** What is left of a full bar after this many steps, each of an equal part of it. */
    private static float afterSteps(float maximum, int steps) {
        float bar = maximum;
        for (int step = 1; step <= steps; step++) {
            assertTrue(bar > 0F, "empty before step " + step + " of " + steps);
            bar = DinoNeedsUtils.changedBar(bar, -maximum / steps, maximum);
        }
        return bar;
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
        assertTrue(DinoNeedsUtils.isLineFree(place, place, pos -> true));
    }

    @Test
    void oneFenceOnTheLineIsEnough() {
        Vec3 hunter = new Vec3(0.5, 64, 0.5);
        Vec3 prey = new Vec3(6.4, 64, 0.5);
        assertFalse(DinoNeedsUtils.isLineFree(hunter, prey, new BlockPos(3, 64, 0)::equals));
        assertTrue(DinoNeedsUtils.isLineFree(hunter, prey, new BlockPos(3, 64, 1)::equals));
    }

    /**
     * The blocks that the fence test asks about, in this order, when none of them is a fence. Each
     * is in the list once: vanilla can ask about the first one twice.
     */
    private static List<BlockPos> blocksOnLine(Vec3 from, Vec3 to) {
        Set<BlockPos> blocks = new LinkedHashSet<>();
        boolean isFree = DinoNeedsUtils.isLineFree(from, to, pos -> {
            blocks.add(pos.immutable());
            return false;
        });
        assertTrue(isFree, "no block is a fence");
        return List.copyOf(blocks);
    }
}
