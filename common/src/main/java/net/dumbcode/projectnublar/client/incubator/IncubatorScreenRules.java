package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.MARKER_HALF;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_HEIGHT;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_WIDTH;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Queue;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.jetbrains.annotations.Nullable;

/** The Incubator's display rules in GUI pixels, ticks and translation keys. */
final class IncubatorScreenRules {
    static final String KEY = "gui.projectnublar.incubator.";

    /** The width of the plant matter bar at the limit. */
    static final int BAR_WIDTH = 63;

    /** The height of a digit. */
    private static final int UNITS_HEIGHT = 8;

    private static final double DRAG_PIXELS = 3;
    private static final int TICKS_PER_SECOND = 20;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int TICKS_PER_MINUTE = TICKS_PER_SECOND * SECONDS_PER_MINUTE;
    private static final int FULL_PERCENT = 100;

    private static final Message EGG_READY = new Message(KEY + "message.egg_ready", Look.OK, 0);
    private static final Message EGG_DIED = new Message(KEY + "chip.egg_died", Look.FAULT, 0);

    private IncubatorScreenRules() {
        throw new AssertionError("No instances");
    }

    // The plant matter.

    /** Returns the filled pixels of the bar. A smaller container can leave the gauge above it. */
    static int barPx(int gauge, int capacity) {
        return Math.round(BAR_WIDTH * filled(gauge, capacity));
    }

    /** Returns the filled share, 0 to 1. The capacity is 0 until the first menu data arrives. */
    static float filled(int gauge, int capacity) {
        return Math.clamp((float) gauge / Math.max(1, capacity), 0, 1);
    }

    /** Returns the units that came in between two readings of the menu's count, which wraps. */
    static int intake(int countBefore, int countNow) {
        return Math.floorMod(countNow - countBefore, IncubatorMenu.INTAKE_COUNT_WRAP);
    }

    // The egg under the pointer.

    /** Returns whether the pointer has left the place of the press, so that the egg follows it. */
    static boolean drag(double pressX, double pressY, double mouseX, double mouseY) {
        return Math.hypot(mouseX - pressX, mouseY - pressY) > DRAG_PIXELS;
    }

    static boolean overPane(int px, int py) {
        return px >= 0 && px < PANE_WIDTH && py >= 0 && py < PANE_HEIGHT;
    }

    /**
     * Returns the pane x at which the cue draws its centre: the pointer, but the whole square stays
     * in the pane. Only the drawing uses it; the egg goes to the pointer itself.
     */
    static int cueX(int px) {
        return Math.clamp(px, MARKER_HALF, PANE_WIDTH - MARKER_HALF);
    }

    /** Returns the pane y at which the cue draws its centre, as {@link #cueX}. */
    static int cueY(int py) {
        return Math.clamp(py, MARKER_HALF, PANE_HEIGHT - MARKER_HALF);
    }

    /**
     * Returns whether a cue's check or cross would touch the plant matter number at its usual place
     * right of the square. All values are in the same pixels.
     *
     * @param markX the left edge of the mark
     * @param markY the top edge of the mark
     * @param markSize the width and the height of the mark
     * @param textX the left edge of the number
     * @param textY the top edge of the number
     * @param textWidth the width of the number
     */
    static boolean markTouchesUnits(
            int markX, int markY, int markSize, int textX, int textY, int textWidth) {
        return markX <= textX + textWidth
                && markX + markSize >= textX
                && markY <= textY + UNITS_HEIGHT
                && markY + markSize >= textY;
    }

    /**
     * Returns the square under a held or dragged egg and the chip that says the same. It makes no
     * object, because the screen asks in each frame.
     *
     * @param held what the player has on the cursor
     * @param dragging whether the player drags an egg of the bed; the cursor is empty then
     * @param overPane whether the pointer is over the bed pane
     * @param usable whether an egg's marker can have its centre at the pointer
     * @param fits whether the egg fits between the other eggs there
     * @param placesTaken the egg places with a stack
     */
    static Answer answer(
            IncubatorState state,
            Held held,
            boolean dragging,
            boolean overPane,
            boolean usable,
            boolean fits,
            int placesTaken) {
        boolean hasRoom = usable && fits;
        if (dragging) {
            // A dragged egg has its place already, so a full bed does not stop it.
            return overPane && !hasRoom
                    ? Answer.of(Cue.FULL, Chip.NO_ROOM)
                    : Answer.of(overPane ? Cue.OK : Cue.NONE, chip(state));
        }
        return switch (held) {
            case NOTHING -> Answer.of(Cue.NONE, chip(state));
            case CAN_INCUBATE -> {
                if (placesTaken >= EGG_PLACES) {
                    yield refusal(overPane, Chip.BED_FULL);
                }
                yield overPane && !hasRoom
                        ? Answer.of(Cue.FULL, Chip.NO_ROOM)
                        : Answer.of(overPane ? Cue.OK : Cue.NONE, Chip.PLACE_EGG);
            }
            case ALREADY_INCUBATED -> refusal(overPane, Chip.ALREADY_INCUBATED);
            case DEAD -> refusal(overPane, Chip.DEAD_EGG);
            case UNKNOWN -> refusal(overPane, Chip.UNKNOWN_EGG);
        };
    }

    private static Answer refusal(boolean overPane, Chip reason) {
        return Answer.of(overPane ? Cue.FULL : Cue.NONE, reason);
    }

    // The chip and the messages.

    private static Chip chip(IncubatorState state) {
        return switch (state) {
            case EMPTY -> Chip.EMPTY;
            case ADD_EGG -> Chip.ADD_EGG;
            case INCUBATING -> Chip.INCUBATING;
            case NO_PLANT_MATTER -> Chip.NO_PLANT_MATTER;
            case NO_POWER -> Chip.NO_POWER;
            case EGG_DIED -> Chip.EGG_DIED;
            case DONE -> Chip.DONE;
        };
    }

    /** Returns the message of a place whose egg got ready or died since the last look, or null. */
    private static @Nullable Message eggMessage(EggKind before, EggKind now) {
        if (before == now) {
            return null;
        }
        return switch (now) {
            case READY -> EGG_READY;
            case DEAD -> EGG_DIED;
            case NONE, INCUBATING -> null;
        };
    }

    // The texts.

    static TimeText timeText(int ticksDone, int runTicks) {
        int left = secondsLeft(ticksDone, runTicks);
        return new TimeText(
                percent(ticksDone, runTicks), left / SECONDS_PER_MINUTE, left % SECONDS_PER_MINUTE);
    }

    private static int secondsLeft(int ticksDone, int runTicks) {
        return Math.ceilDiv(Math.max(0, runTicks - ticksDone), TICKS_PER_SECOND);
    }

    private static int percent(int ticksDone, int runTicks) {
        return runTicks == 0
                ? 0
                : (int) Math.min(FULL_PERCENT, (long) ticksDone * FULL_PERCENT / runTicks);
    }

    static UpgradeText emptyBulbText() {
        return new UpgradeText(KEY + "tooltip.bulb.empty", null);
    }

    /** Returns null until the server's clock has given the incubation time. */
    static @Nullable UpgradeText bulbText(int runTicks) {
        if (runTicks == 0) {
            return null;
        }
        String minutes =
                BigDecimal.valueOf(runTicks)
                        .divide(BigDecimal.valueOf(TICKS_PER_MINUTE), 3, RoundingMode.HALF_UP)
                        .stripTrailingZeros()
                        .toPlainString();
        return new UpgradeText(KEY + "tooltip.bulb.installed", minutes);
    }

    static UpgradeText emptyContainerText() {
        return new UpgradeText(KEY + "tooltip.container.empty", null);
    }

    /** Returns null until the first menu data has given the limit. */
    static @Nullable UpgradeText containerText(int capacity) {
        return capacity == 0
                ? null
                : new UpgradeText(KEY + "tooltip.container.installed", Integer.toString(capacity));
    }

    enum Look {
        OK,
        WARN,
        RUN,
        FAULT
    }

    /** What the status chip can say. */
    enum Chip {
        EMPTY(KEY + "chip.empty", Look.OK),
        ADD_EGG(KEY + "chip.add_egg", Look.WARN),
        INCUBATING(KEY + "chip.incubating", Look.RUN),
        DONE(KEY + "chip.done", Look.OK),
        NO_PLANT_MATTER(MachineIssue.NO_PLANT_MATTER.translationKey(), Look.WARN),
        NO_POWER(MachineIssue.NO_POWER.translationKey(), Look.FAULT),
        EGG_DIED(KEY + "chip.egg_died", Look.FAULT),
        PLACE_EGG(KEY + "chip.place_egg", Look.OK),
        BED_FULL(KEY + "chip.bed_full", Look.WARN),
        NO_ROOM(KEY + "chip.no_room", Look.WARN),
        ALREADY_INCUBATED(KEY + "chip.already_incubated", Look.FAULT),
        DEAD_EGG(KEY + "chip.dead_egg", Look.FAULT),
        UNKNOWN_EGG(KEY + "chip.unknown_egg", Look.FAULT);

        private final String key;
        private final Look look;

        Chip(String key, Look look) {
            this.key = key;
            this.look = look;
        }

        /** Returns the full translation key. */
        String key() {
            return key;
        }

        Look look() {
            return look;
        }
    }

    /** What the player has on the cursor. */
    enum Held {
        /** No egg. */
        NOTHING,
        /** An unincubated egg that the bed takes. */
        CAN_INCUBATE,
        /** An incubated egg. */
        ALREADY_INCUBATED,
        /** A Cracked Artificial Egg. */
        DEAD,
        /** An unincubated egg with no valid genome or of an unknown species. */
        UNKNOWN
    }

    /** The square under a held or dragged egg. */
    enum Cue {
        /** The egg can go here. */
        OK,
        /** The egg cannot go here. */
        FULL,
        /** The pointer is not over the bed. */
        NONE
    }

    /** The square and the chip of one moment. There is one object for each pair. */
    record Answer(Cue cue, Chip chip) {
        private static final Map<Cue, Map<Chip, Answer>> ANSWERS = all();

        private static Map<Cue, Map<Chip, Answer>> all() {
            Map<Cue, Map<Chip, Answer>> answers = new EnumMap<>(Cue.class);
            for (Cue cue : Cue.values()) {
                Map<Chip, Answer> ofCue = new EnumMap<>(Chip.class);
                for (Chip chip : Chip.values()) {
                    ofCue.put(chip, new Answer(cue, chip));
                }
                answers.put(cue, ofCue);
            }
            return answers;
        }

        private static Answer of(Cue cue, Chip chip) {
            return ANSWERS.get(cue).get(chip);
        }
    }

    /**
     * How far one egg is.
     *
     * @param percent whole percent of the incubation that is done
     * @param minutes whole minutes left
     * @param seconds seconds left after the minutes, rounded up
     */
    record TimeText(int percent, int minutes, int seconds) {
        /** Returns the time left as the ticks of whole seconds. */
        int ticksLeft() {
            return (minutes * SECONDS_PER_MINUTE + seconds) * TICKS_PER_SECOND;
        }

        /** Returns whether this text is still right. It makes no object. */
        boolean matches(int ticksDone, int runTicks) {
            return minutes * SECONDS_PER_MINUTE + seconds == secondsLeft(ticksDone, runTicks)
                    && percent == IncubatorScreenRules.percent(ticksDone, runTicks);
        }
    }

    /**
     * The effect of an upgrade slot.
     *
     * @param key the translation key for the empty slot or the installed upgrade
     * @param value the minutes of a bulb or the limit of a container, null for an empty slot
     */
    record UpgradeText(String key, @Nullable String value) {}

    /**
     * A message to show now.
     *
     * @param key the full translation key
     * @param units the plant matter that came in, or 0 for a message about an egg
     */
    record Message(String key, Look look, int units) {}

    /**
     * The messages that wait for each other, the eggs first. The state of the machine is no part of
     * it, so an egg message comes under a fault too. Client thread only.
     */
    static final class MessageQueue {
        /** What each place showed at the last look, null before the first one. */
        private final @Nullable EggKind[] kinds = new EggKind[EGG_PLACES];

        private final Queue<Message> eggs = new ArrayDeque<>(EGG_PLACES);
        private int units;

        /** The units of the last message that are still to come in. */
        private int announced;

        private boolean eggShows;

        /** Looks at an egg place. The first look gives no message. */
        void look(int place, EggKind now) {
            EggKind before = kinds[place];
            kinds[place] = now;
            Message news = before == null ? null : eggMessage(before, now);
            if (news != null) {
                eggs.add(news);
            }
        }

        /**
         * Forgets what the places showed, so that the next look gives no message. What became of
         * the eggs while the Incubator was away is no news of now.
         */
        void forgetEggs() {
            Arrays.fill(kinds, null);
        }

        /**
         * Adds plant matter that came in. A stack goes in unit by unit and gives one message, which
         * names all of it at the first unit.
         *
         * @param added the units that came in, or 0
         * @param toCome the units in the slot that still fit
         */
        void addUnits(int added, int toCome) {
            if (added > announced) {
                units += added - announced + toCome;
                announced = toCome;
            } else {
                // The slot can lose items that the message named.
                announced = Math.min(announced - added, toCome);
            }
        }

        /**
         * Takes the next message. An egg message stays for its full time; a plant matter message
         * gives way to the next message at once.
         *
         * @param showing whether the message before is still on the screen
         * @return the message to show in its place, or null for none
         */
        @Nullable
        Message next(boolean showing) {
            if (eggShows && showing) {
                return null;
            }
            Message egg = eggs.poll();
            eggShows = egg != null;
            if (eggShows || units == 0) {
                return egg;
            }
            Message plants = new Message(KEY + "message.plant_matter", Look.OK, units);
            units = 0;
            return plants;
        }
    }

    /** The rule that {@link SpotCheck} asks, in the pixels of the model's nest. */
    @FunctionalInterface
    interface SpotRule {
        /** Returns whether an egg of this model fits here between the first {@code count} eggs. */
        boolean fits(float x, float z, int shape, EggSpot[] others, int count);
    }

    /**
     * Whether an egg fits at the pointer. It keeps its last answer: the scan runs only when the
     * place, the egg, the bed or the move of the arm changed, not in each frame. Client thread
     * only.
     */
    static final class SpotCheck {
        private static final int NOT_ASKED = Integer.MIN_VALUE;

        private final SpotRule rule;
        private final EggSpot[] bed = new EggSpot[ArmClearance.MOST_EGGS];

        /** The eggs that lie in {@link #bed}. The way of the egg that the arm swings follows. */
        private int eggs;

        private ArmEvent move = ArmEvent.AT_REST;
        private int movedPlace;
        private int px = NOT_ASKED;
        private int py;
        private int shape;
        private boolean fits;

        SpotCheck(SpotRule rule) {
            this.rule = rule;
        }

        /**
         * Returns what the server says to an egg at this place of the pane. An egg that the arm
         * swings to a new direction takes the room of its whole way until the end of its turn.
         *
         * @param shape the index of the egg's model, or below 0 for an egg that the bed refuses
         * @param others the spots of the eggs that stay on the bed, with no gap
         * @param count the number of these spots; a full bed has no room
         * @param move the move of the arm
         * @param movedPlace the place of the egg that the player drags, whose way is free, or -1
         */
        boolean fits(
                int px,
                int py,
                int shape,
                EggSpot[] others,
                int count,
                ArmEvent move,
                int movedPlace) {
            if (changed(px, py, shape, others, count, move, movedPlace)) {
                fits = shape >= 0 && count < EGG_PLACES && scan();
            }
            return fits;
        }

        private boolean scan() {
            int taken = move.place() == movedPlace ? eggs : move.addWay(bed, eggs);
            return rule.fits(IncubatorRules.nestX(px), IncubatorRules.nestZ(py), shape, bed, taken);
        }

        /** Remembers the question and returns whether it differs from the last one. */
        private boolean changed(
                int px,
                int py,
                int shape,
                EggSpot[] others,
                int count,
                ArmEvent move,
                int movedPlace) {
            if (this.px == px
                    && this.py == py
                    && this.shape == shape
                    && this.movedPlace == movedPlace
                    && this.move.equals(move)
                    && Arrays.equals(bed, 0, eggs, others, 0, count)) {
                return false;
            }
            this.px = px;
            this.py = py;
            this.shape = shape;
            this.move = move;
            this.movedPlace = movedPlace;
            System.arraycopy(others, 0, bed, 0, count);
            eggs = count;
            return true;
        }
    }
}
