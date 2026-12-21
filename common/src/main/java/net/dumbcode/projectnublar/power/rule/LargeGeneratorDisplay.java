package net.dumbcode.projectnublar.power.rule;

import java.util.Objects;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;

/**
 * Pure rules for the Large Generator's rear door, state chip and vents. Ages are in ticks from the
 * two synced clocks. A ride is visible only at a generator that is itself burning fuel. Null
 * arguments throw {@link NullPointerException}.
 */
public final class LargeGeneratorDisplay {
    /** State word for the three pump strokes. */
    public static final String STARTING_KEY = "gui.projectnublar.large_generator.starting";

    /** State word for an engine with no fire. */
    public static final String NO_FUEL_KEY = "gui.projectnublar.large_generator.no_fuel";

    /** State word while the network draws power. */
    public static final String WORKING_KEY = "gui.projectnublar.large_generator.working";

    /** State word for a trip that needs a click. */
    public static final String TRIPPED_KEY = "gui.projectnublar.large_generator.tripped";

    private static final String OFF_KEY = "gui.projectnublar.generator.off";
    private static final String IDLE_KEY = "gui.projectnublar.machine.idle";
    private static final String OVERLOAD_KEY = "gui.projectnublar.generator.overload";

    /** Start value for the snapshot's X translation of a pressed button. */
    public static final float BUTTON_PRESS_X = 0.24f;

    /** Start value for the Z translation of the red output meter. */
    public static final float OVERLOAD_METER_Z = 0.28f;

    /** Start value for the Z translation of the pulse, off and overload bolts. */
    public static final float BOLT_Z = 0.44f;

    private static final int DRAWERS = 7;
    private static final int FIRST_BLINKING_DRAWER = 6;
    private static final int DASH = -1;
    private static final int MAX_NUMBER = 99;
    private static final int TEST_NUMBER = 88;
    private static final int PERCENT = 100;

    /** Start value for the output display going dark after the last light. */
    private static final int OUTPUT_OUT = 6;

    /** Start value for the fuel display going dark. */
    private static final int FUEL_OUT = 12;

    /** Start value for the end of the powered texture and glow. */
    private static final int POWER_OUT = 14;

    /** Start value for the lamps coming on during startup. */
    private static final int LIGHTS_ON = 67;

    /** Start value for the end of the blank screen and the start of the digit test. */
    private static final int TEST_START = 70;

    /** Start value for the end of the digit test and the return of the bolt. */
    private static final int TEST_END = 86;

    /** Start value for the first drawer lighting. */
    private static final int FIRST_DRAWER_ON = 94;

    /** Start value for the delay between drawers lighting, in ticks. */
    private static final float DRAWER_ON_STEP = 4.4f;

    /** Start value for the first drawer going out. */
    private static final int FIRST_DRAWER_OFF = 132;

    /** Start value for the delay between drawers going out, in ticks. */
    private static final float DRAWER_OFF_STEP = 2.2f;

    /** Start value for the return to load-driven drawers and port lamps. */
    private static final int SHOW_END = 146;

    /** Start value for each half of the overload blink, in ticks. */
    private static final int FAST_BLINK = 5;

    /** Start value for each half of the bolt pulse and tail and marker blink. */
    private static final int SLOW_BLINK = 10;

    /** Start value for the harness lamp cycle. */
    private static final int HARNESS_PERIOD = 10;

    /** Start value for the lit part of the harness cycle. */
    private static final int HARNESS_ON = 7;

    /** Start value for the charged flag appearing. */
    private static final int CHARGED_AT = 46;

    /** Start value for the closed flag appearing. */
    private static final int CLOSED_AT = 60;

    /** Start value for the charged flag dropping after a stop. */
    private static final int DISCHARGED_AT = 10;

    /** Start value for the breaker opening and the old bolt changing after a stop. */
    private static final int OPEN_AT = 14;

    /** Start value for the closed flag dropping on a trip. */
    private static final int TRIP_OPEN_AT = 2;

    /** Start value for the close button going in. */
    private static final int CLOSE_PRESS = 58;

    /** Start value for the close button coming out. */
    private static final int CLOSE_RELEASE = 65;

    /** Start value for the open button going in. */
    private static final int OPEN_PRESS = 12;

    /** Start value for the open button coming out. */
    private static final int OPEN_RELEASE = 19;

    /** Start value for the first starting stroke. */
    private static final int FIRST_STROKE = 2;

    /** Start value for the second starting stroke. */
    private static final int SECOND_STROKE = 19;

    /** Start value for the third starting stroke. */
    private static final int THIRD_STROKE = 36;

    /** Start value for the handle angle at full travel. */
    private static final float STROKE_DEGREES = 58;

    /** Start value for the outward stroke duration. */
    private static final float RISE_TICKS = 6.8f;

    /** Start value for the pause before the return stroke. */
    private static final float HOLD_TICKS = 1.6f;

    /** Start value for the return stroke duration. */
    private static final float RETURN_TICKS = 6.4f;

    /** Start value for the end of the starting shake. */
    private static final int START_SHAKE_END = 83;

    /** Start value for the trip shake duration. */
    private static final int TRIP_SHAKE_TICKS = 35;

    /** Start value for the idle amplitude in degrees. */
    private static final float IDLE_SHAKE = 0.055f;

    /** Start value for the extra amplitude at full load in degrees. */
    private static final float LOAD_SHAKE = 0.145f;

    /** Start value for the overload amplitude in degrees. */
    private static final float RIDE_SHAKE = 0.35f;

    /** Start value for the engine start amplitude in degrees. */
    private static final float START_SHAKE = 0.39f;

    /** Start value for the initial trip amplitude in degrees. */
    private static final float TRIP_SHAKE = 0.63f;

    /** Start value for X amplitude as a fraction of Z amplitude. */
    private static final float X_SHARE = 0.6f;

    /** Guess for the frequency of the Z turn in hertz. */
    private static final double Z_HZ = 9.1;

    /** Guess for the frequency of the X turn in hertz. */
    private static final double X_HZ = 7.3;

    /** Guess for the door motion in pixels per degree of Z rotation. */
    private static final float DOOR_LIFT = 1.5f;

    /** Start value for the end of the engine start smoke. */
    private static final int START_SMOKE_END = 93;

    /** Guess for the shade of the darkest smoke. */
    private static final int RIDE_ARGB = 0xE62A2A2A;

    /** Guess for the starting and working smoke. */
    private static final int WORKING_ARGB = 0xCC808080;

    /** Guess for the shade of the lightest smoke. */
    private static final int IDLE_ARGB = 0x99B8B8B8;

    private LargeGeneratorDisplay() {
        throw new AssertionError("No instances");
    }

    /** The visible bolt. ON_PULSE replaces the plain ON bolt during the bright half. */
    public enum Bolt {
        NONE,
        ON,
        ON_PULSE,
        OFF,
        OVERLOAD
    }

    /** The three outlets, named in model space. */
    public enum Vent {
        ROOF,
        LEFT,
        RIGHT
    }

    /** One row of the smoke table, with rates in puffs per second per outlet. */
    public enum Phase {
        /** No fire at this generator. */
        NONE(0, 0, 0),
        /** Start values for the ride, with a dark shade. */
        RIDE(13, 4.5f, RIDE_ARGB),
        /** Start values for the first burst from the roof. */
        ENGINE_START(14, 0, WORKING_ARGB),
        /** Start values for idle puffs. */
        IDLE(2.2f, 0, IDLE_ARGB),
        /** Start values for steady work. */
        WORKING(5, 1, WORKING_ARGB);

        private final float roof;
        private final float side;
        private final int argb;

        Phase(float roof, float side, int argb) {
            this.roof = roof;
            this.side = side;
            this.argb = argb;
        }
    }

    /**
     * Scratch values for the pose. A caller keeps one Reading for each generator and fills it again
     * before each use. Confine it to one thread and copy the results needed by a deferred draw
     * before refilling it.
     */
    public static final class Reading {
        private State state = State.OFF;
        private boolean burning;
        private boolean overloaded;
        private boolean lit;
        private boolean offAfterTrip;
        private int storedFe;
        private int bufferFe;
        private int loadFe;
        private int supplyFe;
        private int litItemTicksLeft;
        private int litItemBurnTicks;
        private float stateAge = Float.MAX_VALUE;
        private float litChangeAge = Float.MAX_VALUE;

        /**
         * Replaces the whole reading and returns it. Ages include the partial tick. For a new
         * generator with no click or light change, pass ages beyond the stop and fade sequences. ON
         * keeps the age of the start click.
         */
        public Reading set(
                State state,
                boolean burning,
                boolean overloaded,
                boolean lit,
                boolean offAfterTrip,
                int storedFe,
                int bufferFe,
                int loadFe,
                int supplyFe,
                int litItemTicksLeft,
                int litItemBurnTicks,
                float stateAge,
                float litChangeAge) {
            this.state = Objects.requireNonNull(state);
            this.burning = burning;
            this.overloaded = overloaded;
            this.lit = lit;
            this.offAfterTrip = offAfterTrip;
            this.storedFe = storedFe;
            this.bufferFe = bufferFe;
            this.loadFe = loadFe;
            this.supplyFe = supplyFe;
            this.litItemTicksLeft = litItemTicksLeft;
            this.litItemBurnTicks = litItemBurnTicks;
            this.stateAge = stateAge;
            this.litChangeAge = litChangeAge;
            return this;
        }

        /** Returns the breaker state. */
        public State state() {
            return state;
        }

        /** Returns whether fuel burns here. */
        public boolean burning() {
            return burning;
        }

        /** Returns the network's ride flag. */
        public boolean overloaded() {
            return overloaded;
        }

        /** Returns the light flag before the fade. */
        public boolean lit() {
            return lit;
        }

        /** Returns whether the last stop cleared a trip. */
        public boolean offAfterTrip() {
            return offAfterTrip;
        }

        /** Returns stored energy in FE. */
        public int storedFe() {
            return storedFe;
        }

        /** Returns the synced buffer capacity in FE. */
        public int bufferFe() {
            return bufferFe;
        }

        /** Returns network demand in FE per tick. */
        public int loadFe() {
            return loadFe;
        }

        /** Returns network supply in FE per tick. */
        public int supplyFe() {
            return supplyFe;
        }

        /** Returns the remaining burn time of the lit item in ticks. */
        public int litItemTicksLeft() {
            return litItemTicksLeft;
        }

        /** Returns the full burn time of the lit item in ticks. */
        public int litItemBurnTicks() {
            return litItemBurnTicks;
        }

        /** Returns ticks since the last accepted click or trip. */
        public float stateAge() {
            return stateAge;
        }

        /** Returns ticks since the last change of the light flag. */
        public float litChangeAge() {
            return litChangeAge;
        }
    }

    /** Returns the state word's language key for the screen and hover box. */
    public static String stateKey(State state, boolean burning, boolean overloaded, int loadFe) {
        return switch (state) {
            case OFF -> OFF_KEY;
            case STARTING -> STARTING_KEY;
            case TRIPPED -> TRIPPED_KEY;
            case ON -> {
                if (!burning) {
                    yield NO_FUEL_KEY;
                }
                if (overloaded) {
                    yield OVERLOAD_KEY;
                }
                yield loadFe > 0 ? WORKING_KEY : IDLE_KEY;
            }
        };
    }

    private static boolean riding(Reading reading) {
        return reading.state == State.ON && reading.burning && reading.overloaded;
    }

    /** Returns whether the model uses its lit texture and glow pass. */
    public static boolean powered(Reading reading) {
        return reading.lit || reading.litChangeAge < POWER_OUT;
    }

    /** Returns whether the parent of the displays and bolt is visible. */
    public static boolean screenShown(Reading reading) {
        if (!powered(reading)) {
            return false;
        }
        return reading.state != State.ON
                || riding(reading)
                || reading.stateAge < BreakerRule.ENGINE_START_TICKS
                || reading.stateAge >= TEST_START;
    }

    /** Returns whether the stored display is visible. It goes dark first. */
    public static boolean storedShown(Reading reading) {
        return screenShown(reading) && reading.lit;
    }

    /** Returns whether the output display is visible, including its meter. */
    public static boolean outputShown(Reading reading) {
        return screenShown(reading) && (reading.lit || reading.litChangeAge < OUTPUT_OUT);
    }

    /** Returns whether the fuel display is visible. It goes dark last. */
    public static boolean fuelShown(Reading reading) {
        return screenShown(reading) && (reading.lit || reading.litChangeAge < FUEL_OUT);
    }

    private static boolean digitTest(Reading reading) {
        return reading.state == State.ON
                && !riding(reading)
                && reading.stateAge >= TEST_START
                && reading.stateAge < TEST_END;
    }

    /** Returns the stored percentage for the two digits. */
    public static int storedNumber(Reading reading) {
        return digitTest(reading) ? TEST_NUMBER : number(reading.storedFe, reading.bufferFe);
    }

    /** Returns the output percentage or -1 for two dashes. */
    public static int outputNumber(Reading reading) {
        if (reading.state != State.ON) {
            return DASH;
        }
        if (riding(reading)) {
            return MAX_NUMBER;
        }
        return digitTest(reading) ? TEST_NUMBER : number(reading.loadFe, reading.supplyFe);
    }

    /** Returns the lit item's remaining percentage for the two digits. */
    public static int fuelNumber(Reading reading) {
        return digitTest(reading)
                ? TEST_NUMBER
                : number(reading.litItemTicksLeft, reading.litItemBurnTicks);
    }

    private static int number(int amount, int total) {
        if (amount <= 0 || total <= 0) {
            return 0;
        }
        // Scale before dividing. A rounded float share can lose a digit at an exact percent.
        return (int) Math.min(MAX_NUMBER, (long) PERCENT * amount / total);
    }

    /**
     * Returns whether a segment from 'a' through 'g' lights for a digit or -1 (dash).
     *
     * @throws IllegalArgumentException if the glyph is neither a digit nor a dash
     */
    public static boolean segmentShown(int glyph, char segment) {
        String segments =
                switch (glyph) {
                    case DASH -> "g";
                    case 0 -> "abcdef";
                    case 1 -> "bc";
                    case 2 -> "abdeg";
                    case 3 -> "abcdg";
                    case 4 -> "bcfg";
                    case 5 -> "acdfg";
                    case 6 -> "acdefg";
                    case 7 -> "abc";
                    case 8 -> "abcdefg";
                    case 9 -> "abcdfg";
                    default -> throw new IllegalArgumentException("Unknown digit " + glyph);
                };
        return segments.indexOf(segment) >= 0;
    }

    private static float share(int amount, int total) {
        return total <= 0 ? 0 : Math.clamp((float) amount / total, 0, 1);
    }

    /** Returns the stored meter's Y scale, with zero hiding the meter. */
    public static float storedMeter(Reading reading) {
        if (!storedShown(reading)) {
            return 0;
        }
        return digitTest(reading) ? 1 : share(reading.storedFe, reading.bufferFe);
    }

    /** Returns the normal output meter's Y scale. The red meter replaces it on a ride. */
    public static float outputMeter(Reading reading) {
        if (!outputShown(reading) || riding(reading)) {
            return 0;
        }
        return digitTest(reading) ? 1 : share(reading.loadFe, reading.supplyFe);
    }

    /** Returns whether to show the red meter at {@link #OVERLOAD_METER_Z}. */
    public static boolean overloadMeterShown(Reading reading) {
        return outputShown(reading) && riding(reading);
    }

    /** Returns the fuel meter's Y scale, with zero hiding the meter. */
    public static float fuelMeter(Reading reading) {
        if (!fuelShown(reading)) {
            return 0;
        }
        return digitTest(reading) ? 1 : share(reading.litItemTicksLeft, reading.litItemBurnTicks);
    }

    private static boolean blink(Reading reading, int halfPeriod) {
        return reading.stateAge % (2 * halfPeriod) < halfPeriod;
    }

    /** Returns whether the output digits are visible during the fast blink. */
    public static boolean outputDigitsShown(Reading reading) {
        return outputShown(reading) && (!riding(reading) || blink(reading, FAST_BLINK));
    }

    /** Returns the one visible bolt, or NONE when the screen or the blink hides it. */
    public static Bolt bolt(Reading reading) {
        if (!screenShown(reading)) {
            return Bolt.NONE;
        }
        return switch (reading.state) {
            case TRIPPED -> Bolt.OVERLOAD;
            case OFF -> {
                if (reading.stateAge < OPEN_AT) {
                    yield reading.offAfterTrip ? Bolt.OVERLOAD : Bolt.ON;
                }
                yield Bolt.OFF;
            }
            case STARTING -> Bolt.OFF;
            case ON -> {
                if (riding(reading)) {
                    yield blink(reading, FAST_BLINK) ? Bolt.OVERLOAD : Bolt.NONE;
                }
                if (reading.stateAge < TEST_END) {
                    yield Bolt.NONE;
                }
                yield reading.loadFe > 0 && blink(reading, SLOW_BLINK) ? Bolt.ON_PULSE : Bolt.ON;
            }
        };
    }

    /**
     * Returns whether a drawer is bright, counting from 1 at the top.
     *
     * @throws IndexOutOfBoundsException if the drawer is outside 1 through 7
     */
    public static boolean drawerShown(Reading reading, int drawer) {
        int index = Objects.checkIndex(drawer - 1, DRAWERS);
        if (!powered(reading) || reading.state != State.ON) {
            return false;
        }
        if (riding(reading)) {
            return drawer < FIRST_BLINKING_DRAWER || blink(reading, FAST_BLINK);
        }
        if (reading.stateAge < SHOW_END) {
            return reading.stateAge >= FIRST_DRAWER_ON + DRAWER_ON_STEP * index
                    && reading.stateAge < FIRST_DRAWER_OFF + DRAWER_OFF_STEP * index;
        }
        // Comparing the two products avoids rounding a share up at a drawer boundary.
        return reading.supplyFe > 0
                && (long) DRAWERS * reading.loadFe > (long) index * reading.supplyFe;
    }

    /** Returns whether the two port lamps show a running generator under load. */
    public static boolean portLampsShown(Reading reading) {
        return powered(reading)
                && reading.state == State.ON
                && reading.loadFe > 0
                && reading.stateAge >= SHOW_END;
    }

    /** Returns whether the ordinary lamps are lit. */
    public static boolean lightsShown(Reading reading) {
        return powered(reading) && (reading.state != State.ON || reading.stateAge >= LIGHTS_ON);
    }

    /** Returns whether the tail and marker lamps are visible during the slow blink. */
    public static boolean tailAndMarkerShown(Reading reading) {
        return lightsShown(reading) && (!riding(reading) || blink(reading, SLOW_BLINK));
    }

    /** Returns whether the harness lamp is visible in its load cycle. */
    public static boolean harnessShown(Reading reading) {
        return lightsShown(reading)
                && (reading.loadFe <= 0 || reading.stateAge % HARNESS_PERIOD < HARNESS_ON);
    }

    /** Returns whether the mechanical charge flag is raised, even without power. */
    public static boolean chargedFlagShown(Reading reading) {
        return switch (reading.state) {
            case OFF -> reading.stateAge < DISCHARGED_AT;
            case STARTING -> reading.stateAge >= CHARGED_AT;
            case ON, TRIPPED -> true;
        };
    }

    /** Returns whether the mechanical closed flag is raised. A cleared trip stays open. */
    public static boolean closedFlagShown(Reading reading) {
        return switch (reading.state) {
            case OFF -> !reading.offAfterTrip && reading.stateAge < OPEN_AT;
            case STARTING -> reading.stateAge >= CLOSED_AT;
            case ON -> true;
            case TRIPPED -> reading.stateAge < TRIP_OPEN_AT;
        };
    }

    /** Returns whether the close button is in, across the change from STARTING to ON. */
    public static boolean closePressed(Reading reading) {
        return (reading.state == State.STARTING || reading.state == State.ON)
                && reading.stateAge >= CLOSE_PRESS
                && reading.stateAge < CLOSE_RELEASE;
    }

    /** Returns whether the open button is in after an off click. */
    public static boolean openPressed(Reading reading) {
        return reading.state == State.OFF
                && reading.stateAge >= OPEN_PRESS
                && reading.stateAge < OPEN_RELEASE;
    }

    /** Returns the pump's Z rotation in degrees for the current stroke. */
    public static float pumpDegrees(Reading reading) {
        float age = reading.stateAge;
        return switch (reading.state) {
            case OFF -> stroke(age);
            case TRIPPED -> 0;
            case STARTING, ON -> {
                if (age >= THIRD_STROKE) {
                    yield stroke(age - THIRD_STROKE);
                }
                yield stroke(age - (age >= SECOND_STROKE ? SECOND_STROKE : FIRST_STROKE));
            }
        };
    }

    private static float stroke(float ticks) {
        if (ticks <= 0) {
            return 0;
        }
        if (ticks < RISE_TICKS) {
            return STROKE_DEGREES * (ticks / RISE_TICKS);
        }
        float returning = ticks - (RISE_TICKS + HOLD_TICKS);
        return STROKE_DEGREES * Math.clamp(1 - returning / RETURN_TICKS, 0, 1);
    }

    /** Returns the greatest applicable shake amplitude in degrees, including a trip's recoil. */
    public static float shakeDegrees(Reading reading) {
        if (reading.state == State.TRIPPED) {
            return TRIP_SHAKE * Math.max(0, 1 - reading.stateAge / TRIP_SHAKE_TICKS);
        }
        if (reading.state != State.ON) {
            return 0;
        }
        if (reading.stateAge >= BreakerRule.ENGINE_START_TICKS
                && reading.stateAge < START_SHAKE_END) {
            return START_SHAKE;
        }
        if (!reading.burning) {
            return 0;
        }
        return riding(reading)
                ? RIDE_SHAKE
                : IDLE_SHAKE + LOAD_SHAKE * share(reading.loadFe, reading.supplyFe);
    }

    /** Returns the signed Z turn of the body and doors at the given time in seconds. */
    public static float shakeZDegrees(Reading reading, double seconds) {
        return shakeDegrees(reading) * (float) Math.sin(Math.TAU * Z_HZ * seconds);
    }

    /** Returns the signed X turn of the body and doors in model coordinates. */
    public static float shakeXDegrees(Reading reading, double seconds) {
        return X_SHARE * shakeDegrees(reading) * (float) Math.sin(Math.TAU * X_HZ * seconds);
    }

    /** Returns vertical door travel in model pixels, in step with the Z turn. */
    public static float doorLiftPixels(Reading reading, double seconds) {
        return DOOR_LIFT * shakeZDegrees(reading, seconds);
    }

    /** Returns the first applicable row of the smoke table. */
    public static Phase phase(Reading reading) {
        if (reading.state != State.ON || !reading.burning) {
            return Phase.NONE;
        }
        if (reading.overloaded) {
            return Phase.RIDE;
        }
        if (reading.stateAge >= BreakerRule.ENGINE_START_TICKS
                && reading.stateAge < START_SMOKE_END) {
            return Phase.ENGINE_START;
        }
        return reading.loadFe > 0 ? Phase.WORKING : Phase.IDLE;
    }

    /** Returns the rate at one outlet in puffs per second. */
    public static float smokePuffsPerSecond(Phase phase, Vent vent) {
        return switch (vent) {
            case ROOF -> phase.roof;
            case LEFT, RIGHT -> phase.side;
        };
    }

    /** Returns the packed ARGB smoke colour, or zero when no puff should spawn. */
    public static int smokeArgb(Phase phase) {
        return phase.argb;
    }

    /**
     * Returns the remaining time as m:ss, tenths of hours, or whole hours, rounding down. The
     * screen reuses the same strings for all vanilla fuels and multiplier settings. Only longer
     * times from custom fuels need a new string.
     */
    public static String fuelTimeText(long ticks) {
        long seconds = Math.max(0L, ticks) / FuelText.TICKS_PER_SECOND;
        if (seconds < FuelText.HOUR) {
            return FuelText.clock[(int) seconds];
        }
        long hours = seconds / FuelText.HOUR;
        if (hours < FuelText.WHOLE_HOURS_FROM) {
            return FuelText.tenths[(int) (seconds / FuelText.TENTH_HOUR)];
        }
        // A mod can supply a longer-burning fuel. Preserve the full value for the tooltip.
        return hours < FuelText.hours.length ? FuelText.hours[(int) hours] : hours + " h";
    }

    /** Keep the time labels out of server startup and the model's pose path. */
    private static final class FuelText {
        private static final int TICKS_PER_SECOND = 20;
        private static final int MINUTE = 60;
        private static final int HOUR = 60 * MINUTE;
        private static final int TENTH_HOUR = HOUR / 10;
        private static final int WHOLE_HOURS_FROM = 10;
        // Four stacks at the absolute stack limit plus the lit item, all at the longest
        // vanilla burn time and the largest fuel multiplier.
        private static final int MAX_HOURS = (4 * 99 + 1) * 20_000 * 64 / TICKS_PER_SECOND / HOUR;
        private static final String[] clock = new String[HOUR];
        private static final String[] tenths = new String[WHOLE_HOURS_FROM * 10];
        private static final String[] hours = new String[MAX_HOURS + 1];

        static {
            for (int second = 0; second < clock.length; second++) {
                int rest = second % MINUTE;
                clock[second] = second / MINUTE + (rest < 10 ? ":0" : ":") + rest;
            }
            for (int tenth = 10; tenth < tenths.length; tenth++) {
                tenths[tenth] = tenth / 10 + "." + tenth % 10 + " h";
            }
            for (int hour = WHOLE_HOURS_FROM; hour < hours.length; hour++) {
                hours[hour] = hour + " h";
            }
        }

        private FuelText() {
            throw new AssertionError("No instances");
        }
    }
}
