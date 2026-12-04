package net.dumbcode.projectnublar.client.processor;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.gui.widget.FluidRenderWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Processor inventory panel with its water gauge and extraction progress arrow. */
public final class ProcessorScreen extends MachineScreen<ProcessorMenu> {
    private static final Identifier PANEL = Constants.modLoc("textures/gui/processor.png");
    private static final Identifier OVERLAY = Constants.modLoc("textures/gui/fluid_overlay.png");
    private static final int ARROW_HEIGHT = 19;
    private FluidRenderWidget gauge;
    private int lastWater;
    private int lastCapacity;

    /** Creates the panel for the player's open Processor. */
    public ProcessorScreen(ProcessorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.gauge =
                addRenderableWidget(
                        new FluidRenderWidget(
                                this.leftPos + 21,
                                this.topPos + 60,
                                18,
                                46,
                                OVERLAY,
                                0xFF3F76E4,
                                true,
                                false));
        this.lastCapacity = -1;
        updateGauge();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateGauge();
    }

    private void updateGauge() {
        int water = this.menu.waterMb();
        int capacity = this.menu.tankMb();
        if (water != this.lastWater || capacity != this.lastCapacity) {
            this.gauge.setProgress(capacity > 0 ? Math.min(1F, (float) water / capacity) : 0F);
            this.gauge.setTooltip(
                    Tooltip.create(
                            Component.translatable(
                                    "gui.projectnublar.processor.water", water, capacity)));
            this.lastWater = water;
            this.lastCapacity = capacity;
        }
    }

    @Override
    protected void extractMachine(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                PANEL,
                this.leftPos,
                this.topPos,
                0,
                0,
                this.imageWidth,
                this.imageHeight,
                256,
                256);
        int rows = Mth.ceil(ARROW_HEIGHT * this.menu.data(ProcessorMenu.DATA_FIRST_TASK) / 1000F);
        if (rows > 0) {
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    PANEL,
                    this.leftPos + 82,
                    this.topPos + 40,
                    176,
                    49,
                    11,
                    rows,
                    256,
                    256);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The Processor panel has no title or inventory label.
    }
}
