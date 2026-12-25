package net.dumbcode.projectnublar.client.renderer.bake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Job;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Slot;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices.Reason;
import net.dumbcode.projectnublar.client.renderer.mask.PatchKind;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** Which skins are kept and which one bakes next, with frames that are plain numbers. */
class BakeCacheTest {
    private static final int SIZE = 32;
    private static final int CEILING = 128;
    private static final int UNCOLOURED = 16;

    private final List<Reason> notices = new ArrayList<>();
    private final BakeCache cache = new BakeCache(SIZE, CEILING, UNCOLOURED, this.notices::add);

    /** The number of the last frame that {@link #frame} ran. */
    private long frame;

    /** The time of the last {@link #freedIn}. */
    private long millis = 1_000;

    private static BakeKey key(String species, int colour) {
        Identifier model = Identifier.fromNamespaceAndPath("projectnublar", species);
        return BakeKey.of(
                model,
                List.of(new BakeLayer(model.withSuffix("/base.png"), colour, 1, BakeLayer.NO_MOVE)),
                LookPart.PLAIN,
                0);
    }

    /** The key of a look that draws a patch. */
    private static BakeKey piebald(String species, int colour) {
        BakeKey plain = key(species, colour);
        var patch = new LookPart.Patch(PatchKind.SPLASHES, colour, 6, 0.4, LookPart.Patch.FULL);
        var half = new LookPart.HalfPart(List.of("piebald"), 32, patch, null);
        return BakeKey.of(
                plain.model(), plain.layers(), new LookPart(1, null, false, half, null), 0);
    }

    private static List<BakeKey> keys(String species, int count) {
        List<BakeKey> keys = new ArrayList<>();
        for (int colour = 0; colour < count; colour++) {
            keys.add(key(species, colour));
        }
        return keys;
    }

    /** One frame in which every key is asked for in a room, with its job. */
    private Job frame(Room room, List<BakeKey> keys) {
        this.frame++;
        keys.forEach(key -> this.cache.slotOf(key, room, this.frame));
        return this.cache.nextJob(this.frame);
    }

    private void frames(int count, Room room, List<BakeKey> keys) {
        for (int i = 0; i < count; i++) {
            frame(room, keys);
        }
    }

    /** Asks for keys until each has its skin: one frame per key. */
    private void bakeAll(Room room, List<BakeKey> keys) {
        frames(keys.size(), room, keys);
        assertEquals(keys.size(), baked(room, keys));
    }

    private Slot bake(Room room, BakeKey key) {
        Job job = frame(room, List.of(key));
        assertNotNull(job);
        assertEquals(key, job.key());
        return job.slot();
    }

    private int baked(Room room, List<BakeKey> keys) {
        int baked = 0;
        for (BakeKey key : keys) {
            if (this.cache.slotOf(key, room, this.frame) != null) {
                baked++;
            }
        }
        return baked;
    }

    @Test
    void atMostOneJobPerFrameOverAllRooms() {
        this.cache.slotOf(key("plain", 0), Room.PLAIN, 1);
        this.cache.slotOf(key("priority", 0), Room.PRIORITY, 1);
        this.cache.slotOf(key("mixed", 0), Room.UNCOLOURED, 1);
        this.cache.slotOf(key("set", 0), Room.WHOLE_SET, 1);
        this.cache.slotOf(key("preview", 0), Room.PREVIEW, 1);

        List<Room> order = new ArrayList<>();
        for (long now = 1; now <= 5; now++) {
            Job job = this.cache.nextJob(now);
            assertNotNull(job);
            order.add(job.room());
            assertNull(this.cache.nextJob(now), "a second job in frame " + now);
        }

        assertEquals(
                List.of(Room.PREVIEW, Room.WHOLE_SET, Room.UNCOLOURED, Room.PRIORITY, Room.PLAIN),
                order);
        assertNull(this.cache.nextJob(6), "a frame with nothing to do");
    }

    @Test
    void aPreviewKeyGoesFirst() {
        this.cache.slotOf(key("a", 1), Room.WHOLE_SET, 1);
        this.cache.slotOf(key("a", 2), Room.PRIORITY, 1);
        this.cache.slotOf(key("a", 3), Room.PREVIEW, 1);

        assertEquals(key("a", 3), this.cache.nextJob(1).key());
    }

    @Test
    void aSlotThatGotAnotherKeyNoLongerHoldsTheOldOne() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        one.slotOf(key("a", 1), Room.PLAIN, 1);
        Slot first = one.nextJob(1).slot();
        assertTrue(one.holds(first, key("a", 1)));

        one.slotOf(key("a", 2), Room.PLAIN, 30);
        Slot second = one.nextJob(30).slot();

        assertEquals(first.index(), second.index());
        assertTrue(second.generation() > first.generation());
        assertFalse(one.holds(first, key("a", 1)));
        assertFalse(one.holds(first, key("a", 2)));
        assertFalse(one.holds(second, key("a", 1)));
        assertTrue(one.holds(second, key("a", 2)));
        assertFalse(one.stamp(first, key("a", 1), 31));
        assertEquals(key("a", 2), one.keyAt(first.index()));
        assertEquals(1, one.evictions());
    }

    @Test
    void anAnimalThatReturnsAfterItsSlotWasReusedGetsNoSlotUntilItsKeyIsBakedAgain() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        BakeKey away = key("a", 1);
        one.slotOf(away, Room.PLAIN, 1);
        Slot old = one.nextJob(1).slot();
        one.slotOf(key("a", 2), Room.PLAIN, 30);
        one.nextJob(30);

        assertFalse(one.holds(old, away));
        assertNull(one.slotOf(away, Room.PLAIN, 60));
        Slot again = one.nextJob(60).slot();

        assertEquals(again, one.slotOf(away, Room.PLAIN, 61));
        assertTrue(one.holds(again, away));
        assertFalse(one.holds(old, away), "the old generation of the same slot and key");
    }

    @Test
    void aForgottenSlotHoldsNothing() {
        Slot forgotten = bake(Room.PLAIN, key("a", 1));
        this.cache.forget(key("a", 1)::equals);
        assertFalse(this.cache.holds(forgotten, key("a", 1)));
        assertNull(this.cache.keyAt(forgotten.index()));

        Slot cleared = bake(Room.PLAIN, key("a", 1));
        assertEquals(forgotten.index(), cleared.index());
        assertNotEquals(forgotten.generation(), cleared.generation());
        this.cache.clear();
        assertFalse(this.cache.holds(cleared, key("a", 1)));
        assertNull(this.cache.slotOf(key("a", 1), Room.PLAIN, this.frame));
    }

    @Test
    void withThirtyTwoLiveEntriesAnUncolouredSkinStillGetsItsSlot() {
        List<BakeKey> herd = keys("herd", 33);
        frames(33, Room.PLAIN, herd);
        assertEquals(32, baked(Room.PLAIN, herd));

        this.cache.slotOf(key("fallback", 0), Room.UNCOLOURED, this.frame + 1);
        Job job = frame(Room.PLAIN, herd);

        assertEquals(key("fallback", 0), job.key());
        assertNotNull(this.cache.slotOf(key("fallback", 0), Room.UNCOLOURED, this.frame));
        assertEquals(32, baked(Room.PLAIN, herd));
    }

    @Test
    void theUncolouredRoomNeverTakesASlotOfTheOthers() {
        List<BakeKey> gone = keys("gone", 3);
        bakeAll(Room.PLAIN, gone);
        bakeAll(Room.WHOLE_SET, keys("set", 2));
        this.frame += 100;

        frames(17, Room.UNCOLOURED, keys("mixed", 17));

        assertEquals(16, this.cache.bakedIn(Room.UNCOLOURED));
        assertEquals(3, baked(Room.PLAIN, gone), "skins out of view that no plain key replaced");
        assertEquals(2, this.cache.bakedIn(Room.WHOLE_SET));
        assertEquals(0, this.cache.evictions());
    }

    @Test
    void aSeventeenthMixedUncolouredKeyWaitsWithOneNotice() {
        List<BakeKey> mixed = keys("mixed", 17);
        frames(40, Room.UNCOLOURED, mixed);

        assertNull(this.cache.slotOf(mixed.get(16), Room.UNCOLOURED, this.frame));
        assertEquals(16, baked(Room.UNCOLOURED, mixed));
        assertEquals(List.of(Reason.UNCOLOURED_SLOTS), this.notices);
    }

    @Test
    void withAllMixedSlotsInUseAWholeSetStillGetsItsSlot() {
        List<BakeKey> mixed = keys("mixed", 17);
        frames(17, Room.UNCOLOURED, mixed);

        this.cache.slotOf(key("set", 0), Room.WHOLE_SET, this.frame + 1);
        Job job = frame(Room.UNCOLOURED, mixed);

        assertEquals(key("set", 0), job.key());
        assertEquals(16, baked(Room.UNCOLOURED, mixed));
    }

    @Test
    void sixtySixWholeSetsInViewEachGetASlot() {
        List<BakeKey> sets = keys("set", 66);
        bakeAll(Room.WHOLE_SET, sets);

        Set<Integer> indices = new HashSet<>();
        for (BakeKey key : sets) {
            Slot slot = this.cache.slotOf(key, Room.WHOLE_SET, this.frame);
            assertTrue(this.cache.holds(slot, key));
            indices.add(slot.index());
        }
        assertEquals(66, indices.size());
        assertEquals(List.of(), this.notices);

        this.frame += 100;
        Slot later = bake(Room.WHOLE_SET, key("set", 66));
        assertTrue(indices.contains(later.index()), "a skin out of view gives its slot");
    }

    @Test
    void aRequestSpendsNoJobBeforeTheFrameIsAsked() {
        for (BakeKey key : keys("herd", 100)) {
            assertNull(this.cache.slotOf(key, Room.PLAIN, 1));
            assertNull(this.cache.slotOf(key, Room.PLAIN, 1), "a second request of one frame");
        }
        assertEquals(0, this.cache.bakedIn(Room.PLAIN));

        assertEquals(key("herd", 0), this.cache.nextJob(1).key());
    }

    @Test
    void aPreviewKeyAskedAfterAWorldKeyStillGetsTheJobOfTheFrame() {
        List<BakeKey> herd = keys("herd", 40);
        frames(3, Room.PLAIN, herd);

        this.frame++;
        herd.forEach(key -> this.cache.slotOf(key, Room.PLAIN, this.frame));
        this.cache.slotOf(key("preview", 0), Room.PREVIEW, this.frame);
        Job job = this.cache.nextJob(this.frame);

        assertEquals(key("preview", 0), job.key());
        assertEquals(this.cache.previewIndex(), job.slot().index());
        assertNull(this.cache.nextJob(this.frame));
    }

    @Test
    void thePreviewSlotIsReplacedInEachOfTwoHundredFrames() {
        Slot before = null;
        for (int colour = 0; colour < 200; colour++) {
            Slot slot = bake(Room.PREVIEW, key("preview", colour));
            assertEquals(144, slot.index());
            assertTrue(this.cache.holds(slot, key("preview", colour)));
            if (before != null) {
                assertFalse(this.cache.holds(before, key("preview", colour - 1)));
            }
            before = slot;
        }
        assertEquals(1, this.cache.bakedIn(Room.PREVIEW));
    }

    @Test
    void anOlderWaitingPreviewKeyIsDropped() {
        this.cache.slotOf(key("preview", 1), Room.PREVIEW, 1);
        this.cache.slotOf(key("preview", 2), Room.PREVIEW, 1);

        assertEquals(key("preview", 2), this.cache.nextJob(1).key());
        assertNull(this.cache.nextJob(2));

        this.cache.slotOf(key("preview", 3), Room.PREVIEW, 3);
        assertNotNull(this.cache.slotOf(key("preview", 2), Room.PREVIEW, 3));
        assertNull(this.cache.nextJob(3), "the newest preview has its skin already");
    }

    @Test
    void anEntryDrawnInTheLastTwentyFramesIsNeverEvicted() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        one.slotOf(key("a", 1), Room.PLAIN, 1);
        Slot slot = one.nextJob(1).slot();
        assertTrue(one.stamp(slot, key("a", 1), 100));

        for (long now = 101; now < 120; now++) {
            one.slotOf(key("a", 2), Room.PLAIN, now);
            assertNull(one.nextJob(now), "frame " + now);
        }
        one.slotOf(key("a", 2), Room.PLAIN, 120);
        assertEquals(key("a", 2), one.nextJob(120).key());
    }

    @Test
    void theEntryOutOfViewLongestGoesFirst() {
        List<BakeKey> gone = keys("gone", 32);
        bakeAll(Room.PLAIN, gone);
        this.frame += 5;
        this.cache.slotOf(gone.get(0), Room.PLAIN, this.frame);
        this.frame += 25;

        bake(Room.PLAIN, key("new", 0));

        assertEquals(1, this.cache.evictions());
        assertNotNull(this.cache.slotOf(gone.get(0), Room.PLAIN, this.frame));
    }

    @Test
    void aPriorityKeyBakesFirst() {
        this.cache.slotOf(key("plain", 0), Room.PLAIN, 1);
        this.cache.slotOf(key("plain", 1), Room.PLAIN, 1);
        this.cache.slotOf(key("edited", 0), Room.PRIORITY, 1);

        assertEquals(key("edited", 0), this.cache.nextJob(1).key());

        this.cache.slotOf(key("plain", 1), Room.PRIORITY, 2);
        assertEquals(key("plain", 1), this.cache.nextJob(2).key(), "plain, then also edited");
    }

    @Test
    void onePriorityKeyMoreThanTheCacheSizeGrowsTheCache() {
        List<BakeKey> edited = keys("edited", 33);
        bakeAll(Room.PRIORITY, edited);

        assertEquals(33, this.cache.bakedIn(Room.PRIORITY));
        assertEquals(0, this.cache.evictions());
        assertEquals(List.of(), this.notices);
    }

    @Test
    void aPriorityKeyTakesAPlainSkinOutOfViewBeforeTheCacheGrows() {
        bakeAll(Room.PLAIN, keys("gone", 32));
        this.frame += 100;

        bakeAll(Room.PRIORITY, keys("edited", 5));

        assertEquals(32, this.cache.bakedIn(Room.PRIORITY));
        assertEquals(5, this.cache.evictions());
    }

    @Test
    void aPlainSkinOutOfViewGoesBeforeAnOlderPrioritySkin() {
        List<BakeKey> edited = keys("edited", 10);
        bakeAll(Room.PRIORITY, edited);
        bakeAll(Room.PLAIN, keys("gone", 22));
        this.frame += 100;

        bake(Room.PLAIN, key("new", 0));
        bake(Room.PRIORITY, key("new", 1));

        assertEquals(2, this.cache.evictions());
        assertEquals(10, baked(Room.PRIORITY, edited));
    }

    @Test
    void atTheCeilingOneNoticeAndTheKeyWaits() {
        List<BakeKey> edited = keys("edited", 140);
        frames(200, Room.PRIORITY, edited);

        assertEquals(128, baked(Room.PRIORITY, edited));
        assertNull(this.cache.slotOf(edited.get(139), Room.PRIORITY, this.frame));
        assertEquals(List.of(Reason.BAKE_CEILING), this.notices);

        this.frame += 100;
        bake(Room.PRIORITY, key("later", 0));
        assertEquals(128, this.cache.bakedIn(Room.PRIORITY));
    }

    // Skins that give way in a full cache

    /** An animal that draws its last skin again while its new one is not ready. */
    private static final class Animal {
        private BakeKey look;
        private @Nullable BakeKey drawn;
        private @Nullable Slot slot;

        private Animal(BakeKey look) {
            this.look = look;
        }
    }

    /**
     * Draws an animal of PRIORITY in the frame that runs now, as the baker does. A whole set is
     * always ready to stand in for its look.
     *
     * @return whether it wears its own look
     */
    private static boolean draw(BakeCache cache, Animal animal, long now) {
        Slot own = cache.slotOf(animal.look, Room.PRIORITY, now);
        if (own != null) {
            animal.drawn = animal.look;
            animal.slot = own;
            return true;
        }
        if (animal.slot != null && !cache.givesWay(animal.slot, animal.drawn)) {
            cache.stamp(animal.slot, animal.drawn, now);
        }
        return false;
    }

    /** With one slot, the old skin of the only animal goes, but not before its last frame. */
    @Test
    void anAnimalWhoseLookChangesInAFullCacheGetsItsNewSkin() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        Animal animal = new Animal(key("awake", 0));
        assertFalse(draw(one, animal, 1));
        one.nextJob(1);
        assertTrue(draw(one, animal, 2));
        assertNull(one.nextJob(2));

        animal.look = key("asleep", 0);
        assertFalse(draw(one, animal, 3), "the last frame of the old skin");
        assertNull(one.nextJob(3));
        for (long now = 4; now < 3 + BakeCache.KEPT_FRAMES; now++) {
            assertFalse(draw(one, animal, now));
            assertNull(one.nextJob(now), "the graphics card can still draw the slot");
        }
        long ready = 3 + BakeCache.KEPT_FRAMES;
        assertFalse(draw(one, animal, ready));
        assertEquals(key("asleep", 0), one.nextJob(ready).key());

        for (long now = ready + 1; now < ready + 100; now++) {
            assertTrue(draw(one, animal, now));
            assertNull(one.nextJob(now));
        }
        assertEquals(1, one.evictions());
        assertEquals(List.of(), this.notices);
    }

    @Test
    void aLookThatComesBackBeforeItsSkinWentHasItAtOnce() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        Animal animal = new Animal(key("awake", 0));
        draw(one, animal, 1);
        one.nextJob(1);
        draw(one, animal, 2);
        one.nextJob(2);
        Slot awake = animal.slot;

        for (long now = 3; now < 200; now++) {
            // It shuts its eyes for ten frames of each twenty.
            animal.look = key(now / 10 % 2 == 0 ? "awake" : "asleep", 0);
            assertEquals(now / 10 % 2 == 0, draw(one, animal, now));
            assertNull(one.nextJob(now), "no bake");
        }

        assertEquals(awake, animal.slot);
        assertEquals(0, one.evictions());
    }

    /** Two animals share a look, and one of them changes: the other one keeps its skin. */
    @Test
    void aSkinThatAnotherAnimalStillWearsStays() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        Animal first = new Animal(key("awake", 0));
        Animal second = new Animal(key("awake", 0));
        draw(one, first, 1);
        draw(one, second, 1);
        one.nextJob(1);

        for (long now = 2; now < 100; now++) {
            if (now == 10) {
                first.look = key("asleep", 0);
            }
            assertEquals(now < 10, draw(one, first, now));
            assertTrue(draw(one, second, now));
            assertNull(one.nextJob(now));
        }
        assertEquals(List.of(Reason.BAKE_CEILING), this.notices, "one place and two looks");

        // The second one leaves the view, so the look that waits gets the slot.
        for (long now = 100; now < 125; now++) {
            draw(one, first, now);
            one.nextJob(now);
        }
        assertTrue(draw(one, first, 125));
    }

    /** The old skin of a changed animal goes before the skin of a natural one. */
    @Test
    void aSkinThatIsNobodysLookGivesWayFirst() {
        BakeCache two = new BakeCache(2, 2, 1, this.notices::add);
        BakeKey natural = key("natural", 0);
        Animal animal = new Animal(key("awake", 0));
        for (long now = 1; now <= 3; now++) {
            two.slotOf(natural, Room.PLAIN, now);
            draw(two, animal, now);
            two.nextJob(now);
        }

        animal.look = key("asleep", 0);
        for (long now = 4; now < 40; now++) {
            assertNotNull(two.slotOf(natural, Room.PLAIN, now), "frame " + now);
            draw(two, animal, now);
            two.nextJob(now);
        }
        assertTrue(draw(two, animal, 40));
    }

    @Test
    void naturalAnimalsThatCameFirstGiveWayToEditedOnesAndDoNotAskTheirWayBack() {
        List<BakeKey> natural = keys("natural", 32);
        bakeAll(Room.PLAIN, natural);
        List<BakeKey> edited = keys("edited", 100);

        for (int i = 0; i < 150; i++) {
            natural.forEach(key -> this.cache.slotOf(key, Room.PLAIN, this.frame + 1));
            frame(Room.PRIORITY, edited);
        }

        assertEquals(100, baked(Room.PRIORITY, edited));
        assertEquals(28, baked(Room.PLAIN, natural));
        assertEquals(4, this.cache.evictions());
        for (int i = 0; i < 200; i++) {
            natural.forEach(key -> this.cache.slotOf(key, Room.PLAIN, this.frame + 1));
            assertNull(frame(Room.PRIORITY, edited), "a frame with no change");
        }
        assertEquals(28, baked(Room.PLAIN, natural));
        assertEquals(4, this.cache.evictions());
        assertEquals(List.of(), this.notices);

        // The edited herd leaves, and each natural animal has its skin again.
        frames(100, Room.PLAIN, natural);
        assertEquals(32, baked(Room.PLAIN, natural));
    }

    /** A patched look takes many frames on the other thread, and its place must stay for it. */
    @Test
    void anAnimalThatGaveItsSkinAwayDoesNotTakeTheSlotBackFromASlowLook() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        BakeKey natural = key("natural", 0);
        BakeKey patched = piebald("rare", 0);
        one.slotOf(natural, Room.PLAIN, 1);
        one.nextJob(1);

        List<BakeKey> jobs = new ArrayList<>();
        for (long now = 2; now < 100; now++) {
            one.slotOf(natural, Room.PLAIN, now);
            one.slotOf(patched, Room.PRIORITY, now);
            if (now == 70) {
                assertTrue(one.laid(patched, Room.PRIORITY));
            }
            Job job = one.nextJob(now);
            if (job != null) {
                jobs.add(job.key());
                assertEquals(now < 70, job.slot() == null);
            }
        }

        assertEquals(List.of(patched, patched), jobs, "its start and its slot");
        assertEquals(1, one.evictions());
    }

    /** The edited animal is gone before the skin went, so the natural one wears it again. */
    @Test
    void aSkinThatNeedNotGiveWayAnyMoreIsWornAgain() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        BakeKey natural = key("natural", 0);
        one.slotOf(natural, Room.PLAIN, 1);
        one.nextJob(1);
        Slot slot = one.slotOf(natural, Room.PLAIN, 2);
        one.slotOf(key("edited", 0), Room.PRIORITY, 2);
        one.nextJob(2);
        assertTrue(one.givesWay(slot, natural));
        assertNull(one.slotOf(natural, Room.PLAIN, 3));

        one.forget(key("edited", 0)::equals);
        assertNull(one.nextJob(3));

        assertEquals(slot, one.slotOf(natural, Room.PLAIN, 4));
        assertEquals(0, one.evictions());
    }

    @Test
    void aPriorityEntryInUseIsNeverEvictedForAPlainKey() {
        List<BakeKey> edited = keys("edited", 100);
        bakeAll(Room.PRIORITY, edited);
        List<BakeKey> walkIns = keys("plain", 50);

        for (int i = 0; i < 100; i++) {
            walkIns.forEach(key -> this.cache.slotOf(key, Room.PLAIN, this.frame + 1));
            assertNull(frame(Room.PRIORITY, edited));
        }

        assertEquals(100, baked(Room.PRIORITY, edited));
        assertEquals(0, this.cache.evictions());
    }

    @Test
    void afterAGrownHerdLeftTogetherPlainKeysHoldOnlyTheCacheSize() {
        bakeAll(Room.PRIORITY, keys("edited", 128));
        this.frame += 100;
        List<BakeKey> herd = keys("plain", 100);

        frames(150, Room.PLAIN, herd);

        assertEquals(32, this.cache.bakedIn(Room.PLAIN));
        assertEquals(32, baked(Room.PLAIN, herd));
        assertNewEditedAnimalsEachGetTheirSkin(herd);
    }

    @Test
    void whileAGrownHerdLeavesOneByOnePlainKeysHoldOnlyTheCacheSize() {
        List<BakeKey> edited = keys("edited", 128);
        bakeAll(Room.PRIORITY, edited);
        List<BakeKey> herd = keys("plain", 100);

        for (int left = 1; left <= 128; left++) {
            herd.forEach(key -> this.cache.slotOf(key, Room.PLAIN, this.frame + 1));
            List<BakeKey> inView = edited.subList(left, 128);
            frame(Room.PRIORITY, inView);
            assertEquals(inView.size(), baked(Room.PRIORITY, inView));
            // A plain skin only comes while the skins in view leave it a place in the size.
            int plain = this.cache.bakedIn(Room.PLAIN) > 32 ? 0 : 32;
            assertTrue(baked(Room.PLAIN, herd) <= plain, left + " animals have left");
        }
        frames(150, Room.PLAIN, herd);

        assertEquals(32, this.cache.bakedIn(Room.PLAIN));
        assertEquals(32, baked(Room.PLAIN, herd));
        assertNewEditedAnimalsEachGetTheirSkin(herd);
    }

    private void assertNewEditedAnimalsEachGetTheirSkin(List<BakeKey> herd) {
        List<BakeKey> edited = keys("new", 40);
        for (int i = 0; i < 40; i++) {
            herd.forEach(key -> this.cache.slotOf(key, Room.PLAIN, this.frame + 1));
            frame(Room.PRIORITY, edited);
        }
        assertEquals(40, baked(Room.PRIORITY, edited));
        assertEquals(32, baked(Room.PLAIN, herd));
        assertEquals(List.of(), this.notices);
    }

    @Test
    void aPlainKeyThatMustWaitEvictsNothing() {
        List<BakeKey> edited = keys("edited", 50);
        bakeAll(Room.PRIORITY, edited);
        List<BakeKey> inView = edited.subList(0, 32);
        frames(30, Room.PRIORITY, inView);

        this.cache.slotOf(key("plain", 0), Room.PLAIN, this.frame + 1);
        assertNull(frame(Room.PRIORITY, inView));
        assertEquals(50, this.cache.bakedIn(Room.PRIORITY));

        this.frame += 19;
        frames(1, Room.PRIORITY, inView.subList(0, 31));
        this.cache.slotOf(key("plain", 0), Room.PLAIN, this.frame + 1);
        assertNotNull(frame(Room.PRIORITY, inView.subList(0, 31)));
        assertEquals(32, this.cache.bakedIn(Room.PRIORITY));
        assertEquals(31, baked(Room.PRIORITY, inView.subList(0, 31)));
    }

    @Test
    void aQueuedKeyNotAskedForInTwentyFramesLeaves() {
        this.cache.slotOf(key("a", 1), Room.PLAIN, 1);
        this.cache.slotOf(key("a", 2), Room.PLAIN, 2);

        assertEquals(key("a", 2), this.cache.nextJob(21).key());
        assertNull(this.cache.nextJob(22));
    }

    @Test
    void oneHundredPlainKeysStayAtTheCacheSize() {
        List<BakeKey> herd = keys("herd", 100);
        frames(300, Room.PLAIN, herd);

        assertEquals(32, this.cache.bakedIn(Room.PLAIN));
        assertEquals(32, baked(Room.PLAIN, herd));
        assertEquals(0, this.cache.evictions(), "no skin in view gives way");
        assertEquals(List.of(), this.notices);
    }

    @Test
    void forgetDropsOnlyTheKeysOfOneSpecies() {
        Identifier changed = key("changed", 0).model();
        Slot gone = bake(Room.PLAIN, key("changed", 0));
        Slot goneSet = bake(Room.WHOLE_SET, key("changed", 1));
        Slot kept = bake(Room.PLAIN, key("other", 0));
        this.cache.slotOf(key("changed", 2), Room.PLAIN, this.frame);
        this.cache.slotOf(key("other", 2), Room.PLAIN, this.frame);

        this.cache.forget(key -> key.model().equals(changed));

        assertFalse(this.cache.holds(gone, key("changed", 0)));
        assertFalse(this.cache.holds(goneSet, key("changed", 1)));
        assertTrue(this.cache.holds(kept, key("other", 0)));
        this.frame++;
        assertEquals(key("other", 2), this.cache.nextJob(this.frame).key());
        this.frame++;
        assertNull(this.cache.nextJob(this.frame));
    }

    @Test
    void aLookWithAMaskTakesItsSlotOnlyWhenItIsLaid() {
        Slot before = bake(Room.PREVIEW, key("a", 1));
        BakeKey slow = piebald("a", 2);

        Job start = frame(Room.PREVIEW, List.of(slow));
        assertEquals(new Job(slow, Room.PREVIEW, null), start);
        assertNull(frame(Room.PREVIEW, List.of(slow)), "it starts one time");
        assertTrue(this.cache.holds(before, key("a", 1)), "the slot keeps what it has");
        assertNull(this.cache.slotOf(slow, Room.PREVIEW, this.frame));

        assertTrue(this.cache.laid(slow, Room.PREVIEW));
        Job upload = frame(Room.PREVIEW, List.of(slow));
        assertEquals(slow, upload.key());
        assertEquals(before.index(), upload.slot().index());
        assertFalse(this.cache.holds(before, key("a", 1)));
        assertTrue(this.cache.holds(upload.slot(), slow));
        assertFalse(this.cache.laid(slow, Room.PREVIEW), "nobody waits for it now");
    }

    @Test
    void grownLayersAndAChimeraNeedAMaskAndAnAlbinoDoesNot() {
        LookPart.HalfPart albino = new LookPart.HalfPart(List.of("albino"), 32, null, null);
        LookPart.HalfPart abundant =
                new LookPart.HalfPart(List.of("abundant"), 32, null, new LookPart.Growth(0.5, 1));
        var split = new LookPart.Split(PatchKind.SPLIT_ACROSS, 1, 0);
        var second = new LookPart.SecondPart(albino, List.of(), split, 0x8EDBEE, true);

        assertFalse(BakeCache.isSlow(withLook(albino, null)));
        assertTrue(BakeCache.isSlow(withLook(abundant, null)));
        assertTrue(BakeCache.isSlow(withLook(albino, second)));
    }

    private static BakeKey withLook(LookPart.HalfPart main, LookPart.SecondPart second) {
        BakeKey plain = key("a", 1);
        return BakeKey.of(
                plain.model(), plain.layers(), new LookPart(1, null, false, main, second), 0);
    }

    @Test
    void whileNoLookMayStartTheOtherKeysGoOn() {
        this.cache.slotOf(piebald("a", 1), Room.PRIORITY, 1);
        this.cache.slotOf(key("a", 2), Room.PRIORITY, 1);
        this.cache.slotOf(key("a", 3), Room.PLAIN, 1);

        assertEquals(key("a", 2), this.cache.nextJob(1, false).key());
        assertEquals(key("a", 3), this.cache.nextJob(2, false).key());
        assertNull(this.cache.nextJob(3, false));
        assertEquals(new Job(piebald("a", 1), Room.PRIORITY, null), this.cache.nextJob(4, true));
    }

    @Test
    void aStartedLookThatNobodyWaitsForIsNotTaken() {
        BakeKey slow = piebald("a", 1);
        BakeKey other = key("a", 2);

        frame(Room.PREVIEW, List.of(slow));
        this.cache.slotOf(other, Room.PREVIEW, this.frame);
        assertFalse(this.cache.laid(slow, Room.PREVIEW), "another preview replaced it");

        frame(Room.PRIORITY, List.of(slow));
        this.cache.forget(slow::equals);
        this.cache.slotOf(slow, Room.PRIORITY, this.frame);
        assertFalse(this.cache.laid(slow, Room.PRIORITY), "forgotten, then asked for again");
        assertFalse(this.cache.laid(other, Room.PLAIN), "never started");
    }

    @Test
    void aLookWithAMaskDoesNotStartWhileThereIsNoPlaceForIt() {
        BakeCache full = new BakeCache(1, 2, 1, this.notices::add);
        BakeKey slow = piebald("a", 9);
        for (long now = 1; now <= 5; now++) {
            full.slotOf(key("a", 1), Room.PRIORITY, now);
            full.slotOf(key("a", 2), Room.PRIORITY, now);
            full.slotOf(slow, Room.PRIORITY, now);
            Job job = full.nextJob(now);
            assertEquals(now <= 2, job != null, "frame " + now);
        }
        assertEquals(List.of(Reason.BAKE_CEILING), this.notices);

        full.slotOf(slow, Room.PRIORITY, 25);
        assertEquals(new Job(slow, Room.PRIORITY, null), full.nextJob(25), "both out of view");
        assertEquals(0, full.evictions(), "a start evicts nothing");

        // Both animals come back into view before the look is laid.
        full.slotOf(key("a", 1), Room.PRIORITY, 26);
        full.slotOf(key("a", 2), Room.PRIORITY, 26);
        full.slotOf(slow, Room.PRIORITY, 26);
        assertTrue(full.laid(slow, Room.PRIORITY));
        assertNull(full.nextJob(26));
        assertFalse(full.laid(slow, Room.PRIORITY), "its pixels go, and it starts again later");
        full.slotOf(slow, Room.PRIORITY, 60);
        assertEquals(new Job(slow, Room.PRIORITY, null), full.nextJob(60));
    }

    @Test
    void aReplacedPreviewThatIsBeingLaidStillGetsTheSlotUntilTheNewestOneIsThere() {
        BakeKey older = piebald("a", 1);
        BakeKey newest = piebald("a", 3);
        assertEquals(new Job(older, Room.PREVIEW, null), frame(Room.PREVIEW, List.of(older)));
        for (int i = 0; i < 30; i++) {
            this.frame++;
            this.cache.slotOf(piebald("a", 2), Room.PREVIEW, this.frame);
            this.cache.slotOf(newest, Room.PREVIEW, this.frame);
            assertNull(this.cache.nextJob(this.frame, false));
        }

        assertTrue(this.cache.laid(older, Room.PREVIEW), "it may take longer than 20 frames");
        this.cache.slotOf(newest, Room.PREVIEW, this.frame + 1);
        Job shown = this.cache.nextJob(++this.frame, false);
        assertEquals(older, shown.key());
        assertTrue(this.cache.holds(shown.slot(), older));
        assertFalse(this.cache.holds(shown.slot(), newest), "the slot tells the key that it has");

        assertEquals(new Job(newest, Room.PREVIEW, null), frame(Room.PREVIEW, List.of(newest)));
        assertTrue(this.cache.laid(newest, Room.PREVIEW));
        assertEquals(newest, frame(Room.PREVIEW, List.of(newest)).key());
        assertNull(frame(Room.PREVIEW, List.of(newest)), "the one between them never starts");
    }

    @Test
    void aPreviewThatIsReadyAtOnceDropsTheLookThatIsBeingLaid() {
        BakeKey slow = piebald("a", 1);
        frame(Room.PREVIEW, List.of(slow));

        assertEquals(key("a", 2), frame(Room.PREVIEW, List.of(key("a", 2))).key());

        assertFalse(this.cache.laid(slow, Room.PREVIEW), "a newer one is there");
    }

    @Test
    void aPreviewThatGoesBackToTheLookThatIsBeingLaidDropsTheNewerOne() {
        BakeKey slow = piebald("a", 1);
        frame(Room.PREVIEW, List.of(slow));
        this.frame++;
        this.cache.slotOf(piebald("a", 2), Room.PREVIEW, this.frame);
        this.cache.slotOf(slow, Room.PREVIEW, this.frame);

        assertFalse(this.cache.waits(piebald("a", 2)));
        assertTrue(this.cache.laid(slow, Room.PREVIEW));
        assertEquals(slow, frame(Room.PREVIEW, List.of(slow)).key());
    }

    @Test
    void aLookThatIsBeingLaidForAPreviewThatClosedIsNotTaken() {
        BakeKey slow = piebald("a", 1);
        frame(Room.PREVIEW, List.of(slow));
        frames(20, Room.PLAIN, List.of());

        assertFalse(this.cache.laid(slow, Room.PREVIEW));
    }

    // The textures of slots that nobody needs

    /** Runs some frames in which some animals are in view, and returns the slots to free. */
    private List<Integer> freedIn(int count, long millisPerFrame, List<BakeKey> inView) {
        List<Integer> freed = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            frame(Room.PRIORITY, inView);
            this.millis += millisPerFrame;
            int unused = this.cache.dropUnused(this.frame, this.millis);
            if (unused != BakeCache.NO_SLOT) {
                freed.add(unused);
            }
        }
        return freed;
    }

    @Test
    void aGrownHerdThatLeftGivesBackItsTexturesDownToTheCacheSize() {
        List<BakeKey> edited = keys("edited", 128);
        bakeAll(Room.PRIORITY, edited);
        List<Slot> slots =
                edited.stream()
                        .map(key -> this.cache.slotOf(key, Room.PRIORITY, this.frame))
                        .toList();
        assertEquals(List.of(), freedIn(1, 0, edited));

        // For 19 frames more they count as in view.
        assertEquals(List.of(), freedIn(19 + 599, 100, List.of()), "in the first 59.9 seconds");
        for (int i = 0; i < 96; i++) {
            assertEquals(1, freedIn(1, 100, List.of()).size(), "textures in frame " + i);
        }
        assertEquals(List.of(), freedIn(10_000, 100, List.of()), "at the size of the cache");

        assertEquals(32, this.cache.bakedIn(Room.PRIORITY));
        int held = 0;
        for (int i = 0; i < 128; i++) {
            held += this.cache.holds(slots.get(i), edited.get(i)) ? 1 : 0;
        }
        assertEquals(32, held, "an animal whose texture went asks again");
        assertEquals(0, this.cache.evictions(), "no skin went for another one");
    }

    /** A herd larger than the size of the cache stands in view, also over one very long frame. */
    @Test
    void aTextureThatAnAnimalStillDrawsIsNeverFreed() {
        List<BakeKey> edited = keys("edited", 40);
        bakeAll(Room.PRIORITY, edited);

        assertEquals(List.of(), freedIn(5_000, 200, edited), "a herd in view for long");
        assertEquals(List.of(), freedIn(1, 500_000, edited));
        assertEquals(List.of(), freedIn(1, 500_000, edited.subList(0, 35)));
        assertEquals(40, this.cache.bakedIn(Room.PRIORITY));
    }

    /**
     * 33 animals stand at the size of 32. A player looks away from one of them for 50 seconds, and
     * back for a moment, for an hour: no texture is freed and made again. When it is out of view
     * for 70 seconds each time, one texture goes each time, and never more.
     */
    @Test
    void aHerdAtTheEdgeOfTheSizeFreesAndMakesNoTextureInTurns() {
        List<BakeKey> edited = keys("edited", 33);
        bakeAll(Room.PRIORITY, edited);
        List<BakeKey> others = edited.subList(0, 32);

        for (int turn = 0; turn < 72; turn++) {
            assertEquals(List.of(), freedIn(500, 100, others), "turn " + turn);
            assertEquals(List.of(), freedIn(1, 100, edited), "turn " + turn);
            assertEquals(33, this.cache.bakedIn(Room.PRIORITY), "turn " + turn);
        }
        for (int turn = 0; turn < 10; turn++) {
            assertEquals(1, freedIn(700, 100, others).size(), "long turn " + turn);
            assertEquals(List.of(), freedIn(2, 100, edited), "long turn " + turn);
            assertEquals(33, this.cache.bakedIn(Room.PRIORITY), "long turn " + turn);
        }
    }

    /**
     * Nobody notes the times inside the size, so each minute starts when the cache gets over it.
     */
    @Test
    void aSkinOutOfViewForLongStaysAMinuteMoreWhenTheCacheGetsOverItsSize() {
        List<BakeKey> edited = keys("edited", 33);
        bakeAll(Room.PRIORITY, edited.subList(0, 32));
        assertEquals(List.of(), freedIn(10_000, 100, edited.subList(1, 32)), "inside the size");

        List<BakeKey> inView = edited.subList(1, 33);
        assertEquals(List.of(), freedIn(600, 100, inView), "in the first 59.9 seconds");
        assertEquals(List.of(0), freedIn(1, 100, inView));
    }

    /** One of 40 animals comes back after its texture went, while the others are in view. */
    @Test
    void aSkinThatIsMadeAgainWhileTheCacheIsOverItsSizeStays() {
        List<BakeKey> edited = keys("edited", 40);
        bakeAll(Room.PRIORITY, edited);
        assertEquals(List.of(39), freedIn(700, 100, edited.subList(0, 39)));
        assertEquals(39, this.cache.bakedIn(Room.PRIORITY));

        assertEquals(List.of(), freedIn(1, 100, edited), "the frame that makes it");
        assertNotNull(this.cache.slotOf(edited.get(39), Room.PRIORITY, this.frame));
        assertEquals(List.of(), freedIn(1_000, 100, edited));
        assertEquals(40, this.cache.bakedIn(Room.PRIORITY));
    }

    @Test
    void aSlotWithNoSkinIsFreedBeforeASkinThatIsOnlyOutOfView() {
        List<BakeKey> edited = keys("edited", 30);
        List<BakeKey> changed = keys("changed", 10);
        bakeAll(Room.PRIORITY, edited);
        bakeAll(Room.PRIORITY, changed);
        assertEquals(List.of(), freedIn(30, 100, changed), "the changed ones are drawn last");

        this.cache.forget(key -> key.model().getPath().equals("changed"));
        List<Integer> freed = freedIn(1_000, 100, List.of());

        assertEquals(Set.of(30, 31, 32, 33, 34, 35, 36, 37), Set.copyOf(freed));
        assertEquals(8, freed.size());
        assertEquals(30, this.cache.bakedIn(Room.PRIORITY), "the skins out of view stay");
    }

    @Test
    void theSkinOutOfViewLongestIsFreedFirst() {
        List<BakeKey> edited = keys("edited", 34);
        bakeAll(Room.PRIORITY, edited);
        freedIn(1, 0, edited);
        List<BakeKey> without = new ArrayList<>(edited);
        without.remove(20);
        freedIn(100, 100, without);
        without.remove(7);
        freedIn(100, 100, without);
        without.remove(3);

        assertEquals(List.of(20, 7), freedIn(2_000, 100, without));
        assertEquals(edited.get(3), this.cache.keyAt(3));
    }

    /** A new skin makes a texture only when no free slot has one. */
    @Test
    void aNewSkinTakesASlotThatStillHasItsTexture() {
        List<BakeKey> edited = keys("edited", 40);
        bakeAll(Room.PRIORITY, edited);
        List<Integer> freed = freedIn(700, 100, edited.subList(8, 40));
        assertEquals(Set.of(0, 1, 2, 3, 4, 5, 6, 7), Set.copyOf(freed));

        this.cache.forget(edited.get(35)::equals);

        assertEquals(35, bake(Room.PRIORITY, key("new", 0)).index());
        assertEquals(0, bake(Room.PRIORITY, key("new", 1)).index());
    }

    @Test
    void insideTheCacheSizeNoTextureIsFreed() {
        bakeAll(Room.PLAIN, keys("plain", 32));
        frames(16, Room.UNCOLOURED, keys("mixed", 16));
        frames(66, Room.WHOLE_SET, keys("set", 66));
        assertEquals(List.of(), freedIn(5_000, 1_000, List.of()));
        assertEquals(32, this.cache.bakedIn(Room.PLAIN));

        // A cleared cache has no texture, so its next skins count from the start.
        bakeAll(Room.PRIORITY, keys("edited", 60));
        this.cache.clear();
        bakeAll(Room.PRIORITY, keys("edited", 32));
        assertEquals(List.of(), freedIn(5_000, 1_000, List.of()));
    }

    @Test
    void aCacheOfAnotherSizeHoldsNoSlotOfTheOldOne() {
        BakeCache one = new BakeCache(1, 1, 1, this.notices::add);
        one.slotOf(key("a", 1), Room.PLAIN, 1);
        Slot old = one.nextJob(1).slot();
        one.slotOf(key("a", 2), Room.PLAIN, 30);
        one.nextJob(30);

        BakeCache two = one.resized(2, 2);
        for (int number = 1; number <= 2; number++) {
            two.slotOf(key("a", number), Room.PLAIN, 30 + number);
            Slot now = two.nextJob(30 + number).slot();
            assertTrue(two.holds(now, key("a", number)));
        }

        assertFalse(two.holds(old, key("a", 1)), "the same number, key and room");
        assertEquals(1, two.evictions(), "the count goes on");
        assertEquals(2, two.bakedIn(Room.PLAIN), "with the new size");
    }
}
