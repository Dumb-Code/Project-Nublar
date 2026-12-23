package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.network.c2s.PlaceIncubatorEggPacket;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The bed with its eggs and the plant matter bar. Client thread only. */
public final class IncubatorScreen extends MachineScreen<IncubatorMenu> {
    /** The frame, and right of it the picture of the bed. */
    private static final Identifier ATLAS = Constants.modLoc("textures/gui/incubator.png");

    private static final int ATLAS_WIDTH = 334;
    private static final int ATLAS_HEIGHT = 222;
    private static final int BAR_X = 28;
    private static final int BAR_Y = 121;
    private static final int BAR_WIDTH = 63;
    private static final int BAR_HEIGHT = 4;
    private static final int BAR_COLOUR = 0xFFA9E245;

    /** The mouse buttons that placed an egg and are still down, one bit for each button. */
    private int placingButtons;

    /** Opens the Incubator with the framework tabs and status bar. */
    public IncubatorScreen(IncubatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void extractMachine(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        menu.syncEggSlots();
        drawAtlas(graphics, 0, 0, 0, imageWidth, imageHeight);
        drawAtlas(
                graphics,
                PANE_X,
                PANE_Y,
                imageWidth,
                IncubatorRules.PANE_WIDTH,
                IncubatorRules.PANE_HEIGHT);
        float share = (float) menu.plantMatter() / Math.max(1, menu.plantCapacity());
        int left = leftPos + BAR_X;
        int top = topPos + BAR_Y;
        int filled = Math.round(BAR_WIDTH * Math.min(1, share));
        graphics.fill(left, top, left + filled, top + BAR_HEIGHT, BAR_COLOUR);
    }

    /** Draws a part of the top row of the atlas at a place of the frame. */
    private void drawAtlas(
            GuiGraphicsExtractor graphics, int x, int y, int atlasX, int width, int height) {
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                ATLAS,
                leftPos + x,
                topPos + y,
                atlasX,
                0,
                width,
                height,
                ATLAS_WIDTH,
                ATLAS_HEIGHT);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The bed fills the place of the title.
    }

    /** Sends a click on the free bed with an egg on the cursor. A click on a slot stays a click. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int px = Mth.floor(event.x()) - leftPos - PANE_X;
        int py = Mth.floor(event.y()) - topPos - PANE_Y;
        if (hoveredSlot == null
                && menu.getCarried().is(ItemInit.UNINCUBATED_EGG.get())
                && IncubatorRules.inPane(px, py)) {
            Services.NETWORK.sendToServer(new PlaceIncubatorEggPacket(menu.containerId, px, py));
            placingButtons |= 1 << event.button();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /**
     * Ends the click that placed an egg. By then the egg's slot can lie under the pointer, and
     * vanilla would take the release for a click on it and pick the egg up again.
     */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int button = 1 << event.button();
        if ((placingButtons & button) != 0) {
            placingButtons &= ~button;
            return true;
        }
        return super.mouseReleased(event);
    }
}
