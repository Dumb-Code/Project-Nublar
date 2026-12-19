package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisTabRules.Begin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/** Starts or cancels synthesis. A dim button explains what the player must do first. */
public final class BeginButton extends TextButton {
    /** The green frame when all inputs and power are present. */
    public static final Identifier READY_SPRITE = SequencerSprites.SYNTH_BEGIN_READY;

    /** The light of the button under the pointer or with keyboard focus. */
    public static final Identifier HOVER_SPRITE = SequencerSprites.SYNTH_BEGIN_HOVER;

    private static final Component BEGIN = Component.translatable(SynthesisPage.KEY + "begin");
    private static final Component CANCEL = Component.translatable(SynthesisPage.KEY + "cancel");

    private Begin state = Begin.DIM;
    private @Nullable Component off;

    BeginButton(Runnable press) {
        super(BEGIN, 0, SynthesisLayout.BEGIN_HEIGHT, press);
    }

    void place(ScreenRectangle box, Font font) {
        setRectangle(box.width(), box.height(), box.left(), box.top());
        fit(SynthesisLayout.BEGIN_TEXT_WIDTH, font);
    }

    void show(Begin state, @Nullable Component off, Font font) {
        this.off = off;
        if (state != this.state) {
            this.state = state;
            setMessage(state == Begin.CANCEL ? CANCEL : BEGIN);
            fit(SynthesisLayout.BEGIN_TEXT_WIDTH, font);
        }
    }

    @Nullable
    Component tip() {
        if (this.off != null) {
            return this.off;
        }
        return text().cut() ? text().full() : null;
    }

    void hide() {
        this.active = false;
        this.visible = false;
        clearHover();
    }

    /** A dim or covered button loses its light at once. */
    void stepLight(double seconds, int mouseX, int mouseY, boolean keyboard) {
        if (!isActive()) {
            clearHover();
            return;
        }
        step(seconds, mouseX, mouseY, keyboard);
    }

    void extract(GuiGraphicsExtractor graphics, Font font) {
        Identifier frame =
                switch (this.state) {
                    case DIM -> SequencerSprites.SYNTH_BEGIN_DIM;
                    case READY -> READY_SPRITE;
                    case CANCEL -> SequencerSprites.SYNTH_BEGIN_RUNNING;
                };
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, frame, getX(), getY(), getWidth(), getHeight());
        float alpha = hoverLight();
        if (alpha > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    HOVER_SPRITE,
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight(),
                    Math.min(1F, alpha));
        }
        int colour =
                this.state == Begin.DIM
                        ? SequencerWidgetLooks.BEGIN_DIM_TEXT
                        : SequencerWidgetLooks.SYNTH_TEXT;
        graphics.centeredText(
                font,
                text().shown(),
                getX() + getWidth() / 2,
                getY() + SynthesisLayout.BEGIN_TEXT_INSET,
                colour);
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
        playButtonClickSound(soundManager);
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return this.off == null
                ? super.createNarrationMessage()
                : wrapDefaultNarrationMessage(this.off);
    }
}
