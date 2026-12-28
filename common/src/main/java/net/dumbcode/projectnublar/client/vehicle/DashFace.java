package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;

/**
 * Where the live instruments stand on one flat piece of a painted dashboard. The numbers are those
 * of the approved page {@code docs/mockups/f1.15/vehicle-hud} (function {@code cockpit}): places
 * are pixels of that page, x to the right and y down, from the pixel in the middle of its gauge.
 *
 * <p>Immutable.
 *
 * @param bone the bone of the model at whose pivot the face stands
 * @param right the way from the pivot to the upper left corner of the page pixel (0, 0), in blocks
 *     of the game
 * @param up the same, up along the bone
 * @param back the same, toward the driver
 * @param isLying whether the face looks up; else it looks to the driver along the bone
 * @param pixel the width of one page pixel in blocks
 * @param stretch the height of one page pixel as a share of its width: the driver sees a lying face
 *     flat, so its pixels are longer
 * @param colours the colours of this vehicle
 * @param gauges the round gauges
 * @param lamps the lamps, lit or not
 * @param texts the numbers, the letter and the units
 */
record DashFace(
        String bone,
        float right,
        float up,
        float back,
        boolean isLying,
        float pixel,
        float stretch,
        Colours colours,
        List<Gauge> gauges,
        List<Lamp> lamps,
        List<Text> texts) {

    static final int WHITE = 0xFFF8F8F8;
    static final int INK = 0xFF101010;
    private static final int HANDBRAKE = 0xFFFF8564;

    /** A dial leans to the eye of the driver, and he sees it a little higher than it is wide. */
    private static final float DIAL_STRETCH = 0.965F;

    private static final String DIAL = "speed_dial";
    private static final String COLUMN = "steering_column";

    /** In the open Jeeps the dial is in the middle of the car. The gauge is 18 pixels high. */
    private static final DashFace JEEP_WITHOUT_ROOF =
            onDial(
                    0.0437F / 18,
                    0.0F,
                    9.5F,
                    new Colours(
                            0xFFD1BA60, 0xFF9ED2D5, 0xFF292929, 0xFFA1A1A1, 0xFFD3C6A9, 0xFFFF6B51),
                    List.of(new Gauge(Shows.SPEED, -4, 18, 12)),
                    List.of(
                            new Lamp(Sign.LIGHTS, -20, 22),
                            new Lamp(Sign.HANDBRAKE, -6, 22),
                            new Lamp(Sign.WINCH, 8, 22)),
                    List.of(
                            new Text(Shows.SPEED, "", -17, 6, 1, WHITE, true),
                            new Text(Shows.PRINT, "b/s", 8, 6, 1, WHITE, false),
                            new Text(Shows.GEAR, "", 26, 6, 1, 0xFFD1BA60, true),
                            new Text(Shows.PRINT, "0", -30, -8, 1, WHITE, false),
                            new Text(Shows.TOP_SPEED, "", 24, -9, 1, WHITE, false)));

    /** With the soft top the dial is behind the steering wheel. */
    private static final DashFace JEEP_WITH_SOFT_TOP =
            onDial(
                    0.036F / 16,
                    0.0F,
                    0.0F,
                    new Colours(0xFFD1BA60, 0xFF9ED2D5, 0xFF978567, INK, 0xFFD3C6A9, 0xFFFF8060),
                    List.of(new Gauge(Shows.SPEED, 0, 16, 10)),
                    List.of(
                            new Lamp(Sign.LIGHTS, -110, -31),
                            new Lamp(Sign.HANDBRAKE, -96, -31),
                            new Lamp(Sign.WINCH, -82, -31)),
                    List.of(
                            new Text(Shows.SPEED, "", 4, 6, 1, WHITE, true),
                            new Text(Shows.PRINT, "b/s", 78, -13, 1, 0xFF9ED2D5, false),
                            new Text(Shows.GEAR, "", 70, -2, 1, 0xFFD1BA60, true)));

    private static final Colours TRUCK_COLOURS =
            new Colours(0xFFE1A82F, 0xFFC5F8F3, 0xFF808080, INK, 0xFFACB9C1, 0xFFFF6B51);

    /**
     * The two dials of the truck. The gauges stand in the upper outer corner of each: the rim of
     * the steering wheel hides the middle of the dial.
     */
    private static final DashFace TRUCK_DIALS =
            onDial(
                    0.0297F / 13,
                    -24.2F,
                    25.4F,
                    TRUCK_COLOURS,
                    List.of(new Gauge(Shows.SPEED, 0, 13, 10), new Gauge(Shows.RPM, 240, 13, 10)),
                    List.of(),
                    List.of(
                            new Text(Shows.SPEED, "", 51, 42, 1, WHITE, true),
                            new Text(Shows.PRINT, "b/s", 50, 52, 1, WHITE, false),
                            new Text(Shows.RPM, "", 188, 43, 1, WHITE, false),
                            new Text(Shows.PRINT, "rpm", 188, 53, 1, WHITE, false)));

    /**
     * Between its dials the driver of a truck looks on the upper side of the steering column. The
     * places count from the top of the letter.
     */
    private static final DashFace TRUCK_COLUMN =
            new DashFace(
                    COLUMN,
                    -0.002F,
                    1.0F / 16,
                    -0.169F,
                    true,
                    1.0F / 480,
                    1.87F,
                    TRUCK_COLOURS,
                    List.of(),
                    List.of(new Lamp(Sign.LIGHTS, -15, 22), new Lamp(Sign.HANDBRAKE, 4, 22)),
                    List.of(new Text(Shows.GEAR, "", 0, 0, 2, 0xFFE1A82F, true)));

    private static final List<DashFace> OPEN_JEEP = List.of(JEEP_WITHOUT_ROOF);
    private static final List<DashFace> CLOSED_JEEP = List.of(JEEP_WITH_SOFT_TOP);
    private static final List<DashFace> TRUCK = List.of(TRUCK_DIALS, TRUCK_COLUMN);

    /**
     * The colours of the live parts.
     *
     * @param accent the last mark of a gauge, the letter and the lit winch lamp
     * @param cool the lit lamp of the lights
     * @param off a lamp that is off
     * @param offShade the shadow under a lamp that is off
     * @param lip the hub of a needle
     * @param needle the needle
     */
    record Colours(int accent, int cool, int off, int offShade, int lip, int needle) {}

    /** What a gauge or a text shows. */
    enum Shows {
        SPEED,
        TOP_SPEED,
        GEAR,
        RPM,
        /** A text that never changes. */
        PRINT
    }

    /**
     * A half circle with marks and a needle.
     *
     * @param shows the speed or the rounds per minute
     * @param x its middle
     * @param radius the outer end of the marks
     * @param steps the marks after the first one
     */
    record Gauge(Shows shows, int x, int radius, int steps) {}

    /**
     * One lamp.
     *
     * @param sign its picture
     * @param x the left edge of the picture
     * @param y the top of it
     */
    record Lamp(Sign sign, int x, int y) {}

    /**
     * One text in the font of the game.
     *
     * @param shows the value that it shows
     * @param print the text of a {@link Shows#PRINT}
     * @param x its middle
     * @param y its top
     * @param size the page pixels for one pixel of the font
     * @param colour its colour
     * @param isBold whether it is bold
     */
    record Text(Shows shows, String print, int x, int y, int size, int colour, boolean isBold) {}

    /** The pictures of the lamps, 11 x 7 pixels each. */
    enum Sign {
        LIGHTS(
                ".....####..",
                "###..#...#.",
                ".....#....#",
                "###..#....#",
                ".....#....#",
                "###..#...#.",
                ".....####.."),
        HANDBRAKE(
                "..#.###.#..",
                ".#..#..#.#.",
                "#...#..#..#",
                "#...###...#",
                "#...#.....#",
                ".#..#....#.",
                "..#.#...#.."),
        WINCH(
                ".#.......#.",
                ".#########.",
                ".#.......#.",
                ".....#.....",
                ".....##....",
                "...#..#....",
                "....##.....");

        /** Each run of pixels in a row. */
        private final List<Run> runs;

        Sign(String... rows) {
            runs = Run.of(rows);
        }

        /** Returns the pixels of the picture, row by row. */
        List<Run> runs() {
            return runs;
        }

        /** Returns whether the lamp is lit. */
        boolean isLit(Dashboard dashboard) {
            return switch (this) {
                case LIGHTS -> dashboard.lights;
                case HANDBRAKE -> dashboard.handbrake;
                case WINCH -> dashboard.winch != Dashboard.Winch.OFF;
            };
        }

        /** Returns the colour of the lit lamp. */
        int litColour(Colours colours) {
            return switch (this) {
                case LIGHTS -> colours.cool;
                case HANDBRAKE -> DashFace.HANDBRAKE;
                case WINCH -> colours.accent;
            };
        }
    }

    /**
     * Pixels beside one another in one row of a picture.
     *
     * @param left the first one
     * @param right the one after the last one
     * @param row the row, from the top
     */
    record Run(int left, int right, int row) {
        private static List<Run> of(String... rows) {
            List<Run> runs = new ArrayList<>();
            for (int row = 0; row < rows.length; row++) {
                int left = rows[row].indexOf('#');
                while (left >= 0) {
                    int end = rows[row].indexOf('.', left);
                    int right = end < 0 ? rows[row].length() : end;
                    runs.add(new Run(left, right, row));
                    left = rows[row].indexOf('#', right);
                }
            }
            return List.copyOf(runs);
        }
    }

    /** Returns the faces of the dashboard of a vehicle. */
    static List<DashFace> of(VehicleKind kind, int variation) {
        return switch (kind) {
            case JEEP -> kind.spec().closedRoof(variation, 0) ? CLOSED_JEEP : OPEN_JEEP;
            case TRUCK -> TRUCK;
        };
    }

    /**
     * Makes a face on the painted dial.
     *
     * @param pixel the width of one page pixel in blocks
     * @param rightPixels the page pixels from the middle of the dial to the place that counts as 0
     * @param upPixels the same, up along the dial
     */
    private static DashFace onDial(
            float pixel,
            float rightPixels,
            float upPixels,
            Colours colours,
            List<Gauge> gauges,
            List<Lamp> lamps,
            List<Text> texts) {
        return new DashFace(
                DIAL,
                rightPixels * pixel,
                upPixels * pixel,
                0.0F,
                false,
                pixel,
                DIAL_STRETCH,
                colours,
                gauges,
                lamps,
                texts);
    }
}
