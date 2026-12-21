package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

/** The two independent colours of a machine, in a sync and in a save. */
class MachineDyeTest {
    @Test
    void withChangesOneZoneAndKeepsTheOther() {
        MachineDye red = MachineDye.NONE.with(MachineDye.Zone.BODY, DyeColor.RED);
        MachineDye both = red.with(MachineDye.Zone.GLASS, DyeColor.BLUE);

        assertEquals(DyeColor.RED, both.colour(MachineDye.Zone.BODY));
        assertEquals(DyeColor.BLUE, both.colour(MachineDye.Zone.GLASS));
        assertNull(red.glass());
        assertEquals(red, both.with(MachineDye.Zone.GLASS, null));
        MachineDye glass = both.with(MachineDye.Zone.BODY, null);
        assertEquals(new MachineDye(null, DyeColor.BLUE), glass);
        assertFalse(glass.isNone());
        assertFalse(red.isNone());
        assertTrue(glass.with(MachineDye.Zone.GLASS, null).isNone());
    }

    @Test
    void withTheSameColourReturnsTheSameObject() {
        MachineDye red = new MachineDye(DyeColor.RED, null);
        assertSame(red, red.with(MachineDye.Zone.BODY, DyeColor.RED));
        assertSame(red, red.with(MachineDye.Zone.GLASS, null));
    }

    @Test
    void twoValuesWithTheSameColoursAreEqual() {
        MachineDye first = new MachineDye(DyeColor.RED, DyeColor.CYAN);
        MachineDye second = new MachineDye(DyeColor.RED, DyeColor.CYAN);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void theCodecKeepsBothColoursAndWritesNothingForNone() {
        MachineDye both = new MachineDye(DyeColor.RED, DyeColor.LIGHT_BLUE);
        CompoundTag tag = encode(both);
        assertEquals("red", tag.getStringOr("body", ""));
        assertEquals("light_blue", tag.getStringOr("glass", ""));
        assertEquals(both, MachineDye.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());

        MachineDye glass = new MachineDye(null, DyeColor.CYAN);
        assertFalse(encode(glass).contains("body"));
        assertEquals(glass, MachineDye.CODEC.parse(NbtOps.INSTANCE, encode(glass)).getOrThrow());
        CompoundTag empty = encode(MachineDye.NONE);
        assertTrue(empty.isEmpty());
        assertEquals(MachineDye.NONE, MachineDye.CODEC.parse(NbtOps.INSTANCE, empty).getOrThrow());
    }

    private static CompoundTag encode(MachineDye dye) {
        return (CompoundTag) MachineDye.CODEC.encodeStart(NbtOps.INSTANCE, dye).getOrThrow();
    }

    @Test
    void loadReadsBothKeysAndABadNameIsNoColour() {
        CompoundTag added = new CompoundTag();
        assertEquals(MachineDye.NONE, MachineDye.load(added));
        added.putString("dye_color", "blue");
        added.putString("glass_dye_color", "red");
        assertEquals(new MachineDye(DyeColor.BLUE, DyeColor.RED), MachineDye.load(added));

        added.putString("dye_color", "unknown");
        assertEquals(new MachineDye(null, DyeColor.RED), MachineDye.load(added));
        added.putString("glass_dye_color", "unknown");
        assertEquals(MachineDye.NONE, MachineDye.load(added));
    }

    @Test
    void saveRemovesTheKeyOfAZoneWithNoColourAndKeepsOtherKeys() {
        CompoundTag added = new CompoundTag();
        added.putInt("other", 42);
        MachineDye both = new MachineDye(DyeColor.RED, DyeColor.BLUE);
        both.save(added);
        assertEquals("red", added.getStringOr("dye_color", ""));
        assertEquals("blue", added.getStringOr("glass_dye_color", ""));

        both.with(MachineDye.Zone.BODY, null).save(added);
        assertFalse(added.contains("dye_color"));
        assertEquals("blue", added.getStringOr("glass_dye_color", ""));
        MachineDye.NONE.save(added);
        assertFalse(added.contains("glass_dye_color"));
        assertEquals(42, added.getIntOr("other", 0));
    }
}
