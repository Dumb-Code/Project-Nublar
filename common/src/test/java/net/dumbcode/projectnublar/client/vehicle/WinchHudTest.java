package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.rule.HookAim;
import net.dumbcode.projectnublar.entity.vehicle.rule.HookAim.Target;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The line under the crosshair of who carries the hook of a winch. The English words stand here as
 * {@code ModLangProvider} has them; the client scene reads those of the game.
 */
class WinchHudTest {
    private static final double RANGE = 24.0;

    private static final Map<String, String> ENGLISH =
            Map.of(
                    "gui.projectnublar.vehicle.hook.length",
                    "Hook: %s of %s blocks",
                    "gui.projectnublar.vehicle.hook.attach",
                    "%s attach",
                    "gui.projectnublar.vehicle.hook.hook_vehicle",
                    "%s hook this vehicle",
                    "gui.projectnublar.vehicle.hook.put_back",
                    "%s put the hook back",
                    "message.projectnublar.vehicle.winch.too_far",
                    "Too far: %s of %s blocks",
                    "message.projectnublar.vehicle.winch.on_another_cable",
                    "That vehicle is on another cable",
                    "message.projectnublar.vehicle.winch.tied_down",
                    "That vehicle is tied down");

    /** Vanilla's own key for "Use", and one that a player has chosen. */
    private static final Component RIGHT = button(1);

    private static final Component CHANGED = button(4);

    private static Language original;

    private static Component button(int number) {
        return InputConstants.Type.MOUSE.getOrCreate(number).getDisplayName();
    }

    @BeforeAll
    static void useEnglish() {
        Language before = Language.getInstance();
        original = before;
        Language.inject(
                new Language() {
                    @Override
                    public String getOrDefault(String key, String fallback) {
                        String text = ENGLISH.get(key);
                        return text == null ? before.getOrDefault(key, fallback) : text;
                    }

                    @Override
                    public boolean has(String key) {
                        return ENGLISH.containsKey(key) || before.has(key);
                    }

                    @Override
                    public boolean isDefaultRightToLeft() {
                        return false;
                    }

                    @Override
                    public FormattedCharSequence getVisualOrder(FormattedText text) {
                        return before.getVisualOrder(text);
                    }
                });
    }

    @AfterAll
    static void restoreLanguage() {
        Language.inject(original);
    }

    @Test
    void aBlockInReachSaysAttachWithTheBoundKey() {
        assertReads("Hook: 7 of 24 blocks. [Right Button] attach", Target.BLOCK, 6.3, RIGHT);
        assertReads("Hook: 7 of 24 blocks. [Button 5] attach", Target.BLOCK, 7.0, CHANGED);
    }

    @Test
    void aBlockTooFarSaysHowFarAndNamesNoKey() {
        assertRefuses("Too far: 26 of 24 blocks", Target.BLOCK, 25.4);
    }

    @Test
    void withNothingUnderTheCrosshairOnlyTheLengthShows() {
        assertReads("Hook: 7 of 24 blocks", Target.NOTHING, 6.3, RIGHT);
    }

    @Test
    void theBumperOfHisJeepSaysPutTheHookBack() {
        assertReads("[Right Button] put the hook back", Target.BUMPER, 3.0, RIGHT);
        assertReads("[Button 5] put the hook back", Target.BUMPER, 3.0, CHANGED);
    }

    @Test
    void anotherVehicleSaysHookThisVehicle() {
        assertReads(
                "Hook: 7 of 24 blocks. [Right Button] hook this vehicle",
                Target.VEHICLE,
                6.3,
                RIGHT);
        assertReads(
                "Hook: 7 of 24 blocks. [Button 5] hook this vehicle", Target.VEHICLE, 6.3, CHANGED);
        assertRefuses("Too far: 25 of 24 blocks", Target.VEHICLE, 24.2);
    }

    @Test
    void aVehicleThatTakesNoHookSaysTheWordsOfTheServer() {
        assertRefuses("That vehicle is on another cable", Target.VEHICLE_ON_A_CABLE, 6.3);
        assertRefuses("That vehicle is tied down", Target.VEHICLE_TIED_DOWN, 6.3);
    }

    @Test
    void theScreenSaysTooFarExactlyWhereTheServerRefuses() {
        assertEquals(WinchRule.Reach.OK, WinchRule.reach(24.0, RANGE));
        assertReads("Hook: 24 of 24 blocks. [Right Button] attach", Target.BLOCK, 24.0, RIGHT);
        assertEquals(WinchRule.Reach.TOO_FAR, WinchRule.reach(24.01, RANGE));
        assertRefuses("Too far: 25 of 24 blocks", Target.BLOCK, 24.01);
    }

    @Test
    void theLongestLineFitsIn320Pixels() {
        WinchHud.Line line = line(Target.VEHICLE, 24.0, RIGHT);
        assertEquals(270, width(line.text().getString()));
        assertTrue(WinchHud.fits(270, 320));
    }

    /** The name of a key can be longer in another language. */
    @Test
    void aLineThatDoesNotFitBreaksAtTheFullStop() {
        assertTrue(WinchHud.fits(312, 320));
        assertFalse(WinchHud.fits(313, 320));
        assertEquals(
                List.of("Hook: 24 of 24 blocks.", "[Right Button] hook this vehicle"),
                line(Target.VEHICLE, 24.0, RIGHT).halves().stream()
                        .map(Component::getString)
                        .toList());
    }

    private static WinchHud.Line line(Target target, double length, Component useKey) {
        return WinchHud.line(HookAim.of(target, length, RANGE), useKey);
    }

    private static void assertReads(String text, Target target, double length, Component useKey) {
        WinchHud.Line line = line(target, length, useKey);
        assertEquals(text, line.text().getString());
        assertFalse(line.isRefusal());
    }

    private static void assertRefuses(String text, Target target, double length) {
        WinchHud.Line line = line(target, length, RIGHT);
        assertEquals(text, line.text().getString());
        assertTrue(line.isRefusal());
    }

    /** Returns the width of a text by the advances of the game's letters ({@code ascii.png}). */
    private static int width(String text) {
        return text.chars()
                .map(letter ->
                        switch (letter) {
                            case 'i', ':', '.' -> 2;
                            case 'l' -> 3;
                            case ' ', 't', '[', ']' -> 4;
                            case 'f', 'k' -> 5;
                            default -> 6;
                        })
                .sum();
    }
}
