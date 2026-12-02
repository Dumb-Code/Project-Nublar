package net.dumbcode.projectnublar.gametest.machine.client;

import java.util.List;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.gametest.machine.TestMachineMenu;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the GameTest-only test machine (T7): the framework's screen base on vanilla art.
 * The panel is the vanilla generic container background ({@code generic_54.png}): its top edge,
 * one plain row of it stretched over the machine area, and its player inventory part. Each slot
 * of the layout gets the vanilla slot frame. On it go the title, a progress label
 * ("Working 42 %" while a task runs, else "Idle"), and the base's status bar and warning tab.
 * It is a test fixture, not art.
 */
public final class TestMachineScreen extends MachineScreen<TestMachineMenu> {
    private static final Identifier BACKGROUND =
            Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
    private static final int TEXTURE_SIZE = 256;
    /** The rows of {@code generic_54.png} above its first slot row: the top edge and title room. */
    private static final int HEADER_HEIGHT = 17;
    /** A plain row of the panel inside that header, stretched over the machine area. */
    private static final int PLAIN_ROW_V = 10;
    /** The top row of the player inventory part of {@code generic_54.png}. */
    private static final int INVENTORY_PART_V = 126;
    /** The height of the player inventory part. */
    private static final int INVENTORY_PART_HEIGHT = 96;
    /** The first inventory slot's item corner below the inventory part's top edge. */
    private static final int INVENTORY_SLOTS_IN_PART = 14;
    /** The slot frame is 18 px square, 1 px outside the 16 px item. */
    private static final int SLOT_FRAME_SIZE = 18;

    /** The progress label's left edge, right of the chip slot (start value). */
    private static final int PROGRESS_X = 78;
    /** The progress label's top edge, above the inventory label (start value). */
    private static final int PROGRESS_Y = 58;
    /** The width of "Working 100 %" in the vanilla font. */
    private static final int PROGRESS_VANILLA_WIDTH = 69;
    /** The progress label's box: a quarter more than the vanilla width (D353). */
    private static final int PROGRESS_BOX_WIDTH = TextFit.roomFor(PROGRESS_VANILLA_WIDTH);
    private static final int PER_MILLE_PER_PERCENT = 10;
    /** The {@link #shownPercent} of the "Idle" label. */
    private static final int IDLE_PERCENT = -1;
    /** The {@link #shownPercent} before the first frame. */
    private static final int NOTHING_SHOWN = -2;

    /** The percent that the progress label shows, or {@link #IDLE_PERCENT} for "Idle". */
    private int shownPercent = NOTHING_SHOWN;
    private Component progressText = Component.empty();

    /**
     * Makes the screen; the menu screen registry calls this.
     *
     * @param menu      the test machine's menu
     * @param inventory the player's inventory
     * @param title     the screen title
     */
    public TestMachineScreen(TestMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /** Draws the vanilla generic container panel and a slot frame under each machine slot. */
    @Override
    protected void extractMachine(GuiGraphicsExtractor graphics, float partialTick, int mouseX,
            int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        MachineLayout layout = this.menu.machine().definition().layout();
        int inventoryPartTop = top + layout.inventoryY() - INVENTORY_SLOTS_IN_PART;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0.0F, 0.0F,
                this.imageWidth, HEADER_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top + HEADER_HEIGHT,
                0.0F, PLAIN_ROW_V, this.imageWidth, inventoryPartTop - top - HEADER_HEIGHT,
                this.imageWidth, 1, TEXTURE_SIZE, TEXTURE_SIZE);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, inventoryPartTop,
                0.0F, INVENTORY_PART_V, this.imageWidth, INVENTORY_PART_HEIGHT,
                TEXTURE_SIZE, TEXTURE_SIZE);
        // An index loop: no iterator each frame. A slot's x and y are its item's corner.
        List<SlotEntry> slots = layout.slots();
        for (int i = 0; i < slots.size(); i++) {
            SlotEntry slot = slots.get(i);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, left + slot.x() - 1,
                    top + slot.y() - 1, SLOT_FRAME_SIZE, SLOT_FRAME_SIZE);
        }
    }

    /**
     * Draws the title, the inventory title and the progress label: "Working NN %" while a task
     * runs, else "Idle", also when a stopped task keeps its progress.
     */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        int percent = machineRuns()
                ? this.menu.data(MachineMenu.DATA_FIRST_TASK) / PER_MILLE_PER_PERCENT
                : IDLE_PERCENT;
        if (percent != this.shownPercent) {
            this.shownPercent = percent;
            this.progressText = percent == IDLE_PERCENT
                    ? Component.translatable(IDLE_KEY)
                    : Component.translatable(WORKING_KEY, percent);
        }
        label(graphics, this.progressText, PROGRESS_X, PROGRESS_Y, PROGRESS_BOX_WIDTH,
                LABEL_COLOUR);
    }
}
