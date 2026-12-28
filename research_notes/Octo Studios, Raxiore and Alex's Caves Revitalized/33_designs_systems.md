# 33 · Designs from Relics: lab, darts, tracking

Four designs: C1, C2, C4 and C5. The rows are in `23_ledger_relics.md`.

**C2 is the design for a package (F4.5).** C1, C4 and C5 are ideas: no package has them, and each lists its open faults at its start. Of the three, C5 is the cheapest. C1 is the research mini-game: it fits only as an optional extra.

The numbers C3, C6 and C7 are not used. Their ideas are stronger in other files: the side from which a step comes is in B4 (`32_designs_client.md`), the blood trail in CO1 (`36_designs_combat.md`), the raptor that stops under your look in H1 (`38_designs_herbivores.md`).

**How to read the code**

- J = `common/src/main/java/net/dumbcode/projectnublar`. BL = `docs/plan/engineering-backlog.md`.
- Each `java` block is one whole file. All of them were compiled and tested in a scratch copy of the mod. Nothing ran in a game.
- `text` blocks show a change to a class that Nublar has. They were not compiled.
- Every number is a start value for a playtest. Its source is named. "Guess" means that no plan gives a value.
- No design needs a new clip, a new library or a shader. Cost figures are estimates from the work per tick, not measurements.

---

## C1: Check the strand (optional repair at Synthesis)

**An idea:** no package has it.

**Open faults (Codex, confirmed):**

- **Nothing sends the board to the client.** There is a packet for the move, but none for the run, its progress and the risk. A player who opens the screen again, or a second player, sees no board. The synthesis run needs one clientbound payload, on open and on change.
- **A late move can hit the next run.** The move names the menu, the gap and the fragment. After Cancel and Begin in the same menu, a move of the old board counts as a miss on the new one. Send the seed of the run too, and drop a move with another seed.
- **Two owners.** The call sites below let the block entity change the strand and `SynthesisTask` save and score it. Only `SynthesisTask` may hold it; `placeFragment` passes the move on.
- **An old save can crash at the end of a run.** `SynthesisTask.finish` can still have no genome when it comes to `withStrandCheck`. Test for null first. Clear the strand at the end of a run too, not only at Cancel.
- **A broken save can give a full score.** With one gap, `filled = 2` counts as one first try. The codec must drop the bits above the gap count.
- **The switch must be off until the lead approves the idea.** The synthesis workflow of today is decided (D931).
- **The tooltip needs the server's numbers.** `DinoData.eggValues` also runs on the client, so the switch and `max_cut` must reach it.
- **Weak tests.** `theRightFragmentPairsAWithTAndCWithG` checks nothing when no fragment fits; it must first find exactly one. `theSameSeedGivesTheSameBoard` compares the fragments and not the gaps. The game test must name its genome: 40 % donor DNA gives 16 % only with no edit, and with donors that count in full. A menu id of another player can equal your own, so test a player with no Sequencer open.

**The mini-game question.** Relics has six puzzles that gate its abilities. The Sequencer must not get one:

- Sequencing is decided: automatic, 20 s on a Hard Drive and 10 s on an SSD (D544), 1:1 with the video. A puzzle there saves seconds and is a chore at the tenth tube.
- Five of the six puzzles have no link to DNA. The rope puzzle looks like DNA, but one board takes minutes.
- What does fit is the film's own idea: donor DNA fills the gaps in the strand. That step is Synthesis, where the player already waits 2 to 10 minutes.

**What the player sees**

- Begin a run with donor DNA in the genome. The Synthesis tab shows a button "Check strand".
- It opens a strand with 1 to 5 gaps, one for each started 10 % of donor DNA. Each gap shows four letters.
- Below it lie the fragments, two more than gaps. The player drags the one that pairs: A with T, C with G. Each base has a letter, a colour and a shape.
- A wrong fragment springs back. It costs nothing, but that gap no longer counts as a first try.
- Each gap that is right at the first try lowers the egg's failure chance. The tab shows "Risk 16% → 12%".
- A pure animal has no gaps and no button. A player who skips the check has exactly today's odds.

**Is it worth the player's time?** Modestly, and only for risky eggs. One egg takes about 50 minutes of machine time.

| Genome | Failure today | After a perfect check | Machine time saved on average | Play time (guess) |
|---|---|---|---|---|
| 20 % donor | 4 % | 3 % | 0.5 min | 10 s |
| 40 % donor | 16 % | 12 % | 2 min | 25 s |
| 50 % donor, 5 edits | 35 % | 26 % | 4.4 min | 35 s |

**Why it beats the plan:** the plan has nothing to do at the Sequencer during a run. **Package:** a small new package after F1.6. **Rows:** LA97, LA98, LA100, LA103 to LA106, LA108, LA118, LC22, LC23.

**State**

| Value | Where | Synced |
|---|---|---|
| `StrandRun` (layout, seed, gaps, filled, missed) | `SynthesisTask`, saved while a run is on | To the player with the screen open, on open and on change |
| `strand_check`, 0 to 1 | A new optional key in `DinoData.EditFields`, default 0 | With the genome |

**Steps**

1. `SynthesisTask.begin` makes `StrandRun.begin(level.getRandom().nextLong(), genome.donorSharePercent())`.
2. The client sends menu id, gap and fragment. The server makes the move on its own board.
3. `SynthesisTask.finish` writes the score into the genome of the syringe.
4. `DinoData.eggValues` lowers the failure chance. The Incubator's roll and the egg tooltip both read it there, so they always agree.

**Formula:** failure = genome risk × (1 − max cut × first tries ÷ gaps). Odd behaviour and trade-offs do not change.

**Config** (server file): `editing.strand_check.enabled` true, `editing.strand_check.max_cut` 0.25 (guess). **Cost at 100 animals:** none. It runs on a click.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/sequencer/strand/StrandBoard.java
package net.dumbcode.projectnublar.sequencer.strand;

import java.util.Random;

/**
 * One board of the strand check: the gaps that donor DNA left in the strand, and the loose
 * fragments that the player puts into them. Each gap shows four bases of the lower strand. The one
 * fragment that fits it holds the partner of each base: A with T, C with G.
 *
 * <p>The board follows from its seed and its gap count alone. The server and the client each make
 * their own, so no board goes over the network. {@link Random} is used and not the game's random
 * source, because Java defines its numbers and both sides must get the same ones.
 *
 * <p>A group of four bases is one int of 8 bits, two bits for each base, the first base lowest. The
 * bases are 0 = A, 1 = C, 2 = G, 3 = T, so the partner of a base is 3 minus the base. Immutable.
 */
public final class StrandBoard {
    /** The bases of one gap and of one fragment. */
    public static final int BASES = 4;

    /** The most gaps of a board. */
    public static final int MAX_GAPS = 5;

    /** The fragments that fit no gap. */
    public static final int DECOYS = 2;

    private static final int BITS_PER_BASE = 2;
    private static final int BASE_MASK = 3;
    private static final int GROUP_COUNT = 1 << BASES * BITS_PER_BASE;
    private static final int GROUP_MASK = GROUP_COUNT - 1;

    private final int[] gaps;
    private final int[] fragments;

    private StrandBoard(int[] gaps, int[] fragments) {
        this.gaps = gaps;
        this.fragments = fragments;
    }

    /**
     * Makes the board of a seed. No two fragments are equal, so each gap has exactly one answer. A
     * decoy differs from a right fragment in one base.
     *
     * @param seed the seed of the run
     * @param gapCount the number of gaps, 1 to {@link #MAX_GAPS}
     * @throws IllegalArgumentException if {@code gapCount} is outside its range
     */
    public static StrandBoard of(long seed, int gapCount) {
        if (gapCount < 1 || gapCount > MAX_GAPS) {
            throw new IllegalArgumentException("gap count " + gapCount + " is not 1 to 5");
        }
        Random random = new Random(seed);
        int[] fragments = new int[gapCount + DECOYS];
        for (int i = 0; i < gapCount; i++) {
            fragments[i] = newGroup(random, fragments, i);
        }
        int[] gaps = new int[gapCount];
        for (int i = 0; i < gapCount; i++) {
            gaps[i] = partner(fragments[i]);
        }
        for (int i = gapCount; i < fragments.length; i++) {
            fragments[i] = newDecoy(random, fragments, i, gapCount);
        }
        shuffle(fragments, random);
        return new StrandBoard(gaps, fragments);
    }

    private static int newGroup(Random random, int[] taken, int count) {
        int group = random.nextInt(GROUP_COUNT);
        while (contains(taken, count, group)) {
            group = random.nextInt(GROUP_COUNT);
        }
        return group;
    }

    private static int newDecoy(Random random, int[] taken, int count, int gapCount) {
        int decoy = taken[0];
        while (contains(taken, count, decoy)) {
            int change = 1 + random.nextInt(BASE_MASK);
            int place = random.nextInt(BASES) * BITS_PER_BASE;
            decoy = taken[random.nextInt(gapCount)] ^ change << place;
        }
        return decoy;
    }

    private static boolean contains(int[] groups, int count, int group) {
        for (int i = 0; i < count; i++) {
            if (groups[i] == group) {
                return true;
            }
        }
        return false;
    }

    private static void shuffle(int[] groups, Random random) {
        for (int i = groups.length - 1; i > 0; i--) {
            int other = random.nextInt(i + 1);
            int held = groups[i];
            groups[i] = groups[other];
            groups[other] = held;
        }
    }

    /**
     * Returns the group that pairs with a group, base by base.
     *
     * @param group four bases
     */
    public static int partner(int group) {
        return ~group & GROUP_MASK;
    }

    /**
     * Returns one base of a group: 0 = A, 1 = C, 2 = G, 3 = T.
     *
     * @param group four bases
     * @param index the place of the base, 0 to 3
     */
    public static int baseAt(int group, int index) {
        return group >> index * BITS_PER_BASE & BASE_MASK;
    }

    /** Returns the number of gaps. */
    public int gapCount() {
        return gaps.length;
    }

    /** Returns the number of fragments, the decoys included. */
    public int fragmentCount() {
        return fragments.length;
    }

    /**
     * Returns the four bases that the strand shows at a gap.
     *
     * @param gap the index of the gap
     */
    public int gapBases(int gap) {
        return gaps[gap];
    }

    /**
     * Returns the four bases of a fragment.
     *
     * @param fragment the index of the fragment
     */
    public int fragmentBases(int fragment) {
        return fragments[fragment];
    }

    /**
     * Returns true when the fragment pairs with every base of the gap. A gap or a fragment that the
     * board does not have fits nothing, so an index from a packet needs no check of its own.
     *
     * @param gap the index of the gap
     * @param fragment the index of the fragment
     */
    public boolean fits(int gap, int fragment) {
        return gap >= 0
                && gap < gaps.length
                && fragment >= 0
                && fragment < fragments.length
                && partner(gaps[gap]) == fragments[fragment];
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/sequencer/strand/StrandProgress.java
package net.dumbcode.projectnublar.sequencer.strand;

/**
 * What the player has done on a {@link StrandBoard}. One bit per gap, the first gap lowest.
 *
 * @param filled the gaps that hold their fragment
 * @param missed the gaps that a wrong fragment was tried in
 */
public record StrandProgress(int filled, int missed) {
    /** Nothing tried. */
    public static final StrandProgress NONE = new StrandProgress(0, 0);

    /**
     * Returns the progress after the player puts a fragment into a gap. A wrong fragment springs
     * back and marks the gap as missed. A gap that is filled or not on the board changes nothing:
     * the same object comes back.
     *
     * @param board the board
     * @param gap the index of the gap, from a packet and not checked
     * @param fragment the index of the fragment, from a packet and not checked
     */
    public StrandProgress place(StrandBoard board, int gap, int fragment) {
        boolean unknown =
                gap < 0
                        || gap >= board.gapCount()
                        || fragment < 0
                        || fragment >= board.fragmentCount();
        if (unknown || isFilled(gap)) {
            return this;
        }
        int bit = 1 << gap;
        if (board.fits(gap, fragment)) {
            return new StrandProgress(filled | bit, missed);
        }
        return (missed & bit) != 0 ? this : new StrandProgress(filled, missed | bit);
    }

    /**
     * Returns true when the gap holds its fragment.
     *
     * @param gap the index of the gap, 0 to 4
     */
    public boolean isFilled(int gap) {
        return (filled >> gap & 1) != 0;
    }

    /** Returns how many gaps the player filled with no wrong try before. */
    public int firstTries() {
        return Integer.bitCount(filled & ~missed);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/sequencer/strand/StrandCheckRule.java
package net.dumbcode.projectnublar.sequencer.strand;

/** How many gaps a genome has, and what a good strand check gives. */
public final class StrandCheckRule {
    /** The donor share in percent that makes one gap. */
    public static final double SHARE_PER_GAP = 10.0;

    /** The default of {@code editing.strand_check.max_cut}. */
    public static final double DEFAULT_MAX_CUT = 0.25;

    private StrandCheckRule() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the gaps of a genome: one for each started 10 % of donor DNA, at most five. A pure
     * animal has none, so its synthesis has no strand check.
     *
     * @param donorSharePercent the share of all donors together, in percent
     */
    public static int gaps(double donorSharePercent) {
        if (!(donorSharePercent > 0.0)) {
            return 0;
        }
        double gaps = Math.ceil(donorSharePercent / SHARE_PER_GAP);
        return (int) Math.min(gaps, StrandBoard.MAX_GAPS);
    }

    /**
     * Returns how good a check was, from 0 to 1: the gaps filled at the first try ÷ all gaps. A gap
     * that is still open counts as not filled, so a half-done check gives its part.
     *
     * @param firstTries the gaps filled at the first try
     * @param gapCount all gaps of the board; 0 gives 0
     */
    public static double score(int firstTries, int gapCount) {
        return gapCount < 1 ? 0.0 : Math.clamp((double) firstTries / gapCount, 0.0, 1.0);
    }

    /**
     * Returns the incubation failure chance after the check. The check never adds risk.
     *
     * @param failureChance the chance from the genome risk, 0 to 1
     * @param score the score of the check, 0 to 1
     * @param maxCut the part of the chance that a full score takes away, 0 to 1
     */
    public static double failureChance(double failureChance, double score, double maxCut) {
        double cut = Math.clamp(score, 0.0, 1.0) * Math.clamp(maxCut, 0.0, 1.0);
        return failureChance * (1.0 - cut);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/sequencer/strand/StrandRun.java
package net.dumbcode.projectnublar.sequencer.strand;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The strand check of one synthesis run, as the Sequencer saves and syncs it: what makes the board,
 * and what the player has done. A check of an older layout, or with a gap count that no board has,
 * reads as {@link #NONE}: the player loses an unfinished check, never the run.
 *
 * @param layout the layout version of the board maker that the check was started with
 * @param seed the seed of the board
 * @param gaps the gaps of the board; 0 for no check
 * @param progress what the player has done
 */
public record StrandRun(int layout, long seed, int gaps, StrandProgress progress) {
    /** The layout version of {@link StrandBoard#of}. Raise it when a seed gives another board. */
    public static final int LAYOUT = 1;

    /** No check: a pure genome, or the switch is off. */
    public static final StrandRun NONE = new StrandRun(LAYOUT, 0L, 0, StrandProgress.NONE);

    /** The save form. */
    public static final Codec<StrandRun> CODEC =
            RecordCodecBuilder.<StrandRun>create(instance ->
                            instance.group(
                                            Codec.INT
                                                    .optionalFieldOf("layout", 0)
                                                    .forGetter(StrandRun::layout),
                                            Codec.LONG
                                                    .optionalFieldOf("seed", 0L)
                                                    .forGetter(StrandRun::seed),
                                            Codec.INT
                                                    .optionalFieldOf("gaps", 0)
                                                    .forGetter(StrandRun::gaps),
                                            Codec.INT
                                                    .optionalFieldOf("filled", 0)
                                                    .forGetter(StrandRun::filled),
                                            Codec.INT
                                                    .optionalFieldOf("missed", 0)
                                                    .forGetter(StrandRun::missed))
                                    .apply(instance, StrandRun::of))
                    .xmap(StrandRun::orNone, run -> run);

    /** The network form, for the player who has the Sequencer open. */
    public static final StreamCodec<ByteBuf, StrandRun> STREAM_CODEC =
            StreamCodec.composite(
                            ByteBufCodecs.VAR_INT,
                            StrandRun::layout,
                            ByteBufCodecs.VAR_LONG,
                            StrandRun::seed,
                            ByteBufCodecs.VAR_INT,
                            StrandRun::gaps,
                            ByteBufCodecs.VAR_INT,
                            StrandRun::filled,
                            ByteBufCodecs.VAR_INT,
                            StrandRun::missed,
                            StrandRun::of)
                    .map(StrandRun::orNone, run -> run);

    /**
     * Returns the check of a new run.
     *
     * @param seed any seed, one for each run
     * @param donorSharePercent the share of all donors of the genome, in percent
     */
    public static StrandRun begin(long seed, double donorSharePercent) {
        int gaps = StrandCheckRule.gaps(donorSharePercent);
        return gaps == 0 ? NONE : new StrandRun(LAYOUT, seed, gaps, StrandProgress.NONE);
    }

    private static StrandRun of(int layout, long seed, int gaps, int filled, int missed) {
        return new StrandRun(layout, seed, gaps, new StrandProgress(filled, missed));
    }

    private int filled() {
        return progress.filled();
    }

    private int missed() {
        return progress.missed();
    }

    private StrandRun orNone() {
        boolean known = layout == LAYOUT && gaps >= 1 && gaps <= StrandBoard.MAX_GAPS;
        return known ? this : NONE;
    }

    /** Returns true when the run has a board. */
    public boolean hasBoard() {
        return gaps > 0;
    }

    /**
     * Makes the board. The screen keeps it while it shows this run.
     *
     * @throws IllegalArgumentException if there is no board ({@link #hasBoard})
     */
    public StrandBoard board() {
        return StrandBoard.of(seed, gaps);
    }

    /**
     * Returns the check after a move of the player; the same object when the move changes nothing.
     *
     * @param gap the index of the gap, from a packet and not checked
     * @param fragment the index of the fragment, from a packet and not checked
     */
    public StrandRun place(int gap, int fragment) {
        if (!hasBoard()) {
            return this;
        }
        StrandProgress next = progress.place(board(), gap, fragment);
        return next == progress ? this : new StrandRun(layout, seed, gaps, next);
    }

    /** Returns how good the check is now, 0 to 1. The finished genome keeps this number. */
    public double score() {
        return StrandCheckRule.score(progress.firstTries(), gaps);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/sequencer/strand/StrandHost.java
package net.dumbcode.projectnublar.sequencer.strand;

/** A machine whose synthesis run has a strand check: the Sequencer. */
public interface StrandHost {
    /**
     * Puts a fragment into a gap of the check that runs now. Does nothing with no run, with no
     * board and for a gap or a fragment that the board does not have. Server thread only.
     *
     * @param gap the index of the gap, from a packet and not checked
     * @param fragment the index of the fragment, from a packet and not checked
     */
    void placeFragment(int gap, int fragment);
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/network/c2s/StrandMovePayload.java
package net.dumbcode.projectnublar.network.c2s;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.sequencer.strand.StrandHost;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Client-to-server: the player puts a fragment into a gap of the strand check. The packet says only
 * what the player moved; the server knows the board and decides whether it fits. Field order on the
 * wire: the menu id, the gap and the fragment, each a var-int.
 *
 * @param containerId the id of the menu that the player has open
 * @param gap the index of the gap; the server ignores one that the board does not have
 * @param fragment the index of the fragment; the server ignores one that the board does not have
 */
public record StrandMovePayload(int containerId, int gap, int fragment)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "strand_move";

    /** The payload id, {@code projectnublar:strand_move}. */
    public static final Type<StrandMovePayload> TYPE = new Type<>(Constants.modLoc(ID));

    /** The menu id, the gap, then the fragment. */
    public static final StreamCodec<RegistryFriendlyByteBuf, StrandMovePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    StrandMovePayload::containerId,
                    ByteBufCodecs.VAR_INT,
                    StrandMovePayload::gap,
                    ByteBufCodecs.VAR_INT,
                    StrandMovePayload::fragment,
                    StrandMovePayload::new);

    @Override
    public Type<StrandMovePayload> type() {
        return TYPE;
    }

    /**
     * Makes the move on the server thread (the loader adapter enqueues it), when the sender has the
     * Sequencer menu with this id open.
     *
     * @param sender the player who sent the payload
     */
    public void handle(ServerPlayer sender) {
        SequencerBlockEntity sequencer =
                SequencerPayloadChecks.openSequencer(
                        sender, ID, containerId, menu -> menu.containerId == containerId);
        BlockEntity machine = sequencer;
        if (machine instanceof StrandHost host) {
            host.placeFragment(gap, fragment);
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/sequencer/strand/StrandBoardTest.java
package net.dumbcode.projectnublar.sequencer.strand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** The board of the strand check: one answer per gap, and the same board on both sides. */
class StrandBoardTest {
    private static final int SEEDS = 2_000;

    @Test
    void eachGapHasExactlyOneFragmentThatFits() {
        for (int seed = 0; seed < SEEDS; seed++) {
            StrandBoard board = StrandBoard.of(seed, 1 + seed % StrandBoard.MAX_GAPS);
            for (int gap = 0; gap < board.gapCount(); gap++) {
                assertEquals(1, fitting(board, gap), "seed " + seed + ", gap " + gap);
            }
        }
    }

    @Test
    void theRightFragmentPairsAWithTAndCWithG() {
        StrandBoard board = StrandBoard.of(7L, 3);
        for (int fragment = 0; fragment < board.fragmentCount(); fragment++) {
            if (!board.fits(0, fragment)) {
                continue;
            }
            for (int i = 0; i < StrandBoard.BASES; i++) {
                int shown = StrandBoard.baseAt(board.gapBases(0), i);
                assertEquals(3 - shown, StrandBoard.baseAt(board.fragmentBases(fragment), i));
            }
        }
    }

    @Test
    void aBoardHasTwoMoreFragmentsThanGaps() {
        StrandBoard board = StrandBoard.of(1L, 4);
        assertEquals(4, board.gapCount());
        assertEquals(6, board.fragmentCount());
    }

    @Test
    void theSameSeedGivesTheSameBoard() {
        StrandBoard server = StrandBoard.of(-99L, 5);
        StrandBoard client = StrandBoard.of(-99L, 5);
        for (int i = 0; i < server.fragmentCount(); i++) {
            assertEquals(server.fragmentBases(i), client.fragmentBases(i));
        }
    }

    @Test
    void anIndexOutsideTheBoardFitsNothing() {
        StrandBoard board = StrandBoard.of(3L, 2);
        assertFalse(board.fits(-1, 0));
        assertFalse(board.fits(2, 0));
        assertFalse(board.fits(0, -1));
        assertFalse(board.fits(0, Integer.MAX_VALUE));
    }

    @Test
    void aGapCountOutsideOneToFiveThrows() {
        assertThrows(IllegalArgumentException.class, () -> StrandBoard.of(0L, 0));
        assertThrows(IllegalArgumentException.class, () -> StrandBoard.of(0L, 6));
    }

    private static int fitting(StrandBoard board, int gap) {
        int count = 0;
        for (int fragment = 0; fragment < board.fragmentCount(); fragment++) {
            if (board.fits(gap, fragment)) {
                count++;
            }
        }
        return count;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/sequencer/strand/StrandProgressTest.java
package net.dumbcode.projectnublar.sequencer.strand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What a move on the strand check changes. */
class StrandProgressTest {
    private static final StrandBoard BOARD = StrandBoard.of(42L, 3);

    @Test
    void theRightFragmentFillsItsGapAndCountsAsAFirstTry() {
        StrandProgress after = StrandProgress.NONE.place(BOARD, 1, fragmentFor(1, true));
        assertTrue(after.isFilled(1));
        assertFalse(after.isFilled(0));
        assertEquals(1, after.firstTries());
    }

    @Test
    void aGapThatWasMissedOnceStillFillsButIsNoFirstTry() {
        StrandProgress missed = StrandProgress.NONE.place(BOARD, 1, fragmentFor(1, false));
        assertFalse(missed.isFilled(1));
        StrandProgress after = missed.place(BOARD, 1, fragmentFor(1, true));
        assertTrue(after.isFilled(1));
        assertEquals(0, after.firstTries());
    }

    @Test
    void aFilledGapTakesNoOtherFragment() {
        StrandProgress filled = StrandProgress.NONE.place(BOARD, 0, fragmentFor(0, true));
        assertSame(filled, filled.place(BOARD, 0, fragmentFor(0, false)));
    }

    @Test
    void aMoveOutsideTheBoardChangesNothing() {
        assertSame(StrandProgress.NONE, StrandProgress.NONE.place(BOARD, 3, 0));
        assertSame(StrandProgress.NONE, StrandProgress.NONE.place(BOARD, -1, 0));
        assertSame(StrandProgress.NONE, StrandProgress.NONE.place(BOARD, 0, 99));
    }

    private static int fragmentFor(int gap, boolean right) {
        for (int fragment = 0; fragment < BOARD.fragmentCount(); fragment++) {
            if (BOARD.fits(gap, fragment) == right) {
                return fragment;
            }
        }
        throw new AssertionError("no such fragment");
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/sequencer/strand/StrandCheckRuleTest.java
package net.dumbcode.projectnublar.sequencer.strand;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The gaps of a genome and what a good strand check gives. */
class StrandCheckRuleTest {
    private static final double CLOSE = 1.0E-9;

    @Test
    void aPureAnimalHasNoGaps() {
        assertEquals(0, StrandCheckRule.gaps(0.0));
        assertEquals(0, StrandCheckRule.gaps(-5.0));
        assertEquals(0, StrandCheckRule.gaps(Double.NaN));
    }

    @Test
    void eachStartedTenPercentIsAGapUpToFive() {
        assertEquals(1, StrandCheckRule.gaps(0.5));
        assertEquals(1, StrandCheckRule.gaps(10.0));
        assertEquals(4, StrandCheckRule.gaps(40.0));
        assertEquals(5, StrandCheckRule.gaps(50.0));
        assertEquals(5, StrandCheckRule.gaps(90.0));
    }

    /** 40 % donor DNA has a failure chance of 16 %. */
    @Test
    void aPerfectCheckTakesAQuarterOfTheFailureChance() {
        double maxCut = StrandCheckRule.DEFAULT_MAX_CUT;
        assertEquals(0.12, StrandCheckRule.failureChance(0.16, 1.0, maxCut), CLOSE);
        assertEquals(0.14, StrandCheckRule.failureChance(0.16, 0.5, maxCut), CLOSE);
        assertEquals(0.16, StrandCheckRule.failureChance(0.16, 0.0, maxCut), CLOSE);
    }

    @Test
    void aHalfDoneCheckGivesItsPart() {
        assertEquals(0.5, StrandCheckRule.score(2, 4), CLOSE);
        assertEquals(0.0, StrandCheckRule.score(0, 0), CLOSE);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/sequencer/strand/StrandRunTest.java
package net.dumbcode.projectnublar.sequencer.strand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

/** The saved and synced strand check of a synthesis run. */
class StrandRunTest {

    @Test
    void aSavedCheckComesBackWithItsProgress() {
        StrandRun run = StrandRun.begin(1234L, 35.0).place(0, 0).place(0, 1).place(1, 2);
        assertTrue(run.progress().filled() != 0 || run.progress().missed() != 0);
        JsonElement saved = StrandRun.CODEC.encodeStart(JsonOps.INSTANCE, run).getOrThrow();
        assertEquals(run, StrandRun.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    @Test
    void theClientGetsTheSameCheck() {
        StrandRun run = StrandRun.begin(-7L, 50.0).place(2, 1);
        ByteBuf wire = Unpooled.buffer();
        StrandRun.STREAM_CODEC.encode(wire, run);
        assertEquals(run, StrandRun.STREAM_CODEC.decode(wire));
    }

    @Test
    void aCheckOfAnotherLayoutReadsAsNone() {
        JsonElement saved =
                StrandRun.CODEC
                        .encodeStart(JsonOps.INSTANCE, StrandRun.begin(5L, 20.0))
                        .getOrThrow();
        JsonObject old = saved.getAsJsonObject();
        old.addProperty("layout", StrandRun.LAYOUT + 1);
        assertEquals(StrandRun.NONE, StrandRun.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow());
    }

    @Test
    void aBrokenGapCountReadsAsNone() {
        JsonObject broken = new JsonObject();
        broken.addProperty("layout", StrandRun.LAYOUT);
        broken.addProperty("gaps", 4_000);
        assertEquals(StrandRun.NONE, StrandRun.CODEC.parse(JsonOps.INSTANCE, broken).getOrThrow());
    }

    @Test
    void aPureGenomeHasNoBoardAndTakesNoMove() {
        StrandRun none = StrandRun.begin(9L, 0.0);
        assertFalse(none.hasBoard());
        assertSame(none, none.place(0, 0));
        assertEquals(0.0, none.score(), 0.0);
    }
}
```


**Where it is called**

```text
NublarPayloads.java, beside the ColourButtonPayload entry (:87)
    new Entry<>(StrandMovePayload.TYPE, StrandMovePayload.STREAM_CODEC, StrandMovePayload::handle)

SequencerBlockEntity.java (:94)
    public final class SequencerBlockEntity extends MachineBlockEntity implements StrandHost
    placeFragment: strand = strand.place(gap, fragment); when it is a new object: setChanged and send

SynthesisTask.java
    begin(genome):  strand = StrandRun.begin(random.nextLong(), genome.donorSharePercent())
    cancel():       strand = StrandRun.NONE
    finish():       genome = genome.withStrandCheck(strand.score()) before SyringeItem.dinoEmbryo
    save/load:      StrandRun.CODEC beside RUN_GENOME_TAG

DinoData.eggValues (:725), after failure = GenomeRisk.evaluate(...).failureChance()
    failure = StrandCheckRule.failureChance(failure, editFields.strandCheck(), maxCut)
```

**Tests in game:** a 40 % donor genome with a full score has a failure chance of 12 % in the egg tooltip and in the Incubator. A reload in the middle of a check keeps the filled gaps. A closed menu or another player's menu id changes nothing.

**Lead decision:** may the lab, which is 1:1 with the video, get this optional view? Recommended: yes, after the Beta lab is accepted, with a mock-up in the Sequencer's own style first, and at most 25 % less failure.

---

## C2: The dart works like a drug

**What the player sees**

- The dart hits and the raptor runs on. It gets slower and sways, and 5 seconds after the hit it falls asleep. Until then it can still bite.
- A Tyrannosaurus takes three darts. After two it is clearly slower (80 % of its speed) but still dangerous. 7 seconds after the third it falls.
- A fourth dart makes that 6 seconds. No animal falls in less than 5 seconds or after more than 10.
- Wait too long between darts and the drug wears off. The player sees it: the animal walks normally again.
- One spare dart is safe. The next one makes the animal lose health. That is so for every species and every size.
- A raptor that you led into a cage awake, shut in and darted through the bars falls asleep there too. It sleeps until the cage opens or breaks, and then it wakes at once.

**Why it beats the plan:** F4.5 says only that points above a threshold put the animal to sleep, and leaves the threshold and the sleep time open (BL 10669-10671). This fills both. The lead chose the time to the fall on 2026-12-28: 5 to 10 seconds by weight, 1 second less for each extra dart, never under 5. **Package:** F4.5. **Rows:** LC117, LC118, LC222, LC265, LC268, LA11.

**Not in this design:** the cage, its doors and the clocks that stand still in it. They are F4.5's own work (audits 236, 260, 306 and 769). C2 only says when the animal sleeps and where F4.5 calls it.

**Numbers.** The times to the fall are the lead's. The other numbers are start values from `reports/Gun design spec for F4.7.md` part 6.1, which is PROPOSED and not decided. That report has a second danger line at 1.3 × need. It would change only the Brachiosaurus, so it is left out here: one rule for all.

| | Velociraptor | Tyrannosaurus | Brachiosaurus |
|---|---|---|---|
| Darts to sleep, adult of the base size | 1 | 3 | 11 |
| Darts with no harm | 2 | 4 | 12 |
| Time from the last needed dart to the fall | 5 s | 7 s | 10 s |
| Sleep in the open | 3 min | 5 min | 5 min |

The other three species: Dilophosaurus and Gallimimus 5.5 s, Triceratops 7 s (lead, 2026-12-28). The need follows the mass, so an adult that is about 5 % taller than the base size takes one dart more (Velociraptor and Tyrannosaurus; Brachiosaurus from 2 %).

**Formula**

- Need = 4.5 × √(mass in kg now). A dart is 100 points.
- A dart gives its points at once. When the points reach the need, the clock to the fall starts, and nothing but death stops it.
- Clock = the species' `sleep.fall_ticks` × its size ratio, held between 100 and 200 ticks. So a young animal falls sooner than its parent. Each more dart takes 20 ticks off, down to 100 ticks after the last needed dart.
- The sleep counts from the fall. An animal that falls or wakes while its chunk is not loaded is right when it comes back.
- Before the clock runs: from 6 s after the last dart, 2 % of the need wears off each second.
- Drowsy stage, 0 to 4: 0 up to half the need, then in a line to 4 at the need. While the clock runs, it goes from the stage at the last needed dart to 4 with the square of the time: little at first, more at the end.
- Ground speed = 100 % − 10 % for each stage. Nublar's ground speed rises with the square of the speed attribute (`GroundSpeed.java:9-23`), so a factor of 0.6 on the attribute would leave only 36 %. The modifier is `MassRules.attributeFactor(share) − 1`, as in `SwimTravel.wadingModifier`.
- An extra dart helps only where the clock is above 5 s. For a Velociraptor it does nothing, and the third dart harms it.
- Danger line: (the whole darts that it needs + 1) × 100 points in the body. Above it: 1 % of maximum health each second, until enough has worn off. Slow shooting is safer, because the first darts wear off.

**State:** one immutable `Sedation` per animal, saved. It holds game times and no countdown, so it changes only at a hit, at the fall and at waking. **Synced:** the drowsy stage, on change only. The pose needs nothing new: it uses the synced flags of today's rest.

**Update:** the server asks every tick, but only for an animal with a drug, so the fall comes at its exact tick. **Cost at 100 darted animals** (counted, not measured): a few multiplications each per tick. The stage and the speed attribute change at most 4 times in one fall, so 400 of each go out over 5 to 10 seconds to each client near all of them.

**Species data:** `sleep.fall_ticks`: Velociraptor 100, Dilophosaurus 110, Gallimimus 110, Tyrannosaurus 140, Triceratops 140, Brachiosaurus 200.

**Config** (server file): `cages.sleep.need_per_root_kg` 4.5, `cages.sleep.drain_percent` 2, `cages.sleep.rest_ticks` 120, `cages.tranquilised_ticks` 3,600 light and 6,000 heavy (from 1,000 kg, guess). They reach the rules as one `SedationRules.Tuning`.

**Look, with no new clip:** the lying pose is that of a rest today. The animal lies down with `rest` and then stays in `restidle` (`AnimationChoice.SIT` and `REST`); without `restidle` the last frame of `rest` stays. When F2.12 wires the `sleep` clips (backlog 6204), a darted animal gets them by the same way. The sway is a slow roll of the whole drawn body of up to 3° (guess), scaled by the drowsy stage.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/sedation/SedationRules.java
package net.dumbcode.projectnublar.entity.dinosaur.sedation;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;

/**
 * The sleep numbers of one animal at its size now. A dart is 100 points.
 *
 * @param need the points that put the animal to sleep
 * @param fallTicks the ticks from the last needed dart to the fall, 100 to 200
 * @param sleepTicks the time asleep in the open that one full need gives
 * @param restTicks the ticks after the last dart before the drug starts to wear off
 * @param drainPerTick the points that wear off in a tick after that
 */
public record SedationRules(
        double need, int fallTicks, int sleepTicks, int restTicks, double drainPerTick) {
    /** The points of one dart. */
    public static final double DART_POINTS = 100.0;

    /** No animal falls sooner than this after the last needed dart, in ticks. */
    public static final int LEAST_FALL_TICKS = 100;

    /** No animal falls later than this after the last needed dart, in ticks. */
    public static final int MOST_FALL_TICKS = 200;

    /** The ticks that each dart above the need takes off the time to the fall. */
    public static final int TICKS_PER_EXTRA_DART = 20;

    /** The steps in which an animal gets drowsy. Start value. */
    public static final int DROWSY_STAGES = 4;

    /** The part of the need at which the animal gets drowsy. Start value. */
    static final double DROWSY_AT = 0.5;

    /** The part of its ground speed that an animal has left just before it falls. Start value. */
    private static final double SLOWEST = 0.6;

    /** The darts above the need that an animal takes with no harm. */
    private static final int SPARE_DARTS = 1;

    private static final double HEAVY_KG = 1_000.0;
    private static final double PERCENT = 100.0;
    private static final int TICKS_PER_SECOND = 20;

    /**
     * Checks the numbers.
     *
     * @throws IllegalArgumentException if a number is outside its range
     */
    public SedationRules {
        if (!(need > 0.0)
                || fallTicks < LEAST_FALL_TICKS
                || fallTicks > MOST_FALL_TICKS
                || sleepTicks < 1
                || restTicks < 0
                || !(drainPerTick >= 0.0)) {
            throw new IllegalArgumentException(
                    "bad sleep numbers: need %s, fall %s, sleep %s, rest %s, drain %s"
                            .formatted(need, fallTicks, sleepTicks, restTicks, drainPerTick));
        }
    }

    /**
     * Returns the numbers for an animal at its size now: a heavier one needs more, falls later and
     * sleeps longer.
     *
     * @param massKg the mass of the animal now, above 0
     * @param sizeRatio its size ratio now
     * @param adultFallTicks the time to the fall of an adult, from the species data
     * @param tuning the numbers of the server file
     */
    public static SedationRules forBody(
            double massKg, double sizeRatio, int adultFallTicks, Tuning tuning) {
        double need = tuning.needPerRootKg() * Math.sqrt(massKg);
        return new SedationRules(
                need,
                Math.clamp(
                        Math.round(adultFallTicks * sizeRatio), LEAST_FALL_TICKS, MOST_FALL_TICKS),
                massKg < HEAVY_KG ? tuning.lightSleepTicks() : tuning.heavySleepTicks(),
                tuning.restTicks(),
                need * tuning.drainPercent() / PERCENT / TICKS_PER_SECOND);
    }

    /**
     * Returns the points above which the drug harms the animal: the whole darts that it needs, and
     * one spare.
     */
    public double dangerLine() {
        return (Math.ceil(need / DART_POINTS) + SPARE_DARTS) * DART_POINTS;
    }

    /**
     * Returns the part of its ground speed that an animal has at a drowsy stage.
     *
     * @param stage the stage, 0 to {@link #DROWSY_STAGES}
     */
    public static double speedShare(int stage) {
        return 1.0 - (1.0 - SLOWEST) * stage / DROWSY_STAGES;
    }

    /**
     * Returns the amount of the movement speed modifier for a drowsy stage, for {@code
     * ADD_MULTIPLIED_TOTAL}. The ground speed rises with the square of the attribute, so the amount
     * comes from {@link MassRules#attributeFactor}, as for an animal that wades.
     *
     * @param stage the stage, 0 to {@link #DROWSY_STAGES}
     */
    public static double speedModifier(int stage) {
        return MassRules.attributeFactor(speedShare(stage)) - 1.0;
    }

    /**
     * The numbers of the server file.
     *
     * @param needPerRootKg the need of an animal of 1 kg, in points; it grows with the root of the
     *     mass
     * @param drainPercent the percent of the need that wears off in a second
     * @param restTicks the ticks after the last dart before the drug starts to wear off
     * @param lightSleepTicks the sleep in the open of an animal under 1,000 kg
     * @param heavySleepTicks the sleep in the open of a heavier animal
     */
    public record Tuning(
            double needPerRootKg,
            double drainPercent,
            int restTicks,
            int lightSleepTicks,
            int heavySleepTicks) {
        /** The defaults of the server file. Start values. */
        public static final Tuning DEFAULTS = new Tuning(4.5, 2.0, 120, 3_600, 6_000);
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/sedation/Sedation.java
package net.dumbcode.projectnublar.entity.dinosaur.sedation;

/**
 * The sleep drug in one animal. The darts add up. Once they reach what the animal needs, a clock
 * runs to the fall: the animal goes on, gets slower, and then sleeps. With too few darts the drug
 * wears off after a rest. The state holds game times and no countdown, so it changes only when a
 * dart hits or the animal falls asleep or wakes, and it goes on by itself while the animal is not
 * loaded.
 *
 * <p>Immutable. {@link #NONE} is an animal with no drug.
 *
 * @param points the points in the animal at the last dart
 * @param lastDartAt the game time of the last dart
 * @param slowedBefore how drowsy the animal was before the last needed dart, 0 to 1
 * @param enoughAt the game time of the last needed dart; {@link #NEVER} with too few darts
 * @param fallsAt the game time when it falls asleep; {@link #NEVER} with too few darts
 * @param sleepUntil the game time when the animal wakes; {@link #NEVER} while it is awake, {@link
 *     #UNTIL_RELEASED} in a shut cage
 */
public record Sedation(
        double points,
        long lastDartAt,
        double slowedBefore,
        long enoughAt,
        long fallsAt,
        long sleepUntil) {
    /** The time of something that is not going to happen. */
    public static final long NEVER = Long.MIN_VALUE;

    /** The end of a sleep that only {@link #released} ends. */
    public static final long UNTIL_RELEASED = Long.MAX_VALUE;

    /** No drug. */
    public static final Sedation NONE = new Sedation(0.0, 0L, 0.0, NEVER, NEVER, NEVER);

    /** The most sleep that more darts give, as a multiple of one sleep time. */
    private static final int MOST_SLEEP_TIMES = 2;

    /**
     * Checks that the values fit together.
     *
     * @throws IllegalArgumentException if they do not ({@link #isValid})
     */
    public Sedation {
        if (!isValid(points, lastDartAt, slowedBefore, enoughAt, fallsAt, sleepUntil)) {
            throw new IllegalArgumentException(
                    "bad sleep state: %s, %s, %s, %s, %s, %s"
                            .formatted(
                                    points,
                                    lastDartAt,
                                    slowedBefore,
                                    enoughAt,
                                    fallsAt,
                                    sleepUntil));
        }
    }

    /**
     * Returns whether values make a state: an awake animal with too few darts, one whose clock to
     * the fall runs for 100 to 200 ticks, or one that sleeps after such a clock. For the parameters
     * see the record.
     */
    static boolean isValid(
            double points,
            long lastDartAt,
            double slowedBefore,
            long enoughAt,
            long fallsAt,
            long sleepUntil) {
        if (!(points >= 0.0 && Double.isFinite(points))
                || lastDartAt < 0L
                || !(slowedBefore >= 0.0 && slowedBefore <= 1.0)) {
            return false;
        }
        if (fallsAt == NEVER) {
            return enoughAt == NEVER && sleepUntil == NEVER;
        }
        return points > 0.0
                && enoughAt >= 0L
                && fallsAt >= SedationRules.LEAST_FALL_TICKS
                && fallsAt - enoughAt >= SedationRules.LEAST_FALL_TICKS
                && fallsAt - enoughAt <= SedationRules.MOST_FALL_TICKS
                && (sleepUntil == NEVER || sleepUntil > fallsAt);
    }

    /**
     * Returns the points that work in the animal now.
     *
     * @param rules the sleep numbers of the animal
     * @param gameTime the game time now
     */
    public double level(SedationRules rules, long gameTime) {
        long drained = Math.max(0L, gameTime - lastDartAt - rules.restTicks());
        return Math.max(0.0, points - drained * rules.drainPerTick());
    }

    /**
     * Returns the state after a dart hits. The last needed dart starts the clock to the fall, and
     * each more dart takes a second off it. A dart in a sleeping animal adds sleep time by its
     * share of the need, up to two whole sleep times from now. A sleep that is over by now, for
     * example while the animal was not loaded, counts no more.
     *
     * @param dart the points of the dart, above 0
     * @param rules the sleep numbers of the animal
     * @param gameTime the game time now
     */
    public Sedation withDart(double dart, SedationRules rules, long gameTime) {
        Sedation now = advanced(rules, gameTime);
        double sum = now.level(rules, gameTime) + dart;
        if (now.isAsleep(gameTime)) {
            return now.withDart(sum, gameTime, now.fallsAt, now.longerSleep(dart, rules, gameTime));
        }
        if (now.isFalling()) {
            long soonest = now.enoughAt + SedationRules.LEAST_FALL_TICKS;
            long falls = Math.max(soonest, now.fallsAt - SedationRules.TICKS_PER_EXTRA_DART);
            return now.withDart(sum, gameTime, falls, NEVER);
        }
        if (sum < rules.need()) {
            return new Sedation(sum, gameTime, 0.0, NEVER, NEVER, NEVER);
        }
        double slowed = now.drowsiness(rules, gameTime);
        return new Sedation(sum, gameTime, slowed, gameTime, gameTime + rules.fallTicks(), NEVER);
    }

    private Sedation withDart(double sum, long gameTime, long falls, long until) {
        return new Sedation(sum, gameTime, slowedBefore, enoughAt, falls, until);
    }

    private long longerSleep(double dart, SedationRules rules, long gameTime) {
        if (sleepUntil == UNTIL_RELEASED) {
            return UNTIL_RELEASED;
        }
        long more = Math.round(rules.sleepTicks() * dart / rules.need());
        long most = gameTime + (long) MOST_SLEEP_TIMES * rules.sleepTicks();
        return Math.min(sleepUntil + more, most);
    }

    /**
     * Returns the state after the changes that time brings: the animal falls asleep when its clock
     * ends, and the drug is gone when the animal wakes or the level is at 0. The sleep counts from
     * the fall, also when nobody asked until later. The same object comes back when nothing
     * changes. For an animal in a shut cage use {@link #advancedInCage}.
     *
     * @param rules the sleep numbers of the animal
     * @param gameTime the game time now
     */
    public Sedation advanced(SedationRules rules, long gameTime) {
        if (!isFalling()) {
            return level(rules, gameTime) > 0.0 ? this : NONE;
        }
        if (gameTime < fallsAt) {
            return this;
        }
        long until = sleepUntil == NEVER ? fallsAt + rules.sleepTicks() : sleepUntil;
        return gameTime < until ? withSleepUntil(until) : NONE;
    }

    /**
     * Returns the state after the changes that time brings in a shut cage. An animal that was
     * darted awake falls asleep there as in the open, but no time wakes a sleeping one: it sleeps
     * until {@link #released}.
     *
     * @param rules the sleep numbers of the animal
     * @param gameTime the game time now
     */
    public Sedation advancedInCage(SedationRules rules, long gameTime) {
        return isFalling() && gameTime >= fallsAt
                ? withSleepUntil(UNTIL_RELEASED)
                : advanced(rules, gameTime);
    }

    /**
     * Returns the state when the cage opens or breaks: a sleeping animal wakes at once, with no
     * drug left. An animal that is still on its feet keeps its drug.
     */
    public Sedation released() {
        return sleepUntil == NEVER ? this : NONE;
    }

    private Sedation withSleepUntil(long until) {
        return until == sleepUntil
                ? this
                : new Sedation(points, lastDartAt, slowedBefore, enoughAt, fallsAt, until);
    }

    /** Returns true for an animal with no drug. */
    public boolean isEmpty() {
        return points == 0.0;
    }

    /** Returns true from the last needed dart on: this animal falls asleep, or sleeps already. */
    public boolean isFalling() {
        return fallsAt != NEVER;
    }

    /**
     * Returns true while the animal sleeps from the drug.
     *
     * @param gameTime the game time now
     */
    public boolean isAsleep(long gameTime) {
        return gameTime < sleepUntil;
    }

    /**
     * Returns the drowsy stage, 0 to {@link SedationRules#DROWSY_STAGES}: what the client sees and
     * what sets the speed ({@link SedationRules#speedModifier}). It changes a few times in a fall
     * and not in each tick.
     *
     * @param rules the sleep numbers of the animal
     * @param gameTime the game time now
     */
    public int drowsyStage(SedationRules rules, long gameTime) {
        return (int) Math.round(drowsiness(rules, gameTime) * SedationRules.DROWSY_STAGES);
    }

    /**
     * Returns how drowsy the animal is, 0 to 1. Too few darts: 0 up to half its need, then in a
     * line. After the last needed dart: from there up to 1 at the fall, slowly at first.
     */
    private double drowsiness(SedationRules rules, long gameTime) {
        if (isFalling()) {
            double part = (double) (gameTime - enoughAt) / (fallsAt - enoughAt);
            double gone = Math.clamp(part, 0.0, 1.0);
            return slowedBefore + (1.0 - slowedBefore) * gone * gone;
        }
        double part = level(rules, gameTime) / rules.need();
        double drowsy = (part - SedationRules.DROWSY_AT) / (1.0 - SedationRules.DROWSY_AT);
        return Math.clamp(drowsy, 0.0, 1.0);
    }

    /**
     * Returns true while the animal has more than its body can take: then it loses health.
     *
     * @param rules the sleep numbers of the animal
     * @param gameTime the game time now
     */
    public boolean isInDanger(SedationRules rules, long gameTime) {
        return level(rules, gameTime) > rules.dangerLine();
    }
}
```

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/sedation/SedationCodec.java
package net.dumbcode.projectnublar.entity.dinosaur.sedation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The save form of the sleep drug in an animal. Each key is optional, so an old save loads. Values
 * that do not fit together read as {@link Sedation#NONE}: the animal loses its drug and nothing
 * else.
 */
public final class SedationCodec {
    /** The codec of an animal's sleep state. */
    public static final Codec<Sedation> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Codec.DOUBLE
                                            .optionalFieldOf("points", 0.0)
                                            .forGetter(Sedation::points),
                                    Codec.LONG
                                            .optionalFieldOf("last_dart_at", 0L)
                                            .forGetter(Sedation::lastDartAt),
                                    Codec.DOUBLE
                                            .optionalFieldOf("slowed_before", 0.0)
                                            .forGetter(Sedation::slowedBefore),
                                    Codec.LONG
                                            .optionalFieldOf("enough_at", Sedation.NEVER)
                                            .forGetter(Sedation::enoughAt),
                                    Codec.LONG
                                            .optionalFieldOf("falls_at", Sedation.NEVER)
                                            .forGetter(Sedation::fallsAt),
                                    Codec.LONG
                                            .optionalFieldOf("sleep_until", Sedation.NEVER)
                                            .forGetter(Sedation::sleepUntil))
                            .apply(instance, SedationCodec::orNone));

    private SedationCodec() {
        throw new AssertionError("No instances");
    }

    private static Sedation orNone(
            double points,
            long lastDartAt,
            double slowedBefore,
            long enoughAt,
            long fallsAt,
            long sleepUntil) {
        return Sedation.isValid(points, lastDartAt, slowedBefore, enoughAt, fallsAt, sleepUntil)
                ? new Sedation(points, lastDartAt, slowedBefore, enoughAt, fallsAt, sleepUntil)
                : Sedation.NONE;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/sedation/SedationTest.java
package net.dumbcode.projectnublar.entity.dinosaur.sedation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroundSpeed;
import org.junit.jupiter.api.Test;

/** How darts work in an animal over time. */
class SedationTest {
    private static final double CLOSE = 1.0E-6;
    private static final double DART = SedationRules.DART_POINTS;
    private static final long HIT = 1_000L;

    /** An hour of play: longer than each sleep in the open. */
    private static final long LONG_TIME = 72_000L;

    /** The six species: adult mass in kg and time to the fall in ticks. */
    private static final List<Species> SPECIES =
            List.of(
                    new Species(425.0, 100),
                    new Species(400.0, 110),
                    new Species(600.0, 110),
                    new Species(3_820.0, 140),
                    new Species(6_940.0, 140),
                    new Species(56_400.0, 200));

    /** One dart, 5 seconds. */
    private static final SedationRules RAPTOR = SPECIES.get(0).atSize(1.0);

    /** Three darts, 7 seconds. */
    private static final SedationRules REX = SPECIES.get(3).atSize(1.0);

    /** Eleven darts, 10 seconds. */
    private static final SedationRules BRACHIOSAURUS = SPECIES.get(5).atSize(1.0);

    @Test
    void aRaptorFallsFiveSecondsAfterItsDartAndSleepsThreeMinutes() {
        Sedation hit = darts(1, RAPTOR);
        assertSame(hit, hit.advanced(RAPTOR, HIT + 99));
        Sedation asleep = hit.advanced(RAPTOR, HIT + 100);
        assertTrue(asleep.isAsleep(HIT + 100));
        assertSame(asleep, asleep.advanced(RAPTOR, HIT + 100 + 3_599));
        assertSame(Sedation.NONE, asleep.advanced(RAPTOR, HIT + 100 + 3_600));
    }

    @Test
    void theRaptorRunsOnAndSlowsMostAtTheEnd() {
        Sedation hit = darts(1, RAPTOR);
        assertEquals(0, hit.drowsyStage(RAPTOR, HIT));
        assertEquals(1, hit.drowsyStage(RAPTOR, HIT + 50));
        assertEquals(4, hit.drowsyStage(RAPTOR, HIT + 100));
    }

    /** The way that the animal makes on the ground, not the attribute, falls to 60 %. */
    @Test
    void theLastStageLeavesSixtyPercentOfTheGroundSpeed() {
        double attribute = 0.25;
        double slowed = attribute * (1.0 + SedationRules.speedModifier(4));
        double before = GroundSpeed.groundSpeed(1.0, attribute);
        double share = GroundSpeed.groundSpeed(1.0, slowed) / before;
        assertEquals(0.6, share, CLOSE);
        assertEquals(0.0, SedationRules.speedModifier(0), CLOSE);
    }

    @Test
    void theThirdDartPutsATyrannosaurusDownInSevenSeconds() {
        assertFalse(darts(2, REX).isFalling());
        Sedation three = darts(3, REX);
        assertFalse(three.advanced(REX, HIT + 139).isAsleep(HIT + 139));
        assertTrue(three.advanced(REX, HIT + 140).isAsleep(HIT + 140));
    }

    @Test
    void theLastNeededDartDoesNotMakeItFaster() {
        assertEquals(2, darts(2, REX).drowsyStage(REX, HIT));
        assertEquals(2, darts(3, REX).drowsyStage(REX, HIT));
    }

    @Test
    void eachExtraDartTakesASecondOffButNeverBelowFiveSeconds() {
        assertEquals(HIT + 200, darts(11, BRACHIOSAURUS).fallsAt());
        assertEquals(HIT + 180, darts(12, BRACHIOSAURUS).fallsAt());
        assertEquals(HIT + 100, darts(20, BRACHIOSAURUS).fallsAt());
        assertEquals(HIT + 100, darts(2, RAPTOR).fallsAt());
    }

    @Test
    void noSizeFallsBeforeFiveOrAfterTenSeconds() {
        assertEquals(200, SPECIES.get(5).atSize(1.08).fallTicks());
        assertEquals(100, SPECIES.get(5).atSize(0.3).fallTicks());
        assertEquals(100, SPECIES.get(3).atSize(0.08).fallTicks());
        assertThrows(
                IllegalArgumentException.class,
                () -> new SedationRules(100.0, 201, 3_600, 120, 0.1));
    }

    @Test
    void anAnimalThatFallsStillFallsWhenItsDrugIsUnderTheNeed() {
        Sedation falling = darts(11, BRACHIOSAURUS);
        assertTrue(falling.level(BRACHIOSAURUS, HIT + 200) < BRACHIOSAURUS.need());
        assertTrue(falling.advanced(BRACHIOSAURUS, HIT + 200).isAsleep(HIT + 200));
    }

    /** 2 % of its need in a second, from 6 seconds after the last dart. */
    @Test
    void tooFewDartsWearOff() {
        Sedation one = darts(1, REX);
        assertEquals(DART, one.level(REX, HIT + 120), CLOSE);
        assertEquals(DART - 0.02 * REX.need(), one.level(REX, HIT + 140), CLOSE);
        assertSame(Sedation.NONE, one.advanced(REX, HIT + 120 + 360));
        Sedation late = one.withDart(DART, REX, HIT + 140);
        assertEquals(2 * DART - 0.02 * REX.need(), late.level(REX, HIT + 140), CLOSE);
    }

    @Test
    void theServerFileSetsHowFastTheDrugWearsOff() {
        SedationRules.Tuning strong = new SedationRules.Tuning(4.5, 4.0, 0, 3_600, 6_000);
        SedationRules rules = SedationRules.forBody(3_820.0, 1.0, 140, strong);
        assertEquals(DART - 0.04 * rules.need(), darts(1, rules).level(rules, HIT + 20), CLOSE);
    }

    @Test
    void forEverySpeciesAndSizeOneSpareDartIsSafeAndTheNextOneIsNot() {
        for (Species species : SPECIES) {
            for (double size : new double[] {0.3, 0.6, 0.92, 1.0, 1.08}) {
                SedationRules rules = species.atSize(size);
                int needed = 1;
                while (!darts(needed, rules).isFalling()) {
                    needed++;
                }
                String animal = species + " at " + size;
                assertFalse(darts(needed + 1, rules).isInDanger(rules, HIT), animal);
                assertTrue(darts(needed + 2, rules).isInDanger(rules, HIT), animal);
            }
        }
    }

    @Test
    void aDartInASleepingAnimalAddsSleepUpToTwoSleepTimes() {
        long fell = HIT + 100;
        Sedation asleep = darts(1, RAPTOR).advanced(RAPTOR, fell);
        Sedation more = asleep.withDart(RAPTOR.need() / 2, RAPTOR, fell + 100);
        assertEquals(fell + 3_600 + 1_800, more.sleepUntil());
        assertEquals(fell + 100 + 7_200, more.withDart(DART, RAPTOR, fell + 100).sleepUntil());
    }

    @Test
    void anAnimalThatFellWhileItWasNotLoadedWakesAtItsOwnTime() {
        Sedation hit = darts(1, RAPTOR);
        assertEquals(HIT + 100 + 3_600, hit.advanced(RAPTOR, HIT + 2_000).sleepUntil());
        assertSame(Sedation.NONE, hit.advanced(RAPTOR, HIT + LONG_TIME));
    }

    @Test
    void aDartAfterASleepThatIsOverStartsAnew() {
        Sedation asleep = darts(3, REX).advanced(REX, HIT + 140);
        Sedation next = asleep.withDart(DART, REX, HIT + LONG_TIME);
        assertFalse(next.isFalling());
        assertEquals(DART, next.points(), CLOSE);
    }

    @Test
    void anAnimalDartedAwakeInAShutCageFallsAsleepAndStaysAsleep() {
        Sedation hit = darts(1, RAPTOR);
        assertSame(hit, hit.advancedInCage(RAPTOR, HIT + 99));
        Sedation asleep = hit.advancedInCage(RAPTOR, HIT + 100);
        assertTrue(asleep.isAsleep(HIT + 100));
        assertSame(asleep, asleep.advancedInCage(RAPTOR, HIT + LONG_TIME));
        assertTrue(asleep.isAsleep(HIT + LONG_TIME));
        assertTrue(asleep.withDart(DART, RAPTOR, HIT + LONG_TIME).isAsleep(2 * LONG_TIME));
    }

    @Test
    void anAnimalLoadedAsleepDoesNotWakeInTheShutCage() {
        Sedation asleep = darts(1, RAPTOR).advanced(RAPTOR, HIT + 100);
        Sedation caged = asleep.advancedInCage(RAPTOR, HIT + 200);
        assertTrue(caged.advancedInCage(RAPTOR, HIT + LONG_TIME).isAsleep(HIT + LONG_TIME));
    }

    @Test
    void aCageThatOpensWakesASleeperAtOnceAndLeavesAnAwakeAnimalItsDrug() {
        Sedation falling = darts(1, RAPTOR);
        Sedation caged = falling.advancedInCage(RAPTOR, HIT + 100);
        assertSame(Sedation.NONE, caged.released());
        assertSame(falling, falling.released());
    }

    private static Sedation darts(int count, SedationRules rules) {
        Sedation state = Sedation.NONE;
        for (int i = 0; i < count; i++) {
            state = state.withDart(DART, rules, HIT);
        }
        return state;
    }

    private record Species(double adultKg, int fallTicks) {
        SedationRules atSize(double ratio) {
            double massKg = adultKg * ratio * ratio * ratio;
            return SedationRules.forBody(massKg, ratio, fallTicks, SedationRules.Tuning.DEFAULTS);
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/sedation/SedationCodecTest.java
package net.dumbcode.projectnublar.entity.dinosaur.sedation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** The save of the sleep drug in an animal. */
class SedationCodecTest {
    private static final SedationRules RAPTOR =
            SedationRules.forBody(425.0, 1.0, 100, SedationRules.Tuning.DEFAULTS);

    @Test
    void aSleepingAnimalSleepsOnAfterAReload() {
        Sedation asleep = Sedation.NONE.withDart(100.0, RAPTOR, 500L).advanced(RAPTOR, 600L);
        Sedation loaded = load(save(asleep));
        assertEquals(asleep, loaded);
        assertEquals(600L + 3_600L, loaded.sleepUntil());
    }

    @Test
    void anAnimalInAShutCageIsStillHeldAfterAReload() {
        Sedation caged = Sedation.NONE.withDart(100.0, RAPTOR, 500L).advancedInCage(RAPTOR, 600L);
        assertEquals(Sedation.UNTIL_RELEASED, load(save(caged)).sleepUntil());
    }

    @Test
    void anAnimalOfAnOldSaveHasNoDrug() {
        assertEquals(Sedation.NONE, load(new JsonObject()));
    }

    @Test
    void valuesThatDoNotFitTogetherReadAsNoDrug() {
        assertNotEquals(Sedation.NONE, load(falling()));
        assertSame(Sedation.NONE, load(with("falls_at", 500L)), "no time to the fall");
        assertSame(Sedation.NONE, load(with("falls_at", 900L)), "a fall after 20 seconds");
        assertSame(Sedation.NONE, load(with("sleep_until", 550L)), "awake before the fall");
        assertSame(Sedation.NONE, load(with("points", -1L)));
        assertSame(Sedation.NONE, load(with("slowed_before", 2L)));
        JsonObject asleepWithNoFall = new JsonObject();
        asleepWithNoFall.addProperty("points", 100.0);
        asleepWithNoFall.addProperty("sleep_until", 900L);
        assertSame(Sedation.NONE, load(asleepWithNoFall));
    }

    private static JsonObject falling() {
        return save(Sedation.NONE.withDart(100.0, RAPTOR, 500L));
    }

    private static JsonObject with(String key, long value) {
        JsonObject saved = falling();
        saved.addProperty(key, value);
        return saved;
    }

    private static JsonObject save(Sedation state) {
        return SedationCodec.CODEC
                .encodeStart(JsonOps.INSTANCE, state)
                .getOrThrow()
                .getAsJsonObject();
    }

    private static Sedation load(JsonObject saved) {
        return SedationCodec.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
    }
}
```


**Where it is called**

```text
The dart's own hit (F4.5, audit 110: once per animal, also on a body part)
    rules = SedationRules.forBody(BodyMass.currentKg(animal), BodyMass.sizeRatio(animal),
            species sleep.fall_ticks, the Tuning of the server file)
    animal.setSedation(animal.sedation().withDart(SedationRules.DART_POINTS, rules, gameTime))
    The rules are made at a hit and after a load, and kept with the state: none per tick.

Dinosaur.tick, server, before super.tick(), only when !sedation.isEmpty() and it is alive
    next = isInShutCage() ? sedation.advancedInCage(rules, gameTime)
                          : sedation.advanced(rules, gameTime)
    stage = next.drowsyStage(rules, gameTime)
    When the stage has changed: sync it, and write one transient speed modifier with an
        own id: ADD_MULTIPLIED_TOTAL, SedationRules.speedModifier(stage). At stage 0 remove it,
        so an animal whose drug is gone has its whole speed again.
    When it falls asleep: stop what it does, with the lines that tickDeath has for that (:655-662):
        navigation.stop(), brain.stopAll(level, this), ReverseMove.stop. stopAll ends each
        behaviour by its own stop, so no attack, roar or meal goes on in a sleeping animal. Also
        end a running move operation (a charge or a leap of G1 and G2), or it goes on when the
        animal wakes. Then clear the attack target.
    While it sleeps: "sit" is on for the first 69 ticks after fallsAt, then "rest", as in Rest(69).
        Both come from fallsAt, so they are right after a load too. isResting() is then true for
        everything that asks: the body does not turn, and a wound of CO1 closes as in a rest.
    When it wakes: both flags off, memory GETTING_UP on. The behaviour of today gets it up.
    next.isInDanger -> once a second, 1 % of max health with projectnublar:overdose

Dinosaur.isImmobile (:2315): stops the brain, the paths and the walk, and not the fall of the body
    return eggClimbTicksLeft() > 0 || sedation.isAsleep(level().getGameTime()) || super.isImmobile();

The shut cage (F4.5)
    Opened, after the animal stands at its exit place, or destroyed or removed:
        animal.setSedation(animal.sedation().released())
    With no room at the door the cage stays shut, so nothing is released.

The clocks in the shut cage (F4.5, audit 260): one field, one test, one release
    pausedSince (saved): set when a sleeping animal is in a shut cage; none otherwise.
    Dinosaur.tick asks it once. While it is set, it skips the growth pass, the natural heal and the
        whole block from tickBreedingCooldown() to the hungry flag. It keeps super.tick(), the
        body parts, the body hits and the drug.
        GrowthPass.stopAge shows the client a still age, as for a carcass.
    release() moves every clock on by gameTime - pausedSince, in one method:
        GrowthPass.addAge(this, -time), nextRegenGameTime + time, vanilla's breeding pause,
        cachedDayTime = today, and today's hunger and thirst times that are over go.
```

**Tests in game:** those of F4.5, and:

- A darted raptor still walks 60 ticks after the hit and lies at 105 ticks. In its last second it makes 60 % of its usual way on flat ground, within 5 %.
- Two darts in a Tyrannosaurus slow it and do not stop it. When the drug has worn off, its speed attribute has no modifier left.
- Dart a raptor in the middle of a bite: when it lies, no attack flag is on and its target is not hurt.
- Lead an awake raptor into a cage, shut it and dart it: it lies at 105 ticks and still lies after 24,000 ticks and a reload. Open the door at once after it fell: it stands and walks. The same with `/kill` on the cage.
- `/kill` ends a sleeping animal, in the open and in a cage.

**Lead decisions**

1. How long from the last needed dart to the fall? Answered 2026-12-28: 5 to 10 seconds by weight, 1 second less for each extra dart, never under 5.
2. Sleeping gas? Recommended: no. If it is ever wanted, vanilla's lingering cloud can call `withDart` with small points, and nothing else is needed.

---

## C4: The trail of a pinned animal

**An idea:** no package has it.

**Open faults (Codex, confirmed):**

- **No dimension.** An animal that goes through a portal to a place with near coordinates gets a line that joins both worlds. The park roster has the dimension (BL 11701): start a new trail when it changes.
- **A second way to pack a place.** Vanilla has it: `BlockPos.asLong(x, y, z)`, `getX`, `getY` and `getZ` of a long. `pack` and the shifts in `x`, `y` and `z` can go.
- **The cost is an average.** Entity ids can line up, so more than five of 100 animals can be due in one tick. A full trail is 127 pieces of 8 steps, so 1,016 lines in each frame: the page must work the line out once per packet, not per frame.

**What the player sees:** the fence is broken and the raptor is gone. The tablet or the tracking beacon shows not only its last place but the way that it took: a smooth line that fades with age, and the time at each point. The player sees that it went round the lake and turned back toward the visitors.

**Why it beats the plan:** the plan keeps only one last position per animal (BL 11701). **Package:** the tablet and the tracking beacon, Unassigned backlog; not in Beta. **Rows:** LC81, LC83, LC271.

**State:** `TrackTrail` per pinned animal in the park roster, server only, saved. 128 places at least 8 blocks apart: 1 km of way in 2 KB. An animal that rests writes nothing. A jump of more than 64 blocks starts a new trail. **Synced:** one packet when the player opens the page of that animal.

**Update:** at the 20-tick step of a pinned animal. **Cost at 100 pinned animals:** five distance tests per tick. **Config:** none; the numbers are constants (guess).

```java
// file: common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/track/TrackTrail.java
package net.dumbcode.projectnublar.entity.dinosaur.track;

import java.util.Arrays;

/**
 * Where a pinned animal has been: its last {@value #MOST_POINTS} places, at least {@value #STEP}
 * blocks apart. An animal that rests or grazes on one spot writes nothing. A jump of more than
 * {@value #JUMP} blocks starts a new trail, so no line crosses the land that it never walked.
 *
 * <p>One long for a place and one for its game time. Server thread only.
 */
public final class TrackTrail {
    /** The most places of a trail; the oldest goes first. */
    public static final int MOST_POINTS = 128;

    /** The least distance between two places, in blocks. */
    public static final int STEP = 8;

    /** The distance in blocks above which the animal did not walk. */
    public static final int JUMP = 64;

    private static final int LONGS_PER_POINT = 2;
    private static final int XZ_BITS = 26;
    private static final int Y_BITS = 12;

    private final long[] places = new long[MOST_POINTS];
    private final long[] times = new long[MOST_POINTS];
    private int first;
    private int size;

    /**
     * Records the place of the animal when it is far enough from the last one.
     *
     * @param x the block x
     * @param y the block y
     * @param z the block z
     * @param gameTime the game time now
     * @return true when the trail changed and must be saved
     */
    public boolean record(int x, int y, int z, long gameTime) {
        if (size > 0) {
            int last = size - 1;
            long dx = (long) x - x(last);
            long dy = (long) y - y(last);
            long dz = (long) z - z(last);
            long distanceSquared = dx * dx + dy * dy + dz * dz;
            if (distanceSquared < (long) STEP * STEP) {
                return false;
            }
            if (distanceSquared > (long) JUMP * JUMP) {
                first = 0;
                size = 0;
            }
        }
        if (size == MOST_POINTS) {
            first = (first + 1) % MOST_POINTS;
            size--;
        }
        int slot = (first + size) % MOST_POINTS;
        places[slot] = pack(x, y, z);
        times[slot] = gameTime;
        size++;
        return true;
    }

    /** Returns the number of places. */
    public int size() {
        return size;
    }

    /**
     * Returns the block x of a place.
     *
     * @param index the place, 0 for the oldest
     */
    public int x(int index) {
        return (int) (place(index) >> Long.SIZE - XZ_BITS);
    }

    /**
     * Returns the block y of a place.
     *
     * @param index the place, 0 for the oldest
     */
    public int y(int index) {
        return (int) (place(index) << Long.SIZE - Y_BITS >> Long.SIZE - Y_BITS);
    }

    /**
     * Returns the block z of a place.
     *
     * @param index the place, 0 for the oldest
     */
    public int z(int index) {
        return (int) (place(index) << XZ_BITS >> Long.SIZE - XZ_BITS);
    }

    /**
     * Returns the game time when the animal reached a place.
     *
     * @param index the place, 0 for the oldest
     */
    public long gameTime(int index) {
        return times[slot(index)];
    }

    /**
     * Returns the trail for the save and for the wire: a place and its time in turn, oldest first.
     */
    public long[] toLongs() {
        long[] saved = new long[size * LONGS_PER_POINT];
        for (int i = 0; i < size; i++) {
            saved[i * LONGS_PER_POINT] = place(i);
            saved[i * LONGS_PER_POINT + 1] = gameTime(i);
        }
        return saved;
    }

    /**
     * Returns the trail that {@link #toLongs} wrote. Of a longer list only the newest places count,
     * and a last half point is dropped.
     *
     * @param saved the saved longs
     */
    public static TrackTrail fromLongs(long[] saved) {
        TrackTrail trail = new TrackTrail();
        int points = saved.length / LONGS_PER_POINT;
        trail.size = Math.min(points, MOST_POINTS);
        int skipped = points - trail.size;
        for (int i = 0; i < trail.size; i++) {
            int from = (skipped + i) * LONGS_PER_POINT;
            trail.places[i] = saved[from];
            trail.times[i] = saved[from + 1];
        }
        return trail;
    }

    /**
     * Returns one coordinate on a smooth line through the places, for the screen that draws or
     * replays the trail. The line goes through each place and has no corner.
     *
     * @param before the coordinate of the place before {@code from}, or {@code from} at the start
     * @param from the coordinate at part 0
     * @param to the coordinate at part 1
     * @param after the coordinate of the place after {@code to}, or {@code to} at the end
     * @param part how far between {@code from} and {@code to}, 0 to 1
     */
    public static double smooth(double before, double from, double to, double after, double part) {
        double wayIn = (to - before) / 2.0;
        double wayOut = (after - from) / 2.0;
        double squared = part * part;
        double cubed = squared * part;
        double share = 3.0 * squared - 2.0 * cubed;
        return from * (1.0 - share)
                + to * share
                + wayIn * (cubed - 2.0 * squared + part)
                + wayOut * (cubed - squared);
    }

    /** Forgets every place. */
    public void clear() {
        first = 0;
        size = 0;
        Arrays.fill(places, 0L);
        Arrays.fill(times, 0L);
    }

    private long place(int index) {
        return places[slot(index)];
    }

    private int slot(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("place " + index + " of " + size);
        }
        return (first + index) % MOST_POINTS;
    }

    /** Packs a block place: 26 bits for x, 26 for z and 12 for y, as a vanilla block position. */
    private static long pack(int x, int y, int z) {
        long mask = (1L << XZ_BITS) - 1L;
        return (x & mask) << XZ_BITS + Y_BITS | (z & mask) << Y_BITS | y & (1L << Y_BITS) - 1L;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/track/TrackTrailTest.java
package net.dumbcode.projectnublar.entity.dinosaur.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The trail of a pinned animal. */
class TrackTrailTest {
    private static final double CLOSE = 1.0E-9;

    @Test
    void anAnimalThatStaysOnOneSpotWritesNothing() {
        TrackTrail trail = new TrackTrail();
        assertTrue(trail.record(100, 64, 100, 0L));
        for (int tick = 1; tick <= 24_000; tick++) {
            assertFalse(trail.record(100 + tick % 7, 64, 100, tick));
        }
        assertEquals(1, trail.size());
    }

    @Test
    void aPlaceEightBlocksOnIsRecordedWithItsTime() {
        TrackTrail trail = new TrackTrail();
        trail.record(-20, -60, -5, 10L);
        assertFalse(trail.record(-13, -60, -5, 11L));
        assertTrue(trail.record(-12, -60, -5, 12L));
        assertEquals(2, trail.size());
        assertEquals(-12, trail.x(1));
        assertEquals(-60, trail.y(1));
        assertEquals(-5, trail.z(1));
        assertEquals(12L, trail.gameTime(1));
    }

    @Test
    void aFullTrailDropsItsOldestPlace() {
        TrackTrail trail = new TrackTrail();
        for (int i = 0; i <= TrackTrail.MOST_POINTS; i++) {
            trail.record(i * TrackTrail.STEP, 70, 0, i);
        }
        assertEquals(TrackTrail.MOST_POINTS, trail.size());
        assertEquals(TrackTrail.STEP, trail.x(0));
        assertEquals(TrackTrail.MOST_POINTS * TrackTrail.STEP, trail.x(trail.size() - 1));
    }

    @Test
    void aTeleportStartsANewTrail() {
        TrackTrail trail = new TrackTrail();
        trail.record(0, 64, 0, 1L);
        trail.record(10, 64, 0, 2L);
        trail.record(5_000, 64, 0, 3L);
        assertEquals(1, trail.size());
        assertEquals(5_000, trail.x(0));
    }

    @Test
    void aSavedTrailComesBack() {
        TrackTrail trail = new TrackTrail();
        for (int i = 0; i < 300; i++) {
            trail.record(-29_999_999 + i * 9, 319 - i, 29_999_999 - i * 9, i);
        }
        TrackTrail loaded = TrackTrail.fromLongs(trail.toLongs());
        assertEquals(trail.size(), loaded.size());
        for (int i = 0; i < trail.size(); i++) {
            assertEquals(trail.x(i), loaded.x(i));
            assertEquals(trail.y(i), loaded.y(i));
            assertEquals(trail.z(i), loaded.z(i));
            assertEquals(trail.gameTime(i), loaded.gameTime(i));
        }
        assertTrue(loaded.record(0, 0, 0, 999L));
    }

    @Test
    void aTooLongSaveKeepsTheNewestPlaces() {
        long[] saved = new long[2 * (TrackTrail.MOST_POINTS + 3) + 1];
        for (int i = 0; i < saved.length; i++) {
            saved[i] = i / 2;
        }
        TrackTrail trail = TrackTrail.fromLongs(saved);
        assertEquals(TrackTrail.MOST_POINTS, trail.size());
        assertEquals(3L, trail.gameTime(0));
    }

    @Test
    void theSmoothLineGoesThroughItsPlacesAndStaysStraightOnAStraightWay() {
        assertEquals(8.0, TrackTrail.smooth(0.0, 8.0, 16.0, 40.0, 0.0), CLOSE);
        assertEquals(16.0, TrackTrail.smooth(0.0, 8.0, 16.0, 40.0, 1.0), CLOSE);
        assertEquals(12.0, TrackTrail.smooth(0.0, 8.0, 16.0, 24.0, 0.5), CLOSE);
    }

    @Test
    void aPlaceThatTheTrailDoesNotHaveThrows() {
        assertThrows(IndexOutOfBoundsException.class, () -> new TrackTrail().x(0));
    }
}
```


**Where it is called**

```text
Dinosaur server tick, (tickCount + id) % 20 == 0, only with a tag
    if (trail.record(getBlockX(), getBlockY(), getBlockZ(), gameTime)) roster.setDirty();

Save: Codec.LONG_STREAM.xmap(LongStream::toArray, Arrays::stream)
          .xmap(TrackTrail::fromLongs, TrackTrail::toLongs)
Wire: a long array with a limit of 2 * TrackTrail.MOST_POINTS
Page: TrackTrail.smooth for x and z between two places, 8 steps each
```

**Lead decision:** a trail for every park animal, or only for a tagged one? Recommended: tagged only, so that a tag is worth making.

---

## C5: The first time a species is found

**An idea:** no package has it.

**Open faults (Codex, confirmed):**

- **The call does not fit the row.** `SpeciesRow` holds its name as a `Component`, cut to its room (D353). `NameDecoder.shown` takes a `String`. Take the string of the name, decode it, and fit the result as `fitted` does.
- **Letters that stand still.** The letters 4, 8 and 12 (places 3, 7 and 11) do not change with time, because their step is a multiple of 4. The step per change must be odd at every place, for example `2 * place + 5`.
- **The wrong row, or none.** `SequenceTabRules.gain` can answer with an entry that has no variant, and in the Isolated view `showGain` returns before the message. So keep the species, not the entry, and set the reveal after those tests.
- **A weak test.** `theLettersThatAreNotLockedChange` compares two whole names. It must look at each open place over some changes.

**What the player sees:** a tube from an unknown amber finishes. In the drive's list a new row appears, its name in changing DNA letters. Letter by letter it turns into "Velociraptor". The message says "New species: Velociraptor". It takes 1.4 seconds and happens once per species and drive.

**Why it beats the plan:** this is the moment that the whole dig leads to. Today it reads "+4% Velociraptor DNA", like every later tube (`SequencePage.java:912-936`). **Package:** polish of F1.4. **Rows:** LA144, LA160.

**State:** client only, two fields on the open page: the entry and its start time. Nothing is saved or sent. The test is: the drive before the run had 0 % of that species.

**Formula:** locked letters = all letters × time ÷ 1.4 s, from the left. The others show A, C, G or T and change 12 times a second (guess). Spaces stay. With reduced motion the name stands at once. **Config:** none. **Cost:** one short text per frame for 1.4 s, only with the screen open.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/sequencer/screen/NameDecoder.java
package net.dumbcode.projectnublar.client.sequencer.screen;

/**
 * The name of a species that the Sequencer reads for the first time. The name starts as DNA letters
 * (A, C, G and T) that change quickly, and its real letters lock in from left to right.
 */
public final class NameDecoder {
    /** The time that the whole name takes, in seconds. */
    public static final double DECODE_SECONDS = 1.4;

    private static final String BASES = "ACGT";
    private static final double CHANGES_PER_SECOND = 12.0;

    /** Two primes that part the letters of neighbouring places and times. */
    private static final int PLACE_STEP = 7;

    private static final int TIME_STEP = 5;

    private NameDecoder() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the text for a moment of the reveal. Spaces stay, so the words keep their shape.
     *
     * @param name the name of the species in the player's language
     * @param seconds the seconds since the reveal began
     * @return the DNA letters and the locked letters; {@code name} itself when all are locked
     */
    public static String shown(String name, double seconds) {
        if (seconds >= DECODE_SECONDS) {
            return name;
        }
        double elapsed = Math.max(0.0, seconds);
        int letters = name.codePointCount(0, name.length());
        int locked = (int) (letters * elapsed / DECODE_SECONDS);
        int change = (int) (elapsed * CHANGES_PER_SECOND);
        StringBuilder text = new StringBuilder(name.length());
        int place = 0;
        for (int i = 0; i < name.length(); i = name.offsetByCodePoints(i, 1)) {
            int letter = name.codePointAt(i);
            if (place < locked || Character.isWhitespace(letter)) {
                text.appendCodePoint(letter);
            } else {
                int base = (place * PLACE_STEP + change * TIME_STEP + place * change) & 3;
                text.append(BASES.charAt(base));
            }
            place++;
        }
        return text.toString();
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/sequencer/screen/NameDecoderTest.java
package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The first reveal of a species name. */
class NameDecoderTest {
    private static final String NAME = "Tyrannosaurus Rex";

    @Test
    void theRevealStartsWithDnaLettersOnly() {
        String text = NameDecoder.shown(NAME, 0.0);
        assertTrue(text.matches("[ACGT]{13} [ACGT]{3}"), text);
        assertEquals(text, NameDecoder.shown(NAME, -1.0));
    }

    @Test
    void theLettersLockInFromLeftToRight() {
        String half = NameDecoder.shown(NAME, NameDecoder.DECODE_SECONDS / 2.0);
        assertTrue(half.startsWith("Tyrannos"), half);
        assertTrue(half.substring(8).matches("[ACGT]{5} [ACGT]{3}"), half);
    }

    @Test
    void theLettersThatAreNotLockedChange() {
        assertNotEquals(NameDecoder.shown(NAME, 0.0), NameDecoder.shown(NAME, 0.09));
    }

    @Test
    void theNameStandsAtTheEndAndMakesNoNewText() {
        assertSame(NAME, NameDecoder.shown(NAME, NameDecoder.DECODE_SECONDS));
    }

    @Test
    void aNameOutsideTheLatinLettersKeepsItsLength() {
        String name = "暴龙𠮷";
        String text = NameDecoder.shown(name, 0.0);
        assertEquals(3, text.length());
        assertSame(name, NameDecoder.shown(name, 2.0));
    }
}
```


**Where it is called**

```text
SequencePage.showGain (:912): lastDrive still holds the drive from before the run (:877)
    boolean first = lastDrive.speciesHundredths(gain.entry().entityType()) == 0;
    first: message "gui.projectnublar.sequencer.message.first" = "New species: %s"
           revealed = gain.entry(); revealedAt = now;

SpeciesRow.extract (:207), only for the revealed row and not with reduced motion
    graphics.text(font, NameDecoder.shown(name, nowSeconds - revealedAt), NAME_X, TEXT_Y, ...)
```

**Tests in game:** the second tube of the species shows the normal message. A drive that already holds the species shows none when it is put in.

**Lead decision:** the name in moving DNA letters is not in the approved mock-up. Recommended: yes. The bounded form is the new message alone.

---

## Small items with no design

| Item | Where | Row |
|---|---|---|
| The paleontologist buys a DNA tube of any species for 1 emerald, 8 a day (guess), so a surplus tube is worth something | F4.2 | LA57 |
| A dot on each sample slot in the open Sequencer screen when the drive in it still needs that species. Never on an unidentified tube. Tested on a slot change only | F1.4 polish | LA162, LA230 |
| The dart gun shows its darts as the vanilla item bar | F4.5 | LC79, LC123 |

**Lead decision:** may the paleontologist buy surplus DNA tubes? Recommended: yes.
