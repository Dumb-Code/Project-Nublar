package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The corner button that opens the Inspect view of a preview: the chip button with the corner marks
 * in its middle. Its preview draws it with {@link #extract}. Client thread only.
 */
final class PreviewInspectButton extends AbstractButton {
    /** The button's size in GUI pixels: as high as a chip. */
    static final int WIDTH = 12;

    static final int HEIGHT = 11;

    private static final int ICON_WIDTH = 8;
    private static final int ICON_HEIGHT = 7;
    private static final Identifier ICON = Constants.modLoc("sequencer/edit/icon_inspect");

    private final Runnable onPress;
    private final PreviewHand.Window window;

    /**
     * Makes the button of a preview.
     *
     * @param onPress opens the Inspect view
     * @param window the window of the preview; the button takes the pointer only on it
     */
    PreviewInspectButton(Runnable onPress, PreviewHand.Window window) {
        super(
                0,
                0,
                WIDTH,
                HEIGHT,
                Component.translatable(
                        "gui." + Constants.MODID + ".sequencer.edit.preview.inspect"));
        this.onPress = Objects.requireNonNull(onPress, "onPress");
        this.window = Objects.requireNonNull(window, "window");
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.onPress.run();
    }

    /** Takes the pointer only on the preview: a panel beside it keeps its clicks at once. */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return super.isMouseOver(mouseX, mouseY) && this.window.isPointerOn(mouseX, mouseY);
    }

    /**
     * Draws the button: the contrast level's chip and the cyan corner marks in its middle.
     *
     * @param graphics the frame's drawing
     * @param chipSprite the chip button of the contrast level
     */
    void extract(GuiGraphicsExtractor graphics, Identifier chipSprite) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, chipSprite, getX(), getY(), getWidth(), getHeight());
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                ICON,
                getX() + (getWidth() - ICON_WIDTH) / 2,
                getY() + (getHeight() - ICON_HEIGHT) / 2,
                ICON_WIDTH,
                ICON_HEIGHT);
    }

    /** Draws nothing: the preview draws the button while the pointer is on the preview. */
    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // The preview draws.
    }

    /** Tells the narrator the name and the use of the button, as vanilla does for its buttons. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
