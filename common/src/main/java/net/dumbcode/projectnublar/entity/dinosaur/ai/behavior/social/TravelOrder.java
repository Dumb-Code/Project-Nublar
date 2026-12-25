package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoublePredicate;
import java.util.function.DoubleUnaryOperator;

/**
 * The travel order of a herd and the formation that comes from it (spec "Travel", lead decision 1, plan review
 * decision 9, F2.2). Followers are ordered nearest-first at the journey start, and a member that joins or loads
 * later is added at the end. The order is cut into bands ({@link Band}); a herd at or below the limit of its
 * species is one band.
 * <p>
 * <b>Slots.</b> Rows lie along the trail behind the leader; row r of a band (0 = right behind its lead animal)
 * holds at most {@code FIRST_ROW + r} animals, never more than {@link #MAX_LANES} and never more than the ground
 * allows there: a wedge in open ground that narrows to 1-3 abreast and to single file in gaps. The step from row
 * to row (the pitch) and the gap between two lanes are two values, and each animal counts with its own size
 * ({@link Size}). Open ground: the chest of an animal lies behind the tail tip of the one ahead, and the lanes are
 * {@link #openSpacing} apart. Tight ground: the trunks just keep their distance, and the lanes are
 * {@link #tightSpacing} apart. Every follower has its own (arc, lane offset).
 * <p>
 * <b>Bands.</b> On a relaxed journey in open ground the bands walk with free ground between them. A band whose
 * place on the trail has no room for three lanes closes up: no gap, tight pitch. On an urgent trip all do.
 * <p>
 * A follower steers to a look-ahead point on the trail at a speed from its arc gap. No entity and no level: the
 * animals come in through {@link Members}. Game thread only.
 */
final class TravelOrder {

    /** Followers in the row nearest the leader; each row behind holds one more, up to {@link #MAX_LANES}. */
    static final int FIRST_ROW = 2;
    static final int MAX_LANES = 3;
    /** In open ground, lanes are this much farther apart than the hard minimum (the personal space): 3.8 for Gallimimus. */
    static final double OPEN_MARGIN = 2.0D;
    /** In tight ground, lanes are this much farther apart than the personal space (2.8 for Gallimimus), so neighbours are not on the mask limit. */
    static final double TIGHT_MARGIN = 1.0D;
    /** In tight ground, the chest of a follower is this far behind the hip of the animal ahead: 0.1 past the least gap of two trunks in open ground. */
    static final double TRUNK_MARGIN = 1.1D;
    /**
     * Lanes per row come from the tightest side room within this many blocks of the row's arc, so they do not
     * flicker between trail points.
     */
    static final double ROW_ROOM_WINDOW = 2.0D;
    /** The place of a band lead on the trail is looked for this far either side of its last one. */
    private static final double PROJECT_WINDOW = 12D;
    /** A band lead farther than this from the trail walks beside it: its band goes on without it. */
    private static final double BESIDE_TRAIL = 12D;
    /** The place of the leader in {@link Rows}: it is not in the order. */
    private static final int LEADER = -1;
    /** A follower steers to the trail point this far ahead of its own projection (spec: 3). */
    static final double LOOK_AHEAD = 3.0D;
    /** The lane offset is clamped by the side room up to this far past the look-ahead point: about one turning radius. */
    static final double ROOM_AHEAD = 4.0D;
    /** The side room up to this far past a slot holds the lane of the animal that stands in it ({@link #slot}). */
    static final double SLOT_ROOM_AHEAD = LOOK_AHEAD + ROOM_AHEAD;
    /**
     * The goal of a fallback path lies at most this far ahead of the member (start value), a little less than a path
     * search reaches: about 43 blocks. A path to a farther goal ends on the way, in the lane of the mates.
     */
    static final double FALLBACK_REACH = 38.0D;
    /** At this arc gap (target minus own arc; negative = ahead of the target) a follower stands. */
    static final double AHEAD_GAP = -0.5D;
    /** Two that are nearer to each other than this along the way keep their places in the order. */
    static final double CLEARLY_AHEAD = 1.0D;
    /** At this arc gap and beyond a follower walks at {@link #CATCH_UP_SPEED}. */
    static final double BEHIND_GAP = 3.0D;
    /**
     * The old build's catch-up and regroup modifier: 0.198 blocks per tick ({@link GroundSpeed}), 2.25 times
     * the leader's journey ground speed at {@link JourneyPolicy#JOURNEY_SPEED}.
     */
    static final double CATCH_UP_SPEED = 1.2D;
    /** At the end of a journey a member that is at most this far behind its slot goes straight to it. */
    static final double CLOSE_UP_RANGE = 4.0D;
    /** See {@link #shouldChangeSlots}. */
    static final double CHANGE_GAIN = 1.0D;
    /** A member this near to its slot late in the close-up does not give it away ({@link #mayChangeSlots}). */
    static final double AT_SLOT_BLOCKS = 1.5D;
    /** See {@link #closesHole}; in square blocks (start value). */
    static final double HOLE_GAIN = 4.0D;
    /** Two lanes need side room of this fraction of the spacing (half a spacing: a pair sits one spacing apart, so each is half a spacing off the centre). */
    static final double TWO_LANE_ROOM = 0.5D;

    /** How the whole herd walks, whatever the ground is. */
    enum Form {
        /** The ground decides for each row and each band. */
        BY_GROUND,
        /** An urgent trip: the bands of a large herd close up. A herd that is one band walks as {@link #BY_GROUND}. */
        URGENT,
        /** The rows are tight everywhere, and the bands keep their gap (the switch of the debug stick). */
        TIGHT_ROWS,
        /** One formation, for a herd of any size: tight rows and no gap between bands. */
        CLOSED
    }

    /** What the formation asks about the members. {@link DinoGroup} gives the live one, a unit test its own. */
    interface Members {

        /** Whether the member is alive and loaded. */
        boolean isPresent(UUID member);

        /**
         * The size of a present member.
         *
         * @param last what this gave before for the same place of the order; the same object comes back while the
         *     size is the same
         */
        Size sizeOf(UUID member, @Nullable Size last);

        /** Whether a present member walks with the herd now. If not, its band goes on without it. */
        boolean walksAlong(UUID member);

        double x(UUID member);

        double z(UUID member);
    }

    /**
     * The lengths of one animal that give it its place, in blocks, at its own size.
     *
     * @param spine the reaches of an adult of its species
     * @param sizeRatio its size against that adult
     * @param width the width that counts for the distance between two animals
     * @param openPitch the row step in open ground that the species names, for an adult; NaN for none
     * @param tightPitch the same in tight ground
     */
    record Size(BodySpine spine, double sizeRatio, double width, double openPitch, double tightPitch) {

        double chest() {
            return this.spine.chestReach() * this.sizeRatio;
        }

        double hip() {
            return this.spine.hipReach() * this.sizeRatio;
        }

        double tail() {
            return this.spine.tailReach() * this.sizeRatio;
        }
    }

    /** A follower's steering target and wanted speed modifier. */
    record Target(double x, double y, double z, double speed) {
    }

    private final HerdRoster roster;
    private final LeaderTrail trail;

    /** The followers of all bands, one band behind the other. */
    private final List<UUID> order = new ArrayList<>();
    private final List<UUID> orderView = Collections.unmodifiableList(this.order);
    /** The place of each follower in the order. */
    private final Object2IntOpenHashMap<UUID> places = new Object2IntOpenHashMap<>();
    private final List<Band> bands = new ArrayList<>();
    private Band.Rule rule = Band.Rule.ONE_BAND;
    /** The order is cut into bands by the rule. */
    private boolean isCut;
    /** {@link HerdRoster#version} when the order was last compared with the members. */
    private int comparedVersion;
    /** The order was compared with the members since it was made. A list that somebody gives can lack some of them. */
    private boolean isCompared;

    private final Rows rows = new Rows(this::roomAt);
    private long layoutTick = DinoGroup.UNSET;
    /** The trail head arc the latest layout was laid from; NaN when the layout has no slots. */
    private double layoutHeadArc = Double.NaN;
    /** The side room so far ahead of a row counts for its lanes, in blocks ({@link #refresh}). */
    private double roomAhead = ROW_ROOM_WINDOW;
    /** The rows that {@link #columnBlocks} lays: nobody walks to them. */
    private final Rows settledRows = new Rows(arc -> roomAt(arc, SLOT_ROOM_AHEAD));

    private long evaluationTick = DinoGroup.UNSET;
    private int evaluations;

    /**
     * Makes the travel order of a herd.
     *
     * @param roster the herd's members and leader
     * @param trail the trail of the herd's leader, which all bands walk
     */
    TravelOrder(HerdRoster roster, LeaderTrail trail) {
        this.roster = roster;
        this.trail = trail;
        this.places.defaultReturnValue(-1);
    }

    // The order.

    /** The followers in travel order, read-only. */
    List<UUID> followers() {
        return this.orderView;
    }

    /** Compares the order with the members again at the next layout: one is present now, or is not any more. */
    void compareAgain() {
        this.isCompared = false;
    }

    /** Whether the members changed since the order was last compared with them. */
    private boolean isBehindRoster() {
        return !this.isCompared || this.comparedVersion != this.roster.version();
    }

    /**
     * Sets the order anew (followers nearest-first); the leader and non-members are skipped. A member that the list
     * lacks comes at the end with the next layout: one that joined or loaded after the snapshot of the tick from which
     * the list was made.
     */
    void set(List<UUID> followers) {
        this.order.clear();
        this.places.clear();
        for (UUID member : followers) {
            if (this.roster.contains(member) && !this.roster.isLeader(member) && !this.places.containsKey(member)) {
                this.places.put(member, this.order.size());
                this.order.add(member);
            }
        }
        this.isCompared = false;
        this.isCut = false;
        dropLayout();
    }

    /**
     * Two followers change their places in the order, and with them their slots, from this tick on. In single file
     * nobody can overtake: when a member stands behind one whose place comes after its own, each takes the place of
     * the other, and nobody has to pass.
     */
    void changePlaces(UUID a, UUID b) {
        int placeOfA = this.places.getInt(a);
        int placeOfB = this.places.getInt(b);
        if (placeOfA < 0 || placeOfB < 0) {
            return;
        }
        this.order.set(placeOfA, b);
        this.order.set(placeOfB, a);
        this.places.put(a, placeOfB);
        this.places.put(b, placeOfA);
        this.rows.changeSizes(placeOfA, placeOfB);
    }

    /**
     * Takes a member out of the order: those behind it in its band move up, the other bands stay. The others keep
     * their slots until the next {@link #refresh}. After a journey none comes, and the late members still go to them.
     */
    void remove(UUID member) {
        int place = this.places.removeInt(member);
        if (place < 0) {
            return;
        }
        this.order.remove(place);
        for (int i = place; i < this.order.size(); i++) {
            this.places.put(this.order.get(i), i);
        }
        for (Band band : this.bands) {
            band.removePlace(place);
        }
        // The first band keeps its place in the list: its lead animal is the herd leader.
        for (int b = this.bands.size() - 1; b > 0; b--) {
            if (this.bands.get(b).count() == 0) {
                this.bands.remove(b);
            }
        }
        this.rows.removePlace(place);
    }

    /** Forgets the latest layout: no member has a slot until the next {@link #refresh}. */
    void dropLayout() {
        this.layoutTick = DinoGroup.UNSET;
    }

    /** Who goes first (spec "Who yields"): the leader 0, then the travel order from 1, others last. */
    int rank(UUID member) {
        if (this.roster.isLeader(member)) {
            return 0;
        }
        int place = this.places.getInt(member);
        return place < 0 ? Integer.MAX_VALUE : place + 1;
    }

    /** Whether the member leads a band behind the first one. */
    boolean leadsBand(UUID member) {
        int band = bandOf(member);
        return band > 0 && this.places.getInt(member) == this.bands.get(band).end() - this.bands.get(band).count();
    }

    /** How many bands the order is cut into; 0 before the first layout. */
    int bandCount() {
        return this.isCut ? this.bands.size() : 0;
    }

    /** The number of the band of a member, 0 for the leader's; -1 for a member that is in none. */
    int bandOf(UUID member) {
        if (!this.isCut) {
            return -1;
        }
        if (this.roster.isLeader(member)) {
            return 0;
        }
        int place = this.places.getInt(member);
        for (int b = 0; place >= 0 && b < this.bands.size(); b++) {
            if (place < this.bands.get(b).end()) {
                return b;
            }
        }
        return -1;
    }

    /**
     * Compares the order with the members: one that left or unloaded goes, and one that joined or loaded comes at
     * the end, into the last band, or into a new one when that is full.
     */
    private void takeInMembers(Band.Rule newRule, Members members) {
        if (!newRule.equals(this.rule)) {
            this.rule = newRule;
            this.isCut = false;
        }
        if (isBehindRoster()) {
            this.comparedVersion = this.roster.version();
            this.isCompared = true;
            boolean wasOneBand = this.bands.size() == 1;
            for (int i = this.order.size() - 1; i >= 0; i--) {
                UUID member = this.order.get(i);
                if (!this.roster.contains(member) || this.roster.isLeader(member) || !members.isPresent(member)) {
                    remove(member);
                }
            }
            addMissing(members);
            boolean isOneBand = this.rule.bandsOf(this.order.size() + 1) == 1;
            if (isOneBand != wasOneBand) {
                // The herd came over the limit of its species, or below it.
                this.isCut = false;
            }
        }
        if (!this.isCut) {
            cut();
        }
    }

    /** Adds the followers that the order lacks: of two that came in one tick, the one that joined later comes later. */
    private void addMissing(Members members) {
        List<UUID> missing = new ArrayList<>();
        for (UUID member : this.roster.memberIds()) {
            if (!this.places.containsKey(member) && !this.roster.isLeader(member) && members.isPresent(member)) {
                missing.add(member);
            }
        }
        missing.sort(Comparator.comparingInt(this.roster::indexOf));
        missing.forEach(this::addLast);
    }

    private void addLast(UUID member) {
        int place = this.order.size();
        this.places.put(member, place);
        this.order.add(member);
        if (!this.isCut) {
            return;
        }
        Band last = this.bands.getLast();
        boolean isOnly = this.bands.size() == 1;
        // The leader is an animal of the first band.
        int animals = last.count() + (isOnly ? 1 : 0);
        if (animals < (isOnly ? this.rule.limit() : this.rule.size())) {
            last.addLast();
        } else {
            this.bands.add(new Band(place, place + 1));
        }
    }

    private void cut() {
        this.isCut = true;
        this.bands.clear();
        int herd = this.order.size() + 1;
        int size = this.rule.bandsOf(herd) == 1 ? herd : this.rule.size();
        int first = 0;
        int end = Math.min(size - 1, this.order.size());
        this.bands.add(new Band(first, end));
        while (end < this.order.size()) {
            first = end;
            end = Math.min(first + size, this.order.size());
            this.bands.add(new Band(first, end));
        }
    }

    // The layout.

    /**
     * Gives each follower its slot of this tick, from the trail's head (the leader) back: once per tick, and once
     * more after a member came or left in it.
     *
     * @param now the game time
     * @param rule which herds of the species make bands
     * @param form how the whole herd walks
     * @param rowRoomAhead how far ahead of a row the side room counts for its lanes, in blocks: {@link
     *     #ROW_ROOM_WINDOW} on the way, and {@link #SLOT_ROOM_AHEAD} at the end, where each animal of the row has to
     *     stand in its own lane
     * @param members the live members
     */
    void refresh(long now, Band.Rule rule, Form form, double rowRoomAhead, Members members) {
        if (isLaidOut(now)) {
            return;
        }
        takeInMembers(rule, members);
        this.roomAhead = rowRoomAhead;
        this.layoutTick = now;
        this.layoutHeadArc = this.trail.headArc();
        this.rows.reserve(this.order.size());
        if (Double.isNaN(this.layoutHeadArc)) {
            this.rows.clear();
            return;
        }
        this.rows.start(this.layoutHeadArc, members.sizeOf(this.roster.storedLeader(), this.rows.leader));
        for (int i = 0; i < this.order.size(); i++) {
            this.rows.sizes[i] = members.sizeOf(this.order.get(i), this.rows.sizes[i]);
        }
        double column = 0D;
        for (int b = 0; b < this.bands.size(); b++) {
            column += layBand(this.bands.get(b), b == 0, form, members);
        }
        this.trail.holdColumn(Math.max(column, this.rows.singleFile(this.order.size())));
    }

    /** Whether the slots are those of this tick and of the members as they are now. */
    boolean isLaidOut(long now) {
        return this.layoutTick == now && !isBehindRoster();
    }

    /**
     * Lays one band behind the rows so far.
     *
     * @return the blocks that it adds to the column while each band lead is at its slot
     */
    private double layBand(Band band, boolean isLeadersBand, Form form, Members members) {
        double place = isLeadersBand ? this.layoutHeadArc : placeOfLead(band, members);
        boolean hasSetOff = isLeadersBand
                ? this.layoutHeadArc - band.depth() >= this.trail.tailArc()
                : band.slotArc() >= this.trail.tailArc();
        boolean isInBands = this.bands.size() > 1;
        double most = form == Form.CLOSED || isInBands && form == Form.URGENT ? 0D
                : isInBands && form == Form.BY_GROUND ? mostOpen(band, isLeadersBand, place) : 1D;
        band.settleOpenness(this.layoutTick, most, hasSetOff);
        double openness = form == Form.TIGHT_ROWS ? 0D : band.openness();

        int firstRow = band.first();
        double slot = this.layoutHeadArc;
        double added = 0D;
        if (!isLeadersBand) {
            slot = this.rows.layLead(firstRow, openness, this.rule.gapBlocks() * band.openness());
            added = this.rows.arc - slot;
            // Its band waits behind its slot while the lead animal is ahead of that, and goes on without one that
            // is away. Behind its slot, its real place counts: the band keeps its wedge and catches up as one body.
            this.rows.moveOn(firstRow, Double.isNaN(place) ? slot : Math.min(slot, place));
            firstRow++;
        }
        double reference = this.rows.arc;
        this.rows.lay(firstRow, band.end(), openness);
        double depth = reference - this.rows.arc;
        band.laidOut(slot, depth);
        return added + depth;
    }

    /** The place of a band lead on the trail, below the tail behind it; NaN while it does not walk along. */
    private double placeOfLead(Band band, Members members) {
        UUID lead = this.order.get(band.first());
        if (!members.walksAlong(lead)) {
            band.setLeadArc(Double.NaN);
            return Double.NaN;
        }
        double x = members.x(lead);
        double z = members.z(lead);
        double arc = this.trail.placeOf(x, z, band.leadArc(), PROJECT_WINDOW);
        band.setLeadArc(arc);
        LeaderTrail.TrailPoint point = this.trail.pointAt(arc);
        double beside = Math.hypot(point.x() - x, point.z() - z);
        return arc >= this.trail.tailArc() && beside > BESIDE_TRAIL ? Double.NaN : arc;
    }

    /**
     * How open a band may be, 0 to 1, by the ground from its lead animal to its last row and ahead of it. In a narrow
     * place, with room for fewer than three lanes, it is closed up: the herd is one formation there. It begins to
     * close {@link #catchUpWay} before that, and it opens again when its last row is behind it. So each slot of the
     * band moves on at the catch-up pace at most, the band comes through right behind the one ahead, and nobody runs.
     */
    private double mostOpen(Band band, boolean isLeadersBand, double place) {
        double lead = Double.isNaN(place) ? band.slotArc() : place;
        if (Double.isNaN(lead)) {
            // Its first layout: it comes right behind the rows so far.
            lead = this.rows.arc;
        }
        Size size = isLeadersBand ? this.rows.leader : this.rows.sizes[band.first()];
        double lanes = openSpacing(HerdSpacing.personalSpace(size.width(), size.width()));
        double nearest = lead + ROW_ROOM_WINDOW;
        if (isNarrow(lead - band.depth() - ROW_ROOM_WINDOW, nearest, lanes)) {
            return 0D;
        }
        double way = catchUpWay(this.rule.gapBlocks() + openPitch(size, size) - tightPitch(size, size));
        double last = Math.min(nearest + way, this.trail.headArc());
        for (double arc = nearest + LeaderTrail.SPACING; arc <= last; arc += LeaderTrail.SPACING) {
            if (isNarrow(arc, arc, lanes)) {
                return (arc - nearest) / way;
            }
        }
        return 1D;
    }

    /** Whether a part of the trail has a place with room for fewer than three lanes, or one whose room is unknown. */
    private boolean isNarrow(double from, double to, double spacing) {
        double room = Math.min(this.trail.minRoom(from, to, true), this.trail.minRoom(from, to, false));
        return lanes(room, spacing) < MAX_LANES;
    }

    /**
     * How far an animal walks at the catch-up pace until it has gained so many blocks on a herd that walks on at the
     * pace of its leader: 1.8 times the blocks. The ground speed goes with the square of the modifier ({@link
     * GroundSpeed}), so this holds for each species.
     */
    static double catchUpWay(double blocks) {
        double ratio = CATCH_UP_SPEED / JourneyPolicy.JOURNEY_SPEED;
        double timesFaster = ratio * ratio;
        return blocks * timesFaster / (timesFaster - 1);
    }

    /**
     * Side room on the tighter side near an arc: the tightest point from {@link #ROW_ROOM_WINDOW} behind it to
     * {@link #roomAhead} ahead of it. NaN when not measured (no point, or either side unknown anywhere there).
     */
    private double roomAt(double arc) {
        return roomAt(arc, this.roomAhead);
    }

    private double roomAt(double arc, double ahead) {
        return Math.min(this.trail.minRoom(arc - ROW_ROOM_WINDOW, arc + ahead, true),
                this.trail.minRoom(arc - ROW_ROOM_WINDOW, arc + ahead, false));
    }

    /**
     * How far the last row stands behind the leader once each band is at its slot: where the ground there is narrow,
     * the rows are cut and the herd is longer. The target arcs do not tell it: a band that is late has its slots
     * behind its lead animal. It lays the whole herd once more, so ask only while the answer counts.
     *
     * @return the blocks, by the leader's place in the latest layout; 0 while there is none
     */
    double columnBlocks() {
        if (this.layoutTick == DinoGroup.UNSET || Double.isNaN(this.layoutHeadArc)) {
            return 0D;
        }
        int followers = this.order.size();
        this.settledRows.reserve(followers);
        System.arraycopy(this.rows.sizes, 0, this.settledRows.sizes, 0, followers);
        this.settledRows.start(this.layoutHeadArc, this.rows.leader);
        for (Band band : this.bands) {
            int first = band.first();
            if (band != this.bands.getFirst()) {
                double leadArc = this.settledRows.layLead(first, band.openness(), this.rule.gapBlocks() * band.openness());
                this.settledRows.moveOn(first, leadArc);
                first++;
            }
            this.settledRows.lay(first, band.end(), band.openness());
        }
        return this.layoutHeadArc - this.settledRows.arc;
    }

    /** The member's target arc from the latest layout; NaN if it has none. */
    double targetArcOf(UUID member) {
        int place = placeInLayout(member);
        return place < 0 ? Double.NaN : this.rows.arcs[place];
    }

    /** The member's lane offset from the latest layout; NaN if it has none. */
    double laneOffsetOf(UUID member) {
        int place = placeInLayout(member);
        return place < 0 ? Double.NaN : this.rows.offsets[place];
    }

    /** See {@link DinoGroup#pitchOf}. */
    double pitchOf(UUID member) {
        int place = placeInLayout(member);
        return place < 0 ? Double.NaN : this.rows.pitches[place];
    }

    /** See {@link DinoGroup#opennessOf}. */
    double opennessOf(UUID member) {
        int place = placeInLayout(member);
        return place < 0 ? Double.NaN : this.rows.formOf(place);
    }

    /** The tight pitch between two members of the latest layout, the leader also; NaN when one is in no slot. */
    double tightPitchOf(UUID ahead, UUID follower) {
        int place = placeInLayout(follower);
        int placeAhead = this.roster.isLeader(ahead) ? LEADER : placeInLayout(ahead);
        if (place < 0 || placeAhead < 0 && placeAhead != LEADER || this.rows.leader == null) {
            return Double.NaN;
        }
        return tightPitch(this.rows.sizeAt(placeAhead), this.rows.sizes[place]);
    }

    private int placeInLayout(UUID member) {
        return this.layoutTick == DinoGroup.UNSET ? -1 : this.places.getInt(member);
    }

    /** See {@link DinoGroup#slotDistanceOf}. */
    double slotDistanceOf(UUID member) {
        int place = placeInLayout(member);
        return place < 0 ? Double.NaN : Math.hypot(this.layoutHeadArc - this.rows.arcs[place], this.rows.offsets[place]);
    }

    /** Horizontal distance from (x, z), the member's place, to its slot of the latest layout ({@link DinoGroup#blocksFromSlot}). */
    double blocksFromSlot(UUID member, double x, double z) {
        double arc = targetArcOf(member);
        // A slot behind the tail is not on the trail: the clamped tail point would be a false slot.
        if (Double.isNaN(arc) || this.trail.size() == 0 || arc < this.trail.tailArc()) {
            return Double.NaN;
        }
        Target slot = slot(this.trail, arc, laneOffsetOf(member));
        return slot == null ? Double.NaN : Math.hypot(slot.x() - x, slot.z() - z);
    }

    /**
     * Whether one more context-steering evaluation fits this tick's cap of the herd: {@link
     * DinoGroup#MAX_EVALUATIONS_PER_TICK} per band.
     *
     * @param bandCount how many bands a herd of this size makes, also while it grazes
     */
    boolean tryEvaluate(long now, int bandCount) {
        if (now != this.evaluationTick) {
            this.evaluationTick = now;
            this.evaluations = 0;
        }
        if (this.evaluations >= DinoGroup.MAX_EVALUATIONS_PER_TICK * bandCount) {
            return false;
        }
        this.evaluations++;
        return true;
    }

    /** The gap between two lanes in open ground, for animals with this personal space. */
    static double openSpacing(double personalSpace) {
        return personalSpace + OPEN_MARGIN;
    }

    /** The gap between two lanes in tight ground. */
    static double tightSpacing(double personalSpace) {
        return personalSpace + TIGHT_MARGIN;
    }

    /**
     * The step between two animals in tight ground: a slot lies past the least distance of two bodies side by
     * side and past that of two trunks in line, so the steering masks do not hold an animal there.
     */
    static double tightPitch(Size ahead, Size follower) {
        if (!Double.isNaN(follower.tightPitch())) {
            return follower.tightPitch() * follower.sizeRatio();
        }
        return Math.max(tightSpacing(HerdSpacing.personalSpace(ahead.width(), follower.width())),
                ahead.hip() + follower.chest() + TRUNK_MARGIN);
    }

    /**
     * The step between two animals in open ground: the chest of the follower is just behind the tail tip of the
     * animal ahead. Never less than in tight ground, for a species whose body has no reach in its file.
     */
    static double openPitch(Size ahead, Size follower) {
        double pitch = Double.isNaN(follower.openPitch())
                ? ahead.tail() + follower.chest() : follower.openPitch() * follower.sizeRatio();
        return Math.max(pitch, tightPitch(ahead, follower));
    }

    /**
     * Lanes the ground allows at a trail point, from the side room on its tighter side: 3 if there is room
     * for an offset of one spacing, 2 if there is room for half a spacing, else 1. Unknown room (NaN) counts as 1.
     */
    static int lanes(double room, double spacing) {
        if (Double.isNaN(room)) {
            return 1;
        }
        if (room >= spacing) {
            return MAX_LANES;
        }
        return room >= spacing * TWO_LANE_ROOM ? 2 : 1;
    }

    /**
     * Whether a part of the trail has a place with room for one animal and not for two beside each other. Not where
     * the side room is unknown.
     */
    static boolean isSingleFile(LeaderTrail trail, double fromArc, double toArc, double width) {
        double room = Math.min(trail.minRoom(fromArc, toArc, true), trail.minRoom(fromArc, toArc, false));
        return !Double.isNaN(room) && lanes(room, openSpacing(HerdSpacing.personalSpace(width, width))) == 1;
    }

    /**
     * The goal of a fallback path on the trail: {@link TravelFollow#FALLBACK_AHEAD} ahead, but not past
     * {@code farthest}, and where two animals fit beside each other. On the path the member passes through its mates,
     * so a path that ends in a corridor would leave it beside or in one of them, where nobody can step aside. When the
     * place ahead is that narrow, the goal lies behind the narrow part, or else before it. A path ends a little before
     * its goal ({@link FollowFormation#FALLBACK_CLOSE_ENOUGH}), so that part has the room too. It never lies more than
     * {@link #FALLBACK_REACH} ahead, so there is none in the middle of a long corridor.
     *
     * @param farthest the last arc that may be the goal
     * @param isFree whether no mate stands at an arc
     * @return NaN when there is no such place {@link FollowFormation#FALLBACK_MIN_DISTANCE} ahead or more
     */
    static double fallbackArc(LeaderTrail trail, double arc, double farthest, double width,
                              DoublePredicate isFree) {
        double last = Math.min(Math.min(farthest, arc + FALLBACK_REACH), trail.headArc());
        double nearest = arc + FollowFormation.FALLBACK_MIN_DISTANCE;
        double wanted = Math.min(arc + TravelFollow.FALLBACK_AHEAD, last);
        for (double goal = Math.max(wanted, nearest); goal <= last; goal += LeaderTrail.SPACING) {
            if (hasRoomToEnd(trail, goal, width) && isFree.test(goal)) {
                return goal;
            }
        }
        for (double goal = wanted - LeaderTrail.SPACING; goal >= nearest; goal -= LeaderTrail.SPACING) {
            if (hasRoomToEnd(trail, goal, width) && isFree.test(goal)) {
                return goal;
            }
        }
        return Double.NaN;
    }

    /**
     * The goal of a fallback path of a member that closes up at the end of a journey: as {@link #fallbackArc}, and its
     * own slot when no place is free. In a closed column the rows stand 2.8 blocks apart and two animals in line need
     * 2.63, but a mate has arrived up to {@link JourneyPolicy#ARRIVED_BLOCKS} beside its slot. So there is mostly no
     * free place, also not the slot itself. Without this the member stood behind the others until the herd grazed.
     * On the trail a slot belongs to one member. At a bank several can share one place on the shore ({@link
     * HerdLeading#shoreFor}), and then two can get a path to it at the same time, as with {@link #fallbackArc}.
     *
     * @param isClear whether no mate stands in an arc; a mate near it may be too near ({@link MateView#standsIn})
     * @return NaN when a mate stands in the slot, when only one animal fits there, or when it is too far for one path
     */
    static double arcAtTheEnd(LeaderTrail trail, double arc, double slot, double width,
                              DoublePredicate isFree, DoublePredicate isClear) {
        double goal = fallbackArc(trail, arc, slot, width, isFree);
        if (!Double.isNaN(goal) || slot - arc > FALLBACK_REACH || !hasRoomToEnd(trail, slot, width)
                || !isClear.test(slot)) {
            return goal;
        }
        return slot;
    }

    /**
     * Whether a member that yields to a mate waits on purpose. A mate that walks past is soon gone, so the member does
     * not count as stuck. At the end of a journey a mate that has arrived stays where it is, and to wait for it leads
     * nowhere.
     *
     * @param closesUp whether the member goes to its slot while the herd closes up at the end of a journey
     * @param mateFromSlot from the mate to its own slot, in blocks; 0 for the leader, NaN for a mate with no slot
     */
    static boolean waitsOnPurpose(boolean closesUp, double mateFromSlot) {
        return !(closesUp && mateFromSlot <= JourneyPolicy.ARRIVED_BLOCKS);
    }

    /** The first place on the trail from an arc on where no mate stands, at most so many blocks on; NaN with none. */
    static double firstFreeArc(LeaderTrail trail, double from, double blocks, DoublePredicate isFree) {
        double last = Math.min(from + blocks, trail.headArc());
        for (double arc = from; arc <= last; arc += LeaderTrail.SPACING) {
            if (isFree.test(arc)) {
                return arc;
            }
        }
        return Double.NaN;
    }

    private static boolean hasRoomToEnd(LeaderTrail trail, double goal, double width) {
        return !isSingleFile(trail, goal - FollowFormation.FALLBACK_CLOSE_ENOUGH, goal, width);
    }

    /**
     * The place of an animal in the file before a gap: its arc, less its distance beside the trail. The one with the
     * shorter way to the gap goes first. By the arc alone, an animal in the opening would wait for one that stands
     * beside the opening at the wall, and that one could not come in.
     *
     * @param arc the arc of the animal on the trail
     */
    static double placeInFile(LeaderTrail trail, double x, double z, double arc) {
        LeaderTrail.TrailPoint point = trail.pointAt(arc);
        return arc - Math.hypot(point.x() - x, point.z() - z);
    }

    /**
     * Whether an animal in single file waits for a mate: the one that comes first in the travel order goes first. The
     * order follows the file ({@link #CLEARLY_AHEAD}), so between two that come to a gap side by side it does not
     * change while they walk. By their places alone the right of way went from one to the other, both went, and they
     * closed the gap for each other. The animal waits until the mate is as far ahead as an animal in a tight slot
     * comes to the slot ahead of its own.
     *
     * @param isMateGoing whether the mate has a way to its slot; one that is ahead of it stands until the others have
     *     passed, so nobody waits for it
     * @param pitch the tight pitch between the two; NaN when one of them has no slot
     */
    static boolean waitsInFile(double place, int rank, double matePlace, int mateRank, boolean isMateGoing, double pitch) {
        double ahead = matePlace - place;
        return isMateGoing && mateRank < rank && ahead > -CLEARLY_AHEAD && ahead < pitch + AHEAD_GAP;
    }

    /**
     * Where an animal goes that waits in single file for a mate and closes every way for it: straight away from it,
     * until the mate has a way. The mate stands in the opening ahead, so the animal could not pass it, and the two
     * would wait for each other. A quarter of a block is enough.
     */
    static Target stepBack(double x, double y, double z, double mateX, double mateZ) {
        double away = Math.max(Math.hypot(x - mateX, z - mateZ), 1.0E-6D);
        return new Target(x + (x - mateX) / away * LOOK_AHEAD, y, z + (z - mateZ) / away * LOOK_AHEAD, CATCH_UP_SPEED);
    }

    /**
     * Whose turn it is in single file, as one animal sees it: it lets the first of those go that come before it. It
     * waits for one mate no longer than a given time, and then no more for that one. The time counts for each mate,
     * because the last of twenty waits for 600 ticks while the file moves on.
     */
    static final class Turn {
        private @Nullable UUID waitsFor;
        /** For whom it waited the longest time already. */
        private final Set<UUID> givenUp = new HashSet<>();
        private int ticks;
        /** The first of the mates seen in this tick, and its rank. */
        private @Nullable UUID first;
        private int firstRank;

        /** No single file here, so nobody waits. */
        void clear() {
            this.waitsFor = null;
            this.givenUp.clear();
            this.ticks = 0;
        }

        /** Begins the look of one tick. */
        void look() {
            this.first = null;
            this.firstRank = Integer.MAX_VALUE;
        }

        /** Sees a mate for which the animal waits ({@link #waitsInFile}). */
        void see(UUID mate, int rank) {
            if (rank < this.firstRank && !this.givenUp.contains(mate)) {
                this.first = mate;
                this.firstRank = rank;
            }
        }

        /**
         * Ends the look of one tick.
         *
         * @param longest the longest wait for one mate, in ticks
         * @return whether the animal waits in this tick
         */
        boolean waits(int longest) {
            if (this.first == null) {
                this.waitsFor = null;
                this.ticks = 0;
                return false;
            }
            this.ticks = this.first.equals(this.waitsFor) ? this.ticks + 1 : 1;
            this.waitsFor = this.first;
            if (this.ticks >= longest) {
                this.givenUp.add(this.first);
            }
            return true;
        }

        int ticks() {
            return this.ticks;
        }
    }

    /** The followers sorted by distance to the leader, nearest first. {@code xs} and {@code zs} parallel {@code ids}. */
    static List<UUID> byDistance(double leaderX, double leaderZ, List<UUID> ids, double[] xs, double[] zs) {
        Integer[] order = new Integer[ids.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        Arrays.sort(order, Comparator.comparingDouble(i -> (xs[i] - leaderX) * (xs[i] - leaderX) + (zs[i] - leaderZ) * (zs[i] - leaderZ)));
        List<UUID> sorted = new ArrayList<>(order.length);
        for (int i : order) {
            sorted.add(ids.get(i));
        }
        return sorted;
    }

    /**
     * Lays rows of animals one behind the other. The animals are the places of the travel order; the ground comes in
     * as a function. Its arrays are kept from tick to tick.
     */
    static final class Rows {

        /** Side room on the tighter side of the trail at an arc; NaN when unknown. */
        private final DoubleUnaryOperator roomAtArc;
        private @Nullable Size leader;
        /** Per place: its size, target arc, lane offset, and the step from the row ahead of it. */
        private Size[] sizes = new Size[0];
        private double[] arcs = new double[0];
        private double[] offsets = new double[0];
        private double[] pitches = new double[0];
        /** Per place: how open its row is, 0 for a tight one. */
        private double[] forms = new double[0];
        /** The row laid last: its first place ({@link #LEADER} for the leader), the place behind it, and its arc. */
        private int rowFirst;
        private int rowEnd;
        private double arc;

        Rows(DoubleUnaryOperator roomAtArc) {
            this.roomAtArc = roomAtArc;
        }

        void reserve(int followers) {
            if (this.arcs.length < followers) {
                this.sizes = Arrays.copyOf(this.sizes, followers);
                this.arcs = new double[followers];
                this.offsets = new double[followers];
                this.pitches = new double[followers];
                this.forms = new double[followers];
            }
        }

        /** The slots stay, and the two animals in them are changed. */
        private void changeSizes(int a, int b) {
            if (Math.max(a, b) < this.sizes.length) {
                Size size = this.sizes[a];
                this.sizes[a] = this.sizes[b];
                this.sizes[b] = size;
            }
        }

        /** An animal goes, and those behind it move up with their slots. */
        private void removePlace(int place) {
            int behind = this.sizes.length - place - 1;
            if (behind > 0) {
                System.arraycopy(this.sizes, place + 1, this.sizes, place, behind);
                System.arraycopy(this.arcs, place + 1, this.arcs, place, behind);
                System.arraycopy(this.offsets, place + 1, this.offsets, place, behind);
                System.arraycopy(this.pitches, place + 1, this.pitches, place, behind);
                System.arraycopy(this.forms, place + 1, this.forms, place, behind);
            }
        }

        /** No follower has a slot. */
        private void clear() {
            Arrays.fill(this.arcs, Double.NaN);
            Arrays.fill(this.offsets, 0D);
            Arrays.fill(this.pitches, Double.NaN);
            Arrays.fill(this.forms, Double.NaN);
        }

        /** Begins with the leader alone at an arc. */
        void start(double leaderArc, Size leaderSize) {
            this.leader = leaderSize;
            moveOn(LEADER, leaderArc);
        }

        /** Takes one animal at an arc for the row laid last. */
        private void moveOn(int place, double placeArc) {
            this.rowFirst = place;
            this.rowEnd = place + 1;
            this.arc = placeArc;
        }

        void setSize(int place, Size size) {
            this.sizes[place] = size;
        }

        double arcOf(int place) {
            return this.arcs[place];
        }

        double offsetOf(int place) {
            return this.offsets[place];
        }

        double formOf(int place) {
            return this.forms[place];
        }

        private Size sizeAt(int place) {
            return place == LEADER ? this.leader : this.sizes[place];
        }

        /**
         * Lays the lead animal of the next band on the trail, behind the row laid last.
         *
         * @param gapBlocks the free ground between the two bands
         * @return its arc
         */
        private double layLead(int place, double openness, double gapBlocks) {
            double step = step(place, place + 1, openness);
            this.arcs[place] = this.arc - step - gapBlocks;
            this.offsets[place] = 0D;
            this.pitches[place] = step;
            this.forms[place] = openness;
            return this.arcs[place];
        }

        /**
         * Lays the animals from {@code first} to {@code end} in rows behind the animal or row laid last: a wedge.
         * Each row is tried in its open form; if the ground there allows fewer lanes than the row wants, it is laid
         * in the tight form instead. A partly filled row is centred. Offsets are positive toward
         * {@code (-dirZ, dirX)} of the trail direction.
         *
         * @param openness 0: all rows tight, 1: rows in open ground have the full open step, else a step between
         */
        void lay(int first, int end, double openness) {
            int placed = first;
            for (int row = 0; placed < end; row++) {
                int wanted = Math.min(FIRST_ROW + row, MAX_LANES);
                int last = Math.min(placed + wanted, end);
                double form = openness;
                double step = step(placed, last, form);
                double gap = laneGap(placed, last, form > 0D);
                int lanes = lanes(this.roomAtArc.applyAsDouble(this.arc - step), gap);
                if (form > 0D && lanes < wanted) {
                    form = 0D;
                    step = step(placed, last, form);
                    gap = laneGap(placed, last, false);
                    lanes = lanes(this.roomAtArc.applyAsDouble(this.arc - step), gap);
                }
                while (placed + lanes < last) {
                    // Only the animals that stay in the row set its step and its lanes. With another step the row
                    // lies at another place, which can have less room.
                    last = placed + lanes;
                    step = step(placed, last, form);
                    gap = laneGap(placed, last, form > 0D);
                    lanes = lanes(this.roomAtArc.applyAsDouble(this.arc - step), gap);
                }
                for (int i = placed; i < last; i++) {
                    this.arcs[i] = this.arc - step;
                    this.offsets[i] = (i - placed - (last - placed - 1) / 2D) * gap;
                    this.pitches[i] = step;
                    this.forms[i] = form;
                }
                this.arc -= step;
                this.rowFirst = placed;
                this.rowEnd = last;
                placed = last;
            }
        }

        /** The largest step that an animal of the row laid last and one of the next row need. */
        private double step(int first, int end, double openness) {
            double open = 0D;
            double tight = 0D;
            for (int ahead = this.rowFirst; ahead < this.rowEnd; ahead++) {
                for (int i = first; i < end; i++) {
                    open = Math.max(open, openPitch(sizeAt(ahead), this.sizes[i]));
                    tight = Math.max(tight, tightPitch(sizeAt(ahead), this.sizes[i]));
                }
            }
            return tight + (open - tight) * openness;
        }

        /** The gap between the lanes of a row, by its widest animal. */
        private double laneGap(int first, int end, boolean isOpen) {
            double width = 0D;
            for (int i = first; i < end; i++) {
                width = Math.max(width, this.sizes[i].width());
            }
            double personalSpace = HerdSpacing.personalSpace(width, width);
            return isOpen ? openSpacing(personalSpace) : tightSpacing(personalSpace);
        }

        /** The length of the column when all animals walk in single file. */
        private double singleFile(int followers) {
            double length = 0D;
            for (int i = 0; i < followers; i++) {
                length += tightPitch(sizeAt(i - 1), this.sizes[i]);
            }
            return length;
        }
    }

    /**
     * Speed modifier from the arc gap: 0 at {@link #AHEAD_GAP} or more ahead; between there and
     * {@link #BEHIND_GAP} the <b>ground speed</b> rises linearly to the catch-up ground speed, so the
     * modifier is {@link #CATCH_UP_SPEED} times the square root of the ramp fraction
     * ({@link GroundSpeed#modifierFactor}). A follower behind a leader at
     * {@link JourneyPolicy#JOURNEY_SPEED} settles where the ramp gives that modifier: (0.8 / 1.2)^2 = 0.44
     * of the ramp, about 1.06 blocks behind its slot ({@code TravelOrderTest}).
     */
    static double followSpeed(double gap) {
        if (gap <= AHEAD_GAP) {
            return 0D;
        }
        if (gap >= BEHIND_GAP) {
            return CATCH_UP_SPEED;
        }
        return CATCH_UP_SPEED * GroundSpeed.modifierFactor((gap - AHEAD_GAP) / (BEHIND_GAP - AHEAD_GAP));
    }

    /**
     * Whether a member eases into its slot, so that a lack of progress does not count: near the stop line, or while
     * the leader stands and the slot is at most {@link #CLOSE_UP_RANGE} ahead. A member farther behind a standing
     * leader has a way to go, and one that a crowd stops there needs a path.
     */
    static boolean easesIn(double targetArc, double arc, boolean leaderStands) {
        return nearStopLine(targetArc, arc) || leaderStands && targetArc - arc <= CLOSE_UP_RANGE;
    }

    /**
     * Whether a member that closes up at the end of a journey goes straight to its slot, and not along the trail:
     * from ahead of it at any distance, because the slot does not come up to it any more, and from up to
     * {@link #CLOSE_UP_RANGE} behind. Not when it has arrived.
     *
     * @param blocksFromSlot from its place to its slot; NaN when that is not on the trail
     */
    static boolean goesStraightToSlot(double targetArc, double arc, double blocksFromSlot) {
        return blocksFromSlot > JourneyPolicy.ARRIVED_BLOCKS && targetArc - arc <= CLOSE_UP_RANGE;
    }

    /**
     * Whether two members that go to their slots at the end of a journey should change their places: their ways are
     * shorter together then, by {@link #CHANGE_GAIN} at least. Else two that stand in the lanes of each other would
     * each wait for the other to go. The sum of all ways gets less with each change, so it comes to an end. Not when
     * one of the ways is NaN.
     *
     * @param own from the first member to its slot, in blocks
     * @param mate from the second one to its slot
     * @param ownToMateSlot from the first one to the slot of the second
     * @param mateToOwnSlot from the second one to the slot of the first
     */
    static boolean shouldChangeSlots(double own, double mate, double ownToMateSlot, double mateToOwnSlot) {
        return own + mate - ownToMateSlot - mateToOwnSlot >= CHANGE_GAIN;
    }

    /**
     * Whether a follower on the way closes a hole in the herd when it changes its slot with a mate: two short ways are
     * better than a long one, so it compares the squares of the ways. In a line {@link #shouldChangeSlots} finds
     * nothing to gain, because both ways together stay as long. But the mate ahead has a free way into the hole, and
     * the follower takes its place. The sum of the squares gets less with each change, so it comes to an end. Not when
     * one of the ways is NaN. The parameters are those of {@link #shouldChangeSlots}.
     */
    static boolean closesHole(double own, double mate, double ownToMateSlot, double mateToOwnSlot) {
        return own * own + mate * mate - ownToMateSlot * ownToMateSlot - mateToOwnSlot * mateToOwnSlot >= HOLE_GAIN;
    }

    /**
     * Whether two members may still change their slots at the end of a journey. Late in the close-up one that is at its
     * slot keeps it: it would not come to a farther one in time.
     *
     * @param settledTicks how long the leader has stood at the end of the journey
     */
    static boolean mayChangeSlots(double own, double mate, double ownToMateSlot, double mateToOwnSlot, long settledTicks) {
        return settledTicks < JourneyPolicy.CLOSE_UP_TICKS / 2
                || !leavesItsSlot(own, ownToMateSlot) && !leavesItsSlot(mate, mateToOwnSlot);
    }

    private static boolean leavesItsSlot(double blocks, double blocksToNewSlot) {
        return blocks <= AT_SLOT_BLOCKS && blocksToNewSlot > AT_SLOT_BLOCKS;
    }

    /**
     * {@code true} when less than {@link ProgressMonitor#MIN_PROGRESS} of arc is left before the follower's
     * stop line ({@link #AHEAD_GAP} past its target arc). Easing in behind a stopped leader (waiting for the
     * herd, settling, or stuck) the follower cannot make the progress the monitor wants, so it counts as
     * waiting, not stuck (spec: "the leader waiting, is not stuck").
     */
    static boolean nearStopLine(double targetArc, double arc) {
        return targetArc - arc - AHEAD_GAP < ProgressMonitor.MIN_PROGRESS;
    }

    /**
     * The look-ahead target: the trail point {@link #LOOK_AHEAD} past the follower's projection (never past
     * the leader), moved sideways by its lane offset but never farther than the tightest side room from the
     * projection to {@link #ROOM_AHEAD} past the look-ahead point. Speed 0 if its target arc is not on the
     * trail yet (it waits where it stands). {@code null} for an empty trail.
     */
    static @Nullable Target follow(LeaderTrail trail, double projectedArc, double targetArc, double offset) {
        if (trail.size() == 0) {
            return null;
        }
        double look = Math.max(trail.tailArc(), Math.min(projectedArc + LOOK_AHEAD, trail.headArc()));
        double speed = targetArc < trail.tailArc() ? 0D : followSpeed(targetArc - projectedArc);
        return offsetTarget(trail, look, offset, projectedArc, look + ROOM_AHEAD, speed);
    }

    /**
     * A follower's slot as the debug visuals draw it: the trail point at its target arc moved out by its
     * lane offset, clamped by the side room the follower itself would use standing at the slot
     * ({@link #follow} with the projection at the slot: from the slot to {@link #SLOT_ROOM_AHEAD}
     * past it), so the dot never lies where the real target could not. Speed 0 (unused).
     * {@code null} for an empty trail.
     */
    static @Nullable Target slot(LeaderTrail trail, double targetArc, double offset) {
        if (trail.size() == 0) {
            return null;
        }
        return offsetTarget(trail, targetArc, offset, targetArc, targetArc + SLOT_ROOM_AHEAD, 0D);
    }

    /**
     * The place of a member's lane on the trail at {@code arc}: moved out by the lane offset, but no farther than the
     * side room there (F2.2: the goal of a fallback path). Speed 0 (unused). {@code null} for an empty trail.
     */
    static @Nullable Target inLane(LeaderTrail trail, double arc, double offset) {
        return trail.size() == 0 ? null : offsetTarget(trail, arc, offset, arc, arc, 0D);
    }

    /**
     * The one place a lane offset meets the ground: the trail point at {@code arc} (clamped to the trail)
     * moved sideways by {@code offset} toward {@code (-dirZ, dirX)}, but never farther than the tightest
     * side room on that side from {@code fromArc} to {@code toArc} (unknown room: no offset). The trail
     * must not be empty.
     */
    private static Target offsetTarget(LeaderTrail trail, double arc, double offset, double fromArc, double toArc, double speed) {
        LeaderTrail.TrailPoint point = trail.pointAt(arc);
        float room = trail.minRoom(fromArc, toArc, offset >= 0D);
        double lateral = Math.copySign(Float.isNaN(room) ? 0D : Math.min(Math.abs(offset), room), offset);
        return new Target(point.x() - point.dirZ() * lateral, point.y(), point.z() + point.dirX() * lateral, speed);
    }
}
