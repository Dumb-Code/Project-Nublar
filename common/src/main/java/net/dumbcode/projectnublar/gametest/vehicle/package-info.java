/**
 * The GameTests of the park vehicles (F4.3). {@code VehicleTestInit} registers the test functions
 * and the environment type with registers of its own, and the NeoForge and Fabric entry points call
 * it. No class of the mod's other packages names this package, so its tests may use the vehicles
 * without closing a package cycle. {@code ModGameTestProvider} writes the test instances.
 *
 * <p>Every test id starts with {@code vehicle_}, so {@code projectnublar:vehicle_*} runs the tests
 * of this package alone. {@code VehicleTestRig} builds the vehicles and the players of each test: a
 * mock driver for a car that the server runs, and a driver with a connection for a car that a
 * client runs.
 */
package net.dumbcode.projectnublar.gametest.vehicle;
