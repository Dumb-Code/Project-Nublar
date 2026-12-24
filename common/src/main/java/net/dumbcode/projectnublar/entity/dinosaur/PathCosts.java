package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import org.jetbrains.annotations.Nullable;

/**
 * What a place in water or beside fire costs in the path search of one animal (F2.1): the prices of
 * the server config with the animal's genes on them. A price is above 0 and at most 32.
 *
 * <p>The animal's navigation keeps the prices. They are computed again only after a reload of the
 * rules, a growth step or a new genome. The server thread only.
 *
 * <p>A closed place is not a price: vanilla closes lava, and fire for each {@code Animal}, with a
 * price below 0. No gene and no config value opens it.
 *
 * @param wade the price of a place where the animal wades
 * @param swim the price of a place where it swims, and of a shore beside such water
 * @param dangerFire the price of a place beside fire or lava
 */
public record PathCosts(float wade, float swim, float dangerFire) {
    /** The highest price: twice vanilla's highest one. */
    private static final double MAX_PRICE = 32;

    private static int rebuilds;

    /**
     * Returns the prices of an animal, computed now only when they can have changed.
     *
     * @param animal the animal, on the server
     */
    public static PathCosts of(Dinosaur animal) {
        GeneFactors genes = animal.geneFactors();
        Cache cache = cacheOf(animal);
        if (cache == null) {
            return computed(genes);
        }
        int reloads = RuleReloads.count();
        PathCosts known = cache.costs;
        if (known == null || cache.reloads != reloads || cache.genes != genes) {
            known = computed(genes);
            cache.costs = known;
            cache.reloads = reloads;
            cache.genes = genes;
        }
        return known;
    }

    /** Forgets the prices of an animal: its next search computes them again. */
    public static void invalidate(Dinosaur animal) {
        Cache cache = cacheOf(animal);
        if (cache != null) {
            cache.costs = null;
        }
    }

    /** Returns how often prices were computed since the game started. The count is for tests. */
    public static int rebuilds() {
        return rebuilds;
    }

    /** Returns the extra price of one step between land and water; 0 turns it off. */
    public static double bankToll() {
        return NublarConfig.species().bankToll();
    }

    /**
     * Returns how many places one path search of an animal may look at: the {@code
     * movement.path_node_cap} of its species. In game this bounds the hitch when a large animal
     * sets off to a place that it cannot reach.
     */
    public static int nodeCap(Dinosaur animal) {
        return animal.getSpeciesData().movement().pathNodeCap();
    }

    /**
     * Returns whether the water in which an animal would swim is closed for its search. An animal
     * that may not swim, or is tired from a swim, stays on land and in water that it wades in, but
     * one that still swims must find its way out.
     *
     * @param mayNotSwim whether the animal is tired from a swim, or its journey allows no swim
     * @param mode how it moves now
     */
    static boolean closesSwimWater(boolean mayNotSwim, WaterMotion.Mode mode) {
        return mayNotSwim && mode != WaterMotion.Mode.SWIM;
    }

    private static @Nullable Cache cacheOf(Dinosaur animal) {
        return animal.getNavigation() instanceof FenceAwareNavigation navigation
                ? navigation.pathCosts()
                : null;
    }

    private static PathCosts computed(GeneFactors genes) {
        rebuilds++;
        SpeciesCoreConfig config = NublarConfig.species();
        return of(
                config,
                genes.factor(GeneInit.UNDERWATER_CAPACITY.get()),
                genes.factor(GeneInit.HEAT_RESISTANCE.get()));
    }

    /**
     * Returns the prices of the config for two gene factors, 0 or more. A higher factor gives a
     * lower price.
     */
    static PathCosts of(
            SpeciesCoreConfig config, double underwaterCapacity, double heatResistance) {
        return new PathCosts(
                price(config.wadeCost(), 1),
                price(config.swimCost(), underwaterCapacity),
                price(config.dangerFireCost(), heatResistance));
    }

    private static float price(double base, double factor) {
        return Math.max(Float.MIN_VALUE, (float) Math.min(MAX_PRICE, base / factor));
    }

    /**
     * Returns the price of a type of place: vanilla's for each type that this class does not price.
     * A place where the animal wades has the type {@link PathType#BREACH}, which vanilla gives to
     * no walking animal.
     */
    float priceOf(PathType type) {
        return switch (type) {
            case BREACH -> wade;
            case WATER, WATER_BORDER -> swim;
            case FIRE_IN_NEIGHBOR -> dangerFire;
            default -> type.getMalus();
        };
    }

    /**
     * Gives the prices to the animal for its next searches, and writes only the ones that differ.
     *
     * @param animal the animal
     * @param swimShare the part of the swim price that counts: 1, or less for a second search
     */
    public void applyTo(Mob animal, float swimShare) {
        apply(animal, PathType.BREACH, 1);
        apply(animal, PathType.WATER, swimShare);
        apply(animal, PathType.WATER_BORDER, swimShare);
        apply(animal, PathType.FIRE_IN_NEIGHBOR, 1);
    }

    private void apply(Mob animal, PathType type, float share) {
        float before = animal.getPathfindingMalus(type);
        float price = priceOf(type) * share;
        if (before >= 0 && before != price) {
            animal.setPathfindingMalus(type, price);
        }
    }

    /**
     * The place where an animal's navigation keeps the prices, and what they were computed from.
     */
    public static final class Cache {
        private @Nullable PathCosts costs;
        private @Nullable GeneFactors genes;
        private int reloads;
    }
}
