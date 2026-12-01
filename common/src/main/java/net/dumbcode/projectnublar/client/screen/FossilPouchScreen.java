package net.dumbcode.projectnublar.client.screen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.menutypes.FossilPouchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Draws the two leather straps and trays behind the vanilla interactive inventory. */
public final class FossilPouchScreen extends AbstractContainerScreen<FossilPouchMenu> {
    private static final Identifier BACKGROUND = Constants.modLoc("container/fossil_pouch");
    private static final int LABEL_COLOR = 0xFFDFC38D;

    /** Opens the 188 by 178 GUI-pixel design at the current GUI scale. */
    public FossilPouchScreen(FossilPouchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 188, 178);
        titleLabelY = 4;
        inventoryLabelX = 14;
        inventoryLabelY = 79 + 3;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
        super.extractBackground(graphics, x, y, partialTick);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND,
                leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int left = (imageWidth - font.width(title)) / 2;
        graphics.text(font, title, left, titleLabelY, LABEL_COLOR, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY,
                LABEL_COLOR, false);
    }
}
