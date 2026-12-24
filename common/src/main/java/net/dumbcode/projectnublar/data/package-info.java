/**
 * The mod's server data reload listeners and what they load. {@code NublarReloadListeners}
 * registers each listener with the loader; each one reads its own data pack folder on every load
 * and reload.
 * <ul>
 *   <li>{@code species}: {@code SpeciesReloadListener} fills {@code SpeciesRegistry}, one record
 *       per entity type, with a fallback record for a type that has none. The key table of the
 *       species files is {@code docs/species-data-reference.md}.</li>
 *   <li>{@code weight_classes}: {@code WeightClassReloadListener}, the weight classes that a
 *       species record names; it runs before {@code species}.</li>
 *   <li>{@code diet}: {@code DietReloadListener}, the diets by file id, which a species record
 *       names.</li>
 *   <li>{@code gene_data}: the 1.20.1 listener.</li>
 * </ul>
 *
 * <p>{@code ReloadHooks} is no listener: each loader calls it once after a whole data load, when
 * every listener has run and the tags are bound.
 */
package net.dumbcode.projectnublar.data;
