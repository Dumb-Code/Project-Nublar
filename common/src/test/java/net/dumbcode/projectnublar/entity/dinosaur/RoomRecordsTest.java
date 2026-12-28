package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests of how many measured grounds the records of a level keep. */
class RoomRecordsTest {
    private static final UUID ANIMAL = new UUID(0, 1);

    /** It has grown, or a gate closed behind it. A record that is dropped is stale. */
    @Test
    void anAnimalKeepsOnlyItsNewestGround() {
        RoomRecords records = new RoomRecords();
        RoomRecord first = put(records, ANIMAL, 0);
        RoomRecord second = put(records, ANIMAL, 1);
        RoomRecord other = put(records, new UUID(0, 2), 1);

        assertTrue(first.stale(), "the old ground");
        assertFalse(second.stale(), "the new ground");
        assertFalse(other.stale(), "the ground of another animal");
    }

    /** A new measure of the same ground gives the same record its new cells. */
    @Test
    void aSecondMeasureOfOneRecordDoesNotDropIt() {
        RoomRecords records = new RoomRecords();
        RoomRecord record = put(records, ANIMAL, 0);

        records.put(record);

        assertFalse(record.stale());
    }

    private static RoomRecord put(RoomRecords records, UUID animal, int bodyKey) {
        RoomRecord record = new RoomRecord(animal, bodyKey);
        record.take(new RoomRules.Fill(1, 1, 3), BlockFilter.VANILLA, 1, 0);
        records.put(record);
        return record;
    }
}
