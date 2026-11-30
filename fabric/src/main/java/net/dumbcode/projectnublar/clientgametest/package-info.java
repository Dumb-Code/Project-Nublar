/**
 * Fabric only: client GameTests. Each test runs in a real, headed client started by the Gradle
 * task {@code :fabric:runClientGameTest}, drives the game with simulated input and commands, and
 * saves screenshots to the run folder. Fabric API calls the {@code fabric-client-gametest}
 * entrypoint only in that run, so the classes do nothing in a normal game.
 */
package net.dumbcode.projectnublar.clientgametest;
