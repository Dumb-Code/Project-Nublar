# Designs H1 to H7: stalking, courage, character, anger and horns

From Raxiores Of Raxiore 0.6 (catalogue 12, rows XC). Ledger: `28_ledger_ror_rest.md`.

| Design | Package | New behaviour is on or off at the start |
|---|---|---|
| H1 The raptor stops when you look at it | F2.19 | on; the lead decides |
| H2 It counts its chances before it stands | F2.21 | off, with the same switch as CO2 |
| H3 Each animal has a character that it inherits | F2.3, F1.5 | genes on; the birth draw off until the lead says yes |
| H4 Four stages of anger that you can read | F2.21 | on; the lead decides one point |
| H5 A horn breaks off and grows back | F2.16, F2.21 | on; the drop is off until the lead says yes |
| H6 Two Triceratops lock horns over the lead | F2.18 | on |
| H7 Horsetail at the water, fallen trunks in the forest | R01 | on |

**How this was checked.** All Java blocks were compiled and their tests run in a scratch copy of the mod, with the small additions that each design names. Nothing ran in the game. Every number is a start value for the playtest unless a source stands beside it.

**Clips.** Each clip named here was found in the species' own file under `geckolib/animations/entity`, and its bones were compared with the model. No design needs a new clip.

**Sounds.** The only animal sounds in the mod are those of the T. rex. The snort of H4, the roars of H4 and H6 and the crack of H5 wait for F2.15. Until then the animals are silent there. They must not borrow the T. rex roar.

**The charge.** The charge that gathers pace (XC39, XC55) is covered by G1 in `37_designs_creatures.md`, which moves the animal, and CO6 in `36_designs_combat.md`, which sets the force.

---

## H1. The raptor stops when you look at it

**What the player sees.** You walk home through the trees. A Velociraptor stands 15 blocks away, quite still, and looks at you. You look away for a moment. It is nearer now, and stands still again. While you watch it, it does not move. You walk on, and it keeps up behind you, out of reach. Walk for 10 seconds without a look over your shoulder, or let it get within 8 blocks behind you, and it comes. Walk straight at it from afar and it backs off, and a single raptor gives up. But a pack does not: while you hold the eyes of one, the others that you do not see come closer from the side. Staring buys time, not safety: after 30 seconds of it the raptor is no longer impressed, and it grows bolder.

**Why it beats the plan.** The plan ends a stalk when the prey takes the hunter as a threat (D521). A player never does that in the game's sense, so a raptor walks at you at half pace whether you look at it or not. Here your own view is the control. No new clip: a raptor that stands still needs none, and it creeps with `move.walk` as the plan has it. On the Nublar model `stalk` (2.5 s, all 112 bones fit) can take over when F2.10 releases it. The Sorna model has no `stalk` and no main idle, so there it stands quite still, which suits this.

**Package:** F2.19. **Rows:** XC77, XC80 to XC82, XC85 to XC87, XC89, LC129, LC155.

**State.** `GazeStalk` in the behaviour: nerve, ticks watched, ticks in all. Server only, not saved: after a reload the hunt starts new. No synced value.

**Steps**, every 5 ticks of a stalk:

1. What does the player see? Behind his back by more than 120° (D709): back turned. Within 60° of the middle of his view, in sight and at most 24 blocks away: watched. Else unseen. The look itself is vanilla's `LivingEntity.isLookingAtMe`, with the cone of the Creaking (0.5).
2. The nerve moves, and the hunter takes one of five moves.

| The player | Nerve per tick | The hunter |
|---|---|---|
| looks elsewhere | +0.001 | creeps at half its walk; runs after a player who walks off, up to 12 blocks behind him |
| has his back turned | +0.003 | the same; strikes within 8 blocks |
| sprints away (0.25 blocks per tick or more) | +0.006 | runs after him, soon strikes |
| stares | −0.002 down to 0.2; after 600 ticks of it +0.001 | stands still |
| walks at it and looks at it | −0.01 | stands still, backs off within 12 blocks, gives up at 0 |

It strikes at nerve 1, but only within 2 × the spring distance and with a third of its stamina (the rush limits of D709); else it gives up and slips away. It also strikes within 4 blocks (5 ticks of the player's walk counted ahead), when it is hurt, and after 2,400 ticks. It gives up at 40 % health. Mates that stalk the same player share a loss, so four raptors lose a quarter each.

**Start values.** Start nerve 0.4, own. 8 blocks: D709. 40 % and 2,400 ticks: the mod. 60° and 120°: vanilla's Creaking and D709. The rest is own.

**With three rules of the plan**

- **The warning.** The plan gives a player a threat display before the first hit (F2.21). H1 keeps that: the strike starts with the display, and the attack follows if the player stays. Whether the stare itself is warning enough is question H1-c.
- **The hunt watchdog (D389)** ends a hunt after 200 ticks with no progress. It does not count while `isStalking()`, or a stare of 10 seconds would end the hunt.
- **The pack's call (D709)** comes 30 to 120 ticks after the start. With a player as prey this clock runs only in ticks in which he watches no member. Else every pack attacks before a stare can mean anything.

**Keys** (`SpeciesCoreConfig`, new group `hunt.gaze`): `enabled` (true), `stare_patience_ticks` (600), `longest_ticks` (2,400), `quit_health` (0.4). Species data: `behaviour.hold_when_seen`, true for the Velociraptor and the Dilophosaurus. A Tyrannosaurus does not care who sees it.

**With the genes.** `withSpring` takes the D709 distance (6 to 14). With H3 the start nerve is 0.4 + 0.2 × courage and the stare patience is 600 × (1 − 0.3 × patience): a hasty animal loses its respect sooner.

**With the pack plan (F2.19).** Each member keeps its own stalk, so only the watched one stands still. The first member that strikes makes the leader call the attack at once, and each other one calls `provoke()`. For prey that is no player, D521 stays as it is.

**Cost at 100 animals.** Only a hunter of a player pays. One look per 5 ticks is at most two lines through the blocks. Ten stalkers at once: 4 lines per tick on average.

**Where it is called**

- `Dinosaur.getFightingBehaviours` (3059): `new StalkPlayer()` goes in front of the walk to the target, and that walk gets a condition:

```text
new StalkPlayer(),
new SetWalkTargetToAttackTarget<Dinosaur>()
        .speedModifier((attacker, target) -> attacker.runModifier())
        .startCondition(hunter -> !hunter.isStalking()),
```

- `Dinosaur` gets a plain server field `stalking` with `isStalking()` and `setStalking(boolean)`.
- After a stalk that it gave up the animal needs the hunt cooldown of F2.19 (`needs.hunt_cooldown_seconds`). Without it the hungry raptor picks the same player again after a minute (`AGAIN_TICKS`), and in that minute it hunts him the present way. So H1 must land with or after that cooldown.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/GazeStalk.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import java.util.Objects;

/**
 * How one hunter stalks a player who can look back at it (F2.19). The hunter creeps while the
 * player looks elsewhere, stands still while the player looks at it, and strikes when the player
 * turns the back on it. Its nerve decides when it stops waiting: it grows while nobody watches and
 * while the player runs, and it falls while the player stares or walks at the hunter.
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
        /** Stands still and looks at the player. */
        FREEZE,
        /** Walks away from a player who comes at it. */
        GIVE_GROUND,
        /** Ends the stalk and attacks. */
        STRIKE,
        /** Ends the hunt. */
        GIVE_UP
    }

    /**
     * The numbers of a stalk. Every gain and loss is a share of full nerve per tick.
     *
     * @param springBlocks from this near the hunter strikes at a turned back
     * @param cornerBlocks from this near it bites, whatever the player looks at
     * @param quitHealthShare at or below this share of its health it gives up
     * @param unseenGain gain while the player looks elsewhere
     * @param backGain gain while the player's back is turned
     * @param fleeGain gain while the player runs away from it
     * @param stareLoss loss while the player stares; it never takes the last {@code stareFloor}
     * @param stareFloor the nerve that a stare alone leaves
     * @param approachLoss loss while the player walks at it and looks at it
     * @param starePatienceTicks after so many watched ticks a stare no longer impresses it
     * @param longestTicks after so many ticks it strikes or gives up
     */
    public record Rules(
            double springBlocks,
            double cornerBlocks,
            double quitHealthShare,
            double unseenGain,
            double backGain,
            double fleeGain,
            double stareLoss,
            double stareFloor,
            double approachLoss,
            int starePatienceTicks,
            int longestTicks) {
        /** The start values, for an animal with no gene edit. Tuned in game. */
        public static final Rules DEFAULTS =
                new Rules(8, 4, 0.4, 0.001, 0.003, 0.006, 0.002, 0.2, 0.01, 600, 2_400);

        /** Returns these numbers with another spring distance (D709: 6 to 14 blocks). */
        public Rules withSpring(double blocks) {
            return new Rules(blocks, this.cornerBlocks, this.quitHealthShare, this.unseenGain,
                    this.backGain, this.fleeGain, this.stareLoss, this.stareFloor,
                    this.approachLoss, this.starePatienceTicks, this.longestTicks);
        }
    }

    /**
     * What the hunter knows at one step.
     *
     * @param sight what the player sees of it
     * @param distanceBlocks how far away the player is
     * @param closingBlocksPerTick how fast the player comes nearer by its own walk; below 0 it goes
     * @param healthShare the health of the hunter, 0 to 1
     * @param canRush whether it has the stamina for a rush
     * @param packMates how many others stalk the same player
     */
    public record View(
            Sight sight,
            double distanceBlocks,
            double closingBlocksPerTick,
            double healthShare,
            boolean canRush,
            int packMates) {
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

    /** So much farther than the spring distance a player who walks at it makes it back off. */
    private static final double GROUND_MARGIN_BLOCKS = 4;

    private final Rules rules;
    private double nerve;
    private int watchedTicks;
    private int ticks;
    private boolean struck;

    /**
     * Starts a stalk.
     *
     * @param rules the numbers of this hunter
     * @param startNerve its nerve at the start, 0 to 1; 0.4 for an animal of middling courage
     * @throws NullPointerException if {@code rules} is null
     */
    public GazeStalk(Rules rules, double startNerve) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.nerve = Math.clamp(startNerve, 0.0, FULL_NERVE);
    }

    /** Returns the nerve now, 0 to 1, for the debug page. */
    public double nerve() {
        return this.nerve;
    }

    /** Ends the waiting at once: the hunter was hurt, or its pack attacks. */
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
        if (view.healthShare() <= this.rules.quitHealthShare()) {
            return Move.GIVE_UP;
        }
        if (this.struck) {
            return Move.STRIKE;
        }
        boolean watched = view.sight() == Sight.WATCHED;
        boolean approached = watched && view.closingBlocksPerTick() > MOVES_BLOCKS_PER_TICK;
        if (watched) {
            this.watchedTicks += elapsedTicks;
        }
        this.nerve = Math.clamp(
                this.nerve + this.change(view, approached) * elapsedTicks, 0.0, FULL_NERVE);
        if (this.seesItsChance(view)) {
            this.struck = true;
            return Move.STRIKE;
        }
        if (this.nerve >= FULL_NERVE || this.ticks >= this.rules.longestTicks()) {
            boolean isTooFar =
                    view.distanceBlocks() > this.rules.springBlocks() * RUSH_DISTANCES;
            this.struck = !isTooFar && view.canRush();
            return this.struck ? Move.STRIKE : Move.GIVE_UP;
        }
        if (approached && this.nerve <= 0) {
            return Move.GIVE_UP;
        }
        boolean isNear =
                view.distanceBlocks() < this.rules.springBlocks() + GROUND_MARGIN_BLOCKS;
        if (!watched) {
            boolean goesOff = view.closingBlocksPerTick() < -MOVES_BLOCKS_PER_TICK;
            return goesOff && !isNear ? Move.FOLLOW : Move.CREEP;
        }
        return approached && isNear ? Move.GIVE_GROUND : Move.FREEZE;
    }

    /** The change of the nerve per tick. Mates share a loss, so a pack is harder to stare down. */
    private double change(View view, boolean approached) {
        int hunters = 1 + Math.max(0, view.packMates());
        if (approached) {
            return -this.rules.approachLoss() / hunters;
        }
        if (view.closingBlocksPerTick() < -FLEES_BLOCKS_PER_TICK) {
            return this.rules.fleeGain();
        }
        return switch (view.sight()) {
            case BACK_TURNED -> this.rules.backGain();
            case UNSEEN -> this.rules.unseenGain();
            case WATCHED -> this.stareChange(hunters);
        };
    }

    private double stareChange(int hunters) {
        if (this.watchedTicks > this.rules.starePatienceTicks()) {
            return this.rules.unseenGain();
        }
        return this.nerve > this.rules.stareFloor() ? -this.rules.stareLoss() / hunters : 0;
    }

    /** Whether the player is in reach, or has his back turned within the spring distance. */
    private boolean seesItsChance(View view) {
        double soon = view.distanceBlocks() - LOOK_AHEAD_TICKS * view.closingBlocksPerTick();
        return soon <= this.rules.cornerBlocks()
                || view.sight() == Sight.BACK_TURNED
                        && view.distanceBlocks() <= this.rules.springBlocks();
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/GazeStalkTest.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.GazeStalk.Move;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.GazeStalk.Rules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.GazeStalk.Sight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.GazeStalk.View;
import org.junit.jupiter.api.Test;

class GazeStalkTest {
    private static final int STEP_TICKS = 5;
    private static final double START_NERVE = 0.4;
    private static final double WALK = 0.216;

    private final GazeStalk stalk = new GazeStalk(Rules.DEFAULTS, START_NERVE);

    private static View view(Sight sight, double distance, double closing) {
        return new View(sight, distance, closing, 1, true, 0);
    }

    @Test
    void aStareHoldsTheHunterAndALookAwayLetsItCreep() {
        assertEquals(Move.FREEZE, stalk.step(view(Sight.WATCHED, 16, 0), STEP_TICKS));
        assertEquals(Move.CREEP, stalk.step(view(Sight.UNSEEN, 16, 0), STEP_TICKS));
        assertEquals(Move.FREEZE, stalk.step(view(Sight.WATCHED, 15, 0), STEP_TICKS));
    }

    @Test
    void aTurnedBackInReachIsAStrikeAndStaysOne() {
        assertEquals(Move.CREEP, stalk.step(view(Sight.BACK_TURNED, 8.1, 0), STEP_TICKS));
        assertEquals(Move.STRIKE, stalk.step(view(Sight.BACK_TURNED, 7.9, 0), STEP_TICKS));
        assertEquals(Move.STRIKE, stalk.step(view(Sight.WATCHED, 9, 0), STEP_TICKS));
    }

    @Test
    void aStareDoesNotWorkForEver() {
        int ticks = ticksUntil(Move.STRIKE, view(Sight.WATCHED, 12, 0));
        // 600 watched ticks, then from the floor of 0.2 to full nerve at 0.001 per tick.
        assertEquals(1_400, ticks, 2 * STEP_TICKS);
    }

    @Test
    void aPlayerWhoWalksAtALoneHunterDrivesItOffFromAfar() {
        assertEquals(Move.GIVE_GROUND, stalk.step(view(Sight.WATCHED, 11, WALK), STEP_TICKS));
        assertEquals(40, STEP_TICKS + ticksUntil(Move.GIVE_UP, view(Sight.WATCHED, 11, WALK)),
                2 * STEP_TICKS);
    }

    @Test
    void aPackIsHarderToDriveOff() {
        View pack = new View(Sight.WATCHED, 20, WALK, 1, true, 3);
        assertEquals(160, ticksUntil(Move.GIVE_UP, pack), 2 * STEP_TICKS);
    }

    @Test
    void aPlayerWhoComesTooNearIsBitten() {
        // 5 blocks away and walking: in 5 ticks less than 4 blocks.
        assertEquals(Move.STRIKE, stalk.step(view(Sight.WATCHED, 5, WALK), STEP_TICKS));
    }

    @Test
    void aPlayerWhoRunsIsAttackedSooner() {
        int still = new GazeStalkTest().ticksUntil(Move.STRIKE, view(Sight.UNSEEN, 15, 0));
        int runs = ticksUntil(Move.STRIKE, view(Sight.UNSEEN, 15, -0.28));
        assertTrue(runs * 5 < still, runs + " against " + still);
    }

    @Test
    void itKeepsUpWithAPlayerWhoWalksHomeAndComesAfterTenSeconds() {
        assertEquals(Move.FOLLOW, stalk.step(view(Sight.BACK_TURNED, 15, -WALK), STEP_TICKS));
        assertEquals(Move.CREEP, stalk.step(view(Sight.BACK_TURNED, 11, -WALK), STEP_TICKS));
        assertEquals(200, ticksUntil(Move.STRIKE, view(Sight.BACK_TURNED, 11, -WALK)),
                3 * STEP_TICKS);
    }

    @Test
    void aBoldHunterTooFarAwayOrTiredSlipsAway() {
        ticksUntil(Move.GIVE_UP, view(Sight.UNSEEN, 17, 0));
        View tired = new View(Sight.UNSEEN, 12, 0, 1, false, 0);
        new GazeStalkTest().ticksUntil(Move.GIVE_UP, tired);
    }

    @Test
    void aHurtHunterGivesUpEvenInItsStrike() {
        stalk.provoke();
        assertEquals(Move.STRIKE, stalk.step(view(Sight.WATCHED, 9, 0), STEP_TICKS));
        View hurt = new View(Sight.UNSEEN, 9, 0, 0.4, true, 0);
        assertEquals(Move.GIVE_UP, stalk.step(hurt, STEP_TICKS));
    }

    private int ticksUntil(Move wanted, View view) {
        for (int ticks = STEP_TICKS; ticks <= 5_000; ticks += STEP_TICKS) {
            if (stalk.step(view, STEP_TICKS) == wanted) {
                return ticks;
            }
        }
        throw new AssertionError("never " + wanted);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/need/StalkPlayer.java
package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.GazeStalk.Move;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.GazeStalk.Sight;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.GazeStalk.View;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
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
import org.jetbrains.annotations.Nullable;

/**
 * The stalk of a hunter after a player ({@link GazeStalk}): it creeps, stands still while the
 * player looks at it, and gives way to the chase and the bite when it strikes. It runs only in a
 * hunt of a player. While it runs, {@link Dinosaur#isStalking()} is true, which stops the walk to
 * the attack target of the same activity.
 *
 * <p>Cost: one look at the player per {@value #STEP_TICKS} ticks and stalking hunter, which is at
 * most two lines through the blocks.
 */
public final class StalkPlayer extends ExtendedBehaviour<Dinosaur> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(4)
                    .hasMemory(MemoryModuleType.ATTACK_TARGET)
                    .usesMemory(MemoryModuleType.WALK_TARGET)
                    .usesMemory(MemoryModuleType.LOOK_TARGET)
                    .usesMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES);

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

    /** A new stalk of a player starts at the earliest so long after the last one ended. */
    private static final int AGAIN_TICKS = 1_200;

    private static final int GIVE_GROUND_BLOCKS = 8;
    private static final int GIVE_GROUND_BLOCKS_UP = 4;
    private static final double MIDDLING_NERVE = 0.4;

    private @Nullable GazeStalk stalk;
    private @Nullable Vec3 playerWas;
    private long readyAt;

    /** Makes the behaviour with no limit of time: {@link GazeStalk} has its own. */
    public StalkPlayer() {
        noTimeout();
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Dinosaur hunter) {
        return prey(hunter) != null && level.getGameTime() >= this.readyAt;
    }

    @Override
    protected boolean shouldKeepRunning(Dinosaur hunter) {
        return this.stalk != null && prey(hunter) != null;
    }

    @Override
    protected void start(Dinosaur hunter) {
        this.stalk = new GazeStalk(GazeStalk.Rules.DEFAULTS, MIDDLING_NERVE);
        this.playerWas = null;
        hunter.setStalking(true);
        BrainUtil.clearMemory(hunter, MemoryModuleType.WALK_TARGET);
    }

    @Override
    protected void tick(Dinosaur hunter) {
        Player player = prey(hunter);
        if (this.stalk == null || player == null || hunter.tickCount % STEP_TICKS != 0) {
            return;
        }
        if (hunter.hurtTime > 0) {
            this.stalk.provoke();
        }
        Move move = this.stalk.step(this.look(hunter, player), STEP_TICKS);
        this.playerWas = player.position();
        switch (move) {
            case CREEP -> walkTo(hunter, new WalkTarget(player, CREEP_PACE, 1));
            case FOLLOW -> walkTo(hunter, new WalkTarget(player, hunter.runModifier(), 1));
            case FREEZE -> BrainUtil.clearMemory(hunter, MemoryModuleType.WALK_TARGET);
            case GIVE_GROUND -> giveGround(hunter, player);
            case STRIKE -> this.stalk = null;
            case GIVE_UP -> {
                this.stalk = null;
                // The hunt ends with its target; the animal forgets its prey in its next AI step.
                BrainUtil.clearMemory(hunter, MemoryModuleType.ATTACK_TARGET);
            }
        }
        BrainUtil.setMemory(
                hunter, MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));
    }

    @Override
    protected void stop(Dinosaur hunter) {
        this.stalk = null;
        this.readyAt = hunter.level().getGameTime() + AGAIN_TICKS;
        hunter.setStalking(false);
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
        return new View(
                sight(hunter, player, toHunter, distance),
                distance,
                closing,
                hunter.getHealth() / hunter.getMaxHealth(),
                DinoNeedsUtils.getCurrentStamina(hunter)
                        >= DinoNeedsUtils.getMaxStamina(hunter) * RUSH_STAMINA,
                mates(hunter, player));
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

    /** How many others near the hunter stalk the same player. */
    private static int mates(Dinosaur hunter, Player player) {
        List<LivingEntity> near =
                BrainUtil.getMemory(hunter, MemoryModuleType.NEAREST_LIVING_ENTITIES);
        if (near == null) {
            return 0;
        }
        int mates = 0;
        for (LivingEntity other : near) {
            if (other instanceof Dinosaur mate && mate.isStalking()
                    && mate.huntTarget() == player) {
                mates++;
            }
        }
        return mates;
    }

    private static void giveGround(Dinosaur hunter, Player player) {
        if (BrainUtil.hasMemory(hunter, MemoryModuleType.WALK_TARGET)) {
            return;
        }
        Vec3 away =
                DefaultRandomPos.getPosAway(
                        hunter, GIVE_GROUND_BLOCKS, GIVE_GROUND_BLOCKS_UP, player.position());
        if (away != null) {
            walkTo(hunter, new WalkTarget(away, WALK_PACE, 1));
        }
    }

    private static void walkTo(Dinosaur hunter, WalkTarget walk) {
        BrainUtil.setMemory(hunter, MemoryModuleType.WALK_TARGET, walk);
    }
}
```

**Tests in the game.** A test player looks at a hungry raptor 15 blocks away for 100 ticks: it moves less than 0.5 blocks. He walks off for 100 ticks with his back to it: it stays 8 to 14 blocks behind him. Two raptors at 90° to each other, he looks at one: that one stands, the other comes nearer. A stone wall between them hides it from his look, and it creeps on.

---

## H2. It counts its chances before it stands

**What the player sees.** One raptor runs from a Triceratops, two hold their ground, six make a timid Triceratops go. A clever animal knows when it is beaten; a dull one stands too long before a T. rex. An animal that ran does not turn round at once and run again: once gone, it needs clearly better odds to come back.

**Why it beats the plan.** F2.21 has the right frame: ratio 2, moved by Composure from 1.5 to 2.5 (D722), looked at every 20 ticks (D523). But the threat that it compares adds health, armour and damage as if they were one thing (`DinoNeedsUtils.java:77`). CO2 in `36_designs_combat.md` gives the right measure: the root of health times damage, with vanilla's armour rule. That is the mod's "hits that I can take against hits that he can take", made fit to add up a pack. H2 takes that strength as it is and adds what CO2 leaves open: when to change one's mind, courage, and an animal that misjudges.

**Package:** F2.21. **Rows:** XC64, with XC33.

**Formula.** danger = strength of the foe's side ÷ strength of the own side. Felt danger = danger ^ (0.7 + 0.3 × judgement). It stands while the felt danger is at most the D722 limit, and turns to stand again only at 0.8 of it. It breaks off below 30 % health ∓ 10 % by courage, unless the foe is as badly hurt. D523 has 30 % for every animal, so the ∓ 10 % is question H2-a; until it is answered `breakOffSpread` is 0.

| Fight (CO2 strengths of healthy adults) | Danger | At limit 2 | Today's score |
|---|---|---|---|
| Raptor against Triceratops (12.0 against 38.9) | 3.2 | runs | 3.4 |
| Two raptors against Triceratops | 1.6 | stand | 1.7 |
| Triceratops against six raptors | 1.85 | stands; with Composure −100 % (limit 1.5) it runs | 1.75 |
| Triceratops against T. rex | 1.1 | stands | 1.1 |
| Raptor against a player with an iron sword (13.9) | 1.2 | stands | 0.6 with no armour, 0.9 in full iron |
| Raptor against a player in full diamond (28.3) | 2.4 | runs | 1.1 |

The last two rows are where it counts: today a raptor thinks that diamond armour is worth about as much as itself. Both sides read their health of now, so a bitten T. rex loses its nerve step by step.

**State.** One flag `standsNow` in the fight behaviour. Not saved, not synced.
**Keys.** None new: `genes.retreat_threat_ratio` and `genes.stress_tolerance.retreat_ratio_spread` exist in the plan (backlog 8194).
**Cost at 100 animals.** One division and one power per fighter and second.

**Where it is called**

- The D523 step of F2.21, every 20 ticks of a fight. The caller leaves out the cases that never retreat (Brachiosaurus, a guarding parent, no way out).
- The own side: the animal and each grown mate of its group in the list `NEAREST_LIVING_ENTITIES`, added up. That also closes the open "Multiply threat by group size" in `DinoNeedsUtils.java:96`.
- `CarnivoreDinosaur.isStrongEnoughFor` (85) keeps its own line for the start of a hunt (D1086), with the strength of CO2 in it.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/api/dinosaur/StandOrRun.java
package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;

/**
 * Whether an animal stands its ground in a fight or runs (F2.21, D523). It compares the strength of
 * the foe with its own side's, sees that through its own judgement, and holds it against the most
 * that its nerves bear. A badly hurt animal goes whatever the strengths are.
 *
 * <p>Pure: no Minecraft type. The server asks it once per 20 ticks of a fight.
 */
public final class StandOrRun {
    /** An animal that runs turns to stand again only at this share of its limit. */
    private static final double STAND_AGAIN_SHARE = 0.8;

    /** An animal with no judgement feels only this power of the danger. */
    private static final double DULLEST_EXPONENT = 0.7;

    /** Below this share of its health a middling animal breaks off (D523). */
    private static final double BREAK_OFF_HEALTH = 0.3;

    /** A side with no strength at all counts as this, so no ratio is endless. */
    private static final double LEAST_STRENGTH = 0.1;

    private StandOrRun() {
        throw new AssertionError("No StandOrRun instances");
    }

    /**
     * What an animal knows of a fight.
     *
     * @param ownStrength the strength of the animal and of the mates that fight with it, added up
     * @param foeStrength the strength of the foe and its side, added up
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
     * Returns the danger as the animal feels it. A dull animal takes each fight for more even than
     * it is: it stands before a giant for too long.
     *
     * @param danger the true danger
     * @param judgement how well the animal judges, 0 to 1 ({@link Temperament#judgement()})
     */
    public static double feltDanger(double danger, double judgement) {
        double known = Math.clamp(judgement, 0.0, 1.0);
        return Math.pow(danger, DULLEST_EXPONENT + (1 - DULLEST_EXPONENT) * known);
    }

    /**
     * Decides for an animal that may run. The caller leaves out those that never do: a
     * Brachiosaurus, a parent with young and an animal with no way out.
     *
     * @param fight what it knows
     * @param limit the most danger that it stands against, 1.5 to 2.5 by its Composure (D722)
     * @param nature its character
     * @param breakOffSpread how far courage moves the health at which it breaks off: 0 as D523 has
     *     it, 0.1 for 20 to 40 %
     * @param standsNow whether it stands now
     * @return whether it stands from now on
     * @throws NullPointerException if {@code fight} or {@code nature} is null
     */
    public static boolean stands(
            Fight fight,
            double limit,
            Temperament nature,
            double breakOffSpread,
            boolean standsNow) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(nature, "nature");
        double breakOff = BREAK_OFF_HEALTH - breakOffSpread * nature.courage();
        if (fight.ownHealth() < breakOff && fight.foeHealth() >= breakOff) {
            return false;
        }
        double felt = feltDanger(danger(fight), nature.judgement());
        return felt <= (standsNow ? limit : limit * STAND_AGAIN_SHARE);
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
    private static final double SPREAD = 0.1;
    private static final double TOLERANCE = 0.01;
    private static final double LIMIT = 2;

    // The strengths of the adults of the species files.
    private static final double RAPTOR = 12;
    private static final double REX = 42.7;
    private static final double TRICERATOPS = 38.9;

    private static final Temperament CLEVER = new Temperament(0, 0, 1);

    private static Fight healthy(double own, double foe) {
        return new Fight(own, foe, 1, 1);
    }

    @Test
    void oneRaptorRunsFromATriceratopsAndTwoStand() {
        assertFalse(StandOrRun.stands(healthy(RAPTOR, TRICERATOPS), LIMIT, CLEVER, SPREAD, true));
        assertTrue(StandOrRun.stands(healthy(2 * RAPTOR, TRICERATOPS), LIMIT, CLEVER, SPREAD, true));
    }

    @Test
    void sixRaptorsDriveOffOnlyATimidTriceratops() {
        Fight pack = healthy(TRICERATOPS, 6 * RAPTOR);
        assertEquals(1.85, StandOrRun.danger(pack), TOLERANCE);
        assertFalse(StandOrRun.stands(pack, 1.5, CLEVER, SPREAD, true));
        assertTrue(StandOrRun.stands(pack, LIMIT, CLEVER, SPREAD, true));
    }

    @Test
    void aDullAnimalStandsTooLong() {
        Fight fight = healthy(RAPTOR, 2.4 * RAPTOR);
        assertFalse(StandOrRun.stands(fight, LIMIT, CLEVER, SPREAD, true));
        assertTrue(StandOrRun.stands(fight, LIMIT, new Temperament(0, 0, 0), SPREAD, true));
    }

    @Test
    void anAnimalThatRanDoesNotTurnBackAtOnce() {
        Fight fight = healthy(10, 18);
        assertTrue(StandOrRun.stands(fight, LIMIT, CLEVER, SPREAD, true));
        assertFalse(StandOrRun.stands(fight, LIMIT, CLEVER, SPREAD, false));
        assertTrue(StandOrRun.stands(healthy(10, 15), LIMIT, CLEVER, SPREAD, false));
    }

    @Test
    void aBoldAnimalFightsOnForLonger() {
        Fight hurt = new Fight(REX, TRICERATOPS, 0.25, 1);
        assertFalse(StandOrRun.stands(hurt, LIMIT, CLEVER, SPREAD, true));
        assertTrue(StandOrRun.stands(hurt, LIMIT, new Temperament(1, 0, 1), SPREAD, true));
    }

    @Test
    void twoHurtFightersGoOn() {
        Fight both = new Fight(REX, TRICERATOPS, 0.2, 0.2);
        assertTrue(StandOrRun.stands(both, LIMIT, CLEVER, SPREAD, true));
    }

    @Test
    void aFoeWithNoStrengthIsNoDanger() {
        assertTrue(StandOrRun.stands(healthy(0, 0), LIMIT, CLEVER, SPREAD, true));
    }
}
```

**Tests in the game.** One raptor that a Triceratops charges runs; three do not. A T. rex below 30 % health leaves a healthy Triceratops.

---

## H3. Each animal has a character that it inherits

**What the player sees.** Your boldest raptor strikes first, your patient one waits. Breed the bold ones and the young are bold. Edit Aggression up in the Sequencer and the animal is braver and has less patience; edit Composure up and it is brave and calm. The keeper learns to know his animals: the scan card can say "bold, hasty".

**Why it beats the plan.** The mod rolls seven numbers at each spawn, which cannot be bred or edited. Nublar has the genes, and the plan gives each one its own effect in one place (D722, D724, D709). What it lacks is one picture of the animal that every behaviour reads. `Temperament` is that picture: three traits, worked out from genes that exist. The young inherits them with the genes, and nothing new is saved.

**The conflict.** The lead has decided that two unedited clones are nearly alike and that intelligence has no roll (D725, D726). The genes part keeps that. The small birth draw (`Quirk`) does not follow from it, so it ships off (`editing.quirk_spread` 0) until the lead says yes.

**Package:** F2.3 (`BehaviourGenes`, planned), F1.5 (the draw). **Rows:** XC33, XC42, XC48.

**Traits.** u = gene percent ÷ 100, without the clone variation (D725).

| Trait | From | An unedited animal | Used for |
|---|---|---|---|
| Courage −1 to 1 | 0.6 × aggression + 0.4 × Composure | 0 | H1 start nerve; H2 health at which it breaks off |
| Patience −1 to 1 | 0.6 × Composure − 0.4 × aggression | 0 | H1 stare patience; H4 irritability; place in the 20 to 60 ticks between strikes (F2.21) |
| Judgement 0 to 1 | intelligence rating ÷ 10 (D726) | Triceratops 0.15 (rating 1 to 2) | H2 felt danger |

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

**Tests in the game.** A raptor with Aggression +100 % has courage 0.6 and strikes at a watched player sooner than an unedited one. A save and a load keep the quirk.

---

## H4. Four stages of anger that you can read

**What the player sees.** You come near a Triceratops that grazes. It lifts its head, looks at you and shakes it (**uneasy**). You stay, it does it again. You step closer, into its space: it turns to you and roars (**warning**). You go: it calms down over the next minute and grazes. You stay: it lowers its horns and comes (**attack**). A Brachiosaurus bears more. One punch does not turn a gentle giant into a killer. In punching range you stand in its space, so it already warns: the third light blow brings the attack (a Triceratops: the second). Light arrows from farther away must be seven (four), and you see each stage on the way. A real wound turns it at once.

**Why it beats the plan.** F2.21 has two states, calm and roar, and the first scratch starts the attack with no sign before it ("After damage, the display is skipped"). H4 adds the step before the roar and lets light blows add up. All decided distances stay: the warning comes at the reaction distance at once (D702), and the attack follows when the clip ends.

**Package:** F2.21. **Rows:** XC70, XC140 to XC142, XC152.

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

**What the player sees.** After a long fight with a T. rex your Triceratops comes home with one horn: the tip is gone, or only a stump is left. It hits less hard now, and it may lose a rank contest that it would have won. Two days later the tip is back, or the stump is longer; in four days it is whole. From afar you know the old fighter in the herd by its broken horn.

**Why it beats the plan.** F2.16 has a head wound that lasts two minutes and that you see as a decal. Nothing in the plan changes the outline of an animal, and nothing lasts longer than an afternoon.

**No new art.** The horns are chains of bones: `hornLeftBottom1..4`, `hornLeftMiddle1..4`, `hornLeftTop1..4`, and the same on the right. A texture paints one of the four sets. Hidden `Top` bones give a chipped horn, hidden `Middle` bones with their children a stump. The renderer already hides the crest of the Brachiosaurus this way. The end face that comes free is painted: every pixel of it is solid in the brown, grey and black horn files of all four sets (male, female and Sorna skins; there is one model). The yellow tips lie over the middle and the top only, so they go with them.

**Package:** F2.16 (wear), F2.21 (weaker ram), F2.6 (which hits). **Rows:** XC46, XC66 to XC68, XC130 to XC132.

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

**What the player sees.** Two bulls face each other and roar. They walk together until the horns meet and shake their heads against each other for three seconds. Then one gives way, walks backward with the other after it, turns and leaves. No one is hurt, and the winner leads the herd.

**Why it beats the plan.** F2.18 settles a rank contest by two animals that look at each other from up to 8 blocks and roar. It is the same for each species. The Triceratops has the clips for more: `attack1` (1 s, loops) moves only the neck and the head, so two animals that stand horn to horn seem to shove (to check by eye), and the reverse walk is built (D753).

**Package:** F2.18. **Rows:** XC37, XC40, XC43, XC57 to XC60.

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

**What the player sees.** Horsetail stands in a green belt along rivers and ponds, never on a dry hill. Whoever looks for it for the plant eaters looks for water. In the woods with the trees of the four new wood sets, some trunks lie on the ground beside their stump, with mushrooms on them.

**Why it beats the plan.** R01 says "worldgen in listed biomes" and gives no rule for the place. Vanilla 26.2 has everything for it. Sugar cane grows near water by the same test (`VegetationFeatures.nearWaterPredicate`, line 662), and `minecraft:fallen_tree` lays trunks (`Feature.java:63`). So this is data and no code. The mod places its horsetail by data too, but its trunks are saved structures with their own placing code.

**Package:** R01. **Rows:** XC206, XC208, XC235 to XC237.

**Files.** The names of the blocks are guesses until R01 names them. The data generator of the mod should write the files, and the biomes come from tags. The horsetail block itself decides where it can stand (`canSurvive`); `would_survive` asks it.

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
    { "type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING" },
    { "type": "minecraft:biome" },
    { "type": "minecraft:count", "count": 48 },
    {
      "type": "minecraft:random_offset",
      "xz_spread": { "type": "minecraft:trapezoid", "min": -6, "max": 6, "plateau": 0 },
      "y_spread": 0
    },
    {
      "type": "minecraft:block_predicate_filter",
      "predicate": {
        "type": "minecraft:all_of",
        "predicates": [
          { "type": "minecraft:matching_block_tag", "tag": "minecraft:air" },
          {
            "type": "minecraft:would_survive",
            "state": { "Name": "projectnublar:horsetail" }
          },
          {
            "type": "minecraft:any_of",
            "predicates": [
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

Sugar cane looks 1 block for water; here it is 2, so the belt is two blocks wide and the player can walk between it and the water. If the horsetail is a two-block plant, `simple_block` sets both halves of a vanilla double plant.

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

**State, keys, cost.** None in the running game. In generation, 48 tries in one chunk of 4, each at most 7 block reads. A switch as for the fossils (`projectnublar:config_switch`, as in `amber_ore_placed.json`) can turn it off.

**Where it is called.** Fabric adds the placed feature with `BiomeModifications` as it adds the fossils (`ProjectNublarFabric.java:161`), step `VEGETAL_DECORATION`; NeoForge with one biome modifier file. One place per loader, so nothing generates twice.

**Tests.** GameTest: a pool of 3 × 3 water in a field of grass, 200 tries of the placed feature: horsetail stands, and none is more than 2 blocks from the water. In a field with no water none stands. A flat floor: `fallen_<wood>` lays a trunk of 3 to 7 blocks and a stump. The JSON was checked by reading against the codecs of 26.2 and was not loaded.

---

## Decisions for the lead

| # | Question | Recommendation |
|---|---|---|
| H1-a | Does a raptor that stalks a player stand still while he looks at it? | Answered 2026-12-28: it stands still, or it slips into cover. Cover near, distance, character and some chance decide together. The code here has the stand only; F2.19 needs the score and the way to cover |
| H1-b | Can a player drive off a lone raptor by walking at it? | Answered 2026-12-28: it leaves for good, backs off and returns, or attacks. Courage and hunger, your weapon and armour, distance and some chance decide together. The code here has the leaving only |
| H1-c | Must a raptor that stalked you roar before it strikes, as every animal does before its first hit on a player? | Answered 2026-12-28: no roar after a stalk |
| H2-a | Does courage move the health at which a fighter breaks off, from 30 % for all to 20 to 40 %? | Answered 2026-12-28: yes, 20 to 40 % by courage, and about 10 points lower with its own young near |
| H3-a | Is an animal born with a small character of its own beside its genes (±0.15, inherited)? D725 and D726 say no for genes and intelligence | Yes at ±0.15, shown on the scan card. It ships at 0 until you decide |
| H4-a | Does a light blow (below 5 % of the health) make a large plant eater angry step by step and not attack at once? Today's rule is "after damage, no display" | Yes. A heavy blow is still answered at once |
| H5-a | Do broken horns grow back? Those of the real animal do not | Yes, in two steps of two days each. The key 0 makes a break last for ever |
| H5-b | Does a horn that breaks off drop the horn item? Then a player can harvest horns from a living herd | No in the Beta. The carcass gives it, as decided. The key is there |
| H6-a | May the loser of a horn contest walk backward? D753 lists other cases only | Yes, at most 60 ticks |

## Changes that the plan would need (proposals only; no plan file was changed)

- F2.19: a line for the stalk of a player (H1) beside D521, and the keys `hunt.gaze.*`. It needs the hunt cooldown first.
- F2.21: the strength of CO2 and `StandOrRun` in the D523 step; the stages of H4 in "Threat display"; "after damage, the display is skipped" only for a blow of 5 % or more; draw among attacks that reach the target.
- F2.3: `BehaviourGenes` also gives a `Temperament`. F1.5: `quirk` in the clone variation, if H3-a is yes.
- F2.16: horn wear (H5). Art list: no new row; the row "Triceratops horn: fresh drop" stays Missing.
- F2.18: the horn contest for the Triceratops (H6), each species' own roar in a rank contest, and the whole length of the clip.
- R01: the two place rules of H7; doors and trapdoors with wooden sounds; logs in `minecraft:logs_that_burn`, so that they give charcoal.
