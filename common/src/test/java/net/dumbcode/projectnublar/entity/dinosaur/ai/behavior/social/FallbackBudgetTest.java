package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.world.SearchAdmission;
import org.junit.jupiter.api.Test;

/** The gates of a herd: how many members may search a path in one tick, and in what order. */
class FallbackBudgetTest {
    private static final UUID A = new UUID(0L, 1L);
    private static final UUID B = new UUID(0L, 2L);
    private static final UUID C = new UUID(0L, 3L);
    private static final UUID D = new UUID(0L, 4L);
    private static final UUID E = new UUID(0L, 5L);
    private static final UUID F = new UUID(0L, 6L);

    private final FallbackBudget budget = new FallbackBudget();

    /** A member of a small species asks for a fallback path. */
    private boolean asksFallback(UUID member, long gameTime) {
        return SearchAdmission.admitAll(member, gameTime, this.budget.gates(false, true));
    }

    /** A member of a large species asks for a walk of its own, such as a leg or a walk to water. */
    private boolean largeAsksWalk(UUID member, long gameTime) {
        return SearchAdmission.admitAll(member, gameTime, this.budget.gates(true, false));
    }

    private boolean largeAsksFallback(UUID member, long gameTime) {
        return SearchAdmission.admitAll(member, gameTime, this.budget.gates(true, true));
    }

    @Test
    void grantsAtMostTwoPerTick() {
        assertTrue(asksFallback(A, 10));
        assertTrue(asksFallback(B, 10));
        assertFalse(asksFallback(C, 10));
    }

    @Test
    void waitingMemberIsServedNextTick() {
        asksFallback(A, 10);
        asksFallback(B, 10);
        asksFallback(C, 10);
        assertFalse(asksFallback(A, 11), "A is on cooldown");
        assertTrue(asksFallback(C, 11));
    }

    @Test
    void cooldownBlocksAnotherGrantFor60Ticks() {
        assertTrue(asksFallback(A, 0));
        assertFalse(asksFallback(A, 59));
        assertTrue(asksFallback(A, 60));
    }

    @Test
    void aHeldPathRestartsTheCooldown() {
        // Playtest 2 fix P8a: the member must not get the path that the guard held again at once.
        assertTrue(asksFallback(A, 0));
        this.budget.holdEnded(A, 30);
        assertFalse(asksFallback(A, 60));
        assertFalse(asksFallback(A, 89));
        assertTrue(asksFallback(A, 90));
        // The leader's own walk can be held too: a member with no grant before waits the same time.
        this.budget.holdEnded(B, 100);
        assertFalse(asksFallback(B, 159));
        assertTrue(asksFallback(B, 160));
    }

    @Test
    void aMemberThatHasNotAskedForTwentyOneTicksDoesNotBlockOthers() {
        asksFallback(A, 10);
        asksFallback(B, 10);
        assertFalse(asksFallback(C, 10));
        // C never asks again.
        assertTrue(asksFallback(D, 31));
        assertTrue(asksFallback(E, 31));
        assertFalse(asksFallback(F, 31));
    }

    @Test
    void aMemberWithGapsOfTwentyTicksBetweenAsksStillGetsItsPath() {
        asksFallback(A, 10);
        asksFallback(B, 10);
        assertFalse(asksFallback(C, 10));
        // Others ask first in the tick of its next ask: one place is kept for it.
        assertTrue(asksFallback(D, 30));
        assertFalse(asksFallback(E, 30));
        assertTrue(asksFallback(C, 30));
    }

    @Test
    void forgottenMemberLosesItsCooldown() {
        assertTrue(asksFallback(A, 0));
        this.budget.forget(A);
        assertTrue(asksFallback(A, 1));
    }

    @Test
    void aForgottenMemberHoldsNoPlaceInALine() {
        largeAsksWalk(A, 10);
        assertFalse(largeAsksWalk(B, 10));
        this.budget.forget(B);
        assertTrue(largeAsksWalk(C, 11));
    }

    @Test
    void inAHerdOfALargeSpeciesOneSearchOfAnyKindRunsPerTick() {
        assertTrue(largeAsksWalk(A, 10));
        assertFalse(largeAsksFallback(B, 10));
        assertFalse(largeAsksWalk(C, 10));
        assertFalse(largeAsksWalk(A, 10), "a second search of the same member");

        // First asked, first served; a walk has no cooldown.
        assertFalse(largeAsksWalk(A, 11));
        assertTrue(largeAsksFallback(B, 11));
        assertTrue(largeAsksWalk(C, 12));
        assertTrue(largeAsksWalk(A, 13));
        // A fallback path keeps its own cooldown, and a member that waits for it blocks nobody.
        assertFalse(largeAsksFallback(B, 14));
        assertTrue(largeAsksWalk(C, 14));
        assertFalse(largeAsksFallback(B, 70));
        assertTrue(largeAsksFallback(B, 71));
    }

    @Test
    void aLargeMemberInsideItsSixtyTicksHoldsNoMateBack() {
        assertTrue(largeAsksFallback(B, 0));
        assertTrue(largeAsksWalk(A, 21));
        assertFalse(largeAsksFallback(B, 21));
        // B asks on in each tick, behind its mate and before it.
        assertTrue(largeAsksWalk(C, 22));
        assertFalse(largeAsksFallback(B, 22));
        assertFalse(largeAsksFallback(B, 23));
        assertTrue(largeAsksWalk(A, 23));
        assertTrue(largeAsksFallback(B, 60));
    }

    @Test
    void aSmallSpeciesHasNoLargeGate() {
        assertEquals(0, this.budget.gates(false, false).length);
        // The adult movement boxes of the Brachiosaurus and of the Tyrannosaurus, the next widest.
        assertTrue(FallbackBudget.isLargeSpecies(2.37));
        assertTrue(FallbackBudget.isLargeSpecies(2.0));
        assertFalse(FallbackBudget.isLargeSpecies(1.56));
    }

    @Test
    void aRefusedAskIsServedInALaterTick() {
        for (UUID member : new UUID[] {A, B, C, D, E}) {
            asksFallback(member, 10);
        }
        // F comes later and asks first in each tick.
        assertFalse(asksFallback(F, 11));
        assertTrue(asksFallback(C, 11));
        assertTrue(asksFallback(D, 11));
        assertFalse(asksFallback(E, 11));
        assertTrue(asksFallback(F, 12));
        assertTrue(asksFallback(E, 12));
    }

    @Test
    void membersThatWaitAtTheHerdAndMembersThatWaitAtTheLevelAllGetTheirPath() {
        SearchAdmission level = new SearchAdmission(4, 0);
        SearchAdmission[] gates = {this.budget.gates(false, true)[0], level};
        UUID first = new UUID(0L, 7L);
        UUID second = new UUID(0L, 8L);
        for (int stranger = 0; stranger < 4; stranger++) {
            assertTrue(SearchAdmission.admitAll(new UUID(1L, stranger), 0, level));
        }
        for (UUID member : new UUID[] {first, second, A, B, C, D}) {
            assertFalse(SearchAdmission.admitAll(member, 0, gates), "the level is full");
        }
        assertTrue(SearchAdmission.admitAll(first, 1, gates));
        assertTrue(SearchAdmission.admitAll(second, 1, gates));
        for (UUID member : new UUID[] {E, F}) {
            assertFalse(SearchAdmission.admitAll(member, 1, gates), "the herd is full");
        }

        // Each asks in every second tick, those of the level and those of the herd by turns.
        List<UUID> evenTicks = new ArrayList<>(List.of(A, B, C, D));
        List<UUID> oddTicks = new ArrayList<>(List.of(E, F));
        for (int tick = 2; tick <= 12; tick++) {
            long now = tick;
            List<UUID> asking = tick % 2 == 0 ? evenTicks : oddTicks;
            int before = asking.size();
            asking.removeIf(member -> SearchAdmission.admitAll(member, now, gates));
            assertTrue(before - asking.size() <= 2, "more than two paths in tick " + tick);
        }
        assertEquals(List.of(), evenTicks);
        assertEquals(List.of(), oddTicks);
    }

    @Test
    void aPlaceIsSpentOnlyWhenTheLevelHasOneToo() {
        SearchAdmission level = new SearchAdmission(1, 0);
        SearchAdmission[] gates = {this.budget.gates(true, false)[0], level};
        assertTrue(SearchAdmission.admitAll(D, 10, level), "a lone animal takes the level's place");
        assertFalse(SearchAdmission.admitAll(A, 10, gates));
        // The herd still has its place of this tick.
        assertTrue(largeAsksWalk(B, 10));

        // And the other way round: a member that its herd holds back takes no place of the level.
        assertTrue(largeAsksWalk(C, 40));
        assertFalse(SearchAdmission.admitAll(A, 40, gates));
        assertTrue(SearchAdmission.admitAll(D, 40, level));
    }
}
