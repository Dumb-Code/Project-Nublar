package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.font.GlyphInfo;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Charge;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Gear;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Message;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Winch;
import net.dumbcode.projectnublar.client.vehicle.GaugeLayout.Gauge;
import net.dumbcode.projectnublar.client.vehicle.GaugeLayout.Item;
import net.dumbcode.projectnublar.client.vehicle.GaugeLayout.Swing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Where the sprites and the texts of the driver's gauge stand, by the page {@code vehicle-hud}. */
class GaugeLayoutTest {
    private static final int HEIGHT = 360;
    private static final int WIDE = 640;
    private static final int NARROW = 320;
    private static final int FAULT = 0xFFFF6B6B;

    /** Longer than a needle swings and a letter pops. */
    private static final long LATER = 1000;

    private final Dashboard shown = new Dashboard();
    private final GaugeLayout layout = new GaugeLayout(font());
    private VehicleKind kind = VehicleKind.JEEP;
    private int guiWidth = WIDE;
    private long millis = 10_000;
    private int tick = 500;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    GaugeLayoutTest() {
        shown.topSpeed = 28;
        shown.longestCable = 24;
    }

    /** Lays out a frame in which every movement is over. */
    private List<Item> frame() {
        show(false);
        millis += LATER;
        return show(false);
    }

    private List<Item> show(boolean reducedMotion) {
        layout.fit(kind, guiWidth, HEIGHT);
        layout.show(shown, millis, tick, reducedMotion);
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < layout.size(); i++) {
            items.add(layout.item(i));
        }
        return items;
    }

    private void drive(VehicleKind vehicle) {
        kind = vehicle;
        shown.topSpeed = vehicle == VehicleKind.JEEP ? 28 : 20;
    }

    private static @Nullable Item sprite(List<Item> items, String name) {
        for (Item item : items) {
            if (item.sprite != null && item.sprite.id().getPath().equals("vehicle_hud/" + name)) {
                return item;
            }
        }
        return null;
    }

    private static List<String> lamps(List<Item> items) {
        List<String> names = new ArrayList<>();
        for (Item item : items) {
            if (item.sprite != null && item.sprite.id().getPath().contains("_lamp_")) {
                names.add(item.sprite.id().getPath().replaceFirst(".*_lamp_", ""));
            }
        }
        return names;
    }

    private String messageOf(List<Item> items) {
        return sprite(items, "strip") == null ? "" : items.getLast().text.getString();
    }

    private int gaugeTop() {
        return HEIGHT - 4 - Gauge.of(kind, guiWidth).height;
    }

    // ---- The needles ----

    @Test
    void atEachWholeSpeedTheFrameIsTheOneOfThatSpeed() {
        for (int width : new int[] {WIDE, NARROW}) {
            guiWidth = width;
            String size = width == WIDE ? "" : "_narrow";
            for (VehicleKind vehicle : VehicleKind.values()) {
                drive(vehicle);
                boolean isJeep = vehicle == VehicleKind.JEEP;
                String name = (isJeep ? "jeep" : "truck") + size + "_needle";
                for (int speed = 0; speed <= (isJeep ? 35 : 25); speed++) {
                    shown.speed = speed;
                    assertEquals(4 * speed, sprite(frame(), name).frame, name + " at " + speed);
                }
            }
        }
    }

    @Test
    void theNeedleIsAtItsGoalAfter230Milliseconds() {
        frame();
        shown.speed = 20;
        assertEquals(0, sprite(show(false), "jeep_needle").frame);
        millis += 229;
        show(false);
        millis += 1;
        assertEquals(80, sprite(show(false), "jeep_needle").frame);
    }

    /** With k = 0.025 x 40 = 1 the share of the way that is left is (cos 1 + sin 1) / e. */
    @Test
    void at40MillisecondsTheNeedleHasGoneThePartThatTheFormulaGives() {
        Swing swing = new Swing();
        swing.jump(0.0);
        assertEquals(0.0, swing.to(1.0, 5000), 1.0E-9);
        assertEquals(0.49167, swing.to(1.0, 5040), 1.0E-4);
        assertTrue(swing.to(1.0, 5126) > 1.0, "it swings a little too far");
        assertEquals(1.0, swing.to(1.0, 5230), 1.0E-9);
        assertEquals(1.0, swing.to(0.5, 9000), 1.0E-9, "a new goal: it sets out from here");
    }

    /** In a real drive the engine's note changes a little in every frame. */
    @Test
    void theRevNeedleGoesAlsoWhenTheRevsChangeInEveryFrame() {
        drive(VehicleKind.TRUCK);
        frame();
        for (int i = 0; i < 200; i++) {
            shown.revs = i / 200.0;
            millis += 10;
            show(false);
        }
        assertEquals(28, sprite(show(false), "truck_rev_needle").frame, 3);
    }

    @Test
    void withReducedMotionTheNeedleIsAtItsGoalAtOnceAndNothingPops() {
        frame();
        shown.speed = 20;
        shown.gear = Gear.DRIVE;
        List<Item> items = show(true);
        assertEquals(80, sprite(items, "jeep_needle").frame);
        millis += 80;
        assertNotNull(sprite(show(true), "jeep_ring_9"));
    }

    // ---- The band, the revs and the letter ----

    @Test
    void theBandIsBrightAboveTopSpeedAndAtAFullDriftCharge() {
        shown.speed = 29;
        assertNotNull(sprite(frame(), "jeep_band_bright"));
        shown.speed = 10;
        shown.drift = Charge.FULL;
        assertNotNull(sprite(frame(), "jeep_band_bright"));
        drive(VehicleKind.TRUCK);
        assertNotNull(sprite(frame(), "truck_band_bright"));
    }

    @Test
    void theBandIsNormalAtTopSpeed() {
        shown.speed = 28;
        shown.drift = Charge.SMALL;
        List<Item> items = frame();
        assertNotNull(sprite(items, "jeep_band"));
        assertNull(sprite(items, "jeep_band_bright"));
    }

    @Test
    void halfRevsLightNineOfEighteenTicks() {
        shown.revs = 0.5;
        assertEquals(9, sprite(frame(), "jeep_revs").frame);
        shown.revs = 0.0;
        assertEquals(0, sprite(frame(), "jeep_revs").frame);
        shown.revs = 1.0;
        assertEquals(18, sprite(frame(), "jeep_revs").frame);
    }

    @Test
    void theRingPopsForOneHundredSixtyMillisecondsAfterTheLetterChanges() {
        assertNotNull(sprite(show(false), "jeep_ring_9"), "none when he gets in");
        shown.gear = Gear.DRIVE;
        frame();
        shown.gear = Gear.REVERSE;
        show(false);
        millis += 40;
        assertNotNull(sprite(show(false), "jeep_ring_10"));
        millis += 40;
        Item ring = sprite(show(false), "jeep_ring_11");
        assertEquals(WIDE - 4 - 80, ring.x, "its middle stays at (11, 69)");
        guiWidth = NARROW;
        assertNotNull(sprite(show(false), "jeep_ring_10"), "at most one pixel");
        guiWidth = WIDE;
        millis += 80;
        assertNotNull(sprite(show(false), "jeep_ring_9"));
    }

    // ---- The lamps ----

    @Test
    void aJeepLampIsThereOnlyWhileItIsOn() {
        assertEquals(List.of(), lamps(frame()));
        shown.lights = true;
        assertEquals(List.of("lights"), lamps(frame()));
        shown.handbrake = true;
        shown.drift = Charge.SMALL;
        shown.winch = Winch.HOOKED;
        assertEquals(List.of("lights", "handbrake", "drift_small", "winch_hooked"), lamps(frame()));
        shown.lights = false;
        shown.drift = Charge.NONE;
        assertEquals(List.of("handbrake", "winch_hooked"), lamps(frame()));
    }

    /** The page gives the middles (7, 8), (18, −2), (32, −7) and (47, −7); a lamp has 14 pixels. */
    @Test
    void theLampsOfTheJeepFillThePlacesInOrder() {
        shown.handbrake = true;
        shown.winch = Winch.HOOKED;
        assertLamp("handbrake", 7, 8);
        assertLamp("winch_hooked", 18, -2);
        shown.lights = true;
        shown.drift = Charge.FULL;
        assertLamp("lights", 7, 8);
        assertLamp("handbrake", 18, -2);
        assertLamp("drift_full", 32, -7);
        assertLamp("winch_hooked", 47, -7);
    }

    private void assertLamp(String name, int x, int y) {
        Item lamp = sprite(frame(), "jeep_lamp_" + name);
        assertEquals(WIDE - 84 + x - 7, lamp.x, name);
        assertEquals(gaugeTop() + y - 7, lamp.y, name);
    }

    @Test
    void driftAndWinchHaveTwoLevelsWithAnotherShape() {
        shown.drift = Charge.SMALL;
        shown.winch = Winch.HOOKED;
        assertEquals(List.of("drift_small", "winch_hooked"), lamps(frame()));
        shown.drift = Charge.FULL;
        shown.winch = Winch.PULLS;
        assertEquals(List.of("drift_full", "winch_pulls"), lamps(frame()));
    }

    /** The unlit lamps are a part of the face, so only a lit one is a sprite of its own. */
    @Test
    void theTruckAlwaysHasThreeFramedLampsAndNoWinchLamp() {
        drive(VehicleKind.TRUCK);
        List<Item> items = frame();
        assertNotNull(sprite(items, "truck_face"));
        assertEquals(List.of(), lamps(items));

        shown.lights = true;
        shown.handbrake = true;
        shown.drift = Charge.SMALL;
        shown.winch = Winch.PULLS;
        items = frame();
        assertEquals(List.of("lights", "handbrake", "drift_small"), lamps(items));
        List<String> names = List.of("lights", "handbrake", "drift_small");
        for (int i = 0; i < names.size(); i++) {
            Item lamp = sprite(items, "truck_lamp_" + names.get(i));
            assertEquals(WIDE - 89 + 74, lamp.x);
            assertEquals(gaugeTop() + 11 * i, lamp.y);
        }
        shown.drift = Charge.FULL;
        assertEquals(List.of("lights", "handbrake", "drift_full"), lamps(frame()));
    }

    @Test
    void withTheLightsOnTheNightFaceIsDrawnAndNotTheDayFace() {
        for (int width : new int[] {WIDE, NARROW}) {
            guiWidth = width;
            for (VehicleKind vehicle : VehicleKind.values()) {
                drive(vehicle);
                String face =
                        (vehicle == VehicleKind.JEEP ? "jeep" : "truck")
                                + (width == WIDE ? "_face" : "_narrow_face");
                shown.lights = false;
                assertNotNull(sprite(frame(), face));
                assertNull(sprite(frame(), face + "_lit"));
                shown.lights = true;
                assertNull(sprite(frame(), face));
                assertNotNull(sprite(frame(), face + "_lit"));
            }
        }
    }

    // ---- The message ----

    @Test
    void theStripShowsTheMessageOfTheHighestRank() {
        assertEquals("", messageOf(frame()));
        Dashboard.Car car = new Dashboard.Car();
        car.topSpeed = 28.0;
        car.winch = Winch.HOOKED;
        car.cable = 6.5;
        car.longestCable = 24.0;
        Dashboard.of(car, shown);
        frame();
        car.song = Component.literal("Precipice");
        Dashboard.of(car, shown);
        List<Item> items = frame();
        assertEquals("gui.projectnublar.vehicle.cable", messageOf(items));
        assertEquals(0xFFFFFFFF, items.getLast().colour);
        assertNull(sprite(items, "warning"));

        car.stalled = true;
        Dashboard.of(car, shown);
        items = frame();
        assertEquals("gui.projectnublar.vehicle.stalled", messageOf(items));
        assertEquals(FAULT, items.getLast().colour);
        Item strip = sprite(items, "strip");
        assertEquals(strip.x + 4, sprite(items, "warning").x);
        assertEquals(strip.y + 3, sprite(items, "warning").y);
        assertEquals(items.getLast().width + 8 + 12, strip.width);

        guiWidth = NARROW;
        assertEquals("gui.projectnublar.vehicle.stalled_short", messageOf(frame()));
        car.stalled = false;
        Dashboard.of(car, shown);
        assertEquals("gui.projectnublar.vehicle.cable_short", messageOf(frame()));
    }

    /** With no or one lamp 17 over the gauge, with two 9 more and with three or four 14 more. */
    @Test
    void theStripStandsSeventeenOverTheGaugeAndHigherWithTwoAndThreeLamps() {
        shown.message = Message.STALL;
        assertStripOver(17);
        shown.lights = true;
        assertStripOver(17);
        shown.handbrake = true;
        assertStripOver(26);
        shown.drift = Charge.SMALL;
        assertStripOver(31);
        shown.winch = Winch.HOOKED;
        assertStripOver(31);
        drive(VehicleKind.TRUCK);
        assertStripOver(17);
    }

    private void assertStripOver(int pixels) {
        List<Item> items = frame();
        Item strip = sprite(items, "strip");
        assertEquals(gaugeTop() - pixels, strip.y);
        assertEquals(13, strip.height);
        assertEquals(WIDE - 4, strip.x + strip.width, "its right edge is that of the gauge");
        assertEquals(WIDE - 8, items.getLast().x + items.getLast().width);
        assertEquals(strip.y + 3, items.getLast().y);
    }

    @Test
    void theSongShowsForEightyTicks() {
        frame();
        startSong("Precipice");
        assertEquals("Precipice", messageOf(show(false)));
        tick += 79;
        assertEquals("Precipice", messageOf(show(false)));
        tick += 1;
        assertEquals("", messageOf(show(false)));
    }

    private void startSong(String name) {
        shown.song = Component.literal(name);
        shown.message = Message.SONG;
    }

    @Test
    void aLongTitleIsCutAt110PixelsAnd54InTheNarrowWindow() {
        frame();
        startSong("Precipice - Aaron Cherof");
        assertCut("Precipice - Aaron C...", 110);
        guiWidth = NARROW;
        assertCut("Precipice...", 54);
        startSong("Cat");
        assertEquals("Cat", messageOf(show(false)));
    }

    private void assertCut(String title, int most) {
        List<Item> items = show(false);
        assertEquals(title, messageOf(items));
        assertTrue(items.getLast().width <= most, "it is " + items.getLast().width + " wide");
    }

    @Test
    void theTruckNeverShowsAWinchMessage() {
        shown.winch = Winch.HOOKED;
        shown.message = Message.WINCH;
        assertNotNull(sprite(frame(), "strip"));
        drive(VehicleKind.TRUCK);
        assertNull(sprite(frame(), "strip"));
    }

    // ---- The place in the window ----

    @Test
    void theJeepGaugeIsNarrowBelow407AndTheTruckGaugeBelow417() {
        assertEquals(Gauge.JEEP_NARROW, Gauge.of(VehicleKind.JEEP, 406));
        assertEquals(Gauge.JEEP, Gauge.of(VehicleKind.JEEP, 407));
        assertEquals(Gauge.TRUCK_NARROW, Gauge.of(VehicleKind.TRUCK, 416));
        assertEquals(Gauge.TRUCK, Gauge.of(VehicleKind.TRUCK, 417));
    }

    @Test
    void theNarrowGaugeEndsTwentyEightOverTheBottomAndTheWideOneFour() {
        assertBox("jeep_face", 80, 80, 4);
        drive(VehicleKind.TRUCK);
        assertBox("truck_face", 85, 72, 4);
        guiWidth = NARROW;
        assertBox("truck_narrow_face", 60, 60, 28);
        drive(VehicleKind.JEEP);
        assertBox("jeep_narrow_face", 60, 60, 28);
    }

    private void assertBox(String name, int width, int height, int overTheBottom) {
        Item face = sprite(frame(), name);
        assertEquals(width, face.width);
        assertEquals(height, face.height);
        assertEquals(guiWidth - 4, face.x + face.width);
        assertEquals(HEIGHT - overTheBottom, face.y + face.height);
    }

    /** The windows 1280 x 720 and 2560 x 1440: only the smaller one at scale 4 is narrow. */
    @Test
    void atGuiScaleOneToFourTheGaugeIsFourFromTheRightEdge() {
        for (VehicleKind vehicle : VehicleKind.values()) {
            drive(vehicle);
            for (int width : new int[] {1280, 640, 427, 320, 2560, 1280, 854, 640}) {
                guiWidth = width;
                Item face = frame().getFirst();
                assertEquals(width - 4, face.x + face.width);
                assertEquals(width == 320, Gauge.of(vehicle, width).isNarrow());
            }
        }
    }

    /** From the middle and the lower edge of the window: left, top, width and height. */
    private static final int[][] VANILLA = {
        {-92, 23, 184, 23}, // the hotbar with the frame of its chosen slot
        {-120, 23, 29, 23}, // the slot for the other hand, on either side
        {91, 23, 29, 23},
        {-113, 20, 18, 18}, // the attack indicator, on either side
        {97, 20, 18, 18},
        {-91, 49, 182, 20}, // hearts, armour, food and air
        {-91, 29, 182, 5}, // the experience bar
    };

    @Test
    void theGaugeCrossesNoPartOfVanillasHudAtAnyWidthForEitherHand() {
        everythingOn();
        for (VehicleKind vehicle : VehicleKind.values()) {
            drive(vehicle);
            for (guiWidth = 320; guiWidth <= 1300; guiWidth++) {
                for (Item item : frame()) {
                    for (int[] box : VANILLA) {
                        assertFalse(
                                crosses(
                                        item,
                                        guiWidth / 2 + box[0],
                                        HEIGHT - box[1],
                                        box[2],
                                        box[3]),
                                vehicle + " at " + guiWidth + " meets the box at " + box[0]);
                    }
                }
            }
        }
    }

    @Test
    void theKeyListNeverCrossesTheGaugeOrTheStrip() {
        everythingOn();
        int usual = 96;
        int lines = 9;
        for (VehicleKind vehicle : VehicleKind.values()) {
            drive(vehicle);
            for (guiWidth = 320; guiWidth <= 1300; guiWidth++) {
                int left = KeyList.left(vehicle, guiWidth, usual);
                int top = KeyList.top(lines, HEIGHT);
                for (Item item : frame()) {
                    assertFalse(
                            crosses(item, left, top, usual, lines * KeyList.LINE_STEP),
                            vehicle + " at " + guiWidth);
                }
            }
        }
    }

    /** The song is as wide as the strip lets one be. */
    private void everythingOn() {
        frame();
        shown.lights = true;
        shown.handbrake = true;
        shown.drift = Charge.FULL;
        shown.winch = Winch.PULLS;
        startSong("Precipice - Aaron Cherof");
    }

    private static boolean crosses(Item item, int x, int y, int width, int height) {
        return item.x < x + width
                && x < item.x + item.width
                && item.y < y + height
                && y < item.y + item.height;
    }

    // ---- The cost ----

    @Test
    void aFrameOfTheGaugeIsAtMostTwentyDrawItems() {
        everythingOn();
        shown.message = Message.STALL;
        assertEquals(19, frame().size());
        shown.gear = Gear.REVERSE;
        show(false);
        millis += 80;
        drive(VehicleKind.TRUCK);
        assertTrue(show(false).size() <= GaugeLayout.MOST_ITEMS);
    }

    @Test
    void aFrameWithNoChangeMakesNoNewText() {
        everythingOn();
        shown.message = Message.WINCH;
        shown.cable = 7;
        List<Component> before = frame().stream().map(item -> item.text).toList();
        List<Component> after = show(false).stream().map(item -> item.text).toList();
        assertEquals(before.size(), after.size());
        for (int i = 0; i < before.size(); i++) {
            assertSame(before.get(i), after.get(i));
        }
    }

    // ---- The font ----

    /** Returns a font with the widths of the game's own letters. It draws nothing. */
    static Font font() {
        return new Font(
                new Font.Provider() {
                    @Override
                    public GlyphSource glyphs(FontDescription font) {
                        return new Widths();
                    }

                    @Override
                    public EffectGlyph effect() {
                        throw new AssertionError("nothing is drawn");
                    }
                });
    }

    private static final class Widths implements GlyphSource {
        @Override
        public BakedGlyph getGlyph(int sign) {
            return new Letter(advance((char) sign));
        }

        @Override
        public BakedGlyph getRandomGlyph(RandomSource random, int width) {
            throw new AssertionError("no such text");
        }

        private static int advance(char sign) {
            return switch (sign) {
                case 'i', '!', '.', ',', ':', ';', '\'', '|' -> 2;
                case 'l', '`' -> 3;
                case 't', 'I', ' ', '[', ']', '"' -> 4;
                case 'f', 'k', '(', ')', '{', '}', '<', '>', '*' -> 5;
                default -> 6;
            };
        }
    }

    private record Letter(int advance) implements BakedGlyph {
        @Override
        public GlyphInfo info() {
            return GlyphInfo.simple(advance);
        }

        @Override
        public TextRenderable.@Nullable Styled createGlyph(
                float x,
                float y,
                int color,
                int shadowColor,
                Style style,
                float boldOffset,
                float shadowOffset) {
            return null;
        }
    }
}
