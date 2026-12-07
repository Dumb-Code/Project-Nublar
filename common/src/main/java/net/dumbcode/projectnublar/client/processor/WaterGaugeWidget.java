package net.dumbcode.projectnublar.client.processor;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.processor.rule.WaterGauge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The Processor's water level, with a one-run notch and the real tank reading on hover or focus.
 */
final class WaterGaugeWidget extends AbstractWidget {
    private static final int WIDTH = 18;
    private static final int HEIGHT = 46;
    private static final int WATER_COLOUR = 0xFF3F76E4;
    private static final int FLECK_COUNT = 6;
    private static final int FLECK_WIDTH = 3;
    private static final int NOTCH_WIDTH = 4;
    private static final Identifier OVERLAY = Constants.modLoc("textures/gui/fluid_overlay.png");
    private static final Identifier SURFACE = ProcessorWidgetLooks.sprite("gauge_surface");
    private static final Identifier FLECK = ProcessorWidgetLooks.sprite("gauge_fleck");
    private static final Identifier NOTCH = ProcessorWidgetLooks.sprite("gauge_notch");
    private static final Identifier LOW_NOTCH = ProcessorWidgetLooks.sprite("gauge_notch_low");

    private int waterMb;
    private int capacityMb = -1;
    private int fillRows;
    private int notchRow;
    private boolean low;
    private double frameSeconds;

    WaterGaugeWidget(int x, int y) {
        super(x, y, WIDTH, HEIGHT, Component.empty());
    }

    void update(int water, int capacity, int perRun, float progress, double now) {
        int shown = water - Math.round(perRun * progress);
        this.fillRows = WaterGauge.fillRows(shown, capacity, HEIGHT);
        this.notchRow = WaterGauge.notchRow(perRun, capacity, HEIGHT);
        this.low = WaterGauge.isLow(shown, perRun);
        this.frameSeconds = MotionSettings.reducedMotion() ? 0 : now;
        if (water != this.waterMb || capacity != this.capacityMb) {
            this.waterMb = water;
            this.capacityMb = capacity;
            Component reading =
                    Component.translatable(ProcessorWidgetLooks.KEY + "water", water, capacity);
            setMessage(reading);
            setTooltip(Tooltip.create(reading, null));
        }
    }

    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int bottom = getY() + HEIGHT;
        int surface = bottom - this.fillRows;
        if (this.fillRows > 0) {
            graphics.fill(x, surface, x + WIDTH, bottom, WATER_COLOUR);
            // The mock-up staggers the six rising flecks along both axes.
            for (int i = 0; i < FLECK_COUNT; i++) {
                int rise = (int) ((this.frameSeconds * 5 + i * 9) % HEIGHT);
                int y = bottom - rise;
                if (y > surface && y < bottom) {
                    int drift =
                            (int)
                                    ((Math.floor(this.frameSeconds * 3) + i * 7)
                                            % (WIDTH - FLECK_WIDTH));
                    graphics.blitSprite(
                            RenderPipelines.GUI_TEXTURED, FLECK, x + drift, y, FLECK_WIDTH, 1);
                }
            }
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SURFACE, x, surface, WIDTH, 1);
        }
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                OVERLAY,
                x,
                getY(),
                0,
                0,
                WIDTH,
                HEIGHT,
                WIDTH,
                HEIGHT);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.low ? LOW_NOTCH : NOTCH,
                x + 1,
                bottom - this.notchRow,
                NOTCH_WIDTH,
                1);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
