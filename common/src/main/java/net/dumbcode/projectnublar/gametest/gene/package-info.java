/**
 * The GameTests of the gene data sync (F1.4), and of the stat rebuild with an empty gene table
 * (F1.5), which needs the gene table. {@code GeneTestInit} registers the test functions with a
 * register of its own, and the NeoForge and Fabric entry points call it. No class of the mod's
 * other packages names this package, so its tests may use the gene, data and payload packages
 * without closing a package cycle. {@code ModGameTestProvider} writes the test instances.
 */
package net.dumbcode.projectnublar.gametest.gene;
