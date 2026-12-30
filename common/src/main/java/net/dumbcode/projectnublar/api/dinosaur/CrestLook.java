package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The head crest of one Parasaurolophus (D1238): the shape that its genome picked in the Edit tab,
 * else the one that it was given ({@link DinoData#crest}): by the biomes of its fossils, or by one
 * of its parents. An animal with none of them, such as one from a spawn egg, takes the shape from
 * its UUID, as a Triceratops takes its horns ({@link HornLook}).
 *
 * <p>The Edit tab has the pick in the place of the horn set. The model holds all three crests, and
 * the skin paints one of them: the texture picks the bones.
 */
public final class CrestLook {
    private static final String WALKERI = "walkeri";
    private static final String TUBICEN = "tubicen";
    private static final String CYRTOCRISTATUS = "cyrtocristatus";

    /** The shapes in the order of the Crest list; an id is saved in the genome. */
    public static final List<String> SHAPES = List.of(WALKERI, TUBICEN, CYRTOCRISTATUS);

    /** The start of the name of a skin layer that holds one crest; the shape follows it. */
    private static final String ROW = "crest_";

    /** The crest of each biome group (D1238). A group that is not here has the Walkeri crest. */
    private static final Map<BiomeGroup, String> OF_BIOMES =
            Map.of(
                    BiomeGroup.DESERT, TUBICEN,
                    BiomeGroup.BADLANDS, TUBICEN,
                    BiomeGroup.PLAINS, CYRTOCRISTATUS,
                    BiomeGroup.SWAMP, CYRTOCRISTATUS);

    /**
     * How much larger an animal with the Cyrtocristatus crest is: 4.75 blocks to the top of its
     * crest in the mean, where the others are 4.25 (lead, 2026-12-29). Its crest is lower than
     * theirs, so the body is larger by more than the height: 4.75 / (2.304 x 1.731).
     */
    private static final double CYRTOCRISTATUS_SIZE = 1.191;

    private static final BaseSpecies.LookLists LOOK_LISTS =
            new BaseSpecies.LookLists(SHAPES, List.of(), List.of(), List.of());

    private CrestLook() {
        throw new AssertionError("No CrestLook instances");
    }

    /** Returns what the look lists of a species with these crests offer: every shape. */
    static BaseSpecies.LookLists lookLists() {
        return LOOK_LISTS;
    }

    /**
     * Whether the animals of a species have one of these crests.
     *
     * @param species the entity type id of the species
     */
    static boolean isCrested(Identifier species) {
        return EntityInit.PARASAUROLOPHUS.getId().equals(species);
    }

    private static boolean isCrested(DinoData genome) {
        EntityType<?> base = genome.getBaseDino();
        return base != null && isCrested(EntityType.getKey(base));
    }

    /**
     * Returns the crest that the biomes of the fossils give a clone: that of the biome group with
     * the largest share of the DNA, and the Walkeri crest for a tie or no biome (D1238).
     *
     * @param shares the drive's biome shares for this species
     * @return the id of the shape
     */
    public static String ofBiomes(Map<BiomeGroup, Double> shares) {
        BiomeGroup leader = EditRules.leadingGroup(shares);
        return leader == null ? WALKERI : OF_BIOMES.getOrDefault(leader, WALKERI);
    }

    /**
     * Returns the genome with the crest that the biomes of a drive's DNA give its animal.
     *
     * @param genome the genome; not changed
     * @param drive the drive in the slot
     * @return {@code genome} itself for a species with no such crest, else a copy
     */
    public static DinoData withBiomeCrest(DinoData genome, DriveData drive) {
        return isCrested(genome)
                ? genome.withCrest(ofBiomes(drive.biomeShare(genome.getBaseDino())))
                : genome;
    }

    /**
     * Returns the crest that the animal shows. It allocates nothing.
     *
     * @param genome the animal's genome; an id that is no shape counts as none
     * @param animal the animal's UUID
     * @return the id of the shape
     */
    public static String shape(DinoData genome, UUID animal) {
        String named = named(genome);
        return named != null
                ? named
                : SHAPES.get(Math.floorMod(animal.hashCode(), SHAPES.size()));
    }

    /**
     * Returns the id of a crest that gives the animal another name than that of its entity type,
     * which is Parasaurolophus walkeri ({@link ScientificNames}).
     *
     * @param genome the animal's genome
     * @param animal the animal's UUID, or null for an animal that is not there yet
     * @return the id of the shape, or null for the Walkeri crest and for one that is not known yet
     */
    static @Nullable String ownName(DinoData genome, @Nullable UUID animal) {
        String shape = animal == null ? named(genome) : shape(genome, animal);
        return WALKERI.equals(shape) ? null : shape;
    }

    /** The crest that the genome picks or was given, or null when the UUID decides. */
    private static @Nullable String named(DinoData genome) {
        String picked = genome.lookChoices().hornSet().orElse(null);
        if (isShape(picked)) {
            return picked;
        }
        String given = genome.crest().orElse(null);
        return isShape(given) ? given : null;
    }

    /**
     * Returns the genome of an animal with the crest that it shows. So a crest that comes from the
     * UUID counts for the size ({@link #sizeWeight}), and a parent can pass it on ({@link
     * #inherited}).
     *
     * @param genome the animal's genome; not changed
     * @param animal the animal's UUID
     * @return {@code genome} itself for a species with no such crest, else a copy
     */
    public static DinoData withShownCrest(DinoData genome, UUID animal) {
        return isCrested(genome) ? genome.withCrest(shape(genome, animal)) : genome;
    }

    /**
     * Returns the size weight of the crest that a genome names: a factor of the animal's size, as
     * the weight of its sex is.
     *
     * @param genome the genome
     * @return 1 for a species with no such crest, and for a genome that names none
     */
    public static double sizeWeight(DinoData genome) {
        return isCrested(genome) && CYRTOCRISTATUS.equals(named(genome)) ? CYRTOCRISTATUS_SIZE : 1;
    }

    /**
     * Returns the genome of a young with the crest of a parent.
     *
     * @param young the genome of the young; not changed
     * @param parent the genome of the parent, from {@link #withShownCrest}
     * @return a copy, or {@code young} itself when the parent's genome names no crest
     */
    static DinoData inherited(DinoData young, DinoData parent) {
        return parent.crest().map(young::withCrest).orElse(young);
    }

    /** Returns whether a skin layer holds one of these crests. */
    public static boolean isRow(String layer) {
        return layer.startsWith(ROW);
    }

    /**
     * Returns whether a skin layer holds the crest of a shape.
     *
     * @param layer the name of the layer
     * @param shape the id of the shape
     */
    public static boolean isRowOf(String layer, String shape) {
        return isRow(layer) && layer.endsWith(shape);
    }

    private static boolean isShape(@Nullable String id) {
        return id != null && SHAPES.contains(id);
    }
}
