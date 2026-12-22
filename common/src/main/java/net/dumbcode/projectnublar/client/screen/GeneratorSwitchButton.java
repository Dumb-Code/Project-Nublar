package net.dumbcode.projectnublar.client.screen;

import static net.dumbcode.projectnublar.client.screen.GeneratorScreen.ON_KEY;
import static net.dumbcode.projectnublar.client.screen.GeneratorScreen.SWITCH_OFF_HINT_KEY;
import static net.dumbcode.projectnublar.client.screen.GeneratorScreen.SWITCH_ON_HINT_KEY;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gui.TextFit;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The On/Off switch, the concept's square switch: pressed in with a bar mark and "On" while the
 * generator is on, raised with a ring mark and "Off" while it is off. A click or the keyboard sends
 * the menu-button click. It shows the switch from the menu's data, as the server last sent it.
 */
final class GeneratorSwitchButton extends AbstractButton {
    private static final Identifier SWITCH_ON = Constants.modLoc("generator/switch_on");
    private static final Identifier SWITCH_OFF = Constants.modLoc("generator/switch_off");
    static final int SWITCH_WIDTH = 28;
    static final int SWITCH_HEIGHT = 14;
    private static final int SWITCH_ON_TEXT_X = 10;
    private static final int SWITCH_OFF_TEXT_X = 9;
    private static final int SWITCH_TEXT_Y = 3;
    private static final int WHITE = 0xFFFFFFFF;

    private final Font font;
    private final BooleanSupplier switchedOn;
    private final Runnable press;
    private boolean shownOn;
    private String shownWord = "";

    GeneratorSwitchButton(int x, int y, Font font, BooleanSupplier switchedOn, Runnable press) {
        super(x, y, SWITCH_WIDTH, SWITCH_HEIGHT, Component.empty());
        this.font = Objects.requireNonNull(font, "font");
        this.switchedOn = Objects.requireNonNull(switchedOn, "switchedOn");
        this.press = Objects.requireNonNull(press, "press");
        show(switchedOn.getAsBoolean());
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.press.run();
    }

    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        boolean on = this.switchedOn.getAsBoolean();
        if (on != this.shownOn) {
            show(on);
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                on ? SWITCH_ON : SWITCH_OFF,
                getX(),
                getY(),
                getWidth(),
                getHeight());
        int textX = on ? SWITCH_ON_TEXT_X : SWITCH_OFF_TEXT_X;
        graphics.text(
                this.font, this.shownWord, getX() + textX, getY() + SWITCH_TEXT_Y, WHITE, true);
    }

    /** Makes the word, the tooltip and the narration of the switch's state. */
    private void show(boolean on) {
        this.shownOn = on;
        Component word = Component.translatable(on ? ON_KEY : GeneratorBlockEntity.OFF_KEY);
        int room = getWidth() - (on ? SWITCH_ON_TEXT_X : SWITCH_OFF_TEXT_X) - 1;
        this.shownWord = TextFit.fit(word.getString(), room, this.font::width);
        setMessage(word);
        setTooltip(
                Tooltip.create(
                        Component.translatable(on ? SWITCH_OFF_HINT_KEY : SWITCH_ON_HINT_KEY)));
    }

    /** Narrates the switch's state, then its tooltip says what a click does. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
