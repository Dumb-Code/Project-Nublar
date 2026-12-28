package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a replay sees of the slots and the stores, and what is there after it. */
class AwayCreditTest {
    /** The slots of the tests: tasks take from the first, and only put into the second. */
    private static final int INPUT = 0;

    private static final int OUTPUT = 1;
    private static final int[] NO_AMOUNTS = {};

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensureItems();
    }

    private static NonNullList<ItemStack> slots(int coal, int stone) {
        return NonNullList.of(
                ItemStack.EMPTY,
                new ItemStack(Items.COAL, coal),
                new ItemStack(Items.STONE, stone));
    }

    private static void park(AwayCredit credit, NonNullList<ItemStack> slots) {
        credit.park(slots, slot -> slot == OUTPUT, slot -> false);
    }

    private static void restore(AwayCredit credit, NonNullList<ItemStack> slots) {
        credit.restore(
                slots,
                stack -> {
                    throw new AssertionError(stack + " did not fit");
                });
    }

    private static void assertCounts(NonNullList<ItemStack> slots, int coal, int stone) {
        assertEquals(coal, slots.get(INPUT).getCount(), "coal");
        assertEquals(stone, slots.get(OUTPUT).getCount(), "stone");
    }

    @Test
    void theCodecRoundTripsWithItsMarks() {
        NonNullList<ItemStack> slots = slots(3, 0);
        int[] amounts = {250, 0};
        AwayCredit credit = AwayCredit.of(slots, amounts);
        credit.keepMarks(IntList.of(1));

        AwayCredit loaded =
                AwayCredit.CODEC
                        .encodeStart(NbtOps.INSTANCE, credit)
                        .flatMap(tag -> AwayCredit.CODEC.parse(NbtOps.INSTANCE, tag))
                        .getOrThrow();

        assertEquals(IntList.of(1), loaded.markedTasks());
        assertFalse(loaded.differsFrom(slots, amounts, IntList.of(1)));
        assertTrue(loaded.differsFrom(slots(4, 0), amounts, IntList.of(1)), "another count");
        assertTrue(loaded.differsFrom(slots, new int[] {251, 0}, IntList.of(1)), "more water");
        assertTrue(loaded.differsFrom(slots, amounts, IntList.of()), "another mark");
    }

    @Test
    void parkAndRestoreGiveTheSameSlotsWhenNothingRan() {
        AwayCredit credit = AwayCredit.of(slots(3, 64), new int[] {250});
        NonNullList<ItemStack> now = slots(64, 10);

        park(credit, now);
        assertCounts(now, 3, 64);
        assertEquals(250, credit.amountInReplay(0, 1_000));

        restore(credit, now);
        assertCounts(now, 64, 10);
        assertEquals(1_000, credit.amountBack(0, 250));
    }

    @Test
    void anOutputThatWasEmptiedHasItsOldRoomInTheReplay() {
        AwayCredit credit = AwayCredit.of(slots(0, 62), NO_AMOUNTS);
        NonNullList<ItemStack> now = slots(0, 0);

        park(credit, now);
        assertCounts(now, 0, 62);

        now.get(OUTPUT).grow(2);
        restore(credit, now);
        assertCounts(now, 0, 2);
    }

    @Test
    void whatDoesNotFitGoesToTheOverflow() {
        AwayCredit credit = AwayCredit.of(slots(3, 0), NO_AMOUNTS);
        NonNullList<ItemStack> now = slots(0, 0);
        now.set(INPUT, new ItemStack(Items.WATER_BUCKET));
        List<ItemStack> overflow = new ArrayList<>();

        park(credit, now);
        assertTrue(now.get(INPUT).isEmpty(), "another item is not hidden");
        now.set(INPUT, new ItemStack(Items.BUCKET));
        credit.restore(now, overflow::add);

        assertTrue(now.get(INPUT).is(Items.BUCKET), "the replay's result is gone");
        assertEquals(1, overflow.size());
        assertTrue(overflow.getFirst().is(Items.WATER_BUCKET), "another item in the overflow");
    }

    @Test
    void theResultOfAReplayIsTheNewBaseline() {
        AwayCredit credit = AwayCredit.of(slots(3, 0), new int[] {250});
        NonNullList<ItemStack> now = slots(64, 0);

        park(credit, now);
        now.get(INPUT).shrink(2);
        now.set(OUTPUT, new ItemStack(Items.STONE, 2));
        assertEquals(250, credit.amountInReplay(0, 1_250));
        restore(credit, now);
        assertEquals(1_000, credit.amountBack(0, 0));

        assertCounts(now, 62, 2);
        assertFalse(credit.differsFrom(slots(1, 2), new int[] {0}, IntList.of()));
    }

    @Test
    void theBaselineIsTakenBeforeTheParkedItemsComeBack() {
        AwayCredit credit = AwayCredit.of(slots(3, 0), NO_AMOUNTS);
        NonNullList<ItemStack> now = slots(64, 0);

        park(credit, now);
        now.get(INPUT).shrink(2);
        restore(credit, now);
        assertCounts(now, 62, 0);

        park(credit, now);
        assertCounts(now, 1, 0);
    }
}
