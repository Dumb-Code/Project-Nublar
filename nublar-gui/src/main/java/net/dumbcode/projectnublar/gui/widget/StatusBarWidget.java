package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The status bar outside the left edge of a machine screen (G1). The green fill rises from the
 * bottom of the dark track to show the stored energy, and a red tick at the top of the track
 * shows that the machine runs. The tooltip and the narration say the same in words
 * ("Energy: 75 %", "Running" or "Not running"), so colour is not the only cue (D354); a screen
 * can give its own text instead (the generator's "10,000 / 20,000 FE").
 * <p>
 * Every part is a sprite drawn with {@code blitSprite}: the frame nine-sliced to the bar's
 * height, the fill tiled up the track, the tick whole. The bar is not clickable: a click on it
 * does nothing. It reads its two values each frame and builds new texts only when one changes.
 * Game-thread only.
 */
public class StatusBarWidget extends AbstractWidget {
    /** The width of the bar in GUI pixels; the frame sprite is this wide. */
    public static final int WIDTH = 8;
    /**
     * The distance in GUI pixels from the bar's left, top and bottom edges to its track, where the
     * fill and the tick go. It is also the frame sprite's top and bottom nine-slice border.
     */
    public static final int TRACK_INSET = 3;
    /** The width of the track in GUI pixels; the fill and tick sprites are this wide. */
    public static final int TRACK_WIDTH = 3;
    /** The height of the tick sprite in GUI pixels. */
    public static final int TICK_HEIGHT = 2;
    /** The language key of the energy text, "Energy: NN %"; its argument is the percent. */
    public static final String ENERGY_KEY = "gui.projectnublar.status_bar.energy";
    /** The language key of the text "Running". */
    public static final String RUNNING_KEY = "gui.projectnublar.status_bar.running";
    /** The language key of the text "Not running". */
    public static final String NOT_RUNNING_KEY = "gui.projectnublar.status_bar.not_running";

    private static final int PER_MILLE_FULL = 1000;
    private static final int PER_MILLE_PER_PERCENT = 10;

    private final Identifier frame;
    private final Identifier fill;
    private final Identifier tick;
    private final IntSupplier energyPerMille;
    private final BooleanSupplier running;
    /** The caller's tooltip and narration text, or null for the energy percent and run state. */
    private final @Nullable Supplier<Component> text;
    /** The caller's text that the widget shows now; null until the first frame. */
    private @Nullable Component shownText;
    /** The percent that the texts show; -1 until the first frame builds them. */
    private int shownPercent = -1;
    private boolean shownRunning;

    /**
     * Makes a status bar {@link #WIDTH} pixels wide.
     *
     * @param x              the left edge in GUI pixels
     * @param y              the top edge in GUI pixels
     * @param height         the height in GUI pixels; the track is {@code 2 * TRACK_INSET} shorter
     * @param frame          the frame sprite, nine-sliced to the height
     * @param fill           the fill sprite, tiled up the track
     * @param tick           the tick sprite, drawn whole at the top of the track
     * @param energyPerMille the stored energy in per-mille of the buffer, read each frame
     * @param running        true while the machine runs, read each frame
     * @throws NullPointerException if a sprite or a supplier is null
     */
    public StatusBarWidget(int x, int y, int height, Identifier frame, Identifier fill,
            Identifier tick, IntSupplier energyPerMille, BooleanSupplier running) {
        this(x, y, height, frame, fill, tick, energyPerMille, running, null);
    }

    /**
     * Makes a status bar {@link #WIDTH} pixels wide whose tooltip and narration show the caller's
     * text, read each frame, in place of the energy percent and the run state. The text is shown
     * again only when the supplier returns another object, so return the same object while the
     * text does not change. With no text supplier, the bar says the energy percent and the run
     * state, as the other constructor's bar does.
     *
     * @param x              the left edge in GUI pixels
     * @param y              the top edge in GUI pixels
     * @param height         the height in GUI pixels; the track is {@code 2 * TRACK_INSET} shorter
     * @param frame          the frame sprite, nine-sliced to the height
     * @param fill           the fill sprite, tiled up the track
     * @param tick           the tick sprite, drawn whole at the top of the track
     * @param energyPerMille the stored energy in per-mille of the buffer, read each frame
     * @param running        true while the machine runs, read each frame
     * @param text           the tooltip and narration text, read each frame; null for the energy
     *                       percent and the run state
     * @throws NullPointerException if a sprite or the energy or running supplier is null
     */
    public StatusBarWidget(int x, int y, int height, Identifier frame, Identifier fill,
            Identifier tick, IntSupplier energyPerMille, BooleanSupplier running,
            @Nullable Supplier<Component> text) {
        super(x, y, WIDTH, height, Component.empty());
        this.frame = Objects.requireNonNull(frame, "frame");
        this.fill = Objects.requireNonNull(fill, "fill");
        this.tick = Objects.requireNonNull(tick, "tick");
        this.energyPerMille = Objects.requireNonNull(energyPerMille, "energyPerMille");
        this.running = Objects.requireNonNull(running, "running");
        this.text = text;
    }

    /**
     * Returns the height of the green fill: {@code perMille * trackPixels / 1000}, at least 1
     * while {@code perMille} is above 0, so a little energy still shows, and never more than the
     * track.
     *
     * @param perMille    the stored energy in per-mille; values above 1000 count as 1000
     * @param trackPixels the height of the track in GUI pixels
     * @return the fill height in GUI pixels, 0 to {@code trackPixels}
     */
    public static int fillPixels(int perMille, int trackPixels) {
        if (perMille <= 0 || trackPixels <= 0) {
            return 0;
        }
        int clamped = Math.min(perMille, PER_MILLE_FULL);
        return Math.max(1, clamped * trackPixels / PER_MILLE_FULL);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick) {
        int perMille = this.energyPerMille.getAsInt();
        boolean isRunning = this.running.getAsBoolean();
        showValues(perMille, isRunning);
        int left = getX();
        int top = getY();
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.frame, left, top, WIDTH,
                getHeight());
        int track = Math.max(0, getHeight() - 2 * TRACK_INSET);
        int filled = fillPixels(perMille, track);
        if (filled > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.fill, left + TRACK_INSET,
                    top + TRACK_INSET + track - filled, TRACK_WIDTH, filled);
        }
        if (isRunning && track >= TICK_HEIGHT) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.tick, left + TRACK_INSET,
                    top + TRACK_INSET, TRACK_WIDTH, TICK_HEIGHT);
        }
    }

    /**
     * Builds the message and the tooltip when the shown percent or the running state changes, or,
     * with the caller's text, when the supplier returns another text.
     */
    private void showValues(int perMille, boolean isRunning) {
        if (this.text != null) {
            Component current = this.text.get();
            if (current != this.shownText) {
                this.shownText = current;
                setMessage(current);
                // The widget narrates its message, so the tooltip adds no narration of its own.
                setTooltip(Tooltip.create(current, null));
            }
            return;
        }
        int percent = Math.clamp(perMille, 0, PER_MILLE_FULL) / PER_MILLE_PER_PERCENT;
        if (percent == this.shownPercent && isRunning == this.shownRunning) {
            return;
        }
        this.shownPercent = percent;
        this.shownRunning = isRunning;
        Component energy = Component.translatable(ENERGY_KEY, percent);
        Component state = Component.translatable(isRunning ? RUNNING_KEY : NOT_RUNNING_KEY);
        setMessage(CommonComponents.joinForNarration(energy, state));
        // The widget narrates its message, so the tooltip adds no narration of its own.
        setTooltip(Tooltip.create(CommonComponents.joinLines(energy, state), null));
    }

    /** Takes no click, so a click on the bar does nothing. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return false;
    }

    /** Narrates the stored energy and the running state in words, or the caller's text. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
