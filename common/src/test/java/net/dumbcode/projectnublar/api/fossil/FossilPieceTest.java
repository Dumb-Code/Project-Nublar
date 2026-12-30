package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FossilPieceTest {

    @Test
    void nineteenPieces() {
        assertEquals(19, FossilPiece.values().length);
    }

    @Test
    void onlyTheSkullsAreSpecial() {
        Set<FossilPiece> special = EnumSet.noneOf(FossilPiece.class);
        for (FossilPiece piece : FossilPiece.values()) {
            if (piece.special()) {
                special.add(piece);
            }
        }
        assertEquals(Set.of(FossilPiece.TYRANNOSAURUS_SKULL, FossilPiece.VELOCIRAPTOR_SKULL,
                FossilPiece.GALLIMIMUS_SKULL, FossilPiece.DILOPHOSAURUS_SKULL,
                FossilPiece.TRICERATOPS_SKULL, FossilPiece.BRACHIOSAURUS_SKULL,
                FossilPiece.PARASAUROLOPHUS_SKULL), special);
    }

    @Test
    void byNameReadsTheSavedNames() {
        assertSame(FossilPiece.TYRANNOSAURUS_SKULL, FossilPiece.byName("tyrannosaurus_skull"));
        for (FossilPiece piece : FossilPiece.values()) {
            assertSame(piece, FossilPiece.byName(piece.getSerializedName()));
        }
        assertNull(FossilPiece.byName("rex_skull"));
    }
}
