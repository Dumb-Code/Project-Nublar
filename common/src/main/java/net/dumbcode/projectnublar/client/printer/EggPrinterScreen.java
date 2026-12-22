package net.dumbcode.projectnublar.client.printer;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Printer frame, bone meal gauge and progress picture beside the shared status bar. */
public final class EggPrinterScreen extends MachineScreen<EggPrinterMenu> {
    private static final Identifier FRAME = Constants.modLoc("textures/gui/egg_printer.png");
    private static final Identifier GAUGE = Constants.modLoc("textures/gui/bonemeal_bar.png");
    private static final Identifier EGG = Constants.modLoc("textures/gui/egg.png");
    private static final int GAUGE_HEIGHT = 54;
    private static final int EGG_HEIGHT = 66;

    /** Opens the printer with the framework tabs and status bar. */
    public EggPrinterScreen(EggPrinterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void extractMachine(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                FRAME,
                leftPos,
                topPos,
                0,
                0,
                imageWidth,
                imageHeight,
                imageWidth,
                imageHeight);
        int meal = GAUGE_HEIGHT * menu.boneMeal() / PrintRules.GAUGE_UNITS;
        if (meal > 0) {
            int start = GAUGE_HEIGHT - meal;
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    GAUGE,
                    leftPos + 16,
                    topPos + 17 + start,
                    0,
                    start,
                    14,
                    meal,
                    14,
                    GAUGE_HEIGHT);
        }
        int egg = EGG_HEIGHT * menu.data(MachineMenu.DATA_FIRST_TASK) / 1000;
        if (egg > 0) {
            int start = EGG_HEIGHT - egg;
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    EGG,
                    leftPos + 65,
                    topPos + 28 + start,
                    0,
                    start,
                    43,
                    egg,
                    43,
                    EGG_HEIGHT);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The printer frame has no title or inventory label.
    }
}
