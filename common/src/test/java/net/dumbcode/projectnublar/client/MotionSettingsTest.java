package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.MarkerLine;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The two screen settings (D313): reduced motion shows each change at once, and each contrast level
 * has the fixed colour values of the approved mock-up ({@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}, table {@code CT}).
 */
class MotionSettingsTest {

    private static final Identifier MARKER =
            Identifier.fromNamespaceAndPath("projectnublar", "sequencer/marker_line");

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void theDefaultsAreFullMotionAndStandardContrast() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);

        assertFalse(MotionSettings.reducedMotion());
        assertSame(ContrastLevel.STANDARD, MotionSettings.contrast());
    }

    @Test
    void theSettingsComeFromTheSourceAtEachCall() {
        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.HIGH));

        assertTrue(MotionSettings.reducedMotion());
        assertSame(ContrastLevel.HIGH, MotionSettings.contrast());
        assertThrows(NullPointerException.class, () -> MotionSettings.setSource(null));
        assertThrows(NullPointerException.class, () -> new MotionSettings.Fixed(false, null));
    }

    @Test
    void reducedMotionSnaps() {
        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));

        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 0);
        spring.set(100);
        assertEquals(100, spring.value());
        assertTrue(spring.atRest());

        Easing.Tween tween = new Easing.Tween(5, Easing.TAB_CHANGE_SECONDS, Easing.STANDARD);
        assertEquals(1, tween.progress(5));
        assertTrue(tween.isDone(5));

        assertEquals(1, Easing.pulse(0, Easing.GLOW_PULSE_SECONDS));
        assertEquals(1, Easing.pulse(0.3, Easing.GLOW_PULSE_SECONDS));

        MarkerLine line = new MarkerLine(MARKER, 1);
        line.place(10, 20, 30);
        line.moveTo(80, 40);
        assertEquals(80, line.x());
        assertEquals(40, line.width());
    }

    @Test
    void aSpringInMotionSnapsWhenReducedMotionTurnsOn() {
        ExactSpring spring = new ExactSpring(ExactSpring.MARKER, 0);
        spring.set(100);
        spring.step(0.01);
        assertFalse(spring.atRest());

        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        spring.step(0.01);

        assertEquals(100, spring.value());
        assertTrue(spring.atRest());
    }

    @Test
    void aMarkerLineSlidesOnTheMarkerSpring() {
        MarkerLine line = new MarkerLine(MARKER, 1);
        line.place(10, 20, 30);
        assertEquals(10, line.x());
        assertEquals(30, line.width());

        line.moveTo(80, 40);
        assertEquals(10, line.x(), "the line starts from where it was");
        ExactSpring reference = new ExactSpring(ExactSpring.MARKER, 10);
        reference.set(80);
        reference.step(0.05);
        line.step(0.05);
        assertEquals((int) Math.round(reference.value()), line.x());

        line.step(5);
        assertEquals(80, line.x());
        assertEquals(40, line.width());
    }

    @Test
    void eachContrastLevelGivesItsFixedValues() {
        assertLevel(
                ContrastLevel.STANDARD, 0xFF8FB3D1, 0xFF577694, 0xFF20384F, 0x99577694, 0x47FFFFFF);
        assertLevel(
                ContrastLevel.MEDIUM, 0xFFB4CEE4, 0xFF7393B2, 0xFF2B4866, 0xCC7393B2, 0x66FFFFFF);
        assertLevel(ContrastLevel.HIGH, 0xFFDCE9F5, 0xFFA3BDD6, 0xFF3A5D80, 0xF2A3BDD6, 0x8CFFFFFF);
    }

    @Test
    void eachContrastLevelPicksItsSprite() {
        Identifier track =
                Identifier.fromNamespaceAndPath("projectnublar", "sequencer/row_bar_track");

        assertEquals(track, ContrastLevel.STANDARD.sprite(track));
        assertEquals(track.withSuffix("_medium"), ContrastLevel.MEDIUM.sprite(track));
        assertEquals(track.withSuffix("_high"), ContrastLevel.HIGH.sprite(track));
    }

    @Test
    void theConfigWordsGiveTheirLevels() {
        assertSame(ContrastLevel.STANDARD, ContrastLevel.fromConfigName("standard"));
        assertSame(ContrastLevel.MEDIUM, ContrastLevel.fromConfigName("medium"));
        assertSame(ContrastLevel.HIGH, ContrastLevel.fromConfigName("high"));
        assertSame(ContrastLevel.STANDARD, ContrastLevel.fromConfigName("loud"));
        assertSame(ContrastLevel.STANDARD, ContrastLevel.fromConfigName(null));
        for (ContrastLevel level : ContrastLevel.values()) {
            assertSame(level, ContrastLevel.fromConfigName(level.configName()));
        }
    }

    private static void assertLevel(
            ContrastLevel level, int dimText, int border, int track, int line, int faintIcon) {
        assertEquals(dimText, level.dimText(), level.name());
        assertEquals(border, level.border(), level.name());
        assertEquals(track, level.track(), level.name());
        assertEquals(line, level.line(), level.name());
        assertEquals(faintIcon, level.faintIcon(), level.name());
    }
}
