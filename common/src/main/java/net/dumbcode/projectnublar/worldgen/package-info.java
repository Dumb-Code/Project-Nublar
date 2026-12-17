/**
 * Configured fossil and amber vein placement for both loaders.
 *
 * <p>{@link net.dumbcode.projectnublar.worldgen.FossilForm} and
 * {@link net.dumbcode.projectnublar.worldgen.FossilConfiguration} describe the fossil feature
 * variants. {@link net.dumbcode.projectnublar.worldgen.FossilDepthBands} splits the configured
 * column into geological periods. The placement modifiers check the live ore switch, choose
 * the attempt count, and sample a height in the configured column.
 *
 * <p>{@link net.dumbcode.projectnublar.worldgen.FossilFeature} selects one eligible species
 * for a vein using the current immutable fossil table and places its rolled pieces.
 * {@link net.dumbcode.projectnublar.worldgen.AmberOreFeature} records the depth band and biome
 * group on amber ore. {@link net.dumbcode.projectnublar.api.fossil.FossilRolls} supplies weighted
 * draws, and {@link net.dumbcode.projectnublar.worldgen.VeinShape} draws candidate positions
 * with the feature's random source. Both features check that each position is inside the
 * writable region and contains a valid host stone before replacing it.
 * {@link net.dumbcode.projectnublar.worldgen.AirSeek} moves some fossil veins to a host block
 * that touches air, inside the vein's own chunk.
 * {@link net.dumbcode.projectnublar.worldgen.StructureGuard} reads every block for both features
 * and keeps their veins out of structures (D929).
 *
 * <p>To place a piece with new overlay art, add its enum value, allow it in
 * {@link net.dumbcode.projectnublar.api.fossil.SpeciesPieces}, add it to the species' fossil set,
 * and run datagen as described in {@link net.dumbcode.projectnublar.api.fossil}.
 */
package net.dumbcode.projectnublar.worldgen;
