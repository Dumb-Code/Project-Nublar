package net.dumbcode.projectnublar.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Tests of the work queue of a level, with a list in the place of the world. */
class LevelWorkTest {
    private static final BlockPos HERE = new BlockPos(3, 64, -5);

    private final List<String> world = new ArrayList<>();
    private final List<Integer> ran = new ArrayList<>();
    private final LevelWork work = new LevelWork(this::appear);

    /** A server gives the items their stack limits while it loads its data. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                .build(VanillaRegistries.createLookup())
                .forEach(components -> components.apply());
    }

    private void appear(BlockPos place, ItemStack stack) {
        if (stack.is(Items.TNT)) {
            throw new IllegalStateException("a stack that fails, for the test");
        }
        String item = stack.getItem().toString().replace("minecraft:", "");
        this.world.add(stack.getCount() + " " + item + " at " + place.getX());
    }

    /** Adds units that write down their numbers, from {@code first} to {@code last}. */
    private void addNumbers(int first, int last) {
        for (int i = first; i <= last; i++) {
            int number = i;
            this.work.add(drops -> this.ran.add(number));
        }
    }

    @Test
    void eightUnitsRunPerTickInOrder() {
        this.addNumbers(1, 20);
        assertEquals(20, this.work.waiting());

        this.work.runTick();
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8), this.ran);
        assertEquals(12, this.work.waiting());

        this.work.runTick();
        this.work.runTick();
        assertEquals(
                List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20),
                this.ran);
        assertEquals(0, this.work.waiting());
    }

    @Test
    void theStopStepRunsEveryUnit() {
        this.addNumbers(1, 3);
        this.work.add(drops -> {
            throw new IllegalStateException("a unit that fails, for the test");
        });
        this.addNumbers(4, 100);

        this.work.finish();

        assertEquals(100, this.ran.size());
        assertEquals(1, this.ran.getFirst());
        assertEquals(100, this.ran.getLast());
        assertEquals(0, this.work.waiting());
    }

    /** As when an entity listener of another mod fails. */
    @Test
    void aStackThatFailsAtTheStopDoesNotStopTheOthers() {
        this.work.add(drops -> {
            drops.add(HERE, new ItemStack(Items.TNT));
            drops.add(HERE, new ItemStack(Items.APPLE));
        });

        this.work.finish();

        assertEquals(List.of("1 apple at 3"), this.world);
    }

    @Test
    void aUnitAddedDuringTheStopStepRunsToo() {
        this.addNumbers(1, 9);
        this.work.add(drops -> {
            this.ran.add(10);
            this.work.add(later -> {
                this.ran.add(12);
                later.add(HERE, new ItemStack(Items.STICK));
            });
        });
        this.addNumbers(11, 11);

        this.work.finish();

        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12), this.ran);
        assertEquals(List.of("1 stick at 3"), this.world);
    }

    @Test
    void onlyOneUnitWaitsForABlock() {
        assertTrue(this.work.addOnce(HERE, drops -> this.ran.add(1)));
        assertTrue(this.work.isWaitingFor(HERE));
        assertFalse(this.work.addOnce(new BlockPos(HERE), drops -> this.ran.add(2)));
        assertFalse(this.work.isWaitingFor(HERE.above()));
        assertTrue(this.work.addOnce(HERE.above(), drops -> this.ran.add(3)));

        this.work.runTick();
        assertEquals(List.of(1, 3), this.ran);
        assertFalse(this.work.isWaitingFor(HERE));

        assertTrue(this.work.addOnce(HERE, drops -> this.ran.add(4)));
    }

    @Test
    void theDropsOfATickLieInFullStacksAfterTheLastUnit() {
        ItemStack sticks = new ItemStack(Items.STICK, 40);
        for (int i = 0; i < 3; i++) {
            this.work.add(drops -> {
                drops.add(HERE, sticks);
                drops.add(HERE, new ItemStack(Items.EGG, 10));
                drops.add(HERE, new ItemStack(Items.IRON_SWORD));
                assertEquals(List.of(), this.world, "a drop appeared before the last unit");
            });
        }

        this.work.runTick();

        assertEquals(
                List.of(
                        "64 stick at 3",
                        "16 egg at 3",
                        "1 iron_sword at 3",
                        "56 stick at 3",
                        "14 egg at 3",
                        "1 iron_sword at 3",
                        "1 iron_sword at 3"),
                this.world);
        assertEquals(40, sticks.getCount(), "the stack of the caller changed");
    }

    @Test
    void equalDropsFarFromEachOtherStayApart() {
        this.work.add(drops -> drops.add(HERE, new ItemStack(Items.APPLE)));
        this.work.add(drops -> drops.add(HERE.east(20), new ItemStack(Items.APPLE)));

        this.work.runTick();

        assertEquals(List.of("1 apple at 3", "1 apple at 23"), this.world);
    }

    @Test
    void theDropsOfAUnitBeforeOneThatFailsAreNotLost() {
        this.work.add(drops -> drops.add(HERE, new ItemStack(Items.APPLE)));
        this.work.add(drops -> {
            throw new IllegalStateException("a unit that fails, for the test");
        });

        assertThrows(IllegalStateException.class, this.work::runTick);

        assertEquals(List.of("1 apple at 3"), this.world);
    }
}
