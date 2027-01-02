package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.RawAnimation;
import com.geckolib.cache.animation.BakedAnimations;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimationChoiceTest {
    private static final int NO_ACT = AnimationChoice.NO_ACT;
    private static final int IDLE_ENTRY = AnimationChoice.IDLE.entryTicks();

    /** The Gallimimus file (assets/projectnublar/geckolib/animations/entity/gallimimus.animation.json). */
    private static final Set<String> GALLIMIMUS = Set.of("move.walk", "run", "swim", "attack1", "attack2", "calling",
            "misc.idle", "rest", "restidle", "lookright", "lookleft", "sentry", "sniffair", "flinch", "startled");

    @Test
    void availableIndicesKeepCandidateOrderAndSkipMissingNames() {
        int[] run = AnimationChoice.RUN.availableIndices(Set.of("Sprint")::contains);
        assertEquals(1, run.length);
        assertEquals("Sprint", AnimationChoice.RUN.name(run[0]));
        int[] both = AnimationChoice.RUN.availableIndices(Set.of("Sprint", "run")::contains);
        assertEquals(2, both.length);
        assertEquals("run", AnimationChoice.RUN.name(both[0]), "the first candidate the species has comes first");
    }

    @Test
    void triceratopsSprintWithATrailingSpaceIsACandidate() {
        // triceratops.animation.json names its run "Sprint " (trailing space).
        int[] run = AnimationChoice.RUN.availableIndices(Set.of("Sprint ")::contains);
        assertEquals(1, run.length);
    }

    @Test
    void aRoarUsesTheGallimimusCallingAnimation() {
        int[] roar = AnimationChoice.ROAR.availableIndices(GALLIMIMUS::contains);
        assertEquals("calling", AnimationChoice.ROAR.name(roar[0]));
        int[] other = AnimationChoice.ROAR.availableIndices(Set.of("call", "call2")::contains);
        assertEquals("call", AnimationChoice.ROAR.name(other[0]));
    }

    @Test
    void noneAvailableFallsBackToIdleForEatDrinkAndGetUp() {
        for (AnimationChoice choice : new AnimationChoice[]{AnimationChoice.EAT, AnimationChoice.DRINK, AnimationChoice.GET_UP}) {
            assertEquals(0, choice.availableIndices(GALLIMIMUS::contains).length, choice + " is not in the Gallimimus file");
            assertSame(AnimationChoice.IDLE, AnimationChoice.resolve(choice, false), choice + " falls back to idle");
            assertSame(choice, AnimationChoice.resolve(choice, true), choice + " plays itself when present");
        }
    }

    @Test
    void deadWithoutADeadAnimationPlaysNothing() {
        // Controller ruling (P10 addendum): a corpse does not play idles; the controller stops (base pose).
        assertEquals(0, AnimationChoice.DEAD.availableIndices(GALLIMIMUS::contains).length);
        assertNull(AnimationChoice.resolve(AnimationChoice.DEAD, false));
        assertSame(AnimationChoice.DEAD, AnimationChoice.resolve(AnimationChoice.DEAD, true));
    }

    @Test
    void lengthIsTheFirstAvailableCandidateInTicksRoundedUp() {
        // Seconds from the files: gallimimus calling 2.625 s, dilophosaurus call 2.5 s.
        Map<String, Double> gallimimus = Map.of("calling", 2.625D, "startled", 3.7083D, "flinch", 1.2083D);
        assertEquals(53, AnimationChoice.ROAR.lengthTicks(gallimimus));
        assertEquals(75, AnimationChoice.STARTLED.lengthTicks(gallimimus));
        assertEquals(25, AnimationChoice.FLINCH.lengthTicks(gallimimus));
        assertEquals(50, AnimationChoice.ROAR.lengthTicks(Map.of("call", 2.5D, "call2", 1.75D)));
        assertEquals(AnimationChoice.LENGTH_NOT_DEFINED, AnimationChoice.STARTLED.lengthTicks(Map.of("calling", 2.625D)));
        assertEquals(AnimationChoice.LENGTH_UNKNOWN, AnimationChoice.ROAR.lengthTicks(Map.of("calling", Double.NaN)),
                "present without animation_length: unknown");
    }

    @Test
    void aLengthFromGeckoLibGivesTheTicksOfTheFile() {
        // GeckoLib reads a length as a float: 1.2 becomes 1.2000000477.
        assertEquals(24, AnimationChoice.ticks(1.2F));
        assertEquals(24, AnimationChoice.ticks(1.2D));
        assertEquals(25, AnimationChoice.ticks(1.21F), "rounded up");
        // Its length of a clip with no length and no keyframe.
        assertEquals(AnimationChoice.LENGTH_UNKNOWN, AnimationChoice.ticks(Double.MAX_VALUE));
    }

    @Test
    void flinchLastsTheConfiguredValueOrTheAnimationLength() {
        assertEquals(39, AnimationChoice.flinchTicks(39, 18), "a positive species value is kept");
        assertEquals(25, AnimationChoice.flinchTicks(0, 25), "0: the flinch animation's length");
        assertEquals(AnimationChoice.FLINCH_FALLBACK_TICKS, AnimationChoice.flinchTicks(0, AnimationChoice.LENGTH_UNKNOWN),
                "file not readable: the fallback");
        assertEquals(0, AnimationChoice.flinchTicks(0, AnimationChoice.LENGTH_NOT_DEFINED), "no flinch animation: as before");
    }

    @Test
    void runFallsBackToWalkAndOtherStatesStop() {
        assertSame(AnimationChoice.WALK, AnimationChoice.resolve(AnimationChoice.RUN, false));
        assertNull(AnimationChoice.resolve(AnimationChoice.WALK, false));
        assertNull(AnimationChoice.resolve(AnimationChoice.ATTACK, false));
        assertNull(AnimationChoice.resolve(AnimationChoice.STARTLED, false));
        assertNull(AnimationChoice.resolve(AnimationChoice.IDLE, false), "idle has no fallback of its own");
    }

    @Test
    void anActComesOnlyFromAvailableNamesAndIsNeverTheMainIdle() {
        int[] idle = AnimationChoice.IDLE.availableIndices(GALLIMIMUS::contains);
        assertEquals(4, idle.length, "misc.idle, sniffair, lookleft, lookright");
        for (int i = 0; i < 1000; i++) {
            int act =
                    AnimationChoice.pickIdle(
                            idle, IdleHabits.DEFAULT, NO_ACT, NO_ACT, i / 1000D);
            assertTrue(
                    Set.of("sniffair", "lookleft", "lookright")
                            .contains(AnimationChoice.IDLE.name(act)),
                    "act " + act);
        }
    }

    /**
     * One pick takes a look three times as often as the sniff, and never an act that the model
     * lacks. These weights do not show on a Gallimimus in the game: it has only these three acts,
     * and none of its last two comes again, so they follow each other in a fixed order.
     */
    @Test
    void theActsComeByTheirWeights() {
        int[] idle = AnimationChoice.IDLE.availableIndices(GALLIMIMUS::contains);
        IdleHabits habits =
                new IdleHabits(
                        new InclusiveRange<>(100, 200),
                        Map.of("lookleft", 3, "lookright", 3, "yawn", 9));
        Map<String, Integer> counts = new TreeMap<>();
        Map<String, Integer> afterALook = new TreeMap<>();
        for (int i = 0; i < 700; i++) {
            double roll = (i + 0.5D) / 700;
            int act = AnimationChoice.pickIdle(idle, habits, NO_ACT, NO_ACT, roll);
            counts.merge(AnimationChoice.IDLE.name(act), 1, Integer::sum);
            int next = AnimationChoice.pickIdle(idle, habits, idle[2], NO_ACT, roll);
            afterALook.merge(AnimationChoice.IDLE.name(next), 1, Integer::sum);
        }
        assertEquals(Map.of("lookleft", 300, "lookright", 300, "sniffair", 100), counts);
        assertEquals(Map.of("lookright", 525, "sniffair", 175), afterALook);
    }

    /** Only the server lets an animal call to its own kind. */
    @Test
    void theClientPickNeverTakesASpeakClip() {
        Set<String> calls = Set.of("speak", "speak_2", "speak2");
        int[] callsAlone = AnimationChoice.IDLE.availableIndices(calls::contains);
        assertEquals(calls.size(), callsAlone.length, "each one is a clip of the list");
        int[] withASniff =
                AnimationChoice.IDLE.availableIndices(
                        name -> calls.contains(name) || name.equals("sniffair"));
        // The species gives them a weight, and the server has the last word.
        IdleHabits habits =
                new IdleHabits(new InclusiveRange<>(100, 200), Map.of("speak", 100));
        for (int i = 0; i < 100; i++) {
            double roll = i / 100D;
            assertEquals(
                    NO_ACT,
                    AnimationChoice.pickIdle(callsAlone, habits, NO_ACT, NO_ACT, roll));
            int act = AnimationChoice.pickIdle(withASniff, habits, NO_ACT, NO_ACT, roll);
            assertEquals("sniffair", AnimationChoice.IDLE.name(act));
        }
    }

    /** {@code ModelClips} knows the act on two legs by its place, the last one. */
    @Test
    void theRisingActIsStillTheLastNameOfTheIdleList() throws IOException {
        assertEquals(
                AnimationChoice.RISE,
                AnimationChoice.IDLE.name(AnimationChoice.IDLE.size() - 1));

        BakedAnimations file = MissingClipPoseTest.load("parasaurolophus");
        ModelClips clips =
                ModelClips.of(
                        null,
                        Constants.modLoc("parasaurolophus"),
                        new ModelClips.Files() {
                            @Override
                            public int[] available(Identifier model, AnimationChoice choice) {
                                return choice.availableIndices(AnimationChoice.RISE::equals);
                            }

                            @Override
                            public BakedAnimations loaded(Identifier model) {
                                return file;
                            }
                        });
        IdleHabits habits = new IdleHabits(new InclusiveRange<>(10, 10), Map.of());
        RandomSource random = RandomSource.create(1);
        List<RawAnimation> played = new ArrayList<>();
        for (int now = 0; now < 400 && !played.contains(TwoLegs.DROP); now++) {
            RawAnimation clip = clips.idle(now, IDLE_ENTRY, habits, random);
            clips.play(clip);
            if (played.isEmpty() || played.getLast() != clip) {
                played.add(clip);
            }
        }
        assertEquals(
                List.of(ModelClips.STAND_STILL, TwoLegs.RISE, TwoLegs.LOOK, TwoLegs.DROP),
                played);
    }

    @Test
    void aRestWithNoClipFallsBackToTheLieDownClip() {
        assertSame(AnimationChoice.SIT, AnimationChoice.resolve(AnimationChoice.REST, false));
        assertSame(AnimationChoice.REST, AnimationChoice.resolve(AnimationChoice.REST, true));
        assertNull(AnimationChoice.resolve(AnimationChoice.SIT, false), "neither clip: the controller stops");
    }

    @Test
    void variantPickIsUniformOverAvailableAttacks() {
        int[] attacks = AnimationChoice.ATTACK.availableIndices(GALLIMIMUS::contains);
        assertEquals(2, attacks.length);
        assertEquals("attack1", AnimationChoice.ATTACK.name(AnimationChoice.ATTACK.pick(attacks, 0.25D)));
        assertEquals("attack2", AnimationChoice.ATTACK.name(AnimationChoice.ATTACK.pick(attacks, 0.75D)));
        assertEquals("attack2", AnimationChoice.ATTACK.name(AnimationChoice.ATTACK.pick(attacks, 0.999999D)));
    }

    @Test
    void candidateLengthIsThatNameOnly() {
        Map<String, Double> gallimimus = Map.of("misc.idle", Double.NaN, "sniffair", 7.88D, "lookleft", 2.375D);
        int[] idle = AnimationChoice.IDLE.availableIndices(Map.of("misc.idle", 0, "sniffair", 0, "lookleft", 0)::containsKey);
        assertEquals(AnimationChoice.LENGTH_UNKNOWN, AnimationChoice.IDLE.lengthTicks(gallimimus, idle[0]), "misc.idle: no length");
        assertEquals(158, AnimationChoice.IDLE.lengthTicks(gallimimus, idle[1]), "sniffair 7.88 s");
        assertEquals(48, AnimationChoice.IDLE.lengthTicks(gallimimus, idle[2]), "lookleft 2.375 s");
        assertEquals(AnimationChoice.LENGTH_NOT_DEFINED, AnimationChoice.IDLE.lengthTicks(Map.of(), idle[1]), "not in the file");
    }

    @Test
    void theBlendIsTheLongerOfTheTwoEntries() {
        Map<AnimationChoice, Integer> entries = new EnumMap<>(AnimationChoice.class);
        for (AnimationChoice choice : AnimationChoice.values()) {
            entries.put(choice, 5);
        }
        for (AnimationChoice far : List.of(AnimationChoice.DRINK, AnimationChoice.EAT,
                AnimationChoice.SIT, AnimationChoice.REST, AnimationChoice.GET_UP)) {
            entries.put(far, 10);
        }
        entries.put(AnimationChoice.FLINCH, 2);
        entries.put(AnimationChoice.ATTACK, 2);
        // The server's time for a fright and for a death does not know what the animal did before.
        Set<AnimationChoice> ownEntry =
                Set.of(
                        AnimationChoice.FLINCH,
                        AnimationChoice.ATTACK,
                        AnimationChoice.STARTLED,
                        AnimationChoice.DEAD);

        for (AnimationChoice to : AnimationChoice.values()) {
            int entry = entries.get(to);
            assertEquals(entry, to.entryTicks(), to.name());
            assertEquals(entry, AnimationChoice.blendTicks(null, to), "from nothing to " + to);
            for (AnimationChoice from : AnimationChoice.values()) {
                int expected = ownEntry.contains(to) ? entry : Math.max(entries.get(from), entry);
                assertEquals(expected, AnimationChoice.blendTicks(from, to), from + " to " + to);
            }
        }
    }

    /**
     * An idle that cuts the blend out of a drink still has 10 ticks: the head is not up yet. A hit
     * does not wait.
     */
    @Test
    void aClipThatCutsABlendTakesAsLongAsThatBlend() {
        assertEquals(
                10, AnimationChoice.blendTicks(IDLE_ENTRY, AnimationChoice.IDLE, 10));
        assertEquals(10, AnimationChoice.blendTicks(0, AnimationChoice.WALK, 10));
        assertEquals(5, AnimationChoice.blendTicks(IDLE_ENTRY, AnimationChoice.IDLE, 2));
        assertEquals(10, AnimationChoice.blendTicks(IDLE_ENTRY, AnimationChoice.EAT, 5));
        assertEquals(2, AnimationChoice.blendTicks(10, AnimationChoice.FLINCH, 10));
        assertEquals(5, AnimationChoice.blendTicks(10, AnimationChoice.STARTLED, 10));
    }

    /** Only the sniff at the ground takes the head as far down as a drink does. */
    @Test
    void theSniffAtTheGroundHasTheEntryOfADrink() {
        for (int act = 0; act < AnimationChoice.IDLE.size(); act++) {
            String name = AnimationChoice.IDLE.name(act);
            int expected = name.equals("sniffground") ? 10 : IDLE_ENTRY;
            assertEquals(expected, AnimationChoice.IDLE.entryTicks(act), name);
        }
        assertEquals(10, AnimationChoice.DRINK.entryTicks(0));
    }

    @Test
    void flinchPlaysOnceAndHolds() {
        // The flinch state outlasts the animation by a tick or two; a loop restarted the flinch just before it cleared.
        assertSame(AnimationChoice.Loop.HOLD, AnimationChoice.FLINCH.loop());
    }

    @Test
    void aFloatingAnimalPlaysOnlyTheMainIdle() {
        // The variants are made for land: one that sniffs the ground puts its eyes under water.
        assertTrue(AnimationChoice.mainIdleOnly(AnimationChoice.IDLE, true));
        assertTrue(AnimationChoice.mainIdleOnly(AnimationChoice.EAT, true), "an eat that falls back to the idle");
        assertFalse(AnimationChoice.mainIdleOnly(AnimationChoice.IDLE, false), "on land the variants play");
        assertFalse(AnimationChoice.mainIdleOnly(AnimationChoice.DRINK, false),
                "a drink that falls back to the idle keeps the variants");
    }

    @Test
    void aGetUpWithNoGetUpAnimationPlaysTheMainIdle() {
        // P13b item 2 (ruling 3c): the Gallimimus has no getup; it plays the main idle, not a look left/right.
        int[] getUp = AnimationChoice.GET_UP.availableIndices(GALLIMIMUS::contains);
        assertEquals(0, getUp.length);
        assertSame(AnimationChoice.IDLE, AnimationChoice.resolve(AnimationChoice.GET_UP, false));
        assertTrue(AnimationChoice.mainIdleOnly(AnimationChoice.GET_UP, false));
        // The main idle is the first idle candidate, and the Gallimimus has it.
        int[] idles = AnimationChoice.IDLE.availableIndices(GALLIMIMUS::contains);
        assertEquals("misc.idle", AnimationChoice.IDLE.name(idles[0]));
    }
}
