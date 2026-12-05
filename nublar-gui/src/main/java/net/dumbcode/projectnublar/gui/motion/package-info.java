/**
 * The screen motion kit of the machine screens: exact springs ({@code ExactSpring}, D327), the M3
 * easing curves, durations and tweens ({@code Easing}, D312), the player's reduced-motion and
 * contrast settings ({@code MotionSettings}, {@code ContrastLevel}, D313).
 *
 * <p>Motion only decorates: a change shows in the frame of the click, and the motion plays on top
 * of it. Motion uses the frame time in seconds, never game ticks, and changes nothing in the world.
 * Nothing here names a machine, so every machine screen uses the same kit with its own sprites.
 */
package net.dumbcode.projectnublar.gui.motion;
