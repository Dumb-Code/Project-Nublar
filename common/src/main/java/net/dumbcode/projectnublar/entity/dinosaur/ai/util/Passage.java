package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Who goes first where two bodies meet and only one fits (F2.2, rule 8). In game two dinosaurs that
 * meet head on in a lane settle it once: the one inside goes on, the other one waits or backs out.
 *
 * <p>Each animal has one of these for its own order. It keeps the {@link Meeting meetings} that
 * were settled in it, and both animals hold the same meeting: so they never disagree, however their
 * needs change on the way and wherever in the passage they touch again. A new order of either one
 * settles anew, and so do the same two after the passage was clear ({@link Meeting#noteClear}). Two
 * that got past each other settle anew at each other passage ({@link Meeting#notePlaces}).
 *
 * <p>Plain logic, for the game thread only.
 */
final class Passage {
    /** A meeting ends after so many ticks in which nobody gets on: 5 seconds (design, a guess). */
    static final int END_TICKS = 100;

    /** The number of no order: a player, or an animal that rests. */
    static final int NO_ORDER = 0;

    private final List<Meeting> meetings = new ArrayList<>();

    /** What a body does at a passage. */
    enum Turn {
        /** It goes first. */
        GO,
        /** It stands and waits for the other one. */
        WAIT,
        /** It leaves the passage backward for the other one. */
        BACK_OUT,
        /** The meeting is over and nobody got on: it looks for another way, or ends its order. */
        END
    }

    /**
     * One of the two bodies, as it is when they meet.
     *
     * @param id its entity id
     * @param order the number of its order ({@link OrderProgress#order}), or {@link #NO_ORDER}
     * @param isInside whether its trunk is inside the passage
     * @param leastShare the lowest share of its hunger, thirst and stamina bars, from 0 to 1
     * @param kilograms its mass
     * @param place where it stands
     */
    record Side(
            int id, int order, boolean isInside, double leastShare, double kilograms, Vec3 place) {
        /** The one that goes first comes first. */
        private static final Comparator<Side> FIRST =
                Comparator.comparing((Side side) -> !side.isInside)
                        .thenComparingDouble(Side::leastShare)
                        .thenComparing(Comparator.comparingDouble(Side::kilograms).reversed())
                        .thenComparingInt(Side::id);

        /** Returns the same body, inside the passage or not. */
        Side at(boolean isInside) {
            return new Side(
                    this.id, this.order, isInside, this.leastShare, this.kilograms, this.place);
        }

        private boolean goesBefore(Side other) {
            return FIRST.compare(this, other) < 0;
        }
    }

    /**
     * Settles who goes first at a place, or returns what was settled before: the meeting with this
     * other animal that still lasts, at whatever place. Where a meeting of the same two in the same
     * orders came to its end, or where they got past each other, it is never settled again.
     *
     * @param place the cell in which the two meet
     * @param self the animal of this object, which has an order
     * @param other the body in its way
     * @param ofOther the passages of the other animal, or null for a body that has none
     * @param now the game time
     */
    Meeting settle(BlockPos place, Side self, Side other, @Nullable Passage ofOther, long now) {
        Meeting known = this.known(place, self, other, now);
        if (known != null) {
            return known;
        }
        Meeting settled = new Meeting(place.immutable(), self, other, now);
        this.meetings.add(settled);
        if (ofOther != null) {
            ofOther.meetings.add(settled);
        }
        return settled;
    }

    /**
     * Returns what was settled before, as {@link #settle} would; null for nothing. It does not read
     * which of the two is inside.
     */
    @Nullable
    Meeting known(BlockPos place, Side self, Side other, long now) {
        this.forgetOld(self);
        Meeting known = this.find(place, other, now);
        if (known != null && !known.isOver(now)) {
            known.goOnAt(place, self, other, now);
        }
        return known;
    }

    /** Returns the meetings of this animal, also those of its last order. */
    List<Meeting> meetings() {
        return this.meetings;
    }

    /**
     * Tells each meeting of this animal that it gets on in this tick ({@link Meeting#noteWay}).
     *
     * @param now the game time
     */
    void noteWay(long now) {
        for (Meeting meeting : this.meetings) {
            meeting.noteWay(now);
        }
    }

    private void forgetOld(Side self) {
        this.meetings.removeIf(meeting -> meeting.isClear || !meeting.isInOrderOf(self));
    }

    private @Nullable Meeting find(BlockPos place, Side other, long now) {
        for (Meeting meeting : this.meetings) {
            boolean lasts = !meeting.isPassed && !meeting.isOver(now);
            if (meeting.isInOrderOf(other) && (lasts || meeting.isAt(place))) {
                return meeting;
            }
        }
        return null;
    }

    /** One meeting of two bodies at one place. Both hold this object. */
    static final class Meeting {
        /** The cell in which the two met last. */
        private BlockPos place;

        private final Side first;
        private final Side second;

        /** The way from the first one to the second one when they met, in blocks. */
        private double wayX;

        private double wayZ;

        /** Where they were between each other when they had changed sides; null before that. */
        private @Nullable Vec3 crossing;

        /** The last tick in which one of the two got on. */
        private long lastWayTime;

        private boolean isClear;
        private boolean isPassed;

        private Meeting(BlockPos place, Side one, Side other, long now) {
            this.place = place;
            boolean isOneFirst = one.goesBefore(other);
            this.first = isOneFirst ? one : other;
            this.second = isOneFirst ? other : one;
            this.lastWayTime = now;
            this.noteWayBetween(this.first.place, this.second.place);
        }

        private void noteWayBetween(Vec3 firstPlace, Vec3 secondPlace) {
            this.wayX = secondPlace.x - firstPlace.x;
            this.wayZ = secondPlace.z - firstPlace.z;
            this.crossing = null;
        }

        /**
         * Returns what one of the two does now.
         *
         * @param id its entity id
         * @param hasWayBack whether its whole way back to a place where both fit is free
         * @param now the game time
         * @throws IllegalArgumentException for a body that is not in this meeting
         */
        Turn turnOf(int id, boolean hasWayBack, long now) {
            Side self = this.sideOf(id);
            if (this.isOver(now)) {
                return Turn.END;
            }
            Side other = self == this.first ? this.second : this.first;
            if (other.order == NO_ORDER) {
                // It stands where it is, so a way back gives room to nobody.
                return Turn.WAIT;
            }
            if (self == this.first) {
                return Turn.GO;
            }
            return hasWayBack ? Turn.BACK_OUT : Turn.WAIT;
        }

        /**
         * Tells that one of the two gets on in this tick by its own power, forward or on its way
         * back. Call it in each such tick of the order, also away from the place.
         *
         * @param now the game time
         */
        void noteWay(long now) {
            if (!this.isOver(now)) {
                this.lastWayTime = now;
            }
        }

        /**
         * Tells that the passage is clear: the one that yields stands at its exit, where both fit.
         * Nobody asks this meeting after that.
         */
        void noteClear() {
            this.isClear = true;
        }

        /**
         * Tells where the two are now. They are past each other as soon as they have changed sides
         * and both have left the place where they did, whichever way they look by then. What they
         * settled counts at that place only from now on. A meeting that is over stays over.
         *
         * @param id the entity id of one of the two
         * @param at where that one is
         * @param room so far from the place it has left it, in blocks
         * @param otherAt where the other one is
         * @param otherRoom so far from the place the other one has left it, in blocks
         * @param now the game time
         */
        void notePlaces(int id, Vec3 at, double room, Vec3 otherAt, double otherRoom, long now) {
            if (this.isPassed || this.isOver(now)) {
                return;
            }
            double along = (otherAt.x - at.x) * this.wayX + (otherAt.z - at.z) * this.wayZ;
            if (this.sideOf(id) == this.first ? along >= 0 : along <= 0) {
                this.crossing = null;
                return;
            }
            if (this.crossing == null) {
                this.crossing = at.lerp(otherAt, 0.5);
            }
            if (this.hasLeft(at, room) && this.hasLeft(otherAt, otherRoom)) {
                this.isPassed = true;
                this.place = BlockPos.containing(this.crossing);
            }
        }

        private boolean hasLeft(Vec3 at, double room) {
            return at.subtract(this.crossing).horizontalDistance() >= room;
        }

        /** The two meet here. When they were past each other before, their time begins again. */
        private void goOnAt(BlockPos cell, Side self, Side other, long now) {
            this.place = cell.immutable();
            if (this.isPassed) {
                this.isPassed = false;
                this.lastWayTime = now;
                boolean isSelfFirst = this.first.id == self.id;
                this.noteWayBetween(
                        isSelfFirst ? self.place : other.place,
                        isSelfFirst ? other.place : self.place);
            }
        }

        /** Returns the entity id of the other one of the two. */
        int otherThan(int id) {
            return this.first.id == id ? this.second.id : this.first.id;
        }

        /**
         * Returns whether neither of the two got on for {@value #END_TICKS} ticks, one after the
         * other. A meeting that is over stays over. For two that are past each other no time runs.
         *
         * @param now the game time
         */
        boolean isOver(long now) {
            return !this.isPassed && now - this.lastWayTime >= END_TICKS;
        }

        /** Whether a cell is the one of this meeting, or one of those that a new way avoids. */
        private boolean isAt(BlockPos cell) {
            return this.place.distChessboard(cell) <= 1;
        }

        private boolean isInOrderOf(Side side) {
            return (this.first.id == side.id && this.first.order == side.order)
                    || (this.second.id == side.id && this.second.order == side.order);
        }

        private Side sideOf(int id) {
            if (this.first.id == id) {
                return this.first;
            }
            if (this.second.id == id) {
                return this.second;
            }
            throw new IllegalArgumentException(
                    "Entity " + id + " is not in the meeting at " + this.place.toShortString());
        }
    }
}
