package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import org.jetbrains.annotations.Nullable;

/**
 * When a part of a herd becomes a herd of its own (F2.2): a band that lost its herd for 3 Minecraft
 * days gets a leader of its own.
 *
 * <p>The loaded members of a herd form parts: a chain of members at most {@link #APART_RANGE}
 * blocks from the next one is one part. A member that is not with the main body carries a stamp,
 * the game time since which it is apart. A part in which every member has a stamp stays apart, also
 * when one of it leads the herd. The main body is one of the parts that have a member with no
 * stamp, and its members lose their stamps.
 *
 * <p>It holds no state and works on places and stamps only. {@link GroupManager} asks it, keeps the
 * stamps on the animals and does what the {@link Verdict} says.
 */
final class ApartRule {
    /** The widest gap between two members of one part, in blocks (start value). */
    static final double APART_RANGE = 32;

    /**
     * So long apart, a part is a herd of its own: 3 Minecraft days of game time (start value). The
     * days in which its land is not loaded count too.
     */
    static final int APART_TICKS = 72_000;

    /** The ticks between two looks at one herd (start value). */
    static final int CHECK_TICKS = 200;

    /** In place of a stamp: the member is with the main body. */
    static final long NO_STAMP = Long.MIN_VALUE;

    private ApartRule() {
        throw new AssertionError("No ApartRule instances");
    }

    /**
     * What a look at a herd changes. Each list can be empty.
     *
     * @param rejoined the members of the main body that have a stamp, which goes
     * @param strayed the members that get the game time of this look as their stamp
     * @param ownHerds the parts that are herds of their own from now on
     */
    record Verdict(List<UUID> rejoined, List<UUID> strayed, List<List<UUID>> ownHerds) {}

    /**
     * Looks at a herd. The answer depends on places, stamps and ids only, and not on the order in
     * which the members joined or loaded.
     *
     * <p>Cost: one search of the grid for each loaded member.
     *
     * @param bodies the bodies of the level
     * @param apartSince the loaded members with their stamps, or {@link #NO_STAMP}. A member that
     *     has no body yet (it loaded after the snapshot) waits for the next look
     * @param leader the leader of the herd
     * @param now the game time
     */
    static Verdict look(
            LevelBodies bodies, Object2LongMap<UUID> apartSince, @Nullable UUID leader, long now) {
        List<Part> parts = partsOf(bodies, apartSince, leader, now);
        Part mainBody = mainBodyOf(parts);
        List<UUID> rejoined = new ArrayList<>();
        List<UUID> strayed = new ArrayList<>();
        List<List<UUID>> ownHerds = new ArrayList<>();
        for (Part part : parts) {
            if (part.isDue) {
                ownHerds.add(part.members);
            } else if (!part.isApart) {
                boolean isMainBody = part == mainBody;
                for (UUID member : part.members) {
                    boolean hasStamp = apartSince.getLong(member) != NO_STAMP;
                    if (isMainBody && hasStamp) {
                        rejoined.add(member);
                    } else if (!isMainBody && !hasStamp) {
                        strayed.add(member);
                    }
                }
            }
        }
        return new Verdict(rejoined, strayed, ownHerds);
    }

    private static List<Part> partsOf(
            LevelBodies bodies, Object2LongMap<UUID> apartSince, @Nullable UUID leader, long now) {
        List<Part> parts = new ArrayList<>();
        Set<UUID> waiting = new HashSet<>(apartSince.keySet());
        for (UUID member : apartSince.keySet()) {
            Body body = bodies.bodyOf(member);
            if (body != null && waiting.remove(member)) {
                parts.add(Part.of(chainFrom(body, bodies, waiting), apartSince, leader, now));
            }
        }
        return parts;
    }

    /**
     * Returns the members that a chain of short gaps joins to one of them.
     *
     * @param waiting the members that are in no part yet; those of this chain leave it
     */
    private static List<UUID> chainFrom(Body first, LevelBodies bodies, Set<UUID> waiting) {
        List<Body> chain = new ArrayList<>();
        chain.add(first);
        // The chain grows while the loop goes through it.
        for (int i = 0; i < chain.size(); i++) {
            Body link = chain.get(i);
            bodies.forEachNear(
                    link.x(),
                    link.z(),
                    APART_RANGE,
                    other -> {
                        if (waiting.remove(other.id())) {
                            chain.add(other);
                        }
                    });
        }
        List<UUID> members = new ArrayList<>(chain.size());
        for (Body link : chain) {
            members.add(link.id());
        }
        return members;
    }

    private static @Nullable Part mainBodyOf(List<Part> parts) {
        Part mainBody = null;
        for (Part part : parts) {
            if (!part.isApart && (mainBody == null || part.goesBefore(mainBody))) {
                mainBody = part;
            }
        }
        return mainBody;
    }

    /**
     * Members of one herd that are together.
     *
     * @param isApart whether each of them has a stamp
     * @param isDue whether each of them is apart for {@link #APART_TICKS} or longer
     * @param lowest the lowest of the ids
     */
    private record Part(
            List<UUID> members, boolean isApart, boolean isDue, boolean hasLeader, UUID lowest) {
        static Part of(
                List<UUID> members,
                Object2LongMap<UUID> apartSince,
                @Nullable UUID leader,
                long now) {
            boolean isApart = true;
            boolean isDue = true;
            UUID lowest = members.getFirst();
            for (UUID member : members) {
                long since = apartSince.getLong(member);
                isApart &= since != NO_STAMP;
                isDue &= since != NO_STAMP && now - since >= APART_TICKS;
                lowest = member.compareTo(lowest) < 0 ? member : lowest;
            }
            return new Part(members, isApart, isDue, members.contains(leader), lowest);
        }

        /** Whether this part and not the other one is the main body: neither is apart. */
        boolean goesBefore(Part other) {
            if (this.hasLeader != other.hasLeader) {
                return this.hasLeader;
            }
            return this.members.size() != other.members.size()
                    ? this.members.size() > other.members.size()
                    : this.lowest.compareTo(other.lowest) < 0;
        }
    }
}
