package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The looks that one animal still has to give to the newcomers of its herd (D732). When an animal
 * joins, each member near it that is awake and sees it looks at it once, a member that lies awake
 * too. When two herds become one, each member of the herd that takes the other looks at the nearest
 * newcomer that it sees. An animal can join from farther away than a member looks. When no member
 * looks at a join, each one waits for its nearest newcomer and looks when that one has come near.
 *
 * <p>The looks of a herd begin one after another, spread by the entity id. No member walks for a
 * look. A member that stands in open ground turns its body to the newcomer ({@link #turnTo}). The
 * game does not draw a head turn yet (F2.11), so a look of any other member cannot be seen.
 *
 * <p>One per animal, and it is not saved. It holds an animal for {@link #COMING_TICKS} at most.
 * Cost: one test per call while no newcomer waits, and one distance for each newcomer on its way in
 * {@link #SPREAD_TICKS} ticks. A join runs once through the members and the newcomers and asks the
 * sight of at most {@code attention.newcomer_scan_max} newcomers for each member; it searches no
 * entities. Server thread only.
 */
public final class NewcomerLook {
    /** How long an animal looks at one newcomer, in ticks. */
    static final int LOOK_TICKS = 40;

    /** The members of a herd begin their looks within so many ticks, by their entity id. */
    static final int SPREAD_TICKS = 20;

    /** The most newcomers that wait for the look of one animal. */
    static final int QUEUE_MAX = 5;

    /** A newcomer waits so long for a look, in ticks: the time of a full queue. */
    static final int WAIT_TICKS = 200;

    /** A member waits so long for a newcomer that is still on its way, in ticks (start value). */
    static final int COMING_TICKS = 1_200;

    /**
     * A turn leaves this much more than the least gap to a mate, in blocks: the mate can turn
     * toward the animal in the same tick (start value).
     */
    static final double TURN_MARGIN = 0.15;

    /**
     * How far the trunk of another animal reaches from its middle at most, in blocks, when the
     * animal that turns is smaller: an adult Brachiosaurus of 1.3 times the normal size.
     */
    private static final double LONGEST_TRUNK = 4;

    static {
        GroupManager.onJoin(NewcomerLook::joined);
    }

    private final Looks<Dinosaur> looks = new Looks<>();

    /** Looks for the newcomers that the residents see, after each join, merge or new herd. */
    private static void joined(GroupManager manager, List<UUID> entrants, List<UUID> residents) {
        List<Dinosaur> newcomers = new ArrayList<>(entrants.size());
        for (UUID id : entrants) {
            Dinosaur newcomer = manager.animal(id);
            if (newcomer != null) {
                newcomers.add(newcomer);
            }
        }
        if (newcomers.isEmpty()) {
            return;
        }
        int scanMax = TravelKeys.newcomerScanMax();
        if (scanMax == 0) {
            return;
        }
        boolean isSeen = false;
        double radius = TravelKeys.newcomerRadius();
        long gameTime = newcomers.getFirst().level().getGameTime();
        for (UUID id : residents) {
            Dinosaur resident = manager.animal(id);
            if (resident != null && !isAsleep(resident)) {
                List<Dinosaur> near = nearestFirst(resident, newcomers, radius);
                Dinosaur seen = firstSeen(near, scanMax, newcomer -> sees(resident, newcomer));
                if (seen != null) {
                    resident.newcomerLook().queue(seen, gameTime);
                    isSeen = true;
                }
            }
        }
        if (!isSeen) {
            waitForThem(manager, newcomers, residents, gameTime);
        }
    }

    /** Lets each member that is awake look at its nearest newcomer when that one has come near. */
    private static void waitForThem(
            GroupManager manager, List<Dinosaur> newcomers, List<UUID> residents, long gameTime) {
        for (UUID id : residents) {
            Dinosaur resident = manager.animal(id);
            if (resident != null && !isAsleep(resident)) {
                List<Dinosaur> all = nearestFirst(resident, newcomers, Double.POSITIVE_INFINITY);
                if (!all.isEmpty()) {
                    resident.newcomerLook().looks.expect(all.getFirst(), gameTime);
                }
            }
        }
    }

    /** The newcomers near a resident without itself: in a new herd both are newcomers. */
    private static List<Dinosaur> nearestFirst(
            Dinosaur resident, List<Dinosaur> newcomers, double radius) {
        List<Dinosaur> near = new ArrayList<>(newcomers.size());
        for (Dinosaur newcomer : newcomers) {
            if (newcomer != resident && isWithin(resident, newcomer, radius)) {
                near.add(newcomer);
            }
        }
        near.sort(Comparator.comparingDouble(resident::distanceToSqr));
        return near;
    }

    /**
     * Returns the first newcomer that a resident sees.
     *
     * @param near the newcomers near it, the nearest one first
     * @param scanMax for how many of them it looks at most; 0 for none
     */
    static <T> @Nullable T firstSeen(List<T> near, int scanMax, Predicate<? super T> isSeen) {
        for (T newcomer : near.subList(0, Math.min(scanMax, near.size()))) {
            if (isSeen.test(newcomer)) {
                return newcomer;
            }
        }
        return null;
    }

    private static boolean isWithin(Dinosaur animal, Dinosaur newcomer, double radius) {
        return animal.distanceToSqr(newcomer) <= Mth.square(radius);
    }

    /**
     * Whether an animal sees a newcomer. Over land that is not loaded it sees nothing: a member can
     * stand at the edge of the loaded land, and its line of sight would load a chunk.
     */
    private static boolean sees(Dinosaur animal, Dinosaur newcomer) {
        BlockPos here = animal.blockPosition();
        BlockPos there = newcomer.blockPosition();
        return animal.level().hasChunksAt(BlockPos.min(here, there), BlockPos.max(here, there))
                && animal.getSensing().hasLineOfSight(newcomer);
    }

    /**
     * Whether an animal sleeps: it lies or sits down to rest in the sleep window of its species.
     */
    private static boolean isAsleep(Dinosaur animal) {
        return HerdNeeds.isDown(animal)
                && !HerdNeeds.isRising(animal)
                && animal.getSpeciesData().inSleepWindow(animal.level().getOverworldClockTime());
    }

    /**
     * Returns whether an animal can look at something now: it does not sleep, does not drink and is
     * not dead. An animal that lies awake can.
     */
    public static boolean mayLook(Dinosaur animal) {
        return !animal.isDeadOrDying() && !animal.isDrinking() && !isAsleep(animal);
    }

    /**
     * Turns an animal that stands a step to the newcomer at which it looks, with stepping legs. It
     * keeps its body in tight ground, where a turned body would back on a slant into the wall of
     * the lane ({@link TurnGate}), while it has something else to do, when the turn would bring its
     * trunk into a block, such as a wall at its side, and when it would bring it too near to
     * another animal: one of the two would then walk aside.
     *
     * @return whether the body turns to the newcomer; {@code false} when it stays as it is
     */
    public static boolean turnTo(Dinosaur animal, Dinosaur newcomer) {
        if (!isFreeToTurn(animal)) {
            return false;
        }
        animal.turnFromBody();
        double dx = newcomer.getX() - animal.getX();
        double dz = newcomer.getZ() - animal.getZ();
        float yaw = (float) Math.toDegrees(Mth.atan2(dz, dx)) - 90F;
        if (!hasRoomForStep(animal, yaw)) {
            return false;
        }
        animal.setYRot(yaw);
        return true;
    }

    /** Whether an animal stands on its feet in open ground and has nothing else to do. */
    private static boolean isFreeToTurn(Dinosaur animal) {
        return animal.getMoveControl() instanceof HerdMoveControl control
                && !control.wantsToMove()
                && !control.tightGround()
                && !animal.isStandingOnPurpose()
                && !animal.isRoaring()
                && !animal.isPassenger()
                && animal.onGround()
                && animal.waterMode() != WaterMotion.Mode.SWIM
                && !BrainUtil.hasMemory(animal, MemoryModuleType.ATTACK_TARGET);
    }

    /**
     * Whether the trunk keeps its least gap to all others, and goes into no block, after one tick
     * of a turn to a yaw.
     */
    private static boolean hasRoomForStep(Dinosaur animal, float yaw) {
        if (!(animal.level() instanceof ServerLevel level)) {
            return false;
        }
        double most = animal.maxTurnDegrees();
        double step = Mth.clamp(Mth.wrapDegrees(yaw - animal.getYRot()), -most, most);
        double next = Math.toRadians(animal.getYRot() + step);
        Body self = LevelBodies.bodyOf(animal, GroupManager.groupOf(animal));
        Trunk turned = Trunk.of(self).facing(-Math.sin(next), Math.cos(next));
        boolean[] isFree = {true};
        LevelBodies.of(level)
                .forEachNear(
                        self.x(),
                        self.z(),
                        nearBlocks(self),
                        other -> isFree[0] &= keepsGap(turned, self, other));
        return isFree[0]
                && TurnRoom.hasRoom(
                        level,
                        animal.blockFilter(),
                        animal.bodySpine(),
                        BodyMass.sizeRatio(animal),
                        animal.position(),
                        animal.getYRot(),
                        (float) (animal.getYRot() + step));
    }

    /** How near the middle of another animal must be for the two trunks to come too near. */
    static double nearBlocks(Body self) {
        BodySpine spine = self.spine();
        double own = self.reach(Math.max(spine.chestReach(), spine.hipReach()));
        return own + Math.max(own, LONGEST_TRUNK) + HerdSpacing.GAP + TURN_MARGIN;
    }

    /** Whether a body that has turned leaves the least gap and the margin to another one. */
    static boolean keepsGap(Trunk turned, Body self, Body other) {
        return other.id().equals(self.id())
                || !HerdSpacing.meetInHeight(self, other)
                || turned.gapTo(Trunk.of(other)) >= HerdSpacing.leastGap(self, other) + TURN_MARGIN;
    }

    /**
     * Lets the animal look once at a newcomer, soon; with {@link #QUEUE_MAX} waiting it does not.
     */
    public void queue(Dinosaur newcomer, long gameTime) {
        this.looks.add(newcomer, gameTime);
    }

    /**
     * Returns the newcomer at which the animal looks in this tick. It begins the next look when
     * that is due and the animal can look. A newcomer that is out of reach or out of sight then
     * gets no look.
     *
     * @param owner the animal to which these looks belong
     * @return {@code null} for none
     */
    public @Nullable Dinosaur current(Dinosaur owner, long gameTime) {
        if (this.looks.isEmpty()) {
            return null;
        }
        this.looks.drop(gameTime, NewcomerLook::isGone);
        if (!mayLook(owner)) {
            return null;
        }
        Predicate<Dinosaur> isInView =
                newcomer ->
                        isWithin(owner, newcomer, TravelKeys.newcomerRadius())
                                && sees(owner, newcomer);
        this.looks.welcome(gameTime, owner.getId(), isInView);
        return this.looks.current(gameTime, owner.getId(), isInView);
    }

    private static boolean isGone(Dinosaur newcomer) {
        return newcomer.isRemoved() || newcomer.isDeadOrDying();
    }

    /**
     * The look that runs and the newcomers that wait for one, the first one first.
     *
     * @param <T> the newcomers
     */
    static final class Looks<T> {
        private record Waiting<T>(T newcomer, long since) {
            private boolean isLate(long gameTime, int mostTicks) {
                return gameTime - this.since >= mostTicks;
            }
        }

        private final List<Waiting<T>> waiting = new ArrayList<>(0);

        /** The newcomers that are not near yet. */
        private final List<Waiting<T>> coming = new ArrayList<>(0);

        private @Nullable T looked;
        private long lookEnd;

        boolean isEmpty() {
            return this.looked == null && this.waiting.isEmpty() && this.coming.isEmpty();
        }

        /** Puts a newcomer last, unless it is there already or the queue is full. */
        void add(T newcomer, long gameTime) {
            this.drop(gameTime, other -> false);
            if (this.waiting.size() < QUEUE_MAX
                    && !newcomer.equals(this.looked)
                    && this.waiting.stream().noneMatch(w -> w.newcomer().equals(newcomer))) {
                this.waiting.add(new Waiting<>(newcomer, gameTime));
            }
        }

        /** Notes a newcomer that is not near yet, unless it is noted or too many are. */
        void expect(T newcomer, long gameTime) {
            if (this.coming.size() < QUEUE_MAX
                    && this.coming.stream().noneMatch(w -> w.newcomer().equals(newcomer))) {
                this.coming.add(new Waiting<>(newcomer, gameTime));
            }
        }

        /**
         * Puts the first newcomer that has come near into the queue, for a look at once. It looks
         * for one in one of {@link #SPREAD_TICKS} ticks, by the id of the animal: that spreads the
         * looks too.
         *
         * @param ownerId the entity id of the animal that looks
         * @param isInView whether a newcomer is near and in sight now
         */
        void welcome(long gameTime, int ownerId, Predicate<? super T> isInView) {
            if (this.coming.isEmpty() || Math.floorMod(gameTime + ownerId, SPREAD_TICKS) != 0) {
                return;
            }
            for (int i = 0; i < this.coming.size(); i++) {
                T newcomer = this.coming.get(i).newcomer();
                if (isInView.test(newcomer)) {
                    this.coming.remove(i);
                    this.add(newcomer, gameTime - SPREAD_TICKS);
                    return;
                }
            }
        }

        /** Ends a look whose time is over, and forgets each newcomer that is late or gone. */
        void drop(long gameTime, Predicate<? super T> isGone) {
            if (this.looked != null && (gameTime >= this.lookEnd || isGone.test(this.looked))) {
                this.looked = null;
            }
            this.waiting.removeIf(w -> w.isLate(gameTime, WAIT_TICKS) || isGone.test(w.newcomer()));
            this.coming.removeIf(
                    w -> w.isLate(gameTime, COMING_TICKS) || isGone.test(w.newcomer()));
        }

        /**
         * Returns the newcomer of the look that runs, and begins the next look when none runs.
         *
         * @param ownerId the entity id of the animal that looks
         * @param isInView asked once when a look begins; with {@code false} the look is off
         */
        @Nullable
        T current(long gameTime, int ownerId, Predicate<? super T> isInView) {
            int delay = Math.floorMod(ownerId, SPREAD_TICKS);
            while (this.looked == null
                    && !this.waiting.isEmpty()
                    && gameTime - this.waiting.getFirst().since() >= delay) {
                T next = this.waiting.removeFirst().newcomer();
                if (isInView.test(next)) {
                    this.looked = next;
                    this.lookEnd = gameTime + LOOK_TICKS;
                }
            }
            return this.looked;
        }
    }
}
