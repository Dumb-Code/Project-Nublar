package net.dumbcode.projectnublar.api.fossil;

import static net.dumbcode.projectnublar.api.fossil.FossilPiece.BIPEDAL_ARM;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.BIPEDAL_CLAW_LEG;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.BIPEDAL_LEG;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.BRACHIOSAURUS_SKULL;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.DILOPHOSAURUS_SKULL;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.GALLIMIMUS_SKULL;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.NECK;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.PARASAUROLOPHUS_SKULL;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.PELVIS;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.QUADRUPED_LEG;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.RIBCAGE;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.SAUROPOD_NECK;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.TAIL;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.TRICERATOPS_SKULL;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.TYRANNOSAURUS_FOOT;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.TYRANNOSAURUS_HAND;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.TYRANNOSAURUS_PELVIS;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.TYRANNOSAURUS_SKULL;
import static net.dumbcode.projectnublar.api.fossil.FossilPiece.VELOCIRAPTOR_SKULL;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/** Immutable, ordered fossil block piece lists independent of game registries. */
public final class SpeciesPieces {

    private static final int QUALITIES = Quality.values().length;
    private static final int BIOME_GROUPS = 9;
    private static final int HOST_STONES = 3;
    private static final Map<Identifier, List<FossilPiece>> PIECES = buildTable();
    private static final List<Identifier> SPECIES = List.copyOf(PIECES.keySet());

    private SpeciesPieces() {
        throw new AssertionError();
    }

    private static Map<Identifier, List<FossilPiece>> buildTable() {
        Map<Identifier, List<FossilPiece>> pieces = new LinkedHashMap<>();
        pieces.put(Constants.modLoc("tyrannosaurus_rex"), List.of(TYRANNOSAURUS_SKULL, BIPEDAL_ARM,
                BIPEDAL_LEG, NECK, RIBCAGE, TAIL, TYRANNOSAURUS_FOOT, TYRANNOSAURUS_HAND,
                TYRANNOSAURUS_PELVIS));
        pieces.put(Constants.modLoc("velociraptor"), List.of(VELOCIRAPTOR_SKULL, BIPEDAL_ARM,
                BIPEDAL_CLAW_LEG, NECK, RIBCAGE, TAIL, PELVIS));
        pieces.put(Constants.modLoc("gallimimus"), List.of(GALLIMIMUS_SKULL, BIPEDAL_ARM,
                BIPEDAL_LEG, NECK, RIBCAGE, TAIL, PELVIS));
        pieces.put(Constants.modLoc("dilophosaurus"), List.of(DILOPHOSAURUS_SKULL, BIPEDAL_ARM,
                BIPEDAL_LEG, NECK, RIBCAGE, TAIL, PELVIS));
        pieces.put(Constants.modLoc("triceratops"), List.of(TRICERATOPS_SKULL, QUADRUPED_LEG,
                NECK, RIBCAGE, TAIL, PELVIS));
        pieces.put(Constants.modLoc("brachiosaurus"), List.of(BRACHIOSAURUS_SKULL, QUADRUPED_LEG,
                SAUROPOD_NECK, RIBCAGE, TAIL, PELVIS));
        pieces.put(Constants.modLoc("parasaurolophus"), List.of(PARASAUROLOPHUS_SKULL,
                QUADRUPED_LEG, NECK, RIBCAGE, TAIL, PELVIS));
        return Collections.unmodifiableMap(pieces);
    }

    /** Returns the species' ordered block pieces, or an empty list for an unknown species. */
    public static List<FossilPiece> of(Identifier species) {
        return PIECES.getOrDefault(species, List.of());
    }

    /** Returns the species in fossil table order. */
    public static List<Identifier> species() {
        return SPECIES;
    }

    /** Returns the named block piece for this species, or null when it has no such block. */
    public static @Nullable FossilPiece blockPiece(Identifier species, String pieceName) {
        FossilPiece piece = FossilPiece.byName(pieceName);
        return piece != null && of(species).contains(piece) ? piece : null;
    }

    /** Returns the number of piece, quality and biome group combinations for one host stone. */
    public static int statesPerBlock(Identifier species) {
        return of(species).size() * QUALITIES * BIOME_GROUPS;
    }

    /** Returns the number of fossil states across all species and host stones. */
    public static int totalStates() {
        int total = 0;
        for (Identifier species : SPECIES) {
            total += statesPerBlock(species) * HOST_STONES;
        }
        return total;
    }
}
