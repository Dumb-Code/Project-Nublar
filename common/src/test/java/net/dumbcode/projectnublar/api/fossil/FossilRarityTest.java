package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import org.junit.jupiter.api.Test;

class FossilRarityTest {
    @Test
    void theCardExampleIsAbout1In200() {
        double odds = 1 / FossilRarity.rarity(1, 1, 1, FossilRarity.share(25, 250),
                FossilRarity.share(4, 79));
        assertTrue(odds > 190 && odds < 205);
    }

    @Test
    void aPristineSkullWithTheShippedSets() throws IOException {
        var expected = Map.of("tyrannosaurus_rex", 272.6, "velociraptor", 205.4,
                "triceratops", 173.8);
        for (var species : expected.entrySet()) {
            FossilSet set = ShippedFossilSetsTest.set(Constants.modLoc(species.getKey()));
            var skull = set.pieces().stream().filter(piece -> piece.piece().endsWith("_skull"))
                    .findFirst().orElseThrow();
            double chance = FossilRarity.rarity(1, 1, 1,
                    FossilRarity.share(skull.weight(), set.totalWeight()),
                    FossilRarity.share(4, 40 + 20 + 15 + 4));
            assertEquals(species.getValue(), 1 / chance, 0.5, species.getKey());
        }
    }

    @Test
    void sharesOfAGroupSumTo1() {
        assertEquals(1, FossilRarity.share(1, 4) + FossilRarity.share(3, 4), 1e-12);
        assertEquals(0.012, FossilRarity.rarity(0.5, 2, 0.3, 0.2, 0.2), 1e-12);
    }

    @Test
    void aZeroTotalGivesAZeroShare() {
        assertEquals(0, FossilRarity.share(1, 0), 0);
        assertEquals(0, FossilRarity.share(1, -1), 0);
    }

    @Test
    void equalSpeciesShare() {
        assertEquals(1.0 / 3, FossilRarity.speciesShare(3), 1e-12);
        assertEquals(0, FossilRarity.speciesShare(0), 0);
    }

    @Test
    void veinChance() {
        assertEquals(0.75, FossilRarity.veinChance(2.95, 2.95, 75), 1e-12);
        assertEquals(0.1424, FossilRarity.veinChance(2.8, 2.95, 15), 0.0001);
        assertEquals(0, FossilRarity.veinChance(2.95, 0, 75), 0);
        assertEquals(1, FossilRarity.veinChance(2, 1, 100), 0);
        assertEquals(0, FossilRarity.veinChance(1, 2, -1), 0);
    }

    @Test
    void wholeAttempts() {
        assertEquals(1, FossilRarity.wholeAttempts(0.59, 0.5));
        assertEquals(0, FossilRarity.wholeAttempts(0.59, 0.59));
        assertEquals(0, FossilRarity.wholeAttempts(0.59, 0.6));
        assertEquals(3, FossilRarity.wholeAttempts(2.3, 0.2));
        assertEquals(2, FossilRarity.wholeAttempts(2.3, 0.4));
        assertEquals(0, FossilRarity.wholeAttempts(0, 0));
        assertEquals(0, FossilRarity.wholeAttempts(0, Math.nextDown(1.0)));
    }
}
