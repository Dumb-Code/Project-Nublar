/**
 * Shared motion and contrast for machine screens. {@code ExactSpring} moves an indicator toward its
 * target. {@code Easing} supplies curves, durations and tweens. {@code MotionSettings} reads the
 * player's settings, and {@code ContrastLevel} supplies three fixed palettes (D313).
 *
 * <p>A click shows its result in the same frame. Screen motion uses frame time in seconds. With
 * reduced motion, springs snap to their targets, tweens finish at once and pulses hold steady. Each
 * screen supplies its own sprites.
 */
package net.dumbcode.projectnublar.gui.motion;
