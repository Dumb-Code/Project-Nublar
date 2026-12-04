/**
 * The GameTests of lab power (F1.11) and their GameTest-only blocks. {@code PowerTestInit}
 * registers the consumer block ({@code projectnublar:gametest_consumer}), the cable block ({@code
 * projectnublar:gametest_cable}) and the test functions with registers of its own, and the NeoForge
 * and Fabric entry points call it. No class of the mod's other packages names this package, so its
 * tests may use the network package ({@code net.dumbcode.projectnublar.power}) without closing a
 * package cycle. {@code ModGameTestProvider} writes the test instances.
 */
package net.dumbcode.projectnublar.gametest.power;
