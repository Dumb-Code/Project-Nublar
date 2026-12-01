package net.dumbcode.projectnublar.item.pouch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PouchContentsTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        // A server binds item defaults during data loading, after the vanilla bootstrap.
        for (var components : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                .build(VanillaRegistries.createLookup())) {
            components.apply();
        }
    }

    @Test
    void equalStacksMerge() {
        var slots = emptySlots();
        slots.set(1, bones(30));
        var input = bones(40);
        assertEquals(40, PouchContents.insert(slots, input));
        assertTrue(input.isEmpty());
        assertEquals(64, slots.get(1).getCount());
        assertEquals(6, slots.getFirst().getCount());
    }

    @Test
    void differentComponentsDoNotMerge() {
        var slots = emptySlots();
        slots.set(0, bones(30));
        var named = bones(4);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named bone"));
        assertEquals(4, PouchContents.insert(slots, named));
        assertEquals(30, slots.getFirst().getCount());
        assertEquals(Component.literal("Named bone"), slots.get(1).get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void aFullPouchTakesNothing() {
        var slots = fullSlots();
        var input = bones(5);
        assertEquals(0, PouchContents.insert(slots, input));
        assertEquals(5, input.getCount());
    }

    @Test
    void partOfAStackFits() {
        var slots = fullSlots();
        slots.set(26, bones(62));
        var input = bones(5);
        assertEquals(2, PouchContents.insert(slots, input));
        assertEquals(3, input.getCount());
        assertEquals(64, slots.getLast().getCount());
    }

    @Test
    void takeLastGivesTheLastFilledSlot() {
        var slots = emptySlots();
        slots.set(0, bones(10));
        slots.set(1, bones(3));
        slots.set(5, bones(5));
        assertTrue(ItemStack.matches(bones(5), PouchContents.takeLast(slots)));
        assertTrue(slots.get(5).isEmpty());
        assertTrue(ItemStack.matches(bones(10), slots.get(0)));
        assertTrue(ItemStack.matches(bones(3), slots.get(1)));
        assertEquals(27, slots.size());
    }

    @Test
    void takeLastOnAnEmptyPouchGivesNothing() {
        var slots = emptySlots();
        assertTrue(PouchContents.takeLast(slots).isEmpty());
        assertEquals(27, slots.size());
        assertTrue(slots.stream().allMatch(ItemStack::isEmpty));
    }

    private static List<ItemStack> emptySlots() {
        return new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
    }

    private static List<ItemStack> fullSlots() {
        var slots = emptySlots();
        slots.replaceAll(slot -> bones(64));
        return slots;
    }

    private static ItemStack bones(int count) {
        return new ItemStack(Items.BONE, count);
    }
}
