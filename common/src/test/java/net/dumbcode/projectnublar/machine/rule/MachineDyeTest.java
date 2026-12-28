package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

/** The colours of the parts and of the glass of a machine, in a sync and in a save. */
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

    private static final int ARM_BASE = 3;

    private static MachineDye redArmBaseOnBlue() {
        return new MachineDye(DyeColor.BLUE, DyeColor.CYAN).withBody(ARM_BASE, DyeColor.RED);
    }

    @Test
    void aPartKeepsItsOwnColourUntilADyeClickPaintsThemAll() {
        MachineDye two = redArmBaseOnBlue();
        assertEquals(DyeColor.RED, two.body(ARM_BASE));
        for (int part : List.of(0, 1, 2, 4)) {
            assertEquals(DyeColor.BLUE, two.body(part), "part " + part);
        }
        assertEquals(DyeColor.BLUE, two.body());
        assertEquals(DyeColor.CYAN, two.glass());
        assertSame(two, two.withBody(ARM_BASE, DyeColor.RED));

        // A click with the colour of the base is still a change: it paints the red part.
        MachineDye blue = two.with(MachineDye.Zone.BODY, DyeColor.BLUE);
        assertEquals(new MachineDye(DyeColor.BLUE, DyeColor.CYAN), blue);
        assertFalse(two.equals(blue));
        assertEquals(new MachineDye(null, DyeColor.CYAN), two.withBodyOfAll(null));
    }

    @Test
    void aGlassColourKeepsThePartsAndAPartThatMatchesAgainLeavesNoList() {
        MachineDye red = redArmBaseOnBlue().with(MachineDye.Zone.GLASS, null);
        assertEquals(DyeColor.RED, red.body(ARM_BASE));
        assertNull(red.glass());
        assertEquals(new MachineDye(DyeColor.BLUE, null), red.withBody(ARM_BASE, DyeColor.BLUE));
    }

    @Test
    void theBaseCanHaveAColourOfItsOwn() {
        MachineDye base = MachineDye.NONE.withBody(0, DyeColor.RED);
        assertEquals(DyeColor.RED, base.body());
        assertNull(base.body(1));
        MachineDye lid = MachineDye.NONE.withBody(2, DyeColor.RED);
        assertNull(lid.body());
        assertEquals(DyeColor.RED, lid.body(2));
        assertFalse(lid.isNone());
        assertTrue(lid.withBody(2, null).isNone());
    }

    @Test
    void noMachineHasAPartOutsideTheList() {
        assertThrows(IndexOutOfBoundsException.class, () -> MachineDye.NONE.body(-1));
        int tooMany = MachineDefinition.MAX_PARTS;
        assertThrows(IndexOutOfBoundsException.class, () -> MachineDye.NONE.body(tooMany));
        assertNull(MachineDye.NONE.body(tooMany - 1));
        var parts = Arrays.asList(DyeColor.RED, null);
        assertThrows(IllegalArgumentException.class, () -> new MachineDye(null, null, parts));
    }

    @Test
    void oneColourSavesAsToday() {
        CompoundTag today = new CompoundTag();
        today.putString("dye_color", "red");
        today.putString("glass_dye_color", "blue");
        CompoundTag clicked = new CompoundTag();
        new MachineDye(DyeColor.RED, DyeColor.BLUE).save(clicked);
        assertEquals(today, clicked);

        // The same machine, built from red parts and a plain nest.
        CompoundTag built = new CompoundTag();
        redArmBaseOnBlue().save(built);
        MachineDye.NONE
                .withBodyOfAll(DyeColor.RED)
                .withBody(2, DyeColor.RED)
                .with(MachineDye.Zone.GLASS, DyeColor.BLUE)
                .withBody(ARM_BASE, DyeColor.RED)
                .save(built);
        assertEquals(today, built);
    }

    @Test
    void twoColoursSaveThePartList() {
        CompoundTag saved = new CompoundTag();
        redArmBaseOnBlue().withBody(1, null).save(saved);
        assertEquals("blue", saved.getStringOr("dye_color", ""));
        assertEquals("cyan", saved.getStringOr("glass_dye_color", ""));
        ListTag parts = saved.getListOrEmpty("part_dye_colors");
        assertEquals(4, parts.size());
        for (int part = 0; part < parts.size(); part++) {
            String name = List.of("blue", "", "blue", "red").get(part);
            assertEquals(name, parts.getStringOr(part, "?"), "part " + part);
        }
        assertEquals(redArmBaseOnBlue().withBody(1, null), MachineDye.load(saved));

        MachineDye plainBase = MachineDye.NONE.withBody(ARM_BASE, DyeColor.RED);
        CompoundTag second = new CompoundTag();
        plainBase.save(second);
        assertFalse(second.contains("dye_color"));
        assertEquals(plainBase, MachineDye.load(second));
    }

    @Test
    void aSaveOfTodayPaintsEveryPaintedPart() {
        CompoundTag today = new CompoundTag();
        today.putString("dye_color", "red");
        MachineDye loaded = MachineDye.load(today);
        for (int part = 0; part < MachineDefinition.MAX_PARTS; part++) {
            assertEquals(DyeColor.RED, loaded.body(part), "part " + part);
        }
        assertNull(loaded.glass());
    }

    @Test
    void theCodecSendsThePartsOnlyWhereTheyDiffer() {
        MachineDye two = redArmBaseOnBlue();
        assertEquals(two, MachineDye.CODEC.parse(NbtOps.INSTANCE, encode(two)).getOrThrow());
        MachineDye plainBase = MachineDye.NONE.withBody(ARM_BASE, DyeColor.RED);
        assertEquals(
                plainBase, MachineDye.CODEC.parse(NbtOps.INSTANCE, encode(plainBase)).getOrThrow());
        assertFalse(encode(new MachineDye(DyeColor.RED, null)).contains("parts"));
    }
}
