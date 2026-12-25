package net.dumbcode.projectnublar.client.renderer.bake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Slot;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** An animal goes on with its old skin while a new one waits, but never with another skin. */
class DrawnSkinTest {
    private final BakeCache cache = new BakeCache(1, 1, 1);
    private final DrawnSkin animal = new DrawnSkin();

    private static BakeKey key(int step) {
        return BakeKey.of(
                Identifier.fromNamespaceAndPath("projectnublar", "raptor"),
                List.of(),
                LookPart.PLAIN,
                step);
    }

    private Slot bake(int step, long frame) {
        assertNull(this.cache.slotOf(key(step), Room.PLAIN, frame));
        return this.cache.nextJob(frame).slot();
    }

    @Test
    void theOldSkinDrawsUntilTheNewOneIsReady() {
        assertNull(this.animal.drawAgain(this.cache, 1));
        Slot old = bake(1, 1);
        this.animal.draws(key(1), old, 2);

        this.animal.waitsFor(key(2));
        assertEquals(old, this.animal.drawAgain(this.cache, 3));
        assertEquals(3, this.animal.lastDrawnFrame());
        assertEquals(key(2), this.animal.waitingFor());

        Slot ready = new Slot(7, 9);
        this.animal.draws(key(2), ready, 4);
        assertEquals(key(2), this.animal.key());
        assertEquals(ready, this.animal.slot());
        assertNull(this.animal.waitingFor());
    }

    @Test
    void anOldSkinThatDrawsAgainKeepsItsSlot() {
        this.animal.draws(key(1), bake(1, 1), 1);
        this.animal.drawAgain(this.cache, 25);

        this.cache.slotOf(key(2), Room.PLAIN, 30);
        assertNull(this.cache.nextJob(30));
    }

    @Test
    void aSlotWithAnotherSkinNeverDrawsAgain() {
        this.animal.draws(key(1), bake(1, 1), 1);
        bake(2, 50);

        assertNull(this.animal.drawAgain(this.cache, 51));
        assertNull(this.animal.key());
        assertNull(this.animal.slot());
        assertEquals(1, this.animal.lastDrawnFrame());
    }

    @Test
    void anAnimalWhoseLookChangesBackWaitsForNothing() {
        this.animal.draws(key(1), bake(1, 1), 1);
        this.animal.waitsFor(key(2));

        this.animal.draws(key(1), this.animal.slot(), 2);
        assertEquals(key(2), this.animal.waitingFor(), "a fallback skin may draw meanwhile");
        this.animal.waitsFor(null);

        assertNull(this.animal.waitingFor());
        assertEquals(key(1), this.animal.key());
    }
}
