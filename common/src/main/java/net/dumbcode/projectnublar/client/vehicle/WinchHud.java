package net.dumbcode.projectnublar.client.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.HookAim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The line under the crosshair of a player who carries the hook of a winch: how much cable is out,
 * and what a click does at the place that he aims at. {@link VehicleWinch#aimed} answers with the
 * rules of the click itself. Client thread only.
 */
final class WinchHud {
    private static final int WHITE = 0xFFFFFFFF;

    /** The red of the game's own text colour. */
    private static final int RED = 0xFFFF5555;

    /** The free pixels between the crosshair and the line. */
    private static final int UNDER_CROSSHAIR = 12;

    /** The crosshair is 9 pixels high, so it reaches this far below the middle of the window. */
    private static final int HALF_CROSSHAIR = 4;

    /** The line keeps this far from both sides of the window. */
    private static final int INSET = 4;

    private static final String KEY = "gui.projectnublar.vehicle.hook.";
    private static final String LENGTH = KEY + "length";
    private static final String ATTACH = KEY + "attach";
    private static final String HOOK_VEHICLE = KEY + "hook_vehicle";
    private static final String PUT_BACK = KEY + "put_back";

    // The words of the server when it refuses the click.
    private static final String TOO_FAR = "message.projectnublar.vehicle.winch.too_far";
    private static final String ON_ANOTHER_CABLE =
            "message.projectnublar.vehicle.winch.on_another_cable";
    private static final String TIED_DOWN = "message.projectnublar.vehicle.winch.tied_down";

    /** What the shown line was made for: it is made anew only when one of the two changes. */
    private static @Nullable HookAim shownAim;

    private static @Nullable Component shownKey;
    private static @Nullable Line shown;

    private WinchHud() {
        throw new AssertionError("No instances");
    }

    /**
     * What the player reads.
     *
     * @param text the text in one line
     * @param halves the two lines for a window that is too narrow for it; empty when it has no full
     *     stop to break at
     * @param isRefusal whether a click does nothing here
     */
    record Line(Component text, List<Component> halves, boolean isRefusal) {}

    /**
     * Draws the line for the local player when he carries a hook. It goes away with the HUD and
     * while a screen is open.
     *
     * @param graphics the HUD's graphics
     */
    static void draw(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        HitResult hit = minecraft.hitResult;
        if (player == null
                || hit == null
                || minecraft.gui.screen() != null
                || minecraft.gui.hud.isHidden()) {
            return;
        }
        HookAim aim = VehicleWinch.aimed(player, hit);
        if (aim == null) {
            return;
        }

        Component useKey = minecraft.options.keyUse.getTranslatedKeyMessage();
        if (shown == null || !aim.equals(shownAim) || useKey != shownKey) {
            shown = line(aim, useKey);
            shownAim = aim;
            shownKey = useKey;
        }
        draw(graphics, minecraft.font, shown);
    }

    private static void draw(GuiGraphicsExtractor graphics, Font font, Line line) {
        int middle = graphics.guiWidth() / 2;
        int top = graphics.guiHeight() / 2 + HALF_CROSSHAIR + UNDER_CROSSHAIR;
        int colour = line.isRefusal() ? RED : WHITE;
        if (line.halves().isEmpty() || fits(font.width(line.text()), graphics.guiWidth())) {
            graphics.centeredText(font, line.text(), middle, top, colour);
            return;
        }
        for (int i = 0; i < line.halves().size(); i++) {
            int y = top + i * KeyList.LINE_STEP;
            graphics.centeredText(font, line.halves().get(i), middle, y, colour);
        }
    }

    /** Returns whether a text of this width goes into one line of a window, in GUI pixels. */
    static boolean fits(int textWidth, int guiWidth) {
        return textWidth <= guiWidth - 2 * INSET;
    }

    /**
     * Returns what the player reads.
     *
     * @param aim what a click does
     * @param useKey the name of the key that he has bound to "Use"
     */
    static Line line(HookAim aim, Component useKey) {
        if (aim.isTooFar()) {
            return refusal(Component.translatable(TOO_FAR, aim.blocks(), aim.range()));
        }
        Component length = Component.translatable(LENGTH, aim.blocks(), aim.range());
        return switch (aim.target()) {
            case NOTHING -> new Line(length, List.of(), false);
            case BLOCK -> line(length, action(ATTACH, useKey));
            case BUMPER -> new Line(action(PUT_BACK, useKey), List.of(), false);
            case VEHICLE -> line(length, action(HOOK_VEHICLE, useKey));
            case VEHICLE_ON_A_CABLE -> refusal(Component.translatable(ON_ANOTHER_CABLE));
            case VEHICLE_TIED_DOWN -> refusal(Component.translatable(TIED_DOWN));
        };
    }

    private static Line line(Component length, Component action) {
        Component sentence = Component.empty().append(length).append(".");
        Component text = Component.empty().append(sentence).append(" ").append(action);
        return new Line(text, List.of(sentence, action), false);
    }

    private static Line refusal(Component why) {
        return new Line(why, List.of(), true);
    }

    private static Component action(String words, Component useKey) {
        return Component.translatable(words, ComponentUtils.wrapInSquareBrackets(useKey));
    }
}
