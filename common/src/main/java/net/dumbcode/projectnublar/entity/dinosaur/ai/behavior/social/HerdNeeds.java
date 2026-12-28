package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * What an animal does about its needs while its herd travels. D36 (F2.2): each need has its own permission. On a
 * journey a follower leaves the line to drink only when it is very thirsty, and to eat only when it is very hungry:
 * below {@link #DETOUR_BELOW} of the bar. The same holds for the leader, but for the need whose own walk drives an
 * urgent journey ({@link #mayLeaveFor}). Plan review
 * decision 17: on a roaming journey a follower starts a rest only when its stamina is critical (below
 * {@link #CRITICAL_STAMINA_FACTOR} of the rage threshold; a normal rest starts at the rage threshold), except
 * while the leader rests (P13a ruling Q1: a tired member may lie down then); on an urgent trip it rests
 * whenever it is tired. A follower that is tired from a swim ({@link Dinosaur#isWaterTired}, F2.1) rests on any
 * journey: it may not swim after its herd before that. The leader rests at normal tiredness (P13a ruling 2: no critical gate for the leader;
 * its rest pauses the journey, {@link #isDown}). The leader and every grazing or groupless animal follow
 * their needs as before. In every state, a member does not start a rest while it steps aside for a make-way
 * ask ({@link #mayStartRest}). In its sleep window an animal lies down tired or not, unless its herd travels
 * ({@link #sleepsNow}).
 */
public final class HerdNeeds {

    /** Critical stamina on a roaming journey: below this fraction of the rage threshold (0.2 of the maximum for Gallimimus). */
    static final double CRITICAL_STAMINA_FACTOR = 0.5D;

    /** On a journey an animal leaves for a need only when that bar is below this part of its maximum (D36). */
    static final double DETOUR_BELOW = 0.25D;

    /** What an animal can leave its herd for. */
    public enum Need {
        /** A walk to water, and a drink. */
        WATER,
        /** A walk to a feeder, to food on the ground or to a carcass, a meal there, and a hunt. */
        FOOD
    }

    private HerdNeeds() {
    }

    static boolean isCritical(float current, float max, double threshold) {
        return current < max * threshold;
    }

    /**
     * P13a item 1: an animal is down while it sits down, rests or gets up. The memories cover the ticks the
     * animation states do not: {@code Rest} sets its resting memory before the sit state shows, and sets the
     * getting-up memory one tick before the get-up behaviour starts. {@code HerdLeading} pauses a roaming
     * journey while the leader is down; {@code FollowFormation} sees the pause.
     */
    static boolean isDown(boolean sitting, boolean resting, boolean rising, boolean restingMemory, boolean gettingUpMemory) {
        return sitting || resting || rising || restingMemory || gettingUpMemory;
    }

    /** Returns whether an animal is down: it sits down, rests or gets up. */
    public static boolean isDown(Dinosaur dinosaur) {
        return isDown(dinosaur.isSitting(), dinosaur.isResting(), dinosaur.isRising(),
                BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get()),
                BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.GETTING_UP.get()));
    }

    /** The animal gets up from a rest: the get-up state, or the getting-up memory (fix round 1, item 2). */
    static boolean isRising(Dinosaur dinosaur) {
        return dinosaur.isRising() || BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.GETTING_UP.get());
    }

    /**
     * Task 42 (backlog F2.0 "Sleep windows"): the animal lies down because its sleep window has begun, tired or
     * not. {@code Rest} starts on this or on tiredness, and keeps the sleeper down until the window ends. The rule
     * is the same for a solo animal, a leader and a member. No sleep starts while the animal gets up, off dry
     * ground, with an empty hunger or thirst bar (it must eat or drink; {@code Rest} also gets it up then,
     * unless it is tired), or while its herd travels: a roaming leader lies down through the journey pause ({@link #lieDown}), and an
     * urgent trip ends before the herd sleeps.
     *
     * @param inSleepWindow        the day time is in the species' sleep window
     * @param rising               the animal gets up from a rest ({@link #isRising})
     * @param onDryGround          the animal stands on the ground and not in water
     * @param starvingOrDehydrated its hunger or thirst bar is at zero
     * @param herdTravels          its herd is in the travel state
     */
    static boolean sleepsNow(boolean inSleepWindow, boolean rising, boolean onDryGround, boolean starvingOrDehydrated,
                             boolean herdTravels) {
        return inSleepWindow && !rising && onDryGround && !starvingOrDehydrated && !herdTravels;
    }

    /** {@link #sleepsNow} for an animal: besides tiredness, the start test of {@code Rest}. */
    public static boolean sleepsNow(Dinosaur dinosaur) {
        long dayTime = dinosaur.level().getOverworldClockTime();
        return sleepsNow(dinosaur.getSpeciesData().inSleepWindow(dayTime),
                isRising(dinosaur), dinosaur.onGround() && !dinosaur.isInWater(),
                DinoNeedsUtils.isDehydratedOrStarving(dinosaur), isKeptAwake(dinosaur));
    }

    private static boolean isKeptAwake(Dinosaur animal) {
        DinoGroup herd = herdOf(animal);
        return isOnJourney(animal, herd)
                && !(animal.isYoung() && sleepsWithLeader(herd.pause(), herd.leaderRising()));
    }

    /**
     * Whether a young of a herd on a journey may sleep in its window: while the leader rests. A member gets
     * its sign to lie down at its rest spot then ({@link #lieDown}); a young has no such spot.
     */
    static boolean sleepsWithLeader(JourneyPolicy.Pause pause, boolean leaderRising) {
        return pause == JourneyPolicy.Pause.REST && !leaderRising;
    }

    /**
     * Makes the animal lie down: {@code Rest} starts on a later brain tick when the needs rule allows it
     * ({@link #mayRest}). In the species' sleep window the rest lasts until the window ends, whatever its stamina;
     * outside it the rest ends at full stamina. P13a rulings Q1 and Q2: the leader on a roaming journey in its sleep
     * window, and a member at its rest spot while the herd rests. The group remembers an animal this marked tired
     * (fix round 1, item 5), so the mark is dropped again if it never rests ({@link #dropUnusedTired}).
     */
    static void lieDown(Dinosaur dinosaur, DinoGroup group) {
        if (!BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_TIRED.get())) {
            BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_TIRED.get(), true);
            group.markTired(dinosaur.getUUID());
        }
    }

    /**
     * Fix round 1, item 5: clears the tired memory that {@link #lieDown} set on an animal that never started
     * {@code Rest} (it is not down) and is not really tired, so it does not sit down later for nothing.
     */
    static void dropUnusedTired(Dinosaur dinosaur) {
        if (!isDown(dinosaur) && !DinoNeedsUtils.isTired(dinosaur)) {
            BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_TIRED.get());
        }
    }

    /**
     * Returns whether an animal may walk to water or food now, or drink or eat where it is. An animal whose herd is
     * on no journey may do so at any time. A young has the rule of a follower of the herd of its adult.
     *
     * @param animal the animal
     * @param need   what the walk or the meal is for
     */
    public static boolean mayLeaveFor(Dinosaur animal, Need need) {
        DinoGroup group = herdOf(animal);
        if (!isOnJourney(animal, group)) {
            return true;
        }
        boolean leads = group.isLeader(animal.getUUID());
        return switch (need) {
            case WATER -> mayLeaveFor(need, DinoNeedsUtils.getCurrentThirst(animal), DinoNeedsUtils.getMaxThirst(animal), leads, group.journey());
            case FOOD -> mayLeaveFor(need, DinoNeedsUtils.getCurrentHunger(animal), DinoNeedsUtils.getMaxHunger(animal), leads, group.journey());
        };
    }

    /**
     * The rule of {@link #mayLeaveFor(Dinosaur, Need)} (D36). Only the leader of an urgent journey that its own need
     * walk started is exempt, and only for that need. A dragged leader has no such need, so the threshold holds for
     * it until its own walk takes the journey over.
     *
     * @param current the bar of that need
     * @param max     its maximum
     * @param leads   the animal leads the herd
     * @param journey the journey of its herd
     */
    static boolean mayLeaveFor(Need need, float current, float max, boolean leads, JourneyState journey) {
        return !journey.journeyActive() || leads && need == journey.need() || isCritical(current, max, DETOUR_BELOW);
    }

    /**
     * The need for which an animal walks to its walk target; {@code null} for a walk with no need, such as a stroll
     * or the way of a tired swimmer to a bank. The walk to a feeder goes to a block beside it. A hunter that looks for
     * prey or runs after it wants food.
     */
    static @Nullable Need needOfWalk(Dinosaur animal, WalkTarget walk) {
        if (animal.seeksBank()) {
            return null;
        }
        if (walk.getTarget() instanceof EntityTracker tracker) {
            Entity goal = tracker.getEntity();
            return goal instanceof ItemEntity || goal instanceof CarcassEntity || goal == animal.huntTarget() ? Need.FOOD : null;
        }
        BlockPos goal = walk.getTarget().currentBlockPosition();
        if (goal.equals(BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get()))) {
            return Need.WATER;
        }
        BlockPos feeder = BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        boolean isFood = feeder != null && goal.distManhattan(feeder) == 1 || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.HUNTING.get());
        return isFood ? Need.FOOD : null;
    }

    /** Whether an animal eats or drinks where it is, from the moment at which it stops for that. */
    public static boolean eatsOrDrinks(Dinosaur animal) {
        return animal.isEating() || animal.isDrinking() || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_EATING.get())
                || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    /**
     * Playtest 4 fix P12b, fix round 2: a rest may start only when no make-way side step is in progress
     * ({@code HerdMoveControl.sideStepping}, the wait through its get-up included) and the needs allow it.
     * The leader's ask gets a resting member up ({@link HerdBodies#answersMakeWay}); a member that is still
     * tired would otherwise start {@code Rest} again as its get-up ends and lie down in the leader's line
     * before it steps aside, and the leader would wait again and again. Once the step ends, it may rest
     * where it stands, out of the line.
     *
     * @param sideStepping a make-way side step is in progress
     * @param needsAllow   the needs rule allows a rest ({@link #mayRest})
     */
    static boolean mayStartRest(boolean sideStepping, boolean needsAllow) {
        return !sideStepping && needsAllow;
    }

    /**
     * Start condition for {@code Rest} in {@code Dinosaur.getIdleBehaviours}: a rest begun before a journey ends on
     * its own. Never while a make-way side step is in progress ({@link #mayStartRest}).
     */
    public static boolean mayRest(Dinosaur dinosaur) {
        boolean sideStepping = dinosaur.getMoveControl() instanceof HerdMoveControl control && control.sideStepping();
        return mayStartRest(sideStepping, needsAllowRest(dinosaur));
    }

    /**
     * The needs part of {@link #mayRest}: a travelling follower rests only when its stamina is critical, except
     * on an urgent trip and while the leader rests on a roaming journey (P13a ruling Q1: a tired member lies
     * down in its slot, or at its rest spot once the herd spreads out). An animal that is tired from a swim may
     * always rest: the water is closed to it until it has rested, so it cannot follow in any case.
     */
    private static boolean needsAllowRest(Dinosaur dinosaur) {
        if (dinosaur.isWaterTired()) {
            return true;
        }
        DinoGroup group = herdOf(dinosaur);
        // A drag is urgent but has no need behind it: followers rest only when critical, as on a roaming journey.
        if (!isTravellingFollower(dinosaur, group) || group.journeyKind() == JourneyPolicy.Kind.URGENT && !group.dragged()
                || group.pause() == JourneyPolicy.Pause.REST) {
            return true;
        }
        double threshold =
                dinosaur.getSpeciesData().carriedOver().rageThreshold() * CRITICAL_STAMINA_FACTOR;
        return isCritical(DinoNeedsUtils.getCurrentStamina(dinosaur), DinoNeedsUtils.getMaxStamina(dinosaur), threshold);
    }

    private static boolean isTravellingFollower(Dinosaur dinosaur, @Nullable DinoGroup group) {
        return isOnJourney(dinosaur, group) && !group.isLeader(dinosaur.getUUID());
    }

    /**
     * Returns whether an animal is on a journey as a member of its herd: not one that a fence cuts off from it. The
     * client gets this answer. It is {@code false} for a young, but the rules above hold for a young too.
     */
    public static boolean travels(Dinosaur animal) {
        return isOnJourney(animal, GroupManager.groupOf(animal));
    }

    /**
     * The herd whose journey counts for an animal: its own, or that of the adult of a young; {@code null} with none.
     * A young that has lost its adult lives by its own needs: it does not follow any more ({@link CalfFollow}), and
     * its herd can stand on a journey for days in land that is not loaded.
     */
    private static @Nullable DinoGroup herdOf(Dinosaur animal) {
        DinoGroup group = GroupManager.groupOf(animal);
        if (group != null || !animal.isYoung()) {
            return group;
        }
        Dinosaur adult = HerdYoung.adultOf(animal);
        return adult != null && CalfFollow.isInReach(animal, adult) ? GroupManager.groupOf(adult) : null;
    }

    private static boolean isOnJourney(Dinosaur animal, @Nullable DinoGroup group) {
        return group != null && group.state() == HerdState.TRAVEL && !RoomRecords.isCutOff(animal);
    }
}
