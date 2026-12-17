package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The button beside {@link PreviewInspectButton} that pauses and plays the slow turn of a preview:
 * the same chip, with the pause icon while the animal turns and the play icon while it is paused.
 * With reduced motion it hides, because nothing turns by itself. Its preview draws it with {@link
 * #extract}. Client thread only.
 */
final class PreviewPauseButton extends AbstractButton {
    /** The button's size in GUI pixels: the Inspect button's. */
    static final int WIDTH = PreviewInspectButton.WIDTH;

    static final int HEIGHT = PreviewInspectButton.HEIGHT;

    private static final int ICON_WIDTH = 8;
    private static final int ICON_HEIGHT = 7;
    private static final Identifier PAUSE_ICON = Constants.modLoc("sequencer/edit/icon_pause");
    private static final Identifier PLAY_ICON = Constants.modLoc("sequencer/edit/icon_play");
    private static final String KEY = "gui." + Constants.MODID + ".sequencer.edit.preview.";
    private static final Component PAUSE = Component.translatable(KEY + "pause");
    private static final Component PLAY = Component.translatable(KEY + "play");

    private final PreviewView view;
    private final PreviewHand.Window window;

    /**
     * Makes the button of a preview.
     *
     * @param view the view that the button pauses and plays
     * @param window the window of the preview; the button takes the pointer only on it
     */
    PreviewPauseButton(PreviewView view, PreviewHand.Window window) {
        super(0, 0, WIDTH, HEIGHT, view.isPaused() ? PLAY : PAUSE);
        this.view = view;
        this.window = Objects.requireNonNull(window, "window");
    }

    /**
     * Shows the button with its preview, but not with reduced motion. Call it in each frame: the
     * setting can change while the preview shows.
     *
     * @param previewShown true while the preview shows
     * @return true when the button came or went, so the hint beside it has a new room
     */
    boolean follow(boolean previewShown) {
        boolean shows = previewShown && !MotionSettings.reducedMotion();
        boolean changed = shows != this.visible;
        this.visible = shows;
        this.active = shows;
        return changed;
    }

    /** Pauses the turn, or plays it again from the angle that the animal has. */
    @Override
    public void onPress(InputWithModifiers input) {
        this.view.setPaused(!this.view.isPaused());
        setMessage(this.view.isPaused() ? PLAY : PAUSE);
    }

    /** Takes the pointer only on the preview: a panel beside it keeps its clicks at once. */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return super.isMouseOver(mouseX, mouseY) && this.window.isPointerOn(mouseX, mouseY);
    }

    /**
     * Draws the button: the contrast level's chip and the icon of what a press does.
     *
     * @param graphics the frame's drawing
     * @param chipSprite the chip button of the contrast level
     */
    void extract(GuiGraphicsExtractor graphics, Identifier chipSprite) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, chipSprite, getX(), getY(), getWidth(), getHeight());
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.view.isPaused() ? PLAY_ICON : PAUSE_ICON,
                getX() + (getWidth() - ICON_WIDTH) / 2,
                getY() + (getHeight() - ICON_HEIGHT) / 2,
                ICON_WIDTH,
                ICON_HEIGHT);
    }

    /** Draws nothing: the preview draws the button with its other chips. */
    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // The preview draws.
    }

    /** Tells the narrator what a press does, as vanilla does for its buttons. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
