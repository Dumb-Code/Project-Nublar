/**
 * Fossil and amber data, eligible pieces, and shared roll rules.
 *
 * <p>{@link net.dumbcode.projectnublar.api.fossil.FossilPiece} gives each piece its saved name
 * and art paths. {@link net.dumbcode.projectnublar.api.fossil.SpeciesPieces} lists the pieces
 * available as block states for each species. {@link net.dumbcode.projectnublar.api.fossil.FossilSet}
 * supplies the data pack weights and skeleton limits.
 * {@link net.dumbcode.projectnublar.data.FossilSetReloadListener} loads sets and publishes
 * {@link net.dumbcode.projectnublar.api.fossil.FossilTable}, an immutable join of species, sets,
 * depth bands, and period rarity for worldgen.
 *
 * <p>{@link net.dumbcode.projectnublar.api.fossil.FossilRarity} calculates placement odds.
 * {@link net.dumbcode.projectnublar.api.fossil.VeinPick} picks the period, species and height of a
 * vein try. {@link net.dumbcode.projectnublar.api.fossil.SpeciesSelector} selects amber species.
 * {@link net.dumbcode.projectnublar.api.fossil.SkeletonPieces} plans one skeleton's pieces and
 * {@link net.dumbcode.projectnublar.api.fossil.QualitySpread} rolls quality within a vein.
 * {@link net.dumbcode.projectnublar.api.fossil.FossilYield} and
 * {@link net.dumbcode.projectnublar.api.fossil.FortuneTierUp} apply yield and drop rules.
 *
 * <p>To make a new piece placeable, add its overlay sprites and a {@code FossilPiece} enum value
 * that points to them. Add that value to {@code SpeciesPieces} for each species that uses it and
 * add the saved piece name, weight, and maximum to each corresponding {@code fossil_sets} file.
 * Run {@code ./gradlew :neoforge:runData --offline} to generate the new block-state variants,
 * models, and language entries.
 */
package net.dumbcode.projectnublar.api.fossil;
