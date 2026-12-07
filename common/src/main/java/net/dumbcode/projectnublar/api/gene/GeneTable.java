package net.dumbcode.projectnublar.api.gene;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The gene data of every animal, and the animals that give each gene. A table never changes: a data
 * pack load or a sync makes a new one, so a reader that takes a table once sees one whole load, and
 * a screen sees a reload as another table ({@code !=}).
 *
 * <p>Two tables live here:
 *
 * <ul>
 *   <li>The loaded table ({@link #loaded()}): the last data pack load in this game ({@link
 *       #publishLoaded}).
 *   <li>The synced table: what the server of another game sent to this client ({@link
 *       #acceptSynced}), until the client leaves it ({@link #clearSynced}). In the game that runs
 *       the server (single player, or the host of a LAN world) there is none, because the server
 *       and the client read the loaded table.
 * </ul>
 *
 * <p>{@link #current()} gives the code of both sides its table. Thread-safe: each table is
 * published through one {@code volatile} write.
 */
public final class GeneTable {
    private static volatile GeneTable loaded = new GeneTable(Map.of());
    private static volatile @Nullable GeneTable synced;

    private final Map<EntityType<?>, GeneData> animals;
    private final Map<Genes.Gene, List<EntityType<?>>> donors;

    private GeneTable(Map<EntityType<?>, GeneData> animals) {
        this.animals = Map.copyOf(animals);
        Map<Genes.Gene, List<EntityType<?>>> byGene = new HashMap<>();
        for (Map.Entry<EntityType<?>, GeneData> animal : this.animals.entrySet()) {
            for (Genes.Gene gene : animal.getValue().genes().keySet()) {
                byGene.computeIfAbsent(gene, key -> new ArrayList<>()).add(animal.getKey());
            }
        }
        byGene.replaceAll((gene, types) -> List.copyOf(types));
        this.donors = Map.copyOf(byGene);
    }

    /**
     * Returns the table that the code of either side reads: the one that the server sent on a
     * client of another game, else the loaded one. Safe to call every frame: it takes no lock and
     * does not allocate. Code that reads more than one value takes the table once.
     *
     * @return the table; empty before the first load and the first sync
     */
    public static GeneTable current() {
        GeneTable fromServer = synced;
        return fromServer != null ? fromServer : loaded;
    }

    /**
     * Returns the table of the last data pack load in this game: what a server sends. On a client
     * of another game it is empty, or the one of an earlier single-player world.
     *
     * @return the loaded table; empty before the first load
     */
    public static GeneTable loaded() {
        return loaded;
    }

    /**
     * Replaces the loaded table and removes a synced one. A game that loads data packs runs the
     * server itself, so a synced table can then only come from a payload that ran after the client
     * left its last server. For the reload listener and tests.
     *
     * @param animals the gene data of one load, by animal; the table keeps its own copy
     * @throws NullPointerException if {@code animals}, one of its keys or one of its values is null
     */
    public static void publishLoaded(Map<EntityType<?>, GeneData> animals) {
        loaded = new GeneTable(animals);
        synced = null;
    }

    /**
     * Replaces the synced table; an empty map is a server with no gene data. The sync handler calls
     * it on the client thread, and only on a client of another game. The loaded table does not
     * change.
     *
     * @param animals the gene data of one sync, by animal; the table keeps its own copy
     * @throws NullPointerException if {@code animals}, one of its keys or one of its values is null
     */
    public static void acceptSynced(Map<EntityType<?>, GeneData> animals) {
        synced = new GeneTable(animals);
    }

    /** Removes the synced table; a client calls it when it leaves a server. */
    public static void clearSynced() {
        synced = null;
    }

    /** Returns the gene data of each animal that has some: an immutable map. */
    public Map<EntityType<?>, GeneData> animals() {
        return this.animals;
    }

    /**
     * Returns the gene data of an animal.
     *
     * @param type the animal, or null for a DNA sample of no animal
     * @return its gene data, or null for an animal with none
     */
    public @Nullable GeneData of(@Nullable EntityType<?> type) {
        return type == null ? null : this.animals.get(type);
    }

    /**
     * Returns the animals that give a gene, each one once and in no fixed order.
     *
     * @param gene the gene
     * @return the animals: an immutable list, empty for a gene that no animal gives
     */
    public List<EntityType<?>> donors(Genes.Gene gene) {
        return this.donors.getOrDefault(gene, List.of());
    }
}
