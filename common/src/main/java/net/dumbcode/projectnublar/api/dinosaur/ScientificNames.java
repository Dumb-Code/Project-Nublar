package net.dumbcode.projectnublar.api.dinosaur;

import java.util.UUID;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The name of an animal by its look (D1241). The Sorna Velociraptor is a Velociraptor galtuul, the
 * Sorna Brachiosaurus a Brachiosaurus brancai, and a Triceratops with curved horns a Triceratops
 * prorsus. A Parasaurolophus has the name of its crest. Every other look has the name of its entity
 * type.
 *
 * <p>Each of these names has a key of its own, with the genus as its text. The client option for
 * full species names replaces it with the full name, as for each species name. The looks stay
 * looks: the entity type and the genome do not change.
 */
public final class ScientificNames {
    private static final String SORNA = "sorna";
    private static final String CURVED_HORNS = "prorsus";

    private ScientificNames() {
        throw new AssertionError("No ScientificNames instances");
    }

    /**
     * Returns the name of the animal that a genome makes. A horn set or a crest that only the hatch
     * decides is not known yet, so it changes nothing.
     *
     * @param genome a genome with a base dinosaur
     */
    public static Component of(DinoData genome) {
        return of(genome.getBaseDino(), genome, null);
    }

    /**
     * Returns the name of an animal.
     *
     * @param type the entity type of the animal
     * @param genome its genome
     * @param animal its UUID, which gives the horns or the crest that the genome does not name; null
     *     for none
     */
    public static Component of(EntityType<?> type, DinoData genome, @Nullable UUID animal) {
        String look = lookOf(EntityType.getKey(type), genome, animal);
        return look == null
                ? type.getDescription()
                : Component.translatable(type.getDescriptionId() + "." + look);
    }

    /**
     * Returns the end of the name key of a look with a name of its own, or null for any other look.
     *
     * @param species the entity type id of the animal
     * @param genome its genome
     * @param animal its UUID, or null for none
     */
    static @Nullable String lookOf(Identifier species, DinoData genome, @Nullable UUID animal) {
        if (HornLook.isHorned(species)) {
            return HornLook.hasCurvedHorns(genome, animal) ? CURVED_HORNS : null;
        }
        if (CrestLook.isCrested(species)) {
            return CrestLook.ownName(genome, animal);
        }
        boolean named =
                EntityInit.VELOCIRAPTOR.getId().equals(species)
                        || EntityInit.BRACHIOSAURUS.getId().equals(species);
        return named && SORNA.equals(genome.lookChoices().phenotype().modelVariant())
                ? SORNA
                : null;
    }
}
