package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class SpeciesPiecesTest {

    @Test
    void tableMatchesThePlan() {
        assertEquals(List.of("tyrannosaurus_rex", "velociraptor", "gallimimus", "dilophosaurus",
                "triceratops", "brachiosaurus", "parasaurolophus").stream().map(Constants::modLoc).toList(),
                SpeciesPieces.species());
        assertRow("tyrannosaurus_rex", "tyrannosaurus_skull", "bipedal_arm", "bipedal_leg",
                "neck", "ribcage", "tail", "tyrannosaurus_foot", "tyrannosaurus_hand",
                "tyrannosaurus_pelvis");
        assertRow("velociraptor", "velociraptor_skull", "bipedal_arm", "bipedal_claw_leg",
                "neck", "ribcage", "tail", "pelvis");
        assertRow("gallimimus", "gallimimus_skull", "bipedal_arm", "bipedal_leg",
                "neck", "ribcage", "tail", "pelvis");
        assertRow("dilophosaurus", "dilophosaurus_skull", "bipedal_arm", "bipedal_leg",
                "neck", "ribcage", "tail", "pelvis");
        assertRow("triceratops", "triceratops_skull", "quadruped_leg", "neck",
                "ribcage", "tail", "pelvis");
        assertRow("brachiosaurus", "brachiosaurus_skull", "quadruped_leg", "sauropod_neck",
                "ribcage", "tail", "pelvis");
        assertRow("parasaurolophus", "parasaurolophus_skull", "quadruped_leg", "neck",
                "ribcage", "tail", "pelvis");
    }

    private static void assertRow(String species, String... expected) {
        Identifier id = Constants.modLoc(species);
        List<FossilPiece> row = SpeciesPieces.of(id);
        assertEquals(List.of(expected), row.stream().map(FossilPiece::getSerializedName).toList());
        for (FossilPiece piece : row) {
            assertSame(piece, SpeciesPieces.blockPiece(id, piece.getSerializedName()));
        }
    }

    @Test
    void everySpeciesHasAPelvisANeckAndATail() {
        for (Identifier species : SpeciesPieces.species()) {
            List<FossilPiece> pieces = SpeciesPieces.of(species);
            assertTrue(pieces.contains(FossilPiece.PELVIS)
                    || pieces.contains(FossilPiece.TYRANNOSAURUS_PELVIS), species::toString);
            assertTrue(pieces.contains(FossilPiece.NECK)
                    || pieces.contains(FossilPiece.SAUROPOD_NECK), species::toString);
            assertTrue(pieces.contains(FossilPiece.TAIL), species::toString);
        }
    }

    @Test
    void onlyTheTyrannosaurusHasHandAndFoot() {
        for (Identifier species : SpeciesPieces.species()) {
            boolean tyrannosaurus = species.equals(Constants.modLoc("tyrannosaurus_rex"));
            List<FossilPiece> pieces = SpeciesPieces.of(species);
            assertEquals(tyrannosaurus, pieces.contains(FossilPiece.TYRANNOSAURUS_HAND));
            assertEquals(tyrannosaurus, pieces.contains(FossilPiece.TYRANNOSAURUS_FOOT));
        }
    }

    @Test
    void statesPerBlockMatchTheLayout() {
        assertEquals(List.of(324, 252, 252, 252, 216, 216, 216),
                SpeciesPieces.species().stream().map(SpeciesPieces::statesPerBlock).toList());
    }

    @Test
    void totalStatesIs5184() {
        assertEquals(5184, SpeciesPieces.totalStates());
    }

    @Test
    void aPieceWithoutABlockGivesNoPiece() {
        Identifier rex = Constants.modLoc("tyrannosaurus_rex");
        assertNull(SpeciesPieces.blockPiece(rex, "tyrannosaurus_tooth"));
        assertNull(SpeciesPieces.blockPiece(rex, "sauropod_neck"));
        assertNull(SpeciesPieces.blockPiece(Constants.modLoc("velociraptor"),
                "tyrannosaurus_skull"));
        Identifier unknown = Constants.modLoc("unknown");
        assertTrue(SpeciesPieces.of(unknown).isEmpty());
        assertNull(SpeciesPieces.blockPiece(unknown, "tail"));
    }
}
