package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import org.junit.jupiter.api.Test;

/** Unit tests of how many measured grounds the records of a level keep. */
class RoomRecordsTest {
    /**
     * A Brachiosaurus has 6 body sizes from half grown to adult, and a closed gate cuts a pen in
     * two. A record that is pushed out is stale, and its reader has the ground measured again.
     */
    @Test
    void aHerdKeepsTheGroundOfSixBodySizesInTwoPartsOfItsPen() {
        RoomRecords records = new RoomRecords();
        DinoGroup herd = new DinoGroup(20);
        List<RoomRecord> kept = new ArrayList<>();
        for (int key = 0; key < 12; key++) {
            kept.add(put(records, herd, key));
        }
        kept.forEach(record -> assertFalse(record.stale(), "record " + record.bodyKey()));

        put(records, herd, 12);

        long dropped = kept.stream().filter(RoomRecord::stale).count();
        assertEquals(1, dropped, "the number has a limit");
    }

    private static RoomRecord put(RoomRecords records, DinoGroup herd, int bodyKey) {
        RoomRecord record = new RoomRecord(herd, bodyKey);
        record.take(new RoomRules.Fill(1, 1, 3), BlockFilter.VANILLA, 1, 0);
        records.put(record);
        return record;
    }
}
