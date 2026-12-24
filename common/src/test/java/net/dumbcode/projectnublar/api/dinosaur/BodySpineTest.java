package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** The sizes that the herd and the turn read from a {@link BodySpine}, with the shipped values. */
class BodySpineTest {
    private static final double DELTA = 1e-9;

    private static BodySpine shipped(String species) {
        return SpeciesDataCodecTest.shipped(species).body().orElseThrow().spine().orElseThrow();
    }

    @Test
    void theClearWidthIsTwiceTheFarthestTrunkEdge() {
        assertEquals(4.01, shipped("tyrannosaurus_rex").clearWidth(), DELTA);
        assertEquals(6.15, shipped("brachiosaurus").clearWidth(), DELTA);

        // The rear box reaches farther than the front one: 2 × (3 + 1).
        BodySpine longRear =
                new BodySpine(
                        2,
                        2,
                        4,
                        5,
                        1,
                        new BodySpine.TrunkBox(1, 2, 0, 1),
                        new BodySpine.TrunkBox(-3, 2, 0, 1));
        assertEquals(8, longRear.clearWidth(), DELTA);
    }

    @Test
    void theChestRulePitchIsTailReachPlusChestReach() {
        BodySpine gallimimus = shipped("gallimimus");
        assertEquals(4.18, gallimimus.chestRulePitch(gallimimus), DELTA);

        // A Gallimimus behind a Brachiosaurus, and the other way round: 7.51 + 1.23, 2.95 + 3.08.
        BodySpine brachiosaurus = shipped("brachiosaurus");
        assertEquals(8.74, gallimimus.chestRulePitch(brachiosaurus), DELTA);
        assertEquals(6.03, brachiosaurus.chestRulePitch(gallimimus), DELTA);
    }

    @Test
    void theTrunkLengthIsChestReachPlusHipReach() {
        assertEquals(5.55, shipped("brachiosaurus").trunkLength(), DELTA);
        assertEquals(1.63, shipped("gallimimus").trunkLength(), DELTA);
    }

    @Test
    void aSpeciesWithNoSpineGetsOneTrunkSquareOfItsBox() {
        BodySpine spine = BodySpine.ofBox(1.2, 2.6);

        BodySpine.TrunkBox square = new BodySpine.TrunkBox(0, 1.2, 0, 2.6);
        assertEquals(new BodySpine(0, 0, 0, 0, 0.6, square, square), spine);
        assertEquals(1.2, spine.clearWidth(), DELTA);
        assertEquals(0, spine.trunkLength(), DELTA);
        assertEquals(0, spine.chestRulePitch(spine), DELTA);
    }

    @Test
    void theFrontBoxIsTheFirstOfTheTrunkAndATrunkHasTwoBoxes() {
        BodySpine spine = shipped("triceratops");
        JsonObject json =
                BodySpine.CODEC.encodeStart(JsonOps.INSTANCE, spine).getOrThrow().getAsJsonObject();
        JsonArray trunk = json.getAsJsonArray("trunk");
        assertEquals(1.17, trunk.get(0).getAsJsonObject().get("ahead").getAsDouble(), DELTA);
        assertEquals(-0.51, trunk.get(1).getAsJsonObject().get("ahead").getAsDouble(), DELTA);
        assertEquals(spine, BodySpine.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());

        trunk.add(trunk.get(0).deepCopy());
        assertTrue(BodySpine.CODEC.parse(JsonOps.INSTANCE, json).error().isPresent(), "3 boxes");
        trunk.remove(2);
        trunk.remove(1);
        assertTrue(BodySpine.CODEC.parse(JsonOps.INSTANCE, json).error().isPresent(), "1 box");
    }
}
