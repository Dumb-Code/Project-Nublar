# Designs H1 to H7: stalking, courage, character, anger and horns

From Raxiores Of Raxiore 0.6 (catalogue 12, rows XC). Ledger: `28_ledger_ror_rest.md`.

| Design | Package | New behaviour is on or off at the start |
|---|---|---|
| H1 The raptor stops when you look at it | F2.19 | on (lead, 2026-12-28), Velociraptor only |
| H2 It counts its chances before it stands | F2.21 | on (lead, 2026-12-28), one calculation with CO2 |
| H3 Each animal has a character that it inherits | F2.3 | the genes part on; the birth draw is an idea |
| H4 Four stages of anger that you can read | none: an idea | not built |
| H5 A horn breaks off and grows back | none: an idea | not built |
| H6 Two Triceratops lock horns over the lead | none: an idea | not built |
| H7 Horsetail at the water, fallen trunks in the forest | R01 | on; the trunks are not in R01's scope yet |

**How this was checked.** All Java blocks were compiled and their tests run in a scratch copy of the mod, with the small additions that each design names. Nothing ran in the game. Every number is a start value for the playtest unless a source stands beside it.

**Clips.** Each clip named here was found in the species' own file under `geckolib/animations/entity`, and its bones were compared with the model. No design needs a new clip.

**Sounds.** The only animal sounds in the mod are those of the T. rex. The snort of H4, the roars of H4 and H6 and the crack of H5 wait for F2.15. Until then the animals are silent there. They must not borrow the T. rex roar.

**The charge.** The charge that gathers pace (XC39, XC55) is covered by G1 in `37_designs_creatures.md`, which moves the animal, and CO6 in `36_designs_combat.md`, which sets the force.

---

## H1. The raptor stops when you look at it

**What the player sees.** You walk home through the trees. A Velociraptor stands 15 blocks away and looks at you. When you look at it, it stands quite still, or it slips behind a trunk that is near. You look away for a moment. It is nearer now, and stands still again. You walk on, and it keeps up behind you, out of reach. Walk for 10 seconds without a look over your shoulder, or let it get within 8 blocks behind you, and it attacks, with no roar before it. A stare holds it for 30 seconds. After that it grows bolder.

Walk straight at a raptor that has no pack, and it leaves for good, backs off and comes back, or attacks. In a pack only the one that you look at stands still, and the others come closer.

**Why it beats the plan.** The plan ends a stalk when the prey takes the hunter as a threat (D521). A player never does that in the game's sense, so a raptor walks at you at half pace whether you look at it or not. Here your own view is the control. No new clip: a raptor that stands still needs none, and it creeps with `move.walk` as the plan has it. On the Nublar model `stalk` (2.5 s, all 112 bones fit) can take over when F2.10 releases it. The Sorna model has no `stalk` and no main idle, so there it stands quite still, which suits this.

**Package:** F2.19. **Rows:** XC77, XC80 to XC82, XC85 to XC87, XC89, LC129, LC155.

**Who.** The Velociraptor, when its prey is a player. Every other hunter and every other prey keep the rules of F2.19.

**Under a stare: stand still or slip away** (`StalkAnswers.slipsIntoCover`). It decides once, when the stare begins, and holds to it until you look away. The score is the sum of three parts, and above 0 it slips away. One time in four it does the other thing. With no cover within 8 blocks it always stands still.

| Part | Value |
|---|---|
| Cover | 1 beside it, 0 at 4 blocks, −1 at 8 |
| Distance to you | 0 at 10 blocks, 1 at 20, −1 at 0 |
| Character | −0.5 × courage |

**When you walk straight at a lone raptor** (`StalkAnswers.toWalkUp`). It decides when you have walked at it for 10 ticks. From 0.75 on it attacks, at −1.25 or less it leaves, and between them it backs off. One time in four it does one of the two other things.

| Part | Value |
|---|---|
| Courage and hunger | the mean of courage (−1 to 1) and hunger (−1 just hungry enough to hunt, 1 starving) |
| Your weapon and armour | 1 − danger, held to −1 and 1. The danger is that of CO2 (`36_designs_combat.md`): 0.5 for bare hands, 1.15 for an iron sword, 2.35 for full diamond |
| Distance | 1 at 4 blocks and less, 0 at 6, −1 at 8 and more |

| A raptor of middling courage, half hungry | 12 blocks | 6 blocks | 3 blocks |
|---|---|---|---|
| Bare hands | backs off | backs off | attacks |
| Iron sword | backs off | backs off | attacks |
| Full diamond with sword | leaves | backs off | backs off |

A bold and starving one attacks a player with bare hands from 6 blocks. A timid one leaves when it sees an iron sword from 12.

- **Leaves:** the hunt ends, it walks away, and the hunt cooldown of F2.19 starts.
- **Backs off:** it walks away for 100 ticks. When you stop, it stalks on. When you catch up with it (4 blocks), it decides once more.
- **Attacks:** as at the end of a stalk. It needs a third of its stamina and at most 2 × the spring distance (the rush limits of D709); else it backs off.

**The nerve** says when it stops waiting. `GazeStalk` asks for a step every 5 ticks. What do you see? Behind your back by more than 120° (D709): back turned. Within 60° of the middle of your view, in sight and at most 24 blocks away: watched. Else unseen. The look itself is vanilla's `LivingEntity.isLookingAtMe`, with the cone of the Creaking (0.5).

| The player | Nerve per tick | The hunter |
|---|---|---|
| looks elsewhere | +0.001 | creeps at half its walk; runs after a player who walks off, up to 12 blocks behind him |
| has his back turned | +0.003 | the same; strikes within the spring distance (8 blocks) |
| sprints away (0.25 blocks per tick or more) | +0.006 | runs after him, soon strikes |
| stares | −0.002 down to 0.2; after 600 ticks of it +0.001 | stands still or slips into cover |

It strikes at nerve 1, but only within the rush limits; else it gives up and slips away. It also strikes within 4 blocks (5 ticks of the player's walk counted ahead), when it is hurt, and after 2,400 ticks. It gives up below the health at which it would leave a fight: 20 to 40 % by courage (H2).

**When it cannot see you** it does not know where you are. It walks to the place where it saw you last, and it does not strike through a wall. After 100 ticks the stalk is over and the lost-prey search of D712 goes on. When it sees you again, it may stalk you again.

**With the genes.** The spring distance is that of D709 (6 to 14). The start nerve is 0.4 + 0.2 × courage. A stare holds it for 600 × (1 + 0.3 × patience) ticks: a hasty animal loses its respect sooner (528 ticks at aggression +100 %, 708 at Composure +100 %).

**Start values.** From the lead's answers: 4, 8 and 10 blocks, one time in four, 30 seconds. 8 blocks and the rush limits: D709. 2,400 ticks: the mod. 60° and 120°: vanilla's Creaking and D709. The sizes of the parts of both scores and the rest are own.

**What F2.19 still has to build**

1. **The way to cover.** This code decides, walks to a place that it gets, and goes on when it is hidden. It does not look for the place. F2.19 brings that search for the ambush already ("Hidden spot", BD-37 rows B58b and M115b): 4 points, a line from 1.6 blocks up that must not see the point, and one budgeted path per point. The stalk needs the same search with two other inputs: points 2 to 8 blocks from the raptor in place of 4 to 8 from the water, and the player's eyes in place of the stand point. Until it exists the function gives null, and the raptor always stands still.
2. **No roar after a stalk.** The threat display of F2.21 comes before the first hit on a player. A hunt that comes out of a stalk skips it. F2.21 needs one flag beside the attack target for that, set at `STRIKE` and cleared with the target. An open attack with no stalk keeps its roar.
3. **The hunt style (D709).** The behaviour runs in both stalk styles and not in the rush.
4. **The hunt watchdog (D389)** ends a hunt after 200 ticks with no progress. Its clock stands still only in a step in which the raptor stands or hides under a stare (`FREEZE`, `SLIP_AWAY`).
5. **The pack.** The pack hunt gives the places and the call. Three things belong to it: a member with a place creeps to that place and not straight at the player; the first strike of a member is the call; at the call the manager sets `setStalking(false)` on each member, which ends its stalk. The clock of the call (30 to 120 ticks, D709) runs only in ticks in which the player watches no member, for a Velociraptor pack that hunts a player. Else every pack attacks before a stare can mean anything.
6. **The hunt cooldown** (`needs.hunt_cooldown_seconds`). Without it a raptor that left picks the same player again at once and hunts him the present way. So H1 must land with or after it.

**State.** `GazeStalk` in the behaviour, for one player: nerve, ticks watched, the two answers. Server only, not saved: after a reload the hunt starts new. No synced value.

**Keys** (`SpeciesCoreConfig`, new group `hunt.gaze`): `enabled` (true), `stare_patience_ticks` (600), `longest_ticks` (2,400).

**Cost at 100 animals.** Only a raptor that stalks a player pays: per 5 ticks at most three lines through the blocks and a few attribute reads, and one cover search per stare. The steps are spread by entity id. If all 100 stalked players at once, that would be at most 60 lines per tick (calculated).

**Where it is called**

- `Dinosaur.getFightingBehaviours` (3059): `StalkPlayer` goes in front of the walk to the target, and that walk gets a condition:

```text
new StalkPlayer(
        hunter -> new GazeStalk(
                Rules.DEFAULTS,                     // with the keys of hunt.gaze
                springBlocks(hunter),               // D709, F2.19
                hunter.temperament(),               // H3, F2.3
                StalkPlayer.hungerNeed(hunter),
                hunter.getRandom()::nextDouble),
        coverSearch::nearest)                       // F2.19; until then (hunter, player) -> null
        .startCondition(hunter -> hunter instanceof VelociraptorEntity),
new SetWalkTargetToAttackTarget<Dinosaur>()
        .speedModifier((attacker, target) -> attacker.runModifier())
        .startCondition(hunter -> !hunter.isStalking()),
```

- `Dinosaur` gets a plain server field `stalking` with `isStalking()` and `setStalking(boolean)`. `DinosaurFieldsTest` gets a `notSaved` row for it: the behaviour sets it, and no behaviour runs through a load.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/StalkAnswers.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * What a stalking raptor answers to a player: to a stare, and to a walk straight at it. Each answer
 * is a score of several things that count together, and about one time in four the raptor does
 * something else. All numbers are start values.
 *
 * <p>Pure: no Minecraft type. {@link GazeStalk} asks it once per stare and once per approach.
 */
final class StalkAnswers {
    /** What a lone raptor does when a player walks straight at it. */
    enum WalkUp {
        /** It ends the hunt and goes. */
        LEAVE,
        /** It walks away for some seconds, and then stalks on. */
        BACK_OFF,
        /** It stops waiting and attacks. */
        ATTACK
    }

    /** One time in four the raptor does something else than its score says. */
    static final double SURPRISE = 0.25;

    /** At this way to the cover the cover itself speaks neither for it nor against it. */
    private static final double NEAR_COVER_BLOCKS = 4;

    /** A cover farther away than this is none. */
    private static final double FARTHEST_COVER_BLOCKS = 8;

    /** Farther from the player than this it would rather slip away, and nearer stand still. */
    private static final double SLIP_BLOCKS = 10;

    private static final double SLIP_RANGE_BLOCKS = 10;
    private static final double COURAGE_IN_STARE = 0.5;

    /** The middle between 4 blocks, where the distance speaks for an attack, and 8. */
    private static final double WALK_UP_BLOCKS = 6;

    private static final double WALK_UP_RANGE_BLOCKS = 2;
    private static final double ATTACK_FROM = 0.75;
    private static final double LEAVE_UP_TO = -1.25;

    private StalkAnswers() {
        throw new AssertionError("No StalkAnswers instances");
    }

    /**
     * Returns whether the raptor slips into cover under a stare, and does not stand still.
     *
     * @param coverBlocks the way to the nearest cover; infinite with none
     * @param distanceBlocks how far away the player is
     * @param courage -1 (timid) to 1 (bold)
     * @param roll a random number, 0 to 1
     */
    static boolean slipsIntoCover(
            double coverBlocks, double distanceBlocks, double courage, double roll) {
        if (coverBlocks > FARTHEST_COVER_BLOCKS) {
            return false;
        }
        double score =
                unit(1 - coverBlocks / NEAR_COVER_BLOCKS)
                        + unit((distanceBlocks - SLIP_BLOCKS) / SLIP_RANGE_BLOCKS)
                        - COURAGE_IN_STARE * unit(courage);
        boolean slips = score > 0;
        return roll < SURPRISE ? !slips : slips;
    }

    /**
     * Returns the answer to a player who walks straight at a raptor with no pack.
     *
     * @param courage -1 (timid) to 1 (bold)
     * @param hungerNeed 0 (just hungry enough to hunt) to 1 (starving)
     * @param danger how strong it takes the player to be against itself, with his weapon and his
     *     armour; 1 for an even fight
     * @param distanceBlocks how far away the player is
     * @param roll a random number, 0 to 1
     */
    static WalkUp toWalkUp(
            double courage, double hungerNeed, double danger, double distanceBlocks, double roll) {
        double score =
                (unit(courage) + unit(2 * hungerNeed - 1)) / 2
                        + unit(1 - danger)
                        + unit((WALK_UP_BLOCKS - distanceBlocks) / WALK_UP_RANGE_BLOCKS);
        WalkUp usual = WalkUp.BACK_OFF;
        if (score >= ATTACK_FROM) {
            usual = WalkUp.ATTACK;
        } else if (score <= LEAVE_UP_TO) {
            usual = WalkUp.LEAVE;
        }
        if (roll >= SURPRISE) {
            return usual;
        }
        WalkUp surprise = roll < SURPRISE / 2 ? WalkUp.LEAVE : WalkUp.ATTACK;
        return surprise == usual ? WalkUp.BACK_OFF : surprise;
    }

    private static double unit(double value) {
        return Math.clamp(value, -1.0, 1.0);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/StalkAnswersTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.StalkAnswers.WalkUp;
import org.junit.jupiter.api.Test;

class StalkAnswersTest {
    private static final double AS_USUAL = 0.5;
    private static final double MIDDLING = 0;
    private static final double HALF_HUNGRY = 0.5;
    private static final double NO_COVER = Double.POSITIVE_INFINITY;

    // How strong a raptor takes a player to be (CO2).
    private static final double BARE_HANDS = 0.5;
    private static final double IRON_SWORD = 1.15;
    private static final double FULL_DIAMOND = 2.35;

    @Test
    void farAwayItSlipsIntoANearCoverAndCloseByItStandsStill() {
        assertTrue(slips(2, 15, MIDDLING));
        assertFalse(slips(2, 5, MIDDLING));
        assertFalse(slips(6, 10, MIDDLING), "the cover is too far away");
    }

    @Test
    void aTimidOneSlipsAwayWhereABoldOneStands() {
        assertTrue(slips(4, 10, -1));
        assertFalse(slips(4, 10, 1));
    }

    @Test
    void withNoCoverItAlwaysStandsStill() {
        for (double roll = 0; roll < 1; roll += 0.05) {
            assertFalse(StalkAnswers.slipsIntoCover(NO_COVER, 20, -1, roll));
        }
    }

    @Test
    void theDistanceMovesTheAnswerToAWalkUp() {
        assertEquals(WalkUp.BACK_OFF, answer(MIDDLING, HALF_HUNGRY, BARE_HANDS, 12));
        assertEquals(WalkUp.BACK_OFF, answer(MIDDLING, HALF_HUNGRY, BARE_HANDS, 6));
        assertEquals(WalkUp.ATTACK, answer(MIDDLING, HALF_HUNGRY, BARE_HANDS, 3));
    }

    @Test
    void weaponAndArmourMoveTheAnswerToAWalkUp() {
        assertEquals(WalkUp.BACK_OFF, answer(MIDDLING, HALF_HUNGRY, IRON_SWORD, 12));
        assertEquals(WalkUp.LEAVE, answer(MIDDLING, HALF_HUNGRY, FULL_DIAMOND, 12));
        assertEquals(WalkUp.BACK_OFF, answer(MIDDLING, HALF_HUNGRY, FULL_DIAMOND, 3));
    }

    @Test
    void courageAndHungerMoveTheAnswerToAWalkUp() {
        assertEquals(WalkUp.LEAVE, answer(-0.5, HALF_HUNGRY, IRON_SWORD, 12));
        assertEquals(WalkUp.BACK_OFF, answer(0.5, HALF_HUNGRY, IRON_SWORD, 12));
        assertEquals(WalkUp.BACK_OFF, answer(MIDDLING, 0, BARE_HANDS, 6));
        assertEquals(WalkUp.ATTACK, answer(MIDDLING, 1, BARE_HANDS, 6));
    }

    @Test
    void oneTimeInFourItDoesSomethingElse() {
        int stands = 0;
        Map<WalkUp, Integer> walkUps = new EnumMap<>(WalkUp.class);
        int rolls = 1_000;
        for (int i = 0; i < rolls; i++) {
            double roll = (i + 0.5) / rolls;
            stands += StalkAnswers.slipsIntoCover(2, 15, MIDDLING, roll) ? 0 : 1;
            walkUps.merge(
                    StalkAnswers.toWalkUp(MIDDLING, HALF_HUNGRY, FULL_DIAMOND, 12, roll),
                    1,
                    Integer::sum);
        }
        assertEquals(250, stands);
        assertEquals(
                Map.of(WalkUp.LEAVE, 750, WalkUp.BACK_OFF, 125, WalkUp.ATTACK, 125), walkUps);
    }

    private static boolean slips(double cover, double distance, double courage) {
        return StalkAnswers.slipsIntoCover(cover, distance, courage, AS_USUAL);
    }

    private static WalkUp answer(double courage, double hunger, double danger, double distance) {
        return StalkAnswers.toWalkUp(courage, hunger, danger, distance, AS_USUAL);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/GazeStalk.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Objects;
import java.util.function.DoubleSupplier;
import net.dumbcode.projectnublar.api.dinosaur.StandOrRun;
import net.dumbcode.projectnublar.api.dinosaur.Temperament;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.StalkAnswers.WalkUp;

/**
 * How one raptor stalks a player who can look back at it (F2.19). It creeps while the player looks
 * elsewhere, stands still or slips into cover while the player looks at it, and strikes when the
 * player turns the back on it. Its nerve decides when it stops waiting: it grows while nobody
 * watches and while the player runs, and it falls while the player stares. When a player walks
 * straight at a raptor with no pack, {@link StalkAnswers} says if it leaves, backs off or attacks.
 *
 * <p>Pure: no Minecraft type. One object per stalk, on the server thread. A reload ends the stalk.
 */
public final class GazeStalk {
    private static final double FULL_NERVE = 1.0;

    /** What the player sees of the hunter. */
    public enum Sight {
        /** The hunter is in the middle of the player's view, with nothing between them. */
        WATCHED,
        /** The player looks past the hunter, or something hides it. */
        UNSEEN,
        /** The hunter is behind the player. */
        BACK_TURNED
    }

    /** What the hunter does until the next step. */
    public enum Move {
        /** Walks at the player at stalking pace. */
        CREEP,
        /** Runs after a player who walks off, to stay some blocks behind. */
        FOLLOW,
        /** Walks to the place where it saw the player last. */
        SEARCH,
        /** Stands still and looks at the player. */
        FREEZE,
        /** Walks to the cover. */
        SLIP_AWAY,
        /** Walks away from a player who comes at it. */
        BACK_OFF,
        /** Ends the stalk and attacks. */
        STRIKE,
        /** Ends the stalk; the hunt goes on with the search for lost prey (D712). */
        LOST,
        /** Ends the hunt. */
        GIVE_UP
    }

    /**
     * The numbers of a stalk. Every gain and loss is a share of full nerve per tick.
     *
     * @param springBlocks from this near the hunter strikes at a turned back
     * @param cornerBlocks from this near it bites, whatever the player looks at
     * @param unseenGain gain while the player looks elsewhere
     * @param backGain gain while the player's back is turned
     * @param fleeGain gain while the player runs away from it
     * @param stareLoss loss while the player stares; it never takes the last {@code stareFloor}
     * @param stareFloor the nerve that a stare alone leaves
     * @param starePatienceTicks after so many watched ticks a stare no longer impresses it
     * @param longestTicks after so many ticks it strikes or gives up
     */
    public record Rules(
            double springBlocks,
            double cornerBlocks,
            double unseenGain,
            double backGain,
            double fleeGain,
            double stareLoss,
            double stareFloor,
            int starePatienceTicks,
            int longestTicks) {
        /** The start values, for an animal with no gene edit. Tuned in game. */
        public static final Rules DEFAULTS =
                new Rules(8, 4, 0.001, 0.003, 0.006, 0.002, 0.2, 600, 2_400);

        /** The most hasty and the most patient animal lose their respect so much sooner or later. */
        private static final double PATIENCE_SPREAD = 0.3;

        /**
         * Returns these numbers for one animal.
         *
         * @param spring its spring distance (D709: 6 to 14 blocks by its genes)
         * @param patience -1 (hasty) to 1 (patient); a hasty one is impressed for a shorter time
         */
        public Rules forAnimal(double spring, double patience) {
            int stare = (int) Math.round(this.starePatienceTicks * (1 + PATIENCE_SPREAD * patience));
            return new Rules(spring, this.cornerBlocks, this.unseenGain, this.backGain,
                    this.fleeGain, this.stareLoss, this.stareFloor, stare, this.longestTicks);
        }
    }

    /**
     * What the hunter knows at one step.
     *
     * @param sight what the player sees of it
     * @param seesPlayer whether nothing stands between it and the player
     * @param distanceBlocks how far away the player is
     * @param closingBlocksPerTick how fast the player comes nearer by its own walk; below 0 it goes
     * @param healthShare the health of the hunter, 0 to 1
     * @param canRush whether it has the stamina for a rush
     * @param isAlone whether it has no pack
     * @param danger how strong it takes the player to be against itself; 1 for an even fight
     * @param coverBlocks the way to the nearest cover; infinite with none
     */
    public record View(
            Sight sight,
            boolean seesPlayer,
            double distanceBlocks,
            double closingBlocksPerTick,
            double healthShare,
            boolean canRush,
            boolean isAlone,
            double danger,
            double coverBlocks) {
        /**
         * Checks the sight.
         *
         * @throws NullPointerException if {@code sight} is null
         */
        public View {
            Objects.requireNonNull(sight, "sight");
        }
    }

    /** The player's walk is 0.216 blocks per tick; slower than this it stands or turns. */
    private static final double MOVES_BLOCKS_PER_TICK = 0.08;

    /** Between a player's walk (0.216) and sprint (0.28): from here he runs away. */
    private static final double FLEES_BLOCKS_PER_TICK = 0.25;

    /** It rushes from at most so many times the spring distance (D709). */
    private static final double RUSH_DISTANCES = 2;

    /** The hunter reckons with so many ticks of the player's walk when it judges the distance. */
    private static final double LOOK_AHEAD_TICKS = 5;

    /** It runs after a player who walks off only when he is so much beyond the spring distance. */
    private static final double FOLLOW_MARGIN_BLOCKS = 4;

    /** A player who walked straight at it for so long means it. */
    private static final int WALK_UP_TICKS = 10;

    /** It backs off for so long, or until the player has caught up, and then looks again. */
    private static final int BACK_OFF_TICKS = 100;

    /** After so many ticks with no sight of the player the stalk is over (D712). */
    private static final int LONGEST_BLIND_TICKS = 100;

    private static final double MIDDLING_NERVE = 0.4;
    private static final double COURAGE_IN_NERVE = 0.2;

    private final Rules rules;
    private final double courage;
    private final double hungerNeed;
    private final DoubleSupplier random;
    private double nerve;
    private int watchedTicks;
    private int ticks;
    private int blindTicks;
    private int walkUpTicks;
    private int backOffTicks;
    private boolean backsOffFromFar;
    private boolean isStaredAt;
    private boolean slipsAway;
    private boolean struck;

    /**
     * Starts a stalk.
     *
     * @param rules the numbers for this kind of hunter ({@link Rules#DEFAULTS})
     * @param spring the spring distance of this hunter, in blocks (D709)
     * @param nature its character
     * @param hungerNeed 0 (just hungry enough to hunt) to 1 (starving)
     * @param random gives numbers from 0 to 1
     * @throws NullPointerException if {@code rules}, {@code nature} or {@code random} is null
     */
    public GazeStalk(
            Rules rules,
            double spring,
            Temperament nature,
            double hungerNeed,
            DoubleSupplier random) {
        this.rules = rules.forAnimal(spring, nature.patience());
        this.courage = nature.courage();
        this.hungerNeed = hungerNeed;
        this.random = Objects.requireNonNull(random, "random");
        this.nerve = MIDDLING_NERVE + COURAGE_IN_NERVE * this.courage;
    }

    /** Returns the nerve now, 0 to 1, for the debug page. */
    public double nerve() {
        return this.nerve;
    }

    /** Ends the waiting at once: the hunter was hurt. */
    public void provoke() {
        this.struck = true;
    }

    /**
     * Decides what the hunter does next.
     *
     * @param view what it knows now
     * @param elapsedTicks the ticks since the last step
     * @return the move until the next step; after a {@link Move#STRIKE} always that again, but for
     *     a hunter that is hurt too much
     */
    public Move step(View view, int elapsedTicks) {
        this.ticks += elapsedTicks;
        if (view.healthShare() < StandOrRun.breakOffHealth(this.courage, false)) {
            return Move.GIVE_UP;
        }
        if (this.struck) {
            return Move.STRIKE;
        }
        if (!view.seesPlayer()) {
            this.isStaredAt = false;
            this.blindTicks += elapsedTicks;
            return this.blindTicks >= LONGEST_BLIND_TICKS ? Move.LOST : Move.SEARCH;
        }
        this.blindTicks = 0;

        boolean isWatched = view.sight() == Sight.WATCHED;
        boolean isWalkUp = isWatched && view.closingBlocksPerTick() > MOVES_BLOCKS_PER_TICK;
        this.watchedTicks += isWatched ? elapsedTicks : 0;
        this.walkUpTicks = isWalkUp ? this.walkUpTicks + elapsedTicks : 0;
        this.nerve =
                Math.clamp(this.nerve + this.change(view) * elapsedTicks, 0.0, FULL_NERVE);
        if (this.backOffTicks > 0 && !(this.backsOffFromFar && this.isInReach(view))) {
            this.backOffTicks -= elapsedTicks;
            return Move.BACK_OFF;
        }
        if (isWalkUp && view.isAlone()) {
            return this.answerWalkUp(view);
        }
        if (this.seesItsChance(view)) {
            return this.strike();
        }
        if (this.nerve >= FULL_NERVE || this.ticks >= this.rules.longestTicks()) {
            return this.mayRush(view) ? this.strike() : Move.GIVE_UP;
        }
        return isWatched ? this.answerStare(view) : this.approach(view);
    }

    private Move strike() {
        this.struck = true;
        return Move.STRIKE;
    }

    private Move answerWalkUp(View view) {
        if (this.walkUpTicks < WALK_UP_TICKS) {
            return Move.FREEZE;
        }
        WalkUp answer =
                StalkAnswers.toWalkUp(
                        this.courage,
                        this.hungerNeed,
                        view.danger(),
                        view.distanceBlocks(),
                        this.random.getAsDouble());
        if (answer == WalkUp.LEAVE) {
            return Move.GIVE_UP;
        }
        if (answer == WalkUp.ATTACK && this.mayRush(view)) {
            return this.strike();
        }
        this.backOffTicks = BACK_OFF_TICKS;
        this.backsOffFromFar = !this.isInReach(view);
        return Move.BACK_OFF;
    }

    /** It decides at the start of a stare and holds to it until the player looks away. */
    private Move answerStare(View view) {
        if (!this.isStaredAt) {
            this.isStaredAt = true;
            this.slipsAway =
                    StalkAnswers.slipsIntoCover(
                            view.coverBlocks(),
                            view.distanceBlocks(),
                            this.courage,
                            this.random.getAsDouble());
        }
        return this.slipsAway ? Move.SLIP_AWAY : Move.FREEZE;
    }

    private Move approach(View view) {
        this.isStaredAt = false;
        boolean goesOff = view.closingBlocksPerTick() < -MOVES_BLOCKS_PER_TICK;
        boolean isFar = view.distanceBlocks() >= this.rules.springBlocks() + FOLLOW_MARGIN_BLOCKS;
        return goesOff && isFar ? Move.FOLLOW : Move.CREEP;
    }

    /** The change of the nerve per tick. */
    private double change(View view) {
        if (view.closingBlocksPerTick() < -FLEES_BLOCKS_PER_TICK) {
            return this.rules.fleeGain();
        }
        return switch (view.sight()) {
            case BACK_TURNED -> this.rules.backGain();
            case UNSEEN -> this.rules.unseenGain();
            case WATCHED -> this.stareChange();
        };
    }

    private double stareChange() {
        if (this.watchedTicks > this.rules.starePatienceTicks()) {
            return this.rules.unseenGain();
        }
        return this.nerve > this.rules.stareFloor() ? -this.rules.stareLoss() : 0;
    }

    private boolean mayRush(View view) {
        return view.canRush()
                && view.distanceBlocks() <= this.rules.springBlocks() * RUSH_DISTANCES;
    }

    private boolean isInReach(View view) {
        double soon = view.distanceBlocks() - LOOK_AHEAD_TICKS * view.closingBlocksPerTick();
        return soon <= this.rules.cornerBlocks();
    }

    /** Whether the player is in reach, or has his back turned within the spring distance. */
    private boolean seesItsChance(View view) {
        return this.isInReach(view)
                || view.sight() == Sight.BACK_TURNED
                        && view.distanceBlocks() <= this.rules.springBlocks();
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/GazeStalkTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.Temperament;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GazeStalk.Move;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GazeStalk.Rules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GazeStalk.Sight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GazeStalk.View;
import org.junit.jupiter.api.Test;

/** A raptor and a player on one line. In the played tests both move, tick for tick. */
class GazeStalkTest {
    private static final int STEP_TICKS = 5;
    private static final double SPRING = 8;
    private static final double AS_USUAL = 0.5;
    private static final double HALF_HUNGRY = 0.5;
    private static final double NO_COVER = Double.POSITIVE_INFINITY;
    private static final Temperament MIDDLING = new Temperament(0, 0, 0.7);

    // Blocks per tick: the player walks; the raptor walks 2.2 and runs 7.5 blocks per second.
    private static final double PLAYER_WALK = 0.216;
    private static final double PLAYER_SPRINT = 0.28;
    private static final double RAPTOR_WALK = 0.11;
    private static final double RAPTOR_RUN = 0.375;

    // How strong the raptor takes the player to be (CO2).
    private static final double BARE_HANDS = 0.5;
    private static final double FULL_DIAMOND = 2.35;

    @Test
    void aStareHoldsTheHunterAndALookAwayLetsItCreep() {
        GazeStalk stalk = stalk(MIDDLING);
        assertEquals(Move.FREEZE, stalk.step(view(Sight.WATCHED, 16, 0), STEP_TICKS));
        assertEquals(Move.CREEP, stalk.step(view(Sight.UNSEEN, 16, 0), STEP_TICKS));
        assertEquals(Move.FREEZE, stalk.step(view(Sight.WATCHED, 15, 0), STEP_TICKS));
    }

    @Test
    void withACoverNearItSlipsAwayAndHoldsToThat() {
        GazeStalk stalk = stalk(MIDDLING);
        assertEquals(Move.SLIP_AWAY, stalk.step(stare(15, 2), STEP_TICKS));
        assertEquals(Move.SLIP_AWAY, stalk.step(stare(9, 5), STEP_TICKS), "the same stare");
        stalk.step(view(Sight.UNSEEN, 9, 0), STEP_TICKS);
        assertEquals(Move.FREEZE, stalk.step(stare(9, 5), STEP_TICKS), "a new stare");
    }

    @Test
    void aTurnedBackInReachIsAStrikeAndStaysOne() {
        GazeStalk stalk = stalk(MIDDLING);
        assertEquals(Move.CREEP, stalk.step(view(Sight.BACK_TURNED, 8.1, 0), STEP_TICKS));
        assertEquals(Move.STRIKE, stalk.step(view(Sight.BACK_TURNED, 7.9, 0), STEP_TICKS));
        assertEquals(Move.STRIKE, stalk.step(view(Sight.WATCHED, 9, 0), STEP_TICKS));
    }

    @Test
    void aStareHoldsForThirtySecondsAndThenItGrowsBolder() {
        GazeStalk stalk = stalk(MIDDLING);
        View stare = view(Sight.WATCHED, 12, 0);
        for (int ticks = 0; ticks < 600; ticks += STEP_TICKS) {
            assertEquals(Move.FREEZE, stalk.step(stare, STEP_TICKS));
        }
        assertEquals(0.2, stalk.nerve(), 0.01);
        // From the floor of 0.2 to full nerve at 0.001 per tick.
        assertEquals(800, ticksUntil(stalk, Move.STRIKE, stare), 2 * STEP_TICKS);
    }

    @Test
    void aHastyHunterLosesItsRespectSoonerThanAPatientOne() {
        // Aggression +100 % and Composure +100 %.
        Temperament hasty = Temperament.of(1, 0, 7, Temperament.Quirk.NONE);
        Temperament patient = Temperament.of(0, 1, 7, Temperament.Quirk.NONE);
        assertEquals(528, Rules.DEFAULTS.forAnimal(SPRING, hasty.patience()).starePatienceTicks());
        assertEquals(
                708, Rules.DEFAULTS.forAnimal(SPRING, patient.patience()).starePatienceTicks());

        View stare = view(Sight.WATCHED, 12, 0);
        int soon = ticksUntil(stalk(hasty), Move.STRIKE, stare);
        int late = ticksUntil(stalk(patient), Move.STRIKE, stare);
        assertTrue(soon < late, soon + " against " + late);
    }

    @Test
    void aLoneHunterBacksOffFromAPlayerWhoWalksAtItAndAttacksWhenHeGoesOn() {
        List<Move> moves = play(stalk(MIDDLING), BARE_HANDS, 12, 200);
        assertEquals(List.of(Move.FREEZE, Move.BACK_OFF, Move.STRIKE), moves);
    }

    @Test
    void aLoneHunterComesBackWhenThePlayerStops() {
        List<Move> moves = play(stalk(MIDDLING), BARE_HANDS, 12, 40);
        assertEquals(List.of(Move.FREEZE, Move.BACK_OFF, Move.CREEP), moves);
    }

    @Test
    void aWellArmedPlayerDrivesALoneHunterOffForGood() {
        List<Move> moves = play(stalk(MIDDLING), FULL_DIAMOND, 12, 200);
        assertEquals(List.of(Move.FREEZE, Move.GIVE_UP), moves);
    }

    @Test
    void aWalkUpDoesNotDriveAPackOff() {
        GazeStalk stalk = stalk(MIDDLING);
        View pack = new View(
                Sight.WATCHED, true, 12, PLAYER_WALK, 1, true, false, FULL_DIAMOND, NO_COVER);
        for (int ticks = 0; ticks < 100; ticks += STEP_TICKS) {
            assertEquals(Move.FREEZE, stalk.step(pack, STEP_TICKS));
        }
    }

    @Test
    void aTiredHunterDoesNotAnswerAWalkUpWithARush() {
        GazeStalk stalk = stalk(new Temperament(1, 0, 0.7));
        View tired = new View(
                Sight.WATCHED, true, 5, PLAYER_WALK, 1, false, true, BARE_HANDS, NO_COVER);
        assertEquals(Move.FREEZE, stalk.step(tired, STEP_TICKS));
        assertEquals(Move.BACK_OFF, stalk.step(tired, STEP_TICKS));
    }

    @Test
    void aPlayerWhoRunsIsAttackedSooner() {
        int still = ticksUntil(stalk(MIDDLING), Move.STRIKE, view(Sight.UNSEEN, 15, 0));
        int runs =
                ticksUntil(stalk(MIDDLING), Move.STRIKE, view(Sight.UNSEEN, 15, -PLAYER_SPRINT));
        assertTrue(runs * 5 < still, runs + " against " + still);
    }

    @Test
    void itKeepsUpWithAPlayerWhoWalksHomeAndComesAfterTenSeconds() {
        GazeStalk stalk = stalk(MIDDLING);
        double distance = 15;
        int ticks = 0;
        Move move = Move.FREEZE;
        while (move != Move.STRIKE) {
            move = stalk.step(view(Sight.BACK_TURNED, distance, -PLAYER_WALK), STEP_TICKS);
            distance += (PLAYER_WALK + speedAway(move)) * STEP_TICKS;
            ticks += STEP_TICKS;
            assertTrue(distance > SPRING && distance < 16, distance + " blocks behind him");
            assertTrue(ticks <= 1_000, "it never strikes");
        }
        assertEquals(200, ticks, 2 * STEP_TICKS);
    }

    @Test
    void withNoSightOfThePlayerItSearchesAndThenTheStalkIsOver() {
        GazeStalk stalk = stalk(MIDDLING);
        View hidden = new View(
                Sight.BACK_TURNED, false, 5, 0, 1, true, true, BARE_HANDS, NO_COVER);
        assertEquals(Move.SEARCH, stalk.step(hidden, STEP_TICKS), "no strike through a wall");
        assertEquals(95, ticksUntil(stalk, Move.LOST, hidden));
    }

    @Test
    void aBoldHunterTooFarAwayOrTiredSlipsAway() {
        ticksUntil(stalk(MIDDLING), Move.GIVE_UP, view(Sight.UNSEEN, 17, 0));
        View tired = new View(Sight.UNSEEN, true, 12, 0, 1, false, true, BARE_HANDS, NO_COVER);
        ticksUntil(stalk(MIDDLING), Move.GIVE_UP, tired);
    }

    @Test
    void aHurtHunterGivesUpEvenInItsStrikeAndABoldOneLater() {
        assertEquals(Move.GIVE_UP, answerAtAQuarterOfItsHealth(MIDDLING));
        assertEquals(Move.STRIKE, answerAtAQuarterOfItsHealth(new Temperament(1, 0, 0.7)));
    }

    private static Move answerAtAQuarterOfItsHealth(Temperament nature) {
        GazeStalk stalk = stalk(nature);
        stalk.provoke();
        assertEquals(Move.STRIKE, stalk.step(view(Sight.WATCHED, 9, 0), STEP_TICKS));
        View hurt = new View(Sight.UNSEEN, true, 9, 0, 0.25, true, true, BARE_HANDS, NO_COVER);
        return stalk.step(hurt, STEP_TICKS);
    }

    /**
     * Plays a player who walks straight at the hunter and looks at it. After some ticks he turns
     * away and stands. Returns the moves in their order, each run of the same one once.
     */
    private static List<Move> play(
            GazeStalk stalk, double danger, double startDistance, int walkTicks) {
        List<Move> moves = new ArrayList<>();
        double distance = startDistance;
        for (int ticks = 0; ticks < 200; ticks += STEP_TICKS) {
            boolean walks = ticks < walkTicks;
            double closing = walks ? PLAYER_WALK : 0;
            Move move =
                    stalk.step(
                            new View(
                                    walks ? Sight.WATCHED : Sight.UNSEEN,
                                    true,
                                    distance,
                                    closing,
                                    1,
                                    true,
                                    true,
                                    danger,
                                    NO_COVER),
                            STEP_TICKS);
            if (moves.isEmpty() || moves.getLast() != move) {
                moves.add(move);
            }
            if (move == Move.STRIKE || move == Move.GIVE_UP) {
                return moves;
            }
            distance += (speedAway(move) - closing) * STEP_TICKS;
            assertFalse(distance < 0, "the player walked through it");
        }
        return moves;
    }

    private static double speedAway(Move move) {
        return switch (move) {
            case BACK_OFF -> RAPTOR_WALK;
            case CREEP -> -RAPTOR_WALK / 2;
            case FOLLOW -> -RAPTOR_RUN;
            case SEARCH, FREEZE, SLIP_AWAY, STRIKE, LOST, GIVE_UP -> 0;
        };
    }

    private static int ticksUntil(GazeStalk stalk, Move wanted, View view) {
        for (int ticks = STEP_TICKS; ticks <= 5_000; ticks += STEP_TICKS) {
            if (stalk.step(view, STEP_TICKS) == wanted) {
                return ticks;
            }
        }
        throw new AssertionError("never " + wanted);
    }

    private static GazeStalk stalk(Temperament nature) {
        return new GazeStalk(Rules.DEFAULTS, SPRING, nature, HALF_HUNGRY, () -> AS_USUAL);
    }

    private static View view(Sight sight, double distance, double closing) {
        return new View(sight, true, distance, closing, 1, true, true, BARE_HANDS, NO_COVER);
    }

    private static View stare(double distance, double cover) {
        return new View(Sight.WATCHED, true, distance, 0, 1, true, true, BARE_HANDS, cover);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/StalkPlayer.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GazeStalk.Move;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GazeStalk.Sight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GazeStalk.View;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.util.Fighters;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jspecify.annotations.Nullable;

/**
 * The stalk of a raptor after a player ({@link GazeStalk}): it moves the animal as that says, and
 * gives way to the chase and the bite when it strikes. It runs only in a hunt of a player that it
 * sees, and one stalk belongs to one player. While it runs, {@link Dinosaur#isStalking()} is true,
 * which stops the walk to the attack target of the same activity. Who sets that to false from
 * outside, such as a pack that attacks, ends the stalk.
 *
 * <p>Cost per {@value #STEP_TICKS} ticks and stalking hunter: at most three lines through the
 * blocks. The hunters of a pack take their steps in different ticks.
 */
public final class StalkPlayer extends ExtendedBehaviour<Dinosaur> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(3)
                    .hasMemory(MemoryModuleType.ATTACK_TARGET)
                    .usesMemory(MemoryModuleType.WALK_TARGET)
                    .usesMemory(MemoryModuleType.LOOK_TARGET);

    private static final int STEP_TICKS = 5;

    /** The view of 60 degrees to each side in which vanilla's Creaking counts as looked at. */
    private static final double WATCH_CONE = 0.5;

    /** Behind the player: more than 120 degrees off the view (D709). */
    private static final double BEHIND_DOT = -0.5;

    /** A player does not make out a stalker that is farther away than this. */
    private static final double SEEN_BLOCKS = 24;

    /** Half the walk (F2.19). The ground speed goes with the square of this number. */
    private static final float CREEP_PACE = (float) Math.sqrt(0.5);

    /** Below a third of its stamina an animal starts no rush (D709). */
    private static final float RUSH_STAMINA = 1F / 3;

    private static final float WALK_PACE = 1;

    /** A new stalk of the same player starts at the earliest so long after the last one ended. */
    private static final int AGAIN_TICKS = 1_200;

    private static final int BACK_OFF_BLOCKS = 8;
    private static final int BACK_OFF_BLOCKS_UP = 4;

    /** A place that takes it less far from the player than this is no way back (D523). */
    private static final double LEAST_GAIN_BLOCKS = 4;

    private final Function<Dinosaur, GazeStalk> stalkOf;
    private final BiFunction<Dinosaur, Player, @Nullable Vec3> coverFor;

    private @Nullable GazeStalk stalk;
    private @Nullable UUID stalked;
    private @Nullable Vec3 playerWas;
    private @Nullable Vec3 lastSeen;
    private @Nullable Vec3 cover;
    private boolean wasWatched;

    /** The walk to a place that this behaviour gave the animal last. */
    private @Nullable WalkTarget ownWalk;

    private long readyAt;

    /**
     * Makes the behaviour with no limit of time: {@link GazeStalk} has its own.
     *
     * @param stalkOf makes a new stalk with the numbers and the character of a hunter
     * @param coverFor finds the nearest place that the hunter can reach and the player cannot see,
     *     or null; it is asked once at the start of each stare
     */
    public StalkPlayer(
            Function<Dinosaur, GazeStalk> stalkOf,
            BiFunction<Dinosaur, Player, @Nullable Vec3> coverFor) {
        this.stalkOf = Objects.requireNonNull(stalkOf, "stalkOf");
        this.coverFor = Objects.requireNonNull(coverFor, "coverFor");
        noTimeout();
    }

    /** Returns 0 for a hunter that is just hungry enough to hunt, to 1 for a starving one. */
    public static double hungerNeed(Dinosaur hunter) {
        double wants = DinoNeedsUtils.getMaxHunger(hunter) * DinoNeedsUtils.WANTS_FOOD_BELOW;
        return wants <= 0
                ? 0
                : Math.clamp(1 - DinoNeedsUtils.getCurrentHunger(hunter) / wants, 0.0, 1.0);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Dinosaur hunter) {
        Player player = prey(hunter);
        return player != null
                && (level.getGameTime() >= this.readyAt || !player.getUUID().equals(this.stalked))
                && BrainUtil.canSee(hunter, player);
    }

    @Override
    protected boolean shouldKeepRunning(Dinosaur hunter) {
        Player player = prey(hunter);
        return this.stalk != null
                && hunter.isStalking()
                && player != null
                && player.getUUID().equals(this.stalked);
    }

    @Override
    protected void start(Dinosaur hunter) {
        this.stalk = this.stalkOf.apply(hunter);
        this.stalked = prey(hunter).getUUID();
        this.playerWas = null;
        this.lastSeen = null;
        this.cover = null;
        this.wasWatched = false;
        this.ownWalk = null;
        hunter.setStalking(true);
        BrainUtil.clearMemory(hunter, MemoryModuleType.WALK_TARGET);
    }

    @Override
    protected void tick(Dinosaur hunter) {
        Player player = prey(hunter);
        if (this.stalk == null
                || player == null
                || (hunter.tickCount + hunter.getId()) % STEP_TICKS != 0) {
            return;
        }
        if (hunter.hurtTime > 0) {
            this.stalk.provoke();
        }
        View view = this.look(hunter, player);
        if (view.seesPlayer()) {
            this.lastSeen = player.position();
            BrainUtil.setMemory(
                    hunter, MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));
        }
        this.move(hunter, player, this.stalk.step(view, STEP_TICKS));
        this.playerWas = player.position();
    }

    @Override
    protected void stop(Dinosaur hunter) {
        this.stalk = null;
        this.readyAt = hunter.level().getGameTime() + AGAIN_TICKS;
        hunter.setStalking(false);
    }

    private void move(Dinosaur hunter, Player player, Move move) {
        switch (move) {
            case CREEP -> walkTo(hunter, new WalkTarget(player, CREEP_PACE, 1));
            case FOLLOW -> walkTo(hunter, new WalkTarget(player, hunter.runModifier(), 1));
            case SEARCH -> this.goTo(hunter, this.lastSeen, CREEP_PACE);
            case FREEZE -> BrainUtil.clearMemory(hunter, MemoryModuleType.WALK_TARGET);
            case SLIP_AWAY -> this.goTo(hunter, this.cover, WALK_PACE);
            case BACK_OFF -> this.goAwayFrom(hunter, player);
            case STRIKE -> this.stalk = null;
            case LOST -> {
                // The same player may be stalked again as soon as the hunter sees him.
                this.stalk = null;
                this.stalked = null;
            }
            case GIVE_UP -> {
                this.stalk = null;
                // The hunt ends with its target; the animal forgets its prey in its next AI step.
                BrainUtil.clearMemory(hunter, MemoryModuleType.ATTACK_TARGET);
                this.goAwayFrom(hunter, player);
            }
        }
    }

    /** The player that the animal hunts, or null when it hunts none. */
    private static @Nullable Player prey(Dinosaur hunter) {
        LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
        return target == hunter.huntTarget() && target instanceof Player player ? player : null;
    }

    private View look(Dinosaur hunter, Player player) {
        Vec3 toHunter = hunter.position().subtract(player.position());
        double distance = toHunter.length();
        double closing =
                this.playerWas == null || distance == 0
                        ? 0
                        : player.position().subtract(this.playerWas).dot(toHunter)
                                / (distance * STEP_TICKS);
        Sight sight = sight(hunter, player, toHunter, distance);
        boolean isWatched = sight == Sight.WATCHED;
        if (isWatched && !this.wasWatched) {
            this.cover = this.coverFor.apply(hunter, player);
        }
        this.wasWatched = isWatched;
        return new View(
                sight,
                BrainUtil.canSee(hunter, player),
                distance,
                closing,
                hunter.getHealth() / hunter.getMaxHealth(),
                DinoNeedsUtils.getCurrentStamina(hunter)
                        >= DinoNeedsUtils.getMaxStamina(hunter) * RUSH_STAMINA,
                isAlone(hunter),
                Fighters.believedStrength(player, hunter) / Fighters.strengthOf(hunter, player),
                this.cover == null
                        ? Double.POSITIVE_INFINITY
                        : hunter.position().distanceTo(this.cover));
    }

    private static boolean isAlone(Dinosaur hunter) {
        DinoGroup pack = GroupManager.groupOf(hunter);
        return pack == null || pack.size() <= 1;
    }

    private static Sight sight(Dinosaur hunter, Player player, Vec3 toHunter, double distance) {
        if (distance > 0 && player.getViewVector(1).dot(toHunter) / distance < BEHIND_DOT) {
            return Sight.BACK_TURNED;
        }
        boolean isWatched =
                distance <= SEEN_BLOCKS
                        && hunter.isLookingAtMe(
                                player, WATCH_CONE, false, true, hunter.getEyeY(),
                                hunter.getY(0.5));
        return isWatched ? Sight.WATCHED : Sight.UNSEEN;
    }

    /** Whether the animal still walks to the place that this behaviour gave it last. */
    private boolean isOnOwnWalk(Dinosaur hunter) {
        return this.ownWalk != null
                && BrainUtil.getMemory(hunter, MemoryModuleType.WALK_TARGET) == this.ownWalk;
    }

    /** Walks to a place, in place of the chase of the player. With no place it stands. */
    private void goTo(Dinosaur hunter, @Nullable Vec3 place, float pace) {
        if (place == null || hunter.position().closerThan(place, 1)) {
            BrainUtil.clearMemory(hunter, MemoryModuleType.WALK_TARGET);
        } else if (!this.isOnOwnWalk(hunter)) {
            this.ownWalk = new WalkTarget(place, pace, 0);
            walkTo(hunter, this.ownWalk);
        }
    }

    private void goAwayFrom(Dinosaur hunter, Player player) {
        if (this.isOnOwnWalk(hunter)) {
            return;
        }
        Vec3 away =
                DefaultRandomPos.getPosAway(
                        hunter, BACK_OFF_BLOCKS, BACK_OFF_BLOCKS_UP, player.position());
        double least = hunter.position().distanceTo(player.position()) + LEAST_GAIN_BLOCKS;
        boolean isWayBack = away != null && !away.closerThan(player.position(), least);
        this.goTo(hunter, isWayBack ? away : null, WALK_PACE);
    }

    private static void walkTo(Dinosaur hunter, WalkTarget walk) {
        BrainUtil.setMemory(hunter, MemoryModuleType.WALK_TARGET, walk);
    }
}
```

**Tests in the game.** (1) A test player looks at a hungry raptor 15 blocks away for 100 ticks, with no cover: it moves less than 0.5 blocks. (2) He walks off for 100 ticks with his back to it: it stays 8 to 14 blocks behind him. (3) He walks at a lone raptor from 12 blocks, with a fixed random number and bare hands: the gap to a mark behind the raptor gets smaller, so it really walks back and does not go on with its chase. He stops, and it comes nearer again. In full diamond he ends the hunt, and it walks away. (4) Two raptors with no pack: each answers for itself. The same two in one pack: he walks at one, and it stands. (5) A stone wall comes between them: the raptor walks to the place where it saw him last, also when he walks on behind the wall. (6) A second player becomes its target: the stalk starts new. (7) A Dilophosaurus and a Tyrannosaurus never stand still under a look. (8) No roar comes between the end of a stalk and the first bite.

---

## H2. It counts its chances before it stands

**What the player sees.** One raptor runs from a Triceratops, two hold their ground. A pack drives off a timid Triceratops only when that has lost half its health. A bold animal fights on until a fifth of its health is left, a timid one goes at two fifths, and one that has its young near stays longer. A dull animal is at times wrong about its foe. An animal that ran does not turn round at once and run again: once gone, it needs clearly better odds to come back.

**Why it beats the plan.** F2.21 has the right frame: ratio 2, moved by Composure from 1.5 to 2.5 (D722), looked at every 20 ticks (D523). But the threat that it compares adds health, armour and damage as if they were one thing (`DinoNeedsUtils.java:77`). CO2 in `36_designs_combat.md` gives the right measure, and with it the misjudgement and the two group rules. The hunt asks the same calculation. H2 takes that strength as it is and adds what CO2 leaves open: when to change one's mind, and courage.

**Package:** F2.21. **Rows:** XC64, with XC33.

**Formula.** danger = strength that it takes the foe's side to have ÷ strength of its own side. It stands while the danger is at most the D722 limit, and turns to stand again only at 0.8 of it. It breaks off below 30 % health − 10 % × courage (20 to 40 %), and 10 points lower with its own young near (lead, 2026-12-28). It does not break off when the foe is below 30 % itself (D523).

| Fight (CO2 strengths of healthy adults) | Danger | At limit 2 | Today's score |
|---|---|---|---|
| Raptor against Triceratops (12.0 against 38.9) | 3.2 | runs | 3.4 |
| Two raptors against Triceratops | 1.6 | stand | 1.7 |
| Triceratops against six raptors (they count as four) | 1.2 | stands | 1.2 |
| The same, with half its health | 1.7 | stands; with Composure −100 % (limit 1.5) it runs | 1.9 |
| Triceratops against T. rex | 1.2 | stands | 1.1 |
| Raptor against a player with an iron sword | 1.15 | stands | 0.6 with no armour, 0.9 in full iron |
| Raptor against a player in full diamond | 2.35 | runs | 1.1 |

The last two rows are where it counts: today a raptor thinks that diamond armour is worth about as much as itself. Both sides read their health of now, so a bitten T. rex loses its nerve step by step.

**State.** One flag `standsNow` in the fight behaviour. Not saved, not synced.
**Keys.** None new: `genes.retreat_threat_ratio` and `genes.stress_tolerance.retreat_ratio_spread` exist in the plan (backlog 8194).
**Cost at 100 animals.** One strength per fighter of both sides, and one division, per second of a fight.

**Where it is called**

- The D523 step of F2.21, every 20 ticks of a fight. The caller leaves out the cases that never retreat (Brachiosaurus, a parent that guards its young or eggs, no way out). The 10 points are for a parent that does not guard at that moment and has its own young near.
- A side is not every mate in sight. The two rules are the plan's, and CO2 has them: a pack or a pair of hunters counts its grown members inside the leader's follow range, at most 4 times the leader; a species that stands counts each grown mate within 8 blocks. That also closes the open "Multiply threat by group size" in `DinoNeedsUtils.java:96`.
- The own side reads `Fighters.strengthOf(member, foe)`, the foe's side `Fighters.believedStrength(foe, animal)`.
- `CarnivoreDinosaur.isStrongEnoughFor` (83) keeps its own line for the start and the run of a hunt (D1086), with the same two calls.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/StandOrRun.java
package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;

/**
 * Whether an animal stands its ground in a fight or runs (F2.21, D523). It compares the strength of
 * the foe with its own side's ({@link FightStrength}) and holds that against the most that its
 * nerves bear. A badly hurt animal goes whatever the strengths are.
 *
 * <p>Pure: no Minecraft type. The server asks it once per 20 ticks of a fight.
 */
public final class StandOrRun {
    /** An animal that runs turns to stand again only at this share of its limit. */
    private static final double STAND_AGAIN_SHARE = 0.8;

    /** The limp line (D523): an animal of middling courage breaks off below it. */
    private static final double LIMP_HEALTH = 0.3;

    /** So much sooner or later the most timid and the boldest animal break off. */
    private static final double COURAGE_SPREAD = 0.1;

    /** So much later an animal breaks off that has its own young near. */
    private static final double YOUNG_NEAR_SPREAD = 0.1;

    /** A side with no strength at all counts as this, so no ratio is endless. */
    private static final double LEAST_STRENGTH = 0.1;

    private StandOrRun() {
        throw new AssertionError("No StandOrRun instances");
    }

    /**
     * What an animal knows of a fight.
     *
     * @param ownStrength the strength of the animal with that of its pack or of the herd mates that
     *     stand with it
     * @param foeStrength the strength that it takes the foe's side to have ({@link
     *     FightStrength#believed})
     * @param ownHealth the health of the animal, as a share of the full health
     * @param foeHealth the health of the foe, as a share of the full health
     */
    public record Fight(
            double ownStrength, double foeStrength, double ownHealth, double foeHealth) {}

    /**
     * Returns how dangerous the foe is: 1 for an even fight. At 2 the animal falls four times as
     * fast as its foe, because a strength counts both the blows and the health.
     */
    public static double danger(Fight fight) {
        return Math.max(fight.foeStrength(), LEAST_STRENGTH)
                / Math.max(fight.ownStrength(), LEAST_STRENGTH);
    }

    /**
     * Returns the share of its health below which an animal breaks off a fight or a hunt: 0.2 for
     * the boldest to 0.4 for the most timid, and 0.1 less with its own young near.
     *
     * @param courage -1 (timid) to 1 (bold)
     * @param isYoungNear whether its own young is near
     */
    public static double breakOffHealth(double courage, boolean isYoungNear) {
        double byCourage = LIMP_HEALTH - COURAGE_SPREAD * Math.clamp(courage, -1.0, 1.0);
        return isYoungNear ? byCourage - YOUNG_NEAR_SPREAD : byCourage;
    }

    /**
     * Decides for an animal that may run. The caller leaves out those that never do (D523): a
     * Brachiosaurus, a parent that guards young or eggs, and an animal with no way out.
     *
     * @param fight what it knows
     * @param limit the most danger that it stands against, 1.5 to 2.5 by its Composure (D722)
     * @param breakOffHealth the answer of {@link #breakOffHealth}
     * @param standsNow whether it stands now
     * @return whether it stands from now on
     * @throws NullPointerException if {@code fight} is null
     */
    public static boolean stands(
            Fight fight, double limit, double breakOffHealth, boolean standsNow) {
        Objects.requireNonNull(fight, "fight");
        if (fight.ownHealth() < breakOffHealth && fight.foeHealth() >= LIMP_HEALTH) {
            return false;
        }
        return danger(fight) <= (standsNow ? limit : limit * STAND_AGAIN_SHARE);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/StandOrRunTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.api.dinosaur.StandOrRun.Fight;
import org.junit.jupiter.api.Test;

class StandOrRunTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final double LIMIT = 2;
    private static final double TIMID_LIMIT = 1.5;
    private static final double MIDDLING = StandOrRun.breakOffHealth(0, false);

    // The strengths of CO2, each against the other.
    private static final double RAPTOR = 12;
    private static final double TRICERATOPS = 38.9;

    @Test
    void oneRaptorRunsFromATriceratopsAndTwoStand() {
        assertFalse(StandOrRun.stands(healthy(RAPTOR, TRICERATOPS), LIMIT, MIDDLING, true));
        assertTrue(StandOrRun.stands(healthy(2 * RAPTOR, TRICERATOPS), LIMIT, MIDDLING, true));
    }

    @Test
    void aPackDrivesOffOnlyATimidTriceratopsThatIsHurt() {
        double pack = FightStrength.ofPack(6 * RAPTOR, RAPTOR);
        assertTrue(StandOrRun.stands(healthy(TRICERATOPS, pack), TIMID_LIMIT, MIDDLING, true));
        // At half its health its strength is the root of a half of the full one.
        Fight hurt = new Fight(TRICERATOPS * Math.sqrt(0.5), pack, 0.5, 1);
        assertFalse(StandOrRun.stands(hurt, TIMID_LIMIT, MIDDLING, true));
        assertTrue(StandOrRun.stands(hurt, LIMIT, MIDDLING, true));
    }

    @Test
    void anAnimalThatRanDoesNotTurnBackAtOnce() {
        Fight fight = healthy(10, 18);
        assertTrue(StandOrRun.stands(fight, LIMIT, MIDDLING, true));
        assertFalse(StandOrRun.stands(fight, LIMIT, MIDDLING, false));
        assertTrue(StandOrRun.stands(healthy(10, 15), LIMIT, MIDDLING, false));
    }

    @Test
    void courageMovesTheBreakOffFrom20To40PercentAndYoungNearMoveItDown() {
        assertEquals(0.4, StandOrRun.breakOffHealth(-1, false), TOLERANCE);
        assertEquals(0.3, StandOrRun.breakOffHealth(0, false), TOLERANCE);
        assertEquals(0.2, StandOrRun.breakOffHealth(1, false), TOLERANCE);
        assertEquals(0.2, StandOrRun.breakOffHealth(0, true), TOLERANCE);
    }

    @Test
    void aBoldAnimalAndOneWithItsYoungFightOnForLonger() {
        Fight hurt = new Fight(TRICERATOPS, RAPTOR, 0.25, 1);
        assertFalse(StandOrRun.stands(hurt, LIMIT, MIDDLING, true));
        assertTrue(StandOrRun.stands(hurt, LIMIT, StandOrRun.breakOffHealth(1, false), true));
        assertTrue(StandOrRun.stands(hurt, LIMIT, StandOrRun.breakOffHealth(0, true), true));
    }

    @Test
    void aFoeBelowTheLimpLineIsNoReasonToBreakOff() {
        double bold = StandOrRun.breakOffHealth(1, false);
        assertTrue(StandOrRun.stands(new Fight(10, 10, 0.15, 0.25), LIMIT, bold, true));
        assertFalse(StandOrRun.stands(new Fight(10, 10, 0.15, 0.35), LIMIT, bold, true));
    }

    @Test
    void aFoeWithNoStrengthIsNoDanger() {
        assertTrue(StandOrRun.stands(healthy(0, 0), LIMIT, MIDDLING, true));
    }

    private static Fight healthy(double own, double foe) {
        return new Fight(own, foe, 1, 1);
    }
}
```

**Tests in the game.** One raptor that a Triceratops charges runs; three do not. A T. rex of middling courage below 30 % health leaves a healthy Triceratops, and one of courage 1 goes on to 20 %. A hunter that picked a prey does not run from it while nobody has lost health.

---

## H3. Each animal has a character that it inherits

**What the player sees.** Your boldest raptor strikes first, your patient one respects your look for longer. Breed the bold ones and the young are bold. Edit Aggression up in the Sequencer and the animal is braver and has less patience; edit Composure up and it is brave and calm. The keeper learns to know his animals: the scan card can say "bold, hasty".

**Why it beats the plan.** The mod rolls seven numbers at each spawn, which cannot be bred or edited. Nublar has the genes, and the plan gives each one its own effect in one place (D722, D724, D709). What it lacks is one picture of the animal that every behaviour reads. `Temperament` is that picture: three traits, worked out from genes that exist. The young inherits them with the genes, and nothing new is saved.

**The conflict.** The lead has decided that two unedited clones are nearly alike and that intelligence has no roll (D725, D726). The genes part keeps that. The small birth draw (`Quirk`) does not follow from it, so it is an idea and ships off (`editing.quirk_spread` 0). The lead decided that courage moves a fight and that a judgement can be wrong; the shares of the genes below are start values.

**Open faults of the birth draw (Codex, confirmed):**

- `CloneRoll.bredYoung` ends in `roll` (229-246). With the two calls below a young would draw twice, and the second draw would replace what it inherited. The draw belongs in `roll` alone, by the origin of the egg.
- With a spread of 0 `ofParents` still takes three random numbers and hands on the quirks of the parents. The caller must skip it.
- An optional key only covers the reading of old saves. `CloneVariation` is also built by hand in many places, among them `VitiligoRoll` and `CarcassEntity`, which copy an animal. Each copy must hand the quirk on, or the animal loses it.

**Package:** F2.3 (`BehaviourGenes`, planned). The draw would go to F1.5. **Rows:** XC33, XC42, XC48.

**Traits.** u = gene percent ÷ 100, without the clone variation (D725).

| Trait | From | An unedited animal | Used for |
|---|---|---|---|
| Courage −1 to 1 | 0.6 × aggression + 0.4 × Composure | 0 | H1 start nerve and both answers; H2 health at which it breaks off |
| Patience −1 to 1 | 0.6 × Composure − 0.4 × aggression | 0 | H1: how long a stare holds it; H4 irritability |
| Judgement 0 to 1 | intelligence rating ÷ 10 (D726) | Triceratops 0.15 (rating 1 to 2) | CO2: how far off it can be about a foe |

No effect that the plan has already moves twice: the retreat limit, the bluff chance and the spring distance keep their own gene rules, and a trait only reaches the four uses in the table.

**The birth draw, if the lead wants it.** Each trait gets up to ±0.15. A bred young gets the middle of its parents and its own draw; no line can drift past ±0.3. At the full ±0.15 a raptor starts a stalk with nerve 0.37 to 0.43. You notice it over weeks, not in one meeting. The card shows it, so a breeder can work with it.

**State.** `Temperament`: none, worked out when the genes change. `Quirk`: a new, eleventh component of `CloneVariation`, key `quirk`, optional, so an old save reads `Quirk.NONE`. It is on the genome, which goes to the client already.

**Cost at 100 animals.** None per tick.

**Where it is called**

- `BehaviourGenes` (F2.3) builds the `Temperament` where it reads the other behaviour genes, and keeps it until the effect stamp of `GenomeEffects.rebuild` changes.
- `CloneRoll.roll`: `Quirk.ofClone(spread, random::nextDouble)` as the last draw, so that no other rolled value of a seed changes. `CloneRoll.bredYoung` (220): `Quirk.ofParents(mother.variation().quirk(), father.variation().quirk(), spread, random::nextDouble)`, also last.
- Note: the genes of a bred young are its mother's alone today (`CloneRoll.java:195`). So the father passes on only his quirk until breeding mixes the genes.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/Temperament.java
package net.dumbcode.projectnublar.api.dinosaur;

import java.util.function.DoubleSupplier;

/**
 * The character of one animal (F2.3): how brave it is, how long it waits and how well it judges a
 * fight. It follows from the behaviour genes of the animal, so it is inherited, a player can edit
 * it, and nothing of it is saved. A small {@link Quirk} that the hatch gave the animal comes on
 * top, so that two clones of one genome are not quite the same. Immutable and pure.
 *
 * @param courage -1 (timid) to 1 (bold)
 * @param patience -1 (hasty) to 1 (patient)
 * @param judgement 0 (misjudges every fight) to 1 (always right)
 */
public record Temperament(double courage, double patience, double judgement) {
    private static final double HIGHEST_INTELLIGENCE = 10;

    // The shares of the genes in a trait add up to 1, so an edit of 100 % alone never fills it.
    private static final double AGGRESSION_IN_COURAGE = 0.6;
    private static final double COMPOSURE_IN_COURAGE = 0.4;
    private static final double COMPOSURE_IN_PATIENCE = 0.6;
    private static final double AGGRESSION_IN_PATIENCE = -0.4;

    /** Holds each trait to its range. */
    public Temperament {
        courage = Math.clamp(courage, -1.0, 1.0);
        patience = Math.clamp(patience, -1.0, 1.0);
        judgement = Math.clamp(judgement, 0.0, 1.0);
    }

    /**
     * Returns the character that genes and birth give an animal.
     *
     * @param aggression the aggression gene, its percent ÷ 100
     * @param composure the Composure gene ({@code stress_tolerance}), its percent ÷ 100
     * @param intelligence the intelligence rating of the animal, 1 to 10 (D726)
     * @param quirk what the hatch gave it
     */
    public static Temperament of(
            double aggression, double composure, double intelligence, Quirk quirk) {
        double fierce = Math.clamp(aggression, -1.0, 1.0);
        double calm = Math.clamp(composure, -1.0, 1.0);
        return new Temperament(
                AGGRESSION_IN_COURAGE * fierce + COMPOSURE_IN_COURAGE * calm + quirk.courage(),
                COMPOSURE_IN_PATIENCE * calm + AGGRESSION_IN_PATIENCE * fierce + quirk.patience(),
                intelligence / HIGHEST_INTELLIGENCE + quirk.judgement());
    }

    /**
     * What an animal is born with beside its genes: a small number for each trait. The clone
     * variation of the animal saves it.
     *
     * @param courage added to the courage
     * @param patience added to the patience
     * @param judgement added to the judgement
     */
    public record Quirk(double courage, double patience, double judgement) {
        /** The most that a trait can be off, also after many generations. */
        public static final double MOST = 0.3;

        /** The quirk of an animal that was born without one, and of every older save. */
        public static final Quirk NONE = new Quirk(0, 0, 0);

        /** Holds each number to {@link #MOST}. */
        public Quirk {
            courage = Math.clamp(courage, -MOST, MOST);
            patience = Math.clamp(patience, -MOST, MOST);
            judgement = Math.clamp(judgement, -MOST, MOST);
        }

        /**
         * Returns the quirk of a clone from the lab.
         *
         * @param spread the most that a draw gives; with 0 every clone has {@link #NONE}
         * @param random gives numbers from 0 to 1
         */
        public static Quirk ofClone(double spread, DoubleSupplier random) {
            return ofParents(NONE, NONE, spread, random);
        }

        /**
         * Returns the quirk of a bred young: the middle of its parents and a draw of its own.
         *
         * @param mother the quirk of the mother
         * @param father the quirk of the father
         * @param spread the most that a draw gives
         * @param random gives numbers from 0 to 1
         */
        public static Quirk ofParents(
                Quirk mother, Quirk father, double spread, DoubleSupplier random) {
            return new Quirk(
                    middle(mother.courage, father.courage) + draw(spread, random),
                    middle(mother.patience, father.patience) + draw(spread, random),
                    middle(mother.judgement, father.judgement) + draw(spread, random));
        }

        private static double middle(double first, double second) {
            return (first + second) / 2;
        }

        private static double draw(double spread, DoubleSupplier random) {
            return spread * (2 * random.getAsDouble() - 1);
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/api/dinosaur/TemperamentTest.java
package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import net.dumbcode.projectnublar.api.dinosaur.Temperament.Quirk;
import org.junit.jupiter.api.Test;

class TemperamentTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final double SPREAD = 0.15;

    @Test
    void anUneditedAnimalHasTheCharacterOfItsSpecies() {
        Temperament raptor = Temperament.of(0, 0, 8, Quirk.NONE);
        assertEquals(new Temperament(0, 0, 0.8), raptor);
    }

    @Test
    void anAggressiveAnimalIsBoldAndHasty() {
        Temperament fierce = Temperament.of(0.5, 0, 5, Quirk.NONE);
        assertEquals(0.3, fierce.courage(), TOLERANCE);
        assertEquals(-0.2, fierce.patience(), TOLERANCE);
    }

    @Test
    void aTraitStaysInItsRange() {
        Temperament extreme = Temperament.of(4, 4, 30, new Quirk(9, 9, 9));
        assertEquals(1, extreme.courage(), TOLERANCE);
        assertEquals(0.5, extreme.patience(), TOLERANCE);
        assertEquals(1, extreme.judgement(), TOLERANCE);
    }

    @Test
    void aYoungIsBornBetweenItsParents() {
        Quirk bold = new Quirk(0.3, 0, 0.1);
        Quirk timid = new Quirk(-0.1, 0, 0.1);
        Quirk young = Quirk.ofParents(bold, timid, SPREAD, () -> 0.5);
        assertEquals(0.1, young.courage(), TOLERANCE);
        assertEquals(0.1, young.judgement(), TOLERANCE);
    }

    @Test
    void withNoSpreadEveryCloneIsTheSame() {
        assertEquals(Quirk.NONE, Quirk.ofClone(0, new Random(7)::nextDouble));
    }

    @Test
    void aLineOfBoldAnimalsStaysInsideTheBound() {
        Quirk quirk = Quirk.NONE;
        for (int i = 0; i < 50; i++) {
            quirk = Quirk.ofParents(quirk, quirk, SPREAD, () -> 1);
        }
        assertEquals(Quirk.MOST, quirk.courage(), TOLERANCE);
        assertTrue(Temperament.of(0, 0, 5, quirk).courage() <= 1);
    }
}
```

**Tests in the game.** A raptor with Aggression +100 % has courage 0.6 and patience −0.4, and strikes at a player who stares at it sooner than an unedited one.

---

## H4. Four stages of anger that you can read

**An idea: in no package.**

**Open faults (Codex, confirmed):**

- `TemperWatch` keeps its `Temper` private and hands on neither `ignored()` nor `soothe()`, and its `hurt` always says that no mate was hit. So the ignored warning, the all-clear and the blow at a mate do nothing yet.
- It looks at the nearest player and one radius. D702 gives each player a distance of his own by fear and familiarity, so a stranger behind a known visitor goes unseen. The stage must belong to the player with the least margin.
- The herd opens again when the anger is gone, about 800 ticks after a warning. D859 says 200 ticks after the last sign of danger. That clock must stay on its own.
- The look at the culprit lasts 60 ticks, but `shakehead` and `call` of the Brachiosaurus last 80 or 81 by model. The look must take the length of the action.
- The test of the seven light arrows counts them with no time between. With 20 ticks between them the seventh reaches 78 of 80, so it takes eight.

**What the player sees.** You come near a Triceratops that grazes. It lifts its head, looks at you and shakes it (**uneasy**). You stay, it does it again. You step closer, into its space: it turns to you and roars (**warning**). You go: it calms down over the next minute and grazes. You stay: it lowers its horns and comes (**attack**). A Brachiosaurus bears more. One punch does not turn a gentle giant into a killer. In punching range you stand in its space, so it already warns: the third light blow brings the attack (a Triceratops: the second). Light arrows from farther away must be seven (four), and you see each stage on the way. A real wound turns it at once.

**Why it beats the plan.** F2.21 has two states, calm and roar, and the first scratch starts the attack with no sign before it ("After damage, the display is skipped"). H4 adds the step before the roar and lets light blows add up. All decided distances stay: the warning comes at the reaction distance at once (D702), and the attack follows when the clip ends.

**It would need** F2.21. **Rows:** XC70, XC140 to XC142, XC152.

**Clips that exist and fit**

| Stage | Triceratops | Brachiosaurus (both models) |
|---|---|---|
| Uneasy | `headshake` 3.0 s | `shakehead` 4.0 s |
| Warning | `roar` 3.54 s | `roar` 9.5 s (on the Nublar model 1 of 34 bones is missing) |
| Attack | `ramwindup` 2.0 s, `ram` | `tailwhip` 2.5 s, `Stomp` 3.0 s |
| All clear | `speak` 2.8 s | `call` 4.0 s |

**State.** `Temper`: anger 0 to 100 and the stage. Server only. Not saved: a load calms it. No new synced value: the uneasy cue is one more value of the one-shot byte.

**Steps**, every 10 ticks, offset by id:

- Nobody within 1.5 × the reaction distance: anger −0.05 per tick, which is the Warden's rate.
- Only players count that the animal has noticed (F2.21 "Detection") and that are no trusted keepers (D702: known 60 or more, fear below 10, stress below 20).
- Somebody between that line and the reaction distance: +0.1 to +0.4 per tick, never above 49. So standing there never brings more than unease. After a warning or an attack he cools it by standing back there, 0.05 per tick, until it is only uneasy. On first sight of the stage and each 200 ticks after it: look at the player, shake the head.
- Somebody inside the reaction distance: at least 50, the warning. The clip ends and he is still there: the bluff charge if the animal makes one (D528), then 80, the attack.
- A light blow (below 5 % of the full health): +12 × irritability. A heavy one: attack at once, as planned. A blow at a mate in sight counts half. A blow that takes no health counts nothing.
- Up at 20, 50 and 80, down below 10, 35 and 60.

Irritability: Brachiosaurus 1, Triceratops 2, both × (1 − 0.3 × patience) (H3), × 2 with young near. Vanilla lets blows of the same strength count only once per 10 ticks, so fast clicking does not fill it.

**All clear.** When the leader falls back to calm after a warning or an attack, it plays its call, and the anger of each mate in sight halves. The herd that had closed up (D859) opens then. No healing, unlike the mod.

**Keys** (`behaviour.temper.*`): `outer_line` (1.5), `light_blow` (12), `cooling_per_second` (1), `cue_ticks` (200). Species data: `behaviour.irritability`.

**Cost at 100 animals.** One pass over the sensor's list per animal and 10 ticks. `DinoOneShots.checkStartle` does the same today; the two can share the pass.

**Where it is called**

- `HerbivoreDinosaur`: a field `TemperWatch`, for the Triceratops and the Brachiosaurus. `serverTick()` in `Dinosaur.customServerAiStep` after `forgetEndedHunt()` (2876).
- `Dinosaur.actuallyHurt` (4045): keep the health before `super.actuallyHurt`, then `watch.hurt(source, before - getHealth())`.
- The threat display of F2.21 starts at `stage() == WARNING` and calls `ignored()` when its clip, and the bluff after it (D528), end with the target still there. The attack starts at `ATTACK`.
- `AnimationChoice`: `UNEASY(Loop.HOLD, "headshake", "shakehead", "head_shake")`. `OneShotAction`: `UNEASY` between `SENTRY` and `CALLING`, length 0 when the file is not known. `DinoOneShots`: `showUnease()`, which calls the private `start(OneShotAction.UNEASY)`.
- `personalSpaceRadius()` in the code below becomes the reaction distance of D702 when F2.21 has it.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/Temper.java
package net.dumbcode.projectnublar.entity.dinosaur;

/**
 * The anger of a large plant eater at whoever bothers it (F2.21), 0 to 100. It has four stages that
 * a player can tell apart: calm, uneasy, warning and attack. Crowding makes the animal uneasy, a
 * step into its personal space brings the warning at once, and blows add up. Left alone, it cools.
 * The way down needs less anger than the way up, so a stage does not flicker.
 *
 * <p>Pure: no Minecraft type. One per animal, on the server thread. Not saved: a load calms it.
 */
public final class Temper {
    /** What the animal shows of its anger. */
    public enum Stage {
        /** It goes on with its life. */
        CALM(0, 0),
        /** It turns its head to the culprit and shakes it. */
        UNEASY(20, 10),
        /** It faces the culprit and roars. */
        WARNING(50, 35),
        /** It attacks. */
        ATTACK(80, 60);

        private final double entersAt;
        private final double leavesBelow;

        Stage(double entersAt, double leavesBelow) {
            this.entersAt = entersAt;
            this.leavesBelow = leavesBelow;
        }

        private Stage below() {
            return switch (this) {
                case CALM, UNEASY -> CALM;
                case WARNING -> UNEASY;
                case ATTACK -> WARNING;
            };
        }
    }

    /** The highest anger. */
    public static final double MOST = 100;

    /** Vanilla's Warden also loses 1 of its anger per second. */
    static final double COOLING_PER_TICK = 0.05;

    /** Crowding alone fills this much per tick at the outer line: uneasy after 10 seconds. */
    static final double CROWDING_PER_TICK = 0.1;

    /** The same at the inner line, on top. */
    static final double NEARNESS_PER_TICK = 0.3;

    /** Crowding alone never brings the warning: that is for the personal space. */
    static final double CROWDING_CAP = 49;

    /** A blow of this share of the full health is an attack, and it is answered as one (D991). */
    static final double HEAVY_BLOW_SHARE = 0.05;

    /** The anger of a light blow, however light. */
    static final double LIGHT_BLOW = 12;

    /** A blow at a mate in sight counts for so much of one at the animal itself. */
    static final double MATE_SHARE = 0.5;

    private double anger;
    private Stage stage = Stage.CALM;

    /** Makes the temper of a calm animal. */
    public Temper() {}

    /** Returns the anger now, for the debug page. */
    public double anger() {
        return this.anger;
    }

    /** Returns the stage that the animal shows. */
    public Stage stage() {
        return this.stage;
    }

    /**
     * Someone stands between the outer line and the personal space. It makes a calm animal uneasy
     * and lets one that warned him calm down.
     *
     * @param ticks the ticks since the last call
     * @param nearness 0 at the outer line to 1 at the personal space
     * @param irritability 1 for a middling animal; more for a hasty one or one with young
     * @return the stage after it
     */
    public Stage crowd(int ticks, double nearness, double irritability) {
        if (this.stage == Stage.WARNING || this.stage == Stage.ATTACK) {
            // He stepped back out of the personal space: the warning worked.
            return this.cool(ticks);
        }
        double perTick =
                CROWDING_PER_TICK + NEARNESS_PER_TICK * Math.clamp(nearness, 0.0, 1.0);
        double raised = this.anger + perTick * ticks * irritability;
        return this.set(Math.max(this.anger, Math.min(raised, CROWDING_CAP)));
    }

    /** Someone is inside the personal space: the warning comes at once, as D702 says. */
    public Stage trespass() {
        return this.set(Math.max(this.anger, Stage.WARNING.entersAt));
    }

    /** The warning is over and the culprit still stands there. */
    public Stage ignored() {
        return this.set(Math.max(this.anger, Stage.ATTACK.entersAt));
    }

    /**
     * A blow at the animal, or at a mate that it sees.
     *
     * @param healthShare the health that the blow took, as a share of the full health; with 0 or
     *     less nothing happens
     * @param irritability as for {@link #crowd}
     * @param isMate whether a mate was hit and not the animal itself
     * @return the stage after it
     */
    public Stage hurt(double healthShare, double irritability, boolean isMate) {
        if (!(healthShare > 0)) {
            return this.stage;
        }
        double blow = healthShare >= HEAVY_BLOW_SHARE ? MOST : LIGHT_BLOW * irritability;
        return this.set(this.anger + (isMate ? MATE_SHARE : 1) * blow);
    }

    /** Nobody bothers the animal for so many ticks. */
    public Stage cool(int ticks) {
        return this.set(this.anger - COOLING_PER_TICK * ticks);
    }

    /** The leader's all-clear call: half of the anger goes. */
    public Stage soothe() {
        return this.set(this.anger / 2);
    }

    private Stage set(double value) {
        this.anger = Math.clamp(value, 0.0, MOST);
        while (this.stage != Stage.CALM && this.anger < this.stage.leavesBelow) {
            this.stage = this.stage.below();
        }
        if (this.anger >= Stage.ATTACK.entersAt) {
            this.stage = Stage.ATTACK;
        } else if (this.anger >= Stage.WARNING.entersAt && this.stage != Stage.ATTACK) {
            this.stage = Stage.WARNING;
        } else if (this.anger >= Stage.UNEASY.entersAt && this.stage == Stage.CALM) {
            this.stage = Stage.UNEASY;
        }
        return this.stage;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/TemperTest.java
package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.entity.dinosaur.Temper.Stage;
import org.junit.jupiter.api.Test;

class TemperTest {
    private static final double TRICERATOPS = 2;
    private static final double BRACHIOSAURUS = 1;
    private static final double LIGHT = 0.02;

    private final Temper temper = new Temper();

    @Test
    void aVisitorAtTheOuterLineMakesItUneasyAndNoMore() {
        assertEquals(Stage.CALM, temper.crowd(190, 0, 1));
        assertEquals(Stage.UNEASY, temper.crowd(20, 0, 1));
        assertEquals(Stage.UNEASY, temper.crowd(10_000, 1, 1));
    }

    @Test
    void aStepIntoThePersonalSpaceBringsTheWarningAtOnce() {
        assertEquals(Stage.WARNING, temper.trespass());
        assertEquals(Stage.ATTACK, temper.ignored());
    }

    @Test
    void whoStepsBackAfterAWarningEndsIt() {
        temper.trespass();
        assertEquals(Stage.WARNING, temper.crowd(290, 1, TRICERATOPS));
        assertEquals(Stage.UNEASY, temper.crowd(20, 1, TRICERATOPS));
    }

    @Test
    void inPunchingRangeTheThirdBlowIsOneTooManyForAGiant() {
        temper.trespass();
        assertEquals(3, lightBlowsUntilAttack(BRACHIOSAURUS));
        TemperTest other = new TemperTest();
        other.temper.trespass();
        assertEquals(2, other.lightBlowsUntilAttack(TRICERATOPS));
    }

    @Test
    void lightBlowsAddUpAndAGiantTakesMoreOfThem() {
        assertEquals(4, lightBlowsUntilAttack(TRICERATOPS));
        assertEquals(7, new TemperTest().lightBlowsUntilAttack(BRACHIOSAURUS));
    }

    @Test
    void aHeavyBlowIsAnsweredAtOnce() {
        assertEquals(Stage.ATTACK, temper.hurt(Temper.HEAVY_BLOW_SHARE, 1, false));
        assertEquals(Stage.WARNING, new Temper().hurt(Temper.HEAVY_BLOW_SHARE, 1, true));
    }

    @Test
    void aBlowThatTookNoHealthIsNoBlow() {
        assertEquals(Stage.CALM, temper.hurt(0, 5, false));
        assertEquals(0, temper.anger());
    }

    @Test
    void itCoolsStepByStep() {
        temper.hurt(1, 1, false);
        assertEquals(Stage.ATTACK, temper.cool(800));
        assertEquals(Stage.WARNING, temper.cool(20));
        assertEquals(Stage.UNEASY, temper.cool(500));
        assertEquals(Stage.CALM, temper.cool(500));
    }

    @Test
    void theAllClearTakesHalf() {
        temper.trespass();
        assertEquals(Stage.UNEASY, temper.soothe());
        assertEquals(25, temper.anger());
    }

    private int lightBlowsUntilAttack(double irritability) {
        int blows = 1;
        while (temper.hurt(LIGHT, irritability, false) != Stage.ATTACK) {
            blows++;
        }
        return blows;
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/TemperWatch.java
package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.Temper.Stage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Feeds the {@link Temper} of one large plant eater with what happens round it, and shows that it
 * is uneasy: it looks at the nearest player and shakes its head. The warning and the attack belong
 * to the threat display, which reads {@link #stage()}. Server thread only.
 *
 * <p>Cost: one pass over the list of the entity sensor per {@value #CHECK_TICKS} ticks.
 */
public final class TemperWatch {
    private static final int CHECK_TICKS = 10;

    /** The outer line, as a multiple of the personal space. */
    private static final double OUTER_LINE = 1.5;

    /** An uneasy animal shows it again after so long. */
    private static final int CUE_TICKS = 200;

    private static final int LOOK_TICKS = 60;

    private final Dinosaur animal;
    private final double irritability;
    private final Predicate<Player> bothers;
    private final Temper temper = new Temper();
    private long nextCue;

    /**
     * Makes the watch of an animal.
     *
     * @param animal the animal
     * @param irritability how fast it gets angry: 1 for a Brachiosaurus, 2 for a Triceratops
     * @param bothers whether a player counts: the animal noticed him, and he is no trusted keeper
     */
    public TemperWatch(Dinosaur animal, double irritability, Predicate<Player> bothers) {
        this.animal = animal;
        this.irritability = irritability;
        this.bothers = bothers;
    }

    /** Returns the stage that the animal is in. */
    public Stage stage() {
        return this.temper.stage();
    }

    /** Runs each server tick of a living animal. */
    public void serverTick() {
        if ((this.animal.tickCount + this.animal.getId()) % CHECK_TICKS != 0) {
            return;
        }
        double space = this.animal.getSpeciesData().behaviour().personalSpaceRadius();
        Player near = this.nearestPlayer(space * OUTER_LINE);
        if (near == null) {
            this.temper.cool(CHECK_TICKS);
            return;
        }
        double distance = this.animal.distanceTo(near);
        Stage stage;
        if (distance <= space) {
            stage = this.temper.trespass();
        } else {
            double nearness = (space * OUTER_LINE - distance) / (space * (OUTER_LINE - 1));
            stage = this.temper.crowd(CHECK_TICKS, nearness, this.irritability);
        }
        if (stage == Stage.UNEASY) {
            this.showUnease(near);
        }
    }

    /**
     * Takes a blow at the animal. Call it after vanilla took the health.
     *
     * @param source the blow; one with no creature behind it, such as a fall, makes nobody angry
     * @param healthLost the health that it took
     */
    public void hurt(DamageSource source, float healthLost) {
        if (source.getEntity() instanceof LivingEntity) {
            this.temper.hurt(healthLost / this.animal.getMaxHealth(), this.irritability, false);
        }
    }

    private @Nullable Player nearestPlayer(double blocks) {
        List<LivingEntity> near =
                BrainUtil.getMemory(this.animal, MemoryModuleType.NEAREST_LIVING_ENTITIES);
        if (near == null) {
            return null;
        }
        Player nearest = null;
        double best = blocks * blocks;
        for (LivingEntity other : near) {
            if (other instanceof Player player
                    && player.isAlive()
                    && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
                    && this.bothers.test(player)
                    && this.animal.distanceToSqr(player) <= best) {
                nearest = player;
                best = this.animal.distanceToSqr(player);
            }
        }
        return nearest;
    }

    private void showUnease(Player player) {
        long now = this.animal.level().getGameTime();
        if (now < this.nextCue || !this.animal.isIdle()) {
            return;
        }
        this.nextCue = now + CUE_TICKS;
        BrainUtil.setForgettableMemory(
                this.animal, MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true),
                LOOK_TICKS);
        this.animal.oneShots().showUnease();
    }
}
```

**Tests in the game.** A player stands 10 blocks from a Triceratops (space 8): it shakes its head within 10 seconds and never roars. He steps to 7 blocks: it roars. An arrow with little damage makes a Brachiosaurus uneasy after two hits and does not make it whip its tail.

---

## H5. A horn breaks off and grows back

**An idea: in no package.**

**Open faults (Codex, confirmed):**

- The blow is given to a horn by its direction only. A bite into the front leg from ahead would strain a horn. It must read the struck body section (F2.6).
- `BrowHorns` does not ask if the animal is adult, though the rules say that a young one has nothing.
- The horns grow by the game time. Growth has its own clock (`GrowthClock`), which counts skipped nights and stops with `growth.enabled`.
- A blow on a horn whose growth is overdue strains the old stage. `hit` must grow it first.
- A horn that has healed keeps its last time, so it is not equal to `WHOLE` and stays in the save.
- `CarcassEntity` has its own save (619-654). The byte needs a line in it, or a reload gives the carcass whole horns.

**What the player sees.** After a long fight with a T. rex your Triceratops comes home with one horn: the tip is gone, or only a stump is left. It hits less hard now, and it may lose a rank contest that it would have won. Two days later the tip is back, or the stump is longer; in four days it is whole. From afar you know the old fighter in the herd by its broken horn.

**Why it beats the plan.** F2.16 has a head wound that lasts two minutes and that you see as a decal. Nothing in the plan changes the outline of an animal, and nothing lasts longer than an afternoon.

**No new art.** The horns are chains of bones: `hornLeftBottom1..4`, `hornLeftMiddle1..4`, `hornLeftTop1..4`, and the same on the right. A texture paints one of the four sets. Hidden `Top` bones give a chipped horn, hidden `Middle` bones with their children a stump. The renderer already hides the crest of the Brachiosaurus this way. The end face that comes free is painted: every pixel of it is solid in the brown, grey and black horn files of all four sets (male, female and Sorna skins; there is one model). The yellow tips lie over the middle and the top only, so they go with them.

**It would need** F2.16 (wear), F2.21 (weaker ram), F2.6 (which hits). **Rows:** XC46, XC66 to XC68, XC130 to XC132.

**State**

| Value | Saved | Synced |
|---|---|---|
| `HornWear` left and right: stage, strain, time of the last blow, time of the next growth | keys `horn_left`, `horn_right` in the `projectnublar` compound; no key for a whole horn | no |
| Both stages in one byte | no | `Dinosaur.HORN_WEAR`, sent on change only |

**Rules**

- A blow from within 60° of the snout strains the horn on its side by its share of the full health. Full strain runs out over 2,400 ticks. That is slower than the strain of a wound (600 ticks, D707): fighters circle between strikes (D529), and at 600 ticks no fight would ever break a horn.
- At 0.25 the tip goes, at 0.5 the horn. For an adult with 140 health and T. rex bites of 12.2 on the same side every 40 to 80 ticks: the fourth bite and the seventh, when it has 39 % of its health left. A bite every 21 seconds never does it.
- A ram that ends at a wall (audit 767) strains both horns by 0.1.
- 48,000 ticks per stage back, also while the animal is not loaded. A broken horn is whole after four days.
- Ram and horn damage × (1 − 0.05 per tip − 0.2 per broken horn). With a head wound (× 0.6, D707) the smaller of the two counts, not both.
- The size share of the dominance × 0.9 with a broken horn.
- A young animal and other species: nothing. A dead one keeps its horns as they are; the carcass gives no horn for a broken one.

**Keys** (`wounds.horns.*`): `enabled` (true), `chips_at` (0.25), `breaks_at` (0.5), `stage_ticks` (48,000; 0 = never grows back), `drop` (false).

**Cost at 100 animals.** Nothing per tick. The growth pass looks at two numbers per 8 ticks. The client hides at most 16 bones, with the bones looked up once per model.

**Where it is called**

- `Dinosaur`: a new accessor after `REVERSING`, the last one, as the note there asks: `HORN_WEAR` of type `BYTE`, defined as `(byte) 0`.
- `TriceratopsEntity`: a field `BrowHorns`. `hurt(source, lost)` in `actuallyHurt` (as in H4), `grow()` from `GrowthPass.run`, `save` before `saveContainer.write` (`Dinosaur.saveOwnData` 2052) and `load` after `saveContainer.read` (2143).
- F2.21 multiplies the ram by `weaponShare()`.
- `DinosaurRenderer`: a ticket `HORNS` (Byte) in `addRenderData`, for a Triceratops only. `CodeBones` gets the 16 bones once per model (`Top` and `Middle`, left and right, sets 1 to 4). In `adjust`, beside the two crests:

```text
Byte horns = renderPassInfo.getGeckolibData(HORNS);
if (horns != null) {
    bones.hideHorns(snapshots, HornWear.leftOf(horns), HornWear.rightOf(horns));
}
```

  `hideHorns` calls the present `setHidden` for each `Top` bone of a side at `CHIPPED` and each `Middle` bone at `BROKEN`. It must also call it with `false` for the others, as the crests do.
- `CarcassEntity` keeps the byte for its display animal.
- At the moment of a break (`strain` returns true): 12 `ItemParticleOption` or block particles of bone at the horn in one packet.

**The horn as an item.** F2.1 has the Triceratops horn as a drop of the carcass. Its sprite is Missing (art list 2287), and there is no such item in the code. A drop at the break can use it later. It falls once: `strain` returns true only on the change.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/HornWear.java
package net.dumbcode.projectnublar.entity.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How worn one brow horn of a Triceratops is (F2.16). Blows from the front strain the horn. Strain
 * fades, but enough of it in a short time chips the tip and then breaks the horn off. A worn horn
 * grows back a stage at a time. Immutable, and pure but for its codec.
 *
 * @param stage what is left of the horn
 * @param strain the damage that it took at {@code strainedAt}, as a share of the full health
 * @param strainedAt the game time of the last blow
 * @param growsAt the game time at which the horn grows by a stage; {@link #NEVER} for a whole one
 */
public record HornWear(Stage stage, double strain, long strainedAt, long growsAt) {
    /** The growth time of a horn that does not grow. */
    public static final long NEVER = Long.MAX_VALUE;

    /** A whole horn with no strain. */
    public static final HornWear WHOLE = new HornWear(Stage.WHOLE, 0, 0, NEVER);

    private static final int STAGE_BITS = 2;
    private static final int STAGE_MASK = 3;

    /** The saved form. An unknown stage reads as a whole horn. */
    public static final Codec<HornWear> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                            Codec.INT.xmap(Stage::byId, Stage::id)
                                    .fieldOf("stage").forGetter(HornWear::stage),
                            Codec.DOUBLE.optionalFieldOf("strain", 0.0)
                                    .forGetter(HornWear::strain),
                            Codec.LONG.optionalFieldOf("strained_at", 0L)
                                    .forGetter(HornWear::strainedAt),
                            Codec.LONG.optionalFieldOf("grows_at", NEVER)
                                    .forGetter(HornWear::growsAt))
                    .apply(instance, HornWear::new));

    /** What is left of a horn. */
    public enum Stage {
        /** Bottom, middle and top. */
        WHOLE(0),
        /** The top is gone. */
        CHIPPED(1),
        /** Only the bottom is left. */
        BROKEN(2);

        private final int id;

        Stage(int id) {
            this.id = id;
        }

        /** Returns the number that a save and a packet hold. */
        public int id() {
            return this.id;
        }

        /** Returns the stage of a number; {@link #WHOLE} for one that no stage has. */
        public static Stage byId(int id) {
            return switch (id) {
                case 1 -> CHIPPED;
                case 2 -> BROKEN;
                default -> WHOLE;
            };
        }
    }

    /**
     * The numbers of the horns.
     *
     * @param chipsAt the strain that takes the tip off
     * @param breaksAt the strain that breaks the horn off
     * @param fadeTicks after so many ticks all strain is gone
     * @param stageTicks a horn grows by a stage in so many ticks; with 0 it never grows back
     */
    public record Rules(double chipsAt, double breaksAt, int fadeTicks, int stageTicks) {
        /** The start values. The tip comes back in two days, a broken horn in four. */
        public static final Rules DEFAULTS = new Rules(0.25, 0.5, 2_400, 48_000);
    }

    /**
     * Returns the horn after a blow. The caller compares the stages: only a change from another
     * stage to {@link Stage#BROKEN} is a break, so a broken horn never breaks again.
     *
     * @param healthShare the health that the blow took, as a share of the full health
     * @param gameTime the game time now
     * @param rules the numbers
     */
    public HornWear hit(double healthShare, long gameTime, Rules rules) {
        double strained = this.strainAt(gameTime, rules) + Math.max(0, healthShare);
        Stage worn = strained >= rules.breaksAt()
                ? Stage.BROKEN
                : strained >= rules.chipsAt() && this.stage == Stage.WHOLE
                        ? Stage.CHIPPED
                        : this.stage;
        if (worn == this.stage) {
            return new HornWear(worn, strained, gameTime, this.growsAt);
        }
        return new HornWear(worn, strained, gameTime, nextGrowth(worn, gameTime, rules));
    }

    /**
     * Returns the horn at a time: this object while nothing changed. A long time away grows more
     * than one stage at once.
     */
    public HornWear grown(long gameTime, Rules rules) {
        HornWear horn = this;
        while (horn.stage != Stage.WHOLE && gameTime >= horn.growsAt) {
            Stage next = horn.stage == Stage.BROKEN ? Stage.CHIPPED : Stage.WHOLE;
            horn = new HornWear(next, 0, horn.growsAt, nextGrowth(next, horn.growsAt, rules));
        }
        return horn;
    }

    /** Returns the strain that is left at a time. */
    double strainAt(long gameTime, Rules rules) {
        double faded = (gameTime - this.strainedAt) / (double) rules.fadeTicks();
        return Math.max(0, this.strain - rules.breaksAt() * Math.max(0, faded));
    }

    private static long nextGrowth(Stage stage, long from, Rules rules) {
        return stage == Stage.WHOLE || rules.stageTicks() <= 0 ? NEVER : from + rules.stageTicks();
    }

    /** Returns both horns as the one byte that goes to the client. */
    public static byte pack(HornWear left, HornWear right) {
        return (byte) (left.stage.id() | right.stage.id() << STAGE_BITS);
    }

    /** Returns the stage of the left horn in a byte of {@link #pack}. */
    public static Stage leftOf(byte horns) {
        return Stage.byId(horns & STAGE_MASK);
    }

    /** Returns the stage of the right horn in a byte of {@link #pack}. */
    public static Stage rightOf(byte horns) {
        return Stage.byId(horns >> STAGE_BITS & STAGE_MASK);
    }

    /**
     * Returns the share of its ram and horn damage that an animal with these horns still does: 1
     * with both, 0.6 with two stumps.
     */
    public static double weaponShare(HornWear left, HornWear right) {
        return 1 - loss(left.stage) - loss(right.stage);
    }

    private static double loss(Stage stage) {
        return switch (stage) {
            case WHOLE -> 0;
            case CHIPPED -> 0.05;
            case BROKEN -> 0.2;
        };
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/HornWearTest.java
package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.serialization.JsonOps;
import net.dumbcode.projectnublar.entity.dinosaur.HornWear.Rules;
import net.dumbcode.projectnublar.entity.dinosaur.HornWear.Stage;
import org.junit.jupiter.api.Test;

class HornWearTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final Rules RULES = Rules.DEFAULTS;
    /** A Tyrannosaurus bite takes 12.2 of the 140 health of an adult. */
    private static final double BITE = 12.2 / 140;

    @Test
    void theFourthBiteInAFightChipsTheHornAndTheSeventhBreaksIt() {
        HornWear horn = HornWear.WHOLE;
        Stage[] stages = new Stage[7];
        for (int i = 0; i < stages.length; i++) {
            horn = horn.hit(BITE, 80L * i, RULES);
            stages[i] = horn.stage();
        }
        assertEquals(Stage.WHOLE, stages[2]);
        assertEquals(Stage.CHIPPED, stages[3]);
        assertEquals(Stage.CHIPPED, stages[5]);
        assertEquals(Stage.BROKEN, stages[6]);
    }

    @Test
    void bitesFarApartDoNothing() {
        HornWear horn = HornWear.WHOLE;
        for (int i = 0; i < 20; i++) {
            horn = horn.hit(BITE, 700L * i, RULES);
        }
        assertEquals(Stage.WHOLE, horn.stage());
    }

    @Test
    void aBrokenHornStaysBrokenAndItsTimeRunsOn() {
        HornWear broken = HornWear.WHOLE.hit(0.6, 100, RULES);
        HornWear again = broken.hit(0.6, 200, RULES);
        assertEquals(Stage.BROKEN, again.stage());
        assertEquals(broken.growsAt(), again.growsAt());
    }

    @Test
    void itGrowsBackAStageAtATimeAlsoWhileItWasNotLoaded() {
        HornWear broken = HornWear.WHOLE.hit(0.6, 0, RULES);
        assertSame(broken, broken.grown(47_999, RULES));
        assertEquals(Stage.CHIPPED, broken.grown(48_000, RULES).stage());
        assertEquals(Stage.WHOLE, broken.grown(500_000, RULES).stage());
    }

    @Test
    void withNoStageTimeItNeverGrowsBack() {
        Rules never = new Rules(0.25, 0.5, 600, 0);
        HornWear broken = HornWear.WHOLE.hit(0.6, 0, never);
        assertSame(broken, broken.grown(Long.MAX_VALUE - 1, never));
    }

    @Test
    void oneByteCarriesBothHorns() {
        HornWear broken = HornWear.WHOLE.hit(0.6, 0, RULES);
        HornWear chipped = HornWear.WHOLE.hit(0.3, 0, RULES);
        byte horns = HornWear.pack(broken, chipped);
        assertEquals(Stage.BROKEN, HornWear.leftOf(horns));
        assertEquals(Stage.CHIPPED, HornWear.rightOf(horns));
        assertEquals(0.75, HornWear.weaponShare(broken, chipped), TOLERANCE);
    }

    @Test
    void aSaveBringsTheHornBack() {
        HornWear horn = HornWear.WHOLE.hit(0.3, 1_234, RULES);
        var saved = HornWear.CODEC.encodeStart(JsonOps.INSTANCE, horn).getOrThrow();
        assertEquals(horn, HornWear.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/BrowHorns.java
package net.dumbcode.projectnublar.entity.dinosaur;

import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/**
 * The two brow horns of a Triceratops on the server: it gives each blow from the front to the horn
 * on that side, lets the horns grow, saves them and tells the client their stages in one byte
 * ({@link Dinosaur#HORN_WEAR}).
 */
public final class BrowHorns {
    private static final String LEFT_KEY = "horn_left";
    private static final String RIGHT_KEY = "horn_right";

    /** Blows from this far to each side of the snout meet the horns, in degrees. */
    private static final float FRONT_DEGREES = 60;

    private final Dinosaur animal;
    private final HornWear.Rules rules;
    private HornWear left = HornWear.WHOLE;
    private HornWear right = HornWear.WHOLE;

    /** Makes the horns of an animal with the numbers of the server file. */
    public BrowHorns(Dinosaur animal, HornWear.Rules rules) {
        this.animal = animal;
        this.rules = rules;
    }

    /**
     * Takes a blow. Call it after vanilla took the health.
     *
     * @param source the blow
     * @param healthLost the health that it took
     * @return whether a horn broke off in this blow
     */
    public boolean hurt(DamageSource source, float healthLost) {
        Vec3 from = source.getSourcePosition();
        if (from == null || healthLost <= 0) {
            return false;
        }
        float side = this.bearingTo(from);
        return Math.abs(side) <= FRONT_DEGREES
                && this.strain(side > 0, healthLost / this.animal.getMaxHealth());
    }

    /**
     * Strains one horn. A ram that ends at a wall calls it for both.
     *
     * @param isRight which horn
     * @param healthShare the strain, as a share of the full health
     * @return whether that horn broke off now
     */
    public boolean strain(boolean isRight, double healthShare) {
        long now = this.animal.level().getGameTime();
        HornWear before = isRight ? this.right : this.left;
        HornWear after = before.hit(healthShare, now, this.rules);
        this.set(isRight ? this.left : after, isRight ? after : this.right);
        return before.stage() != HornWear.Stage.BROKEN
                && after.stage() == HornWear.Stage.BROKEN;
    }

    /** Lets the horns grow. The growth pass calls it every 8 ticks. */
    public void grow() {
        long now = this.animal.level().getGameTime();
        this.set(this.left.grown(now, this.rules), this.right.grown(now, this.rules));
    }

    /** Returns the share of the ram and horn damage that is left ({@link HornWear#weaponShare}). */
    public double weaponShare() {
        return HornWear.weaponShare(this.left, this.right);
    }

    /** Writes the horns; an animal with whole ones that nothing strained has no key. */
    public void save(NublarSaveContainer container) {
        put(container, LEFT_KEY, this.left);
        put(container, RIGHT_KEY, this.right);
    }

    /** Reads the horns. */
    public void load(NublarSaveContainer container) {
        this.set(
                container.get(LEFT_KEY, HornWear.CODEC).orElse(HornWear.WHOLE),
                container.get(RIGHT_KEY, HornWear.CODEC).orElse(HornWear.WHOLE));
    }

    private static void put(NublarSaveContainer container, String key, HornWear horn) {
        container.put(key, HornWear.CODEC, horn.equals(HornWear.WHOLE) ? null : horn);
    }

    /** The synced byte goes out only when it changes: the entity data compares it. */
    private void set(HornWear newLeft, HornWear newRight) {
        this.left = newLeft;
        this.right = newRight;
        this.animal
                .getEntityData()
                .set(Dinosaur.HORN_WEAR, HornWear.pack(newLeft, newRight));
    }

    /** How far to the right of the snout a place is, in degrees; to the left it is below 0. */
    private float bearingTo(Vec3 place) {
        double dx = place.x - this.animal.getX();
        double dz = place.z - this.animal.getZ();
        float yaw = (float) Math.toDegrees(Mth.atan2(dz, dx)) - 90;
        return Mth.wrapDegrees(yaw - this.animal.yBodyRot);
    }
}
```

**Tests in the game.** Seven hits from the front-right break the right horn, the left one stays. The same hits from behind do nothing. A second client sees the stump. A save, a load and 48,000 ticks later the horn is chipped. Client picture test: the stump of each set from three sides, no hole in it.

---

## H6. Two Triceratops lock horns over the lead

**An idea: in no package.**

**Open faults (Codex, confirmed):**

- `ChallengeGroupLeader.start` changes the leader (`group.challenge`) before the scene. The old leader's herd turns to the new one while the two still shove. The change must come after the scene.
- A6 (`31_designs_ai.md`) and this timeline both own two animals in a scene, with two ways to approach and to stop. Only one may stay.
- `ReverseMove` can refuse the walk backward. Then the winner goes on into the loser. Both must stop together.
- Each client picks `attack1` or `attack2` by chance, so two players see different shoves. It needs the synced clip of F2.5.
- The game test passes with no shove at all, because the leader has changed before. It must also ask for the touch, the 60 ticks and the way back.

**What the player sees.** Two bulls face each other and roar. They walk together until the horns meet and shake their heads against each other for three seconds. Then one gives way, walks backward with the other after it, turns and leaves. No one is hurt, and the winner leads the herd.

**Why it beats the plan.** F2.18 settles a rank contest by two animals that look at each other from up to 8 blocks and roar. It is the same for each species. The Triceratops has the clips for more: `attack1` (1 s, loops) moves only the neck and the head, so two animals that stand horn to horn seem to shove (to check by eye), and the reverse walk is built (D753).

**It would need** F2.18. **Rows:** XC37, XC40, XC43, XC57 to XC60.

**Timeline**

| Phase | Ticks | What moves |
|---|---|---|
| Roar | 71 | face-off as now, `roar` for its whole length |
| Close in | up to 100 | walk pace, straight at each other. They do not meet: it ends here |
| Shove | 60 | both stand in the attack state, dust at the feet of both (F2.14) |
| Drive back | up to 60 | the loser walks backward (`ReverseMove`, a third of its walk: about 1.4 blocks in 60 ticks), the winner follows at the same pace |
| Over | | the loser walks away (F2.18 "Give way"); its cooldown starts |

The loser of a rank contest is a new case for the reverse walk: D753 names a feeder, no room to turn and a dead end (question H6-a). With a no the loser turns and walks off after the shove.

When A6 (`31_designs_ai.md`) is built, this timeline runs on its `PairAct`, so there is one rule for how two animals start and stop a scene.

The rank rule decides before it starts, as now (`DinoGroup.challenge`). So nothing about the lead changes, only the picture.

**Distance.** Horn tips reach 3.46 blocks in front of the middle of an adult (measured, `docs/dinosaur-hitboxes-and-movement-design.md:218`; the model file gives 3.48). Less 0.35 for each animal so that the horns cross: 6.2 blocks between the middles, times the size of each animal. That the horns meet and do not pass through the frill must be looked at in the game.

**State.** Start time, tick of the touch, the other animal: in the behaviour of both. Not saved: a load ends the contest, and the new leader stays. The clip runs by the synced attack state; no hit belongs to it, so F2.7 must not give this state a hit area. The attack state picks `attack1` or `attack2` by chance today; both move the neck and the head only. When F2.5 can name a clip, name `attack1`.

**Exit.** One is hurt, leaves the group, unloads (BD-37 row M72b), takes a target, or ground is missing between them: `OVER`. With a broken horn (H5) the contest runs the same.

**Keys.** None. **Cost at 100 animals.** At most one contest per herd and minute, a few steps of two animals.

**Where it is called.** `ChallengeGroupLeader.start` (after `group.challenge`) starts a new behaviour `LockHorns` on both animals when both are Triceratops with more than 0.75 growth; for all others the face-off stays. `LockHorns.tick` asks `HornLock.phaseAt` and sets the walk target, the attack state or the reverse move (`ReverseMove.tryStart` with one new `Trigger`, `YIELD`). `Dinosaur.isStandingOnPurpose` already covers the shove, because it reads the attack state.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/HornLock.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * The timeline of a rank contest between two Triceratops (F2.18): they face each other, roar, walk
 * together until the horns touch, shove, and the loser backs off. The contest is decided before it
 * starts, by the rank rule; this is only what the player sees. Nobody is hurt.
 *
 * <p>Pure: no Minecraft type. Both animals read the same start time, so they stay in step.
 */
public final class HornLock {
    /** What both animals do. */
    public enum Phase {
        /** They turn to each other and roar. */
        ROAR,
        /** They walk together. */
        CLOSE_IN,
        /** The horns are locked and both shake their heads. */
        SHOVE,
        /** The loser walks backward and the winner follows. */
        DRIVE_BACK,
        /** It is over: the loser walks away. */
        OVER
    }

    /** The roar clip of the Triceratops is 3.54 seconds long. */
    public static final int ROAR_TICKS = 71;

    /** Walking together takes at most so long; then the contest ends with no shove. */
    public static final int CLOSE_IN_TICKS = 100;

    /** Three loops of the one-second {@code attack1} clip. */
    public static final int SHOVE_TICKS = 60;

    /** A reverse walk ends after 3 blocks or 60 ticks (D753). */
    public static final int DRIVE_BACK_TICKS = 60;

    /** From the middle of an adult to the tips of its horns, in blocks at the adult size. */
    private static final double FRONT_BLOCKS = 3.46;

    /** So far the horns of the two reach past each other. */
    private static final double OVERLAP_BLOCKS = 0.7;

    /** The horns touch when the gap is this near to the right one. */
    private static final double GAP_TOLERANCE_BLOCKS = 0.35;

    private HornLock() {
        throw new AssertionError("No HornLock instances");
    }

    /**
     * Returns the distance between the middles of two animals whose horns are locked.
     *
     * @param firstSize the size of the one against an adult of the base height
     * @param secondSize the size of the other
     */
    public static double lockedGap(double firstSize, double secondSize) {
        double sizes = firstSize + secondSize;
        return FRONT_BLOCKS * sizes - OVERLAP_BLOCKS * sizes / 2;
    }

    /** Whether two animals at this distance touch horns. */
    public static boolean isLocked(double distance, double firstSize, double secondSize) {
        return distance <= lockedGap(firstSize, secondSize) + GAP_TOLERANCE_BLOCKS;
    }

    /**
     * Returns the phase of a contest.
     *
     * @param ticks the ticks since the start
     * @param lockedAt the tick at which the horns touched, or -1 while they have not
     */
    public static Phase phaseAt(int ticks, int lockedAt) {
        if (ticks < ROAR_TICKS) {
            return Phase.ROAR;
        }
        if (lockedAt < 0) {
            return ticks < ROAR_TICKS + CLOSE_IN_TICKS ? Phase.CLOSE_IN : Phase.OVER;
        }
        int locked = ticks - lockedAt;
        if (locked < SHOVE_TICKS) {
            return Phase.SHOVE;
        }
        return locked < SHOVE_TICKS + DRIVE_BACK_TICKS ? Phase.DRIVE_BACK : Phase.OVER;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/HornLockTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HornLock.Phase;
import org.junit.jupiter.api.Test;

class HornLockTest {
    private static final double TOLERANCE = 1.0E-9;

    @Test
    void twoAdultsLockSixBlocksApart() {
        assertEquals(6.22, HornLock.lockedGap(1, 1), TOLERANCE);
        assertTrue(HornLock.isLocked(6.5, 1, 1));
        assertFalse(HornLock.isLocked(6.6, 1, 1));
    }

    @Test
    void aSmallRivalStandsNearer() {
        assertTrue(HornLock.lockedGap(1, 0.8) < HornLock.lockedGap(1, 1));
    }

    @Test
    void theContestRunsThroughItsPhases() {
        assertEquals(Phase.ROAR, HornLock.phaseAt(0, -1));
        assertEquals(Phase.CLOSE_IN, HornLock.phaseAt(71, -1));
        assertEquals(Phase.SHOVE, HornLock.phaseAt(100, 100));
        assertEquals(Phase.DRIVE_BACK, HornLock.phaseAt(160, 100));
        assertEquals(Phase.OVER, HornLock.phaseAt(220, 100));
    }

    @Test
    void rivalsThatCannotMeetGiveUp() {
        assertEquals(Phase.OVER, HornLock.phaseAt(171, -1));
    }
}
```

**Tests in the game.** Two adults, the challenger 0.2 higher in rank: after at most 300 ticks it leads, both have full health, and the loser stands at least 1 block farther back than at the touch. A wall between them: it ends after 171 ticks with the same leader change.

---

## H7. Horsetail at the water, fallen trunks in the forest

**What the player sees.** Horsetail stands in a green belt along rivers and ponds, never on a dry hill, and only in its own biomes. Whoever looks for it for the plant eaters looks for water. In the woods with the trees of the four new wood sets, some trunks lie on the ground beside their stump, with mushrooms on them.

**Why it beats the plan.** R01 says "worldgen in listed biomes" and gives no rule for the place. Vanilla 26.2 has everything for it. Sugar cane grows near water by the same test (`VegetationFeatures.nearWaterPredicate`, line 662), and `minecraft:fallen_tree` lays trunks (`Feature.java:63`). So this is data and no code. The mod places its horsetail by data too, but its trunks are saved structures with their own placing code. The trunks are more than R01 lists (five plants, four wood sets and the petrified tree), so they need a yes when R01 is planned.

**Package:** R01. **Rows:** XC206, XC208, XC235 to XC237.

**Files.** The names of the blocks are guesses until R01 names them. The data generator of the mod should write the files, and the biomes come from tags. The horsetail block itself decides where it can stand (`canSurvive`), and `simple_block` asks it before it places one.

```json
{
  "type": "minecraft:simple_block",
  "config": {
    "to_place": {
      "type": "minecraft:simple_state_provider",
      "state": { "Name": "projectnublar:horsetail" }
    }
  }
}
```

`worldgen/configured_feature/horsetail.json`, and the place of it, `worldgen/placed_feature/horsetail_waterside.json`:

```json
{
  "feature": "projectnublar:horsetail",
  "placement": [
    { "type": "minecraft:rarity_filter", "chance": 4 },
    { "type": "minecraft:in_square" },
    { "type": "minecraft:count", "count": 48 },
    {
      "type": "minecraft:random_offset",
      "xz_spread": { "type": "minecraft:trapezoid", "min": -6, "max": 6, "plateau": 0 },
      "y_spread": 0
    },
    { "type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING" },
    { "type": "minecraft:biome" },
    {
      "type": "minecraft:block_predicate_filter",
      "predicate": {
        "type": "minecraft:all_of",
        "predicates": [
          { "type": "minecraft:matching_block_tag", "tag": "minecraft:air" },
          {
            "type": "minecraft:any_of",
            "predicates": [
              {
                "type": "minecraft:matching_fluids",
                "offset": [1, -1, 0],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              },
              {
                "type": "minecraft:matching_fluids",
                "offset": [-1, -1, 0],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              },
              {
                "type": "minecraft:matching_fluids",
                "offset": [0, -1, 1],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              },
              {
                "type": "minecraft:matching_fluids",
                "offset": [0, -1, -1],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              },
              {
                "type": "minecraft:matching_fluids",
                "offset": [2, -1, 0],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              },
              {
                "type": "minecraft:matching_fluids",
                "offset": [-2, -1, 0],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              },
              {
                "type": "minecraft:matching_fluids",
                "offset": [0, -1, 2],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              },
              {
                "type": "minecraft:matching_fluids",
                "offset": [0, -1, -2],
                "fluids": ["minecraft:water", "minecraft:flowing_water"]
              }
            ]
          }
        ]
      }
    }
  ]
}
```

Sugar cane looks 1 block for water; here it is 1 or 2, so the belt is two blocks wide, also beside a stream of one block. The height and the biome are read after the offset, for the place where the plant would stand. Vanilla's sugar cane reads them before it, so a try beside a slope is lost and a plant can stand up to its offset inside the next biome. If the horsetail is a two-block plant, `simple_block` sets both halves of a vanilla double plant.

The trunk, one file per wood set, `worldgen/configured_feature/fallen_<wood>.json`:

```json
{
  "type": "minecraft:fallen_tree",
  "config": {
    "trunk_provider": {
      "type": "minecraft:simple_state_provider",
      "state": { "Name": "projectnublar:<wood>_log" }
    },
    "log_length": { "type": "minecraft:uniform", "min_inclusive": 5, "max_inclusive": 9 },
    "stump_decorators": [],
    "log_decorators": [
      {
        "type": "minecraft:attached_to_logs",
        "probability": 0.1,
        "block_provider": {
          "type": "minecraft:simple_state_provider",
          "state": { "Name": "minecraft:brown_mushroom" }
        },
        "directions": ["up"]
      }
    ]
  }
}
```

Vanilla puts the fallen oak into the random choice of the trees (`VegetationFeatures.java:153`). The feature that places the living trees of R01 does the same.

**State, keys, cost.** None in the running game. In generation, 48 tries in one chunk of 4, each one height, one biome and at most 9 block reads, and what `canSurvive` reads. A switch as for the fossils (`projectnublar:config_switch`, as in `amber_ore_placed.json`) can turn it off.

**Where it is called.** Fabric adds the placed feature with `BiomeModifications` as it adds the fossils (`ProjectNublarFabric.java:161`), step `VEGETAL_DECORATION`; NeoForge with one biome modifier file. One place per loader, so nothing generates twice.

**Tests.** GameTest with a fixed seed and the placed feature without its rarity and biome lines, so that no try is lost by chance: a pool of 3 × 3 water in a field of grass, 200 tries. Horsetail stands, some of it 1 and some 2 blocks from the water, and none farther. The same seed and tries in a field with no water: none stands. A ditch of 1 block gives horsetail on both sides. `fallen_<wood>` on a flat floor: the test counts the lying logs (3 to 7) and does not take the answer of the feature, which says yes for a stump alone. The JSON was checked by reading against the codecs of 26.2 and was not loaded.

---

## Decisions for the lead

| # | Question | Recommendation |
|---|---|---|
| H1-a | Does a raptor that stalks a player stand still while he looks at it? | Answered 2026-12-28: it stands still, or it slips into cover. Cover near, distance, character and some chance decide together. Built here, but for the search of the cover, which is F2.19's |
| H1-b | Can a player drive off a lone raptor by walking at it? | Answered 2026-12-28: it leaves for good, backs off and returns, or attacks. Courage and hunger, your weapon and armour, distance and some chance decide together. Built here |
| H1-c | Must a raptor that stalked you roar before it strikes, as every animal does before its first hit on a player? | Answered 2026-12-28: no roar after a stalk |
| H2-a | Does courage move the health at which a fighter breaks off, from 30 % for all to 20 to 40 %? | Answered 2026-12-28: yes, and about 10 points lower with its own young near |
| H3-a (idea) | Is an animal born with a small character of its own beside its genes (±0.15, inherited)? D725 and D726 say no for genes and intelligence | Yes at ±0.15, shown on the scan card. It ships at 0 until you decide |
| H4-a (idea) | Does a light blow (below 5 % of the health) make a large plant eater angry step by step and not attack at once? Today's rule is "after damage, no display" | Yes. A heavy blow is still answered at once |
| H5-a (idea) | Do broken horns grow back? Those of the real animal do not | Yes, in two steps of two days each. The key 0 makes a break last for ever |
| H5-b (idea) | Does a horn that breaks off drop the horn item? Then a player can harvest horns from a living herd | No in the Beta. The carcass gives it, as decided. The key is there |
| H6-a (idea) | May the loser of a horn contest walk backward? D753 lists other cases only | Yes, at most 60 ticks |

## Changes that the plan would need (proposals only; no plan file was changed)

- F2.19: a line for the stalk of a player by a Velociraptor (H1) beside D521, with the keys `hunt.gaze.*`; the clocks of D389 and D709 under a stare; the cover search also for a stalk. It needs the hunt cooldown first.
- F2.21: no display after a stalk; the strength of CO2 and `StandOrRun` in the D523 step, with 20 to 40 % in place of 30 %; draw among attacks that reach the target.
- F2.3: `BehaviourGenes` also gives a `Temperament`.
- F2.18: each species' own roar in a rank contest, and the whole length of the clip (a fault of today).
- H4, H5, H6 and the birth draw of H3 are ideas and change nothing now.
- R01: the two place rules of H7; doors and trapdoors with wooden sounds; logs in `minecraft:logs_that_burn`, so that they give charcoal.
