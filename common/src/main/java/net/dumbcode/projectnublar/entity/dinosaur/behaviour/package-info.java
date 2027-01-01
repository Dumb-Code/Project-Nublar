/**
 * The rules of how a dinosaur behaves that need no dinosaur: each takes plain values, or the world,
 * and has unit tests. The brain, the needs and the animations call this package, and it calls none
 * of them. It imports the JDK, Minecraft, SmartBrainLib, their libraries and {@code api.animation}
 * only. A class that needs {@code Dinosaur}, the config or the species data has its place in
 * another package, and passes the plain values in.
 */
package net.dumbcode.projectnublar.entity.dinosaur.behaviour;
