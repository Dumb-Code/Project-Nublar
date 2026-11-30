/**
 * The mod's server data reload listeners and what they load. {@code NublarReloadListeners}
 * registers each listener with the loader; each one reads its own data pack folder on every load
 * and reload.
 * <ul>
 *   <li>{@code species}: {@code SpeciesReloadListener} fills {@code SpeciesRegistry}, one record
 *       per entity type, with a fallback record for a type that has none. The key table of the
 *       species files is {@code docs/species-data-reference.md}.</li>
 *   <li>{@code config/dinosaurs}, {@code gene_data} and {@code diet}: the 1.20.1 listeners.</li>
 * </ul>
 */
package net.dumbcode.projectnublar.data;
