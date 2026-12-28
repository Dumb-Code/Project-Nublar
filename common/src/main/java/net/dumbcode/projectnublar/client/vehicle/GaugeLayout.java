package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Charge;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Gear;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Message;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Winch;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Which sprites and texts make the gauge of the driver in one frame, and where they stand. The
 * places, sizes and colours are those of the approved page {@code vehicle-hud} of F1.15; {@code
 * tools/gui-sprites/make_vehicle_hud_sprites.py} makes the sprites from the drawing code of that
 * page and prints their sizes.
 *
 * <p>One object belongs to one ride: it remembers where the needles were, so that they swing to a
 * new value. It fills the same items in each frame. All numbers are GUI pixels. Client render
 * thread only.
 */
final class GaugeLayout {
    /** The most sprites and texts of one frame. */
    static final int MOST_ITEMS = 20;

    /** The free pixels at the right of the gauge, and below the wide one. */
    private static final int INSET = 4;

    /** The narrow gauge ends this far above the lower edge: over the hotbar. */
    private static final int NARROW_INSET = 28;

    /** The hotbar with all that vanilla draws beside it ends this far from the middle. */
    private static final int HALF_HOTBAR = 120;

    /** A needle has this many places for each block per second. */
    private static final int FRAMES_PER_BLOCK = 4;

    private static final int WHITE = 0xFFFFFFFF;
    private static final int JEEP_NIGHT = 0xFFFFCC79;
    private static final int TRUCK_NIGHT = 0xFFC3FFCE;
    private static final int LEADING_ZERO = 0xFFC1C9D1;
    private static final int FAULT = 0xFFFF6B6B;

    /** A needle is at its goal after this time. */
    private static final long SWING_MILLIS = 230;

    private static final double SWING_PER_MILLI = 0.025;
    private static final long POP_MILLIS = 160;
    private static final double POP_PIXELS = 2.0;

    /** For so long the name of a song shows after its start. */
    private static final int SONG_TICKS = 80;

    private static final int SONG_WIDTH = 110;
    private static final int NARROW_SONG_WIDTH = 54;
    private static final String CUT = "...";

    private static final int STRIP_HEIGHT = 13;
    private static final int STRIP_OVER_GAUGE = 17;
    private static final int STRIP_PADDING = 4;
    private static final int STRIP_TEXT_DOWN = 3;

    /** The room that the warning sign takes in the strip. */
    private static final int WARNING_ROOM = 12;

    private static final Sprite REVS = new Sprite("jeep_revs", 48, 285, 48, 15, 19);
    private static final Sprite REV_NEEDLE = new Sprite("truck_rev_needle", 96, 80, 16, 16, 29);
    private static final Sprite STRIP = Sprite.whole("strip", 1, STRIP_HEIGHT);
    private static final Sprite WARNING = Sprite.whole("warning", 9, 7);

    /** The ring round the letter at its usual size, and one and two pixels larger. */
    private static final List<Sprite> RINGS = rings("");

    private static final List<Sprite> NIGHT_RINGS = rings("_lit");
    private static final int RING_RADIUS = 9;

    private static final Sprite WINDOW_POP = Sprite.whole("truck_gear_pop", 12, 11);
    private static final Sprite NIGHT_WINDOW_POP = Sprite.whole("truck_gear_pop_lit", 12, 11);

    private static final Sprite JEEP_LIGHTS = jeepLamp("lights");
    private static final Sprite JEEP_HANDBRAKE = jeepLamp("handbrake");
    private static final Sprite JEEP_DRIFT_SMALL = jeepLamp("drift_small");
    private static final Sprite JEEP_DRIFT_FULL = jeepLamp("drift_full");
    private static final Sprite JEEP_WINCH_HOOKED = jeepLamp("winch_hooked");
    private static final Sprite JEEP_WINCH_PULLS = jeepLamp("winch_pulls");
    private static final Sprite TRUCK_LIGHTS = truckLamp("lights");
    private static final Sprite TRUCK_HANDBRAKE = truckLamp("handbrake");
    private static final Sprite TRUCK_DRIFT_SMALL = truckLamp("drift_small");
    private static final Sprite TRUCK_DRIFT_FULL = truckLamp("drift_full");

    /** The upper left corners of the lamps of a Jeep: the first one that is on takes the first. */
    private static final List<Place> JEEP_LAMPS =
            List.of(new Place(0, 1), new Place(11, -9), new Place(25, -14), new Place(40, -14));

    /** The numbers from 0 to 99. The fastest vehicle of the settings reads 55. */
    private static final List<Component> NUMBERS = numbers();

    private static final Component UNIT = Component.literal("b/s");
    private static final Component REVERSE = letter(Gear.REVERSE);
    private static final Component NEUTRAL = letter(Gear.NEUTRAL);
    private static final Component DRIVE = letter(Gear.DRIVE);

    private record Place(int x, int y) {}

    /**
     * One picture file, or the frames of one: they lie in lines from left to right.
     *
     * @param id its id in the atlas of the GUI
     * @param width the width of the file
     * @param height the height of the file
     * @param frameWidth the width of one frame
     * @param frameHeight the height of one frame
     * @param frames the number of the frames; 1 = the file is one picture
     */
    record Sprite(
            Identifier id, int width, int height, int frameWidth, int frameHeight, int frames) {
        private Sprite(
                String name, int width, int height, int frameWidth, int frameHeight, int frames) {
            this(
                    Constants.modLoc("vehicle_hud/" + name),
                    width,
                    height,
                    frameWidth,
                    frameHeight,
                    frames);
        }

        private static Sprite whole(String name, int width, int height) {
            return new Sprite(name, width, height, width, height, 1);
        }

        /** Returns the left edge of a frame in the file. */
        int frameX(int frame) {
            return frame % (width / frameWidth) * frameWidth;
        }

        /** Returns the upper edge of a frame in the file. */
        int frameY(int frame) {
            return frame / (width / frameWidth) * frameHeight;
        }
    }

    /**
     * The needle of a speed dial, which turns round a place of the gauge.
     *
     * @param sheet its frames, each with the hub in its middle
     * @param hubX the place of the hub
     * @param hubY the place of the hub
     */
    private record Needle(Sprite sheet, int hubX, int hubY) {}

    /** Where the band above the top speed lies on a gauge. */
    private record Band(int x, int y, int width, int height) {}

    /** The four gauges: one for each kind of vehicle, and a small one for a narrow window. */
    enum Gauge {
        JEEP(
                "jeep",
                80,
                80,
                new Needle(new Sprite("jeep_needle", 696, 696, 58, 58, 141), 40, 40),
                new Band(68, 28, 10, 31)),
        TRUCK(
                "truck",
                85,
                72,
                new Needle(new Sprite("truck_needle", 576, 432, 48, 48, 101), 36, 36),
                new Band(52, 9, 16, 19)),
        JEEP_NARROW(
                "jeep_narrow",
                60,
                60,
                new Needle(new Sprite("jeep_narrow_needle", 408, 408, 34, 34, 141), 30, 28),
                new Band(48, 20, 8, 21)),
        TRUCK_NARROW(
                "truck_narrow",
                60,
                60,
                new Needle(new Sprite("truck_narrow_needle", 408, 306, 34, 34, 101), 30, 28),
                new Band(42, 6, 13, 16));

        final int width;
        final int height;
        private final Needle needle;
        private final Band band;
        private final Sprite face;
        private final Sprite nightFace;
        private final Sprite usualBand;
        private final Sprite brightBand;

        Gauge(String name, int width, int height, Needle needle, Band band) {
            this.width = width;
            this.height = height;
            this.needle = needle;
            this.band = band;
            face = Sprite.whole(name + "_face", width, height);
            nightFace = Sprite.whole(name + "_face_lit", width, height);
            usualBand = Sprite.whole(name + "_band", band.width, band.height);
            brightBand = Sprite.whole(name + "_band_bright", band.width, band.height);
        }

        /**
         * Returns the gauge for a window. Where the wide one would come too near to the hotbar, it
         * is the narrow one.
         *
         * @param kind the vehicle
         * @param guiWidth the width of the window
         */
        static Gauge of(VehicleKind kind, int guiWidth) {
            Gauge wide = kind == VehicleKind.JEEP ? JEEP : TRUCK;
            if (guiWidth - INSET - wide.width >= guiWidth / 2 + HALF_HOTBAR) {
                return wide;
            }
            return wide == JEEP ? JEEP_NARROW : TRUCK_NARROW;
        }

        boolean isNarrow() {
            return this == JEEP_NARROW || this == TRUCK_NARROW;
        }

        boolean isJeep() {
            return this == JEEP || this == JEEP_NARROW;
        }

        /** Returns the speed at the end of the printed scale, in blocks per second. */
        int scaleEnd() {
            return (needle.sheet.frames - 1) / FRAMES_PER_BLOCK;
        }
    }

    /** One sprite or one text of the frame. It is filled again and again. */
    static final class Item {
        /** The sprite, or null for a text. */
        @Nullable Sprite sprite;

        /** The frame of the sprite. */
        int frame;

        /** The text, or null for a sprite. */
        @Nullable Component text;

        int colour;

        /** How many times its size in the font the text has. */
        int scale;

        /** The upper left corner in the window. */
        int x;

        int y;

        /** The size. That of a text ends with its last pixel. */
        int width;

        int height;
    }

    private final Font font;
    private final List<Item> items = new ArrayList<>(MOST_ITEMS);
    private int count;

    private Gauge gauge = Gauge.JEEP;
    private int left;
    private int top;

    private final Swing speedSwing = new Swing();
    private final Swing revSwing = new Swing();

    /** The letter that shows, or null before the first frame. */
    private @Nullable Gear gear;

    private long gearSince;

    /** The song of the last frame, and the tick in which it began. */
    private @Nullable Component song;

    private int songSince;

    /** The shown message with the values for which it was made. */
    private @Nullable Component messageText;

    private Message madeMessage = Message.NONE;
    private Gauge madeGauge = Gauge.JEEP;
    private int madeCable;
    private int madeLongestCable;
    private @Nullable Component madeSong;

    /**
     * Makes the gauge for one ride.
     *
     * @param font the font of the game
     */
    GaugeLayout(Font font) {
        this.font = font;
        for (int i = 0; i < MOST_ITEMS; i++) {
            items.add(new Item());
        }
    }

    private static List<Sprite> rings(String suffix) {
        return List.of(
                Sprite.whole("jeep_ring_9" + suffix, 18, 18),
                Sprite.whole("jeep_ring_10" + suffix, 20, 20),
                Sprite.whole("jeep_ring_11" + suffix, 22, 22));
    }

    private static Sprite jeepLamp(String name) {
        return Sprite.whole("jeep_lamp_" + name, 14, 14);
    }

    private static Sprite truckLamp(String name) {
        return Sprite.whole("truck_lamp_" + name, 10, 10);
    }

    private static List<Component> numbers() {
        List<Component> numbers = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            numbers.add(Component.literal(Integer.toString(i)));
        }
        return List.copyOf(numbers);
    }

    private static Component letter(Gear gear) {
        return Component.literal(gear.letter()).withStyle(ChatFormatting.BOLD);
    }

    // ---- The frame ----

    /** Returns how many items the last frame has. */
    int size() {
        return count;
    }

    /** Returns an item of the last frame, in the order in which they are drawn. */
    Item item(int index) {
        return items.get(index);
    }

    /** Makes every text anew in the next frame: the language or the font can have changed. */
    void forgetTexts() {
        madeMessage = Message.NONE;
        messageText = null;
        for (Item item : items) {
            item.text = null;
        }
    }

    /**
     * Takes the gauge that fits the window, and its place in the lower right corner.
     *
     * @param kind the vehicle
     * @param guiWidth the width of the window
     * @param guiHeight the height of the window
     */
    void fit(VehicleKind kind, int guiWidth, int guiHeight) {
        gauge = Gauge.of(kind, guiWidth);
        left = guiWidth - INSET - gauge.width;
        top = guiHeight - (gauge.isNarrow() ? NARROW_INSET : INSET) - gauge.height;
    }

    /**
     * Works out the items of a frame.
     *
     * @param shown what the instruments show
     * @param millis the real time of the frame
     * @param tick the running tick of the vehicle
     * @param reducedMotion whether the needles jump to their goal and nothing pops
     */
    void show(Dashboard shown, long millis, int tick, boolean reducedMotion) {
        count = 0;
        boolean isFirst = gear == null;
        double revFrames = REV_NEEDLE.frames - 1.0;
        double speed = shown.speedOn(gauge.scaleEnd());
        // A goal that moved a little in every frame would never let the needle go.
        double revs = Math.round(shown.revs * revFrames) / revFrames;
        if (isFirst || reducedMotion) {
            speedSwing.jump(speed);
            revSwing.jump(revs);
        }
        int speedFrame = frame(gauge.needle.sheet, speedSwing.to(speed, millis));
        int revFrame = frame(REV_NEEDLE, revSwing.to(revs, millis));
        if (gear != shown.gear) {
            gear = shown.gear;
            gearSince = isFirst ? millis - POP_MILLIS : millis;
        }
        int pop = reducedMotion ? 0 : pop(millis - gearSince);
        if (isFirst || song != shown.song) {
            song = shown.song;
            songSince = isFirst ? tick - SONG_TICKS : tick;
        }

        int rise = 0;
        switch (gauge) {
            case JEEP -> rise = jeep(shown, speedFrame, pop);
            case TRUCK -> truck(shown, speedFrame, revFrame, pop);
            case JEEP_NARROW -> jeepNarrow(shown, speedFrame, pop);
            case TRUCK_NARROW -> truckNarrow(shown, speedFrame, pop);
        }
        message(shown, tick, -rise - STRIP_OVER_GAUGE);
    }

    private static int frame(Sprite sheet, double share) {
        return (int) Math.round(Mth.clamp(share, 0.0, 1.0) * (sheet.frames - 1));
    }

    /** Returns by how many pixels the ring of the letter is larger, some time after a change. */
    private static int pop(long millis) {
        return millis >= POP_MILLIS
                ? 0
                : (int) Math.round(POP_PIXELS * Math.sin(Math.PI * millis / POP_MILLIS));
    }

    // ---- The four gauges, each in the order of the page ----

    /** Returns by how much the lamps lift the message. */
    private int jeep(Dashboard shown, int speedFrame, int pop) {
        int mark = markColour(shown);
        dial(shown);
        write(NUMBERS.get(0), 18, 47, 1, mark);
        write(NUMBERS.get(10), 23, 20, 1, mark);
        write(NUMBERS.get(20), 47, 14, 1, mark);
        needle(speedFrame);
        write(NUMBERS.get(shown.speed / 10), 34, 49, 2, shown.speed < 10 ? LEADING_ZERO : WHITE);
        write(NUMBERS.get(shown.speed % 10), 46, 49, 2, WHITE);
        write(UNIT, 40, 65, 1, mark);
        put(REVS, (int) Math.round(shown.revs * (REVS.frames - 1)), 21, 64);
        ring(shown, 11, 69, pop);
        return jeepLamps(shown);
    }

    private void jeepNarrow(Dashboard shown, int speedFrame, int pop) {
        dial(shown);
        needle(speedFrame);
        write(NUMBERS.get(shown.speed), 31, 36, 2, WHITE);
        ring(shown, 10, 50, Math.min(1, pop));
        write(UNIT, 30, 52, 1, markColour(shown));
    }

    private void truck(Dashboard shown, int speedFrame, int revFrame, int pop) {
        int mark = markColour(shown);
        dial(shown);
        write(NUMBERS.get(0), 17, 44, 1, mark);
        write(NUMBERS.get(10), 21, 22, 1, mark);
        write(NUMBERS.get(20), 46, 20, 1, mark);
        write(UNIT, 36, 60, 1, mark);
        needle(speedFrame);
        write(NUMBERS.get(shown.speed), 36, 45, 2, mark);
        put(REV_NEEDLE, revFrame, 60, 46);
        gearWindow(shown, 62, 57, pop);
        if (shown.lights) {
            put(TRUCK_LIGHTS, 0, 74, 0);
        }
        if (shown.handbrake) {
            put(TRUCK_HANDBRAKE, 0, 74, 11);
        }
        if (shown.drift != Charge.NONE) {
            put(shown.drift == Charge.FULL ? TRUCK_DRIFT_FULL : TRUCK_DRIFT_SMALL, 0, 74, 22);
        }
    }

    private void truckNarrow(Dashboard shown, int speedFrame, int pop) {
        int mark = markColour(shown);
        dial(shown);
        write(UNIT, 46, 29, 1, mark);
        needle(speedFrame);
        write(NUMBERS.get(shown.speed), 30, 38, 2, mark);
        gearWindow(shown, 47, 44, pop);
    }

    /** Returns the colour of the marks: by day white, and another one with the headlights on. */
    private int markColour(Dashboard shown) {
        if (!shown.lights) {
            return WHITE;
        }
        return gauge.isJeep() ? JEEP_NIGHT : TRUCK_NIGHT;
    }

    private void dial(Dashboard shown) {
        put(shown.lights ? gauge.nightFace : gauge.face, 0, 0, 0);
        boolean isBright = shown.speed > shown.topSpeed || shown.drift == Charge.FULL;
        put(isBright ? gauge.brightBand : gauge.usualBand, 0, gauge.band.x, gauge.band.y);
    }

    private void needle(int frame) {
        Needle needle = gauge.needle;
        int half = needle.sheet.frameWidth / 2;
        put(needle.sheet, frame, needle.hubX - half, needle.hubY - half);
    }

    private void ring(Dashboard shown, int x, int y, int pop) {
        int radius = RING_RADIUS + pop;
        put((shown.lights ? NIGHT_RINGS : RINGS).get(pop), 0, x - radius, y - radius);
        write(letterOf(shown.gear), x, y - 4, 1, WHITE);
    }

    private void gearWindow(Dashboard shown, int x, int y, int pop) {
        if (pop > 0) {
            put(shown.lights ? NIGHT_WINDOW_POP : WINDOW_POP, 0, x, y);
        }
        write(letterOf(shown.gear), x + 6, y + 2, 1, markColour(shown));
    }

    private static Component letterOf(Gear gear) {
        return switch (gear) {
            case REVERSE -> REVERSE;
            case NEUTRAL -> NEUTRAL;
            case DRIVE -> DRIVE;
        };
    }

    /** Puts the lamps that are on side by side and returns by how much they lift the message. */
    private int jeepLamps(Dashboard shown) {
        int lit = 0;
        if (shown.lights) {
            jeepLamp(JEEP_LIGHTS, lit++);
        }
        if (shown.handbrake) {
            jeepLamp(JEEP_HANDBRAKE, lit++);
        }
        if (shown.drift != Charge.NONE) {
            jeepLamp(shown.drift == Charge.FULL ? JEEP_DRIFT_FULL : JEEP_DRIFT_SMALL, lit++);
        }
        if (shown.winch != Winch.OFF) {
            jeepLamp(shown.winch == Winch.PULLS ? JEEP_WINCH_PULLS : JEEP_WINCH_HOOKED, lit++);
        }
        if (lit > 2) {
            return 14;
        }
        return lit == 2 ? 9 : 0;
    }

    private void jeepLamp(Sprite lamp, int index) {
        Place place = JEEP_LAMPS.get(index);
        put(lamp, 0, place.x, place.y);
    }

    // ---- The message ----

    private void message(Dashboard shown, int tick, int y) {
        Message message = shown.message;
        boolean isOver = message == Message.SONG && tick - songSince >= SONG_TICKS;
        boolean isForeign = message == Message.WINCH && !gauge.isJeep();
        if (message == Message.NONE || isOver || isForeign) {
            return;
        }
        if (messageText == null || isNewMessage(shown)) {
            madeMessage = message;
            madeGauge = gauge;
            madeCable = shown.cable;
            madeLongestCable = shown.longestCable;
            madeSong = shown.song;
            messageText = textOf(shown);
        }

        boolean isFault = message == Message.STALL;
        Item strip = next(STRIP.frameHeight, 0, y);
        Item sign = isFault ? next(WARNING.frameHeight, 0, y + STRIP_TEXT_DOWN) : null;
        Item words = write(messageText, 0, y + STRIP_TEXT_DOWN, 1, isFault ? FAULT : WHITE);
        int width = words.width + 2 * STRIP_PADDING + (isFault ? WARNING_ROOM : 0);
        words.x = left + gauge.width - STRIP_PADDING - words.width;
        fill(strip, STRIP, 0, left + gauge.width - width, width);
        if (sign != null) {
            fill(sign, WARNING, 0, strip.x + STRIP_PADDING, WARNING.width);
        }
    }

    private @Nullable Component textOf(Dashboard shown) {
        if (shown.message == Message.SONG) {
            return cutSong(shown.song);
        }
        return gauge.isNarrow() ? shown.shortMessageText() : shown.messageText();
    }

    private boolean isNewMessage(Dashboard shown) {
        return madeMessage != shown.message
                || madeGauge != gauge
                || madeCable != shown.cable
                || madeLongestCable != shown.longestCable
                || madeSong != shown.song;
    }

    /** Returns the name of a song, cut to the width that the strip may have. */
    private Component cutSong(Component name) {
        String title = name.getString();
        int most = gauge.isNarrow() ? NARROW_SONG_WIDTH : SONG_WIDTH;
        if (pixels(font.width(title)) <= most) {
            return name;
        }
        String start = font.plainSubstrByWidth(title, most + 1 - font.width(CUT));
        return Component.literal(start.stripTrailing() + CUT);
    }

    // ---- The items ----

    /** The width in the font ends with the gap after the last sign, one pixel wide. */
    private static int pixels(int fontWidth) {
        return fontWidth - 1;
    }

    private void put(Sprite sprite, int frame, int x, int y) {
        fill(next(sprite.frameHeight, x, y), sprite, frame, left + x, sprite.frameWidth);
    }

    /** Takes the next item, with its place on the gauge. */
    private Item next(int height, int x, int y) {
        Item item = items.get(count);
        count++;
        item.x = left + x;
        item.y = top + y;
        item.height = height;
        return item;
    }

    private static void fill(Item item, Sprite sprite, int frame, int x, int width) {
        item.sprite = sprite;
        item.frame = frame;
        item.text = null;
        item.x = x;
        item.width = width;
    }

    /** Writes a text round a middle. An item that has the text already keeps its width. */
    private Item write(Component text, int middle, int y, int scale, int colour) {
        Item item = next(font.lineHeight * scale, 0, y);
        if (item.text != text || item.scale != scale) {
            item.sprite = null;
            item.text = text;
            item.scale = scale;
            item.width = pixels(font.width(text)) * scale;
        }
        item.colour = colour;
        item.x = left + middle - item.width / 2;
        return item;
    }

    // ---- The needles ----

    /** The way of a needle to its goal: it swings a little over it and is still after a while. */
    static final class Swing {
        private double from;
        private double goal;
        private long since;

        /** Stands at a goal at once. */
        void jump(double to) {
            from = to;
            goal = to;
        }

        /**
         * Returns where the needle stands. When the goal is a new one, it sets out from here.
         *
         * @param to the goal
         * @param millis the real time of the frame
         */
        double to(double to, long millis) {
            if (to != goal) {
                from = at(millis);
                goal = to;
                since = millis;
            }
            return at(millis);
        }

        private double at(long millis) {
            long gone = millis - since;
            if (gone >= SWING_MILLIS) {
                return goal;
            }
            double k = SWING_PER_MILLI * gone;
            return goal + (from - goal) * Math.exp(-k) * (Math.cos(k) + Math.sin(k));
        }
    }
}
