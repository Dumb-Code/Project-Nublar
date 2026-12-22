package net.dumbcode.projectnublar.client.screen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.client.screen.LargeGeneratorScreen.Readout;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.menutypes.LargeGeneratorMenu;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

/** The approved screen's seven states and its places, in GUI pixels from the frame's corner. */
class LargeGeneratorScreenRulesTest {
    private final int[] values = new int[13];
    private final Readout readout = new Readout(index -> values[index]);

    @Test
    void eachStateOfTheTableHasItsChipAndWord() {
        // The last burn flag can survive a switch click or trip until the next tick.
        values[GeneratorMenu.BURNING] = 1;
        assertState("chip_off", "gui.projectnublar.generator.off", false);
        values[LargeGeneratorMenu.STARTING] = 1;
        assertState("chip_off", "gui.projectnublar.large_generator.starting", false);

        values[LargeGeneratorMenu.STARTING] = 0;
        values[GeneratorMenu.SWITCHED_ON] = 1;
        values[GeneratorMenu.BURNING] = 0;
        assertState("chip_off", "gui.projectnublar.large_generator.no_fuel", false);
        values[LargeGeneratorMenu.OVERLOADED] = 1;
        assertState("chip_off", "gui.projectnublar.large_generator.no_fuel", false);

        values[LargeGeneratorMenu.OVERLOADED] = 0;
        values[GeneratorMenu.BURNING] = 1;
        assertState("chip_burning", "gui.projectnublar.machine.idle", true);
        values[GeneratorMenu.LOAD_DEMAND] = 640;
        assertState("chip_burning", "gui.projectnublar.large_generator.working", true);
        Component working = readout.word();
        values[GeneratorMenu.LOAD_DEMAND] = 700;
        assertState("chip_burning", "gui.projectnublar.large_generator.working", true);
        assertSame(working, readout.word());

        values[LargeGeneratorMenu.OVERLOADED] = 1;
        values[GeneratorMenu.LOAD_DEMAND] = 1000;
        assertState("chip_overload", "gui.projectnublar.generator.overload", true);
        values[LargeGeneratorMenu.OVERLOADED] = 0;
        values[GeneratorMenu.TRIPPED] = 1;
        assertState("chip_overload", "gui.projectnublar.large_generator.tripped", false);
    }

    private void assertState(String chip, String word, boolean redTick) {
        readout.update(0);
        assertEquals("projectnublar:generator/" + chip, readout.chipSprite().toString());
        assertEquals(word, translation(readout.word()).getKey());
        assertEquals(redTick, readout.isBurning(), word);
    }

    @Test
    void theFuelLineIsCachedForOneWholeSecondInEveryTimeFormat() {
        assertFuel(71_980, "59:59");
        Component lastMinute = readout.fuel();
        assertFuel(71_999, "59:59");
        assertSame(lastMinute, readout.fuel());
        assertFuel(72_000, "1.0 h");
        Component firstHour = readout.fuel();
        assertFuel(72_019, "1.0 h");
        assertSame(firstHour, readout.fuel());
        assertFuel(72_020, "1.0 h");
        assertFuel(719_999, "9.9 h");
        assertFuel(720_000, "10 h");
        Component tenHours = readout.fuel();
        assertFuel(720_019, "10 h");
        assertSame(tenHours, readout.fuel());
        assertFuel(720_020, "10 h");
        assertFuel(7_200_000, "100 h");
    }

    private void assertFuel(long ticks, String expected) {
        readout.update(ticks);
        var fuel = translation(readout.fuel());
        assertEquals("gui.projectnublar.generator.fuel", fuel.getKey());
        assertArrayEquals(new String[] {expected}, fuel.getArgs());
    }

    @Test
    void theLabelIsStoredWhileTrippedOrHeldAndDrainingOnlyWhileOffWithEnergy() {
        String stored = "gui.projectnublar.generator.stored";
        String draining = "gui.projectnublar.generator.draining";
        assertLabel(stored);
        values[GeneratorMenu.STORED_ENERGY] = 1;
        assertLabel(draining);
        values[LargeGeneratorMenu.HELD] = 1;
        assertLabel(stored);
        values[LargeGeneratorMenu.STARTING] = 1;
        assertLabel(stored);
        values[LargeGeneratorMenu.HELD] = 0;
        assertLabel(draining);
        values[GeneratorMenu.STORED_ENERGY] = 0;
        assertLabel(stored);
        values[GeneratorMenu.STORED_ENERGY] = 800;
        values[LargeGeneratorMenu.STARTING] = 0;
        values[GeneratorMenu.SWITCHED_ON] = 1;
        assertLabel(stored);
        values[GeneratorMenu.TRIPPED] = 1;
        assertLabel(stored);
    }

    private void assertLabel(String key) {
        readout.update(0);
        assertEquals(key, translation(readout.label()).getKey());
    }

    @Test
    void theReadoutHasTheNormalTextShadowAndTheInventoryDoesNot() {
        assertTrue(LargeGeneratorScreen.hasShadow(LargeGeneratorScreen.LABEL));
        assertTrue(LargeGeneratorScreen.hasShadow(LargeGeneratorScreen.ENERGY));
        assertTrue(LargeGeneratorScreen.hasShadow(LargeGeneratorScreen.LOAD));
        assertFalse(LargeGeneratorScreen.hasShadow(LargeGeneratorScreen.INVENTORY_LABEL));
    }

    @Test
    void everyInnerPlaceOfTheTableIsInsideTheFrame() {
        assertEquals(new ScreenRectangle(0, 0, 176, 182), LargeGeneratorScreen.FRAME);
        assertPlace(LargeGeneratorScreen.TITLE, 6, 6, 98, 9);
        assertPlace(LargeGeneratorScreen.CHIP, 110, 3, 60, 20);
        assertPlace(LargeGeneratorScreen.STATE_LINE, 115, 4, 54, 9);
        assertPlace(LargeGeneratorScreen.FUEL_LINE, 115, 14, 54, 9);
        assertPlace(LargeGeneratorScreen.PARTS.bolt, 8, 63, 16, 16);
        assertPlace(LargeGeneratorScreen.SWITCH, 28, 64, 28, 14);
        assertPlace(LargeGeneratorScreen.LABEL, 62, 32, 108, 9);
        assertPlace(LargeGeneratorScreen.ENERGY, 62, 44, 108, 9);
        assertPlace(LargeGeneratorScreen.LOAD, 62, 66, 108, 9);
        assertPlace(LargeGeneratorScreen.PARTS.scale, 62, 76, 101, 4);
        assertPlace(LargeGeneratorScreen.PARTS.fill, 62, 78, 100, 1);
        assertPlace(LargeGeneratorScreen.PARTS.marker, 61, 75, 3, 5);
        assertPlace(LargeGeneratorScreen.INVENTORY_LABEL, 8, 88, 160, 9);
    }

    @Test
    void theSharedMetersKeepTheBasicAndCreativePositions() {
        assertEquals(new ScreenRectangle(29, 22, 16, 16), GeneratorScreen.PARTS.bolt);
        assertEquals(new ScreenRectangle(62, 60, 101, 4), GeneratorScreen.PARTS.scale);
        assertEquals(new ScreenRectangle(62, 62, 100, 1), GeneratorScreen.PARTS.fill);
        assertEquals(new ScreenRectangle(61, 59, 3, 5), GeneratorScreen.PARTS.marker);
    }

    private static void assertPlace(ScreenRectangle place, int x, int y, int width, int height) {
        assertEquals(new ScreenRectangle(x, y, width, height), place);
        assertTrue(LargeGeneratorScreen.FRAME.encompasses(place));
    }

    @Test
    void theEnergyBarStandsLeftOfTheFrameAtItsFullHeight() {
        assertEquals(new ScreenRectangle(-8, 0, 8, 182), LargeGeneratorScreen.ENERGY_BAR);
        assertEquals(0, LargeGeneratorScreen.ENERGY_BAR.right());
        assertEquals(182, LargeGeneratorScreen.ENERGY_BAR.bottom());
    }

    @Test
    void theReadoutRoomIs108FromX62() {
        for (ScreenRectangle line :
                new ScreenRectangle[] {
                    LargeGeneratorScreen.LABEL,
                    LargeGeneratorScreen.ENERGY,
                    LargeGeneratorScreen.LOAD
                }) {
            assertEquals(62, line.left());
            assertEquals(108, line.width());
            assertEquals(170, line.right());
        }

        values[GeneratorMenu.STORED_ENERGY] = 64_000;
        values[GeneratorMenu.CAPACITY] = 80_000;
        values[GeneratorMenu.LOAD_DEMAND] = 1200;
        values[GeneratorMenu.LOAD_SUPPLY] = 1600;
        readout.update(20);
        var energy = translation(readout.energy());
        assertEquals("gui.projectnublar.generator.energy_readout", energy.getKey());
        assertArrayEquals(new String[] {"64,000", "80,000"}, energy.getArgs());
        var load = translation(readout.load());
        assertEquals("gui.projectnublar.large_generator.load_readout", load.getKey());
        assertArrayEquals(new String[] {"1,200", "1,600"}, load.getArgs());
        var tooltip = translation(readout.loadTooltip());
        assertEquals("gui.projectnublar.generator.load", tooltip.getKey());
        assertArrayEquals(new String[] {"1,200", "1,600"}, tooltip.getArgs());

        readout.update(19);
        assertSame(energy, readout.energy().getContents());
        assertSame(load, readout.load().getContents());
        assertSame(tooltip, readout.loadTooltip().getContents());
    }

    private static TranslatableContents translation(Component text) {
        return assertInstanceOf(TranslatableContents.class, text.getContents());
    }
}
