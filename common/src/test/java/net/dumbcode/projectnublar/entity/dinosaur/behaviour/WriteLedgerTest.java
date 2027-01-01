package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.schedule.Activity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Who owns a slot after writes, new runs and releases. */
class WriteLedgerTest {
    private static final long NOW = 1200;

    private final WriteLedger ledger = new WriteLedger();

    /** What the ledger called, in order: "settle 1200" or "WALK value". */
    private final List<String> calls = new ArrayList<>();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aSecondWriterOfTheSameWalkObjectOwnsItAndTheFirstNoLonger() {
        Owner first = begun(Activity.IDLE, Kind.STROLL);
        Owner second = begun(Activity.IDLE, Kind.NEED_WALK);
        BlockPos walk = new BlockPos(1, 2, 3);

        this.ledger.write(Slot.WALK, first, walk);
        assertTrue(this.ledger.owns(Slot.WALK, first, walk));

        this.ledger.write(Slot.WALK, second, walk);
        assertTrue(this.ledger.owns(Slot.WALK, second, walk));
        assertFalse(this.ledger.owns(Slot.WALK, first, walk));
        assertSame(second, this.ledger.ownerOf(Slot.WALK, walk));
    }

    @Test
    void aSecondWriterOfTheSamePoseOwnsIt() {
        Owner bite = begun(Activity.FIGHT, Kind.FIGHT);
        Owner fenceBreak = begun(Activity.FIGHT, Kind.FIGHT);

        this.ledger.write(Slot.ATTACKING, bite, null);
        assertTrue(this.ledger.owns(Slot.ATTACKING, bite, null));

        this.ledger.write(Slot.ATTACKING, fenceBreak, null);
        assertTrue(this.ledger.owns(Slot.ATTACKING, fenceBreak, null));
        assertFalse(this.ledger.owns(Slot.ATTACKING, bite, null));
    }

    @Test
    void aForeignWriteOfAnEqualButOtherObjectIsNotOwned() {
        Owner owner = begun(Activity.IDLE, Kind.STROLL);
        BlockPos own = new BlockPos(1, 2, 3);
        BlockPos foreign = new BlockPos(1, 2, 3);
        assertEquals(own, foreign);
        assertNotSame(own, foreign);

        this.ledger.write(Slot.WALK, owner, own);

        assertTrue(this.ledger.owns(Slot.WALK, owner, own));
        assertFalse(this.ledger.owns(Slot.WALK, owner, foreign));
    }

    @Test
    void anOwnValueIsReleasedAndItsOwnerKnowsTheTime() {
        Owner owner = begun(Activity.IDLE, Kind.STROLL);
        BlockPos walk = new BlockPos(1, 2, 3);
        this.ledger.write(Slot.WALK, owner, walk);
        assertEquals(-1, owner.releasedAt());

        List<Object> released = new ArrayList<>();
        this.ledger.release(
                Activity.IDLE,
                NOW,
                (slot, value) -> {
                    assertEquals(Slot.WALK, slot);
                    released.add(value);
                });

        assertEquals(1, released.size());
        assertSame(walk, released.getFirst());
        assertEquals(NOW, owner.releasedAt());
        assertFalse(this.ledger.owns(Slot.WALK, owner, walk));
    }

    @Test
    void aRecordOutlivesTheNormalEndOfItsBehaviourAndGoesWhenItsActivityLeaves() {
        Owner owner = begun(Activity.IDLE, Kind.NEED_WALK);
        this.ledger.write(Slot.WALK, owner, "walk");

        // A normal end tells the ledger nothing. The next run does not own the walk, but the walk
        // still belongs to the behaviour, and so to its activity.
        owner.begin();
        assertSame(owner, this.ledger.ownerOf(Slot.WALK, "walk"));

        this.release(Activity.IDLE);
        assertEquals(List.of("WALK walk"), this.calls);
        assertNull(this.ledger.ownerOf(Slot.WALK, "walk"));
    }

    @Test
    void aRunNumber4DoesNotOwnASlotWrittenInRun5() {
        // The ledger knows an owner, not a number: each run is compared with the record of the
        // other one.
        Owner owner = new Owner(Activity.IDLE, Kind.STROLL);
        for (int run = 1; run <= 4; run++) {
            owner.begin();
        }
        this.ledger.write(Slot.WALK, owner, "walk");
        assertTrue(this.ledger.owns(Slot.WALK, owner, "walk"));

        owner.begin();
        assertFalse(this.ledger.owns(Slot.WALK, owner, "walk"));

        this.ledger.write(Slot.WALK, owner, "walk");
        assertTrue(this.ledger.owns(Slot.WALK, owner, "walk"));
    }

    @Test
    void beginClearsTheReleaseTime() {
        Owner owner = begun(Activity.IDLE, Kind.STROLL);
        this.ledger.write(Slot.WALK, owner, "walk");
        this.release(Activity.IDLE);
        assertEquals(NOW, owner.releasedAt());

        owner.begin();

        assertEquals(-1, owner.releasedAt());
    }

    @Test
    void aCoreOwnerIsNeverReleased() {
        Owner core = begun(Activity.CORE, Kind.BANK);
        Owner idle = begun(Activity.IDLE, Kind.STROLL);
        this.ledger.write(Slot.WALK, core, "walk");
        this.ledger.write(Slot.LOOK, idle, "look");

        this.release(Activity.CORE);
        this.release(Activity.IDLE);

        assertEquals(List.of("LOOK look"), this.calls);
        assertTrue(this.ledger.owns(Slot.WALK, core, "walk"));
        assertEquals(-1, core.releasedAt());
    }

    @Test
    void onlyTheRecordsOfTheLeftActivityAreReleased() {
        Owner idle = begun(Activity.IDLE, Kind.STROLL);
        Owner fight = begun(Activity.FIGHT, Kind.FIGHT);
        this.ledger.write(Slot.WALK, fight, "walk");
        this.ledger.write(Slot.LOOK, idle, "look");
        this.ledger.write(Slot.ATTACKING, fight, null);

        this.release(Activity.IDLE);

        assertEquals(List.of("LOOK look"), this.calls);
        assertTrue(this.ledger.owns(Slot.WALK, fight, "walk"));
        assertTrue(this.ledger.owns(Slot.ATTACKING, fight, null));
        assertEquals(-1, fight.releasedAt());
    }

    @Test
    void ownerOfIsNullForAStaleRecord() {
        Owner owner = begun(Activity.IDLE, Kind.STROLL);
        this.ledger.write(Slot.WALK, owner, "walk");

        assertSame(owner, this.ledger.ownerOf(Slot.WALK, "walk"));
        assertNull(this.ledger.ownerOf(Slot.WALK, "another walk"));
        assertNull(this.ledger.ownerOf(Slot.WALK, null));

        BlockPos look = new BlockPos(1, 2, 3);
        this.ledger.write(Slot.LOOK, owner, look);
        assertSame(owner, this.ledger.ownerOf(Slot.LOOK, look));
        assertNull(this.ledger.ownerOf(Slot.LOOK, new BlockPos(1, 2, 3)));
    }

    @Test
    void theSettleOfAnOwnerRunsOnceAndBeforeItsFirstRecordIsReleased() {
        Owner drink = new Owner(Activity.IDLE, Kind.MEAL, now -> this.calls.add("settle " + now));
        Owner otherHome =
                new Owner(Activity.FIGHT, Kind.MEAL, now -> this.calls.add("other " + now));
        drink.begin();
        otherHome.begin();
        this.ledger.write(Slot.LOOK, drink, "look");
        this.ledger.write(Slot.DRINKING, drink, null);
        this.ledger.write(Slot.EATING, otherHome, null);

        this.release(Activity.IDLE);

        assertEquals(List.of("settle 1200", "LOOK look", "DRINKING null"), this.calls);
    }

    @Test
    void aSlotThatASettleWritesIsReleasedToo() {
        // The look comes before the eating pose, so a single pass has left it behind by then.
        Owner[] meal = new Owner[1];
        meal[0] =
                new Owner(
                        Activity.IDLE,
                        Kind.MEAL,
                        now -> this.ledger.write(Slot.LOOK, meal[0], "next plant"));
        meal[0].begin();
        this.ledger.write(Slot.EATING, meal[0], null);

        this.release(Activity.IDLE);

        assertEquals(List.of("LOOK next plant", "EATING null"), this.calls);
        assertNull(this.ledger.ownerOf(Slot.LOOK, "next plant"));
        assertFalse(this.ledger.owns(Slot.EATING, meal[0], null));
        assertEquals(NOW, meal[0].releasedAt());
    }

    private static Owner begun(Activity home, Kind kind) {
        Owner owner = new Owner(home, kind);
        owner.begin();
        return owner;
    }

    private void release(Activity left) {
        this.ledger.release(left, NOW, (slot, value) -> this.calls.add(slot + " " + value));
    }
}
